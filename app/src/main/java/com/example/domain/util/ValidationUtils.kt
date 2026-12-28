package com.example.domain.util

import com.example.domain.model.TransactionType
import java.time.LocalDate

object ValidationUtils {
    const val MAX_TITLE_LENGTH = 80
    const val MAX_DESCRIPTION_LENGTH = 200
    const val MAX_NOTES_LENGTH = 1000
    const val MAX_CATEGORY_NAME_LENGTH = 40
    const val MAX_TAG_LENGTH = 25
    const val MAX_TAGS_COUNT = 10
    const val MAX_AMOUNT_PAISE = MoneyFormatter.MAX_AMOUNT_PAISE

    data class TransactionValidationResult(
        val amountError: String? = null,
        val categoryError: String? = null,
        val titleError: String? = null,
        val descriptionError: String? = null,
        val notesError: String? = null,
        val balanceError: String? = null,
        val balanceWarning: String? = null
    ) {
        val isValid: Boolean
            get() = amountError == null &&
                categoryError == null &&
                titleError == null &&
                descriptionError == null &&
                notesError == null &&
                balanceError == null
    }

    fun validateTransaction(
        amountPaise: Long?,
        categoryId: Long?,
        description: String,
        notes: String,
        type: TransactionType = TransactionType.EXPENSE,
        title: String = "",
        availableBalanceBeforeTxPaise: Long? = null,
        lowBalanceThresholdPaise: Long = 0L,
        warnOnInsufficientBalance: Boolean = false,
        blockInsufficientBalance: Boolean = false,
        fundLabel: String = "available balance"
    ): TransactionValidationResult {
        val amountErr = when {
            amountPaise == null || amountPaise <= 0L ->
                "Amount must be greater than ₹0"
            amountPaise > MAX_AMOUNT_PAISE ->
                "Amount cannot exceed ₹99,99,99,999"
            else -> null
        }

        val categoryErr = if (categoryId == null || categoryId <= 0L) {
            "Please select a category"
        } else {
            null
        }

        val titleErr = if (title.length > MAX_TITLE_LENGTH) {
            "Title must be at most $MAX_TITLE_LENGTH characters"
        } else {
            null
        }

        val descErr = if (description.length > MAX_DESCRIPTION_LENGTH) {
            "Description must be at most $MAX_DESCRIPTION_LENGTH characters"
        } else {
            null
        }

        val notesErr = if (notes.length > MAX_NOTES_LENGTH) {
            "Notes must be at most $MAX_NOTES_LENGTH characters"
        } else {
            null
        }

        var balError: String? = null
        var balWarning: String? = null

        if (amountErr == null && amountPaise != null && type == TransactionType.EXPENSE && availableBalanceBeforeTxPaise != null) {
            val projectedBalance = availableBalanceBeforeTxPaise - amountPaise
            val isBudgetBasis = fundLabel.contains("budget", ignoreCase = true)
            if (projectedBalance < 0L) {
                val shortfall = MoneyFormatter.formatInr(-projectedBalance)
                val avail = MoneyFormatter.formatInr(availableBalanceBeforeTxPaise.coerceAtLeast(0L))
                if (blockInsufficientBalance) {
                    balError = if (isBudgetBasis) {
                        "Exceeds $fundLabel ($avail left; over by $shortfall). Update your budget in Budgets, add income, or turn off strict check in Settings."
                    } else {
                        "Insufficient balance ($avail available; short by $shortfall). Add income first or turn off strict balance check in Settings."
                    }
                } else if (warnOnInsufficientBalance) {
                    balWarning = if (isBudgetBasis) {
                        "Over monthly budget: This expense exceeds your $fundLabel ($avail) by $shortfall."
                    } else {
                        "Insufficient money: This expense exceeds your $fundLabel ($avail) by $shortfall."
                    }
                }
            } else if (lowBalanceThresholdPaise > 0L && projectedBalance <= lowBalanceThresholdPaise && warnOnInsufficientBalance) {
                val afterText = MoneyFormatter.formatInr(projectedBalance)
                val threshText = MoneyFormatter.formatInr(lowBalanceThresholdPaise, trimZeroPaise = true)
                balWarning = if (isBudgetBasis) {
                    "Low money alert: Remaining monthly budget will drop to $afterText (at or below your $threshText threshold)."
                } else {
                    "Low money alert: Balance will drop to $afterText (at or below your $threshText threshold)."
                }
            }
        }

        return TransactionValidationResult(
            amountError = amountErr,
            categoryError = categoryErr,
            titleError = titleErr,
            descriptionError = descErr,
            notesError = notesErr,
            balanceError = balError,
            balanceWarning = balWarning
        )
    }

    /**
     * Determines whether an expense should be checked against the monthly budget.
     * - Always true for newly created expenses.
     * - On update, true only when changing INCOME to EXPENSE or increasing an EXPENSE amount.
     */
    fun shouldCheckExpenseBudget(
        newType: TransactionType,
        newAmountPaise: Long?,
        existingType: TransactionType? = null,
        existingAmountPaise: Long? = null
    ): Boolean {
        if (newType != TransactionType.EXPENSE || newAmountPaise == null || newAmountPaise <= 0L) {
            return false
        }
        if (existingType == null || existingAmountPaise == null) {
            return true
        }
        return if (existingType != TransactionType.EXPENSE) {
            true
        } else {
            newAmountPaise > existingAmountPaise
        }
    }

    fun validateBudgetLimit(limitPaise: Long?): String? = when {
        limitPaise == null || limitPaise <= 0L -> "Budget must be greater than ₹0"
        limitPaise > MAX_AMOUNT_PAISE -> "Budget cannot exceed ₹99,99,99,999"
        else -> null
    }

    fun validateLowBalanceThreshold(paise: Long?): String? = when {
        paise == null || paise < 0L -> "Enter ₹0 or a valid amount"
        paise > MAX_AMOUNT_PAISE -> "Threshold cannot exceed ₹99,99,99,999"
        else -> null
    }

    fun validateAmountRange(minPaise: Long?, maxPaise: Long?): String? =
        if (minPaise != null && maxPaise != null && minPaise > maxPaise) {
            "Minimum amount cannot exceed maximum amount"
        } else {
            null
        }

    fun validateDateRange(startDate: LocalDate?, endDate: LocalDate?): String? =
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            "Start date cannot be after end date"
        } else {
            null
        }

    fun validateTag(rawTag: String, existingTags: List<String>): String? {
        val cleaned = rawTag.trim()
        return when {
            cleaned.isEmpty() -> "Enter a tag name"
            cleaned.length > MAX_TAG_LENGTH -> "Tag cannot exceed $MAX_TAG_LENGTH characters"
            existingTags.size >= MAX_TAGS_COUNT -> "You can add up to $MAX_TAGS_COUNT tags"
            existingTags.any { it.equals(cleaned, ignoreCase = true) } -> "Tag already added"
            else -> null
        }
    }

    fun validateCategoryName(name: String, existingNames: Set<String>): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Category name is required"
            trimmed.length > MAX_CATEGORY_NAME_LENGTH -> "Name must be at most $MAX_CATEGORY_NAME_LENGTH characters"
            existingNames.any { it.equals(trimmed, ignoreCase = true) } -> "A category with this name already exists"
            else -> null
        }
    }
}
