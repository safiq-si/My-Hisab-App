package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.MoneyMath
import com.example.domain.model.PersonalPeriodReportRow
import com.example.domain.model.PersonalReportPeriod
import com.example.domain.model.PersonalSarSummary
import com.example.domain.model.WorkPeriodReportRow
import com.example.domain.model.WorkReportPeriod
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HisabIcons
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.components.PairedBarChartCard
import com.example.ui.components.PairedBarDatum
import com.example.ui.components.SarPillBadge
import com.example.ui.components.SingleBarChartCard
import com.example.ui.components.SingleSeriesDatum
import com.example.ui.components.TrendLineChartCard
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

@Composable
fun ReportsScreen(
  state: HisabUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onPersonalReportPeriodChange: (PersonalReportPeriod) -> Unit,
  onWorkReportPeriodChange: (WorkReportPeriod) -> Unit,
  onExportPersonalCsv: () -> Unit,
  onExportWorkCsv: () -> Unit,
  onExportMonthlyPdf: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)

  // 0 = Personal Reports & Charts, 1 = Work Reports & Charts (strictly separated)
  var activeModuleTab by rememberSaveable { mutableIntStateOf(0) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 780.dp).testTag("reports_lazy_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        MonthYearSelectorBar(
          year = state.selectedYear,
          month = state.selectedMonth,
          language = lang,
          onPrevious = onPreviousMonth,
          onNext = onNextMonth,
          onSelectMonthYear = onSelectMonthYear,
        )
      }

      // Module switcher: Personal vs Work
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val tabs = listOf(strings.personalReportsTab, strings.workReportsTab)
          tabs.forEachIndexed { idx, label ->
            SegmentedButton(
              selected = activeModuleTab == idx,
              onClick = { activeModuleTab = idx },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
              modifier = Modifier.testTag("reports_module_tab_$idx"),
            ) {
              Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      if (activeModuleTab == 0) {
        // --- PERSONAL REPORTS & CHARTS (SAR ONLY) ---
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            listOf(
              PersonalReportPeriod.DAILY to strings.periodDaily,
              PersonalReportPeriod.MONTHLY to strings.periodMonthly,
              PersonalReportPeriod.YEARLY to strings.periodYearly,
            ).forEach { (period, label) ->
              FilterChip(
                selected = state.personalFilter.reportPeriod == period,
                onClick = { onPersonalReportPeriodChange(period) },
                label = { Text(label) },
                modifier = Modifier.testTag("personal_report_period_${period.name.lowercase()}"),
              )
            }
          }
        }

        // Export Bar (PDF & Personal CSV)
        item {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onExportPersonalCsv,
              modifier = Modifier.weight(1f).height(48.dp).testTag("reports_export_personal_csv"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(HisabIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text(strings.exportPersonalCsv, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = onExportMonthlyPdf,
              modifier = Modifier.weight(1f).height(48.dp).testTag("reports_export_pdf"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(HisabIcons.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text("PDF", maxLines = 1)
            }
          }
        }

        // Active Summary Card (Month or Year)
        val activePersonalSummary =
          if (state.personalFilter.reportPeriod == PersonalReportPeriod.YEARLY) {
            state.personalYearSummary
          } else {
            state.personalMonthSummary
          }

        item {
          PersonalReportSummaryCard(
            summary = activePersonalSummary,
            isYearly = state.personalFilter.reportPeriod == PersonalReportPeriod.YEARLY,
            year = state.selectedYear,
            language = lang,
          )
        }

        // Chart 1: Personal Income vs Expenses (12 months of selected year)
        item {
          val incExpData =
            state.yearlyChartPoints.map { pt ->
              PairedBarDatum(
                label = if (lang == AppLanguage.BN) pt.shortLabelBn else pt.shortLabelEn,
                primaryValue = pt.totalIncomeMinor,
                secondaryValue = pt.expenseMinor,
              )
            }
          val peak = incExpData.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) } ?: 0L
          PairedBarChartCard(
            title = strings.chartIncomeVsExpense,
            primaryLabel = strings.totalPersonalIncome,
            secondaryLabel = strings.expenses,
            primaryColor = colors.income,
            secondaryColor = colors.expense,
            data = incExpData,
            peakLabelText = MoneyMath.formatCurrency(peak, CurrencyCode.SAR, lang),
            language = lang,
            testTag = "chart_personal_income_expense",
          )
        }

        // Chart 2: Monthly Budget vs Actual Spending
        item {
          val budgetData =
            state.yearlyChartPoints.map { pt ->
              PairedBarDatum(
                label = if (lang == AppLanguage.BN) pt.shortLabelBn else pt.shortLabelEn,
                primaryValue = pt.budgetMinor,
                secondaryValue = pt.expenseMinor,
              )
            }
          val peak = budgetData.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) } ?: 0L
          PairedBarChartCard(
            title = strings.chartBudgetUtilization,
            primaryLabel = strings.monthlyBudget,
            secondaryLabel = strings.totalSpent,
            primaryColor = MaterialTheme.colorScheme.primary,
            secondaryColor = colors.expense,
            data = budgetData,
            peakLabelText = MoneyMath.formatCurrency(peak, CurrencyCode.SAR, lang),
            language = lang,
            testTag = "chart_budget_utilization",
          )
        }

        // Chart 3: Savings Trends (Cumulative Savings Balance)
        item {
          val savingsData =
            state.yearlyChartPoints.map { pt ->
              SingleSeriesDatum(
                label = if (lang == AppLanguage.BN) pt.shortLabelBn else pt.shortLabelEn,
                value = pt.cumulativeSavingsMinor,
              )
            }
          val peak = savingsData.maxOfOrNull { it.value } ?: 0L
          TrendLineChartCard(
            title = strings.chartSavingsTrend,
            lineColor = colors.savings,
            data = savingsData,
            peakLabelText = MoneyMath.formatCurrency(peak, CurrencyCode.SAR, lang),
            language = lang,
            testTag = "chart_savings_trend",
          )
        }

        // Savings & Debt Report Card
        item {
          SavingsAndDebtReportCard(summary = activePersonalSummary, language = lang)
        }

        // Period Breakdown Rows (Daily / Monthly / Yearly)
        if (state.personalReportRows.isEmpty()) {
          item {
            EmptyStateCard(
              icon = HisabIcons.WalletFilled,
              title = strings.noDataTitle,
              subtitle = strings.emptyTransactionsHint,
            )
          }
        } else {
          items(state.personalReportRows, key = { "pr_${it.key}" }) { row ->
            PersonalPeriodRowCard(row = row, language = lang)
          }
        }
      } else {
        // --- WORK REPORTS & CHARTS (SAR ONLY, WORK RECORDS ONLY — NEVER MIXED WITH PERSONAL EXPENSES) ---
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              WorkReportPeriod.DAILY to strings.periodDaily,
              WorkReportPeriod.WEEKLY to strings.periodWeekly,
              WorkReportPeriod.MONTHLY to strings.periodMonthly,
              WorkReportPeriod.YEARLY to strings.periodYearly,
            ).forEach { (period, label) ->
              FilterChip(
                selected = state.workReportPeriod == period,
                onClick = { onWorkReportPeriodChange(period) },
                label = { Text(label) },
                modifier = Modifier.testTag("work_report_period_${period.name.lowercase()}"),
              )
            }
          }
        }

        // Export Bar (Work CSV & PDF)
        item {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onExportWorkCsv,
              modifier = Modifier.weight(1f).height(48.dp).testTag("reports_export_work_csv"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(HisabIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text(strings.exportWorkCsv, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = onExportMonthlyPdf,
              modifier = Modifier.weight(1f).height(48.dp).testTag("reports_work_export_pdf"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(HisabIcons.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text("PDF", maxLines = 1)
            }
          }
        }

        // Work Yearly Summary Highlight
        item {
          val yWork = state.workYearSummary
          val rateLabel = MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)
          Card(
            modifier = Modifier.fillMaxWidth().testTag("reports_work_year_summary"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${strings.yearlyTotal} (${MoneyMath.localizeDigits(state.selectedYear.toString(), lang)})",
                  style = MaterialTheme.typography.titleMedium,
                )
                SarPillBadge(lang)
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                  Text(strings.workAmount, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    MoneyMath.formatCurrency(yWork.totalWorkAmountMinor, CurrencyCode.SAR, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = numFont,
                    fontWeight = FontWeight.Bold,
                    color = colors.sarAccent,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("${strings.benefits} ($rateLabel)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    MoneyMath.formatCurrency(yWork.benefitsMinor, CurrencyCode.SAR, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = numFont,
                    fontWeight = FontWeight.Bold,
                    color = colors.benefits,
                  )
                }
              }
              Text(
                text = "${strings.customers}: ${MoneyMath.localizeDigits(yWork.totalCustomers.toString(), lang)} • ${strings.workingDays}: ${MoneyMath.localizeDigits(yWork.workingDays.toString(), lang)} • ${strings.offDays}: ${MoneyMath.localizeDigits(yWork.offDays.toString(), lang)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Chart 4: Work Daily or Monthly Amounts (SAR)
        val useDailyWorkChart =
          state.workReportPeriod == WorkReportPeriod.DAILY && state.dailyWorkChartPoints.isNotEmpty()

        item {
          val workAmtData =
            if (useDailyWorkChart) {
              state.dailyWorkChartPoints.map { pt ->
                SingleSeriesDatum(
                  label = MoneyMath.localizeDigits(pt.day.toString(), lang),
                  value = pt.workAmountMinor,
                )
              }
            } else {
              state.yearlyChartPoints.map { pt ->
                SingleSeriesDatum(
                  label = if (lang == AppLanguage.BN) pt.shortLabelBn else pt.shortLabelEn,
                  value = pt.workAmountMinor,
                )
              }
            }
          val peak = workAmtData.maxOfOrNull { it.value } ?: 0L
          SingleBarChartCard(
            title = strings.chartWorkAmounts,
            barColor = colors.sarAccent,
            data = workAmtData,
            peakLabelText = MoneyMath.formatCurrency(peak, CurrencyCode.SAR, lang),
            language = lang,
            testTag = "chart_work_amounts",
          )
        }

        // Chart 5: Customer Trends
        item {
          val custData =
            if (useDailyWorkChart) {
              state.dailyWorkChartPoints.map { pt ->
                SingleSeriesDatum(
                  label = MoneyMath.localizeDigits(pt.day.toString(), lang),
                  value = pt.customerCount.toLong(),
                )
              }
            } else {
              state.yearlyChartPoints.map { pt ->
                SingleSeriesDatum(
                  label = if (lang == AppLanguage.BN) pt.shortLabelBn else pt.shortLabelEn,
                  value = pt.customerCount.toLong(),
                )
              }
            }
          val peak = custData.maxOfOrNull { it.value } ?: 0L
          TrendLineChartCard(
            title = strings.chartCustomerTrend,
            lineColor = MaterialTheme.colorScheme.tertiary,
            data = custData,
            peakLabelText = MoneyMath.localizeDigits(peak.toString(), lang),
            language = lang,
            testTag = "chart_customer_trend",
          )
        }

        // Chart 6: Benefits Trends (SAR)
        item {
          val benData =
            state.yearlyChartPoints.map { pt ->
              SingleSeriesDatum(
                label = if (lang == AppLanguage.BN) pt.shortLabelBn else pt.shortLabelEn,
                value = pt.workBenefitsMinor,
              )
            }
          val peak = benData.maxOfOrNull { it.value } ?: 0L
          SingleBarChartCard(
            title = strings.chartBenefitsTrend,
            barColor = colors.benefits,
            data = benData,
            peakLabelText = MoneyMath.formatCurrency(peak, CurrencyCode.SAR, lang),
            language = lang,
            testTag = "chart_benefits_trend",
          )
        }

        // Work Period Breakdown Rows
        if (state.workReportRows.isEmpty()) {
          item {
            EmptyStateCard(
              icon = HisabIcons.WorkOutlined,
              title = strings.noDataTitle,
              subtitle = strings.emptyWorkHint,
            )
          }
        } else {
          items(state.workReportRows, key = { "wr_${it.key}" }) { row ->
            WorkPeriodRowCard(
              row = row,
              benefitsRateBps = state.settings.benefitsRateBps,
              language = lang,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PersonalReportSummaryCard(
  summary: PersonalSarSummary,
  isYearly: Boolean,
  year: Int,
  language: AppLanguage,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("reports_personal_summary_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (isYearly) "${strings.personalSummary} (${MoneyMath.localizeDigits(year.toString(), language)})"
            else strings.budgetVsActual,
          style = MaterialTheme.typography.titleMedium,
        )
        SarPillBadge(language)
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      ReportMetricLine(strings.totalPersonalIncome, MoneyMath.formatCurrency(summary.totalIncomeMinor, CurrencyCode.SAR, language), colors.income, language, bold = true)
      ReportMetricLine("  • ${strings.workBenefitsLinked}", MoneyMath.formatCurrency(summary.workBenefitsMinor, CurrencyCode.SAR, language), colors.benefits, language)
      ReportMetricLine("  • ${strings.otherManualIncome}", MoneyMath.formatCurrency(summary.manualIncomeMinor, CurrencyCode.SAR, language), MaterialTheme.colorScheme.onSurfaceVariant, language)

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      ReportMetricLine(
        strings.monthlyBudget,
        if (summary.budget.hasBudgetSet) MoneyMath.formatCurrency(summary.budget.budgetMinor, CurrencyCode.SAR, language) else strings.budgetNotSet,
        MaterialTheme.colorScheme.primary,
        language,
      )
      ReportMetricLine(strings.expenses, MoneyMath.formatCurrency(summary.expenseMinor, CurrencyCode.SAR, language), colors.expense, language, bold = true)
      if (summary.budget.hasBudgetSet) {
        ReportMetricLine(
          strings.remainingBudget,
          MoneyMath.formatCurrency(summary.budget.remainingMinor, CurrencyCode.SAR, language),
          if (summary.budget.isOverBudget) colors.expense else colors.income,
          language,
          bold = true,
        )
        LinearProgressIndicator(
          progress = { summary.budget.utilizationFraction.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
          color = if (summary.budget.isOverBudget) colors.expense else MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
      }

      if (summary.expenseBreakdowns.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(strings.categoryBreakdown, style = MaterialTheme.typography.labelLarge)
        val maxCat = summary.expenseBreakdowns.maxOf { it.totalMinor }.coerceAtLeast(1L)
        summary.expenseBreakdowns.forEach { cat ->
          val progress = (cat.totalMinor.toFloat() / maxCat.toFloat()).coerceIn(0f, 1f)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = (if (language == AppLanguage.BN) cat.nameBn else cat.nameEn) +
                  " (${MoneyMath.localizeDigits(cat.transactionCount.toString(), language)})",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = MoneyMath.formatCurrency(cat.totalMinor, CurrencyCode.SAR, language),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = numFont,
                fontWeight = FontWeight.SemiBold,
              )
            }
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
              color = Color(cat.colorHex),
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SavingsAndDebtReportCard(
  summary: PersonalSarSummary,
  language: AppLanguage,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current

  Card(
    modifier = Modifier.fillMaxWidth().testTag("reports_savings_debt_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("${strings.savings} & ${strings.debtsAndReceivables}", style = MaterialTheme.typography.titleMedium)
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      ReportMetricLine(strings.totalSavingsBalance, MoneyMath.formatCurrency(summary.savings.cumulativeBalanceMinor, CurrencyCode.SAR, language), colors.savings, language, bold = true)
      ReportMetricLine(strings.savingsDeposit, MoneyMath.formatCurrency(summary.savings.periodDepositsMinor, CurrencyCode.SAR, language), colors.income, language)
      ReportMetricLine(strings.savingsWithdrawal, MoneyMath.formatCurrency(summary.savings.periodWithdrawalsMinor, CurrencyCode.SAR, language), colors.expense, language)
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      ReportMetricLine(
        "${strings.owedToMe} (${strings.remainingAmount})",
        MoneyMath.formatCurrency(summary.debts.receivableRemainingMinor, CurrencyCode.SAR, language),
        colors.income,
        language,
        bold = true,
      )
      ReportMetricLine(
        "${strings.owedToMe} (${strings.paidAmount})",
        MoneyMath.formatCurrency(summary.debts.receivablePaidMinor, CurrencyCode.SAR, language),
        MaterialTheme.colorScheme.onSurfaceVariant,
        language,
      )
      ReportMetricLine(
        "${strings.owedByMe} (${strings.remainingAmount})",
        MoneyMath.formatCurrency(summary.debts.payableRemainingMinor, CurrencyCode.SAR, language),
        colors.expense,
        language,
        bold = true,
      )
      ReportMetricLine(
        "${strings.owedByMe} (${strings.paidAmount})",
        MoneyMath.formatCurrency(summary.debts.payablePaidMinor, CurrencyCode.SAR, language),
        MaterialTheme.colorScheme.onSurfaceVariant,
        language,
      )
    }
  }
}

@Composable
private fun PersonalPeriodRowCard(
  row: PersonalPeriodReportRow,
  language: AppLanguage,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = if (language == AppLanguage.BN) row.labelBn else row.labelEn,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
          Text(strings.income, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            MoneyMath.formatCurrency(row.totalIncomeMinor, CurrencyCode.SAR, language),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            fontWeight = FontWeight.SemiBold,
            color = colors.income,
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(strings.expenses, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            MoneyMath.formatCurrency(row.expenseMinor, CurrencyCode.SAR, language),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            fontWeight = FontWeight.SemiBold,
            color = colors.expense,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            if (row.hasBudgetSet) strings.remainingBudget else strings.savings,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            if (row.hasBudgetSet) MoneyMath.formatCurrency(row.remainingBudgetMinor, CurrencyCode.SAR, language)
            else MoneyMath.formatCurrency(row.savingsNetMinor, CurrencyCode.SAR, language, showPositiveSign = true),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            fontWeight = FontWeight.SemiBold,
            color = if (row.hasBudgetSet && row.remainingBudgetMinor < 0L) colors.expense else colors.savings,
          )
        }
      }
    }
  }
}

@Composable
private fun WorkPeriodRowCard(
  row: WorkPeriodReportRow,
  benefitsRateBps: Int,
  language: AppLanguage,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)
  val s = row.summary

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (language == AppLanguage.BN) row.labelBn else row.labelEn,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${strings.workingDays}: ${MoneyMath.localizeDigits(s.workingDays.toString(), language)} • ${strings.offDays}: ${MoneyMath.localizeDigits(s.offDays.toString(), language)} • ${strings.customers}: ${MoneyMath.localizeDigits(s.totalCustomers.toString(), language)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text = "${strings.workAmount}: ${MoneyMath.formatCurrency(s.totalWorkAmountMinor, CurrencyCode.SAR, language)}",
          style = MaterialTheme.typography.bodySmall,
          fontFamily = numFont,
          fontWeight = FontWeight.Bold,
          color = colors.sarAccent,
        )
        Text(
          text = "${strings.benefits} (${MoneyMath.formatBpsAsPercent(benefitsRateBps, language)}): ${MoneyMath.formatCurrency(s.benefitsMinor, CurrencyCode.SAR, language)}",
          style = MaterialTheme.typography.bodySmall,
          fontFamily = numFont,
          fontWeight = FontWeight.SemiBold,
          color = colors.benefits,
        )
      }
    }
  }
}

@Composable
private fun ReportMetricLine(
  label: String,
  value: String,
  valueColor: Color,
  language: AppLanguage,
  bold: Boolean = false,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontFamily = numericFontFamily(language),
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      color = valueColor,
    )
  }
}
