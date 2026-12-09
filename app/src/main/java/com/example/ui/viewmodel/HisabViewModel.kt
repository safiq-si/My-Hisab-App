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
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.WorkEntryEntity
import com.example.data.repository.HisabRepository
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.BackupImportResult
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.DuplicateStrategy
import com.example.domain.model.HisabDate
import com.example.domain.model.PersonalCurrencySummary
import com.example.domain.model.PersonalReportPeriod
import com.example.domain.model.SaveWorkEntryResult
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkCurrencySummary
import com.example.domain.model.WorkPeriodRow
import com.example.domain.model.WorkReportPeriod
import com.example.domain.model.WorkStatus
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
  val typeFilter: TransactionType? = null,
  val currencyFilter: CurrencyCode? = null,
  val categoryIdFilter: String? = null,
  val exactDateFilter: HisabDate? = null,
  val reportPeriod: PersonalReportPeriod = PersonalReportPeriod.MONTHLY,
)

data class HisabUiState(
  val selectedYear: Int = HisabDate.today().year,
  val selectedMonth: Int = HisabDate.today().month,
  val settings: SettingsEntity = SettingsEntity(),
  val categories: List<CategoryEntity> = emptyList(),
  val allPersonalTransactions: List<PersonalTransactionEntity> = emptyList(),
  val monthPersonalTransactions: List<PersonalTransactionEntity> = emptyList(),
  val filteredPersonalTransactions: List<PersonalTransactionEntity> = emptyList(),
  val debtRecords: List<DebtRecordEntity> = emptyList(),
  val allWorkEntries: List<WorkEntryEntity> = emptyList(),
  val monthWorkEntries: List<WorkEntryEntity> = emptyList(),
  val personalFilter: PersonalFilterState = PersonalFilterState(),
  val workReportPeriod: WorkReportPeriod = WorkReportPeriod.DAILY,
  // Dashboard & Monthly Summaries (SAR and BDT strictly separate)
  val personalMonthSar: PersonalCurrencySummary = PersonalCurrencySummary(CurrencyCode.SAR),
  val personalMonthBdt: PersonalCurrencySummary = PersonalCurrencySummary(CurrencyCode.BDT),
  val personalReportSar: PersonalCurrencySummary = PersonalCurrencySummary(CurrencyCode.SAR),
  val personalReportBdt: PersonalCurrencySummary = PersonalCurrencySummary(CurrencyCode.BDT),
  val workMonthSar: WorkCurrencySummary = WorkCurrencySummary(CurrencyCode.SAR),
  val workMonthBdt: WorkCurrencySummary = WorkCurrencySummary(CurrencyCode.BDT),
  val workMonthWorkingDays: Int = 0,
  val workMonthOffDays: Int = 0,
  val workMonthTotalCustomers: Int = 0,
  val workReportRows: List<WorkPeriodRow> = emptyList(),
) {
  val language: AppLanguage
    get() = AppLanguage.fromCode(settings.languageCode)

  val themeMode: ThemeMode
    get() = ThemeMode.fromKey(settings.themeMode)

  val categoriesById: Map<String, CategoryEntity>
    get() = categories.associateBy { it.id }
}

private data class PeriodSelection(val year: Int, val month: Int)

private data class CoreDbSnapshot(
  val settings: SettingsEntity,
  val categories: List<CategoryEntity>,
  val personal: List<PersonalTransactionEntity>,
  val work: List<WorkEntryEntity>,
  val debts: List<DebtRecordEntity>,
)

class HisabViewModel(private val repository: HisabRepository) : ViewModel() {

  private val today = HisabDate.today()
  private val _period = MutableStateFlow(PeriodSelection(today.year, today.month))
  private val _personalFilter = MutableStateFlow(PersonalFilterState())
  private val _workReportPeriod = MutableStateFlow(WorkReportPeriod.DAILY)

  private val _pendingImportBundle = MutableStateFlow<BackupValidationBundle?>(null)
  val pendingImportBundle: StateFlow<BackupValidationBundle?> = _pendingImportBundle.asStateFlow()

  private val _userMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val userMessages: SharedFlow<String> = _userMessages.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.ensureDefaultsInitialized()
    }
  }

  private val coreDbFlow =
    combine(
      repository.settings,
      repository.categories,
      repository.personalTransactions,
      repository.workEntries,
      repository.debtRecords,
    ) { settings, categories, personal, work, debts ->
      CoreDbSnapshot(settings, categories, personal, work, debts)
    }

  val uiState: StateFlow<HisabUiState> =
    combine(
      coreDbFlow,
      _period,
      _personalFilter,
      _workReportPeriod,
    ) { db, period, pFilter, wReportPeriod ->
      val catMap = db.categories.associateBy { it.id }
      val monthPersonal = AccountingCalculator.filterPersonalByMonth(db.personal, period.year, period.month)
      val yearPersonal = AccountingCalculator.filterPersonalByYear(db.personal, period.year)
      val monthWork = AccountingCalculator.filterWorkByMonth(db.work, period.year, period.month)

      val queryLower = pFilter.query.trim().lowercase()
      val filteredPersonal =
        monthPersonal.filter { tx ->
          val matchesType = pFilter.typeFilter == null || TransactionType.fromKey(tx.type) == pFilter.typeFilter
          val matchesCurrency = pFilter.currencyFilter == null || CurrencyCode.fromCode(tx.currency) == pFilter.currencyFilter
          val matchesCat = pFilter.categoryIdFilter == null || tx.categoryId == pFilter.categoryIdFilter
          val matchesDate = pFilter.exactDateFilter == null || tx.dateIso == pFilter.exactDateFilter.toIso()
          val cat = catMap[tx.categoryId]
          val matchesQuery =
            queryLower.isEmpty() ||
              tx.title.lowercase().contains(queryLower) ||
              tx.notes.lowercase().contains(queryLower) ||
              (cat?.nameEn?.lowercase()?.contains(queryLower) == true) ||
              (cat?.nameBn?.contains(pFilter.query.trim()) == true)
          matchesType && matchesCurrency && matchesCat && matchesDate && matchesQuery
        }

      val personalMonthSar = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, monthPersonal, db.debts, catMap)
      val personalMonthBdt = AccountingCalculator.computePersonalSummary(CurrencyCode.BDT, monthPersonal, db.debts, catMap)

      val reportTxSource =
        if (pFilter.reportPeriod == PersonalReportPeriod.MONTHLY) monthPersonal else yearPersonal
      val personalReportSar = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, reportTxSource, db.debts, catMap)
      val personalReportBdt = AccountingCalculator.computePersonalSummary(CurrencyCode.BDT, reportTxSource, db.debts, catMap)

      val workMonthSar = AccountingCalculator.computeWorkSummary(CurrencyCode.SAR, monthWork, db.settings.benefitsRateBps)
      val workMonthBdt = AccountingCalculator.computeWorkSummary(CurrencyCode.BDT, monthWork, db.settings.benefitsRateBps)
      val (workingDays, offDays) = AccountingCalculator.computeDistinctWorkDayCounts(monthWork)
      val workRows =
        AccountingCalculator.computeWorkReportRows(
          period = wReportPeriod,
          allEntries = db.work,
          selectedYear = period.year,
          selectedMonth = period.month,
          benefitsRateBps = db.settings.benefitsRateBps,
        )

      HisabUiState(
        selectedYear = period.year,
        selectedMonth = period.month,
        settings = db.settings,
        categories = db.categories,
        allPersonalTransactions = db.personal,
        monthPersonalTransactions = monthPersonal,
        filteredPersonalTransactions = filteredPersonal,
        debtRecords = db.debts,
        allWorkEntries = db.work,
        monthWorkEntries = monthWork,
        personalFilter = pFilter,
        workReportPeriod = wReportPeriod,
        personalMonthSar = personalMonthSar,
        personalMonthBdt = personalMonthBdt,
        personalReportSar = personalReportSar,
        personalReportBdt = personalReportBdt,
        workMonthSar = workMonthSar,
        workMonthBdt = workMonthBdt,
        workMonthWorkingDays = workingDays,
        workMonthOffDays = offDays,
        workMonthTotalCustomers = monthWork.sumOf { it.customerCount },
        workReportRows = workRows,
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
    if (cur.month == 1) {
      selectMonthYear(cur.year - 1, 12)
    } else {
      selectMonthYear(cur.year, cur.month - 1)
    }
  }

  fun nextMonth() {
    val cur = _period.value
    if (cur.month == 12) {
      selectMonthYear(cur.year + 1, 1)
    } else {
      selectMonthYear(cur.year, cur.month + 1)
    }
  }

  fun jumpToCurrentMonth() {
    val now = HisabDate.today()
    selectMonthYear(now.year, now.month)
  }

  // --- Personal Filters ---

  fun updateSearchQuery(query: String) {
    _personalFilter.value = _personalFilter.value.copy(query = query)
  }

  fun setTypeFilter(type: TransactionType?) {
    _personalFilter.value = _personalFilter.value.copy(typeFilter = type)
  }

  fun setCurrencyFilter(currency: CurrencyCode?) {
    _personalFilter.value = _personalFilter.value.copy(currencyFilter = currency)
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

  // --- Personal CRUD ---

  fun savePersonalTransaction(
    id: String?,
    date: HisabDate,
    title: String,
    amountMinor: Long,
    currency: CurrencyCode,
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
        currency = currency,
        type = type,
        categoryId = categoryId,
        notes = notes,
      )
      selectMonthYear(date.year, date.month)
    }
  }

  fun deletePersonalTransaction(id: String) {
    viewModelScope.launch {
      repository.deletePersonalTransaction(id)
    }
  }

  fun addCustomCategory(nameEn: String, nameBn: String, type: String, colorHex: Long) {
    viewModelScope.launch {
      repository.addCustomCategory(nameEn = nameEn, nameBn = nameBn, type = type, colorHex = colorHex)
    }
  }

  fun deleteCustomCategory(id: String) {
    viewModelScope.launch {
      repository.deleteCustomCategory(id)
    }
  }

  // --- Debt CRUD ---

  fun saveDebt(
    id: String?,
    personName: String,
    direction: DebtDirection,
    amountMinor: Long,
    currency: CurrencyCode,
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
        currency = currency,
        date = date,
        dueDate = dueDate,
        isSettled = isSettled,
        notes = notes,
      )
    }
  }

  fun toggleDebtSettled(id: String) {
    viewModelScope.launch {
      repository.toggleDebtSettled(id)
    }
  }

  fun deleteDebt(id: String) {
    viewModelScope.launch {
      repository.deleteDebtRecord(id)
    }
  }

  // --- Work Entry CRUD ---

  fun saveWorkEntry(
    id: String?,
    date: HisabDate,
    currency: CurrencyCode,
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
          currency = currency,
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
    viewModelScope.launch {
      repository.deleteWorkEntry(id)
    }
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

  fun setDefaultPersonalCurrency(currency: CurrencyCode) {
    viewModelScope.launch { repository.setDefaultPersonalCurrency(currency) }
  }

  fun setDefaultWorkCurrency(currency: CurrencyCode) {
    viewModelScope.launch { repository.setDefaultWorkCurrency(currency) }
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
    val isMonthly = state.personalFilter.reportPeriod == PersonalReportPeriod.MONTHLY
    val txs =
      if (isMonthly) {
        state.monthPersonalTransactions
      } else {
        AccountingCalculator.filterPersonalByYear(state.allPersonalTransactions, state.selectedYear)
      }
    val periodLabel =
      if (isMonthly) {
        "${AccountingCalculator.monthNameEn(state.selectedMonth)} ${state.selectedYear}"
      } else {
        "Year ${state.selectedYear}"
      }
    return CsvExporter.exportPersonalCsv(periodLabel, txs, state.debtRecords, state.categoriesById)
  }

  fun buildWorkCsv(): String {
    val state = uiState.value
    val isYearly = state.workReportPeriod == WorkReportPeriod.YEARLY || state.workReportPeriod == WorkReportPeriod.MONTHLY
    val entries =
      if (isYearly) {
        AccountingCalculator.filterWorkByYear(state.allWorkEntries, state.selectedYear)
      } else {
        state.monthWorkEntries
      }
    val periodLabel =
      if (isYearly) {
        "Year ${state.selectedYear}"
      } else {
        "${AccountingCalculator.monthNameEn(state.selectedMonth)} ${state.selectedYear}"
      }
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
