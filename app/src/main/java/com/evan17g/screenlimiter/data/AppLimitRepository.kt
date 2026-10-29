package com.evan17g.screenlimiter.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.evan17g.screenlimiter.model.AppLimitConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "screen_limiter_settings")

class AppLimitRepository(private val context: Context) {

    companion object {
        private val KEY_SERVICE_ENABLED = booleanPreferencesKey("is_service_enabled")
        private val KEY_LIMITED_APPS_JSON = stringPreferencesKey("limited_apps_json")
    }

    val isServiceEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_SERVICE_ENABLED] ?: true
    }

    val limitedAppsFlow: Flow<List<AppLimitConfig>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[KEY_LIMITED_APPS_JSON]
        if (!jsonString.isNullOrEmpty()) {
            deserializeAppLimitConfigs(jsonString)
        } else {
            emptyList()
        }
    }

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SERVICE_ENABLED] = enabled
        }
    }

    suspend fun saveLimitedApps(apps: List<AppLimitConfig>) {
        val jsonString = serializeAppLimitConfigs(apps)
        context.dataStore.edit { preferences ->
            preferences[KEY_LIMITED_APPS_JSON] = jsonString
        }
    }

    private fun serializeAppLimitConfigs(apps: List<AppLimitConfig>): String {
        val jsonArray = JSONArray()
        for (app in apps) {
            val jsonObject = JSONObject().apply {
                put("packageName", app.packageName)
                put("appName", app.appName)
                put("isEnabled", app.isEnabled)
                put("startDelaySeconds", app.startDelaySeconds)
                put("grayscaleIntervalMinutes", app.grayscaleIntervalMinutes)
                put("grayscaleDurationMinutes", app.grayscaleDurationMinutes)
            }
            jsonArray.put(jsonObject)
        }
        return jsonArray.toString()
    }

    private fun deserializeAppLimitConfigs(jsonString: String): List<AppLimitConfig> {
        val result = mutableListOf<AppLimitConfig>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                result.add(
                    AppLimitConfig(
                        packageName = jsonObject.getString("packageName"),
                        appName = jsonObject.getString("appName"),
                        isEnabled = jsonObject.optBoolean("isEnabled", true),
                        startDelaySeconds = jsonObject.optInt("startDelaySeconds", 15),
                        grayscaleIntervalMinutes = jsonObject.optInt("grayscaleIntervalMinutes", 5),
                        grayscaleDurationMinutes = jsonObject.optInt("grayscaleDurationMinutes", 2)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return result
    }
}
