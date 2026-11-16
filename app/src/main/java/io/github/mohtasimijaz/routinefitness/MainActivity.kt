package io.github.mohtasimijaz.routinefitness

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.mohtasimijaz.routinefitness.data.profile.ProfileRepository
import io.github.mohtasimijaz.routinefitness.data.settings.SettingsRepository
import io.github.mohtasimijaz.routinefitness.data.settings.ThemeMode
import io.github.mohtasimijaz.routinefitness.i18n.ProvideAppLanguage
import io.github.mohtasimijaz.routinefitness.ui.RoutineFitnessApp
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme

class MainActivity : ComponentActivity() {

    private val settingsRepository by lazy { SettingsRepository(applicationContext) }
    private val profileRepository by lazy { ProfileRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings.collectAsState()
            val profile by profileRepository.profile.collectAsState()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }

            // Keep the status bar and navigation bar icons readable when the
            // app theme differs from the phone's theme.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LightNavScrim, DarkNavScrim) { darkTheme },
                )
                onDispose { }
            }

            ProvideAppLanguage(settings.language) {
                RoutineFitnessTheme(darkTheme = darkTheme, language = settings.language) {
                    RoutineFitnessApp(
                        settings = settings,
                        profile = profile,
                        onLanguageChange = settingsRepository::setLanguage,
                        onThemeModeChange = settingsRepository::setThemeMode,
                        onWorkoutSoundChange = settingsRepository::setWorkoutSound,
                        onNotificationsAsked = settingsRepository::setNotificationsAsked,
                        onSaveProfile = profileRepository::save,
                        onDeleteAnswers = profileRepository::clear,
                    )
                }
            }
        }
    }

    private companion object {
        // Same scrims Android uses by default for 3-button navigation.
        val LightNavScrim = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
        val DarkNavScrim = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}
