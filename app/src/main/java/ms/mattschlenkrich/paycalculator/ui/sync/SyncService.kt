package ms.mattschlenkrich.paycalculator.ui.sync

import android.accounts.Account
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.common.settings.SettingsManager
import ms.mattschlenkrich.paycalculator.data.PayDatabase

private const val TAG = "SyncService"
private const val CHANNEL_ID = "sync_channel"

class SyncService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val df = DateFunctions()
    private val nf = NumberFunctions()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SYNC
        val deviceId = intent?.getLongExtra(EXTRA_DEVICE_ID, 0L) ?: 0L
        val fileName = intent?.getStringExtra(EXTRA_FILE_NAME)
        val fileId = intent?.getStringExtra(EXTRA_FILE_ID)

        startForegroundNotification(
            getString(R.string.notification_sync_title),
            getString(R.string.notification_sync_running)
        )

        serviceScope.launch {
            SyncStateHolder.setSyncing(true)
            try {
                val helper = getOrBuildDriveServiceHelper()
                if (helper == null) {
                    val errorMsg = getString(R.string.msg_drive_not_connected)
                    SyncStateHolder.setErrorMessage(errorMsg)
                    updateNotification(errorMsg)
                    return@launch
                }

                val manager = SyncManager(
                    application = application,
                    deviceId = deviceId,
                    driveServiceHelper = helper,
                    df = df,
                    nf = nf,
                    onProgressUpdate = { progress ->
                        SyncStateHolder.setProgressMessage(progress)
                        updateNotification(progress)
                    },
                    onConflict = { info -> SyncStateHolder.handleConflict(info) },
                    onSyncError = { error -> Log.e(TAG, "Sync error: $error") }
                )

                when (action) {
                    ACTION_SYNC -> {
                        val result = manager.performSync()
                        SyncStateHolder.setDocContent(result.second)
                        if (result.first == "Success") {
                            SyncStateHolder.setSyncPerformed(true)
                            loadLastSyncTime(deviceId)
                            updateNotification(getString(R.string.notification_sync_complete))
                        } else {
                            val msg = if (result.first == "Busy") {
                                "Sync already in progress on another device."
                            } else {
                                "Sync failed. See report for details."
                            }
                            SyncStateHolder.setErrorMessage(msg)
                            updateNotification(msg)
                        }
                    }

                    ACTION_RESTORE -> {
                        if (!fileName.isNullOrEmpty()) {
                            val result = manager.restoreSpecific(fileName)
                            SyncStateHolder.setDocContent(result)
                            if (result.startsWith("Successfully")) {
                                SyncStateHolder.setSyncPerformed(true)
                                loadLastSyncTime(deviceId)
                                updateNotification("Restore completed.")
                            } else {
                                val msg = "Restore failed. See report for details."
                                SyncStateHolder.setErrorMessage(msg)
                                updateNotification(msg)
                            }
                        }
                    }

                    ACTION_MANUAL_UPLOAD -> {
                        val result = manager.manualUpload()
                        SyncStateHolder.setDocContent(result)
                        if (result.startsWith("Successfully")) {
                            SyncStateHolder.setSyncPerformed(true)
                            loadLastSyncTime(deviceId)
                            updateNotification("Upload completed.")
                        } else {
                            val msg = "Upload failed. See report for details."
                            SyncStateHolder.setErrorMessage(msg)
                            updateNotification(msg)
                        }
                    }

                    ACTION_REPAIR -> {
                        val result = manager.repairLocalDatabase()
                        SyncStateHolder.setDocContent(result)
                        if (result.contains("successfully")) {
                            SyncStateHolder.setSyncPerformed(true)
                            loadLastSyncTime(deviceId)
                            updateNotification("Database repair completed.")
                        } else {
                            val msg = "Repair failed. See report for details."
                            SyncStateHolder.setErrorMessage(msg)
                            updateNotification(msg)
                        }
                    }

                    ACTION_PURGE_ORPHANS -> {
                        val result = manager.purgeOrphanPicturesOnDrive()
                        SyncStateHolder.setDocContent(result)
                        updateNotification("Orphan picture purge completed.")
                    }

                    ACTION_AUTO_CLEANUP_PHOTOS -> {
                        val result = manager.purgeOrphanPicturesOnDrive()
                        SyncStateHolder.setDocContent(result)
                        updateNotification("Photo cleanup completed.")
                    }

                    ACTION_DELETE_BACKUP -> {
                        if (!fileId.isNullOrEmpty() && !fileName.isNullOrEmpty()) {
                            val meta = DriveFileMeta(fileId, fileName, 0L, null)
                            val result = manager.deleteBackup(meta)
                            SyncStateHolder.setDocContent(result)
                            val remaining =
                                SyncStateHolder.availableBackups.value.filter { it.id != fileId }
                            SyncStateHolder.setAvailableBackups(remaining)
                            updateNotification("Backup deleted.")
                        }
                    }

                    ACTION_CLEAR_BACKUPS -> {
                        val backups = SyncStateHolder.availableBackups.value
                        backups.forEach { manager.deleteBackup(it) }
                        SyncStateHolder.setDocContent("All backups deleted from Google Drive.")
                        SyncStateHolder.setAvailableBackups(emptyList())
                        updateNotification("All backups cleared.")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Background sync failed", e)
                val errMsg = "Sync error: ${e.message}"
                SyncStateHolder.setErrorMessage(errMsg)
                updateNotification(errMsg)
            } finally {
                SyncStateHolder.setSyncing(false)
                SyncStateHolder.setProgressMessage(null)
                stopForeground(STOP_FOREGROUND_REMOVE)
                val notificationManager =
                    getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(NOTIFICATION_ID)
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private suspend fun loadLastSyncTime(deviceId: Long) {
        val rawTime = withContext(Dispatchers.IO) {
            PayDatabase(application).getSyncHistoryDao().getLastSyncTime(deviceId)
        }
        val formatted = df.convertUtcToLocalDisplay(rawTime)
        SyncStateHolder.setLastSyncTimeDisplay(formatted)
    }

    private fun getOrBuildDriveServiceHelper(): DriveServiceHelper? {
        SyncStateHolder.activeDriveServiceHelper?.let { return it }

        val settings = SettingsManager(applicationContext).loadSettings()
        val email = settings.driveAccount ?: return null

        return try {
            val credential = GoogleAccountCredential.usingOAuth2(
                applicationContext,
                listOf(DriveScopes.DRIVE_APPDATA)
            )
            credential.selectedAccount = Account(email, "com.google")
            val googleDriveService = Drive.Builder(
                NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential
            ).setApplicationName(getString(R.string.app_name))
                .build()

            val helper = DriveServiceHelper(googleDriveService)
            SyncStateHolder.activeDriveServiceHelper = helper
            helper
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Drive service for SyncService", e)
            null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_sync_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_sync_description)
            }
            val notificationManager =
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundNotification(title: String, message: String) {
        val notification = buildNotification(title, message)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(message: String) {
        val notificationManager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(
            NOTIFICATION_ID,
            buildNotification(getString(R.string.notification_sync_title), message)
        )
    }

    private fun buildNotification(title: String, message: String): Notification {
        val intent = Intent(this, SyncActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.mipmap.ic_pay_calculator)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_SYNC = "ms.mattschlenkrich.paycalculator.ACTION_SYNC"
        const val ACTION_RESTORE = "ms.mattschlenkrich.paycalculator.ACTION_RESTORE"
        const val ACTION_MANUAL_UPLOAD = "ms.mattschlenkrich.paycalculator.ACTION_MANUAL_UPLOAD"
        const val ACTION_REPAIR = "ms.mattschlenkrich.paycalculator.ACTION_REPAIR"
        const val ACTION_PURGE_ORPHANS = "ms.mattschlenkrich.paycalculator.ACTION_PURGE_ORPHANS"
        const val ACTION_AUTO_CLEANUP_PHOTOS =
            "ms.mattschlenkrich.paycalculator.ACTION_AUTO_CLEANUP_PHOTOS"
        const val ACTION_DELETE_BACKUP = "ms.mattschlenkrich.paycalculator.ACTION_DELETE_BACKUP"
        const val ACTION_CLEAR_BACKUPS = "ms.mattschlenkrich.paycalculator.ACTION_CLEAR_BACKUPS"

        const val EXTRA_DEVICE_ID = "extra_device_id"
        const val EXTRA_FILE_NAME = "extra_file_name"
        const val EXTRA_FILE_ID = "extra_file_id"

        fun startSync(
            context: Context,
            deviceId: Long,
            action: String = ACTION_SYNC,
            fileName: String? = null,
            fileId: String? = null
        ) {
            val intent = Intent(context, SyncService::class.java).apply {
                this.action = action
                putExtra(EXTRA_DEVICE_ID, deviceId)
                fileName?.let { putExtra(EXTRA_FILE_NAME, it) }
                fileId?.let { putExtra(EXTRA_FILE_ID, it) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}