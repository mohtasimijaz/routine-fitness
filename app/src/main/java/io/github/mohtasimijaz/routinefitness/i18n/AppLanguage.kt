package io.github.mohtasimijaz.routinefitness.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/** Languages the app supports. [tag] is stored in settings, so never rename it. */
enum class AppLanguage(val tag: String, val isRtl: Boolean) {
    English("en", isRtl = false),
    Urdu("ur", isRtl = true);

    val locale: Locale get() = Locale.forLanguageTag(tag)

    companion object {
        fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it.tag == tag } ?: English
    }
}

/**
 * Keeps a number with its unit ("93.6 kg", "+0.6 kg", "5 ft 7 in") in reading order inside
 * Urdu (right-to-left) text, which would otherwise show "kg 93.6". The marks are invisible.
 */
fun keepLeftToRight(text: String): String = buildString {
    append(LEFT_TO_RIGHT_ISOLATE)
    append(text)
    append(POP_DIRECTIONAL_ISOLATE)
}

/** Unicode U+2066 LEFT-TO-RIGHT ISOLATE: starts a left-to-right piece. */
private val LEFT_TO_RIGHT_ISOLATE = Char(0x2066)

/** Unicode U+2069 POP DIRECTIONAL ISOLATE: ends it. */
private val POP_DIRECTIONAL_ISOLATE = Char(0x2069)

/** The language chosen in the app. Set by [ProvideAppLanguage]; it also reaches pop-up windows. */
val LocalAppLanguage = staticCompositionLocalOf<AppLanguage?> { null }

/**
 * Shows [content] in the chosen app language, independent of the phone's
 * language: text comes from res/values or res/values-ur, and Urdu switches the
 * whole layout to right-to-left.
 */
@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val localizedConfiguration = remember(baseConfiguration, language) {
        Configuration(baseConfiguration).apply {
            setLocale(language.locale)
            setLayoutDirection(language.locale)
        }
    }
    val localizedContext = remember(baseContext, localizedConfiguration) {
        LocalizedContext(
            base = baseContext,
            localizedResources = baseContext.createConfigurationContext(localizedConfiguration).resources,
        )
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalAppLanguage provides language,
        content = content,
    )
}

/**
 * Put back the app language inside a pop-up window (dialog). A dialog gets a
 * fresh context in the phone's language, so without this its text would be
 * English even when the app is in Urdu.
 */
@Composable
fun KeepAppLanguage(content: @Composable () -> Unit) {
    val language = LocalAppLanguage.current
    if (language == null) content() else ProvideAppLanguage(language, content)
}

/**
 * Keeps the Activity underneath (needed for back handling and system bars)
 * but answers every text lookup from the chosen language.
 */
private class LocalizedContext(
    base: Context,
    private val localizedResources: Resources,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}
