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
    val previewAccentArgb: Long,
    val isAmoled: Boolean = false,
    val isMetallic: Boolean = false
) {
    EMERALD("Emerald Banking", "Classic emerald & warm ivory", 0xFF0B5D46, 0xFF3F6558, 0xFF9C6F1E),
    SAPPHIRE("Royal Sapphire", "Deep ocean blue & crisp slate", 0xFF1557A0, 0xFF3E638C, 0xFF0E7C7B),
    TERRACOTTA("Sunset Terracotta", "Warm copper & soft sand", 0xFFB5472A, 0xFF7A5648, 0xFFC5851E),
    AMETHYST("Amethyst Luxe", "Rich plum indigo & violet", 0xFF5D3FD3, 0xFF6B5A8E, 0xFFB85D9A),
    ROSE("Rose Quartz", "Modern berry rose & blush", 0xFFAD2E5A, 0xFF7B5260, 0xFFC97B36),
    OBSIDIAN_GOLD("Obsidian Gold", "Executive charcoal & champagne gold", 0xFF2C3539, 0xFF5D666B, 0xFFB5892A),
    OCEAN_TEAL("Ocean Teal", "Coastal deep teal & fresh aqua", 0xFF0B6E75, 0xFF3B6E73, 0xFF1E8E6E),
    MIDNIGHT_INDIGO("Midnight Indigo", "Crisp cobalt indigo & twilight slate", 0xFF2D3E9F, 0xFF505D8F, 0xFF3B82B6),
    FOREST_SAGE("Forest Sage", "Organic moss olive & calm sage", 0xFF3A6B35, 0xFF5F7558, 0xFFA67C2E),
    CRIMSON_RUBY("Crimson Ruby", "Deep garnet red & warm alabaster", 0xFFA41E34, 0xFF7A4B54, 0xFFC47A2C),
    AMBER_BRONZE("Amber Bronze", "Golden honey amber & rich bronze", 0xFF9E5B13, 0xFF7A5D41, 0xFF2B7A69),
    SLATE_GRAPHITE("Slate Graphite", "Minimal steel blue-gray & silver", 0xFF3B4F66, 0xFF5C6B7A, 0xFF2F7D8C),
    // Metallic Themes
    TITANIUM_SILVER("Titanium Silver", "Brushed steel metallic & cool chrome", 0xFF4A5568, 0xFF718096, 0xFF2B6CB0, isMetallic = true),
    BRUSHED_COPPER("Brushed Copper", "Anodized metallic copper & warm gunmetal", 0xFF9C4E28, 0xFF6B4C3B, 0xFFC88A3B, isMetallic = true),
    CHAMPAGNE_PLATINUM("Champagne Platinum", "Metallic platinum silver & satin gold", 0xFF6B655B, 0xFF8E8577, 0xFFB8963E, isMetallic = true),
    GUNMETAL_DARK("Gunmetal Steel", "Dark metallic alloy & arctic blue accent", 0xFF37474F, 0xFF546E7A, 0xFF4FC3F7, isMetallic = true),
    // True AMOLED Themes
    AMOLED_BLACK("AMOLED Pure Black", "True #000000 black with crisp emerald", 0xFF000000, 0xFF1A1A1A, 0xFF00E676, isAmoled = true),
    AMOLED_CYAN("AMOLED Electric Cyan", "Pure black OLED & neon cyan glow", 0xFF000000, 0xFF0D2126, 0xFF00E5FF, isAmoled = true),
    AMOLED_GOLD("AMOLED Midnight Gold", "Pure black OLED & warm liquid gold", 0xFF000000, 0xFF241E0F, 0xFFFFCA28, isAmoled = true)
}

enum class FontStyleOption(val label: String, val description: String) {
    DEFAULT("Modern Banking", "Plus Jakarta Sans + DM Sans"),
    INTER("Inter Clean", "Crisp neutral Swiss sans-serif"),
    OUTFIT("Outfit Geometric", "Rounded contemporary geometric sans"),
    SPACE_GROTESK("Space Grotesk", "Sharp technical editorial sans"),
    MERRIWEATHER("Merriweather Serif", "Classic editorial serif typography"),
    ROBOTO_MONO("Roboto Mono", "Precision tabular monospace look")
}

enum class FontSizeOption(val label: String, val description: String, val scaleFactor: Float) {
    SMALL("Compact", "90% · Fit more rows on screen", 0.90f),
    NORMAL("Default", "100% · Balanced readability", 1.00f),
    LARGE("Large", "112% · Easier on the eyes", 1.12f),
    EXTRA_LARGE("Extra Large", "124% · Maximum legibility", 1.24f)
}

enum class IconPackOption(val label: String, val description: String) {
    ROUNDED("Soft Circle", "Circular pastel badge · Rounded glyphs"),
    OUTLINED("Crisp Outline", "Hollow bordered square · Line-art glyphs"),
    SHARP("Cut Corner", "Angular chamfered tile · Sharp glyphs"),
    FILLED("Solid Block", "Bold solid tile · White filled glyphs"),
    MINIMAL("Minimal Glyph", "Borderless clean icons · Theme tinted"),
    DUOTONE("Theme Badge", "Double-ringed tile · Matches active theme")
}

enum class DataRetentionOption(val label: String, val description: String, val months: Int) {
    KEEP_ALL("Keep Forever", "Keep all months in active ledger", 0),
    LAST_6_MONTHS("Last 6 Months", "Auto-archive older months to files", 6),
    LAST_12_MONTHS("Last 12 Months", "Keep 1 year active, archive older", 12),
    LAST_24_MONTHS("Last 24 Months", "Keep 2 years active, archive older", 24),
    LAST_36_MONTHS("Last 36 Months", "Keep 3 years active, archive older", 36),
    CUSTOM("Custom Months", "Choose your own retention window", -1)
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
    HIGH_CONTRAST("High Contrast", "Maximum readability black & white text", 0xFF000000, 0xFFFFFFFF),
    SLATE("Cool Slate", "Modern muted steel & frosted silver", 0xFF1E293B, 0xFFE2E8F0),
    PLUM("Royal Plum", "Deep aubergine ink & soft lavender", 0xFF2B163B, 0xFFF2E8FA),
    OCEAN("Deep Ocean", "Marine teal ink & crisp seafoam", 0xFF0C2D36, 0xFFE2F5F8),
    CRIMSON_INK("Burgundy Ink", "Editorial wine ink & blush pearl", 0xFF36121C, 0xFFFAE8ED)
}

enum class IconColorTheme(
    val label: String,
    val description: String,
    val previewLightArgb: Long,
    val previewDarkArgb: Long
) {
    THEME_MATCHED("Theme Matched", "Automatically matches your active Color Theme", 0xFF0B5D46, 0xFF4CD6A8),
    EMERALD("Emerald Green", "Fresh emerald icons across tabs and cards", 0xFF0B7A57, 0xFF4CD6A8),
    SAPPHIRE("Sapphire Blue", "Vibrant cobalt blue accent icons", 0xFF1A62B5, 0xFF7CB7FF),
    CORAL("Sunset Coral", "Warm terracotta coral accent icons", 0xFFC8502D, 0xFFFF9B7A),
    VIOLET("Royal Violet", "Lively amethyst violet icon accents", 0xFF6B4CE6, 0xFFBFA8FF),
    ROSE("Berry Rose", "Expressive rose-magenta icon tint", 0xFFB83262, 0xFFFF8DB2),
    AMBER("Golden Amber", "Rich champagne gold & amber icons", 0xFFB57614, 0xFFF5C963),
    TEAL("Ocean Teal", "Clean aqua-teal accent icons", 0xFF0D7C85, 0xFF5CE1E6),
    RUBY("Crimson Ruby", "Bold ruby red icon highlights", 0xFFB5243C, 0xFFFF8A9B),
    MONOCHROME("Monochrome Ink", "Minimal icons matching your text color", 0xFF22282B, 0xFFE8ECEF)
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
    val iconColorTheme: IconColorTheme = IconColorTheme.THEME_MATCHED,
    val fontStyle: FontStyleOption = FontStyleOption.DEFAULT,
    val fontSize: FontSizeOption = FontSizeOption.NORMAL,
    val iconPack: IconPackOption = IconPackOption.ROUNDED,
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
    val showDecimals: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val dataRetentionMonths: Int = 0, // 0 = Keep Forever
    val autoArchiveEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderCount: Int = 1,
    val dailyReminderTimes: List<String> = DEFAULT_REMINDER_TIMES,
    val transactionSoundsEnabled: Boolean = true,
    val actionSoundsEnabled: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val customExpenseSoundUri: String? = null,
    val customIncomeSoundUri: String? = null,
    val customNotificationSoundUri: String? = null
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
    val paymentMethodName: String? = null,
    val bankKey: String? = null,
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
            !paymentMethodName.isNullOrBlank() ||
            !bankKey.isNullOrBlank() ||
            startDateMillis != null ||
            endDateExclusiveMillis != null ||
            selectedMonth != null ||
            selectedYear != null ||
            minAmountPaise != null ||
            maxAmountPaise != null

    val hasNonDateFilters: Boolean
        get() = type != null ||
            categoryId != null ||
            paymentMethod != null ||
            !paymentMethodName.isNullOrBlank() ||
            !bankKey.isNullOrBlank() ||
            selectedMonth != null ||
            selectedYear != null ||
            minAmountPaise != null ||
            maxAmountPaise != null
}
