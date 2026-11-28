package com.example.domain.util

object ValidationUtils {
    const val MAX_DESCRIPTION_LENGTH = 200
    const val MAX_NOTES_LENGTH = 1000
    const val MAX_CATEGORY_NAME_LENGTH = 40
    const val MAX_AMOUNT_PAISE = MoneyFormatter.MAX_AMOUNT_PAISE

    data class TransactionValidationResult(
        val amountError: String? = null,
        val categoryError: String? = null,
        val descriptionError: String? = null,
        val notesError: String? = null
    ) {
        val isValid: Boolean
            get() = amountError == null && categoryError == null &&
                descriptionError == null && notesError == null
    }

    fun validateTransaction(
        amountPaise: Long?,
        categoryId: Long?,
        description: String,
        notes: String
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

        return TransactionValidationResult(
            amountError = amountErr,
            categoryError = categoryErr,
            descriptionError = descErr,
            notesError = notesErr
        )
    }

    fun validateBudgetLimit(limitPaise: Long?): String? = when {
        limitPaise == null || limitPaise <= 0L -> "Budget must be greater than ₹0"
        limitPaise > MAX_AMOUNT_PAISE -> "Budget cannot exceed ₹99,99,99,999"
        else -> null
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
