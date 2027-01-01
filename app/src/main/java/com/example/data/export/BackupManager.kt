package com.example.data.export

import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.BusinessEntryEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.data.local.entity.ModeRecordEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppModeKind
import com.example.domain.model.AppSettings
import com.example.domain.model.BusinessEntryKind
import com.example.domain.model.BusinessPaymentStatus
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.LoanCategory
import com.example.domain.model.LoanDirection
import com.example.domain.model.PaymentMethod
import com.example.domain.model.StockAction
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object BackupManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(SpendWiseBackupPayload::class.java).indent("  ")

    private data class BudgetKey(val modeId: Long, val year: Int, val month: Int, val categoryId: Long)

    fun exportToJson(
        settings: AppSettings,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        appModes: List<AppModeEntity> = emptyList(),
        paymentMethods: List<CustomPaymentMethodEntity> = emptyList(),
        banks: List<UserBankEntity> = emptyList(),
        stockEntries: List<StockEntryEntity> = emptyList(),
        loans: List<LoanEntity> = emptyList(),
        loanPayments: List<LoanPaymentEntity> = emptyList(),
        businessEntries: List<BusinessEntryEntity> = emptyList(),
        modeRecords: List<ModeRecordEntity> = emptyList(),
        activeModeId: Long = AppModeIds.PERSONAL,
        handledCarryoverMonths: Set<String> = emptySet(),
        exportedAtMillis: Long = System.currentTimeMillis(),
        backupMonth: String? = null
    ): String {
        val payload = SpendWiseBackupPayload(
            appName = "SpendWise",
            schemaVersion = SpendWiseBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = exportedAtMillis,
            backupMonth = backupMonth,
            settings = BackupSettingsDto(
                themeMode = settings.themeMode.name,
                dateFormat = settings.dateFormat.name,
                firstDayOfWeek = settings.firstDayOfWeek.name,
                biometricLockEnabled = settings.biometricLockEnabled,
                initialBalancePaise = 0L,
                lowBalanceThresholdPaise = settings.lowBalanceThresholdPaise,
                budgetWarningPercent = settings.budgetWarningPercent,
                warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
                blockInsufficientBalance = settings.blockInsufficientBalance,
                defaultPaymentMethod = settings.defaultPaymentMethod.name,
                defaultTransactionType = settings.defaultTransactionType.name,
                showDecimals = settings.showDecimals,
                confirmBeforeDelete = settings.confirmBeforeDelete,
                themePalette = settings.themePalette.name,
                textColorTheme = settings.textColorTheme.name,
                iconColorTheme = settings.iconColorTheme.name,
                fontStyle = settings.fontStyle.name,
                fontSize = settings.fontSize.name,
                iconPack = settings.iconPack.name,
                dataRetentionMonths = settings.dataRetentionMonths,
                autoArchiveEnabled = settings.autoArchiveEnabled,
                dailyReminderEnabled = settings.dailyReminderEnabled,
                dailyReminderCount = settings.dailyReminderCount,
                dailyReminderTimes = settings.dailyReminderTimes,
                transactionSoundsEnabled = settings.transactionSoundsEnabled,
                actionSoundsEnabled = settings.actionSoundsEnabled,
                notificationSoundEnabled = settings.notificationSoundEnabled,
                customExpenseSoundUri = settings.customExpenseSoundUri,
                customIncomeSoundUri = settings.customIncomeSoundUri,
                customNotificationSoundUri = settings.customNotificationSoundUri,
                activeModeId = activeModeId,
                handledCarryoverMonths = handledCarryoverMonths.sorted()
            ),
            categories = categories.map {
                BackupCategoryDto(
                    id = it.id,
                    name = it.name,
                    type = it.type.name,
                    iconKey = it.iconKey,
                    colorArgb = it.colorArgb,
                    isDefault = it.isDefault,
                    sortOrder = it.sortOrder,
                    modeId = it.modeId
                )
            },
            transactions = transactions.map {
                BackupTransactionDto(
                    id = it.id,
                    type = it.type.name,
                    amountPaise = it.amountPaise,
                    categoryId = it.categoryId,
                    description = it.description,
                    timestampMillis = it.timestampMillis,
                    paymentMethod = it.paymentMethod.name,
                    notes = it.notes,
                    tags = it.tags,
                    createdAtMillis = it.createdAtMillis,
                    updatedAtMillis = it.updatedAtMillis,
                    title = it.title,
                    modeId = it.modeId,
                    paymentMethodName = it.paymentMethodName,
                    bankName = it.bankName,
                    bankKey = it.bankKey,
                    isDeleted = it.isDeleted,
                    deletedAtMillis = it.deletedAtMillis
                )
            },
            budgets = budgets.map {
                BackupBudgetDto(
                    id = it.id,
                    year = it.year,
                    month = it.month,
                    categoryId = it.categoryId,
                    limitPaise = it.limitPaise,
                    modeId = it.modeId
                )
            },
            appModes = appModes.map {
                BackupAppModeDto(
                    id = it.id,
                    name = it.name,
                    kind = it.kind.name,
                    iconKey = it.iconKey,
                    colorArgb = it.colorArgb,
                    enableExpenses = it.enableExpenses,
                    enableIncome = it.enableIncome,
                    enableBudgets = it.enableBudgets,
                    enableAnalytics = it.enableAnalytics,
                    enableInvestments = it.enableInvestments,
                    enablePaymentMethods = it.enablePaymentMethods,
                    enableNoSpendPlanner = it.enableNoSpendPlanner,
                    enableLowMoneyAlerts = it.enableLowMoneyAlerts,
                    settingsJson = it.settingsJson,
                    isDefault = it.isDefault,
                    sortOrder = it.sortOrder,
                    createdAtMillis = it.createdAtMillis,
                    modeType = it.modeType
                )
            },
            paymentMethods = paymentMethods.map {
                BackupCustomPaymentMethodDto(
                    id = it.id,
                    name = it.name,
                    iconKey = it.iconKey,
                    isBankLinked = it.isBankLinked,
                    isDefault = it.isDefault,
                    baseMethod = it.baseMethod.name,
                    sortOrder = it.sortOrder
                )
            },
            banks = banks.map {
                BackupUserBankDto(
                    id = it.id,
                    bankKey = it.bankKey,
                    name = it.name,
                    shortCode = it.shortCode,
                    primaryColorArgb = it.primaryColorArgb,
                    secondaryColorArgb = it.secondaryColorArgb,
                    sector = it.sector,
                    iconKey = it.iconKey,
                    isCustom = it.isCustom,
                    isEnabled = it.isEnabled,
                    sortOrder = it.sortOrder
                )
            },
            stockEntries = stockEntries.map {
                BackupStockEntryDto(
                    id = it.id,
                    modeId = it.modeId,
                    symbol = it.symbol,
                    companyName = it.companyName,
                    sector = it.sector,
                    exchange = it.exchange,
                    action = it.action.name,
                    quantity = it.quantity,
                    buyPricePaise = it.buyPricePaise,
                    currentPricePaise = it.currentPricePaise,
                    investedAmountPaise = it.investedAmountPaise,
                    chargesPaise = it.chargesPaise,
                    realizedPnlPaise = it.realizedPnlPaise,
                    tradeDateMillis = it.tradeDateMillis,
                    notes = it.notes,
                    createdAtMillis = it.createdAtMillis
                )
            },
            loans = loans.map {
                BackupLoanDto(
                    id = it.id,
                    modeId = it.modeId,
                    name = it.name,
                    lenderOrBorrower = it.lenderOrBorrower,
                    direction = it.direction.name,
                    category = it.category.name,
                    principalPaise = it.principalPaise,
                    annualInterestRatePercent = it.annualInterestRatePercent,
                    tenureMonths = it.tenureMonths,
                    startDateMillis = it.startDateMillis,
                    emiDayOfMonth = it.emiDayOfMonth,
                    notes = it.notes,
                    createdAtMillis = it.createdAtMillis
                )
            },
            loanPayments = loanPayments.map {
                BackupLoanPaymentDto(
                    id = it.id,
                    modeId = it.modeId,
                    loanId = it.loanId,
                    amountPaise = it.amountPaise,
                    isPrepayment = it.isPrepayment,
                    paymentDateMillis = it.paymentDateMillis,
                    notes = it.notes,
                    createdAtMillis = it.createdAtMillis
                )
            },
            businessEntries = businessEntries.map {
                BackupBusinessEntryDto(
                    id = it.id,
                    modeId = it.modeId,
                    kind = it.kind.name,
                    title = it.title,
                    partyName = it.partyName,
                    category = it.category,
                    invoiceNumber = it.invoiceNumber,
                    totalAmountPaise = it.totalAmountPaise,
                    baseAmountPaise = it.baseAmountPaise,
                    gstAmountPaise = it.gstAmountPaise,
                    gstRatePercent = it.gstRatePercent,
                    gstInclusive = it.gstInclusive,
                    isInterState = it.isInterState,
                    status = it.status.name,
                    paidAmountPaise = it.paidAmountPaise,
                    paymentMethod = it.paymentMethod.name,
                    dateMillis = it.dateMillis,
                    dueDateMillis = it.dueDateMillis,
                    notes = it.notes,
                    createdAtMillis = it.createdAtMillis
                )
            },
            modeRecords = modeRecords.map {
                BackupModeRecordDto(
                    id = it.id,
                    modeId = it.modeId,
                    recordType = it.recordType,
                    title = it.title,
                    category = it.category,
                    partyName = it.partyName,
                    parentId = it.parentId,
                    amountPaise = it.amountPaise,
                    secondaryAmountPaise = it.secondaryAmountPaise,
                    tertiaryAmountPaise = it.tertiaryAmountPaise,
                    ratePercent = it.ratePercent,
                    flag = it.flag,
                    status = it.status,
                    dateMillis = it.dateMillis,
                    targetDateMillis = it.targetDateMillis,
                    metaText = it.metaText,
                    notes = it.notes,
                    createdAtMillis = it.createdAtMillis
                )
            }
        )
        return adapter.toJson(payload)
    }

    fun parseAndValidate(json: String): BackupParseResult {
        if (json.isBlank()) {
            return BackupParseResult.Invalid("Backup file is empty.")
        }

        val payload = try {
            adapter.fromJson(json)
        } catch (e: Exception) {
            return BackupParseResult.Invalid("Invalid backup file format. Please select a valid SpendWise JSON backup.")
        } ?: return BackupParseResult.Invalid("Could not read backup file.")

        if (payload.appName != "SpendWise") {
            return BackupParseResult.Invalid("This file is not a SpendWise backup.")
        }
        if (payload.schemaVersion !in SpendWiseBackupPayload.MIN_SUPPORTED_SCHEMA_VERSION..SpendWiseBackupPayload.CURRENT_SCHEMA_VERSION) {
            return BackupParseResult.Invalid("Unsupported backup version (${payload.schemaVersion}).")
        }
        if (payload.categories.isEmpty()) {
            return BackupParseResult.Invalid("Backup contains no categories and cannot be restored.")
        }

        val themeMode = runCatching { ThemeMode.valueOf(payload.settings.themeMode) }.getOrNull()
            ?: return BackupParseResult.Invalid("Invalid theme setting in backup.")
        val dateFormat = runCatching { DateFormatOption.valueOf(payload.settings.dateFormat) }.getOrNull()
            ?: return BackupParseResult.Invalid("Invalid date format setting in backup.")
        val firstDayOfWeek = runCatching { FirstDayOfWeekOption.valueOf(payload.settings.firstDayOfWeek) }.getOrNull()
            ?: return BackupParseResult.Invalid("Invalid first day of week setting in backup.")

        val categoryIds = mutableSetOf<Long>()
        val categories = mutableListOf<CategoryEntity>()
        for (cat in payload.categories) {
            if (cat.id <= 0L) {
                return BackupParseResult.Invalid("Backup contains a category with an invalid ID.")
            }
            if (!categoryIds.add(cat.id)) {
                return BackupParseResult.Invalid("Backup contains duplicate category IDs.")
            }
            if (cat.name.isBlank() || cat.name.length > ValidationUtils.MAX_CATEGORY_NAME_LENGTH) {
                return BackupParseResult.Invalid("Backup contains an invalid category name.")
            }
            if (cat.modeId < 0L) {
                return BackupParseResult.Invalid("Backup contains a category with an invalid mode ID.")
            }
            val type = runCatching { TransactionType.valueOf(cat.type) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid category type.")
            categories.add(
                CategoryEntity(
                    id = cat.id,
                    name = cat.name.trim(),
                    type = type,
                    iconKey = cat.iconKey.ifBlank { "category" },
                    colorArgb = cat.colorArgb,
                    isDefault = cat.isDefault,
                    sortOrder = cat.sortOrder,
                    modeId = cat.modeId
                )
            )
        }

        val transactions = mutableListOf<TransactionEntity>()
        val txIds = mutableSetOf<Long>()
        for (tx in payload.transactions) {
            if (tx.id <= 0L || !txIds.add(tx.id)) {
                return BackupParseResult.Invalid("Backup contains duplicate or invalid transaction IDs.")
            }
            if (tx.modeId <= 0L) {
                return BackupParseResult.Invalid("Backup contains a transaction with an invalid mode ID.")
            }
            val type = runCatching { TransactionType.valueOf(tx.type) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid transaction type.")
            val method = runCatching { PaymentMethod.valueOf(tx.paymentMethod) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid payment method.")
            if (tx.amountPaise <= 0L || tx.amountPaise > MoneyFormatter.MAX_AMOUNT_PAISE) {
                return BackupParseResult.Invalid("Backup contains a transaction with an out-of-range amount.")
            }
            if (tx.categoryId !in categoryIds) {
                return BackupParseResult.Invalid("Backup contains a transaction referencing a missing category.")
            }
            if (tx.title.length > ValidationUtils.MAX_TITLE_LENGTH) {
                return BackupParseResult.Invalid("Backup contains a transaction title exceeding ${ValidationUtils.MAX_TITLE_LENGTH} characters.")
            }
            if (tx.description.length > ValidationUtils.MAX_DESCRIPTION_LENGTH) {
                return BackupParseResult.Invalid("Backup contains a transaction description exceeding 200 characters.")
            }
            if (tx.notes.length > ValidationUtils.MAX_NOTES_LENGTH) {
                return BackupParseResult.Invalid("Backup contains transaction notes exceeding 1000 characters.")
            }
            transactions.add(
                TransactionEntity(
                    id = tx.id,
                    type = type,
                    amountPaise = tx.amountPaise,
                    categoryId = tx.categoryId,
                    description = tx.description,
                    timestampMillis = tx.timestampMillis,
                    paymentMethod = method,
                    notes = tx.notes,
                    tags = tx.tags,
                    createdAtMillis = tx.createdAtMillis,
                    updatedAtMillis = tx.updatedAtMillis,
                    modeId = tx.modeId,
                    paymentMethodName = tx.paymentMethodName,
                    bankName = tx.bankName,
                    bankKey = tx.bankKey,
                    isDeleted = tx.isDeleted,
                    deletedAtMillis = tx.deletedAtMillis,
                    title = tx.title
                )
            )
        }

        val budgets = mutableListOf<BudgetEntity>()
        val budgetKeys = mutableSetOf<BudgetKey>()
        for (b in payload.budgets) {
            if (b.modeId <= 0L) {
                return BackupParseResult.Invalid("Backup contains a budget with an invalid mode ID.")
            }
            if (b.year !in 2000..2100 || b.month !in 1..12) {
                return BackupParseResult.Invalid("Backup contains a budget with an invalid month/year.")
            }
            if (b.limitPaise < 0L || b.limitPaise > MoneyFormatter.MAX_AMOUNT_PAISE) {
                return BackupParseResult.Invalid("Backup contains a budget with an invalid limit.")
            }
            if (b.categoryId != BudgetEntity.OVERALL_CATEGORY_ID && b.categoryId !in categoryIds) {
                return BackupParseResult.Invalid("Backup contains a budget referencing a missing category.")
            }
            if (!budgetKeys.add(BudgetKey(b.modeId, b.year, b.month, b.categoryId))) {
                return BackupParseResult.Invalid("Backup contains duplicate budgets for the same mode, month, and category.")
            }
            budgets.add(
                BudgetEntity(
                    id = b.id,
                    year = b.year,
                    month = b.month,
                    categoryId = b.categoryId,
                    limitPaise = b.limitPaise,
                    modeId = b.modeId
                )
            )
        }

        val modeIds = mutableSetOf<Long>()
        val appModes = mutableListOf<AppModeEntity>()
        for (m in payload.appModes) {
            if (m.id <= 0L || !modeIds.add(m.id)) {
                return BackupParseResult.Invalid("Backup contains duplicate or invalid mode IDs.")
            }
            if (m.name.isBlank()) {
                return BackupParseResult.Invalid("Backup contains a mode with an empty name.")
            }
            val kind = runCatching { AppModeKind.valueOf(m.kind) }.getOrDefault(AppModeKind.CUSTOM)
            appModes.add(
                AppModeEntity(
                    id = m.id,
                    name = m.name.trim(),
                    kind = kind,
                    iconKey = m.iconKey.ifBlank { "account_balance_wallet" },
                    colorArgb = m.colorArgb,
                    enableExpenses = m.enableExpenses,
                    enableIncome = m.enableIncome,
                    enableBudgets = m.enableBudgets,
                    enableAnalytics = m.enableAnalytics,
                    enableInvestments = m.enableInvestments,
                    enablePaymentMethods = m.enablePaymentMethods,
                    enableNoSpendPlanner = m.enableNoSpendPlanner,
                    enableLowMoneyAlerts = m.enableLowMoneyAlerts,
                    settingsJson = m.settingsJson,
                    isDefault = m.isDefault,
                    sortOrder = m.sortOrder,
                    createdAtMillis = m.createdAtMillis,
                    modeType = m.modeType
                )
            )
        }

        val paymentMethodNames = mutableSetOf<String>()
        val paymentMethodIds = mutableSetOf<Long>()
        val paymentMethods = mutableListOf<CustomPaymentMethodEntity>()
        for (pm in payload.paymentMethods) {
            val cleanName = pm.name.trim()
            if (pm.id <= 0L || !paymentMethodIds.add(pm.id) || cleanName.isEmpty()) {
                return BackupParseResult.Invalid("Backup contains an invalid or duplicate payment method.")
            }
            if (!paymentMethodNames.add(cleanName.lowercase())) {
                return BackupParseResult.Invalid("Backup contains duplicate payment method names.")
            }
            val base = runCatching { PaymentMethod.valueOf(pm.baseMethod) }.getOrDefault(PaymentMethod.OTHER)
            paymentMethods.add(
                CustomPaymentMethodEntity(
                    id = pm.id,
                    name = cleanName,
                    iconKey = pm.iconKey.ifBlank { "payments" },
                    isBankLinked = pm.isBankLinked,
                    isDefault = pm.isDefault,
                    baseMethod = base,
                    sortOrder = pm.sortOrder
                )
            )
        }

        val bankIds = mutableSetOf<Long>()
        val bankKeys = mutableSetOf<String>()
        val banks = mutableListOf<UserBankEntity>()
        for (bk in payload.banks) {
            val cleanKey = bk.bankKey.trim()
            val cleanName = bk.name.trim()
            if (bk.id <= 0L || !bankIds.add(bk.id) || cleanKey.isEmpty() || cleanName.isEmpty()) {
                return BackupParseResult.Invalid("Backup contains an invalid or duplicate bank entry.")
            }
            if (!bankKeys.add(cleanKey.lowercase())) {
                return BackupParseResult.Invalid("Backup contains duplicate bank keys.")
            }
            banks.add(
                UserBankEntity(
                    id = bk.id,
                    bankKey = cleanKey,
                    name = cleanName,
                    shortCode = bk.shortCode.ifBlank { cleanName.take(5).uppercase() },
                    primaryColorArgb = bk.primaryColorArgb,
                    secondaryColorArgb = bk.secondaryColorArgb,
                    sector = bk.sector.ifBlank { "Custom" },
                    iconKey = bk.iconKey.ifBlank { "monogram" },
                    isCustom = bk.isCustom,
                    isEnabled = bk.isEnabled,
                    sortOrder = bk.sortOrder
                )
            )
        }

        val stockIds = mutableSetOf<Long>()
        val stockEntries = mutableListOf<StockEntryEntity>()
        for (s in payload.stockEntries) {
            if (s.id <= 0L || !stockIds.add(s.id) || s.modeId <= 0L || s.symbol.isBlank()) {
                return BackupParseResult.Invalid("Backup contains an invalid stock entry.")
            }
            val action = runCatching { StockAction.valueOf(s.action) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid stock action.")
            stockEntries.add(
                StockEntryEntity(
                    id = s.id,
                    modeId = s.modeId,
                    symbol = s.symbol.trim(),
                    companyName = s.companyName,
                    sector = s.sector,
                    exchange = s.exchange,
                    action = action,
                    quantity = s.quantity,
                    buyPricePaise = s.buyPricePaise,
                    currentPricePaise = s.currentPricePaise,
                    investedAmountPaise = s.investedAmountPaise,
                    chargesPaise = s.chargesPaise,
                    realizedPnlPaise = s.realizedPnlPaise,
                    tradeDateMillis = s.tradeDateMillis,
                    notes = s.notes,
                    createdAtMillis = s.createdAtMillis
                )
            )
        }

        val loanIds = mutableSetOf<Long>()
        val loans = mutableListOf<LoanEntity>()
        for (l in payload.loans) {
            if (l.id <= 0L || !loanIds.add(l.id) || l.modeId <= 0L || l.name.isBlank()) {
                return BackupParseResult.Invalid("Backup contains an invalid loan entry.")
            }
            val direction = runCatching { LoanDirection.valueOf(l.direction) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid loan direction.")
            val category = runCatching { LoanCategory.valueOf(l.category) }.getOrDefault(LoanCategory.PERSONAL)
            loans.add(
                LoanEntity(
                    id = l.id,
                    modeId = l.modeId,
                    name = l.name.trim(),
                    lenderOrBorrower = l.lenderOrBorrower,
                    direction = direction,
                    category = category,
                    principalPaise = l.principalPaise,
                    annualInterestRatePercent = l.annualInterestRatePercent,
                    tenureMonths = l.tenureMonths,
                    startDateMillis = l.startDateMillis,
                    emiDayOfMonth = l.emiDayOfMonth,
                    notes = l.notes,
                    createdAtMillis = l.createdAtMillis
                )
            )
        }

        val paymentIds = mutableSetOf<Long>()
        val loanPayments = mutableListOf<LoanPaymentEntity>()
        for (lp in payload.loanPayments) {
            if (lp.id <= 0L || !paymentIds.add(lp.id) || lp.modeId <= 0L) {
                return BackupParseResult.Invalid("Backup contains an invalid loan payment.")
            }
            if (lp.loanId !in loanIds) {
                return BackupParseResult.Invalid("Backup contains a loan payment referencing a missing loan.")
            }
            loanPayments.add(
                LoanPaymentEntity(
                    id = lp.id,
                    modeId = lp.modeId,
                    loanId = lp.loanId,
                    amountPaise = lp.amountPaise,
                    isPrepayment = lp.isPrepayment,
                    paymentDateMillis = lp.paymentDateMillis,
                    notes = lp.notes,
                    createdAtMillis = lp.createdAtMillis
                )
            )
        }

        val bizIds = mutableSetOf<Long>()
        val businessEntries = mutableListOf<BusinessEntryEntity>()
        for (be in payload.businessEntries) {
            if (be.id <= 0L || !bizIds.add(be.id) || be.modeId <= 0L || be.title.isBlank()) {
                return BackupParseResult.Invalid("Backup contains an invalid business entry.")
            }
            val kind = runCatching { BusinessEntryKind.valueOf(be.kind) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid business entry kind.")
            val status = runCatching { BusinessPaymentStatus.valueOf(be.status) }.getOrDefault(BusinessPaymentStatus.PAID)
            val method = runCatching { PaymentMethod.valueOf(be.paymentMethod) }.getOrDefault(PaymentMethod.UPI)
            businessEntries.add(
                BusinessEntryEntity(
                    id = be.id,
                    modeId = be.modeId,
                    kind = kind,
                    title = be.title.trim(),
                    partyName = be.partyName,
                    category = be.category,
                    invoiceNumber = be.invoiceNumber,
                    totalAmountPaise = be.totalAmountPaise,
                    baseAmountPaise = be.baseAmountPaise,
                    gstAmountPaise = be.gstAmountPaise,
                    gstRatePercent = be.gstRatePercent,
                    gstInclusive = be.gstInclusive,
                    isInterState = be.isInterState,
                    status = status,
                    paidAmountPaise = be.paidAmountPaise,
                    paymentMethod = method,
                    dateMillis = be.dateMillis,
                    dueDateMillis = be.dueDateMillis,
                    notes = be.notes,
                    createdAtMillis = be.createdAtMillis
                )
            )
        }

        val recordIds = mutableSetOf<Long>()
        val modeRecords = mutableListOf<ModeRecordEntity>()
        for (mr in payload.modeRecords) {
            if (mr.id <= 0L || !recordIds.add(mr.id) || mr.modeId <= 0L || mr.recordType.isBlank()) {
                return BackupParseResult.Invalid("Backup contains an invalid mode record.")
            }
            modeRecords.add(
                ModeRecordEntity(
                    id = mr.id,
                    modeId = mr.modeId,
                    recordType = mr.recordType,
                    title = mr.title,
                    category = mr.category,
                    partyName = mr.partyName,
                    parentId = mr.parentId,
                    amountPaise = mr.amountPaise,
                    secondaryAmountPaise = mr.secondaryAmountPaise,
                    tertiaryAmountPaise = mr.tertiaryAmountPaise,
                    ratePercent = mr.ratePercent,
                    flag = mr.flag,
                    status = mr.status,
                    dateMillis = mr.dateMillis,
                    targetDateMillis = mr.targetDateMillis,
                    metaText = mr.metaText,
                    notes = mr.notes,
                    createdAtMillis = mr.createdAtMillis
                )
            )
        }

        val defaultMethod = runCatching { PaymentMethod.valueOf(payload.settings.defaultPaymentMethod) }
            .getOrDefault(PaymentMethod.UPI)
        val defaultType = runCatching { TransactionType.valueOf(payload.settings.defaultTransactionType) }
            .getOrDefault(TransactionType.EXPENSE)
        val palette = runCatching { ThemePalette.valueOf(payload.settings.themePalette) }
            .getOrDefault(ThemePalette.EMERALD)
        val textTheme = runCatching { TextColorTheme.valueOf(payload.settings.textColorTheme) }
            .getOrDefault(TextColorTheme.DEFAULT)
        val iconTheme = runCatching { IconColorTheme.valueOf(payload.settings.iconColorTheme) }
            .getOrDefault(IconColorTheme.THEME_MATCHED)
        val fontStyle = runCatching { FontStyleOption.valueOf(payload.settings.fontStyle) }
            .getOrDefault(FontStyleOption.DEFAULT)
        val fontSize = runCatching { FontSizeOption.valueOf(payload.settings.fontSize) }
            .getOrDefault(FontSizeOption.NORMAL)
        val iconPack = runCatching { IconPackOption.valueOf(payload.settings.iconPack) }
            .getOrDefault(IconPackOption.ROUNDED)
        val safeTimes = payload.settings.dailyReminderTimes
            .filter { it.matches(Regex("^\\d{2}:\\d{2}$")) }
            .takeIf { it.isNotEmpty() }
            ?: AppSettings.DEFAULT_REMINDER_TIMES
        val safeActiveModeId = payload.settings.activeModeId.takeIf { it > 0L } ?: AppModeIds.PERSONAL
        val safeCarryover = payload.settings.handledCarryoverMonths
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        return BackupParseResult.Valid(
            ValidatedBackupData(
                schemaVersion = payload.schemaVersion,
                exportedAtMillis = payload.exportedAtMillis,
                settings = AppSettings(
                    themeMode = themeMode,
                    themePalette = palette,
                    textColorTheme = textTheme,
                    iconColorTheme = iconTheme,
                    fontStyle = fontStyle,
                    fontSize = fontSize,
                    iconPack = iconPack,
                    dateFormat = dateFormat,
                    firstDayOfWeek = firstDayOfWeek,
                    biometricLockEnabled = payload.settings.biometricLockEnabled,
                    lastBackupTimestampMillis = payload.exportedAtMillis,
                    lowBalanceThresholdPaise = payload.settings.lowBalanceThresholdPaise.coerceIn(0L, MoneyFormatter.MAX_AMOUNT_PAISE),
                    budgetWarningPercent = payload.settings.budgetWarningPercent.coerceIn(50, 95),
                    warnOnInsufficientBalance = payload.settings.warnOnInsufficientBalance,
                    blockInsufficientBalance = payload.settings.blockInsufficientBalance,
                    defaultPaymentMethod = defaultMethod,
                    defaultTransactionType = defaultType,
                    showDecimals = payload.settings.showDecimals,
                    confirmBeforeDelete = payload.settings.confirmBeforeDelete,
                    dataRetentionMonths = payload.settings.dataRetentionMonths.coerceIn(0, 120),
                    autoArchiveEnabled = payload.settings.autoArchiveEnabled,
                    dailyReminderEnabled = payload.settings.dailyReminderEnabled,
                    dailyReminderCount = payload.settings.dailyReminderCount.coerceIn(1, 4),
                    dailyReminderTimes = safeTimes,
                    transactionSoundsEnabled = payload.settings.transactionSoundsEnabled,
                    actionSoundsEnabled = payload.settings.actionSoundsEnabled,
                    notificationSoundEnabled = payload.settings.notificationSoundEnabled,
                    customExpenseSoundUri = payload.settings.customExpenseSoundUri?.takeIf { it.isNotBlank() },
                    customIncomeSoundUri = payload.settings.customIncomeSoundUri?.takeIf { it.isNotBlank() },
                    customNotificationSoundUri = payload.settings.customNotificationSoundUri?.takeIf { it.isNotBlank() }
                ),
                activeModeId = safeActiveModeId,
                handledCarryoverMonths = safeCarryover,
                categories = categories,
                transactions = transactions,
                budgets = budgets,
                appModes = appModes,
                paymentMethods = paymentMethods,
                banks = banks,
                stockEntries = stockEntries,
                loans = loans,
                loanPayments = loanPayments,
                businessEntries = businessEntries,
                modeRecords = modeRecords,
                backupMonth = payload.backupMonth?.takeIf { it.isNotBlank() }
            )
        )
    }
}
