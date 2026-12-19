package com.example.data.sync

import com.example.data.local.PendingSyncDao
import com.example.data.local.PendingSyncEntity
import com.example.data.neon.NeonClientService
import com.example.data.neon.NeonConfig
import org.json.JSONObject
import kotlin.math.min

data class SyncQueueSummary(
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val conflictCount: Int = 0,
    val syncingCount: Int = 0
) {
    val hasIssues: Boolean get() = failedCount > 0 || conflictCount > 0
    val hasWork: Boolean get() = totalCount > 0
}

data class SyncFlushResult(
    val synced: Int,
    val failed: Int,
    val conflicts: Int,
    val skippedBackoff: Int
)

/**
 * Coordinates durable offline-first mutation queueing, exponential retry backoff,
 * and conflict classification against the Neon backend.
 */
object OfflineSyncManager {

    const val STATUS_PENDING = "PENDING"
    const val STATUS_SYNCING = "SYNCING"
    const val STATUS_FAILED = "FAILED"
    const val STATUS_CONFLICT = "CONFLICT"

    const val MAX_BACKOFF_MS = 30 * 60 * 1000L // 30 minutes
    private const val BASE_BACKOFF_MS = 15 * 1000L // 15 seconds

    fun summarize(ops: List<PendingSyncEntity>): SyncQueueSummary = SyncQueueSummary(
        totalCount = ops.size,
        pendingCount = ops.count { it.status == STATUS_PENDING },
        failedCount = ops.count { it.status == STATUS_FAILED },
        conflictCount = ops.count { it.status == STATUS_CONFLICT },
        syncingCount = ops.count { it.status == STATUS_SYNCING }
    )

    fun backoffDelayMs(retryCount: Int): Long {
        if (retryCount <= 0) return 0L
        val shift = (retryCount - 1).coerceAtMost(8)
        return min(BASE_BACKOFF_MS * (1L shl shift), MAX_BACKOFF_MS)
    }

    fun isEligibleForRetry(op: PendingSyncEntity, nowMillis: Long, force: Boolean = false): Boolean {
        if (op.status == STATUS_CONFLICT || op.status == STATUS_SYNCING) return false
        if (force) return true
        if (op.status == STATUS_PENDING) return true
        val elapsed = (nowMillis - op.updatedAtMillis).coerceAtLeast(0L)
        return elapsed >= backoffDelayMs(op.retryCount)
    }

    fun classifyFailureStatus(errorMessage: String): String {
        val lower = errorMessage.lowercase()
        return if (
            lower.contains("409") ||
            lower.contains("conflict") ||
            lower.contains("already exists") ||
            lower.contains("duplicate") ||
            lower.contains("stale")
        ) {
            STATUS_CONFLICT
        } else {
            STATUS_FAILED
        }
    }

    suspend fun enqueue(
        dao: PendingSyncDao,
        idempotencyKey: String,
        endpoint: String,
        action: String,
        label: String,
        payload: JSONObject,
        lastError: String = ""
    ) {
        val now = System.currentTimeMillis()
        val withKey = JSONObject(payload.toString()).put("idempotencyKey", idempotencyKey)
        val existing = dao.getByKey(idempotencyKey)
        dao.upsert(
            PendingSyncEntity(
                idempotencyKey = idempotencyKey,
                endpoint = endpoint,
                action = action,
                label = label,
                payloadJson = withKey.toString(),
                status = if (lastError.isBlank()) STATUS_PENDING else classifyFailureStatus(lastError),
                retryCount = (existing?.retryCount ?: 0) + if (lastError.isBlank()) 0 else 1,
                lastError = lastError.take(240),
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )
    }

    const val ENDPOINT_ACADEMY = "academy"
    const val ENDPOINT_ACADEMY_ADMIN = "academy_admin"
    const val ENDPOINT_FARM_MANAGEMENT = "farm_management"
    const val ENDPOINT_MARKETPLACE = "marketplace"
    const val ENDPOINT_MARKETPLACE_COMMERCE = "marketplace_commerce"
    const val ENDPOINT_DATA_CREATE = "data_create"
    const val ENDPOINT_DATA_PATCH = "data_patch"
    const val ENDPOINT_PROFILE = "profile"
    const val ENDPOINT_HEALTH_CENTRE = "health_centre"

    val SUPPORTED_ENDPOINTS: Set<String> = setOf(
        ENDPOINT_ACADEMY,
        ENDPOINT_ACADEMY_ADMIN,
        ENDPOINT_FARM_MANAGEMENT,
        ENDPOINT_MARKETPLACE,
        ENDPOINT_MARKETPLACE_COMMERCE,
        ENDPOINT_DATA_CREATE,
        ENDPOINT_DATA_PATCH,
        ENDPOINT_PROFILE,
        ENDPOINT_HEALTH_CENTRE
    )

    fun buildTablePayload(table: String, data: JSONObject): JSONObject =
        JSONObject(data.toString()).put("_table", table)

    fun stripInternalMeta(payload: JSONObject): JSONObject =
        JSONObject(payload.toString()).apply { remove("_table") }

    suspend fun flush(
        dao: PendingSyncDao,
        neonClient: NeonClientService,
        sessionToken: String,
        force: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): SyncFlushResult {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return SyncFlushResult(synced = 0, failed = 0, conflicts = 0, skippedBackoff = 0)
        }
        val candidates = dao.getRetryable()
        var synced = 0
        var failed = 0
        var conflicts = 0
        var skipped = 0

        for (op in candidates) {
            if (!isEligibleForRetry(op, nowMillis, force = force)) {
                skipped++
                continue
            }
            dao.upsert(op.copy(status = STATUS_SYNCING, updatedAtMillis = nowMillis))
            val payload = runCatching { JSONObject(op.payloadJson) }.getOrElse {
                dao.deleteByKey(op.idempotencyKey)
                continue
            }
            val result: Result<Any> = when (op.endpoint) {
                ENDPOINT_ACADEMY -> neonClient.postAcademy(sessionToken, payload)
                ENDPOINT_ACADEMY_ADMIN -> neonClient.postAcademyAdmin(sessionToken, payload)
                ENDPOINT_FARM_MANAGEMENT -> {
                    val entity = payload.optString("entity").ifBlank { op.action }
                    neonClient.postFarmManagementEntity(entity, sessionToken, stripInternalMeta(payload))
                }
                ENDPOINT_MARKETPLACE -> neonClient.postMarketplace(sessionToken, stripInternalMeta(payload))
                ENDPOINT_MARKETPLACE_COMMERCE -> neonClient.postMarketplaceCommerce(sessionToken, stripInternalMeta(payload))
                ENDPOINT_DATA_CREATE -> {
                    val table = payload.optString("_table").ifBlank { op.action }
                    neonClient.createDocument(table, sessionToken, stripInternalMeta(payload))
                }
                ENDPOINT_DATA_PATCH -> {
                    val table = payload.optString("_table").ifBlank { op.action }
                    neonClient.patchDocument(table, sessionToken, stripInternalMeta(payload))
                }
                ENDPOINT_PROFILE -> neonClient.createDocument("profiles", sessionToken, stripInternalMeta(payload))
                ENDPOINT_HEALTH_CENTRE -> neonClient.postHealthCentre(sessionToken, stripInternalMeta(payload))
                else -> Result.failure(IllegalArgumentException("Unsupported sync endpoint: ${op.endpoint}"))
            }
            result.onSuccess {
                dao.deleteByKey(op.idempotencyKey)
                synced++
            }.onFailure { err ->
                val msg = err.message ?: "Network error"
                val nextStatus = classifyFailureStatus(msg)
                dao.upsert(
                    op.copy(
                        status = nextStatus,
                        retryCount = op.retryCount + 1,
                        lastError = msg.take(240),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                if (nextStatus == STATUS_CONFLICT) conflicts++ else failed++
            }
        }
        return SyncFlushResult(synced = synced, failed = failed, conflicts = conflicts, skippedBackoff = skipped)
    }
}
