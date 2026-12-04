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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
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
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.TransactionsScreen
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
    const val ABOUT = "about"

    fun editTransaction(id: Long) = "edit_transaction/$id"
    fun transactionDetail(id: Long) = "transaction_detail/$id"
}

private data class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    MainNavTab(SpendWiseRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    MainNavTab(
        SpendWiseRoutes.TRANSACTIONS,
        "Transactions",
        Icons.AutoMirrored.Rounded.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    MainNavTab(SpendWiseRoutes.ANALYTICS, "Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    MainNavTab(SpendWiseRoutes.BUDGETS, "Budgets", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MainNavTab(SpendWiseRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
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

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isMainTab = mainTabs.any { it.route == currentRoute }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val budgetsState by viewModel.budgetsState.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val dbStats by viewModel.dbStats.collectAsStateWithLifecycle()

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
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingDestination) {
        when (pendingDestination) {
            SpendWiseRoutes.ADD_TRANSACTION -> {
                navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) {
                    launchSingleTop = true
                }
                onConsumePendingDestination()
            }
            SpendWiseRoutes.BUDGETS -> {
                navigateToMainTab(SpendWiseRoutes.BUDGETS)
                onConsumePendingDestination()
            }
            null -> Unit
            else -> onConsumePendingDestination()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        // Zero outer contentWindowInsets so screens draw true edge-to-edge behind transparent
        // status and navigation bars, while avoiding any keyboard blank-gap regression.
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
                            mainTabs.forEach { tab ->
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
                if (isMainTab) {
                    FloatingActionButton(
                        onClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .then(if (useNavigationRail) Modifier.navigationBarsPadding() else Modifier)
                            .testTag("global_add_transaction_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add transaction"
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
                        mainTabs.forEach { tab ->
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
                            HomeScreen(
                                state = homeState,
                                onPeriodTypeChange = viewModel::setHomePeriodType,
                                onCustomDateRangeSelected = viewModel::setHomeCustomDateRange,
                                onShiftPeriod = viewModel::shiftHomePeriod,
                                onResetPeriod = viewModel::resetHomeToToday,
                                onToggleHideBalances = viewModel::setHideBalances,
                                onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                onSeeAllTransactions = { navigateToMainTab(SpendWiseRoutes.TRANSACTIONS) },
                                onSeeRangeInTransactions = { startMillis, endExclusiveMillis ->
                                    viewModel.applyDateRangeFilter(startMillis, endExclusiveMillis)
                                    navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                onCategoryDrilldown = { catId, start, end ->
                                    viewModel.applyCategoryDrilldownFilter(catId, start, end)
                                    navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                },
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.TRANSACTIONS) {
                            TransactionsScreen(
                                state = transactionsState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onFilterChange = viewModel::updateFilter,
                                onSortChange = viewModel::updateSortOption,
                                onClearAllFilters = viewModel::clearAllFilters,
                                onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                onSwipeDelete = viewModel::deleteTransactionWithUndo,
                                onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                onExportFilteredCsv = { viewModel.generateCsvForCurrentFiltered(includeSummaryRow = true) },
                                onBuildFilteredPdfBill = { viewModel.buildPdfBillForCurrentFiltered() },
                                onShowMessage = { msg -> viewModel.showMessage(msg) },
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.ANALYTICS) {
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
                                onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                onApplyMonthlyBudget = { year, month, limitPaise ->
                                    viewModel.saveBudget(year, month, BudgetEntity.OVERALL_CATEGORY_ID, limitPaise)
                                },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.BUDGETS) {
                            BudgetsScreen(
                                state = budgetsState,
                                onShiftMonth = viewModel::shiftBudgetMonth,
                                onResetMonth = viewModel::resetBudgetToCurrentMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                onCopyLastMonth = viewModel::copyLastMonthBudgets,
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                canUseBiometricLock = canUseBiometricLock,
                                onThemeModeChange = viewModel::setThemeMode,
                                onThemePaletteChange = viewModel::setThemePalette,
                                onTextColorThemeChange = viewModel::setTextColorTheme,
                                onIconColorThemeChange = viewModel::setIconColorTheme,
                                onDateFormatChange = viewModel::setDateFormat,
                                onFirstDayChange = viewModel::setFirstDayOfWeek,
                                onBiometricToggle = viewModel::setBiometricLockEnabled,
                                onLowBalanceThresholdChange = viewModel::setLowBalanceThresholdPaise,
                                onBudgetWarningPercentChange = viewModel::setBudgetWarningPercent,
                                onWarnInsufficientToggle = viewModel::setWarnOnInsufficientBalance,
                                onBlockInsufficientToggle = viewModel::setBlockInsufficientBalance,
                                onDefaultPaymentMethodChange = viewModel::setDefaultPaymentMethod,
                                onDefaultTransactionTypeChange = viewModel::setDefaultTransactionType,
                                onHideBalancesToggle = viewModel::setHideBalances,
                                onShowDecimalsToggle = viewModel::setShowDecimals,
                                onConfirmBeforeDeleteToggle = viewModel::setConfirmBeforeDelete,
                                onDailyReminderConfigChange = viewModel::setDailyReminderConfig,
                                onResetSettings = viewModel::resetSettingsToDefaults,
                                onOpenCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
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
                                onGenerateFullBackup = { viewModel.generateFullBackupJson() },
                                onParseBackup = viewModel::parseBackupJson,
                                onConfirmRestore = { data -> viewModel.restoreBackup(data) },
                                onDeleteAllData = { viewModel.deleteAllData() },
                                onShowMessage = { msg -> viewModel.showMessage(msg) },
                                bottomContentPadding = tabBottomContentPadding
                            )
                        }

                        composable(SpendWiseRoutes.ADD_TRANSACTION) {
                            AddEditTransactionScreen(
                                existingTransaction = null,
                                categories = categories,
                                settings = settings,
                                budgets = budgets,
                                transactions = transactions,
                                onSave = { tx ->
                                    viewModel.saveTransaction(tx) { navController.popBackStack() }
                                },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                onManageCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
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
                                onSave = { tx ->
                                    viewModel.saveTransaction(tx) { navController.popBackStack() }
                                },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                onManageCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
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
                                    onSave = { tx ->
                                        viewModel.saveTransaction(tx) { navController.popBackStack() }
                                    },
                                    onDelete = { tx ->
                                        viewModel.deleteTransactionPermanently(tx) {
                                            navController.popBackStack(SpendWiseRoutes.TRANSACTIONS, inclusive = false)
                                        }
                                    },
                                    onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                    onManageCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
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
                                dateFormat = settings.dateFormat,
                                confirmBeforeDelete = settings.confirmBeforeDelete,
                                onEdit = { id -> navController.navigate(SpendWiseRoutes.editTransaction(id)) },
                                onDelete = { entity ->
                                    viewModel.deleteTransactionPermanently(entity) {
                                        navController.popBackStack()
                                    }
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
