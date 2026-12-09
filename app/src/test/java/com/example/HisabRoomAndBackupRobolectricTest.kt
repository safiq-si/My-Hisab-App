package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupManager
import com.example.data.export.CsvExporter
import com.example.data.export.PdfReportGenerator
import com.example.data.local.AppDatabase
import com.example.data.repository.HisabRepository
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.DuplicateStrategy
import com.example.domain.model.HisabDate
import com.example.domain.model.SaveWorkEntryResult
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkStatus
import com.example.ui.screens.MyHisabApp
import com.example.ui.viewmodel.HisabViewModel
import java.io.ByteArrayOutputStream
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
  fun `fresh database has default categories and zero demo transactions`() = runBlocking {
    assertEquals(8, repository.getAllCategoriesOnce().size)
    assertTrue(repository.getAllPersonalOnce().isEmpty())
    assertTrue(repository.getAllWorkOnce().isEmpty())
    assertTrue(repository.getAllDebtsOnce().isEmpty())
    val settings = repository.getSettingsOnce()
    assertEquals(1, settings.weeklyOffDay) // Monday default
    assertEquals(1000, settings.benefitsRateBps) // 10% default
  }

  @Test
  fun `work ledger blocks duplicate same date and currency but allows second currency on same date`() = runBlocking {
    val leapDate = HisabDate(2024, 2, 29)
    val firstSar =
      repository.saveWorkEntry(
        date = leapDate,
        currency = CurrencyCode.SAR,
        amountMinor = 250_00L,
        customerCount = 12,
        workStatus = WorkStatus.WORKING_DAY,
        notes = "Leap day SAR",
      )
    assertTrue(firstSar is SaveWorkEntryResult.Success)

    // Duplicate SAR on same date must be rejected
    val dupSar =
      repository.saveWorkEntry(
        date = leapDate,
        currency = CurrencyCode.SAR,
        amountMinor = 100_00L,
        customerCount = 5,
        workStatus = WorkStatus.WORKING_DAY,
        notes = "Accidental duplicate",
      )
    assertTrue(dupSar is SaveWorkEntryResult.DuplicateDateCurrency)

    // BDT on same date must succeed
    val sameDateBdt =
      repository.saveWorkEntry(
        date = leapDate,
        currency = CurrencyCode.BDT,
        amountMinor = 800_000L,
        customerCount = 4,
        workStatus = WorkStatus.WORKING_DAY,
        notes = "Same date BDT",
      )
    assertTrue(sameDateBdt is SaveWorkEntryResult.Success)
    assertEquals(2, repository.getAllWorkOnce().size)

    // Edit existing SAR entry works cleanly and off-day sets amount/customers to 0
    val sarEntry = repository.findWorkEntryByDateAndCurrency(leapDate, CurrencyCode.SAR)!!
    assertEquals(4, sarEntry.dayOfWeek) // Thursday
    val edited =
      repository.saveWorkEntry(
        id = sarEntry.id,
        date = leapDate,
        currency = CurrencyCode.SAR,
        amountMinor = 999_00L,
        customerCount = 10,
        workStatus = WorkStatus.OFF_DAY,
        notes = "Converted to Off Day",
      )
    assertTrue(edited is SaveWorkEntryResult.Success)
    val updatedSar = repository.findWorkEntryByDateAndCurrency(leapDate, CurrencyCode.SAR)!!
    assertEquals(0L, updatedSar.amountMinor)
    assertEquals(0, updatedSar.customerCount)
    assertEquals("OFF_DAY", updatedSar.workStatus)

    // Delete works
    repository.deleteWorkEntry(updatedSar.id)
    assertEquals(1, repository.getAllWorkOnce().size)
  }

  @Test
  fun `personal transactions debts edit delete and separate currency totals work accurately`() = runBlocking {
    val tx1 =
      repository.savePersonalTransaction(
        date = HisabDate(2026, 4, 10),
        title = "Groceries",
        amountMinor = 15_550L,
        currency = CurrencyCode.SAR,
        type = TransactionType.EXPENSE,
        categoryId = "cat_food",
        notes = "Weekly groceries",
      )
    val tx2 =
      repository.savePersonalTransaction(
        date = HisabDate(2026, 4, 12),
        title = "Home Expense",
        amountMinor = 500_000L,
        currency = CurrencyCode.BDT,
        type = TransactionType.EXPENSE,
        categoryId = "cat_rent",
        notes = "Dhaka rent",
      )

    // Edit tx1
    repository.savePersonalTransaction(
      id = tx1.id,
      date = HisabDate(2026, 4, 10),
      title = "Groceries Updated",
      amountMinor = 20_000L,
      currency = CurrencyCode.SAR,
      type = TransactionType.EXPENSE,
      categoryId = "cat_food",
      notes = "Edited",
    )

    val debt =
      repository.saveDebtRecord(
        personName = "Hasan",
        direction = DebtDirection.OWED_TO_ME,
        amountMinor = 40_000L,
        currency = CurrencyCode.SAR,
        date = HisabDate(2026, 4, 1),
      )

    val cats = repository.getAllCategoriesOnce().associateBy { it.id }
    val allTx = repository.getAllPersonalOnce()
    val allDebts = repository.getAllDebtsOnce()
    val sarSummary = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, allTx, allDebts, cats)
    val bdtSummary = AccountingCalculator.computePersonalSummary(CurrencyCode.BDT, allTx, allDebts, cats)

    assertEquals(20_000L, sarSummary.expenseMinor)
    assertEquals(40_000L, sarSummary.owedToMeMinor)
    assertEquals(500_000L, bdtSummary.expenseMinor)
    assertEquals(0L, bdtSummary.owedToMeMinor)

    // Settle debt removes it from active debt total
    repository.toggleDebtSettled(debt.id)
    val afterSettle = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, allTx, repository.getAllDebtsOnce(), cats)
    assertEquals(0L, afterSettle.owedToMeMinor)

    // Delete tx2
    repository.deletePersonalTransaction(tx2.id)
    assertEquals(1, repository.getAllPersonalOnce().size)
  }

  @Test
  fun `backup export validate preview duplicate handling CSV and PDF generation work offline`() = runBlocking {
    val tx =
      repository.savePersonalTransaction(
        date = HisabDate(2026, 5, 10),
        title = "রাতের খাবার",
        amountMinor = 3_500L,
        currency = CurrencyCode.SAR,
        type = TransactionType.EXPENSE,
        categoryId = "cat_food",
        notes = "বাংলা নোট",
      )
    repository.saveWorkEntry(
      date = HisabDate(2026, 5, 10),
      currency = CurrencyCode.SAR,
      amountMinor = 40_000L,
      customerCount = 8,
      workStatus = WorkStatus.WORKING_DAY,
      notes = "Busy Sunday",
    )
    repository.saveWorkEntry(
      date = HisabDate(2026, 5, 11),
      currency = CurrencyCode.SAR,
      amountMinor = 0L,
      customerCount = 0,
      workStatus = WorkStatus.OFF_DAY,
      notes = "Weekly off",
    )
    repository.saveWorkEntry(
      date = HisabDate(2026, 5, 10),
      currency = CurrencyCode.BDT,
      amountMinor = 1_000_000L,
      customerCount = 3,
      workStatus = WorkStatus.WORKING_DAY,
      notes = "BDT side work",
    )
    repository.setBenefitsRateBps(1000)

    // 1. Export JSON
    val backupJson = BackupManager.exportToJson(repository)
    assertTrue(backupJson.contains("\"schemaVersion\": 1"))
    assertTrue(backupJson.contains("রাতের খাবার"))

    // 2. Validate invalid JSON safely fails
    val invalidBundle = BackupManager.validateAndPreview("{not valid json", repository)
    assertFalse(invalidBundle.preview.isValid)
    assertTrue(invalidBundle.preview.errors.isNotEmpty())

    // 3. Modify existing transaction locally, then preview & restore with SKIP_DUPLICATES -> must NOT overwrite!
    repository.savePersonalTransaction(
      id = tx.id,
      date = HisabDate(2026, 5, 10),
      title = "Locally Edited Title",
      amountMinor = 9_900L,
      currency = CurrencyCode.SAR,
      type = TransactionType.EXPENSE,
      categoryId = "cat_food",
      notes = "Keep me",
    )
    val previewBundle = BackupManager.validateAndPreview(backupJson, repository)
    assertTrue(previewBundle.preview.isValid)
    assertEquals(1, previewBundle.preview.duplicatePersonalTransactions)
    assertEquals(3, previewBundle.preview.duplicateWorkEntries)

    val skipResult =
      BackupManager.applyImport(
        payload = previewBundle.payload!!,
        repository = repository,
        strategy = DuplicateStrategy.SKIP_DUPLICATES,
        importSettings = false,
      )
    assertEquals(0, skipResult.updatedCount)
    assertTrue(skipResult.skippedCount >= 4)
    val preservedTx = repository.getAllPersonalOnce().first { it.id == tx.id }
    assertEquals("Locally Edited Title", preservedTx.title)
    assertEquals(9_900L, preservedTx.amountMinor)

    // 4. Restore into a fresh empty DB imports everything cleanly
    val context = ApplicationProvider.getApplicationContext<Context>()
    val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val freshRepo = HisabRepository(freshDb)
      val freshPreview = BackupManager.validateAndPreview(backupJson, freshRepo)
      assertEquals(0, freshPreview.preview.totalDuplicates)
      val freshImport =
        BackupManager.applyImport(
          payload = freshPreview.payload!!,
          repository = freshRepo,
          strategy = DuplicateStrategy.SKIP_DUPLICATES,
          importSettings = true,
        )
      assertEquals(1, freshRepo.getAllPersonalOnce().size)
      assertEquals(3, freshRepo.getAllWorkOnce().size)
      assertTrue(freshImport.settingsApplied)
    } finally {
      freshDb.close()
    }

    // 5. CSV Export verification
    val cats = repository.getAllCategoriesOnce().associateBy { it.id }
    val personalCsv = CsvExporter.exportPersonalCsv("May 2026", repository.getAllPersonalOnce(), repository.getAllDebtsOnce(), cats)
    assertTrue(personalCsv.startsWith("\uFEFF"))
    assertTrue(personalCsv.contains("SAR,0.00,99.00"))
    val workCsv = CsvExporter.exportWorkCsv("May 2026", repository.getAllWorkOnce(), 1000)
    assertTrue(workCsv.contains("SAR,400.00,400.00,40.00,8,1,1"))
    assertTrue(workCsv.contains("BDT,10000.00,10000.00,1000.00,3,1,0"))

    // 6. PDF Monthly Report generation verification
    val pdfBytes = ByteArrayOutputStream()
    PdfReportGenerator.generateMonthlyReportPdf(
      outputStream = pdfBytes,
      year = 2026,
      month = 5,
      personalTransactions = repository.getAllPersonalOnce(),
      workEntries = repository.getAllWorkOnce(),
      debts = repository.getAllDebtsOnce(),
      categoriesById = cats,
      benefitsRateBps = 1000,
    )
    val bytes = pdfBytes.toByteArray()
    assertTrue("PDF should be non-empty", bytes.size > 200)
    assertEquals("%PDF-", String(bytes, 0, 5, Charsets.US_ASCII))
  }

  @Test
  fun `compose UI navigation bilingual toggle and adding work entry work end to end`() {
    val viewModel = HisabViewModel(repository)
    composeTestRule.setContent {
      MyHisabApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // Dashboard renders with combined overview card
    composeTestRule.onNodeWithTag("dashboard_combined_overview_card").assertIsDisplayed()

    // Navigate to Settings and switch language to Bengali, then back to English
    composeTestRule.onNodeWithTag("top_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_lang_bn").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeTestRule.onNodeWithText("সেটিংস ও ব্যাকআপ").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }

    composeTestRule.onNodeWithTag("settings_lang_en").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeTestRule.onNodeWithText("Settings & Backup").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeTestRule.onNodeWithTag("settings_back_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Work section and open Add Work Entry dialog
    composeTestRule.onNodeWithTag("nav_work").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("main_fab_add").performClick()
    composeTestRule.waitForIdle()

    // Enter amount and customers and save
    composeTestRule.onNodeWithTag("work_amount_input").performTextInput("500")
    composeTestRule.onNodeWithTag("work_customers_input").performTextInput("10")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("work_save_button").performSemanticsAction(SemanticsActions.OnClick)
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      viewModel.uiState.value.allWorkEntries.size == 1
    }
    composeTestRule.waitForIdle()
    val savedWork = viewModel.uiState.value.allWorkEntries.first()
    assertEquals(50_000L, savedWork.amountMinor)
    assertEquals(10, savedWork.customerCount)

    // Scroll to spreadsheet table and verify it is displayed
    composeTestRule.onNodeWithTag("work_lazy_list").performScrollToNode(
      androidx.compose.ui.test.hasTestTag("work_spreadsheet_table")
    )
    composeTestRule.onNodeWithTag("work_spreadsheet_table").assertIsDisplayed()

    // Navigate to Personal section and verify sub-tabs work
    composeTestRule.onNodeWithTag("nav_personal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("personal_subtab_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_debt_button").assertIsDisplayed()
  }
}
