package io.github.mohtasimijaz.routinefitness.data.settings

import android.content.Context
import androidx.core.content.edit
import io.github.mohtasimijaz.routinefitness.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Light, dark, or follow the phone. [key] is stored in settings, so never rename it. */
enum class ThemeMode(val key: String) {
    System("system"),
    Light("light"),
    Dark("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: System
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.English,
    val themeMode: ThemeMode = ThemeMode.System,
    /** Beep at the end of rest and countdowns in the workout player. */
    val workoutSound: Boolean = true,
    /** The notification permission has been asked for once already. */
    val notificationsAsked: Boolean = false,
)

/**
 * Stores the user's app preferences on the phone, so they survive restarts.
 * Small and synchronous on purpose: two values, read once at start-up.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        AppSettings(
            language = AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE, null)),
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)),
            workoutSound = prefs.getBoolean(KEY_WORKOUT_SOUND, true),
            notificationsAsked = prefs.getBoolean(KEY_NOTIFICATIONS_ASKED, false),
        )
    )
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.edit { putString(KEY_LANGUAGE, language.tag) }
        _settings.update { it.copy(language = language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.key) }
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setWorkoutSound(on: Boolean) {
        prefs.edit { putBoolean(KEY_WORKOUT_SOUND, on) }
        _settings.update { it.copy(workoutSound = on) }
    }

    fun setNotificationsAsked() {
        prefs.edit { putBoolean(KEY_NOTIFICATIONS_ASKED, true) }
        _settings.update { it.copy(notificationsAsked = true) }
    }

    private companion object {
        const val PREFS_NAME = "routine_fitness_settings"
        const val KEY_LANGUAGE = "language"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_WORKOUT_SOUND = "workout_sound"
        const val KEY_NOTIFICATIONS_ASKED = "notifications_asked"
    }
}
