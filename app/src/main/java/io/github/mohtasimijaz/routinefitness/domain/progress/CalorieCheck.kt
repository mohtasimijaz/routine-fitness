package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Checks the calorie target against what the scale actually shows, because a formula can be
 * about 10% off for one person (Frankenfield et al. 2005).
 *
 * Aims, as a share of body weight per week:
 *  - lose weight: lose 0.5–1% (Helms, Aragon & Fitschen 2014, to keep muscle), but never more
 *    than 0.5–1 kg a week (NICE PH53: no more than 0.5–1 kg a week), which matters for big people,
 *  - build muscle: gain 0.25–0.5% (Iraki et al. 2019, to limit fat gain),
 *  - stay fit: stay within ±0.25%,
 *  - while underweight (Body Mass Index under 18.5), stay fit and build muscle: gain 0.25–0.5 kg
 *    a week (what the NHS's 300–500 extra kcal a day gives, at ~7,700 kcal per kg).
 * Someone on "Lose weight" whose weight drops below the healthy range is told so, and the
 * check never lowers their calories again.
 *
 * Needs at least 3 weigh-ins over 14+ days. The first week of a plan is skipped (water and
 * food-volume changes), and after any change the next check starts again from that day.
 * Changes are small (100–200 kcal a day, using ~7,700 kcal per kg of body weight) and never
 * go below the safety floor or more than 500 kcal away from the formula, so they stay safe.
 */
object CalorieCheck {

    sealed interface Result

    /** Not enough weigh-ins yet; [readyOn] is the first day a check is possible if they keep logging. */
    data class NeedMoreData(val readyOn: LocalDate) : Result

    /** Weight is moving at the intended rate. */
    data class OnTrack(val weeklyPercent: Double, val aim: ClosedFloatingPointRange<Double>) : Result

    /** Weight is moving too slowly or too fast: change the daily target by [changeKcal]. */
    data class Adjust(val weeklyPercent: Double, val aim: ClosedFloatingPointRange<Double>, val changeKcal: Int) : Result

    /** It should go lower, but the target is already at the safe limit: walk more instead of eating less. */
    data class AtSafeLimit(val weeklyPercent: Double, val aim: ClosedFloatingPointRange<Double>) : Result

    /** Losing weight, and the latest weigh-in is below the healthy range: stop cutting, switch to Stay fit. */
    data class BelowHealthyRange(val bodyMassIndex: Double) : Result

    fun aim(goal: Goal): ClosedFloatingPointRange<Double> = when (goal) {
        Goal.LoseWeight -> -1.0..-0.5
        Goal.BuildMuscle -> 0.25..0.5
        Goal.StayFit -> -0.25..0.25
    }

    /**
     * The aim for this person at [currentKg] (their latest weight):
     * "Build muscle" at maintenance aims for a steady weight (muscle up, some fat down), like "Stay fit".
     */
    fun aim(profile: UserProfile, currentKg: Double = profile.weightKg): ClosedFloatingPointRange<Double> {
        fun kgAsPercent(kg: Double) = kg / currentKg * 100
        return when {
            profile.goal != Goal.LoseWeight && NutritionCalculator.isUnderweight(currentKg, profile.heightCm) ->
                kgAsPercent(UNDERWEIGHT_GAIN_KG.start)..kgAsPercent(UNDERWEIGHT_GAIN_KG.endInclusive)
            profile.goal == Goal.LoseWeight ->
                -minOf(-aim(Goal.LoseWeight).start, kgAsPercent(MAX_LOSS_KG.endInclusive))..-minOf(-aim(Goal.LoseWeight).endInclusive, kgAsPercent(MAX_LOSS_KG.start))
            profile.goal == Goal.BuildMuscle && profile.buildMuscleAtMaintenance -> aim(Goal.StayFit)
            else -> aim(profile.goal)
        }
    }

    fun evaluate(profile: UserProfile, entries: List<WeightEntry>, today: LocalDate): Result {
        val latest = entries.filter { it.epochDay <= today.toEpochDay() }.maxByOrNull { it.epochDay }
        if (profile.goal == Goal.LoseWeight && latest != null && NutritionCalculator.isUnderweight(latest.weightKg, profile.heightCm)) {
            return BelowHealthyRange(NutritionCalculator.bodyMassIndex(latest.weightKg, profile.heightCm))
        }
        val from = maxOf(
            profile.calorieCheckFrom ?: profile.startDate.plusDays(SKIP_FIRST_DAYS),
            today.minusDays(WINDOW_DAYS),
        )
        val points = entries
            .filter { it.epochDay in from.toEpochDay()..today.toEpochDay() }
            .map { it.epochDay.toDouble() to it.weightKg }
        val readyOn = from.plusDays(MIN_SPAN_DAYS)
        if (points.size < MIN_ENTRIES || points.last().first - points.first().first < MIN_SPAN_DAYS) {
            return NeedMoreData(maxOf(readyOn, today))
        }

        // Trend line through the weigh-ins (least squares), so one heavy or light day doesn't decide.
        val meanX = points.sumOf { it.first } / points.size
        val meanY = points.sumOf { it.second } / points.size
        val slopeKgPerDay = points.sumOf { (it.first - meanX) * (it.second - meanY) } /
            points.sumOf { (it.first - meanX) * (it.first - meanX) }
        val weeklyPercent = slopeKgPerDay * 7 / meanY * 100
        val aim = aim(profile, meanY)
        if (weeklyPercent in aim) return OnTrack(weeklyPercent, aim)

        val middle = (aim.start + aim.endInclusive) / 2
        val gapKgPerWeek = (middle - weeklyPercent) / 100 * meanY
        val gapKcalPerDay = gapKgPerWeek * KCAL_PER_KG / 7
        val step = (abs(gapKcalPerDay) / 50).roundToInt().times(50).coerceIn(MIN_STEP, MAX_STEP)
        val change = if (gapKcalPerDay > 0) step else -step

        val current = NutritionCalculator.targets(profile).kcal
        val floor = NutritionCalculator.floorKcal(profile.sex)
        val newAdjustment = profile.calorieAdjustmentKcal + change
        val tooLow = change < 0 && current + change < floor
        val tooFar = abs(newAdjustment) > MAX_TOTAL_ADJUSTMENT
        return if (tooLow || tooFar) AtSafeLimit(weeklyPercent, aim) else Adjust(weeklyPercent, aim, change)
    }

    /** The profile after the user accepts a change: new target, and the next check starts today. */
    fun apply(profile: UserProfile, changeKcal: Int, today: LocalDate): UserProfile =
        profile.copy(calorieAdjustmentKcal = profile.calorieAdjustmentKcal + changeKcal, calorieCheckFrom = today)

    /**
     * After "Change your answers": keep an earlier calorie change only if nothing that sets
     * the calories changed (same plan, body details, goal and training days). Otherwise the
     * formula starts fresh.
     */
    fun carryOver(old: UserProfile?, updated: UserProfile): UserProfile {
        if (old == null) return updated
        val sameBasis = old.startDate == updated.startDate &&
            old.sex == updated.sex && old.ageYears == updated.ageYears &&
            old.heightCm == updated.heightCm && old.weightKg == updated.weightKg &&
            old.goal == updated.goal && old.trainingDays.size == updated.trainingDays.size &&
            old.buildMuscleAtMaintenance == updated.buildMuscleAtMaintenance
        return if (sameBasis) {
            updated.copy(calorieAdjustmentKcal = old.calorieAdjustmentKcal, calorieCheckFrom = old.calorieCheckFrom)
        } else {
            updated.copy(calorieAdjustmentKcal = 0, calorieCheckFrom = null)
        }
    }

    private const val SKIP_FIRST_DAYS = 7L
    private const val WINDOW_DAYS = 28L
    private const val MIN_SPAN_DAYS = 14L
    private const val MIN_ENTRIES = 3
    private const val KCAL_PER_KG = 7700.0
    private const val MIN_STEP = 100
    private const val MAX_STEP = 200
    const val MAX_TOTAL_ADJUSTMENT = 500

    /** Gain per week while underweight (NHS: 300–500 extra kcal a day ≈ 0.27–0.45 kg a week). */
    private val UNDERWEIGHT_GAIN_KG = 0.25..0.5

    /** NICE PH53: lose no more than 0.5–1 kg a week. */
    private val MAX_LOSS_KG = 0.5..1.0
}
