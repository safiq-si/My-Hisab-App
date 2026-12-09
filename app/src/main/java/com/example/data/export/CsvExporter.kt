package com.example.data.export

import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SavingsRecordEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.MoneyMath
import com.example.domain.model.WorkStatus

/**
 * Generates RFC-4180 compliant UTF-8 CSV reports (with UTF-8 BOM for Bengali spreadsheet compatibility).
 * Strictly SAR only for all active reports.
 */
object CsvExporter {
  private const val UTF8_BOM = "\uFEFF"

  fun exportPersonalCsv(
    periodLabel: String,
    periodKey: String,
    transactions: List<PersonalTransactionEntity>,
    workEntries: List<WorkEntryEntity>,
    budgets: List<MonthlyBudgetEntity>,
    periodSavings: List<SavingsRecordEntity>,
    allSavings: List<SavingsRecordEntity>,
    debts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
    benefitsRateBps: Int,
  ): String {
    val sarTx = AccountingCalculator.filterSarPersonal(transactions)
    val sarSavings = AccountingCalculator.filterSarSavings(periodSavings)
    val sarDebts = AccountingCalculator.filterSarDebts(debts)
    val summary =
      AccountingCalculator.computePersonalSummary(
        periodKey = periodKey,
        periodTransactions = sarTx,
        periodWorkEntries = workEntries,
        periodBudgets = budgets,
        periodSavings = sarSavings,
        allSavings = allSavings,
        allDebts = sarDebts,
        categoriesById = categoriesById,
        benefitsRateBps = benefitsRateBps,
      )

    val sb = StringBuilder()
    sb.append(UTF8_BOM)
    sb.appendLine("My Hisab - Personal Accounting Report (SAR),${escape(periodLabel)}")
    sb.appendLine("Date,Title,Type,Category (EN),Category (BN),Currency,Amount (SAR),Notes")

    for (tx in sarTx.sortedBy { it.dateIso }) {
      val cat = categoriesById[tx.categoryId]
      sb.appendLine(
        listOf(
          tx.dateIso,
          tx.title,
          tx.type,
          cat?.nameEn ?: "Other",
          cat?.nameBn ?: "অন্যান্য",
          "SAR",
          MoneyMath.formatDecimalAscii(tx.amountMinor),
          tx.notes,
        ).joinToString(",") { escape(it) }
      )
    }

    sb.appendLine()
    sb.appendLine("Personal Summary (SAR)")
    sb.appendLine("Work Benefits Included,Manual Other Income,Total Personal Income,Monthly Budget,Total Expenses,Remaining Budget,Period Savings Net,Total Savings Balance")
    sb.appendLine(
      listOf(
        MoneyMath.formatDecimalAscii(summary.workBenefitsMinor),
        MoneyMath.formatDecimalAscii(summary.manualIncomeMinor),
        MoneyMath.formatDecimalAscii(summary.totalIncomeMinor),
        MoneyMath.formatDecimalAscii(summary.budget.budgetMinor),
        MoneyMath.formatDecimalAscii(summary.expenseMinor),
        MoneyMath.formatDecimalAscii(summary.budget.remainingMinor),
        MoneyMath.formatDecimalAscii(summary.savings.periodNetMinor),
        MoneyMath.formatDecimalAscii(summary.savings.cumulativeBalanceMinor),
      ).joinToString(",")
    )

    if (sarSavings.isNotEmpty()) {
      sb.appendLine()
      sb.appendLine("Savings Records (SAR - Separate from Expenses/Income)")
      sb.appendLine("Date,Title,Direction,Amount (SAR),Notes")
      for (s in sarSavings.sortedBy { it.dateIso }) {
        sb.appendLine(
          listOf(
            s.dateIso,
            s.title,
            s.direction,
            MoneyMath.formatDecimalAscii(s.amountMinor),
            s.notes,
          ).joinToString(",") { escape(it) }
        )
      }
    }

    if (sarDebts.isNotEmpty()) {
      sb.appendLine()
      sb.appendLine("Debts & Receivables (SAR)")
      sb.appendLine("Date,Person,Direction,Total (SAR),Paid (SAR),Remaining (SAR),Status,Notes")
      for (d in sarDebts.sortedBy { it.dateIso }) {
        sb.appendLine(
          listOf(
            d.dateIso,
            d.personName,
            d.direction,
            MoneyMath.formatDecimalAscii(d.amountMinor),
            MoneyMath.formatDecimalAscii(d.effectivePaidMinor),
            MoneyMath.formatDecimalAscii(d.remainingMinor),
            if (d.isSettled) "SETTLED" else "ACTIVE",
            d.notes,
          ).joinToString(",") { escape(it) }
        )
      }
    }

    return sb.toString()
  }

  fun exportWorkCsv(
    periodLabel: String,
    entries: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ): String {
    val sarEntries = AccountingCalculator.filterSarWork(entries)
    val summary = AccountingCalculator.computeWorkSummary(sarEntries, benefitsRateBps)

    val sb = StringBuilder()
    sb.append(UTF8_BOM)
    sb.appendLine("My Hisab - Work Accounting Report (SAR),${escape(periodLabel)},Benefits Rate,${MoneyMath.formatBpsAsPercent(benefitsRateBps)}")
    sb.appendLine("Date,Day,Status,Work Amount (SAR),Customers,Calculated Benefits (SAR),Notes")

    for (entry in sarEntries.sortedBy { it.dateIso }) {
      val status = WorkStatus.fromKey(entry.workStatus) ?: WorkStatus.WORKING_DAY
      val benefitsMinor =
        if (status == WorkStatus.WORKING_DAY) {
          MoneyMath.calculateBenefitsMinor(entry.amountMinor, benefitsRateBps)
        } else {
          0L
        }
      sb.appendLine(
        listOf(
          entry.dateIso,
          AccountingCalculator.dayNameEn(entry.dayOfWeek),
          if (status == WorkStatus.WORKING_DAY) "Working Day" else "Off Day",
          MoneyMath.formatDecimalAscii(entry.amountMinor),
          entry.customerCount.toString(),
          MoneyMath.formatDecimalAscii(benefitsMinor),
          entry.notes,
        ).joinToString(",") { escape(it) }
      )
    }

    sb.appendLine()
    sb.appendLine("Work Summary (SAR Only - Benefits not deducted from Work Amount)")
    sb.appendLine("Total Work Amount (SAR),Benefits Rate,Calculated Benefits (SAR),Total Customers,Working Days,Off Days")
    sb.appendLine(
      listOf(
        MoneyMath.formatDecimalAscii(summary.totalWorkAmountMinor),
        MoneyMath.formatBpsAsPercent(benefitsRateBps),
        MoneyMath.formatDecimalAscii(summary.benefitsMinor),
        summary.totalCustomers.toString(),
        summary.workingDays.toString(),
        summary.offDays.toString(),
      ).joinToString(",")
    )
    return sb.toString()
  }

  private fun escape(raw: String): String {
    val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
    if (!needsQuotes) return raw
    return "\"" + raw.replace("\"", "\"\"") + "\""
  }
}
