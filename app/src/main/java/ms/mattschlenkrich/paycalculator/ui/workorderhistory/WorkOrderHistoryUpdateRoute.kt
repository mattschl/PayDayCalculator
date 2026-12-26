package ms.mattschlenkrich.paycalculator.ui.workorderhistory

import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DEFAULT_MIN_COLUMN_WIDTH
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.common.TimeWorkedTypes
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryMaterial
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryPictures
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryWorkPerformed
import ms.mattschlenkrich.paycalculator.data.model.MaterialInSequence
import ms.mattschlenkrich.paycalculator.data.viewmodel.AreaViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkOrderViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkPerformedViewModel
import ms.mattschlenkrich.paycalculator.ui.components.ConfirmationBottomSheet
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel
import ms.mattschlenkrich.paycalculator.ui.workorderhistory.composable.WorkOrderHistoryUpdateScreen
import java.io.File

@Composable
fun WorkOrderHistoryUpdateRoute(
    mainViewModel: MainViewModel,
    workOrderViewModel: WorkOrderViewModel,
    workPerformedViewModel: WorkPerformedViewModel,
    materialViewModel: MaterialViewModel,
    areaViewModel: AreaViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val settings by settingsViewModel.settings.observeAsState()
    val minColumnWidth = settings?.minColumnWidth ?: DEFAULT_MIN_COLUMN_WIDTH

    val initialHistory = mainViewModel.getWorkOrderHistory() ?: run {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    val historyWithDates by workOrderViewModel.getWorkOrderHistory(initialHistory.woHistoryId)
        .observeAsState()

    if (historyWithDates == null) {
        return
    }

    val history = historyWithDates!!.history
    val workOrder = historyWithDates!!.workOrder
    val workDate = historyWithDates!!.workDate
    val employer = mainViewModel.getEmployer() ?: return

    var workOrderNumber by rememberSaveable(workOrder.woNumber) { mutableStateOf(workOrder.woNumber) }
    val workOrderList by workOrderViewModel.getWorkOrdersByEmployerId(employer.employerId)
        .observeAsState(emptyList())
    var workOrderDescription by rememberSaveable(workOrder.woDescription) { mutableStateOf(workOrder.woDescription) }

    var regHours by rememberSaveable(
        history.woHistoryRegHours,
        history.woHistoryUpdateTime,
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                history.woHistoryRegHours,
            )
        )
    }
    var otHours by rememberSaveable(
        history.woHistoryOtHours,
        history.woHistoryUpdateTime,
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                history.woHistoryOtHours
            )
        )
    }
    var dblOtHours by rememberSaveable(
        history.woHistoryDblOtHours,
        history.woHistoryUpdateTime
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                history.woHistoryDblOtHours
            )
        )
    }
    var note by rememberSaveable(
        history.woHistoryNote,
        history.woHistoryUpdateTime
    ) { mutableStateOf(history.woHistoryNote ?: "") }

    var workPerformed by rememberSaveable { mutableStateOf("") }
    val workPerformedList by workPerformedViewModel.getWorkPerformedAll()
        .observeAsState(emptyList())
    var area by rememberSaveable { mutableStateOf("") }
    val areaList by areaViewModel.getAreasList().observeAsState(emptyList())
    var workPerformedNote by rememberSaveable { mutableStateOf("") }
    val workPerformedActualList by remember(history.woHistoryId) {
        workPerformedViewModel.getWorkPerformedCombinedByWorkOrderHistory(
            history.woHistoryId
        )
    }.observeAsState(emptyList())

    var materialQty by rememberSaveable { mutableStateOf("") }
    var materialName by rememberSaveable { mutableStateOf("") }
    val materialList by materialViewModel.getMaterialsList().observeAsState(emptyList())
    val materialActualList by remember(history.woHistoryId) {
        materialViewModel.getMaterialsByHistory(history.woHistoryId)
    }.observeAsState(emptyList())

    val expenseActualList by remember(history.woHistoryId) {
        workOrderViewModel.getExpensesByHistory(history.woHistoryId)
    }.observeAsState(emptyList())

    val historyPictures by workOrderViewModel.getPicturesByHistoryId(history.woHistoryId)
        .observeAsState(emptyList())

    LaunchedEffect(historyPictures) {
        val helper = mainViewModel.getOrInitializeDriveService(context) ?: return@LaunchedEffect
        historyPictures.forEach { pic ->
            val fullInCache = File(context.cacheDir, "pictures/pic_${pic.pictureId}.webp")
            val fullInFiles = File(context.filesDir, "pictures/pic_${pic.pictureId}.webp")
            val existsLocally = (fullInCache.exists() && fullInCache.length() > 0L) ||
                    (fullInFiles.exists() && fullInFiles.length() > 0L)
            if (!existsLocally && !pic.driveFileId.isNullOrBlank()) {
                workOrderViewModel.downloadPicture(
                    helper,
                    pic.pictureId,
                    pic.driveFileId,
                    context.cacheDir
                )
            }
        }
    }

    val timeWorkedList by remember(history.woHistoryId) {
        workOrderViewModel.getTimeWorkedForWorkOrderHistory(history.woHistoryId)
    }.observeAsState(emptyList())

    val isWorkOrderValid = workOrderList.any { it.woNumber == workOrderNumber }

    var isSaving by rememberSaveable { mutableStateOf(value = false) }
    var confirmAddWpName by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmAddMaterialPair by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) }

    val performAddWp: suspend (String) -> Unit = { wpName ->
        val wp = workPerformedViewModel.getOrCreateWorkPerformed(wpName)
        val a = areaViewModel.getOrCreateArea(area)
        if (wp != null) {
            workPerformedViewModel.insertWorkOrderHistoryWorkPerformed(
                WorkOrderHistoryWorkPerformed(
                    nf.generateRandomIdAsLong(),
                    history.woHistoryId,
                    wp.workPerformedId,
                    a?.areaId,
                    workPerformedNote,
                    workPerformedActualList.size + 1,
                    wowpIsDeleted = false,
                    df.getCurrentUTCTimeAsString()
                )
            )
            workPerformed = ""
            workPerformedNote = ""
        }
    }

    val performAddMaterial: suspend (String, String) -> Unit = { matName, qtyStr ->
        val m = materialViewModel.getOrCreateMaterial(matName)
        if (m != null) {
            materialViewModel.insertWorkOrderHistoryMaterial(
                WorkOrderHistoryMaterial(
                    nf.generateRandomIdAsLong(),
                    history.woHistoryId,
                    m.materialId,
                    qtyStr.toDoubleOrNull() ?: 1.0,
                    materialActualList.size + 1,
                    wohmIsDeleted = false,
                    df.getCurrentUTCTimeAsString()
                )
            )
            materialQty = ""
            materialName = ""
        }
    }

    val onRefreshHours = {
        val workedHours = timeWorkedList.filter {
            it.timeWorked.wohtTimeType != TimeWorkedTypes.BREAK.value
        }
        regHours = nf.displayNumberFromDouble(
            workedHours.asSequence().filter {
                it.timeWorked.wohtTimeType == TimeWorkedTypes.REG_HOURS.value
            }.sumOf { df.getTimeWorked(it.timeWorked.wohtStartTime, it.timeWorked.wohtEndTime) }
        )
        otHours = nf.displayNumberFromDouble(
            workedHours.asSequence().filter {
                it.timeWorked.wohtTimeType == TimeWorkedTypes.OT_HOURS.value
            }.sumOf { df.getTimeWorked(it.timeWorked.wohtStartTime, it.timeWorked.wohtEndTime) }
        )
        dblOtHours = nf.displayNumberFromDouble(
            workedHours.asSequence().filter {
                it.timeWorked.wohtTimeType == TimeWorkedTypes.DBL_OT_HOURS.value
            }.sumOf { df.getTimeWorked(it.timeWorked.wohtStartTime, it.timeWorked.wohtEndTime) }
        )
    }

    WorkOrderHistoryUpdateScreen(
        workDateDisplay = df.getDisplayDateWithYear(workDate.wdDate),
        employerName = employer.employerName,
        workOrderNumber = workOrderNumber,
        onWorkOrderNumberChange = { workOrderNumber = it },
        workOrderList = workOrderList,
        onWorkOrderSelected = { wo ->
            workOrderNumber = wo.woNumber
            workOrderDescription = wo.woDescription
        },
        onWorkOrderLongClick = {
            val wo = workOrderList.find { it.woNumber == workOrderNumber }
            wo?.let {
                mainViewModel.setWorkOrder(it)
                navController.navigate(Screen.WorkOrderUpdate.route)
            }
        },
        workOrderDescription = workOrderDescription,
        onWorkOrderButtonClick = {
            if (isWorkOrderValid) {
                val wo = workOrderList.find { it.woNumber == workOrderNumber }
                if (wo != null) {
                    mainViewModel.setWorkOrder(wo)
                    navController.navigate(Screen.WorkOrderUpdate.route)
                }
            } else {
                mainViewModel.setWorkOrderNumber(workOrderNumber)
                navController.navigate(Screen.WorkOrderAdd.route)
            }
        },
        workOrderButtonText = if (isWorkOrderValid) stringResource(R.string.edit)
        else stringResource(R.string.create),
        regHours = regHours,
        onRegHoursChange = { regHours = it },
        otHours = otHours,
        onOtHoursChange = { otHours = it },
        dblOtHours = dblOtHours,
        onDblOtHoursChange = { dblOtHours = it },
        onRefreshHours = onRefreshHours,
        note = note,
        onNoteChange = { note = it },
        onAddTimeClick = {
            coroutineScope.launch {
                val wo = workOrderViewModel.findWorkOrder(
                    workOrderNumber,
                    employer.employerId,
                )
                wo?.let {
                    workOrderViewModel.updateWorkOrderHistory(
                        history.copy(
                            woHistoryWorkOrderId = it.workOrderId,
                            woHistoryRegHours = regHours.toDoubleOrNull() ?: 0.0,
                            woHistoryOtHours = otHours.toDoubleOrNull() ?: 0.0,
                            woHistoryDblOtHours = dblOtHours.toDoubleOrNull() ?: 0.0,
                            woHistoryNote = note,
                            woHistoryUpdateTime = df.getCurrentUTCTimeAsString()
                        )
                    )
                }
                mainViewModel.setWorkOrderHistory(history)
                navController.navigate(Screen.WorkOrderHistoryTime.route)
            }
        },
        addTimeButtonText = if (timeWorkedList.isNotEmpty()) stringResource(R.string.edit_times)
        else stringResource(R.string.add_time),
        workPerformed = workPerformed,
        onWorkPerformedChange = { workPerformed = it },
        workPerformedList = workPerformedList,
        onWorkPerformedSelected = { wp ->
            workPerformed = wp.wpDescription
        },
        area = area,
        onAreaChange = { area = it },
        areaList = areaList,
        onAreaSelected = { a ->
            area = a.areaName
        },
        workPerformedNote = workPerformedNote,
        onWorkPerformedNoteChange = { workPerformedNote = it },
        onAddWorkPerformed = {
            val trimmedWp = workPerformed.trim()
            if (trimmedWp.isNotBlank()) {
                val exists =
                    workPerformedList.any { it.wpDescription.equals(trimmedWp, ignoreCase = true) }
                if (exists) {
                    coroutineScope.launch { performAddWp(trimmedWp) }
                } else {
                    confirmAddWpName = trimmedWp
                }
            }
        },
        workPerformedActualList = workPerformedActualList,
        onWorkPerformedItemClick = { item, action ->
            if (action == 0) { // Delete
                coroutineScope.launch {
                    workPerformedViewModel.deleteWorkOrderHistoryWorkPerformed(
                        item.workOrderHistoryWorkPerformed.workOrderHistoryWorkPerformedId,
                        df.getCurrentUTCTimeAsString()
                    )
                }
            }
        },
        materialQty = materialQty,
        onMaterialQtyChange = { materialQty = it },
        material = materialName,
        onMaterialChange = { materialName = it },
        materialList = materialList,
        onMaterialSelected = { m ->
            materialName = m.mName
        },
        onAddMaterial = {
            val trimmedMat = materialName.trim()
            if (trimmedMat.isNotBlank()) {
                val exists = materialList.any { it.mName.equals(trimmedMat, ignoreCase = true) }
                if (exists) {
                    coroutineScope.launch { performAddMaterial(trimmedMat, materialQty) }
                } else {
                    confirmAddMaterialPair = Pair(trimmedMat, materialQty)
                }
            }
        },
        materialActualList = materialActualList.map {
            MaterialInSequence(
                it.workOrderHistoryMaterial.workOrderHistoryMaterialId,
                it.workOrderHistoryMaterial.wohmHistoryId,
                it.workOrderHistoryMaterial.wohmMaterialId,
                it.material.mName,
                it.workOrderHistoryMaterial.wohmQuantity,
                it.workOrderHistoryMaterial.wohmSequence
            )
        },
        onMaterialItemClick = { item, action ->
            if (action == 0) { // Delete
                coroutineScope.launch {
                    materialViewModel.deleteWorkOrderHistoryMaterial(
                        item.workOrderHistoryMaterialId,
                        df.getCurrentUTCTimeAsString()
                    )
                }
            }
        },
        expenseActualList = expenseActualList,
        onAddExpenseClick = {
            mainViewModel.setWorkOrderHistoryExpense(null)
            navController.navigate(Screen.WorkOrderHistoryExpenseAdd.route)
        },
        onExpenseClick = { expense ->
            mainViewModel.setWorkOrderHistoryExpense(expense)
            navController.navigate(Screen.WorkOrderHistoryExpenseUpdate.route)
        },
        pictures = historyPictures,
        onPictureTaken = { file ->
            val pictureId = try {
                file.nameWithoutExtension.removePrefix("pic_").toLong()
            } catch (_: Exception) {
                nf.generateRandomIdAsLong()
            }
            val targetFile = File(context.cacheDir, "pictures/pic_$pictureId.webp")
            if ((file.absolutePath != targetFile.absolutePath) && file.exists()) {
                file.copyTo(targetFile, overwrite = true)
            }
            val now = df.getCurrentUTCTimeAsString()
            coroutineScope.launch {
                workOrderViewModel.generateThumbnailBackground(context.cacheDir, pictureId)
                workOrderViewModel.insertHistoryPicture(
                    WorkOrderHistoryPictures(
                        wohpPictureId = pictureId,
                        wohpHistoryId = history.woHistoryId,
                        wohpDriveFileId = null,
                        wohpIsDeleted = false,
                        wohpUploadTime = null,
                        wohpUpdateTime = now,
                    )
                )

                Toast.makeText(context, R.string.msg_picture_saved_locally, Toast.LENGTH_LONG)
                    .show()

                val helper = mainViewModel.getOrInitializeDriveService(context)
                if (helper != null && targetFile.exists()) {
                    try {
                        val driveId = helper.uploadFile(
                            localFile = targetFile,
                            mimeType = "image/webp",
                            driveFileName = "pic_$pictureId.webp",
                        )
                        val uploadTime = df.getCurrentUTCTimeAsString()
                        workOrderViewModel.insertHistoryPicture(
                            WorkOrderHistoryPictures(
                                wohpPictureId = pictureId,
                                wohpHistoryId = history.woHistoryId,
                                wohpDriveFileId = driveId,
                                wohpIsDeleted = false,
                                wohpUploadTime = uploadTime,
                                wohpUpdateTime = uploadTime,
                            )
                        )
                        Toast.makeText(
                            context,
                            R.string.msg_picture_uploaded_to_drive,
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (e: Exception) {
                        Log.e("WorkOrderHistoryUpdateRoute", "Background Drive upload failed", e)
                        workOrderViewModel.schedulePictureUpload()
                        Toast.makeText(
                            context,
                            R.string.msg_picture_pending_upload,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    workOrderViewModel.schedulePictureUpload()
                    Toast.makeText(context, R.string.msg_picture_pending_upload, Toast.LENGTH_LONG)
                        .show()
                }
            }
        },
        onDeletePicture = { picItem ->
            coroutineScope.launch {
                val now = df.getCurrentUTCTimeAsString()
                workOrderViewModel.deleteWorkOrderPictureById(picItem.pictureId, now)
                workOrderViewModel.deleteHistoryPictureById(picItem.pictureId, now)
                workOrderViewModel.deleteExpensePictureById(picItem.pictureId, now)
                val tempFile = File(context.cacheDir, "pictures/pic_${picItem.pictureId}.webp")
                if (tempFile.exists()) tempFile.delete()
            }
        },
        onDownloadPicture = { picItem ->
            val helper = mainViewModel.getOrInitializeDriveService(context)
            if (helper != null) {
                workOrderViewModel.downloadPicture(
                    helper,
                    picItem.pictureId,
                    picItem.driveFileId,
                    context.cacheDir
                )
            } else {
                Toast.makeText(context, R.string.msg_drive_not_connected, Toast.LENGTH_LONG).show()
            }
        },
        onDone = {
            if (!isSaving) {
                isSaving = true
                coroutineScope.launch {
                    try {
                        val trimmedWp = workPerformed.trim()
                        val trimmedArea = area.trim()
                        val trimmedWpNote = workPerformedNote.trim()
                        val trimmedMatName = materialName.trim()
                        val trimmedMatQty = materialQty.trim()
                        val trimmedWoNum = workOrderNumber.trim()
                        val trimmedNote = note.trim()

                        if (trimmedWp.isNotBlank()) {
                            val wp = workPerformedViewModel.getOrCreateWorkPerformed(trimmedWp)
                            val a = areaViewModel.getOrCreateArea(trimmedArea)
                            wp?.let { nonNullWp ->
                                workPerformedViewModel.insertWorkOrderHistoryWorkPerformed(
                                    WorkOrderHistoryWorkPerformed(
                                        nf.generateRandomIdAsLong(),
                                        history.woHistoryId,
                                        nonNullWp.workPerformedId,
                                        a?.areaId,
                                        trimmedWpNote,
                                        workPerformedActualList.size + 1,
                                        wowpIsDeleted = false,
                                        df.getCurrentUTCTimeAsString()
                                    )
                                )
                            }
                        }
                        if (trimmedMatName.isNotBlank()) {
                            val m = materialViewModel.getOrCreateMaterial(trimmedMatName)
                            if (m != null) {
                                materialViewModel.insertWorkOrderHistoryMaterial(
                                    WorkOrderHistoryMaterial(
                                        nf.generateRandomIdAsLong(),
                                        history.woHistoryId,
                                        m.materialId,
                                        trimmedMatQty.toDoubleOrNull() ?: 1.0,
                                        materialActualList.size + 1,
                                        wohmIsDeleted = false,
                                        df.getCurrentUTCTimeAsString()
                                    )
                                )
                            }
                        }
                        val wo = workOrderViewModel.findWorkOrder(
                            trimmedWoNum,
                            employer.employerId
                        )
                        if (wo != null) {
                            workOrderViewModel.updateWorkOrderHistory(
                                history.copy(
                                    woHistoryWorkOrderId = wo.workOrderId,
                                    woHistoryRegHours = regHours.trim().toDoubleOrNull() ?: 0.0,
                                    woHistoryOtHours = otHours.trim().toDoubleOrNull() ?: 0.0,
                                    woHistoryDblOtHours = dblOtHours.trim().toDoubleOrNull() ?: 0.0,
                                    woHistoryNote = trimmedNote,
                                    woHistoryUpdateTime = df.getCurrentUTCTimeAsString()
                                )
                            )
                        }
                        mainViewModel.setWorkDateObject(workDate)
                        mainViewModel.setCutOffDate(workDate.wdCutoffDate)
                        mainViewModel.clearWorkOrderHistoryData()
                        navController.popBackStack()
                    } catch (_: Exception) {
                        isSaving = false
                    }
                }
            }
        },
        onUpdateWorkPerformed = { item ->
            mainViewModel.setWorkPerformedHistoryId(item.workOrderHistoryWorkPerformed.workOrderHistoryWorkPerformedId)
            navController.navigate(Screen.WorkOrderHistoryWorkPerformedUpdate.route)
        },
        onUpdateWorkPerformedDefinition = { item ->
            mainViewModel.setWorkPerformedId(item.workPerformed.workPerformedId)
            navController.navigate(Screen.WorkPerformedUpdate.route)
        },
        onUpdateMaterialInHistory = { item ->
            mainViewModel.setMaterialId(item.workOrderHistoryMaterialId)
            navController.navigate(Screen.WorkOrderHistoryMaterialUpdate.route)
        },
        onUpdateMaterialDefinition = { item ->
            coroutineScope.launch {
                val material = materialViewModel.getMaterialSync(item.materialId)
                if (material != null) {
                    mainViewModel.setMaterial(material)
                    navController.navigate(Screen.MaterialUpdate.route)
                }
            }
        },
        isSaving = isSaving,
        minColumnWidth = minColumnWidth
    )

    ConfirmationBottomSheet(
        showDialog = confirmAddWpName != null,
        onDismissRequest = { confirmAddWpName = null },
        title = stringResource(R.string.confirm_add_work_performed),
        message = stringResource(
            R.string.confirm_create_new_work_performed,
            confirmAddWpName ?: ""
        ),
        confirmButtonText = stringResource(R.string.label_add),
        dismissButtonText = stringResource(R.string.cancel),
        onConfirm = {
            confirmAddWpName?.let { wpName ->
                coroutineScope.launch { performAddWp(wpName) }
            }
        }
    )

    ConfirmationBottomSheet(
        showDialog = confirmAddMaterialPair != null,
        onDismissRequest = { confirmAddMaterialPair = null },
        title = stringResource(R.string.confirm_add_material),
        message = stringResource(
            R.string.confirm_create_new_material,
            confirmAddMaterialPair?.first ?: ""
        ),
        confirmButtonText = stringResource(R.string.label_add),
        dismissButtonText = stringResource(R.string.cancel),
        onConfirm = {
            confirmAddMaterialPair?.let { (matName, qtyStr) ->
                coroutineScope.launch { performAddMaterial(matName, qtyStr) }
            }
        }
    )
}