package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore by preferencesDataStore(name = "nexora_prefs")

data class AppPreferences(
    val darkMode: Boolean = true,
    val isArabic: Boolean = false,
    val onboardingDone: Boolean = false,
)

class PreferencesManager(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyIsArabic = booleanPreferencesKey("is_arabic")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")

    val preferences: Flow<AppPreferences> = context.nexoraDataStore.data.map { prefs ->
        AppPreferences(
            darkMode = prefs[keyDarkMode] ?: true,
            isArabic = prefs[keyIsArabic] ?: false,
            onboardingDone = prefs[keyOnboardingDone] ?: false,
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.nexoraDataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun setArabic(enabled: Boolean) {
        context.nexoraDataStore.edit { it[keyIsArabic] = enabled }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.nexoraDataStore.edit { it[keyOnboardingDone] = done }
    }
}
