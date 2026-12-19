package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "agrismart_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    SWAHILI("sw", "Kiswahili"),
    FRENCH("fr", "Français"),
    SPANISH("es", "Español"),
    PORTUGUESE("pt", "Português"),
    ARABIC("ar", "العربية"),
    HINDI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class CurrencyOption(val code: String, val rateFromKes: Double) {
    KES("KES", 1.0),
    USD("USD", 0.0077),
    EUR("EUR", 0.0071),
    GBP("GBP", 0.0061),
    INR("INR", 0.64),
    BRL("BRL", 0.039),
    NGN("NGN", 11.8),
    AUD("AUD", 0.0118),
    UGX("UGX", 28.5),
    TZS("TZS", 20.5),
    RWF("RWF", 10.6)
}

data class FarmerProfile(
    val fullName: String = "Grace Muthoni",
    val email: String = "farmer@agrismart.local",
    val farmName: String = "Green Valley Shamba",
    val country: String = "Kenya",
    val region: String = "Nakuru",
    val townLocation: String = "Njoro",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val elevationM: Double? = null,
    val farmingSystem: String = "Mixed Smallholder",
    val soilType: String = "Red Volcanic Loam",
    val waterAvailability: String = "Seasonal Rain + Tank",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val currency: CurrencyOption = CurrencyOption.KES,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val experienceLevel: String = "Intermediate",
    val farmSizeAcres: Double = 2.5,
    val farmingBudgetKes: Double = 50_000.0,
    val cropsCultivated: Set<String> = setOf("Maize", "Beans", "Tomatoes"),
    val livestockKept: Set<String> = setOf("Poultry"),
    val farmingObjectives: Set<String> = setOf("Household Food", "Commercial Profit"),
    val interests: Set<String> = setOf("Crop farming", "Vegetable farming", "Poultry"),
    val isAdminRole: Boolean = false,
    val userRole: String = "farmer",
    val expertVerified: Boolean = false,
    val notifInApp: Boolean = true,
    val notifEmail: Boolean = false,
    val notifPush: Boolean = true,
    val notifWeather: Boolean = true,
    val academyRemindersEnabled: Boolean = true,
    val academyNewCoursesEnabled: Boolean = true,
    val aiFarmContextConsent: Boolean = true,
    val neonUserId: String = "",
    val neonSessionToken: String = "",
    val isOnboarded: Boolean = true,
    val pinnedModules: Set<String> = DEFAULT_PINNED_MODULES,
    val completedRemedyChecks: Set<String> = emptySet()
) {
    companion object {
        val DEFAULT_PINNED_MODULES: Set<String> = setOf("ai_assistant", "disease_id", "planner", "marketplace")
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val FARM_NAME = stringPreferencesKey("farm_name")
        val COUNTRY = stringPreferencesKey("country")
        val REGION = stringPreferencesKey("region")
        val TOWN_LOCATION = stringPreferencesKey("town_location")
        val LATITUDE = doublePreferencesKey("farm_latitude")
        val LONGITUDE = doublePreferencesKey("farm_longitude")
        val ELEVATION_M = doublePreferencesKey("farm_elevation_m")
        val FARMING_SYSTEM = stringPreferencesKey("farming_system")
        val SOIL_TYPE = stringPreferencesKey("soil_type")
        val WATER_AVAIL = stringPreferencesKey("water_avail")
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val EXPERIENCE = stringPreferencesKey("experience")
        val FARM_SIZE = doublePreferencesKey("farm_size")
        val FARMING_BUDGET = doublePreferencesKey("farming_budget_kes")
        val CROPS_CULTIVATED = stringSetPreferencesKey("crops_cultivated")
        val LIVESTOCK_KEPT = stringSetPreferencesKey("livestock_kept")
        val FARMING_OBJECTIVES = stringSetPreferencesKey("farming_objectives")
        val INTERESTS = stringSetPreferencesKey("interests")
        val IS_ADMIN = booleanPreferencesKey("is_admin")
        val USER_ROLE = stringPreferencesKey("user_role")
        val EXPERT_VERIFIED = booleanPreferencesKey("expert_verified")
        val NOTIF_IN_APP = booleanPreferencesKey("notif_in_app")
        val NOTIF_EMAIL = booleanPreferencesKey("notif_email")
        val NOTIF_PUSH = booleanPreferencesKey("notif_push")
        val NOTIF_WEATHER = booleanPreferencesKey("notif_weather")
        val NOTIF_ACADEMY_REMINDERS = booleanPreferencesKey("notif_academy_reminders")
        val NOTIF_ACADEMY_NEW_COURSES = booleanPreferencesKey("notif_academy_new_courses")
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val NEON_UID = stringPreferencesKey("neon_uid")
        val NEON_SESSION = stringPreferencesKey("neon_session")
        val IS_ONBOARDED = booleanPreferencesKey("is_onboarded")
        val PINNED_MODULES = stringSetPreferencesKey("pinned_modules")
        val COMPLETED_REMEDY_CHECKS = stringSetPreferencesKey("completed_remedy_checks")
    }

    val profileFlow: Flow<FarmerProfile> = context.dataStore.data.map { prefs ->
        FarmerProfile(
            fullName = prefs[Keys.FULL_NAME] ?: "Grace Muthoni",
            email = prefs[Keys.EMAIL] ?: "farmer@agrismart.local",
            farmName = prefs[Keys.FARM_NAME] ?: "Green Valley Shamba",
            country = prefs[Keys.COUNTRY] ?: "Kenya",
            region = prefs[Keys.REGION] ?: "Nakuru",
            townLocation = prefs[Keys.TOWN_LOCATION] ?: "Njoro",
            latitude = prefs[Keys.LATITUDE],
            longitude = prefs[Keys.LONGITUDE],
            elevationM = prefs[Keys.ELEVATION_M],
            farmingSystem = prefs[Keys.FARMING_SYSTEM] ?: "Mixed Smallholder",
            soilType = prefs[Keys.SOIL_TYPE] ?: "Red Volcanic Loam",
            waterAvailability = prefs[Keys.WATER_AVAIL] ?: "Seasonal Rain + Tank",
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            currency = CurrencyOption.entries.firstOrNull { it.code == prefs[Keys.CURRENCY] } ?: CurrencyOption.KES,
            themeMode = when (prefs[Keys.THEME_MODE]) {
                "LIGHT" -> ThemeMode.LIGHT
                "DARK" -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            },
            experienceLevel = prefs[Keys.EXPERIENCE] ?: "Intermediate",
            farmSizeAcres = prefs[Keys.FARM_SIZE] ?: 2.5,
            farmingBudgetKes = prefs[Keys.FARMING_BUDGET] ?: 50_000.0,
            cropsCultivated = prefs[Keys.CROPS_CULTIVATED] ?: setOf("Maize", "Beans", "Tomatoes"),
            livestockKept = prefs[Keys.LIVESTOCK_KEPT] ?: setOf("Poultry"),
            farmingObjectives = prefs[Keys.FARMING_OBJECTIVES] ?: setOf("Household Food", "Commercial Profit"),
            interests = prefs[Keys.INTERESTS] ?: setOf("Crop farming", "Vegetable farming", "Poultry"),
            isAdminRole = prefs[Keys.IS_ADMIN] ?: false,
            userRole = prefs[Keys.USER_ROLE] ?: "farmer",
            expertVerified = prefs[Keys.EXPERT_VERIFIED] ?: false,
            notifInApp = prefs[Keys.NOTIF_IN_APP] ?: true,
            notifEmail = prefs[Keys.NOTIF_EMAIL] ?: false,
            notifPush = prefs[Keys.NOTIF_PUSH] ?: true,
            notifWeather = prefs[Keys.NOTIF_WEATHER] ?: true,
            academyRemindersEnabled = prefs[Keys.NOTIF_ACADEMY_REMINDERS] ?: true,
            academyNewCoursesEnabled = prefs[Keys.NOTIF_ACADEMY_NEW_COURSES] ?: true,
            aiFarmContextConsent = prefs[Keys.AI_CONSENT] ?: true,
            neonUserId = prefs[Keys.NEON_UID] ?: "",
            neonSessionToken = prefs[Keys.NEON_SESSION] ?: "",
            isOnboarded = prefs[Keys.IS_ONBOARDED] ?: true,
            pinnedModules = prefs[Keys.PINNED_MODULES] ?: FarmerProfile.DEFAULT_PINNED_MODULES,
            completedRemedyChecks = prefs[Keys.COMPLETED_REMEDY_CHECKS] ?: emptySet()
        )
    }

    suspend fun updateProfile(profile: FarmerProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = profile.fullName
            prefs[Keys.EMAIL] = profile.email
            prefs[Keys.FARM_NAME] = profile.farmName
            prefs[Keys.COUNTRY] = profile.country
            prefs[Keys.REGION] = profile.region
            prefs[Keys.TOWN_LOCATION] = profile.townLocation
            if (profile.latitude != null) prefs[Keys.LATITUDE] = profile.latitude else prefs.remove(Keys.LATITUDE)
            if (profile.longitude != null) prefs[Keys.LONGITUDE] = profile.longitude else prefs.remove(Keys.LONGITUDE)
            if (profile.elevationM != null) prefs[Keys.ELEVATION_M] = profile.elevationM else prefs.remove(Keys.ELEVATION_M)
            prefs[Keys.FARMING_SYSTEM] = profile.farmingSystem
            prefs[Keys.SOIL_TYPE] = profile.soilType
            prefs[Keys.WATER_AVAIL] = profile.waterAvailability
            prefs[Keys.LANGUAGE] = profile.language.code
            prefs[Keys.CURRENCY] = profile.currency.code
            prefs[Keys.THEME_MODE] = profile.themeMode.name
            prefs[Keys.EXPERIENCE] = profile.experienceLevel
            prefs[Keys.FARM_SIZE] = profile.farmSizeAcres
            prefs[Keys.FARMING_BUDGET] = profile.farmingBudgetKes
            prefs[Keys.CROPS_CULTIVATED] = profile.cropsCultivated
            prefs[Keys.LIVESTOCK_KEPT] = profile.livestockKept
            prefs[Keys.FARMING_OBJECTIVES] = profile.farmingObjectives
            prefs[Keys.INTERESTS] = profile.interests
            prefs[Keys.IS_ADMIN] = profile.isAdminRole
            prefs[Keys.USER_ROLE] = profile.userRole
            prefs[Keys.EXPERT_VERIFIED] = profile.expertVerified
            prefs[Keys.NOTIF_IN_APP] = profile.notifInApp
            prefs[Keys.NOTIF_EMAIL] = profile.notifEmail
            prefs[Keys.NOTIF_PUSH] = profile.notifPush
            prefs[Keys.NOTIF_WEATHER] = profile.notifWeather
            prefs[Keys.AI_CONSENT] = profile.aiFarmContextConsent
            prefs[Keys.NEON_UID] = profile.neonUserId
            prefs[Keys.NEON_SESSION] = profile.neonSessionToken
            prefs[Keys.IS_ONBOARDED] = profile.isOnboarded
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setCurrency(currency: CurrencyOption) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setRegion(region: String) {
        context.dataStore.edit { it[Keys.REGION] = region }
    }

    suspend fun setAdminRole(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_ADMIN] = enabled }
    }

    suspend fun setAiConsent(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AI_CONSENT] = enabled }
    }

    suspend fun setNotificationPrefs(
        inApp: Boolean,
        email: Boolean,
        push: Boolean,
        weather: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.NOTIF_IN_APP] = inApp
            it[Keys.NOTIF_EMAIL] = email
            it[Keys.NOTIF_PUSH] = push
            it[Keys.NOTIF_WEATHER] = weather
        }
    }

    suspend fun setAcademyNotificationPrefs(
        reminders: Boolean,
        newCourses: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.NOTIF_ACADEMY_REMINDERS] = reminders
            it[Keys.NOTIF_ACADEMY_NEW_COURSES] = newCourses
        }
    }

    suspend fun setPinnedModules(routes: Set<String>) {
        context.dataStore.edit {
            it[Keys.PINNED_MODULES] = routes
        }
    }

    suspend fun setCompletedRemedyChecks(keys: Set<String>) {
        context.dataStore.edit {
            it[Keys.COMPLETED_REMEDY_CHECKS] = keys
        }
    }

    suspend fun setNeonSession(
        userId: String,
        email: String,
        sessionToken: String,
        role: String = "farmer",
        expertVerified: Boolean = false
    ) {
        context.dataStore.edit {
            it[Keys.NEON_UID] = userId
            it[Keys.EMAIL] = email
            it[Keys.NEON_SESSION] = sessionToken
            it[Keys.USER_ROLE] = role
            it[Keys.EXPERT_VERIFIED] = expertVerified
            if (role == "administrator" || role == "content_editor") {
                it[Keys.IS_ADMIN] = true
            }
        }
    }

    suspend fun clearNeonSession() {
        context.dataStore.edit {
            it[Keys.NEON_UID] = ""
            it[Keys.NEON_SESSION] = ""
            it[Keys.USER_ROLE] = "farmer"
            it[Keys.EXPERT_VERIFIED] = false
        }
    }
}
