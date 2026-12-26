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
    }
}
