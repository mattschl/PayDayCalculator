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
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.MaterialCostHistory
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.material.composable.AddCostHistoryDialog
import ms.mattschlenkrich.paycalculator.ui.material.composable.MaterialUpdateScreen

@Composable
fun MaterialAddRoute(
    mainViewModel: MainViewModel,
    materialViewModel: MaterialViewModel,
    navController: NavController
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val materialList by materialViewModel.getMaterialsList().observeAsState(emptyList())

    var name by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }

    var calculatingField by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCostDialog by rememberSaveable { mutableStateOf(false) }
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
        onDismissRequest = { showAddCostDialog = false },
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
            val tempCostItem = MaterialCostHistory(
                materialExpenseHistoryId = nf.generateRandomIdAsLong(),
                mehMaterialId = 0L,
                mehRawCost = costVal,
                mehPurchaseDate = newCostDateInput,
                mehIsDeleted = false,
                mehUpdateTime = df.getCurrentUTCTimeAsString()
            )
            costHistoryList.add(tempCostItem)
            showAddCostDialog = false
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
                val materialId = nf.generateRandomIdAsLong()
                val now = df.getCurrentUTCTimeAsString()
                val newMaterial = Material(
                    materialId,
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
                            mehMaterialId = materialId,
                            mehUpdateTime = now
                        )
                    )
                }

                mainViewModel.setMaterial(newMaterial)
                mainViewModel.setMaterialId(materialId)
                navController.popBackStack()
            }
        },
        onMergeClick = null,
        onCancelClick = { navController.popBackStack() },
        title = stringResource(R.string.add_material),
        updateButtonText = stringResource(R.string.label_add),
        pictures = emptyList(),
        costHistoryList = costHistoryList,
        onAddCostHistoryClick = {
            newCostInput = cost
            newCostDateInput = df.getCurrentDateAsString()
            showAddCostDialog = true
        },
        onDeleteCostHistoryClick = { historyItem ->
            costHistoryList.remove(historyItem)
        }
    )
}