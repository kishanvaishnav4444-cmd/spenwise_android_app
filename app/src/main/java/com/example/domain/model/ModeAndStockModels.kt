package com.example.domain.model

enum class AppModeKind(val label: String, val subtitle: String) {
    PERSONAL("Personal", "Everyday expenses, income & monthly budgets"),
    STOCK_MARKET("Stock Market", "Investments, holdings, profit/loss & portfolio graphs"),
    CUSTOM("Custom", "Tailored workspace with your selected tools & settings")
}

enum class StockAction(val label: String, val shortLabel: String) {
    BUY("Buy / Invest", "BUY"),
    SELL("Sell / Exit", "SELL"),
    DIVIDEND("Dividend", "DIV")
}

enum class StockExchange(val label: String) {
    NSE("NSE"),
    BSE("BSE"),
    MF("Mutual Fund"),
    ETF("ETF"),
    US("US / Global"),
    OTHER("Other")
}

object StockSectors {
    val PRESETS: List<String> = listOf(
        "IT & Tech",
        "Banking & Finance",
        "Index ETF",
        "Mutual Fund",
        "Energy & Oil",
        "Auto",
        "Pharma & Health",
        "FMCG",
        "Infra & Metals",
        "Telecom",
        "Crypto / Gold",
        "Other"
    )
}

enum class CustomModeTemplate(
    val label: String,
    val description: String,
    val enableExpenses: Boolean,
    val enableIncome: Boolean,
    val enableBudgets: Boolean,
    val enableAnalytics: Boolean,
    val enableInvestments: Boolean,
    val enablePaymentMethods: Boolean,
    val enableNoSpendPlanner: Boolean,
    val enableLowMoneyAlerts: Boolean
) {
    LEDGER_BUDGET(
        label = "Expense & Budget",
        description = "Track spending, income, budgets, and charts",
        enableExpenses = true,
        enableIncome = true,
        enableBudgets = true,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = true,
        enableNoSpendPlanner = true,
        enableLowMoneyAlerts = true
    ),
    INVESTMENT_PORTFOLIO(
        label = "Investment & Assets",
        description = "Track investments by date/month, profit, loss & ROI",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = true,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    HYBRID_FINANCE(
        label = "Business / Hybrid",
        description = "Combine expenses, income, budgets, and investments",
        enableExpenses = true,
        enableIncome = true,
        enableBudgets = true,
        enableAnalytics = true,
        enableInvestments = true,
        enablePaymentMethods = true,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = true
    )
}

/**
 * Independent settings stored per workspace mode (Personal, Stock Market, or any Custom Mode).
 * Switching modes dynamically applies that mode's appearance, alerts, and domain preferences.
 */
data class ModeSpecificSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.EMERALD,
    val textColorTheme: TextColorTheme = TextColorTheme.DEFAULT,
    val iconColorTheme: IconColorTheme = IconColorTheme.THEME_MATCHED,
    val hideBalances: Boolean = false,
    val showDecimals: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    // Ledger / Personal settings
    val lowBalanceThresholdPaise: Long = AppSettings.DEFAULT_LOW_BALANCE_THRESHOLD_PAISE,
    val budgetWarningPercent: Int = AppSettings.DEFAULT_BUDGET_WARNING_PERCENT,
    val warnOnInsufficientBalance: Boolean = true,
    val blockInsufficientBalance: Boolean = false,
    val defaultPaymentMethod: PaymentMethod = PaymentMethod.UPI,
    val defaultTransactionType: TransactionType = TransactionType.EXPENSE,
    // Stock Market / Investment settings
    val defaultExchange: StockExchange = StockExchange.NSE,
    val defaultBrokeragePercent: Double = 0.05,
    val targetAnnualReturnPercent: Double = 12.0,
    val stopLossWarningPercent: Double = 10.0,
    val showUnrealizedInTotals: Boolean = true
) {
    fun toJson(): String = buildString {
        append('{')
        append("\"themeMode\":\"${themeMode.name}\",")
        append("\"themePalette\":\"${themePalette.name}\",")
        append("\"textColorTheme\":\"${textColorTheme.name}\",")
        append("\"iconColorTheme\":\"${iconColorTheme.name}\",")
        append("\"hideBalances\":$hideBalances,")
        append("\"showDecimals\":$showDecimals,")
        append("\"confirmBeforeDelete\":$confirmBeforeDelete,")
        append("\"lowBalanceThresholdPaise\":$lowBalanceThresholdPaise,")
        append("\"budgetWarningPercent\":$budgetWarningPercent,")
        append("\"warnOnInsufficientBalance\":$warnOnInsufficientBalance,")
        append("\"blockInsufficientBalance\":$blockInsufficientBalance,")
        append("\"defaultPaymentMethod\":\"${defaultPaymentMethod.name}\",")
        append("\"defaultTransactionType\":\"${defaultTransactionType.name}\",")
        append("\"defaultExchange\":\"${defaultExchange.name}\",")
        append("\"defaultBrokeragePercent\":$defaultBrokeragePercent,")
        append("\"targetAnnualReturnPercent\":$targetAnnualReturnPercent,")
        append("\"stopLossWarningPercent\":$stopLossWarningPercent,")
        append("\"showUnrealizedInTotals\":$showUnrealizedInTotals")
        append('}')
    }

    fun applyToAppSettings(base: AppSettings): AppSettings = base.copy(
        themeMode = themeMode,
        themePalette = themePalette,
        textColorTheme = textColorTheme,
        iconColorTheme = iconColorTheme,
        hideBalances = hideBalances,
        showDecimals = showDecimals,
        confirmBeforeDelete = confirmBeforeDelete,
        lowBalanceThresholdPaise = lowBalanceThresholdPaise,
        budgetWarningPercent = budgetWarningPercent,
        warnOnInsufficientBalance = warnOnInsufficientBalance,
        blockInsufficientBalance = blockInsufficientBalance,
        defaultPaymentMethod = defaultPaymentMethod,
        defaultTransactionType = defaultTransactionType
    )

    companion object {
        private val FLAT_JSON_PAIR_REGEX = Regex("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([^,}\\s]+))")

        fun fromAppSettings(settings: AppSettings): ModeSpecificSettings = ModeSpecificSettings(
            themeMode = settings.themeMode,
            themePalette = settings.themePalette,
            textColorTheme = settings.textColorTheme,
            iconColorTheme = settings.iconColorTheme,
            hideBalances = settings.hideBalances,
            showDecimals = settings.showDecimals,
            confirmBeforeDelete = settings.confirmBeforeDelete,
            lowBalanceThresholdPaise = settings.lowBalanceThresholdPaise,
            budgetWarningPercent = settings.budgetWarningPercent,
            warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
            blockInsufficientBalance = settings.blockInsufficientBalance,
            defaultPaymentMethod = settings.defaultPaymentMethod,
            defaultTransactionType = settings.defaultTransactionType
        )

        fun defaultForStockMarket(): ModeSpecificSettings = ModeSpecificSettings(
            themePalette = ThemePalette.MIDNIGHT_INDIGO,
            defaultExchange = StockExchange.NSE,
            defaultBrokeragePercent = 0.05,
            targetAnnualReturnPercent = 12.0,
            stopLossWarningPercent = 10.0,
            showUnrealizedInTotals = true
        )

        fun fromJson(raw: String?, fallback: ModeSpecificSettings = ModeSpecificSettings()): ModeSpecificSettings {
            if (raw.isNullOrBlank()) return fallback
            return runCatching {
                val map = mutableMapOf<String, String>()
                FLAT_JSON_PAIR_REGEX.findAll(raw).forEach { match ->
                    val key = match.groupValues[1]
                    val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
                    map[key] = value
                }
                if (map.isEmpty()) return fallback
                fun str(k: String, d: String) = map[k] ?: d
                fun bool(k: String, d: Boolean) = map[k]?.toBooleanStrictOrNull() ?: d
                fun lng(k: String, d: Long) = map[k]?.toLongOrNull() ?: d
                fun intVal(k: String, d: Int) = map[k]?.toIntOrNull() ?: d
                fun dbl(k: String, d: Double) = map[k]?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: d

                ModeSpecificSettings(
                    themeMode = runCatching { ThemeMode.valueOf(str("themeMode", fallback.themeMode.name)) }
                        .getOrDefault(fallback.themeMode),
                    themePalette = runCatching { ThemePalette.valueOf(str("themePalette", fallback.themePalette.name)) }
                        .getOrDefault(fallback.themePalette),
                    textColorTheme = runCatching { TextColorTheme.valueOf(str("textColorTheme", fallback.textColorTheme.name)) }
                        .getOrDefault(fallback.textColorTheme),
                    iconColorTheme = runCatching { IconColorTheme.valueOf(str("iconColorTheme", fallback.iconColorTheme.name)) }
                        .getOrDefault(fallback.iconColorTheme),
                    hideBalances = bool("hideBalances", fallback.hideBalances),
                    showDecimals = bool("showDecimals", fallback.showDecimals),
                    confirmBeforeDelete = bool("confirmBeforeDelete", fallback.confirmBeforeDelete),
                    lowBalanceThresholdPaise = lng("lowBalanceThresholdPaise", fallback.lowBalanceThresholdPaise)
                        .coerceAtLeast(0L),
                    budgetWarningPercent = intVal("budgetWarningPercent", fallback.budgetWarningPercent)
                        .coerceIn(50, 95),
                    warnOnInsufficientBalance = bool("warnOnInsufficientBalance", fallback.warnOnInsufficientBalance),
                    blockInsufficientBalance = bool("blockInsufficientBalance", fallback.blockInsufficientBalance),
                    defaultPaymentMethod = runCatching { PaymentMethod.valueOf(str("defaultPaymentMethod", fallback.defaultPaymentMethod.name)) }
                        .getOrDefault(fallback.defaultPaymentMethod),
                    defaultTransactionType = runCatching { TransactionType.valueOf(str("defaultTransactionType", fallback.defaultTransactionType.name)) }
                        .getOrDefault(fallback.defaultTransactionType),
                    defaultExchange = runCatching { StockExchange.valueOf(str("defaultExchange", fallback.defaultExchange.name)) }
                        .getOrDefault(fallback.defaultExchange),
                    defaultBrokeragePercent = dbl("defaultBrokeragePercent", fallback.defaultBrokeragePercent)
                        .coerceIn(0.0, 5.0),
                    targetAnnualReturnPercent = dbl("targetAnnualReturnPercent", fallback.targetAnnualReturnPercent)
                        .coerceIn(1.0, 200.0),
                    stopLossWarningPercent = dbl("stopLossWarningPercent", fallback.stopLossWarningPercent)
                        .coerceIn(1.0, 90.0),
                    showUnrealizedInTotals = bool("showUnrealizedInTotals", fallback.showUnrealizedInTotals)
                )
            }.getOrDefault(fallback)
        }
    }
}

object AppModeIds {
    const val PERSONAL: Long = 1L
    const val STOCK_MARKET: Long = 2L
}
