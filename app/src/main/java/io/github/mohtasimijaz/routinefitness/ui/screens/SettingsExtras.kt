package io.github.mohtasimijaz.routinefitness.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.SegmentedChoice
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import io.github.mohtasimijaz.routinefitness.ui.components.RfAlertDialog

/** Daily reminder on/off and its time. Turning it on asks for the notification permission if needed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettings(profile: UserProfile, onUpdate: (UserProfile) -> Unit, onTurnedOn: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val context = LocalContext.current
    val locale = currentLocale()
    val is24h = DateFormat.is24HourFormat(context)
    val time = profile.reminderTime
    var picking by rememberSaveable { mutableStateOf(false) }

    SettingsGroup(title = stringResource(R.string.settings_reminder)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .toggleable(value = time != null, role = Role.Switch, onValueChange = { on ->
                    onUpdate(profile.copy(reminderTime = if (on) LocalTime.of(7, 0) else null))
                    if (on) onTurnedOn()
                })
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = RfIcons.Bell, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.reminder_toggle), style = MaterialTheme.typography.titleSmall, color = colors.ink)
                Text(stringResource(R.string.settings_reminder_body), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            }
            Switch(
                checked = time != null,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                    uncheckedThumbColor = colors.inkSecondary,
                    uncheckedTrackColor = colors.surfaceAlt,
                    uncheckedBorderColor = colors.lineStrong,
                ),
            )
        }
        if (time != null) {
            HorizontalDivider(color = colors.line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { picking = true }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.settings_reminder_time), style = MaterialTheme.typography.titleSmall, color = colors.ink, modifier = Modifier.weight(1f))
                Text(
                    text = time.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a", locale)),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primaryInk,
                )
                Icon(imageVector = RfIcons.ChevronForward, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.padding(start = 6.dp).size(18.dp))
            }
        }
    }

    if (picking && time != null) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = is24h)
        RfAlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    picking = false
                    onUpdate(profile.copy(reminderTime = LocalTime.of(state.hour, state.minute)))
                }) { Text(stringResource(R.string.weight_save), color = colors.primaryInk) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.weight_cancel), color = colors.inkSecondary) }
            },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surfaceAlt,
                        clockDialSelectedContentColor = colors.onPrimary,
                        clockDialUnselectedContentColor = colors.ink,
                        selectorColor = colors.primary,
                        containerColor = colors.surface,
                        periodSelectorBorderColor = colors.lineStrong,
                        periodSelectorSelectedContainerColor = colors.primarySoft,
                        periodSelectorUnselectedContainerColor = Color.Transparent,
                        periodSelectorSelectedContentColor = colors.primaryInk,
                        periodSelectorUnselectedContentColor = colors.inkSecondary,
                        timeSelectorSelectedContainerColor = colors.primarySoft,
                        timeSelectorUnselectedContainerColor = colors.surfaceAlt,
                        timeSelectorSelectedContentColor = colors.primaryInk,
                        timeSelectorUnselectedContentColor = colors.ink,
                    ),
                )
            },
            containerColor = colors.surface,
        )
    }
}

/** Weight and height units, used everywhere numbers are shown. */
@Composable
fun UnitSettings(profile: UserProfile, onUpdate: (UserProfile) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    SettingsGroup(title = stringResource(R.string.settings_units)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            UnitRow(stringResource(R.string.body_weight)) {
                SegmentedChoice(
                    options = listOf(WeightUnit.Kg to "kg", WeightUnit.Lb to "lb"),
                    selected = profile.weightUnit,
                    onSelect = { onUpdate(profile.copy(weightUnit = it)) },
                    labelStyle = EnglishTypography.labelMedium,
                    modifier = Modifier.width(156.dp),
                )
            }
            HorizontalDivider(color = colors.line)
            UnitRow(stringResource(R.string.body_height)) {
                SegmentedChoice(
                    options = listOf(HeightUnit.Cm to "cm", HeightUnit.FeetInches to "ft · in"),
                    selected = profile.heightUnit,
                    onSelect = { onUpdate(profile.copy(heightUnit = it)) },
                    labelStyle = EnglishTypography.labelMedium,
                    modifier = Modifier.width(156.dp),
                )
            }
        }
    }
}

@Composable
private fun UnitRow(label: String, control: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = RoutineFitnessTheme.colors.ink, modifier = Modifier.weight(1f))
        control()
    }
}

/** A titled card, like the other Settings sections. */
@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        RfCard { content() }
    }
}
