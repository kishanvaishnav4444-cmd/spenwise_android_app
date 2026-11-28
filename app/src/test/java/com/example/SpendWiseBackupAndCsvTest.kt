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
import com.example.domain.model.ThemeMode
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
    fun `csv export outputs utf8 bom, plain numeric inr amounts, and properly escapes commas and quotes`() {
        val food = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
        val salary = CategoryEntity(2L, "Salary", TransactionType.INCOME, "account_balance_wallet", 0xFF0F7B53, true, 0)

        val txs = listOf(
            TransactionEntity(
                id = 10L,
                type = TransactionType.EXPENSE,
                amountPaise = 125_050L, // ₹1,250.50 -> must export as plain 1250.50
                categoryId = 1L,
                description = "Dinner, \"Spicy\" Grill",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 27), LocalTime.of(20, 15), istZone),
                paymentMethod = PaymentMethod.UPI,
                notes = "Split with Ravi\nPaid via GPay",
                tags = "dinner, friends"
            ),
            TransactionEntity(
                id = 11L,
                type = TransactionType.INCOME,
                amountPaise = 15_000_000L, // ₹1,50,000.00 -> must export as plain 150000.00
                categoryId = 2L,
                description = "November Salary",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 1), LocalTime.of(9, 30), istZone),
                paymentMethod = PaymentMethod.BANK_TRANSFER
            )
        )

        val csv = CsvExporter.generateCsv(
            transactions = txs,
            categoriesById = mapOf(1L to food, 2L to salary),
            dateFormat = DateFormatOption.DD_MM_YYYY,
            zoneId = istZone,
            includeBom = true
        )

        assertTrue("CSV must start with UTF-8 BOM for Excel", csv.startsWith("\uFEFF"))
        val withoutBom = csv.removePrefix("\uFEFF")
        assertTrue(withoutBom.startsWith("Date,Time,Type,Category,Description,Amount (INR),Payment Method,Tags,Notes\r\n"))
        assertTrue("Amount must be plain number without ₹ or commas", withoutBom.contains(",1250.50,UPI,"))
        assertTrue("Large amount must be plain number without commas", withoutBom.contains(",150000.00,Bank transfer,"))
        assertFalse("Amount column should not include rupee symbol", withoutBom.contains("₹1250"))
        assertTrue("Commas and quotes must be RFC-4180 escaped", withoutBom.contains("\"Dinner, \"\"Spicy\"\" Grill\""))
        assertTrue("Date should match dd/MM/yyyy", withoutBom.contains("27/11/2026,20:15,Expense,Food"))
    }

    @Test
    fun `json backup and restore round trip preserves every field accurately`() {
        val originalSettings = AppSettings(
            themeMode = ThemeMode.DARK,
            dateFormat = DateFormatOption.DD_MMM_YYYY,
            firstDayOfWeek = FirstDayOfWeekOption.SUNDAY,
            biometricLockEnabled = true,
            lastBackupTimestampMillis = 1795800000000L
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
        assertEquals(originalSettings.dateFormat, data.settings.dateFormat)
        assertEquals(originalSettings.firstDayOfWeek, data.settings.firstDayOfWeek)
        assertEquals(originalCategories, data.categories)
        assertEquals(originalTransactions, data.transactions)
        assertEquals(originalBudgets, data.budgets)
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
