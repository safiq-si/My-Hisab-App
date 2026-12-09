package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalTransactionDao {
  @Query("SELECT * FROM personal_transactions ORDER BY dateIso DESC, createdAt DESC")
  fun observeAll(): Flow<List<PersonalTransactionEntity>>

  @Query("SELECT * FROM personal_transactions ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllOnce(): List<PersonalTransactionEntity>

  @Query("SELECT * FROM personal_transactions WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): PersonalTransactionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: PersonalTransactionEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entity: PersonalTransactionEntity): Long

  @Update
  suspend fun update(entity: PersonalTransactionEntity)

  @Query("DELETE FROM personal_transactions WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface WorkEntryDao {
  @Query("SELECT * FROM work_entries ORDER BY dateIso DESC, currency ASC")
  fun observeAll(): Flow<List<WorkEntryEntity>>

  @Query("SELECT * FROM work_entries ORDER BY dateIso DESC, currency ASC")
  suspend fun getAllOnce(): List<WorkEntryEntity>

  @Query("SELECT * FROM work_entries WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): WorkEntryEntity?

  @Query("SELECT * FROM work_entries WHERE dateIso = :dateIso AND currency = :currency LIMIT 1")
  suspend fun findByDateAndCurrency(dateIso: String, currency: String): WorkEntryEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertStrict(entity: WorkEntryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: WorkEntryEntity)

  @Update
  suspend fun update(entity: WorkEntryEntity)

  @Query("DELETE FROM work_entries WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface MonthlyBudgetDao {
  @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth DESC")
  fun observeAll(): Flow<List<MonthlyBudgetEntity>>

  @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth DESC")
  suspend fun getAllOnce(): List<MonthlyBudgetEntity>

  @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth LIMIT 1")
  suspend fun getByYearMonth(yearMonth: String): MonthlyBudgetEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: MonthlyBudgetEntity)

  @Query("DELETE FROM monthly_budgets WHERE yearMonth = :yearMonth")
  suspend fun deleteByYearMonth(yearMonth: String)
}

@Dao
interface SavingsRecordDao {
  @Query("SELECT * FROM savings_records ORDER BY dateIso DESC, createdAt DESC")
  fun observeAll(): Flow<List<SavingsRecordEntity>>

  @Query("SELECT * FROM savings_records ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllOnce(): List<SavingsRecordEntity>

  @Query("SELECT * FROM savings_records WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): SavingsRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: SavingsRecordEntity)

  @Query("DELETE FROM savings_records WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories ORDER BY isDefault DESC, nameEn ASC")
  fun observeAll(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY isDefault DESC, nameEn ASC")
  suspend fun getAllOnce(): List<CategoryEntity>

  @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): CategoryEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(categories: List<CategoryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(category: CategoryEntity)

  @Delete
  suspend fun delete(category: CategoryEntity)

  @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
  suspend fun deleteCustomById(id: String)
}

@Dao
interface DebtRecordDao {
  @Query("SELECT * FROM debt_records ORDER BY isSettled ASC, dateIso DESC, createdAt DESC")
  fun observeAll(): Flow<List<DebtRecordEntity>>

  @Query("SELECT * FROM debt_records ORDER BY isSettled ASC, dateIso DESC, createdAt DESC")
  suspend fun getAllOnce(): List<DebtRecordEntity>

  @Query("SELECT * FROM debt_records WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): DebtRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: DebtRecordEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entity: DebtRecordEntity): Long

  @Query("DELETE FROM debt_records WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface SettingsDao {
  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  fun observeSettings(): Flow<SettingsEntity?>

  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  suspend fun getSettingsOnce(): SettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(settings: SettingsEntity)
}
