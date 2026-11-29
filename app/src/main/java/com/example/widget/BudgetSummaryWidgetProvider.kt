package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.SpendWiseDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.model.PeriodType
import com.example.domain.util.DateUtils
import com.example.ui.navigation.SpendWiseRoutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class BudgetSummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val widgetState = loadCurrentMonthWidgetState(appContext)
                for (widgetId in appWidgetIds) {
                    val views = buildRemoteViews(appContext, widgetState)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_ADD_TRANSACTION = 1001
        private const val REQUEST_CODE_OPEN_BUDGETS = 1002

        suspend fun loadCurrentMonthWidgetState(context: Context): BudgetWidgetState {
            val db = SpendWiseDatabase.getInstance(context)
            val appSettings = SettingsDataStore(context).getSnapshot()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val ym = YearMonth.from(today)
            val range = DateUtils.getPeriodRange(PeriodType.MONTH, ym.atDay(1), appSettings.firstDayOfWeek, zone)

            val monthBudgets = db.budgetDao().getForMonthSnapshot(ym.year, ym.monthValue)
            val monthTransactions = db.transactionDao().getInRangeSnapshot(range.startMillis, range.endExclusiveMillis)
            val categoriesById = db.categoryDao().getAllSnapshot().associateBy { it.id }

            return BudgetWidgetCalculator.compute(
                monthBudgets = monthBudgets,
                monthTransactions = monthTransactions,
                categoriesById = categoriesById,
                today = today,
                zoneId = zone,
                warningThresholdPercent = appSettings.budgetWarningPercent,
                lowBalanceThresholdPaise = if (appSettings.warnOnInsufficientBalance) appSettings.lowBalanceThresholdPaise else 0L
            )
        }

        fun buildRemoteViews(context: Context, state: BudgetWidgetState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_budget_summary)

            views.setTextViewText(R.id.widget_month_label, state.monthLabel)
            views.setTextViewText(R.id.widget_status_label, state.statusLabel)
            views.setTextViewText(R.id.widget_primary_amount, state.primaryAmountText)
            views.setTextViewText(R.id.widget_footer_summary, state.footerSummary)

            val amountColor = when (state.alertState) {
                BudgetAlertState.EXCEEDED -> Color.parseColor("#FCA5A5")
                BudgetAlertState.WARNING -> Color.parseColor("#FDE68A")
                BudgetAlertState.NORMAL -> Color.WHITE
            }
            views.setTextColor(R.id.widget_primary_amount, amountColor)

            // Low / Exceeded budget alert strip
            if (!state.lowBudgetAlertText.isNullOrBlank()) {
                views.setViewVisibility(R.id.widget_low_budget_alert, View.VISIBLE)
                views.setTextViewText(R.id.widget_low_budget_alert, state.lowBudgetAlertText)
                val alertTextColor = if (state.alertState == BudgetAlertState.EXCEEDED) {
                    Color.parseColor("#FECACA")
                } else {
                    Color.parseColor("#FEF3C7")
                }
                views.setTextColor(R.id.widget_low_budget_alert, alertTextColor)
            } else {
                views.setViewVisibility(R.id.widget_low_budget_alert, View.GONE)
            }

            // Toggle progress bar drawable by budget alert state
            if (!state.hasBudget) {
                views.setViewVisibility(R.id.widget_progress_normal, View.GONE)
                views.setViewVisibility(R.id.widget_progress_warning, View.GONE)
                views.setViewVisibility(R.id.widget_progress_exceeded, View.GONE)
            } else {
                when (state.alertState) {
                    BudgetAlertState.NORMAL -> {
                        views.setViewVisibility(R.id.widget_progress_normal, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_progress_warning, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_exceeded, View.GONE)
                        views.setProgressBar(R.id.widget_progress_normal, 100, state.progressPercent, false)
                    }
                    BudgetAlertState.WARNING -> {
                        views.setViewVisibility(R.id.widget_progress_normal, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_warning, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_progress_exceeded, View.GONE)
                        views.setProgressBar(R.id.widget_progress_warning, 100, state.progressPercent, false)
                    }
                    BudgetAlertState.EXCEEDED -> {
                        views.setViewVisibility(R.id.widget_progress_normal, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_warning, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_exceeded, View.VISIBLE)
                        views.setProgressBar(R.id.widget_progress_exceeded, 100, 100, false)
                    }
                }
            }

            // Direct shortcut button -> Add Transaction screen
            val addIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_WIDGET_ADD_TRANSACTION
                putExtra(MainActivity.EXTRA_NAV_DESTINATION, SpendWiseRoutes.ADD_TRANSACTION)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val addPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_ADD_TRANSACTION,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_add_button, addPendingIntent)

            // Tapping the widget card opens the Budgets screen
            val openBudgetsIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_WIDGET_OPEN_BUDGETS
                putExtra(MainActivity.EXTRA_NAV_DESTINATION, SpendWiseRoutes.BUDGETS)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openBudgetsPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_BUDGETS,
                openBudgetsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openBudgetsPendingIntent)

            return views
        }
    }
}

object SpendWiseWidgetUpdater {

    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, BudgetSummaryWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val state = BudgetSummaryWidgetProvider.loadCurrentMonthWidgetState(appContext)
                val views = BudgetSummaryWidgetProvider.buildRemoteViews(appContext, state)
                manager.updateAppWidget(ids, views)
            }
        }
    }

    fun requestPinWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, BudgetSummaryWidgetProvider::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }
}
