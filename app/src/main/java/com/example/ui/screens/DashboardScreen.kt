package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.MoneyMath
import com.example.domain.model.RecentActivityItem
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkStatus
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.HisabIcons
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.components.formatHisabDateDisplay
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

/**
 * Approved Overview-only Dashboard layout in exact required order:
 * 1. Branded Header with Settings icon (rendered by TopAppBar in MyHisabApp)
 * 2. Month Selector (Prev, Selected Month, Next, Calendar Picker)
 * 3. Personal Accounting Summary Card (Green theme)
 * 4. Work Accounting Summary Card (Blue theme)
 * 5. Separate Recent Transactions section below both cards with "View All"
 * 6. Bottom Navigation Bar (Dashboard, Personal, Work, Reports)
 */
@Composable
fun DashboardScreen(
  state: HisabUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onViewAllTransactions: () -> Unit,
  onOpenRecentItem: (RecentActivityItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)
  val p = state.personalMonthSummary
  val w = state.workMonthSummary
  val rateLabel = MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)
  val recentPreview = state.monthRecentActivities.take(4)

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).testTag("dashboard_lazy_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // B. Month Selector directly below header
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

      // C. Personal Accounting Summary Card (Green Theme)
      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(colors.personalCardStart, colors.personalCardEnd),
                )
              )
              .border(1.dp, colors.personalCardBorder.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
              .padding(18.dp)
              .testTag("dashboard_personal_summary_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Card Title Row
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
                    Modifier.size(36.dp)
                      .clip(CircleShape)
                      .background(Color.White.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = HisabIcons.WalletFilled,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                  )
                }
                Text(
                  text = strings.personalSummary,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f),
              ) {
                Text(
                  text = CurrencyCode.SAR.code,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            // Prominent Total Personal Income highlight
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color.White.copy(alpha = 0.12f))
                  .padding(horizontal = 14.dp, vertical = 12.dp)
                  .testTag("dashboard_personal_income_block"),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = strings.totalPersonalIncome,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
              )
              Text(
                text = MoneyMath.formatCurrency(p.totalIncomeMinor, CurrencyCode.SAR, lang),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = numFont,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = "${strings.benefits}: ${MoneyMath.formatCurrency(p.workBenefitsMinor, CurrencyCode.SAR, lang)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = numFont,
                  color = Color(0xFFFFE5A6),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "${strings.newOtherIncome}: ${MoneyMath.formatCurrency(p.manualIncomeMinor, CurrencyCode.SAR, lang)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = numFont,
                  color = Color(0xFFA7F3D0),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            // Balanced 2x2 Grid: Monthly Budget | Total Expenses / Remaining Budget | Total Savings
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FrostedMetricTile(
                  label = strings.monthlyBudget,
                  value =
                    if (p.budget.hasBudgetSet) MoneyMath.formatCurrency(p.budget.budgetMinor, CurrencyCode.SAR, lang)
                    else MoneyMath.formatCurrency(0L, CurrencyCode.SAR, lang),
                  valueColor = Color.White,
                  lang = lang,
                  modifier = Modifier.weight(1f),
                )
                FrostedMetricTile(
                  label = strings.expenses,
                  value = MoneyMath.formatCurrency(p.expenseMinor, CurrencyCode.SAR, lang),
                  valueColor = Color(0xFFFECACA),
                  lang = lang,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FrostedMetricTile(
                  label = if (p.budget.isOverBudget) strings.overBudget else strings.remainingBudget,
                  value =
                    if (p.budget.hasBudgetSet) MoneyMath.formatCurrency(p.budget.remainingMinor, CurrencyCode.SAR, lang)
                    else MoneyMath.formatCurrency(0L, CurrencyCode.SAR, lang),
                  valueColor = if (p.budget.isOverBudget) Color(0xFFFCA5A5) else Color(0xFFA7F3D0),
                  lang = lang,
                  modifier = Modifier.weight(1f),
                )
                FrostedMetricTile(
                  label = strings.totalSavings,
                  value = MoneyMath.formatCurrency(p.savings.cumulativeBalanceMinor, CurrencyCode.SAR, lang),
                  valueColor = Color(0xFF99F6E4),
                  lang = lang,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // D. Work Accounting Summary Card (Blue Theme)
      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(colors.workCardStart, colors.workCardEnd),
                )
              )
              .border(1.dp, colors.workCardBorder.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
              .padding(18.dp)
              .testTag("dashboard_work_summary_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    Modifier.size(36.dp)
                      .clip(CircleShape)
                      .background(Color.White.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = HisabIcons.WorkFilled,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                  )
                }
                Text(
                  text = strings.workSummary,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFFF2C45A).copy(alpha = 0.22f),
              ) {
                Text(
                  text = rateLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFFFE5A6),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            // Clearly separated Work Amount & Total Benefits tiles
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FrostedMetricTile(
                label = strings.totalWorkAmount,
                value = MoneyMath.formatCurrency(w.totalWorkAmountMinor, CurrencyCode.SAR, lang),
                valueColor = Color.White,
                lang = lang,
                isProminent = true,
                modifier = Modifier.weight(1f),
              )
              FrostedMetricTile(
                label = strings.totalBenefits,
                value = MoneyMath.formatCurrency(w.benefitsMinor, CurrencyCode.SAR, lang),
                valueColor = Color(0xFFFFE5A6),
                lang = lang,
                isProminent = true,
                modifier = Modifier.weight(1f),
              )
            }

            // Total Customers | Working Days | Off Days
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FrostedCompactStat(
                label = strings.totalCustomers,
                value = MoneyMath.localizeDigits(w.totalCustomers.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
              FrostedCompactStat(
                label = strings.workingDays,
                value = MoneyMath.localizeDigits(w.workingDays.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
              FrostedCompactStat(
                label = strings.offDays,
                value = MoneyMath.localizeDigits(w.offDays.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // E. Separate Recent Transactions Section BELOW both summary cards
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("dashboard_recent_section_header"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.recentTransactions,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          TextButton(
            onClick = onViewAllTransactions,
            modifier = Modifier.testTag("dashboard_view_all_btn"),
          ) {
            Text(strings.viewAll, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      if (recentPreview.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("dashboard_recent_empty_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = HisabIcons.WalletOutlined,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(28.dp),
              )
              Text(
                text = strings.noRecordsAddedYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(recentPreview, key = { it.key }) { item ->
          RecentActivityCard(
            item = item,
            language = lang,
            onClick = { onOpenRecentItem(item) },
          )
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun FrostedMetricTile(
  label: String,
  value: String,
  valueColor: Color,
  lang: AppLanguage,
  modifier: Modifier = Modifier,
  isProminent: Boolean = false,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(Color.White.copy(alpha = 0.12f))
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.80f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = if (isProminent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
      fontFamily = numericFontFamily(lang),
      fontWeight = FontWeight.Bold,
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun FrostedCompactStat(
  label: String,
  value: String,
  lang: AppLanguage,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(Color.White.copy(alpha = 0.11f))
        .padding(horizontal = 8.dp, vertical = 9.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontFamily = numericFontFamily(lang),
      fontWeight = FontWeight.Bold,
      color = Color.White,
      maxLines = 1,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.80f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun RecentActivityCard(
  item: RecentActivityItem,
  language: AppLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)

  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("recent_item_${item.key}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (item) {
        is RecentActivityItem.PersonalEntry -> {
          CategoryIconBadge(iconKey = item.iconKey, colorHex = item.colorHex)
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              ModuleBadgePill(
                label = strings.personalTag,
                containerColor = colors.sarContainer,
                contentColor = colors.sarAccent,
              )
            }
            val catLabel = if (language == AppLanguage.BN) item.categoryNameBn else item.categoryNameEn
            Text(
              text = "$catLabel • ${formatHisabDateDisplay(item.dateIso, language)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          val isIncome = item.type == TransactionType.INCOME
          val prefix = if (isIncome) "+" else "-"
          Text(
            text = "$prefix${MoneyMath.formatCurrency(item.amountMinor, CurrencyCode.SAR, language)}",
            style = MaterialTheme.typography.titleSmall,
            fontFamily = numFont,
            fontWeight = FontWeight.Bold,
            color = if (isIncome) colors.income else colors.expense,
            maxLines = 1,
          )
        }

        is RecentActivityItem.WorkRecord -> {
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.workContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = HisabIcons.WorkFilled,
              contentDescription = null,
              tint = colors.workAccent,
              modifier = Modifier.size(20.dp),
            )
          }
          val dayName =
            if (language == AppLanguage.BN) AccountingCalculator.dayNameBn(item.dayOfWeek)
            else AccountingCalculator.dayNameEn(item.dayOfWeek)
          val isOff = item.workStatus == WorkStatus.OFF_DAY
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = if (isOff) "${strings.offDay} ($dayName)" else "${strings.workingDay} ($dayName)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              ModuleBadgePill(
                label = strings.workTag,
                containerColor = colors.workContainer,
                contentColor = colors.workAccent,
              )
            }
            Text(
              text =
                if (isOff) {
                  formatHisabDateDisplay(item.dateIso, language)
                } else {
                  "${strings.customers}: ${MoneyMath.localizeDigits(item.customerCount.toString(), language)} • ${formatHisabDateDisplay(item.dateIso, language)}"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text =
                if (isOff) strings.offDay
                else MoneyMath.formatCurrency(item.amountMinor, CurrencyCode.SAR, language),
              style = MaterialTheme.typography.titleSmall,
              fontFamily = numFont,
              fontWeight = FontWeight.Bold,
              color = if (isOff) MaterialTheme.colorScheme.onSurfaceVariant else colors.workAccent,
              maxLines = 1,
            )
            if (!isOff) {
              Text(
                text = "${strings.benefits}: ${MoneyMath.formatCurrency(item.benefitsMinor, CurrencyCode.SAR, language)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = numFont,
                color = colors.benefits,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ModuleBadgePill(
  label: String,
  containerColor: Color,
  contentColor: Color,
) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = containerColor,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = contentColor,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}
