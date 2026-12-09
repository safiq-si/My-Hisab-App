package com.example

import com.example.data.local.DefaultCategories
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.WorkReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingLogicUnitTest {

  @Test
  fun `money parsing supports English and Bengali digits without floating point drift`() {
    assertEquals(125050L, MoneyMath.parseToMinorUnits("1250.50"))
    assertEquals(125050L, MoneyMath.parseToMinorUnits("১,২৫০.৫০"))
    assertEquals(100L, MoneyMath.parseToMinorUnits("1"))
    assertEquals(5L, MoneyMath.parseToMinorUnits("0.05"))
    assertEquals(0L, MoneyMath.parseToMinorUnits("0"))
    // Reject negative and >2 decimal places
    assertNull(MoneyMath.parseToMinorUnits("-50"))
    assertNull(MoneyMath.parseToMinorUnits("12.345"))
    assertNull(MoneyMath.parseToMinorUnits("abc"))
  }

  @Test
  fun `ten percent and custom benefits calculations use exact HALF_UP integer minor math`() {
    // 100.00 SAR (10,000 halalas) @ 10% (1000 bps) = 10.00 SAR (1,000 halalas)
    assertEquals(1000L, MoneyMath.calculateBenefitsMinor(10_000L, 1000))
    // 333.35 SAR (33,335 halalas) @ 10% = 3,333.5 -> HALF_UP = 3,334 halalas (33.34 SAR)
    assertEquals(3334L, MoneyMath.calculateBenefitsMinor(33_335L, 1000))
    // 250.00 BDT (25,000 paisa) @ 12.5% (1250 bps) = 3,125 paisa (31.25 BDT)
    assertEquals(3125L, MoneyMath.calculateBenefitsMinor(25_000L, 1250))
    assertEquals(0L, MoneyMath.calculateBenefitsMinor(0L, 1000))
    assertEquals(1250, MoneyMath.parsePercentToBps("12.5"))
    assertEquals(1000, MoneyMath.parsePercentToBps("১০"))
  }

  @Test
  fun `currency formatting keeps SAR and BDT distinct in English and Bengali`() {
    assertEquals("SAR 1,250.50", MoneyMath.formatCurrency(125_050L, CurrencyCode.SAR, AppLanguage.EN))
    assertEquals("৳ 1,25,400.75", MoneyMath.formatCurrency(12_540_075L, CurrencyCode.BDT, AppLanguage.EN))
    assertEquals("১,২৫০.৫০ রিয়াল", MoneyMath.formatCurrency(125_050L, CurrencyCode.SAR, AppLanguage.BN))
    assertEquals("৳ ১,২৫,৪০০.৭৫", MoneyMath.formatCurrency(12_540_075L, CurrencyCode.BDT, AppLanguage.BN))
  }

  @Test
  fun `leap years month boundaries and weekday calculations are exact`() {
    assertTrue(HisabDate.isLeapYear(2024))
    assertTrue(HisabDate.isLeapYear(2028))
    assertTrue(HisabDate.isLeapYear(2000))
    assertFalse(HisabDate.isLeapYear(2025))
    assertFalse(HisabDate.isLeapYear(2026))
    assertFalse(HisabDate.isLeapYear(1900))

    assertEquals(29, HisabDate.daysInMonth(2024, 2))
    assertEquals(28, HisabDate.daysInMonth(2025, 2))
    assertNull(HisabDate.parseIsoOrNull("2025-02-29"))

    val leapDay = HisabDate.parseIso("2024-02-29")
    assertEquals(4, leapDay.dayOfWeekIso()) // 2024-02-29 was Thursday (ISO 4)
    assertEquals(HisabDate(2024, 3, 1), leapDay.plusDays(1))
    assertEquals(HisabDate(2024, 2, 28), leapDay.minusDays(1))

    // Year rollover
    assertEquals(HisabDate(2027, 1, 1), HisabDate(2026, 12, 31).plusDays(1))
    assertEquals(HisabDate(2025, 12, 31), HisabDate(2026, 1, 1).minusDays(1))

    // Known weekday check: 2026-12-07 is Monday (ISO 1), 2026-12-09 is Wednesday (ISO 3)
    assertEquals(1, HisabDate(2026, 12, 7).dayOfWeekIso())
    assertEquals(3, HisabDate(2026, 12, 9).dayOfWeekIso())
  }

  @Test
  fun `personal and work calculations strictly separate SAR and BDT and exclude off days from benefits`() {
    val cats = DefaultCategories.create().associateBy { it.id }
    val txs =
      listOf(
        PersonalTransactionEntity("p1", "2026-03-01", "Salary SAR", 500_000L, "SAR", "INCOME", "cat_salary", "", 1L, 1L),
        PersonalTransactionEntity("p2", "2026-03-05", "Food SAR", 45_025L, "SAR", "EXPENSE", "cat_food", "", 2L, 2L),
        PersonalTransactionEntity("p3", "2026-03-08", "Savings SAR", 100_000L, "SAR", "SAVINGS", "cat_savings", "", 3L, 3L),
        PersonalTransactionEntity("p4", "2026-03-02", "Family Transfer", 2_500_000L, "BDT", "INCOME", "cat_salary", "", 4L, 4L),
        PersonalTransactionEntity("p5", "2026-03-09", "House Rent BDT", 1_200_000L, "BDT", "EXPENSE", "cat_rent", "", 5L, 5L),
      )
    val debts =
      listOf(
        DebtRecordEntity("d1", "Karim", "OWED_TO_ME", 30_000L, "SAR", "2026-03-01", null, false, null, "", 1L, 1L),
        DebtRecordEntity("d2", "Rahim", "OWED_BY_ME", 500_000L, "BDT", "2026-03-01", null, false, null, "", 2L, 2L),
        DebtRecordEntity("d3", "Settled Friend", "OWED_TO_ME", 99_900L, "SAR", "2026-03-01", null, true, 10L, "", 3L, 3L),
      )

    val sarPersonal = AccountingCalculator.computePersonalSummary(CurrencyCode.SAR, txs, debts, cats)
    val bdtPersonal = AccountingCalculator.computePersonalSummary(CurrencyCode.BDT, txs, debts, cats)

    assertEquals(500_000L, sarPersonal.incomeMinor)
    assertEquals(45_025L, sarPersonal.expenseMinor)
    assertEquals(100_000L, sarPersonal.savingsMinor)
    assertEquals(454_975L, sarPersonal.netBalanceMinor)
    assertEquals(30_000L, sarPersonal.owedToMeMinor)
    assertEquals(0L, sarPersonal.owedByMeMinor)

    assertEquals(2_500_000L, bdtPersonal.incomeMinor)
    assertEquals(1_200_000L, bdtPersonal.expenseMinor)
    assertEquals(1_300_000L, bdtPersonal.netBalanceMinor)
    assertEquals(0L, bdtPersonal.owedToMeMinor)
    assertEquals(500_000L, bdtPersonal.owedByMeMinor)

    val workEntries =
      listOf(
        WorkEntryEntity("w1", "2026-03-01", "SAR", 120_000L, 14, 7, "WORKING_DAY", "", 1L, 1L),
        WorkEntryEntity("w2", "2026-03-02", "SAR", 0L, 0, 1, "OFF_DAY", "Monday off", 2L, 2L),
        WorkEntryEntity("w3", "2026-03-01", "BDT", 450_000L, 6, 7, "WORKING_DAY", "", 3L, 3L),
        // Even if an off day had an amount stored from malformed legacy data, it is NOT eligible for benefits
        WorkEntryEntity("w4", "2026-03-09", "SAR", 50_000L, 0, 1, "OFF_DAY", "", 4L, 4L),
      )

    val sarWork = AccountingCalculator.computeWorkSummary(CurrencyCode.SAR, workEntries, 1000)
    val bdtWork = AccountingCalculator.computeWorkSummary(CurrencyCode.BDT, workEntries, 1000)

    assertEquals(120_000L, sarWork.eligibleAmountMinor)
    assertEquals(12_000L, sarWork.benefitsMinor) // 10% of eligible SAR only
    assertEquals(14, sarWork.totalCustomers)
    assertEquals(1, sarWork.workingDays)
    assertEquals(2, sarWork.offDays)

    assertEquals(450_000L, bdtWork.eligibleAmountMinor)
    assertEquals(45_000L, bdtWork.benefitsMinor) // 10% of eligible BDT only
    assertEquals(6, bdtWork.totalCustomers)
    assertEquals(1, bdtWork.workingDays)
    assertEquals(0, bdtWork.offDays)

    // Distinct day count: 2026-03-01 counted once across SAR+BDT, 03-02 and 03-09 are off days
    val (distinctWorking, distinctOff) = AccountingCalculator.computeDistinctWorkDayCounts(workEntries)
    assertEquals(1, distinctWorking)
    assertEquals(2, distinctOff)

    // Period reports: Daily, Weekly, Monthly, Yearly
    assertEquals(3, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.DAILY, workEntries, 2026, 3, 1000).size)
    assertEquals(5, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.WEEKLY, workEntries, 2026, 3, 1000).size)
    assertEquals(1, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.MONTHLY, workEntries, 2026, 3, 1000).size)
    assertEquals(1, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.YEARLY, workEntries, 2026, 3, 1000).size)
  }
}
