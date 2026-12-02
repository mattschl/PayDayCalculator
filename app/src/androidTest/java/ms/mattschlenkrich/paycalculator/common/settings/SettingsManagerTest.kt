package ms.mattschlenkrich.paycalculator.common.settings

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SettingsManagerTest {

    private lateinit var settingsManager: SettingsManager
    private lateinit var context: android.content.Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<android.content.Context>()
        // Ensure clean state by deleting all settings files if they exist
        File(context.filesDir, "settings.json").delete()
        File(context.filesDir, "settings.json.bak").delete()
        File(context.filesDir, "settings.json.tmp").delete()
        settingsManager = SettingsManager(context)
    }

    @Test
    fun testSaveAndLoadSettings_PreservesData() {
        val originalSettings = Settings(
            isDarkTheme = true,
            fontSize = 20f,
            minColumnWidth = 400,
            isPasswordProtected = true,
            defaultLaborRate = 75.0,
            defaultMarkupRate = 25.0,
            defaultVerticalSpacing = 10f
        )

        settingsManager.saveSettings(originalSettings)
        val loadedSettings = settingsManager.loadSettings()

        assertEquals(originalSettings.isDarkTheme, loadedSettings.isDarkTheme)
        assertEquals(originalSettings.fontSize, loadedSettings.fontSize, 0.1f)
        assertEquals(originalSettings.minColumnWidth, loadedSettings.minColumnWidth)
        assertEquals(originalSettings.isPasswordProtected, loadedSettings.isPasswordProtected)
        assertEquals(originalSettings.defaultLaborRate, loadedSettings.defaultLaborRate, 0.01)
        assertEquals(originalSettings.defaultMarkupRate, loadedSettings.defaultMarkupRate, 0.01)
        assertEquals(
            originalSettings.defaultVerticalSpacing,
            loadedSettings.defaultVerticalSpacing,
            0.1f
        )
    }

    @Test
    fun testLoadSettings_ReturnsDefault_WhenFileMissing() {
        val loadedSettings = settingsManager.loadSettings()

        assertFalse(loadedSettings.isDarkTheme)
        assertEquals(16f, loadedSettings.fontSize, 0.1f)
        assertEquals(360, loadedSettings.minColumnWidth)
        assertEquals(6f, loadedSettings.defaultVerticalSpacing, 0.1f)
    }

    @Test
    fun testLoadSettings_RecoversFromBackup_WhenPrimaryFileWipedOrCorrupted() {
        val originalSettings = Settings(
            isDarkTheme = true,
            fontSize = 18f,
            driveAccount = "test@example.com"
        )

        settingsManager.saveSettings(originalSettings)

        // Verify backup file exists
        val backupFile = File(context.filesDir, "settings.json.bak")
        assertTrue(backupFile.exists())

        // Simulate wiping/corrupting primary settings file
        val primaryFile = File(context.filesDir, "settings.json")
        primaryFile.writeText("corrupted_invalid_json")

        // Loading settings should recover from backup
        val recoveredSettings = settingsManager.loadSettings()
        assertEquals("test@example.com", recoveredSettings.driveAccount)
        assertTrue(recoveredSettings.isDarkTheme)
        assertEquals(18f, recoveredSettings.fontSize, 0.1f)
    }
}