package ms.mattschlenkrich.paycalculator.ui.employer.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.data.entity.Employers
import ms.mattschlenkrich.paycalculator.data.viewmodel.EmployerViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.ui.components.ConfirmationBottomSheet
import ms.mattschlenkrich.paycalculator.ui.components.ELEMENT_SPACING
import ms.mattschlenkrich.paycalculator.ui.components.SCREEN_PADDING_HORIZONTAL
import ms.mattschlenkrich.paycalculator.ui.main.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployerListScreen(
    employerViewModel: EmployerViewModel,
    mainViewModel: MainViewModel,
    navController: NavController,
    onEmployerClick: (Employers) -> Unit,
    onAddClick: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val df = remember { DateFunctions() }

    var showDeleted by rememberSaveable { mutableStateOf(false) }

    val nonDeletedEmployers by employerViewModel.employersAll.observeAsState(initial = emptyList())
    val allEmployers by employerViewModel.employersIncludeDeleted.observeAsState(initial = emptyList())

    val employers = if (showDeleted) allEmployers else nonDeletedEmployers

    var optionsEmployer by remember { mutableStateOf<Employers?>(null) }
    var deleteConfirmEmployer by remember { mutableStateOf<Employers?>(null) }

    if (optionsEmployer != null) {
        val emp = optionsEmployer!!
        ModalBottomSheet(
            onDismissRequest = { optionsEmployer = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
            ) {
                Text(
                    text = emp.employerName,
                    style = MaterialTheme.typography.titleLarge
                )

                Button(
                    onClick = {
                        mainViewModel.setEmployer(emp)
                        optionsEmployer = null
                        navController.navigate(Screen.PayPeriodSummary.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.pay_period_summary))
                }

                if (!emp.employerIsDeleted) {
                    Button(
                        onClick = {
                            deleteConfirmEmployer = emp
                            optionsEmployer = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.delete_employer))
                    }
                } else {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                employerViewModel.updateEmployer(
                                    emp.copy(
                                        employerIsDeleted = false,
                                        employerUpdateTime = df.getCurrentUTCTimeAsString()
                                    )
                                )
                                optionsEmployer = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(stringResource(R.string.restore_employer))
                    }
                }

                Button(
                    onClick = {
                        showDeleted = !showDeleted
                        optionsEmployer = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(
                        if (showDeleted) stringResource(R.string.hide_deleted_employers)
                        else stringResource(R.string.show_deleted_employers)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { optionsEmployer = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    ConfirmationBottomSheet(
        showDialog = deleteConfirmEmployer != null,
        onDismissRequest = { deleteConfirmEmployer = null },
        title = stringResource(R.string.title_confirm_delete),
        message = stringResource(
            R.string.confirm_delete_employer,
            deleteConfirmEmployer?.employerName ?: ""
        ),
        confirmButtonText = stringResource(R.string.delete),
        dismissButtonText = stringResource(R.string.cancel),
        isDelete = true,
        onConfirm = {
            deleteConfirmEmployer?.let { emp ->
                coroutineScope.launch {
                    employerViewModel.updateEmployer(
                        emp.copy(
                            employerIsDeleted = true,
                            employerUpdateTime = df.getCurrentUTCTimeAsString()
                        )
                    )
                    deleteConfirmEmployer = null
                }
            }
        }
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("EmployerListAddFab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_new_employer)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = SCREEN_PADDING_HORIZONTAL)
        ) {
            if (employers.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_employers_to_view),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(employers) { employer ->
                        EmployerItem(
                            employer = employer,
                            onClick = {
                                if (employer.employerIsDeleted) {
                                    optionsEmployer = employer
                                } else {
                                    onEmployerClick(employer)
                                }
                            },
                            onLongClick = { optionsEmployer = employer }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}