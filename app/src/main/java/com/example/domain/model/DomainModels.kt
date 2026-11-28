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
    YEAR("Year")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Follow system"),
    LIGHT("Light"),
    DARK("Dark")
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

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dateFormat: DateFormatOption = DateFormatOption.DD_MM_YYYY,
    val firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
    val biometricLockEnabled: Boolean = false,
    val lastBackupTimestampMillis: Long? = null
)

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
