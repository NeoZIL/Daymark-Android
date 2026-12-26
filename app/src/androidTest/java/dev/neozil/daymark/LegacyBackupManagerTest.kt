package dev.neozil.daymark

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.data.LegacyBackupManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.zip.ZipFile

@RunWith(AndroidJUnit4::class)
class LegacyBackupManagerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun archiveIncludesEveryLegacyDatabasePreferencesAndVerifiedManifest() {
        composeRule.waitForIdle()
        val archive = LegacyBackupManager.createVerifiedArchive(composeRule.activity)
        try {
            ZipFile(archive).use { zip ->
                val manifestEntry = zip.getEntry("manifest.json")
                assertNotNull("Backup manifest must be present", manifestEntry)
                val manifest = JSONObject(
                    zip.getInputStream(manifestEntry).bufferedReader().use { it.readText() }
                )

                assertEquals("daymark-legacy-backup", manifest.getString("format"))
                assertEquals(1, manifest.getInt("formatVersion"))
                assertEquals(4, manifest.getInt("databaseCount"))
                assertNotNull(zip.getEntry("databases/daymark.db"))
                assertNotNull(zip.getEntry("databases/daymark_sleep.db"))
                assertNotNull(zip.getEntry("databases/daymark_activity_sessions.db"))
                assertNotNull(zip.getEntry("databases/daymark_wellness.db"))
                assertNotNull(zip.getEntry("preferences/daymark_preferences.json"))
                assertEquals(4, manifest.getJSONArray("databases").length())
                assertEquals("SHA-256", manifest.getString("checksumAlgorithm"))
            }
        } finally {
            archive.delete()
        }
    }
}
