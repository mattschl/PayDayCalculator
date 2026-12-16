package ms.mattschlenkrich.paycalculator.ui.workorderhistory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.model.WorkOrderHistoryMaterialCombined
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkOrderViewModel
import ms.mattschlenkrich.paycalculator.ui.workorderhistory.composable.WorkOrderHistoryMaterialUpdateScreen

@Composable
fun WorkOrderHistoryMaterialUpdateRoute(
    mainViewModel: MainViewModel,
    workOrderViewModel: WorkOrderViewModel,
    materialViewModel: MaterialViewModel,
    navController: NavController
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()

    val initialHistory = mainViewModel.getWorkOrderHistory()
    val materialId = mainViewModel.getMaterialId()

    if (initialHistory == null || materialId == null) {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    val historyWithDates by workOrderViewModel.getWorkOrderHistory(initialHistory.woHistoryId)
        .observeAsState()
    val materialSuggestions by materialViewModel.getMaterialsList().observeAsState(emptyList())

    var materialHistory by rememberSaveable {
        mutableStateOf<WorkOrderHistoryMaterialCombined?>(
            null
        )
    }
    LaunchedEffect(materialId) {
        materialHistory = materialViewModel.getWorkOrderHistoryMaterialCombined(materialId)
    }

    if (materialHistory == null || historyWithDates == null) return

    var mName by rememberSaveable { mutableStateOf(materialHistory!!.material.mName) }
    var qty by rememberSaveable { mutableStateOf(nf.displayNumberFromDouble(materialHistory!!.workOrderHistoryMaterial.wohmQuantity)) }

    WorkOrderHistoryMaterialUpdateScreen(
        mainViewModel = mainViewModel,
        navController = navController,
        info = stringResource(R.string.edit_material_used_for_wo_) +
                " ${historyWithDates!!.workOrder.woNumber} " +
                stringResource(R.string.fmt_at_newline) + " ${historyWithDates!!.workOrder.woAddress}\n" +
                historyWithDates!!.workOrder.woDescription,
        materialName = mName,
        onMaterialNameChange = { mName = it },
        materialSuggestions = materialSuggestions.map { it.mName },
        quantity = qty,
        onQuantityChange = { qty = it },
        originalMaterialLabel = stringResource(R.string.original_material_) + " ${materialHistory!!.material.mName}",
        originalQuantityLabel = stringResource(R.string.original_quantity_) + " ${
            nf.displayNumberFromDouble(
                materialHistory!!.workOrderHistoryMaterial.wohmQuantity
            )
        }",
        onDoneClick = {
            coroutineScope.launch {
                val material = materialViewModel.getMaterialSync(mName.trim())
                if (material != null) {
                    materialViewModel.updateWorkOrderHistoryMaterial(
                        materialHistory!!.workOrderHistoryMaterial.copy(
                            wohmMaterialId = material.materialId,
                            wohmQuantity = qty.trim().toDoubleOrNull() ?: 0.0,
                            wohmUpdateTime = df.getCurrentUTCTimeAsString()
                        )
                    )
                }
                navController.popBackStack()
            }
        }
    )
}