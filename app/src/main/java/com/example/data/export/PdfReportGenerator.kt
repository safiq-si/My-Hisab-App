package com.example.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SavingsRecordEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.PersonalSarSummary
import com.example.domain.model.WorkSarSummary
import com.example.domain.model.WorkStatus
import java.io.OutputStream

/**
 * Generates an offline A4 Monthly Financial Report PDF (SAR ONLY) using native Android PdfDocument.
 * Strictly separates Work Records from Personal Accounting; only Work Benefits flow into Personal Income.
 */
object PdfReportGenerator {
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_X = 36f
  private const val MAX_Y = 795f

  fun generateMonthlyReportPdf(
    outputStream: OutputStream,
    year: Int,
    month: Int,
    personalTransactions: List<PersonalTransactionEntity>,
    workEntries: List<WorkEntryEntity>,
    monthlyBudgets: List<MonthlyBudgetEntity>,
    savingsRecords: List<SavingsRecordEntity>,
    debts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
    benefitsRateBps: Int,
  ) {
    val ym = HisabDate.yearMonthKey(year, month)
    val monthPersonal = AccountingCalculator.filterPersonalByMonth(personalTransactions, year, month)
    val monthWork = AccountingCalculator.filterWorkByMonth(workEntries, year, month)
    val monthBudgets = monthlyBudgets.filter { it.yearMonth == ym && AccountingCalculator.isSar(it.currency) }
    val monthSavings = AccountingCalculator.filterSavingsByMonth(savingsRecords, year, month)

    val workSummary = AccountingCalculator.computeWorkSummary(monthWork, benefitsRateBps)
    val personalSummary =
      AccountingCalculator.computePersonalSummary(
        periodKey = ym,
        periodTransactions = monthPersonal,
        periodWorkEntries = monthWork,
        periodBudgets = monthBudgets,
        periodSavings = monthSavings,
        allSavings = savingsRecords,
        allDebts = debts,
        categoriesById = categoriesById,
        benefitsRateBps = benefitsRateBps,
      )

    val pdf =
      try {
        PdfDocument().also { doc ->
          val testPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
          doc.finishPage(testPage)
          doc.close()
        }
        PdfDocument()
      } catch (_: Throwable) {
        generatePurePdf14(
          outputStream = outputStream,
          year = year,
          month = month,
          personal = personalSummary,
          work = workSummary,
          monthWork = monthWork,
          benefitsRateBps = benefitsRateBps,
        )
        return
      }

    var pageNumber = 1
    var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas = page.canvas

    val headerBgPaint = Paint().apply { color = Color.parseColor("#0E4D45") }
    val subtleCardPaint = Paint().apply { color = Color.parseColor("#F3F6F5") }
    val linePaint = Paint().apply {
      color = Color.parseColor("#D5DDD9")
      strokeWidth = 1f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D7EFEA")
      textSize = 10f
    }
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0E4D45")
      textSize = 13f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      textSize = 10f
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 10f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val sarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0E6B5E")
      textSize = 10f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 8.5f
    }

    fun fmtSar(minor: Long): String = MoneyMath.formatCurrency(minor, CurrencyCode.SAR, AppLanguage.EN)

    fun drawFooter(c: Canvas, pg: Int) {
      c.drawLine(MARGIN_X, 812f, PAGE_WIDTH - MARGIN_X, 812f, linePaint)
      c.drawText("My Hisab • Offline Local Accounting Report (SAR Only)", MARGIN_X, 826f, footerPaint)
      c.drawText("Page $pg", PAGE_WIDTH - MARGIN_X - 36f, 826f, footerPaint)
    }

    fun ensureSpace(neededHeight: Float, currentY: Float): Float {
      if (currentY + neededHeight <= MAX_Y) return currentY
      drawFooter(canvas, pageNumber)
      pdf.finishPage(page)
      pageNumber++
      page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      canvas = page.canvas
      return 48f
    }

    // Header Banner
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, headerBgPaint)
    val periodTitle = "${AccountingCalculator.monthNameEn(month)} $year"
    val rateStr = MoneyMath.formatBpsAsPercent(benefitsRateBps)
    canvas.drawText("My Hisab — Monthly Accounting Report (SAR)", MARGIN_X, 38f, titlePaint)
    canvas.drawText(
      "Period: $periodTitle   |   Generated: ${HisabDate.today().toIso()}   |   Benefits Rate: $rateStr",
      MARGIN_X,
      62f,
      subTitlePaint,
    )

    var y = 110f

    // Section 1: Personal Accounting Overview (SAR)
    canvas.drawText("1. Personal Accounting Overview (SAR)", MARGIN_X, y, sectionPaint)
    y += 12f
    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 178f, subtleCardPaint)
    y += 18f

    val personalRows =
      listOf(
        "Total Personal Income (Benefits + Other)" to fmtSar(personalSummary.totalIncomeMinor),
        "  • Work Benefits Linked ($rateStr)" to fmtSar(personalSummary.workBenefitsMinor),
        "  • Other Manual Income" to fmtSar(personalSummary.manualIncomeMinor),
        "Monthly Budget (Spending Limit)" to if (personalSummary.budget.hasBudgetSet) fmtSar(personalSummary.budget.budgetMinor) else "Not Set",
        "Personal Expenses" to fmtSar(personalSummary.expenseMinor),
        "Remaining Monthly Budget" to if (personalSummary.budget.hasBudgetSet) fmtSar(personalSummary.budget.remainingMinor) else "—",
        "Savings (Month Net / Total Balance)" to "${fmtSar(personalSummary.savings.periodNetMinor)} / ${fmtSar(personalSummary.savings.cumulativeBalanceMinor)}",
        "Receivables Remaining (Owed to Me)" to fmtSar(personalSummary.debts.receivableRemainingMinor),
        "Payables Remaining (Owed by Me)" to fmtSar(personalSummary.debts.payableRemainingMinor),
      )

    for ((metric, value) in personalRows) {
      canvas.drawText(metric, MARGIN_X + 10f, y, if (metric.startsWith("  ")) labelPaint else boldPaint)
      canvas.drawText(value, 350f, y, sarPaint)
      y += 17f
    }

    y += 22f

    // Section 2: Work Accounting Summary (Work Records Only — SAR)
    canvas.drawText("2. Work Accounting Summary (Work Records Only)", MARGIN_X, y, sectionPaint)
    y += 12f
    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 98f, subtleCardPaint)
    y += 18f

    val workRows =
      listOf(
        "Total Work Amount (SAR)" to fmtSar(workSummary.totalWorkAmountMinor),
        "Benefits Calculated ($rateStr of Work Amount)" to fmtSar(workSummary.benefitsMinor),
        "Total Customers" to workSummary.totalCustomers.toString(),
        "Working Days / Off Days" to "${workSummary.workingDays} / ${workSummary.offDays}",
      )

    for ((metric, value) in workRows) {
      canvas.drawText(metric, MARGIN_X + 10f, y, boldPaint)
      canvas.drawText(value, 350f, y, sarPaint)
      y += 18f
    }

    y += 24f

    // Section 3: Daily Work Ledger Table
    y = ensureSpace(56f, y)
    canvas.drawText("3. Daily Work Records ($periodTitle)", MARGIN_X, y, sectionPaint)
    y += 18f

    fun drawWorkHeader() {
      canvas.drawText("Date", MARGIN_X, y, boldPaint)
      canvas.drawText("Day", 110f, y, boldPaint)
      canvas.drawText("Status", 156f, y, boldPaint)
      canvas.drawText("Work (SAR)", 230f, y, boldPaint)
      canvas.drawText("Cust", 322f, y, boldPaint)
      canvas.drawText("Benefits", 362f, y, boldPaint)
      canvas.drawText("Notes", 442f, y, boldPaint)
      y += 6f
      canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
      y += 14f
    }

    drawWorkHeader()
    val sortedWork = monthWork.sortedBy { it.dateIso }
    if (sortedWork.isEmpty()) {
      canvas.drawText("No work entries recorded for this month.", MARGIN_X, y, footerPaint)
      y += 20f
    } else {
      for (entry in sortedWork) {
        val prevY = y
        y = ensureSpace(18f, y)
        if (y < prevY) {
          drawWorkHeader()
        }
        val status = WorkStatus.fromKey(entry.workStatus) ?: WorkStatus.WORKING_DAY
        val ben =
          if (status == WorkStatus.WORKING_DAY) {
            MoneyMath.calculateBenefitsMinor(entry.amountMinor, benefitsRateBps)
          } else {
            0L
          }
        canvas.drawText(entry.dateIso, MARGIN_X, y, labelPaint)
        canvas.drawText(AccountingCalculator.dayNameEn(entry.dayOfWeek, short = true), 110f, y, labelPaint)
        canvas.drawText(if (status == WorkStatus.WORKING_DAY) "Working" else "Off Day", 156f, y, labelPaint)
        canvas.drawText(MoneyMath.formatDecimalAscii(entry.amountMinor), 230f, y, sarPaint)
        canvas.drawText(entry.customerCount.toString(), 322f, y, labelPaint)
        canvas.drawText(MoneyMath.formatDecimalAscii(ben), 362f, y, labelPaint)
        val notePreview = if (entry.notes.length > 20) entry.notes.take(19) + "…" else entry.notes
        canvas.drawText(notePreview, 442f, y, footerPaint)
        y += 16f
      }
    }

    // Section 4: Personal Expense Category Breakdown
    y += 14f
    y = ensureSpace(56f, y)
    canvas.drawText("4. Personal Expense Categories ($periodTitle)", MARGIN_X, y, sectionPaint)
    y += 18f

    if (personalSummary.expenseBreakdowns.isEmpty()) {
      canvas.drawText("No personal expenses recorded for this month.", MARGIN_X, y, footerPaint)
    } else {
      canvas.drawText("Category", MARGIN_X, y, boldPaint)
      canvas.drawText("Count", 310f, y, boldPaint)
      canvas.drawText("Total (SAR)", 380f, y, boldPaint)
      y += 6f
      canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
      y += 14f
      for (item in personalSummary.expenseBreakdowns) {
        y = ensureSpace(18f, y)
        canvas.drawText(item.nameEn, MARGIN_X, y, labelPaint)
        canvas.drawText(item.transactionCount.toString(), 310f, y, labelPaint)
        canvas.drawText(fmtSar(item.totalMinor), 380f, y, sarPaint)
        y += 16f
      }
    }

    drawFooter(canvas, pageNumber)
    pdf.finishPage(page)

    try {
      pdf.writeTo(outputStream)
    } finally {
      pdf.close()
    }
  }

  private fun generatePurePdf14(
    outputStream: OutputStream,
    year: Int,
    month: Int,
    personal: PersonalSarSummary,
    work: WorkSarSummary,
    monthWork: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ) {
    val period = "${AccountingCalculator.monthNameEn(month)} $year"
    val lines = buildList {
      add("My Hisab - Monthly Accounting Report ($period) [SAR ONLY]")
      add("Benefits Rate: ${MoneyMath.formatBpsAsPercent(benefitsRateBps)}")
      add("Personal Income: ${MoneyMath.formatDecimalAscii(personal.totalIncomeMinor)} SAR (Benefits: ${MoneyMath.formatDecimalAscii(personal.workBenefitsMinor)} + Manual: ${MoneyMath.formatDecimalAscii(personal.manualIncomeMinor)})")
      add("Monthly Budget: ${MoneyMath.formatDecimalAscii(personal.budget.budgetMinor)} SAR | Expenses: ${MoneyMath.formatDecimalAscii(personal.expenseMinor)} SAR | Remaining: ${MoneyMath.formatDecimalAscii(personal.budget.remainingMinor)} SAR")
      add("Savings Balance: ${MoneyMath.formatDecimalAscii(personal.savings.cumulativeBalanceMinor)} SAR | Month Net: ${MoneyMath.formatDecimalAscii(personal.savings.periodNetMinor)} SAR")
      add("Work Amount: ${MoneyMath.formatDecimalAscii(work.totalWorkAmountMinor)} SAR | Work Benefits: ${MoneyMath.formatDecimalAscii(work.benefitsMinor)} SAR | Customers: ${work.totalCustomers}")
      for (w in monthWork.sortedBy { it.dateIso }) {
        add("${w.dateIso} | ${w.workStatus} | ${MoneyMath.formatDecimalAscii(w.amountMinor)} SAR | Cust: ${w.customerCount}")
      }
    }

    fun pdfEscape(s: String): String =
      s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").filter { it.code in 32..126 }

    val streamBody = buildString {
      append("BT\n/F1 10 Tf\n")
      var y = 800
      for (line in lines) {
        if (y < 40) break
        append("1 0 0 1 36 $y Tm (${pdfEscape(line)}) Tj\n")
        y -= 16
      }
      append("ET\n")
    }
    val streamBytes = streamBody.toByteArray(Charsets.US_ASCII)

    val out = StringBuilder()
    val offsets = mutableListOf<Int>()
    out.append("%PDF-1.4\n")

    fun addObj(id: Int, body: String) {
      offsets.add(out.length)
      out.append("$id 0 obj\n$body\nendobj\n")
    }

    addObj(1, "<< /Type /Catalog /Pages 2 0 R >>")
    addObj(2, "<< /Type /Pages /Kids [3 0 R] /Count 1 >>")
    addObj(
      3,
      "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
    )
    addObj(4, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
    addObj(5, "<< /Length ${streamBytes.size} >>\nstream\n$streamBody\nendstream")

    val xrefPos = out.length
    out.append("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
    for (off in offsets) {
      out.append("%010d 00000 n \n".format(off))
    }
    out.append("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
    outputStream.write(out.toString().toByteArray(Charsets.US_ASCII))
    outputStream.flush()
  }
}
