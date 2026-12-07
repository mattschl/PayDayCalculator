package ms.mattschlenkrich.paycalculator.ui.payperiod

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayCalculationsViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDayViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDetailViewModel
import ms.mattschlenkrich.paycalculator.logic.PayCalculationsAsync
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import ms.mattschlenkrich.paycalculator.ui.payperiod.composable.PayPeriodSummaryScreen
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel

@Composable
fun PayPeriodSummaryRoute(
    mainViewModel: MainViewModel,
    payDayViewModel: PayDayViewModel,
    payCalculationsViewModel: PayCalculationsViewModel,
    payDetailViewModel: PayDetailViewModel,
    settingsViewModel: SettingsViewModel = viewModel(),
    navController: NavController
) {
    val employer = mainViewModel.getEmployer() ?: run {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    val coroutineScope = rememberCoroutineScope()
    val df = remember { DateFunctions() }
    val nf = remember { NumberFunctions() }

    val settings by settingsViewModel.settings.observeAsState()
    val payPeriodsLimit = settings?.payPeriodsLimit ?: 15

    val payPeriods by payDayViewModel.getCutOffDates(employer.employerId, payPeriodsLimit)
        .observeAsState(emptyList())

    var isRecalculatingAll by remember { mutableStateOf(false) }

    PayPeriodSummaryScreen(
        employer = employer,
        payPeriods = payPeriods,
        isRecalculatingAll = isRecalculatingAll,
        onPayPeriodClick = { payPeriod ->
            mainViewModel.setEmployer(employer)
            mainViewModel.setCutOffDate(payPeriod.ppCutoffDate)
            mainViewModel.setPayPeriod(payPeriod)
            mainViewModel.setSelectedTopLevelIndex(0)
            navController.navigate(Screen.MainPager.route)
        },
        onRecalculateAllClick = {
            isRecalculatingAll = true
            coroutineScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        payPeriods.forEach { payPeriod ->
                            val payCalculations = PayCalculationsAsync(
                                payCalculationsViewModel,
                                payDetailViewModel,
                                employer,
                                payPeriod
                            )
                            payCalculations.waitForCalculations()

                            val gross = payCalculations.getPayGross()
                            val net =
                                gross - payCalculations.getDebitTotalsByPay() - payCalculations.getAllTaxDeductions()

                            payDayViewModel.updatePayPeriodTotals(
                                payPeriod.payPeriodId,
                                gross,
                                net,
                                df.getCurrentUTCTimeAsString()
                            )
                        }
                    }
                } finally {
                    isRecalculatingAll = false
                }
            }
        },
        nf = nf,
        df = df
    )
}