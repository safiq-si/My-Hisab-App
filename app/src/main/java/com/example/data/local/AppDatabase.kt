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
    DebtRecordEntity::class,
    SettingsEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun personalTransactionDao(): PersonalTransactionDao
  abstract fun workEntryDao(): WorkEntryDao
  abstract fun categoryDao(): CategoryDao
  abstract fun debtRecordDao(): DebtRecordDao
  abstract fun settingsDao(): SettingsDao

  companion object {
    const val DATABASE_NAME = "my_hisab_offline.db"

    /**
     * Register explicit Room schema migrations here whenever version increments.
     * Destructive fallback is intentionally never enabled so user financial data is preserved.
     */
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()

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
     * Seeds only required system defaults (default categories and singleton settings).
     * Never inserts demo or sample financial transactions.
     */
    fun seedDefaultsSql(db: SupportSQLiteDatabase) {
      val now = System.currentTimeMillis()
      db.execSQL(
        """
        INSERT OR IGNORE INTO app_settings
        (id, languageCode, themeMode, weeklyOffDay, benefitsRateBps, defaultPersonalCurrency, defaultWorkCurrency, lastBackupAt, updatedAt)
        VALUES (1, 'EN', 'SYSTEM', 1, 1000, 'SAR', 'SAR', NULL, ?)
        """.trimIndent(),
        arrayOf(now),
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
