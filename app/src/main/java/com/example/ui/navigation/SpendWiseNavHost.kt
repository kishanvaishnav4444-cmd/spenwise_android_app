package com.example.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.AppSoundEffect
import com.example.audio.LocalSpendWiseSoundPlayer
import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.TransactionType
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AddEditStockEntryScreen
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BanksManagementScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.BusinessModeHomeScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CustomModeBuilderScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoanModeHomeScreen
import com.example.ui.screens.ModeSwitcherSheet
import com.example.ui.screens.MonthlyArchivesScreen
import com.example.ui.screens.PaymentMethodsScreen
import com.example.ui.screens.RentalPropertyHomeScreen
import com.example.ui.screens.SavingsGoalsHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplitBillHomeScreen
import com.example.ui.screens.StockAnalyticsScreen
import com.example.ui.screens.StockPortfolioHomeScreen
import com.example.ui.screens.StockTradesLedgerScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.TripTravelHomeScreen
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.SpendWiseViewModel
import com.example.ui.viewmodel.ToastTone
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.delay

object SpendWiseRoutes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val ANALYTICS = "analytics"
    const val BUDGETS = "budgets"
    const val SETTINGS = "settings"
    const val ADD_TRANSACTION = "add_transaction"
    const val ADD_INCOME = "add_income"
    const val EDIT_TRANSACTION = "edit_transaction/{txId}"
    const val TRANSACTION_DETAIL = "transaction_detail/{txId}"
    const val CATEGORIES = "categories"
    const val PAYMENT_METHODS = "payment_methods"
    const val BANKS = "banks"
    const val TRASH = "trash"
    const val MONTHLY_ARCHIVES = "monthly_archives"
    const val ABOUT = "about"
    const val STOCK_ADD = "stock_add"
    const val STOCK_EDIT = "stock_edit/{entryId}"
    const val CUSTOM_MODE_CREATE = "custom_mode_create"
    const val CUSTOM_MODE_EDIT = "custom_mode_edit/{modeId}"

    fun editTransaction(id: Long) = "edit_transaction/$id"
    fun transactionDetail(id: Long) = "transaction_detail/$id"
    fun editStockEntry(id: Long) = "stock_edit/$id"
    fun editCustomMode(id: Long) = "custom_mode_edit/$id"
}

private data class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private fun buildTabsForMode(mode: AppModeEntity): List<MainNavTab> {
    if (mode.isStockFocused) {
        return buildList {
            add(MainNavTab(SpendWiseRoutes.HOME, "Portfolio", Icons.Rounded.ShowChart, Icons.Outlined.ShowChart))
            add(
                MainNavTab(
                    SpendWiseRoutes.TRANSACTIONS,
                    "Trades",
                    Icons.AutoMirrored.Rounded.ReceiptLong,
                    Icons.AutoMirrored.Outlined.ReceiptLong
                )
            )
            if (mode.enableAnalytics) {
                add(MainNavTab(SpendWiseRoutes.ANALYTICS, "Graphs", Icons.Rounded.Analytics, Icons.Outlined.Analytics))
            }
            add(MainNavTab(SpendWiseRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings))
        }
    }

    if (mode.isSpecializedNonLedger) {
        return listOf(
            MainNavTab(SpendWiseRoutes.HOME, mode.specializedType.shortLabel, Icons.Rounded.Home, Icons.Outlined.Home),
            MainNavTab(SpendWiseRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    return buildList {
        add(MainNavTab(SpendWiseRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home))
        if (mode.hasLedgerFeatures) {
            add(
                MainNavTab(
                    SpendWiseRoutes.TRANSACTIONS,
                    "Transactions",
                    Icons.AutoMirrored.Rounded.ReceiptLong,
                    Icons.AutoMirrored.Outlined.ReceiptLong
                )
            )
        }
        if (mode.enableAnalytics) {
            add(MainNavTab(SpendWiseRoutes.ANALYTICS, "Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics))
        }
        if (mode.enableBudgets) {
            add(
                MainNavTab(
                    SpendWiseRoutes.BUDGETS,
                    "Budgets",
                    Icons.Rounded.AccountBalanceWallet,
                    Icons.Outlined.AccountBalanceWallet
                )
            )
        }
        add(MainNavTab(SpendWiseRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings))
    }
}

private val allPrimaryTabRoutes = setOf(
    SpendWiseRoutes.HOME,
    SpendWiseRoutes.TRANSACTIONS,
    SpendWiseRoutes.ANALYTICS,
    SpendWiseRoutes.BUDGETS,
    SpendWiseRoutes.SETTINGS
)

private data class ActiveToast(
    val id: Long,
    val message: String,
    val actionLabel: String?,
    val undoTransaction: TransactionEntity?,
    val tone: ToastTone
)

@Composable
fun SpendWiseRootApp(
    viewModel: SpendWiseViewModel,
    canUseBiometricLock: Boolean,
    pendingDestination: String? = null,
    onConsumePendingDestination: () -> Unit = {}
) {
    val navController = rememberNavController()
    var activeToast by remember { mutableStateOf<ActiveToast?>(null) }
    var showModeSwitcher by remember { mutableStateOf(false) }

    val modes by viewModel.modes.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val activeModeSettings by viewModel.activeModeSettings.collectAsStateWithLifecycle()

    val visibleTabs = remember(activeMode) { buildTabsForMode(activeMode) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isMainTab = visibleTabs.any { it.route == currentRoute }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val budgetsState by viewModel.budgetsState.collectAsStateWithLifecycle()
    val stockState by viewModel.stockState.collectAsStateWithLifecycle()
    val loanModeState by viewModel.loanModeState.collectAsStateWithLifecycle()
    val businessModeState by viewModel.businessModeState.collectAsStateWithLifecycle()
    val specializedState by viewModel.specializedState.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeReferenceDate by viewModel.activeReferenceDate.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val deletedTransactions by viewModel.deletedTransactions.collectAsStateWithLifecycle()
    val deletedTransactionCount by viewModel.deletedTransactionCount.collectAsStateWithLifecycle()
    val paymentMethods by viewModel.paymentMethods.collectAsStateWithLifecycle()
    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val enabledBanks by viewModel.enabledBanks.collectAsStateWithLifecycle()
    val monthlyArchives by viewModel.monthlyArchives.collectAsStateWithLifecycle()
    val dbStats by viewModel.dbStats.collectAsStateWithLifecycle()
    val soundPlayer = LocalSpendWiseSoundPlayer.current

    var previousRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentRoute) {
        val prev = previousRoute
        if (prev == SpendWiseRoutes.TRANSACTIONS && currentRoute in allPrimaryTabRoutes && currentRoute != SpendWiseRoutes.TRANSACTIONS) {
            viewModel.onLeaveTransactionsTab()
        }
        if (currentRoute == SpendWiseRoutes.TRANSACTIONS && prev != SpendWiseRoutes.TRANSACTIONS) {
            val returningFromDetail = prev == SpendWiseRoutes.TRANSACTION_DETAIL ||
                prev == SpendWiseRoutes.EDIT_TRANSACTION ||
                prev == SpendWiseRoutes.ADD_TRANSACTION ||
                prev == SpendWiseRoutes.ADD_INCOME ||
                prev == SpendWiseRoutes.TRASH
            if (!returningFromDetail) {
                viewModel.onEnterTransactionsTab()
            }
        }
        previousRoute = currentRoute
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    activeToast = ActiveToast(
                        id = System.nanoTime(),
                        message = event.message,
                        actionLabel = event.actionLabel,
                        undoTransaction = event.undoTransaction,
                        tone = event.tone
                    )
                }
                is UiEvent.PlaySound -> {
                    soundPlayer?.play(event.effect, viewModel.settings.value)
                }
            }
        }
    }

    LaunchedEffect(activeToast?.id) {
        val current = activeToast ?: return@LaunchedEffect
        val durationMs = if (current.undoTransaction != null) 5500L else 3000L
        delay(durationMs)
        if (activeToast?.id == current.id) {
            activeToast = null
        }
    }

    fun navigateToMainTab(route: String) {
        val target = if (visibleTabs.any { it.route == route }) route else SpendWiseRoutes.HOME
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Redirect cleanly to HOME if the user switches to a mode that disables the currently open tab
    LaunchedEffect(activeMode.id, visibleTabs, currentRoute) {
        if (currentRoute != null && currentRoute in allPrimaryTabRoutes && visibleTabs.none { it.route == currentRoute }) {
            navController.navigate(SpendWiseRoutes.HOME) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(pendingDestination, activeMode.id) {
        when (pendingDestination) {
            SpendWiseRoutes.ADD_TRANSACTION -> {
                val target = if (activeMode.isStockFocused) SpendWiseRoutes.STOCK_ADD else SpendWiseRoutes.ADD_TRANSACTION
                navController.navigate(target) { launchSingleTop = true }
                onConsumePendingDestination()
            }
            SpendWiseRoutes.BUDGETS -> {
                if (activeMode.enableBudgets && !activeMode.isStockFocused) {
                    navigateToMainTab(SpendWiseRoutes.BUDGETS)
                } else {
                    navigateToMainTab(SpendWiseRoutes.HOME)
                }
                onConsumePendingDestination()
            }
            SpendWiseRoutes.HOME -> {
                navigateToMainTab(SpendWiseRoutes.HOME)
                onConsumePendingDestination()
            }
            null -> Unit
            else -> onConsumePendingDestination()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isMainTab && !useNavigationRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToMainTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            fontSize = 11.sp,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SpendWiseThemeExtras.colors.iconAccent,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                val showGlobalFab = isMainTab &&
                    currentRoute != SpendWiseRoutes.SETTINGS &&
                    (!activeMode.isSpecializedNonLedger || activeMode.isStockFocused)
                if (showGlobalFab) {
                    val isStockFab = activeMode.isStockFocused || (!activeMode.hasLedgerFeatures && activeMode.enableInvestments)
                    FloatingActionButton(
                        onClick = {
                            if (isStockFab) {
                                navController.navigate(SpendWiseRoutes.STOCK_ADD)
                            } else {
                                navController.navigate(SpendWiseRoutes.ADD_TRANSACTION)
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .then(if (useNavigationRail) Modifier.navigationBarsPadding() else Modifier)
                            .testTag("global_add_transaction_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isStockFab) "Log stock investment" else "Add transaction"
                        )
                    }
                }
            }
        ) { innerPadding ->
            val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val tabBottomContentPadding = if (isMainTab && !useNavigationRail) {
                innerPadding.calculateBottomPadding()
            } else {
                navBarBottomPadding
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (isMainTab && useNavigationRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        visibleTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToMainTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SpendWiseThemeExtras.colors.iconAccent,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = SpendWiseRoutes.HOME,
                        enterTransition = { fadeIn(animationSpec = tween(180)) },
                        exitTransition = { fadeOut(animationSpec = tween(140)) }
                    ) {
                        composable(SpendWiseRoutes.HOME) {
                            when (activeMode.specializedType) {
                                SpecializedModeType.STOCK_MARKET -> StockPortfolioHomeScreen(
                                    state = stockState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onAddStockClick = { navController.navigate(SpendWiseRoutes.STOCK_ADD) },
                                    onEditEntryClick = { id -> navController.navigate(SpendWiseRoutes.editStockEntry(id)) },
                                    onUpdateCurrentPrice = viewModel::updateStockCurrentPrice,
                                    onSeeAllTrades = { navigateToMainTab(SpendWiseRoutes.TRANSACTIONS) },
                                    bottomContentPadding = tabBottomContentPadding
                                )
                                SpecializedModeType.LOAN_TRACKER -> LoanModeHomeScreen(
                                    state = loanModeState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onSaveLoan = viewModel::saveLoan,
                                    onDeleteLoan = viewModel::deleteLoan,
                                    onSavePayment = viewModel::saveLoanPayment,
                                    onDeletePayment = viewModel::deleteLoanPayment,
                                    bottomContentPadding = tabBottomContentPadding + 16.dp
                                )
                                SpecializedModeType.BUSINESS -> BusinessModeHomeScreen(
                                    state = businessModeState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onSaveEntry = viewModel::saveBusinessEntry,
                                    onDeleteEntry = viewModel::deleteBusinessEntry,
                                    bottomContentPadding = tabBottomContentPadding + 16.dp
                                )
                                SpecializedModeType.SAVINGS_GOALS -> SavingsGoalsHomeScreen(
                                    state = specializedState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onSaveRecord = viewModel::saveModeRecord,
                                    onDeleteRecord = viewModel::deleteModeRecord,
                                    bottomContentPadding = tabBottomContentPadding + 16.dp
                                )
                                SpecializedModeType.TRIP_TRAVEL -> TripTravelHomeScreen(
                                    state = specializedState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onSaveRecord = viewModel::saveModeRecord,
                                    onDeleteRecord = viewModel::deleteModeRecord,
                                    bottomContentPadding = tabBottomContentPadding + 16.dp
                                )
                                SpecializedModeType.SPLIT_BILL -> SplitBillHomeScreen(
                                    state = specializedState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onSaveRecord = viewModel::saveModeRecord,
                                    onDeleteRecord = viewModel::deleteModeRecord,
                                    bottomContentPadding = tabBottomContentPadding + 16.dp
                                )
                                SpecializedModeType.RENTAL_PROPERTY -> RentalPropertyHomeScreen(
                                    state = specializedState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onSaveRecord = viewModel::saveModeRecord,
                                    onDeleteRecord = viewModel::deleteModeRecord,
                                    bottomContentPadding = tabBottomContentPadding + 16.dp
                                )
                                SpecializedModeType.PERSONAL, SpecializedModeType.HYBRID -> HomeScreen(
                                    state = homeState,
                                    onOpenModeSwitcher = { showModeSwitcher = true },
                                    onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                    onAddStockClick = { navController.navigate(SpendWiseRoutes.STOCK_ADD) },
                                    onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                    onSeeAllTransactions = { navigateToMainTab(SpendWiseRoutes.TRANSACTIONS) },
                                    onTypeDrilldown = { type, start, end ->
                                        viewModel.applyTypeDrilldownFilter(type, start, end)
                                        navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                    },
                                    onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                    onCategoryDrilldown = { catId, start, end ->
                                        viewModel.applyCategoryDrilldownFilter(catId, start, end)
                                        navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                    },
                                    onReferenceDateChange = viewModel::setActiveReferenceDate,
                                    onResetReferenceDate = viewModel::resetActiveReferenceDate,
                                    onConfirmSurplusCarryover = viewModel::confirmSurplusCarryover,
                                    onConfirmDeficitCarryover = viewModel::confirmDeficitCarryover,
                                    onSkipCarryover = viewModel::skipCarryover,
                                    bottomContentPadding = tabBottomContentPadding
                                )
                            }
                        }

                        composable(SpendWiseRoutes.TRANSACTIONS) {
                            if (activeMode.isStockFocused) {
                                StockTradesLedgerScreen(
                                    state = stockState,
                                    onSearchChange = viewModel::setStockSearchQuery,
                                    onActionFilterChange = viewModel::setStockActionFilter,
                                    onAddStockClick = { navController.navigate(SpendWiseRoutes.STOCK_ADD) },
                                    onEditEntryClick = { id -> navController.navigate(SpendWiseRoutes.editStockEntry(id)) },
                                    bottomContentPadding = tabBottomContentPadding
                                )
                            } else {
                                TransactionsScreen(
                                    state = transactionsState,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterChange = viewModel::updateFilter,
                                    onSortChange = viewModel::updateSortOption,
                                    onClearAllFilters = viewModel::clearAllFilters,
                                    onSetDateScopeAllTime = viewModel::setTransactionDateScopeAllTime,
                                    onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                    onSwipeDelete = viewModel::deleteTransactionWithUndo,
                                    onOpenTrash = { navController.navigate(SpendWiseRoutes.TRASH) },
                                    onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                    onExportFilteredCsv = { viewModel.generateCsvForCurrentFiltered(includeSummaryRow = true) },
                                    onBuildFilteredPdfBill = { viewModel.buildPdfBillForCurrentFiltered() },
                                    onShowMessage = { msg -> viewModel.showMessage(msg) },
                                    bottomContentPadding = tabBottomContentPadding
                                )
                            }
                        }

                        composable(SpendWiseRoutes.ANALYTICS) {
                            if (activeMode.isStockFocused) {
                                StockAnalyticsScreen(
                                    state = stockState,
                                    onPeriodFilterChange = viewModel::setStockPeriodFilter,
                                    onAddStockClick = { navController.navigate(SpendWiseRoutes.STOCK_ADD) },
                                    onEditEntryClick = { id -> navController.navigate(SpendWiseRoutes.editStockEntry(id)) },
                                    bottomContentPadding = tabBottomContentPadding
                                )
                            } else {
                                AnalyticsScreen(
                                    state = analyticsState,
                                    onPeriodTypeChange = viewModel::setAnalyticsPeriodType,
                                    onCustomDateRangeSelected = viewModel::setAnalyticsCustomDateRange,
                                    onShiftPeriod = viewModel::shiftAnalyticsPeriod,
                                    onResetPeriod = viewModel::resetAnalyticsToToday,
                                    onPaymentMethodDrilldown = { method, start, end ->
                                        viewModel.applyPaymentMethodDrilldownFilter(method, start, end)
                                        navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                    },
                                    onCategoryDrilldown = { catId, start, end ->
                                        viewModel.applyCategoryDrilldownFilter(catId, start, end)
                                        navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                    },
                                    onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                    onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                    bottomContentPadding = tabBottomContentPadding
                                )
                            }
                        }

                        composable(SpendWiseRoutes.BUDGETS) {
                            BudgetsScreen(
                                state = budgetsState,
                                onShiftMonth = viewModel::shiftBudgetMonth,
                                onResetMonth = viewModel::resetBudgetToCurrentMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                onCopyLastMonth = viewModel::copyLastMonthBudgets,
                                onOverBudgetWarning = {
                                    soundPlayer?.play(AppSoundEffect.BUDGET_WARNING, viewModel.settings.value)
                                },
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                activeMode = activeMode,
                                activeMonth = java.time.YearMonth.from(activeReferenceDate),
                                modeSettings = activeModeSettings,
                                modesCount = modes.size,
                                canUseBiometricLock = canUseBiometricLock,
                                onOpenModeSwitcher = { showModeSwitcher = true },
                                onCreateCustomMode = { navController.navigate(SpendWiseRoutes.CUSTOM_MODE_CREATE) },
                                onEditActiveCustomMode = {
                                    if (!activeMode.isDefault) {
                                        navController.navigate(SpendWiseRoutes.editCustomMode(activeMode.id))
                                    }
                                },
                                onThemeModeChange = viewModel::setThemeMode,
                                onThemePaletteChange = viewModel::setThemePalette,
                                onTextColorThemeChange = viewModel::setTextColorTheme,
                                onIconColorThemeChange = viewModel::setIconColorTheme,
                                onFontStyleChange = viewModel::setFontStyle,
                                onFontSizeChange = viewModel::setFontSize,
                                onIconPackChange = viewModel::setIconPack,
                                onDateFormatChange = viewModel::setDateFormat,
                                onFirstDayChange = viewModel::setFirstDayOfWeek,
                                onBiometricToggle = viewModel::setBiometricLockEnabled,
                                onLowBalanceThresholdChange = viewModel::setLowBalanceThresholdPaise,
                                onBudgetWarningPercentChange = viewModel::setBudgetWarningPercent,
                                onWarnInsufficientToggle = viewModel::setWarnOnInsufficientBalance,
                                onBlockInsufficientToggle = viewModel::setBlockInsufficientBalance,
                                onDefaultPaymentMethodChange = viewModel::setDefaultPaymentMethod,
                                onDefaultTransactionTypeChange = viewModel::setDefaultTransactionType,
                                onShowDecimalsToggle = viewModel::setShowDecimals,
                                onConfirmBeforeDeleteToggle = viewModel::setConfirmBeforeDelete,
                                onStockDefaultExchangeChange = viewModel::setStockDefaultExchange,
                                onStockBrokerageChange = viewModel::setStockDefaultBrokeragePercent,
                                onStockTargetReturnChange = viewModel::setStockTargetReturnPercent,
                                onStockStopLossChange = viewModel::setStockStopLossWarningPercent,
                                onStockShowUnrealizedChange = viewModel::setStockShowUnrealizedInTotals,
                                onLoanDefaultsChange = viewModel::setLoanDefaults,
                                onBusinessSettingsChange = viewModel::setBusinessSettings,
                                onSavingsReturnChange = viewModel::setSavingsExpectedReturn,
                                onTripSettingsChange = viewModel::setTripSettings,
                                onSplitMembersChange = viewModel::setSplitDefaultMembers,
                                onRentalTargetsChange = viewModel::setRentalTargets,
                                onDailyReminderConfigChange = viewModel::setDailyReminderConfig,
                                onTransactionSoundsToggle = viewModel::setTransactionSoundsEnabled,
                                onActionSoundsToggle = viewModel::setActionSoundsEnabled,
                                onNotificationSoundToggle = viewModel::setNotificationSoundEnabled,
                                onCustomExpenseSoundChange = viewModel::setCustomExpenseSoundUri,
                                onCustomIncomeSoundChange = viewModel::setCustomIncomeSoundUri,
                                onCustomNotificationSoundChange = viewModel::setCustomNotificationSoundUri,
                                onResetSettings = viewModel::resetSettingsToDefaults,
                                onOpenCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
                                onOpenPaymentMethods = { navController.navigate(SpendWiseRoutes.PAYMENT_METHODS) },
                                onOpenBanks = { navController.navigate(SpendWiseRoutes.BANKS) },
                                onOpenTrash = { navController.navigate(SpendWiseRoutes.TRASH) },
                                onOpenMonthlyArchives = {
                                    viewModel.refreshMonthlyArchives()
                                    navController.navigate(SpendWiseRoutes.MONTHLY_ARCHIVES)
                                },
                                monthlyArchiveCount = monthlyArchives.count { it.hasArchiveFile },
                                paymentMethods = paymentMethods,
                                banks = banks,
                                deletedTransactionCount = deletedTransactionCount,
                                onOpenAbout = { navController.navigate(SpendWiseRoutes.ABOUT) },
                                onCountRangeMatches = { start, end, type ->
                                    viewModel.countTransactionsInRange(start, end, type)
                                },
                                onGenerateCsv = { start, end, type, summary ->
                                    viewModel.generateCsvForRange(start, end, type, summary)
                                },
                                onBuildPdfBill = { start, end, periodLabel, type, includeCats ->
                                    viewModel.buildPdfBillForRange(start, end, periodLabel, type, includeCats)
                                },
                                onGenerateFullBackup = { targetMonth -> viewModel.generateFullBackupJson(targetMonth) },
                                onParseBackup = viewModel::parseBackupJson,
                                onConfirmRestore = { data -> viewModel.restoreBackup(data) },
                                onDeleteAllData = { viewModel.deleteAllData() },
                                onShowMessage = { msg -> viewModel.showMessage(msg) },
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.STOCK_ADD) {
                            AddEditStockEntryScreen(
                                existingEntry = null,
                                activeModeId = activeMode.id,
                                settings = settings,
                                modeSettings = activeModeSettings,
                                onSave = { entry ->
                                    viewModel.saveStockEntry(entry) { navController.popBackStack() }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = SpendWiseRoutes.STOCK_EDIT,
                            arguments = listOf(navArgument("entryId") { type = NavType.LongType })
                        ) { entry ->
                            val entryId = entry.arguments?.getLong("entryId") ?: 0L
                            var loaded by remember(entryId) { mutableStateOf<StockEntryEntity?>(null) }
                            var isLoaded by remember(entryId) { mutableStateOf(false) }

                            LaunchedEffect(entryId) {
                                loaded = viewModel.getStockEntry(entryId)
                                isLoaded = true
                            }

                            if (isLoaded) {
                                AddEditStockEntryScreen(
                                    existingEntry = loaded,
                                    activeModeId = activeMode.id,
                                    settings = settings,
                                    modeSettings = activeModeSettings,
                                    onSave = { stock ->
                                        viewModel.saveStockEntry(stock) { navController.popBackStack() }
                                    },
                                    onDelete = { stock ->
                                        viewModel.deleteStockEntry(stock) { navController.popBackStack() }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(SpendWiseRoutes.CUSTOM_MODE_CREATE) {
                            CustomModeBuilderScreen(
                                existingMode = null,
                                onCreateMode = { name, iconKey, colorArgb, modeType, exp, inc, bdg, ana, inv, pay, nospend, alerts, initPrefs ->
                                    viewModel.createCustomMode(
                                        name = name,
                                        iconKey = iconKey,
                                        colorArgb = colorArgb,
                                        modeType = modeType,
                                        enableExpenses = exp,
                                        enableIncome = inc,
                                        enableBudgets = bdg,
                                        enableAnalytics = ana,
                                        enableInvestments = inv,
                                        enablePaymentMethods = pay,
                                        enableNoSpendPlanner = nospend,
                                        enableLowMoneyAlerts = alerts,
                                        initialSettings = initPrefs,
                                        onCreated = {
                                            navController.navigate(SpendWiseRoutes.HOME) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    inclusive = false
                                                }
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                },
                                onUpdateMode = {},
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = SpendWiseRoutes.CUSTOM_MODE_EDIT,
                            arguments = listOf(navArgument("modeId") { type = NavType.LongType })
                        ) { entry ->
                            val modeId = entry.arguments?.getLong("modeId") ?: 0L
                            val targetMode = modes.firstOrNull { it.id == modeId }
                            if (targetMode != null) {
                                CustomModeBuilderScreen(
                                    existingMode = targetMode,
                                    onCreateMode = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                                    onUpdateMode = { updated ->
                                        viewModel.updateCustomMode(updated) { navController.popBackStack() }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(SpendWiseRoutes.ADD_TRANSACTION) {
                            AddEditTransactionScreen(
                                existingTransaction = null,
                                categories = categories,
                                settings = settings,
                                budgets = budgets,
                                transactions = transactions,
                                paymentMethods = paymentMethods,
                                enabledBanks = enabledBanks,
                                onSave = { tx ->
                                    viewModel.saveTransaction(tx) { navController.popBackStack() }
                                },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                onManageCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
                                onManagePaymentMethods = { navController.navigate(SpendWiseRoutes.PAYMENT_METHODS) },
                                onManageBanks = { navController.navigate(SpendWiseRoutes.BANKS) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(SpendWiseRoutes.ADD_INCOME) {
                            AddEditTransactionScreen(
                                existingTransaction = null,
                                initialTypeOverride = TransactionType.INCOME,
                                categories = categories,
                                settings = settings,
                                budgets = budgets,
                                transactions = transactions,
                                paymentMethods = paymentMethods,
                                enabledBanks = enabledBanks,
                                onSave = { tx ->
                                    viewModel.saveTransaction(tx) { navController.popBackStack() }
                                },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                onManageCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
                                onManagePaymentMethods = { navController.navigate(SpendWiseRoutes.PAYMENT_METHODS) },
                                onManageBanks = { navController.navigate(SpendWiseRoutes.BANKS) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = SpendWiseRoutes.EDIT_TRANSACTION,
                            arguments = listOf(navArgument("txId") { type = NavType.LongType })
                        ) { entry ->
                            val txId = entry.arguments?.getLong("txId") ?: 0L
                            var loaded by remember(txId) { mutableStateOf<TransactionEntity?>(null) }
                            var isLoaded by remember(txId) { mutableStateOf(false) }

                            LaunchedEffect(txId) {
                                loaded = viewModel.getTransaction(txId)
                                isLoaded = true
                            }

                            if (isLoaded) {
                                AddEditTransactionScreen(
                                    existingTransaction = loaded,
                                    categories = categories,
                                    settings = settings,
                                    budgets = budgets,
                                    transactions = transactions,
                                    paymentMethods = paymentMethods,
                                    enabledBanks = enabledBanks,
                                    onSave = { tx ->
                                        viewModel.saveTransaction(tx) { navController.popBackStack() }
                                    },
                                    onDelete = { tx ->
                                        viewModel.deleteTransactionWithUndo(tx)
                                        navController.popBackStack(SpendWiseRoutes.TRANSACTIONS, inclusive = false)
                                    },
                                    onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                    onManageCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
                                    onManagePaymentMethods = { navController.navigate(SpendWiseRoutes.PAYMENT_METHODS) },
                                    onManageBanks = { navController.navigate(SpendWiseRoutes.BANKS) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(
                            route = SpendWiseRoutes.TRANSACTION_DETAIL,
                            arguments = listOf(navArgument("txId") { type = NavType.LongType })
                        ) { entry ->
                            val txId = entry.arguments?.getLong("txId") ?: 0L
                            val tx by remember(txId) { viewModel.observeTransaction(txId) }
                                .collectAsStateWithLifecycle(initialValue = null)
                            val cat = tx?.let { t -> categories.firstOrNull { it.id == t.categoryId } }

                            TransactionDetailScreen(
                                transaction = tx,
                                category = cat,
                                knownBanks = banks,
                                dateFormat = settings.dateFormat,
                                onEdit = { id -> navController.navigate(SpendWiseRoutes.editTransaction(id)) },
                                onDelete = { entity ->
                                    viewModel.deleteTransactionWithUndo(entity)
                                    navController.popBackStack()
                                },
                                onBuildReceiptPdf = { entity -> viewModel.buildSingleTransactionBill(entity) },
                                onShowMessage = { msg -> viewModel.showMessage(msg) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(SpendWiseRoutes.CATEGORIES) {
                            CategoriesScreen(
                                categories = categories,
                                onCountUsage = { id -> viewModel.countTransactionsUsingCategory(id) },
                                onSaveCategory = { cat -> viewModel.saveCategory(cat) },
                                onDeleteUnusedCategory = viewModel::deleteCategoryDirect,
                                onReassignAndDeleteCategory = { src, dst ->
                                    viewModel.reassignAndDeleteCategory(src, dst)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(SpendWiseRoutes.PAYMENT_METHODS) {
                            PaymentMethodsScreen(
                                paymentMethods = paymentMethods,
                                onBack = { navController.popBackStack() },
                                onAddPaymentMethod = viewModel::addPaymentMethod,
                                onUpdatePaymentMethod = viewModel::updatePaymentMethod,
                                onDeletePaymentMethod = viewModel::deleteCustomPaymentMethod,
                                onManageBanks = { navController.navigate(SpendWiseRoutes.BANKS) }
                            )
                        }

                        composable(SpendWiseRoutes.BANKS) {
                            BanksManagementScreen(
                                banks = banks,
                                onBack = { navController.popBackStack() },
                                onAddCatalogBank = viewModel::addCatalogBank,
                                onAddCustomBank = viewModel::addCustomBank,
                                onUpdateBank = viewModel::updateBank,
                                onToggleBankEnabled = viewModel::setBankEnabled,
                                onDeleteBank = viewModel::deleteBank
                            )
                        }

                        composable(SpendWiseRoutes.TRASH) {
                            TrashScreen(
                                deletedTransactions = deletedTransactions,
                                categoriesById = remember(categories) { categories.associateBy { it.id } },
                                knownBanks = banks,
                                dateFormat = settings.dateFormat,
                                onBack = { navController.popBackStack() },
                                onRestore = viewModel::restoreTransaction,
                                onDeletePermanently = { entity -> viewModel.deleteTransactionPermanently(entity) },
                                onEmptyTrash = viewModel::emptyTrash
                            )
                        }

                        composable(SpendWiseRoutes.MONTHLY_ARCHIVES) {
                            LaunchedEffect(activeMode.id) {
                                viewModel.refreshMonthlyArchives()
                            }
                            MonthlyArchivesScreen(
                                settings = settings,
                                activeModeName = activeMode.name,
                                archives = monthlyArchives,
                                onBack = { navController.popBackStack() },
                                onRetentionMonthsChange = viewModel::setDataRetentionMonths,
                                onAutoArchiveToggle = viewModel::setAutoArchiveEnabled,
                                onApplyRetentionNow = viewModel::applyDataRetentionNow,
                                onArchiveMonth = viewModel::archiveMonth,
                                onRestoreMonth = viewModel::restoreArchivedMonth,
                                onDeleteArchiveFile = viewModel::deleteArchiveFile,
                                onReadArchiveJson = viewModel::readArchiveJson,
                                onShowMessage = { msg -> viewModel.showMessage(msg) }
                            )
                        }

                        composable(SpendWiseRoutes.ABOUT) {
                            AboutScreen(
                                stats = dbStats,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }

        if (showModeSwitcher) {
            ModeSwitcherSheet(
                modes = modes,
                activeModeId = activeMode.id,
                onSelectMode = { modeId ->
                    viewModel.selectMode(modeId)
                    navController.navigate(SpendWiseRoutes.HOME) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                },
                onCreateCustomMode = { navController.navigate(SpendWiseRoutes.CUSTOM_MODE_CREATE) },
                onEditCustomMode = { modeId -> navController.navigate(SpendWiseRoutes.editCustomMode(modeId)) },
                onDeleteCustomMode = { mode -> viewModel.deleteCustomMode(mode) },
                onDismiss = { showModeSwitcher = false }
            )
        }

        // High-visibility floating Top Toast overlay — never obscured by the keyboard, FAB, or bottom bar
        SpendWiseToastOverlay(
            toast = activeToast,
            onDismiss = { activeToast = null },
            onUndo = { tx ->
                activeToast = null
                viewModel.undoDeleteTransaction(tx)
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .zIndex(10f)
        )
    }
}

@Composable
private fun SpendWiseToastOverlay(
    toast: ActiveToast?,
    onDismiss: () -> Unit,
    onUndo: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(220)) + fadeIn(tween(200)),
        exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(200)) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        toast?.let { current ->
            val icon: ImageVector
            val iconTint: Color
            val borderTint: Color
            when (current.tone) {
                ToastTone.SUCCESS -> {
                    icon = Icons.Rounded.CheckCircle
                    iconTint = Color(0xFF34D399)
                    borderTint = Color(0xFF34D399).copy(alpha = 0.45f)
                }
                ToastTone.WARNING -> {
                    icon = Icons.Rounded.WarningAmber
                    iconTint = Color(0xFFFBBF24)
                    borderTint = Color(0xFFFBBF24).copy(alpha = 0.50f)
                }
                ToastTone.ERROR -> {
                    icon = Icons.Rounded.ErrorOutline
                    iconTint = Color(0xFFF87171)
                    borderTint = Color(0xFFF87171).copy(alpha = 0.50f)
                }
                ToastTone.INFO -> {
                    icon = Icons.Rounded.Info
                    iconTint = Color(0xFF60A5FA)
                    borderTint = Color(0xFF60A5FA).copy(alpha = 0.45f)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF141C19),
                contentColor = Color.White,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, borderTint),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clickable { onDismiss() }
                    .testTag("spendwise_floating_toast")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (current.actionLabel != null && current.undoTransaction != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(
                            onClick = { onUndo(current.undoTransaction) },
                            modifier = Modifier.testTag("toast_undo_button")
                        ) {
                            Text(
                                text = current.actionLabel,
                                color = semantic.warning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
