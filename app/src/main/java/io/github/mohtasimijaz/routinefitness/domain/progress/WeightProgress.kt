package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import kotlin.math.abs

/**
 * Body Mass Index ranges for adults.
 *
 * Healthy range 18.5 to 24.9: World Health Organization (WHO), "A healthy lifestyle – WHO
 * recommendations" and Technical Report Series 894 (2000).
 * For South Asian (and other Asian) adults, health risks start at a lower value: WHO expert
 * consultation, Lancet 2004;363:157-163 (public-health action point 23), and NICE guideline
 * NG246 (2025), which uses 23 for South Asian people.
 */
object BodyMassIndexRange {
    const val HEALTHY_MIN = 18.5
    const val HEALTHY_MAX = 24.9
    const val SOUTH_ASIAN_RISK_FROM = 23.0

    enum class Position { Below, Healthy, Above }

    /** Compared at one decimal, as shown on screen (so 24.94 shows 24.9 and counts as healthy). */
    fun position(bmi: Double): Position {
        val shown = Math.round(bmi * 10) / 10.0
        return when {
            shown < HEALTHY_MIN -> Position.Below
            shown > HEALTHY_MAX -> Position.Above
            else -> Position.Healthy
        }
    }
}

/** The plan's starting weight, the latest weigh-in, and what the change means for the person's goal. */
data class WeightProgress(
    val startEpochDay: Long,
    val startKg: Double,
    /** Null until a weight is logged on a later day than the start. */
    val latestEpochDay: Long?,
    val latestKg: Double?,
    /** Every weight in this plan, oldest first (the start included), for the chart. */
    val points: List<Pair<Long, Double>>,
) {
    val changeKg: Double? get() = latestKg?.let { it - startKg }

    /** The weight to use now (for the Body Mass Index and as the dialog's starting value). */
    val currentKg: Double get() = latestKg ?: startKg

    /** Days between the start and the latest weigh-in. */
    val days: Long? get() = latestEpochDay?.let { it - startEpochDay }

    enum class Direction {
        /** Moving the way the goal needs (or staying steady when steady is the aim). */
        TowardsGoal,
        /** Moving the other way. */
        AwayFromGoal,
        /** Hardly any change yet (losing or building). */
        Same,
    }

    enum class Aim { Lose, Gain, Steady }

    companion object {
        /** Changes smaller than this (shown as 0.0 or ±0.1) count as "about the same". */
        const val SAME_KG = 0.15

        /** "Stay fit" (and "Build muscle" at maintenance) counts as steady within this much. */
        const val STEADY_KG = 1.0

        /** Before this many days, water and food swings are bigger than real change: show the note. */
        const val EARLY_DAYS = 14L

        /** Underweight at the start of the plan: the plan adds calories, so going up is the right way. */
        fun aim(profile: UserProfile): Aim = when {
            profile.goal == Goal.LoseWeight -> Aim.Lose
            NutritionCalculator.isUnderweight(profile) -> Aim.Gain
            profile.goal == Goal.BuildMuscle && !profile.buildMuscleAtMaintenance -> Aim.Gain
            else -> Aim.Steady
        }

        fun direction(aim: Aim, changeKg: Double): Direction = when (aim) {
            Aim.Steady -> if (abs(changeKg) <= STEADY_KG) Direction.TowardsGoal else Direction.AwayFromGoal
            Aim.Lose -> when {
                changeKg <= -SAME_KG -> Direction.TowardsGoal
                changeKg >= SAME_KG -> Direction.AwayFromGoal
                else -> Direction.Same
            }
            Aim.Gain -> when {
                changeKg >= SAME_KG -> Direction.TowardsGoal
                changeKg <= -SAME_KG -> Direction.AwayFromGoal
                else -> Direction.Same
            }
        }

        /**
         * Start = the weight given when this plan was made (or a weigh-in on the start day itself).
         * Latest = the newest weigh-in after the start day. Weigh-ins from before this plan are kept
         * in the log but not compared.
         */
        fun of(profile: UserProfile, entries: List<WeightEntry>): WeightProgress {
            val startDay = profile.startDate.toEpochDay()
            val inPlan = entries.filter { it.epochDay >= startDay }.sortedBy { it.epochDay }
            val startKg = inPlan.firstOrNull { it.epochDay == startDay }?.weightKg ?: profile.weightKg
            val later = inPlan.filter { it.epochDay > startDay }
            val points = listOf(startDay to startKg) + later.map { it.epochDay to it.weightKg }
            return WeightProgress(
                startEpochDay = startDay,
                startKg = startKg,
                latestEpochDay = later.lastOrNull()?.epochDay,
                latestKg = later.lastOrNull()?.weightKg,
                points = points,
            )
        }
    }
}
