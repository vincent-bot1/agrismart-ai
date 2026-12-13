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
    SWAHILI("sw", "Kiswahili")
}

enum class CurrencyOption(val code: String, val rateFromKes: Double) {
    KES("KES", 1.0),
    USD("USD", 0.0077),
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
    val aiFarmContextConsent: Boolean = true,
    val supabaseUserId: String = "",
    val supabaseAccessToken: String = "",
    val isOnboarded: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val FARM_NAME = stringPreferencesKey("farm_name")
        val COUNTRY = stringPreferencesKey("country")
        val REGION = stringPreferencesKey("region")
        val TOWN_LOCATION = stringPreferencesKey("town_location")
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
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val SUPABASE_UID = stringPreferencesKey("supabase_uid")
        val SUPABASE_TOKEN = stringPreferencesKey("supabase_token")
        val IS_ONBOARDED = booleanPreferencesKey("is_onboarded")
    }

    val profileFlow: Flow<FarmerProfile> = context.dataStore.data.map { prefs ->
        FarmerProfile(
            fullName = prefs[Keys.FULL_NAME] ?: "Grace Muthoni",
            email = prefs[Keys.EMAIL] ?: "farmer@agrismart.local",
            farmName = prefs[Keys.FARM_NAME] ?: "Green Valley Shamba",
            country = prefs[Keys.COUNTRY] ?: "Kenya",
            region = prefs[Keys.REGION] ?: "Nakuru",
            townLocation = prefs[Keys.TOWN_LOCATION] ?: "Njoro",
            soilType = prefs[Keys.SOIL_TYPE] ?: "Red Volcanic Loam",
            waterAvailability = prefs[Keys.WATER_AVAIL] ?: "Seasonal Rain + Tank",
            language = if (prefs[Keys.LANGUAGE] == "sw") AppLanguage.SWAHILI else AppLanguage.ENGLISH,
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
            aiFarmContextConsent = prefs[Keys.AI_CONSENT] ?: true,
            supabaseUserId = prefs[Keys.SUPABASE_UID] ?: "",
            supabaseAccessToken = prefs[Keys.SUPABASE_TOKEN] ?: "",
            isOnboarded = prefs[Keys.IS_ONBOARDED] ?: true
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
            prefs[Keys.AI_CONSENT] = profile.aiFarmContextConsent
            prefs[Keys.SUPABASE_UID] = profile.supabaseUserId
            prefs[Keys.SUPABASE_TOKEN] = profile.supabaseAccessToken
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

    suspend fun setSupabaseSession(userId: String, email: String, token: String) {
        context.dataStore.edit {
            it[Keys.SUPABASE_UID] = userId
            it[Keys.EMAIL] = email
            it[Keys.SUPABASE_TOKEN] = token
        }
    }

    suspend fun clearSupabaseSession() {
        context.dataStore.edit {
            it[Keys.SUPABASE_UID] = ""
            it[Keys.SUPABASE_TOKEN] = ""
        }
    }
}
