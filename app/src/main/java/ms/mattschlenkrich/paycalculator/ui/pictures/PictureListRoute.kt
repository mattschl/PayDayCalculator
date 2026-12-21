package ms.mattschlenkrich.paycalculator.ui.pictures

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.data.entity.MaterialPictureJunction
import ms.mattschlenkrich.paycalculator.data.model.PictureDetail
import ms.mattschlenkrich.paycalculator.data.model.PictureItem
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDayViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkOrderViewModel
import ms.mattschlenkrich.paycalculator.ui.components.MaterialPictureAttachmentDialog
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.pictures.composable.PictureListScreen
import java.io.File

@Composable
fun PictureListRoute(
    mainViewModel: MainViewModel,
    workOrderViewModel: WorkOrderViewModel,
    materialViewModel: MaterialViewModel,
    payDayViewModel: PayDayViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val df = remember { DateFunctions() }

    var pictureDetails by remember { mutableStateOf<List<PictureDetail>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(refreshTrigger) {
        pictureDetails = workOrderViewModel.getAllPictureDetailsSync()
    }

    val allMaterials by materialViewModel.getMaterialsList().observeAsState(emptyList())
    var selectedPictureForMaterials by remember { mutableStateOf<PictureItem?>(null) }
    val attachedMaterials by if (selectedPictureForMaterials != null) {
        workOrderViewModel.getMaterialsForPicture(selectedPictureForMaterials!!.pictureId)
            .observeAsState(emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }

    PictureListScreen(
        pictureDetails = pictureDetails,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onWorkOrderClick = { workOrder ->
            mainViewModel.setWorkOrder(workOrder)
            navController.navigate(Screen.WorkOrderUpdate.route)
        },
        onHistoryClick = { historyInfo ->
            coroutineScope.launch {
                val hist =
                    workOrderViewModel.getWorkOrderHistoryByIdAnySync(historyInfo.woHistoryId)
                val wd = payDayViewModel.getWorkDateSync(historyInfo.workDateId)
                if (hist != null && wd != null) {
                    mainViewModel.setWorkDateObject(wd)
                    mainViewModel.setCutOffDate(wd.wdCutoffDate)
                    mainViewModel.setWorkOrderHistory(hist)
                    navController.navigate(Screen.WorkOrderHistoryUpdate.route)
                }
            }
        },
        onExpenseClick = { expense ->
            coroutineScope.launch {
                val hist = workOrderViewModel.getWorkOrderHistoryByIdAnySync(expense.woheHistoryId)
                if (hist != null) {
                    val wd = payDayViewModel.getWorkDateSync(hist.woHistoryWorkDateId)
                    if (wd != null) {
                        mainViewModel.setWorkDateObject(wd)
                        mainViewModel.setCutOffDate(wd.wdCutoffDate)
                        mainViewModel.setWorkOrderHistory(hist)
                        mainViewModel.setWorkOrderHistoryExpense(expense)
                        navController.navigate(Screen.WorkOrderHistoryExpenseUpdate.route)
                    }
                }
            }
        },
        onMaterialClick = { material ->
            mainViewModel.setMaterial(material)
            navController.navigate(Screen.MaterialUpdate.route)
        },
        onDeletePicture = { picItem ->
            val now = df.getCurrentUTCTimeAsString()
            coroutineScope.launch {
                workOrderViewModel.deleteWorkOrderPictureById(picItem.pictureId, now)
                workOrderViewModel.deleteHistoryPictureById(picItem.pictureId, now)
                workOrderViewModel.deleteExpensePictureById(picItem.pictureId, now)
                val tempFile = File(context.cacheDir, "pictures/pic_${picItem.pictureId}.webp")
                if (tempFile.exists()) tempFile.delete()
                refreshTrigger++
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
                refreshTrigger++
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
        onDismissRequest = {
            selectedPictureForMaterials = null
            refreshTrigger++
        },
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
                    refreshTrigger++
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
                        refreshTrigger++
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
                    refreshTrigger++
                }
            }
        }
    )
}