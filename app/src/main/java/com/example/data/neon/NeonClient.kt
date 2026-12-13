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
    val projectId: String = BuildConfig.NEON_PROJECT_ID.trim().ifBlank { "bold-night-95911139" }
    val branch: String = BuildConfig.NEON_BRANCH.trim().ifBlank { "production" }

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
    data class Success(val userId: String, val email: String, val sessionToken: String) : NeonAuthResult
    data class Message(val info: String) : NeonAuthResult
    data class Error(val reason: String) : NeonAuthResult
}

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
                    if (uid.isNotBlank() && token.isNotBlank()) {
                        NeonAuthResult.Success(uid, email, token)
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
                    if (uid.isNotBlank() && token.isNotBlank()) {
                        NeonAuthResult.Success(uid, email, token)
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
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!NeonConfig.isConfigured() || sessionToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Neon not authenticated."))
        }
        try {
            val presignPayload = JSONObject().apply {
                put("bucket", bucket)
                put("fileName", fileName)
                put("contentType", "image/jpeg")
            }
            val presignReq = Request.Builder()
                .url("${NeonConfig.apiBaseUrl}/api/storage")
                .withNeonHeaders(sessionToken)
                .post(presignPayload.toString().toRequestBody(jsonMedia))
                .build()
            val (key, uploadUrl) = http.newCall(presignReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Presign failed (${resp.code})"))
                }
                val json = JSONObject(raw)
                json.optString("key") to json.optString("uploadUrl")
            }
            if (key.isBlank() || uploadUrl.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Empty presigned URL"))
            }
            val putReq = Request.Builder()
                .url(uploadUrl)
                .put(bytes.toRequestBody("image/jpeg".toMediaType()))
                .build()
            http.newCall(putReq).execute().use { putResp ->
                if (putResp.isSuccessful) Result.success(key)
                else Result.failure(IllegalStateException("Object Storage PUT failed (${putResp.code})"))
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
}
