package com.example

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupManager
import com.example.data.export.CsvExporter
import com.example.data.export.PdfReportGenerator
import com.example.data.local.AppDatabase
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.WorkEntryEntity
import com.example.data.repository.HisabRepository
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.DebtDirection
import com.example.domain.model.DuplicateStrategy
import com.example.domain.model.HisabDate
import com.example.domain.model.SaveWorkEntryResult
import com.example.domain.model.SavingsDirection
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkReportPeriod
import com.example.domain.model.WorkStatus
import com.example.ui.screens.MyHisabApp
import com.example.ui.viewmodel.HisabViewModel
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HisabRoomAndBackupRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var db: AppDatabase
  private lateinit var repository: HisabRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor { it.run() }
        .setTransactionExecutor { it.run() }
        .build()
    repository = HisabRepository(db)
    runBlocking { repository.ensureDefaultsInitialized() }
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `fresh database has Bengali default language SAR defaults and zero demo records`() = runBlocking {
    assertEquals(7, repository.getAllCategoriesOnce().size)
    assertTrue(repository.getAllPersonalOnce().isEmpty())
    assertTrue(repository.getAllWorkOnce().isEmpty())
    assertTrue(repository.getAllBudgetsOnce().isEmpty())
    assertTrue(repository.getAllSavingsOnce().isEmpty())
    assertTrue(repository.getAllDebtsOnce().isEmpty())
    val settings = repository.getSettingsOnce()
    assertEquals(AppLanguage.BN.code, settings.languageCode) // Bengali default
    assertEquals(1, settings.weeklyOffDay) // Monday default
    assertEquals(1000, settings.benefitsRateBps) // 10% default
    assertEquals("SAR", settings.defaultPersonalCurrency)
    assertEquals("SAR", settings.defaultWorkCurrency)
  }

  @Test
  fun `scenario 6 - changing month does not overwrite previous monthly budgets`() = runBlocking {
    repository.saveMonthlyBudget(2026, 4, 100_000L, "April budget")
    repository.saveMonthlyBudget(2026, 5, 150_000L, "May budget")
    repository.saveMonthlyBudget(2026, 6, 120_000L, "June budget")

    // Edit May budget — April and June must remain completely untouched
    repository.saveMonthlyBudget(2026, 5, 180_000L, "Updated May budget")

    val allBudgets = repository.getAllBudgetsOnce().associateBy { it.yearMonth }
    assertEquals(3, allBudgets.size)
    assertEquals(100_000L, allBudgets["2026-04"]?.budgetMinor)
    assertEquals(180_000L, allBudgets["2026-05"]?.budgetMinor)
    assertEquals(120_000L, allBudgets["2026-06"]?.budgetMinor)
  }

  @Test
  fun `scenarios 7 and 8 - editing or deleting work entry and personal expense immediately recalculates benefits and remaining budget`() = runBlocking {
    val date1 = HisabDate(2026, 7, 10)
    val date2 = HisabDate(2026, 7, 11)

    // Add work entries: SAR 1,000 + SAR 600 = SAR 1,600 -> benefits SAR 160
    val r1 = repository.saveWorkEntry(date = date1, amountMinor = 100_000L, customerCount = 10, workStatus = WorkStatus.WORKING_DAY, notes = "")
    val r2 = repository.saveWorkEntry(date = date2, amountMinor = 60_000L, customerCount = 6, workStatus = WorkStatus.WORKING_DAY, notes = "")
    assertTrue(r1 is SaveWorkEntryResult.Success)
    assertTrue(r2 is SaveWorkEntryResult.Success)

    // Duplicate date must be blocked
    val dup = repository.saveWorkEntry(date = date1, amountMinor = 50_000L, customerCount = 5, workStatus = WorkStatus.WORKING_DAY, notes = "")
    assertTrue(dup is SaveWorkEntryResult.DuplicateDate)

    // Set July budget = SAR 1,000 and add two expenses: SAR 200 + SAR 100 = SAR 300 (remaining SAR 700)
    repository.saveMonthlyBudget(2026, 7, 100_000L)
    val exp1 = repository.savePersonalTransaction(date = date1, title = "Food", amountMinor = 20_000L, type = TransactionType.EXPENSE, categoryId = "cat_food", notes = "")
    val exp2 = repository.savePersonalTransaction(date = date2, title = "Taxi", amountMinor = 10_000L, type = TransactionType.EXPENSE, categoryId = "cat_transport", notes = "")

    suspend fun computeJulyPersonal() =
      AccountingCalculator.computePersonalSummary(
        periodKey = "2026-07",
        periodTransactions = repository.getAllPersonalOnce(),
        periodWorkEntries = repository.getAllWorkOnce(),
        periodBudgets = repository.getAllBudgetsOnce(),
        periodSavings = repository.getAllSavingsOnce(),
        allSavings = repository.getAllSavingsOnce(),
        allDebts = repository.getAllDebtsOnce(),
        categoriesById = repository.getAllCategoriesOnce().associateBy { it.id },
        benefitsRateBps = 1000,
      )

    val initial = computeJulyPersonal()
    assertEquals(16_000L, initial.workBenefitsMinor)
    assertEquals(16_000L, initial.totalIncomeMinor)
    assertEquals(30_000L, initial.expenseMinor)
    assertEquals(70_000L, initial.budget.remainingMinor)

    // Scenario 7a: Edit Work entry 1 from SAR 1,000 -> SAR 2,400 (total work = 3,000 -> benefits = 300)
    val w1Id = repository.findWorkEntryByDate(date1)!!.id
    repository.saveWorkEntry(id = w1Id, date = date1, amountMinor = 240_000L, customerCount = 15, workStatus = WorkStatus.WORKING_DAY, notes = "Edited")
    val afterWorkEdit = computeJulyPersonal()
    assertEquals(30_000L, afterWorkEdit.workBenefitsMinor)
    assertEquals(30_000L, afterWorkEdit.totalIncomeMinor)

    // Scenario 7b: Delete Work entry 2 (SAR 600) -> remaining work = 2,400 -> benefits = 240
    val w2Id = repository.findWorkEntryByDate(date2)!!.id
    repository.deleteWorkEntry(w2Id)
    val afterWorkDelete = computeJulyPersonal()
    assertEquals(24_000L, afterWorkDelete.workBenefitsMinor)
    assertEquals(24_000L, afterWorkDelete.totalIncomeMinor)

    // Scenario 8a: Edit Expense 1 from SAR 200 -> SAR 450 -> total spent = 550 -> remaining = 450
    repository.savePersonalTransaction(id = exp1.id, date = date1, title = "Food Updated", amountMinor = 45_000L, type = TransactionType.EXPENSE, categoryId = "cat_food", notes = "Edited")
    val afterExpEdit = computeJulyPersonal()
    assertEquals(55_000L, afterExpEdit.expenseMinor)
    assertEquals(45_000L, afterExpEdit.budget.remainingMinor)

    // Scenario 8b: Delete Expense 2 (SAR 100) -> total spent = 450 -> remaining = 550
    repository.deletePersonalTransaction(exp2.id)
    val afterExpDelete = computeJulyPersonal()
    assertEquals(45_000L, afterExpDelete.expenseMinor)
    assertEquals(55_000L, afterExpDelete.budget.remainingMinor)
  }

  @Test
  fun `scenario 9 - dashboard reports and charts share the exact same underlying records and totals`() = runBlocking {
    val viewModel = HisabViewModel(repository)
    viewModel.selectMonthYear(2026, 8)
    viewModel.setWorkReportPeriod(WorkReportPeriod.MONTHLY)

    // Seed August 2026 records
    repository.saveWorkEntry(date = HisabDate(2026, 8, 5), amountMinor = 160_000L, customerCount = 12, workStatus = WorkStatus.WORKING_DAY, notes = "")
    repository.savePersonalTransaction(date = HisabDate(2026, 8, 6), title = "Side Income", amountMinor = 40_000L, type = TransactionType.INCOME, categoryId = "cat_salary", notes = "")
    repository.saveMonthlyBudget(2026, 8, 100_000L)
    repository.savePersonalTransaction(date = HisabDate(2026, 8, 7), title = "Groceries", amountMinor = 30_000L, type = TransactionType.EXPENSE, categoryId = "cat_food", notes = "")
    repository.saveSavingsRecord(date = HisabDate(2026, 8, 8), title = "Bank Deposit", direction = SavingsDirection.DEPOSIT, amountMinor = 25_000L, notes = "")
    repository.saveDebtRecord(personName = "Hasan", direction = DebtDirection.OWED_TO_ME, amountMinor = 50_000L, paidAmountMinor = 15_000L, date = HisabDate(2026, 8, 9))

    // Wait for StateFlow emission with all records reflected
    val ui =
      viewModel.uiState.first {
        it.selectedYear == 2026 &&
          it.selectedMonth == 8 &&
          it.workMonthSummary.totalWorkAmountMinor == 160_000L &&
          it.personalMonthSummary.expenseMinor == 30_000L &&
          it.personalMonthSummary.budget.budgetMinor == 100_000L &&
          it.personalMonthSummary.savings.cumulativeBalanceMinor == 25_000L &&
          it.personalMonthSummary.debts.receivableRemainingMinor == 35_000L
      }

    // 1. Dashboard & Personal/Work Summary cards
    assertEquals(160_000L, ui.workMonthSummary.totalWorkAmountMinor)
    assertEquals(16_000L, ui.workMonthSummary.benefitsMinor)
    assertEquals(16_000L, ui.personalMonthSummary.workBenefitsMinor)
    assertEquals(40_000L, ui.personalMonthSummary.manualIncomeMinor)
    assertEquals(56_000L, ui.personalMonthSummary.totalIncomeMinor) // 160 + 400 = 560 SAR
    assertEquals(100_000L, ui.personalMonthSummary.budget.budgetMinor)
    assertEquals(30_000L, ui.personalMonthSummary.budget.spentMinor)
    assertEquals(70_000L, ui.personalMonthSummary.budget.remainingMinor)
    assertEquals(25_000L, ui.personalMonthSummary.savings.cumulativeBalanceMinor)

    // 2. Reports rows match Dashboard exactly
    val augPersonalReport = ui.personalReportRows.first { it.key == "2026-08" }
    assertEquals(ui.personalMonthSummary.totalIncomeMinor, augPersonalReport.totalIncomeMinor)
    assertEquals(ui.personalMonthSummary.expenseMinor, augPersonalReport.expenseMinor)
    assertEquals(ui.personalMonthSummary.budget.budgetMinor, augPersonalReport.budgetMinor)
    assertEquals(ui.personalMonthSummary.budget.remainingMinor, augPersonalReport.remainingBudgetMinor)

    val augWorkReport = ui.workReportRows.first { it.key == "2026-08" }
    assertEquals(ui.workMonthSummary.totalWorkAmountMinor, augWorkReport.summary.totalWorkAmountMinor)
    assertEquals(ui.workMonthSummary.benefitsMinor, augWorkReport.summary.benefitsMinor)
    assertEquals(ui.workMonthSummary.totalCustomers, augWorkReport.summary.totalCustomers)

    // 3. Charts (Monthly & Daily) match Dashboard & Reports identically
    val augChart = ui.yearlyChartPoints.first { it.month == 8 }
    assertEquals(ui.personalMonthSummary.totalIncomeMinor, augChart.totalIncomeMinor)
    assertEquals(ui.personalMonthSummary.expenseMinor, augChart.expenseMinor)
    assertEquals(ui.personalMonthSummary.budget.budgetMinor, augChart.budgetMinor)
    assertEquals(ui.personalMonthSummary.savings.cumulativeBalanceMinor, augChart.cumulativeSavingsMinor)
    assertEquals(ui.workMonthSummary.totalWorkAmountMinor, augChart.workAmountMinor)
    assertEquals(ui.workMonthSummary.benefitsMinor, augChart.workBenefitsMinor)
    assertEquals(ui.workMonthSummary.totalCustomers, augChart.customerCount)

    val augDailyWorkPoint = ui.dailyWorkChartPoints.first { it.dateIso == "2026-08-05" }
    assertEquals(160_000L, augDailyWorkPoint.workAmountMinor)
    assertEquals(16_000L, augDailyWorkPoint.benefitsMinor)
    assertEquals(12, augDailyWorkPoint.customerCount)
  }

  @Test
  fun `room migration 1 to 2 preserves all existing records migrates savings and keeps historical BDT untouched`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_test_hisab_${System.nanoTime()}.db"
    context.deleteDatabase(dbName)

    // Step 1: Create genuine v1 schema SQLite database and insert v1 rows including SAVINGS and BDT
    val v1Helper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(1) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `categories` (
                    `id` TEXT NOT NULL, `nameEn` TEXT NOT NULL, `nameBn` TEXT NOT NULL,
                    `type` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorHex` INTEGER NOT NULL,
                    `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `personal_transactions` (
                    `id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL,
                    `amountMinor` INTEGER NOT NULL, `currency` TEXT NOT NULL, `type` TEXT NOT NULL,
                    `categoryId` TEXT NOT NULL, `notes` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_personal_transactions_dateIso` ON `personal_transactions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_personal_transactions_currency` ON `personal_transactions` (`currency`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_personal_transactions_categoryId` ON `personal_transactions` (`categoryId`)")
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `work_entries` (
                    `id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `currency` TEXT NOT NULL,
                    `amountMinor` INTEGER NOT NULL, `customerCount` INTEGER NOT NULL,
                    `dayOfWeek` INTEGER NOT NULL, `workStatus` TEXT NOT NULL, `notes` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_work_entries_dateIso_currency` ON `work_entries` (`dateIso`, `currency`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_entries_dateIso` ON `work_entries` (`dateIso`)")
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `debt_records` (
                    `id` TEXT NOT NULL, `personName` TEXT NOT NULL, `direction` TEXT NOT NULL,
                    `amountMinor` INTEGER NOT NULL, `currency` TEXT NOT NULL, `dateIso` TEXT NOT NULL,
                    `dueDateIso` TEXT, `isSettled` INTEGER NOT NULL, `settledAt` INTEGER,
                    `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_records_currency` ON `debt_records` (`currency`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_records_isSettled` ON `debt_records` (`isSettled`)")
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `app_settings` (
                    `id` INTEGER NOT NULL, `languageCode` TEXT NOT NULL, `themeMode` TEXT NOT NULL,
                    `weeklyOffDay` INTEGER NOT NULL, `benefitsRateBps` INTEGER NOT NULL,
                    `defaultPersonalCurrency` TEXT NOT NULL, `defaultWorkCurrency` TEXT NOT NULL,
                    `lastBackupAt` INTEGER, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )

                // Insert legacy v1 data
                db.execSQL("INSERT INTO `app_settings` VALUES (1, 'BN', 'SYSTEM', 1, 1000, 'BDT', 'SAR', NULL, 1)")
                db.execSQL("INSERT INTO `personal_transactions` VALUES ('p_exp', '2026-03-01', 'Food', 10000, 'SAR', 'EXPENSE', 'cat_food', '', 1, 1)")
                db.execSQL("INSERT INTO `personal_transactions` VALUES ('p_sav', '2026-03-02', 'Old Savings', 50000, 'SAR', 'SAVINGS', 'cat_savings', 'note', 2, 2)")
                db.execSQL("INSERT INTO `personal_transactions` VALUES ('p_bdt', '2026-03-03', 'Old BDT', 250000, 'BDT', 'EXPENSE', 'cat_food', '', 3, 3)")
                db.execSQL("INSERT INTO `work_entries` VALUES ('w_sar', '2026-03-01', 'SAR', 160000, 10, 7, 'WORKING_DAY', '', 1, 1)")
                db.execSQL("INSERT INTO `work_entries` VALUES ('w_bdt', '2026-03-01', 'BDT', 500000, 3, 7, 'WORKING_DAY', '', 2, 2)")
                db.execSQL("INSERT INTO `debt_records` VALUES ('d_open', 'Ali', 'OWED_TO_ME', 40000, 'SAR', '2026-03-01', NULL, 0, NULL, '', 1, 1)")
                db.execSQL("INSERT INTO `debt_records` VALUES ('d_done', 'Omar', 'OWED_BY_ME', 20000, 'SAR', '2026-03-01', NULL, 1, 100, '', 2, 2)")
              }

              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
          )
          .build()
      )
    v1Helper.writableDatabase.close()
    v1Helper.close()

    // Step 2: Reopen with Room v3 + ALL_MIGRATIONS (1 -> 2 -> 3)
    val migratedDb =
      Room.databaseBuilder(context, AppDatabase::class.java, dbName)
        .addMigrations(*AppDatabase.ALL_MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    try {
      runBlocking {
        val repo = HisabRepository(migratedDb)
        val personal = repo.getAllPersonalOnce()
        val savings = repo.getAllSavingsOnce()
        val work = repo.getAllWorkOnce()
        val debts = repo.getAllDebtsOnce()
        val settings = repo.getSettingsOnce()

        // Legacy SAVINGS row moved cleanly into savings_records; EXPENSE + BDT rows preserved
        assertEquals(1, savings.size)
        assertEquals("p_sav", savings.first().id)
        assertEquals("DEPOSIT", savings.first().direction)
        assertEquals(50_000L, savings.first().amountMinor)

        assertEquals(2, personal.size)
        assertTrue(personal.any { it.id == "p_exp" && it.currency == "SAR" })
        assertTrue(personal.any { it.id == "p_bdt" && it.currency == "BDT" }) // BDT never deleted

        // Work SAR and BDT rows preserved
        assertEquals(2, work.size)
        assertTrue(work.any { it.id == "w_sar" && it.currency == "SAR" })
        assertTrue(work.any { it.id == "w_bdt" && it.currency == "BDT" })

        // Debts migrated with paidAmountMinor = amountMinor when settled
        val dOpen = debts.first { it.id == "d_open" }
        val dDone = debts.first { it.id == "d_done" }
        assertEquals(0L, dOpen.paidAmountMinor)
        assertEquals(40_000L, dOpen.remainingMinor)
        assertEquals(20_000L, dDone.paidAmountMinor)
        assertEquals(0L, dDone.remainingMinor)

        // Settings defaults switched to SAR & userName defaults cleanly to empty string
        assertEquals("SAR", settings.defaultPersonalCurrency)
        assertEquals("SAR", settings.defaultWorkCurrency)
        assertEquals("", settings.userName)
      }
    } finally {
      migratedDb.close()
      context.deleteDatabase(dbName)
    }
  }

  @Test
  fun `v2 backup export import duplicate protection legacy BDT preservation CSV and PDF work offline`() = runBlocking {
    val tx =
      repository.savePersonalTransaction(
        date = HisabDate(2026, 5, 10),
        title = "রাতের খাবার",
        amountMinor = 30_000L,
        type = TransactionType.EXPENSE,
        categoryId = "cat_food",
        notes = "বাংলা নোট",
      )
    repository.saveMonthlyBudget(2026, 5, 100_000L, "May Budget")
    repository.saveSavingsRecord(
      date = HisabDate(2026, 5, 11),
      title = "Monthly Saving",
      direction = SavingsDirection.DEPOSIT,
      amountMinor = 20_000L,
    )
    repository.saveWorkEntry(
      date = HisabDate(2026, 5, 10),
      amountMinor = 160_000L,
      customerCount = 8,
      workStatus = WorkStatus.WORKING_DAY,
      notes = "Busy Sunday",
    )
    repository.saveWorkEntry(
      date = HisabDate(2026, 5, 11),
      amountMinor = 0L,
      customerCount = 0,
      workStatus = WorkStatus.OFF_DAY,
      notes = "Weekly off",
    )
    // Also insert a legacy BDT record directly via DAO to verify backup preserves it safely
    db.personalTransactionDao().upsert(
      PersonalTransactionEntity("legacy_bdt_1", "2026-01-01", "Legacy BDT", 120_000L, "BDT", "EXPENSE", "cat_food", "", 1L, 1L)
    )
    db.workEntryDao().upsert(
      WorkEntryEntity("legacy_bdt_work", "2026-01-01", "BDT", 300_000L, 4, 4, "WORKING_DAY", "", 1L, 1L)
    )
    db.debtRecordDao().upsert(
      DebtRecordEntity("d_sar", "Tariq", "OWED_TO_ME", 50_000L, 10_000L, "SAR", "2026-05-05", null, false, null, "", 1L, 1L)
    )

    // 1. Export JSON v2
    val backupJson = BackupManager.exportToJson(repository)
    assertTrue(backupJson.contains("\"schemaVersion\": 2"))
    assertTrue(backupJson.contains("রাতের খাবার"))
    assertTrue(backupJson.contains("legacy_bdt_1"))
    assertTrue(backupJson.contains("monthlyBudgets"))
    assertTrue(backupJson.contains("savingsRecords"))

    // 2. Invalid JSON rejected cleanly
    val invalidBundle = BackupManager.validateAndPreview("{broken", repository)
    assertFalse(invalidBundle.preview.isValid)

    // 3. Duplicate protection: edit locally, then restore with SKIP_DUPLICATES -> must NOT overwrite!
    repository.savePersonalTransaction(
      id = tx.id,
      date = HisabDate(2026, 5, 10),
      title = "Locally Edited Title",
      amountMinor = 35_000L,
      type = TransactionType.EXPENSE,
      categoryId = "cat_food",
      notes = "Keep me",
    )
    val previewBundle = BackupManager.validateAndPreview(backupJson, repository)
    assertTrue(previewBundle.preview.isValid)
    assertEquals(1, previewBundle.preview.duplicateMonthlyBudgets)
    assertEquals(1, previewBundle.preview.duplicateSavingsRecords)

    val skipResult =
      BackupManager.applyImport(
        payload = previewBundle.payload!!,
        repository = repository,
        strategy = DuplicateStrategy.SKIP_DUPLICATES,
        importSettings = false,
      )
    assertEquals(0, skipResult.updatedCount)
    assertEquals("Locally Edited Title", repository.getAllPersonalOnce().first { it.id == tx.id }.title)

    // 4. Restore into a fresh empty DB imports everything including budgets, savings, debts, and legacy BDT
    val context = ApplicationProvider.getApplicationContext<Context>()
    val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val freshRepo = HisabRepository(freshDb)
      val freshPreview = BackupManager.validateAndPreview(backupJson, freshRepo)
      assertEquals(0, freshPreview.preview.totalDuplicates)
      BackupManager.applyImport(freshPreview.payload!!, freshRepo, DuplicateStrategy.SKIP_DUPLICATES, importSettings = true)
      assertEquals(2, freshRepo.getAllPersonalOnce().size)
      assertEquals(3, freshRepo.getAllWorkOnce().size)
      assertEquals(1, freshRepo.getAllBudgetsOnce().size)
      assertEquals(1, freshRepo.getAllSavingsOnce().size)
      assertEquals(1, freshRepo.getAllDebtsOnce().size)
    } finally {
      freshDb.close()
    }

    // 5. SAR-only CSV export check (no BDT leaked into SAR totals)
    val cats = repository.getAllCategoriesOnce().associateBy { it.id }
    val personalCsv =
      CsvExporter.exportPersonalCsv(
        periodLabel = "May 2026",
        periodKey = "2026-05",
        transactions = AccountingCalculator.filterSarPersonal(repository.getAllPersonalOnce()),
        workEntries = AccountingCalculator.filterSarWork(repository.getAllWorkOnce()),
        budgets = repository.getAllBudgetsOnce(),
        periodSavings = repository.getAllSavingsOnce(),
        allSavings = repository.getAllSavingsOnce(),
        debts = repository.getAllDebtsOnce(),
        categoriesById = cats,
        benefitsRateBps = 1000,
      )
    assertTrue(personalCsv.startsWith("\uFEFF"))
    assertTrue(personalCsv.contains("160.00,0.00,160.00,1000.00,350.00,650.00,200.00,200.00"))
    assertFalse(personalCsv.contains("BDT"))

    val workCsv =
      CsvExporter.exportWorkCsv(
        periodLabel = "May 2026",
        entries = AccountingCalculator.filterSarWork(repository.getAllWorkOnce()),
        benefitsRateBps = 1000,
      )
    assertTrue(workCsv.contains("1600.00,10%,160.00,8,1,1"))
    assertFalse(workCsv.contains("BDT"))

    // 6. PDF Monthly Report generation (SAR only)
    val pdfBytes = ByteArrayOutputStream()
    PdfReportGenerator.generateMonthlyReportPdf(
      outputStream = pdfBytes,
      year = 2026,
      month = 5,
      personalTransactions = AccountingCalculator.filterSarPersonal(repository.getAllPersonalOnce()),
      workEntries = AccountingCalculator.filterSarWork(repository.getAllWorkOnce()),
      monthlyBudgets = repository.getAllBudgetsOnce(),
      savingsRecords = repository.getAllSavingsOnce(),
      debts = repository.getAllDebtsOnce(),
      categoriesById = cats,
      benefitsRateBps = 1000,
    )
    val bytes = pdfBytes.toByteArray()
    assertTrue("PDF should be non-empty", bytes.size > 200)
    assertEquals("%PDF-", String(bytes, 0, 5, Charsets.US_ASCII))
  }

  @Test
  fun `compose UI starts in Bengali with branded header approved Dashboard 4-tab navigation work entry budget and reports`() {
    val viewModel = HisabViewModel(repository)
    composeTestRule.setContent {
      MyHisabApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // 1. Branded header in Bengali default with subtitle & NO "100% Offline • SAR Only" text
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeTestRule.onNodeWithTag("branded_app_header").assertIsDisplayed()
        composeTestRule.onNodeWithText("মাই হিসাব").assertIsDisplayed()
        composeTestRule.onNodeWithText("ব্যক্তিগত হিসাব ও কাজের ট্র্যাকার").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeTestRule.onNodeWithText("১০০% অফলাইন • শুধুমাত্র SAR").assertDoesNotExist()
    composeTestRule.onNodeWithText("100% Offline • SAR Only").assertDoesNotExist()

    // 2. Name Card MUST be completely hidden when no user name is set
    composeTestRule.onNodeWithTag("dashboard_name_card").assertDoesNotExist()

    // 3. Updated Dashboard order: Work Card ABOVE Personal Card -> Separate Recent Transactions empty state
    composeTestRule.onNodeWithTag("dashboard_work_summary_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasTestTag("dashboard_personal_summary_card"))
    composeTestRule.onNodeWithTag("dashboard_personal_summary_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasTestTag("dashboard_recent_empty_card"))
    composeTestRule.onNodeWithTag("dashboard_recent_section_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_recent_empty_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("এখনো কোনো রেকর্ড যোগ করা হয়নি।").assertIsDisplayed()

    // 4. ZERO duplicate shortcut buttons / quick action tiles on Dashboard
    composeTestRule.onNodeWithTag("dashboard_add_personal_btn").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dashboard_add_work_btn").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dashboard_open_reports_btn").assertDoesNotExist()
    composeTestRule.onNodeWithTag("main_fab_add").assertDoesNotExist()

    // 5. Enter user name in Settings -> verify Name Card displays "স্বাগতম, রাহাত" on Dashboard & persists in Room
    composeTestRule.onNodeWithTag("top_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_user_name_input").performTextInput("রাহাত")
    composeTestRule.onNodeWithTag("settings_user_name_save").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.settings.userName == "রাহাত"
    }
    assertEquals("রাহাত", runBlocking { repository.getSettingsOnce().userName })

    // Switch language to English and verify subtitle & Name Card
    composeTestRule.onNodeWithTag("settings_lang_en").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeTestRule.onNodeWithText("Settings & Backup").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeTestRule.onNodeWithTag("settings_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("My Hisab").assertIsDisplayed()
    composeTestRule.onNodeWithText("Personal Finance & Work Tracker").assertIsDisplayed()
    composeTestRule.onNodeWithText("100% Offline • SAR Only").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasTestTag("dashboard_name_card"))
    composeTestRule.onNodeWithTag("dashboard_name_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("স্বাগতম, রাহাত").assertIsDisplayed()

    // Clear name & switch back to Bengali -> verify Name Card is hidden again
    composeTestRule.onNodeWithTag("top_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_user_name_input").performTextClearance()
    composeTestRule.onNodeWithTag("settings_user_name_save").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.settings.userName.isEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lang_bn").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeTestRule.onNodeWithText("সেটিংস ও ব্যাকআপ").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeTestRule.onNodeWithTag("settings_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dashboard_name_card").assertDoesNotExist()

    // 6. Navigate to Work tab, verify removed explanatory text, log SAR 1,600 work entry
    composeTestRule.onNodeWithTag("nav_work").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("কাজের পরিমাণ থেকে বাদ যাবে না।", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("main_fab_add").performClick()
    composeTestRule.waitForIdle()
    // Verify removed explanatory notes under Off Day toggle and Benefits box in Daily Work Entry
    composeTestRule.onNodeWithText("সাপ্তাহিক ছুটির দিন অনুযায়ী স্বয়ংক্রিয়ভাবে নির্বাচিত হয়েছে।").assertDoesNotExist()
    composeTestRule.onNodeWithText("ছুটির দিনে কাজের পরিমাণ ও বেনিফিট ০ হিসেবে গণনা হবে।").assertDoesNotExist()
    composeTestRule.onNodeWithText("কাজের পরিমাণ থেকে বাদ যাবে না।", substring = true).assertDoesNotExist()

    val isOffDayToday = HisabDate.today().dayOfWeekIso() == 1
    if (isOffDayToday) {
      composeTestRule.onNodeWithTag("work_off_day_switch").performClick()
      composeTestRule.waitForIdle()
    }

    composeTestRule.onNodeWithTag("work_amount_input").performTextInput("1600")
    composeTestRule.onNodeWithTag("work_customers_input").performTextInput("12")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("work_save_button").performSemanticsAction(SemanticsActions.OnClick)
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.allWorkEntries.size == 1
    }
    composeTestRule.waitForIdle()

    // Reopen Daily Work Entry for same date -> verify duplicate-date warning is preserved!
    composeTestRule.onNodeWithTag("main_fab_add").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("work_duplicate_warning").assertIsDisplayed()
    composeTestRule.onNodeWithText("বাতিল").performClick()
    composeTestRule.waitForIdle()

    assertEquals(160_000L, viewModel.uiState.value.workMonthSummary.totalWorkAmountMinor)
    assertEquals(16_000L, viewModel.uiState.value.workMonthSummary.benefitsMinor)
    // Benefits automatically flowed into Personal Income
    assertEquals(16_000L, viewModel.uiState.value.personalMonthSummary.totalIncomeMinor)

    composeTestRule.onNodeWithTag("work_lazy_list").performScrollToNode(hasTestTag("work_spreadsheet_table"))
    composeTestRule.onNodeWithTag("work_spreadsheet_table").assertIsDisplayed()

    // 7. Navigate to Personal tab -> verify explanatory notes removed & set Monthly Budget SAR 1,000
    composeTestRule.onNodeWithTag("nav_personal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("personal_income_card").assertIsDisplayed()
    // FAB must NOT appear on Personal Overview (avoids overlapping cards)
    composeTestRule.onNodeWithTag("main_fab_add").assertDoesNotExist()
    composeTestRule.onNodeWithTag("personal_lazy_list").performScrollToNode(hasTestTag("personal_edit_budget_btn"))
    composeTestRule.onNodeWithText("খরচের সীমা — আয় হিসেবে গণনা হয় না।").assertDoesNotExist()
    composeTestRule.onNodeWithTag("personal_edit_budget_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("budget_amount_input").performTextInput("1000")
    composeTestRule.onNodeWithTag("budget_save_button").performSemanticsAction(SemanticsActions.OnClick)
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.personalMonthSummary.budget.budgetMinor == 100_000L
    }
    composeTestRule.onNodeWithTag("personal_lazy_list").performScrollToNode(hasTestTag("personal_debts_overview_card"))
    composeTestRule.onNodeWithText("সঞ্চয় আলাদাভাবে হিসাব হয় (দ্বিগুণ গণনা নয়)।").assertDoesNotExist()
    composeTestRule.onNodeWithText("আলাদাভাবে হিসাব হয় — সাধারণ খরচ হিসেবে দ্বিগুণ গণনা নয়।").assertDoesNotExist()

    // 8. Check Savings and Debts sub-tabs & confirm FAB never overlaps Debt screen
    composeTestRule.onNodeWithTag("personal_lazy_list").performScrollToNode(hasTestTag("personal_subtab_2"))
    composeTestRule.onNodeWithTag("personal_subtab_2").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_savings_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("সঞ্চয় আলাদাভাবে হিসাব হয় (দ্বিগুণ গণনা নয়)।").assertDoesNotExist()
    composeTestRule.onNodeWithTag("main_fab_add").assertDoesNotExist()

    composeTestRule.onNodeWithTag("personal_subtab_3").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_debt_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("আলাদাভাবে হিসাব হয় — সাধারণ খরচ হিসেবে দ্বিগুণ গণনা নয়।").assertDoesNotExist()
    composeTestRule.onNodeWithTag("main_fab_add").assertDoesNotExist()

    // 9. Navigate to Reports & Charts tab (4th tab) and verify Personal + Work report modules render
    composeTestRule.onNodeWithTag("nav_reports").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("reports_module_tab_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("reports_module_tab_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("reports_work_year_summary").assertIsDisplayed()
  }

  @Test
  fun `dashboard recent transactions View All history month switching and debt partial payment without FAB overlap`() {
    val today = HisabDate.today()
    runBlocking {
      repository.savePersonalTransaction(
        date = today,
        title = "Groceries SAR",
        amountMinor = 30_000L,
        type = TransactionType.EXPENSE,
        categoryId = "cat_food",
        notes = "Supermarket",
      )
      repository.saveWorkEntry(
        date = today,
        amountMinor = 160_000L,
        customerCount = 9,
        workStatus = WorkStatus.WORKING_DAY,
        notes = "Full day",
      )
      repository.saveDebtRecord(
        personName = "Imran",
        direction = DebtDirection.OWED_TO_ME,
        amountMinor = 50_000L,
        paidAmountMinor = 10_000L,
        date = today,
      )
    }

    val viewModel = HisabViewModel(repository)
    composeTestRule.setContent {
      MyHisabApp(viewModel = viewModel)
    }

    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.monthRecentActivities.size == 2 &&
        viewModel.uiState.value.debtRecords.size == 1
    }
    composeTestRule.waitForIdle()

    // 1. Dashboard shows combined real Personal + Work recent items below both summary cards
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasTestTag("dashboard_recent_section_header"))
    composeTestRule.onNodeWithTag("dashboard_recent_section_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_recent_empty_card").assertDoesNotExist()

    // 2. Clicking "View All" opens complete Transaction History screen and back returns to Dashboard
    composeTestRule.onNodeWithTag("dashboard_view_all_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("history_lazy_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("history_lazy_list").performScrollToNode(hasText("Groceries SAR"))
    composeTestRule.onNodeWithText("Groceries SAR").assertIsDisplayed()
    composeTestRule.onNodeWithTag("history_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasTestTag("dashboard_personal_summary_card"))
    composeTestRule.onNodeWithTag("dashboard_personal_summary_card").assertIsDisplayed()

    // 3. Changing selected month updates Dashboard summaries and Recent Transactions
    viewModel.previousMonth()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.monthRecentActivities.isEmpty() &&
        viewModel.uiState.value.personalMonthSummary.expenseMinor == 0L &&
        viewModel.uiState.value.workMonthSummary.totalWorkAmountMinor == 0L
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasTestTag("dashboard_recent_empty_card"))
    composeTestRule.onNodeWithTag("dashboard_recent_empty_card").assertIsDisplayed()

    // 4. Debt & Receivables card shows clean aligned Edit/Delete/Payment buttons with ZERO FAB overlap
    val debtId = viewModel.uiState.value.debtRecords.first().id
    composeTestRule.onNodeWithTag("nav_personal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("personal_subtab_3").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("main_fab_add").assertDoesNotExist()
    composeTestRule.onNodeWithTag("personal_lazy_list").performScrollToNode(hasTestTag("debt_card_$debtId"))
    composeTestRule.onNodeWithTag("debt_edit_btn_$debtId").assertExists()
    composeTestRule.onNodeWithTag("debt_delete_btn_$debtId").assertExists()
    composeTestRule.onNodeWithTag("debt_pay_btn_$debtId").assertExists()

    // Record partial payment SAR 150 -> Paid becomes SAR 250, Remaining becomes SAR 250
    viewModel.recordDebtPayment(debtId, 15_000L)
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      val updated = viewModel.uiState.value.debtRecords.firstOrNull { it.id == debtId }
      updated?.paidAmountMinor == 25_000L && updated.remainingMinor == 25_000L
    }
    // Verify debt payment did NOT inflate personal expenses or income
    viewModel.nextMonth()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.selectedMonth == today.month
    }
    assertEquals(30_000L, viewModel.uiState.value.personalMonthSummary.expenseMinor)
    assertEquals(16_000L, viewModel.uiState.value.personalMonthSummary.totalIncomeMinor)
  }
}
