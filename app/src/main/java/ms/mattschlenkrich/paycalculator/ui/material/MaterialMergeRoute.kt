package ms.mattschlenkrich.paycalculator.ui.material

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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DEFAULT_MIN_COLUMN_WIDTH
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.MaterialMerged
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.material.composable.MaterialMergeScreen
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel

@Composable
fun MaterialMergeRoute(
    mainViewModel: MainViewModel,
    materialViewModel: MaterialViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val settings by settingsViewModel.settings.observeAsState()
    val minColumnWidth = settings?.minColumnWidth ?: DEFAULT_MIN_COLUMN_WIDTH

    var materialId = mainViewModel.getMaterialId()
    if (materialId == null) {
        val mat = mainViewModel.getMaterial()
        if (mat != null) {
            materialId = mat.materialId
            mainViewModel.setMaterialId(materialId)
        } else {
            LaunchedEffect(Unit) {
                navController.popBackStack()
            }
            return
        }
    }

    val activeMaterialId = materialId
    val materialList by materialViewModel.getMaterialsList().observeAsState(emptyList())
    val parentMaterial by materialViewModel.getMaterial(activeMaterialId).observeAsState()
    val childList by materialViewModel.getMaterialAndChildList(activeMaterialId)
        .observeAsState(emptyList())
    val allChildIds by materialViewModel.getAllChildMaterialIds().observeAsState(emptyList())
    val allMasterIds by materialViewModel.getAllMasterMaterialIds().observeAsState(emptyList())

    val parentSuggestions = remember(materialList, allChildIds) {
        materialList.filter { it.materialId !in allChildIds }
    }

    val currentChildIdSet = remember(childList) {
        childList.map { it.materialChild.materialId }.toSet()
    }

    val childSuggestions =
        remember(materialList, allMasterIds, allChildIds, activeMaterialId, currentChildIdSet) {
            materialList.filter { item ->
                val id = item.materialId
                id != activeMaterialId && id !in allMasterIds && id !in allChildIds && id !in currentChildIdSet
            }
        }

    var parentDescription by rememberSaveable { mutableStateOf("") }
    var childDescription by rememberSaveable { mutableStateOf("") }
    var selectedChild by rememberSaveable {
        mutableStateOf<Material?>(
            null
        )
    }

    LaunchedEffect(parentMaterial) {
        parentMaterial?.let {
            parentDescription = it.mName
        }
    }

    MaterialMergeScreen(
        materialList = materialList,
        parentSuggestions = parentSuggestions,
        childSuggestions = childSuggestions,
        parentDescription = parentDescription,
        onParentDescriptionChange = { parentDescription = it },
        onParentSelected = {
            if (it.materialId in allChildIds) {
                Toast.makeText(context, R.string.err_child_cannot_be_master, Toast.LENGTH_LONG)
                    .show()
            } else {
                mainViewModel.setMaterialId(it.materialId)
                parentDescription = it.mName
            }
        },
        childList = childList,
        onRemoveChild = { child ->
            coroutineScope.launch {
                materialViewModel.deleteMaterialMerged(
                    child.materialMerged.materialMergeId,
                    df.getCurrentUTCTimeAsString()
                )
            }
        },
        childDescription = childDescription,
        onChildDescriptionChange = { childDescription = it },
        onChildSelected = {
            val id = it.materialId
            if (id == activeMaterialId) {
                Toast.makeText(context, R.string.err_cannot_merge_self, Toast.LENGTH_LONG).show()
            } else if (id in allMasterIds) {
                Toast.makeText(context, R.string.err_master_cannot_be_child, Toast.LENGTH_LONG)
                    .show()
            } else if (id in allChildIds || id in currentChildIdSet) {
                Toast.makeText(context, R.string.err_already_merged, Toast.LENGTH_LONG).show()
            } else {
                selectedChild = it
                childDescription = it.mName
            }
        },
        onMergeAction = { action ->
            val childId = selectedChild?.materialId
            if (childId != null) {
                if (childId == activeMaterialId) {
                    Toast.makeText(context, R.string.err_cannot_merge_self, Toast.LENGTH_LONG)
                        .show()
                    return@MaterialMergeScreen
                }
                if (activeMaterialId in allChildIds) {
                    Toast.makeText(context, R.string.err_child_cannot_be_master, Toast.LENGTH_LONG)
                        .show()
                    return@MaterialMergeScreen
                }
                if (childId in allMasterIds) {
                    Toast.makeText(context, R.string.err_master_cannot_be_child, Toast.LENGTH_LONG)
                        .show()
                    return@MaterialMergeScreen
                }
                if (childId in currentChildIdSet) {
                    Toast.makeText(context, R.string.err_already_merged, Toast.LENGTH_LONG).show()
                    return@MaterialMergeScreen
                }
                coroutineScope.launch {
                    if (action == 1) { // Keep
                        materialViewModel.insertMaterialMerged(
                            MaterialMerged(
                                nf.generateRandomIdAsLong(),
                                activeMaterialId,
                                childId,
                                false,
                                df.getCurrentUTCTimeAsString()
                            )
                        )
                    } else if (action == 2) { // Replace and delete
                        materialViewModel.updateMaterialMerged(
                            childId,
                            activeMaterialId,
                            df.getCurrentUTCTimeAsString()
                        )
                        materialViewModel.deleteMaterial(
                            childId,
                            df.getCurrentUTCTimeAsString()
                        )
                    }
                    childDescription = ""
                    selectedChild = null
                }
            }
        },
        onDoneClick = {
            navController.popBackStack()
        },
        onListItemSelected = {
            if (mainViewModel.getMaterialIsParent()) {
                if (it.materialId in allChildIds) {
                    Toast.makeText(context, R.string.err_child_cannot_be_master, Toast.LENGTH_LONG)
                        .show()
                } else {
                    mainViewModel.setMaterialId(it.materialId)
                    parentDescription = it.mName
                }
            } else {
                val id = it.materialId
                if (id == activeMaterialId) {
                    Toast.makeText(context, R.string.err_cannot_merge_self, Toast.LENGTH_LONG)
                        .show()
                } else if (id in allMasterIds) {
                    Toast.makeText(context, R.string.err_master_cannot_be_child, Toast.LENGTH_LONG)
                        .show()
                } else if (id in allChildIds || id in currentChildIdSet) {
                    Toast.makeText(context, R.string.err_already_merged, Toast.LENGTH_LONG).show()
                } else {
                    selectedChild = it
                    childDescription = it.mName
                }
            }
        },
        onAddNewItemClick = {
            navController.navigate(Screen.MaterialAdd.route)
        },
        minColumnWidth = minColumnWidth
    )
}