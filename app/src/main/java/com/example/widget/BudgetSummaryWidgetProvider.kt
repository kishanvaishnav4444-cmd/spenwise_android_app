package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.SpendWiseDatabase
import com.example.data.local.entity.AppModeEntity
import com.example.data.preferences.SettingsDataStore
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.StockPortfolioCalculator
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppSettings
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PeriodType
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.navigation.SpendWiseRoutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class ThemedWidgetRenderState(
    val budgetState: BudgetWidgetState,
    val modeName: String,
    val isStockMode: Boolean,
    val themePalette: ThemePalette,
    val themeMode: ThemeMode,
    val showProgressBar: Boolean,
    val tapDestinationRoute: String
)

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
                val renderState = loadCurrentWidgetRenderState(appContext)
                for (widgetId in appWidgetIds) {
                    val views = buildRemoteViews(appContext, renderState)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_OPEN_WIDGET_DEST = 1002

        suspend fun loadCurrentWidgetRenderState(context: Context): ThemedWidgetRenderState {
            val db = SpendWiseDatabase.getInstance(context)
            val dataStore = SettingsDataStore(context)
            val baseSettings = dataStore.getSnapshot()
            val activeModeId = dataStore.getActiveModeIdSnapshot()
            val activeMode = db.appModeDao().getById(activeModeId)
                ?: db.appModeDao().getById(AppModeIds.PERSONAL)
                ?: AppModeEntity.defaultPersonal()

            val modeFallback = if (activeMode.specializedType == SpecializedModeType.STOCK_MARKET) {
                ModeSpecificSettings.defaultForStockMarket()
            } else {
                ModeSpecificSettings.defaultForType(activeMode.specializedType).let {
                    if (activeMode.id == AppModeIds.PERSONAL) ModeSpecificSettings.fromAppSettings(baseSettings) else it
                }
            }
            val modePrefs = activeMode.parsedSettings(modeFallback)
            val effectiveSettings: AppSettings = modePrefs.applyToAppSettings(baseSettings)

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val ym = YearMonth.from(today)

            if (activeMode.isStockFocused) {
                val stockEntries = db.stockEntryDao().getForModeSnapshot(activeMode.id)
                val snapshot = StockPortfolioCalculator.compute(
                    entries = stockEntries,
                    stopLossWarningPercent = modePrefs.stopLossWarningPercent,
                    includeUnrealizedInTotals = modePrefs.showUnrealizedInTotals,
                    zoneId = zone
                )
                val monthLabel = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
                val trimDecimals = !effectiveSettings.showDecimals
                val primaryText = MoneyFormatter.formatInr(snapshot.currentPortfolioValuePaise, trimZeroPaise = trimDecimals)
                val investedText = MoneyFormatter.formatCompactInr(snapshot.totalInvestedAllTimePaise)
                val pnlSign = if (snapshot.netPnlPaise >= 0L) "+" else "-"
                val pnlText = "$pnlSign${MoneyFormatter.formatCompactInr(abs(snapshot.netPnlPaise))}"
                val roiText = String.format(Locale.ENGLISH, "%+.1f%%", snapshot.overallReturnPercent)
                val alertState = when {
                    snapshot.stopLossAlerts.isNotEmpty() -> BudgetAlertState.EXCEEDED
                    snapshot.netPnlPaise < 0L -> BudgetAlertState.WARNING
                    else -> BudgetAlertState.NORMAL
                }
                val alertBanner = when {
                    snapshot.stopLossAlerts.isNotEmpty() ->
                        "Stop-loss alert: ${snapshot.stopLossAlerts.size} stock${if (snapshot.stopLossAlerts.size == 1) "" else "s"} down"
                    snapshot.totalLossPaise > 0L && snapshot.netPnlPaise < 0L ->
                        "Loss: ${MoneyFormatter.formatCompactInr(snapshot.totalLossPaise)} · ROI $roiText"
                    else -> null
                }
                val progressPct = if (snapshot.totalInvestedAllTimePaise > 0L) {
                    val ratio = (snapshot.currentPortfolioValuePaise.toDouble() / snapshot.totalInvestedAllTimePaise.toDouble()) * 100.0
                    ratio.toInt().coerceIn(5, 100)
                } else {
                    0
                }
                val footer = if (snapshot.totalTradeCount == 0) {
                    "Tap to log your first stock investment"
                } else {
                    "Invested $investedText · P&L $pnlText ($roiText)"
                }

                val stockWidgetState = BudgetWidgetState(
                    monthLabel = monthLabel,
                    hasBudget = snapshot.totalTradeCount > 0,
                    statusLabel = "Portfolio Value",
                    primaryAmountText = primaryText,
                    footerSummary = footer,
                    progressPercent = progressPct,
                    alertState = alertState,
                    lowBudgetAlertText = alertBanner
                )

                return ThemedWidgetRenderState(
                    budgetState = stockWidgetState,
                    modeName = activeMode.name,
                    isStockMode = true,
                    themePalette = effectiveSettings.themePalette,
                    themeMode = effectiveSettings.themeMode,
                    showProgressBar = snapshot.totalTradeCount > 0,
                    tapDestinationRoute = SpendWiseRoutes.HOME
                )
            }

            // Standard Personal or Ledger Custom Mode
            val range = DateUtils.getPeriodRange(PeriodType.MONTH, ym.atDay(1), effectiveSettings.firstDayOfWeek, zone)
            val monthBudgets = db.budgetDao().getForMonthSnapshot(activeMode.id, ym.year, ym.monthValue)
            val monthTransactions = db.transactionDao().getInRangeForModeSnapshot(
                modeId = activeMode.id,
                startMillis = range.startMillis,
                endExclusiveMillis = range.endExclusiveMillis
            )
            val categoriesById = db.categoryDao().getForModeSnapshot(activeMode.id).associateBy { it.id }

            val budgetState = BudgetWidgetCalculator.compute(
                monthBudgets = monthBudgets,
                monthTransactions = monthTransactions,
                categoriesById = categoriesById,
                today = today,
                zoneId = zone,
                warningThresholdPercent = effectiveSettings.budgetWarningPercent,
                lowBalanceThresholdPaise = if (effectiveSettings.warnOnInsufficientBalance && activeMode.enableLowMoneyAlerts) {
                    effectiveSettings.lowBalanceThresholdPaise
                } else {
                    0L
                }
            )

            return ThemedWidgetRenderState(
                budgetState = budgetState,
                modeName = activeMode.name,
                isStockMode = false,
                themePalette = effectiveSettings.themePalette,
                themeMode = effectiveSettings.themeMode,
                showProgressBar = budgetState.hasBudget,
                tapDestinationRoute = if (activeMode.enableBudgets) SpendWiseRoutes.BUDGETS else SpendWiseRoutes.HOME
            )
        }

        fun buildRemoteViews(context: Context, renderState: ThemedWidgetRenderState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_budget_summary)
            val state = renderState.budgetState
            val isDark = resolveIsDark(context, renderState.themeMode)
            val colors = resolveWidgetThemeColors(renderState.themePalette, isDark)

            // Dynamic rounded gradient background matching app palette + Light/Dark theme
            val bgBitmap = renderCardBackgroundBitmap(
                startColor = colors.bgStart,
                midColor = colors.bgMid,
                endColor = colors.bgEnd,
                borderColor = colors.borderColor
            )
            views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

            views.setTextViewText(R.id.widget_brand, context.getString(R.string.app_name))
            views.setTextViewText(R.id.widget_month_label, state.monthLabel)
            views.setTextViewText(R.id.widget_mode_badge, renderState.modeName)
            views.setTextViewText(R.id.widget_status_label, state.statusLabel)
            views.setTextViewText(R.id.widget_primary_amount, state.primaryAmountText)
            views.setTextViewText(R.id.widget_footer_summary, state.footerSummary)

            views.setTextColor(R.id.widget_brand, colors.titleColor)
            views.setTextColor(R.id.widget_month_label, colors.subtitleColor)
            views.setTextColor(R.id.widget_mode_badge, colors.badgeTextColor)
            views.setInt(R.id.widget_mode_badge, "setBackgroundColor", colors.badgeBgColor)
            views.setTextColor(R.id.widget_status_label, colors.subtitleColor)
            views.setTextColor(R.id.widget_footer_summary, colors.subtitleColor)

            val amountColor = when (state.alertState) {
                BudgetAlertState.EXCEEDED -> colors.exceededTextColor
                BudgetAlertState.WARNING -> colors.warningTextColor
                BudgetAlertState.NORMAL -> colors.primaryAmountColor
            }
            views.setTextColor(R.id.widget_primary_amount, amountColor)

            if (!state.lowBudgetAlertText.isNullOrBlank()) {
                views.setViewVisibility(R.id.widget_low_budget_alert, View.VISIBLE)
                views.setTextViewText(R.id.widget_low_budget_alert, state.lowBudgetAlertText)
                val alertColor = if (state.alertState == BudgetAlertState.EXCEEDED) {
                    colors.exceededTextColor
                } else {
                    colors.warningTextColor
                }
                views.setTextColor(R.id.widget_low_budget_alert, alertColor)
            } else {
                views.setViewVisibility(R.id.widget_low_budget_alert, View.GONE)
            }

            if (renderState.showProgressBar) {
                views.setViewVisibility(R.id.widget_progress_image, View.VISIBLE)
                val fillColor = when (state.alertState) {
                    BudgetAlertState.EXCEEDED -> colors.exceededBarColor
                    BudgetAlertState.WARNING -> colors.warningBarColor
                    BudgetAlertState.NORMAL -> colors.normalBarColor
                }
                val barBitmap = renderProgressBitmap(
                    progressPercent = state.progressPercent,
                    trackColor = colors.barTrackColor,
                    fillColor = fillColor
                )
                views.setImageViewBitmap(R.id.widget_progress_image, barBitmap)
            } else {
                views.setViewVisibility(R.id.widget_progress_image, View.GONE)
            }

            // Tapping the widget card opens the relevant app screen (no + Add button)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_WIDGET_OPEN_BUDGETS
                putExtra(MainActivity.EXTRA_NAV_DESTINATION, renderState.tapDestinationRoute)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_WIDGET_DEST,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

            return views
        }

        private fun resolveIsDark(context: Context, themeMode: ThemeMode): Boolean = when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMask == Configuration.UI_MODE_NIGHT_YES
            }
        }

        private data class WidgetThemeColors(
            val bgStart: Int,
            val bgMid: Int,
            val bgEnd: Int,
            val borderColor: Int,
            val titleColor: Int,
            val subtitleColor: Int,
            val primaryAmountColor: Int,
            val badgeBgColor: Int,
            val badgeTextColor: Int,
            val barTrackColor: Int,
            val normalBarColor: Int,
            val warningBarColor: Int,
            val exceededBarColor: Int,
            val warningTextColor: Int,
            val exceededTextColor: Int
        )

        private fun paletteHeroTriplet(palette: ThemePalette): Triple<Int, Int, Int> = when (palette) {
            ThemePalette.EMERALD -> Triple(0xFF083D2F.toInt(), 0xFF0D5B45.toInt(), 0xFF157A5E.toInt())
            ThemePalette.SAPPHIRE -> Triple(0xFF0C2E5E.toInt(), 0xFF144B8F.toInt(), 0xFF1C6BB5.toInt())
            ThemePalette.TERRACOTTA -> Triple(0xFF6E2614.toInt(), 0xFF9B3B21.toInt(), 0xFFC25433.toInt())
            ThemePalette.AMETHYST -> Triple(0xFF2E1A6B.toInt(), 0xFF4B2FA6.toInt(), 0xFF6947C9.toInt())
            ThemePalette.ROSE -> Triple(0xFF6B1636.toInt(), 0xFF96254E.toInt(), 0xFFBD3968.toInt())
            ThemePalette.OBSIDIAN_GOLD -> Triple(0xFF181C1F.toInt(), 0xFF2A3136.toInt(), 0xFF5A4820.toInt())
            ThemePalette.OCEAN_TEAL -> Triple(0xFF053B40.toInt(), 0xFF0A5C63.toInt(), 0xFF148087.toInt())
            ThemePalette.MIDNIGHT_INDIGO -> Triple(0xFF172163.toInt(), 0xFF26368E.toInt(), 0xFF3B4FB8.toInt())
            ThemePalette.FOREST_SAGE -> Triple(0xFF1F3D1C.toInt(), 0xFF315C2C.toInt(), 0xFF487D42.toInt())
            ThemePalette.CRIMSON_RUBY -> Triple(0xFF5C0C1A.toInt(), 0xFF8A162B.toInt(), 0xFFB3253E.toInt())
            ThemePalette.AMBER_BRONZE -> Triple(0xFF593106.toInt(), 0xFF854B0D.toInt(), 0xFFB36818.toInt())
            ThemePalette.SLATE_GRAPHITE -> Triple(0xFF1C2733.toInt(), 0xFF2F4054.toInt(), 0xFF455D78.toInt())
            ThemePalette.TITANIUM_SILVER -> Triple(0xFF232B36.toInt(), 0xFF3D4B5E.toInt(), 0xFF60748E.toInt())
            ThemePalette.BRUSHED_COPPER -> Triple(0xFF3D1E10.toInt(), 0xFF6E351B.toInt(), 0xFF9E5129.toInt())
            ThemePalette.CHAMPAGNE_PLATINUM -> Triple(0xFF2B2823.toInt(), 0xFF4D473D.toInt(), 0xFF7D6F51.toInt())
            ThemePalette.GUNMETAL_DARK -> Triple(0xFF11191E.toInt(), 0xFF24343D.toInt(), 0xFF354F5E.toInt())
            ThemePalette.AMOLED_BLACK -> Triple(0xFF000000.toInt(), 0xFF0B1F14.toInt(), 0xFF0D3D24.toInt())
            ThemePalette.AMOLED_CYAN -> Triple(0xFF000000.toInt(), 0xFF052126.toInt(), 0xFF08424D.toInt())
            ThemePalette.AMOLED_GOLD -> Triple(0xFF000000.toInt(), 0xFF1F1807.toInt(), 0xFF3D2E08.toInt())
        }

        private fun blendColor(from: Int, to: Int, ratio: Float): Int {
            val inv = 1f - ratio
            val r = (Color.red(from) * inv + Color.red(to) * ratio).toInt().coerceIn(0, 255)
            val g = (Color.green(from) * inv + Color.green(to) * ratio).toInt().coerceIn(0, 255)
            val b = (Color.blue(from) * inv + Color.blue(to) * ratio).toInt().coerceIn(0, 255)
            return Color.rgb(r, g, b)
        }

        private fun withAlpha(color: Int, alpha: Int): Int =
            Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

        private fun resolveWidgetThemeColors(palette: ThemePalette, isDark: Boolean): WidgetThemeColors {
            val (hStart, hMid, hEnd) = paletteHeroTriplet(palette)
            val primary = palette.previewPrimaryArgb.toInt()
            val accent = palette.previewAccentArgb.toInt()

            return if (isDark) {
                // Sleek deep dark obsidian-tinted gradient matching Dark Mode + chosen palette
                val darkStart = blendColor(hStart, 0xFF0B0F13.toInt(), 0.45f)
                val darkMid = blendColor(hMid, 0xFF111820.toInt(), 0.35f)
                val darkEnd = blendColor(hEnd, 0xFF161F28.toInt(), 0.25f)
                WidgetThemeColors(
                    bgStart = darkStart,
                    bgMid = darkMid,
                    bgEnd = darkEnd,
                    borderColor = withAlpha(accent, 110),
                    titleColor = Color.WHITE,
                    subtitleColor = 0xCCFFFFFF.toInt(),
                    primaryAmountColor = Color.WHITE,
                    badgeBgColor = withAlpha(accent, 65),
                    badgeTextColor = Color.WHITE,
                    barTrackColor = 0x38FFFFFF,
                    normalBarColor = blendColor(accent, Color.WHITE, 0.25f),
                    warningBarColor = 0xFFFBBF24.toInt(),
                    exceededBarColor = 0xFFF87171.toInt(),
                    warningTextColor = 0xFFFDE68A.toInt(),
                    exceededTextColor = 0xFFFCA5A5.toInt()
                )
            } else {
                // Bright, crisp light card tinted with the chosen palette for Light Mode
                val lightStart = blendColor(Color.WHITE, primary, 0.08f)
                val lightMid = blendColor(Color.WHITE, primary, 0.14f)
                val lightEnd = blendColor(Color.WHITE, accent, 0.18f)
                val darkInk = blendColor(hStart, 0xFF101820.toInt(), 0.45f)
                val mutedInk = blendColor(darkInk, 0xFF5A6570.toInt(), 0.55f)
                WidgetThemeColors(
                    bgStart = lightStart,
                    bgMid = lightMid,
                    bgEnd = lightEnd,
                    borderColor = withAlpha(primary, 85),
                    titleColor = primary,
                    subtitleColor = mutedInk,
                    primaryAmountColor = darkInk,
                    badgeBgColor = withAlpha(primary, 32),
                    badgeTextColor = primary,
                    barTrackColor = withAlpha(primary, 38),
                    normalBarColor = primary,
                    warningBarColor = 0xFFD97706.toInt(),
                    exceededBarColor = 0xFFDC2626.toInt(),
                    warningTextColor = 0xFFB45309.toInt(),
                    exceededTextColor = 0xFFB91C1C.toInt()
                )
            }
        }

        private fun renderCardBackgroundBitmap(
            startColor: Int,
            midColor: Int,
            endColor: Int,
            borderColor: Int
        ): Bitmap {
            val width = 480
            val height = 260
            val radius = 36f
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val rect = RectF(1.5f, 1.5f, width - 1.5f, height - 1.5f)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(startColor, midColor, endColor),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = borderColor
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
            return bmp
        }

        private fun renderProgressBitmap(
            progressPercent: Int,
            trackColor: Int,
            fillColor: Int
        ): Bitmap {
            val width = 360
            val height = 16
            val radius = height / 2f
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
            canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), radius, radius, trackPaint)

            val pct = progressPercent.coerceIn(0, 100)
            if (pct > 0) {
                val fillWidth = (width * (pct / 100f)).coerceAtLeast(height.toFloat())
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
                canvas.drawRoundRect(RectF(0f, 0f, fillWidth, height.toFloat()), radius, radius, fillPaint)
            }
            return bmp
        }
    }
}

object SpendWiseWidgetUpdater {

    fun isWidgetPinned(context: Context): Boolean {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, BudgetSummaryWidgetProvider::class.java)
        return manager.getAppWidgetIds(component).isNotEmpty()
    }

    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, BudgetSummaryWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val state = BudgetSummaryWidgetProvider.loadCurrentWidgetRenderState(appContext)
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
