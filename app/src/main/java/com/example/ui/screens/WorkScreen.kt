package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.WorkPeriodRow
import com.example.domain.model.WorkReportPeriod
import com.example.domain.model.WorkStatus
import com.example.ui.components.CurrencyPillBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.components.formatHisabDateDisplay
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

@Composable
fun WorkScreen(
  state: HisabUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onReportPeriodChange: (WorkReportPeriod) -> Unit,
  onAddWorkEntry: () -> Unit,
  onEditWorkEntry: (WorkEntryEntity) -> Unit,
  onDeleteWorkEntry: (String) -> Unit,
  onExportWorkCsv: () -> Unit,
  onExportMonthlyPdf: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Spreadsheet Table, 1 = Card List, 2 = Reports
  var pendingDeleteId by remember { mutableStateOf<String?>(null) }

  val sortedMonthEntries =
    remember(state.monthWorkEntries) {
      state.monthWorkEntries.sortedWith(compareBy<WorkEntryEntity> { it.dateIso }.thenBy { it.currency })
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp).testTag("work_lazy_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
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

      // Monthly Work Summary Card (Separate SAR & BDT)
      item {
        WorkMonthSummaryStrip(state = state)
      }

      // Sub-tab switcher: Table | List | Reports
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val tabs = listOf(strings.tabSpreadsheet, strings.tabList, strings.tabWorkReports)
          tabs.forEachIndexed { idx, label ->
            SegmentedButton(
              selected = activeSubTab == idx,
              onClick = { activeSubTab = idx },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
              modifier = Modifier.testTag("work_subtab_$idx"),
            ) {
              Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      when (activeSubTab) {
        0 -> {
          if (sortedMonthEntries.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.WorkOutline,
                title = strings.noDataTitle,
                subtitle = strings.emptyWorkHint,
                actionLabel = strings.newWorkEntry,
                onAction = onAddWorkEntry,
              )
            }
          } else {
            item {
              WorkSpreadsheetTable(
                entries = sortedMonthEntries,
                state = state,
                onEdit = onEditWorkEntry,
                onDelete = { pendingDeleteId = it.id },
              )
            }
          }
        }

        1 -> {
          if (sortedMonthEntries.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.WorkOutline,
                title = strings.noDataTitle,
                subtitle = strings.emptyWorkHint,
                actionLabel = strings.newWorkEntry,
                onAction = onAddWorkEntry,
              )
            }
          } else {
            items(sortedMonthEntries.reversed(), key = { it.id }) { entry ->
              WorkEntryCardItem(
                entry = entry,
                benefitsRateBps = state.settings.benefitsRateBps,
                language = lang,
                onEdit = { onEditWorkEntry(entry) },
                onDelete = { pendingDeleteId = entry.id },
              )
            }
          }
        }

        2 -> {
          // Period Chips: Daily / Weekly / Monthly / Yearly + CSV / PDF Export
          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    onClick = { onReportPeriodChange(period) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("work_period_${period.name.lowercase()}"),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onExportWorkCsv,
                  modifier = Modifier.weight(1f).testTag("work_export_csv_btn"),
                ) {
                  Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.size(6.dp))
                  Text(strings.exportWorkCsv, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onExportMonthlyPdf,
                  modifier = Modifier.weight(1f).testTag("work_export_pdf_btn"),
                ) {
                  Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.size(6.dp))
                  Text("PDF", maxLines = 1)
                }
              }
            }
          }

          if (state.workReportRows.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.WorkOutline,
                title = strings.noDataTitle,
                subtitle = strings.emptyWorkHint,
                actionLabel = strings.newWorkEntry,
                onAction = onAddWorkEntry,
              )
            }
          } else {
            items(state.workReportRows, key = { it.key }) { row ->
              WorkPeriodReportCard(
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

  if (pendingDeleteId != null) {
    AlertDialog(
      onDismissRequest = { pendingDeleteId = null },
      title = { Text(strings.deleteConfirmTitle) },
      text = { Text(strings.deleteTransactionConfirm) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteWorkEntry(pendingDeleteId!!)
            pendingDeleteId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteId = null }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun WorkMonthSummaryStrip(state: HisabUiState) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)
  val rateLabel = MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("work_month_summary_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          "${strings.workingDays}: ${MoneyMath.localizeDigits(state.workMonthWorkingDays.toString(), lang)}",
          style = MaterialTheme.typography.labelLarge,
          color = colors.income,
        )
        Text(
          "${strings.offDays}: ${MoneyMath.localizeDigits(state.workMonthOffDays.toString(), lang)}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          "${strings.customers}: ${MoneyMath.localizeDigits(state.workMonthTotalCustomers.toString(), lang)}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // SAR Box
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          color = colors.sarContainer.copy(alpha = 0.55f),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CurrencyPillBadge(CurrencyCode.SAR, lang)
            Text(
              text = MoneyMath.formatCurrency(state.workMonthSar.totalAmountMinor, CurrencyCode.SAR, lang),
              style = MaterialTheme.typography.titleMedium,
              fontFamily = numFont,
              fontWeight = FontWeight.Bold,
              color = colors.sarAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${strings.benefits} ($rateLabel): ${MoneyMath.formatCurrency(state.workMonthSar.benefitsMinor, CurrencyCode.SAR, lang)}",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = numFont,
              color = colors.benefits,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // BDT Box
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          color = colors.bdtContainer.copy(alpha = 0.55f),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CurrencyPillBadge(CurrencyCode.BDT, lang)
            Text(
              text = MoneyMath.formatCurrency(state.workMonthBdt.totalAmountMinor, CurrencyCode.BDT, lang),
              style = MaterialTheme.typography.titleMedium,
              fontFamily = numFont,
              fontWeight = FontWeight.Bold,
              color = colors.bdtAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${strings.benefits} ($rateLabel): ${MoneyMath.formatCurrency(state.workMonthBdt.benefitsMinor, CurrencyCode.BDT, lang)}",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = numFont,
              color = colors.benefits,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WorkSpreadsheetTable(
  entries: List<WorkEntryEntity>,
  state: HisabUiState,
  onEdit: (WorkEntryEntity) -> Unit,
  onDelete: (WorkEntryEntity) -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)
  val todayIso = remember { HisabDate.today().toIso() }
  val rateBps = state.settings.benefitsRateBps

  Card(
    modifier = Modifier.fillMaxWidth().testTag("work_spreadsheet_table"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
      // Spreadsheet Header Row
      Row(
        modifier =
          Modifier.background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TableHeaderCell(strings.date, 92.dp)
        TableHeaderCell(strings.day, 64.dp)
        TableHeaderCell(strings.status, 86.dp)
        TableHeaderCell(strings.currency, 54.dp)
        TableHeaderCell(strings.amount, 106.dp, TextAlign.End)
        TableHeaderCell(strings.customers, 66.dp, TextAlign.End)
        TableHeaderCell("${strings.benefits} (${MoneyMath.formatBpsAsPercent(rateBps, lang)})", 112.dp, TextAlign.End)
        TableHeaderCell(strings.notes, 130.dp)
        TableHeaderCell("", 74.dp)
      }

      // Data Rows
      entries.forEachIndexed { idx, entry ->
        val status = WorkStatus.fromKey(entry.workStatus) ?: WorkStatus.WORKING_DAY
        val cur = CurrencyCode.fromCode(entry.currency) ?: CurrencyCode.SAR
        val benefitsMinor =
          if (status == WorkStatus.WORKING_DAY) {
            MoneyMath.calculateBenefitsMinor(entry.amountMinor, rateBps)
          } else {
            0L
          }
        val rowBg =
          when {
            status == WorkStatus.OFF_DAY -> colors.offDaySurface
            entry.dateIso == todayIso -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            else -> MaterialTheme.colorScheme.surface
          }
        val dayStr =
          if (lang == AppLanguage.BN) AccountingCalculator.dayNameBn(entry.dayOfWeek, short = true)
          else AccountingCalculator.dayNameEn(entry.dayOfWeek, short = true)

        Row(
          modifier =
            Modifier.background(rowBg)
              .clickable { onEdit(entry) }
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = MoneyMath.localizeDigits(entry.dateIso.substring(5), lang),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            fontWeight = if (entry.dateIso == todayIso) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.width(92.dp),
          )
          Text(
            text = dayStr,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(64.dp),
          )
          Text(
            text = if (status == WorkStatus.WORKING_DAY) strings.workingDay else strings.offDay,
            style = MaterialTheme.typography.labelSmall,
            color = if (status == WorkStatus.WORKING_DAY) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(86.dp),
            maxLines = 1,
          )
          Text(
            text = cur.code,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (cur == CurrencyCode.SAR) colors.sarAccent else colors.bdtAccent,
            modifier = Modifier.width(54.dp),
          )
          Text(
            text = if (status == WorkStatus.OFF_DAY) "—" else MoneyMath.formatCurrency(entry.amountMinor, cur, lang),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            textAlign = TextAlign.End,
            modifier = Modifier.width(106.dp),
            maxLines = 1,
          )
          Text(
            text = if (status == WorkStatus.OFF_DAY) "—" else MoneyMath.localizeDigits(entry.customerCount.toString(), lang),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            textAlign = TextAlign.End,
            modifier = Modifier.width(66.dp),
          )
          Text(
            text = if (status == WorkStatus.OFF_DAY) "—" else MoneyMath.formatCurrency(benefitsMinor, cur, lang),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            color = colors.benefits,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(112.dp),
            maxLines = 1,
          )
          Text(
            text = entry.notes.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(130.dp).padding(start = 10.dp),
          )
          Row(modifier = Modifier.width(74.dp), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = { onEdit(entry) }, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { onDelete(entry) }, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(16.dp))
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
      }

      // Separate Monthly Total Footer Rows — SAR and BDT NEVER combined
      SpreadsheetTotalFooterRow(
        label = "${strings.monthlyTotal} (SAR)",
        currency = CurrencyCode.SAR,
        amountMinor = state.workMonthSar.totalAmountMinor,
        customers = state.workMonthSar.totalCustomers,
        benefitsMinor = state.workMonthSar.benefitsMinor,
        workingDays = state.workMonthSar.workingDays,
        offDays = state.workMonthSar.offDays,
        language = lang,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      SpreadsheetTotalFooterRow(
        label = "${strings.monthlyTotal} (BDT)",
        currency = CurrencyCode.BDT,
        amountMinor = state.workMonthBdt.totalAmountMinor,
        customers = state.workMonthBdt.totalCustomers,
        benefitsMinor = state.workMonthBdt.benefitsMinor,
        workingDays = state.workMonthBdt.workingDays,
        offDays = state.workMonthBdt.offDays,
        language = lang,
      )
    }
  }
}

@Composable
private fun TableHeaderCell(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign = TextAlign.Start) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onPrimary,
    textAlign = align,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.width(width),
  )
}

@Composable
private fun SpreadsheetTotalFooterRow(
  label: String,
  currency: CurrencyCode,
  amountMinor: Long,
  customers: Int,
  benefitsMinor: Long,
  workingDays: Int,
  offDays: Int,
  language: AppLanguage,
) {
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)
  val bg = if (currency == CurrencyCode.SAR) colors.sarContainer.copy(alpha = 0.45f) else colors.bdtContainer.copy(alpha = 0.45f)
  val accent = if (currency == CurrencyCode.SAR) colors.sarAccent else colors.bdtAccent

  Row(
    modifier = Modifier.background(bg).padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = accent,
      modifier = Modifier.width(242.dp),
    )
    Text(
      text = currency.code,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = accent,
      modifier = Modifier.width(54.dp),
    )
    Text(
      text = MoneyMath.formatCurrency(amountMinor, currency, language),
      style = MaterialTheme.typography.labelMedium,
      fontFamily = numFont,
      fontWeight = FontWeight.Bold,
      color = accent,
      textAlign = TextAlign.End,
      modifier = Modifier.width(106.dp),
    )
    Text(
      text = MoneyMath.localizeDigits(customers.toString(), language),
      style = MaterialTheme.typography.labelMedium,
      fontFamily = numFont,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.End,
      modifier = Modifier.width(66.dp),
    )
    Text(
      text = MoneyMath.formatCurrency(benefitsMinor, currency, language),
      style = MaterialTheme.typography.labelMedium,
      fontFamily = numFont,
      fontWeight = FontWeight.Bold,
      color = colors.benefits,
      textAlign = TextAlign.End,
      modifier = Modifier.width(112.dp),
    )
    Text(
      text = "W:${MoneyMath.localizeDigits(workingDays.toString(), language)} / Off:${MoneyMath.localizeDigits(offDays.toString(), language)}",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(204.dp).padding(start = 10.dp),
    )
  }
}

@Composable
private fun WorkEntryCardItem(
  entry: WorkEntryEntity,
  benefitsRateBps: Int,
  language: AppLanguage,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val cur = CurrencyCode.fromCode(entry.currency) ?: CurrencyCode.SAR
  val status = WorkStatus.fromKey(entry.workStatus) ?: WorkStatus.WORKING_DAY
  val dayName =
    if (language == AppLanguage.BN) AccountingCalculator.dayNameBn(entry.dayOfWeek)
    else AccountingCalculator.dayNameEn(entry.dayOfWeek)
  val benefitsMinor =
    if (status == WorkStatus.WORKING_DAY) MoneyMath.calculateBenefitsMinor(entry.amountMinor, benefitsRateBps)
    else 0L

  Card(
    onClick = onEdit,
    modifier = Modifier.fillMaxWidth().testTag("work_entry_card_${entry.id}"),
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (status == WorkStatus.OFF_DAY) colors.offDaySurface
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${formatHisabDateDisplay(entry.dateIso, language)} • $dayName",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          CurrencyPillBadge(cur, language)
        }
        Text(
          text =
            if (status == WorkStatus.OFF_DAY) {
              strings.offDay
            } else {
              "${strings.workingDay} • ${strings.customers}: ${MoneyMath.localizeDigits(entry.customerCount.toString(), language)}"
            },
          style = MaterialTheme.typography.bodySmall,
          color = if (status == WorkStatus.OFF_DAY) MaterialTheme.colorScheme.onSurfaceVariant else colors.income,
        )
        if (entry.notes.isNotBlank()) {
          Text(
            text = entry.notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = if (status == WorkStatus.OFF_DAY) strings.offDay else MoneyMath.formatCurrency(entry.amountMinor, cur, language),
          style = MaterialTheme.typography.titleMedium,
          fontFamily = numericFontFamily(language),
          fontWeight = FontWeight.Bold,
        )
        if (status == WorkStatus.WORKING_DAY) {
          Text(
            text = "${strings.benefits}: ${MoneyMath.formatCurrency(benefitsMinor, cur, language)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numericFontFamily(language),
            color = colors.benefits,
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun WorkPeriodReportCard(
  row: WorkPeriodRow,
  benefitsRateBps: Int,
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
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (language == AppLanguage.BN) row.labelBn else row.labelEn,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "${strings.workingDays}: ${MoneyMath.localizeDigits(row.totalWorkingDays.toString(), language)} • ${strings.offDays}: ${MoneyMath.localizeDigits(row.totalOffDays.toString(), language)} • ${strings.customers}: ${MoneyMath.localizeDigits(row.totalCustomers.toString(), language)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          CurrencyPillBadge(CurrencyCode.SAR, language)
          Text(
            text = MoneyMath.formatCurrency(row.sarSummary.totalAmountMinor, CurrencyCode.SAR, language),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = numFont,
            fontWeight = FontWeight.Bold,
            color = colors.sarAccent,
          )
          Text(
            text = "${strings.benefits} (${MoneyMath.formatBpsAsPercent(benefitsRateBps, language)}): ${MoneyMath.formatCurrency(row.sarSummary.benefitsMinor, CurrencyCode.SAR, language)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numFont,
            color = colors.benefits,
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          CurrencyPillBadge(CurrencyCode.BDT, language)
          Text(
            text = MoneyMath.formatCurrency(row.bdtSummary.totalAmountMinor, CurrencyCode.BDT, language),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = numFont,
            fontWeight = FontWeight.Bold,
            color = colors.bdtAccent,
          )
          Text(
            text = "${strings.benefits} (${MoneyMath.formatBpsAsPercent(benefitsRateBps, language)}): ${MoneyMath.formatCurrency(row.bdtSummary.benefitsMinor, CurrencyCode.BDT, language)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numFont,
            color = colors.benefits,
          )
        }
      }
    }
  }
}
