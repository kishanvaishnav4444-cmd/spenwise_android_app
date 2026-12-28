package com.example

import com.example.data.export.BackupManager
import com.example.data.export.BackupParseResult
import com.example.data.export.CsvExporter
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SpendWiseBackupAndCsvTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    @Test
    fun `csv export outputs utf8 bom, signed and plain inr amounts, summary rows, and escapes formulas`() {
        val food = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
        val salary = CategoryEntity(2L, "Salary", TransactionType.INCOME, "account_balance_wallet", 0xFF0F7B53, true, 0)

        val txs = listOf(
            TransactionEntity(
                id = 10L,
                type = TransactionType.EXPENSE,
                amountPaise = 125_050L, // ₹1,250.50 -> plain 1250.50, signed -1250.50
                categoryId = 1L,
                description = "Dinner, \"Spicy\" Grill",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 27), LocalTime.of(20, 15), istZone),
                paymentMethod = PaymentMethod.UPI,
                notes = "=SUM(A1:A10)\nPaid via GPay",
                tags = "dinner, friends"
            ),
            TransactionEntity(
                id = 11L,
                type = TransactionType.INCOME,
                amountPaise = 15_000_000L, // ₹1,50,000.00 -> plain 150000.00, signed 150000.00
                categoryId = 2L,
                description = "+Bonus Salary",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 1), LocalTime.of(9, 30), istZone),
                paymentMethod = PaymentMethod.BANK_TRANSFER
            )
        )

        val csv = CsvExporter.generateCsv(
            transactions = txs,
            categoriesById = mapOf(1L to food, 2L to salary),
            dateFormat = DateFormatOption.DD_MM_YYYY,
            zoneId = istZone,
            includeBom = true,
            includeSummaryRow = true
        )

        assertTrue("CSV must start with UTF-8 BOM for Excel", csv.startsWith("\uFEFF"))
        val withoutBom = csv.removePrefix("\uFEFF")
        assertTrue(
            withoutBom.startsWith(
                "Date,Time,Type,Category,Description,Amount (INR),Signed Amount (INR),Payment Method,Tags,Notes\r\n"
            )
        )
        assertTrue("Expense row must include plain and negative signed amounts", withoutBom.contains(",1250.50,-1250.50,UPI,"))
        assertTrue("Income row must include plain and positive signed amounts", withoutBom.contains(",150000.00,150000.00,Bank transfer,"))
        assertFalse("Amount column should not include rupee symbol", withoutBom.contains("₹1250"))
        assertTrue("Commas and quotes must be RFC-4180 escaped", withoutBom.contains("\"Dinner, \"\"Spicy\"\" Grill\""))
        assertTrue("Leading '=' must be neutralized for Excel formula safety", withoutBom.contains("\"'=SUM(A1:A10)\nPaid via GPay\""))
        assertTrue("Leading '+' must be neutralized for Excel formula safety", withoutBom.contains(",'+Bonus Salary,"))
        assertTrue("Date should match dd/MM/yyyy", withoutBom.contains("27/11/2026,20:15,Expense,Food"))
        assertTrue("Summary row should include Total Income", withoutBom.contains(",,,Summary,Total Income,150000.00,150000.00,,,\r\n"))
        assertTrue("Summary row should include Total Expenses", withoutBom.contains(",,,Summary,Total Expenses,1250.50,-1250.50,,,\r\n"))
        assertTrue("Summary row should include Net Savings", withoutBom.contains(",,,Summary,Net Savings,148749.50,148749.50,,,\r\n"))
    }

    @Test
    fun `json backup and restore round trip preserves every field including extended settings`() {
        val originalSettings = AppSettings(
            themeMode = ThemeMode.DARK,
            themePalette = ThemePalette.SAPPHIRE,
            textColorTheme = TextColorTheme.HIGH_CONTRAST,
            dateFormat = DateFormatOption.DD_MMM_YYYY,
            firstDayOfWeek = FirstDayOfWeekOption.SUNDAY,
            biometricLockEnabled = true,
            lastBackupTimestampMillis = 1795800000000L,
            lowBalanceThresholdPaise = 500_000L,
            budgetWarningPercent = 75,
            warnOnInsufficientBalance = true,
            blockInsufficientBalance = true,
            defaultPaymentMethod = PaymentMethod.CREDIT_CARD,
            defaultTransactionType = TransactionType.INCOME,
            fontStyle = com.example.domain.model.FontStyleOption.INTER,
            fontSize = com.example.domain.model.FontSizeOption.LARGE,
            iconPack = com.example.domain.model.IconPackOption.SHARP,
            dataRetentionMonths = 12,
            autoArchiveEnabled = false,
            showDecimals = false,
            confirmBeforeDelete = false,
            dailyReminderEnabled = true,
            dailyReminderCount = 3,
            dailyReminderTimes = listOf("09:00", "14:30", "21:15")
        )
        val originalCategories = listOf(
            CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0),
            CategoryEntity(2L, "Freelancing", TransactionType.INCOME, "laptop", 0xFF2B6CB0, false, 1)
        )
        val originalTransactions = listOf(
            TransactionEntity(
                id = 101L,
                type = TransactionType.EXPENSE,
                amountPaise = 99_999_999_900L, // Max allowed amount
                categoryId = 1L,
                description = "Property deposit",
                timestampMillis = 1795800000000L,
                paymentMethod = PaymentMethod.BANK_TRANSFER,
                notes = "Exact paise check",
                tags = "home, savings",
                createdAtMillis = 1795800000000L,
                updatedAtMillis = 1795800001000L
            ),
            TransactionEntity(
                id = 102L,
                type = TransactionType.INCOME,
                amountPaise = 4_550_075L,
                categoryId = 2L,
                description = "App design invoice",
                timestampMillis = 1795800100000L,
                paymentMethod = PaymentMethod.UPI,
                notes = "",
                tags = "client",
                createdAtMillis = 1795800100000L,
                updatedAtMillis = 1795800100000L
            )
        )
        val originalBudgets = listOf(
            BudgetEntity(1L, 2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 5_000_000L),
            BudgetEntity(2L, 2026, 11, 1L, 1_500_000L)
        )

        val json = BackupManager.exportToJson(
            settings = originalSettings,
            categories = originalCategories,
            transactions = originalTransactions,
            budgets = originalBudgets,
            exportedAtMillis = 1795850000000L
        )

        val parsed = BackupManager.parseAndValidate(json)
        assertTrue("Valid backup should parse cleanly", parsed is BackupParseResult.Valid)
        val data = (parsed as BackupParseResult.Valid).data

        assertEquals(originalSettings.themeMode, data.settings.themeMode)
        assertEquals(originalSettings.themePalette, data.settings.themePalette)
        assertEquals(originalSettings.textColorTheme, data.settings.textColorTheme)
        assertEquals(originalSettings.dateFormat, data.settings.dateFormat)
        assertEquals(originalSettings.firstDayOfWeek, data.settings.firstDayOfWeek)
        assertEquals(originalSettings.biometricLockEnabled, data.settings.biometricLockEnabled)
        assertEquals(originalSettings.lowBalanceThresholdPaise, data.settings.lowBalanceThresholdPaise)
        assertEquals(originalSettings.budgetWarningPercent, data.settings.budgetWarningPercent)
        assertEquals(originalSettings.warnOnInsufficientBalance, data.settings.warnOnInsufficientBalance)
        assertEquals(originalSettings.blockInsufficientBalance, data.settings.blockInsufficientBalance)
        assertEquals(originalSettings.defaultPaymentMethod, data.settings.defaultPaymentMethod)
        assertEquals(originalSettings.defaultTransactionType, data.settings.defaultTransactionType)
        assertEquals(originalSettings.fontStyle, data.settings.fontStyle)
        assertEquals(originalSettings.fontSize, data.settings.fontSize)
        assertEquals(originalSettings.iconPack, data.settings.iconPack)
        assertEquals(originalSettings.dataRetentionMonths, data.settings.dataRetentionMonths)
        assertEquals(originalSettings.autoArchiveEnabled, data.settings.autoArchiveEnabled)
        assertEquals(originalSettings.showDecimals, data.settings.showDecimals)
        assertEquals(originalSettings.confirmBeforeDelete, data.settings.confirmBeforeDelete)
        assertEquals(originalSettings.dailyReminderEnabled, data.settings.dailyReminderEnabled)
        assertEquals(originalSettings.dailyReminderCount, data.settings.dailyReminderCount)
        assertEquals(originalSettings.dailyReminderTimes, data.settings.dailyReminderTimes)
        assertEquals(originalCategories, data.categories)
        assertEquals(originalTransactions, data.transactions)
        assertEquals(originalBudgets, data.budgets)
    }

    @Test
    fun `legacy v1 backup without new settings keys parses using safe defaults`() {
        val legacyJson = """
            {
              "appName": "SpendWise",
              "schemaVersion": 1,
              "exportedAtMillis": 1795850000000,
              "settings": {"themeMode": "SYSTEM", "dateFormat": "DD_MM_YYYY", "firstDayOfWeek": "MONDAY", "biometricLockEnabled": false},
              "categories": [{"id": 1, "name": "Food", "type": "EXPENSE", "iconKey": "restaurant", "colorArgb": 12345, "isDefault": true, "sortOrder": 0}],
              "transactions": [],
              "budgets": []
            }
        """.trimIndent()

        val res = BackupManager.parseAndValidate(legacyJson)
        assertTrue(res is BackupParseResult.Valid)
        val settings = (res as BackupParseResult.Valid).data.settings
        assertEquals(AppSettings.DEFAULT_LOW_BALANCE_THRESHOLD_PAISE, settings.lowBalanceThresholdPaise)
        assertEquals(AppSettings.DEFAULT_BUDGET_WARNING_PERCENT, settings.budgetWarningPercent)
        assertEquals(PaymentMethod.UPI, settings.defaultPaymentMethod)
        assertEquals(TransactionType.EXPENSE, settings.defaultTransactionType)
        assertTrue(settings.warnOnInsufficientBalance)
        assertFalse(settings.blockInsufficientBalance)
        assertTrue(settings.showDecimals)
        assertTrue(settings.confirmBeforeDelete)
        assertEquals(ThemePalette.EMERALD, settings.themePalette)
        assertEquals(TextColorTheme.DEFAULT, settings.textColorTheme)
        assertFalse(settings.dailyReminderEnabled)
        assertEquals(1, settings.dailyReminderCount)
        assertEquals(AppSettings.DEFAULT_REMINDER_TIMES, settings.dailyReminderTimes)
    }

    @Test
    fun `invalid backup files are rejected with clear errors`() {
        assertTrue(BackupManager.parseAndValidate("") is BackupParseResult.Invalid)
        assertTrue(BackupManager.parseAndValidate("{not valid json") is BackupParseResult.Invalid)
        assertTrue(
            BackupManager.parseAndValidate("""{"appName":"OtherApp","schemaVersion":1,"exportedAtMillis":1,"settings":{"themeMode":"LIGHT","dateFormat":"DD_MM_YYYY","firstDayOfWeek":"MONDAY"},"categories":[],"transactions":[],"budgets":[]}""")
                is BackupParseResult.Invalid
        )

        // Referential integrity failure: transaction points to missing categoryId 999
        val brokenRefJson = """
            {
              "appName": "SpendWise",
              "schemaVersion": 1,
              "exportedAtMillis": 1795850000000,
              "settings": {"themeMode": "SYSTEM", "dateFormat": "DD_MM_YYYY", "firstDayOfWeek": "MONDAY", "biometricLockEnabled": false},
              "categories": [{"id": 1, "name": "Food", "type": "EXPENSE", "iconKey": "restaurant", "colorArgb": 12345, "isDefault": true, "sortOrder": 0}],
              "transactions": [{"id": 1, "type": "EXPENSE", "amountPaise": 500, "categoryId": 999, "description": "Bad ref", "timestampMillis": 1795850000000, "paymentMethod": "UPI", "notes": "", "tags": "", "createdAtMillis": 1, "updatedAtMillis": 1}],
              "budgets": []
            }
        """.trimIndent()
        val res = BackupManager.parseAndValidate(brokenRefJson)
        assertTrue(res is BackupParseResult.Invalid)
        assertTrue((res as BackupParseResult.Invalid).reason.contains("missing category", ignoreCase = true))

        // Duplicate bank keys rejected
        val dupBankJson = """
            {
              "appName": "SpendWise",
              "schemaVersion": 2,
              "exportedAtMillis": 1795850000000,
              "settings": {"themeMode": "SYSTEM", "dateFormat": "DD_MM_YYYY", "firstDayOfWeek": "MONDAY", "biometricLockEnabled": false},
              "categories": [],
              "transactions": [],
              "budgets": [],
              "banks": [
                {"id": 1, "bankKey": "hdfc", "name": "HDFC Bank", "shortCode": "HDFC", "primaryColorArgb": 1, "secondaryColorArgb": 2},
                {"id": 2, "bankKey": "hdfc", "name": "HDFC Duplicate", "shortCode": "HDFC", "primaryColorArgb": 1, "secondaryColorArgb": 2}
              ]
            }
        """.trimIndent()
        assertTrue(BackupManager.parseAndValidate(dupBankJson) is BackupParseResult.Invalid)

        // Duplicate payment method names (case-insensitive) rejected
        val dupMethodJson = """
            {
              "appName": "SpendWise",
              "schemaVersion": 2,
              "exportedAtMillis": 1795850000000,
              "settings": {"themeMode": "SYSTEM", "dateFormat": "DD_MM_YYYY", "firstDayOfWeek": "MONDAY", "biometricLockEnabled": false},
              "categories": [],
              "transactions": [],
              "budgets": [],
              "paymentMethods": [
                {"id": 1, "name": "UPI", "iconKey": "qr_code", "baseMethod": "UPI"},
                {"id": 2, "name": "upi", "iconKey": "qr_code", "baseMethod": "UPI"}
              ]
            }
        """.trimIndent()
        assertTrue(BackupManager.parseAndValidate(dupMethodJson) is BackupParseResult.Invalid)

        // Orphan loanPayment pointing to missing loanId rejected
        val orphanLoanPaymentJson = """
            {
              "appName": "SpendWise",
              "schemaVersion": 2,
              "exportedAtMillis": 1795850000000,
              "settings": {"themeMode": "SYSTEM", "dateFormat": "DD_MM_YYYY", "firstDayOfWeek": "MONDAY", "biometricLockEnabled": false},
              "categories": [],
              "transactions": [],
              "budgets": [],
              "loans": [],
              "loanPayments": [
                {"id": 1, "modeId": 1, "loanId": 999, "amountPaise": 5000, "paymentDateMillis": 1795850000000}
              ]
            }
        """.trimIndent()
        assertTrue(BackupManager.parseAndValidate(orphanLoanPaymentJson) is BackupParseResult.Invalid)
    }

    @Test
    fun `v2 full backup round trip preserves banks, payment methods, modes, trash, stocks, loans, business, mode records, and zero budgets`() {
        val settings = AppSettings(
            themeMode = ThemeMode.DARK,
            biometricLockEnabled = true,
            transactionSoundsEnabled = false,
            actionSoundsEnabled = true,
            notificationSoundEnabled = true,
            customExpenseSoundUri = "content://sounds/expense.mp3",
            customIncomeSoundUri = "content://sounds/income.mp3",
            customNotificationSoundUri = "content://sounds/notify.mp3"
        )
        val categories = listOf(
            CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0, modeId = 0L),
            CategoryEntity(2L, "Side Hustle", TransactionType.INCOME, "work", 0xFF0F7B53, false, 1, modeId = 2L)
        )
        val modes = listOf(
            com.example.data.local.entity.AppModeEntity.defaultPersonal("{\"themePalette\":\"EMERALD\"}"),
            com.example.data.local.entity.AppModeEntity(
                id = 2L,
                name = "Biz Studio",
                kind = com.example.domain.model.AppModeKind.CUSTOM,
                iconKey = "store",
                colorArgb = 0xFF1E88E5,
                enableInvestments = true,
                settingsJson = "{\"businessName\":\"Vaishnav Mart\"}",
                isDefault = false,
                sortOrder = 1,
                modeType = com.example.domain.model.SpecializedModeType.BUSINESS.name
            )
        )
        val methods = listOf(
            com.example.data.local.entity.CustomPaymentMethodEntity(1L, "UPI", "qr_code", true, true, PaymentMethod.UPI, 0),
            com.example.data.local.entity.CustomPaymentMethodEntity(2L, "Sodexo Card", "credit_card", false, false, PaymentMethod.OTHER, 1)
        )
        val banks = listOf(
            com.example.data.local.entity.UserBankEntity(1L, "icici", "ICICI Bank", "ICICI", 0xFFB02A30, 0xFFF37021, "Private", "monogram", false, true, 0),
            com.example.data.local.entity.UserBankEntity(2L, "custom_coop", "My Co-op Bank", "MCB", 0xFF2255AA, 0xFF55AAEE, "Custom", "monogram", true, true, 1)
        )
        val txs = listOf(
            TransactionEntity(
                id = 10L,
                type = TransactionType.EXPENSE,
                amountPaise = 25_000L,
                categoryId = 1L,
                description = "Lunch",
                timestampMillis = 1795850000000L,
                paymentMethod = PaymentMethod.OTHER,
                modeId = 2L,
                paymentMethodName = "Sodexo Card",
                bankName = "My Co-op Bank",
                bankKey = "custom_coop",
                isDeleted = true,
                deletedAtMillis = 1795850999000L,
                title = "Team Lunch"
            )
        )
        // Multi-mode same-month budget + 0L limit budget (after deficit carryover)
        val budgets = listOf(
            BudgetEntity(1L, 2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 0L, modeId = 1L),
            BudgetEntity(2L, 2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 5_000_000L, modeId = 2L)
        )
        val stocks = listOf(
            com.example.data.local.entity.StockEntryEntity(id = 1L, modeId = 2L, symbol = "TCS", companyName = "TCS Ltd", quantity = 2.0, buyPricePaise = 380_000L, investedAmountPaise = 760_000L)
        )
        val loans = listOf(
            com.example.data.local.entity.LoanEntity(id = 5L, modeId = 2L, name = "Car Loan", principalPaise = 50_000_000L, annualInterestRatePercent = 9.0, tenureMonths = 60, startDateMillis = 1795800000000L)
        )
        val loanPayments = listOf(
            com.example.data.local.entity.LoanPaymentEntity(id = 6L, modeId = 2L, loanId = 5L, amountPaise = 1_000_000L, paymentDateMillis = 1795850000000L)
        )
        val bizEntries = listOf(
            com.example.data.local.entity.BusinessEntryEntity(id = 7L, modeId = 2L, title = "Inv #1", totalAmountPaise = 118_000L, baseAmountPaise = 100_000L, gstAmountPaise = 18_000L, gstRatePercent = 18.0, dateMillis = 1795850000000L)
        )
        val modeRecords = listOf(
            com.example.data.local.entity.ModeRecordEntity(id = 8L, modeId = 2L, recordType = "GOAL", title = "Emergency Fund", amountPaise = 10_000_000L)
        )
        val carryover = setOf("1:2026-10", "2:2026-11")

        val json = BackupManager.exportToJson(
            settings = settings,
            categories = categories,
            transactions = txs,
            budgets = budgets,
            exportedAtMillis = 1795851000000L,
            activeModeId = 2L,
            handledCarryoverMonths = carryover,
            appModes = modes,
            paymentMethods = methods,
            banks = banks,
            stockEntries = stocks,
            loans = loans,
            loanPayments = loanPayments,
            businessEntries = bizEntries,
            modeRecords = modeRecords
        )

        val result = BackupManager.parseAndValidate(json)
        assertTrue("Full v2 backup must parse cleanly", result is BackupParseResult.Valid)
        val data = (result as BackupParseResult.Valid).data
        assertTrue(data.isFullSchemaBackup)
        assertEquals(2L, data.activeModeId)
        assertEquals(carryover, data.handledCarryoverMonths)
        assertEquals(modes, data.appModes)
        assertEquals(methods, data.paymentMethods)
        assertEquals(banks, data.banks)
        assertEquals(txs, data.transactions)
        assertEquals(budgets, data.budgets)
        assertEquals(stocks, data.stockEntries)
        assertEquals(loans, data.loans)
        assertEquals(loanPayments, data.loanPayments)
        assertEquals(bizEntries, data.businessEntries)
        assertEquals(modeRecords, data.modeRecords)
        assertEquals(settings.customExpenseSoundUri, data.settings.customExpenseSoundUri)
        assertEquals(settings.customIncomeSoundUri, data.settings.customIncomeSoundUri)
        assertEquals(settings.customNotificationSoundUri, data.settings.customNotificationSoundUri)
        assertEquals(settings.biometricLockEnabled, data.settings.biometricLockEnabled)
        assertFalse(data.settings.transactionSoundsEnabled)
    }
}
