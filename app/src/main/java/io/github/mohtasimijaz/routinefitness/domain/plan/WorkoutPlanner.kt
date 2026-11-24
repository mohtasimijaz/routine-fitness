package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.Exercise
import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import io.github.mohtasimijaz.routinefitness.data.library.Gear
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.data.library.Movement
import io.github.mohtasimijaz.routinefitness.data.library.Muscle
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import kotlin.random.Random

/** Sets, reps, time and rest by level and week (the approved progression rules). */
object Progression {

    const val BLOCK_WEEKS = 4

    /** Every 4th week is lighter, except in plans under 4 weeks and the plan's final week. */
    fun isRecoveryWeek(week: Int, planWeeks: Int): Boolean =
        planWeeks >= BLOCK_WEEKS && week % BLOCK_WEEKS == 0 && week < planWeeks

    fun blockIndex(week: Int): Int = (week - 1) / BLOCK_WEEKS

    fun weekInBlock(week: Int): Int = (week - 1) % BLOCK_WEEKS

    fun repRange(level: Level): IntRange = when (level) {
        Level.Beginner -> 10..12
        Level.Intermediate -> 8..12
        Level.Advanced -> 6..10
    }

    /** Bottom of the range in the first week of a block, middle in the second, top after that. */
    fun reps(level: Level, week: Int, planWeeks: Int): Int {
        val range = repRange(level)
        if (isRecoveryWeek(week, planWeeks)) return range.first
        return when (weekInBlock(week)) {
            0 -> range.first
            1 -> (range.first + range.last) / 2
            else -> range.last
        }
    }

    private fun baseSets(level: Level): Int = if (level == Level.Advanced) 4 else 3
    private fun maxSets(level: Level): Int = if (level == Level.Advanced) 5 else 4

    /**
     * Big exercises gain a set with each new block (up to the level's maximum).
     * [goalExtraSet] adds one more for the build-muscle goal. Recovery weeks drop a set.
     */
    fun sets(level: Level, week: Int, planWeeks: Int, compound: Boolean, goalExtraSet: Boolean): Int {
        var sets = baseSets(level)
        if (compound) sets = (sets + blockIndex(week)).coerceAtMost(maxSets(level))
        if (goalExtraSet) sets += 1
        if (isRecoveryWeek(week, planWeeks)) sets -= 1
        return sets.coerceAtLeast(2)
    }

    /** Hold time for timed exercises: +5 s each week of a block, a little more each block. */
    fun seconds(level: Level, week: Int, planWeeks: Int): Int {
        val base = when (level) {
            Level.Beginner -> 30
            Level.Intermediate -> 40
            Level.Advanced -> 50
        } + 5 * blockIndex(week).coerceAtMost(4)
        if (isRecoveryWeek(week, planWeeks)) return base
        return base + 5 * weekInBlock(week).coerceAtMost(2)
    }

    fun restSeconds(level: Level, compound: Boolean): Int = when {
        level == Level.Advanced && compound -> 120
        level == Level.Advanced -> 90
        compound -> 90
        else -> 60
    }

    /** Lose-weight cardio finisher: 10 minutes, rising to 15. */
    fun finisherMinutes(week: Int, planWeeks: Int): Int =
        if (isRecoveryWeek(week, planWeeks)) 10 else (10 + 2 * blockIndex(week)).coerceAtMost(15)
}

/** The approved weekly splits. */
fun splitFor(trainingDays: Int): List<DayType> = when (trainingDays) {
    3 -> listOf(DayType.FullBodyA, DayType.FullBodyB, DayType.FullBodyC)
    4 -> listOf(DayType.Upper, DayType.Lower, DayType.Upper, DayType.Lower)
    5 -> listOf(DayType.Upper, DayType.Lower, DayType.Push, DayType.Pull, DayType.Legs)
    6 -> listOf(DayType.Push, DayType.Pull, DayType.Legs, DayType.Push, DayType.Pull, DayType.Legs)
    else -> error("Training days must be 3 to 6, was $trainingDays")
}

/** A place in a workout "recipe", e.g. "a squat-type leg exercise". */
private enum class Slot(val movement: Movement, val preferCompound: Boolean, val matches: (Exercise) -> Boolean) {
    Squat(Movement.Legs, true, { Muscle.Quads in it.muscles && !it.perSide }),
    SingleLeg(Movement.Legs, true, { Muscle.Quads in it.muscles && it.perSide }),
    Hinge(Movement.Legs, true, { Muscle.Quads !in it.muscles && (Muscle.Hamstrings in it.muscles || Muscle.Glutes in it.muscles) }),
    Calves(Movement.Legs, false, { Muscle.Calves in it.muscles }),
    PushChest(Movement.Push, true, { Muscle.Chest in it.muscles }),
    PushShoulders(Movement.Push, true, { Muscle.Shoulders in it.muscles && Muscle.Chest !in it.muscles }),
    Triceps(Movement.Push, false, { it.muscles == setOf(Muscle.Triceps) }),
    Row(Movement.Pull, true, { Muscle.Back in it.muscles && it.compound }),
    PullSmall(Movement.Pull, false, { !it.compound }),
    Core(Movement.Core, false, { true }),
}

/** Main-part recipes, best first. Beginners do the first 5, intermediate 6, advanced 7. */
private fun recipe(dayType: DayType): List<Slot> = when (dayType) {
    DayType.FullBodyA -> listOf(Slot.Squat, Slot.PushChest, Slot.Row, Slot.Hinge, Slot.Core, Slot.PushShoulders, Slot.PullSmall)
    DayType.FullBodyB -> listOf(Slot.SingleLeg, Slot.PushShoulders, Slot.Row, Slot.Hinge, Slot.Core, Slot.PushChest, Slot.Triceps)
    DayType.FullBodyC -> listOf(Slot.Hinge, Slot.PushChest, Slot.Row, Slot.Squat, Slot.Core, Slot.PullSmall, Slot.Calves)
    DayType.Upper -> listOf(Slot.PushChest, Slot.Row, Slot.PushShoulders, Slot.Row, Slot.Triceps, Slot.PullSmall, Slot.Core)
    DayType.Lower -> listOf(Slot.Squat, Slot.Hinge, Slot.SingleLeg, Slot.Calves, Slot.Core, Slot.Hinge, Slot.Core)
    DayType.Push -> listOf(Slot.PushChest, Slot.PushShoulders, Slot.PushChest, Slot.Triceps, Slot.PushShoulders, Slot.Core, Slot.Triceps)
    DayType.Pull -> listOf(Slot.Row, Slot.Row, Slot.PullSmall, Slot.PullSmall, Slot.Core, Slot.Row, Slot.Core)
    DayType.Legs -> listOf(Slot.Squat, Slot.Hinge, Slot.SingleLeg, Slot.Calves, Slot.Core, Slot.Squat, Slot.Hinge)
}

private enum class BodyFocus { Full, Upper, Lower }

private val DayType.focus: BodyFocus
    get() = when (this) {
        DayType.FullBodyA, DayType.FullBodyB, DayType.FullBodyC -> BodyFocus.Full
        DayType.Upper, DayType.Push, DayType.Pull -> BodyFocus.Upper
        DayType.Lower, DayType.Legs -> BodyFocus.Lower
    }

/**
 * Jumping moves: both feet leave the floor, so each landing loads the knees, hips and ankles.
 * Left out for people with a Body Mass Index of 30 or more. NIDDK ("Staying Active at Any Size"):
 * walking and water workouts are less likely to cause injuries; build up slowly. The plan keeps
 * strength work, walking, the bike and other low-impact moves.
 */
internal val HIGH_IMPACT_IDS = setOf("jumping_jacks", "high_knees", "burpee", "skipping_rope", "jump_squat")

/**
 * Picks the exercises and amounts for every training day.
 * Exercises stay the same for a 4-week block; about half change after each block.
 */
internal class WorkoutPlanner(private val profile: UserProfile, private val seed: Long) {

    val split: List<DayType> = splitFor(profile.trainingDays.size)

    /** Main-part picks per block, per training day of the week. */
    private val picksByBlock = mutableMapOf<Int, List<List<Exercise>>>()

    /** "Both" alternates gym and home days, starting with the gym. */
    fun venueFor(trainingIndex: Int): Venue = when (profile.place) {
        TrainingPlace.Home -> Venue.Home
        TrainingPlace.Gym -> Venue.Gym
        TrainingPlace.Both -> if (trainingIndex % 2 == 0) Venue.Gym else Venue.Home
    }

    /** At a Body Mass Index of 30 or more, jumping moves are left out to spare the joints. */
    private val lowImpactOnly = NutritionCalculator.bodyMassIndex(profile.weightKg, profile.heightCm) >= NutritionCalculator.OBESITY_FROM_BMI

    private fun available(venue: Venue): List<Exercise> = ExerciseLibrary.all.filter {
        it.suits(profile.level) && it.isAvailable(venue, profile.equipment) && !(lowImpactOnly && it.id in HIGH_IMPACT_IDS)
    }

    fun workout(trainingIndex: Int, week: Int): Workout {
        val dayType = split[trainingIndex]
        val venue = venueFor(trainingIndex)
        val planWeeks = profile.planWeeks
        val usable = available(venue)

        val mainExercises = picksFor(Progression.blockIndex(week))[trainingIndex]
        var extraSetsLeft = if (profile.goal == Goal.BuildMuscle) 2 else 0
        val main = mainExercises.map { exercise ->
            val goalExtra = extraSetsLeft > 0 && exercise.compound && exercise.measure == Measure.Reps
            if (goalExtra) extraSetsLeft--
            prescribe(exercise, week, goalExtra)
        }

        val warmUp = buildList {
            usable.filter { it.movement == Movement.Cardio && it.measure == Measure.Seconds && it.level == Level.Beginner }
                .rotate(trainingIndex + week)
                ?.let { add(PlannedExercise(it, sets = 1, target = 60, restSeconds = 0)) }
            usable.filter { it.movement == Movement.WarmUp }
                .filter {
                    when (dayType.focus) {
                        BodyFocus.Full -> Muscle.Back !in it.muscles || Muscle.FullBody in it.muscles
                        BodyFocus.Upper -> Muscle.Hips !in it.muscles
                        BodyFocus.Lower -> Muscle.Shoulders !in it.muscles
                    }
                }
                .take(3)
                .forEach { add(lightAmount(it)) }
        }

        val finisher = if (profile.goal == Goal.LoseWeight) {
            usable.filter { it.movement == Movement.Cardio && it.measure == Measure.Minutes }
                .rotate(trainingIndex)
                ?.let { PlannedExercise(it, sets = 1, target = Progression.finisherMinutes(week, planWeeks), restSeconds = 0) }
        } else {
            null
        }

        // Stretch the muscles that were just worked.
        val worked = mainExercises.flatMap { it.muscles }.groupingBy { it }.eachCount()
        val stretches = usable.filter { it.movement == Movement.Stretch }
            .sortedWith(compareByDescending<Exercise> { stretch -> stretch.muscles.sumOf { worked[it] ?: 0 } }.thenBy { it.number })
            .take(4)
            .map { PlannedExercise(it, sets = 1, target = 30, restSeconds = 0) }

        return Workout(dayType, venue, warmUp, main, finisher, stretches)
    }

    private fun prescribe(exercise: Exercise, week: Int, goalExtraSet: Boolean): PlannedExercise {
        val level = profile.level
        val planWeeks = profile.planWeeks
        val target = when (exercise.measure) {
            Measure.Reps -> Progression.reps(level, week, planWeeks)
            Measure.Seconds -> Progression.seconds(level, week, planWeeks)
            Measure.Minutes -> Progression.finisherMinutes(week, planWeeks)
        }
        return PlannedExercise(
            exercise = exercise,
            sets = Progression.sets(level, week, planWeeks, exercise.compound, goalExtraSet),
            target = target,
            restSeconds = Progression.restSeconds(level, exercise.compound),
            tryMoreWeight = exercise.usesLoad &&Progression.blockIndex(week) > 0 && Progression.weekInBlock(week) == 0,
        )
    }

    private fun lightAmount(exercise: Exercise): PlannedExercise = PlannedExercise(
        exercise = exercise,
        sets = 1,
        target = when {
            exercise.measure == Measure.Seconds -> 30
            exercise.compound -> 6
            else -> 10
        },
        restSeconds = 0,
    )

    // ------------------------------------------------------------ Choosing exercises

    private fun picksFor(block: Int): List<List<Exercise>> = picksByBlock.getOrPut(block) {
        val previous = if (block > 0) picksFor(block - 1) else null
        val random = Random(seed * 31 + block)
        val usedThisWeek = mutableMapOf<Exercise, Int>()
        split.indices.map { trainingIndex ->
            val usable = available(venueFor(trainingIndex))
            val slots = recipe(split[trainingIndex]).take(mainCount())
            val chosen = mutableListOf<Exercise>()
            slots.forEachIndexed { slotIndex, slot ->
                val before = previous?.get(trainingIndex)?.getOrNull(slotIndex)
                // Half the slots keep last block's exercise, the other half get a fresh one.
                val keep = before != null && (slotIndex + block) % 2 == 1 && before !in chosen
                val pick = if (keep) before else pickFor(slot, usable, chosen, usedThisWeek, avoid = before, random = random)
                if (pick != null) {
                    chosen += pick
                    usedThisWeek[pick] = (usedThisWeek[pick] ?: 0) + 1
                }
            }
            chosen.toList()
        }
    }

    private fun mainCount(): Int = when (profile.level) {
        Level.Beginner -> 5
        Level.Intermediate -> 6
        Level.Advanced -> 7
    }

    /** Best exercise for a slot; falls back to the same movement, then to core work. */
    private fun pickFor(
        slot: Slot,
        usable: List<Exercise>,
        chosen: List<Exercise>,
        usedThisWeek: Map<Exercise, Int>,
        avoid: Exercise?,
        random: Random,
    ): Exercise? {
        val open = usable.filter { it !in chosen }
        val candidates = open.filter { it.movement == slot.movement && slot.matches(it) }
            .ifEmpty { open.filter { it.movement == slot.movement } }
            .ifEmpty { open.filter { it.movement == Movement.Core } }
        if (candidates.isEmpty()) return null
        // People at the gym, or with equipment at home, expect to use it.
        val equipmentHere = usable.any { it.gear != Gear.None }
        return candidates.minBy { exercise ->
            var score = random.nextDouble() * 3
            score += 40.0 * (usedThisWeek[exercise] ?: 0)
            if (exercise == avoid) score += 30
            score += when (profile.level.ordinal - exercise.level.ordinal) {
                0 -> 0.0
                1 -> 5.0
                else -> 12.0
            }
            if (slot.preferCompound && !exercise.compound) score += 8
            if (equipmentHere && exercise.gear == Gear.None && slot.movement != Movement.Core) score += 4
            score
        }
    }
}

/** Picks one item, moving through the list as [index] grows. */
private fun <T> List<T>.rotate(index: Int): T? = if (isEmpty()) null else this[Math.floorMod(index, size)]
