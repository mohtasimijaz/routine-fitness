package io.github.mohtasimijaz.routinefitness.ui.photos

import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import io.github.mohtasimijaz.routinefitness.data.library.MealLibrary
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.domain.plan.DayType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhotosTest {

    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
    private val photoFiles = File(res, "drawable-nodpi").listFiles { f -> f.name.startsWith("photo_") }!!.map { it.nameWithoutExtension }.toSet()

    @Test
    fun `every mapped exercise and meal exists`() {
        val exercises = ExerciseLibrary.all.map { it.id }.toSet()
        val meals = MealLibrary.all.map { it.id }.toSet()
        assertTrue(Photos.EXERCISES.keys - exercises == emptySet<String>())
        assertTrue(Photos.MEALS.keys - meals == emptySet<String>())
    }

    @Test
    fun `every workout day and goal has a photo`() {
        DayType.entries.forEach { Photos.workoutDay(it) }
        Goal.entries.forEach { Photos.goal(it) }
    }

    @Test
    fun `every photo file is used, credited, and small`() {
        val credited = PhotoCredits.all.size
        assertEquals("one credit per photo file", photoFiles.size, credited)
        assertEquals("no duplicate credits", credited, PhotoCredits.all.map { it.res }.toSet().size)
        assertTrue(PhotoCredits.all.all { it.url.startsWith("https://www.pexels.com/") && it.photographer.isNotBlank() && it.photographer != "unknown" })
        assertTrue("tidy names", PhotoCredits.all.all { it.photographer == it.photographer.trim() && "  " !in it.photographer })
        val files = File(res, "drawable-nodpi").listFiles { f -> f.name.startsWith("photo_") }!!
        assertTrue("all WebP", files.all { it.extension == "webp" })
        val biggest = files.maxOf { it.length() }
        assertTrue("largest photo is ${biggest / 1024} KB", biggest < 200 * 1024)
    }

    @Test
    fun `small slots decode a smaller copy`() {
        assertEquals(1, sampleSizeFor(900, 900))
        assertEquals(1, sampleSizeFor(900, 600))
        assertEquals(2, sampleSizeFor(900, 450))
        assertEquals(2, sampleSizeFor(900, 240))
        assertEquals(4, sampleSizeFor(900, 200))
    }
}
