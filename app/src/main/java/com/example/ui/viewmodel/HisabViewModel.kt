package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupManager
import com.example.data.export.BackupValidationBundle
import com.example.data.export.CsvExporter
import com.example.data.export.PdfReportGenerator
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SavingsRecordEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.WorkEntryEntity
import com.example.data.repository.HisabRepository
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.BackupImportResult
import com.example.domain.model.DailyWorkChartPoint
import com.example.domain.model.DebtDirection
import com.example.domain.model.DuplicateStrategy
import com.example.domain.model.HisabDate
import com.example.domain.model.LegacyBdtArchiveStats
import com.example.domain.model.MonthlyBenefitsRow
import com.example.domain.model.MonthlyChartPoint
import com.example.domain.model.PersonalPeriodReportRow
import com.example.domain.model.PersonalReportPeriod
import com.example.domain.model.PersonalSarSummary
import com.example.domain.model.RecentActivityItem
import com.example.domain.model.SaveWorkEntryResult
import com.example.domain.model.SavingsDirection
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkPeriodReportRow
import com.example.domain.model.WorkReportPeriod
import com.example.domain.model.WorkSarSummary
import com.example.domain.model.WorkStatus
import com.example.domain.model.MoneyMath
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PersonalFilterState(
  val query: String = "",
  val typeFilter: TransactionType? = null, // null = All, EXPENSE, or INCOME
  val categoryIdFilter: String? = null,
  val exactDateFilter: HisabDate? = null,
  val reportPeriod: PersonalReportPeriod = PersonalReportPeriod.MONTHLY,
)

data class HisabUiState(
  val selectedYear: Int = HisabDate.today().year,
  val selectedMonth: Int = HisabDate.today().month,
  val settings: SettingsEntity = SettingsEntity(),
  val categories: List<CategoryEntity> = emptyList(),
  // SAR-only active lists (any legacy BDT rows stay safely preserved in DB & backups)
  val allPersonalTransactions: List<PersonalTransactionEntity> = emptyList(),
  val monthPersonalTransactions: List<PersonalTransactionEntity> = emptyList(),
  val filteredPersonalTransactions: List<PersonalTransactionEntity> = emptyList(),
  val allMonthlyBudgets: List<MonthlyBudgetEntity> = emptyList(),
  val allSavingsRecords: List<SavingsRecordEntity> = emptyList(),
  val monthSavingsRecords: List<SavingsRecordEntity> = emptyList(),
  val debtRecords: List<DebtRecordEntity> = emptyList(),
  val allWorkEntries: List<WorkEntryEntity> = emptyList(),
  val monthWorkEntries: List<WorkEntryEntity> = emptyList(),
  val personalFilter: PersonalFilterState = PersonalFilterState(),
  val workReportPeriod: WorkReportPeriod = WorkReportPeriod.MONTHLY,
  // Unified SAR-only Summaries shared across Dashboard, Personal, Work, Reports, and Charts
  val personalMonthSummary: PersonalSarSummary = PersonalSarSummary(),
  val personalYearSummary: PersonalSarSummary = PersonalSarSummary(),
  val workMonthSummary: WorkSarSummary = WorkSarSummary(),
  val workYearSummary: WorkSarSummary = WorkSarSummary(),
  val monthlyBenefitsForYear: List<MonthlyBenefitsRow> = emptyList(),
  val personalReportRows: List<PersonalPeriodReportRow> = emptyList(),
  val workReportRows: List<WorkPeriodReportRow> = emptyList(),
  val yearlyChartPoints: List<MonthlyChartPoint> = emptyList(),
  val dailyWorkChartPoints: List<DailyWorkChartPoint> = emptyList(),
  val monthRecentActivities: List<RecentActivityItem> = emptyList(),
  val allRecentActivities: List<RecentActivityItem> = emptyList(),
  val legacyBdtStats: LegacyBdtArchiveStats = LegacyBdtArchiveStats(),
) {
  val language: AppLanguage
    get() = AppLanguage.fromCode(settings.languageCode)

  val themeMode: ThemeMode
    get() = ThemeMode.fromKey(settings.themeMode)

  val categoriesById: Map<String, CategoryEntity>
    get() = categories.associateBy { it.id }

  val selectedYearMonthKey: String
    get() = HisabDate.yearMonthKey(selectedYear, selectedMonth)
}

private data class PeriodSelection(val year: Int, val month: Int)

private data class PrimaryDbSnapshot(
  val settings: SettingsEntity,
  val categories: List<CategoryEntity>,
  val personal: List<PersonalTransactionEntity>,
  val work: List<WorkEntryEntity>,
)

private data class SecondaryDbSnapshot(
  val budgets: List<MonthlyBudgetEntity>,
  val savings: List<SavingsRecordEntity>,
  val debts: List<DebtRecordEntity>,
)

class HisabViewModel(private val repository: HisabRepository) : ViewModel() {

  private val today = HisabDate.today()
  private val _period = MutableStateFlow(PeriodSelection(today.year, today.month))
  private val _personalFilter = MutableStateFlow(PersonalFilterState())
  private val _workReportPeriod = MutableStateFlow(WorkReportPeriod.MONTHLY)

  private val _pendingImportBundle = MutableStateFlow<BackupValidationBundle?>(null)
  val pendingImportBundle: StateFlow<BackupValidationBundle?> = _pendingImportBundle.asStateFlow()

  private val _userMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val userMessages: SharedFlow<String> = _userMessages.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.ensureDefaultsInitialized()
    }
  }

  private val primaryDbFlow =
    combine(
      repository.settings,
      repository.categories,
      repository.personalTransactions,
      repository.workEntries,
    ) { settings, categories, personal, work ->
      PrimaryDbSnapshot(settings, categories, personal, work)
    }

  private val secondaryDbFlow =
    combine(
      repository.monthlyBudgets,
      repository.savingsRecords,
      repository.debtRecords,
    ) { budgets, savings, debts ->
      SecondaryDbSnapshot(budgets, savings, debts)
    }

  val uiState: StateFlow<HisabUiState> =
    combine(
      primaryDbFlow,
      secondaryDbFlow,
      _period,
      _personalFilter,
      _workReportPeriod,
    ) { primary, secondary, period, pFilter, wReportPeriod ->
      val catMap = primary.categories.associateBy { it.id }
      val rateBps = primary.settings.benefitsRateBps
      val ymKey = HisabDate.yearMonthKey(period.year, period.month)
      val yrPrefix = "%04d-".format(period.year)

      // Legacy BDT preservation counter (never deleted, excluded from active SAR calculations)
      val legacyBdt =
        AccountingCalculator.computeLegacyBdtStats(
          personal = primary.personal,
          work = primary.work,
          debts = secondary.debts,
          savings = secondary.savings,
        )

      // Active SAR-only slices
      val sarPersonalAll =
        AccountingCalculator.filterSarPersonal(primary.personal).filter {
          val t = TransactionType.fromKey(it.type)
          t == TransactionType.INCOME || t == TransactionType.EXPENSE
        }
      val sarWorkAll = AccountingCalculator.filterSarWork(primary.work)
      val sarBudgetsAll = AccountingCalculator.filterSarBudgets(secondary.budgets)
      val sarSavingsAll = AccountingCalculator.filterSarSavings(secondary.savings)
      val sarDebtsAll = AccountingCalculator.filterSarDebts(secondary.debts)

      val monthPersonal = AccountingCalculator.filterPersonalByMonth(sarPersonalAll, period.year, period.month)
      val yearPersonal = AccountingCalculator.filterPersonalByYear(sarPersonalAll, period.year)
      val monthWork = AccountingCalculator.filterWorkByMonth(sarWorkAll, period.year, period.month)
      val yearWork = AccountingCalculator.filterWorkByYear(sarWorkAll, period.year)
      val monthBudgets = sarBudgetsAll.filter { it.yearMonth == ymKey }
      val yearBudgets = sarBudgetsAll.filter { it.yearMonth.startsWith(yrPrefix) }
      val monthSavings = AccountingCalculator.filterSavingsByMonth(sarSavingsAll, period.year, period.month)
      val yearSavings = AccountingCalculator.filterSavingsByYear(sarSavingsAll, period.year)

      val queryLower = pFilter.query.trim().lowercase()
      val filteredPersonal =
        monthPersonal.filter { tx ->
          val matchesType = pFilter.typeFilter == null || TransactionType.fromKey(tx.type) == pFilter.typeFilter
          val matchesCat = pFilter.categoryIdFilter == null || tx.categoryId == pFilter.categoryIdFilter
          val matchesDate = pFilter.exactDateFilter == null || tx.dateIso == pFilter.exactDateFilter.toIso()
          val cat = catMap[tx.categoryId]
          val matchesQuery =
            queryLower.isEmpty() ||
              tx.title.lowercase().contains(queryLower) ||
              tx.notes.lowercase().contains(queryLower) ||
              (cat?.nameEn?.lowercase()?.contains(queryLower) == true) ||
              (cat?.nameBn?.contains(pFilter.query.trim()) == true)
          matchesType && matchesCat && matchesDate && matchesQuery
        }

      val workMonthSummary = AccountingCalculator.computeWorkSummary(monthWork, rateBps)
      val workYearSummary = AccountingCalculator.computeWorkSummary(yearWork, rateBps)

      val personalMonthSummary =
        AccountingCalculator.computePersonalSummary(
          periodKey = ymKey,
          periodTransactions = monthPersonal,
          periodWorkEntries = monthWork,
          periodBudgets = monthBudgets,
          periodSavings = monthSavings,
          allSavings = sarSavingsAll,
          allDebts = sarDebtsAll,
          categoriesById = catMap,
          benefitsRateBps = rateBps,
        )

      val personalYearSummary =
        AccountingCalculator.computePersonalSummary(
          periodKey = "${period.year}",
          periodTransactions = yearPersonal,
          periodWorkEntries = yearWork,
          periodBudgets = yearBudgets,
          periodSavings = yearSavings,
          allSavings = sarSavingsAll,
          allDebts = sarDebtsAll,
          categoriesById = catMap,
          benefitsRateBps = rateBps,
        )

      val monthlyBenefits =
        AccountingCalculator.computeMonthlyBenefitsForYear(
          allWorkEntries = sarWorkAll,
          year = period.year,
          benefitsRateBps = rateBps,
        )

      val personalReportRows =
        AccountingCalculator.computePersonalReportRows(
          period = pFilter.reportPeriod,
          allPersonal = sarPersonalAll,
          allWork = sarWorkAll,
          allBudgets = sarBudgetsAll,
          allSavings = sarSavingsAll,
          allDebts = sarDebtsAll,
          categoriesById = catMap,
          selectedYear = period.year,
          selectedMonth = period.month,
          benefitsRateBps = rateBps,
        )

      val workReportRows =
        AccountingCalculator.computeWorkReportRows(
          period = wReportPeriod,
          allEntries = sarWorkAll,
          selectedYear = period.year,
          selectedMonth = period.month,
          benefitsRateBps = rateBps,
        )

      val yearlyCharts =
        AccountingCalculator.computeYearlyMonthlyChartSeries(
          year = period.year,
          allPersonal = sarPersonalAll,
          allWork = sarWorkAll,
          allBudgets = sarBudgetsAll,
          allSavings = sarSavingsAll,
          allDebts = sarDebtsAll,
          categoriesById = catMap,
          benefitsRateBps = rateBps,
        )

      val dailyWorkCharts =
        AccountingCalculator.computeDailyWorkChartSeries(
          year = period.year,
          month = period.month,
          allWork = sarWorkAll,
          benefitsRateBps = rateBps,
        )

      fun buildRecentActivities(
        personalList: List<PersonalTransactionEntity>,
        workList: List<WorkEntryEntity>,
      ): List<RecentActivityItem> {
        val personalItems =
          personalList.map { tx ->
            val cat = catMap[tx.categoryId]
            RecentActivityItem.PersonalEntry(
              id = tx.id,
              dateIso = tx.dateIso,
              updatedAt = tx.updatedAt,
              title = tx.title,
              categoryNameEn = cat?.nameEn ?: "Personal",
              categoryNameBn = cat?.nameBn ?: "ব্যক্তিগত",
              iconKey = cat?.iconKey ?: "label",
              colorHex = cat?.colorHex ?: 0xFF0E7490L,
              type = TransactionType.fromKey(tx.type) ?: TransactionType.EXPENSE,
              amountMinor = tx.amountMinor,
              notes = tx.notes,
            )
          }
        val workItems =
          workList.map { entry ->
            val status = WorkStatus.fromKey(entry.workStatus) ?: WorkStatus.WORKING_DAY
            val benefits =
              if (status == WorkStatus.WORKING_DAY) {
                MoneyMath.calculateBenefitsMinor(entry.amountMinor, rateBps)
              } else {
                0L
              }
            RecentActivityItem.WorkRecord(
              id = entry.id,
              dateIso = entry.dateIso,
              updatedAt = entry.updatedAt,
              dayOfWeek = entry.dayOfWeek,
              workStatus = status,
              amountMinor = entry.amountMinor,
              benefitsMinor = benefits,
              customerCount = entry.customerCount,
              notes = entry.notes,
            )
          }
        return (personalItems + workItems).sortedWith(
          compareByDescending<RecentActivityItem> { it.dateIso }
            .thenByDescending { it.updatedAt }
        )
      }

      val monthRecentActivities = buildRecentActivities(monthPersonal, monthWork)
      val allRecentActivities = buildRecentActivities(sarPersonalAll, sarWorkAll)

      HisabUiState(
        selectedYear = period.year,
        selectedMonth = period.month,
        settings = primary.settings,
        categories = primary.categories.filter { !it.type.equals("SAVINGS", ignoreCase = true) },
        allPersonalTransactions = sarPersonalAll,
        monthPersonalTransactions = monthPersonal,
        filteredPersonalTransactions = filteredPersonal,
        allMonthlyBudgets = sarBudgetsAll,
        allSavingsRecords = sarSavingsAll,
        monthSavingsRecords = monthSavings,
        debtRecords = sarDebtsAll,
        allWorkEntries = sarWorkAll,
        monthWorkEntries = monthWork,
        personalFilter = pFilter,
        workReportPeriod = wReportPeriod,
        personalMonthSummary = personalMonthSummary,
        personalYearSummary = personalYearSummary,
        workMonthSummary = workMonthSummary,
        workYearSummary = workYearSummary,
        monthlyBenefitsForYear = monthlyBenefits,
        personalReportRows = personalReportRows,
        workReportRows = workReportRows,
        yearlyChartPoints = yearlyCharts,
        dailyWorkChartPoints = dailyWorkCharts,
        monthRecentActivities = monthRecentActivities,
        allRecentActivities = allRecentActivities,
        legacyBdtStats = legacyBdt,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = HisabUiState(),
    )

  // --- Month / Year Selection ---

  fun selectMonthYear(year: Int, month: Int) {
    _period.value = PeriodSelection(year.coerceIn(1990, 2100), month.coerceIn(1, 12))
  }

  fun previousMonth() {
    val cur = _period.value
    if (cur.month == 1) selectMonthYear(cur.year - 1, 12) else selectMonthYear(cur.year, cur.month - 1)
  }

  fun nextMonth() {
    val cur = _period.value
    if (cur.month == 12) selectMonthYear(cur.year + 1, 1) else selectMonthYear(cur.year, cur.month + 1)
  }

  fun jumpToCurrentMonth() {
    val now = HisabDate.today()
    selectMonthYear(now.year, now.month)
  }

  // --- Personal Filters & Reports Period ---

  fun updateSearchQuery(query: String) {
    _personalFilter.value = _personalFilter.value.copy(query = query)
  }

  fun setTypeFilter(type: TransactionType?) {
    _personalFilter.value = _personalFilter.value.copy(typeFilter = type)
  }

  fun setCategoryFilter(categoryId: String?) {
    _personalFilter.value = _personalFilter.value.copy(categoryIdFilter = categoryId)
  }

  fun setExactDateFilter(date: HisabDate?) {
    _personalFilter.value = _personalFilter.value.copy(exactDateFilter = date)
  }

  fun clearPersonalFilters() {
    _personalFilter.value = PersonalFilterState(reportPeriod = _personalFilter.value.reportPeriod)
  }

  fun setPersonalReportPeriod(period: PersonalReportPeriod) {
    _personalFilter.value = _personalFilter.value.copy(reportPeriod = period)
  }

  fun setWorkReportPeriod(period: WorkReportPeriod) {
    _workReportPeriod.value = period
  }

  // --- Personal Transactions CRUD (SAR Only: EXPENSE or Manual INCOME) ---

  fun savePersonalTransaction(
    id: String?,
    date: HisabDate,
    title: String,
    amountMinor: Long,
    type: TransactionType,
    categoryId: String,
    notes: String,
  ) {
    viewModelScope.launch {
      repository.savePersonalTransaction(
        id = id,
        date = date,
        title = title,
        amountMinor = amountMinor,
        type = type,
        categoryId = categoryId,
        notes = notes,
      )
      selectMonthYear(date.year, date.month)
    }
  }

  fun deletePersonalTransaction(id: String) {
    viewModelScope.launch { repository.deletePersonalTransaction(id) }
  }

  // --- Monthly Budget CRUD (Independent per YYYY-MM) ---

  fun saveMonthlyBudget(year: Int, month: Int, budgetMinor: Long, notes: String = "") {
    viewModelScope.launch {
      repository.saveMonthlyBudget(year = year, month = month, budgetMinor = budgetMinor, notes = notes)
    }
  }

  fun deleteMonthlyBudget(year: Int, month: Int) {
    viewModelScope.launch { repository.deleteMonthlyBudget(year, month) }
  }

  // --- Dedicated Savings CRUD (SAR Only) ---

  fun saveSavingsRecord(
    id: String?,
    date: HisabDate,
    title: String,
    direction: SavingsDirection,
    amountMinor: Long,
    notes: String,
  ) {
    viewModelScope.launch {
      repository.saveSavingsRecord(
        id = id,
        date = date,
        title = title,
        direction = direction,
        amountMinor = amountMinor,
        notes = notes,
      )
      selectMonthYear(date.year, date.month)
    }
  }

  fun deleteSavingsRecord(id: String) {
    viewModelScope.launch { repository.deleteSavingsRecord(id) }
  }

  // --- Categories ---

  fun addCustomCategory(nameEn: String, nameBn: String, type: String, colorHex: Long) {
    viewModelScope.launch {
      repository.addCustomCategory(nameEn = nameEn, nameBn = nameBn, type = type, colorHex = colorHex)
    }
  }

  fun deleteCustomCategory(id: String) {
    viewModelScope.launch { repository.deleteCustomCategory(id) }
  }

  // --- Debt CRUD (SAR Only, with partial payment support) ---

  fun saveDebt(
    id: String?,
    personName: String,
    direction: DebtDirection,
    amountMinor: Long,
    paidAmountMinor: Long,
    date: HisabDate,
    dueDate: HisabDate?,
    isSettled: Boolean,
    notes: String,
  ) {
    viewModelScope.launch {
      repository.saveDebtRecord(
        id = id,
        personName = personName,
        direction = direction,
        amountMinor = amountMinor,
        paidAmountMinor = paidAmountMinor,
        date = date,
        dueDate = dueDate,
        isSettled = isSettled,
        notes = notes,
      )
    }
  }

  fun recordDebtPayment(id: String, paymentMinor: Long) {
    viewModelScope.launch { repository.recordDebtPayment(id, paymentMinor) }
  }

  fun toggleDebtSettled(id: String) {
    viewModelScope.launch { repository.toggleDebtSettled(id) }
  }

  fun deleteDebt(id: String) {
    viewModelScope.launch { repository.deleteDebtRecord(id) }
  }

  // --- Work Entry CRUD (SAR Only, Work Records Only) ---

  fun saveWorkEntry(
    id: String?,
    date: HisabDate,
    amountMinor: Long,
    customerCount: Int,
    workStatus: WorkStatus,
    notes: String,
    onResult: (SaveWorkEntryResult) -> Unit,
  ) {
    viewModelScope.launch {
      val result =
        repository.saveWorkEntry(
          id = id,
          date = date,
          amountMinor = amountMinor,
          customerCount = customerCount,
          workStatus = workStatus,
          notes = notes,
        )
      if (result is SaveWorkEntryResult.Success) {
        selectMonthYear(date.year, date.month)
      }
      onResult(result)
    }
  }

  fun deleteWorkEntry(id: String) {
    viewModelScope.launch { repository.deleteWorkEntry(id) }
  }

  // --- Settings ---

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { repository.setLanguage(language) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun setWeeklyOffDay(isoDay: Int) {
    viewModelScope.launch { repository.setWeeklyOffDay(isoDay) }
  }

  fun setBenefitsRateBps(bps: Int) {
    viewModelScope.launch { repository.setBenefitsRateBps(bps) }
  }

  fun setUserName(name: String) {
    viewModelScope.launch { repository.setUserName(name) }
  }

  // --- Backup, Restore, CSV & PDF ---

  suspend fun buildBackupJson(): String =
    withContext(Dispatchers.IO) {
      val json = BackupManager.exportToJson(repository)
      repository.markLastBackupNow()
      json
    }

  fun previewImportJson(jsonContent: String) {
    viewModelScope.launch {
      val bundle = withContext(Dispatchers.IO) { BackupManager.validateAndPreview(jsonContent, repository) }
      _pendingImportBundle.value = bundle
    }
  }

  fun dismissImportPreview() {
    _pendingImportBundle.value = null
  }

  fun confirmImport(strategy: DuplicateStrategy, importSettings: Boolean, onDone: (BackupImportResult) -> Unit) {
    val payload = _pendingImportBundle.value?.payload ?: return
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          BackupManager.applyImport(payload, repository, strategy, importSettings)
        }
      _pendingImportBundle.value = null
      onDone(result)
    }
  }

  fun buildPersonalCsv(): String {
    val state = uiState.value
    val isYearly = state.personalFilter.reportPeriod == PersonalReportPeriod.YEARLY
    val yrPrefix = "%04d-".format(state.selectedYear)
    val txs =
      if (isYearly) AccountingCalculator.filterPersonalByYear(state.allPersonalTransactions, state.selectedYear)
      else state.monthPersonalTransactions
    val work =
      if (isYearly) AccountingCalculator.filterWorkByYear(state.allWorkEntries, state.selectedYear)
      else state.monthWorkEntries
    val budgets =
      if (isYearly) state.allMonthlyBudgets.filter { it.yearMonth.startsWith(yrPrefix) }
      else state.allMonthlyBudgets.filter { it.yearMonth == state.selectedYearMonthKey }
    val savings =
      if (isYearly) AccountingCalculator.filterSavingsByYear(state.allSavingsRecords, state.selectedYear)
      else state.monthSavingsRecords
    val periodLabel =
      if (isYearly) "Year ${state.selectedYear}"
      else "${AccountingCalculator.monthNameEn(state.selectedMonth)} ${state.selectedYear}"
    val periodKey = if (isYearly) "${state.selectedYear}" else state.selectedYearMonthKey
    return CsvExporter.exportPersonalCsv(
      periodLabel = periodLabel,
      periodKey = periodKey,
      transactions = txs,
      workEntries = work,
      budgets = budgets,
      periodSavings = savings,
      allSavings = state.allSavingsRecords,
      debts = state.debtRecords,
      categoriesById = state.categoriesById,
      benefitsRateBps = state.settings.benefitsRateBps,
    )
  }

  fun buildWorkCsv(): String {
    val state = uiState.value
    val isYearly = state.workReportPeriod == WorkReportPeriod.YEARLY || state.workReportPeriod == WorkReportPeriod.MONTHLY
    val entries =
      if (isYearly) AccountingCalculator.filterWorkByYear(state.allWorkEntries, state.selectedYear)
      else state.monthWorkEntries
    val periodLabel =
      if (isYearly) "Year ${state.selectedYear}"
      else "${AccountingCalculator.monthNameEn(state.selectedMonth)} ${state.selectedYear}"
    return CsvExporter.exportWorkCsv(periodLabel, entries, state.settings.benefitsRateBps)
  }

  suspend fun writeMonthlyPdf(outputStream: OutputStream) {
    val state = uiState.value
    withContext(Dispatchers.IO) {
      PdfReportGenerator.generateMonthlyReportPdf(
        outputStream = outputStream,
        year = state.selectedYear,
        month = state.selectedMonth,
        personalTransactions = state.allPersonalTransactions,
        workEntries = state.allWorkEntries,
        monthlyBudgets = state.allMonthlyBudgets,
        savingsRecords = state.allSavingsRecords,
        debts = state.debtRecords,
        categoriesById = state.categoriesById,
        benefitsRateBps = state.settings.benefitsRateBps,
      )
    }
  }

  fun emitMessage(message: String) {
    _userMessages.tryEmit(message)
  }

  class Factory(private val repository: HisabRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      require(modelClass.isAssignableFrom(HisabViewModel::class.java))
      return HisabViewModel(repository) as T
    }
  }
}
