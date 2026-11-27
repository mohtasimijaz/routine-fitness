package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.library.Exercise
import io.github.mohtasimijaz.routinefitness.data.library.ExerciseGuide
import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import io.github.mohtasimijaz.routinefitness.data.library.Gear
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.data.library.extraLabelRes
import io.github.mohtasimijaz.routinefitness.data.library.labelRes
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.labelRes
import io.github.mohtasimijaz.routinefitness.ui.picture.ExercisePicture
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.SectionTitle
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme

/** One exercise: moving picture, what it works, how to do it and common mistakes. */
@Composable
fun ExerciseScreen(exerciseId: String, onBack: () -> Unit) {
    val exercise = ExerciseLibrary.byId(exerciseId) ?: return
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        val photo = Photos.exercise(exercise.id)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(colors.illustrationBackground),
        ) {
            if (photo != null) {
                // A real photo of the exercise; the moving drawing follows below.
                RfPhoto(photo, contentDescription = stringResource(exercise.nameRes), modifier = Modifier.fillMaxSize())
            } else {
                ExercisePicture(
                    exercise = exercise,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 40.dp, bottom = 8.dp),
                )
            }
            RfIconButton(
                icon = RfIcons.Back,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                modifier = Modifier.padding(16.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenHorizontalPadding)
                .padding(top = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = stringResource(exercise.nameRes),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Chips(exercise)
            if (photo != null) {
                // With a photo on top, the moving drawing still shows the whole movement step by step.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = stringResource(R.string.exercise_how_it_moves))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.illustrationBackground),
                    ) {
                        ExercisePicture(exercise = exercise, modifier = Modifier.fillMaxSize().padding(vertical = 8.dp))
                    }
                }
            }
            ExerciseGuide.forExercise(exercise.id)?.let { guide ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(title = stringResource(R.string.exercise_how_to))
                    stringArrayResource(guide.steps).forEachIndexed { index, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(colors.primarySoft, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = (index + 1).toString(), style = EnglishTypography.labelMedium, color = colors.primaryInk)
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.energySoft)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.exercise_mistakes),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.energyInk,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(text = stringResource(guide.mistakes), style = MaterialTheme.typography.bodySmall, color = colors.ink)
                }
            }
        }
    }
}

/** Muscles, equipment, level and where it can be done. */
@Composable
private fun Chips(exercise: Exercise) {
    val colors = RoutineFitnessTheme.colors
    val gear = when (exercise.gear) {
        Gear.None -> stringResource(R.string.review_no_equipment)
        else -> exercise.gear.homeEquipment?.let { stringResource(it.labelRes()) }
            ?: exercise.gear.extraLabelRes()?.let { stringResource(it) }
            ?: ""
    }
    val venue = when {
        exercise.venues.size > 1 -> stringResource(R.string.exercise_home_and_gym)
        Venue.Home in exercise.venues -> stringResource(R.string.place_home)
        else -> stringResource(R.string.place_gym)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            exercise.muscles.forEach { muscle ->
                Pill(text = stringResource(muscle.labelRes()), background = colors.primarySoft, content = colors.primaryInk)
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(gear, stringResource(exercise.level.labelRes()), venue).filter { it.isNotBlank() }.forEach {
                Pill(text = it, background = colors.surfaceAlt, content = colors.inkSecondary)
            }
        }
    }
}
