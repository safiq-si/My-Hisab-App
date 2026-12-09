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
  SAVINGS("SAVINGS");

  companion object {
    fun fromKey(value: String?): TransactionType? =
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
  EN("EN"),
  BN("BN");

  companion object {
    fun fromCode(value: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(value?.trim(), ignoreCase = true) } ?: EN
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

  /** 1-based week bucket within the month (days 1-7 = W1, 8-14 = W2, etc.) */
  fun weekOfMonth(): Int = ((day - 1) / 7) + 1

  override fun compareTo(other: HisabDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  companion object {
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

data class PersonalCurrencySummary(
  val currency: CurrencyCode,
  val incomeMinor: Long = 0L,
  val expenseMinor: Long = 0L,
  val savingsMinor: Long = 0L,
  val netBalanceMinor: Long = 0L,
  val owedToMeMinor: Long = 0L,
  val owedByMeMinor: Long = 0L,
  val transactionCount: Int = 0,
  val categoryBreakdowns: List<CategoryBreakdown> = emptyList(),
)

data class WorkCurrencySummary(
  val currency: CurrencyCode,
  val totalAmountMinor: Long = 0L,
  val eligibleAmountMinor: Long = 0L,
  val benefitsMinor: Long = 0L,
  val totalCustomers: Int = 0,
  val workingDays: Int = 0,
  val offDays: Int = 0,
  val entryCount: Int = 0,
)

data class WorkPeriodRow(
  val key: String,
  val labelEn: String,
  val labelBn: String,
  val sarSummary: WorkCurrencySummary,
  val bdtSummary: WorkCurrencySummary,
  val totalWorkingDays: Int,
  val totalOffDays: Int,
  val totalCustomers: Int,
)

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
  val totalDebtRecords: Int = 0,
  val duplicateDebtRecords: Int = 0,
) {
  val totalRecords: Int
    get() = totalCategories + totalPersonalTransactions + totalWorkEntries + totalDebtRecords

  val totalDuplicates: Int
    get() =
      duplicateCategories + duplicatePersonalTransactions + duplicateWorkEntries + duplicateDebtRecords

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
  data class DuplicateDateCurrency(val dateIso: String, val currency: CurrencyCode) : SaveWorkEntryResult
  data class ValidationError(val messageKey: String) : SaveWorkEntryResult
}
