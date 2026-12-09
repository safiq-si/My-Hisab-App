package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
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
import com.example.data.local.SavingsRecordEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.SavingsDirection
import com.example.domain.model.TransactionType
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HisabDatePickerDialog
import com.example.ui.components.HisabIcons
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.components.SarPillBadge
import com.example.ui.components.formatHisabDateDisplay
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

@Composable
fun PersonalScreen(
  state: HisabUiState,
  activeSubTab: Int,
  onSubTabChange: (Int) -> Unit,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onTypeFilterChange: (TransactionType?) -> Unit,
  onCategoryFilterChange: (String?) -> Unit,
  onDateFilterChange: (HisabDate?) -> Unit,
  onClearFilters: () -> Unit,
  onAddTransaction: (TransactionType) -> Unit,
  onEditTransaction: (PersonalTransactionEntity) -> Unit,
  onDeleteTransaction: (String) -> Unit,
  onEditMonthlyBudget: () -> Unit,
  onAddSavings: () -> Unit,
  onEditSavings: (SavingsRecordEntity) -> Unit,
  onDeleteSavings: (String) -> Unit,
  onAddDebt: () -> Unit,
  onEditDebt: (DebtRecordEntity) -> Unit,
  onRecordDebtPayment: (DebtRecordEntity) -> Unit,
  onToggleDebtSettled: (String) -> Unit,
  onDeleteDebt: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val lang = state.language
  val numFont = numericFontFamily(lang)

  var showDateFilterDialog by remember { mutableStateOf(false) }
  var pendingDeleteTxId by remember { mutableStateOf<String?>(null) }
  var pendingDeleteSavingsId by remember { mutableStateOf<String?>(null) }
  var pendingDeleteDebtId by remember { mutableStateOf<String?>(null) }

  val p = state.personalMonthSummary

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).testTag("personal_lazy_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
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
          val tabs = listOf(strings.tabOverview, strings.tabExpensesIncome, strings.tabSavings, strings.tabDebts)
          tabs.forEachIndexed { idx, label ->
            SegmentedButton(
              selected = activeSubTab == idx,
              onClick = { onSubTabChange(idx) },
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
          // 1. INCOME CARD (Total Personal Income = Work Benefits + Manual Income + Monthly Benefits breakdown)
          item {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("personal_income_card"),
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
                  Column {
                    Text(strings.totalPersonalIncome, style = MaterialTheme.typography.titleMedium)
                    Text(
                      MoneyMath.formatCurrency(p.totalIncomeMinor, CurrencyCode.SAR, lang),
                      style = MaterialTheme.typography.headlineSmall,
                      fontFamily = numFont,
                      fontWeight = FontWeight.Bold,
                      color = colors.income,
                    )
                  }
                  OutlinedButton(
                    onClick = { onAddTransaction(TransactionType.INCOME) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("personal_add_manual_income_btn"),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.newOtherIncome, maxLines = 1)
                  }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OverviewLine(
                  label = "${strings.workBenefitsLinked} (${MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)})",
                  value = MoneyMath.formatCurrency(p.workBenefitsMinor, CurrencyCode.SAR, lang),
                  color = colors.benefits,
                  language = lang,
                )
                OverviewLine(
                  label = strings.otherManualIncome,
                  value = MoneyMath.formatCurrency(p.manualIncomeMinor, CurrencyCode.SAR, lang),
                  color = colors.income,
                  language = lang,
                )

                // Historical / Monthly Benefits Breakdown for the selected year
                if (state.monthlyBenefitsForYear.isNotEmpty()) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  Text(
                    text = "${strings.monthlyBenefitsHistory} (${MoneyMath.localizeDigits(state.selectedYear.toString(), lang)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  state.monthlyBenefitsForYear.forEach { row ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = if (lang == AppLanguage.BN) row.labelBn else row.labelEn,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (row.month == state.selectedMonth) FontWeight.Bold else FontWeight.Normal,
                      )
                      Text(
                        text = MoneyMath.formatCurrency(row.benefitsMinor, CurrencyCode.SAR, lang),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = numFont,
                        fontWeight = if (row.month == state.selectedMonth) FontWeight.Bold else FontWeight.Medium,
                        color = colors.benefits,
                      )
                    }
                  }
                }
              }
            }
          }

          // 2. DEPOSIT / MONTHLY BUDGET CARD (Spending Limit, NOT Income)
          item {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("personal_budget_card"),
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
                  Column(modifier = Modifier.weight(1f)) {
                    Text(strings.monthlyBudget, style = MaterialTheme.typography.titleMedium)
                    Text(
                      strings.budgetIsNotIncomeNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Button(
                    onClick = onEditMonthlyBudget,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("personal_edit_budget_btn"),
                  ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (p.budget.hasBudgetSet) strings.editBudget else strings.setBudget)
                  }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Column {
                    Text(strings.monthlyBudget, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                      if (p.budget.hasBudgetSet) MoneyMath.formatCurrency(p.budget.budgetMinor, CurrencyCode.SAR, lang) else "—",
                      style = MaterialTheme.typography.titleSmall,
                      fontFamily = numFont,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.totalSpent, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                      MoneyMath.formatCurrency(p.expenseMinor, CurrencyCode.SAR, lang),
                      style = MaterialTheme.typography.titleSmall,
                      fontFamily = numFont,
                      fontWeight = FontWeight.Bold,
                      color = colors.expense,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      if (p.budget.isOverBudget) strings.overBudget else strings.remainingBudget,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      if (p.budget.hasBudgetSet) MoneyMath.formatCurrency(p.budget.remainingMinor, CurrencyCode.SAR, lang) else "—",
                      style = MaterialTheme.typography.titleSmall,
                      fontFamily = numFont,
                      fontWeight = FontWeight.Bold,
                      color = if (p.budget.isOverBudget) colors.expense else colors.income,
                    )
                  }
                }

                if (p.budget.hasBudgetSet) {
                  LinearProgressIndicator(
                    progress = { p.budget.utilizationFraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                    color = if (p.budget.isOverBudget) colors.expense else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                  )
                }
              }
            }
          }

          // 3. PERSONAL EXPENSES SUMMARY CARD
          item {
            Card(
              onClick = { onSubTabChange(1) },
              modifier = Modifier.fillMaxWidth().testTag("personal_expenses_overview_card"),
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
                  Column {
                    Text(strings.expenses, style = MaterialTheme.typography.titleMedium)
                    Text(
                      MoneyMath.formatCurrency(p.expenseMinor, CurrencyCode.SAR, lang),
                      style = MaterialTheme.typography.titleLarge,
                      fontFamily = numFont,
                      fontWeight = FontWeight.Bold,
                      color = colors.expense,
                    )
                  }
                  OutlinedButton(
                    onClick = { onAddTransaction(TransactionType.EXPENSE) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("personal_add_expense_btn"),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.newExpense)
                  }
                }
                if (p.expenseBreakdowns.isNotEmpty()) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  p.expenseBreakdowns.take(4).forEach { cat ->
                    OverviewLine(
                      label = if (lang == AppLanguage.BN) cat.nameBn else cat.nameEn,
                      value = MoneyMath.formatCurrency(cat.totalMinor, CurrencyCode.SAR, lang),
                      color = Color(cat.colorHex),
                      language = lang,
                    )
                  }
                }
              }
            }
          }

          // 4. SAVINGS CARD (Separate from Expenses and Income)
          item {
            Card(
              onClick = { onSubTabChange(2) },
              modifier = Modifier.fillMaxWidth().testTag("personal_savings_overview_card"),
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
                  Column(modifier = Modifier.weight(1f)) {
                    Text(strings.savings, style = MaterialTheme.typography.titleMedium)
                    Text(
                      strings.savingsNoDoubleCountNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  OutlinedButton(
                    onClick = onAddSavings,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("personal_overview_add_savings_btn"),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.add)
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OverviewLine(strings.totalSavingsBalance, MoneyMath.formatCurrency(p.savings.cumulativeBalanceMinor, CurrencyCode.SAR, lang), colors.savings, lang, bold = true)
                OverviewLine(strings.savingsDeposit, MoneyMath.formatCurrency(p.savings.periodDepositsMinor, CurrencyCode.SAR, lang), colors.income, lang)
                OverviewLine(strings.savingsWithdrawal, MoneyMath.formatCurrency(p.savings.periodWithdrawalsMinor, CurrencyCode.SAR, lang), colors.expense, lang)
              }
            }
          }

          // 5. DEBTS & RECEIVABLES CARD
          item {
            Card(
              onClick = { onSubTabChange(3) },
              modifier = Modifier.fillMaxWidth().testTag("personal_debts_overview_card"),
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
                  Column(modifier = Modifier.weight(1f)) {
                    Text(strings.debtsAndReceivables, style = MaterialTheme.typography.titleMedium)
                    Text(
                      strings.debtSeparateNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  OutlinedButton(
                    onClick = onAddDebt,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.add)
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OverviewLine(
                  "${strings.owedToMe} (${strings.remainingAmount})",
                  MoneyMath.formatCurrency(p.debts.receivableRemainingMinor, CurrencyCode.SAR, lang),
                  colors.income,
                  lang,
                  bold = true,
                )
                OverviewLine(
                  "${strings.owedByMe} (${strings.remainingAmount})",
                  MoneyMath.formatCurrency(p.debts.payableRemainingMinor, CurrencyCode.SAR, lang),
                  colors.expense,
                  lang,
                  bold = true,
                )
              }
            }
          }
        }

        1 -> {
          // --- EXPENSES & MANUAL INCOME LEDGER ---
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

          item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FilterChip(
                  selected = state.personalFilter.typeFilter == TransactionType.EXPENSE,
                  onClick = {
                    onTypeFilterChange(
                      if (state.personalFilter.typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                    )
                  },
                  label = { Text(strings.newExpense) },
                )
                FilterChip(
                  selected = state.personalFilter.typeFilter == TransactionType.INCOME,
                  onClick = {
                    onTypeFilterChange(
                      if (state.personalFilter.typeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                    )
                  },
                  label = { Text(strings.newOtherIncome) },
                )
                FilterChip(
                  selected = state.personalFilter.exactDateFilter != null,
                  onClick = { showDateFilterDialog = true },
                  leadingIcon = {
                    Icon(HisabIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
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
                    state.personalFilter.categoryIdFilter != null ||
                    state.personalFilter.exactDateFilter != null
                ) {
                  TextButton(onClick = onClearFilters) { Text(strings.clearFilters) }
                }
              }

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
                icon = HisabIcons.WalletFilled,
                title = strings.noDataTitle,
                subtitle = strings.emptyTransactionsHint,
                actionLabel = strings.newTransaction,
                onAction = { onAddTransaction(TransactionType.EXPENSE) },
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

        2 -> {
          // --- DEDICATED SAVINGS MODULE ---
          item {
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
                  Column {
                    Text(strings.totalSavingsBalance, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                      MoneyMath.formatCurrency(p.savings.cumulativeBalanceMinor, CurrencyCode.SAR, lang),
                      style = MaterialTheme.typography.headlineSmall,
                      fontFamily = numFont,
                      fontWeight = FontWeight.Bold,
                      color = colors.savings,
                    )
                  }
                  Button(
                    onClick = onAddSavings,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_savings_button"),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.add)
                  }
                }
                Text(
                  strings.savingsNoDoubleCountNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Column {
                    Text(strings.savingsDeposit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyMath.formatCurrency(p.savings.periodDepositsMinor, CurrencyCode.SAR, lang), style = MaterialTheme.typography.bodyMedium, fontFamily = numFont, color = colors.income)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.savingsWithdrawal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyMath.formatCurrency(p.savings.periodWithdrawalsMinor, CurrencyCode.SAR, lang), style = MaterialTheme.typography.bodyMedium, fontFamily = numFont, color = colors.expense)
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(strings.savingsNetMonth, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyMath.formatCurrency(p.savings.periodNetMinor, CurrencyCode.SAR, lang, showPositiveSign = true), style = MaterialTheme.typography.bodyMedium, fontFamily = numFont, fontWeight = FontWeight.Bold, color = colors.savings)
                  }
                }
              }
            }
          }

          if (state.allSavingsRecords.isEmpty()) {
            item {
              EmptyStateCard(
                icon = HisabIcons.Savings,
                title = strings.savings,
                subtitle = strings.emptySavingsHint,
                actionLabel = strings.newSavings,
                onAction = onAddSavings,
              )
            }
          } else {
            items(state.allSavingsRecords, key = { it.id }) { rec ->
              SavingsRecordCard(
                record = rec,
                language = lang,
                onEdit = { onEditSavings(rec) },
                onDelete = { pendingDeleteSavingsId = rec.id },
              )
            }
          }
        }

        3 -> {
          // --- DEBTS & RECEIVABLES MODULE ---
          item {
            DebtSummaryCard(
              state = state,
              language = lang,
              onAddDebt = onAddDebt,
            )
          }

          if (state.debtRecords.isEmpty()) {
            item {
              EmptyStateCard(
                icon = HisabIcons.Handshake,
                title = strings.debtsAndReceivables,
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
                onRecordPayment = { onRecordDebtPayment(debt) },
                onToggleSettled = { onToggleDebtSettled(debt.id) },
                onEdit = { onEditDebt(debt) },
                onDelete = { pendingDeleteDebtId = debt.id },
              )
            }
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
    ConfirmDeleteDialog(
      onDismiss = { pendingDeleteTxId = null },
      onConfirm = {
        onDeleteTransaction(pendingDeleteTxId!!)
        pendingDeleteTxId = null
      },
    )
  }

  if (pendingDeleteSavingsId != null) {
    ConfirmDeleteDialog(
      onDismiss = { pendingDeleteSavingsId = null },
      onConfirm = {
        onDeleteSavings(pendingDeleteSavingsId!!)
        pendingDeleteSavingsId = null
      },
    )
  }

  if (pendingDeleteDebtId != null) {
    ConfirmDeleteDialog(
      onDismiss = { pendingDeleteDebtId = null },
      onConfirm = {
        onDeleteDebt(pendingDeleteDebtId!!)
        pendingDeleteDebtId = null
      },
    )
  }
}

@Composable
private fun ConfirmDeleteDialog(
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val strings = LocalStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.deleteConfirmTitle) },
    text = { Text(strings.deleteTransactionConfirm) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      ) {
        Text(strings.delete)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@Composable
private fun OverviewLine(
  label: String,
  value: String,
  color: Color,
  language: AppLanguage,
  bold: Boolean = false,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontFamily = numericFontFamily(language),
      fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
      color = color,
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
  val txType = TransactionType.fromKey(tx.type) ?: TransactionType.EXPENSE
  val amountColor = if (txType == TransactionType.INCOME) colors.income else colors.expense
  val prefix = if (txType == TransactionType.INCOME) "+" else "-"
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
        Text(
          text = "$catLabel • ${formatHisabDateDisplay(tx.dateIso, language)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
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
          text = "$prefix${MoneyMath.formatCurrency(tx.amountMinor, CurrencyCode.SAR, language)}",
          style = MaterialTheme.typography.titleSmall,
          fontFamily = numericFontFamily(language),
          fontWeight = FontWeight.Bold,
          color = amountColor,
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
          Icon(
            imageVector = HisabIcons.DeleteOutline,
            contentDescription = LocalStrings.current.delete,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SavingsRecordCard(
  record: SavingsRecordEntity,
  language: AppLanguage,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val isDeposit = SavingsDirection.fromKey(record.direction) != SavingsDirection.WITHDRAWAL
  val accent = if (isDeposit) colors.savings else colors.expense
  val prefix = if (isDeposit) "+" else "-"

  Card(
    onClick = onEdit,
    modifier = Modifier.fillMaxWidth().testTag("savings_card_${record.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CategoryIconBadge(iconKey = "savings", colorHex = if (isDeposit) 0xFF0F766EL else 0xFFB91C1CL)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(record.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          text = "${if (isDeposit) strings.savingsDeposit else strings.savingsWithdrawal} • ${formatHisabDateDisplay(record.dateIso, language)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (record.notes.isNotBlank()) {
          Text(
            record.notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "$prefix${MoneyMath.formatCurrency(record.amountMinor, CurrencyCode.SAR, language)}",
          style = MaterialTheme.typography.titleSmall,
          fontFamily = numericFontFamily(language),
          fontWeight = FontWeight.Bold,
          color = accent,
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
          Icon(HisabIcons.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun DebtSummaryCard(
  state: HisabUiState,
  language: AppLanguage,
  onAddDebt: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val d = state.personalMonthSummary.debts

  Card(
    modifier = Modifier.fillMaxWidth().testTag("debt_summary_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(strings.debtsAndReceivables, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            strings.debtSeparateNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = onAddDebt,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("add_debt_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(4.dp))
          Text(strings.add)
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Separate Receivable & Payable Summary Tiles
      DebtDirectionSummaryTile(
        title = strings.owedToMe,
        accentColor = colors.income,
        containerColor = colors.income.copy(alpha = 0.10f),
        totalMinor = d.receivableTotalMinor,
        paidMinor = d.receivablePaidMinor,
        remainingMinor = d.receivableRemainingMinor,
        language = language,
        testTagName = "debt_summary_receivable",
      )

      DebtDirectionSummaryTile(
        title = strings.owedByMe,
        accentColor = colors.expense,
        containerColor = colors.expense.copy(alpha = 0.10f),
        totalMinor = d.payableTotalMinor,
        paidMinor = d.payablePaidMinor,
        remainingMinor = d.payableRemainingMinor,
        language = language,
        testTagName = "debt_summary_payable",
      )
    }
  }
}

@Composable
private fun DebtDirectionSummaryTile(
  title: String,
  accentColor: Color,
  containerColor: Color,
  totalMinor: Long,
  paidMinor: Long,
  remainingMinor: Long,
  language: AppLanguage,
  testTagName: String,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)

  Surface(
    modifier = Modifier.fillMaxWidth().testTag(testTagName),
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DebtMetricBox(
          label = strings.totalAmount,
          value = MoneyMath.formatCurrency(totalMinor, CurrencyCode.SAR, language),
          valueColor = MaterialTheme.colorScheme.onSurface,
          numFont = numFont,
          modifier = Modifier.weight(1f),
        )
        DebtMetricBox(
          label = strings.paidAmount,
          value = MoneyMath.formatCurrency(paidMinor, CurrencyCode.SAR, language),
          valueColor = colors.income,
          numFont = numFont,
          modifier = Modifier.weight(1f),
        )
        DebtMetricBox(
          label = strings.remainingAmount,
          value = MoneyMath.formatCurrency(remainingMinor, CurrencyCode.SAR, language),
          valueColor = accentColor,
          numFont = numFont,
          bold = true,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun DebtMetricBox(
  label: String,
  value: String,
  valueColor: Color,
  numFont: androidx.compose.ui.text.font.FontFamily,
  modifier: Modifier = Modifier,
  bold: Boolean = false,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        fontFamily = numFont,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DebtRecordCard(
  debt: DebtRecordEntity,
  language: AppLanguage,
  onRecordPayment: () -> Unit,
  onToggleSettled: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val numFont = numericFontFamily(language)
  val dir = DebtDirection.fromKey(debt.direction) ?: DebtDirection.OWED_TO_ME
  val accentColor = if (dir == DebtDirection.OWED_TO_ME) colors.income else colors.expense
  val badgeContainer = accentColor.copy(alpha = 0.14f)
  val paid = debt.effectivePaidMinor
  val remaining = debt.remainingMinor
  val progress = if (debt.amountMinor <= 0L) 1f else (paid.toFloat() / debt.amountMinor.toFloat()).coerceIn(0f, 1f)
  val progressPct = MoneyMath.localizeDigits("${(progress * 100f).toInt()}%", language)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("debt_card_${debt.id}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (debt.isSettled) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      // 1. Header: Settled toggle + Person Name + Direction badge & Dates
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(
          onClick = onToggleSettled,
          modifier = Modifier.size(48.dp).testTag("debt_toggle_${debt.id}"),
        ) {
          Icon(
            imageVector = if (debt.isSettled) Icons.Default.CheckCircle else HisabIcons.RadioButtonUnchecked,
            contentDescription = strings.markSettled,
            tint = if (debt.isSettled) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = debt.personName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (debt.isSettled) TextDecoration.LineThrough else TextDecoration.None,
          )
          val dateText = buildString {
            append(formatHisabDateDisplay(debt.dateIso, language))
            if (!debt.dueDateIso.isNullOrBlank()) {
              append(" → ")
              append(formatHisabDateDisplay(debt.dueDateIso, language))
            }
          }
          Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = badgeContainer,
        ) {
          Text(
            text = if (dir == DebtDirection.OWED_TO_ME) strings.owedToMe else strings.owedByMe,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      // 2. Clear 3-Column Metric Grid (No overlapping Total / Paid / Remaining)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(strings.totalAmount, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
              MoneyMath.formatCurrency(debt.amountMinor, CurrencyCode.SAR, language),
              style = MaterialTheme.typography.labelLarge,
              fontFamily = numFont,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = colors.income.copy(alpha = 0.10f),
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(strings.paidAmount, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
              MoneyMath.formatCurrency(paid, CurrencyCode.SAR, language),
              style = MaterialTheme.typography.labelLarge,
              fontFamily = numFont,
              fontWeight = FontWeight.SemiBold,
              color = colors.income,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = accentColor.copy(alpha = 0.12f),
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(strings.remainingAmount, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
              MoneyMath.formatCurrency(remaining, CurrencyCode.SAR, language),
              style = MaterialTheme.typography.labelLarge,
              fontFamily = numFont,
              fontWeight = FontWeight.Bold,
              color = accentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // 3. Payment Progress Bar with Percentage Label & Generous Spacing
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.paymentProgress,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = progressPct,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numFont,
            fontWeight = FontWeight.Bold,
            color = accentColor,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
          color = accentColor,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
      }

      if (debt.notes.isNotBlank()) {
        Text(
          text = debt.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 4. Dedicated Aligned Action Footer (Edit, Delete, and Payment — zero overlap with FAB)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = onEdit,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("debt_edit_btn_${debt.id}"),
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(strings.edit, style = MaterialTheme.typography.labelMedium)
          }
          TextButton(
            onClick = onDelete,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("debt_delete_btn_${debt.id}"),
          ) {
            Icon(HisabIcons.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(strings.delete, style = MaterialTheme.typography.labelMedium)
          }
        }

        if (!debt.isSettled && remaining > 0L) {
          Button(
            onClick = onRecordPayment,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("debt_pay_btn_${debt.id}"),
          ) {
            Text(strings.recordPayment, style = MaterialTheme.typography.labelMedium, maxLines = 1)
          }
        } else {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.income.copy(alpha = 0.14f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.income,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.settled,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.income,
              )
            }
          }
        }
      }
    }
  }
}
