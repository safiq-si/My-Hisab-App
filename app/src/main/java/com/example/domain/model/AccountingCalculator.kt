package com.example.domain.model

import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.WorkEntryEntity

/**
 * Pure accounting engine that computes Personal, Work, and Dashboard metrics.
 * Guarantees SAR and BDT are NEVER mixed into a single numerical total.
 */
object AccountingCalculator {

  fun filterPersonalByMonth(
    transactions: List<PersonalTransactionEntity>,
    year: Int,
    month: Int,
  ): List<PersonalTransactionEntity> {
    val prefix = "%04d-%02d".format(year, month)
    return transactions.filter { it.dateIso.startsWith(prefix) }
  }

  fun filterPersonalByYear(
    transactions: List<PersonalTransactionEntity>,
    year: Int,
  ): List<PersonalTransactionEntity> {
    val prefix = "%04d-".format(year)
    return transactions.filter { it.dateIso.startsWith(prefix) }
  }

  fun filterWorkByMonth(
    entries: List<WorkEntryEntity>,
    year: Int,
    month: Int,
  ): List<WorkEntryEntity> {
    val prefix = "%04d-%02d".format(year, month)
    return entries.filter { it.dateIso.startsWith(prefix) }
  }

  fun filterWorkByYear(
    entries: List<WorkEntryEntity>,
    year: Int,
  ): List<WorkEntryEntity> {
    val prefix = "%04d-".format(year)
    return entries.filter { it.dateIso.startsWith(prefix) }
  }

  fun computePersonalSummary(
    currency: CurrencyCode,
    transactions: List<PersonalTransactionEntity>,
    debts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
  ): PersonalCurrencySummary {
    val currencyTx = transactions.filter { CurrencyCode.fromCode(it.currency) == currency }
    var income = 0L
    var expense = 0L
    var savings = 0L

    val catTotals = LinkedHashMap<Pair<String, TransactionType>, Pair<Long, Int>>()

    for (tx in currencyTx) {
      val type = TransactionType.fromKey(tx.type) ?: continue
      when (type) {
        TransactionType.INCOME -> income += tx.amountMinor
        TransactionType.EXPENSE -> expense += tx.amountMinor
        TransactionType.SAVINGS -> savings += tx.amountMinor
      }
      val key = tx.categoryId to type
      val prev = catTotals[key] ?: (0L to 0)
      catTotals[key] = (prev.first + tx.amountMinor) to (prev.second + 1)
    }

    val activeDebts = debts.filter { !it.isSettled && CurrencyCode.fromCode(it.currency) == currency }
    var owedToMe = 0L
    var owedByMe = 0L
    for (debt in activeDebts) {
      when (DebtDirection.fromKey(debt.direction)) {
        DebtDirection.OWED_TO_ME -> owedToMe += debt.amountMinor
        DebtDirection.OWED_BY_ME -> owedByMe += debt.amountMinor
        null -> Unit
      }
    }

    val breakdowns =
      catTotals.entries
        .map { (key, stats) ->
          val cat = categoriesById[key.first]
          CategoryBreakdown(
            categoryId = key.first,
            nameEn = cat?.nameEn ?: "Other",
            nameBn = cat?.nameBn ?: "অন্যান্য",
            type = key.second,
            colorHex = cat?.colorHex ?: 0xFF64748B,
            totalMinor = stats.first,
            transactionCount = stats.second,
          )
        }
        .sortedByDescending { it.totalMinor }

    // Net cashflow balance: Income - Expense - Savings (savings tracked separately)
    // Wait: standard personal accounting net balance = Income - Expense (with savings clearly displayed)
    val netBalance = income - expense

    return PersonalCurrencySummary(
      currency = currency,
      incomeMinor = income,
      expenseMinor = expense,
      savingsMinor = savings,
      netBalanceMinor = netBalance,
      owedToMeMinor = owedToMe,
      owedByMeMinor = owedByMe,
      transactionCount = currencyTx.size,
      categoryBreakdowns = breakdowns,
    )
  }

  fun computeWorkSummary(
    currency: CurrencyCode,
    entries: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ): WorkCurrencySummary {
    val currencyEntries = entries.filter { CurrencyCode.fromCode(it.currency) == currency }
    var totalAmount = 0L
    var eligibleAmount = 0L
    var customers = 0
    var workingDays = 0
    var offDays = 0

    for (entry in currencyEntries) {
      totalAmount += entry.amountMinor
      customers += entry.customerCount
      when (WorkStatus.fromKey(entry.workStatus)) {
        WorkStatus.WORKING_DAY -> {
          workingDays += 1
          eligibleAmount += entry.amountMinor
        }
        WorkStatus.OFF_DAY -> {
          offDays += 1
        }
        null -> Unit
      }
    }

    val benefits = MoneyMath.calculateBenefitsMinor(eligibleAmount, benefitsRateBps)

    return WorkCurrencySummary(
      currency = currency,
      totalAmountMinor = totalAmount,
      eligibleAmountMinor = eligibleAmount,
      benefitsMinor = benefits,
      totalCustomers = customers,
      workingDays = workingDays,
      offDays = offDays,
      entryCount = currencyEntries.size,
    )
  }

  /**
   * Computes unique calendar working days and off days across currencies for a set of entries
   * so that if both SAR and BDT exist on the same date, the day is counted once in overall day tallies.
   */
  fun computeDistinctWorkDayCounts(entries: List<WorkEntryEntity>): Pair<Int, Int> {
    val byDate = entries.groupBy { it.dateIso }
    var workingDays = 0
    var offDays = 0
    for ((_, dayEntries) in byDate) {
      val hasWorking = dayEntries.any { WorkStatus.fromKey(it.workStatus) == WorkStatus.WORKING_DAY }
      if (hasWorking) {
        workingDays += 1
      } else {
        offDays += 1
      }
    }
    return workingDays to offDays
  }

  fun computeWorkReportRows(
    period: WorkReportPeriod,
    allEntries: List<WorkEntryEntity>,
    selectedYear: Int,
    selectedMonth: Int,
    benefitsRateBps: Int,
  ): List<WorkPeriodRow> {
    return when (period) {
      WorkReportPeriod.DAILY -> {
        val monthEntries = filterWorkByMonth(allEntries, selectedYear, selectedMonth)
        monthEntries
          .groupBy { it.dateIso }
          .toSortedMap(compareByDescending { it })
          .map { (dateIso, dayEntries) ->
            val date = HisabDate.parseIsoOrNull(dateIso)
            val label = date?.let { "%02d/%02d/%04d".format(it.day, it.month, it.year) } ?: dateIso
            val (wDays, oDays) = computeDistinctWorkDayCounts(dayEntries)
            WorkPeriodRow(
              key = dateIso,
              labelEn = label,
              labelBn = MoneyMath.localizeDigits(label, AppLanguage.BN),
              sarSummary = computeWorkSummary(CurrencyCode.SAR, dayEntries, benefitsRateBps),
              bdtSummary = computeWorkSummary(CurrencyCode.BDT, dayEntries, benefitsRateBps),
              totalWorkingDays = wDays,
              totalOffDays = oDays,
              totalCustomers = dayEntries.sumOf { it.customerCount },
            )
          }
      }

      WorkReportPeriod.WEEKLY -> {
        val monthEntries = filterWorkByMonth(allEntries, selectedYear, selectedMonth)
        val maxDays = HisabDate.daysInMonth(selectedYear, selectedMonth)
        val weekBuckets = (1..5).mapNotNull { weekIdx ->
          val startDay = (weekIdx - 1) * 7 + 1
          if (startDay > maxDays) return@mapNotNull null
          val endDay = minOf(weekIdx * 7, maxDays)
          val weekEntries =
            monthEntries.filter { entry ->
              val d = HisabDate.parseIsoOrNull(entry.dateIso)?.day ?: -1
              d in startDay..endDay
            }
          val (wDays, oDays) = computeDistinctWorkDayCounts(weekEntries)
          WorkPeriodRow(
            key = "W$weekIdx",
            labelEn = "Week $weekIdx ($startDay–$endDay)",
            labelBn =
              "সপ্তাহ ${MoneyMath.localizeDigits("$weekIdx", AppLanguage.BN)} (${MoneyMath.localizeDigits("$startDay–$endDay", AppLanguage.BN)})",
            sarSummary = computeWorkSummary(CurrencyCode.SAR, weekEntries, benefitsRateBps),
            bdtSummary = computeWorkSummary(CurrencyCode.BDT, weekEntries, benefitsRateBps),
            totalWorkingDays = wDays,
            totalOffDays = oDays,
            totalCustomers = weekEntries.sumOf { it.customerCount },
          )
        }
        weekBuckets
      }

      WorkReportPeriod.MONTHLY -> {
        val yearEntries = filterWorkByYear(allEntries, selectedYear)
        (1..12).map { month ->
          val prefix = "%04d-%02d".format(selectedYear, month)
          val mEntries = yearEntries.filter { it.dateIso.startsWith(prefix) }
          val (wDays, oDays) = computeDistinctWorkDayCounts(mEntries)
          WorkPeriodRow(
            key = prefix,
            labelEn = monthNameEn(month) + " $selectedYear",
            labelBn = monthNameBn(month) + " " + MoneyMath.localizeDigits("$selectedYear", AppLanguage.BN),
            sarSummary = computeWorkSummary(CurrencyCode.SAR, mEntries, benefitsRateBps),
            bdtSummary = computeWorkSummary(CurrencyCode.BDT, mEntries, benefitsRateBps),
            totalWorkingDays = wDays,
            totalOffDays = oDays,
            totalCustomers = mEntries.sumOf { it.customerCount },
          )
        }.filter { it.sarSummary.entryCount > 0 || it.bdtSummary.entryCount > 0 || it.key == "%04d-%02d".format(selectedYear, selectedMonth) }
      }

      WorkReportPeriod.YEARLY -> {
        val years =
          allEntries
            .mapNotNull { HisabDate.parseIsoOrNull(it.dateIso)?.year }
            .plus(selectedYear)
            .distinct()
            .sortedDescending()
        years.map { yr ->
          val yEntries = filterWorkByYear(allEntries, yr)
          val (wDays, oDays) = computeDistinctWorkDayCounts(yEntries)
          WorkPeriodRow(
            key = "$yr",
            labelEn = "$yr",
            labelBn = MoneyMath.localizeDigits("$yr", AppLanguage.BN),
            sarSummary = computeWorkSummary(CurrencyCode.SAR, yEntries, benefitsRateBps),
            bdtSummary = computeWorkSummary(CurrencyCode.BDT, yEntries, benefitsRateBps),
            totalWorkingDays = wDays,
            totalOffDays = oDays,
            totalCustomers = yEntries.sumOf { it.customerCount },
          )
        }
      }
    }
  }

  fun monthNameEn(month: Int): String =
    when (month) {
      1 -> "January"
      2 -> "February"
      3 -> "March"
      4 -> "April"
      5 -> "May"
      6 -> "June"
      7 -> "July"
      8 -> "August"
      9 -> "September"
      10 -> "October"
      11 -> "November"
      12 -> "December"
      else -> "Month $month"
    }

  fun monthNameBn(month: Int): String =
    when (month) {
      1 -> "জানুয়ারি"
      2 -> "ফেব্রুয়ারি"
      3 -> "মার্চ"
      4 -> "এপ্রিল"
      5 -> "মে"
      6 -> "জুন"
      7 -> "জুলাই"
      8 -> "আগস্ট"
      9 -> "সেপ্টেম্বর"
      10 -> "অক্টোবর"
      11 -> "নভেম্বর"
      12 -> "ডিসেম্বর"
      else -> "মাস $month"
    }

  fun dayNameEn(dayOfWeekIso: Int, short: Boolean = false): String =
    when (dayOfWeekIso) {
      1 -> if (short) "Mon" else "Monday"
      2 -> if (short) "Tue" else "Tuesday"
      3 -> if (short) "Wed" else "Wednesday"
      4 -> if (short) "Thu" else "Thursday"
      5 -> if (short) "Fri" else "Friday"
      6 -> if (short) "Sat" else "Saturday"
      7 -> if (short) "Sun" else "Sunday"
      else -> ""
    }

  fun dayNameBn(dayOfWeekIso: Int, short: Boolean = false): String =
    when (dayOfWeekIso) {
      1 -> if (short) "সোম" else "সোমবার"
      2 -> if (short) "মঙ্গল" else "মঙ্গলবার"
      3 -> if (short) "বুধ" else "বুধবার"
      4 -> if (short) "বৃহঃ" else "বৃহস্পতিবার"
      5 -> if (short) "শুক্র" else "শুক্রবার"
      6 -> if (short) "শনি" else "শনিবার"
      7 -> if (short) "রবি" else "রবিবার"
      else -> ""
    }
}
