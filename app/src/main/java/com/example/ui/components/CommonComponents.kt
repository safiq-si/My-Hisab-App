package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily
import java.util.Calendar
import java.util.TimeZone

@Composable
fun MonthYearSelectorBar(
  year: Int,
  month: Int,
  language: AppLanguage,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSelectMonthYear: (Int, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  var showPicker by remember { mutableStateOf(false) }

  val monthLabel =
    if (language == AppLanguage.BN) {
      "${AccountingCalculator.monthNameBn(month)} ${MoneyMath.localizeDigits(year.toString(), language)}"
    } else {
      "${AccountingCalculator.monthNameEn(month)} $year"
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onPrevious,
        modifier = Modifier.testTag("month_prev_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
          contentDescription = "Previous month",
        )
      }

      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(12.dp))
            .clickable { showPicker = true }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("month_year_picker_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.CalendarMonth,
          contentDescription = strings.selectMonthYear,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = monthLabel,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      IconButton(
        onClick = onNext,
        modifier = Modifier.testTag("month_next_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = "Next month",
        )
      }
    }
  }

  if (showPicker) {
    MonthYearPickerDialog(
      initialYear = year,
      initialMonth = month,
      language = language,
      onDismiss = { showPicker = false },
      onConfirm = { y, m ->
        onSelectMonthYear(y, m)
        showPicker = false
      },
    )
  }
}

@Composable
fun MonthYearPickerDialog(
  initialYear: Int,
  initialMonth: Int,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onConfirm: (Int, Int) -> Unit,
) {
  val strings = LocalStrings.current
  var pickedYear by remember { mutableIntStateOf(initialYear) }
  var pickedMonth by remember { mutableIntStateOf(initialMonth) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.selectMonthYear, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(onClick = { pickedYear = (pickedYear - 1).coerceAtLeast(1990) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous year")
          }
          Text(
            text = MoneyMath.localizeDigits(pickedYear.toString(), language),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = numericFontFamily(language),
          )
          IconButton(onClick = { pickedYear = (pickedYear + 1).coerceAtMost(2100) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year")
          }
        }

        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          modifier = Modifier.height(216.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items((1..12).toList()) { m ->
            val selected = m == pickedMonth
            val label =
              if (language == AppLanguage.BN) {
                AccountingCalculator.monthNameBn(m)
              } else {
                AccountingCalculator.monthNameEn(m).take(3)
              }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier =
                Modifier.height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { pickedMonth = m },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelLarge,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(pickedYear, pickedMonth) }) {
        Text(strings.confirm)
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(
          onClick = {
            val today = HisabDate.today()
            onConfirm(today.year, today.month)
          }
        ) {
          Text(strings.today)
        }
        TextButton(onClick = onDismiss) {
          Text(strings.cancel)
        }
      }
    },
  )
}

@Composable
fun CurrencyPillBadge(
  currency: CurrencyCode,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHisabColors.current
  val bg = if (currency == CurrencyCode.SAR) colors.sarContainer else colors.bdtContainer
  val fg = if (currency == CurrencyCode.SAR) colors.sarAccent else colors.bdtAccent
  val label =
    if (language == AppLanguage.BN) {
      if (currency == CurrencyCode.SAR) "SAR • রিয়াল" else "BDT • টাকা"
    } else {
      currency.code
    }

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(999.dp))
        .background(bg)
        .padding(horizontal = 10.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      maxLines = 1,
    )
  }
}

@Composable
fun CurrencySelectorRow(
  selected: CurrencyCode,
  language: AppLanguage,
  onSelect: (CurrencyCode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHisabColors.current
  val strings = LocalStrings.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    CurrencyCode.entries.forEach { code ->
      val isSelected = code == selected
      val accent = if (code == CurrencyCode.SAR) colors.sarAccent else colors.bdtAccent
      val container = if (code == CurrencyCode.SAR) colors.sarContainer else colors.bdtContainer
      val label = if (code == CurrencyCode.SAR) strings.sarFull else strings.bdtFull
      Surface(
        modifier =
          Modifier.weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(
              width = if (isSelected) 2.dp else 1.dp,
              color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
              shape = RoundedCornerShape(12.dp),
            )
            .clickable { onSelect(code) }
            .testTag("currency_option_${code.code.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) container else MaterialTheme.colorScheme.surface,
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisabDatePickerDialog(
  initialDate: HisabDate,
  onDismiss: () -> Unit,
  onDateSelected: (HisabDate) -> Unit,
) {
  val strings = LocalStrings.current
  val initialMillis =
    remember(initialDate) {
      Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(initialDate.year, initialDate.month - 1, initialDate.day, 12, 0, 0)
      }.timeInMillis
    }
  val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      Button(
        onClick = {
          val millis = state.selectedDateMillis
          if (millis != null) {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
            onDateSelected(
              HisabDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
              )
            )
          } else {
            onDateSelected(initialDate)
          }
        }
      ) {
        Text(strings.confirm)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  ) {
    DatePicker(state = state)
  }
}

@Composable
fun CategoryIconBadge(
  iconKey: String,
  colorHex: Long,
  modifier: Modifier = Modifier,
) {
  val tint = Color(colorHex)
  Box(
    modifier =
      modifier
        .size(42.dp)
        .clip(CircleShape)
        .background(tint.copy(alpha = 0.14f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = categoryIconFor(iconKey),
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(21.dp),
    )
  }
}

fun categoryIconFor(iconKey: String): ImageVector =
  when (iconKey) {
    "restaurant" -> Icons.Default.Restaurant
    "home" -> Icons.Default.Home
    "directions_car" -> Icons.Default.DirectionsCar
    "shopping_bag" -> Icons.Default.ShoppingBag
    "receipt_long" -> Icons.Default.ReceiptLong
    "medical_services" -> Icons.Default.MedicalServices
    "savings" -> Icons.Default.Savings
    "payments" -> Icons.Default.Payments
    else -> Icons.Default.Label
  }

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
          onClick = onAction,
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

fun formatHisabDateDisplay(dateIso: String, language: AppLanguage): String {
  val d = HisabDate.parseIsoOrNull(dateIso) ?: return dateIso
  val monthShort =
    if (language == AppLanguage.BN) {
      AccountingCalculator.monthNameBn(d.month)
    } else {
      AccountingCalculator.monthNameEn(d.month).take(3)
    }
  val dayStr = MoneyMath.localizeDigits("%02d".format(d.day), language)
  val yearStr = MoneyMath.localizeDigits(d.year.toString(), language)
  return "$dayStr $monthShort $yearStr"
}
