package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.MoneyMath
import com.example.ui.components.HisabIcons
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.components.SarPillBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

@Composable
fun DashboardScreen(
  state: HisabUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onQuickAddPersonal: () -> Unit,
  onQuickAddWork: () -> Unit,
  onEditMonthlyBudget: () -> Unit,
  onExportMonthlyPdf: () -> Unit,
  onNavigatePersonal: () -> Unit,
  onNavigateWork: () -> Unit,
  onNavigateReports: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)
  val p = state.personalMonthSummary
  val w = state.workMonthSummary
  val rateLabel = MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).testTag("dashboard_lazy_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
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

      // Hero Card — Clear Personal Income & Monthly Budget Snapshot (SAR Only)
      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(colors.heroGradientStart, colors.heroGradientEnd),
                )
              )
              .padding(20.dp)
              .testTag("dashboard_overview_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.monthlyOverview,
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = strings.separationNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.80f),
                )
              }
            }

            // Two distinct KPI tiles inside hero: Personal Income vs Monthly Remaining Budget
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HeroStatTile(
                title = strings.totalPersonalIncome,
                mainValue = MoneyMath.formatCurrency(p.totalIncomeMinor, CurrencyCode.SAR, lang),
                subText = "${strings.benefits}: ${MoneyMath.formatCurrency(p.workBenefitsMinor, CurrencyCode.SAR, lang)}",
                accentColor = Color(0xFFFFE5A6),
                lang = lang,
                modifier = Modifier.weight(1f).testTag("dashboard_hero_income"),
              )
              HeroStatTile(
                title = strings.remainingBudget,
                mainValue =
                  if (p.budget.hasBudgetSet) MoneyMath.formatCurrency(p.budget.remainingMinor, CurrencyCode.SAR, lang)
                  else strings.setBudget,
                subText =
                  if (p.budget.hasBudgetSet) {
                    "${strings.monthlyBudget}: ${MoneyMath.formatCurrency(p.budget.budgetMinor, CurrencyCode.SAR, lang)}"
                  } else {
                    "${strings.expenses}: ${MoneyMath.formatCurrency(p.expenseMinor, CurrencyCode.SAR, lang)}"
                  },
                accentColor = if (p.budget.isOverBudget) Color(0xFFFCA5A5) else Color(0xFFA7F3D0),
                lang = lang,
                modifier = Modifier.weight(1f).testTag("dashboard_hero_budget"),
              )
            }

            // Quick Actions Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onQuickAddPersonal,
                modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_add_personal_btn"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0E4D45),
                  ),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.addPersonalTx, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              Button(
                onClick = onQuickAddWork,
                modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_add_work_btn"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE8B949),
                    contentColor = Color(0xFF231800),
                  ),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.addWorkEntry, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }

      // Personal Accounting Card (Income, Budget, Expenses, Remaining, Savings)
      item {
        Card(
          onClick = onNavigatePersonal,
          modifier = Modifier.fillMaxWidth().testTag("dashboard_personal_summary_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = HisabIcons.WalletFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Text(strings.personalSummary, style = MaterialTheme.typography.titleMedium)
              }
              SarPillBadge(lang)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Income Overview
            DashboardMetricRow(
              label = strings.totalPersonalIncome,
              value = MoneyMath.formatCurrency(p.totalIncomeMinor, CurrencyCode.SAR, lang),
              valueColor = colors.income,
              lang = lang,
              isBold = true,
            )
            DashboardMetricRow(
              label = "  • ${strings.workBenefitsLinked}",
              value = MoneyMath.formatCurrency(p.workBenefitsMinor, CurrencyCode.SAR, lang),
              valueColor = colors.benefits,
              lang = lang,
            )
            DashboardMetricRow(
              label = "  • ${strings.otherManualIncome}",
              value = MoneyMath.formatCurrency(p.manualIncomeMinor, CurrencyCode.SAR, lang),
              valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
              lang = lang,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Budget & Expenses Overview
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.monthlyBudget,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              TextButton(
                onClick = onEditMonthlyBudget,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("dashboard_edit_budget_btn"),
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(4.dp))
                Text(if (p.budget.hasBudgetSet) strings.editBudget else strings.setBudget)
              }
            }

            DashboardMetricRow(
              label = strings.monthlyBudget,
              value =
                if (p.budget.hasBudgetSet) MoneyMath.formatCurrency(p.budget.budgetMinor, CurrencyCode.SAR, lang)
                else strings.budgetNotSet,
              valueColor = MaterialTheme.colorScheme.primary,
              lang = lang,
            )
            DashboardMetricRow(
              label = strings.expenses,
              value = MoneyMath.formatCurrency(p.expenseMinor, CurrencyCode.SAR, lang),
              valueColor = colors.expense,
              lang = lang,
              isBold = true,
            )
            if (p.budget.hasBudgetSet) {
              DashboardMetricRow(
                label = if (p.budget.isOverBudget) strings.overBudget else strings.remainingBudget,
                value = MoneyMath.formatCurrency(p.budget.remainingMinor, CurrencyCode.SAR, lang),
                valueColor = if (p.budget.isOverBudget) colors.expense else colors.income,
                lang = lang,
                isBold = true,
              )
              LinearProgressIndicator(
                progress = { p.budget.utilizationFraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                color = if (p.budget.isOverBudget) colors.expense else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Savings Summary
            DashboardMetricRow(
              label = strings.totalSavingsBalance,
              value = MoneyMath.formatCurrency(p.savings.cumulativeBalanceMinor, CurrencyCode.SAR, lang),
              valueColor = colors.savings,
              lang = lang,
              isBold = true,
            )
            DashboardMetricRow(
              label = strings.savingsNetMonth,
              value = MoneyMath.formatCurrency(p.savings.periodNetMinor, CurrencyCode.SAR, lang, showPositiveSign = true),
              valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
              lang = lang,
            )

            // Debts & Receivables strip when any active debts exist
            if (p.debts.receivableRemainingMinor > 0L || p.debts.payableRemainingMinor > 0L) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              DashboardMetricRow(
                label = "${strings.owedToMe} (${strings.remainingAmount})",
                value = MoneyMath.formatCurrency(p.debts.receivableRemainingMinor, CurrencyCode.SAR, lang),
                valueColor = colors.income,
                lang = lang,
              )
              DashboardMetricRow(
                label = "${strings.owedByMe} (${strings.remainingAmount})",
                value = MoneyMath.formatCurrency(p.debts.payableRemainingMinor, CurrencyCode.SAR, lang),
                valueColor = colors.expense,
                lang = lang,
              )
            }
          }
        }
      }

      // Work Activity Summary Card (Work Records Only — Strictly separated from Personal Expenses/Income)
      item {
        Card(
          onClick = onNavigateWork,
          modifier = Modifier.fillMaxWidth().testTag("dashboard_work_summary_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.secondaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = HisabIcons.WorkOutlined,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Column {
                  Text(strings.workSummary, style = MaterialTheme.typography.titleMedium)
                  Text(
                    strings.workRecordsOnlyBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text = "${strings.benefits} $rateLabel",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Work Amount + Benefits Earned Highlight Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = colors.sarContainer.copy(alpha = 0.55f),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    strings.workAmount,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = MoneyMath.formatCurrency(w.totalWorkAmountMinor, CurrencyCode.SAR, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = numFont,
                    fontWeight = FontWeight.Bold,
                    color = colors.sarAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    "${strings.benefitsEarnedFromWork} ($rateLabel)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = MoneyMath.formatCurrency(w.benefitsMinor, CurrencyCode.SAR, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = numFont,
                    fontWeight = FontWeight.Bold,
                    color = colors.benefits,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            // Attendance & Customers Strip
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MiniStatChip(
                label = strings.customers,
                value = MoneyMath.localizeDigits(w.totalCustomers.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
              MiniStatChip(
                label = strings.workingDays,
                value = MoneyMath.localizeDigits(w.workingDays.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
              MiniStatChip(
                label = strings.offDays,
                value = MoneyMath.localizeDigits(w.offDays.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Quick Reports & Monthly PDF Row
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(
            onClick = onNavigateReports,
            modifier = Modifier.weight(1f).height(50.dp).testTag("dashboard_open_reports_btn"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(HisabIcons.ReportsOutlined, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(6.dp))
            Text(strings.navReports, maxLines = 1)
          }
          OutlinedButton(
            onClick = onExportMonthlyPdf,
            modifier = Modifier.weight(1f).height(50.dp).testTag("dashboard_export_pdf_btn"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(HisabIcons.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(6.dp))
            Text("PDF", maxLines = 1)
          }
        }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun HeroStatTile(
  title: String,
  mainValue: String,
  subText: String,
  accentColor: Color,
  lang: AppLanguage,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White.copy(alpha = 0.13f))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.80f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = mainValue,
      style = MaterialTheme.typography.titleMedium,
      fontFamily = numericFontFamily(lang),
      fontWeight = FontWeight.Bold,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = subText,
      style = MaterialTheme.typography.labelSmall,
      fontFamily = numericFontFamily(lang),
      color = accentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun DashboardMetricRow(
  label: String,
  value: String,
  valueColor: Color,
  lang: AppLanguage,
  isBold: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = if (isBold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
      fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontFamily = numericFontFamily(lang),
      fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
      color = valueColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun MiniStatChip(
  label: String,
  value: String,
  lang: AppLanguage,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontFamily = numericFontFamily(lang),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
