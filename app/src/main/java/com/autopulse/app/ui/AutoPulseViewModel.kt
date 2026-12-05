@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.autopulse.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.autopulse.app.core.backup.AutoBackupWorker
import com.autopulse.app.core.backup.BackupFormat
import com.autopulse.app.core.backup.LegacyDb3Importer
import com.autopulse.app.core.database.AppDatabase
import com.autopulse.app.core.database.FullBackupData
import com.autopulse.app.core.domain.ConsumptionAnomaly
import com.autopulse.app.core.domain.ConsumptionCalculator
import com.autopulse.app.core.domain.Forecast
import com.autopulse.app.core.domain.ForecastEngine
import com.autopulse.app.core.domain.RefillDelta
import com.autopulse.app.core.domain.ReminderEngine
import com.autopulse.app.core.domain.ReminderStatus
import com.autopulse.app.core.domain.ReminderUrgency
import com.autopulse.app.core.domain.SavingsCalculator
import com.autopulse.app.core.domain.SavingsReport
import com.autopulse.app.core.domain.TcoCalculator
import com.autopulse.app.core.domain.TcoSummary
import com.autopulse.app.core.domain.TimeRange
import com.autopulse.app.core.model.AppLanguage
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.Reminder
import com.autopulse.app.core.model.StatsPeriod
import com.autopulse.app.core.model.ThemeMode
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.notifications.ReminderCheckWorker
import com.autopulse.app.core.ocr.ParsedReceipt
import com.autopulse.app.core.ocr.ReceiptScanner
import com.autopulse.app.core.prefs.UserPreferences
import com.autopulse.app.core.prefs.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

data class DashboardState(
    val loaded: Boolean = false,
    val vehicle: Vehicle? = null,
    val period: StatsPeriod = StatsPeriod.MONTH,
    val summary: TcoSummary = TcoSummary.EMPTY,
    val previous: TcoSummary? = null,
    val savings: SavingsReport? = null,
    val anomaly: ConsumptionAnomaly? = null,
    val forecast: Forecast? = null,
    val dueReminders: List<ReminderStatus> = emptyList(),
    val recentRefills: List<Refill> = emptyList(),
    val recentExpenses: List<Expense> = emptyList(),
    val deltas: Map<Long, RefillDelta> = emptyMap(),
    val latestOdometer: Int? = null,
    val backupDue: Boolean = false,
)

class AutoPulseViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val vehicleDao = db.vehicleDao()
    private val refillDao = db.refillDao()
    private val expenseDao = db.expenseDao()
    private val reminderDao = db.reminderDao()

    private val prefs = UserPreferences(app)
    private val scanner = ReceiptScanner(app)
    private val legacyImporter = LegacyDb3Importer(app)
    private val resolver = app.contentResolver

    val settings: StateFlow<UserSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    private val vehiclesOrNull: StateFlow<List<Vehicle>?> = vehicleDao.observeActive()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val vehicles: StateFlow<List<Vehicle>> = vehiclesOrNull
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeVehicle: StateFlow<Vehicle?> = combine(vehicles, settings) { list, s ->
        list.firstOrNull { it.id == s.activeVehicleId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val refills: StateFlow<List<Refill>> = activeVehicle
        .flatMapLatest { v -> if (v == null) flowOf(emptyList()) else refillDao.observeForVehicle(v.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val expenses: StateFlow<List<Expense>> = activeVehicle
        .flatMapLatest { v -> if (v == null) flowOf(emptyList()) else expenseDao.observeForVehicle(v.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val reminders: StateFlow<List<Reminder>> = activeVehicle
        .flatMapLatest { v -> if (v == null) flowOf(emptyList()) else reminderDao.observeForVehicle(v.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val knownStations: StateFlow<List<String>> = refillDao.observeStations()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _period = MutableStateFlow(StatsPeriod.MONTH)
    val period: StateFlow<StatsPeriod> = _period.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        viewModelScope.launch {
            _period.value = prefs.current().defaultPeriod
        }
    }

    private data class VehicleDataBundle(
        val loaded: Boolean,
        val vehicle: Vehicle?,
        val refills: List<Refill>,
        val expenses: List<Expense>,
        val reminders: List<Reminder>,
    )

    private val vehicleBundle: Flow<VehicleDataBundle> = combine(
        vehiclesOrNull,
        activeVehicle,
        refills,
        expenses,
        reminders,
    ) { vOrNull, active, r, e, rem ->
        VehicleDataBundle(
            loaded = vOrNull != null,
            vehicle = active,
            refills = r,
            expenses = e,
            reminders = rem,
        )
    }

    val dashboard: StateFlow<DashboardState> = combine(
        vehicleBundle,
        _period,
        settings,
    ) { bundle, p, s ->
        if (!bundle.loaded) return@combine DashboardState(loaded = false, period = p)
        val v = bundle.vehicle ?: return@combine DashboardState(loaded = true, vehicle = null, period = p)

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val range = TimeRange.forPeriod(p, today, zone)
        val prevRange = TimeRange.previousForPeriod(p, today, zone)

        val summary = TcoCalculator.summarize(v, bundle.refills, bundle.expenses, range)
        val prevSummary = prevRange?.let { TcoCalculator.summarize(v, bundle.refills, bundle.expenses, it) }
        val savings = SavingsCalculator.calculate(v, bundle.refills, range)
        val primaryPoints = ConsumptionCalculator.consumptionPoints(bundle.refills, v.powertrain.primaryFuel)
        val anomaly = ConsumptionCalculator.detectAnomaly(primaryPoints)
        val forecast = ForecastEngine.buildForecast(v, bundle.refills, bundle.expenses, zone, today)
        val deltas = ConsumptionCalculator.deltas(bundle.refills, zone)

        val latestOdo = listOfNotNull(
            bundle.refills.maxOfOrNull { it.odometer },
            bundle.expenses.mapNotNull { it.odometer }.maxOrNull(),
        ).maxOrNull()

        val evaluatedReminders = bundle.reminders
            .map { ReminderEngine.evaluate(it, latestOdo, today, zone) }
            .filter { it.urgency == ReminderUrgency.OVERDUE || it.urgency == ReminderUrgency.DUE_SOON }
            .sortedBy { it.urgency.ordinal }

        val hasAnyData = bundle.refills.isNotEmpty() || bundle.expenses.isNotEmpty()
        val backupDue = s.backupReminderEnabled && !s.autoBackupEnabled && hasAnyData &&
            (System.currentTimeMillis() - s.lastBackupAt > BACKUP_REMINDER_MS)

        DashboardState(
            loaded = true,
            vehicle = v,
            period = p,
            summary = summary,
            previous = prevSummary,
            savings = savings,
            anomaly = anomaly,
            forecast = forecast,
            dueReminders = evaluatedReminders,
            recentRefills = bundle.refills.take(4),
            recentExpenses = bundle.expenses.take(3),
            deltas = deltas,
            latestOdometer = latestOdo,
            backupDue = backupDue,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, DashboardState())

    fun setPeriod(p: StatsPeriod) {
        _period.value = p
    }

    // ---------- Vehicles ----------

    fun selectVehicle(id: Long) {
        viewModelScope.launch { prefs.setActiveVehicle(id) }
    }

    suspend fun loadVehicle(id: Long): Vehicle? = vehicleDao.getById(id)

    fun saveVehicle(vehicle: Vehicle, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = if (vehicle.id == 0L) {
                val id = vehicleDao.insert(vehicle)
                prefs.setActiveVehicle(id)
                id
            } else {
                vehicleDao.update(vehicle)
                vehicle.id
            }
            onDone(savedId)
        }
    }

    fun deleteVehicle(vehicle: Vehicle, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            vehicleDao.delete(vehicle)
            val remaining = vehicleDao.getAll().firstOrNull { !it.isArchived }
            prefs.setActiveVehicle(remaining?.id ?: 0L)
            onDone()
        }
    }

    // ---------- Refills & OCR ----------

    suspend fun loadRefill(id: Long): Refill? = refillDao.getById(id)

    fun saveRefill(refill: Refill, onDone: () -> Unit) {
        viewModelScope.launch {
            if (refill.id == 0L) refillDao.insert(refill) else refillDao.update(refill)
            onDone()
        }
    }

    fun deleteRefill(refill: Refill, onDone: () -> Unit) {
        viewModelScope.launch {
            refillDao.delete(refill)
            onDone()
        }
    }

    suspend fun scanReceipt(uri: Uri): Result<ParsedReceipt> = runCatching {
        scanner.scanUri(uri)
    }

    // ---------- Expenses ----------

    suspend fun loadExpense(id: Long): Expense? = expenseDao.getById(id)

    fun saveExpense(expense: Expense, onDone: () -> Unit) {
        viewModelScope.launch {
            if (expense.id == 0L) expenseDao.insert(expense) else expenseDao.update(expense)
            onDone()
        }
    }

    fun deleteExpense(expense: Expense, onDone: () -> Unit) {
        viewModelScope.launch {
            expenseDao.delete(expense)
            onDone()
        }
    }

    // ---------- Reminders ----------

    suspend fun loadReminder(id: Long): Reminder? = reminderDao.getById(id)

    fun saveReminder(reminder: Reminder, onDone: () -> Unit) {
        viewModelScope.launch {
            if (reminder.id == 0L) reminderDao.insert(reminder) else reminderDao.update(reminder)
            onDone()
        }
    }

    fun deleteReminder(reminder: Reminder, onDone: () -> Unit) {
        viewModelScope.launch {
            reminderDao.delete(reminder)
            onDone()
        }
    }

    fun completeReminder(
        reminder: Reminder,
        odometerKm: Int?,
        cost: Double?,
        serviceProvider: String = "",
    ) {
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val updated = ReminderEngine.markCompleted(reminder, odometerKm, today, zone)
            reminderDao.update(updated)
            if (cost != null && cost > 0.0) {
                expenseDao.insert(
                    Expense(
                        vehicleId = reminder.vehicleId,
                        timestamp = System.currentTimeMillis(),
                        category = reminder.category,
                        title = reminder.title,
                        amount = cost,
                        odometer = odometerKm,
                        serviceProvider = serviceProvider.trim(),
                    )
                )
            }
            notify("✓ ${reminder.title}")
        }
    }

    // ---------- Settings ----------

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(language)
            val locales = if (language.tag.isEmpty()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(language.tag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    fun setDefaultPeriod(period: StatsPeriod) {
        viewModelScope.launch {
            prefs.setDefaultPeriod(period)
            _period.value = period
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationsEnabled(enabled)
            val ctx = getApplication<Application>()
            if (enabled) ReminderCheckWorker.schedule(ctx) else ReminderCheckWorker.cancel(ctx)
        }
    }

    fun setAutoBackupFolder(treeUri: Uri) {
        viewModelScope.launch {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                resolver.takePersistableUriPermission(treeUri, flags)
            } catch (_: SecurityException) {
                // Some providers don't support persistable permissions; still store URI
            }
            prefs.setAutoBackup(enabled = true, treeUri = treeUri.toString())
            AutoBackupWorker.schedule(getApplication())
            notify("Auto-backup enabled")
        }
    }

    fun disableAutoBackup() {
        viewModelScope.launch {
            prefs.clearAutoBackupFolder()
            AutoBackupWorker.cancel(getApplication())
        }
    }

    // ---------- Backup & Import ----------

    fun exportFullBackup(uri: Uri) = runBusy {
        val data = FullBackupData(
            vehicles = vehicleDao.getAll(),
            refills = refillDao.getAll(),
            expenses = expenseDao.getAll(),
            reminders = reminderDao.getAll(),
        )
        writeText(uri, BackupFormat.toJson(data))
        prefs.recordBackupNow()
        notify("Backup saved (${data.vehicles.size} cars, ${data.refills.size} refills)")
    }

    fun restoreFullBackup(uri: Uri) = runBusy {
        val data = BackupFormat.fromJson(readText(uri))
        db.replaceAllData(data)
        data.vehicles.firstOrNull()?.let { prefs.setActiveVehicle(it.id) }
        notify("Restored ${data.vehicles.size} cars, ${data.refills.size} refills, ${data.expenses.size} expenses")
    }

    fun exportCsv(uri: Uri) = runBusy {
        val v = activeVehicle.value ?: throw IllegalStateException("No active vehicle")
        val csv = BackupFormat.toCsv(v, refillDao.getForVehicle(v.id), expenseDao.getAll().filter { it.vehicleId == v.id })
        writeText(uri, csv)
        notify("CSV exported for ${v.name}")
    }

    fun importPradoFuelJson(uri: Uri) = runBusy {
        val v = ensureTargetVehicle("Prado 150", PowertrainType.BIFUEL_LPG)
        val incoming = BackupFormat.fromPradoFuelJson(readText(uri), v.id)
        val added = insertDeduplicatedRefills(v.id, incoming)
        val skipped = incoming.size - added
        notify("Imported $added refills" + if (skipped > 0) " (skipped $skipped duplicates)" else "")
    }

    fun importLegacyDb3(uri: Uri) = runBusy {
        val v = ensureTargetVehicle("Prado 150", PowertrainType.BIFUEL_LPG)
        val incoming = legacyImporter.read(uri, v.id)
        val added = insertDeduplicatedRefills(v.id, incoming)
        val skipped = incoming.size - added
        notify("Imported $added refills" + if (skipped > 0) " (skipped $skipped duplicates)" else "")
    }

    private suspend fun ensureTargetVehicle(defaultName: String, powertrain: PowertrainType): Vehicle {
        activeVehicle.value?.let { return it }
        val created = Vehicle(name = defaultName, powertrain = powertrain)
        val id = vehicleDao.insert(created)
        prefs.setActiveVehicle(id)
        return created.copy(id = id)
    }

    private suspend fun insertDeduplicatedRefills(vehicleId: Long, incoming: List<Refill>): Int {
        val existing = refillDao.getForVehicle(vehicleId)
        val legacyIds = existing.mapNotNull { it.legacyId }.toSet()
        val keys = existing.map { Triple(it.timestamp, it.odometer, it.fuelType) }.toSet()
        val fresh = incoming.filter { r ->
            (r.legacyId == null || r.legacyId !in legacyIds) &&
                Triple(r.timestamp, r.odometer, r.fuelType) !in keys
        }
        if (fresh.isNotEmpty()) refillDao.insertAll(fresh)
        return fresh.size
    }

    fun backupFileName(): String = "autopulse_backup_${LocalDate.now()}.json"

    fun csvFileName(): String {
        val slug = (activeVehicle.value?.name ?: "vehicle").replace(Regex("[^a-zA-Z0-9а-яА-ЯіІїЇєЄ_-]+"), "_")
        return "autopulse_${slug}_${LocalDate.now()}.csv"
    }

    private fun runBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } catch (e: Exception) {
                notify("Error: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                _busy.value = false
            }
        }
    }

    private suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val out = resolver.openOutputStream(uri) ?: throw IllegalStateException("Cannot write file")
        out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private suspend fun readText(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = resolver.openInputStream(uri) ?: throw IllegalStateException("Cannot open file")
        input.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    fun notify(text: String) {
        _messages.trySend(text)
    }

    private companion object {
        const val BACKUP_REMINDER_MS = 30L * 24 * 60 * 60 * 1000
    }
}
