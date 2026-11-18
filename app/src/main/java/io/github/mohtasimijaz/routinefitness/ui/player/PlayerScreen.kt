package io.github.mohtasimijaz.routinefitness.ui.player

import io.github.mohtasimijaz.routinefitness.i18n.keepLeftToRight
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringArrayResource
import io.github.mohtasimijaz.routinefitness.data.library.ExerciseGuide
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutLogDao
import io.github.mohtasimijaz.routinefitness.data.profile.Units
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.player.Part
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerItem
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerPhase
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerState
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingDraft
import io.github.mohtasimijaz.routinefitness.ui.picture.ExercisePicture
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.amountText
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.ceil
import io.github.mohtasimijaz.routinefitness.ui.components.RfAlertDialog

/** The guided workout: one exercise at a time, with set tracking, rest and countdowns. */
@Composable
fun PlayerScreen(
    plan: FitnessPlan?,
    date: LocalDate,
    dao: WorkoutLogDao,
    weightUnit: WeightUnit,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onExit: () -> Unit,
) {
    val workout = plan?.day(date)?.workout
    if (workout == null) {
        PlanLoading()
        return
    }
    val planCreatedAt = plan?.profile?.planCreatedAtMillis ?: 0L
    val active = remember(date, workout, planCreatedAt) { ActiveWorkouts.get(date, workout, dao, planCreatedAt) }
    // Coming back to a paused workout: continue where it stopped.
    LaunchedEffect(active) { active.resumeIfPaused() }

    // Sound and buzz cues.
    val context = LocalContext.current
    val cues = remember { WorkoutCues(context) }
    val sound by rememberUpdatedState(soundOn)
    DisposableEffect(active, cues) {
        active.onCue = { cues.play(it, sound) }
        onDispose {
            active.onCue = {}
            cues.release()
        }
    }

    // The screen stays on during a workout.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // A steady clock for timers and the elapsed time.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(active) {
        while (true) {
            now = System.currentTimeMillis()
            active.tick(now)
            delay(200)
        }
    }

    var confirmEnd by remember { mutableStateOf(false) }
    val state = active.state
    val finished = state?.phase == PlayerPhase.Finished
    val leave = {
        ActiveWorkouts.clear(active)
        onExit()
    }
    // Pause: keep the workout (not cleared) and go back to the app; Today shows "Continue workout".
    val pauseAndLeave = {
        active.pause()
        onExit()
    }
    BackHandler { if (finished) leave() else confirmEnd = true }

    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        when {
            state == null -> PlanLoading()
            finished -> FinishView(active, onDone = leave)
            else -> PlayerView(
                active = active,
                state = state,
                now = now,
                weightUnit = weightUnit,
                soundOn = soundOn,
                onToggleSound = onToggleSound,
                onOpenExercise = onOpenExercise,
                onEnd = { confirmEnd = true },
            )
        }
    }

    if (confirmEnd && !finished) {
        // Three choices: pause (leave and come back), finish now, or keep going.
        RfAlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text(stringResource(R.string.player_end_title)) },
            text = { Text(stringResource(R.string.player_end_body)) },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RfPrimaryButton(
                        text = stringResource(R.string.player_pause_workout),
                        onClick = {
                            confirmEnd = false
                            pauseAndLeave()
                        },
                        trailingIcon = RfIcons.Pause,
                    )
                    OutlinedButton(
                        onClick = {
                            confirmEnd = false
                            active.finishNow()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.lineStrong),
                    ) { Text(stringResource(R.string.player_end_confirm), style = MaterialTheme.typography.titleSmall, color = colors.ink) }
                    TextButton(onClick = { confirmEnd = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.player_keep_going), color = colors.inkSecondary)
                    }
                }
            },
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.inkSecondary,
        )
    }
}

@Composable
private fun ColumnScope.PlayerView(
    active: ActiveWorkout,
    state: PlayerState,
    now: Long,
    weightUnit: WeightUnit,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onEnd: () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val item = active.items[state.itemIndex]
    val next = active.rules.nextItem(state)

    // Top bar: end, title with progress and time, sound.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RfIconButton(icon = RfIcons.Close, contentDescription = stringResource(R.string.cd_end_workout), onClick = onEnd)
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(active.workout.dayType.labelRes()),
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                maxLines = 1,
            )
            Text(
                text = stringResource(
                    R.string.player_exercise_of,
                    state.itemIndex + 1,
                    active.items.size,
                    clock(now - active.startedAtMs),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
                maxLines = 1,
            )
        }
        RfIconButton(
            icon = if (soundOn) RfIcons.SoundOn else RfIcons.SoundOff,
            contentDescription = stringResource(if (soundOn) R.string.cd_sound_on else R.string.cd_sound_off),
            onClick = onToggleSound,
        )
    }

    // One segment per exercise.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenHorizontalPadding, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        active.items.forEach { entry ->
            val fraction = (state.doneSets(entry.index).toFloat() / entry.sets).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(if (entry.index == state.itemIndex) colors.primarySoft else colors.line),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PictureCard(item, onHowTo = { onOpenExercise(item.exercise.id) })

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(item.exercise.nameRes),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(item.part.labelRes()) + " · " + item.planned.amountText(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }

        // A short description of how to do it (the how-to steps as one paragraph).
        ExerciseGuide.forExercise(item.exercise.id)?.let { guide ->
            Text(
                text = stringArrayResource(guide.steps).joinToString(" "),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }

        // How heavy to go, for main exercises done with weights, machines or bands.
        if (item.part == Part.Main && item.exercise.measure == Measure.Reps && item.exercise.usesLoad) {
            Text(
                text = stringResource(R.string.player_weight_tip),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }

        if (item.part == Part.Main) {
            SetsCard(active, item, state, weightUnit)
        }

        if (next != null) {
            UpNext(item, next, state)
        }
        Spacer(Modifier.height(4.dp))
    }

    ActionArea(active, item, state, now)
}

/** The exercise's moving picture on its soft green card. */
@Composable
private fun PictureCard(item: PlayerItem, onHowTo: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(colors.illustrationBackground, lerp(colors.illustrationBackground, colors.illustrationFloor, 0.45f)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        ExercisePicture(
            exercise = item.exercise,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 6.dp),
        )
        Pill(
            text = stringResource(item.part.labelRes()),
            background = colors.surface,
            content = colors.primaryInk,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
        )
        TextButton(
            onClick = onHowTo,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp),
        ) {
            Text(stringResource(R.string.action_how_to), style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
            Spacer(Modifier.width(4.dp))
            Icon(imageVector = RfIcons.ChevronForward, contentDescription = null, tint = colors.primaryInk, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SetsCard(active: ActiveWorkout, item: PlayerItem, state: PlayerState, weightUnit: WeightUnit) {
    val colors = RoutineFitnessTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            (1..item.sets).forEach { set ->
                if (set > 1) HorizontalDivider(color = colors.line)
                val isDone = set <= state.doneSets(item.index)
                val isNow = set == state.setNumber && !isDone
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isNow) colors.primarySoft else colors.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SetMark(isDone = isDone, isNow = isNow)
                        Text(
                            text = stringResource(if (isNow) R.string.player_set_now else R.string.player_set, set),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isDone) colors.inkSecondary else colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = setSummary(active, item, weightUnit),
                            style = EnglishTypography.labelLarge,
                            color = if (isNow) colors.primaryInk else colors.inkSecondary,
                        )
                    }
                    if (isNow && state.phase == PlayerPhase.Ready) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (item.exercise.measure == Measure.Reps) {
                                val reps = active.repsDraft[item.index] ?: item.planned.target
                                Stepper(
                                    label = stringResource(R.string.player_reps),
                                    value = reps.toString(),
                                    onMinus = { active.setReps(item.index, reps - 1) },
                                    onPlus = { active.setReps(item.index, reps + 1) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (item.usesWeight) {
                                WeightControl(active, item, weightUnit, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetMark(isDone: Boolean, isNow: Boolean) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(
                color = when {
                    isDone -> colors.primary
                    isNow -> colors.surface
                    else -> colors.surfaceAlt
                },
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isDone) {
            Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(15.dp))
        } else if (isNow) {
            Box(Modifier.size(8.dp).background(colors.primary, CircleShape))
        }
    }
}

/** "10 × 12 kg", "10 reps", "30 s". */
@Composable
private fun setSummary(active: ActiveWorkout, item: PlayerItem, unit: WeightUnit): String {
    val amount = when (item.exercise.measure) {
        Measure.Reps -> (active.repsDraft[item.index] ?: item.planned.target).toString()
        Measure.Seconds -> stringResource(R.string.amount_single_seconds, item.planned.target)
        Measure.Minutes -> stringResource(R.string.amount_minutes, item.planned.target)
    }
    val kg = if (item.usesWeight) active.weightKg[item.index] else null
    return if (kg == null) amount else "$amount × ${weightText(kg, unit)}"
}

@Composable
private fun WeightControl(active: ActiveWorkout, item: PlayerItem, unit: WeightUnit, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    val kg = active.weightKg[item.index]
    val stepKg = if (unit == WeightUnit.Kg) 1.0 else 2.5 / Units.LB_PER_KG
    if (kg == null) {
        OutlinedButton(
            onClick = { active.setWeight(item.index, if (unit == WeightUnit.Kg) 5.0 else 10 / Units.LB_PER_KG) },
            modifier = modifier.heightIn(min = 56.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.lineStrong),
        ) {
            Icon(imageVector = RfIcons.Plus, contentDescription = null, tint = colors.primaryInk, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = stringResource(R.string.player_add_weight), style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
        }
    } else {
        Stepper(
            label = stringResource(R.string.player_weight),
            value = weightText(kg, unit),
            onMinus = { active.setWeight(item.index, (kg - stepKg).coerceAtLeast(0.0)) },
            onPlus = { active.setWeight(item.index, kg + stepKg) },
            modifier = modifier,
        )
    }
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(RfIcons.Minus, stringResource(R.string.cd_less) + " " + label, onMinus)
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = value, style = EnglishTypography.titleMedium, color = colors.ink, maxLines = 1)
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, maxLines = 1)
            }
            StepButton(RfIcons.Plus, stringResource(R.string.cd_more) + " " + label, onPlus)
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceAlt,
        contentColor = colors.ink,
        modifier = Modifier
            .size(44.dp)
            .semantics { this.contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun UpNext(current: PlayerItem, next: PlayerItem, state: PlayerState) {
    val colors = RoutineFitnessTheme.colors
    val lastSetHere = state.setNumber >= current.sets
    val restBefore = if (lastSetHere && next.part == Part.Main) current.restSeconds else 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceAlt)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (restBefore > 0) stringResource(R.string.player_up_next_rest, restBefore) else stringResource(R.string.player_up_next),
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
            )
            Text(text = stringResource(next.exercise.nameRes), style = MaterialTheme.typography.titleSmall, color = colors.ink)
        }
        Text(text = next.planned.amountText(), style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
    }
}

/** The bottom of the screen: the main action for whatever is happening now. */
@Composable
private fun ActionArea(active: ActiveWorkout, item: PlayerItem, state: PlayerState, now: Long) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (val phase = state.phase) {
            is PlayerPhase.Resting -> {
                Text(text = stringResource(R.string.player_rest), style = MaterialTheme.typography.labelLarge, color = colors.inkSecondary)
                BigClock(phase.remainingMs(now))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = active::addRest,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.lineStrong),
                    ) { Text(stringResource(R.string.player_add_rest), style = MaterialTheme.typography.titleSmall, color = colors.ink) }
                    RfPrimaryButton(
                        text = stringResource(R.string.player_skip_rest),
                        onClick = active::skipRest,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            is PlayerPhase.Timing -> {
                if (active.rules.isSecondSide(state, now)) {
                    Pill(text = stringResource(R.string.player_switch_sides), background = colors.energySoft, content = colors.energyInk)
                }
                BigClock(phase.remainingMs(now))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = if (phase.isPaused) active::resumeTimer else active::pauseTimer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.lineStrong),
                    ) {
                        Icon(
                            imageVector = if (phase.isPaused) RfIcons.Play else RfIcons.Pause,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(if (phase.isPaused) R.string.player_resume else R.string.player_pause),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink,
                        )
                    }
                    RfPrimaryButton(
                        text = stringResource(R.string.player_done),
                        onClick = active::completeSet,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            else -> {
                val itemDone = active.rules.isItemDone(state)
                when {
                    // Came back to an exercise that is already finished: just look, then carry on.
                    itemDone -> {
                        Text(
                            text = stringResource(R.string.player_already_done),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryInk,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = active::redoItem,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, colors.lineStrong),
                            ) { Text(stringResource(R.string.player_do_again), style = MaterialTheme.typography.titleSmall, color = colors.ink) }
                            RfPrimaryButton(
                                text = stringResource(R.string.player_next_exercise),
                                onClick = active::skipItem,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    item.isTimed -> {
                        BigClock(item.timerSeconds * 1000L)
                        RfPrimaryButton(text = stringResource(R.string.player_start), onClick = active::startTimer, trailingIcon = RfIcons.Play)
                    }
                    else -> RfPrimaryButton(
                        text = if (item.restSeconds > 0) {
                            stringResource(R.string.player_set_done_rest, item.restSeconds)
                        } else {
                            stringResource(R.string.player_done)
                        },
                        onClick = active::completeSet,
                        trailingIcon = RfIcons.Check,
                    )
                }
                // Previous on the start side, Skip on the end side (mirrored in Urdu).
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (state.itemIndex > 0) {
                        TextButton(onClick = active::previousItem) {
                            Icon(imageVector = RfIcons.Back, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.player_previous), style = MaterialTheme.typography.labelLarge, color = colors.inkSecondary)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!itemDone) {
                        TextButton(onClick = active::skipItem) {
                            Text(stringResource(R.string.player_skip_exercise), style = MaterialTheme.typography.labelLarge, color = colors.inkSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigClock(ms: Long) {
    Text(
        text = clock(ms, roundUp = true),
        style = EnglishTypography.displaySmall.copy(fontSize = 52.sp, lineHeight = 58.sp),
        color = RoutineFitnessTheme.colors.ink,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

// ------------------------------------------------------------ Finish

@Composable
private fun FinishView(active: ActiveWorkout, onDone: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val state = active.state ?: return
    val minutes = (((active.finishedAtMs ?: System.currentTimeMillis()) - active.startedAtMs) / 60_000).coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 48.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(colors.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(46.dp))
        }
        Text(
            text = stringResource(R.string.finish_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.finish_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            FinishStat(value = stringResource(R.string.amount_minutes, minutes.toInt()), label = stringResource(R.string.finish_time), Modifier.weight(1f))
            FinishStat(
                value = "${active.rules.doneSets(state)}/${active.rules.totalSets}",
                label = stringResource(R.string.finish_sets),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.weight(1f))
        RfPrimaryButton(text = stringResource(R.string.action_back_today), onClick = onDone, trailingIcon = RfIcons.ArrowForward)
    }
}

@Composable
private fun FinishStat(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = EnglishTypography.headlineSmall, color = colors.primaryInk)
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
    }
}

// ------------------------------------------------------------ Helpers

private fun Part.labelRes(): Int = when (this) {
    Part.WarmUp -> R.string.workout_warm_up
    Part.Main -> R.string.workout_main
    Part.Finisher -> R.string.plan_finisher
    Part.Stretch -> R.string.workout_stretch
}

/** "18:42"; with [roundUp], a countdown shows 0:01 until it really reaches zero. */
private fun clock(ms: Long, roundUp: Boolean = false): String {
    val totalSeconds = if (roundUp) ceil(ms / 1000.0).toLong() else ms / 1000
    val s = totalSeconds.coerceAtLeast(0)
    return "%d:%02d".format(java.util.Locale.US, s / 60, s % 60)
}

/** Weight in the user's unit: "12 kg", "26.5 lb". */
private fun weightText(kg: Double, unit: WeightUnit): String = keepLeftToRight(plainWeightText(kg, unit))

private fun plainWeightText(kg: Double, unit: WeightUnit): String = when (unit) {
    WeightUnit.Kg -> OnboardingDraft.formatOneDecimal(kg) + " kg"
    WeightUnit.Lb -> OnboardingDraft.formatOneDecimal(kg * Units.LB_PER_KG) + " lb"
}
