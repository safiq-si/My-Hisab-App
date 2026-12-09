package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.PersonalCurrencySummary
import com.example.domain.model.PersonalReportPeriod
import com.example.domain.model.TransactionType
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CurrencyPillBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HisabDatePickerDialog
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.components.formatHisabDateDisplay
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

@Composable
fun PersonalScreen(
  state: HisabUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onTypeFilterChange: (TransactionType?) -> Unit,
  onCurrencyFilterChange: (CurrencyCode?) -> Unit,
  onCategoryFilterChange: (String?) -> Unit,
  onDateFilterChange: (HisabDate?) -> Unit,
  onClearFilters: () -> Unit,
  onReportPeriodChange: (PersonalReportPeriod) -> Unit,
  onAddTransaction: () -> Unit,
  onEditTransaction: (PersonalTransactionEntity) -> Unit,
  onDeleteTransaction: (String) -> Unit,
  onAddDebt: () -> Unit,
  onEditDebt: (DebtRecordEntity) -> Unit,
  onToggleDebtSettled: (String) -> Unit,
  onDeleteDebt: (String) -> Unit,
  onExportPersonalCsv: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val lang = state.language
  var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Transactions, 1 = Debts, 2 = Reports
  var showDateFilterDialog by remember { mutableStateOf(false) }
  var pendingDeleteTxId by remember { mutableStateOf<String?>(null) }
  var pendingDeleteDebtId by remember { mutableStateOf<String?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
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

      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val tabs = listOf(strings.tabTransactions, strings.tabDebts, strings.tabReports)
          tabs.forEachIndexed { idx, label ->
            SegmentedButton(
              selected = activeSubTab == idx,
              onClick = { activeSubTab = idx },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
              modifier = Modifier.testTag("personal_subtab_$idx"),
            ) {
              Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      when (activeSubTab) {
        0 -> {
          // Search bar
          item {
            OutlinedTextField(
              value = state.personalFilter.query,
              onValueChange = onSearchQueryChange,
              placeholder = { Text(strings.searchHint) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              trailingIcon = {
                if (state.personalFilter.query.isNotEmpty()) {
                  IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = strings.clearFilters)
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("personal_search_input"),
            )
          }

          // Filter Chips (Type, Currency, Exact Date, Category)
          item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FilterChip(
                  selected = state.personalFilter.currencyFilter == CurrencyCode.SAR,
                  onClick = {
                    onCurrencyFilterChange(
                      if (state.personalFilter.currencyFilter == CurrencyCode.SAR) null else CurrencyCode.SAR
                    )
                  },
                  label = { Text(strings.sarShort) },
                )
                FilterChip(
                  selected = state.personalFilter.currencyFilter == CurrencyCode.BDT,
                  onClick = {
                    onCurrencyFilterChange(
                      if (state.personalFilter.currencyFilter == CurrencyCode.BDT) null else CurrencyCode.BDT
                    )
                  },
                  label = { Text(strings.bdtShort) },
                )
                FilterChip(
                  selected = state.personalFilter.typeFilter == TransactionType.INCOME,
                  onClick = {
                    onTypeFilterChange(
                      if (state.personalFilter.typeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                    )
                  },
                  label = { Text(strings.income) },
                )
                FilterChip(
                  selected = state.personalFilter.typeFilter == TransactionType.EXPENSE,
                  onClick = {
                    onTypeFilterChange(
                      if (state.personalFilter.typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                    )
                  },
                  label = { Text(strings.expenses) },
                )
                FilterChip(
                  selected = state.personalFilter.typeFilter == TransactionType.SAVINGS,
                  onClick = {
                    onTypeFilterChange(
                      if (state.personalFilter.typeFilter == TransactionType.SAVINGS) null else TransactionType.SAVINGS
                    )
                  },
                  label = { Text(strings.savings) },
                )
                FilterChip(
                  selected = state.personalFilter.exactDateFilter != null,
                  onClick = { showDateFilterDialog = true },
                  leadingIcon = {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                  },
                  label = {
                    Text(
                      state.personalFilter.exactDateFilter?.let {
                        formatHisabDateDisplay(it.toIso(), lang)
                      } ?: strings.filterByDate
                    )
                  },
                )
                if (
                  state.personalFilter.query.isNotEmpty() ||
                    state.personalFilter.typeFilter != null ||
                    state.personalFilter.currencyFilter != null ||
                    state.personalFilter.categoryIdFilter != null ||
                    state.personalFilter.exactDateFilter != null
                ) {
                  TextButton(onClick = onClearFilters) { Text(strings.clearFilters) }
                }
              }

              // Category filter row
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = state.personalFilter.categoryIdFilter == null,
                  onClick = { onCategoryFilterChange(null) },
                  label = { Text(strings.all) },
                )
                state.categories.forEach { cat ->
                  FilterChip(
                    selected = state.personalFilter.categoryIdFilter == cat.id,
                    onClick = {
                      onCategoryFilterChange(
                        if (state.personalFilter.categoryIdFilter == cat.id) null else cat.id
                      )
                    },
                    label = { Text(if (lang == AppLanguage.BN) cat.nameBn else cat.nameEn) },
                  )
                }
              }
            }
          }

          if (state.filteredPersonalTransactions.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.AccountBalanceWallet,
                title = strings.noDataTitle,
                subtitle = strings.emptyTransactionsHint,
                actionLabel = strings.newTransaction,
                onAction = onAddTransaction,
              )
            }
          } else {
            items(state.filteredPersonalTransactions, key = { it.id }) { tx ->
              PersonalTransactionRowCard(
                tx = tx,
                category = state.categoriesById[tx.categoryId],
                language = lang,
                onEdit = { onEditTransaction(tx) },
                onDelete = { pendingDeleteTxId = tx.id },
              )
            }
          }
        }

        1 -> {
          // Debts Summary (SAR and BDT strictly separate)
          item {
            DebtSummaryCard(
              sarSummary = state.personalMonthSar,
              bdtSummary = state.personalMonthBdt,
              language = lang,
              onAddDebt = onAddDebt,
            )
          }

          if (state.debtRecords.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Handshake,
                title = strings.activeDebts,
                subtitle = strings.emptyDebtsHint,
                actionLabel = strings.newDebt,
                onAction = onAddDebt,
              )
            }
          } else {
            items(state.debtRecords, key = { it.id }) { debt ->
              DebtRecordCard(
                debt = debt,
                language = lang,
                onToggleSettled = { onToggleDebtSettled(debt.id) },
                onEdit = { onEditDebt(debt) },
                onDelete = { pendingDeleteDebtId = debt.id },
              )
            }
          }
        }

        2 -> {
          // Monthly / Yearly Reports by Currency & Category
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilterChip(
                selected = state.personalFilter.reportPeriod == PersonalReportPeriod.MONTHLY,
                onClick = { onReportPeriodChange(PersonalReportPeriod.MONTHLY) },
                label = { Text(strings.monthlyReport) },
                modifier = Modifier.testTag("personal_report_monthly_chip"),
              )
              FilterChip(
                selected = state.personalFilter.reportPeriod == PersonalReportPeriod.YEARLY,
                onClick = { onReportPeriodChange(PersonalReportPeriod.YEARLY) },
                label = { Text(strings.yearlyReport) },
                modifier = Modifier.testTag("personal_report_yearly_chip"),
              )
              Spacer(Modifier.weight(1f))
              OutlinedButton(
                onClick = onExportPersonalCsv,
                modifier = Modifier.testTag("personal_export_csv_btn"),
              ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("CSV")
              }
            }
          }

          item {
            PersonalCurrencyReportCard(summary = state.personalReportSar, language = lang)
          }
          item {
            PersonalCurrencyReportCard(summary = state.personalReportBdt, language = lang)
          }
        }
      }
    }
  }

  if (showDateFilterDialog) {
    HisabDatePickerDialog(
      initialDate = state.personalFilter.exactDateFilter ?: HisabDate(state.selectedYear, state.selectedMonth, 1),
      onDismiss = { showDateFilterDialog = false },
      onDateSelected = { picked ->
        onDateFilterChange(picked)
        onSelectMonthYear(picked.year, picked.month)
        showDateFilterDialog = false
      },
    )
  }

  if (pendingDeleteTxId != null) {
    AlertDialog(
      onDismissRequest = { pendingDeleteTxId = null },
      title = { Text(strings.deleteConfirmTitle) },
      text = { Text(strings.deleteTransactionConfirm) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTransaction(pendingDeleteTxId!!)
            pendingDeleteTxId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteTxId = null }) { Text(strings.cancel) }
      },
    )
  }

  if (pendingDeleteDebtId != null) {
    AlertDialog(
      onDismissRequest = { pendingDeleteDebtId = null },
      title = { Text(strings.deleteConfirmTitle) },
      text = { Text(strings.deleteTransactionConfirm) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteDebt(pendingDeleteDebtId!!)
            pendingDeleteDebtId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteDebtId = null }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun PersonalTransactionRowCard(
  tx: PersonalTransactionEntity,
  category: CategoryEntity?,
  language: AppLanguage,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = LocalHisabColors.current
  val currency = CurrencyCode.fromCode(tx.currency) ?: CurrencyCode.SAR
  val txType = TransactionType.fromKey(tx.type) ?: TransactionType.EXPENSE
  val amountColor =
    when (txType) {
      TransactionType.INCOME -> colors.income
      TransactionType.EXPENSE -> colors.expense
      TransactionType.SAVINGS -> colors.savings
    }
  val prefix =
    when (txType) {
      TransactionType.INCOME -> "+"
      TransactionType.EXPENSE -> "-"
      TransactionType.SAVINGS -> ""
    }
  val catLabel =
    if (language == AppLanguage.BN) category?.nameBn ?: "অন্যান্য"
    else category?.nameEn ?: "Other"

  Card(
    onClick = onEdit,
    modifier = Modifier.fillMaxWidth().testTag("personal_tx_card_${tx.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CategoryIconBadge(
        iconKey = category?.iconKey ?: "label",
        colorHex = category?.colorHex ?: 0xFF64748BL,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = tx.title,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "$catLabel • ${formatHisabDateDisplay(tx.dateIso, language)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (tx.notes.isNotBlank()) {
          Text(
            text = tx.notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "$prefix${MoneyMath.formatCurrency(tx.amountMinor, currency, language)}",
          style = MaterialTheme.typography.titleSmall,
          fontFamily = numericFontFamily(language),
          fontWeight = FontWeight.Bold,
          color = amountColor,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          CurrencyPillBadge(currency = currency, language = language)
          IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = LocalStrings.current.delete,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DebtSummaryCard(
  sarSummary: PersonalCurrencySummary,
  bdtSummary: PersonalCurrencySummary,
  language: AppLanguage,
  onAddDebt: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)

  Card(
    modifier = Modifier.fillMaxWidth(),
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
        Text(strings.activeDebts, style = MaterialTheme.typography.titleMedium)
        Button(
          onClick = onAddDebt,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.testTag("add_debt_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(4.dp))
          Text(strings.newDebt)
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CurrencyPillBadge(CurrencyCode.SAR, language)
          Text(
            "${strings.owedToMe}: ${MoneyMath.formatCurrency(sarSummary.owedToMeMinor, CurrencyCode.SAR, language)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            color = colors.income,
          )
          Text(
            "${strings.owedByMe}: ${MoneyMath.formatCurrency(sarSummary.owedByMeMinor, CurrencyCode.SAR, language)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            color = colors.expense,
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CurrencyPillBadge(CurrencyCode.BDT, language)
          Text(
            "${strings.owedToMe}: ${MoneyMath.formatCurrency(bdtSummary.owedToMeMinor, CurrencyCode.BDT, language)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            color = colors.income,
          )
          Text(
            "${strings.owedByMe}: ${MoneyMath.formatCurrency(bdtSummary.owedByMeMinor, CurrencyCode.BDT, language)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = numFont,
            color = colors.expense,
          )
        }
      }
    }
  }
}

@Composable
private fun DebtRecordCard(
  debt: DebtRecordEntity,
  language: AppLanguage,
  onToggleSettled: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val cur = CurrencyCode.fromCode(debt.currency) ?: CurrencyCode.SAR
  val dir = DebtDirection.fromKey(debt.direction) ?: DebtDirection.OWED_TO_ME
  val accentColor = if (dir == DebtDirection.OWED_TO_ME) colors.income else colors.expense

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (debt.isSettled) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IconButton(onClick = onToggleSettled, modifier = Modifier.testTag("debt_toggle_${debt.id}")) {
        Icon(
          imageVector = if (debt.isSettled) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
          contentDescription = strings.markSettled,
          tint = if (debt.isSettled) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = debt.personName,
          style = MaterialTheme.typography.titleMedium,
          textDecoration = if (debt.isSettled) TextDecoration.LineThrough else TextDecoration.None,
        )
        Text(
          text =
            (if (dir == DebtDirection.OWED_TO_ME) strings.owedToMe else strings.owedByMe) +
              " • ${formatHisabDateDisplay(debt.dateIso, language)}" +
              if (debt.isSettled) " (${strings.settled})" else "",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (debt.notes.isNotBlank()) {
          Text(
            text = debt.notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = MoneyMath.formatCurrency(debt.amountMinor, cur, language),
          style = MaterialTheme.typography.titleSmall,
          fontFamily = numericFontFamily(language),
          fontWeight = FontWeight.Bold,
          color = accentColor,
        )
        Row {
          IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun PersonalCurrencyReportCard(
  summary: PersonalCurrencySummary,
  language: AppLanguage,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("personal_report_card_${summary.currency.code.lowercase()}"),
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
        CurrencyPillBadge(summary.currency, language)
        Text(
          text = MoneyMath.formatCurrency(summary.netBalanceMinor, summary.currency, language, showPositiveSign = true),
          style = MaterialTheme.typography.titleMedium,
          fontFamily = numFont,
          fontWeight = FontWeight.Bold,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
          Text(strings.income, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            MoneyMath.formatCurrency(summary.incomeMinor, summary.currency, language),
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = numFont,
            color = colors.income,
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(strings.expenses, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            MoneyMath.formatCurrency(summary.expenseMinor, summary.currency, language),
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = numFont,
            color = colors.expense,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(strings.savings, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            MoneyMath.formatCurrency(summary.savingsMinor, summary.currency, language),
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = numFont,
            color = colors.savings,
          )
        }
      }

      if (summary.categoryBreakdowns.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(strings.categoryBreakdown, style = MaterialTheme.typography.labelLarge)
        val maxVal = summary.categoryBreakdowns.maxOf { it.totalMinor }.coerceAtLeast(1L)
        summary.categoryBreakdowns.forEach { cat ->
          val progress = (cat.totalMinor.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = (if (language == AppLanguage.BN) cat.nameBn else cat.nameEn) + " (${MoneyMath.localizeDigits(cat.transactionCount.toString(), language)})",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = MoneyMath.formatCurrency(cat.totalMinor, summary.currency, language),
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
