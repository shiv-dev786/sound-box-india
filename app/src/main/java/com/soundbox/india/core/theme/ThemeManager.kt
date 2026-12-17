package com.soundbox.india.core.theme

import android.content.Context
import android.content.res.Configuration
import com.soundbox.india.core.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Synchronous, offline-safe theme cache backed by app-private SharedPreferences.
 *
 * Ensures Frame 0 in MainActivity, PaymentPopupActivity, and AppViewModel knows the
 * persisted ThemeMode immediately before DataStore's async read completes—eliminating
 * startup white flash or flicker when Dark Mode or System Default is active.
 */
object ThemeManager {

    private const val PREFS_NAME = "soundbox_theme_cache"
    private const val KEY_THEME_MODE = "theme_mode"

    @Volatile
    private var cachedMode: ThemeMode? = null

    private val _themeFlow = MutableStateFlow(ThemeMode.LIGHT)
    val themeFlow: StateFlow<ThemeMode> = _themeFlow.asStateFlow()

    fun init(context: Context): ThemeMode = readCachedTheme(context)

    fun readCachedTheme(context: Context): ThemeMode {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_THEME_MODE, null)
        val resolved = runCatching {
            if (raw.isNullOrBlank()) ThemeMode.LIGHT else ThemeMode.valueOf(raw)
        }.getOrDefault(ThemeMode.LIGHT)
        cachedMode = resolved
        if (_themeFlow.value != resolved) {
            _themeFlow.value = resolved
        }
        return resolved
    }

    fun currentTheme(context: Context): ThemeMode =
        cachedMode ?: readCachedTheme(context)

    fun writeCachedTheme(context: Context, mode: ThemeMode) {
        cachedMode = mode
        _themeFlow.value = mode
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun clearCachedTheme(context: Context) {
        writeCachedTheme(context, ThemeMode.LIGHT)
    }

    fun isDarkTheme(context: Context, mode: ThemeMode = currentTheme(context)): Boolean =
        when (mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> isSystemDark(context)
        }

    fun isSystemDark(context: Context): Boolean {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMask == Configuration.UI_MODE_NIGHT_YES
    }
}
