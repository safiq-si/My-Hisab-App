package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.TransactionType
import com.example.ui.components.CurrencySelectorRow
import com.example.ui.components.HisabDatePickerDialog
import com.example.ui.components.formatHisabDateDisplay
import com.example.ui.i18n.LocalStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalTransactionDialog(
  existing: PersonalTransactionEntity?,
  categories: List<CategoryEntity>,
  defaultCurrency: CurrencyCode,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onAddCustomCategory: () -> Unit,
  onSave: (
    id: String?,
    date: HisabDate,
    title: String,
    amountMinor: Long,
    currency: CurrencyCode,
    type: TransactionType,
    categoryId: String,
    notes: String,
  ) -> Unit,
) {
  val strings = LocalStrings.current
  var selectedType by remember {
    mutableStateOf(TransactionType.fromKey(existing?.type) ?: TransactionType.EXPENSE)
  }
  var selectedCurrency by remember {
    mutableStateOf(CurrencyCode.fromCode(existing?.currency) ?: defaultCurrency)
  }
  var selectedDate by remember {
    mutableStateOf(HisabDate.parseIsoOrNull(existing?.dateIso) ?: HisabDate.today())
  }
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var amountText by remember {
    mutableStateOf(existing?.let { MoneyMath.formatMinorForInput(it.amountMinor) } ?: "")
  }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var showDatePicker by remember { mutableStateOf(false) }

  val filteredCategories =
    remember(categories, selectedType) {
      val matching =
        categories.filter { cat ->
          cat.type == "BOTH" || cat.type.equals(selectedType.key, ignoreCase = true)
        }
      matching.ifEmpty { categories }
    }

  var selectedCategoryId by remember(existing, filteredCategories) {
    val initial =
      existing?.categoryId?.takeIf { id -> categories.any { it.id == id } }
        ?: filteredCategories.firstOrNull()?.id
        ?: "cat_food"
    mutableStateOf(initial)
  }

  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (existing == null) strings.newTransaction else strings.editTransaction,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Type selector: Income / Expense / Savings
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            TransactionType.EXPENSE to strings.expenses,
            TransactionType.INCOME to strings.income,
            TransactionType.SAVINGS to strings.savings,
          ).forEach { (type, label) ->
            FilterChip(
              selected = selectedType == type,
              onClick = {
                selectedType = type
                val match =
                  categories.firstOrNull {
                    it.type.equals(type.key, ignoreCase = true) || it.type == "BOTH"
                  }
                if (match != null) selectedCategoryId = match.id
              },
              label = { Text(label, maxLines = 1) },
              modifier = Modifier.weight(1f).testTag("tx_type_${type.key.lowercase()}"),
            )
          }
        }

        CurrencySelectorRow(
          selected = selectedCurrency,
          language = language,
          onSelect = { selectedCurrency = it },
        )

        // Date button
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tx_date_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(8.dp))
          Text("${strings.date}: ${formatHisabDateDisplay(selectedDate.toIso(), language)}")
        }

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            errorText = null
          },
          label = { Text(strings.title) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("tx_title_input"),
        )

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it
            errorText = null
          },
          label = { Text("${strings.amount} (${selectedCurrency.code})") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
        )

        // Category chips
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.category, style = MaterialTheme.typography.labelLarge)
          TextButton(onClick = onAddCustomCategory) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(strings.addCustomCategory)
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          filteredCategories.forEach { cat ->
            val label = if (language == AppLanguage.BN) cat.nameBn else cat.nameEn
            FilterChip(
              selected = selectedCategoryId == cat.id,
              onClick = { selectedCategoryId = cat.id },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(strings.notesOptional) },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("tx_notes_input"),
        )

        if (errorText != null) {
          Text(
            text = errorText!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanTitle = title.trim()
          val parsedMinor = MoneyMath.parseToMinorUnits(amountText)
          when {
            cleanTitle.isEmpty() -> errorText = strings.validationTitleError
            parsedMinor == null || parsedMinor <= 0L -> errorText = strings.validationAmountError
            else ->
              onSave(
                existing?.id,
                selectedDate,
                cleanTitle,
                parsedMinor,
                selectedCurrency,
                selectedType,
                selectedCategoryId,
                notes,
              )
          }
        },
        modifier = Modifier.testTag("tx_save_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )

  if (showDatePicker) {
    HisabDatePickerDialog(
      initialDate = selectedDate,
      onDismiss = { showDatePicker = false },
      onDateSelected = {
        selectedDate = it
        showDatePicker = false
      },
    )
  }
}

@Composable
fun DebtDialog(
  existing: DebtRecordEntity?,
  defaultCurrency: CurrencyCode,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (
    id: String?,
    personName: String,
    direction: DebtDirection,
    amountMinor: Long,
    currency: CurrencyCode,
    date: HisabDate,
    dueDate: HisabDate?,
    isSettled: Boolean,
    notes: String,
  ) -> Unit,
) {
  val strings = LocalStrings.current
  var personName by remember { mutableStateOf(existing?.personName ?: "") }
  var direction by remember {
    mutableStateOf(DebtDirection.fromKey(existing?.direction) ?: DebtDirection.OWED_TO_ME)
  }
  var currency by remember {
    mutableStateOf(CurrencyCode.fromCode(existing?.currency) ?: defaultCurrency)
  }
  var amountText by remember {
    mutableStateOf(existing?.let { MoneyMath.formatMinorForInput(it.amountMinor) } ?: "")
  }
  var date by remember {
    mutableStateOf(HisabDate.parseIsoOrNull(existing?.dateIso) ?: HisabDate.today())
  }
  var dueDate by remember { mutableStateOf(HisabDate.parseIsoOrNull(existing?.dueDateIso)) }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var showDatePicker by remember { mutableStateOf(false) }
  var showDueDatePicker by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (existing == null) strings.newDebt else strings.editDebt)
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = direction == DebtDirection.OWED_TO_ME,
            onClick = { direction = DebtDirection.OWED_TO_ME },
            label = { Text(strings.owedToMe) },
            modifier = Modifier.weight(1f),
          )
          FilterChip(
            selected = direction == DebtDirection.OWED_BY_ME,
            onClick = { direction = DebtDirection.OWED_BY_ME },
            label = { Text(strings.owedByMe) },
            modifier = Modifier.weight(1f),
          )
        }

        CurrencySelectorRow(selected = currency, language = language, onSelect = { currency = it })

        OutlinedTextField(
          value = personName,
          onValueChange = {
            personName = it
            errorText = null
          },
          label = { Text(strings.personName) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("debt_person_input"),
        )

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it
            errorText = null
          },
          label = { Text("${strings.amount} (${currency.code})") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("debt_amount_input"),
        )

        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(8.dp))
          Text("${strings.date}: ${formatHisabDateDisplay(date.toIso(), language)}")
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = { showDueDatePicker = true },
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text(
              dueDate?.let { "${strings.dueDateOptional}: ${formatHisabDateDisplay(it.toIso(), language)}" }
                ?: strings.dueDateOptional
            )
          }
          if (dueDate != null) {
            TextButton(onClick = { dueDate = null }) { Text(strings.clearFilters) }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(strings.notesOptional) },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        if (errorText != null) {
          Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanPerson = personName.trim()
          val parsedMinor = MoneyMath.parseToMinorUnits(amountText)
          when {
            cleanPerson.isEmpty() -> errorText = strings.validationTitleError
            parsedMinor == null || parsedMinor <= 0L -> errorText = strings.validationAmountError
            else ->
              onSave(
                existing?.id,
                cleanPerson,
                direction,
                parsedMinor,
                currency,
                date,
                dueDate,
                existing?.isSettled ?: false,
                notes,
              )
          }
        },
        modifier = Modifier.testTag("debt_save_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )

  if (showDatePicker) {
    HisabDatePickerDialog(
      initialDate = date,
      onDismiss = { showDatePicker = false },
      onDateSelected = {
        date = it
        showDatePicker = false
      },
    )
  }
  if (showDueDatePicker) {
    HisabDatePickerDialog(
      initialDate = dueDate ?: date,
      onDismiss = { showDueDatePicker = false },
      onDateSelected = {
        dueDate = it
        showDueDatePicker = false
      },
    )
  }
}

@Composable
fun CustomCategoryDialog(
  onDismiss: () -> Unit,
  onSave: (nameEn: String, nameBn: String, type: String, colorHex: Long) -> Unit,
) {
  val strings = LocalStrings.current
  var nameEn by remember { mutableStateOf("") }
  var nameBn by remember { mutableStateOf("") }
  var selectedType by remember { mutableStateOf("EXPENSE") }
  val palette =
    listOf(
      0xFF0E7490L,
      0xFF15803DL,
      0xFFD97706L,
      0xFF9333EAL,
      0xFFDC2626L,
      0xFF2563EBL,
      0xFF0F766EL,
    )
  var selectedColor by remember { mutableLongStateOf(palette.first()) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.addCustomCategory) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = nameEn,
          onValueChange = {
            nameEn = it
            errorText = null
          },
          label = { Text(strings.categoryNameEn) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_cat_en_input"),
        )
        OutlinedTextField(
          value = nameBn,
          onValueChange = { nameBn = it },
          label = { Text(strings.categoryNameBn) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_cat_bn_input"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            "EXPENSE" to strings.expenses,
            "INCOME" to strings.income,
            "SAVINGS" to strings.savings,
          ).forEach { (typeKey, label) ->
            FilterChip(
              selected = selectedType == typeKey,
              onClick = { selectedType = typeKey },
              label = { Text(label) },
              modifier = Modifier.weight(1f),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          palette.forEach { hex ->
            val isSelected = selectedColor == hex
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color(hex))
                  .border(
                    width = if (isSelected) 3.dp else 0.dp,
                    color = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape,
                  )
                  .clickable { selectedColor = hex },
              contentAlignment = Alignment.Center,
            ) {
              if (isSelected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
        if (errorText != null) {
          Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (nameEn.trim().isEmpty()) {
            errorText = strings.validationTitleError
          } else {
            onSave(nameEn.trim(), nameBn.trim().ifEmpty { nameEn.trim() }, selectedType, selectedColor)
          }
        },
        modifier = Modifier.testTag("custom_cat_save_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}
