package ms.mattschlenkrich.paycalculator.ui.timesheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.WorkDates
import ms.mattschlenkrich.paycalculator.data.viewmodel.EmployerViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayCalculationsViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDayViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDetailViewModel
import ms.mattschlenkrich.paycalculator.logic.PayDateProjections
import ms.mattschlenkrich.paycalculator.ui.components.SCREEN_PADDING_HORIZONTAL
import ms.mattschlenkrich.paycalculator.ui.components.SCREEN_PADDING_VERTICAL
import ms.mattschlenkrich.paycalculator.ui.components.SelectionCard
import ms.mattschlenkrich.paycalculator.ui.components.draggableFab
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel
import ms.mattschlenkrich.paycalculator.ui.timesheet.composable.TimeSheetPage
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSheetRoute(
    mainViewModel: MainViewModel,
    employerViewModel: EmployerViewModel,
    payDayViewModel: PayDayViewModel,
    payCalculationsViewModel: PayCalculationsViewModel,
    payDetailViewModel: PayDetailViewModel,
    settingsViewModel: SettingsViewModel = viewModel(),
    navController: NavController,
) {
    val coroutineScope = rememberCoroutineScope()
    val nf = remember { NumberFunctions() }
    val df = remember { DateFunctions() }
    val projections = remember { PayDateProjections() }

    val settings by settingsViewModel.settings.observeAsState()
    val minColumnWidth = settings?.minColumnWidth ?: 360
    val payPeriodsLimit = settings?.payPeriodsLimit ?: 15

    val hrLabel = stringResource(R.string.unit_hour)
    val otLabel = stringResource(R.string.unit_ot)
    val dblOtLabel = stringResource(R.string.dbl_ot)
    val otherHoursLabel = stringResource(R.string.other)
    val pipeLabel = stringResource(R.string.separator_pipe)
    val hrsLabel = stringResource(R.string.unit_hours)
    val otHrsLabel = stringResource(R.string.unit_ot)
    val dblOtHrsLabel = stringResource(R.string.dbl_ot)
    val otherHrsLabel = stringResource(R.string.other)

    val employers by employerViewModel.getEmployers().observeAsState(emptyList())
    val selectedEmployer = mainViewModel.selectedEmployer.value
    val rawCutOffDates by if (selectedEmployer != null) {
        payDayViewModel.getCutOffDates(selectedEmployer.employerId, payPeriodsLimit)
            .observeAsState(null)
    } else {
        remember { mutableStateOf(null) }
    }
    val selectedCutOffDate = mainViewModel.selectedCutOffDate.value

    val selectedPayPeriodState = if (selectedEmployer != null && selectedCutOffDate.isNotEmpty()) {
        payDayViewModel.getPayPeriod(selectedCutOffDate, selectedEmployer.employerId)
            .observeAsState(null)
    } else {
        remember { mutableStateOf(null) }
    }

    val cutOffDates = remember(rawCutOffDates, selectedCutOffDate, selectedPayPeriodState.value) {
        val list = rawCutOffDates?.toMutableList()
        val selectedPeriod = selectedPayPeriodState.value
        if (list != null && selectedPeriod != null && selectedCutOffDate.isNotEmpty() && !list.any { it.ppCutoffDate == selectedCutOffDate }) {
            list.add(selectedPeriod)
            list.sortByDescending { it.ppCutoffDate }
        }
        list
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
    ) { cutOffDates?.size ?: 0 }

    val initialSelectionLoaded = rememberSaveable { mutableStateOf(false) }

    // Initial selection from history
    LaunchedEffect(employers) {
        if ((selectedEmployer == null) && employers.isNotEmpty()) {
            val savedEmployer = employers.find { it.employerId == mainViewModel.selectedEmployerId }
            mainViewModel.setEmployer(savedEmployer ?: employers.first())
        }
    }

    LaunchedEffect(cutOffDates, selectedEmployer) {
        val dates = cutOffDates ?: return@LaunchedEffect
        if (selectedEmployer != null) {
            val today = LocalDate.now().toString()
            val currentLatest = dates.firstOrNull()?.ppCutoffDate ?: ""

            if (currentLatest.isEmpty()) {
                val initialCutOff = projections.getCutOffForDate(
                    selectedEmployer,
                    today
                )
                if (initialCutOff.isNotEmpty()) {
                    coroutineScope.launch {
                        payDayViewModel.findOrCreatePayPeriod(
                            initialCutOff,
                            selectedEmployer.employerId,
                            df.getCurrentUTCTimeAsString()
                        ) { nf.generateRandomIdAsLong() }
                    }
                    if (mainViewModel.selectedCutOffDate.value.isBlank()) {
                        mainViewModel.setCutOffDate(initialCutOff)
                    }
                }
            } else if (currentLatest < today) {
                coroutineScope.launch {
                    var latest = currentLatest
                    while (latest.isNotEmpty() && latest < today) {
                        val nextCutOff = projections.generateNextCutOff(
                            selectedEmployer,
                            latest
                        )
                        if (nextCutOff.isEmpty() || nextCutOff <= latest) break
                        payDayViewModel.findOrCreatePayPeriod(
                            nextCutOff,
                            selectedEmployer.employerId,
                            df.getCurrentUTCTimeAsString()
                        ) { nf.generateRandomIdAsLong() }
                        latest = nextCutOff
                    }
                    if (latest.isNotEmpty() && (mainViewModel.selectedCutOffDate.value.isBlank() ||
                                !dates.any { it.ppCutoffDate == mainViewModel.selectedCutOffDate.value })
                    ) {
                        mainViewModel.setCutOffDate(latest)
                    }
                }
            } else {
                if (mainViewModel.selectedCutOffDate.value.isBlank() ||
                    !dates.any { it.ppCutoffDate == mainViewModel.selectedCutOffDate.value }
                ) {
                    val currentCutOff =
                        dates.lastOrNull { it.ppCutoffDate >= today }?.ppCutoffDate
                            ?: dates.first().ppCutoffDate
                    mainViewModel.setCutOffDate(currentCutOff)
                }
            }
            initialSelectionLoaded.value = true
        }
    }

    // Sync ViewModel selection to Pager
    LaunchedEffect(
        selectedCutOffDate,
        cutOffDates,
        selectedEmployer,
        initialSelectionLoaded.value
    ) {
        val dates = cutOffDates ?: return@LaunchedEffect
        if (!initialSelectionLoaded.value) return@LaunchedEffect

        val index = dates.indexOfFirst { it.ppCutoffDate == selectedCutOffDate }
        if ((index != -1) && (pagerState.currentPage != index)) {
            pagerState.scrollToPage(index)
        }
        if (selectedEmployer != null && selectedCutOffDate.isNotEmpty()) {
            coroutineScope.launch {
                val period = payDayViewModel.getPayPeriodSync(
                    selectedCutOffDate,
                    selectedEmployer.employerId
                )
                if (period != null) {
                    mainViewModel.setPayPeriod(period)
                }
            }
        }
    }

    // Sync Pager selection back to ViewModel (only on user interaction)
    LaunchedEffect(pagerState, cutOffDates, selectedEmployer, initialSelectionLoaded.value) {
        if (!initialSelectionLoaded.value) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val dates = cutOffDates ?: return@collect
            if (page < dates.size) {
                val newDate = dates[page].ppCutoffDate
                if (mainViewModel.selectedCutOffDate.value != newDate) {
                    mainViewModel.setCutOffDate(newDate)
                }
                if (selectedEmployer != null) {
                    coroutineScope.launch {
                        val period = payDayViewModel.getPayPeriodSync(
                            newDate,
                            selectedEmployer.employerId
                        )
                        if (period != null) {
                            mainViewModel.setPayPeriod(period)
                        }
                    }
                }
            }
        }
    }

    var showWorkDateOptionsDialog by rememberSaveable { mutableStateOf<WorkDates?>(null) }
    var showDeleteWorkDateConfirmDialog by rememberSaveable { mutableStateOf<WorkDates?>(null) }
    var showDeletePayPeriodConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (showDeletePayPeriodConfirmDialog) {
        ModalBottomSheet(
            onDismissRequest = { showDeletePayPeriodConfirmDialog = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Delete Pay Period",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "Are you sure you want to delete the pay period ending on ${
                        df.getDisplayDateWithYear(
                            selectedCutOffDate
                        )
                    }? This will not delete the work dates themselves, but they will no longer be grouped under this cutoff."
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        showDeletePayPeriodConfirmDialog = false
                    }) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(onClick = {
                        coroutineScope.launch {
                            val payPeriod = payDayViewModel.getPayPeriodSync(
                                selectedCutOffDate,
                                selectedEmployer!!.employerId
                            )
                            if (payPeriod != null) {
                                payDayViewModel.updatePayPeriod(
                                    payPeriod.copy(
                                        ppIsDeleted = true,
                                        ppUpdateTime = df.getCurrentUTCTimeAsString()
                                    )
                                )
                                mainViewModel.setCutOffDate("")
                                mainViewModel.setPayPeriod(null)
                            }
                        }
                        showDeletePayPeriodConfirmDialog = false
                    }) {
                        Text(stringResource(R.string.delete))
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showWorkDateOptionsDialog != null) {
        val workDate = showWorkDateOptionsDialog!!
        ModalBottomSheet(
            onDismissRequest = { showWorkDateOptionsDialog = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.choose_option_for) + df.getDisplayDateWithYear(
                        workDate.wdDate
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        showDeleteWorkDateConfirmDialog = workDate
                        showWorkDateOptionsDialog = null
                    }) {
                        Text(stringResource(R.string.delete))
                    }
                    TextButton(
                        onClick = {
                            mainViewModel.setWorkDateObject(workDate)
                            showWorkDateOptionsDialog = null
                            navController.navigate(Screen.WorkDateUpdate.route)
                        }
                    ) {
                        Text(stringResource(R.string.open_caps))
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showDeleteWorkDateConfirmDialog != null) {
        val workDate = showDeleteWorkDateConfirmDialog!!
        ModalBottomSheet(
            onDismissRequest = { showDeleteWorkDateConfirmDialog = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.are_you_sure_you_want_to_delete) + df.getDisplayDateWithYear(
                        workDate.wdDate
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(stringResource(R.string.this_cannot_be_undone))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        showDeleteWorkDateConfirmDialog = null
                    }) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(onClick = {
                        coroutineScope.launch {
                            payDayViewModel.updateWorkDate(
                                workDate.copy(
                                    wdIsDeleted = true,
                                    wdUpdateTime = df.getCurrentUTCTimeAsString()
                                )
                            )
                        }
                        showDeleteWorkDateConfirmDialog = null
                    }) {
                        Text(stringResource(R.string.delete))
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = SCREEN_PADDING_VERTICAL + 4.dp)
    ) {
        SelectionCard(
            modifier = Modifier.padding(horizontal = SCREEN_PADDING_HORIZONTAL),
            employers = employers,
            selectedEmployer = selectedEmployer,
            onEmployerSelected = {
                if (selectedEmployer?.employerId != it.employerId) {
                    mainViewModel.setEmployer(it)
                    mainViewModel.setCutOffDate("")
                    mainViewModel.setPayPeriod(null)
                }
            },
            onAddNewEmployer = {
                navController.navigate(Screen.EmployerAdd.route)
            },
            cutOffDates = cutOffDates?.map { it.ppCutoffDate } ?: emptyList(),
            selectedCutOffDate = selectedCutOffDate,
            onCutOffDateSelected = { mainViewModel.setCutOffDate(it) },
            onGenerateCutoffClick = {
                if (selectedEmployer != null) {
                    coroutineScope.launch {
                        val dates = payDayViewModel.getCutOffDatesSync(
                            selectedEmployer.employerId,
                            payPeriodsLimit
                        )
                        val nextCutOff = projections.generateNextCutOff(
                            selectedEmployer,
                            dates.firstOrNull()?.ppCutoffDate ?: ""
                        )
                        if (nextCutOff.isNotEmpty()) {
                            val newPeriod = payDayViewModel.findOrCreatePayPeriod(
                                nextCutOff,
                                selectedEmployer.employerId,
                                df.getCurrentUTCTimeAsString()
                            ) { nf.generateRandomIdAsLong() }
                            mainViewModel.setCutOffDate(newPeriod.ppCutoffDate)
                        }
                    }
                }
            },
            onDeleteCutoffClick = {
                showDeletePayPeriodConfirmDialog = true
            },
            displayDate = { if (it.isBlank()) "" else df.getDisplayDateWithYear(it) }
        )

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { navController.navigate(Screen.WorkDateAdd.route) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.draggableFab()
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_a_new_work_date)
                    )
                }
            }
        ) { innerPadding ->
            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                userScrollEnabled = true
            ) { page ->
                val date = cutOffDates?.getOrNull(page)?.ppCutoffDate ?: return@VerticalPager
                val employer = selectedEmployer ?: return@VerticalPager
                TimeSheetPage(
                    employer = employer,
                    cutoffDate = date,
                    payDayViewModel = payDayViewModel,
                    payCalculationsViewModel = payCalculationsViewModel,
                    payDetailViewModel = payDetailViewModel,
                    nf = nf,
                    df = df,
                    onWorkDateClick = { workDate ->
                        mainViewModel.setWorkDateObject(workDate)
                        navController.navigate(Screen.WorkDateUpdate.route)
                    },
                    onWorkDateLongClick = { workDate ->
                        showWorkDateOptionsDialog = workDate
                    },
                    onViewPayDetailsClick = {
                        mainViewModel.setSelectedTopLevelIndex(1)
                    },
                    hrLabel = hrLabel,
                    otLabel = otLabel,
                    dblOtLabel = dblOtLabel,
                    otherHoursLabel = otherHoursLabel,
                    pipeLabel = pipeLabel,
                    hrsLabel = hrsLabel,
                    otHrsLabel = otHrsLabel,
                    dblOtHrsLabel = dblOtHrsLabel,
                    otherHrsLabel = otherHrsLabel,
                    minColumnWidth = minColumnWidth
                )
            }
        }
    }
}