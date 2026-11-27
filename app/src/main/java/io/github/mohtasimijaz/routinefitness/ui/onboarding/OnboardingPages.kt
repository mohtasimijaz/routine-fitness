package io.github.mohtasimijaz.routinefitness.ui.onboarding

import io.github.mohtasimijaz.routinefitness.ui.theme.heroSurface
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import io.github.mohtasimijaz.routinefitness.ui.photos.PhotoCache
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import java.util.Locale
import io.github.mohtasimijaz.routinefitness.i18n.keepLeftToRight
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.ProfileLimits
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.i18n.AppLanguage
import io.github.mohtasimijaz.routinefitness.ui.components.ChoiceCard
import io.github.mohtasimijaz.routinefitness.ui.components.FieldLabel
import io.github.mohtasimijaz.routinefitness.ui.components.IconTile
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfTextField
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.components.SegmentedChoice
import io.github.mohtasimijaz.routinefitness.ui.components.SelectionIndicator
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import io.github.mohtasimijaz.routinefitness.ui.theme.UrduTypography
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val QUICK_PLAN_WEEKS = listOf(4, 8, 12, 16, 24)

@Composable
fun OnboardingPageContent(
    page: OnboardingPage,
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    startDate: LocalDate,
    onEdit: (OnboardingPage) -> Unit,
    onSubmit: () -> Unit,
) {
    when (page) {
        OnboardingPage.Welcome -> WelcomePage(language = language, onLanguageChange = onLanguageChange)
        OnboardingPage.Language -> LanguagePage(language = language, onLanguageChange = onLanguageChange)
        OnboardingPage.Name -> NamePage(draft, onDraftChange, onSubmit)
        OnboardingPage.Body -> BodyPage(draft, onDraftChange, onSubmit)
        OnboardingPage.Goal -> GoalPage(draft, onDraftChange)
        OnboardingPage.Level -> LevelPage(draft, onDraftChange)
        OnboardingPage.Place -> PlacePage(draft, onDraftChange)
        OnboardingPage.Days -> DaysPage(draft, onDraftChange)
        OnboardingPage.Diet -> DietPage(draft, onDraftChange)
        OnboardingPage.Food -> FoodPage(draft, onDraftChange)
        OnboardingPage.PlanLength -> PlanLengthPage(draft, onDraftChange, startDate)
        OnboardingPage.Reminder -> ReminderPage(draft, onDraftChange)
        OnboardingPage.Review -> ReviewPage(draft, language, startDate, onEdit)
    }
}

// ---------------------------------------------------------------- Shared layout

/** Scrollable question page: big title, short explanation, then the answers. */
@Composable
private fun QuestionPage(
    title: String,
    subtitle: String?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 20.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
            }
        }
        content()
    }
}

@Composable
private fun ChoiceList(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** A soft green box with an icon, used for tips and notes. */
@Composable
private fun TipBox(
    icon: ImageVector,
    title: String?,
    body: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.primarySoft)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primaryInk,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(22.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (title != null) {
                Text(text = title, style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
            }
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.ink)
            if (actionLabel != null) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Welcome

@Composable
private fun WelcomePage(language: AppLanguage, onLanguageChange: (AppLanguage) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 12.dp, bottom = 12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            // Offers the other language, written in its own script.
            val other = if (language == AppLanguage.English) AppLanguage.Urdu else AppLanguage.English
            val changeLanguage = stringResource(R.string.cd_change_language)
            Surface(
                onClick = { onLanguageChange(other) },
                shape = CircleShape,
                color = colors.surface,
                contentColor = colors.ink,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = changeLanguage },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(imageVector = RfIcons.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(
                            if (other == AppLanguage.Urdu) R.string.language_urdu else R.string.language_english,
                        ),
                        style = if (other == AppLanguage.Urdu) UrduTypography.labelLarge else EnglishTypography.labelLarge,
                    )
                }
            }
        }

        WelcomeHero(
            modifier = Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .height(232.dp),
        )

        Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.displaySmall,
            color = colors.ink,
            modifier = Modifier
                .padding(top = 28.dp)
                .semantics { heading() },
        )
        Text(
            text = stringResource(R.string.welcome_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            modifier = Modifier.padding(top = 10.dp),
        )

        Column(
            modifier = Modifier.padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WelcomePoint(RfIcons.Workout, R.string.welcome_point_workouts_title, R.string.welcome_point_workouts_body)
            WelcomePoint(RfIcons.Diet, R.string.welcome_point_meals_title, R.string.welcome_point_meals_body)
            WelcomePoint(RfIcons.Plan, R.string.welcome_point_length_title, R.string.welcome_point_length_body)
        }
    }
}

/** Green card with the dumbbell mark and floating workout, meal and plan badges. */
@Composable
private fun WelcomeHero(modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .heroSurface(colors),
        contentAlignment = Alignment.Center,
    ) {
        // Soft rings behind the mark.
        listOf(208.dp to 0.06f, 152.dp to 0.08f).forEach { (size, alpha) ->
            Box(
                modifier = Modifier
                    .size(size)
                    .border(1.5.dp, colors.heroContent.copy(alpha = alpha * 2), CircleShape)
                    .background(colors.heroContent.copy(alpha = alpha), CircleShape),
            )
        }
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(colors.heroContent.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = RfIcons.Workout, contentDescription = null, tint = colors.heroContent, modifier = Modifier.size(52.dp))
        }
        HeroBadge(RfIcons.Diet, Modifier.offset(x = (-104).dp, y = (-58).dp))
        HeroBadge(RfIcons.Plan, Modifier.offset(x = 108.dp, y = (-44).dp))
        HeroBadge(RfIcons.Heart, Modifier.offset(x = 92.dp, y = 66.dp))
        HeroBadge(RfIcons.Progress, Modifier.offset(x = (-96).dp, y = 62.dp))
    }
}

@Composable
private fun HeroBadge(icon: ImageVector, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = modifier
            .size(44.dp)
            .background(colors.heroButton, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.heroButtonContent, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun WelcomePoint(icon: ImageVector, titleRes: Int, bodyRes: Int) {
    val colors = RoutineFitnessTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(colors.primarySoft, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.primaryInk, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleSmall, color = colors.ink)
            Text(text = stringResource(bodyRes), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        }
    }
}

// ---------------------------------------------------------------- 1. Language

@Composable
private fun LanguagePage(language: AppLanguage, onLanguageChange: (AppLanguage) -> Unit) {
    QuestionPage(
        title = stringResource(R.string.language_title),
        subtitle = stringResource(R.string.language_body),
    ) {
        ChoiceList {
            // Each language is written in its own script and font.
            ChoiceCard(
                title = stringResource(R.string.language_english),
                titleStyle = EnglishTypography.titleMedium,
                selected = language == AppLanguage.English,
                onClick = { onLanguageChange(AppLanguage.English) },
                leading = { ScriptTile("Aa", EnglishTypography.titleMedium, language == AppLanguage.English) },
            )
            ChoiceCard(
                title = stringResource(R.string.language_urdu),
                titleStyle = UrduTypography.titleMedium,
                selected = language == AppLanguage.Urdu,
                onClick = { onLanguageChange(AppLanguage.Urdu) },
                leading = { ScriptTile("اب", UrduTypography.titleSmall, language == AppLanguage.Urdu) },
            )
        }
    }
}

@Composable
private fun ScriptTile(text: String, style: TextStyle, selected: Boolean) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(if (selected) colors.surface else colors.surfaceAlt, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = style, color = if (selected) colors.primaryInk else colors.ink, maxLines = 1)
    }
}

// ---------------------------------------------------------------- 2. Name

@Composable
private fun NamePage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit, onSubmit: () -> Unit) {
    QuestionPage(
        title = stringResource(R.string.name_title),
        subtitle = stringResource(R.string.name_body),
    ) {
        RfTextField(
            value = draft.name,
            onValueChange = { onDraftChange(draft.copy(name = it.take(MAX_NAME_LENGTH))) },
            placeholder = stringResource(R.string.name_placeholder),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        )
    }
}

private const val MAX_NAME_LENGTH = 30

// ---------------------------------------------------------------- 3. About you (body)

@Composable
private fun BodyPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit, onSubmit: () -> Unit) {
    val numberStyle = EnglishTypography.titleMedium
    val next = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)

    QuestionPage(
        title = stringResource(R.string.body_title),
        subtitle = stringResource(R.string.body_body),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.body_sex))
            SegmentedChoice(
                options = Sex.entries.map { it to stringResource(it.labelRes()) },
                selected = draft.sex,
                onSelect = { onDraftChange(draft.copy(sex = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.body_age))
            RfTextField(
                value = draft.ageText,
                onValueChange = {
                    onDraftChange(draft.copy(ageText = OnboardingDraft.cleanNumberInput(it, allowDecimal = false, maxLength = 3)))
                },
                textStyle = numberStyle,
                isError = draft.ageError,
                keyboardOptions = next,
            )
            if (draft.ageError) {
                ErrorText(stringResource(R.string.error_age, ProfileLimits.AGE_YEARS.first, ProfileLimits.AGE_YEARS.last))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LabelWithUnits(
                label = stringResource(R.string.body_height),
                options = listOf(HeightUnit.Cm to "cm", HeightUnit.FeetInches to "ft · in"),
                selected = draft.heightUnit,
                onSelect = { onDraftChange(draft.withHeightUnit(it)) },
            )
            when (draft.heightUnit) {
                HeightUnit.Cm -> RfTextField(
                    value = draft.heightCmText,
                    onValueChange = {
                        onDraftChange(draft.copy(heightCmText = OnboardingDraft.cleanNumberInput(it, allowDecimal = false, maxLength = 3)))
                    },
                    suffix = "cm",
                    textStyle = numberStyle,
                    isError = draft.heightError,
                    keyboardOptions = next,
                )
                HeightUnit.FeetInches -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RfTextField(
                        value = draft.heightFeetText,
                        onValueChange = {
                            onDraftChange(draft.copy(heightFeetText = OnboardingDraft.cleanNumberInput(it, allowDecimal = false, maxLength = 1)))
                        },
                        suffix = "ft",
                        textStyle = numberStyle,
                        isError = draft.heightError,
                        keyboardOptions = next,
                        modifier = Modifier.weight(1f),
                    )
                    RfTextField(
                        value = draft.heightInchesText,
                        onValueChange = {
                            onDraftChange(draft.copy(heightInchesText = OnboardingDraft.cleanNumberInput(it, allowDecimal = false, maxLength = 2)))
                        },
                        suffix = "in",
                        textStyle = numberStyle,
                        isError = draft.heightError,
                        keyboardOptions = next,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (draft.heightError) {
                ErrorText(
                    when (draft.heightUnit) {
                        HeightUnit.Cm -> stringResource(R.string.error_height_cm, ProfileLimits.HEIGHT_CM.first, ProfileLimits.HEIGHT_CM.last)
                        HeightUnit.FeetInches -> stringResource(R.string.error_height_ft)
                    },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LabelWithUnits(
                label = stringResource(R.string.body_weight),
                options = listOf(WeightUnit.Kg to "kg", WeightUnit.Lb to "lb"),
                selected = draft.weightUnit,
                onSelect = { onDraftChange(draft.withWeightUnit(it)) },
            )
            RfTextField(
                value = draft.weightText,
                onValueChange = {
                    onDraftChange(draft.copy(weightText = OnboardingDraft.cleanNumberInput(it, allowDecimal = true, maxLength = 5)))
                },
                suffix = if (draft.weightUnit == WeightUnit.Kg) "kg" else "lb",
                textStyle = numberStyle,
                isError = draft.weightError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            )
            if (draft.weightError) {
                val range = if (draft.weightUnit == WeightUnit.Kg) ProfileLimits.WEIGHT_KG else ProfileLimits.WEIGHT_LB
                ErrorText(
                    stringResource(
                        R.string.error_weight,
                        range.first,
                        range.last,
                        if (draft.weightUnit == WeightUnit.Kg) "kg" else "lb",
                    ),
                )
            }
        }
    }
}

/** Field label on one side, a small unit switch (cm | ft · in) on the other. */
@Composable
private fun <T> LabelWithUnits(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FieldLabel(label, modifier = Modifier.weight(1f))
        SegmentedChoice(
            options = options,
            selected = selected,
            onSelect = onSelect,
            labelStyle = EnglishTypography.labelMedium,
            modifier = Modifier.width(156.dp),
        )
    }
}

// ---------------------------------------------------------------- 4. Goal

@Composable
private fun GoalPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    QuestionPage(title = stringResource(R.string.goal_title), subtitle = stringResource(R.string.goal_body)) {
        // Underweight (Body Mass Index under 18.5): explain first why "Lose weight" isn't there.
        if (draft.isUnderweight) {
            TipBox(
                icon = RfIcons.Heart,
                title = stringResource(R.string.goal_underweight_title),
                body = stringResource(
                    R.string.goal_underweight_body,
                    String.format(Locale.US, "%.1f", draft.bodyMassIndex ?: 0.0),
                    NutritionCalculator.UNDERWEIGHT_EXTRA_KCAL,
                ),
            )
        }
        ChoiceList {
            draft.allowedGoals.forEach { goal ->
                ChoiceCard(
                    title = stringResource(goal.labelRes()),
                    // Underweight: "Stay fit" also gains slowly (the plan adds calories), so say so.
                    description = stringResource(
                        if (goal == Goal.StayFit && draft.isUnderweight) R.string.goal_stay_fit_desc_underweight else goal.descriptionRes(),
                    ),
                    // A real photo for each goal instead of an icon.
                    leading = {
                        RfPhoto(
                            res = Photos.goal(goal),
                            contentDescription = null,
                            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)),
                            widthPx = PhotoCache.THUMB_WIDTH,
                        )
                    },
                    selected = draft.goal == goal,
                    onClick = { onDraftChange(draft.copy(goal = goal)) },
                )
            }
        }
        // Stay fit with a Body Mass Index of 25 or more: "Lose weight" may suit them better (their choice).
        if (draft.showsOverweightStayFitTip) {
            TipBox(
                icon = RfIcons.TrendDown,
                title = stringResource(R.string.goal_overweight_title),
                body = stringResource(R.string.goal_overweight_body, String.format(Locale.US, "%.1f", draft.bodyMassIndex ?: 0.0)),
                actionLabel = stringResource(R.string.goal_overweight_use),
                onAction = { onDraftChange(draft.copy(goal = Goal.LoseWeight)) },
            )
        }
        // Build muscle with a Body Mass Index of 30 or more: suggest no extra calories, in friendly words.
        if (draft.showsMaintenanceTip) {
            if (draft.buildAtMaintenance) {
                TipBox(
                    icon = RfIcons.Heart,
                    title = stringResource(R.string.goal_maintenance_title),
                    body = stringResource(R.string.goal_maintenance_on),
                    actionLabel = stringResource(R.string.goal_maintenance_undo),
                    onAction = { onDraftChange(draft.copy(buildAtMaintenance = false)) },
                )
            } else {
                TipBox(
                    icon = RfIcons.Heart,
                    title = stringResource(R.string.goal_maintenance_title),
                    body = stringResource(R.string.goal_maintenance_body),
                    actionLabel = stringResource(R.string.goal_maintenance_use),
                    onAction = { onDraftChange(draft.copy(buildAtMaintenance = true)) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 5. Level

@Composable
private fun LevelPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    QuestionPage(title = stringResource(R.string.level_title), subtitle = stringResource(R.string.level_body)) {
        ChoiceList {
            Level.entries.forEach { level ->
                val selected = draft.level == level
                ChoiceCard(
                    title = stringResource(level.labelRes()),
                    description = stringResource(level.descriptionRes()),
                    leading = { LevelBars(filled = level.ordinal + 1, selected = selected) },
                    selected = selected,
                    onClick = { onDraftChange(draft.withLevel(level)) },
                )
            }
        }
    }
}

/** Three rising bars; the first 1, 2 or 3 are filled for each level. */
@Composable
private fun LevelBars(filled: Int, selected: Boolean) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(if (selected) colors.surface else colors.surfaceAlt, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            listOf(8.dp, 14.dp, 20.dp).forEachIndexed { index, height ->
                Box(
                    modifier = Modifier
                        .size(width = 5.dp, height = height)
                        .background(
                            color = when {
                                index >= filled -> colors.lineStrong
                                selected -> colors.primary
                                else -> colors.ink
                            },
                            shape = RoundedCornerShape(2.dp),
                        ),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 6. Place + home equipment

@Composable
private fun PlacePage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    QuestionPage(title = stringResource(R.string.place_title), subtitle = stringResource(R.string.place_body)) {
        ChoiceList {
            TrainingPlace.entries.forEach { place ->
                ChoiceCard(
                    title = stringResource(place.labelRes()),
                    description = stringResource(place.descriptionRes()),
                    icon = when (place) {
                        TrainingPlace.Home -> RfIcons.Today
                        TrainingPlace.Gym -> RfIcons.Workout
                        TrainingPlace.Both -> RfIcons.Switch
                    },
                    selected = draft.place == place,
                    onClick = { onDraftChange(draft.copy(place = place)) },
                )
            }
        }

        AnimatedVisibility(
            visible = draft.place?.usesHomeEquipment == true,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.equipment_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .semantics { heading() },
                )
                Equipment.entries.forEach { item ->
                    ChoiceCard(
                        title = stringResource(item.labelRes()),
                        selected = item in draft.equipment,
                        onClick = { onDraftChange(draft.withEquipmentToggled(item)) },
                        multiSelect = true,
                    )
                }
                Text(
                    text = stringResource(R.string.equipment_none_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 7. Training days

@Composable
private fun DaysPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val count = draft.trainingDays.size
    QuestionPage(title = stringResource(R.string.days_title), subtitle = stringResource(R.string.days_body)) {
        RfCard {
            DayOfWeek.values().forEachIndexed { index, day ->
                if (index > 0) HorizontalDivider(color = colors.line)
                val selected = day in draft.trainingDays
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(value = selected, role = Role.Checkbox, onValueChange = {
                            onDraftChange(draft.withDayToggled(day))
                        })
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = day.fullName(locale),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    SelectionIndicator(selected = selected, multiSelect = true)
                }
            }
        }

        when {
            count < ProfileLimits.TRAINING_DAYS.first -> ErrorText(stringResource(R.string.days_too_few))
            count > ProfileLimits.TRAINING_DAYS.last -> ErrorText(stringResource(R.string.days_too_many))
            else -> Text(
                text = pluralStringResource(R.plurals.days_per_week, count, count),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primaryInk,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (draft.beginnerHasManyDays && count in ProfileLimits.TRAINING_DAYS) {
            TipBox(
                icon = RfIcons.Plan,
                title = stringResource(R.string.days_beginner_title),
                body = stringResource(R.string.days_beginner_body),
                actionLabel = stringResource(R.string.days_beginner_use_three),
                onAction = { onDraftChange(draft.withBeginnerDays()) },
            )
        } else if (!draft.daysChosenByUser) {
            TipBox(icon = RfIcons.Plan, title = null, body = stringResource(R.string.days_suggested))
        }
    }
}

// ---------------------------------------------------------------- 8. Diet type

@Composable
private fun DietPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    QuestionPage(title = stringResource(R.string.diet_type_title), subtitle = stringResource(R.string.diet_type_body)) {
        ChoiceList {
            DietType.entries.forEach { type ->
                ChoiceCard(
                    title = stringResource(type.labelRes()),
                    description = stringResource(type.descriptionRes()),
                    icon = when (type) {
                        DietType.Veg -> RfIcons.Leaf
                        DietType.VegEggs -> RfIcons.Egg
                        DietType.NonVeg -> RfIcons.Drumstick
                    },
                    iconTint = when (type) {
                        DietType.Veg -> colors.veg
                        DietType.VegEggs -> colors.energyInk
                        DietType.NonVeg -> colors.nonVeg
                    },
                    selected = draft.dietType == type,
                    onClick = { onDraftChange(draft.copy(dietType = type)) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 9. Food style

@Composable
private fun FoodPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    QuestionPage(title = stringResource(R.string.food_title), subtitle = stringResource(R.string.food_body)) {
        ChoiceList {
            FoodStyle.entries.forEach { style ->
                ChoiceCard(
                    title = stringResource(style.labelRes()),
                    description = stringResource(style.descriptionRes()),
                    icon = when (style) {
                        FoodStyle.Pakistani -> RfIcons.Handi
                        FoodStyle.International -> RfIcons.Language
                        FoodStyle.Mixed -> RfIcons.Diet
                    },
                    selected = draft.foodStyle == style,
                    onClick = { onDraftChange(draft.copy(foodStyle = style)) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 10. Plan length (approved mockup)

@Composable
private fun PlanLengthPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit, startDate: LocalDate) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val weeks = draft.planWeeks
    val range = ProfileLimits.PLAN_WEEKS
    fun setWeeks(value: Int) = onDraftChange(draft.copy(planWeeks = value.coerceIn(range)))
    val endDate = startDate.plusDays(weeks * 7L - 1)

    QuestionPage(title = stringResource(R.string.plan_length_title), subtitle = stringResource(R.string.plan_length_body)) {
        RfCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    StepperButton(
                        icon = RfIcons.Minus,
                        description = stringResource(R.string.cd_fewer_weeks),
                        enabled = weeks > range.first,
                        filled = false,
                        onClick = { setWeeks(weeks - 1) },
                    )
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = weeks.toString(),
                            style = EnglishTypography.displaySmall.copy(fontSize = 64.sp, lineHeight = 68.sp, letterSpacing = (-1.9).sp),
                            color = colors.primaryInk,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                        Text(
                            text = pluralStringResource(R.plurals.weeks_unit, weeks),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkSecondary,
                        )
                    }
                    StepperButton(
                        icon = RfIcons.Plus,
                        description = stringResource(R.string.cd_more_weeks),
                        enabled = weeks < range.last,
                        filled = true,
                        onClick = { setWeeks(weeks + 1) },
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.background)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(imageVector = RfIcons.Plan, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.plan_length_summary, weeks * 7, endDate.planDate(locale)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.plan_length_popular))
            Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QUICK_PLAN_WEEKS.forEach { value ->
                    val selected = value == weeks
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.primary else colors.surface)
                            .border(1.5.dp, if (selected) colors.primary else colors.line, RoundedCornerShape(14.dp))
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { setWeeks(value) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = value.toString(),
                            style = EnglishTypography.titleSmall,
                            color = if (selected) colors.onPrimary else colors.ink,
                        )
                    }
                }
            }
        }

        if (weeks < 4) {
            TipBox(
                icon = RfIcons.Progress,
                title = stringResource(R.string.plan_tip_short_title),
                body = stringResource(R.string.plan_tip_short_body),
            )
        } else {
            val recoveryWeeks = weeks / 4
            TipBox(
                icon = RfIcons.Progress,
                title = stringResource(R.string.plan_tip_long_title),
                body = pluralStringResource(R.plurals.plan_tip_long_body, recoveryWeeks, recoveryWeeks),
            )
        }
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (filled) colors.primary else colors.surfaceAlt,
        contentColor = if (filled) colors.onPrimary else colors.ink,
        modifier = Modifier
            .size(56.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

// ---------------------------------------------------------------- 11. Reminder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderPage(draft: OnboardingDraft, onDraftChange: (OnboardingDraft) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val context = LocalContext.current
    val latestDraft by rememberUpdatedState(draft)
    val latestOnChange by rememberUpdatedState(onDraftChange)

    QuestionPage(title = stringResource(R.string.reminder_title), subtitle = stringResource(R.string.reminder_body)) {
        RfCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .toggleable(value = draft.remindersOn, role = Role.Switch, onValueChange = {
                        onDraftChange(draft.copy(remindersOn = it))
                    })
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconTile(icon = RfIcons.Bell, selected = false)
                Text(
                    text = stringResource(R.string.reminder_toggle),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = draft.remindersOn,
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
        }

        AnimatedVisibility(
            visible = draft.remindersOn,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val timeState = rememberTimePickerState(
                initialHour = draft.reminderMinuteOfDay / 60,
                initialMinute = draft.reminderMinuteOfDay % 60,
                is24Hour = DateFormat.is24HourFormat(context),
            )
            LaunchedEffect(timeState) {
                snapshotFlow { timeState.hour * 60 + timeState.minute }.collect { minuteOfDay ->
                    if (minuteOfDay != latestDraft.reminderMinuteOfDay) {
                        latestOnChange(latestDraft.copy(reminderMinuteOfDay = minuteOfDay))
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = timeState,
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
            }
        }
    }
}

// ---------------------------------------------------------------- Review

@Composable
private fun ReviewPage(
    draft: OnboardingDraft,
    language: AppLanguage,
    startDate: LocalDate,
    onEdit: (OnboardingPage) -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val separator = locale.listSeparator()
    val dot = " · "
    val notSet = stringResource(R.string.review_not_set)

    val about = buildList {
        draft.sex?.let { add(stringResource(it.labelRes())) }
        draft.ageYears?.let { add(pluralStringResource(R.plurals.age_years, it, it)) }
        draft.heightCm?.let { cm ->
            add(
                keepLeftToRight(
                    when (draft.heightUnit) {
                        HeightUnit.Cm -> "${cm.roundToInt()} cm"
                        HeightUnit.FeetInches -> OnboardingDraft.cmToFeetInches(cm).let { (ft, inch) -> "$ft ft $inch in" }
                    },
                ),
            )
        }
        draft.weightKg?.let { add(keepLeftToRight("${draft.weightText} ${if (draft.weightUnit == WeightUnit.Kg) "kg" else "lb"}")) }
    }.joinToString(dot).ifEmpty { notSet }

    val place = draft.place?.let { place ->
        val placeLabel = stringResource(place.labelRes())
        if (!place.usesHomeEquipment) {
            placeLabel
        } else {
            val items = draft.equipment.sortedBy { it.ordinal }.map { stringResource(it.labelRes()) }
            placeLabel + dot + (items.joinToString(separator).ifEmpty { stringResource(R.string.review_no_equipment) })
        }
    } ?: notSet

    val days = draft.trainingDays.sorted().joinToString(separator) { it.shortName(locale) }.ifEmpty { notSet }

    val reminder = when {
        !draft.reminderChosen -> notSet
        draft.remindersOn -> {
            val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"
            LocalTime.of(draft.reminderMinuteOfDay / 60, draft.reminderMinuteOfDay % 60)
                .format(DateTimeFormatter.ofPattern(pattern, locale))
        }
        else -> stringResource(R.string.review_reminder_off)
    }

    val planLength = if (!draft.planLengthChosen) {
        notSet
    } else {
        stringResource(
            R.string.review_plan_ends,
            pluralStringResource(R.plurals.weeks_count, draft.planWeeks, draft.planWeeks),
            startDate.plusDays(draft.planWeeks * 7L - 1).planDate(locale),
        )
    }

    val rows = listOf(
        Triple(R.string.review_language, stringResource(if (language == AppLanguage.Urdu) R.string.language_urdu else R.string.language_english), OnboardingPage.Language),
        Triple(R.string.review_name, draft.name.trim().ifEmpty { notSet }, OnboardingPage.Name),
        Triple(R.string.review_about, about, OnboardingPage.Body),
        Triple(R.string.review_goal, draft.goal?.let { stringResource(it.labelRes()) } ?: notSet, OnboardingPage.Goal),
        Triple(R.string.review_level, draft.level?.let { stringResource(it.labelRes()) } ?: notSet, OnboardingPage.Level),
        Triple(R.string.review_place, place, OnboardingPage.Place),
        Triple(R.string.review_days, days, OnboardingPage.Days),
        Triple(R.string.review_diet, draft.dietType?.let { stringResource(it.labelRes()) } ?: notSet, OnboardingPage.Diet),
        Triple(R.string.review_food, draft.foodStyle?.let { stringResource(it.labelRes()) } ?: notSet, OnboardingPage.Food),
        Triple(R.string.review_plan_length, planLength, OnboardingPage.PlanLength),
        Triple(R.string.review_reminder, reminder, OnboardingPage.Reminder),
    )

    // With answers still missing (a new plan after "Delete plan"), say what to do.
    val reviewBody = if (draft.isComplete(OnboardingPage.Review)) R.string.review_body else R.string.review_body_missing
    QuestionPage(title = stringResource(R.string.review_title), subtitle = stringResource(reviewBody)) {
        RfCard {
            rows.forEachIndexed { index, (labelRes, value, target) ->
                if (index > 0) HorizontalDivider(color = colors.line)
                ReviewRow(
                    label = stringResource(labelRes),
                    value = value,
                    missing = !draft.isComplete(target),
                    onClick = { onEdit(target) },
                )
            }
        }
        Text(
            text = stringResource(R.string.review_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
            textAlign = TextAlign.Start,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surfaceAlt)
                .padding(16.dp),
        )
    }
}

@Composable
private fun ReviewRow(label: String, value: String, missing: Boolean, onClick: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = if (missing) MaterialTheme.colorScheme.error else colors.ink,
            )
        }
        Icon(
            imageVector = RfIcons.ChevronForward,
            contentDescription = null,
            tint = colors.inkSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}
