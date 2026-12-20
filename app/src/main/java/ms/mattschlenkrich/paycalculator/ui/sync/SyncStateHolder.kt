package ms.mattschlenkrich.paycalculator.ui.sync

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SyncStateHolder {
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _progressMessage = MutableStateFlow<String?>(null)
    val progressMessage: StateFlow<String?> = _progressMessage.asStateFlow()

    private val _docContent = MutableStateFlow("")
    val docContent: StateFlow<String> = _docContent.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _syncPerformed = MutableStateFlow(false)
    val syncPerformed: StateFlow<Boolean> = _syncPerformed.asStateFlow()

    private val _lastSyncTimeDisplay = MutableStateFlow<String?>(null)
    val lastSyncTimeDisplay: StateFlow<String?> = _lastSyncTimeDisplay.asStateFlow()

    private val _showConflictDialog = MutableStateFlow<ConflictInfo?>(null)
    val showConflictDialog: StateFlow<ConflictInfo?> = _showConflictDialog.asStateFlow()

    private val _availableBackups = MutableStateFlow<List<DriveFileMeta>>(emptyList())
    val availableBackups: StateFlow<List<DriveFileMeta>> = _availableBackups.asStateFlow()

    private val _driveFilesList = MutableStateFlow<List<DriveFileItem>>(emptyList())
    val driveFilesList: StateFlow<List<DriveFileItem>> = _driveFilesList.asStateFlow()

    var activeDriveServiceHelper: DriveServiceHelper? = null

    private var conflictDeferred: CompletableDeferred<ConflictChoice>? = null
    private var applyToAllChoice: ConflictChoice? = null

    fun setSyncing(syncing: Boolean) {
        _isSyncing.value = syncing
        if (syncing) {
            _errorMessage.value = null
            _syncPerformed.value = false
            applyToAllChoice = null
        }
    }

    fun resetSyncState() {
        _syncPerformed.value = false
        _errorMessage.value = null
        _progressMessage.value = null
        _isSyncing.value = false
        _showConflictDialog.value = null
        conflictDeferred = null
        applyToAllChoice = null
    }

    fun setProgressMessage(message: String?) {
        _progressMessage.value = message
    }

    fun setDocContent(content: String) {
        _docContent.value = content
    }

    fun appendDocContent(content: String) {
        _docContent.value = _docContent.value + content
    }

    fun setErrorMessage(error: String?) {
        _errorMessage.value = error
    }

    fun setSyncPerformed(performed: Boolean) {
        _syncPerformed.value = performed
    }

    fun setLastSyncTimeDisplay(display: String?) {
        _lastSyncTimeDisplay.value = display
    }

    fun setAvailableBackups(backups: List<DriveFileMeta>) {
        _availableBackups.value = backups
    }

    fun setDriveFilesList(files: List<DriveFileItem>) {
        _driveFilesList.value = files
    }

    suspend fun handleConflict(info: ConflictInfo): ConflictChoice {
        applyToAllChoice?.let { return it }
        val deferred = CompletableDeferred<ConflictChoice>()
        conflictDeferred = deferred
        _showConflictDialog.value = info
        return deferred.await()
    }

    fun onConflictChoice(choice: ConflictChoice, applyToAll: Boolean) {
        if (applyToAll) {
            applyToAllChoice = choice
        }
        conflictDeferred?.complete(choice)
        _showConflictDialog.value = null
    }
}