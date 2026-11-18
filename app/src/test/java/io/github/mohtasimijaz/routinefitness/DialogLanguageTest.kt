package io.github.mohtasimijaz.routinefitness

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A dialog opens in its own window, which on its own shows the phone's
 * language (English) even when the app is in Urdu. Every dialog must go
 * through RfAlertDialog (or KeepAppLanguage), which puts the app language back.
 */
class DialogLanguageTest {

    private val sourceRoot = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }

    /** Calls that open their own window. */
    private val popUps = Regex("""(?<![\w.])(AlertDialog|BasicAlertDialog|Dialog|DatePickerDialog|ModalBottomSheet|Popup|DropdownMenu)\(""")

    @Test
    fun every_dialog_keeps_the_app_language() {
        val allowed = setOf("RfAlertDialog.kt")
        val offenders = sourceRoot.walk()
            .filter { it.isFile && it.extension == "kt" && it.name !in allowed }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    val code = line.substringBefore("//")
                    if (popUps.containsMatchIn(code) && !code.trimStart().startsWith("import ")) "${file.name}:${index + 1}  ${line.trim()}" else null
                }
            }
            .toList()
        assertTrue("Use RfAlertDialog so the dialog shows the app language:\n" + offenders.joinToString("\n"), offenders.isEmpty())
    }

    @Test
    fun the_shared_dialog_puts_the_language_back_in_every_part() {
        val text = sourceRoot.walk().first { it.name == "RfAlertDialog.kt" }.readText()
        listOf("confirmButton", "dismissButton", "icon", "title", "text").forEach { part ->
            assertTrue("$part must be wrapped in KeepAppLanguage", Regex("""$part = .*KeepAppLanguage""").containsMatchIn(text))
        }
    }
}
