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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.components.CurrencyPillBadge
import com.example.ui.components.MonthYearSelectorBar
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
  onExportMonthlyPdf: () -> Unit,
  onNavigatePersonal: () -> Unit,
  onNavigateWork: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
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

      // Hero Combined Overview Card — strictly separate SAR & BDT columns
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
              .testTag("dashboard_combined_overview_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.combinedOverview,
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = strings.currenciesNeverMixedNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.78f),
                )
              }
            }

            // Two independent currency cards side-by-side inside the hero
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HeroCurrencyBlock(
                currencyLabel = strings.sarShort,
                personalNet = MoneyMath.formatCurrency(state.personalMonthSar.netBalanceMinor, CurrencyCode.SAR, lang),
                workEarnings = MoneyMath.formatCurrency(state.workMonthSar.totalAmountMinor, CurrencyCode.SAR, lang),
                benefits = MoneyMath.formatCurrency(state.workMonthSar.benefitsMinor, CurrencyCode.SAR, lang),
                lang = lang,
                modifier = Modifier.weight(1f).testTag("dashboard_hero_sar"),
              )
              HeroCurrencyBlock(
                currencyLabel = strings.bdtShort,
                personalNet = MoneyMath.formatCurrency(state.personalMonthBdt.netBalanceMinor, CurrencyCode.BDT, lang),
                workEarnings = MoneyMath.formatCurrency(state.workMonthBdt.totalAmountMinor, CurrencyCode.BDT, lang),
                benefits = MoneyMath.formatCurrency(state.workMonthBdt.benefitsMinor, CurrencyCode.BDT, lang),
                lang = lang,
                modifier = Modifier.weight(1f).testTag("dashboard_hero_bdt"),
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

      // Personal Accounting Summary Card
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
                      .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Text(strings.personalSummary, style = MaterialTheme.typography.titleMedium)
              }
              Text(
                text = MoneyMath.localizeDigits("${state.monthPersonalTransactions.size}", lang),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = numFont,
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Column headers
            Row(modifier = Modifier.fillMaxWidth()) {
              Spacer(Modifier.weight(1f))
              Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.CenterEnd) {
                CurrencyPillBadge(CurrencyCode.SAR, lang)
              }
              Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.CenterEnd) {
                CurrencyPillBadge(CurrencyCode.BDT, lang)
              }
            }

            DualCurrencyMetricRow(
              label = strings.income,
              sarText = MoneyMath.formatCurrency(state.personalMonthSar.incomeMinor, CurrencyCode.SAR, lang),
              bdtText = MoneyMath.formatCurrency(state.personalMonthBdt.incomeMinor, CurrencyCode.BDT, lang),
              valueColor = colors.income,
              lang = lang,
            )
            DualCurrencyMetricRow(
              label = strings.expenses,
              sarText = MoneyMath.formatCurrency(state.personalMonthSar.expenseMinor, CurrencyCode.SAR, lang),
              bdtText = MoneyMath.formatCurrency(state.personalMonthBdt.expenseMinor, CurrencyCode.BDT, lang),
              valueColor = colors.expense,
              lang = lang,
            )
            DualCurrencyMetricRow(
              label = strings.savings,
              sarText = MoneyMath.formatCurrency(state.personalMonthSar.savingsMinor, CurrencyCode.SAR, lang),
              bdtText = MoneyMath.formatCurrency(state.personalMonthBdt.savingsMinor, CurrencyCode.BDT, lang),
              valueColor = colors.savings,
              lang = lang,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            DualCurrencyMetricRow(
              label = strings.netBalance,
              sarText = MoneyMath.formatCurrency(state.personalMonthSar.netBalanceMinor, CurrencyCode.SAR, lang, showPositiveSign = true),
              bdtText = MoneyMath.formatCurrency(state.personalMonthBdt.netBalanceMinor, CurrencyCode.BDT, lang, showPositiveSign = true),
              valueColor = MaterialTheme.colorScheme.onSurface,
              lang = lang,
              isBold = true,
            )

            if (
              state.personalMonthSar.owedToMeMinor > 0L ||
                state.personalMonthSar.owedByMeMinor > 0L ||
                state.personalMonthBdt.owedToMeMinor > 0L ||
                state.personalMonthBdt.owedByMeMinor > 0L
            ) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              DualCurrencyMetricRow(
                label = strings.owedToMe,
                sarText = MoneyMath.formatCurrency(state.personalMonthSar.owedToMeMinor, CurrencyCode.SAR, lang),
                bdtText = MoneyMath.formatCurrency(state.personalMonthBdt.owedToMeMinor, CurrencyCode.BDT, lang),
                valueColor = colors.income,
                lang = lang,
              )
              DualCurrencyMetricRow(
                label = strings.owedByMe,
                sarText = MoneyMath.formatCurrency(state.personalMonthSar.owedByMeMinor, CurrencyCode.SAR, lang),
                bdtText = MoneyMath.formatCurrency(state.personalMonthBdt.owedByMeMinor, CurrencyCode.BDT, lang),
                valueColor = colors.expense,
                lang = lang,
              )
            }
          }
        }
      }

      // Work Accounting Summary Card
      item {
        val rateText = MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)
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
                    imageVector = Icons.Default.WorkOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Text(strings.workSummary, style = MaterialTheme.typography.titleMedium)
              }

              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text = "${strings.benefits} $rateText",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Work Attendance & Customers Strip
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MiniStatChip(
                label = strings.customers,
                value = MoneyMath.localizeDigits(state.workMonthTotalCustomers.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
              MiniStatChip(
                label = strings.workingDays,
                value = MoneyMath.localizeDigits(state.workMonthWorkingDays.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
              MiniStatChip(
                label = strings.offDays,
                value = MoneyMath.localizeDigits(state.workMonthOffDays.toString(), lang),
                lang = lang,
                modifier = Modifier.weight(1f),
              )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
              Spacer(Modifier.weight(1f))
              Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.CenterEnd) {
                CurrencyPillBadge(CurrencyCode.SAR, lang)
              }
              Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.CenterEnd) {
                CurrencyPillBadge(CurrencyCode.BDT, lang)
              }
            }

            DualCurrencyMetricRow(
              label = strings.workEarnings,
              sarText = MoneyMath.formatCurrency(state.workMonthSar.totalAmountMinor, CurrencyCode.SAR, lang),
              bdtText = MoneyMath.formatCurrency(state.workMonthBdt.totalAmountMinor, CurrencyCode.BDT, lang),
              valueColor = MaterialTheme.colorScheme.onSurface,
              lang = lang,
              isBold = true,
            )
            DualCurrencyMetricRow(
              label = "${strings.benefits} ($rateText)",
              sarText = MoneyMath.formatCurrency(state.workMonthSar.benefitsMinor, CurrencyCode.SAR, lang),
              bdtText = MoneyMath.formatCurrency(state.workMonthBdt.benefitsMinor, CurrencyCode.BDT, lang),
              valueColor = colors.benefits,
              lang = lang,
              isBold = true,
            )
            DualCurrencyMetricRow(
              label = strings.customers,
              sarText = MoneyMath.localizeDigits(state.workMonthSar.totalCustomers.toString(), lang),
              bdtText = MoneyMath.localizeDigits(state.workMonthBdt.totalCustomers.toString(), lang),
              valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
              lang = lang,
            )
          }
        }
      }

      // Monthly PDF Export Button
      item {
        OutlinedButton(
          onClick = onExportMonthlyPdf,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dashboard_export_pdf_btn"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(Modifier.size(8.dp))
          Text(strings.exportMonthlyPdf)
        }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun HeroCurrencyBlock(
  currencyLabel: String,
  personalNet: String,
  workEarnings: String,
  benefits: String,
  lang: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val numFont = numericFontFamily(lang)
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White.copy(alpha = 0.12f))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = currencyLabel,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = Color(0xFFE8B949),
    )
    Column {
      Text(
        text = strings.netBalance,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.72f),
      )
      Text(
        text = personalNet,
        style = MaterialTheme.typography.titleSmall,
        fontFamily = numFont,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Column {
      Text(
        text = strings.workEarnings,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.72f),
      )
      Text(
        text = workEarnings,
        style = MaterialTheme.typography.titleSmall,
        fontFamily = numFont,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Column {
      Text(
        text = strings.benefits,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.72f),
      )
      Text(
        text = benefits,
        style = MaterialTheme.typography.labelLarge,
        fontFamily = numFont,
        color = Color(0xFFFFE5A6),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DualCurrencyMetricRow(
  label: String,
  sarText: String,
  bdtText: String,
  valueColor: Color,
  lang: AppLanguage,
  isBold: Boolean = false,
) {
  val numFont = numericFontFamily(lang)
  Row(
    modifier = Modifier.fillMaxWidth(),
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
      text = sarText,
      style = MaterialTheme.typography.bodyMedium,
      fontFamily = numFont,
      fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
      color = valueColor,
      modifier = Modifier.weight(1.1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = androidx.compose.ui.text.style.TextAlign.End,
    )
    Text(
      text = bdtText,
      style = MaterialTheme.typography.bodyMedium,
      fontFamily = numFont,
      fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
      color = valueColor,
      modifier = Modifier.weight(1.1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = androidx.compose.ui.text.style.TextAlign.End,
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
