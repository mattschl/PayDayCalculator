package ms.mattschlenkrich.paycalculator.ui.workperformed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DEFAULT_MIN_COLUMN_WIDTH
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.WorkPerformed
import ms.mattschlenkrich.paycalculator.data.entity.WorkPerformedMerged
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkPerformedViewModel
import ms.mattschlenkrich.paycalculator.ui.components.CapitalizedOutlinedTextField
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel
import ms.mattschlenkrich.paycalculator.ui.workperformed.composable.WorkPerformedMergeScreen

@Composable
fun WorkPerformedMergeRoute(
    mainViewModel: MainViewModel,
    workPerformedViewModel: WorkPerformedViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()

    val settings by settingsViewModel.settings.observeAsState()
    val minColumnWidth = settings?.minColumnWidth ?: DEFAULT_MIN_COLUMN_WIDTH

    val wpId = mainViewModel.getWorkPerformedId()
    if (wpId == null) {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    val workPerformedList by workPerformedViewModel.getWorkPerformedAll()
        .observeAsState(emptyList())
    val parentWorkPerformed by workPerformedViewModel.getWorkPerformed(wpId).observeAsState()
    val childList by workPerformedViewModel.getWorkPerformedAndChildList(wpId)
        .observeAsState(emptyList())

    var parentDescription by rememberSaveable { mutableStateOf("") }
    var childDescription by rememberSaveable { mutableStateOf("") }
    var selectedChild by rememberSaveable {
        mutableStateOf<WorkPerformed?>(
            null
        )
    }

    var showAddNewDialog by rememberSaveable { mutableStateOf(false) }
    var newDescriptionInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(parentWorkPerformed) {
        parentWorkPerformed?.let {
            parentDescription = it.wpDescription
        }
    }

    if (showAddNewDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddNewDialog = false
                newDescriptionInput = ""
            },
            title = { Text(stringResource(R.string.add_work_performed)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.enter_work_performed))
                    CapitalizedOutlinedTextField(
                        value = newDescriptionInput,
                        onValueChange = { newDescriptionInput = it },
                        label = { Text(stringResource(R.string.work_performed)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newDescriptionInput.trim()
                        if (trimmed.isNotBlank()) {
                            coroutineScope.launch {
                                val newWp = workPerformedViewModel.getOrCreateWorkPerformed(trimmed)
                                if (newWp != null) {
                                    if (mainViewModel.getWorkPerformedIsMaster()) {
                                        mainViewModel.setWorkPerformedId(newWp.workPerformedId)
                                        parentDescription = newWp.wpDescription
                                    } else {
                                        selectedChild = newWp
                                        childDescription = newWp.wpDescription
                                    }
                                }
                            }
                        }
                        showAddNewDialog = false
                        newDescriptionInput = ""
                    },
                    enabled = newDescriptionInput.isNotBlank()
                ) {
                    Text(stringResource(R.string.label_add))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddNewDialog = false
                        newDescriptionInput = ""
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    WorkPerformedMergeScreen(
        workPerformedList = workPerformedList,
        parentDescription = parentDescription,
        onParentDescriptionChange = { parentDescription = it },
        onParentSelected = {
            mainViewModel.setWorkPerformedId(it.workPerformedId)
            parentDescription = it.wpDescription
        },
        childList = childList,
        onRemoveChild = { child ->
            coroutineScope.launch {
                workPerformedViewModel.deleteWorkPerformedMerged(
                    child.workPerformedMerged.workPerformedMergeId,
                    df.getCurrentUTCTimeAsString()
                )
            }
        },
        childDescription = childDescription,
        onChildDescriptionChange = { childDescription = it },
        onChildSelected = {
            selectedChild = it
            childDescription = it.wpDescription
        },
        onMergeAction = { action ->
            val childId = selectedChild?.workPerformedId
            if (childId != null && childId != wpId) {
                coroutineScope.launch {
                    if (action == 1) { // Keep
                        workPerformedViewModel.insertWorkPerformedMerged(
                            WorkPerformedMerged(
                                nf.generateRandomIdAsLong(),
                                wpId,
                                childId,
                                false,
                                df.getCurrentUTCTimeAsString()
                            )
                        )
                    } else if (action == 2) { // Replace and delete
                        workPerformedViewModel.updateWorkPerformedMerged(childId, wpId)
                        workPerformedViewModel.deleteWorkPerformed(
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
            if (mainViewModel.getWorkPerformedIsMaster()) {
                mainViewModel.setWorkPerformedId(it.workPerformedId)
                parentDescription = it.wpDescription
            } else {
                selectedChild = it
                childDescription = it.wpDescription
            }
        },
        onAddNewItemClick = {
            showAddNewDialog = true
        },
        minColumnWidth = minColumnWidth
    )
}