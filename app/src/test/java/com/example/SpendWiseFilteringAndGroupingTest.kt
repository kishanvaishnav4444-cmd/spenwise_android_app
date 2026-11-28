package com.example

import com.example.data.local.DefaultCategories
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionSortOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SpendWiseFilteringAndGroupingTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun tx(
        id: Long,
        type: TransactionType,
        paise: Long,
        categoryId: Long,
        date: LocalDate,
        time: LocalTime,
        method: PaymentMethod = PaymentMethod.UPI,
        desc: String = "",
        notes: String = "",
        tags: String = ""
    ) = TransactionEntity(
        id = id,
        type = type,
        amountPaise = paise,
        categoryId = categoryId,
        description = desc,
        timestampMillis = DateUtils.toEpochMillis(date, time, istZone),
        paymentMethod = method,
        notes = notes,
        tags = tags
    )

    @Test
    fun `default categories match exact Indian expense and income sets`() {
        val defaults = DefaultCategories.list()
        val expenseNames = defaults.filter { it.type == TransactionType.EXPENSE }.map { it.name }
        val incomeNames = defaults.filter { it.type == TransactionType.INCOME }.map { it.name }

        assertEquals(
            listOf(
                "Food", "Groceries", "Transportation", "Shopping", "Entertainment",
                "Healthcare", "Education", "Bills", "Rent", "Travel",
                "Personal care", "Subscriptions", "Other"
            ),
            expenseNames
        )
        assertEquals(
            listOf(
                "Salary", "Business", "Freelancing", "Investment returns",
                "Interest", "Gift", "Other"
            ),
            incomeNames
        )
    }

    @Test
    fun `search, multi-criteria filtering, sorting, and local timezone date grouping work accurately`() {
        val day1 = LocalDate.of(2026, 11, 25)
        val day2 = LocalDate.of(2026, 11, 26)
        val txs = listOf(
            tx(1, TransactionType.EXPENSE, 45_000L, 1L, day1, LocalTime.of(9, 0), PaymentMethod.UPI, "Chai & Poha", "Office canteen"),
            tx(2, TransactionType.EXPENSE, 250_000L, 2L, day1, LocalTime.of(23, 30), PaymentMethod.CREDIT_CARD, "BigBasket", "Weekly vegetables"),
            tx(3, TransactionType.INCOME, 5_000_000L, 14L, day2, LocalTime.of(10, 0), PaymentMethod.BANK_TRANSFER, "Freelance milestone", "Client UPI/NEFT"),
            tx(4, TransactionType.EXPENSE, 120_000L, 1L, day2, LocalTime.of(21, 0), PaymentMethod.CASH, "Dinner", "Family treat")
        )

        // Search in notes
        val notesMatch = AnalyticsCalculator.filterAndSortTransactions(
            txs,
            TransactionFilter(searchQuery = "vegetables"),
            istZone
        )
        assertEquals(listOf(2L), notesMatch.map { it.id })

        // Filter by type + min/max amount + payment method
        val filtered = AnalyticsCalculator.filterAndSortTransactions(
            txs,
            TransactionFilter(
                type = TransactionType.EXPENSE,
                minAmountPaise = 100_000L,
                maxAmountPaise = 300_000L,
                sortOption = TransactionSortOption.AMOUNT_DESC
            ),
            istZone
        )
        assertEquals(listOf(2L, 4L), filtered.map { it.id })

        // Group by local date (23:30 IST stays on Nov 25, NOT shifted to UTC next day!)
        val sortedNewest = AnalyticsCalculator.filterAndSortTransactions(txs, TransactionFilter(), istZone)
        val groups = AnalyticsCalculator.groupTransactionsByDate(sortedNewest, TransactionSortOption.DATE_DESC, istZone, day2)
        assertEquals(2, groups.size)
        assertEquals(day2, groups[0].date)
        assertEquals(120_000L, groups[0].dayExpensePaise)
        assertEquals(5_000_000L, groups[0].dayIncomePaise)
        assertTrue(groups[0].headerLabel.startsWith("Today"))

        assertEquals(day1, groups[1].date)
        assertEquals(295_000L, groups[1].dayExpensePaise)
        assertEquals(0L, groups[1].dayIncomePaise)
        assertTrue(groups[1].headerLabel.startsWith("Yesterday"))
    }
}
