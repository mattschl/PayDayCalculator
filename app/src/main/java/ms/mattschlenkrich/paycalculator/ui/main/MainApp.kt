package ms.mattschlenkrich.paycalculator.ui.main

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.data.viewmodel.AreaViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.EmployerViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.JobSpecViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.MaterialViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayCalculationsViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDayViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.PayDetailViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkExtraViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkOrderViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkPerformedViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkTaxViewModel
import ms.mattschlenkrich.paycalculator.data.viewmodel.WorkTimeViewModel
import ms.mattschlenkrich.paycalculator.ui.components.StandardTopAppBar
import ms.mattschlenkrich.paycalculator.ui.settings.SettingsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainApp(
    mainViewModel: MainViewModel,
    employerViewModel: EmployerViewModel,
    workTaxViewModel: WorkTaxViewModel,
    workExtraViewModel: WorkExtraViewModel,
    payDayViewModel: PayDayViewModel,
    workOrderViewModel: WorkOrderViewModel,
    jobSpecViewModel: JobSpecViewModel,
    materialViewModel: MaterialViewModel,
    workPerformedViewModel: WorkPerformedViewModel,
    areaViewModel: AreaViewModel,
    payDetailViewModel: PayDetailViewModel,
    payCalculationsViewModel: PayCalculationsViewModel,
    workTimeViewModel: WorkTimeViewModel,
    settingsViewModel: SettingsViewModel,
    onSyncRequested: () -> Unit,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val settings by settingsViewModel.settings.observeAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        mainViewModel.checkSyncWarningStatus(
            deviceId = mainViewModel.deviceId,
            syncWarningDays = settings?.syncWarningDays ?: 3
        )
    }

    val syncWarning = mainViewModel.syncWarningDialogInfo.value
    if (syncWarning != null) {
        ms.mattschlenkrich.paycalculator.ui.sync.composable.SyncWarningModalDialog(
            warningInfo = syncWarning,
            onSyncNow = {
                mainViewModel.dismissSyncWarningModal()
                onSyncRequested()
            },
            onDismiss = {
                mainViewModel.dismissSyncWarningModal()
            }
        )
    }

    val workOrderListLabel = stringResource(R.string.view_work_order_list)
    val jobSpecListLabel = stringResource(R.string.view_job_spec_list)
    val areasListLabel = stringResource(R.string.view_areas_list)
    val workPerformedListLabel = stringResource(R.string.view_work_performed_list)
    val materialListLabel = stringResource(R.string.view_material_list)
    val pictureListLabel = stringResource(R.string.view_picture_list)

    val currentScreen = (bottomNavItems + listOf(
        Screen.MainPager,
        Screen.EmployerAdd,
        Screen.EmployerUpdate,
        Screen.TaxTypeAdd,
        Screen.TaxTypeUpdate,
        Screen.TaxRuleAdd,
        Screen.TaxRuleUpdate,
        Screen.EmployerPayRates,
        Screen.EmployerPayRateAdd,
        Screen.EmployerPayRateUpdate,
        Screen.EmployerExtraDefinitionsAdd,
        Screen.EmployerExtraDefinitionUpdate,
        Screen.WorkExtraTypeAdd,
        Screen.WorkExtraTypeUpdate,
        Screen.PayPeriodExtraAdd,
        Screen.PayPeriodExtraUpdate,
        Screen.WorkDateAdd,
        Screen.WorkDateUpdate,
        Screen.WorkDateTimes,
        Screen.WorkDateExtraAdd,
        Screen.WorkDateExtraUpdate,
        Screen.WorkOrderHistoryAdd,
        Screen.WorkOrderHistoryUpdate,
        Screen.WorkOrders,
        Screen.JobSpecs,
        Screen.Areas,
        Screen.WorkPerformed,
        Screen.Materials,
        Screen.Pictures,
        Screen.Settings,
        Screen.AreaUpdate,
        Screen.MaterialUpdate,
        Screen.MaterialMerge,
        Screen.JobSpecMerge,
        Screen.WorkPerformedUpdate,
        Screen.WorkPerformedMerge,
        Screen.WorkOrderAdd,
        Screen.WorkOrderLookup,
        Screen.WorkOrderHistoryWorkPerformedUpdate,
        Screen.WorkOrderHistoryMaterialUpdate,
        Screen.WorkOrderHistoryTimeUpdate,
        Screen.WorkOrderHistoryTime,
        Screen.WorkOrderJobSpecUpdate,
        Screen.WorkOrderHistoryExpenseAdd,
        Screen.WorkOrderHistoryExpenseUpdate,
    )).find { it.route == currentDestination?.route }

    val displayScreen = if (currentDestination?.route == Screen.MainPager.route) {
        bottomNavItems[mainViewModel.selectedTopLevelIndex.intValue]
    } else {
        currentScreen
    }

    val isImeVisible = WindowInsets.isImeVisible
    val layoutType = if (isImeVisible) {
        NavigationSuiteType.None
    } else {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(
            currentWindowAdaptiveInfo()
        )
    }

    NavigationSuiteScaffold(
        layoutType = layoutType,
        navigationSuiteItems = {
            bottomNavItems.forEachIndexed { index, screen ->
                val isPagerRoute = currentDestination?.route == Screen.MainPager.route
                val isSelected = if (isPagerRoute) {
                    mainViewModel.selectedTopLevelIndex.intValue == index
                } else {
                    currentDestination?.hierarchy?.any { it.route == screen.route } == true
                }
                item(
                    icon = {
                        Icon(
                            painterResource(id = screen.icon),
                            contentDescription = stringResource(screen.resourceId),
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = { Text(stringResource(screen.resourceId)) },
                    selected = isSelected,
                    onClick = {
                        mainViewModel.setSelectedTopLevelIndex(index)
                        if (currentDestination?.route != Screen.MainPager.route) {
                            val popped = navController.popBackStack(
                                route = Screen.MainPager.route,
                                inclusive = false,
                            )
                            if (!popped) {
                                navController.navigate(Screen.MainPager.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                )
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Scaffold(
            topBar = {
                StandardTopAppBar(
                    title = stringResource(displayScreen?.resourceId ?: R.string.app_name),
                    onBackClicked = if (navController.previousBackStackEntry != null) {
                        { navController.popBackStack() }
                    } else null,
                    onSettingsClicked = { navController.navigate(Screen.Settings.route) },
                    onMenuAction = { action ->
                        when (action) {
                            "Sync Data" -> onSyncRequested()
                            workOrderListLabel -> navController.navigate(
                                Screen.WorkOrders.route
                            )

                            jobSpecListLabel -> navController.navigate(
                                Screen.JobSpecs.route
                            )

                            areasListLabel -> navController.navigate(Screen.Areas.route)
                            workPerformedListLabel -> navController.navigate(
                                Screen.WorkPerformed.route
                            )

                            materialListLabel -> navController.navigate(
                                Screen.Materials.route
                            )

                            pictureListLabel -> navController.navigate(
                                Screen.Pictures.route
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                innerPadding = innerPadding,
                mainViewModel = mainViewModel,
                employerViewModel = employerViewModel,
                workTaxViewModel = workTaxViewModel,
                workExtraViewModel = workExtraViewModel,
                payDayViewModel = payDayViewModel,
                workOrderViewModel = workOrderViewModel,
                jobSpecViewModel = jobSpecViewModel,
                materialViewModel = materialViewModel,
                workPerformedViewModel = workPerformedViewModel,
                areaViewModel = areaViewModel,
                payDetailViewModel = payDetailViewModel,
                payCalculationsViewModel = payCalculationsViewModel,
                workTimeViewModel = workTimeViewModel,
                settingsViewModel = settingsViewModel
            )
        }
    }
}