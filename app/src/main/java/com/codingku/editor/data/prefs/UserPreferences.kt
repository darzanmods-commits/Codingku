package com.codingku.editor.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.codingku.editor.ai.ModelDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "codingku_settings")

/** Typed access to the user's settings, backed by DataStore. */
class UserPreferences(private val context: Context) {

    private val ds = context.dataStore

    val themeMode: Flow<String> = ds.data.map { it[THEME_MODE] ?: "system" }
    val fontSize: Flow<Int> = ds.data.map { it[FONT_SIZE] ?: 14 }
    val aiApiKey: Flow<String> = ds.data.map { it[AI_API_KEY] ?: ModelDefaults.API_KEY }
    val aiBaseUrl: Flow<String> = ds.data.map { it[AI_BASE_URL] ?: ModelDefaults.BASE_URL }
    val aiModel: Flow<String> = ds.data.map { it[AI_MODEL] ?: ModelDefaults.MODEL }
    val runEndpoint: Flow<String> = ds.data.map { it[RUN_ENDPOINT] ?: ModelDefaults.DEFAULT_RUN_ENDPOINT }
    val wordWrap: Flow<Boolean> = ds.data.map { it[WORD_WRAP] ?: false }
    val showLineNumbers: Flow<Boolean> = ds.data.map { it[SHOW_LINE_NUMBERS] ?: true }

    suspend fun setThemeMode(v: String) = ds.edit { it[THEME_MODE] = v }
    suspend fun setFontSize(v: Int) = ds.edit { it[FONT_SIZE] = v }
    suspend fun setAiApiKey(v: String) = ds.edit { it[AI_API_KEY] = v }
    suspend fun setAiBaseUrl(v: String) = ds.edit { it[AI_BASE_URL] = v }
    suspend fun setAiModel(v: String) = ds.edit { it[AI_MODEL] = v }
    suspend fun setRunEndpoint(v: String) = ds.edit { it[RUN_ENDPOINT] = v }
    suspend fun setWordWrap(v: Boolean) = ds.edit { it[WORD_WRAP] = v }
    suspend fun setShowLineNumbers(v: Boolean) = ds.edit { it[SHOW_LINE_NUMBERS] = v }

    companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SIZE = intPreferencesKey("font_size")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val RUN_ENDPOINT = stringPreferencesKey("run_endpoint")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
    }
}
