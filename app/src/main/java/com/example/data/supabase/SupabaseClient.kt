package com.example.data.supabase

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

object SupabaseConfig {
    val url: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun isConfigured(): Boolean {
        return url.startsWith("https://") &&
            !url.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotBlank() &&
            !anonKey.contains("YOUR_SUPABASE")
    }
}

sealed interface SupabaseAuthResult {
    data class Success(val userId: String, val email: String, val accessToken: String) : SupabaseAuthResult
    data class Message(val info: String) : SupabaseAuthResult
    data class Error(val reason: String) : SupabaseAuthResult
}

class SupabaseClientService {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun signUp(email: String, password: String, fullName: String): SupabaseAuthResult =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured()) {
                return@withContext SupabaseAuthResult.Error(
                    "Supabase credentials missing. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("email", email)
                    put("password", password)
                    put("data", JSONObject().put("full_name", fullName))
                }
                val req = Request.Builder()
                    .url("${SupabaseConfig.url}/auth/v1/signup")
                    .addHeader("apikey", SupabaseConfig.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    if (!resp.isSuccessful) {
                        return@withContext SupabaseAuthResult.Error(
                            json?.optString("msg")?.ifBlank { bodyStr } ?: "Sign up failed (${resp.code})"
                        )
                    }
                    val token = json?.optString("access_token").orEmpty()
                    val uid = json?.optJSONObject("user")?.optString("id").orEmpty()
                    if (token.isNotBlank() && uid.isNotBlank()) {
                        SupabaseAuthResult.Success(uid, email, token)
                    } else {
                        SupabaseAuthResult.Message("Account created. Check $email to verify your address before logging in.")
                    }
                }
            } catch (e: Exception) {
                SupabaseAuthResult.Error(e.localizedMessage ?: "Network error during sign up")
            }
        }

    suspend fun signIn(email: String, password: String): SupabaseAuthResult =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured()) {
                return@withContext SupabaseAuthResult.Error(
                    "Supabase credentials missing. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("email", email)
                    put("password", password)
                }
                val req = Request.Builder()
                    .url("${SupabaseConfig.url}/auth/v1/token?grant_type=password")
                    .addHeader("apikey", SupabaseConfig.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    if (!resp.isSuccessful) {
                        return@withContext SupabaseAuthResult.Error(
                            json?.optString("error_description")?.ifBlank { bodyStr } ?: "Login failed (${resp.code})"
                        )
                    }
                    val token = json?.optString("access_token").orEmpty()
                    val uid = json?.optJSONObject("user")?.optString("id").orEmpty()
                    if (token.isNotBlank() && uid.isNotBlank()) {
                        SupabaseAuthResult.Success(uid, email, token)
                    } else {
                        SupabaseAuthResult.Error("Incomplete session returned by Supabase.")
                    }
                }
            } catch (e: Exception) {
                SupabaseAuthResult.Error(e.localizedMessage ?: "Network error during login")
            }
        }

    suspend fun sendPasswordRecovery(email: String): SupabaseAuthResult =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured()) {
                return@withContext SupabaseAuthResult.Error(
                    "Supabase credentials missing. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
                )
            }
            try {
                val payload = JSONObject().put("email", email)
                val req = Request.Builder()
                    .url("${SupabaseConfig.url}/auth/v1/recover")
                    .addHeader("apikey", SupabaseConfig.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        SupabaseAuthResult.Message("Password reset instructions sent to $email.")
                    } else {
                        SupabaseAuthResult.Error("Password recovery failed (${resp.code}).")
                    }
                }
            } catch (e: Exception) {
                SupabaseAuthResult.Error(e.localizedMessage ?: "Network error")
            }
        }

    suspend fun invokeEdgeFunction(
        functionName: String,
        body: JSONObject,
        accessToken: String? = null
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        }
        try {
            val authBearer = if (!accessToken.isNullOrBlank()) accessToken else SupabaseConfig.anonKey
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/functions/v1/$functionName")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $authBearer")
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Edge function error ${resp.code}: $raw"))
                }
                Result.success(JSONObject(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upsertProfileRow(
        userId: String,
        accessToken: String,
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
        if (!SupabaseConfig.isConfigured() || accessToken.isBlank() || userId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated with Supabase."))
        }
        try {
            val payload = JSONObject().apply {
                put("id", userId)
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
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/rest/v1/profiles")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Profile sync failed (${resp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun insertTableRow(
        tableName: String,
        accessToken: String,
        payload: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured() || accessToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Supabase not authenticated."))
        }
        try {
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/rest/v1/$tableName")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Prefer", "return=minimal")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Insert into $tableName failed (${resp.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchTableRows(
        tableName: String,
        accessToken: String?,
        query: String = "select=*&limit=25"
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        }
        try {
            val bearer = if (!accessToken.isNullOrBlank()) accessToken else SupabaseConfig.anonKey
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/rest/v1/$tableName?$query")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $bearer")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Fetch $tableName failed (${resp.code})"))
                }
                Result.success(JSONArray(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
