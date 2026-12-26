package com.example

import com.example.data.export.MonthlyArchiveManager
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.FontSizeOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.YearMonth

class MonthlyArchiveAndSearchTest {

    @get:Rule
    val tempDir = TemporaryFolder()

    @Test
    fun `search query finds custom bank transaction across months even when month range is set`() {
        val cat = CategoryEntity(1L, "Bills", TransactionType.EXPENSE, "receipt", 0xFF1557A0, true, 0)
        val lastMonthDate = LocalDate.now().minusMonths(1).withDayOfMonth(10)
        val thisMonthStart = DateUtils.startOfDayMillis(YearMonth.now().atDay(1))
        val thisMonthEnd = DateUtils.endOfDayExclusiveMillis(YearMonth.now().atEndOfMonth())

        val oldCustomBankTx = TransactionEntity(
            id = 42L,
            type = TransactionType.EXPENSE,
            amountPaise = 125_000L,
            categoryId = 1L,
            title = "Fiber Internet",
            description = "Monthly broadband",
            timestampMillis = DateUtils.startOfDayMillis(lastMonthDate),
            paymentMethod = PaymentMethod.UPI,
            paymentMethodName = "UPI",
            bankKey = "custom_aurora_coop",
            bankName = "Aurora Co-op Bank"
        )

        val filter = TransactionFilter(
            searchQuery = "aurora",
            startDateMillis = thisMonthStart,
            endDateExclusiveMillis = thisMonthEnd
        )
        val results = AnalyticsCalculator.filterAndSortTransactions(
            transactions = listOf(oldCustomBankTx),
            filter = filter
        )
        assertEquals(1, results.size)
        assertEquals(42L, results.first().id)

        val filterByKey = filter.copy(searchQuery = "custom_aurora_coop")
        val byKey = AnalyticsCalculator.filterAndSortTransactions(
            transactions = listOf(oldCustomBankTx),
            filter = filterByKey
        )
        assertEquals(1, byKey.size)
    }

    @Test
    fun `monthly archive writes reads builds summary and restores entities cleanly`() {
        val manager = MonthlyArchiveManager(tempDir.root)
        val ym = YearMonth.of(2025, 10)
        val cat = CategoryEntity(5L, "Groceries", TransactionType.EXPENSE, "shopping_cart", 0xFF0B5D46, true, 0)
        val tx = TransactionEntity(
            id = 9L,
            modeId = 1L,
            type = TransactionType.EXPENSE,
            amountPaise = 45_000L,
            categoryId = 5L,
            title = "Market run",
            description = "Fresh vegetables",
            timestampMillis = DateUtils.startOfDayMillis(ym.atDay(12)),
            paymentMethod = PaymentMethod.UPI,
            paymentMethodName = "UPI",
            bankKey = "sbi",
            bankName = "State Bank of India"
        )
        val bdg = BudgetEntity(1L, 2025, 10, 5L, 200_000L, modeId = 1L)

        val file = manager.writeArchive(
            modeId = 1L,
            ym = ym,
            transactions = listOf(tx),
            budgets = listOf(bdg),
            categoriesById = mapOf(5L to cat)
        )
        assertTrue(file.exists())

        val payload = manager.readArchive(1L, ym)
        assertNotNull(payload)
        assertEquals(1, payload!!.transactionCount)
        assertEquals(45_000L, payload.totalExpensePaise)

        val (restoredTxs, restoredBdgs) = manager.restoreToEntities(payload, 1L, listOf(cat))
        assertEquals(1, restoredTxs.size)
        assertEquals("Market run", restoredTxs.first().title)
        assertEquals("sbi", restoredTxs.first().bankKey)
        assertEquals(1, restoredBdgs.size)
        assertEquals(200_000L, restoredBdgs.first().limitPaise)

        val summaries = manager.buildSummaries(1L, emptyList())
        assertEquals(1, summaries.size)
        assertTrue(summaries.first().hasArchiveFile)
        assertEquals(1, summaries.first().archivedTxCount)

        assertTrue(manager.deleteArchive(1L, ym))
        assertFalse(file.exists())
    }

    @Test
    fun `theme palettes include metallic and amoled options and font sizes scale monotonically`() {
        assertTrue(ThemePalette.entries.any { it.isMetallic })
        assertTrue(ThemePalette.entries.any { it.isAmoled })

        assertTrue(FontSizeOption.SMALL.scaleFactor < FontSizeOption.NORMAL.scaleFactor)
        assertTrue(FontSizeOption.NORMAL.scaleFactor < FontSizeOption.LARGE.scaleFactor)
        assertTrue(FontSizeOption.LARGE.scaleFactor < FontSizeOption.EXTRA_LARGE.scaleFactor)
    }

    @Test
    fun `selecting previous month date range returns only that month transactions`() {
        val prevYm = YearMonth.now().minusMonths(1)
        val currYm = YearMonth.now()
        val prevTx = TransactionEntity(
            id = 1L,
            type = TransactionType.EXPENSE,
            amountPaise = 50_000L,
            categoryId = 1L,
            title = "Prev Month Lunch",
            description = "Team cafe",
            timestampMillis = DateUtils.startOfDayMillis(prevYm.atDay(14)),
            paymentMethod = PaymentMethod.UPI
        )
        val currTx = TransactionEntity(
            id = 2L,
            type = TransactionType.EXPENSE,
            amountPaise = 80_000L,
            categoryId = 1L,
            title = "Current Month Dinner",
            description = "Family meal",
            timestampMillis = DateUtils.startOfDayMillis(currYm.atDay(5)),
            paymentMethod = PaymentMethod.CASH
        )
        val prevRangeFilter = TransactionFilter(
            startDateMillis = DateUtils.startOfDayMillis(prevYm.atDay(1)),
            endDateExclusiveMillis = DateUtils.endOfDayExclusiveMillis(prevYm.atEndOfMonth())
        )
        val filtered = AnalyticsCalculator.filterAndSortTransactions(
            transactions = listOf(prevTx, currTx),
            filter = prevRangeFilter
        )
        assertEquals(1, filtered.size)
        assertEquals(1L, filtered.first().id)

        val monthYearFilter = TransactionFilter(
            selectedMonth = prevYm.monthValue,
            selectedYear = prevYm.year
        )
        val filteredByMonthYear = AnalyticsCalculator.filterAndSortTransactions(
            transactions = listOf(prevTx, currTx),
            filter = monthYearFilter
        )
        assertEquals(1, filteredByMonthYear.size)
        assertEquals(1L, filteredByMonthYear.first().id)
    }

    @Test
    fun `icon packs include distinct minimal and duotone styles`() {
        val names = com.example.domain.model.IconPackOption.entries.map { it.name }.toSet()
        assertTrue(names.contains("ROUNDED"))
        assertTrue(names.contains("OUTLINED"))
        assertTrue(names.contains("SHARP"))
        assertTrue(names.contains("FILLED"))
        assertTrue(names.contains("MINIMAL"))
        assertTrue(names.contains("DUOTONE"))
        assertEquals(6, names.size)
    }
}
