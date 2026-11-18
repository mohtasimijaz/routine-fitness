package io.github.mohtasimijaz.routinefitness.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.mohtasimijaz.routinefitness.i18n.KeepAppLanguage
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme

/**
 * The app's dialog. Use this instead of AlertDialog: a dialog opens in its own
 * window, which on its own would show English text (in a right-to-left layout)
 * while the app is in Urdu. Every part here is shown in the app's language.
 */
@Composable
fun RfAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = RoutineFitnessTheme.colors.surface,
    titleContentColor: Color = RoutineFitnessTheme.colors.ink,
    textContentColor: Color = RoutineFitnessTheme.colors.inkSecondary,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { KeepAppLanguage(confirmButton) },
        dismissButton = dismissButton?.let { slot -> { KeepAppLanguage(slot) } },
        icon = icon?.let { slot -> { KeepAppLanguage(slot) } },
        title = title?.let { slot -> { KeepAppLanguage(slot) } },
        text = text?.let { slot -> { KeepAppLanguage(slot) } },
        containerColor = containerColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
    )
}
