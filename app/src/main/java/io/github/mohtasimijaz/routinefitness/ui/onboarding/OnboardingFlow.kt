package io.github.mohtasimijaz.routinefitness.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.i18n.AppLanguage
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate

/**
 * The first-launch setup: welcome, 11 short questions, then a review page.
 *
 * @param savedProfile null on first launch. When set, the flow opens on the
 *   review page with the saved answers, for "Change your answers" in Settings.
 * @param onCancel only used when changing answers: leave without saving.
 * @param startFresh "Start a new plan": every answer starts empty, the questions start at step 1,
 *   and the new plan starts today. Back on step 1 leaves without changing anything.
 */
@Composable
fun OnboardingFlow(
    savedProfile: UserProfile?,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onFinish: (UserProfile) -> Unit,
    modifier: Modifier = Modifier,
    onCancel: () -> Unit = {},
    startFresh: Boolean = false,
) {
    val isEditing = savedProfile != null
    var draft by rememberSaveable {
        mutableStateOf(
            savedProfile?.let { OnboardingDraft.from(it).let { draft -> if (startFresh) draft.forNewPlan() else draft } }
                ?: OnboardingDraft(),
        )
    }
    var page by rememberSaveable {
        mutableStateOf(
            when {
                startFresh -> FIRST_QUESTION
                isEditing -> OnboardingPage.Review
                else -> OnboardingPage.Welcome
            },
        )
    }
    // True while the user is changing one answer from the review page:
    // Continue and Back then return straight to the review page.
    var editingFromReview by rememberSaveable { mutableStateOf(false) }

    // A changed plan keeps its original start day; a new one starts today.
    val startDate = if (startFresh || savedProfile == null) LocalDate.now() else savedProfile.startDate

    fun goTo(target: OnboardingPage) {
        draft = draft.visiting(target)
        page = target
    }

    fun goNext() {
        when {
            page == OnboardingPage.Review -> onFinish(draft.toProfile(startDate))
            editingFromReview -> {
                editingFromReview = false
                goTo(OnboardingPage.Review)
            }
            else -> goTo(OnboardingPage.entries[page.ordinal + 1])
        }
    }

    fun goBack() {
        when {
            page == OnboardingPage.Review && isEditing && !startFresh -> onCancel()
            editingFromReview -> {
                editingFromReview = false
                goTo(OnboardingPage.Review)
            }
            // A new plan: Back on step 1 leaves without changing anything.
            page == FIRST_QUESTION && startFresh -> onCancel()
            page.ordinal > 0 -> goTo(OnboardingPage.entries[page.ordinal - 1])
        }
    }

    // System back steps backwards through the questions; on the welcome page it leaves the app.
    BackHandler(enabled = page != OnboardingPage.Welcome) { goBack() }

    val colors = RoutineFitnessTheme.colors
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        AnimatedVisibility(
            visible = page != OnboardingPage.Welcome,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            StepHeader(page = page, onBack = ::goBack)
        }

        AnimatedContent(
            targetState = page,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                // Forward slides in from the reading end (right in English, left in Urdu).
                val forward = targetState.ordinal > initialState.ordinal
                val sign = (if (forward) 1 else -1) * (if (isRtl) -1 else 1)
                (slideInHorizontally(tween(320)) { width -> sign * width / 5 } + fadeIn(tween(320)))
                    .togetherWith(slideOutHorizontally(tween(220)) { width -> -sign * width / 5 } + fadeOut(tween(180)))
            },
            label = "onboardingPage",
        ) { current ->
            OnboardingPageContent(
                page = current,
                draft = draft,
                onDraftChange = { draft = it },
                language = language,
                onLanguageChange = onLanguageChange,
                startDate = startDate,
                onEdit = { target ->
                    editingFromReview = true
                    goTo(target)
                },
                onSubmit = { if (draft.isComplete(page)) goNext() },
            )
        }

        BottomAction(
            page = page,
            draft = draft,
            isEditing = isEditing && !startFresh,
            editingFromReview = editingFromReview,
            onClick = ::goNext,
        )
    }
}

@Composable
private fun StepHeader(page: OnboardingPage, onBack: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val step = page.stepNumber
    val progress by animateFloatAsState(
        targetValue = (step ?: OnboardingPage.STEP_COUNT).toFloat() / OnboardingPage.STEP_COUNT,
        animationSpec = tween(durationMillis = 400),
        label = "onboardingProgress",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RfIconButton(icon = RfIcons.Back, contentDescription = stringResource(R.string.cd_back), onClick = onBack)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (step != null) {
                        stringResource(R.string.onboarding_step_of, step, OnboardingPage.STEP_COUNT)
                    } else {
                        stringResource(R.string.onboarding_review_label)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(page.sectionRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.line)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
    }
}

private fun OnboardingPage.sectionRes(): Int = when (this) {
    OnboardingPage.Welcome, OnboardingPage.Language, OnboardingPage.Name, OnboardingPage.Body ->
        R.string.onboarding_section_about
    OnboardingPage.Goal, OnboardingPage.Level, OnboardingPage.Place, OnboardingPage.Days ->
        R.string.onboarding_section_training
    OnboardingPage.Diet, OnboardingPage.Food -> R.string.onboarding_section_food
    OnboardingPage.PlanLength, OnboardingPage.Reminder, OnboardingPage.Review -> R.string.onboarding_section_plan
}

@Composable
private fun BottomAction(
    page: OnboardingPage,
    draft: OnboardingDraft,
    isEditing: Boolean,
    editingFromReview: Boolean,
    onClick: () -> Unit,
) {
    val label = when {
        page == OnboardingPage.Welcome -> stringResource(R.string.action_get_started)
        page == OnboardingPage.Review && isEditing -> stringResource(R.string.action_save_changes)
        page == OnboardingPage.Review -> stringResource(R.string.action_create_plan)
        editingFromReview -> stringResource(R.string.action_done)
        page == OnboardingPage.Name && draft.name.isBlank() -> stringResource(R.string.action_skip)
        else -> stringResource(R.string.action_continue)
    }
    RfPrimaryButton(
        text = label,
        onClick = onClick,
        enabled = draft.isComplete(page),
        trailingIcon = if (page == OnboardingPage.Review) RfIcons.Check else RfIcons.ArrowForward,
        modifier = Modifier
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 12.dp, bottom = 16.dp),
    )
}

/** "Start a new plan" begins here (step 1); the welcome page is only for the first launch. */
private val FIRST_QUESTION = OnboardingPage.Language
