package ms.mattschlenkrich.paycalculator.ui.jobspec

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
import ms.mattschlenkrich.paycalculator.data.entity.JobSpec
import ms.mattschlenkrich.paycalculator.data.entity.JobSpecMerged
import ms.mattschlenkrich.paycalculator.data.viewmodel.JobSpecViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.ui.jobspec.composable.JobSpecMergeScreen
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel

@Composable
fun JobSpecMergeRoute(
    mainViewModel: MainViewModel,
    jobSpecViewModel: JobSpecViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val settings by settingsViewModel.settings.observeAsState()
    val minColumnWidth = settings?.minColumnWidth ?: DEFAULT_MIN_COLUMN_WIDTH

    val jsId = mainViewModel.getJobSpecId()
    if (jsId == null) {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    val activeJobSpecId = jsId
    val jobSpecList by jobSpecViewModel.searchJobSpecs("").observeAsState(emptyList())
    val parentJobSpec by jobSpecViewModel.getJobSpec(activeJobSpecId).observeAsState()
    val childList by jobSpecViewModel.getJobSpecAndChildList(activeJobSpecId)
        .observeAsState(emptyList())
    val allChildIds by jobSpecViewModel.getAllChildJobSpecIds().observeAsState(emptyList())
    val allMasterIds by jobSpecViewModel.getAllMasterJobSpecIds().observeAsState(emptyList())

    val parentSuggestions = remember(jobSpecList, allChildIds) {
        jobSpecList.filter { it.jobSpecId !in allChildIds }
    }

    val currentChildIdSet = remember(childList) {
        childList.map { it.jobSpecChild.jobSpecId }.toSet()
    }

    val childSuggestions =
        remember(jobSpecList, allMasterIds, allChildIds, activeJobSpecId, currentChildIdSet) {
            jobSpecList.filter { item ->
                val id = item.jobSpecId
                id != activeJobSpecId && id !in allMasterIds && id !in allChildIds && id !in currentChildIdSet
            }
        }

    var parentDescription by rememberSaveable { mutableStateOf("") }
    var childDescription by rememberSaveable { mutableStateOf("") }
    var selectedChild by rememberSaveable {
        mutableStateOf<JobSpec?>(
            null
        )
    }

    LaunchedEffect(parentJobSpec) {
        parentJobSpec?.let {
            parentDescription = it.jsName
        }
    }

    JobSpecMergeScreen(
        jobSpecList = jobSpecList,
        parentSuggestions = parentSuggestions,
        childSuggestions = childSuggestions,
        parentName = parentDescription,
        onParentNameChange = { parentDescription = it },
        onParentSelected = {
            if (it.jobSpecId in allChildIds) {
                Toast.makeText(context, R.string.err_child_cannot_be_master, Toast.LENGTH_LONG)
                    .show()
            } else {
                mainViewModel.setJobSpecId(it.jobSpecId)
                parentDescription = it.jsName
            }
        },
        childList = childList,
        onRemoveChild = { child ->
            coroutineScope.launch {
                jobSpecViewModel.deleteJobSpecMerged(
                    child.jobSpecMerged.jobSpecMergedId,
                    df.getCurrentUTCTimeAsString()
                )
            }
        },
        childName = childDescription,
        onChildNameChange = { childDescription = it },
        onChildSelected = {
            val id = it.jobSpecId
            if (id == activeJobSpecId) {
                Toast.makeText(context, R.string.err_cannot_merge_self, Toast.LENGTH_LONG).show()
            } else if (id in allMasterIds) {
                Toast.makeText(context, R.string.err_master_cannot_be_child, Toast.LENGTH_LONG)
                    .show()
            } else if (id in allChildIds || id in currentChildIdSet) {
                Toast.makeText(context, R.string.err_already_merged, Toast.LENGTH_LONG).show()
            } else {
                selectedChild = it
                childDescription = it.jsName
            }
        },
        onMergeAction = { action ->
            val childId = selectedChild?.jobSpecId
            if (childId != null) {
                if (childId == activeJobSpecId) {
                    Toast.makeText(context, R.string.err_cannot_merge_self, Toast.LENGTH_LONG)
                        .show()
                    return@JobSpecMergeScreen
                }
                if (activeJobSpecId in allChildIds) {
                    Toast.makeText(context, R.string.err_child_cannot_be_master, Toast.LENGTH_LONG)
                        .show()
                    return@JobSpecMergeScreen
                }
                if (childId in allMasterIds) {
                    Toast.makeText(context, R.string.err_master_cannot_be_child, Toast.LENGTH_LONG)
                        .show()
                    return@JobSpecMergeScreen
                }
                if (childId in currentChildIdSet) {
                    Toast.makeText(context, R.string.err_already_merged, Toast.LENGTH_LONG).show()
                    return@JobSpecMergeScreen
                }
                coroutineScope.launch {
                    if (action == 1) { // Keep
                        jobSpecViewModel.insertJobSpecMerged(
                            JobSpecMerged(
                                nf.generateRandomIdAsLong(),
                                activeJobSpecId,
                                childId,
                                false,
                                df.getCurrentUTCTimeAsString()
                            )
                        )
                    } else if (action == 2) { // Replace and delete
                        jobSpecViewModel.updateJobSpecMerged(childId, activeJobSpecId)
                        jobSpecViewModel.deleteJobSpec(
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
            if (mainViewModel.getJobSpecIsMaster()) {
                if (it.jobSpecId in allChildIds) {
                    Toast.makeText(context, R.string.err_child_cannot_be_master, Toast.LENGTH_LONG)
                        .show()
                } else {
                    mainViewModel.setJobSpecId(it.jobSpecId)
                    parentDescription = it.jsName
                }
            } else {
                val id = it.jobSpecId
                if (id == activeJobSpecId) {
                    Toast.makeText(context, R.string.err_cannot_merge_self, Toast.LENGTH_LONG)
                        .show()
                } else if (id in allMasterIds) {
                    Toast.makeText(context, R.string.err_master_cannot_be_child, Toast.LENGTH_LONG)
                        .show()
                } else if (id in allChildIds || id in currentChildIdSet) {
                    Toast.makeText(context, R.string.err_already_merged, Toast.LENGTH_LONG).show()
                } else {
                    selectedChild = it
                    childDescription = it.jsName
                }
            }
        },
        minColumnWidth = minColumnWidth
    )
}