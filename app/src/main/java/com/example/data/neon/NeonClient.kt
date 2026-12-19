package com.example.data.neon

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object NeonConfig {
    val apiBaseUrl: String = BuildConfig.NEON_API_BASE_URL.trim().trimEnd('/')
    val authUrl: String = BuildConfig.NEON_AUTH_URL.trim().trimEnd('/')
    val orgId: String = BuildConfig.NEON_ORG_ID.trim().ifBlank { "org-fragrant-fog-32445913" }
    val projectId: String = BuildConfig.NEON_PROJECT_ID.trim().ifBlank { "fancy-recipe-13321783" }
    val branch: String = BuildConfig.NEON_BRANCH.trim().ifBlank { "main" }

    fun isConfigured(): Boolean {
        return apiBaseUrl.startsWith("https://") &&
            !apiBaseUrl.contains("YOUR_NEON") &&
            projectId.isNotBlank()
    }

    fun isAuthConfigured(): Boolean {
        return isConfigured() || (authUrl.startsWith("https://") && !authUrl.contains("YOUR_NEON") && !authUrl.contains("ep-xxx"))
    }
}

sealed interface NeonAuthResult {
    data class Success(
        val userId: String,
        val email: String,
        val sessionToken: String,
        val role: String = "farmer",
        val expertVerified: Boolean = false
    ) : NeonAuthResult

    data class Message(val info: String) : NeonAuthResult
    data class Error(val reason: String) : NeonAuthResult
}

data class RemoteNotificationDto(
    val remoteId: String,
    val category: String,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val dedupeKey: String,
    val channel: String,
    val createdAtIso: String
)

data class StoredFileRemoteDto(
    val bucket: String,
    val objectKey: String,
    val fileCategory: String,
    val mimeType: String,
    val sizeBytes: Long,
    val processingStatus: String = "pending",
    val processingNotes: String = ""
)

data class AdminUserRowDto(
    val userId: String,
    val email: String,
    val fullName: String,
    val role: String,
    val expertVerified: Boolean,
    val accountStatus: String
)

data class AdminCronRowDto(
    val jobName: String,
    val periodKey: String,
    val status: String,
    val attempts: Int,
    val errorMessage: String,
    val startedAt: String
)

data class AdminAuditRowDto(
    val actorUserId: String,
    val actorRole: String,
    val action: String,
    val resourceTable: String,
    val createdAt: String
)

data class AdminProviderDto(
    val providerKey: String,
    val displayName: String,
    val category: String,
    val enabled: Boolean,
    val requiresSecret: Boolean,
    val envKey: String,
    val lastSyncAt: String,
    val lastStatus: String,
    val freshnessMinutes: Int
)

data class CountryCoverageDto(
    val country: String,
    val farmsCount: Int
)

data class MissingCredentialDto(
    val key: String,
    val purpose: String
)

data class NotificationDeliveryDto(
    val deliveryStatus: String,
    val total: Int
)

data class MarketFeedSyncResult(
    val providerEnabled: Boolean,
    val liveFeedReachable: Boolean,
    val liveFeedNote: String,
    val rows: JSONArray
)

data class AdminHealthReportDto(
    val id: String,
    val userId: String,
    val targetType: String, // crop_health_report | livestock_health_report
    val title: String,
    val subtitle: String,
    val assessmentSource: String,
    val status: String,
    val expertReviewNotes: String,
    val createdAt: String
)

data class AdminPendingHealthKbDto(
    val id: String,
    val slug: String,
    val title: String,
    val category: String,
    val referenceSources: String,
    val verificationStatus: String,
    val lastReviewedDate: String,
    val kind: String // disease | pest
)

data class AdminExpertReviewDto(
    val id: String,
    val targetType: String,
    val targetId: String,
    val requestedByUserId: String,
    val status: String,
    val reviewerNotes: String,
    val createdAt: String
)

data class AdminHealthFeedbackDto(
    val id: String,
    val targetType: String,
    val targetId: String,
    val rating: Int,
    val helpful: Boolean,
    val reportedFailure: Boolean,
    val feedbackNotes: String,
    val createdAt: String
)

data class AdminAiFailureDto(
    val action: String,
    val failCount: Int
)

data class AdminMarketplaceStatsDto(
    val approvedListings: Int = 0,
    val pendingListings: Int = 0,
    val openBuyerRequests: Int = 0,
    val verifiedSuppliers: Int = 0,
    val totalOrders: Int = 0
)

data class AdminAcademyStatsDto(
    val publishedCourses: Int = 0,
    val pendingLessons: Int = 0,
    val enrollments: Int = 0,
    val certificatesIssued: Int = 0,
    val flaggedDiscussions: Int = 0
)

data class AdminMarketplaceListingDto(
    val id: String,
    val sellerId: String,
    val sellerDisplayName: String,
    val title: String,
    val category: String,
    val askingPrice: Double,
    val currency: String,
    val country: String,
    val region: String,
    val moderationStatus: String,
    val verificationStatus: String,
    val createdAt: String
)

data class AdminSupplierAppDto(
    val id: String,
    val supplierId: String,
    val userId: String,
    val businessName: String,
    val country: String,
    val region: String,
    val registrationRef: String,
    val supportingNotes: String,
    val status: String,
    val createdAt: String
)

data class AdminMarketplaceReportDto(
    val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val details: String,
    val status: String,
    val createdAt: String
)

data class AdminMarketPricePendingDto(
    val id: String,
    val product: String,
    val country: String,
    val region: String,
    val marketName: String,
    val wholesalePrice: Double,
    val retailPrice: Double,
    val currency: String,
    val unit: String,
    val observedDate: String,
    val verificationStatus: String
)

data class AdminDashboardSnapshot(
    val totalUsers: Int = 0,
    val activeFarmers: Int = 0,
    val totalFarms: Int = 0,
    val activeCrops: Int = 0,
    val livestockGroups: Int = 0,
    val livestockHeads: Int = 0,
    val knowledgeArticles: Int = 0,
    val staleArticles: Int = 0,
    val aiRequests30d: Int = 0,
    val failedOps24h: Int = 0,
    val storageBytes: Long = 0L,
    val storedFilesCount: Int = 0,
    val communityPosts: Int = 0,
    val marketEntries: Int = 0,
    val activeWeatherAlerts: Int = 0,
    val cropHealthReportsCount: Int = 0,
    val livestockHealthReportsCount: Int = 0,
    val pendingExpertReviewsCount: Int = 0,
    val users: List<AdminUserRowDto> = emptyList(),
    val cronRuns: List<AdminCronRowDto> = emptyList(),
    val auditLogs: List<AdminAuditRowDto> = emptyList(),
    val providers: List<AdminProviderDto> = emptyList(),
    val countryCoverage: List<CountryCoverageDto> = emptyList(),
    val notificationDeliveries: List<NotificationDeliveryDto> = emptyList(),
    val missingCredentials: List<MissingCredentialDto> = emptyList(),
    val cropHealthReports: List<AdminHealthReportDto> = emptyList(),
    val livestockHealthReports: List<AdminHealthReportDto> = emptyList(),
    val pendingHealthKnowledge: List<AdminPendingHealthKbDto> = emptyList(),
    val expertReviews: List<AdminExpertReviewDto> = emptyList(),
    val healthFeedback: List<AdminHealthFeedbackDto> = emptyList(),
    val repeatedAiFailures: List<AdminAiFailureDto> = emptyList(),
    val marketplaceStats: AdminMarketplaceStatsDto = AdminMarketplaceStatsDto(),
    val marketplaceListingsQueue: List<AdminMarketplaceListingDto> = emptyList(),
    val supplierApplications: List<AdminSupplierAppDto> = emptyList(),
    val marketplaceReports: List<AdminMarketplaceReportDto> = emptyList(),
    val marketplacePendingPrices: List<AdminMarketPricePendingDto> = emptyList(),
    val academyStats: AdminAcademyStatsDto = AdminAcademyStatsDto()
)

class NeonClientService {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun Request.Builder.withNeonHeaders(sessionToken: String? = null): Request.Builder {
        addHeader("Content-Type", "application/json")
        addHeader("X-Neon-Project", NeonConfig.projectId)
        addHeader("X-Neon-Branch", NeonConfig.branch)
        if (!sessionToken.isNullOrBlank()) {
            addHeader("Authorization", "Bearer $sessionToken")
        }
        return this
    }

    private fun extractSessionToken(resp: okhttp3.Response, json: JSONObject?): String {
        val fromJson = json?.optString("token")?.ifBlank { json.optJSONObject("session")?.optString("token") }.orEmpty()
        if (fromJson.isNotBlank()) return fromJson
        for (cookie in resp.headers("Set-Cookie")) {
            val match = Regex("(?:__Secure-)?better-auth\\.session_token=([^;]+)").find(cookie)
            if (match != null) return match.groupValues[1].trim()
        }
        return ""
    }

    suspend fun signUp(email: String, password: String, fullName: String): NeonAuthResult =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isAuthConfigured()) {
                return@withContext NeonAuthResult.Error(
                    "Neon Auth/API URL missing. Set NEON_API_BASE_URL or NEON_AUTH_URL in AI Studio Secrets."
                )
            }
            try {
                val useApiProxy = NeonConfig.isConfigured()
                val url = if (useApiProxy) "${NeonConfig.apiBaseUrl}/api/auth" else "${NeonConfig.authUrl}/sign-up/email"
                val payload = JSONObject().apply {
                    if (useApiProxy) put("action", "signup")
                    put("email", email)
                    put("password", password)
                    if (useApiProxy) put("fullName", fullName) else put("name", fullName.ifBlank { "Farmer" })
                }
                val req = Request.Builder()
                    .url(url)
                    .withNeonHeaders()
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (!resp.isSuccessful) {
                        return@withContext NeonAuthResult.Error(
                            json?.optString("error")?.ifBlank { json.optString("message") }?.ifBlank { raw }
                                ?: "Neon sign up failed (${resp.code})"
                        )
                    }
                    val uid = json?.optString("userId")?.ifBlank { json.optJSONObject("user")?.optString("id") }.orEmpty()
                    val token = extractSessionToken(resp, json)
                    val role = json?.optString("role", "farmer")?.ifBlank { "farmer" } ?: "farmer"
                    val verified = json?.optBoolean("expertVerified", false) ?: false
                    if (uid.isNotBlank() && token.isNotBlank()) {
                        NeonAuthResult.Success(uid, email, token, role, verified)
                    } else if (!useApiProxy && uid.isNotBlank()) {
                        NeonAuthResult.Message("Account created for $email. Please sign in.")
                    } else {
                        NeonAuthResult.Error("Incomplete session returned by Neon Auth.")
                    }
                }
            } catch (e: Exception) {
                NeonAuthResult.Error(e.localizedMessage ?: "Network error during Neon sign up")
            }
        }

    suspend fun signIn(email: String, password: String): NeonAuthResult =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isAuthConfigured()) {
                return@withContext NeonAuthResult.Error(
                    "Neon Auth/API URL missing. Set NEON_API_BASE_URL or NEON_AUTH_URL in AI Studio Secrets."
                )
            }
            try {
                val useApiProxy = NeonConfig.isConfigured()
                val url = if (useApiProxy) "${NeonConfig.apiBaseUrl}/api/auth" else "${NeonConfig.authUrl}/sign-in/email"
                val payload = JSONObject().apply {
                    if (useApiProxy) put("action", "signin")
                    put("email", email)
                    put("password", password)
                }
                val req = Request.Builder()
                    .url(url)
                    .withNeonHeaders()
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (!resp.isSuccessful) {
                        return@withContext NeonAuthResult.Error(
                            json?.optString("error")?.ifBlank { json.optString("message") }?.ifBlank { raw }
                                ?: "Neon login failed (${resp.code})"
                        )
                    }
                    val uid = json?.optString("userId")?.ifBlank { json.optJSONObject("user")?.optString("id") }.orEmpty()
                    val token = extractSessionToken(resp, json)
                    val role = json?.optString("role", "farmer")?.ifBlank { "farmer" } ?: "farmer"
                    val verified = json?.optBoolean("expertVerified", false) ?: false
                    if (uid.isNotBlank() && token.isNotBlank()) {
                        NeonAuthResult.Success(uid, email, token, role, verified)
                    } else {
                        NeonAuthResult.Error("Incomplete session returned by Neon Auth.")
                    }
                }
            } catch (e: Exception) {
                NeonAuthResult.Error(e.localizedMessage ?: "Network error during Neon login")
            }
        }

    suspend fun sendPasswordRecovery(email: String): NeonAuthResult =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isAuthConfigured()) {
                return@withContext NeonAuthResult.Error(
                    "Neon Auth/API URL missing. Set NEON_API_BASE_URL or NEON_AUTH_URL in AI Studio Secrets."
                )
            }
            try {
                val useApiProxy = NeonConfig.isConfigured()
                val url = if (useApiProxy) "${NeonConfig.apiBaseUrl}/api/auth" else "${NeonConfig.authUrl}/forget-password"
                val payload = JSONObject().apply {
                    if (useApiProxy) put("action", "recovery")
                    put("email", email)
                }
                val req = Request.Builder()
                    .url(url)
                    .withNeonHeaders()
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (resp.isSuccessful) {
                        NeonAuthResult.Message(json?.optString("message")?.ifBlank { "Password recovery dispatched to $email." }
                            ?: "Password recovery dispatched to $email.")
                    } else {
                        NeonAuthResult.Error(json?.optString("error")?.ifBlank { raw } ?: "Password recovery failed (${resp.code}).")
                    }
                }
            } catch (e: Exception) {
                NeonAuthResult.Error(e.localizedMessage ?: "Network error")
            }
        }

    suspend fun fetchCurrentSession(sessionToken: String): Result<Pair<String, Boolean>> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not configured"))
            }
            try {
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/auth")
                    .withNeonHeaders(sessionToken)
                    .get()
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("Session check ${resp.code}"))
                    val json = JSONObject(raw)
                    Result.success(
                        json.optString("role", "farmer").ifBlank { "farmer" } to json.optBoolean("expertVerified", false)
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun signOut(sessionToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isAuthConfigured() || sessionToken.isBlank()) {
            return@withContext Result.success(Unit)
        }
        runCatching {
            val useApiProxy = NeonConfig.isConfigured()
            val url = if (useApiProxy) "${NeonConfig.apiBaseUrl}/api/auth" else "${NeonConfig.authUrl}/sign-out"
            val payload = JSONObject().apply { if (useApiProxy) put("action", "signout") }
            val req = Request.Builder()
                .url(url)
                .withNeonHeaders(sessionToken)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().close()
        }
    }

    suspend fun invokeAiFunction(
        path: String,
        body: JSONObject,
        sessionToken: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon backend is not configured."))
        }
        try {
            val cleanPath = path.trimStart('/')
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/$cleanPath")
                .withNeonHeaders(sessionToken)
                .post(body.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || raw.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Neon function error ${resp.code}: $raw"))
                }
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upsertProfileDocument(
        userId: String,
        sessionToken: String,
        fullName: String,
        email: String,
        country: String,
        county: String,
        townLocation: String,
        farmSizeAcres: Double,
        soilType: String,
        waterAvailability: String,
        farmingBudgetKes: Double,
        cropsCultivated: Set<String>,
        livestockKept: Set<String>,
        farmingObjectives: Set<String>,
        languageCode: String,
        experience: String,
        interests: Set<String>,
        aiConsent: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank() || userId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated with Neon."))
        }
        val data = JSONObject().apply {
            put("user_id", userId)
            put("full_name", fullName)
            put("email", email)
            put("country", country)
            put("county", county)
            put("town_location", townLocation)
            put("farm_size_acres", farmSizeAcres)
            put("soil_type", soilType)
            put("water_availability", waterAvailability)
            put("farming_budget_kes", farmingBudgetKes)
            put("crops_cultivated", JSONArray(cropsCultivated.toList()))
            put("livestock_kept", JSONArray(livestockKept.toList()))
            put("farming_objectives", JSONArray(farmingObjectives.toList()))
            put("preferred_language", languageCode)
            put("experience_level", experience)
            put("farming_interests", JSONArray(interests.toList()))
            put("ai_farm_context_consent", aiConsent)
        }
        createDocument("profiles", sessionToken, data)
    }

    suspend fun createDocument(
        table: String,
        sessionToken: String,
        data: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Neon not authenticated."))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/data?table=$table")
                .withNeonHeaders(sessionToken)
                .post(data.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Save to $table failed (${resp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun patchDocument(
        table: String,
        sessionToken: String,
        data: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Neon not authenticated."))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/data?table=$table")
                .withNeonHeaders(sessionToken)
                .patch(data.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Update on $table failed (${resp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(
        table: String,
        sessionToken: String,
        key: String = "",
        secondary: String = "",
        tertiary: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Neon not authenticated."))
        }
        try {
            val encodedKey = java.net.URLEncoder.encode(key, "UTF-8")
            val encodedSec = java.net.URLEncoder.encode(secondary, "UTF-8")
            val encodedTer = java.net.URLEncoder.encode(tertiary, "UTF-8")
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/data?table=$table&key=$encodedKey&secondary=$encodedSec&tertiary=$encodedTer")
                .withNeonHeaders(sessionToken)
                .delete()
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Delete from $table failed (${resp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listDocuments(
        table: String,
        sessionToken: String?
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/data?table=$table")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("List $table failed (${resp.code})"))
                }
                val rows = JSONObject(raw).optJSONArray("rows") ?: JSONArray()
                Result.success(rows)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPhotoToObjectStorage(
        bucket: String,
        fileName: String,
        bytes: ByteArray,
        sessionToken: String
    ): Result<String> = presignAndUploadFile(
        bucket = bucket,
        fileName = fileName,
        contentType = "image/jpeg",
        fileCategory = "crop_photo",
        bytes = bytes,
        sessionToken = sessionToken
    )

    suspend fun presignAndUploadFile(
        bucket: String,
        fileName: String,
        contentType: String,
        fileCategory: String,
        bytes: ByteArray,
        sessionToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Neon not authenticated."))
        }
        if (bytes.size > 8 * 1024 * 1024) {
            return@withContext Result.failure(IllegalStateException("File exceeds 8 MB limit."))
        }
        try {
            val presignPayload = JSONObject().apply {
                put("bucket", bucket)
                put("fileName", fileName)
                put("contentType", contentType)
                put("sizeBytes", bytes.size)
                put("fileCategory", fileCategory)
            }
            val presignReq = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/storage")
                .withNeonHeaders(sessionToken)
                .post(presignPayload.toString().toRequestBody(jsonMedia))
                .build()
            val (key, uploadUrl) = http.newCall(presignReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Presign failed (${resp.code}): $raw"))
                }
                val json = JSONObject(raw)
                json.optString("key") to json.optString("uploadUrl")
            }
            if (key.isBlank() || uploadUrl.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Empty presigned URL"))
            }
            val putReq = Request.Builder()
                .url(uploadUrl)
                .put(bytes.toRequestBody(contentType.toMediaType()))
                .build()
            http.newCall(putReq).execute().use { putResp ->
                if (putResp.isSuccessful) Result.success(key)
                else Result.failure(IllegalStateException("Object Storage PUT failed (${putResp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchStoredFiles(sessionToken: String): Result<List<StoredFileRemoteDto>> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not authenticated"))
            }
            try {
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/storage?list=1")
                    .withNeonHeaders(sessionToken)
                    .get()
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("Storage list ${resp.code}"))
                    val arr = JSONObject(raw).optJSONArray("files") ?: JSONArray()
                    val list = (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        StoredFileRemoteDto(
                            bucket = o.optString("bucket", "crop-photos"),
                            objectKey = o.optString("object_key"),
                            fileCategory = o.optString("file_category", "crop_photo"),
                            mimeType = o.optString("mime_type", "image/jpeg"),
                            sizeBytes = o.optLong("size_bytes", 0L),
                            processingStatus = o.optString("processing_status", "pending").ifBlank { "pending" },
                            processingNotes = o.optString("processing_notes", "")
                        )
                    }
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deleteStoredFile(bucket: String, key: String, sessionToken: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not authenticated"))
            }
            try {
                val encBucket = java.net.URLEncoder.encode(bucket, "UTF-8")
                val encKey = java.net.URLEncoder.encode(key, "UTF-8")
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/storage?bucket=$encBucket&key=$encKey")
                    .withNeonHeaders(sessionToken)
                    .delete()
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("Delete failed (${resp.code})"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchNotifications(sessionToken: String): Result<List<RemoteNotificationDto>> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not authenticated"))
            }
            try {
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/notifications")
                    .withNeonHeaders(sessionToken)
                    .get()
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("Notifications ${resp.code}"))
                    val arr = JSONObject(raw).optJSONArray("notifications") ?: JSONArray()
                    val items = (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        RemoteNotificationDto(
                            remoteId = o.optString("id"),
                            category = o.optString("category", "general"),
                            title = o.optString("title"),
                            message = o.optString("message"),
                            isRead = o.optBoolean("is_read", false),
                            dedupeKey = o.optString("dedupe_key"),
                            channel = o.optString("channel", "in_app"),
                            createdAtIso = o.optString("created_at")
                        )
                    }
                    Result.success(items)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun patchNotificationAction(sessionToken: String, payload: JSONObject): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not authenticated"))
            }
            try {
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/notifications")
                    .withNeonHeaders(sessionToken)
                    .patch(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("Notification update ${resp.code}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchAdminDashboard(sessionToken: String): Result<AdminDashboardSnapshot> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not authenticated"))
            }
            try {
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/admin")
                    .withNeonHeaders(sessionToken)
                    .get()
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Admin API (${resp.code}): $raw"))
                    }
                    val root = JSONObject(raw)
                    val m = root.optJSONObject("metrics") ?: JSONObject()
                    val usersArr = root.optJSONArray("users") ?: JSONArray()
                    val cronArr = root.optJSONArray("cronRuns") ?: JSONArray()
                    val auditArr = root.optJSONArray("auditLogs") ?: JSONArray()

                    val users = (0 until usersArr.length()).map { i ->
                        val o = usersArr.getJSONObject(i)
                        AdminUserRowDto(
                            userId = o.optString("user_id"),
                            email = o.optString("email"),
                            fullName = o.optString("full_name"),
                            role = o.optString("role", "farmer"),
                            expertVerified = o.optBoolean("expert_verified", false),
                            accountStatus = o.optString("account_status", "active")
                        )
                    }
                    val cronRuns = (0 until cronArr.length()).map { i ->
                        val o = cronArr.getJSONObject(i)
                        AdminCronRowDto(
                            jobName = o.optString("job_name"),
                            periodKey = o.optString("period_key"),
                            status = o.optString("status"),
                            attempts = o.optInt("attempts", 1),
                            errorMessage = o.optString("error_message"),
                            startedAt = o.optString("started_at")
                        )
                    }
                    val auditLogs = (0 until auditArr.length()).map { i ->
                        val o = auditArr.getJSONObject(i)
                        AdminAuditRowDto(
                            actorUserId = o.optString("actor_user_id"),
                            actorRole = o.optString("actor_role"),
                            action = o.optString("action"),
                            resourceTable = o.optString("resource_table"),
                            createdAt = o.optString("created_at")
                        )
                    }

                    val providersArr = root.optJSONArray("providers") ?: JSONArray()
                    val coverageArr = root.optJSONArray("countryCoverage") ?: JSONArray()
                    val deliveriesArr = root.optJSONArray("notificationDeliveries") ?: JSONArray()
                    val missingCredsArr = root.optJSONArray("missingCredentials") ?: JSONArray()

                    val providers = (0 until providersArr.length()).map { i ->
                        val o = providersArr.getJSONObject(i)
                        AdminProviderDto(
                            providerKey = o.optString("provider_key"),
                            displayName = o.optString("display_name"),
                            category = o.optString("category"),
                            enabled = o.optBoolean("enabled", true),
                            requiresSecret = o.optBoolean("requires_secret", false),
                            envKey = o.optString("env_key"),
                            lastSyncAt = o.optString("last_sync_at"),
                            lastStatus = o.optString("last_status", "idle"),
                            freshnessMinutes = o.optInt("freshness_minutes", 60)
                        )
                    }
                    val coverage = (0 until coverageArr.length()).map { i ->
                        val o = coverageArr.getJSONObject(i)
                        CountryCoverageDto(
                            country = o.optString("country", "Unspecified"),
                            farmsCount = o.optInt("farms_count", 0)
                        )
                    }
                    val deliveries = (0 until deliveriesArr.length()).map { i ->
                        val o = deliveriesArr.getJSONObject(i)
                        NotificationDeliveryDto(
                            deliveryStatus = o.optString("delivery_status", "sent"),
                            total = o.optInt("total", 0)
                        )
                    }
                    val missingCreds = (0 until missingCredsArr.length()).map { i ->
                        val o = missingCredsArr.getJSONObject(i)
                        MissingCredentialDto(
                            key = o.optString("key"),
                            purpose = o.optString("purpose")
                        )
                    }

                    val cropReportsArr = root.optJSONArray("cropHealthReports") ?: JSONArray()
                    val livestockReportsArr = root.optJSONArray("livestockHealthReports") ?: JSONArray()
                    val pendingKbArr = root.optJSONArray("pendingHealthKnowledge") ?: JSONArray()
                    val expertReviewsArr = root.optJSONArray("expertReviews") ?: JSONArray()
                    val healthFeedbackArr = root.optJSONArray("healthFeedback") ?: JSONArray()
                    val repeatedFailuresArr = root.optJSONArray("repeatedAiFailures") ?: JSONArray()

                    val cropHealthReports = (0 until cropReportsArr.length()).map { i ->
                        val o = cropReportsArr.getJSONObject(i)
                        AdminHealthReportDto(
                            id = o.optString("id"),
                            userId = o.optString("user_id"),
                            targetType = "crop_health_report",
                            title = o.optString("crop_name", "Crop"),
                            subtitle = o.optString("growth_stage", "Vegetative"),
                            assessmentSource = o.optString("assessment_source", "ai_preliminary"),
                            status = o.optString("status", "under_observation"),
                            expertReviewNotes = o.optString("expert_review_notes"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val livestockHealthReports = (0 until livestockReportsArr.length()).map { i ->
                        val o = livestockReportsArr.getJSONObject(i)
                        AdminHealthReportDto(
                            id = o.optString("id"),
                            userId = o.optString("user_id"),
                            targetType = "livestock_health_report",
                            title = "${o.optString("species")} (${o.optString("animal_or_group_label")})",
                            subtitle = o.optString("urgency_category", "Arrange professional assessment"),
                            assessmentSource = o.optString("assessment_source", "ai_preliminary"),
                            status = o.optString("status", "under_observation"),
                            expertReviewNotes = o.optString("expert_review_notes"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val pendingHealthKb = (0 until pendingKbArr.length()).map { i ->
                        val o = pendingKbArr.getJSONObject(i)
                        AdminPendingHealthKbDto(
                            id = o.optString("id"),
                            slug = o.optString("slug"),
                            title = o.optString("title"),
                            category = o.optString("category"),
                            referenceSources = o.optString("reference_sources"),
                            verificationStatus = o.optString("verification_status", "pending_review"),
                            lastReviewedDate = o.optString("last_reviewed_date"),
                            kind = o.optString("kind", "disease")
                        )
                    }
                    val expertReviews = (0 until expertReviewsArr.length()).map { i ->
                        val o = expertReviewsArr.getJSONObject(i)
                        AdminExpertReviewDto(
                            id = o.optString("id"),
                            targetType = o.optString("target_type"),
                            targetId = o.optString("target_id"),
                            requestedByUserId = o.optString("requested_by_user_id"),
                            status = o.optString("status", "pending"),
                            reviewerNotes = o.optString("reviewer_notes"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val healthFeedback = (0 until healthFeedbackArr.length()).map { i ->
                        val o = healthFeedbackArr.getJSONObject(i)
                        AdminHealthFeedbackDto(
                            id = o.optString("id"),
                            targetType = o.optString("target_type"),
                            targetId = o.optString("target_id"),
                            rating = o.optInt("rating", 5),
                            helpful = o.optBoolean("helpful", true),
                            reportedFailure = o.optBoolean("reported_failure", false),
                            feedbackNotes = o.optString("feedback_notes"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val repeatedAiFailures = (0 until repeatedFailuresArr.length()).map { i ->
                        val o = repeatedFailuresArr.getJSONObject(i)
                        AdminAiFailureDto(
                            action = o.optString("action"),
                            failCount = o.optInt("fail_count", 0)
                        )
                    }

                    val mktStatsJson = root.optJSONObject("marketplaceStats") ?: JSONObject()
                    val mktStats = AdminMarketplaceStatsDto(
                        approvedListings = mktStatsJson.optInt("approved_listings", 0),
                        pendingListings = mktStatsJson.optInt("pending_listings", 0),
                        openBuyerRequests = mktStatsJson.optInt("open_buyer_requests", 0),
                        verifiedSuppliers = mktStatsJson.optInt("verified_suppliers", 0),
                        totalOrders = mktStatsJson.optInt("total_orders", 0)
                    )
                    val mktListingsArr = root.optJSONArray("marketplaceListingsQueue") ?: JSONArray()
                    val mktListingsQueue = (0 until mktListingsArr.length()).map { i ->
                        val o = mktListingsArr.getJSONObject(i)
                        AdminMarketplaceListingDto(
                            id = o.optString("id"),
                            sellerId = o.optString("seller_id"),
                            sellerDisplayName = o.optString("seller_display_name"),
                            title = o.optString("title"),
                            category = o.optString("category"),
                            askingPrice = o.optDouble("asking_price", 0.0),
                            currency = o.optString("currency", "KES"),
                            country = o.optString("country"),
                            region = o.optString("region"),
                            moderationStatus = o.optString("moderation_status", "pending_review"),
                            verificationStatus = o.optString("verification_status", "Unverified"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val supAppsArr = root.optJSONArray("supplierApplications") ?: JSONArray()
                    val supplierApplications = (0 until supAppsArr.length()).map { i ->
                        val o = supAppsArr.getJSONObject(i)
                        AdminSupplierAppDto(
                            id = o.optString("id"),
                            supplierId = o.optString("supplier_id"),
                            userId = o.optString("user_id"),
                            businessName = o.optString("business_name"),
                            country = o.optString("country"),
                            region = o.optString("region"),
                            registrationRef = o.optString("business_registration_ref"),
                            supportingNotes = o.optString("supporting_notes"),
                            status = o.optString("status", "Pending review"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val mktReportsArr = root.optJSONArray("marketplaceReports") ?: JSONArray()
                    val marketplaceReports = (0 until mktReportsArr.length()).map { i ->
                        val o = mktReportsArr.getJSONObject(i)
                        AdminMarketplaceReportDto(
                            id = o.optString("id"),
                            reporterId = o.optString("reporter_id"),
                            targetType = o.optString("target_type"),
                            targetId = o.optString("target_id"),
                            reason = o.optString("reason"),
                            details = o.optString("details"),
                            status = o.optString("status", "Pending review"),
                            createdAt = o.optString("created_at")
                        )
                    }
                    val mktPricesArr = root.optJSONArray("marketplacePendingPrices") ?: JSONArray()
                    val marketplacePendingPrices = (0 until mktPricesArr.length()).map { i ->
                        val o = mktPricesArr.getJSONObject(i)
                        AdminMarketPricePendingDto(
                            id = o.optString("id"),
                            product = o.optString("product"),
                            country = o.optString("country"),
                            region = o.optString("region"),
                            marketName = o.optString("market_name"),
                            wholesalePrice = o.optDouble("wholesale_price", 0.0),
                            retailPrice = o.optDouble("retail_price", 0.0),
                            currency = o.optString("currency", "KES"),
                            unit = o.optString("unit", "kg"),
                            observedDate = o.optString("observed_date"),
                            verificationStatus = o.optString("verification_status", "community_submitted_unverified")
                        )
                    }

                    val acadStatsJson = root.optJSONObject("academyStats") ?: JSONObject()
                    val acadStats = AdminAcademyStatsDto(
                        publishedCourses = acadStatsJson.optInt("published_courses", 0),
                        pendingLessons = acadStatsJson.optInt("pending_lessons", 0),
                        enrollments = acadStatsJson.optInt("enrollments", 0),
                        certificatesIssued = acadStatsJson.optInt("certificates_issued", 0),
                        flaggedDiscussions = acadStatsJson.optInt("flagged_discussions", 0)
                    )

                    Result.success(
                        AdminDashboardSnapshot(
                            totalUsers = m.optInt("total_users", 0),
                            activeFarmers = m.optInt("active_farmers", 0),
                            totalFarms = m.optInt("total_farms", 0),
                            activeCrops = m.optInt("active_crops", 0),
                            livestockGroups = m.optInt("livestock_groups", 0),
                            livestockHeads = m.optInt("livestock_heads", 0),
                            knowledgeArticles = m.optInt("knowledge_articles", 0),
                            staleArticles = m.optInt("stale_articles", 0),
                            aiRequests30d = m.optInt("ai_requests_30d", 0),
                            failedOps24h = m.optInt("failed_ops_24h", 0),
                            storageBytes = m.optLong("storage_bytes", 0L),
                            storedFilesCount = m.optInt("stored_files_count", 0),
                            communityPosts = m.optInt("community_posts", 0),
                            marketEntries = m.optInt("market_entries", 0),
                            activeWeatherAlerts = m.optInt("active_weather_alerts", 0),
                            cropHealthReportsCount = m.optInt("crop_health_reports_count", 0),
                            livestockHealthReportsCount = m.optInt("livestock_health_reports_count", 0),
                            pendingExpertReviewsCount = m.optInt("pending_expert_reviews", 0),
                            users = users,
                            cronRuns = cronRuns,
                            auditLogs = auditLogs,
                            providers = providers,
                            countryCoverage = coverage,
                            notificationDeliveries = deliveries,
                            missingCredentials = missingCreds,
                            cropHealthReports = cropHealthReports,
                            livestockHealthReports = livestockHealthReports,
                            pendingHealthKnowledge = pendingHealthKb,
                            expertReviews = expertReviews,
                            healthFeedback = healthFeedback,
                            repeatedAiFailures = repeatedAiFailures,
                            marketplaceStats = mktStats,
                            marketplaceListingsQueue = mktListingsQueue,
                            supplierApplications = supplierApplications,
                            marketplaceReports = marketplaceReports,
                            marketplacePendingPrices = marketplacePendingPrices,
                            academyStats = acadStats
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun postAdminAction(sessionToken: String, payload: JSONObject): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Not authenticated"))
            }
            try {
                val req = Request.Builder()
                    .url("${NeonConfig.apiBaseUrl}/api/admin")
                    .withNeonHeaders(sessionToken)
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("Admin action failed (${resp.code}): $raw"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchRealtimeEvents(
        sinceId: Long = 0L,
        sessionToken: String? = null
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/realtime?sinceId=$sinceId")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Realtime feed failed (${resp.code})"))
                }
                val events = JSONObject(raw).optJSONArray("events") ?: JSONArray()
                Result.success(events)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLiveMarketFeed(
        country: String = "",
        refresh: Boolean = true,
        sessionToken: String? = null
    ): Result<MarketFeedSyncResult> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val encCountry = java.net.URLEncoder.encode(country, "UTF-8")
            val refreshFlag = if (refresh) "1" else "0"
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/markets?country=$encCountry&refresh=$refreshFlag")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Markets feed error (${resp.code})"))
                }
                val root = JSONObject(raw)
                Result.success(
                    MarketFeedSyncResult(
                        providerEnabled = root.optBoolean("providerEnabled", true),
                        liveFeedReachable = root.optBoolean("liveFeedReachable", false),
                        liveFeedNote = root.optString("liveFeedNote", "Market feed synchronized."),
                        rows = root.optJSONArray("rows") ?: JSONArray()
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRemoteWeather(
        region: String,
        country: String,
        lat: Double?,
        lon: Double?,
        sessionToken: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val encRegion = java.net.URLEncoder.encode(region, "UTF-8")
            val encCountry = java.net.URLEncoder.encode(country, "UTF-8")
            val coordPart = if (lat != null && lon != null) "&lat=$lat&lon=$lon" else ""
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/weather?region=$encRegion&country=$encCountry$coordPart")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("Remote weather ${resp.code}"))
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRemoteIntelligence(
        payload: JSONObject,
        sessionToken: String? = null
    ): Result<JSONObject> = invokeAiFunction("api/intelligence", payload, sessionToken)

    suspend fun fetchHealthCentre(
        sessionToken: String? = null,
        scope: String = "all"
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/health-centre?scope=$scope")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("Health centre ${resp.code}"))
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postHealthCentre(
        sessionToken: String,
        payload: JSONObject
    ): Result<JSONObject> = invokeAiFunction("api/health-centre", payload, sessionToken)

    suspend fun patchHealthCentre(
        sessionToken: String,
        payload: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/health-centre")
                .withNeonHeaders(sessionToken)
                .patch(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Health centre patch ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun patchLivestockHealth(
        sessionToken: String,
        payload: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/livestock-health")
                .withNeonHeaders(sessionToken)
                .patch(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Livestock patch ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchFarmManagementEntity(
        entity: String,
        sessionToken: String
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Neon not authenticated"))
        }
        try {
            val enc = java.net.URLEncoder.encode(entity, "UTF-8")
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/farm-management?entity=$enc")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("Farm mgmt GET $entity ${resp.code}"))
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postFarmManagementEntity(
        entity: String,
        sessionToken: String,
        payload: JSONObject
    ): Result<JSONObject> = invokeAiFunction(
        path = "api/farm-management",
        body = JSONObject(payload.toString()).put("entity", entity),
        sessionToken = sessionToken
    )

    suspend fun fetchMarketplace(
        scope: String = "home",
        queryParams: Map<String, String> = emptyMap(),
        sessionToken: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val sb = StringBuilder("${NeonConfig.apiBaseUrl}/api/marketplace?scope=")
                .append(java.net.URLEncoder.encode(scope, "UTF-8"))
            queryParams.forEach { (k, v) ->
                if (v.isNotBlank()) {
                    sb.append('&').append(java.net.URLEncoder.encode(k, "UTF-8"))
                        .append('=').append(java.net.URLEncoder.encode(v, "UTF-8"))
                }
            }
            val req = Request.Builder()
                .url(sb.toString())
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Marketplace GET $scope (${resp.code})"))
                }
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postMarketplace(
        sessionToken: String,
        payload: JSONObject
    ): Result<JSONObject> = invokeAiFunction("api/marketplace", payload, sessionToken)

    suspend fun deleteMarketplace(
        entity: String,
        id: String,
        sessionToken: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        try {
            val encEntity = java.net.URLEncoder.encode(entity, "UTF-8")
            val encId = java.net.URLEncoder.encode(id, "UTF-8")
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/marketplace?entity=$encEntity&id=$encId")
                .withNeonHeaders(sessionToken)
                .delete()
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Marketplace delete (${resp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMarketplaceCommerce(sessionToken: String): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/marketplace-commerce")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Commerce GET (${resp.code})"))
                }
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postMarketplaceCommerce(
        sessionToken: String,
        payload: JSONObject
    ): Result<JSONObject> = invokeAiFunction("api/marketplace-commerce", payload, sessionToken)

    suspend fun requestMarketplaceAiAssist(
        task: String,
        contextText: String,
        sessionToken: String?
    ): Result<JSONObject> {
        if (!NeonConfig.isConfigured() || sessionToken.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Offline or unauthenticated"))
        }
        return postMarketplaceCommerce(
            sessionToken,
            JSONObject()
                .put("action", "ai_assist")
                .put("task", task)
                .put("contextText", contextText)
        )
    }

    suspend fun fetchAcademy(
        scope: String = "home",
        queryParams: Map<String, String> = emptyMap(),
        sessionToken: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Neon is not configured."))
        }
        try {
            val sb = StringBuilder("${NeonConfig.apiBaseUrl}/api/academy?scope=")
                .append(java.net.URLEncoder.encode(scope, "UTF-8"))
            queryParams.forEach { (k, v) ->
                if (v.isNotBlank()) {
                    sb.append('&').append(java.net.URLEncoder.encode(k, "UTF-8"))
                        .append('=').append(java.net.URLEncoder.encode(v, "UTF-8"))
                }
            }
            val req = Request.Builder()
                .url(sb.toString())
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Academy GET $scope (${resp.code})"))
                }
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postAcademy(
        sessionToken: String,
        payload: JSONObject
    ): Result<JSONObject> = invokeAiFunction("api/academy", payload, sessionToken)

    suspend fun postAcademyQuizTutor(
        payload: JSONObject,
        sessionToken: String? = null
    ): Result<JSONObject> = invokeAiFunction("api/academy-quiz-tutor", payload, sessionToken)

    suspend fun verifyAcademyCertificate(certRef: String): Result<JSONObject> =
        fetchAcademy(scope = "verify", queryParams = mapOf("ref" to certRef), sessionToken = null)

    suspend fun fetchAcademyAdmin(sessionToken: String): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        try {
            val req = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/academy-admin")
                .withNeonHeaders(sessionToken)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Academy Admin GET (${resp.code})"))
                }
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postAcademyAdmin(
        sessionToken: String,
        payload: JSONObject
    ): Result<JSONObject> = invokeAiFunction("api/academy-admin", payload, sessionToken)
}

