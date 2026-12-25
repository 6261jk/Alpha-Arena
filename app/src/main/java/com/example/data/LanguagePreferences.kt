package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alphaPrefsDataStore by preferencesDataStore(name = "alpha_arena_prefs")

class LanguagePreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("app_language")

    val languageFlow: Flow<String> = context.alphaPrefsDataStore.data.map { prefs ->
        val raw = prefs[langKey]
        if (raw == "hi") "hi" else "en"
    }

    suspend fun setLanguage(code: String) {
        val safe = if (code == "hi") "hi" else "en"
        context.alphaPrefsDataStore.edit { prefs ->
            prefs[langKey] = safe
        }
    }
}
