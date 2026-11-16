package io.github.mohtasimijaz.routinefitness.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme

private val ChoiceShape = RoundedCornerShape(20.dp)
private val ButtonShape = RoundedCornerShape(16.dp)

/** The big green action button at the bottom of a screen (design: 56 high, radius 16). */
@Composable
fun RfPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: ImageVector? = null,
) {
    val colors = RoutineFitnessTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.line,
            disabledContentColor = colors.inkDisabled,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) {
            Spacer(Modifier.width(10.dp))
            Icon(imageVector = trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * A large tappable answer card: optional icon, title, description and a
 * round (single choice) or square (multiple choice) tick on the end.
 */
@Composable
fun ChoiceCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    multiSelect: Boolean = false,
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
) {
    val colors = RoutineFitnessTheme.colors
    val borderColor by animateColorAsState(if (selected) colors.primary else colors.line, label = "choiceBorder")
    val containerColor by animateColorAsState(if (selected) colors.primarySoft else colors.surface, label = "choiceFill")
    val selection = if (multiSelect) {
        Modifier.toggleable(value = selected, onValueChange = { onClick() }, role = Role.Checkbox)
    } else {
        Modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ChoiceShape)
            .background(containerColor)
            .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = ChoiceShape)
            .then(selection)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            leading != null -> leading()
            icon != null -> IconTile(icon = icon, tint = iconTint, selected = selected)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = titleStyle, color = colors.ink)
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            }
        }
        SelectionIndicator(selected = selected, multiSelect = multiSelect)
    }
}

/** Rounded square behind an answer's icon. */
@Composable
fun IconTile(icon: ImageVector, selected: Boolean, tint: Color? = null) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(if (selected) colors.surface else colors.surfaceAlt, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: if (selected) colors.primaryInk else colors.ink,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Round tick for single choice, rounded-square tick for multiple choice. */
@Composable
fun SelectionIndicator(selected: Boolean, multiSelect: Boolean, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    val shape = if (multiSelect) RoundedCornerShape(7.dp) else CircleShape
    val base = modifier.size(24.dp)
    if (selected) {
        Box(modifier = base.background(colors.primary, shape), contentAlignment = Alignment.Center) {
            Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
        }
    } else {
        Box(modifier = base.border(2.dp, colors.lineStrong, shape))
    }
}

/** Two or three side-by-side options in a pill, e.g. kg | lb. */
@Composable
fun <T> SegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    labelStyle: TextStyle = MaterialTheme.typography.labelLarge,
) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceAlt)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val fill by animateColorAsState(if (isSelected) colors.primary else Color.Transparent, label = "segmentFill")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fill)
                    .selectable(selected = isSelected, onClick = { onSelect(value) }, role = Role.RadioButton)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    color = if (isSelected) colors.onPrimary else colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Small grey label above a field or group. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = RoutineFitnessTheme.colors.inkSecondary,
        modifier = modifier,
    )
}

/** Text box in the app style. Units (kg, cm…) are always shown in Latin letters. */
@Composable
fun RfTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    suffix: String? = null,
    isError: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = RoutineFitnessTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = textStyle,
        placeholder = if (placeholder != null) {
            { Text(text = placeholder, style = textStyle) }
        } else {
            null
        },
        suffix = if (suffix != null) {
            { Text(text = suffix, style = EnglishTypography.labelLarge) }
        } else {
            null
        },
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        shape = ButtonShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            cursorColor = colors.primary,
            selectionColors = TextSelectionColors(
                handleColor = colors.primary,
                backgroundColor = colors.primary.copy(alpha = 0.3f),
            ),
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.lineStrong,
            focusedPlaceholderColor = colors.inkDisabled,
            unfocusedPlaceholderColor = colors.inkDisabled,
            focusedSuffixColor = colors.inkSecondary,
            unfocusedSuffixColor = colors.inkSecondary,
        ),
    )
}
