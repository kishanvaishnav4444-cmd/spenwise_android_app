package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.entity.TransactionEntity
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.viewmodel.SpendWiseViewModel
import com.example.ui.viewmodel.UiEvent

object SpendWiseRoutes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val ANALYTICS = "analytics"
    const val BUDGETS = "budgets"
    const val SETTINGS = "settings"
    const val ADD_TRANSACTION = "add_transaction"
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
    MainNavTab(SpendWiseRoutes.TRANSACTIONS, "Transactions", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    MainNavTab(SpendWiseRoutes.ANALYTICS, "Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    MainNavTab(SpendWiseRoutes.BUDGETS, "Budgets", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MainNavTab(SpendWiseRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun SpendWiseRootApp(
    viewModel: SpendWiseViewModel,
    canUseBiometricLock: Boolean,
    pendingDestination: String? = null,
    onConsumePendingDestination: () -> Unit = {}
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isMainTab = mainTabs.any { it.route == currentRoute }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val budgetsState by viewModel.budgetsState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val dbStats by viewModel.dbStats.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = if (event.undoTransaction != null) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoTransaction != null) {
                        viewModel.undoDeleteTransaction(event.undoTransaction)
                    }
                }
            }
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

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isMainTab && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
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
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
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
                        modifier = Modifier.testTag("global_add_transaction_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add transaction"
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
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
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = SpendWiseRoutes.HOME
                    ) {
                        composable(SpendWiseRoutes.HOME) {
                            HomeScreen(
                                state = homeState,
                                onPeriodTypeChange = viewModel::setHomePeriodType,
                                onShiftPeriod = viewModel::shiftHomePeriod,
                                onResetPeriod = viewModel::resetHomeToToday,
                                onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) },
                                onTransactionClick = { id -> navController.navigate(SpendWiseRoutes.transactionDetail(id)) },
                                onSeeAllTransactions = { navigateToMainTab(SpendWiseRoutes.TRANSACTIONS) },
                                onOpenBudgets = { navigateToMainTab(SpendWiseRoutes.BUDGETS) },
                                onCategoryDrilldown = { catId, start, end ->
                                    viewModel.applyCategoryDrilldownFilter(catId, start, end)
                                    navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                }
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
                                onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) }
                            )
                        }

                        composable(SpendWiseRoutes.ANALYTICS) {
                            AnalyticsScreen(
                                state = analyticsState,
                                onPeriodTypeChange = viewModel::setAnalyticsPeriodType,
                                onShiftPeriod = viewModel::shiftAnalyticsPeriod,
                                onResetPeriod = viewModel::resetAnalyticsToToday,
                                onCategoryDrilldown = { catId, start, end ->
                                    viewModel.applyCategoryDrilldownFilter(catId, start, end)
                                    navigateToMainTab(SpendWiseRoutes.TRANSACTIONS)
                                },
                                onAddTransactionClick = { navController.navigate(SpendWiseRoutes.ADD_TRANSACTION) }
                            )
                        }

                        composable(SpendWiseRoutes.BUDGETS) {
                            BudgetsScreen(
                                state = budgetsState,
                                onShiftMonth = viewModel::shiftBudgetMonth,
                                onResetMonth = viewModel::resetBudgetToCurrentMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                onCopyLastMonth = viewModel::copyLastMonthBudgets
                            )
                        }

                        composable(SpendWiseRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                canUseBiometricLock = canUseBiometricLock,
                                onThemeModeChange = viewModel::setThemeMode,
                                onDateFormatChange = viewModel::setDateFormat,
                                onFirstDayChange = viewModel::setFirstDayOfWeek,
                                onBiometricToggle = viewModel::setBiometricLockEnabled,
                                onOpenCategories = { navController.navigate(SpendWiseRoutes.CATEGORIES) },
                                onOpenAbout = { navController.navigate(SpendWiseRoutes.ABOUT) },
                                onGenerateCsv = { start, end -> viewModel.generateCsvForRange(start, end) },
                                onGenerateFullBackup = { viewModel.generateFullBackupJson() },
                                onParseBackup = viewModel::parseBackupJson,
                                onConfirmRestore = { data -> viewModel.restoreBackup(data) },
                                onDeleteAllData = { viewModel.deleteAllData() },
                                onShowMessage = viewModel::showMessage
                            )
                        }

                        composable(SpendWiseRoutes.ADD_TRANSACTION) {
                            AddEditTransactionScreen(
                                existingTransaction = null,
                                categories = categories,
                                dateFormat = settings.dateFormat,
                                onSave = { tx ->
                                    viewModel.saveTransaction(tx) { navController.popBackStack() }
                                },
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
                                    dateFormat = settings.dateFormat,
                                    onSave = { tx ->
                                        viewModel.saveTransaction(tx) { navController.popBackStack() }
                                    },
                                    onDelete = { tx ->
                                        viewModel.deleteTransactionPermanently(tx) {
                                            navController.popBackStack(SpendWiseRoutes.TRANSACTIONS, inclusive = false)
                                        }
                                    },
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
                                onEdit = { id -> navController.navigate(SpendWiseRoutes.editTransaction(id)) },
                                onDelete = { entity ->
                                    viewModel.deleteTransactionPermanently(entity) {
                                        navController.popBackStack()
                                    }
                                },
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
    }
}
