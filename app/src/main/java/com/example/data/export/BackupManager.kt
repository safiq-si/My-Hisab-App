package com.example.data.export

import com.example.data.local.CategoryEntity
import com.example.data.local.DebtRecordEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PersonalTransactionEntity
import com.example.data.local.SavingsRecordEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.WorkEntryEntity
import com.example.data.repository.HisabRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.BackupImportPreview
import com.example.domain.model.BackupImportResult
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DebtDirection
import com.example.domain.model.DuplicateStrategy
import com.example.domain.model.HisabDate
import com.example.domain.model.SavingsDirection
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionType
import com.example.domain.model.WorkStatus
import org.json.JSONArray
import org.json.JSONObject

data class ParsedBackupPayload(
  val schemaVersion: Int,
  val exportedAt: Long,
  val settings: SettingsEntity?,
  val categories: List<CategoryEntity>,
  val personalTransactions: List<PersonalTransactionEntity>,
  val workEntries: List<WorkEntryEntity>,
  val monthlyBudgets: List<MonthlyBudgetEntity>,
  val savingsRecords: List<SavingsRecordEntity>,
  val debtRecords: List<DebtRecordEntity>,
)

data class BackupValidationBundle(
  val preview: BackupImportPreview,
  val payload: ParsedBackupPayload?,
)

object BackupManager {
  const val CURRENT_SCHEMA_VERSION = 2
  private const val APP_SIGNATURE = "My Hisab"

  suspend fun exportToJson(repository: HisabRepository, nowMillis: Long = System.currentTimeMillis()): String {
    val settings = repository.getSettingsOnce()
    val categories = repository.getAllCategoriesOnce()
    val personal = repository.getAllPersonalOnce()
    val work = repository.getAllWorkOnce()
    val budgets = repository.getAllBudgetsOnce()
    val savings = repository.getAllSavingsOnce()
    val debts = repository.getAllDebtsOnce()

    val root = JSONObject()
    root.put("app", APP_SIGNATURE)
    root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
    root.put("exportedAt", nowMillis)

    root.put(
      "settings",
      JSONObject().apply {
        put("languageCode", settings.languageCode)
        put("themeMode", settings.themeMode)
        put("weeklyOffDay", settings.weeklyOffDay)
        put("benefitsRateBps", settings.benefitsRateBps)
        put("defaultPersonalCurrency", CurrencyCode.SAR.code)
        put("defaultWorkCurrency", CurrencyCode.SAR.code)
        put("userName", settings.userName)
        if (settings.lastBackupAt != null) put("lastBackupAt", settings.lastBackupAt)
        put("updatedAt", settings.updatedAt)
      },
    )

    root.put(
      "categories",
      JSONArray().apply {
        for (c in categories) {
          put(
            JSONObject().apply {
              put("id", c.id)
              put("nameEn", c.nameEn)
              put("nameBn", c.nameBn)
              put("type", c.type)
              put("iconKey", c.iconKey)
              put("colorHex", c.colorHex)
              put("isDefault", c.isDefault)
              put("createdAt", c.createdAt)
              put("updatedAt", c.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "personalTransactions",
      JSONArray().apply {
        for (p in personal) {
          put(
            JSONObject().apply {
              put("id", p.id)
              put("dateIso", p.dateIso)
              put("title", p.title)
              put("amountMinor", p.amountMinor)
              put("currency", p.currency)
              put("type", p.type)
              put("categoryId", p.categoryId)
              put("notes", p.notes)
              put("createdAt", p.createdAt)
              put("updatedAt", p.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "workEntries",
      JSONArray().apply {
        for (w in work) {
          put(
            JSONObject().apply {
              put("id", w.id)
              put("dateIso", w.dateIso)
              put("currency", w.currency)
              put("amountMinor", w.amountMinor)
              put("customerCount", w.customerCount)
              put("dayOfWeek", w.dayOfWeek)
              put("workStatus", w.workStatus)
              put("notes", w.notes)
              put("createdAt", w.createdAt)
              put("updatedAt", w.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "monthlyBudgets",
      JSONArray().apply {
        for (b in budgets) {
          put(
            JSONObject().apply {
              put("yearMonth", b.yearMonth)
              put("budgetMinor", b.budgetMinor)
              put("currency", b.currency)
              put("notes", b.notes)
              put("createdAt", b.createdAt)
              put("updatedAt", b.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "savingsRecords",
      JSONArray().apply {
        for (s in savings) {
          put(
            JSONObject().apply {
              put("id", s.id)
              put("dateIso", s.dateIso)
              put("title", s.title)
              put("direction", s.direction)
              put("amountMinor", s.amountMinor)
              put("currency", s.currency)
              put("notes", s.notes)
              put("createdAt", s.createdAt)
              put("updatedAt", s.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "debtRecords",
      JSONArray().apply {
        for (d in debts) {
          put(
            JSONObject().apply {
              put("id", d.id)
              put("personName", d.personName)
              put("direction", d.direction)
              put("amountMinor", d.amountMinor)
              put("paidAmountMinor", d.effectivePaidMinor)
              put("currency", d.currency)
              put("dateIso", d.dateIso)
              if (d.dueDateIso != null) put("dueDateIso", d.dueDateIso)
              put("isSettled", d.isSettled)
              if (d.settledAt != null) put("settledAt", d.settledAt)
              put("notes", d.notes)
              put("createdAt", d.createdAt)
              put("updatedAt", d.updatedAt)
            }
          )
        }
      },
    )

    return root.toString(2)
  }

  suspend fun validateAndPreview(jsonString: String, repository: HisabRepository): BackupValidationBundle {
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()

    val root =
      try {
        JSONObject(jsonString)
      } catch (e: Exception) {
        return BackupValidationBundle(
          preview =
            BackupImportPreview(
              schemaVersion = 0,
              exportedAt = 0L,
              isValid = false,
              errors = listOf("Invalid JSON format: ${e.message ?: "parse error"}"),
            ),
          payload = null,
        )
      }

    val appName = root.optString("app", "")
    if (appName != APP_SIGNATURE) {
      errors.add("Unrecognized backup file (expected app '$APP_SIGNATURE').")
    }

    val schemaVersion = root.optInt("schemaVersion", -1)
    if (schemaVersion <= 0 || schemaVersion > CURRENT_SCHEMA_VERSION) {
      errors.add("Unsupported backup schemaVersion: $schemaVersion.")
    }

    val exportedAt = root.optLong("exportedAt", 0L)
    if (exportedAt <= 0L) {
      warnings.add("Backup timestamp is missing or invalid.")
    }

    // Parse settings
    val settingsObj = root.optJSONObject("settings")
    val parsedSettings =
      settingsObj?.let { s ->
        val weeklyOff = s.optInt("weeklyOffDay", 1).coerceIn(1, 7)
        val rateBps = s.optInt("benefitsRateBps", 1000).coerceIn(0, 10_000)
        SettingsEntity(
          id = SettingsEntity.SINGLETON_ID,
          languageCode = AppLanguage.fromCode(s.optString("languageCode")).code,
          themeMode = ThemeMode.fromKey(s.optString("themeMode")).key,
          weeklyOffDay = weeklyOff,
          benefitsRateBps = rateBps,
          defaultPersonalCurrency = CurrencyCode.SAR.code,
          defaultWorkCurrency = CurrencyCode.SAR.code,
          userName = s.optString("userName", "").trim(),
          lastBackupAt = if (s.has("lastBackupAt") && !s.isNull("lastBackupAt")) s.optLong("lastBackupAt") else null,
          updatedAt = s.optLong("updatedAt", System.currentTimeMillis()),
        )
      }

    // Parse categories
    val parsedCategories = mutableListOf<CategoryEntity>()
    val seenCatIds = HashSet<String>()
    val catArray = root.optJSONArray("categories") ?: JSONArray()
    for (i in 0 until catArray.length()) {
      val obj = catArray.optJSONObject(i)
      if (obj == null) {
        errors.add("Category at index $i is malformed.")
        continue
      }
      val id = obj.optString("id", "").trim()
      val nameEn = obj.optString("nameEn", "").trim()
      val nameBn = obj.optString("nameBn", nameEn).trim()
      if (id.isEmpty() || nameEn.isEmpty()) {
        errors.add("Category at index $i is missing required id or name.")
        continue
      }
      if (!seenCatIds.add(id)) {
        warnings.add("Duplicate category ID '$id' inside backup file; using first occurrence.")
        continue
      }
      parsedCategories.add(
        CategoryEntity(
          id = id,
          nameEn = nameEn,
          nameBn = nameBn.ifEmpty { nameEn },
          type = obj.optString("type", "EXPENSE"),
          iconKey = obj.optString("iconKey", "label"),
          colorHex = obj.optLong("colorHex", 0xFF0E7490),
          isDefault = obj.optBoolean("isDefault", false),
          createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      )
    }

    // Parse personal transactions (legacy v1 SAVINGS rows are safely converted into savingsRecords)
    val parsedPersonal = mutableListOf<PersonalTransactionEntity>()
    val parsedSavings = mutableListOf<SavingsRecordEntity>()
    val seenPersonalIds = HashSet<String>()
    val seenSavingsIds = HashSet<String>()

    val personalArray = root.optJSONArray("personalTransactions") ?: JSONArray()
    for (i in 0 until personalArray.length()) {
      val obj = personalArray.optJSONObject(i)
      if (obj == null) {
        errors.add("Personal transaction at index $i is malformed.")
        continue
      }
      val id = obj.optString("id", "").trim()
      val dateIso = obj.optString("dateIso", "").trim()
      val currency = CurrencyCode.fromCode(obj.optString("currency"))
      val type = TransactionType.fromKey(obj.optString("type"))
      val amountMinor = obj.optLong("amountMinor", -1L)
      if (id.isEmpty() || HisabDate.parseIsoOrNull(dateIso) == null || currency == null || type == null || amountMinor < 0L) {
        errors.add("Personal transaction at index $i has invalid fields (id/date/currency/type/amount).")
        continue
      }
      if (type == TransactionType.SAVINGS) {
        if (seenSavingsIds.add(id)) {
          parsedSavings.add(
            SavingsRecordEntity(
              id = id,
              dateIso = dateIso,
              title = obj.optString("title", "").trim().ifEmpty { "Savings" },
              direction = SavingsDirection.DEPOSIT.key,
              amountMinor = amountMinor,
              currency = currency.code,
              notes = obj.optString("notes", ""),
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
        continue
      }
      if (!seenPersonalIds.add(id)) {
        warnings.add("Duplicate personal transaction ID '$id' inside backup; skipping second copy.")
        continue
      }
      parsedPersonal.add(
        PersonalTransactionEntity(
          id = id,
          dateIso = dateIso,
          title = obj.optString("title", "").trim().ifEmpty { "Transaction" },
          amountMinor = amountMinor,
          currency = currency.code,
          type = type.key,
          categoryId = obj.optString("categoryId", "cat_food"),
          notes = obj.optString("notes", ""),
          createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      )
    }

    // Parse work entries (preserve any historical currency rows safely without silent deletion)
    val parsedWork = mutableListOf<WorkEntryEntity>()
    val seenWorkIds = HashSet<String>()
    val seenWorkDateCur = HashSet<Pair<String, String>>()
    val workArray = root.optJSONArray("workEntries") ?: JSONArray()
    for (i in 0 until workArray.length()) {
      val obj = workArray.optJSONObject(i)
      if (obj == null) {
        errors.add("Work entry at index $i is malformed.")
        continue
      }
      val id = obj.optString("id", "").trim()
      val dateIso = obj.optString("dateIso", "").trim()
      val parsedDate = HisabDate.parseIsoOrNull(dateIso)
      val currency = CurrencyCode.fromCode(obj.optString("currency"))
      val status = WorkStatus.fromKey(obj.optString("workStatus"))
      val amountMinor = obj.optLong("amountMinor", -1L)
      val customers = obj.optInt("customerCount", -1)
      if (id.isEmpty() || parsedDate == null || currency == null || status == null || amountMinor < 0L || customers < 0) {
        errors.add("Work entry at index $i has invalid fields.")
        continue
      }
      if (!seenWorkIds.add(id) || !seenWorkDateCur.add(dateIso to currency.code)) {
        warnings.add("Duplicate work entry ($dateIso, ${currency.code}) inside backup; keeping first.")
        continue
      }
      parsedWork.add(
        WorkEntryEntity(
          id = id,
          dateIso = dateIso,
          currency = currency.code,
          amountMinor = amountMinor,
          customerCount = customers,
          dayOfWeek = parsedDate.dayOfWeekIso(),
          workStatus = status.key,
          notes = obj.optString("notes", ""),
          createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      )
    }

    // Parse monthly budgets (v2+)
    val parsedBudgets = mutableListOf<MonthlyBudgetEntity>()
    val seenBudgetMonths = HashSet<String>()
    val budgetArray = root.optJSONArray("monthlyBudgets") ?: JSONArray()
    val yearMonthRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
    for (i in 0 until budgetArray.length()) {
      val obj = budgetArray.optJSONObject(i)
      if (obj == null) {
        errors.add("Monthly budget at index $i is malformed.")
        continue
      }
      val ym = obj.optString("yearMonth", "").trim()
      val amount = obj.optLong("budgetMinor", -1L)
      val currency = CurrencyCode.fromCode(obj.optString("currency", "SAR"))
      if (!yearMonthRegex.matches(ym) || amount < 0L || currency == null) {
        errors.add("Monthly budget at index $i has invalid fields.")
        continue
      }
      if (!seenBudgetMonths.add(ym)) {
        warnings.add("Duplicate budget for '$ym' inside backup; keeping first.")
        continue
      }
      parsedBudgets.add(
        MonthlyBudgetEntity(
          yearMonth = ym,
          budgetMinor = amount,
          currency = currency.code,
          notes = obj.optString("notes", ""),
          createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      )
    }

    // Parse savings records (v2+)
    val savingsArray = root.optJSONArray("savingsRecords") ?: JSONArray()
    for (i in 0 until savingsArray.length()) {
      val obj = savingsArray.optJSONObject(i)
      if (obj == null) {
        errors.add("Savings record at index $i is malformed.")
        continue
      }
      val id = obj.optString("id", "").trim()
      val dateIso = obj.optString("dateIso", "").trim()
      val dir = SavingsDirection.fromKey(obj.optString("direction"))
      val currency = CurrencyCode.fromCode(obj.optString("currency", "SAR"))
      val amountMinor = obj.optLong("amountMinor", -1L)
      if (id.isEmpty() || HisabDate.parseIsoOrNull(dateIso) == null || dir == null || currency == null || amountMinor < 0L) {
        errors.add("Savings record at index $i has invalid fields.")
        continue
      }
      if (!seenSavingsIds.add(id)) {
        warnings.add("Duplicate savings ID '$id' inside backup; keeping first.")
        continue
      }
      parsedSavings.add(
        SavingsRecordEntity(
          id = id,
          dateIso = dateIso,
          title = obj.optString("title", "").trim().ifEmpty { "Savings" },
          direction = dir.key,
          amountMinor = amountMinor,
          currency = currency.code,
          notes = obj.optString("notes", ""),
          createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      )
    }

    // Parse debt records
    val parsedDebts = mutableListOf<DebtRecordEntity>()
    val seenDebtIds = HashSet<String>()
    val debtArray = root.optJSONArray("debtRecords") ?: JSONArray()
    for (i in 0 until debtArray.length()) {
      val obj = debtArray.optJSONObject(i)
      if (obj == null) {
        errors.add("Debt record at index $i is malformed.")
        continue
      }
      val id = obj.optString("id", "").trim()
      val person = obj.optString("personName", "").trim()
      val direction = DebtDirection.fromKey(obj.optString("direction"))
      val currency = CurrencyCode.fromCode(obj.optString("currency"))
      val dateIso = obj.optString("dateIso", "").trim()
      val amountMinor = obj.optLong("amountMinor", -1L)
      if (id.isEmpty() || person.isEmpty() || direction == null || currency == null || HisabDate.parseIsoOrNull(dateIso) == null || amountMinor < 0L) {
        errors.add("Debt record at index $i has invalid fields.")
        continue
      }
      if (!seenDebtIds.add(id)) {
        warnings.add("Duplicate debt ID '$id' inside backup; keeping first.")
        continue
      }
      val isSettled = obj.optBoolean("isSettled", false)
      val rawPaid =
        if (obj.has("paidAmountMinor") && !obj.isNull("paidAmountMinor")) {
          obj.optLong("paidAmountMinor", 0L).coerceIn(0L, amountMinor)
        } else {
          if (isSettled) amountMinor else 0L
        }
      val dueDateRaw = if (obj.has("dueDateIso") && !obj.isNull("dueDateIso")) obj.optString("dueDateIso") else null
      val validDueDate = if (dueDateRaw != null && HisabDate.parseIsoOrNull(dueDateRaw) != null) dueDateRaw else null
      parsedDebts.add(
        DebtRecordEntity(
          id = id,
          personName = person,
          direction = direction.key,
          amountMinor = amountMinor,
          paidAmountMinor = if (isSettled) amountMinor else rawPaid,
          currency = currency.code,
          dateIso = dateIso,
          dueDateIso = validDueDate,
          isSettled = isSettled || (amountMinor > 0L && rawPaid >= amountMinor),
          settledAt = if (obj.has("settledAt") && !obj.isNull("settledAt")) obj.optLong("settledAt") else null,
          notes = obj.optString("notes", ""),
          createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      )
    }

    if (errors.isNotEmpty()) {
      return BackupValidationBundle(
        preview =
          BackupImportPreview(
            schemaVersion = schemaVersion.coerceAtLeast(0),
            exportedAt = exportedAt,
            isValid = false,
            errors = errors,
            warnings = warnings,
          ),
        payload = null,
      )
    }

    // Compare against live database to detect duplicate IDs & unique key conflicts
    val existingCatIds = repository.getAllCategoriesOnce().map { it.id }.toHashSet()
    val existingPersonalIds = repository.getAllPersonalOnce().map { it.id }.toHashSet()
    val existingWork = repository.getAllWorkOnce()
    val existingWorkIds = existingWork.map { it.id }.toHashSet()
    val existingWorkKeys = existingWork.map { it.dateIso to it.currency }.toHashSet()
    val existingBudgetKeys = repository.getAllBudgetsOnce().map { it.yearMonth }.toHashSet()
    val existingSavingsIds = repository.getAllSavingsOnce().map { it.id }.toHashSet()
    val existingDebtIds = repository.getAllDebtsOnce().map { it.id }.toHashSet()

    val dupCats = parsedCategories.count { it.id in existingCatIds }
    val dupPersonal = parsedPersonal.count { it.id in existingPersonalIds }
    val dupWork = parsedWork.count { it.id in existingWorkIds || (it.dateIso to it.currency) in existingWorkKeys }
    val dupBudgets = parsedBudgets.count { it.yearMonth in existingBudgetKeys }
    val dupSavings = parsedSavings.count { it.id in existingSavingsIds }
    val dupDebts = parsedDebts.count { it.id in existingDebtIds }

    val payload =
      ParsedBackupPayload(
        schemaVersion = schemaVersion,
        exportedAt = exportedAt,
        settings = parsedSettings,
        categories = parsedCategories,
        personalTransactions = parsedPersonal,
        workEntries = parsedWork,
        monthlyBudgets = parsedBudgets,
        savingsRecords = parsedSavings,
        debtRecords = parsedDebts,
      )

    return BackupValidationBundle(
      preview =
        BackupImportPreview(
          schemaVersion = schemaVersion,
          exportedAt = exportedAt,
          isValid = true,
          warnings = warnings,
          hasSettings = parsedSettings != null,
          totalCategories = parsedCategories.size,
          duplicateCategories = dupCats,
          totalPersonalTransactions = parsedPersonal.size,
          duplicatePersonalTransactions = dupPersonal,
          totalWorkEntries = parsedWork.size,
          duplicateWorkEntries = dupWork,
          totalMonthlyBudgets = parsedBudgets.size,
          duplicateMonthlyBudgets = dupBudgets,
          totalSavingsRecords = parsedSavings.size,
          duplicateSavingsRecords = dupSavings,
          totalDebtRecords = parsedDebts.size,
          duplicateDebtRecords = dupDebts,
        ),
      payload = payload,
    )
  }

  suspend fun applyImport(
    payload: ParsedBackupPayload,
    repository: HisabRepository,
    strategy: DuplicateStrategy,
    importSettings: Boolean,
  ): BackupImportResult {
    var inserted = 0
    var updated = 0
    var skipped = 0
    var settingsApplied = false

    repository.runInTransaction {
      val catDao = repository.categoryDaoRef()
      val personalDao = repository.personalDaoRef()
      val workDao = repository.workDaoRef()
      val budgetDao = repository.budgetDaoRef()
      val savingsDao = repository.savingsDaoRef()
      val debtDao = repository.debtDaoRef()
      val settingsDao = repository.settingsDaoRef()

      // 1. Categories
      for (cat in payload.categories) {
        val exists = catDao.getById(cat.id) != null
        if (!exists) {
          catDao.upsert(cat)
          inserted++
        } else if (strategy == DuplicateStrategy.OVERWRITE_DUPLICATES) {
          catDao.upsert(cat)
          updated++
        } else {
          skipped++
        }
      }

      // 2. Personal transactions
      for (tx in payload.personalTransactions) {
        val exists = personalDao.getById(tx.id) != null
        if (!exists) {
          personalDao.upsert(tx)
          inserted++
        } else if (strategy == DuplicateStrategy.OVERWRITE_DUPLICATES) {
          personalDao.upsert(tx)
          updated++
        } else {
          skipped++
        }
      }

      // 3. Work entries (handle both ID and unique (dateIso, currency) constraint safely)
      for (entry in payload.workEntries) {
        val byId = workDao.getById(entry.id)
        val byDateCur = workDao.findByDateAndCurrency(entry.dateIso, entry.currency)
        val hasConflict = byId != null || byDateCur != null
        if (!hasConflict) {
          workDao.insertStrict(entry)
          inserted++
        } else if (strategy == DuplicateStrategy.OVERWRITE_DUPLICATES) {
          if (byDateCur != null && byDateCur.id != entry.id) {
            workDao.deleteById(byDateCur.id)
          }
          workDao.upsert(entry)
          updated++
        } else {
          skipped++
        }
      }

      // 4. Monthly budgets
      for (budget in payload.monthlyBudgets) {
        val exists = budgetDao.getByYearMonth(budget.yearMonth) != null
        if (!exists) {
          budgetDao.upsert(budget)
          inserted++
        } else if (strategy == DuplicateStrategy.OVERWRITE_DUPLICATES) {
          budgetDao.upsert(budget)
          updated++
        } else {
          skipped++
        }
      }

      // 5. Savings records
      for (sav in payload.savingsRecords) {
        val exists = savingsDao.getById(sav.id) != null
        if (!exists) {
          savingsDao.upsert(sav)
          inserted++
        } else if (strategy == DuplicateStrategy.OVERWRITE_DUPLICATES) {
          savingsDao.upsert(sav)
          updated++
        } else {
          skipped++
        }
      }

      // 6. Debt records
      for (debt in payload.debtRecords) {
        val exists = debtDao.getById(debt.id) != null
        if (!exists) {
          debtDao.upsert(debt)
          inserted++
        } else if (strategy == DuplicateStrategy.OVERWRITE_DUPLICATES) {
          debtDao.upsert(debt)
          updated++
        } else {
          skipped++
        }
      }

      // 7. Settings (only if explicitly requested by user)
      if (importSettings && payload.settings != null) {
        settingsDao.upsert(payload.settings.copy(id = SettingsEntity.SINGLETON_ID))
        settingsApplied = true
      }
    }

    return BackupImportResult(
      insertedCount = inserted,
      updatedCount = updated,
      skippedCount = skipped,
      settingsApplied = settingsApplied,
    )
  }
}
