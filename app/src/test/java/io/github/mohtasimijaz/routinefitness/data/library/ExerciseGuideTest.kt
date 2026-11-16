package io.github.mohtasimijaz.routinefitness.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ExerciseGuideTest {

    @Test
    fun `every exercise has how-to steps and common mistakes`() {
        ExerciseLibrary.all.forEach { assertNotNull("No guide for ${it.id}", ExerciseGuide.forExercise(it.id)) }
        assertEquals(ExerciseLibrary.all.size, ExerciseGuide.ids.size)
    }

    @Test
    fun `English and Urdu have the same steps`() {
        val english = steps("values")
        val urdu = steps("values-ur")
        assertEquals(english.keys, urdu.keys)
        val urduLetters = Regex("[\\u0600-\\u06FF]")
        english.forEach { (name, items) ->
            assertEquals("Step count differs: $name", items.size, urdu.getValue(name).size)
            assertTrue("Empty step: $name", items.all { it.isNotBlank() })
            assertTrue("Urdu step not in Urdu: $name", urdu.getValue(name).all { urduLetters.containsMatchIn(it) })
        }
    }

    private fun steps(folder: String): Map<String, List<String>> {
        val path = "$folder/strings_guide.xml"
        val file = listOf("src/main/res/$path", "app/src/main/res/$path").map(::File).first { it.exists() }
        val arrays = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string-array")
        return (0 until arrays.length).associate { i ->
            val node = arrays.item(i)
            val items = node.childNodes.let { children ->
                (0 until children.length).map { children.item(it) }.filter { it.nodeName == "item" }.map { it.textContent }
            }
            node.attributes.getNamedItem("name").nodeValue to items
        }
    }
}
