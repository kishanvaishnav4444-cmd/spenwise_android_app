package com.example.domain.model

enum class AppModeKind(val label: String, val subtitle: String) {
    PERSONAL("Personal", "Everyday expenses, income & monthly budgets"),
    STOCK_MARKET("Stock Market", "Investments, holdings, profit/loss & portfolio graphs"),
    CUSTOM("Custom", "Tailored workspace with your selected tools & settings")
}

enum class SpecializedModeType(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val defaultIconKey: String,
    val defaultPalette: ThemePalette
) {
    PERSONAL(
        label = "Personal",
        shortLabel = "Personal",
        subtitle = "Everyday expenses, income & monthly budgets",
        defaultIconKey = "account_balance_wallet",
        defaultPalette = ThemePalette.EMERALD
    ),
    LOAN_TRACKER(
        label = "Loan & EMI",
        shortLabel = "Loans",
        subtitle = "Loans, EMI schedule, interest vs principal & prepayments",
        defaultIconKey = "account_balance",
        defaultPalette = ThemePalette.AMETHYST
    ),
    BUSINESS(
        label = "Business & GST",
        shortLabel = "Business",
        subtitle = "Revenue, COGS, GST (CGST/SGST/IGST), invoices & profit",
        defaultIconKey = "work",
        defaultPalette = ThemePalette.SAPPHIRE
    ),
    STOCK_MARKET(
        label = "Stock Market",
        shortLabel = "Stocks",
        subtitle = "Investments, holdings, profit/loss, sector & ROI graphs",
        defaultIconKey = "trending_up",
        defaultPalette = ThemePalette.MIDNIGHT_INDIGO
    ),
    SAVINGS_GOALS(
        label = "Savings Goals",
        shortLabel = "Goals",
        subtitle = "Targets, required monthly SIP, compounding & progress",
        defaultIconKey = "savings",
        defaultPalette = ThemePalette.OCEAN_TEAL
    ),
    TRIP_TRAVEL(
        label = "Trip & Travel",
        shortLabel = "Travel",
        subtitle = "Trip budget, FX rate converter, daily burn & category split",
        defaultIconKey = "flight",
        defaultPalette = ThemePalette.TERRACOTTA
    ),
    SPLIT_BILL(
        label = "Split Bill",
        shortLabel = "Split",
        subtitle = "Group expenses, custom splits & simplified settlements",
        defaultIconKey = "groups",
        defaultPalette = ThemePalette.AMBER_BRONZE
    ),
    RENTAL_PROPERTY(
        label = "Rental Property",
        shortLabel = "Rentals",
        subtitle = "Rent income, expenses, NOI, Cap Rate & Cash-on-Cash ROI",
        defaultIconKey = "home",
        defaultPalette = ThemePalette.FOREST_SAGE
    ),
    HYBRID(
        label = "Hybrid Finance",
        shortLabel = "Hybrid",
        subtitle = "Combine expenses, income, budgets & investments together",
        defaultIconKey = "stars",
        defaultPalette = ThemePalette.ROSE
    )
}

enum class LoanDirection(val label: String, val shortLabel: String) {
    TAKEN("Loan Taken (Debt)", "Borrowed"),
    GIVEN("Loan Given (Lending)", "Lent")
}

enum class LoanCategory(val label: String) {
    HOME("Home Loan"),
    CAR("Auto / Car Loan"),
    PERSONAL("Personal Loan"),
    EDUCATION("Education Loan"),
    BUSINESS("Business Loan"),
    GOLD("Gold Loan"),
    FRIENDS_FAMILY("Friends / Family"),
    OTHER("Other")
}

enum class BusinessEntryKind(val label: String, val shortLabel: String) {
    SALE("Sales / Invoice", "Sale"),
    COGS("Cost of Goods (COGS)", "COGS"),
    EXPENSE("Operating Expense", "Expense")
}

enum class BusinessPaymentStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending"),
    PARTIAL("Partial")
}

enum class SplitType(val label: String) {
    EQUAL("Equal"),
    EXACT("Exact ₹"),
    PERCENT("Percent %")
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

object GstSlabs {
    val PRESETS: List<Double> = listOf(0.0, 5.0, 12.0, 18.0, 28.0)
}

object TravelCategories {
    val PRESETS: List<String> = listOf(
        "Flights",
        "Lodging",
        "Food & Dining",
        "Transport",
        "Activities",
        "Shopping",
        "Visa / Insurance",
        "Other"
    )
}

enum class CustomModeTemplate(
    val label: String,
    val description: String,
    val modeType: SpecializedModeType,
    val defaultNameSuggestion: String,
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
        description = "Track spending, income, budgets, and charts (e.g. Family, Side Hustle)",
        modeType = SpecializedModeType.PERSONAL,
        defaultNameSuggestion = "Family Budget",
        enableExpenses = true,
        enableIncome = true,
        enableBudgets = true,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = true,
        enableNoSpendPlanner = true,
        enableLowMoneyAlerts = true
    ),
    LOAN_TRACKER(
        label = "Loan & EMI",
        description = "Track loans taken/given, EMI, amortization schedule, interest vs principal, prepayments & payoff dates",
        modeType = SpecializedModeType.LOAN_TRACKER,
        defaultNameSuggestion = "Loans & EMIs",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    BUSINESS(
        label = "Business & GST",
        description = "Track sales, COGS, operating expenses, GST (CGST/SGST/IGST), invoices, receivables & P&L margin",
        modeType = SpecializedModeType.BUSINESS,
        defaultNameSuggestion = "My Business",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = true,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    INVESTMENT_PORTFOLIO(
        label = "Stock Market",
        description = "Track investments by date/month, holdings, profit, loss, dividends, sector donut & ROI graphs",
        modeType = SpecializedModeType.STOCK_MARKET,
        defaultNameSuggestion = "Stock Market",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = true,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    SAVINGS_GOALS(
        label = "Savings Goals",
        description = "Set financial targets, deadlines, expected return %, required monthly SIP & estimated completion date",
        modeType = SpecializedModeType.SAVINGS_GOALS,
        defaultNameSuggestion = "Savings Goals",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    TRIP_TRAVEL(
        label = "Trip & Travel",
        description = "Track trip budget, foreign currency FX rate converter, daily burn rate & remaining daily allowance",
        modeType = SpecializedModeType.TRIP_TRAVEL,
        defaultNameSuggestion = "Trip Planner",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = true,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    SPLIT_BILL(
        label = "Split Bill",
        description = "Split group expenses equally, by exact amount or %, with automatic minimum settlement transfers",
        modeType = SpecializedModeType.SPLIT_BILL,
        defaultNameSuggestion = "Group Splits",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    RENTAL_PROPERTY(
        label = "Rental Property",
        description = "Track properties, monthly rent, expenses, mortgage, NOI, Cash Flow, Cap Rate & Cash-on-Cash ROI",
        modeType = SpecializedModeType.RENTAL_PROPERTY,
        defaultNameSuggestion = "Rental Assets",
        enableExpenses = false,
        enableIncome = false,
        enableBudgets = false,
        enableAnalytics = true,
        enableInvestments = false,
        enablePaymentMethods = false,
        enableNoSpendPlanner = false,
        enableLowMoneyAlerts = false
    ),
    HYBRID_FINANCE(
        label = "Hybrid Finance",
        description = "Combine expenses, income, budgets, and stock/asset investments in one workspace",
        modeType = SpecializedModeType.HYBRID,
        defaultNameSuggestion = "Hybrid Wealth",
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
 * Independent settings stored per workspace mode.
 * Pure Kotlin flat JSON serialization keeps JVM unit tests independent of Android org.json stubs.
 */
data class ModeSpecificSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.EMERALD,
    val textColorTheme: TextColorTheme = TextColorTheme.DEFAULT,
    val iconColorTheme: IconColorTheme = IconColorTheme.THEME_MATCHED,
    val fontStyle: FontStyleOption = FontStyleOption.DEFAULT,
    val fontSize: FontSizeOption = FontSizeOption.NORMAL,
    val iconPack: IconPackOption = IconPackOption.ROUNDED,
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
    val showUnrealizedInTotals: Boolean = true,
    // Loan & EMI settings
    val defaultInterestRatePercent: Double = 9.5,
    val defaultLoanTenureMonths: Int = 60,
    // Business & GST settings
    val businessName: String = "",
    val gstEnabled: Boolean = true,
    val gstInterState: Boolean = false,
    val defaultGstRatePercent: Double = 18.0,
    // Savings Goals settings
    val defaultExpectedReturnPercent: Double = 8.0,
    // Trip & Travel settings
    val tripCurrencyCode: String = "INR",
    val tripExchangeRate: Double = 1.0,
    val tripBudgetPaise: Long = 5_000_000L, // ₹50,000 default
    // Split Bill settings
    val splitDefaultMembers: String = "You,Friend 1,Friend 2",
    // Rental Property settings
    val targetCapRatePercent: Double = 6.0,
    val targetCashOnCashPercent: Double = 8.0
) {
    private fun sanitize(input: String): String =
        input.replace("\\", "").replace("\"", "'").replace("\n", " ").replace("\r", " ")

    fun toJson(): String = buildString {
        append('{')
        append("\"themeMode\":\"${themeMode.name}\",")
        append("\"themePalette\":\"${themePalette.name}\",")
        append("\"textColorTheme\":\"${textColorTheme.name}\",")
        append("\"iconColorTheme\":\"${iconColorTheme.name}\",")
        append("\"fontStyle\":\"${fontStyle.name}\",")
        append("\"fontSize\":\"${fontSize.name}\",")
        append("\"iconPack\":\"${iconPack.name}\",")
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
        append("\"showUnrealizedInTotals\":$showUnrealizedInTotals,")
        append("\"defaultInterestRatePercent\":$defaultInterestRatePercent,")
        append("\"defaultLoanTenureMonths\":$defaultLoanTenureMonths,")
        append("\"businessName\":\"${sanitize(businessName)}\",")
        append("\"gstEnabled\":$gstEnabled,")
        append("\"gstInterState\":$gstInterState,")
        append("\"defaultGstRatePercent\":$defaultGstRatePercent,")
        append("\"defaultExpectedReturnPercent\":$defaultExpectedReturnPercent,")
        append("\"tripCurrencyCode\":\"${sanitize(tripCurrencyCode)}\",")
        append("\"tripExchangeRate\":$tripExchangeRate,")
        append("\"tripBudgetPaise\":$tripBudgetPaise,")
        append("\"splitDefaultMembers\":\"${sanitize(splitDefaultMembers)}\",")
        append("\"targetCapRatePercent\":$targetCapRatePercent,")
        append("\"targetCashOnCashPercent\":$targetCashOnCashPercent")
        append('}')
    }

    fun applyToAppSettings(base: AppSettings): AppSettings = base.copy(
        themeMode = themeMode,
        themePalette = themePalette,
        textColorTheme = textColorTheme,
        iconColorTheme = iconColorTheme,
        fontStyle = fontStyle,
        fontSize = fontSize,
        iconPack = iconPack,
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
            fontStyle = settings.fontStyle,
            fontSize = settings.fontSize,
            iconPack = settings.iconPack,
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

        fun defaultForType(type: SpecializedModeType): ModeSpecificSettings = when (type) {
            SpecializedModeType.STOCK_MARKET -> defaultForStockMarket()
            SpecializedModeType.LOAN_TRACKER -> ModeSpecificSettings(
                themePalette = type.defaultPalette,
                defaultInterestRatePercent = 9.5,
                defaultLoanTenureMonths = 60
            )
            SpecializedModeType.BUSINESS -> ModeSpecificSettings(
                themePalette = type.defaultPalette,
                gstEnabled = true,
                gstInterState = false,
                defaultGstRatePercent = 18.0
            )
            SpecializedModeType.SAVINGS_GOALS -> ModeSpecificSettings(
                themePalette = type.defaultPalette,
                defaultExpectedReturnPercent = 8.0
            )
            SpecializedModeType.TRIP_TRAVEL -> ModeSpecificSettings(
                themePalette = type.defaultPalette,
                tripCurrencyCode = "INR",
                tripExchangeRate = 1.0,
                tripBudgetPaise = 5_000_000L
            )
            SpecializedModeType.SPLIT_BILL -> ModeSpecificSettings(
                themePalette = type.defaultPalette,
                splitDefaultMembers = "You,Friend 1,Friend 2"
            )
            SpecializedModeType.RENTAL_PROPERTY -> ModeSpecificSettings(
                themePalette = type.defaultPalette,
                targetCapRatePercent = 6.0,
                targetCashOnCashPercent = 8.0
            )
            else -> ModeSpecificSettings(themePalette = type.defaultPalette)
        }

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
                    fontStyle = runCatching { FontStyleOption.valueOf(str("fontStyle", fallback.fontStyle.name)) }
                        .getOrDefault(fallback.fontStyle),
                    fontSize = runCatching { FontSizeOption.valueOf(str("fontSize", fallback.fontSize.name)) }
                        .getOrDefault(fallback.fontSize),
                    iconPack = runCatching { IconPackOption.valueOf(str("iconPack", fallback.iconPack.name)) }
                        .getOrDefault(fallback.iconPack),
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
                    showUnrealizedInTotals = bool("showUnrealizedInTotals", fallback.showUnrealizedInTotals),
                    defaultInterestRatePercent = dbl("defaultInterestRatePercent", fallback.defaultInterestRatePercent)
                        .coerceIn(0.0, 60.0),
                    defaultLoanTenureMonths = intVal("defaultLoanTenureMonths", fallback.defaultLoanTenureMonths)
                        .coerceIn(1, 600),
                    businessName = str("businessName", fallback.businessName),
                    gstEnabled = bool("gstEnabled", fallback.gstEnabled),
                    gstInterState = bool("gstInterState", fallback.gstInterState),
                    defaultGstRatePercent = dbl("defaultGstRatePercent", fallback.defaultGstRatePercent)
                        .coerceIn(0.0, 28.0),
                    defaultExpectedReturnPercent = dbl("defaultExpectedReturnPercent", fallback.defaultExpectedReturnPercent)
                        .coerceIn(0.0, 50.0),
                    tripCurrencyCode = str("tripCurrencyCode", fallback.tripCurrencyCode).ifBlank { "INR" }.take(6),
                    tripExchangeRate = dbl("tripExchangeRate", fallback.tripExchangeRate)
                        .coerceIn(0.001, 10000.0),
                    tripBudgetPaise = lng("tripBudgetPaise", fallback.tripBudgetPaise).coerceAtLeast(0L),
                    splitDefaultMembers = str("splitDefaultMembers", fallback.splitDefaultMembers)
                        .ifBlank { "You,Friend 1,Friend 2" },
                    targetCapRatePercent = dbl("targetCapRatePercent", fallback.targetCapRatePercent)
                        .coerceIn(0.5, 50.0),
                    targetCashOnCashPercent = dbl("targetCashOnCashPercent", fallback.targetCashOnCashPercent)
                        .coerceIn(0.5, 100.0)
                )
            }.getOrDefault(fallback)
        }
    }
}

object AppModeIds {
    const val PERSONAL: Long = 1L
    const val LEGACY_STOCK_MARKET: Long = 2L
}
