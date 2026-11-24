package io.github.mohtasimijaz.routinefitness.ui.player

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.data.log.forPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.progress.Badge
import io.github.mohtasimijaz.routinefitness.domain.progress.Celebration
import io.github.mohtasimijaz.routinefitness.domain.progress.Milestones
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.fullName
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.sin
import kotlin.random.Random

/**
 * The finish screen: what was done, any new badge, the streak, the next badge and the next
 * workout, with confetti and a Share button (a picture of the result card).
 * Everything shown is worked out from the saved workouts, so it is always true.
 */
@Composable
internal fun FinishCelebration(
    active: ActiveWorkout,
    plan: FitnessPlan,
    sessions: List<WorkoutSession>,
    onDone: () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val state = active.state ?: return
    val doneSets = active.rules.doneSets(state)
    // Worked out once, from the workouts finished before this one started.
    val celebration = remember(active) {
        fun List<WorkoutSession>.days() = filter { (it.finishedAtMillis ?: Long.MAX_VALUE) < active.startedAtMs }
            .map { LocalDate.ofEpochDay(it.epochDay) }.toSet()
        Milestones.celebrate(
            plan = plan,
            date = active.date,
            counted = doneSets > 0,
            allBefore = sessions.days(),
            planBefore = sessions.forPlan(plan.profile.planCreatedAtMillis).days(),
        )
    }
    if (!celebration.counted) {
        NothingSaved(onDone)
        return
    }
    val minutes = (((active.finishedAtMs ?: System.currentTimeMillis()) - active.startedAtMs) / 60_000).toInt().coerceAtLeast(1)
    val workoutName = stringResource(active.workout.dayType.labelRes())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shareCard = rememberGraphicsLayer()
    val shareText = pluralStringResource(R.plurals.share_text, celebration.totalWorkouts, workoutName, celebration.totalWorkouts)
    val chooserTitle = stringResource(R.string.share_chooser_title)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 32.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The part that is shared as a picture (with the screen margin inside it, so the picture has a border).
            Column(
                modifier = Modifier
                    .drawWithContent {
                        shareCard.record { this@drawWithContent.drawContent() }
                        drawLayer(shareCard)
                    }
                    .background(colors.background)
                    .padding(horizontal = ScreenHorizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.finish_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.finish_summary, workoutName, minutes, doneSets, active.rules.totalSets),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                val badge = celebration.newBadges.firstOrNull()
                val nextLine = nextWorkoutText(plan, active.date)
                if (badge != null) {
                    BadgeCard(badge, more = celebration.newBadges.drop(1))
                    StreakCard(celebration, nextLine)
                } else {
                    StreakHero(celebration, nextLine)
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                celebration.nextBadge?.let { NextBadgeCard(it, celebration.totalWorkouts) }

                Spacer(Modifier.height(8.dp))
                RfPrimaryButton(text = stringResource(R.string.action_back_today), onClick = onDone, trailingIcon = RfIcons.ArrowForward)
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val picture = shareCard.toImageBitmap().asAndroidBitmap()
                            shareImage(context, picture, shareText, chooserTitle)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.lineStrong),
                ) {
                    Icon(imageVector = RfIcons.Share, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.action_share), style = MaterialTheme.typography.titleSmall, color = colors.ink)
                }
            }
        }
        Confetti()
    }
}

/** A new badge: gold medal on the brick-red card. */
@Composable
private fun BadgeCard(badge: Badge, more: List<Badge>) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.heroBrush)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(colors.heroButton, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = RfIcons.Award, contentDescription = null, tint = colors.heroButtonContent, modifier = Modifier.size(34.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = stringResource(R.string.badge_new), style = MaterialTheme.typography.labelMedium, color = colors.heroSubtle)
            Text(text = stringResource(badge.titleRes()), style = MaterialTheme.typography.titleLarge, color = colors.heroContent)
            Text(text = stringResource(badge.lineRes()), style = MaterialTheme.typography.bodySmall, color = colors.heroSubtle)
            if (more.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.badge_also, more.map { stringResource(it.titleRes()) }.joinToString(", ")),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.heroButton,
                )
            }
        }
    }
}

/** No new badge: the streak is the star. */
@Composable
private fun StreakHero(celebration: Celebration, nextLine: String) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.heroBrush)
            .padding(vertical = 22.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(imageVector = RfIcons.Flame, contentDescription = null, tint = colors.heroButton, modifier = Modifier.size(40.dp))
            Text(text = celebration.streak.toString(), style = MaterialTheme.typography.displaySmall, color = colors.heroContent)
        }
        Text(text = streakTitle(celebration), style = MaterialTheme.typography.titleMedium, color = colors.heroContent, textAlign = TextAlign.Center)
        Text(text = nextLine, style = MaterialTheme.typography.bodySmall, color = colors.heroSubtle, textAlign = TextAlign.Center)
    }
}

/** With a badge: the streak and the next workout in a small gold card. */
@Composable
private fun StreakCard(celebration: Celebration, nextLine: String) {
    val colors = RoutineFitnessTheme.colors
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.energySoft) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = RfIcons.Flame, contentDescription = null, tint = colors.energyInk, modifier = Modifier.size(26.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = streakTitle(celebration), style = MaterialTheme.typography.titleSmall, color = colors.energyInk)
                Text(text = nextLine, style = MaterialTheme.typography.bodySmall, color = colors.ink)
            }
        }
    }
}

@Composable
private fun streakTitle(celebration: Celebration): String = when {
    celebration.streak <= 1 -> stringResource(R.string.streak_started)
    celebration.newBestStreak -> pluralStringResource(R.plurals.streak_best, celebration.streak, celebration.streak)
    else -> pluralStringResource(R.plurals.streak_in_a_row, celebration.streak, celebration.streak)
}

@Composable
private fun nextWorkoutText(plan: FitnessPlan, date: LocalDate): String {
    val next = plan.nextWorkoutAfter(date)
    val workout = next?.workout ?: return stringResource(R.string.finish_last_workout)
    return stringResource(R.string.today_next_workout, next.date.dayOfWeek.fullName(currentLocale()), stringResource(workout.dayType.labelRes()))
}

@Composable
private fun NextBadgeCard(badge: Badge, total: Int) {
    val colors = RoutineFitnessTheme.colors
    val target = badge.workouts ?: return
    RfCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.badge_next, stringResource(badge.titleRes())),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.badge_progress, total, target),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            LinearProgressIndicator(
                progress = { total.toFloat() / target },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colors.primary,
                trackColor = colors.line,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

/** "Finish now" before any set was done: nothing was saved, so nothing is celebrated. */
@Composable
private fun NothingSaved(onDone: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 48.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.finish_nothing_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.finish_nothing_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        RfPrimaryButton(text = stringResource(R.string.action_back_today), onClick = onDone, trailingIcon = RfIcons.ArrowForward)
    }
}

/** One burst of confetti falling from the top (skipped when the phone's animations are off). */
@Composable
private fun Confetti() {
    val context = LocalContext.current
    val animationsOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    if (!animationsOn) return
    val colors = RoutineFitnessTheme.colors
    val palette = listOf(colors.primary, colors.heroButton, colors.walk, colors.protein, colors.fat)
    val pieces = remember {
        val random = Random(7)
        List(70) {
            ConfettiPiece(
                x = random.nextFloat(),
                delay = random.nextFloat() * 0.35f,
                speed = 0.75f + random.nextFloat() * 0.5f,
                sway = 6f + random.nextFloat() * 14f,
                spin = random.nextFloat() * 720f - 360f,
                colorIndex = it % 5,
            )
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(durationMillis = 2800, easing = LinearEasing)) }
    if (progress.value >= 1f) return
    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = progress.value
        val pieceWidth = 7.dp.toPx()
        val pieceHeight = 12.dp.toPx()
        pieces.forEach { piece ->
            val local = ((t - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (local <= 0f) return@forEach
            val y = -pieceHeight + local * size.height * piece.speed
            val x = piece.x * size.width + sin(local * 12f + piece.x * 6f) * piece.sway.dp.toPx()
            val fade = if (local > 0.75f) (1f - local) / 0.25f else 1f
            rotate(degrees = piece.spin * local, pivot = Offset(x, y)) {
                drawRect(
                    color = palette[piece.colorIndex].copy(alpha = fade),
                    topLeft = Offset(x - pieceWidth / 2, y - pieceHeight / 2),
                    size = Size(pieceWidth, pieceHeight),
                )
            }
        }
    }
}

private data class ConfettiPiece(val x: Float, val delay: Float, val speed: Float, val sway: Float, val spin: Float, val colorIndex: Int)

/** Saves the picture in the app's cache and opens Android's share menu (no permission needed). */
private suspend fun shareImage(context: Context, picture: Bitmap, text: String, chooserTitle: String) {
    val file = withContext(Dispatchers.IO) {
        File(context.cacheDir, "shared").apply { mkdirs() }.resolve("workout.png").also { file ->
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}

@StringRes
private fun Badge.titleRes(): Int = when (this) {
    Badge.FirstWorkout -> R.string.badge_first_title
    Badge.Workouts5 -> R.string.badge_5_title
    Badge.Workouts10 -> R.string.badge_10_title
    Badge.Workouts25 -> R.string.badge_25_title
    Badge.Workouts50 -> R.string.badge_50_title
    Badge.Workouts100 -> R.string.badge_100_title
    Badge.PerfectWeek -> R.string.badge_week_title
    Badge.HalfPlan -> R.string.badge_half_title
    Badge.FullPlan -> R.string.badge_full_title
}

@StringRes
private fun Badge.lineRes(): Int = when (this) {
    Badge.FirstWorkout -> R.string.badge_first_line
    Badge.Workouts5 -> R.string.badge_5_line
    Badge.Workouts10 -> R.string.badge_10_line
    Badge.Workouts25 -> R.string.badge_25_line
    Badge.Workouts50 -> R.string.badge_50_line
    Badge.Workouts100 -> R.string.badge_100_line
    Badge.PerfectWeek -> R.string.badge_week_line
    Badge.HalfPlan -> R.string.badge_half_line
    Badge.FullPlan -> R.string.badge_full_line
}
