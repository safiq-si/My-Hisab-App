package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrencyCode
import com.example.domain.model.HisabDate
import com.example.domain.model.MoneyMath
import com.example.domain.model.SaveWorkEntryResult
import com.example.domain.model.WorkStatus
import com.example.ui.components.HisabDatePickerDialog
import com.example.ui.components.HisabIcons
import com.example.ui.components.SarPillBadge
import com.example.ui.components.formatHisabDateDisplay
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalHisabColors
import com.example.ui.theme.numericFontFamily

@Composable
fun WorkEntryDialog(
  existing: WorkEntryEntity?,
  allWorkEntries: List<WorkEntryEntity>,
  weeklyOffDay: Int,
  benefitsRateBps: Int,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (
    id: String?,
    date: HisabDate,
    amountMinor: Long,
    customerCount: Int,
    workStatus: WorkStatus,
    notes: String,
    onResult: (SaveWorkEntryResult) -> Unit,
  ) -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalHisabColors.current
  val initialDate = remember(existing) { HisabDate.parseIsoOrNull(existing?.dateIso) ?: HisabDate.today() }

  var selectedDate by remember { mutableStateOf(initialDate) }
  var isOffDay by remember {
    mutableStateOf(
      if (existing != null) {
        WorkStatus.fromKey(existing.workStatus) == WorkStatus.OFF_DAY
      } else {
        initialDate.dayOfWeekIso() == weeklyOffDay
      }
    )
  }
  var amountText by remember {
    mutableStateOf(
      if (existing != null && existing.amountMinor > 0L) MoneyMath.formatMinorForInput(existing.amountMinor)
      else ""
    )
  }
  var customerText by remember {
    mutableStateOf(
      if (existing != null && existing.customerCount > 0) existing.customerCount.toString()
      else ""
    )
  }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var showDatePicker by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val dayOfWeek = selectedDate.dayOfWeekIso()
  val weekdayLabel =
    if (language == AppLanguage.BN) AccountingCalculator.dayNameBn(dayOfWeek)
    else AccountingCalculator.dayNameEn(dayOfWeek)
  val isConfiguredWeeklyOff = dayOfWeek == weeklyOffDay

  // Live duplicate check for the same date (SAR-only work ledger)
  val hasDuplicateConflict =
    remember(selectedDate, allWorkEntries, existing) {
      val dateIso = selectedDate.toIso()
      allWorkEntries.any { it.dateIso == dateIso && it.id != existing?.id }
    }

  val previewMinor = if (isOffDay) 0L else (MoneyMath.parseToMinorUnits(amountText) ?: 0L)
  val previewBenefits =
    if (isOffDay) 0L else MoneyMath.calculateBenefitsMinor(previewMinor, benefitsRateBps)
  val rateLabel = MoneyMath.formatBpsAsPercent(benefitsRateBps, language)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existing == null) strings.newWorkEntry else strings.editWorkEntry,
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.weight(1f),
        )
        SarPillBadge(language)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Auto-selected Date + Auto-calculated Weekday
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("work_date_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(HisabIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(8.dp))
          Text(
            "${formatHisabDateDisplay(selectedDate.toIso(), language)} • $weekdayLabel",
            fontWeight = FontWeight.SemiBold,
          )
        }

        if (hasDuplicateConflict) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("work_duplicate_warning"),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = strings.duplicateWorkError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        } else {
          Text(
            text = strings.oneEntryPerDateHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Off Day Toggle
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (isOffDay) colors.offDaySurface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.markAsOffDay, style = MaterialTheme.typography.titleSmall)
              Text(
                text = if (isConfiguredWeeklyOff) strings.offDayAutoNote else strings.offDayBenefitsNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = isOffDay,
              onCheckedChange = { checked ->
                isOffDay = checked
                errorText = null
              },
              modifier = Modifier.testTag("work_off_day_switch"),
            )
          }
        }

        if (!isOffDay) {
          OutlinedTextField(
            value = amountText,
            onValueChange = {
              amountText = it
              errorText = null
            },
            label = { Text(strings.amount) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("work_amount_input"),
          )

          OutlinedTextField(
            value = customerText,
            onValueChange = {
              customerText = it
              errorText = null
            },
            label = { Text(strings.customerCount) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("work_customers_input"),
          )

          // Live Benefits Preview Banner (clearly showing calculation basis & not deducted from work amount)
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Default.Info,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "${strings.estimatedBenefits} ($rateLabel)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
              Text(
                text = MoneyMath.formatCurrency(previewBenefits, CurrencyCode.SAR, language),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = numericFontFamily(language),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            Text(
              text =
                "$rateLabel × ${MoneyMath.formatCurrency(previewMinor, CurrencyCode.SAR, language)} = " +
                  "${MoneyMath.formatCurrency(previewBenefits, CurrencyCode.SAR, language)} • ${strings.benefitsNotDeductedNote}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(strings.notesOptional) },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("work_notes_input"),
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
        enabled = !hasDuplicateConflict,
        onClick = {
          val parsedAmount =
            if (isOffDay) 0L
            else if (amountText.isBlank()) 0L
            else MoneyMath.parseToMinorUnits(amountText)
          val parsedCustomers =
            if (isOffDay) 0
            else if (customerText.isBlank()) 0
            else MoneyMath.normalizeDigits(customerText).trim().toIntOrNull()

          when {
            parsedAmount == null || parsedAmount < 0L -> errorText = strings.validationAmountError
            parsedCustomers == null || parsedCustomers < 0 -> errorText = strings.validationCustomersError
            else ->
              onSave(
                existing?.id,
                selectedDate,
                parsedAmount,
                parsedCustomers,
                if (isOffDay) WorkStatus.OFF_DAY else WorkStatus.WORKING_DAY,
                notes,
              ) { result ->
                when (result) {
                  is SaveWorkEntryResult.Success -> onDismiss()
                  is SaveWorkEntryResult.DuplicateDate -> errorText = strings.duplicateWorkError
                  is SaveWorkEntryResult.ValidationError -> errorText = strings.validationAmountError
                }
              }
          }
        },
        modifier = Modifier.testTag("work_save_button"),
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
      onDateSelected = { picked ->
        selectedDate = picked
        if (existing == null) {
          isOffDay = picked.dayOfWeekIso() == weeklyOffDay
        }
        errorText = null
        showDatePicker = false
      },
    )
  }
}
