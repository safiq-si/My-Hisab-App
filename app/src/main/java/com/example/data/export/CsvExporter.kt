package com.example.data.export

import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.CurrencyCode
import com.example.domain.model.MoneyMath
import com.example.domain.model.WorkStatus

/**
 * Generates RFC-4180 compliant UTF-8 CSV reports (with UTF-8 BOM for Bengali spreadsheet compatibility).
 * Always keeps SAR and BDT totals completely separate.
 */
object CsvExporter {
  private const val UTF8_BOM = "\uFEFF"

  fun exportPersonalCsv(
    periodLabel: String,
    transactions: List<PersonalTransactionEntity>,
    debts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
  ): String {
    val sb = StringBuilder()
    sb.append(UTF8_BOM)
    sb.appendLine("My Hisab - Personal Accounting Report,${escape(periodLabel)}")
    sb.appendLine("Date,Title,Type,Category (EN),Category (BN),Currency,Amount,Notes")

    for (tx in transactions.sortedBy { it.dateIso }) {
      val cat = categoriesById[tx.categoryId]
      sb.appendLine(
        listOf(
          tx.dateIso,
          tx.title,
          tx.type,
          cat?.nameEn ?: "Other",
          cat?.nameBn ?: "অন্যান্য",
          tx.currency,
          MoneyMath.formatDecimalAscii(tx.amountMinor),
          tx.notes,
        ).joinToString(",") { escape(it) }
      )
    }

    val sar = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, transactions, debts, categoriesById)
    val bdt = AccountingCalculator.computePersonalSummary(CurrencyCode.BDT, transactions, debts, categoriesById)

    sb.appendLine()
    sb.appendLine("Currency Summary (Separated - Never Combined)")
    sb.appendLine("Currency,Income,Expense,Savings,Net Balance,Active Owed To Me,Active Owed By Me")
    sb.appendLine(
      listOf(
        "SAR",
        MoneyMath.formatDecimalAscii(sar.incomeMinor),
        MoneyMath.formatDecimalAscii(sar.expenseMinor),
        MoneyMath.formatDecimalAscii(sar.savingsMinor),
        MoneyMath.formatDecimalAscii(sar.netBalanceMinor),
        MoneyMath.formatDecimalAscii(sar.owedToMeMinor),
        MoneyMath.formatDecimalAscii(sar.owedByMeMinor),
      ).joinToString(",")
    )
    sb.appendLine(
      listOf(
        "BDT",
        MoneyMath.formatDecimalAscii(bdt.incomeMinor),
        MoneyMath.formatDecimalAscii(bdt.expenseMinor),
        MoneyMath.formatDecimalAscii(bdt.savingsMinor),
        MoneyMath.formatDecimalAscii(bdt.netBalanceMinor),
        MoneyMath.formatDecimalAscii(bdt.owedToMeMinor),
        MoneyMath.formatDecimalAscii(bdt.owedByMeMinor),
      ).joinToString(",")
    )
    return sb.toString()
  }

  fun exportWorkCsv(
    periodLabel: String,
    entries: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ): String {
    val sb = StringBuilder()
    sb.append(UTF8_BOM)
    sb.appendLine("My Hisab - Work Ledger Report,${escape(periodLabel)},Benefits Rate,${MoneyMath.formatBpsAsPercent(benefitsRateBps)}")
    sb.appendLine("Date,Day,Status,Currency,Amount,Customers,Benefits,Notes")

    for (entry in entries.sortedWith(compareBy<WorkEntryEntity> { it.dateIso }.thenBy { it.currency })) {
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
          entry.currency,
          MoneyMath.formatDecimalAscii(entry.amountMinor),
          entry.customerCount.toString(),
          MoneyMath.formatDecimalAscii(benefitsMinor),
          entry.notes,
        ).joinToString(",") { escape(it) }
      )
    }

    val sar = AccountingCalculator.computeWorkSummary(CurrencyCode.SAR, entries, benefitsRateBps)
    val bdt = AccountingCalculator.computeWorkSummary(CurrencyCode.BDT, entries, benefitsRateBps)

    sb.appendLine()
    sb.appendLine("Currency Summary (Separated - Never Combined)")
    sb.appendLine("Currency,Total Amount,Eligible Work Amount,Benefits,Customers,Working Days,Off Days")
    sb.appendLine(
      listOf(
        "SAR",
        MoneyMath.formatDecimalAscii(sar.totalAmountMinor),
        MoneyMath.formatDecimalAscii(sar.eligibleAmountMinor),
        MoneyMath.formatDecimalAscii(sar.benefitsMinor),
        sar.totalCustomers.toString(),
        sar.workingDays.toString(),
        sar.offDays.toString(),
      ).joinToString(",")
    )
    sb.appendLine(
      listOf(
        "BDT",
        MoneyMath.formatDecimalAscii(bdt.totalAmountMinor),
        MoneyMath.formatDecimalAscii(bdt.eligibleAmountMinor),
        MoneyMath.formatDecimalAscii(bdt.benefitsMinor),
        bdt.totalCustomers.toString(),
        bdt.workingDays.toString(),
        bdt.offDays.toString(),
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
