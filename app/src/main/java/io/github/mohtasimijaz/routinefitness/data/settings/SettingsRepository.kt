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
    /** The notification permission has been asked for once already, on this phone. */
    val notificationsAsked: Boolean = false,
)

/**
 * Stores the user's app preferences on the phone, so they survive restarts.
 * Small and synchronous on purpose: a few values, read once at start-up.
 *
 * Two files: [PREFS_NAME] (language, theme, sound) goes into the phone's backup;
 * [DEVICE_PREFS_NAME] holds facts about this phone only (whether the notification
 * permission was asked here). It is left out of backups (res/xml backup rules), because
 * a permission is never restored to a new phone, so the app must ask again there.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val devicePrefs = context.applicationContext
        .getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // Versions before 18 Nov 2026 kept this in the backed-up file: drop it there.
        if (prefs.contains(KEY_NOTIFICATIONS_ASKED)) prefs.edit { remove(KEY_NOTIFICATIONS_ASKED) }
    }

    private val _settings = MutableStateFlow(
        AppSettings(
            language = AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE, null)),
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)),
            workoutSound = prefs.getBoolean(KEY_WORKOUT_SOUND, true),
            notificationsAsked = devicePrefs.getBoolean(KEY_NOTIFICATIONS_ASKED, false),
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
        devicePrefs.edit { putBoolean(KEY_NOTIFICATIONS_ASKED, true) }
        _settings.update { it.copy(notificationsAsked = true) }
    }

    companion object {
        /** Backed up. */
        const val PREFS_NAME = "routine_fitness_settings"
        /** Not backed up: this phone only. The name is also in res/xml/backup_rules.xml and data_extraction_rules.xml. */
        const val DEVICE_PREFS_NAME = "routine_fitness_device"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_WORKOUT_SOUND = "workout_sound"
        private const val KEY_NOTIFICATIONS_ASKED = "notifications_asked"
    }
}
