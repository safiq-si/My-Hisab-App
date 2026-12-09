package com.example.domain.model

import java.util.Calendar

enum class CurrencyCode(val code: String, val symbolEn: String, val symbolBn: String) {
  SAR("SAR", "SAR", "রিয়াল"),
  BDT("BDT", "৳", "৳");

  companion object {
    fun fromCode(value: String?): CurrencyCode? =
      entries.firstOrNull { it.code.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class TransactionType(val key: String) {
  INCOME("INCOME"),
  EXPENSE("EXPENSE"),
  SAVINGS("SAVINGS"); // Retained for legacy v1 backup/record safety; active savings use SavingsRecordEntity

  companion object {
    fun fromKey(value: String?): TransactionType? =
      entries.firstOrNull { it.key.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class SavingsDirection(val key: String) {
  DEPOSIT("DEPOSIT"),
  WITHDRAWAL("WITHDRAWAL");

  companion object {
    fun fromKey(value: String?): SavingsDirection? =
      entries.firstOrNull { it.key.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class WorkStatus(val key: String) {
  WORKING_DAY("WORKING_DAY"),
  OFF_DAY("OFF_DAY");

  companion object {
    fun fromKey(value: String?): WorkStatus? =
      entries.firstOrNull { it.key.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class DebtDirection(val key: String) {
  OWED_TO_ME("OWED_TO_ME"),
  OWED_BY_ME("OWED_BY_ME");

  companion object {
    fun fromKey(value: String?): DebtDirection? =
      entries.firstOrNull { it.key.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class AppLanguage(val code: String) {
  BN("BN"),
  EN("EN");

  companion object {
    fun fromCode(value: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(value?.trim(), ignoreCase = true) } ?: BN
  }
}

enum class ThemeMode(val key: String) {
  SYSTEM("SYSTEM"),
  LIGHT("LIGHT"),
  DARK("DARK");

  companion object {
    fun fromKey(value: String?): ThemeMode =
      entries.firstOrNull { it.key.equals(value?.trim(), ignoreCase = true) } ?: SYSTEM
  }
}

enum class WorkReportPeriod {
  DAILY,
  WEEKLY,
  MONTHLY,
  YEARLY,
}

enum class PersonalReportPeriod {
  DAILY,
  MONTHLY,
  YEARLY,
}

enum class DuplicateStrategy {
  SKIP_DUPLICATES,
  OVERWRITE_DUPLICATES,
}

/**
 * Pure Kotlin ISO-8601 calendar date safe on API 24+ without timezone drift.
 * Month is 1..12, Day is 1..daysInMonth(year, month).
 * ISO dayOfWeek: 1 = Monday .. 7 = Sunday.
 */
data class HisabDate(val year: Int, val month: Int, val day: Int) : Comparable<HisabDate> {
  init {
    require(year in 1900..2200) { "Year out of supported range: $year" }
    require(month in 1..12) { "Month out of range: $month" }
    val maxDay = daysInMonth(year, month)
    require(day in 1..maxDay) { "Day $day out of range 1..$maxDay for $year-$month" }
  }

  fun toIso(): String = "%04d-%02d-%02d".format(year, month, day)

  fun yearMonthKey(): String = "%04d-%02d".format(year, month)

  /**
   * Returns ISO day of week: 1 = Monday, 2 = Tuesday, ..., 7 = Sunday.
   * Uses Tomohiko Sakamoto's exact Gregorian calendar algorithm.
   */
  fun dayOfWeekIso(): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val adjustedYear = if (month < 3) year - 1 else year
    val sundayZero =
      (adjustedYear + adjustedYear / 4 - adjustedYear / 100 + adjustedYear / 400 + t[month - 1] + day) % 7
    return if (sundayZero == 0) 7 else sundayZero
  }

  fun plusDays(days: Int): HisabDate {
    var y = year
    var m = month
    var d = day + days
    while (d > daysInMonth(y, m)) {
      d -= daysInMonth(y, m)
      m += 1
      if (m > 12) {
        m = 1
        y += 1
      }
    }
    while (d < 1) {
      m -= 1
      if (m < 1) {
        m = 12
        y -= 1
      }
      d += daysInMonth(y, m)
    }
    return HisabDate(y, m, d)
  }

  fun minusDays(days: Int): HisabDate = plusDays(-days)

  fun weekOfMonth(): Int = ((day - 1) / 7) + 1

  override fun compareTo(other: HisabDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  companion object {
    fun yearMonthKey(year: Int, month: Int): String = "%04d-%02d".format(year, month)

    fun isLeapYear(year: Int): Boolean =
      (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int =
      when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> throw IllegalArgumentException("Invalid month: $month")
      }

    fun today(): HisabDate {
      val cal = Calendar.getInstance()
      return HisabDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun parseIsoOrNull(iso: String?): HisabDate? {
      if (iso.isNullOrBlank()) return null
      val parts = iso.trim().split("-")
      if (parts.size != 3) return null
      val y = parts[0].toIntOrNull() ?: return null
      val m = parts[1].toIntOrNull() ?: return null
      val d = parts[2].toIntOrNull() ?: return null
      return try {
        HisabDate(y, m, d)
      } catch (_: IllegalArgumentException) {
        null
      }
    }

    fun parseIso(iso: String): HisabDate =
      parseIsoOrNull(iso) ?: throw IllegalArgumentException("Invalid ISO date: $iso")
  }
}

data class CategoryBreakdown(
  val categoryId: String,
  val nameEn: String,
  val nameBn: String,
  val type: TransactionType,
  val colorHex: Long,
  val totalMinor: Long,
  val transactionCount: Int,
)

/**
 * SAR-only Work Accounting summary (Work records ONLY — no work expenses, no work net balance).
 * Benefits are calculated from total eligible daily work amounts only and never deducted from work amount.
 */
data class WorkSarSummary(
  val totalWorkAmountMinor: Long = 0L,
  val eligibleWorkAmountMinor: Long = 0L,
  val benefitsRateBps: Int = 1000,
  val benefitsMinor: Long = 0L,
  val totalCustomers: Int = 0,
  val workingDays: Int = 0,
  val offDays: Int = 0,
  val entryCount: Int = 0,
)

/**
 * Monthly budget summary for Personal Accounting (SAR only).
 * Budget is an allocated spending limit, NOT income.
 */
data class MonthlyBudgetSummary(
  val yearMonth: String = "",
  val hasBudgetSet: Boolean = false,
  val budgetMinor: Long = 0L,
  val spentMinor: Long = 0L,
  val remainingMinor: Long = 0L,
  val notes: String = "",
) {
  val utilizationFraction: Float
    get() = if (budgetMinor <= 0L) 0f else (spentMinor.toFloat() / budgetMinor.toFloat()).coerceAtLeast(0f)

  val isOverBudget: Boolean
    get() = hasBudgetSet && spentMinor > budgetMinor
}

/**
 * Dedicated Savings summary (SAR only).
 * Savings transfers are tracked separately and never double-counted as expenses or new income.
 */
data class SavingsSummary(
  val periodDepositsMinor: Long = 0L,
  val periodWithdrawalsMinor: Long = 0L,
  val periodNetMinor: Long = 0L,
  val cumulativeDepositsMinor: Long = 0L,
  val cumulativeWithdrawalsMinor: Long = 0L,
  val cumulativeBalanceMinor: Long = 0L,
  val periodRecordCount: Int = 0,
)

/**
 * Debts & Receivables summary (SAR only).
 * Shows total, paid, and remaining (unpaid) amounts separately for receivables and payables.
 */
data class DebtSummary(
  val receivableTotalMinor: Long = 0L,
  val receivablePaidMinor: Long = 0L,
  val receivableRemainingMinor: Long = 0L,
  val payableTotalMinor: Long = 0L,
  val payablePaidMinor: Long = 0L,
  val payableRemainingMinor: Long = 0L,
  val activeCount: Int = 0,
  val settledCount: Int = 0,
)

/**
 * SAR-only Personal Accounting summary.
 * Total Personal Income = Work Benefits (linked automatically, counted once) + Manual Other Income.
 * Work daily amount is NEVER added here. Monthly budget is NEVER added to income.
 */
data class PersonalSarSummary(
  val workBenefitsMinor: Long = 0L,
  val manualIncomeMinor: Long = 0L,
  val totalIncomeMinor: Long = 0L,
  val expenseMinor: Long = 0L,
  val budget: MonthlyBudgetSummary = MonthlyBudgetSummary(),
  val savings: SavingsSummary = SavingsSummary(),
  val debts: DebtSummary = DebtSummary(),
  val transactionCount: Int = 0,
  val expenseBreakdowns: List<CategoryBreakdown> = emptyList(),
  val incomeBreakdowns: List<CategoryBreakdown> = emptyList(),
)

data class MonthlyBenefitsRow(
  val yearMonth: String,
  val month: Int,
  val labelEn: String,
  val labelBn: String,
  val workAmountMinor: Long,
  val benefitsMinor: Long,
  val customers: Int,
)

data class PersonalPeriodReportRow(
  val key: String,
  val labelEn: String,
  val labelBn: String,
  val workBenefitsMinor: Long,
  val manualIncomeMinor: Long,
  val totalIncomeMinor: Long,
  val expenseMinor: Long,
  val budgetMinor: Long,
  val remainingBudgetMinor: Long,
  val hasBudgetSet: Boolean,
  val savingsDepositMinor: Long,
  val savingsWithdrawalMinor: Long,
  val savingsNetMinor: Long,
)

data class WorkPeriodReportRow(
  val key: String,
  val labelEn: String,
  val labelBn: String,
  val summary: WorkSarSummary,
)

/**
 * Chart data point structures derived directly from the same accounting summaries
 * so Dashboard, Reports, and Charts always match 100%.
 */
data class MonthlyChartPoint(
  val month: Int,
  val shortLabelEn: String,
  val shortLabelBn: String,
  val totalIncomeMinor: Long,
  val workBenefitsMinor: Long,
  val manualIncomeMinor: Long,
  val expenseMinor: Long,
  val budgetMinor: Long,
  val savingsNetMinor: Long,
  val cumulativeSavingsMinor: Long,
  val workAmountMinor: Long,
  val customerCount: Int,
)

data class DailyWorkChartPoint(
  val day: Int,
  val dateIso: String,
  val workAmountMinor: Long,
  val customerCount: Int,
  val benefitsMinor: Long,
  val isOffDay: Boolean,
)

data class LegacyBdtArchiveStats(
  val personalCount: Int = 0,
  val workCount: Int = 0,
  val debtCount: Int = 0,
  val savingsCount: Int = 0,
) {
  val totalCount: Int
    get() = personalCount + workCount + debtCount + savingsCount
}

data class BackupImportPreview(
  val schemaVersion: Int,
  val exportedAt: Long,
  val isValid: Boolean,
  val errors: List<String> = emptyList(),
  val warnings: List<String> = emptyList(),
  val hasSettings: Boolean = false,
  val totalCategories: Int = 0,
  val duplicateCategories: Int = 0,
  val totalPersonalTransactions: Int = 0,
  val duplicatePersonalTransactions: Int = 0,
  val totalWorkEntries: Int = 0,
  val duplicateWorkEntries: Int = 0,
  val totalMonthlyBudgets: Int = 0,
  val duplicateMonthlyBudgets: Int = 0,
  val totalSavingsRecords: Int = 0,
  val duplicateSavingsRecords: Int = 0,
  val totalDebtRecords: Int = 0,
  val duplicateDebtRecords: Int = 0,
) {
  val totalRecords: Int
    get() =
      totalCategories +
        totalPersonalTransactions +
        totalWorkEntries +
        totalMonthlyBudgets +
        totalSavingsRecords +
        totalDebtRecords

  val totalDuplicates: Int
    get() =
      duplicateCategories +
        duplicatePersonalTransactions +
        duplicateWorkEntries +
        duplicateMonthlyBudgets +
        duplicateSavingsRecords +
        duplicateDebtRecords

  val totalNewRecords: Int
    get() = (totalRecords - totalDuplicates).coerceAtLeast(0)
}

data class BackupImportResult(
  val insertedCount: Int,
  val updatedCount: Int,
  val skippedCount: Int,
  val settingsApplied: Boolean,
)

sealed interface SaveWorkEntryResult {
  data object Success : SaveWorkEntryResult
  data class DuplicateDate(val dateIso: String) : SaveWorkEntryResult
  data class ValidationError(val messageKey: String) : SaveWorkEntryResult
}

/**
 * Unified read-only feed item combining real Personal and Work database records
 * for the Dashboard Recent Transactions section and Complete Transaction History screen.
 */
sealed interface RecentActivityItem {
  val key: String
  val dateIso: String
  val updatedAt: Long

  data class PersonalEntry(
    val id: String,
    override val dateIso: String,
    override val updatedAt: Long,
    val title: String,
    val categoryNameEn: String,
    val categoryNameBn: String,
    val iconKey: String,
    val colorHex: Long,
    val type: TransactionType,
    val amountMinor: Long,
    val notes: String,
  ) : RecentActivityItem {
    override val key: String = "personal_$id"
  }

  data class WorkRecord(
    val id: String,
    override val dateIso: String,
    override val updatedAt: Long,
    val dayOfWeek: Int,
    val workStatus: WorkStatus,
    val amountMinor: Long,
    val benefitsMinor: Long,
    val customerCount: Int,
    val notes: String,
  ) : RecentActivityItem {
    override val key: String = "work_$id"
  }
}
