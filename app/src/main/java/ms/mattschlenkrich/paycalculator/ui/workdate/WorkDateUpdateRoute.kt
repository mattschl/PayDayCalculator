package ms.mattschlenkrich.paycalculator.ui.workdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DEFAULT_MIN_COLUMN_WIDTH
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.WorkDateExtras
import ms.mattschlenkrich.paycalculator.data.entity.WorkDates
import ms.mattschlenkrich.paycalculator.data.model.WorkOrderHistoryWithDates
import ms.mattschlenkrich.paycalculator.data.util.HolidayPayCalculator
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDayViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkExtraViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkOrderViewModel
import ms.mattschlenkrich.paycalculator.ui.components.ConfirmationBottomSheet
import ms.mattschlenkrich.paycalculator.ui.components.ELEMENT_SPACING
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel
import ms.mattschlenkrich.paycalculator.ui.workdate.composable.WorkDateUpdateScreen
import kotlin.math.round

@Composable
fun WorkDateUpdateRoute(
    mainViewModel: MainViewModel,
    payDayViewModel: PayDayViewModel,
    workExtraViewModel: WorkExtraViewModel,
    workOrderViewModel: WorkOrderViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val initialWorkDate = mainViewModel.getWorkDateObject() ?: run {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    val usedWorkDatesList by payDayViewModel.getWorkDateList(
        initialWorkDate.wdEmployerId, initialWorkDate.wdCutoffDate
    ).observeAsState(emptyList())

    if (usedWorkDatesList.isEmpty()) {
        return
    }

    val initialIndex = remember(usedWorkDatesList) {
        val index = usedWorkDatesList.indexOfFirst { it.workDateId == initialWorkDate.workDateId }
        if (index == -1) 0 else index
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex
    ) { usedWorkDatesList.size }

    // Sync Pager settled page to ViewModel
    LaunchedEffect(pagerState, usedWorkDatesList) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (page in usedWorkDatesList.indices) {
                val settledDate = usedWorkDatesList[page]
                if (mainViewModel.getWorkDateObject()?.workDateId != settledDate.workDateId) {
                    mainViewModel.setWorkDateObject(settledDate)
                }
            }
        }
    }

    // Scroll to target work date when workDateObject in mainViewModel is updated externally
    val activeWorkDate = mainViewModel.getWorkDateObject()
    LaunchedEffect(activeWorkDate?.workDateId) {
        if (activeWorkDate != null && usedWorkDatesList.isNotEmpty() && !pagerState.isScrollInProgress) {
            val targetIndex =
                usedWorkDatesList.indexOfFirst { it.workDateId == activeWorkDate.workDateId }
            if (targetIndex != -1 && targetIndex != pagerState.settledPage && targetIndex != pagerState.currentPage) {
                pagerState.scrollToPage(targetIndex)
            }
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        key = { page -> if (page in usedWorkDatesList.indices) usedWorkDatesList[page].workDateId else page },
        beyondViewportPageCount = 1
    ) { page ->
        val workDate = usedWorkDatesList[page]
        WorkDateUpdatePageContent(
            workDate = workDate,
            mainViewModel = mainViewModel,
            payDayViewModel = payDayViewModel,
            workExtraViewModel = workExtraViewModel,
            workOrderViewModel = workOrderViewModel,
            navController = navController,
            settingsViewModel = settingsViewModel,
            usedWorkDatesList = usedWorkDatesList,
            isCurrentPage = pagerState.currentPage == page
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDateUpdatePageContent(
    workDate: WorkDates,
    mainViewModel: MainViewModel,
    payDayViewModel: PayDayViewModel,
    workExtraViewModel: WorkExtraViewModel,
    workOrderViewModel: WorkOrderViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel,
    usedWorkDatesList: List<WorkDates>,
    isCurrentPage: Boolean
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }

    val settings by settingsViewModel.settings.observeAsState()
    val minColumnWidth = settings?.minColumnWidth ?: DEFAULT_MIN_COLUMN_WIDTH
    val payPeriodsLimit = settings?.payPeriodsLimit ?: 15
    val employer = mainViewModel.getEmployer()
    val projections = remember { ms.mattschlenkrich.paycalculator.logic.PayDateProjections() }

    val cutoffPeriods by payDayViewModel.getCutOffDates(workDate.wdEmployerId, payPeriodsLimit)
        .observeAsState(emptyList())

    val cutoffDates = remember(cutoffPeriods) { cutoffPeriods.map { it.ppCutoffDate } }
    var selectedCutoffDate by remember(workDate.wdCutoffDate) { mutableStateOf(workDate.wdCutoffDate) }

    var curDateString by remember(workDate.wdDate) { mutableStateOf(workDate.wdDate) }
    var regHours by remember(
        workDate.wdRegHours,
        workDate.wdUpdateTime
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                workDate.wdRegHours
            )
        )
    }
    var otHours by remember(
        workDate.wdOtHours,
        workDate.wdUpdateTime
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                workDate.wdOtHours
            )
        )
    }
    var dblOtHours by remember(
        workDate.wdDblOtHours,
        workDate.wdUpdateTime
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                workDate.wdDblOtHours
            )
        )
    }
    var statHours by remember(
        workDate.wdStatHours,
        workDate.wdUpdateTime
    ) {
        mutableStateOf(
            nf.displayNumberFromDouble(
                workDate.wdStatHours
            )
        )
    }
    var note by remember(workDate.wdNote) { mutableStateOf(workDate.wdNote ?: "") }

    var activeHoursField by rememberSaveable { mutableStateOf<String?>(null) }

    val pendingTransfer = mainViewModel.transferNumState.value
    LaunchedEffect(pendingTransfer) {
        if (pendingTransfer != null) {
            when (activeHoursField) {
                "reg" -> regHours = nf.displayNumberFromDouble(pendingTransfer)
                "ot" -> otHours = nf.displayNumberFromDouble(pendingTransfer)
                "dbl" -> dblOtHours = nf.displayNumberFromDouble(pendingTransfer)
                "stat" -> statHours = nf.displayNumberFromDouble(pendingTransfer)
            }
            mainViewModel.clearTransferNum()
            activeHoursField = null
        }
    }

    val histories by workOrderViewModel.getWorkOrderHistoriesByDate(
        workDate.workDateId
    ).observeAsState(emptyList())

    val currentExtras by payDayViewModel.getWorkDateExtras(workDate.workDateId)
        .observeAsState(emptyList())

    val allPossibleExtras by workExtraViewModel.getExtraTypesAndDefByDaily(
        workDate.wdEmployerId, workDate.wdCutoffDate
    ).observeAsState(emptyList())

    val displayExtras = remember(currentExtras, allPossibleExtras) {
        val list = currentExtras.toMutableList()
        allPossibleExtras.forEach { typeDef ->
            if (!list.any { it.wdeName == typeDef.extraType.wetName }) {
                list.add(
                    WorkDateExtras(
                        0,
                        workDate.workDateId,
                        null,
                        typeDef.extraType.wetName,
                        typeDef.extraType.wetAppliesTo,
                        typeDef.extraType.wetAttachTo,
                        typeDef.definition.weValue,
                        typeDef.definition.weIsFixed,
                        typeDef.extraType.wetIsCredit,
                        wdeIsDeleted = true,
                        wdeUpdateTime = df.getCurrentUTCTimeAsString()
                    )
                )
            }
        }
        list.sortedBy { it.wdeName }
    }

    var historyRegHours by remember { mutableDoubleStateOf(0.0) }
    var historyOtHours by remember { mutableDoubleStateOf(0.0) }
    var historyDblOtHours by remember { mutableDoubleStateOf(0.0) }

    LaunchedEffect(histories) {
        historyRegHours = histories.sumOf { it.history.woHistoryRegHours }
        historyOtHours = histories.sumOf { it.history.woHistoryOtHours }
        historyDblOtHours = histories.sumOf { it.history.woHistoryDblOtHours }
    }

    val regLabel = stringResource(R.string.label_reg_colon)
    val otLabel = stringResource(R.string.label_ot_colon)
    val dblOtLabel = stringResource(R.string.dbl_ot_)
    val pipeLabel = stringResource(R.string.separator_pipe)

    val workOrderSummary = remember(
        historyRegHours,
        historyOtHours,
        historyDblOtHours,
        regLabel,
        otLabel,
        dblOtLabel,
        pipeLabel
    ) {
        buildString {
            if (historyRegHours != 0.0) {
                append(regLabel)
                append(nf.displayNumberFromDouble(historyRegHours))
            }
            if (historyOtHours != 0.0) {
                if (isNotEmpty()) append(pipeLabel)
                append(otLabel)
                append(nf.displayNumberFromDouble(historyOtHours))
            }
            if (historyDblOtHours != 0.0) {
                if (isNotEmpty()) append(pipeLabel)
                append(dblOtLabel)
                append(nf.displayNumberFromDouble(historyDblOtHours))
            }
        }
    }

    val onUpdateWorkDate: suspend (String) -> Unit = { fragmentToGoTo: String ->
        val targetCutoff = selectedCutoffDate.ifEmpty { workDate.wdCutoffDate }
        val targetPayPeriod = payDayViewModel.findOrCreatePayPeriod(
            targetCutoff,
            workDate.wdEmployerId,
            df.getCurrentUTCTimeAsString()
        ) { nf.generateRandomIdAsLong() }

        val updated = workDate.copy(
            wdPayPeriodId = targetPayPeriod.payPeriodId,
            wdCutoffDate = targetCutoff,
            wdDate = curDateString,
            wdRegHours = regHours.toDoubleOrNull() ?: 0.0,
            wdOtHours = otHours.toDoubleOrNull() ?: 0.0,
            wdDblOtHours = dblOtHours.toDoubleOrNull() ?: 0.0,
            wdStatHours = statHours.toDoubleOrNull() ?: 0.0,
            wdNote = note.ifBlank { null },
            wdIsDeleted = false,
            wdUpdateTime = df.getCurrentUTCTimeAsString()
        )
        payDayViewModel.updateWorkDate(updated)
        mainViewModel.setWorkDateObject(updated)
        mainViewModel.setCutOffDate(targetCutoff)
        mainViewModel.setPayPeriod(targetPayPeriod)

        when (fragmentToGoTo) {
            Screen.TimeSheet.route -> {
                mainViewModel.setSelectedTopLevelIndex(0)
                navController.popBackStack(Screen.MainPager.route, inclusive = false)
            }

            Screen.WorkDateTimes.route -> {
                navController.navigate(Screen.WorkDateTimes.route)
            }

            Screen.WorkOrderHistoryAdd.route -> {
                navController.navigate(Screen.WorkOrderHistoryAdd.route)
            }
        }
    }

    // Save changes when swiping away from this page
    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage) {
            val targetCutoff = selectedCutoffDate.ifEmpty { workDate.wdCutoffDate }
            val targetPayPeriod = payDayViewModel.findOrCreatePayPeriod(
                targetCutoff,
                workDate.wdEmployerId,
                df.getCurrentUTCTimeAsString()
            ) { nf.generateRandomIdAsLong() }

            val updated = workDate.copy(
                wdPayPeriodId = targetPayPeriod.payPeriodId,
                wdCutoffDate = targetCutoff,
                wdDate = curDateString,
                wdRegHours = regHours.toDoubleOrNull() ?: 0.0,
                wdOtHours = otHours.toDoubleOrNull() ?: 0.0,
                wdDblOtHours = dblOtHours.toDoubleOrNull() ?: 0.0,
                wdStatHours = statHours.toDoubleOrNull() ?: 0.0,
                wdNote = note.ifBlank { null },
                wdIsDeleted = false,
                wdUpdateTime = df.getCurrentUTCTimeAsString()
            )
            if (updated != workDate) {
                payDayViewModel.updateWorkDate(updated)
            }
        }
    }

    var showReplaceDateDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDateConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showHistoryOptionsDialog by rememberSaveable {
        mutableStateOf<WorkOrderHistoryWithDates?>(
            null
        )
    }
    var showDeleteHistoryConfirmDialog by rememberSaveable {
        mutableStateOf<WorkOrderHistoryWithDates?>(
            null
        )
    }
    var showExtraOptionsDialog by rememberSaveable {
        mutableStateOf<WorkDateExtras?>(
            null
        )
    }
    var showDeleteExtraConfirmDialog by rememberSaveable {
        mutableStateOf<WorkDateExtras?>(
            null
        )
    }

    ConfirmationBottomSheet(
        showDialog = showReplaceDateDialog,
        onDismissRequest = { showReplaceDateDialog = false },
        title = stringResource(R.string.this_date_is_already_used),
        message = stringResource(R.string.would_you_like_to_replace_the_old_information_for_this_work_date),
        onConfirm = {
            coroutineScope.launch {
                onUpdateWorkDate(Screen.TimeSheet.route)
            }
        }
    )

    ConfirmationBottomSheet(
        showDialog = showDeleteDateConfirmDialog,
        onDismissRequest = { showDeleteDateConfirmDialog = false },
        title = stringResource(R.string.confirm_leave),
        message = "${stringResource(R.string.are_you_sure_you_want_to_delete_)} ${
            df.getDisplayDateWithYear(
                workDate.wdDate
            )
        }?",
        confirmButtonText = stringResource(R.string.delete),
        dismissButtonText = stringResource(R.string.cancel),
        isDelete = true,
        onConfirm = {
            coroutineScope.launch {
                workOrderViewModel.deleteWorkDate(workDate.workDateId)
                navController.popBackStack()
            }
        }
    )

    if (showHistoryOptionsDialog != null) {
        val history = showHistoryOptionsDialog!!
        ModalBottomSheet(
            onDismissRequest = { showHistoryOptionsDialog = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
            ) {
                Text(
                    text = "${stringResource(R.string.choose_option_for_wo)}${history.workOrder.woNumber}${
                        stringResource(
                            R.string.fmt_on_spaces
                        )
                    }${df.getDisplayDateWithYear(history.workDate.wdDate)}",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(
                    onClick = {
                        mainViewModel.clearWorkOrderHistoryData()
                        mainViewModel.setWorkOrderHistory(history.history)
                        showHistoryOptionsDialog = null
                        navController.navigate(Screen.WorkOrderHistoryUpdate.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.open_caps))
                }
                Button(
                    onClick = {
                        showDeleteHistoryConfirmDialog = history
                        showHistoryOptionsDialog = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    ConfirmationBottomSheet(
        showDialog = showDeleteHistoryConfirmDialog != null,
        onDismissRequest = { showDeleteHistoryConfirmDialog = null },
        title = "${stringResource(R.string.are_you_sure_you_want_to_delete_wo)} ${showDeleteHistoryConfirmDialog?.workOrder?.woNumber}",
        message = stringResource(R.string.this_cannot_be_undone),
        confirmButtonText = stringResource(R.string.delete),
        dismissButtonText = stringResource(R.string.cancel),
        isDelete = true,
        onConfirm = {
            showDeleteHistoryConfirmDialog?.let { history ->
                coroutineScope.launch {
                    workOrderViewModel.deleteWorkOrderHistory(history.history.woHistoryId)
                }
            }
        }
    )

    if (showExtraOptionsDialog != null) {
        val extra = showExtraOptionsDialog!!
        ModalBottomSheet(
            onDismissRequest = { showExtraOptionsDialog = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
            ) {
                Text(
                    text = stringResource(R.string.extra_options),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(extra.wdeName)
                Button(
                    onClick = {
                        mainViewModel.setWorkDateExtra(extra)
                        mainViewModel.setWorkDateExtraList(displayExtras.toCollection(ArrayList()))
                        showExtraOptionsDialog = null
                        navController.navigate(Screen.WorkDateExtraUpdate.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.modify))
                }
                Button(
                    onClick = {
                        showDeleteExtraConfirmDialog = extra
                        showExtraOptionsDialog = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    ConfirmationBottomSheet(
        showDialog = showDeleteExtraConfirmDialog != null,
        onDismissRequest = { showDeleteExtraConfirmDialog = null },
        title = "${stringResource(R.string.are_you_sure_you_want_to_delete_)} ${showDeleteExtraConfirmDialog?.wdeName}",
        message = stringResource(R.string.this_cannot_be_undone),
        confirmButtonText = stringResource(R.string.delete),
        dismissButtonText = stringResource(R.string.cancel),
        isDelete = true,
        onConfirm = {
            showDeleteExtraConfirmDialog?.let { extra ->
                coroutineScope.launch {
                    payDayViewModel.deleteWorkDateExtra(
                        extra.wdeName,
                        extra.wdeWorkDateId,
                        df.getCurrentUTCTimeAsString()
                    )
                }
            }
        }
    )

    WorkDateUpdateScreen(
        dateText = df.getDisplayDateWithYear(curDateString),
        onDateClick = {
            df.showDatePicker(context, curDateString) { newDate ->
                curDateString = newDate
                if (employer != null) {
                    val projected = projections.getCutOffForDate(employer, newDate)
                    if (projected.isNotEmpty()) {
                        selectedCutoffDate = projected
                    }
                }
            }
        },
        regHours = regHours,
        onRegHoursChange = { regHours = it },
        otHours = otHours,
        onOtHoursChange = { otHours = it },
        dblOtHours = dblOtHours,
        onDblOtHoursChange = { dblOtHours = it },
        statHours = statHours,
        onStatHoursChange = { statHours = it },
        onStatHoursLongClick = {
            coroutineScope.launch {
                val holidayPayCalculator =
                    HolidayPayCalculator(
                        payDayViewModel, workDate.wdEmployerId, curDateString
                    )
                val stat = round(holidayPayCalculator.calculateStatHours() * 4) / 4
                statHours = nf.displayNumberFromDouble(stat)
            }
        },
        onRegCalcClick = {
            activeHoursField = "reg"
            mainViewModel.setCalculatorInput(regHours.toDoubleOrNull() ?: 0.0)
            navController.navigate(Screen.Calculator.route)
        },
        onOtCalcClick = {
            activeHoursField = "ot"
            mainViewModel.setCalculatorInput(otHours.toDoubleOrNull() ?: 0.0)
            navController.navigate(Screen.Calculator.route)
        },
        onDblOtCalcClick = {
            activeHoursField = "dbl"
            mainViewModel.setCalculatorInput(dblOtHours.toDoubleOrNull() ?: 0.0)
            navController.navigate(Screen.Calculator.route)
        },
        onStatCalcClick = {
            activeHoursField = "stat"
            mainViewModel.setCalculatorInput(statHours.toDoubleOrNull() ?: 0.0)
            navController.navigate(Screen.Calculator.route)
        },
        onRefreshHours = {
            regHours = nf.displayNumberFromDouble(historyRegHours)
            otHours = nf.displayNumberFromDouble(historyOtHours)
            dblOtHours = nf.displayNumberFromDouble(historyDblOtHours)
        },
        note = note,
        onNoteChange = { note = it },
        onUpdateTimeClick = {
            coroutineScope.launch {
                onUpdateWorkDate(Screen.WorkDateTimes.route)
            }
        },
        onAddHistoryClick = {
            coroutineScope.launch {
                mainViewModel.clearWorkOrderHistoryData()
                onUpdateWorkDate(Screen.WorkOrderHistoryAdd.route)
            }
        },
        onTransferClick = {
            regHours = nf.displayNumberFromDouble(historyRegHours)
            otHours = nf.displayNumberFromDouble(historyOtHours)
            dblOtHours = nf.displayNumberFromDouble(historyDblOtHours)
        },
        onDeleteDateClick = {
            showDeleteDateConfirmDialog = true
        },
        onDoneClick = {
            if ((curDateString != workDate.wdDate) && usedWorkDatesList.any { it.wdDate == curDateString }) {
                showReplaceDateDialog = true
            } else {
                coroutineScope.launch {
                    onUpdateWorkDate(Screen.TimeSheet.route)
                }
            }
        },
        histories = histories,
        onHistoryClick = { history ->
            mainViewModel.clearWorkOrderHistoryData()
            mainViewModel.setWorkOrderHistory(history.history)
            navController.navigate(Screen.WorkOrderHistoryUpdate.route)
        },
        onHistoryLongClick = { history ->
            showHistoryOptionsDialog = history
        },
        workOrderSummary = if ((historyRegHours > (regHours.toDoubleOrNull() ?: 0.0)) ||
            (historyOtHours > (otHours.toDoubleOrNull() ?: 0.0)) ||
            (historyDblOtHours > (dblOtHours.toDoubleOrNull() ?: 0.0))
        ) workOrderSummary else "",
        extras = displayExtras,
        onExtraClick = { extra ->
            coroutineScope.launch {
                if (!extra.wdeIsDeleted) {
                    payDayViewModel.deleteWorkDateExtra(
                        extra.wdeName, extra.wdeWorkDateId, df.getCurrentUTCTimeAsString()
                    )
                } else {
                    if (extra.workDateExtraId != 0L) {
                        payDayViewModel.updateWorkDateExtra(
                            extra.copy(
                                wdeIsDeleted = false,
                                wdeUpdateTime = df.getCurrentUTCTimeAsString()
                            )
                        )
                    } else {
                        payDayViewModel.insertWorkDateExtra(
                            extra.copy(
                                workDateExtraId = nf.generateRandomIdAsLong(),
                                wdeIsDeleted = false,
                                wdeUpdateTime = df.getCurrentUTCTimeAsString()
                            )
                        )
                    }
                }
            }
        },
        onExtraLongClick = { extra ->
            showExtraOptionsDialog = extra
        },
        onExtraEdit = { extra ->
            mainViewModel.setWorkDateExtra(extra)
            mainViewModel.setWorkDateExtraList(displayExtras.toCollection(ArrayList()))
            navController.navigate(Screen.WorkDateExtraUpdate.route)
        },
        onAddExtraClick = {
            mainViewModel.setWorkDateObject(workDate)
            navController.navigate(Screen.WorkDateExtraAdd.createRoute(true))
        },
        cutoffDates = cutoffDates,
        selectedCutoffDate = selectedCutoffDate,
        onCutoffDateSelected = { selectedCutoffDate = it },
        displayDate = { if (it.isBlank()) "" else df.getDisplayDateWithYear(it) },
        jobDescriptionCharLimit = settings?.jobDescriptionCharLimit ?: 15,
        minColumnWidth = minColumnWidth
    )
}