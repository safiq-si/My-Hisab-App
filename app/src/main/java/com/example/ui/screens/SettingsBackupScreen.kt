package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.export.BackupValidationBundle
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.DuplicateStrategy
import com.example.domain.model.MoneyMath
import com.example.domain.model.ThemeMode
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.HisabIcons
import com.example.ui.components.SarPillBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.numericFontFamily
import com.example.ui.viewmodel.HisabUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBackupScreen(
  state: HisabUiState,
  onBack: () -> Unit,
  onUserNameChange: (String) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onWeeklyOffDayChange: (Int) -> Unit,
  onBenefitsRateChange: (Int) -> Unit,
  onAddCustomCategory: () -> Unit,
  onDeleteCustomCategory: (String) -> Unit,
  onExportJsonBackup: () -> Unit,
  onBackupToFolder: () -> Unit,
  onImportJsonBackup: () -> Unit,
  onExportMonthlyPdf: () -> Unit,
  onExportPersonalCsv: () -> Unit,
  onExportWorkCsv: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val strings = LocalStrings.current
  val lang = state.language

  var nameInput by remember(state.settings.userName) {
    mutableStateOf(state.settings.userName)
  }
  var rateInput by remember(state.settings.benefitsRateBps) {
    mutableStateOf(MoneyMath.formatBpsForInput(state.settings.benefitsRateBps))
  }
  var rateError by remember { mutableStateOf<String?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Offline Privacy Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.fillMaxWidth().testTag("settings_offline_badge"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = strings.privacyNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      // Your Name (Displayed on Dashboard Name Card when non-empty)
      item {
        SettingsCard(title = strings.yourNameSection) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = nameInput,
              onValueChange = { nameInput = it },
              placeholder = { Text(strings.yourNameHint) },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("settings_user_name_input"),
            )
            Button(
              onClick = { onUserNameChange(nameInput.trim()) },
              modifier = Modifier.height(52.dp).testTag("settings_user_name_save"),
            ) {
              Text(strings.updateName)
            }
          }
        }
      }

      // Language & Theme
      item {
        SettingsCard(title = strings.languageSection) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
              selected = lang == AppLanguage.BN,
              onClick = { onLanguageChange(AppLanguage.BN) },
              label = { Text("বাংলা (Bengali)") },
              modifier = Modifier.weight(1f).testTag("settings_lang_bn"),
            )
            FilterChip(
              selected = lang == AppLanguage.EN,
              onClick = { onLanguageChange(AppLanguage.EN) },
              label = { Text("English") },
              modifier = Modifier.weight(1f).testTag("settings_lang_en"),
            )
          }

          Spacer(Modifier.height(6.dp))
          Text(strings.themeSection, style = MaterialTheme.typography.labelLarge)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              ThemeMode.SYSTEM to strings.themeSystem,
              ThemeMode.LIGHT to strings.themeLight,
              ThemeMode.DARK to strings.themeDark,
            ).forEach { (mode, label) ->
              FilterChip(
                selected = state.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(label) },
                modifier = Modifier.weight(1f).testTag("settings_theme_${mode.key.lowercase()}"),
              )
            }
          }
        }
      }

      // Work Rules: Weekly Off Day + Benefits Rate
      item {
        SettingsCard(title = strings.workSettingsSection) {
          Text(strings.weeklyOffDayLabel, style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            (1..7).forEach { isoDay ->
              val label =
                if (lang == AppLanguage.BN) AccountingCalculator.dayNameBn(isoDay)
                else AccountingCalculator.dayNameEn(isoDay)
              FilterChip(
                selected = state.settings.weeklyOffDay == isoDay,
                onClick = { onWeeklyOffDayChange(isoDay) },
                label = { Text(label) },
                modifier = Modifier.testTag("settings_off_day_$isoDay"),
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Text(
            "${strings.benefitsRateLabel} (${MoneyMath.formatBpsAsPercent(state.settings.benefitsRateBps, lang)})",
            style = MaterialTheme.typography.labelLarge,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = rateInput,
              onValueChange = {
                rateInput = it
                rateError = null
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              suffix = { Text("%") },
              modifier = Modifier.weight(1f).testTag("settings_benefits_rate_input"),
            )
            Button(
              onClick = {
                val bps = MoneyMath.parsePercentToBps(rateInput)
                if (bps == null) {
                  rateError = strings.validationRateError
                } else {
                  onBenefitsRateChange(bps)
                }
              },
              modifier = Modifier.height(52.dp).testTag("settings_benefits_rate_save"),
            ) {
              Text(strings.applyRate)
            }
          }
          if (rateError != null) {
            Text(rateError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      // Currency Info Card (SAR Only + Legacy Archive Notice if historical non-SAR records exist)
      item {
        SettingsCard(
          title = strings.currencyPolicySection,
          trailingAction = { SarPillBadge(lang) },
        ) {
          Text(
            text = strings.currencyPolicyNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (state.legacyBdtStats.totalCount > 0) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth().testTag("settings_legacy_archive_notice"),
            ) {
              Text(
                text =
                  "${strings.legacyBdtArchiveNotice} " +
                    MoneyMath.localizeDigits(state.legacyBdtStats.totalCount.toString(), lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }

      // Offline Backup, Restore & Reports
      item {
        SettingsCard(title = strings.backupExportSection) {
          ActionRowItem(
            icon = HisabIcons.Save,
            title = strings.exportJsonBackup,
            subtitle = strings.exportJsonDesc,
            onClick = onExportJsonBackup,
            testTag = "backup_export_json_btn",
          )
          ActionRowItem(
            icon = HisabIcons.FolderOpen,
            title = strings.backupToFolder,
            subtitle = strings.backupToFolderDesc,
            onClick = onBackupToFolder,
            testTag = "backup_to_folder_btn",
          )
          ActionRowItem(
            icon = HisabIcons.UploadFile,
            title = strings.importJsonBackup,
            subtitle = strings.importJsonDesc,
            onClick = onImportJsonBackup,
            testTag = "backup_import_json_btn",
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ActionRowItem(
            icon = HisabIcons.PictureAsPdf,
            title = strings.exportMonthlyPdf,
            subtitle = strings.exportMonthlyPdfDesc,
            onClick = onExportMonthlyPdf,
            testTag = "settings_export_pdf_btn",
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onExportPersonalCsv,
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_export_personal_csv"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(HisabIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.size(4.dp))
              Text(strings.exportPersonalCsv, maxLines = 1)
            }
            OutlinedButton(
              onClick = onExportWorkCsv,
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_export_work_csv"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(HisabIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.size(4.dp))
              Text(strings.exportWorkCsv, maxLines = 1)
            }
          }
        }
      }

      // Categories Manager
      item {
        SettingsCard(
          title = strings.manageCategories,
          trailingAction = {
            TextButton(
              onClick = onAddCustomCategory,
              modifier = Modifier.testTag("settings_add_category_btn"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(4.dp))
              Text(strings.addCustomCategory)
            }
          },
        ) {
          state.categories.forEach { cat ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CategoryIconBadge(iconKey = cat.iconKey, colorHex = cat.colorHex)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (lang == AppLanguage.BN) "${cat.nameBn} (${cat.nameEn})" else "${cat.nameEn} (${cat.nameBn})",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = cat.type + if (cat.isDefault) " • ${strings.defaultTag}" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (!cat.isDefault) {
                IconButton(onClick = { onDeleteCustomCategory(cat.id) }) {
                  Icon(HisabIcons.DeleteOutline, contentDescription = strings.delete)
                }
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  trailingAction: (@Composable () -> Unit)? = null,
  content: @Composable () -> Unit,
) {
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
        Text(title, style = MaterialTheme.typography.titleMedium)
        trailingAction?.invoke()
      }
      content()
    }
  }
}

@Composable
private fun ActionRowItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun BackupImportPreviewDialog(
  bundle: BackupValidationBundle,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onConfirmImport: (DuplicateStrategy, Boolean) -> Unit,
) {
  val strings = LocalStrings.current
  val preview = bundle.preview
  var importSettings by remember { mutableStateOf(false) }
  val numFont = numericFontFamily(language)

  if (!preview.isValid) {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = { Text(strings.importFailedTitle) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          preview.errors.forEach { err ->
            Text("• $err", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
      },
      confirmButton = {
        Button(onClick = onDismiss) { Text(strings.close) }
      },
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.importPreviewTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "${strings.backupVersion}: v${MoneyMath.localizeDigits(preview.schemaVersion.toString(), language)}",
          style = MaterialTheme.typography.labelLarge,
        )
        HorizontalDivider()
        PreviewStatRow(strings.totalRecordsLabel, preview.totalRecords, language, numFont)
        PreviewStatRow(strings.newRecordsLabel, preview.totalNewRecords, language, numFont)
        PreviewStatRow(strings.duplicateRecordsLabel, preview.totalDuplicates, language, numFont)
        HorizontalDivider()
        Text(
          text =
            "Personal: ${preview.totalPersonalTransactions} (${preview.duplicatePersonalTransactions} dup) • " +
              "Work: ${preview.totalWorkEntries} (${preview.duplicateWorkEntries} dup) • " +
              "Budgets: ${preview.totalMonthlyBudgets} (${preview.duplicateMonthlyBudgets} dup) • " +
              "Savings: ${preview.totalSavingsRecords} (${preview.duplicateSavingsRecords} dup) • " +
              "Debts: ${preview.totalDebtRecords} (${preview.duplicateDebtRecords} dup) • " +
              "Categories: ${preview.totalCategories} (${preview.duplicateCategories} dup)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (preview.warnings.isNotEmpty()) {
          preview.warnings.take(3).forEach { w ->
            Text("• $w", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
          }
        }

        if (preview.hasSettings) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = importSettings, onCheckedChange = { importSettings = it })
            Text(strings.applyBackupSettings, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    },
    confirmButton = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
        Button(
          onClick = { onConfirmImport(DuplicateStrategy.SKIP_DUPLICATES, importSettings) },
          modifier = Modifier.testTag("backup_confirm_skip_dup"),
        ) {
          Text(strings.skipDuplicatesRecommended)
        }
        if (preview.totalDuplicates > 0) {
          OutlinedButton(
            onClick = { onConfirmImport(DuplicateStrategy.OVERWRITE_DUPLICATES, importSettings) },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("backup_confirm_overwrite_dup"),
          ) {
            Text(strings.overwriteDuplicates)
          }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@Composable
private fun PreviewStatRow(
  label: String,
  count: Int,
  language: AppLanguage,
  numFont: androidx.compose.ui.text.font.FontFamily,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Text(
      text = MoneyMath.localizeDigits(count.toString(), language),
      style = MaterialTheme.typography.titleSmall,
      fontFamily = numFont,
      fontWeight = FontWeight.Bold,
    )
  }
}
