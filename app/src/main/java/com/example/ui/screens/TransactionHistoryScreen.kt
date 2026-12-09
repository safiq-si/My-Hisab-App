package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.RecentActivityItem
import com.example.ui.components.HisabIcons
import com.example.ui.components.MonthYearSelectorBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.viewmodel.HisabUiState

/**
 * Complete Transaction History screen opened from Dashboard Recent Transactions "View All".
 * Combines actual Personal Accounting and Work Accounting records with search and filters.
 */
@Composable
fun TransactionHistoryScreen(
  state: HisabUiState,
  onBack: () -> Unit,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  onOpenRecentItem: (RecentActivityItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val strings = LocalStrings.current
  val lang = state.language

  // 0 = All Time, 1 = Selected Month
  var scopeTab by rememberSaveable { mutableIntStateOf(0) }
  // 0 = All, 1 = Personal, 2 = Work
  var sourceFilter by rememberSaveable { mutableIntStateOf(0) }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  val baseList = if (scopeTab == 0) state.allRecentActivities else state.monthRecentActivities

  val filteredItems =
    remember(baseList, sourceFilter, searchQuery) {
      val q = searchQuery.trim().lowercase()
      baseList.filter { item ->
        val matchesSource =
          when (sourceFilter) {
            1 -> item is RecentActivityItem.PersonalEntry
            2 -> item is RecentActivityItem.WorkRecord
            else -> true
          }
        val matchesQuery =
          if (q.isEmpty()) {
            true
          } else {
            when (item) {
              is RecentActivityItem.PersonalEntry ->
                item.title.lowercase().contains(q) ||
                  item.categoryNameEn.lowercase().contains(q) ||
                  item.categoryNameBn.contains(searchQuery.trim()) ||
                  item.notes.lowercase().contains(q) ||
                  item.dateIso.contains(q)
              is RecentActivityItem.WorkRecord ->
                item.dateIso.contains(q) ||
                  item.notes.lowercase().contains(q) ||
                  item.workStatus.key.lowercase().contains(q)
            }
          }
        matchesSource && matchesQuery
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).testTag("history_lazy_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Scope Switcher: All Time vs Selected Month
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val labels = listOf(strings.allTimeFilter, strings.selectedMonthFilter)
          labels.forEachIndexed { idx, label ->
            SegmentedButton(
              selected = scopeTab == idx,
              onClick = { scopeTab = idx },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size),
              modifier = Modifier.testTag("history_scope_$idx"),
            ) {
              Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      if (scopeTab == 1) {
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
      }

      // Search Input
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text(strings.searchHint) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Default.Close, contentDescription = strings.clearFilters)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
        )
      }

      // Source Filter Chips: All | Personal | Work
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            0 to strings.all,
            1 to strings.personalTag,
            2 to strings.workTag,
          ).forEach { (idx, label) ->
            FilterChip(
              selected = sourceFilter == idx,
              onClick = { sourceFilter = idx },
              label = { Text(label) },
              modifier = Modifier.testTag("history_filter_$idx"),
            )
          }
        }
      }

      if (filteredItems.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("history_empty_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = HisabIcons.WalletOutlined,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(30.dp),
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
        items(filteredItems, key = { it.key }) { item ->
          RecentActivityCard(
            item = item,
            language = lang,
            onClick = { onOpenRecentItem(item) },
          )
        }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}
