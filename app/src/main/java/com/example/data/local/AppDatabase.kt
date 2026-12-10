package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    PersonalTransactionEntity::class,
    WorkEntryEntity::class,
    CategoryEntity::class,
    MonthlyBudgetEntity::class,
    SavingsRecordEntity::class,
    DebtRecordEntity::class,
    SettingsEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun personalTransactionDao(): PersonalTransactionDao
  abstract fun workEntryDao(): WorkEntryDao
  abstract fun monthlyBudgetDao(): MonthlyBudgetDao
  abstract fun savingsRecordDao(): SavingsRecordDao
  abstract fun categoryDao(): CategoryDao
  abstract fun debtRecordDao(): DebtRecordDao
  abstract fun settingsDao(): SettingsDao

  companion object {
    const val DATABASE_NAME = "my_hisab_offline.db"

    /**
     * Non-destructive migration from v1 to v2:
     * - Creates monthly_budgets table (independent monthly spending limits in SAR)
     * - Creates savings_records table (dedicated deposits & withdrawals)
     * - Moves any v1 personal_transactions with type='SAVINGS' safely into savings_records
     * - Adds paidAmountMinor to debt_records and sets paidAmountMinor = amountMinor for already-settled debts
     * - Preserves ALL existing records (including any historical BDT rows without deleting them)
     */
    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `monthly_budgets` (
              `yearMonth` TEXT NOT NULL,
              `budgetMinor` INTEGER NOT NULL,
              `currency` TEXT NOT NULL,
              `notes` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`yearMonth`)
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_monthly_budgets_currency` ON `monthly_budgets` (`currency`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `savings_records` (
              `id` TEXT NOT NULL,
              `dateIso` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `direction` TEXT NOT NULL,
              `amountMinor` INTEGER NOT NULL,
              `currency` TEXT NOT NULL,
              `notes` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_records_dateIso` ON `savings_records` (`dateIso`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_records_currency` ON `savings_records` (`currency`)"
          )

          // Move legacy SAVINGS rows from personal_transactions into savings_records cleanly
          db.execSQL(
            """
            INSERT OR IGNORE INTO `savings_records`
            (`id`, `dateIso`, `title`, `direction`, `amountMinor`, `currency`, `notes`, `createdAt`, `updatedAt`)
            SELECT `id`, `dateIso`, `title`, 'DEPOSIT', `amountMinor`, `currency`, `notes`, `createdAt`, `updatedAt`
            FROM `personal_transactions`
            WHERE `type` = 'SAVINGS'
            """.trimIndent()
          )
          db.execSQL("DELETE FROM `personal_transactions` WHERE `type` = 'SAVINGS'")

          // Add paidAmountMinor column to debt_records for partial payment & remaining tracking
          db.execSQL(
            "ALTER TABLE `debt_records` ADD COLUMN `paidAmountMinor` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "UPDATE `debt_records` SET `paidAmountMinor` = `amountMinor` WHERE `isSettled` = 1"
          )

          // Ensure SAR is the active default currency in settings without altering existing user data
          db.execSQL(
            "UPDATE `app_settings` SET `defaultPersonalCurrency` = 'SAR', `defaultWorkCurrency` = 'SAR'"
          )
        }
      }

    /**
     * Non-destructive migration from v2 to v3:
     * - Adds local userName preference to app_settings for the Dashboard welcome card.
     * - Preserves all existing records untouched.
     */
    val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `app_settings` ADD COLUMN `userName` TEXT NOT NULL DEFAULT ''"
          )
        }
      }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
      }
    }

    private fun buildDatabase(appContext: Context): AppDatabase {
      return Room.databaseBuilder(appContext, AppDatabase::class.java, DATABASE_NAME)
        .addMigrations(*ALL_MIGRATIONS)
        .addCallback(
          object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
              super.onCreate(db)
              seedDefaultsSql(db)
            }
          }
        )
        .build()
    }

    /**
     * Seeds only required system defaults (default categories and singleton settings with Bengali default).
     * Never inserts demo or sample financial transactions.
     */
    fun seedDefaultsSql(db: SupportSQLiteDatabase) {
      val now = System.currentTimeMillis()
      db.execSQL(
        """
        INSERT OR IGNORE INTO app_settings
        (id, languageCode, themeMode, weeklyOffDay, benefitsRateBps, defaultPersonalCurrency, defaultWorkCurrency, userName, lastBackupAt, updatedAt)
        VALUES (1, 'BN', 'SYSTEM', 1, 1000, 'SAR', 'SAR', '', NULL, ?)
        """.trimIndent(),
        arrayOf<Any>(now),
      )
      for (cat in DefaultCategories.create(now)) {
        db.execSQL(
          """
          INSERT OR IGNORE INTO categories
          (id, nameEn, nameBn, type, iconKey, colorHex, isDefault, createdAt, updatedAt)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
          """.trimIndent(),
          arrayOf<Any>(
            cat.id,
            cat.nameEn,
            cat.nameBn,
            cat.type,
            cat.iconKey,
            cat.colorHex,
            if (cat.isDefault) 1 else 0,
            cat.createdAt,
            cat.updatedAt,
          ),
        )
      }
    }
  }
}
