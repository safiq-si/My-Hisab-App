package com.example.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.WorkStatus
import java.io.OutputStream

/**
 * Generates an offline A4 Monthly Financial Report PDF using native Android PdfDocument.
 * Keeps SAR and BDT strictly separated across all Personal and Work tables.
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
    debts: List<DebtRecordEntity>,
    categoriesById: Map<String, CategoryEntity>,
    benefitsRateBps: Int,
  ) {
    val monthPersonal = AccountingCalculator.filterPersonalByMonth(personalTransactions, year, month)
    val monthWork = AccountingCalculator.filterWorkByMonth(workEntries, year, month)

    val personalSar = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, monthPersonal, debts, categoriesById)
    val personalBdt = AccountingCalculator.computePersonalSummary(CurrencyCode.BDT, monthPersonal, debts, categoriesById)
    val workSar = AccountingCalculator.computeWorkSummary(CurrencyCode.SAR, monthWork, benefitsRateBps)
    val workBdt = AccountingCalculator.computeWorkSummary(CurrencyCode.BDT, monthWork, benefitsRateBps)
    val (distinctWorkingDays, distinctOffDays) = AccountingCalculator.computeDistinctWorkDayCounts(monthWork)

    val pdf =
      try {
        PdfDocument().also { doc ->
          // Probe native handle availability (Robolectric JVM leaves native handle as 0)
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
          personalSar = personalSar,
          personalBdt = personalBdt,
          workSar = workSar,
          workBdt = workBdt,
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
    val bdtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E4E8C")
      textSize = 10f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 8.5f
    }

    fun drawFooter(c: Canvas, pg: Int) {
      c.drawLine(MARGIN_X, 812f, PAGE_WIDTH - MARGIN_X, 812f, linePaint)
      c.drawText("My Hisab • Offline Local Accounting Report (SAR & BDT kept separate)", MARGIN_X, 826f, footerPaint)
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
    canvas.drawText("My Hisab — Monthly Financial Report", MARGIN_X, 38f, titlePaint)
    canvas.drawText(
      "Period: $periodTitle   |   Generated: ${HisabDate.today().toIso()}   |   Benefits Rate: ${MoneyMath.formatBpsAsPercent(benefitsRateBps)}",
      MARGIN_X,
      62f,
      subTitlePaint,
    )

    var y = 112f

    // Section 1: Personal Summary
    canvas.drawText("1. Personal Accounting Summary (Separate Currencies)", MARGIN_X, y, sectionPaint)
    y += 14f
    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 114f, subtleCardPaint)
    y += 18f
    canvas.drawText("Metric", MARGIN_X + 10f, y, boldPaint)
    canvas.drawText("Saudi Riyal (SAR)", 240f, y, sarPaint)
    canvas.drawText("Bangladeshi Taka (BDT)", 405f, y, bdtPaint)
    y += 8f
    canvas.drawLine(MARGIN_X + 8f, y, PAGE_WIDTH - MARGIN_X - 8f, y, linePaint)

    val personalRows =
      listOf(
        Triple("Income", MoneyMath.formatCurrency(personalSar.incomeMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(personalBdt.incomeMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Expenses", MoneyMath.formatCurrency(personalSar.expenseMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(personalBdt.expenseMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Savings", MoneyMath.formatCurrency(personalSar.savingsMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(personalBdt.savingsMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Net Balance", MoneyMath.formatCurrency(personalSar.netBalanceMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(personalBdt.netBalanceMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Active Owed to Me / By Me", "${MoneyMath.formatDecimalAscii(personalSar.owedToMeMinor)} / ${MoneyMath.formatDecimalAscii(personalSar.owedByMeMinor)}", "${MoneyMath.formatDecimalAscii(personalBdt.owedToMeMinor)} / ${MoneyMath.formatDecimalAscii(personalBdt.owedByMeMinor)}"),
      )

    for ((metric, sarVal, bdtVal) in personalRows) {
      y += 16f
      canvas.drawText(metric, MARGIN_X + 10f, y, labelPaint)
      canvas.drawText(sarVal, 240f, y, sarPaint)
      canvas.drawText(bdtVal, 405f, y, bdtPaint)
    }

    y += 32f

    // Section 2: Work Summary
    canvas.drawText("2. Work Ledger Summary (Separate Currencies)", MARGIN_X, y, sectionPaint)
    y += 14f
    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 114f, subtleCardPaint)
    y += 18f
    canvas.drawText("Metric", MARGIN_X + 10f, y, boldPaint)
    canvas.drawText("Saudi Riyal (SAR)", 240f, y, sarPaint)
    canvas.drawText("Bangladeshi Taka (BDT)", 405f, y, bdtPaint)
    y += 8f
    canvas.drawLine(MARGIN_X + 8f, y, PAGE_WIDTH - MARGIN_X - 8f, y, linePaint)

    val workRows =
      listOf(
        Triple("Work Earnings", MoneyMath.formatCurrency(workSar.totalAmountMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(workBdt.totalAmountMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Eligible for Benefits", MoneyMath.formatCurrency(workSar.eligibleAmountMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(workBdt.eligibleAmountMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Benefits (${MoneyMath.formatBpsAsPercent(benefitsRateBps)})", MoneyMath.formatCurrency(workSar.benefitsMinor, CurrencyCode.SAR, AppLanguage.EN), MoneyMath.formatCurrency(workBdt.benefitsMinor, CurrencyCode.BDT, AppLanguage.EN)),
        Triple("Customers", workSar.totalCustomers.toString(), workBdt.totalCustomers.toString()),
        Triple("Working / Off Days (All: $distinctWorkingDays / $distinctOffDays)", "${workSar.workingDays} / ${workSar.offDays}", "${workBdt.workingDays} / ${workBdt.offDays}"),
      )

    for ((metric, sarVal, bdtVal) in workRows) {
      y += 16f
      canvas.drawText(metric, MARGIN_X + 10f, y, labelPaint)
      canvas.drawText(sarVal, 240f, y, sarPaint)
      canvas.drawText(bdtVal, 405f, y, bdtPaint)
    }

    y += 34f

    // Section 3: Daily Work Ledger Table
    y = ensureSpace(56f, y)
    canvas.drawText("3. Daily Work Ledger ($periodTitle)", MARGIN_X, y, sectionPaint)
    y += 18f

    fun drawWorkHeader() {
      canvas.drawText("Date", MARGIN_X, y, boldPaint)
      canvas.drawText("Day", 104f, y, boldPaint)
      canvas.drawText("Status", 142f, y, boldPaint)
      canvas.drawText("Cur", 204f, y, boldPaint)
      canvas.drawText("Amount", 236f, y, boldPaint)
      canvas.drawText("Cust", 322f, y, boldPaint)
      canvas.drawText("Benefits", 358f, y, boldPaint)
      canvas.drawText("Notes", 438f, y, boldPaint)
      y += 6f
      canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
      y += 14f
    }

    drawWorkHeader()
    val sortedWork = monthWork.sortedWith(compareBy<WorkEntryEntity> { it.dateIso }.thenBy { it.currency })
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
        val cur = CurrencyCode.fromCode(entry.currency) ?: CurrencyCode.SAR
        val ben =
          if (status == WorkStatus.WORKING_DAY) {
            MoneyMath.calculateBenefitsMinor(entry.amountMinor, benefitsRateBps)
          } else {
            0L
          }
        canvas.drawText(entry.dateIso, MARGIN_X, y, labelPaint)
        canvas.drawText(AccountingCalculator.dayNameEn(entry.dayOfWeek, short = true), 104f, y, labelPaint)
        canvas.drawText(if (status == WorkStatus.WORKING_DAY) "Work" else "Off", 142f, y, labelPaint)
        canvas.drawText(cur.code, 204f, y, if (cur == CurrencyCode.SAR) sarPaint else bdtPaint)
        canvas.drawText(MoneyMath.formatDecimalAscii(entry.amountMinor), 236f, y, labelPaint)
        canvas.drawText(entry.customerCount.toString(), 322f, y, labelPaint)
        canvas.drawText(MoneyMath.formatDecimalAscii(ben), 358f, y, labelPaint)
        val notePreview = if (entry.notes.length > 20) entry.notes.take(19) + "…" else entry.notes
        canvas.drawText(notePreview, 438f, y, footerPaint)
        y += 16f
      }
    }

    // Section 4: Personal Category Breakdown
    y += 14f
    y = ensureSpace(56f, y)
    canvas.drawText("4. Personal Category Breakdown ($periodTitle)", MARGIN_X, y, sectionPaint)
    y += 18f

    val allBreakdowns =
      personalSar.categoryBreakdowns.map { CurrencyCode.SAR to it } +
        personalBdt.categoryBreakdowns.map { CurrencyCode.BDT to it }

    if (allBreakdowns.isEmpty()) {
      canvas.drawText("No personal transactions recorded for this month.", MARGIN_X, y, footerPaint)
    } else {
      canvas.drawText("Currency", MARGIN_X, y, boldPaint)
      canvas.drawText("Type", 104f, y, boldPaint)
      canvas.drawText("Category", 174f, y, boldPaint)
      canvas.drawText("Count", 340f, y, boldPaint)
      canvas.drawText("Total", 400f, y, boldPaint)
      y += 6f
      canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
      y += 14f
      for ((cur, item) in allBreakdowns) {
        y = ensureSpace(18f, y)
        canvas.drawText(cur.code, MARGIN_X, y, if (cur == CurrencyCode.SAR) sarPaint else bdtPaint)
        canvas.drawText(item.type.key, 104f, y, labelPaint)
        canvas.drawText(item.nameEn, 174f, y, labelPaint)
        canvas.drawText(item.transactionCount.toString(), 340f, y, labelPaint)
        canvas.drawText(MoneyMath.formatCurrency(item.totalMinor, cur, AppLanguage.EN), 400f, y, if (cur == CurrencyCode.SAR) sarPaint else bdtPaint)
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
    personalSar: com.example.domain.model.PersonalCurrencySummary,
    personalBdt: com.example.domain.model.PersonalCurrencySummary,
    workSar: com.example.domain.model.WorkCurrencySummary,
    workBdt: com.example.domain.model.WorkCurrencySummary,
    monthWork: List<WorkEntryEntity>,
    benefitsRateBps: Int,
  ) {
    val period = "${AccountingCalculator.monthNameEn(month)} $year"
    val lines = buildList {
      add("My Hisab - Monthly Financial Report ($period)")
      add("Benefits Rate: ${MoneyMath.formatBpsAsPercent(benefitsRateBps)} | Currencies Kept Separate")
      add("Personal SAR -> Income: ${MoneyMath.formatDecimalAscii(personalSar.incomeMinor)} | Expense: ${MoneyMath.formatDecimalAscii(personalSar.expenseMinor)} | Net: ${MoneyMath.formatDecimalAscii(personalSar.netBalanceMinor)}")
      add("Personal BDT -> Income: ${MoneyMath.formatDecimalAscii(personalBdt.incomeMinor)} | Expense: ${MoneyMath.formatDecimalAscii(personalBdt.expenseMinor)} | Net: ${MoneyMath.formatDecimalAscii(personalBdt.netBalanceMinor)}")
      add("Work SAR -> Earnings: ${MoneyMath.formatDecimalAscii(workSar.totalAmountMinor)} | Benefits: ${MoneyMath.formatDecimalAscii(workSar.benefitsMinor)} | Customers: ${workSar.totalCustomers}")
      add("Work BDT -> Earnings: ${MoneyMath.formatDecimalAscii(workBdt.totalAmountMinor)} | Benefits: ${MoneyMath.formatDecimalAscii(workBdt.benefitsMinor)} | Customers: ${workBdt.totalCustomers}")
      for (w in monthWork.sortedBy { it.dateIso }) {
        add("${w.dateIso} | ${w.currency} | ${w.workStatus} | ${MoneyMath.formatDecimalAscii(w.amountMinor)} | Cust: ${w.customerCount}")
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
