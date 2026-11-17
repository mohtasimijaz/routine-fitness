package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

/**
 * Weight-loss plans aim for 1.8 g protein per kg. This checks that the real meal
 * list can reach it for every diet and food style, on every day of 12-week plans.
 */
class WeightLossProteinTest {

    private fun body(sex: Sex, age: Int, cm: Double, kg: Double) = UserProfile(
        name = "P", sex = sex, ageYears = age, heightCm = cm, weightKg = kg,
        heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = Goal.LoseWeight, level = Level.Beginner,
        place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
        trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed, planWeeks = 12,
        reminderTime = null, startDate = LocalDate.of(2026, 11, 2),
    )

    private val bodies = listOf(
        body(Sex.Female, 60, 150.0, 45.0), // 1,200 kcal floor
        body(Sex.Female, 30, 160.0, 68.0),
        body(Sex.Male, 30, 175.0, 78.4),
        body(Sex.Male, 35, 180.0, 110.0), // BMI 34: protein from the weight at BMI 30
    )

    @Test
    fun `weight-loss plans reach the protein target for every diet`() {
        val problems = mutableListOf<String>()
        fun check(ok: Boolean, what: String) { if (!ok) problems += what }
        val report = StringBuilder("diet      style      kcal  protein  avg   <80%  <70%\n")
        for (diet in DietType.entries) {
            var days = 0
            var below80 = 0
            for (style in FoodStyle.entries) for (b in bodies) {
                val plan = PlanGenerator.generate(b.copy(dietType = diet, foodStyle = style))
                val shares = plan.days.map { it.meals.proteinG.toDouble() / plan.targets.proteinG }
                val low80 = shares.count { it < 0.8 }
                val low70 = shares.count { it < 0.7 }
                report.append(
                    String.format(
                        Locale.US, "%-9s %-10s %5d %6dg  %3.0f%%  %4.1f%%  %4.1f%%\n",
                        diet, style, plan.targets.kcal, plan.targets.proteinG, shares.average() * 100,
                        low80 * 100.0 / shares.size, low70 * 100.0 / shares.size,
                    ),
                )
                days += shares.size
                below80 += low80
                // On average every plan reaches at least 90% of the target, and no day falls below 60%.
                check(shares.average() >= 0.9, "$diet $style ${plan.targets.kcal}: avg ${shares.average()}")
                check(shares.min() >= 0.6, "$diet $style ${plan.targets.kcal}: min ${shares.min()}")
                if (diet == DietType.NonVeg) check(shares.min() >= 0.8, "$diet $style: min ${shares.min()}")
            }
            // Fewer than 1 day in 10 below 80% of the target, even for vegetarians.
            check(below80 * 10 < days, "$diet: $below80 of $days days below 80%")
        }
        println(report)
        assertTrue(problems.joinToString(" | "), problems.isEmpty())
    }
}
