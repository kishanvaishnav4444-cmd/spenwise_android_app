package com.example.domain.model

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CASH("Cash"),
    DEBIT_CARD("Debit card"),
    CREDIT_CARD("Credit card"),
    BANK_TRANSFER("Bank transfer"),
    OTHER("Other")
}

enum class PeriodType(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
    CUSTOM("Range")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Follow system"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ThemePalette(
    val label: String,
    val description: String,
    val previewPrimaryArgb: Long,
    val previewSecondaryArgb: Long,
    val previewAccentArgb: Long
) {
    EMERALD("Emerald Banking", "Classic emerald & warm ivory", 0xFF0B5D46, 0xFF3F6558, 0xFF9C6F1E),
    SAPPHIRE("Royal Sapphire", "Deep ocean blue & crisp slate", 0xFF1557A0, 0xFF3E638C, 0xFF0E7C7B),
    TERRACOTTA("Sunset Terracotta", "Warm copper & soft sand", 0xFFB5472A, 0xFF7A5648, 0xFFC5851E),
    AMETHYST("Amethyst Luxe", "Rich plum indigo & violet", 0xFF5D3FD3, 0xFF6B5A8E, 0xFFB85D9A),
    ROSE("Rose Quartz", "Modern berry rose & blush", 0xFFAD2E5A, 0xFF7B5260, 0xFFC97B36),
    OBSIDIAN_GOLD("Obsidian Gold", "Executive charcoal & champagne gold", 0xFF2C3539, 0xFF5D666B, 0xFFB5892A)
}

enum class TextColorTheme(
    val label: String,
    val description: String,
    val previewLightArgb: Long,
    val previewDarkArgb: Long
) {
    DEFAULT("Theme Matched", "Harmonized with active color theme", 0xFF131C18, 0xFFEDF3F0),
    CLASSIC("Classic Neutral", "Crisp charcoal & pure white ink", 0xFF18181B, 0xFFFAFAFA),
    NAVY("Executive Navy", "Cool deep navy & ice white text", 0xFF0F2540, 0xFFE6F0FA),
    WARM("Warm Espresso", "Soft sepia ink for comfortable reading", 0xFF2B1D14, 0xFFF7EFE7),
    FOREST("Forest Ink", "Subtle botanical dark green & mint text", 0xFF0E291F, 0xFFE3F5EC),
    HIGH_CONTRAST("High Contrast", "Maximum readability black & white text", 0xFF000000, 0xFFFFFFFF)
}

enum class DateFormatOption(val label: String, val example: String) {
    DD_MM_YYYY("dd/MM/yyyy", "27/11/2026"),
    DD_MMM_YYYY("dd MMM yyyy", "27 Nov 2026"),
    MM_DD_YYYY("MM/dd/yyyy", "11/27/2026"),
    YYYY_MM_DD("yyyy-MM-dd", "2026-11-27")
}

enum class FirstDayOfWeekOption(val label: String) {
    MONDAY("Monday"),
    SUNDAY("Sunday")
}

enum class TransactionSortOption(val label: String) {
    DATE_DESC("Newest first"),
    DATE_ASC("Oldest first"),
    AMOUNT_DESC("Highest amount"),
    AMOUNT_ASC("Lowest amount")
}

enum class BalanceStatus {
    NO_DATA,
    HEALTHY,
    LOW,
    INSUFFICIENT
}

data class BalanceHealth(
    val monthlyBudgetPaise: Long = 0L,
    val hasMonthlyBudget: Boolean = false,
    val totalIncomePaise: Long = 0L,
    val totalExpensePaise: Long = 0L,
    val availableBalancePaise: Long = 0L,
    val lowBalanceThresholdPaise: Long = AppSettings.DEFAULT_LOW_BALANCE_THRESHOLD_PAISE,
    val status: BalanceStatus = BalanceStatus.NO_DATA
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.EMERALD,
    val textColorTheme: TextColorTheme = TextColorTheme.DEFAULT,
    val dateFormat: DateFormatOption = DateFormatOption.DD_MM_YYYY,
    val firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
    val biometricLockEnabled: Boolean = false,
    val lastBackupTimestampMillis: Long? = null,
    val lowBalanceThresholdPaise: Long = DEFAULT_LOW_BALANCE_THRESHOLD_PAISE,
    val budgetWarningPercent: Int = DEFAULT_BUDGET_WARNING_PERCENT,
    val warnOnInsufficientBalance: Boolean = true,
    val blockInsufficientBalance: Boolean = false,
    val defaultPaymentMethod: PaymentMethod = PaymentMethod.UPI,
    val defaultTransactionType: TransactionType = TransactionType.EXPENSE,
    val hideBalances: Boolean = false,
    val showDecimals: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderCount: Int = 1,
    val dailyReminderTimes: List<String> = DEFAULT_REMINDER_TIMES
) {
    companion object {
        const val DEFAULT_LOW_BALANCE_THRESHOLD_PAISE: Long = 200_000L // ₹2,000.00
        const val DEFAULT_BUDGET_WARNING_PERCENT: Int = 80
        val DEFAULT_REMINDER_TIMES: List<String> = listOf("21:00")
    }
}

data class TransactionFilter(
    val searchQuery: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val paymentMethod: PaymentMethod? = null,
    val startDateMillis: Long? = null,
    val endDateExclusiveMillis: Long? = null,
    val selectedMonth: Int? = null, // 1..12
    val selectedYear: Int? = null,
    val minAmountPaise: Long? = null,
    val maxAmountPaise: Long? = null,
    val sortOption: TransactionSortOption = TransactionSortOption.DATE_DESC
) {
    val hasActiveFilters: Boolean
        get() = type != null ||
            categoryId != null ||
            paymentMethod != null ||
            startDateMillis != null ||
            endDateExclusiveMillis != null ||
            selectedMonth != null ||
            selectedYear != null ||
            minAmountPaise != null ||
            maxAmountPaise != null
}
