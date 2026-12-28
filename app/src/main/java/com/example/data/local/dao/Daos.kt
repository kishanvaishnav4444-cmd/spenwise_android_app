package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.BusinessEntryEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.data.local.entity.ModeRecordEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE modeId = 0 OR modeId = :modeId ORDER BY type ASC, sortOrder ASC, name ASC")
    fun observeForMode(modeId: Long): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, name ASC")
    suspend fun getAllSnapshot(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE modeId = 0 OR modeId = :modeId ORDER BY type ASC, sortOrder ASC, name ASC")
    suspend fun getForModeSnapshot(modeId: Long): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId AND isDeleted = 0")
    suspend fun countTransactionsUsingCategory(categoryId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM categories WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE modeId = :modeId AND isDeleted = 0 ORDER BY timestampMillis DESC, id DESC")
    fun observeForMode(modeId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE modeId = :modeId AND isDeleted = 1 ORDER BY deletedAtMillis DESC, id DESC")
    fun observeDeletedForMode(modeId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE modeId = :modeId AND isDeleted = 1")
    fun observeDeletedCountForMode(modeId: Long): Flow<Int>

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllIncludingDeletedSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE modeId = :modeId AND isDeleted = 0 ORDER BY timestampMillis DESC, id DESC")
    suspend fun getForModeSnapshot(modeId: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query(
        "SELECT * FROM transactions WHERE modeId = :modeId AND isDeleted = 0 AND timestampMillis >= :startMillis AND timestampMillis < :endExclusiveMillis " +
            "ORDER BY timestampMillis DESC, id DESC"
    )
    suspend fun getInRangeForModeSnapshot(modeId: Long, startMillis: Long, endExclusiveMillis: Long): List<TransactionEntity>

    @Query(
        "SELECT * FROM transactions WHERE isDeleted = 0 AND timestampMillis >= :startMillis AND timestampMillis < :endExclusiveMillis " +
            "ORDER BY timestampMillis DESC, id DESC"
    )
    suspend fun getInRangeSnapshot(startMillis: Long, endExclusiveMillis: Long): List<TransactionEntity>

    @Query("UPDATE transactions SET categoryId = :targetCategoryId, updatedAtMillis = :updatedAt WHERE categoryId = :sourceCategoryId")
    suspend fun reassignCategory(sourceCategoryId: Long, targetCategoryId: Long, updatedAt: Long)

    @Query("UPDATE transactions SET isDeleted = 1, deletedAtMillis = :deletedAtMillis WHERE id = :id")
    suspend fun softDeleteById(id: Long, deletedAtMillis: Long)

    @Query("UPDATE transactions SET isDeleted = 0, deletedAtMillis = NULL WHERE id = :id")
    suspend fun restoreById(id: Long)

    @Query("DELETE FROM transactions WHERE modeId = :modeId AND isDeleted = 1")
    suspend fun emptyTrashForMode(modeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC, categoryId ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE modeId = :modeId ORDER BY year DESC, month DESC, categoryId ASC")
    fun observeForMode(modeId: Long): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE modeId = :modeId AND year = :year AND month = :month ORDER BY categoryId ASC")
    fun observeForMonth(modeId: Long, year: Int, month: Int): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC, categoryId ASC")
    suspend fun getAllSnapshot(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE modeId = :modeId ORDER BY year DESC, month DESC, categoryId ASC")
    suspend fun getForModeSnapshot(modeId: Long): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE modeId = :modeId AND year = :year AND month = :month ORDER BY categoryId ASC")
    suspend fun getForMonthSnapshot(modeId: Long, year: Int, month: Int): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun deleteForCategory(categoryId: Long)

    @Query("DELETE FROM budgets WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface AppModeDao {
    @Query("SELECT * FROM app_modes ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<AppModeEntity>>

    @Query("SELECT * FROM app_modes ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllSnapshot(): List<AppModeEntity>

    @Query("SELECT * FROM app_modes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AppModeEntity?

    @Query("SELECT COUNT(*) FROM app_modes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mode: AppModeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(mode: AppModeEntity): Long

    @Update
    suspend fun update(mode: AppModeEntity)

    @Query("UPDATE app_modes SET settingsJson = :settingsJson WHERE id = :modeId")
    suspend fun updateSettingsJson(modeId: Long, settingsJson: String)

    @Query("DELETE FROM app_modes WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomModeById(id: Long)

    @Query("DELETE FROM app_modes WHERE isDefault = 0")
    suspend fun deleteAllCustomModes()

    @Query("DELETE FROM app_modes")
    suspend fun deleteAll()
}

@Dao
interface StockEntryDao {
    @Query("SELECT * FROM stock_entries WHERE modeId = :modeId ORDER BY tradeDateMillis DESC, id DESC")
    fun observeForMode(modeId: Long): Flow<List<StockEntryEntity>>

    @Query("SELECT * FROM stock_entries ORDER BY tradeDateMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<StockEntryEntity>

    @Query("SELECT * FROM stock_entries WHERE modeId = :modeId ORDER BY tradeDateMillis DESC, id DESC")
    suspend fun getForModeSnapshot(modeId: Long): List<StockEntryEntity>

    @Query("SELECT * FROM stock_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StockEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: StockEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<StockEntryEntity>)

    @Update
    suspend fun update(entry: StockEntryEntity)

    @Query("UPDATE stock_entries SET currentPricePaise = :newPricePaise WHERE modeId = :modeId AND UPPER(symbol) = UPPER(:symbol)")
    suspend fun updateCurrentPriceForSymbol(modeId: Long, symbol: String, newPricePaise: Long)

    @Delete
    suspend fun delete(entry: StockEntryEntity)

    @Query("DELETE FROM stock_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM stock_entries WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM stock_entries")
    suspend fun deleteAll()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans WHERE modeId = :modeId ORDER BY startDateMillis DESC, id DESC")
    fun observeForMode(modeId: Long): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans ORDER BY startDateMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(loan: LoanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(loans: List<LoanEntity>)

    @Update
    suspend fun update(loan: LoanEntity)

    @Delete
    suspend fun delete(loan: LoanEntity)

    @Query("DELETE FROM loans WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM loans")
    suspend fun deleteAll()
}

@Dao
interface LoanPaymentDao {
    @Query("SELECT * FROM loan_payments WHERE modeId = :modeId ORDER BY paymentDateMillis DESC, id DESC")
    fun observeForMode(modeId: Long): Flow<List<LoanPaymentEntity>>

    @Query("SELECT * FROM loan_payments ORDER BY paymentDateMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<LoanPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: LoanPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<LoanPaymentEntity>)

    @Update
    suspend fun update(payment: LoanPaymentEntity)

    @Delete
    suspend fun delete(payment: LoanPaymentEntity)

    @Query("DELETE FROM loan_payments WHERE loanId = :loanId")
    suspend fun deleteForLoan(loanId: Long)

    @Query("DELETE FROM loan_payments WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM loan_payments")
    suspend fun deleteAll()
}

@Dao
interface BusinessEntryDao {
    @Query("SELECT * FROM business_entries WHERE modeId = :modeId ORDER BY dateMillis DESC, id DESC")
    fun observeForMode(modeId: Long): Flow<List<BusinessEntryEntity>>

    @Query("SELECT * FROM business_entries ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<BusinessEntryEntity>

    @Query("SELECT * FROM business_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BusinessEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BusinessEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<BusinessEntryEntity>)

    @Update
    suspend fun update(entry: BusinessEntryEntity)

    @Delete
    suspend fun delete(entry: BusinessEntryEntity)

    @Query("DELETE FROM business_entries WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM business_entries")
    suspend fun deleteAll()
}

@Dao
interface ModeRecordDao {
    @Query("SELECT * FROM mode_records WHERE modeId = :modeId ORDER BY dateMillis DESC, id DESC")
    fun observeForMode(modeId: Long): Flow<List<ModeRecordEntity>>

    @Query("SELECT * FROM mode_records ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<ModeRecordEntity>

    @Query("SELECT * FROM mode_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ModeRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ModeRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<ModeRecordEntity>)

    @Update
    suspend fun update(record: ModeRecordEntity)

    @Delete
    suspend fun delete(record: ModeRecordEntity)

    @Query("DELETE FROM mode_records WHERE parentId = :parentId")
    suspend fun deleteByParent(parentId: Long)

    @Query("DELETE FROM mode_records WHERE modeId = :modeId")
    suspend fun deleteForMode(modeId: Long)

    @Query("DELETE FROM mode_records")
    suspend fun deleteAll()
}

@Dao
interface CustomPaymentMethodDao {
    @Query("SELECT * FROM custom_payment_methods ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CustomPaymentMethodEntity>>

    @Query("SELECT * FROM custom_payment_methods ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllSnapshot(): List<CustomPaymentMethodEntity>

    @Query("SELECT COUNT(*) FROM custom_payment_methods")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(method: CustomPaymentMethodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(method: CustomPaymentMethodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(methods: List<CustomPaymentMethodEntity>)

    @Update
    suspend fun update(method: CustomPaymentMethodEntity)

    @Delete
    suspend fun delete(method: CustomPaymentMethodEntity)

    @Query("DELETE FROM custom_payment_methods WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomById(id: Long)

    @Query("DELETE FROM custom_payment_methods")
    suspend fun deleteAll()
}

@Dao
interface UserBankDao {
    @Query("SELECT * FROM user_banks ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<UserBankEntity>>

    @Query("SELECT * FROM user_banks WHERE isEnabled = 1 ORDER BY sortOrder ASC, name ASC")
    fun observeEnabled(): Flow<List<UserBankEntity>>

    @Query("SELECT * FROM user_banks ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllSnapshot(): List<UserBankEntity>

    @Query("SELECT * FROM user_banks WHERE bankKey = :bankKey LIMIT 1")
    suspend fun getByKey(bankKey: String): UserBankEntity?

    @Query("SELECT COUNT(*) FROM user_banks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(bank: UserBankEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bank: UserBankEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(banks: List<UserBankEntity>)

    @Update
    suspend fun update(bank: UserBankEntity)

    @Query("UPDATE user_banks SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Delete
    suspend fun delete(bank: UserBankEntity)

    @Query("DELETE FROM user_banks")
    suspend fun deleteAll()
}
