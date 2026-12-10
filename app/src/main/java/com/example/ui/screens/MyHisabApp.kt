package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.DebtRecordEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SavingsRecordEntity
import com.example.data.local.WorkEntryEntity
import com.example.domain.model.HisabDate
import com.example.domain.model.RecentActivityItem
import com.example.domain.model.TransactionType
import com.example.ui.components.HisabIcons
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.MyHisabTheme
import com.example.ui.viewmodel.HisabViewModel
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainSection {
  DASHBOARD,
  PERSONAL,
  WORK,
  REPORTS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyHisabApp(viewModel: HisabViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val pendingImport by viewModel.pendingImportBundle.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val strings = stringsFor(state.language)

  var currentSection by rememberSaveable { mutableStateOf(MainSection.DASHBOARD) }
  var personalSubTab by rememberSaveable { mutableIntStateOf(0) }
  var showSettings by rememberSaveable { mutableStateOf(false) }
  var showHistory by rememberSaveable { mutableStateOf(false) }

  // Modal Dialog States
  var showPersonalDialog by remember { mutableStateOf(false) }
  var initialPersonalTxType by remember { mutableStateOf(TransactionType.EXPENSE) }
  var editingPersonalTx by remember { mutableStateOf<PersonalTransactionEntity?>(null) }

  var showBudgetDialog by remember { mutableStateOf(false) }

  var showSavingsDialog by remember { mutableStateOf(false) }
  var editingSavings by remember { mutableStateOf<SavingsRecordEntity?>(null) }

  var showDebtDialog by remember { mutableStateOf(false) }
  var editingDebt by remember { mutableStateOf<DebtRecordEntity?>(null) }
  var payingDebt by remember { mutableStateOf<DebtRecordEntity?>(null) }

  var showWorkDialog by remember { mutableStateOf(false) }
  var editingWorkEntry by remember { mutableStateOf<WorkEntryEntity?>(null) }

  var showCustomCategoryDialog by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.userMessages.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // SAF Launchers (Zero Storage Permissions Required)
  val exportJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val json = viewModel.buildBackupJson()
            writeTextToUri(context, uri, json)
          }.onSuccess {
            snackbarHostState.showSnackbar("JSON backup saved successfully.")
          }.onFailure { err ->
            snackbarHostState.showSnackbar("Backup failed: ${err.message ?: "error"}")
          }
        }
      }
    }

  val backupToFolderLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
      if (treeUri != null) {
        scope.launch {
          runCatching {
            val json = viewModel.buildBackupJson()
            val fileName = "my_hisab_backup_${HisabDate.today().toIso()}.json"
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val createdUri =
              DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                "application/json",
                fileName,
              ) ?: error("Unable to create file in selected folder.")
            writeTextToUri(context, createdUri, json)
          }.onSuccess {
            snackbarHostState.showSnackbar("Backup saved to selected folder.")
          }.onFailure { err ->
            snackbarHostState.showSnackbar("Folder backup failed: ${err.message ?: "error"}")
          }
        }
      }
    }

  val importJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching { readTextFromUri(context, uri) }
            .onSuccess { content -> viewModel.previewImportJson(content) }
            .onFailure { err ->
              snackbarHostState.showSnackbar("Failed to read file: ${err.message ?: "error"}")
            }
        }
      }
    }

  val exportPersonalCsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val csv = viewModel.buildPersonalCsv()
            writeTextToUri(context, uri, csv)
          }.onSuccess {
            snackbarHostState.showSnackbar("Personal CSV exported.")
          }.onFailure { err ->
            snackbarHostState.showSnackbar("CSV export failed: ${err.message ?: "error"}")
          }
        }
      }
    }

  val exportWorkCsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val csv = viewModel.buildWorkCsv()
            writeTextToUri(context, uri, csv)
          }.onSuccess {
            snackbarHostState.showSnackbar("Work CSV exported.")
          }.onFailure { err ->
            snackbarHostState.showSnackbar("CSV export failed: ${err.message ?: "error"}")
          }
        }
      }
    }

  val exportPdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            withContext(Dispatchers.IO) {
              context.contentResolver.openOutputStream(uri)?.use { os ->
                viewModel.writeMonthlyPdf(os)
              } ?: error("Cannot open output stream.")
            }
          }.onSuccess {
            snackbarHostState.showSnackbar("Monthly PDF report saved.")
          }.onFailure { err ->
            snackbarHostState.showSnackbar("PDF export failed: ${err.message ?: "error"}")
          }
        }
      }
    }

  val triggerMonthlyPdf: () -> Unit = {
    val fileName = "my_hisab_report_${state.selectedYear}_${"%02d".format(state.selectedMonth)}.pdf"
    exportPdfLauncher.launch(fileName)
  }

  val triggerPersonalCsv: () -> Unit = {
    val fileName = "my_hisab_personal_${state.selectedYear}_${"%02d".format(state.selectedMonth)}.csv"
    exportPersonalCsvLauncher.launch(fileName)
  }

  val triggerWorkCsv: () -> Unit = {
    val fileName = "my_hisab_work_${state.selectedYear}_${"%02d".format(state.selectedMonth)}.csv"
    exportWorkCsvLauncher.launch(fileName)
  }

  val navItems =
    listOf(
      Triple(MainSection.DASHBOARD, strings.navDashboard, HisabIcons.DashboardFilled to HisabIcons.DashboardOutlined),
      Triple(MainSection.PERSONAL, strings.navPersonal, HisabIcons.WalletFilled to HisabIcons.WalletOutlined),
      Triple(MainSection.WORK, strings.navWork, HisabIcons.WorkFilled to HisabIcons.WorkOutlined),
      Triple(MainSection.REPORTS, strings.navReports, HisabIcons.ReportsFilled to HisabIcons.ReportsOutlined),
    )

  val openRecentActivity: (RecentActivityItem) -> Unit = { item ->
    when (item) {
      is RecentActivityItem.PersonalEntry -> {
        val tx = state.allPersonalTransactions.firstOrNull { it.id == item.id }
        if (tx != null) {
          editingPersonalTx = tx
          showPersonalDialog = true
        }
      }
      is RecentActivityItem.WorkRecord -> {
        val entry = state.allWorkEntries.firstOrNull { it.id == item.id }
        if (entry != null) {
          editingWorkEntry = entry
          showWorkDialog = true
        }
      }
    }
  }

  val isSecondaryScreen = showSettings || showHistory

  MyHisabTheme(themeMode = state.themeMode, language = state.language) {
    CompositionLocalProvider(LocalStrings provides strings) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          topBar = {
            TopAppBar(
              title = {
                when {
                  showSettings -> {
                    Text(
                      text = strings.settingsTitle,
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  showHistory -> {
                    Text(
                      text = strings.allTransactionsTitle,
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  else -> {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.testTag("branded_app_header"),
                    ) {
                      Image(
                        painter = painterResource(id = R.drawable.ic_my_hisab_logo_1796838194312),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier.size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                              1.dp,
                              MaterialTheme.colorScheme.outlineVariant,
                              RoundedCornerShape(10.dp),
                            ),
                      )
                      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                          text = strings.appName,
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = strings.appSubtitle,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              },
              navigationIcon = {
                when {
                  showSettings -> {
                    IconButton(
                      onClick = { showSettings = false },
                      modifier = Modifier.testTag("settings_back_button"),
                    ) {
                      Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                  }
                  showHistory -> {
                    IconButton(
                      onClick = { showHistory = false },
                      modifier = Modifier.testTag("history_back_button"),
                    ) {
                      Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                  }
                }
              },
              actions = {
                if (!isSecondaryScreen) {
                  IconButton(
                    onClick = { showSettings = true },
                    modifier = Modifier.size(48.dp).testTag("top_settings_button"),
                  ) {
                    Icon(Icons.Default.Settings, contentDescription = strings.settingsTitle)
                  }
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.background,
                  titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
          },
          bottomBar = {
            if (!isSecondaryScreen && !useNavRail) {
              NavigationBar {
                navItems.forEach { (section, label, icons) ->
                  val selected = currentSection == section
                  NavigationBarItem(
                    selected = selected,
                    onClick = { currentSection = section },
                    icon = {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                      )
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_${section.name.lowercase()}"),
                  )
                }
              }
            }
          },
          floatingActionButton = {
            // Show FAB only on Personal Ledger (sub-tab 1) and Work screen so it never overlaps
            // Debt Payment buttons or Overview/Savings action cards.
            val showFab =
              !isSecondaryScreen &&
                ((currentSection == MainSection.PERSONAL && personalSubTab == 1) ||
                  currentSection == MainSection.WORK)
            if (showFab) {
              FloatingActionButton(
                onClick = {
                  when (currentSection) {
                    MainSection.PERSONAL -> {
                      editingPersonalTx = null
                      initialPersonalTxType = TransactionType.EXPENSE
                      showPersonalDialog = true
                    }
                    MainSection.WORK -> {
                      editingWorkEntry = null
                      showWorkDialog = true
                    }
                    MainSection.DASHBOARD, MainSection.REPORTS -> Unit
                  }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(56.dp).testTag("main_fab_add"),
              ) {
                Icon(Icons.Default.Add, contentDescription = strings.add)
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!isSecondaryScreen && useNavRail) {
              NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                Spacer(Modifier.height(12.dp))
                navItems.forEach { (section, label, icons) ->
                  val selected = currentSection == section
                  NavigationRailItem(
                    selected = selected,
                    onClick = { currentSection = section },
                    icon = {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                      )
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("rail_${section.name.lowercase()}"),
                  )
                }
              }
            }

            when {
              showSettings -> {
                SettingsBackupScreen(
                  state = state,
                  onBack = { showSettings = false },
                  onUserNameChange = viewModel::setUserName,
                  onLanguageChange = viewModel::setLanguage,
                  onThemeModeChange = viewModel::setThemeMode,
                  onWeeklyOffDayChange = viewModel::setWeeklyOffDay,
                  onBenefitsRateChange = viewModel::setBenefitsRateBps,
                  onAddCustomCategory = { showCustomCategoryDialog = true },
                  onDeleteCustomCategory = viewModel::deleteCustomCategory,
                  onExportJsonBackup = {
                    exportJsonLauncher.launch("my_hisab_backup_${HisabDate.today().toIso()}.json")
                  },
                  onBackupToFolder = { backupToFolderLauncher.launch(null) },
                  onImportJsonBackup = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                  onExportMonthlyPdf = triggerMonthlyPdf,
                  onExportPersonalCsv = triggerPersonalCsv,
                  onExportWorkCsv = triggerWorkCsv,
                  modifier = Modifier.weight(1f),
                )
              }

              showHistory -> {
                TransactionHistoryScreen(
                  state = state,
                  onBack = { showHistory = false },
                  onPreviousMonth = viewModel::previousMonth,
                  onNextMonth = viewModel::nextMonth,
                  onSelectMonthYear = viewModel::selectMonthYear,
                  onOpenRecentItem = openRecentActivity,
                  modifier = Modifier.weight(1f),
                )
              }

              else -> {
                when (currentSection) {
                  MainSection.DASHBOARD ->
                    DashboardScreen(
                      state = state,
                      onPreviousMonth = viewModel::previousMonth,
                      onNextMonth = viewModel::nextMonth,
                      onSelectMonthYear = viewModel::selectMonthYear,
                      onViewAllTransactions = { showHistory = true },
                      onOpenRecentItem = openRecentActivity,
                      modifier = Modifier.weight(1f),
                    )

                  MainSection.PERSONAL ->
                    PersonalScreen(
                      state = state,
                      activeSubTab = personalSubTab,
                      onSubTabChange = { personalSubTab = it },
                      onPreviousMonth = viewModel::previousMonth,
                      onNextMonth = viewModel::nextMonth,
                      onSelectMonthYear = viewModel::selectMonthYear,
                      onSearchQueryChange = viewModel::updateSearchQuery,
                      onTypeFilterChange = viewModel::setTypeFilter,
                      onCategoryFilterChange = viewModel::setCategoryFilter,
                      onDateFilterChange = viewModel::setExactDateFilter,
                      onClearFilters = viewModel::clearPersonalFilters,
                      onAddTransaction = { txType ->
                        editingPersonalTx = null
                        initialPersonalTxType = txType
                        showPersonalDialog = true
                      },
                      onEditTransaction = { tx ->
                        editingPersonalTx = tx
                        showPersonalDialog = true
                      },
                      onDeleteTransaction = viewModel::deletePersonalTransaction,
                      onEditMonthlyBudget = { showBudgetDialog = true },
                      onAddSavings = {
                        editingSavings = null
                        showSavingsDialog = true
                      },
                      onEditSavings = { rec ->
                        editingSavings = rec
                        showSavingsDialog = true
                      },
                      onDeleteSavings = viewModel::deleteSavingsRecord,
                      onAddDebt = {
                        editingDebt = null
                        showDebtDialog = true
                      },
                      onEditDebt = { d ->
                        editingDebt = d
                        showDebtDialog = true
                      },
                      onRecordDebtPayment = { d -> payingDebt = d },
                      onToggleDebtSettled = viewModel::toggleDebtSettled,
                      onDeleteDebt = viewModel::deleteDebt,
                      modifier = Modifier.weight(1f),
                    )

                  MainSection.WORK ->
                    WorkScreen(
                      state = state,
                      onPreviousMonth = viewModel::previousMonth,
                      onNextMonth = viewModel::nextMonth,
                      onSelectMonthYear = viewModel::selectMonthYear,
                      onReportPeriodChange = viewModel::setWorkReportPeriod,
                      onAddWorkEntry = {
                        editingWorkEntry = null
                        showWorkDialog = true
                      },
                      onEditWorkEntry = { entry ->
                        editingWorkEntry = entry
                        showWorkDialog = true
                      },
                      onDeleteWorkEntry = viewModel::deleteWorkEntry,
                      onExportWorkCsv = triggerWorkCsv,
                      onExportMonthlyPdf = triggerMonthlyPdf,
                      modifier = Modifier.weight(1f),
                    )

                  MainSection.REPORTS ->
                    ReportsScreen(
                      state = state,
                      onPreviousMonth = viewModel::previousMonth,
                      onNextMonth = viewModel::nextMonth,
                      onSelectMonthYear = viewModel::selectMonthYear,
                      onPersonalReportPeriodChange = viewModel::setPersonalReportPeriod,
                      onWorkReportPeriodChange = viewModel::setWorkReportPeriod,
                      onExportPersonalCsv = triggerPersonalCsv,
                      onExportWorkCsv = triggerWorkCsv,
                      onExportMonthlyPdf = triggerMonthlyPdf,
                      modifier = Modifier.weight(1f),
                    )
                }
              }
            }
          }
        }

        // Dialogs
        if (showPersonalDialog) {
          PersonalTransactionDialog(
            existing = editingPersonalTx,
            initialType = initialPersonalTxType,
            categories = state.categories,
            language = state.language,
            onDismiss = {
              showPersonalDialog = false
              editingPersonalTx = null
            },
            onAddCustomCategory = { showCustomCategoryDialog = true },
            onSave = { id, date, title, amountMinor, type, catId, notes ->
              viewModel.savePersonalTransaction(id, date, title, amountMinor, type, catId, notes)
              showPersonalDialog = false
              editingPersonalTx = null
            },
          )
        }

        if (showBudgetDialog) {
          val existingBudget =
            remember(state.allMonthlyBudgets, state.selectedYearMonthKey) {
              state.allMonthlyBudgets.firstOrNull { it.yearMonth == state.selectedYearMonthKey }
            }
          MonthlyBudgetDialog(
            year = state.selectedYear,
            month = state.selectedMonth,
            existing = existingBudget,
            currentMonthExpensesMinor = state.personalMonthSummary.expenseMinor,
            language = state.language,
            onDismiss = { showBudgetDialog = false },
            onSave = { budgetMinor, notes ->
              viewModel.saveMonthlyBudget(state.selectedYear, state.selectedMonth, budgetMinor, notes)
              showBudgetDialog = false
            },
          )
        }

        if (showSavingsDialog) {
          SavingsDialog(
            existing = editingSavings,
            language = state.language,
            onDismiss = {
              showSavingsDialog = false
              editingSavings = null
            },
            onSave = { id, date, title, direction, amountMinor, notes ->
              viewModel.saveSavingsRecord(id, date, title, direction, amountMinor, notes)
              showSavingsDialog = false
              editingSavings = null
            },
          )
        }

        if (showDebtDialog) {
          DebtDialog(
            existing = editingDebt,
            language = state.language,
            onDismiss = {
              showDebtDialog = false
              editingDebt = null
            },
            onSave = { id, person, dir, amountMinor, paidMinor, date, dueDate, settled, notes ->
              viewModel.saveDebt(id, person, dir, amountMinor, paidMinor, date, dueDate, settled, notes)
              showDebtDialog = false
              editingDebt = null
            },
          )
        }

        payingDebt?.let { debt ->
          DebtPaymentDialog(
            debt = debt,
            language = state.language,
            onDismiss = { payingDebt = null },
            onConfirmPayment = { paymentMinor ->
              viewModel.recordDebtPayment(debt.id, paymentMinor)
              payingDebt = null
            },
          )
        }

        if (showWorkDialog) {
          WorkEntryDialog(
            existing = editingWorkEntry,
            allWorkEntries = state.allWorkEntries,
            weeklyOffDay = state.settings.weeklyOffDay,
            benefitsRateBps = state.settings.benefitsRateBps,
            language = state.language,
            onDismiss = {
              showWorkDialog = false
              editingWorkEntry = null
            },
            onSave = { id, date, amountMinor, customers, status, notes, onResult ->
              viewModel.saveWorkEntry(id, date, amountMinor, customers, status, notes, onResult)
            },
          )
        }

        if (showCustomCategoryDialog) {
          CustomCategoryDialog(
            onDismiss = { showCustomCategoryDialog = false },
            onSave = { nameEn, nameBn, type, colorHex ->
              viewModel.addCustomCategory(nameEn, nameBn, type, colorHex)
              showCustomCategoryDialog = false
            },
          )
        }

        pendingImport?.let { bundle ->
          BackupImportPreviewDialog(
            bundle = bundle,
            language = state.language,
            onDismiss = viewModel::dismissImportPreview,
            onConfirmImport = { strategy, applySettings ->
              viewModel.confirmImport(strategy, applySettings) { result ->
                scope.launch {
                  snackbarHostState.showSnackbar(
                    "Restored: ${result.insertedCount} added, ${result.updatedCount} updated, ${result.skippedCount} skipped."
                  )
                }
              }
            },
          )
        }
      }
    }
  }
}

private suspend fun writeTextToUri(context: Context, uri: Uri, content: String) =
  withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri)?.use { stream ->
      stream.write(content.toByteArray(Charsets.UTF_8))
      stream.flush()
    } ?: error("Unable to open output stream for URI.")
  }

private suspend fun readTextFromUri(context: Context, uri: Uri): String =
  withContext(Dispatchers.IO) {
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
    } ?: error("Unable to open input stream for URI.")
  }
