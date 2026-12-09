package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.DefaultCategories
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.HisabDate
import com.example.domain.model.SaveWorkEntryResult
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkStatus
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HisabRepository(private val database: AppDatabase) {
  private val personalDao = database.personalTransactionDao()
  private val workDao = database.workEntryDao()
  private val categoryDao = database.categoryDao()
  private val debtDao = database.debtRecordDao()
  private val settingsDao = database.settingsDao()

  val personalTransactions: Flow<List<PersonalTransactionEntity>> = personalDao.observeAll()
  val workEntries: Flow<List<WorkEntryEntity>> = workDao.observeAll()
  val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
  val debtRecords: Flow<List<DebtRecordEntity>> = debtDao.observeAll()
  val settings: Flow<SettingsEntity> =
    settingsDao.observeSettings().map { it ?: SettingsEntity() }

  suspend fun ensureDefaultsInitialized() {
    if (settingsDao.getSettingsOnce() == null) {
      settingsDao.upsert(SettingsEntity())
    }
    if (categoryDao.getAllOnce().isEmpty()) {
      categoryDao.insertAllIgnore(DefaultCategories.create(System.currentTimeMillis()))
    }
  }

  // --- Personal Transactions ---

  suspend fun savePersonalTransaction(
    id: String? = null,
    date: HisabDate,
    title: String,
    amountMinor: Long,
    currency: CurrencyCode,
    type: TransactionType,
    categoryId: String,
    notes: String,
  ): PersonalTransactionEntity {
    val now = System.currentTimeMillis()
    val existing = id?.let { personalDao.getById(it) }
    val entity =
      PersonalTransactionEntity(
        id = existing?.id ?: id ?: UUID.randomUUID().toString(),
        dateIso = date.toIso(),
        title = title.trim(),
        amountMinor = amountMinor.coerceAtLeast(0L),
        currency = currency.code,
        type = type.key,
        categoryId = categoryId,
        notes = notes.trim(),
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    personalDao.upsert(entity)
    return entity
  }

  suspend fun deletePersonalTransaction(id: String) {
    personalDao.deleteById(id)
  }

  // --- Work Entries ---

  suspend fun findWorkEntryByDateAndCurrency(
    date: HisabDate,
    currency: CurrencyCode,
  ): WorkEntryEntity? = workDao.findByDateAndCurrency(date.toIso(), currency.code)

  suspend fun saveWorkEntry(
    id: String? = null,
    date: HisabDate,
    currency: CurrencyCode,
    amountMinor: Long,
    customerCount: Int,
    workStatus: WorkStatus,
    notes: String,
  ): SaveWorkEntryResult {
    if (amountMinor < 0L || customerCount < 0) {
      return SaveWorkEntryResult.ValidationError("invalid_negative")
    }
    val dateIso = date.toIso()
    val existingWithDateAndCurrency = workDao.findByDateAndCurrency(dateIso, currency.code)
    if (existingWithDateAndCurrency != null && existingWithDateAndCurrency.id != id) {
      return SaveWorkEntryResult.DuplicateDateCurrency(dateIso, currency)
    }

    val now = System.currentTimeMillis()
    val existingById = id?.let { workDao.getById(it) }
    val effectiveAmount = if (workStatus == WorkStatus.OFF_DAY) 0L else amountMinor
    val effectiveCustomers = if (workStatus == WorkStatus.OFF_DAY) 0 else customerCount

    val entity =
      WorkEntryEntity(
        id = existingById?.id ?: id ?: UUID.randomUUID().toString(),
        dateIso = dateIso,
        currency = currency.code,
        amountMinor = effectiveAmount,
        customerCount = effectiveCustomers,
        dayOfWeek = date.dayOfWeekIso(),
        workStatus = workStatus.key,
        notes = notes.trim(),
        createdAt = existingById?.createdAt ?: now,
        updatedAt = now,
      )
    if (existingById != null) {
      workDao.update(entity)
    } else {
      workDao.insertStrict(entity)
    }
    return SaveWorkEntryResult.Success
  }

  suspend fun deleteWorkEntry(id: String) {
    workDao.deleteById(id)
  }

  // --- Categories ---

  suspend fun addCustomCategory(
    nameEn: String,
    nameBn: String,
    type: String,
    iconKey: String = "label",
    colorHex: Long = 0xFF0E7490,
  ): CategoryEntity {
    val now = System.currentTimeMillis()
    val cleanEn = nameEn.trim()
    val cleanBn = nameBn.trim().ifEmpty { cleanEn }
    val entity =
      CategoryEntity(
        id = "cat_custom_${UUID.randomUUID()}",
        nameEn = cleanEn,
        nameBn = cleanBn,
        type = type,
        iconKey = iconKey,
        colorHex = colorHex,
        isDefault = false,
        createdAt = now,
        updatedAt = now,
      )
    categoryDao.upsert(entity)
    return entity
  }

  suspend fun deleteCustomCategory(id: String) {
    categoryDao.deleteCustomById(id)
  }

  // --- Debts ---

  suspend fun saveDebtRecord(
    id: String? = null,
    personName: String,
    direction: DebtDirection,
    amountMinor: Long,
    currency: CurrencyCode,
    date: HisabDate,
    dueDate: HisabDate? = null,
    isSettled: Boolean = false,
    notes: String = "",
  ): DebtRecordEntity {
    val now = System.currentTimeMillis()
    val existing = id?.let { debtDao.getById(it) }
    val settledTimestamp =
      when {
        isSettled && existing?.settledAt != null -> existing.settledAt
        isSettled -> now
        else -> null
      }
    val entity =
      DebtRecordEntity(
        id = existing?.id ?: id ?: UUID.randomUUID().toString(),
        personName = personName.trim(),
        direction = direction.key,
        amountMinor = amountMinor.coerceAtLeast(0L),
        currency = currency.code,
        dateIso = date.toIso(),
        dueDateIso = dueDate?.toIso(),
        isSettled = isSettled,
        settledAt = settledTimestamp,
        notes = notes.trim(),
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    debtDao.upsert(entity)
    return entity
  }

  suspend fun toggleDebtSettled(id: String) {
    val existing = debtDao.getById(id) ?: return
    val now = System.currentTimeMillis()
    val newSettled = !existing.isSettled
    debtDao.upsert(
      existing.copy(
        isSettled = newSettled,
        settledAt = if (newSettled) now else null,
        updatedAt = now,
      )
    )
  }

  suspend fun deleteDebtRecord(id: String) {
    debtDao.deleteById(id)
  }

  // --- Settings ---

  suspend fun getSettingsOnce(): SettingsEntity = settingsDao.getSettingsOnce() ?: SettingsEntity()

  suspend fun updateSettings(transform: (SettingsEntity) -> SettingsEntity) {
    val current = getSettingsOnce()
    val updated = transform(current).copy(id = SettingsEntity.SINGLETON_ID, updatedAt = System.currentTimeMillis())
    settingsDao.upsert(updated)
  }

  suspend fun setLanguage(language: AppLanguage) =
    updateSettings { it.copy(languageCode = language.code) }

  suspend fun setThemeMode(mode: ThemeMode) =
    updateSettings { it.copy(themeMode = mode.key) }

  suspend fun setWeeklyOffDay(isoDayOfWeek: Int) {
    if (isoDayOfWeek in 1..7) {
      updateSettings { it.copy(weeklyOffDay = isoDayOfWeek) }
    }
  }

  suspend fun setBenefitsRateBps(bps: Int) {
    if (bps in 0..10_000) {
      updateSettings { it.copy(benefitsRateBps = bps) }
    }
  }

  suspend fun setDefaultPersonalCurrency(currency: CurrencyCode) =
    updateSettings { it.copy(defaultPersonalCurrency = currency.code) }

  suspend fun setDefaultWorkCurrency(currency: CurrencyCode) =
    updateSettings { it.copy(defaultWorkCurrency = currency.code) }

  suspend fun markLastBackupNow() =
    updateSettings { it.copy(lastBackupAt = System.currentTimeMillis()) }

  // --- Snapshot reads for Backup / Export ---

  suspend fun getAllPersonalOnce(): List<PersonalTransactionEntity> = personalDao.getAllOnce()
  suspend fun getAllWorkOnce(): List<WorkEntryEntity> = workDao.getAllOnce()
  suspend fun getAllCategoriesOnce(): List<CategoryEntity> = categoryDao.getAllOnce()
  suspend fun getAllDebtsOnce(): List<DebtRecordEntity> = debtDao.getAllOnce()

  suspend fun <R> runInTransaction(block: suspend () -> R): R = database.withTransaction(block)

  internal fun personalDaoRef() = personalDao
  internal fun workDaoRef() = workDao
  internal fun categoryDaoRef() = categoryDao
  internal fun debtDaoRef() = debtDao
  internal fun settingsDaoRef() = settingsDao
}
