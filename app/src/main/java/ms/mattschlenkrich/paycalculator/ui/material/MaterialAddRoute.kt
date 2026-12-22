package ms.mattschlenkrich.paycalculator.ui.material

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.ExpensePictures
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.MaterialCostHistory
import ms.mattschlenkrich.paycalculator.data.entity.MaterialPictureJunction
import ms.mattschlenkrich.paycalculator.data.model.PictureItem
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkOrderViewModel
import ms.mattschlenkrich.paycalculator.ui.components.MaterialPictureAttachmentDialog
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.material.composable.AddCostHistoryDialog
import ms.mattschlenkrich.paycalculator.ui.material.composable.MaterialUpdateScreen
import java.io.File

@Composable
fun MaterialAddRoute(
    mainViewModel: MainViewModel,
    materialViewModel: MaterialViewModel,
    workOrderViewModel: WorkOrderViewModel,
    navController: NavController
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val materialList by materialViewModel.getMaterialsList().observeAsState(emptyList())
    val activeMaterialId = remember { nf.generateRandomIdAsLong() }

    val pictures by materialViewModel.getPicturesByMaterialId(activeMaterialId)
        .observeAsState(emptyList())

    val allMaterials by materialViewModel.getMaterialsList().observeAsState(emptyList())
    var selectedPictureForMaterials by remember { mutableStateOf<PictureItem?>(null) }
    val attachedMaterials by if (selectedPictureForMaterials != null) {
        workOrderViewModel.getMaterialsForPicture(selectedPictureForMaterials!!.pictureId)
            .observeAsState(emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }

    var name by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }

    var calculatingField by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCostDialog by rememberSaveable { mutableStateOf(false) }
    var editingCostHistoryIndex by remember { mutableStateOf<Int?>(null) }
    var newCostInput by rememberSaveable { mutableStateOf("") }
    var newCostDateInput by rememberSaveable { mutableStateOf(df.getCurrentDateAsString()) }

    val costHistoryList = remember { mutableStateListOf<MaterialCostHistory>() }

    val pendingTransfer = mainViewModel.transferNumState.value
    LaunchedEffect(pendingTransfer) {
        if (pendingTransfer != null) {
            when (calculatingField) {
                "cost" -> {
                    cost = nf.displayDollars(pendingTransfer)
                }

                "price" -> {
                    price = nf.displayDollars(pendingTransfer)
                }

                "newCost" -> {
                    newCostInput = nf.displayDollars(pendingTransfer)
                }
            }
            mainViewModel.clearTransferNum()
            calculatingField = null
        }
    }

    AddCostHistoryDialog(
        showDialog = showAddCostDialog,
        onDismissRequest = {
            showAddCostDialog = false
            editingCostHistoryIndex = null
        },
        title = if (editingCostHistoryIndex != null) stringResource(R.string.edit_cost_history) else stringResource(
            R.string.add_cost_history
        ),
        purchaseDate = newCostDateInput,
        onPurchaseDateClick = {
            df.showDatePicker(context, newCostDateInput) {
                newCostDateInput = it
            }
        },
        costInput = newCostInput,
        onCostInputChange = { newCostInput = it },
        onCalculatorClick = {
            calculatingField = "newCost"
            mainViewModel.setCalculatorInput(
                nf.getDoubleFromDollars(
                    newCostInput
                )
            )
            navController.navigate(Screen.Calculator.route)
        },
        onSaveClick = {
            val costVal = nf.getDoubleFromDollars(newCostInput)
            val editIdx = editingCostHistoryIndex
            if (editIdx != null && editIdx in costHistoryList.indices) {
                val existing = costHistoryList[editIdx]
                costHistoryList[editIdx] = existing.copy(
                    mehRawCost = costVal,
                    mehPurchaseDate = newCostDateInput,
                    mehUpdateTime = df.getCurrentUTCTimeAsString()
                )
            } else {
                val tempCostItem = MaterialCostHistory(
                    materialExpenseHistoryId = nf.generateRandomIdAsLong(),
                    mehMaterialId = 0L,
                    mehRawCost = costVal,
                    mehPurchaseDate = newCostDateInput,
                    mehIsDeleted = false,
                    mehUpdateTime = df.getCurrentUTCTimeAsString()
                )
                costHistoryList.add(tempCostItem)
            }
            showAddCostDialog = false
            editingCostHistoryIndex = null
        },
        df = df
    )

    MaterialUpdateScreen(
        name = name,
        onNameChange = { name = it },
        cost = cost,
        onCostChange = { cost = it },
        price = price,
        onPriceChange = { price = it },
        onCostCalcClick = {
            calculatingField = "cost"
            mainViewModel.setCalculatorInput(nf.getDoubleFromDollars(cost))
            navController.navigate(Screen.Calculator.route)
        },
        onPriceCalcClick = {
            calculatingField = "price"
            mainViewModel.setCalculatorInput(nf.getDoubleFromDollars(price))
            navController.navigate(Screen.Calculator.route)
        },
        onUpdateClick = {
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) {
                Toast.makeText(
                    context,
                    R.string.msg_material_name_required,
                    Toast.LENGTH_LONG
                ).show()
                return@MaterialUpdateScreen
            }
            if (materialList.any { it.mName.equals(trimmedName, ignoreCase = true) }) {
                Toast.makeText(
                    context,
                    R.string.msg_material_name_exists,
                    Toast.LENGTH_LONG
                ).show()
                return@MaterialUpdateScreen
            }

            coroutineScope.launch {
                val now = df.getCurrentUTCTimeAsString()
                val newMaterial = Material(
                    activeMaterialId,
                    trimmedName,
                    nf.getDoubleFromDollars(cost.trim()),
                    nf.getDoubleFromDollars(price.trim()),
                    mIsDeleted = false,
                    mUpdateTime = now
                )
                materialViewModel.insertMaterial(newMaterial)

                costHistoryList.forEach { historyItem ->
                    materialViewModel.insertMaterialCostHistory(
                        historyItem.copy(
                            mehMaterialId = activeMaterialId,
                            mehUpdateTime = now
                        )
                    )
                }

                mainViewModel.setMaterial(newMaterial)
                mainViewModel.setMaterialId(activeMaterialId)
                navController.popBackStack()
            }
        },
        onMergeClick = null,
        onCancelClick = { navController.popBackStack() },
        title = stringResource(R.string.add_material),
        updateButtonText = stringResource(R.string.label_add),
        pictures = pictures,
        costHistoryList = costHistoryList,
        onAddCostHistoryClick = {
            editingCostHistoryIndex = null
            newCostInput = nf.displayDollars(nf.getDoubleFromDollars(cost))
            newCostDateInput = df.getCurrentDateAsString()
            showAddCostDialog = true
        },
        onEditCostHistoryClick = { historyItem ->
            val index = costHistoryList.indexOf(historyItem)
            editingCostHistoryIndex = if (index != -1) index else null
            newCostInput = nf.displayDollars(historyItem.mehRawCost)
            newCostDateInput = historyItem.mehPurchaseDate
            showAddCostDialog = true
        },
        onDeleteCostHistoryClick = { historyItem ->
            costHistoryList.remove(historyItem)
        },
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
                workOrderViewModel.insertExpensePicture(
                    ExpensePictures(
                        epPictureId = pictureId,
                        epExpenseId = 0L,
                        epDriveFileId = null,
                        epIsDeleted = false,
                        epUploadTime = null,
                        epUpdateTime = now
                    )
                )
                workOrderViewModel.insertMaterialPictureJunction(
                    MaterialPictureJunction(
                        mpjMaterialId = activeMaterialId,
                        mpjPictureId = pictureId,
                        mpjIsDeleted = false,
                        mpjUpdateTime = now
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
                            driveFileName = "pic_$pictureId.webp"
                        )
                        val uploadTime = df.getCurrentUTCTimeAsString()
                        workOrderViewModel.insertExpensePicture(
                            ExpensePictures(
                                epPictureId = pictureId,
                                epExpenseId = 0L,
                                epDriveFileId = driveId,
                                epIsDeleted = false,
                                epUploadTime = uploadTime,
                                epUpdateTime = uploadTime
                            )
                        )
                        Toast.makeText(
                            context,
                            R.string.msg_picture_uploaded_to_drive,
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (_: Exception) {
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
            val now = df.getCurrentUTCTimeAsString()
            coroutineScope.launch {
                workOrderViewModel.deleteMaterialPictureJunction(
                    activeMaterialId,
                    picItem.pictureId,
                    now
                )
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
        onManagePictureMaterials = { picture ->
            selectedPictureForMaterials = picture
        },
        attachedMaterialsForPicture = { pic ->
            if (pic.pictureId == selectedPictureForMaterials?.pictureId) attachedMaterials else emptyList()
        }
    )

    MaterialPictureAttachmentDialog(
        showDialog = selectedPictureForMaterials != null,
        onDismissRequest = { selectedPictureForMaterials = null },
        picture = selectedPictureForMaterials,
        attachedMaterials = attachedMaterials,
        allMaterials = allMaterials,
        onAddMaterialLink = { material ->
            val now = df.getCurrentUTCTimeAsString()
            coroutineScope.launch {
                selectedPictureForMaterials?.let { pic ->
                    workOrderViewModel.insertMaterialPictureJunction(
                        MaterialPictureJunction(
                            mpjMaterialId = material.materialId,
                            mpjPictureId = pic.pictureId,
                            mpjUpdateTime = now
                        )
                    )
                }
            }
        },
        onAddNewMaterialAndLink = { materialName ->
            val now = df.getCurrentUTCTimeAsString()
            coroutineScope.launch {
                val newMaterial = materialViewModel.getOrCreateMaterial(materialName)
                if (newMaterial != null) {
                    selectedPictureForMaterials?.let { pic ->
                        workOrderViewModel.insertMaterialPictureJunction(
                            MaterialPictureJunction(
                                mpjMaterialId = newMaterial.materialId,
                                mpjPictureId = pic.pictureId,
                                mpjUpdateTime = now
                            )
                        )
                    }
                }
            }
        },
        onRemoveMaterialLink = { material ->
            val now = df.getCurrentUTCTimeAsString()
            coroutineScope.launch {
                selectedPictureForMaterials?.let { pic ->
                    workOrderViewModel.deleteMaterialPictureJunction(
                        material.materialId,
                        pic.pictureId,
                        now
                    )
                }
            }
        }
    )
}