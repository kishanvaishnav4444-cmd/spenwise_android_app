package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.IndianBanksCatalog
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SpendWiseEnhancementsV2Test {

    private val zone = ZoneId.of("Asia/Kolkata")

    private fun tx(
        id: Long,
        amountPaise: Long,
        date: LocalDate,
        type: TransactionType = TransactionType.EXPENSE,
        categoryId: Long = 1L,
        paymentMethod: PaymentMethod = PaymentMethod.UPI,
        paymentMethodName: String = "UPI",
        bankName: String = "",
        bankKey: String = "",
        description: String = "Item $id",
        isDeleted: Boolean = false
    ): TransactionEntity = TransactionEntity(
        id = id,
        amountPaise = amountPaise,
        type = type,
        categoryId = categoryId,
        timestampMillis = date.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
        description = description,
        paymentMethod = paymentMethod,
        paymentMethodName = paymentMethodName,
        bankName = bankName,
        bankKey = bankKey,
        isDeleted = isDeleted
    )

    @Test
    fun indianBanksCatalog_hasUniqueKeysAndExpectedDefaults() {
        val all = IndianBanksCatalog.ALL
        assertTrue(all.size >= 40)
        assertEquals(all.size, all.map { it.bankKey }.toSet().size)
        assertTrue(all.all { it.name.isNotBlank() && it.shortCode.isNotBlank() })

        val defaults = all.filter { it.isDefaultEnabled }.map { it.bankKey }.toSet()
        assertEquals(setOf("icici", "bob", "sbi"), defaults)
    }

    @Test
    fun filterAndSort_supportsPaymentMethodNameBankKeyAndSearch() {
        val day = LocalDate.of(2025, 3, 10)
        val txs = listOf(
            tx(1, 50000, day, paymentMethod = PaymentMethod.UPI, paymentMethodName = "UPI", bankName = "ICICI Bank", bankKey = "icici"),
            tx(2, 20000, day, paymentMethod = PaymentMethod.CASH, paymentMethodName = "Cash"),
            tx(3, 80000, day, paymentMethod = PaymentMethod.BANK_TRANSFER, paymentMethodName = "IMPS", bankName = "State Bank of India", bankKey = "sbi")
        )

        val byMethod = AnalyticsCalculator.filterAndSortTransactions(
            txs,
            TransactionFilter(paymentMethodName = "IMPS"),
            zone
        )
        assertEquals(listOf(3L), byMethod.map { it.id })

        val byBank = AnalyticsCalculator.filterAndSortTransactions(
            txs,
            TransactionFilter(bankKey = "icici"),
            zone
        )
        assertEquals(listOf(1L), byBank.map { it.id })

        val byBankSearch = AnalyticsCalculator.filterAndSortTransactions(
            txs,
            TransactionFilter(searchQuery = "state bank"),
            zone
        )
        assertEquals(listOf(3L), byBankSearch.map { it.id })

        val dateOnlyFilter = TransactionFilter(startDateMillis = 1L, endDateExclusiveMillis = 999999L)
        assertFalse(dateOnlyFilter.hasNonDateFilters)
        assertTrue(dateOnlyFilter.copy(bankKey = "sbi").hasNonDateFilters)
        assertTrue(dateOnlyFilter.copy(paymentMethodName = "UPI").hasNonDateFilters)
    }

    @Test
    fun transactionEntity_displayPaymentHelpersWork() {
        val upiWithBank = tx(
            1,
            10000,
            LocalDate.of(2025, 3, 10),
            paymentMethod = PaymentMethod.UPI,
            paymentMethodName = "UPI",
            bankName = "Bank of Baroda",
            bankKey = "bob"
        )
        assertEquals("UPI", upiWithBank.displayPaymentMethodLabel)
        assertEquals("UPI (Bank of Baroda)", upiWithBank.displayPaymentWithBank)

        val cashTx = tx(
            2,
            10000,
            LocalDate.of(2025, 3, 10),
            paymentMethod = PaymentMethod.CASH,
            paymentMethodName = "Cash"
        )
        assertEquals("Cash", cashTx.displayPaymentWithBank)
    }

    @Test
    fun transactionEntity_displayTitleAndSearchPreferTitleWithFallback() {
        val day = LocalDate.of(2025, 3, 10)
        val titled = tx(1, 25000, day, description = "Detailed order notes from Swiggy").copy(title = "Dinner")
        val legacy = tx(2, 15000, day, description = "Old grocery run")

        assertEquals("Dinner", titled.displayTitle)
        assertEquals("Old grocery run", legacy.displayTitle)

        val searchByTitle = AnalyticsCalculator.filterAndSortTransactions(
            listOf(titled, legacy),
            TransactionFilter(searchQuery = "dinner"),
            zone
        )
        assertEquals(listOf(1L), searchByTitle.map { it.id })

        val searchByDesc = AnalyticsCalculator.filterAndSortTransactions(
            listOf(titled, legacy),
            TransactionFilter(searchQuery = "swiggy"),
            zone
        )
        assertEquals(listOf(1L), searchByDesc.map { it.id })
    }

    @Test
    fun computeAnalytics_buildsDayOfWeekAndCumulativeBudgetSeries() {
        val cat = CategoryEntity(id = 1L, name = "Food", type = TransactionType.EXPENSE, iconKey = "restaurant", colorArgb = 0xFF00AA00)
        val anchor = LocalDate.of(2025, 4, 15) // April 2025 has 30 days
        val monday = LocalDate.of(2025, 4, 7)
        val saturday = LocalDate.of(2025, 4, 12)
        val txs = listOf(
            tx(1, 30000, monday),
            tx(2, 70000, saturday)
        )
        val budget = BudgetEntity(
            id = 1L,
            year = 2025,
            month = 4,
            categoryId = BudgetEntity.OVERALL_CATEGORY_ID,
            limitPaise = 300000 // ₹3,000 for 30 days => ₹100/day linear pace
        )

        val snapshot = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = mapOf(1L to cat),
            periodType = PeriodType.MONTH,
            anchorDate = anchor,
            firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
            zoneId = zone,
            today = LocalDate.of(2025, 4, 15),
            budgets = listOf(budget)
        )

        assertEquals(7, snapshot.dayOfWeekBreakdown.size)
        val monPoint = snapshot.dayOfWeekBreakdown.first { it.dayOfWeekValue == 1 }
        val satPoint = snapshot.dayOfWeekBreakdown.first { it.dayOfWeekValue == 6 }
        assertEquals(30000L, monPoint.totalPaise)
        assertFalse(monPoint.isWeekend)
        assertEquals(70000L, satPoint.totalPaise)
        assertTrue(satPoint.isWeekend)

        assertTrue(snapshot.cumulativeSeries.isNotEmpty())
        val lastCum = snapshot.cumulativeSeries.last()
        assertEquals(100000L, lastCum.cumulativeSpentPaise)
        assertNotNull(lastCum.targetPacePaise)
        assertEquals(300000L, lastCum.budgetTotalPaise)
    }
}
