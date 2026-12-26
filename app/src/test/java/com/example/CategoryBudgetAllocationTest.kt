package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.domain.analytics.AnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryBudgetAllocationTest {

    @Test
    fun `under budget allocation reports positive remaining to allocate`() {
        val monthly = 500_000L // ₹5,000
        val existing = listOf(
            BudgetEntity(1L, 2026, 12, 10L, 100_000L), // Food ₹1,000
            BudgetEntity(2L, 2026, 12, 20L, 300_000L)  // Transport ₹3,000
        )

        val summary = AnalyticsCalculator.calculateCategoryAllocation(monthly, existing)
        assertEquals(500_000L, summary.monthlyBudgetPaise)
        assertEquals(400_000L, summary.totalAllocatedPaise)
        assertEquals(100_000L, summary.unallocatedPaise)
        assertFalse(summary.isOverAllocated)
        assertEquals(0L, summary.overByPaise)
    }

    @Test
    fun `exact budget allocation reports zero remaining`() {
        val monthly = 500_000L // ₹5,000
        val existing = listOf(
            BudgetEntity(1L, 2026, 12, 10L, 200_000L), // Food ₹2,000
            BudgetEntity(2L, 2026, 12, 20L, 300_000L)  // Transport ₹3,000
        )

        val summary = AnalyticsCalculator.calculateCategoryAllocation(monthly, existing)
        assertEquals(500_000L, summary.monthlyBudgetPaise)
        assertEquals(500_000L, summary.totalAllocatedPaise)
        assertEquals(0L, summary.unallocatedPaise)
        assertFalse(summary.isOverAllocated)
        assertEquals(0L, summary.overByPaise)
    }

    @Test
    fun `updating category budget beyond monthly budget detects exact overage and preserves base monthly budget`() {
        val monthly = 500_000L // ₹5,000
        val existing = listOf(
            BudgetEntity(1L, 2026, 12, 10L, 100_000L), // Food ₹1,000
            BudgetEntity(2L, 2026, 12, 20L, 300_000L)  // Transport ₹3,000
        )

        // User adds another ₹2,000 to Food (updating Food from ₹1,000 -> ₹3,000)
        val projected = AnalyticsCalculator.calculateCategoryAllocation(
            monthlyBudgetPaise = monthly,
            categoryBudgets = existing,
            pendingCategoryId = 10L,
            pendingLimitPaise = 300_000L
        )
        assertEquals(500_000L, projected.monthlyBudgetPaise)
        assertEquals(600_000L, projected.totalAllocatedPaise)
        assertEquals(-100_000L, projected.unallocatedPaise)
        assertTrue(projected.isOverAllocated)
        assertEquals(100_000L, projected.overByPaise)
    }

    @Test
    fun `adding new category budget beyond monthly budget detects overage`() {
        val monthly = 500_000L // ₹5,000
        val existing = listOf(
            BudgetEntity(1L, 2026, 12, 10L, 100_000L), // Food ₹1,000
            BudgetEntity(2L, 2026, 12, 20L, 300_000L)  // Transport ₹3,000
        )

        val projected = AnalyticsCalculator.calculateCategoryAllocation(
            monthlyBudgetPaise = monthly,
            categoryBudgets = existing,
            pendingCategoryId = 30L, // Shopping ₹2,000
            pendingLimitPaise = 200_000L
        )
        assertEquals(500_000L, projected.monthlyBudgetPaise)
        assertEquals(600_000L, projected.totalAllocatedPaise)
        assertEquals(-100_000L, projected.unallocatedPaise)
        assertTrue(projected.isOverAllocated)
        assertEquals(100_000L, projected.overByPaise)
    }

    @Test
    fun `overall budget sentinel row is ignored in category allocation sum`() {
        val monthly = 500_000L
        val mixed = listOf(
            BudgetEntity(99L, 2026, 12, BudgetEntity.OVERALL_CATEGORY_ID, 500_000L),
            BudgetEntity(1L, 2026, 12, 10L, 100_000L),
            BudgetEntity(2L, 2026, 12, 20L, 300_000L)
        )

        val summary = AnalyticsCalculator.calculateCategoryAllocation(monthly, mixed)
        assertEquals(400_000L, summary.totalAllocatedPaise)
        assertEquals(100_000L, summary.unallocatedPaise)
    }
}
