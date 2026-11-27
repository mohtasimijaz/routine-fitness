package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.settings.AppSettings
import io.github.mohtasimijaz.routinefitness.data.settings.ThemeMode
import io.github.mohtasimijaz.routinefitness.i18n.AppLanguage
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.plan.DeletePlanDialog
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import io.github.mohtasimijaz.routinefitness.ui.theme.UrduTypography

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onChangeAnswers: () -> Unit,
    profile: UserProfile?,
    onUpdateProfile: (UserProfile) -> Unit,
    onReminderTurnedOn: () -> Unit,
    onNewPlan: () -> Unit,
    onDeletePlan: () -> Unit,
    onBack: () -> Unit,
    onOpenPhotoCredits: () -> Unit = {},
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RfIconButton(
                icon = RfIcons.Back,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
            )
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
        }

        // Plan options only make sense while there is a plan; without one, offer to create it.
        val hasPlan = profile?.planActive == true
        SettingsSection(icon = RfIcons.Person, title = stringResource(R.string.settings_profile)) {
            if (hasPlan) {
                LinkRow(
                    title = stringResource(R.string.settings_change_answers),
                    body = stringResource(R.string.settings_change_answers_body),
                    onClick = onChangeAnswers,
                )
                HorizontalDivider(color = colors.line)
                LinkRow(
                    title = stringResource(R.string.settings_new_plan),
                    body = stringResource(R.string.settings_new_plan_body),
                    onClick = onNewPlan,
                )
                HorizontalDivider(color = colors.line)
                LinkRow(
                    title = stringResource(R.string.settings_delete_plan),
                    body = stringResource(R.string.settings_delete_plan_body),
                    onClick = { confirmDelete = true },
                    danger = true,
                )
            } else {
                LinkRow(
                    title = stringResource(R.string.action_create_new_plan),
                    body = stringResource(R.string.settings_no_plan_body),
                    onClick = onNewPlan,
                )
            }
        }

        if (profile != null) {
            // The reminder belongs to a plan, so it is hidden while there is none.
            if (hasPlan) ReminderSettings(profile, onUpdateProfile, onReminderTurnedOn)
            UnitSettings(profile, onUpdateProfile)
        }

        SettingsSection(icon = RfIcons.Language, title = stringResource(R.string.settings_language)) {
            // Each language name is drawn in its own script and font, whatever the app language is.
            val languages = listOf(
                Triple(AppLanguage.English, stringResource(R.string.language_english), EnglishTypography.titleSmall),
                Triple(AppLanguage.Urdu, stringResource(R.string.language_urdu), UrduTypography.titleSmall),
            )
            languages.forEachIndexed { index, (language, label, style) ->
                if (index > 0) HorizontalDivider(color = colors.line)
                OptionRow(
                    label = label,
                    labelStyle = style,
                    selected = settings.language == language,
                    onSelect = { onLanguageChange(language) },
                )
            }
        }

        SettingsSection(icon = RfIcons.Appearance, title = stringResource(R.string.settings_appearance)) {
            val modes = listOf(
                ThemeMode.System to stringResource(R.string.theme_system),
                ThemeMode.Light to stringResource(R.string.theme_light),
                ThemeMode.Dark to stringResource(R.string.theme_dark),
            )
            modes.forEachIndexed { index, (mode, label) ->
                if (index > 0) HorizontalDivider(color = colors.line)
                OptionRow(
                    label = label,
                    labelStyle = MaterialTheme.typography.titleSmall,
                    selected = settings.themeMode == mode,
                    onSelect = { onThemeModeChange(mode) },
                )
            }
        }

        SettingsSection(icon = RfIcons.Award, title = stringResource(R.string.settings_about)) {
            LinkRow(
                title = stringResource(R.string.photo_credits_title),
                body = stringResource(R.string.photo_credits_body),
                onClick = onOpenPhotoCredits,
            )
        }
    }
    if (confirmDelete) {
        DeletePlanDialog(
            onConfirm = {
                confirmDelete = false
                onDeletePlan()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    options: @Composable () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.inkSecondary,
                modifier = Modifier.semantics { heading() },
            )
        }
        RfCard {
            Column(modifier = Modifier.selectableGroup()) { options() }
        }
    }
}

/** A row that opens another screen (or, with [danger], starts something that can't be undone). */
@Composable
private fun LinkRow(title: String, body: String, onClick: () -> Unit, danger: Boolean = false) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (danger) MaterialTheme.colorScheme.error else colors.ink,
            )
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        }
        Icon(
            imageVector = RfIcons.ChevronForward,
            contentDescription = null,
            tint = colors.inkSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun OptionRow(
    label: String,
    labelStyle: TextStyle,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = labelStyle,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp),
        )
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.primary,
                unselectedColor = colors.lineStrong,
            ),
            modifier = Modifier.padding(12.dp),
        )
    }
}
