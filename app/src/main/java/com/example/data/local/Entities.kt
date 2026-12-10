package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ThemeMode

@Entity(
  tableName = "personal_transactions",
  indices = [
    Index(value = ["dateIso"]),
    Index(value = ["currency"]),
    Index(value = ["categoryId"]),
  ],
)
data class PersonalTransactionEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val title: String,
  val amountMinor: Long,
  val currency: String = CurrencyCode.SAR.code,
  val type: String, // INCOME or EXPENSE (legacy SAVINGS migrated to savings_records)
  val categoryId: String,
  val notes: String = "",
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(
  tableName = "work_entries",
  indices = [
    Index(value = ["dateIso", "currency"], unique = true),
    Index(value = ["dateIso"]),
  ],
)
data class WorkEntryEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val currency: String = CurrencyCode.SAR.code,
  val amountMinor: Long,
  val customerCount: Int,
  val dayOfWeek: Int,
  val workStatus: String, // WORKING_DAY or OFF_DAY
  val notes: String = "",
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey val id: String,
  val nameEn: String,
  val nameBn: String,
  val type: String, // INCOME, EXPENSE, BOTH
  val iconKey: String,
  val colorHex: Long,
  val isDefault: Boolean = false,
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(
  tableName = "monthly_budgets",
  indices = [Index(value = ["currency"])],
)
data class MonthlyBudgetEntity(
  @PrimaryKey val yearMonth: String, // YYYY-MM (preserves each month independently)
  val budgetMinor: Long,
  val currency: String = CurrencyCode.SAR.code,
  val notes: String = "",
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(
  tableName = "savings_records",
  indices = [
    Index(value = ["dateIso"]),
    Index(value = ["currency"]),
  ],
)
data class SavingsRecordEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val title: String,
  val direction: String, // DEPOSIT or WITHDRAWAL
  val amountMinor: Long,
  val currency: String = CurrencyCode.SAR.code,
  val notes: String = "",
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(
  tableName = "debt_records",
  indices = [
    Index(value = ["currency"]),
    Index(value = ["isSettled"]),
  ],
)
data class DebtRecordEntity(
  @PrimaryKey val id: String,
  val personName: String,
  val direction: String, // OWED_TO_ME, OWED_BY_ME
  val amountMinor: Long,
  val paidAmountMinor: Long = 0L,
  val currency: String = CurrencyCode.SAR.code,
  val dateIso: String,
  val dueDateIso: String? = null,
  val isSettled: Boolean = false,
  val settledAt: Long? = null,
  val notes: String = "",
  val createdAt: Long,
  val updatedAt: Long,
) {
  val effectivePaidMinor: Long
    get() = if (isSettled) amountMinor else paidAmountMinor.coerceIn(0L, amountMinor)

  val remainingMinor: Long
    get() = (amountMinor - effectivePaidMinor).coerceAtLeast(0L)
}

@Entity(tableName = "app_settings")
data class SettingsEntity(
  @PrimaryKey val id: Int = SINGLETON_ID,
  val languageCode: String = AppLanguage.BN.code, // Bengali default, English optional
  val themeMode: String = ThemeMode.SYSTEM.key,
  val weeklyOffDay: Int = 1, // ISO 1 = Monday
  val benefitsRateBps: Int = 1000, // 10.00%
  val defaultPersonalCurrency: String = CurrencyCode.SAR.code,
  val defaultWorkCurrency: String = CurrencyCode.SAR.code,
  val userName: String = "",
  val lastBackupAt: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
) {
  companion object {
    const val SINGLETON_ID = 1
  }
}

object DefaultCategories {
  fun create(timestamp: Long = 1_700_000_000_000L): List<CategoryEntity> =
    listOf(
      CategoryEntity(
        id = "cat_food",
        nameEn = "Food",
        nameBn = "খাবার",
        type = "EXPENSE",
        iconKey = "restaurant",
        colorHex = 0xFFD97706,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
      CategoryEntity(
        id = "cat_rent",
        nameEn = "Rent",
        nameBn = "ভাড়া",
        type = "EXPENSE",
        iconKey = "home",
        colorHex = 0xFF0E7490,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
      CategoryEntity(
        id = "cat_transport",
        nameEn = "Transport",
        nameBn = "যাতায়াত",
        type = "EXPENSE",
        iconKey = "directions_car",
        colorHex = 0xFF2563EB,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
      CategoryEntity(
        id = "cat_shopping",
        nameEn = "Shopping",
        nameBn = "কেনাকাটা",
        type = "EXPENSE",
        iconKey = "shopping_bag",
        colorHex = 0xFF9333EA,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
      CategoryEntity(
        id = "cat_bills",
        nameEn = "Bills",
        nameBn = "বিল",
        type = "EXPENSE",
        iconKey = "receipt_long",
        colorHex = 0xFFDC2626,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
      CategoryEntity(
        id = "cat_health",
        nameEn = "Health",
        nameBn = "স্বাস্থ্য",
        type = "EXPENSE",
        iconKey = "medical_services",
        colorHex = 0xFFE11D48,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
      CategoryEntity(
        id = "cat_salary",
        nameEn = "Other Income",
        nameBn = "অন্যান্য আয়",
        type = "INCOME",
        iconKey = "payments",
        colorHex = 0xFF15803D,
        isDefault = true,
        createdAt = timestamp,
        updatedAt = timestamp,
      ),
    )
}
