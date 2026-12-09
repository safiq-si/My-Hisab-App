package com.example.domain.model

import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SavingsRecordEntity
import com.example.data.local.WorkEntryEntity

/**
 * Pure SAR-only accounting engine powering Dashboard, Personal, Work, Reports, and Charts
 * from the exact same underlying records and formulas.
 *
 * Strict Accounting Rules:
 * 1. SAR only for all active calculations. Any historical non-SAR (BDT) rows remain safely
 *    preserved in SQLite/backups and are excluded from SAR totals.
 * 2. Work Accounting contains work records ONLY (no work expenses, no work net balance).
 * 3. Benefits = benefitsRateBps applied to the sum of daily SAR work amounts (WORKING_DAY only).
 *    Benefits are NOT deducted from work amount.
 * 4. Personal Total Income = Work Benefits (counted once) + Manual Personal Income.
 *    Work daily amount is NEVER added directly to Personal Income.
 * 5. Monthly Budget is a spending limit per YYYY-MM, NOT income.
 *    Remaining Budget = Budget - Personal Expenses (EXPENSE rows only).
 * 6. Savings deposits/withdrawals are tracked separately and never double-counted as expenses or income.
 * 7. Debts & Receivables track total, paid, and remaining amounts separately from normal income/expenses.
 */
object AccountingCalculator {

  fun isSar(currency: String?): Boolean = CurrencyCode.fromCode(currency) == CurrencyCode.SAR

  fun filterSarPersonal(transactions: List<PersonalTransactionEntity>): List<PersonalTransactionEntity> =
    transactions.filter { isSar(it.currency) }

  fun filterSarWork(entries: List<WorkEntryEntity>): List<WorkEntryEntity> =
    entries.filter { isSar(it.currency) }

  fun filterSarSavings(records: List<SavingsRecordEntity>): List<SavingsRecordEntity> =
    records.filter { isSar(it.currency) }

  fun filterSarDebts(debts: List<DebtRecordEntity>): List<DebtRecordEntity> =
    debts.filter { isSar(it.currency) }

  fun filterSarBudgets(budgets: List<MonthlyBudgetEntity>): List<MonthlyBudgetEntity> =
    budgets.filter { isSar(it.currency) }

  fun computeLegacyBdtStats(
    personal: List<PersonalTransactionEntity>,
    work: List<WorkEntryEntity>,
    debts: List<DebtRecordEntity>,
    savings: List<SavingsRecordEntity>,
  ): LegacyBdtArchiveStats =
    LegacyBdtArchiveStats(
      personalCount = personal.count { !isSar(it.currency) },
      workCount = work.count { !isSar(it.currency) },
      debtCount = debts.count { !isSar(it.currency) },
      savingsCount = savings.count { !isSar(it.currency) },
    )

  fun filterPersonalByMonth(
    transactions: List<PersonalTransactionEntity>,
    year: Int,
    month: Int,
  ): List<PersonalTransactionEntity> {
    val prefix = HisabDate.yearMonthKey(year, month)
    return transactions.filter { isSar(it.currency) && it.dateIso.startsWith(prefix) }
  }

  fun filterPersonalByYear(
    transactions: List<PersonalTransactionEntity>,
    year: Int,
  ): List<PersonalTransactionEntity> {
    val prefix = "%04d-".format(year)
    return transactions.filter { isSar(it.currency) && it.dateIso.startsWith(prefix) }
  }

  fun filterWorkByMonth(
    entries: List<WorkEntryEntity>,
    year: Int,
    month: Int,
  ): List<WorkEntryEntity> {
    val prefix = HisabDate.yearMonthKey(year, month)
    return entries.filter { isSar(it.currency) && it.dateIso.startsWith(prefix) }
  }

  fun filterWorkByYear(
    entries: List<WorkEntryEntity>,
    year: Int,
  ): List<WorkEntryEntity> {
    val prefix = "%04d-".format(year)
    return entries.filter { isSar(it.currency) && it.dateIso.startsWith(prefix) }
  }

  fun filterSavingsByMonth(
    records: List<SavingsRecordEntity>,
    year: Int,
    month: Int,
  ): List<SavingsRecordEntity> {
    val prefix = HisabDate.yearMonthKey(year, month)
    return records.filter { isSar(it.currency) && it.dateIso.startsWith(prefix) }
  }

  fun filterSavingsByYear(
    records: List<SavingsRecordEntity>,
    year: Int,
  ): List<SavingsRecordEntity> {
    val prefix = "%04d-".format(year)
    return records.filter { isSar(it.currency) && it.dateIso.startsWith(prefix) }
  }

  /**
   * Computes SAR Work Accounting summary.
   * Benefits are calculated strictly from the sum of daily WORKING_DAY SAR amounts.
   */
  fun computeWorkSummary(
    entries: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ): WorkSarSummary {
    val sarEntries = filterSarWork(entries)
    var totalAmount = 0L
    var eligibleAmount = 0L
    var customers = 0
    var workingDays = 0
    var offDays = 0

    for (entry in sarEntries) {
      when (WorkStatus.fromKey(entry.workStatus)) {
        WorkStatus.WORKING_DAY -> {
          workingDays += 1
          totalAmount += entry.amountMinor
          eligibleAmount += entry.amountMinor
          customers += entry.customerCount
        }
        WorkStatus.OFF_DAY -> {
          offDays += 1
        }
        null -> Unit
      }
    }

    val benefits = MoneyMath.calculateBenefitsMinor(eligibleAmount, benefitsRateBps)

    return WorkSarSummary(
      totalWorkAmountMinor = totalAmount,
      eligibleWorkAmountMinor = eligibleAmount,
      benefitsRateBps = benefitsRateBps,
      benefitsMinor = benefits,
      totalCustomers = customers,
      workingDays = workingDays,
      offDays = offDays,
      entryCount = sarEntries.size,
    )
  }

  fun computeSavingsSummary(
    periodRecords: List<SavingsRecordEntity>,
    allRecords: List<SavingsRecordEntity>,
  ): SavingsSummary {
    val sarPeriod = filterSarSavings(periodRecords)
    val sarAll = filterSarSavings(allRecords)

    var pDep = 0L
    var pWith = 0L
    for (rec in sarPeriod) {
      when (SavingsDirection.fromKey(rec.direction)) {
        SavingsDirection.DEPOSIT -> pDep += rec.amountMinor
        SavingsDirection.WITHDRAWAL -> pWith += rec.amountMinor
        null -> Unit
      }
    }

    var allDep = 0L
    var allWith = 0L
    for (rec in sarAll) {
      when (SavingsDirection.fromKey(rec.direction)) {
        SavingsDirection.DEPOSIT -> allDep += rec.amountMinor
        SavingsDirection.WITHDRAWAL -> allWith += rec.amountMinor
        null -> Unit
      }
    }

    return SavingsSummary(
      periodDepositsMinor = pDep,
      periodWithdrawalsMinor = pWith,
      periodNetMinor = pDep - pWith,
      cumulativeDepositsMinor = allDep,
      cumulativeWithdrawalsMinor = allWith,
      cumulativeBalanceMinor = allDep - allWith,
      periodRecordCount = sarPeriod.size,
    )
  }

  fun computeDebtSummary(debts: List<DebtRecordEntity>): DebtSummary {
    val sarDebts = filterSarDebts(debts)
    var recTotal = 0L
    var recPaid = 0L
    var recRem = 0L
    var payTotal = 0L
    var payPaid = 0L
    var payRem = 0L
    var activeCount = 0
    var settledCount = 0

    for (d in sarDebts) {
      val paid = d.effectivePaidMinor
      val rem = d.remainingMinor
      if (d.isSettled || rem == 0L) {
        settledCount++
      } else {
        activeCount++
      }
      when (DebtDirection.fromKey(d.direction)) {
        DebtDirection.OWED_TO_ME -> {
          recTotal += d.amountMinor
          recPaid += paid
          recRem += rem
        }
        DebtDirection.OWED_BY_ME -> {
          payTotal += d.amountMinor
          payPaid += paid
          payRem += rem
        }
        null -> Unit
      }
    }

    return DebtSummary(
      receivableTotalMinor = recTotal,
      receivablePaidMinor = recPaid,
      receivableRemainingMinor = recRem,
      payableTotalMinor = payTotal,
      payablePaidMinor = payPaid,
      payableRemainingMinor = payRem,
      activeCount = activeCount,
      settledCount = settledCount,
    )
  }

  /**
   * Computes SAR-only Personal Accounting summary for a period (month or year).
   * - Work Benefits flow into Personal Income automatically and exactly once.
   * - Work daily amount is NEVER added directly to Personal Income.
   * - Monthly Budget is an allocated spending limit (NOT income); expenses reduce remaining budget.
   * - Savings records and debt settlements never double-count as personal expenses or new income.
   */
  fun computePersonalSummary(
    periodKey: String,
    periodTransactions: List<PersonalTransactionEntity>,
    periodWorkEntries: List<WorkEntryEntity>,
    periodBudgets: List<MonthlyBudgetEntity>,
    periodSavings: List<SavingsRecordEntity>,
    allSavings: List<SavingsRecordEntity>,
    allDebts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
    benefitsRateBps: Int,
  ): PersonalSarSummary {
    val sarTx = filterSarPersonal(periodTransactions)
    var manualIncome = 0L
    var expense = 0L

    val expenseCats = LinkedHashMap<String, Pair<Long, Int>>()
    val incomeCats = LinkedHashMap<String, Pair<Long, Int>>()

    for (tx in sarTx) {
      when (TransactionType.fromKey(tx.type)) {
        TransactionType.INCOME -> {
          manualIncome += tx.amountMinor
          val prev = incomeCats[tx.categoryId] ?: (0L to 0)
          incomeCats[tx.categoryId] = (prev.first + tx.amountMinor) to (prev.second + 1)
        }
        TransactionType.EXPENSE -> {
          expense += tx.amountMinor
          val prev = expenseCats[tx.categoryId] ?: (0L to 0)
          expenseCats[tx.categoryId] = (prev.first + tx.amountMinor) to (prev.second + 1)
        }
        TransactionType.SAVINGS, null -> {
          // Legacy SAVINGS rows are never double-counted as expenses or income.
        }
      }
    }

    val workBenefits = computeWorkSummary(periodWorkEntries, benefitsRateBps).benefitsMinor
    val totalIncome = workBenefits + manualIncome

    val sarBudgets = filterSarBudgets(periodBudgets)
    val hasBudgetSet = sarBudgets.isNotEmpty()
    val totalBudgetMinor = sarBudgets.sumOf { it.budgetMinor }
    val remainingBudgetMinor = if (hasBudgetSet) totalBudgetMinor - expense else 0L
    val budgetSummary =
      MonthlyBudgetSummary(
        yearMonth = periodKey,
        hasBudgetSet = hasBudgetSet,
        budgetMinor = totalBudgetMinor,
        spentMinor = expense,
        remainingMinor = remainingBudgetMinor,
        notes = sarBudgets.singleOrNull()?.notes ?: "",
      )

    fun buildBreakdowns(
      map: Map<String, Pair<Long, Int>>,
      type: TransactionType,
    ): List<CategoryBreakdown> =
      map.entries
        .map { (catId, stats) ->
          val cat = categoriesById[catId]
          CategoryBreakdown(
            categoryId = catId,
            nameEn = cat?.nameEn ?: "Other",
            nameBn = cat?.nameBn ?: "অন্যান্য",
            type = type,
            colorHex = cat?.colorHex ?: 0xFF64748B,
            totalMinor = stats.first,
            transactionCount = stats.second,
          )
        }
        .sortedByDescending { it.totalMinor }

    return PersonalSarSummary(
      workBenefitsMinor = workBenefits,
      manualIncomeMinor = manualIncome,
      totalIncomeMinor = totalIncome,
      expenseMinor = expense,
      budget = budgetSummary,
      savings = computeSavingsSummary(periodSavings, allSavings),
      debts = computeDebtSummary(allDebts),
      transactionCount = sarTx.count {
        val t = TransactionType.fromKey(it.type)
        t == TransactionType.INCOME || t == TransactionType.EXPENSE
      },
      expenseBreakdowns = buildBreakdowns(expenseCats, TransactionType.EXPENSE),
      incomeBreakdowns = buildBreakdowns(incomeCats, TransactionType.INCOME),
    )
  }

  /** Monthly benefits history for the selected year (SAR only). */
  fun computeMonthlyBenefitsForYear(
    allWorkEntries: List<WorkEntryEntity>,
    year: Int,
    benefitsRateBps: Int,
  ): List<MonthlyBenefitsRow> {
    val yearWork = filterWorkByYear(allWorkEntries, year)
    return (1..12).mapNotNull { month ->
      val key = HisabDate.yearMonthKey(year, month)
      val mEntries = yearWork.filter { it.dateIso.startsWith(key) }
      if (mEntries.isEmpty()) return@mapNotNull null
      val summary = computeWorkSummary(mEntries, benefitsRateBps)
      MonthlyBenefitsRow(
        yearMonth = key,
        month = month,
        labelEn = "${monthNameEn(month)} $year",
        labelBn = "${monthNameBn(month)} ${MoneyMath.localizeDigits(year.toString(), AppLanguage.BN)}",
        workAmountMinor = summary.totalWorkAmountMinor,
        benefitsMinor = summary.benefitsMinor,
        customers = summary.totalCustomers,
      )
    }
  }

  /**
   * Computes Daily / Monthly / Yearly Personal report rows using the exact same
   * underlying records & formulas as Dashboard and Charts.
   */
  fun computePersonalReportRows(
    period: PersonalReportPeriod,
    allPersonal: List<PersonalTransactionEntity>,
    allWork: List<WorkEntryEntity>,
    allBudgets: List<MonthlyBudgetEntity>,
    allSavings: List<SavingsRecordEntity>,
    allDebts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
    selectedYear: Int,
    selectedMonth: Int,
    benefitsRateBps: Int,
  ): List<PersonalPeriodReportRow> {
    val sarPersonal = filterSarPersonal(allPersonal)
    val sarWork = filterSarWork(allWork)
    val sarBudgets = filterSarBudgets(allBudgets)
    val sarSavings = filterSarSavings(allSavings)

    return when (period) {
      PersonalReportPeriod.DAILY -> {
        val mPersonal = filterPersonalByMonth(sarPersonal, selectedYear, selectedMonth)
        val mWork = filterWorkByMonth(sarWork, selectedYear, selectedMonth)
        val mSavings = filterSavingsByMonth(sarSavings, selectedYear, selectedMonth)
        val dates =
          (mPersonal.map { it.dateIso } + mWork.map { it.dateIso } + mSavings.map { it.dateIso })
            .distinct()
            .sortedDescending()
        dates.map { dateIso ->
          val d = HisabDate.parseIsoOrNull(dateIso)
          val labelEn = d?.let { "%02d %s %04d".format(it.day, monthNameEn(it.month).take(3), it.year) } ?: dateIso
          val labelBn =
            d?.let {
              "${MoneyMath.localizeDigits("%02d".format(it.day), AppLanguage.BN)} ${monthNameBn(it.month)} ${MoneyMath.localizeDigits(it.year.toString(), AppLanguage.BN)}"
            } ?: dateIso
          val summary =
            computePersonalSummary(
              periodKey = dateIso,
              periodTransactions = mPersonal.filter { it.dateIso == dateIso },
              periodWorkEntries = mWork.filter { it.dateIso == dateIso },
              periodBudgets = emptyList(),
              periodSavings = mSavings.filter { it.dateIso == dateIso },
              allSavings = sarSavings,
              allDebts = allDebts,
              categoriesById = categoriesById,
              benefitsRateBps = benefitsRateBps,
            )
          PersonalPeriodReportRow(
            key = dateIso,
            labelEn = labelEn,
            labelBn = labelBn,
            workBenefitsMinor = summary.workBenefitsMinor,
            manualIncomeMinor = summary.manualIncomeMinor,
            totalIncomeMinor = summary.totalIncomeMinor,
            expenseMinor = summary.expenseMinor,
            budgetMinor = 0L,
            remainingBudgetMinor = 0L,
            hasBudgetSet = false,
            savingsDepositMinor = summary.savings.periodDepositsMinor,
            savingsWithdrawalMinor = summary.savings.periodWithdrawalsMinor,
            savingsNetMinor = summary.savings.periodNetMinor,
          )
        }
      }

      PersonalReportPeriod.MONTHLY -> {
        val yearPrefix = "%04d-".format(selectedYear)
        (1..12).mapNotNull { month ->
          val ym = HisabDate.yearMonthKey(selectedYear, month)
          val mPersonal = sarPersonal.filter { it.dateIso.startsWith(ym) }
          val mWork = sarWork.filter { it.dateIso.startsWith(ym) }
          val mBudget = sarBudgets.filter { it.yearMonth == ym }
          val mSavings = sarSavings.filter { it.dateIso.startsWith(ym) }
          val hasAny = mPersonal.isNotEmpty() || mWork.isNotEmpty() || mBudget.isNotEmpty() || mSavings.isNotEmpty()
          if (!hasAny && month != selectedMonth) return@mapNotNull null

          val summary =
            computePersonalSummary(
              periodKey = ym,
              periodTransactions = mPersonal,
              periodWorkEntries = mWork,
              periodBudgets = mBudget,
              periodSavings = mSavings,
              allSavings = sarSavings,
              allDebts = allDebts,
              categoriesById = categoriesById,
              benefitsRateBps = benefitsRateBps,
            )
          PersonalPeriodReportRow(
            key = ym,
            labelEn = "${monthNameEn(month)} $selectedYear",
            labelBn = "${monthNameBn(month)} ${MoneyMath.localizeDigits(selectedYear.toString(), AppLanguage.BN)}",
            workBenefitsMinor = summary.workBenefitsMinor,
            manualIncomeMinor = summary.manualIncomeMinor,
            totalIncomeMinor = summary.totalIncomeMinor,
            expenseMinor = summary.expenseMinor,
            budgetMinor = summary.budget.budgetMinor,
            remainingBudgetMinor = summary.budget.remainingMinor,
            hasBudgetSet = summary.budget.hasBudgetSet,
            savingsDepositMinor = summary.savings.periodDepositsMinor,
            savingsWithdrawalMinor = summary.savings.periodWithdrawalsMinor,
            savingsNetMinor = summary.savings.periodNetMinor,
          )
        }.also {
          @Suppress("UNUSED_EXPRESSION")
          yearPrefix
        }
      }

      PersonalReportPeriod.YEARLY -> {
        val years =
          (
            sarPersonal.mapNotNull { HisabDate.parseIsoOrNull(it.dateIso)?.year } +
              sarWork.mapNotNull { HisabDate.parseIsoOrNull(it.dateIso)?.year } +
              sarSavings.mapNotNull { HisabDate.parseIsoOrNull(it.dateIso)?.year } +
              sarBudgets.mapNotNull { it.yearMonth.take(4).toIntOrNull() } +
              selectedYear
            ).distinct().sortedDescending()

        years.map { yr ->
          val yrPrefix = "%04d-".format(yr)
          val summary =
            computePersonalSummary(
              periodKey = "$yr",
              periodTransactions = sarPersonal.filter { it.dateIso.startsWith(yrPrefix) },
              periodWorkEntries = sarWork.filter { it.dateIso.startsWith(yrPrefix) },
              periodBudgets = sarBudgets.filter { it.yearMonth.startsWith(yrPrefix) },
              periodSavings = sarSavings.filter { it.dateIso.startsWith(yrPrefix) },
              allSavings = sarSavings,
              allDebts = allDebts,
              categoriesById = categoriesById,
              benefitsRateBps = benefitsRateBps,
            )
          PersonalPeriodReportRow(
            key = "$yr",
            labelEn = "$yr",
            labelBn = MoneyMath.localizeDigits("$yr", AppLanguage.BN),
            workBenefitsMinor = summary.workBenefitsMinor,
            manualIncomeMinor = summary.manualIncomeMinor,
            totalIncomeMinor = summary.totalIncomeMinor,
            expenseMinor = summary.expenseMinor,
            budgetMinor = summary.budget.budgetMinor,
            remainingBudgetMinor = summary.budget.remainingMinor,
            hasBudgetSet = summary.budget.hasBudgetSet,
            savingsDepositMinor = summary.savings.periodDepositsMinor,
            savingsWithdrawalMinor = summary.savings.periodWithdrawalsMinor,
            savingsNetMinor = summary.savings.periodNetMinor,
          )
        }
      }
    }
  }

  /** Computes SAR-only Daily / Weekly / Monthly / Yearly Work report rows. */
  fun computeWorkReportRows(
    period: WorkReportPeriod,
    allEntries: List<WorkEntryEntity>,
    selectedYear: Int,
    selectedMonth: Int,
    benefitsRateBps: Int,
  ): List<WorkPeriodReportRow> {
    val sarEntries = filterSarWork(allEntries)
    return when (period) {
      WorkReportPeriod.DAILY -> {
        val monthEntries = filterWorkByMonth(sarEntries, selectedYear, selectedMonth)
        monthEntries
          .groupBy { it.dateIso }
          .toSortedMap(compareByDescending { it })
          .map { (dateIso, dayEntries) ->
            val date = HisabDate.parseIsoOrNull(dateIso)
            val label = date?.let { "%02d/%02d/%04d".format(it.day, it.month, it.year) } ?: dateIso
            WorkPeriodReportRow(
              key = dateIso,
              labelEn = label,
              labelBn = MoneyMath.localizeDigits(label, AppLanguage.BN),
              summary = computeWorkSummary(dayEntries, benefitsRateBps),
            )
          }
      }

      WorkReportPeriod.WEEKLY -> {
        val monthEntries = filterWorkByMonth(sarEntries, selectedYear, selectedMonth)
        val maxDays = HisabDate.daysInMonth(selectedYear, selectedMonth)
        (1..5).mapNotNull { weekIdx ->
          val startDay = (weekIdx - 1) * 7 + 1
          if (startDay > maxDays) return@mapNotNull null
          val endDay = minOf(weekIdx * 7, maxDays)
          val weekEntries =
            monthEntries.filter { entry ->
              val d = HisabDate.parseIsoOrNull(entry.dateIso)?.day ?: -1
              d in startDay..endDay
            }
          WorkPeriodReportRow(
            key = "W$weekIdx",
            labelEn = "Week $weekIdx ($startDay–$endDay)",
            labelBn =
              "সপ্তাহ ${MoneyMath.localizeDigits("$weekIdx", AppLanguage.BN)} (${MoneyMath.localizeDigits("$startDay–$endDay", AppLanguage.BN)})",
            summary = computeWorkSummary(weekEntries, benefitsRateBps),
          )
        }
      }

      WorkReportPeriod.MONTHLY -> {
        val yearEntries = filterWorkByYear(sarEntries, selectedYear)
        (1..12).mapNotNull { month ->
          val prefix = HisabDate.yearMonthKey(selectedYear, month)
          val mEntries = yearEntries.filter { it.dateIso.startsWith(prefix) }
          if (mEntries.isEmpty() && month != selectedMonth) return@mapNotNull null
          WorkPeriodReportRow(
            key = prefix,
            labelEn = "${monthNameEn(month)} $selectedYear",
            labelBn = "${monthNameBn(month)} ${MoneyMath.localizeDigits("$selectedYear", AppLanguage.BN)}",
            summary = computeWorkSummary(mEntries, benefitsRateBps),
          )
        }
      }

      WorkReportPeriod.YEARLY -> {
        val years =
          sarEntries
            .mapNotNull { HisabDate.parseIsoOrNull(it.dateIso)?.year }
            .plus(selectedYear)
            .distinct()
            .sortedDescending()
        years.map { yr ->
          val yEntries = filterWorkByYear(sarEntries, yr)
          WorkPeriodReportRow(
            key = "$yr",
            labelEn = "$yr",
            labelBn = MoneyMath.localizeDigits("$yr", AppLanguage.BN),
            summary = computeWorkSummary(yEntries, benefitsRateBps),
          )
        }
      }
    }
  }

  /**
   * 12-month chart series for the selected year, built from the exact same summary methods
   * as Dashboard and Reports so all figures match 100%.
   */
  fun computeYearlyMonthlyChartSeries(
    year: Int,
    allPersonal: List<PersonalTransactionEntity>,
    allWork: List<WorkEntryEntity>,
    allBudgets: List<MonthlyBudgetEntity>,
    allSavings: List<SavingsRecordEntity>,
    allDebts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
    benefitsRateBps: Int,
  ): List<MonthlyChartPoint> {
    val sarPersonal = filterSarPersonal(allPersonal)
    val sarWork = filterSarWork(allWork)
    val sarBudgets = filterSarBudgets(allBudgets)
    val sarSavings = filterSarSavings(allSavings)

    // Pre-year cumulative savings baseline so savings trend line accurately reflects running balance
    val yearStartIso = "%04d-01-01".format(year)
    var runningSavings =
      sarSavings
        .filter { it.dateIso < yearStartIso }
        .sumOf { rec ->
          when (SavingsDirection.fromKey(rec.direction)) {
            SavingsDirection.DEPOSIT -> rec.amountMinor
            SavingsDirection.WITHDRAWAL -> -rec.amountMinor
            null -> 0L
          }
        }

    return (1..12).map { month ->
      val ym = HisabDate.yearMonthKey(year, month)
      val mPersonal = sarPersonal.filter { it.dateIso.startsWith(ym) }
      val mWork = sarWork.filter { it.dateIso.startsWith(ym) }
      val mBudget = sarBudgets.filter { it.yearMonth == ym }
      val mSavings = sarSavings.filter { it.dateIso.startsWith(ym) }

      val workSum = computeWorkSummary(mWork, benefitsRateBps)
      val personalSum =
        computePersonalSummary(
          periodKey = ym,
          periodTransactions = mPersonal,
          periodWorkEntries = mWork,
          periodBudgets = mBudget,
          periodSavings = mSavings,
          allSavings = sarSavings,
          allDebts = allDebts,
          categoriesById = categoriesById,
          benefitsRateBps = benefitsRateBps,
        )
      runningSavings += personalSum.savings.periodNetMinor

      MonthlyChartPoint(
        month = month,
        shortLabelEn = monthNameEn(month).take(3),
        shortLabelBn = monthShortBn(month),
        totalIncomeMinor = personalSum.totalIncomeMinor,
        workBenefitsMinor = personalSum.workBenefitsMinor,
        manualIncomeMinor = personalSum.manualIncomeMinor,
        expenseMinor = personalSum.expenseMinor,
        budgetMinor = personalSum.budget.budgetMinor,
        savingsNetMinor = personalSum.savings.periodNetMinor,
        cumulativeSavingsMinor = runningSavings,
        workAmountMinor = workSum.totalWorkAmountMinor,
        customerCount = workSum.totalCustomers,
      )
    }
  }

  /** Daily work chart points for the selected month (SAR only). */
  fun computeDailyWorkChartSeries(
    year: Int,
    month: Int,
    allWork: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ): List<DailyWorkChartPoint> {
    val monthEntries = filterWorkByMonth(allWork, year, month).sortedBy { it.dateIso }
    return monthEntries.mapNotNull { entry ->
      val d = HisabDate.parseIsoOrNull(entry.dateIso) ?: return@mapNotNull null
      val isOff = WorkStatus.fromKey(entry.workStatus) == WorkStatus.OFF_DAY
      val amt = if (isOff) 0L else entry.amountMinor
      DailyWorkChartPoint(
        day = d.day,
        dateIso = entry.dateIso,
        workAmountMinor = amt,
        customerCount = if (isOff) 0 else entry.customerCount,
        benefitsMinor = if (isOff) 0L else MoneyMath.calculateBenefitsMinor(amt, benefitsRateBps),
        isOffDay = isOff,
      )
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

  fun monthShortBn(month: Int): String =
    when (month) {
      1 -> "জানু"
      2 -> "ফেব্রু"
      3 -> "মার্চ"
      4 -> "এপ্রি"
      5 -> "মে"
      6 -> "জুন"
      7 -> "জুলা"
      8 -> "আগ"
      9 -> "সেপ্টে"
      10 -> "অক্টো"
      11 -> "নভে"
      12 -> "ডিসে"
      else -> "$month"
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
