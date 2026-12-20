package ms.mattschlenkrich.paycalculator.ui.sync

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.PayDatabase
import java.io.File

private const val TAG = "SyncViewModel"

class SyncViewModel(application: Application) : AndroidViewModel(application) {

    private val _driveServiceHelper = mutableStateOf<DriveServiceHelper?>(null)
    var driveServiceHelper: DriveServiceHelper?
        get() = _driveServiceHelper.value
        set(value) {
            _driveServiceHelper.value = value
            SyncStateHolder.activeDriveServiceHelper = value
        }

    var deviceId by mutableLongStateOf(0L)
    var progressMessage by mutableStateOf<String?>(null)
    var availableBackups by mutableStateOf<List<DriveFileMeta>>(emptyList())
    var driveFilesList by mutableStateOf<List<DriveFileItem>>(emptyList())
    var localBackups by mutableStateOf<List<File>>(emptyList())
    var docContent by mutableStateOf(application.getString(R.string.app_name) + " Sync System")
    var isLoading by mutableStateOf(value = false)
    var errorMessage by mutableStateOf<String?>(null)
    var syncPerformed by mutableStateOf(value = false)
    var lastSyncTimeDisplay by mutableStateOf<String?>(null)
    var showConflictDialog by mutableStateOf<ConflictInfo?>(null)

    private val df = DateFunctions()
    private val nf = NumberFunctions()

    init {
        viewModelScope.launch {
            SyncStateHolder.isSyncing.collect { isLoading = it }
        }
        viewModelScope.launch {
            SyncStateHolder.progressMessage.collect { progressMessage = it }
        }
        viewModelScope.launch {
            SyncStateHolder.docContent.collect { if (it.isNotEmpty()) docContent = it }
        }
        viewModelScope.launch {
            SyncStateHolder.errorMessage.collect { errorMessage = it }
        }
        viewModelScope.launch {
            SyncStateHolder.syncPerformed.collect { syncPerformed = it }
        }
        viewModelScope.launch {
            SyncStateHolder.lastSyncTimeDisplay.collect { if (it != null) lastSyncTimeDisplay = it }
        }
        viewModelScope.launch {
            SyncStateHolder.showConflictDialog.collect { showConflictDialog = it }
        }
        viewModelScope.launch {
            SyncStateHolder.availableBackups.collect { availableBackups = it }
        }
        viewModelScope.launch {
            SyncStateHolder.driveFilesList.collect { driveFilesList = it }
        }
    }

    fun loadLastSyncTime() {
        viewModelScope.launch(Dispatchers.IO) {
            val rawTime =
                PayDatabase(getApplication()).getSyncHistoryDao().getLastSyncTime(deviceId)
            val formatted = df.convertUtcToLocalDisplay(rawTime)
            withContext(Dispatchers.Main) {
                lastSyncTimeDisplay = formatted
                SyncStateHolder.setLastSyncTimeDisplay(formatted)
            }
        }
    }

    fun onConflictChoice(choice: ConflictChoice, applyToAll: Boolean) {
        SyncStateHolder.onConflictChoice(choice, applyToAll)
        showConflictDialog = null
    }

    fun resetSyncState() {
        syncPerformed = false
        errorMessage = null
        progressMessage = null
        isLoading = false
        showConflictDialog = null
        SyncStateHolder.resetSyncState()
    }

    fun disconnect() {
        driveServiceHelper = null
        SyncStateHolder.activeDriveServiceHelper = null
        errorMessage = null
    }

    fun queryDriveFiles() {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper ?: return
        isLoading = true
        progressMessage = "Querying Drive..."
        viewModelScope.launch {
            try {
                val manager = SyncManager(
                    application = getApplication(),
                    deviceId = deviceId,
                    driveServiceHelper = helper,
                    df = df,
                    nf = nf,
                    onProgressUpdate = { progressMessage = it },
                    onConflict = { ConflictChoice.KEEP_DRIVE },
                ) { error -> Log.e(TAG, "Query error: $error") }
                availableBackups = manager.getAvailableBackups()
                localBackups = manager.getLocalBackups()
                SyncStateHolder.setAvailableBackups(availableBackups)

                val report = StringBuilder("Files on Google Drive:\n\n")
                if (availableBackups.isEmpty()) {
                    report.append("No backups found.")
                } else {
                    availableBackups.forEach { file ->
                        report.append("- ${file.name}\n")
                    }
                }
                docContent = report.toString()
                SyncStateHolder.setDocContent(docContent)
            } catch (e: Exception) {
                Log.e(TAG, "Query failed", e)
                errorMessage = "Query failed: ${e.message}"
            } finally {
                isLoading = false
                progressMessage = null
            }
        }
    }

    fun performSync(onAuthError: (Exception) -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) {
            onAuthError(IllegalStateException("Drive not connected."))
            return
        }
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(getApplication(), deviceId, SyncService.ACTION_SYNC)
    }

    fun restore(fileName: String, onSuccess: () -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) return
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(
            getApplication(),
            deviceId,
            SyncService.ACTION_RESTORE,
            fileName = fileName
        )
    }

    fun manualUpload(onSuccess: () -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) return
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(getApplication(), deviceId, SyncService.ACTION_MANUAL_UPLOAD)
    }

    fun repairDatabase(onSuccess: () -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) return
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(getApplication(), deviceId, SyncService.ACTION_REPAIR)
    }

    fun deleteBackup(meta: DriveFileMeta, onAuthError: (Exception) -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) {
            onAuthError(IllegalStateException("Drive not connected."))
            return
        }
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(
            getApplication(),
            deviceId,
            SyncService.ACTION_DELETE_BACKUP,
            fileName = meta.name,
            fileId = meta.id
        )
    }

    fun clearBackups(onAuthError: (Exception) -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) {
            onAuthError(IllegalStateException("Drive not connected."))
            return
        }
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(getApplication(), deviceId, SyncService.ACTION_CLEAR_BACKUPS)
    }

    fun purgeOrphanPictures(onAuthError: (Exception) -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) {
            onAuthError(IllegalStateException("Drive not connected."))
            return
        }
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(getApplication(), deviceId, SyncService.ACTION_PURGE_ORPHANS)
    }

    fun loadDriveFilesDetails() {
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper ?: return
        if (isLoading) return
        isLoading = true
        progressMessage = "Scanning files on Google Drive..."
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val appDb = PayDatabase(getApplication())
                val pictureDao = appDb.getWorkOrderPictureDao()
                val workOrderDao = appDb.getWorkOrderDao()
                val payDayDao = appDb.getPayDayDao()

                val files = helper.queryFiles().files ?: emptyList()
                val items = files.map { file ->
                    val fileId = file.id ?: ""
                    val fileName = file.name ?: "Unnamed"
                    val sizeBytes: Long? = file.getSize()
                    val sizeFormatted = formatFileSize(sizeBytes)
                    val modifiedFormatted = file.modifiedTime?.let {
                        df.convertUtcToLocalDisplay(it.toStringRfc3339())
                    } ?: "Unknown date"

                    val isPhoto = fileName.startsWith("pic_") ||
                            fileName.endsWith(".webp") ||
                            fileName.endsWith(".jpg") ||
                            fileName.endsWith(".jpeg") ||
                            fileName.endsWith(".png")

                    val isBackup = fileName.endsWith(".db") ||
                            fileName.endsWith(".sqlite") ||
                            fileName.endsWith(".json") ||
                            fileName.contains("backup")

                    var woRef: String? = null
                    var isOrphan = false

                    if (isPhoto) {
                        val picId = try {
                            fileName.removePrefix("pic_")
                                .removeSuffix(".webp")
                                .removeSuffix(".jpg")
                                .removeSuffix(".jpeg")
                                .removeSuffix(".png")
                                .toLong()
                        } catch (_: Exception) {
                            null
                        }

                        if (picId != null) {
                            val wop = pictureDao.getWorkOrderPictureSync(picId)
                            if (wop != null && !wop.wopIsDeleted) {
                                val wo = workOrderDao.getWorkOrderByIdAnySync(wop.wopWorkOrderId)
                                woRef = if (wo != null) {
                                    "Work Order #${wo.woNumber} (${wo.woAddress.ifBlank { wo.woDescription }})"
                                } else {
                                    "Work Order ID #${wop.wopWorkOrderId}"
                                }
                            } else {
                                val wohp = pictureDao.getHistoryPictureSync(picId)
                                if (wohp != null && !wohp.wohpIsDeleted) {
                                    val hist =
                                        workOrderDao.getWorkOrderHistoryByIdAnySync(wohp.wohpHistoryId)
                                    val wo =
                                        hist?.let { workOrderDao.getWorkOrderByIdAnySync(it.woHistoryWorkOrderId) }
                                    val wd =
                                        hist?.let { payDayDao.getWorkDateSync(it.woHistoryWorkDateId) }
                                    woRef = if (wo != null) {
                                        "WO #${wo.woNumber} History (${wd?.wdDate ?: "Date #${hist.woHistoryWorkDateId}"})"
                                    } else {
                                        "History ID #${wohp.wohpHistoryId}"
                                    }
                                } else {
                                    val ep = pictureDao.getExpensePictureSync(picId)
                                    if (ep != null && !ep.epIsDeleted) {
                                        val exp =
                                            workOrderDao.getWorkOrderHistoryExpenseSync(ep.epExpenseId)
                                        val hist = exp?.let {
                                            workOrderDao.getWorkOrderHistoryByIdAnySync(it.woheHistoryId)
                                        }
                                        val wo =
                                            hist?.let { workOrderDao.getWorkOrderByIdAnySync(it.woHistoryWorkOrderId) }
                                        woRef = if (wo != null) {
                                            "WO #${wo.woNumber} Expense (${exp.woheSupplier.ifBlank { "Expense" }})"
                                        } else {
                                            "Expense ID #${ep.epExpenseId}"
                                        }
                                    } else {
                                        woRef = "Orphan (No database reference)"
                                        isOrphan = true
                                    }
                                }
                            }
                        } else {
                            woRef = "Orphan (No picture ID)"
                            isOrphan = true
                        }
                    }

                    DriveFileItem(
                        id = fileId,
                        name = fileName,
                        size = sizeBytes,
                        sizeFormatted = sizeFormatted,
                        modifiedTimeFormatted = modifiedFormatted,
                        isPicture = isPhoto,
                        isBackup = isBackup,
                        workOrderReference = woRef,
                        isOrphan = isOrphan
                    )
                }

                withContext(Dispatchers.Main) {
                    driveFilesList = items
                    SyncStateHolder.setDriveFilesList(items)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load Drive file details", e)
                withContext(Dispatchers.Main) {
                    errorMessage = "Failed to load Drive files: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isLoading = false
                    progressMessage = null
                }
            }
        }
    }

    fun deleteDriveFileItem(item: DriveFileItem, onAuthError: (Exception) -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper ?: return
        isLoading = true
        progressMessage = "Deleting ${item.name}..."
        viewModelScope.launch {
            try {
                helper.deleteFile(item.id)
                driveFilesList = driveFilesList.filter { it.id != item.id }
                SyncStateHolder.setDriveFilesList(driveFilesList)
                docContent = "Deleted ${item.name} from Google Drive."
                SyncStateHolder.setDocContent(docContent)
            } catch (e: Exception) {
                Log.e(TAG, "Delete file failed", e)
                onAuthError(e)
            } finally {
                isLoading = false
                progressMessage = null
            }
        }
    }

    fun autoCleanupDrivePhotos(onAuthError: (Exception) -> Unit) {
        if (isLoading) return
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper
        if (helper == null) {
            onAuthError(IllegalStateException("Drive not connected."))
            return
        }
        SyncStateHolder.activeDriveServiceHelper = helper
        SyncService.startSync(getApplication(), deviceId, SyncService.ACTION_AUTO_CLEANUP_PHOTOS)
    }

    suspend fun downloadPictureToCache(fileId: String, fileName: String): File? {
        val helper = driveServiceHelper ?: SyncStateHolder.activeDriveServiceHelper ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val storageDir = File(getApplication<Application>().cacheDir, "pictures").apply {
                    if (!exists()) mkdirs()
                }
                val picIdStr =
                    fileName.removePrefix("pic_").removePrefix("thumb_").substringBefore(".")
                val targetFile = File(storageDir, "pic_${picIdStr}.webp")
                if (targetFile.exists() && targetFile.length() > 0L) {
                    return@withContext targetFile
                }
                helper.downloadFileById(fileId, targetFile)
                if (targetFile.exists() && targetFile.length() > 0L) {
                    targetFile
                } else null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to download thumbnail for $fileName", e)
                null
            }
        }
    }

    private fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "${kb.toInt()} KB"
        val mb = kb / 1024.0
        return String.format(java.util.Locale.getDefault(), "%.2f MB", mb)
    }
}