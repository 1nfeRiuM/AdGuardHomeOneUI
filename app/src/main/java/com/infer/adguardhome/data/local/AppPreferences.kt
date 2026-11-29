package com.infer.adguardhome.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.infer.adguardhome.ui.oneui.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "adguard_oneui_prefs")

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val autoRefreshSeconds: Int = 10,
    val biometricLock: Boolean = false,
    val queryLogLimit: Int = 50,
    val autoCheckUpdates: Boolean = true,
    val lastRewriteTarget: String = "",
    val recentRewriteTargets: List<String> = emptyList(),
)

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AUTO_REFRESH_SEC = intPreferencesKey("auto_refresh_sec")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val QUERY_LOG_LIMIT = intPreferencesKey("query_log_limit")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_REWRITE_TARGET = stringPreferencesKey("last_rewrite_target")
        val RECENT_REWRITE_TARGETS = stringPreferencesKey("recent_rewrite_targets")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val recentRaw = prefs[Keys.RECENT_REWRITE_TARGETS].orEmpty()
        val recent = recentRaw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        AppSettings(
            themeMode = theme,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            autoRefreshSeconds = prefs[Keys.AUTO_REFRESH_SEC] ?: 10,
            biometricLock = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            queryLogLimit = prefs[Keys.QUERY_LOG_LIMIT] ?: 50,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastRewriteTarget = prefs[Keys.LAST_REWRITE_TARGET].orEmpty(),
            recentRewriteTargets = recent,
        )
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun rememberRewriteTarget(target: String) {
        val clean = target.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_REWRITE_TARGETS].orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != clean }
            val updated = (listOf(clean) + current).take(8)
            prefs[Keys.LAST_REWRITE_TARGET] = clean
            prefs[Keys.RECENT_REWRITE_TARGETS] = updated.joinToString("|")
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAutoRefreshSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.AUTO_REFRESH_SEC] = seconds }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }
}
