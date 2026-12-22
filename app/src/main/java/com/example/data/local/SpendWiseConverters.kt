package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.local.entity.CategoryEntity
import com.example.domain.model.AppModeKind
import com.example.domain.model.BusinessEntryKind
import com.example.domain.model.BusinessPaymentStatus
import com.example.domain.model.LoanCategory
import com.example.domain.model.LoanDirection
import com.example.domain.model.PaymentMethod
import com.example.domain.model.StockAction
import com.example.domain.model.TransactionType

class SpendWiseConverters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(value) }.getOrDefault(PaymentMethod.OTHER)

    @TypeConverter
    fun fromAppModeKind(value: AppModeKind): String = value.name

    @TypeConverter
    fun toAppModeKind(value: String): AppModeKind =
        runCatching { AppModeKind.valueOf(value) }.getOrDefault(AppModeKind.CUSTOM)

    @TypeConverter
    fun fromStockAction(value: StockAction): String = value.name

    @TypeConverter
    fun toStockAction(value: String): StockAction =
        runCatching { StockAction.valueOf(value) }.getOrDefault(StockAction.BUY)

    @TypeConverter
    fun fromLoanDirection(value: LoanDirection): String = value.name

    @TypeConverter
    fun toLoanDirection(value: String): LoanDirection =
        runCatching { LoanDirection.valueOf(value) }.getOrDefault(LoanDirection.TAKEN)

    @TypeConverter
    fun fromLoanCategory(value: LoanCategory): String = value.name

    @TypeConverter
    fun toLoanCategory(value: String): LoanCategory =
        runCatching { LoanCategory.valueOf(value) }.getOrDefault(LoanCategory.PERSONAL)

    @TypeConverter
    fun fromBusinessEntryKind(value: BusinessEntryKind): String = value.name

    @TypeConverter
    fun toBusinessEntryKind(value: String): BusinessEntryKind =
        runCatching { BusinessEntryKind.valueOf(value) }.getOrDefault(BusinessEntryKind.SALE)

    @TypeConverter
    fun fromBusinessPaymentStatus(value: BusinessPaymentStatus): String = value.name

    @TypeConverter
    fun toBusinessPaymentStatus(value: String): BusinessPaymentStatus =
        runCatching { BusinessPaymentStatus.valueOf(value) }.getOrDefault(BusinessPaymentStatus.PAID)
}

object DefaultCategories {
    fun list(): List<CategoryEntity> = listOf(
        // Default Expense Categories (13)
        CategoryEntity(name = "Food", type = TransactionType.EXPENSE, iconKey = "restaurant", colorArgb = 0xFFE06D3B, isDefault = true, sortOrder = 0),
        CategoryEntity(name = "Groceries", type = TransactionType.EXPENSE, iconKey = "shopping_cart", colorArgb = 0xFF2D8A61, isDefault = true, sortOrder = 1),
        CategoryEntity(name = "Transportation", type = TransactionType.EXPENSE, iconKey = "directions_car", colorArgb = 0xFF2B6CB0, isDefault = true, sortOrder = 2),
        CategoryEntity(name = "Shopping", type = TransactionType.EXPENSE, iconKey = "shopping_bag", colorArgb = 0xFF8B4F9E, isDefault = true, sortOrder = 3),
        CategoryEntity(name = "Entertainment", type = TransactionType.EXPENSE, iconKey = "movie", colorArgb = 0xFFD64571, isDefault = true, sortOrder = 4),
        CategoryEntity(name = "Healthcare", type = TransactionType.EXPENSE, iconKey = "medical_services", colorArgb = 0xFFC93B3B, isDefault = true, sortOrder = 5),
        CategoryEntity(name = "Education", type = TransactionType.EXPENSE, iconKey = "school", colorArgb = 0xFF4F5BD5, isDefault = true, sortOrder = 6),
        CategoryEntity(name = "Bills", type = TransactionType.EXPENSE, iconKey = "receipt_long", colorArgb = 0xFFCB861E, isDefault = true, sortOrder = 7),
        CategoryEntity(name = "Rent", type = TransactionType.EXPENSE, iconKey = "home", colorArgb = 0xFF5D6D7E, isDefault = true, sortOrder = 8),
        CategoryEntity(name = "Travel", type = TransactionType.EXPENSE, iconKey = "flight", colorArgb = 0xFF0E8A9C, isDefault = true, sortOrder = 9),
        CategoryEntity(name = "Personal care", type = TransactionType.EXPENSE, iconKey = "spa", colorArgb = 0xFFB85C8E, isDefault = true, sortOrder = 10),
        CategoryEntity(name = "Subscriptions", type = TransactionType.EXPENSE, iconKey = "subscriptions", colorArgb = 0xFF6B5CE7, isDefault = true, sortOrder = 11),
        CategoryEntity(name = "Other", type = TransactionType.EXPENSE, iconKey = "category", colorArgb = 0xFF64748B, isDefault = true, sortOrder = 12),

        // Default Income Categories (7)
        CategoryEntity(name = "Salary", type = TransactionType.INCOME, iconKey = "account_balance_wallet", colorArgb = 0xFF0F7B53, isDefault = true, sortOrder = 0),
        CategoryEntity(name = "Business", type = TransactionType.INCOME, iconKey = "store", colorArgb = 0xFF1D6F63, isDefault = true, sortOrder = 1),
        CategoryEntity(name = "Freelancing", type = TransactionType.INCOME, iconKey = "laptop", colorArgb = 0xFF2B6CB0, isDefault = true, sortOrder = 2),
        CategoryEntity(name = "Investment returns", type = TransactionType.INCOME, iconKey = "trending_up", colorArgb = 0xFF9C6F1E, isDefault = true, sortOrder = 3),
        CategoryEntity(name = "Interest", type = TransactionType.INCOME, iconKey = "savings", colorArgb = 0xFF0E8A9C, isDefault = true, sortOrder = 4),
        CategoryEntity(name = "Gift", type = TransactionType.INCOME, iconKey = "card_giftcard", colorArgb = 0xFFD64571, isDefault = true, sortOrder = 5),
        CategoryEntity(name = "Other", type = TransactionType.INCOME, iconKey = "category", colorArgb = 0xFF64748B, isDefault = true, sortOrder = 6)
    )
}
