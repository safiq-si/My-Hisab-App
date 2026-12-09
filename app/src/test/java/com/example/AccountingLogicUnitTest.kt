package com.example

import com.example.data.local.DefaultCategories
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
import com.example.domain.model.PersonalReportPeriod
import com.example.domain.model.WorkReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingLogicUnitTest {

  @Test
  fun `money parsing supports English and Bengali digits without floating point drift`() {
    assertEquals(125_050L, MoneyMath.parseToMinorUnits("1250.50"))
    assertEquals(125_050L, MoneyMath.parseToMinorUnits("১,২৫০.৫০"))
    assertEquals(160_000L, MoneyMath.parseToMinorUnits("1600"))
    assertEquals(5L, MoneyMath.parseToMinorUnits("0.05"))
    assertEquals(0L, MoneyMath.parseToMinorUnits("0"))
    // Reject negative and >2 decimal places
    assertNull(MoneyMath.parseToMinorUnits("-50"))
    assertNull(MoneyMath.parseToMinorUnits("12.345"))
    assertNull(MoneyMath.parseToMinorUnits("abc"))
  }

  @Test
  fun `scenario 1 - work amount SAR 1600 generates SAR 160 benefits at 10 percent and never deducts from work amount`() {
    val workEntries =
      listOf(
        WorkEntryEntity("w1", "2026-06-01", "SAR", 100_000L, 10, 1, "WORKING_DAY", "", 1L, 1L),
        WorkEntryEntity("w2", "2026-06-02", "SAR", 60_000L, 6, 2, "WORKING_DAY", "", 2L, 2L),
        // Off day must NOT contribute to work amount or benefits even if legacy amount existed
        WorkEntryEntity("w3", "2026-06-03", "SAR", 50_000L, 0, 3, "OFF_DAY", "Off", 3L, 3L),
      )

    val summary = AccountingCalculator.computeWorkSummary(workEntries, benefitsRateBps = 1000)

    // Total work amount = SAR 1,600.00 (160,000 halalas), never reduced by benefits
    assertEquals(160_000L, summary.totalWorkAmountMinor)
    // Benefits @ 10% = SAR 160.00 (16,000 halalas)
    assertEquals(16_000L, summary.benefitsMinor)
    assertEquals(16, summary.totalCustomers)
    assertEquals(2, summary.workingDays)
    assertEquals(1, summary.offDays)

    // Custom rate check: 12.5% of SAR 1,600 = SAR 200.00
    val customSummary = AccountingCalculator.computeWorkSummary(workEntries, benefitsRateBps = 1250)
    assertEquals(160_000L, customSummary.totalWorkAmountMinor)
    assertEquals(20_000L, customSummary.benefitsMinor)
  }

  @Test
  fun `scenarios 2 and 3 - work benefits are included once in personal income and work amount is never included directly`() {
    val cats = DefaultCategories.create().associateBy { it.id }
    val workEntries =
      listOf(
        WorkEntryEntity("w1", "2026-06-05", "SAR", 160_000L, 15, 5, "WORKING_DAY", "", 1L, 1L),
      )
    val personalTxs =
      listOf(
        PersonalTransactionEntity("p1", "2026-06-06", "Freelance Bonus", 50_000L, "SAR", "INCOME", "cat_salary", "", 1L, 1L),
      )

    val personalSummary =
      AccountingCalculator.computePersonalSummary(
        periodKey = "2026-06",
        periodTransactions = personalTxs,
        periodWorkEntries = workEntries,
        periodBudgets = emptyList(),
        periodSavings = emptyList(),
        allSavings = emptyList(),
        allDebts = emptyList(),
        categoriesById = cats,
        benefitsRateBps = 1000,
      )

    // Work benefits = SAR 160 (16,000), manual income = SAR 500 (50,000)
    assertEquals(16_000L, personalSummary.workBenefitsMinor)
    assertEquals(50_000L, personalSummary.manualIncomeMinor)
    // Total personal income = SAR 660 (66,000) — benefits counted ONCE, SAR 1,600 work amount NEVER added directly
    assertEquals(66_000L, personalSummary.totalIncomeMinor)
    assertTrue(personalSummary.totalIncomeMinor < 160_000L)
  }

  @Test
  fun `scenario 4 - personal budget SAR 1000 minus expenses SAR 300 leaves SAR 700 and budget is not income`() {
    val cats = DefaultCategories.create().associateBy { it.id }
    val budgets = listOf(MonthlyBudgetEntity("2026-06", 100_000L, "SAR", "June limit", 1L, 1L))
    val expenses =
      listOf(
        PersonalTransactionEntity("e1", "2026-06-02", "Groceries", 18_000L, "SAR", "EXPENSE", "cat_food", "", 1L, 1L),
        PersonalTransactionEntity("e2", "2026-06-10", "Transport", 12_000L, "SAR", "EXPENSE", "cat_transport", "", 2L, 2L),
      )

    val summary =
      AccountingCalculator.computePersonalSummary(
        periodKey = "2026-06",
        periodTransactions = expenses,
        periodWorkEntries = emptyList(),
        periodBudgets = budgets,
        periodSavings = emptyList(),
        allSavings = emptyList(),
        allDebts = emptyList(),
        categoriesById = cats,
        benefitsRateBps = 1000,
      )

    assertTrue(summary.budget.hasBudgetSet)
    assertEquals(100_000L, summary.budget.budgetMinor)
    assertEquals(30_000L, summary.budget.spentMinor)
    assertEquals(70_000L, summary.budget.remainingMinor)
    assertEquals(30_000L, summary.expenseMinor)
    // Budget MUST NOT be counted as income
    assertEquals(0L, summary.totalIncomeMinor)
  }

  @Test
  fun `scenario 5 - savings transfers and debt payments do not double count as expenses or new income`() {
    val cats = DefaultCategories.create().associateBy { it.id }
    val budgets = listOf(MonthlyBudgetEntity("2026-06", 100_000L, "SAR", "", 1L, 1L))
    val expenses =
      listOf(
        PersonalTransactionEntity("e1", "2026-06-05", "Rent", 30_000L, "SAR", "EXPENSE", "cat_rent", "", 1L, 1L),
      )
    val savings =
      listOf(
        SavingsRecordEntity("s1", "2026-06-07", "Emergency Fund", "DEPOSIT", 40_000L, "SAR", "", 1L, 1L),
        SavingsRecordEntity("s2", "2026-06-14", "Medical Withdrawal", "WITHDRAWAL", 10_000L, "SAR", "", 2L, 2L),
      )
    val debts =
      listOf(
        DebtRecordEntity("d1", "Karim", "OWED_TO_ME", 50_000L, 20_000L, "SAR", "2026-06-01", null, false, null, "", 1L, 1L),
        DebtRecordEntity("d2", "Rahim", "OWED_BY_ME", 25_000L, 5_000L, "SAR", "2026-06-02", null, false, null, "", 2L, 2L),
      )

    val summary =
      AccountingCalculator.computePersonalSummary(
        periodKey = "2026-06",
        periodTransactions = expenses,
        periodWorkEntries = emptyList(),
        periodBudgets = budgets,
        periodSavings = savings,
        allSavings = savings,
        allDebts = debts,
        categoriesById = cats,
        benefitsRateBps = 1000,
      )

    // Savings tracked cleanly in savings summary
    assertEquals(40_000L, summary.savings.periodDepositsMinor)
    assertEquals(10_000L, summary.savings.periodWithdrawalsMinor)
    assertEquals(30_000L, summary.savings.periodNetMinor)
    assertEquals(30_000L, summary.savings.cumulativeBalanceMinor)

    // Expenses stay strictly SAR 300 (30,000), remaining budget stays SAR 700 (70,000), income stays 0
    assertEquals(30_000L, summary.expenseMinor)
    assertEquals(70_000L, summary.budget.remainingMinor)
    assertEquals(0L, summary.totalIncomeMinor)

    // Debts tracked separately with total / paid / remaining
    assertEquals(50_000L, summary.debts.receivableTotalMinor)
    assertEquals(20_000L, summary.debts.receivablePaidMinor)
    assertEquals(30_000L, summary.debts.receivableRemainingMinor)
    assertEquals(25_000L, summary.debts.payableTotalMinor)
    assertEquals(5_000L, summary.debts.payablePaidMinor)
    assertEquals(20_000L, summary.debts.payableRemainingMinor)
  }

  @Test
  fun `historical BDT records are safely excluded from SAR totals and counted in archive stats`() {
    val cats = DefaultCategories.create().associateBy { it.id }
    val personal =
      listOf(
        PersonalTransactionEntity("p1", "2026-06-01", "SAR Lunch", 2_500L, "SAR", "EXPENSE", "cat_food", "", 1L, 1L),
        PersonalTransactionEntity("p2", "2026-06-02", "Legacy BDT", 500_000L, "BDT", "EXPENSE", "cat_food", "", 2L, 2L),
      )
    val work =
      listOf(
        WorkEntryEntity("w1", "2026-06-01", "SAR", 160_000L, 10, 1, "WORKING_DAY", "", 1L, 1L),
        WorkEntryEntity("w2", "2026-06-01", "BDT", 900_000L, 5, 1, "WORKING_DAY", "", 2L, 2L),
      )
    val debts =
      listOf(
        DebtRecordEntity("d1", "Old BDT Debt", "OWED_TO_ME", 200_000L, 0L, "BDT", "2026-05-01", null, false, null, "", 1L, 1L),
      )

    val archiveStats = AccountingCalculator.computeLegacyBdtStats(personal, work, debts, emptyList())
    assertEquals(1, archiveStats.personalCount)
    assertEquals(1, archiveStats.workCount)
    assertEquals(1, archiveStats.debtCount)
    assertEquals(3, archiveStats.totalCount)

    val workSummary = AccountingCalculator.computeWorkSummary(work, 1000)
    assertEquals(160_000L, workSummary.totalWorkAmountMinor)
    assertEquals(16_000L, workSummary.benefitsMinor)
    assertEquals(10, workSummary.totalCustomers)

    val personalSummary =
      AccountingCalculator.computePersonalSummary(
        periodKey = "2026-06",
        periodTransactions = personal,
        periodWorkEntries = work,
        periodBudgets = emptyList(),
        periodSavings = emptyList(),
        allSavings = emptyList(),
        allDebts = debts,
        categoriesById = cats,
        benefitsRateBps = 1000,
      )
    assertEquals(2_500L, personalSummary.expenseMinor)
    assertEquals(16_000L, personalSummary.totalIncomeMinor)
    assertEquals(0L, personalSummary.debts.receivableTotalMinor)
  }

  @Test
  fun `currency formatting leap years and period report generators work accurately`() {
    assertEquals("SAR 1,250.50", MoneyMath.formatCurrency(125_050L, CurrencyCode.SAR, AppLanguage.EN))
    assertEquals("১,২৫০.৫০ রিয়াল", MoneyMath.formatCurrency(125_050L, CurrencyCode.SAR, AppLanguage.BN))

    assertTrue(HisabDate.isLeapYear(2024))
    assertFalse(HisabDate.isLeapYear(2025))
    assertEquals(29, HisabDate.daysInMonth(2024, 2))
    assertNull(HisabDate.parseIsoOrNull("2025-02-29"))
    assertEquals(4, HisabDate.parseIso("2024-02-29").dayOfWeekIso())
    assertEquals(1, HisabDate(2026, 12, 7).dayOfWeekIso())

    val cats = DefaultCategories.create().associateBy { it.id }
    val work =
      listOf(
        WorkEntryEntity("w1", "2026-03-01", "SAR", 100_000L, 8, 7, "WORKING_DAY", "", 1L, 1L),
        WorkEntryEntity("w2", "2026-03-02", "SAR", 0L, 0, 1, "OFF_DAY", "", 2L, 2L),
      )
    val personal =
      listOf(
        PersonalTransactionEntity("p1", "2026-03-01", "Meal", 5_000L, "SAR", "EXPENSE", "cat_food", "", 1L, 1L),
      )

    assertEquals(2, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.DAILY, work, 2026, 3, 1000).size)
    assertEquals(5, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.WEEKLY, work, 2026, 3, 1000).size)
    assertEquals(1, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.MONTHLY, work, 2026, 3, 1000).size)
    assertEquals(1, AccountingCalculator.computeWorkReportRows(WorkReportPeriod.YEARLY, work, 2026, 3, 1000).size)

    assertEquals(
      1,
      AccountingCalculator.computePersonalReportRows(
        period = PersonalReportPeriod.MONTHLY,
        allPersonal = personal,
        allWork = work,
        allBudgets = emptyList(),
        allSavings = emptyList(),
        allDebts = emptyList(),
        categoriesById = cats,
        selectedYear = 2026,
        selectedMonth = 3,
        benefitsRateBps = 1000,
      ).size,
    )
  }
}
