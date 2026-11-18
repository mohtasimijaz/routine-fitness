package io.github.mohtasimijaz.routinefitness

import io.github.mohtasimijaz.routinefitness.data.settings.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The phone backup (res/xml) must list the app's real files, the same in both rule files,
 * and must leave out the phone-only settings file.
 */
class BackupRulesTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
    private val includePattern = Regex("""<include\s+domain="(\w+)"\s+path="([^"]+)"""")

    private fun includes(xml: String): Set<Pair<String, String>> =
        includePattern.findAll(xml).map { it.groupValues[1] to it.groupValues[2] }.toSet()

    private val modern = File(main, "res/xml/data_extraction_rules.xml").readText()
    private val legacy = File(main, "res/xml/backup_rules.xml").readText()
    private val kotlinSources = File(main, "java").walk().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }

    private val expected = setOf(
        "sharedpref" to "routine_fitness_profile.xml",
        "sharedpref" to "routine_fitness_settings.xml",
        "database" to "routine_fitness.db",
        "database" to "routine_fitness.db-wal",
        "file" to "plan_meals.txt",
    )

    @Test
    fun both_rule_files_back_up_the_same_files() {
        val cloud = includes(modern.substringAfter("<cloud-backup").substringBefore("</cloud-backup>"))
        val transfer = includes(modern.substringAfter("<device-transfer").substringBefore("</device-transfer>"))
        assertEquals(expected, cloud)
        assertEquals(expected, transfer)
        assertEquals(expected, includes(legacy))
    }

    @Test
    fun the_listed_names_are_the_ones_the_app_really_uses() {
        listOf("\"routine_fitness_profile\"", "\"routine_fitness_settings\"", "\"routine_fitness.db\"", "\"plan_meals.txt\"").forEach { name ->
            assertTrue("$name is not used in the code any more: update the backup rules", kotlinSources.contains(name))
        }
    }

    @Test
    fun phone_only_settings_are_never_backed_up() {
        val device = SettingsRepository.DEVICE_PREFS_NAME
        assertTrue(listOf(modern, legacy).none { "path=\"$device" in it })
        assertTrue(expected.none { it.second.startsWith(device) })
    }

    @Test
    fun cloud_backup_needs_encryption() {
        assertTrue(modern.contains("""<cloud-backup disableIfNoEncryptionCapabilities="true">"""))
        val includeLines = legacy.lines().filter { it.trim().startsWith("<include") }
        assertEquals(expected.size, includeLines.size)
        assertTrue(includeLines.all { it.contains("""requireFlags="clientSideEncryption"""") })
    }

    @Test
    fun the_manifest_uses_both_rule_files() {
        val manifest = File(main, "AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android:allowBackup="true""""))
        assertTrue(manifest.contains("""android:dataExtractionRules="@xml/data_extraction_rules""""))
        assertTrue(manifest.contains("""android:fullBackupContent="@xml/backup_rules""""))
    }
}
