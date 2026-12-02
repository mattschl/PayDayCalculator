package ms.mattschlenkrich.paycalculator.common.settings

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import java.io.File

private const val TAG = "SettingsManager"

class SettingsManager(context: Context) {
    private val gson = Gson()
    private val settingsFile = File(context.filesDir, "settings.json")
    private val backupFile = File(context.filesDir, "settings.json.bak")
    private val tempFile = File(context.filesDir, "settings.json.tmp")

    fun saveSettings(settings: Settings) {
        synchronized(this) {
            try {
                val jsonString = gson.toJson(settings)

                // 1. If primary settings file exists and is valid, back it up first
                if ((settingsFile.exists()) && (settingsFile.length() > 0L)) {
                    try {
                        val currentText = settingsFile.readText()
                        if (currentText.isNotBlank()) {
                            val testSettings = gson.fromJson(currentText, Settings::class.java)
                            if (testSettings != null) {
                                backupFile.writeText(currentText)
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to create settings backup before save", e)
                    }
                }

                // 2. Write to temporary file first to prevent partial/corrupted writes
                tempFile.writeText(jsonString)

                // 3. Replace primary settings file
                if (tempFile.exists()) {
                    if (settingsFile.exists()) {
                        settingsFile.delete()
                    }
                    if (!tempFile.renameTo(settingsFile)) {
                        settingsFile.writeText(jsonString)
                        tempFile.delete()
                    }
                }

                // 4. Ensure backup file exists
                if ((!backupFile.exists()) || (backupFile.length() == 0L)) {
                    backupFile.writeText(jsonString)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving settings", e)
            }
        }
    }

    fun loadSettings(): Settings {
        synchronized(this) {
            // Attempt 1: Try reading primary settings file
            try {
                if ((settingsFile.exists()) && (settingsFile.length() > 0L)) {
                    val content = settingsFile.readText()
                    if (content.isNotBlank()) {
                        val settings = gson.fromJson(content, Settings::class.java)
                        if (settings != null) {
                            return settings
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Primary settings file corrupted or unreadable", e)
            }

            // Attempt 2: Fallback to persistent backup file if primary file was wiped/corrupted
            try {
                if ((backupFile.exists()) && (backupFile.length() > 0L)) {
                    val backupContent = backupFile.readText()
                    if (backupContent.isNotBlank()) {
                        val recoveredSettings = gson.fromJson(backupContent, Settings::class.java)
                        if (recoveredSettings != null) {
                            Log.i(
                                TAG,
                                "Successfully recovered settings from persistent backup file!"
                            )
                            try {
                                settingsFile.writeText(backupContent)
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed to restore primary settings file from backup", e)
                            }
                            return recoveredSettings
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Backup settings file corrupted or unreadable", e)
            }

            // Attempt 3: Return default Settings
            return Settings()
        }
    }
}