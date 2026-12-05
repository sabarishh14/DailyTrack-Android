package com.example.dailytrack_mobile.presentation.screens.settings

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dailytrack_mobile.data.local.datastore.DemoModeManager
import com.example.dailytrack_mobile.data.local.datastore.ThemeManager
import com.example.dailytrack_mobile.data.local.demo.DemoDataManager
import com.example.dailytrack_mobile.data.local.security.AppLockManager
import com.example.dailytrack_mobile.data.repository.ActivitiesRepository
import com.example.dailytrack_mobile.data.repository.InvestmentsRepository
import com.example.dailytrack_mobile.data.repository.MoneyRepository
import com.example.dailytrack_mobile.data.repository.SabdekhoRepository
import com.example.dailytrack_mobile.presentation.theme.AppTheme
import com.example.dailytrack_mobile.presentation.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.dailytrack_mobile.data.local.reminder.ReminderManager
import com.example.dailytrack_mobile.domain.reminder.ReminderScheduler
import com.example.dailytrack_mobile.notification.NotificationsHelper
import com.example.dailytrack_mobile.data.update.AppUpdateInfo
import com.example.dailytrack_mobile.data.update.AppUpdateManager
import com.example.dailytrack_mobile.data.update.UpdateDownloadProgress
import java.io.File
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SettingsVM @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val themeManager: ThemeManager,
    private val appLockManager: AppLockManager,
    private val demoModeManager: DemoModeManager,
    private val demoDataManager: DemoDataManager,
    private val reminderManager: ReminderManager? = null,
    private val reminderScheduler: ReminderScheduler? = null,
    private val moneyRepository: MoneyRepository? = null,
    private val activitiesRepository: ActivitiesRepository? = null,
    private val investmentsRepository: InvestmentsRepository? = null,
    private val sabdekhoRepository: SabdekhoRepository? = null,
    private val authRepository: com.example.dailytrack_mobile.data.repository.AuthRepository? = null,
    private val appUpdateManager: AppUpdateManager? = null,
    private val syncPreferencesManager: com.example.dailytrack_mobile.data.local.datastore.SyncPreferencesManager? = null
) : ViewModel() {

    constructor(
        context: Context,
        themeManager: ThemeManager,
        appLockManager: AppLockManager,
        demoModeManager: DemoModeManager,
        demoDataManager: DemoDataManager
    ) : this(
        context = context,
        themeManager = themeManager,
        appLockManager = appLockManager,
        demoModeManager = demoModeManager,
        demoDataManager = demoDataManager,
        reminderManager = null,
        reminderScheduler = null,
        moneyRepository = null,
        activitiesRepository = null,
        investmentsRepository = null,
        sabdekhoRepository = null,
        authRepository = null,
        appUpdateManager = null,
        syncPreferencesManager = null
    )

    private val _isInitialConfigLoaded = MutableStateFlow(themeManager.hasSyncCache())
    val isInitialConfigLoaded = _isInitialConfigLoaded.asStateFlow()

    private val _state = MutableStateFlow(
        SettingsState(
            selectedTheme = themeManager.getInitialTheme(),
            themeMode = themeManager.getInitialThemeMode(),
            withAmoled = themeManager.getInitialAmoled(),
            appFont = themeManager.getInitialFont(),
            isAppLockEnabled = appLockManager.isAppLockEnabledSync(),
            lockTimeout = appLockManager.getLockTimeoutSync(),
            letterboxdUsername = syncPreferencesManager?.getLetterboxdUsername().orEmpty()
        )
    )
    val state = _state.asStateFlow()

    init {
        // Fallback safeguard to ensure splash screen is never stuck indefinitely
        viewModelScope.launch {
            delay(1200)
            _isInitialConfigLoaded.value = true
        }

        // Listen for theme changes from DataStore on startup
        viewModelScope.launch {
            themeManager.themeFlow.collect { savedThemeName ->
                _state.update { it.copy(selectedTheme = themeManager.resolveTheme(savedThemeName)) }
                _isInitialConfigLoaded.value = true
            }
        }

        // Listen for theme mode changes (SYSTEM, LIGHT, DARK)
        viewModelScope.launch {
            themeManager.themeModeFlow.collect { savedModeName ->
                try {
                    _state.update { it.copy(themeMode = ThemeMode.valueOf(savedModeName)) }
                } catch (e: Exception) {
                    _state.update { it.copy(themeMode = ThemeMode.SYSTEM) }
                }
            }
        }

        // Listen for Amoled / True black changes
        viewModelScope.launch {
            themeManager.amoledFlow.collect { isAmoled ->
                _state.update { it.copy(withAmoled = isAmoled) }
            }
        }

        viewModelScope.launch {
            themeManager.fontFlow.collect { font ->
                _state.update { it.copy(appFont = font) }
            }
        }

        // Listen for app lock settings changes
        viewModelScope.launch {
            appLockManager.isAppLockEnabledFlow.collect { enabled ->
                _state.update { it.copy(isAppLockEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            appLockManager.lockTypeFlow.collect { lockType ->
                _state.update { it.copy(lockType = lockType) }
            }
        }

        viewModelScope.launch {
            appLockManager.lockTimeoutFlow.collect { timeout ->
                _state.update { it.copy(lockTimeout = timeout) }
            }
        }

        viewModelScope.launch {
            appLockManager.isBiometricWithPinEnabledFlow.collect { enabled ->
                _state.update { it.copy(isBiometricWithPinEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            appLockManager.hasCustomPinFlow.collect { hasPin ->
                _state.update { it.copy(hasCustomPin = hasPin) }
            }
        }

        // Listen for Demo Mode changes
        viewModelScope.launch {
            demoModeManager.isDemoModeEnabledFlow.collect { enabled ->
                _state.update { it.copy(isDemoModeEnabled = enabled) }
            }
        }

        // Listen for Reminder settings changes
        reminderManager?.let { rm ->
            viewModelScope.launch {
                rm.isReminderEnabledFlow.collect { enabled ->
                    _state.update { it.copy(isReminderEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                rm.reminderTimeFlow.collect { time ->
                    _state.update { it.copy(reminderTime = time) }
                }
            }
            viewModelScope.launch {
                rm.reminderDaysFlow.collect { days ->
                    _state.update { it.copy(reminderDays = days) }
                }
            }
        }

        authRepository?.let { repo ->
            viewModelScope.launch {
                repo.userEmailFlow.collect { email ->
                    _state.update { it.copy(loggedInUserEmail = email) }
                }
            }
            viewModelScope.launch {
                repo.userNameFlow.collect { name ->
                    _state.update { it.copy(loggedInUserName = name) }
                }
            }
            viewModelScope.launch {
                repo.isAdminFlow.collect { isAdmin ->
                    _state.update { it.copy(isUserAdmin = isAdmin) }
                }
            }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnThemeChanged -> {
                viewModelScope.launch {
                    themeManager.saveTheme(action.newTheme.name)
                }
            }
            is SettingsAction.OnThemeModeChanged -> {
                viewModelScope.launch {
                    themeManager.saveThemeMode(action.newMode.name)
                }
            }
            is SettingsAction.OnAmoledToggled -> {
                viewModelScope.launch {
                    themeManager.saveAmoled(action.enabled)
                }
            }
            is SettingsAction.OnFontChanged -> {
                viewModelScope.launch {
                    themeManager.saveFont(action.font)
                }
            }
            is SettingsAction.OnBackClicked -> {
                // Navigation is hoisted to the Screen composable
            }
            is SettingsAction.OnAppLockToggled -> {
                viewModelScope.launch {
                    appLockManager.setAppLockEnabled(action.enabled)
                }
            }
            is SettingsAction.OnLockTypeSelected -> {
                viewModelScope.launch {
                    appLockManager.setLockType(action.lockType)
                }
            }
            is SettingsAction.OnLockTimeoutSelected -> {
                viewModelScope.launch {
                    appLockManager.setLockTimeout(action.timeout)
                }
            }
            is SettingsAction.OnSaveCustomPin -> {
                viewModelScope.launch {
                    appLockManager.savePin(action.pin)
                    appLockManager.setAppLockEnabled(true)
                }
            }
            is SettingsAction.OnBiometricWithPinToggled -> {
                viewModelScope.launch {
                    appLockManager.setBiometricWithPinEnabled(action.enabled)
                }
            }
            is SettingsAction.OnDemoModeToggled -> {
                viewModelScope.launch {
                    demoModeManager.setDemoModeEnabled(action.enabled)
                }
            }
            is SettingsAction.OnResetDemoDataClicked -> {
                viewModelScope.launch {
                    demoDataManager.resetDemoData()
                }
            }
            is SettingsAction.OnForceSyncClicked -> {
                forceSyncAllPages()
            }
            is SettingsAction.OnSyncScreenOpened -> {
                refreshPendingSheetSyncCount()
            }

            is SettingsAction.OnPushTransactionsToSheets -> {
                if (!_state.value.sheetTransactionSync.isRunning) pushTransactionsToSheets()
            }

            is SettingsAction.OnPushInvestmentsToSheets -> {
                if (!_state.value.sheetInvestmentSync.isRunning) pushInvestmentsToSheets()
            }

            is SettingsAction.OnReconcileBalances -> {
                if (!_state.value.balanceReconcile.isRunning) reconcileBalances()
            }

            is SettingsAction.OnReconcileBalancesSheetVisible -> {
                _state.update { it.copy(showReconcileBalancesSheet = action.visible, reconcileNote = null) }
                if (action.visible) loadReconcileAccounts()
            }

            is SettingsAction.OnSetRealBalance -> setRealBalance(action.account, action.real)

            is SettingsAction.OnLetterboxdDialogVisible -> {
                _state.update { it.copy(isLetterboxdDialogVisible = action.visible) }
            }

            is SettingsAction.OnLetterboxdSyncStarted -> {
                if (!_state.value.letterboxdSync.isRunning) syncLetterboxd(action.username)
            }

            is SettingsAction.OnLetterboxdExportPicked -> {
                if (!_state.value.letterboxdImport.isRunning) importLetterboxdExport(action.uri)
            }

            is SettingsAction.OnServerStatusClicked -> {
                checkServerStatus()
            }
            is SettingsAction.OnReminderToggled -> {
                viewModelScope.launch {
                    reminderManager?.setReminderEnabled(action.enabled)
                    if (action.enabled) {
                        val time = runCatching { LocalTime.parse(_state.value.reminderTime) }.getOrDefault(LocalTime.of(21, 0))
                        reminderScheduler?.scheduleReminder(time, _state.value.reminderDays)
                    } else {
                        reminderScheduler?.cancelReminder()
                    }
                }
            }
            is SettingsAction.OnReminderTimeChanged -> {
                viewModelScope.launch {
                    val timeStr = action.time.toString()
                    reminderManager?.setReminderTime(timeStr)
                    if (_state.value.isReminderEnabled) {
                        reminderScheduler?.scheduleReminder(action.time, _state.value.reminderDays)
                    }
                }
            }
            is SettingsAction.OnReminderDayToggled -> {
                viewModelScope.launch {
                    val currentDays = _state.value.reminderDays
                    val newDays = if (currentDays.contains(action.day)) {
                        currentDays - action.day
                    } else {
                        currentDays + action.day
                    }
                    reminderManager?.setReminderDays(newDays)
                    if (_state.value.isReminderEnabled) {
                        val time = runCatching { LocalTime.parse(_state.value.reminderTime) }.getOrDefault(LocalTime.of(21, 0))
                        reminderScheduler?.scheduleReminder(time, newDays)
                    }
                }
            }
            is SettingsAction.OnSendTestNotification -> {
                NotificationsHelper(context).showReminderNotification()
            }
            is SettingsAction.OnLogoutClicked -> {
                viewModelScope.launch {
                    authRepository?.logout()
                }
            }
            is SettingsAction.OnCheckForUpdatesClicked -> {
                checkForUpdates()
            }
            is SettingsAction.OnStartUpdateDownload -> {
                startUpdateDownload()
            }
            is SettingsAction.OnInstallDownloadedApk -> {
                installDownloadedApk()
            }
            is SettingsAction.OnDismissInstallPermissionDialog -> {
                _state.update { it.copy(showInstallPermissionDialog = false) }
            }
            is SettingsAction.OnOpenInstallPermissionSettings -> {
                _state.update { it.copy(showInstallPermissionDialog = false) }
                val updateMgr = appUpdateManager ?: AppUpdateManager(context)
                updateMgr.openInstallPermissionSettings()
            }
        }
    }

    private fun checkForUpdates() {
        if (_state.value.updateStatus == UpdateStatus.CHECKING || _state.value.updateStatus == UpdateStatus.DOWNLOADING) return
        val updateMgr = appUpdateManager ?: AppUpdateManager(context)
        viewModelScope.launch {
            _state.update { it.copy(updateStatus = UpdateStatus.CHECKING, updateErrorMessage = null) }
            val result = updateMgr.checkForUpdates()
            result.fold(
                onSuccess = { updateInfo ->
                    if (updateInfo == null) {
                        _state.update {
                            it.copy(
                                updateStatus = UpdateStatus.UP_TO_DATE,
                                latestUpdateInfo = null
                            )
                        }
                    } else if (updateInfo.isUpdateAvailable) {
                        _state.update {
                            it.copy(
                                updateStatus = UpdateStatus.UPDATE_AVAILABLE,
                                latestUpdateInfo = updateInfo
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(
                                updateStatus = UpdateStatus.UP_TO_DATE,
                                latestUpdateInfo = updateInfo
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            updateStatus = UpdateStatus.ERROR,
                            updateErrorMessage = error.localizedMessage ?: "Failed to check for updates"
                        )
                    }
                }
            )
        }
    }

    private fun startUpdateDownload() {
        val updateInfo = _state.value.latestUpdateInfo ?: return
        val updateMgr = appUpdateManager ?: AppUpdateManager(context)
        viewModelScope.launch {
            _state.update {
                it.copy(
                    updateStatus = UpdateStatus.DOWNLOADING,
                    downloadProgress = 0f,
                    downloadedBytesText = "Connecting to server...",
                    updateErrorMessage = null
                )
            }
            try {
                updateMgr.downloadApk(updateInfo.downloadUrl, updateInfo.fileName).collect { progress ->
                    when (progress) {
                        is UpdateDownloadProgress.Progress -> {
                            val mbDownloaded = progress.bytesDownloaded.toDouble() / (1024 * 1024)
                            val totalMb = progress.totalBytes.toDouble() / (1024 * 1024)
                            val text = if (progress.totalBytes > 0) {
                                String.format(Locale.US, "%.1f MB / %.1f MB (%.0f%%)", mbDownloaded, totalMb, progress.progressPercent * 100)
                            } else {
                                String.format(Locale.US, "%.1f MB downloaded", mbDownloaded)
                            }
                            _state.update {
                                it.copy(
                                    downloadProgress = progress.progressPercent,
                                    downloadedBytesText = text
                                )
                            }
                        }
                        is UpdateDownloadProgress.Completed -> {
                            _state.update {
                                it.copy(
                                    updateStatus = UpdateStatus.READY_TO_INSTALL,
                                    downloadedApkFile = progress.apkFile,
                                    downloadProgress = 1f,
                                    downloadedBytesText = "Download complete"
                                )
                            }
                            // Auto-trigger installation prompt
                            installDownloadedApk(progress.apkFile)
                        }
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        updateStatus = UpdateStatus.ERROR,
                        updateErrorMessage = e.localizedMessage ?: "Download failed"
                    )
                }
            }
        }
    }

    private fun installDownloadedApk(file: File? = _state.value.downloadedApkFile) {
        val apkFile = file ?: _state.value.downloadedApkFile ?: return
        val updateMgr = appUpdateManager ?: AppUpdateManager(context)
        if (!updateMgr.canInstallPackages()) {
            _state.update { it.copy(showInstallPermissionDialog = true) }
            return
        }
        try {
            updateMgr.installApk(apkFile)
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    updateStatus = UpdateStatus.ERROR,
                    updateErrorMessage = "Failed to launch installer: ${e.localizedMessage}"
                )
            }
        }
    }

    private fun checkServerStatus() {
        if (_state.value.isRefreshingServerStatus) return
        viewModelScope.launch {
            _state.update { it.copy(isRefreshingServerStatus = true, serverStatusResult = null) }
            val result = moneyRepository?.checkHealth()?.getOrNull() ?: false
            _state.update { it.copy(isRefreshingServerStatus = false, serverStatusResult = result) }
        }
    }

    // -------------------------------------------------------------------------
    // Outbound syncs & reconciliation
    //
    // Each is a one-shot manual action reporting into its own [SyncTaskState],
    // so a slow Sheets push never blocks the reconcile row next to it.
    // -------------------------------------------------------------------------

    private fun refreshPendingSheetSyncCount() {
        val repository = moneyRepository ?: return
        viewModelScope.launch {
            repository.getPendingSheetSyncCount().onSuccess { count ->
                _state.update { it.copy(pendingSheetSyncCount = count) }
            }
        }
    }

    private fun pushTransactionsToSheets() {
        val repository = moneyRepository ?: return
        viewModelScope.launch {
            _state.update {
                it.copy(sheetTransactionSync = SyncTaskState(isRunning = true, message = "Pushing to Sheets..."))
            }
            repository.syncTransactionsToSheets { syncedSoFar, _ ->
                _state.update {
                    it.copy(
                        sheetTransactionSync = it.sheetTransactionSync.copy(
                            message = "Pushed $syncedSoFar so far..."
                        )
                    )
                }
            }.onSuccess { total ->
                _state.update {
                    it.copy(
                        sheetTransactionSync = SyncTaskState(
                            isRunning = false,
                            isSuccess = true,
                            message = if (total == 0) "Already up to date"
                                      else "Pushed $total transaction" + (if (total == 1) "" else "s")
                        ),
                        pendingSheetSyncCount = 0
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        sheetTransactionSync = SyncTaskState(
                            isRunning = false,
                            isSuccess = false,
                            message = error.message ?: "Sheets push failed"
                        )
                    )
                }
                refreshPendingSheetSyncCount()
            }
        }
    }

    private fun pushInvestmentsToSheets() {
        val repository = moneyRepository ?: return
        viewModelScope.launch {
            _state.update {
                it.copy(sheetInvestmentSync = SyncTaskState(isRunning = true, message = "Pushing snapshots..."))
            }
            repository.syncInvestmentsToSheets()
                .onSuccess { message ->
                    _state.update {
                        it.copy(sheetInvestmentSync = SyncTaskState(isRunning = false, isSuccess = true, message = message))
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            sheetInvestmentSync = SyncTaskState(
                                isRunning = false,
                                isSuccess = false,
                                message = error.message ?: "Investment push failed"
                            )
                        )
                    }
                }
        }
    }

    private fun reconcileBalances() {
        val repository = moneyRepository ?: return
        viewModelScope.launch {
            _state.update {
                it.copy(balanceReconcile = SyncTaskState(isRunning = true, message = "Scanning screenshots..."))
            }
            repository.reconcileBalancesFromScreenshots()
                .onSuccess { message ->
                    _state.update {
                        it.copy(balanceReconcile = SyncTaskState(isRunning = false, isSuccess = true, message = message))
                    }
                    if (_state.value.showReconcileBalancesSheet) loadReconcileAccounts(forceRefresh = true)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            balanceReconcile = SyncTaskState(
                                isRunning = false,
                                isSuccess = false,
                                message = error.message ?: "Could not scan screenshots"
                            )
                        )
                    }
                }
        }
    }

    private fun setRealBalance(account: String, real: Double?) {
        val repository = moneyRepository ?: return
        viewModelScope.launch {
            repository.setRealBalance(account, real)
                .onSuccess {
                    val currency = _state.value.reconcileAccounts.firstOrNull { it.account == account }?.currency
                    _state.update { s ->
                        s.copy(
                            reconcileAccounts = s.reconcileAccounts.map { if (it.account == account) it.copy(realBalance = real) else it },
                            reconcileNote = if (real == null) "$account: real balance cleared"
                            else "$account: real balance set to ${com.example.dailytrack_mobile.presentation.util.formatMoney(real, currency ?: "INR")}"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(reconcileNote = e.message ?: "Couldn't save the real balance") } }
        }
    }

    private fun loadReconcileAccounts(forceRefresh: Boolean = false) {
        val repository = moneyRepository ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingReconcileAccounts = true) }
            repository.getAccounts(forceRefresh = forceRefresh)
                .onSuccess { accounts ->
                    _state.update {
                        it.copy(
                            isLoadingReconcileAccounts = false,
                            reconcileAccounts = accounts
                                .filter { dto -> dto.balanceTracked }
                                .map { dto ->
                                    com.example.dailytrack_mobile.presentation.screens.money.AccountInfo(
                                        account = dto.account,
                                        balance = dto.balance ?: 0.0,
                                        realBalance = dto.realBalance,
                                        balanceTracked = dto.balanceTracked,
                                        currency = dto.currency,
                                        inrRate = dto.inrRate
                                    )
                                }
                        )
                    }
                }
                .onFailure {
                    _state.update { it.copy(isLoadingReconcileAccounts = false) }
                }
        }
    }

    private fun importLetterboxdExport(uri: android.net.Uri) {
        val repository = sabdekhoRepository ?: return
        viewModelScope.launch {
            _state.update { it.copy(letterboxdImport = SyncTaskState(isRunning = true, message = "Reading your export...")) }
            val picked = withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val name = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "letterboxd.zip"
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Couldn't open that file")
                    if (bytes.size > 20 * 1024 * 1024) error("That file is too big for a Letterboxd export")
                    name to bytes
                }
            }
            picked.onFailure { error ->
                _state.update { it.copy(letterboxdImport = SyncTaskState(isSuccess = false, message = error.message ?: "Couldn't read that file")) }
                return@launch
            }
            val (name, bytes) = picked.getOrThrow()
            repository.importLetterboxdExport(bytes, name) { progress ->
                _state.update { it.copy(letterboxdImport = it.letterboxdImport.copy(message = progress)) }
            }
                .onSuccess { message ->
                    _state.update { it.copy(letterboxdImport = SyncTaskState(isRunning = false, isSuccess = true, message = message)) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(letterboxdImport = SyncTaskState(isRunning = false, isSuccess = false, message = error.message ?: "Import failed"))
                    }
                }
        }
    }

    private fun syncLetterboxd(username: String) {
        val repository = sabdekhoRepository ?: return
        val handle = username.trim()
        if (handle.isBlank()) {
            _state.update {
                it.copy(letterboxdSync = SyncTaskState(isSuccess = false, message = "Enter your Letterboxd username"))
            }
            return
        }

        syncPreferencesManager?.setLetterboxdUsername(handle)
        viewModelScope.launch {
            _state.update {
                it.copy(
                    letterboxdUsername = handle,
                    isLetterboxdDialogVisible = false,
                    letterboxdSync = SyncTaskState(isRunning = true, message = "Fetching your feed...")
                )
            }
            repository.syncLetterboxd(handle) { progress ->
                _state.update { it.copy(letterboxdSync = it.letterboxdSync.copy(message = progress)) }
            }
                .onSuccess { message ->
                    _state.update {
                        it.copy(letterboxdSync = SyncTaskState(isRunning = false, isSuccess = true, message = message))
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            letterboxdSync = SyncTaskState(
                                isRunning = false,
                                isSuccess = false,
                                message = error.message ?: "Letterboxd import failed"
                            )
                        )
                    }
                }
        }
    }

    private fun forceSyncAllPages() {
        if (_state.value.isSyncing) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSyncing = true,
                    syncStatusMessage = "Syncing all pages...",
                    syncStepDescription = "Connecting to server..."
                )
            }

            try {
                withContext(Dispatchers.IO) {
                    if (demoModeManager.isDemoModeEnabled()) {
                        _state.update { it.copy(syncStepDescription = "Re-hydrating demo workspace...") }
                        delay(600)
                        demoDataManager.notifyDataUpdated()
                    } else {
                        _state.update { it.copy(syncStepDescription = "Fetching latest accounts, transactions, and portfolio...") }

                        // Parallel re-hydration of all API endpoints across domains with forceRefresh = true
                        coroutineScope {
                            val moneyDeferred = async {
                                runCatching {
                                    moneyRepository?.getAccounts(forceRefresh = true)?.getOrThrow()
                                    moneyRepository?.getTransactions(limit = 100, offset = 0, forceRefresh = true)?.getOrThrow()
                                    moneyRepository?.getCategories(forceRefresh = true)?.getOrThrow()
                                }
                            }
                            val activitiesDeferred = async {
                                runCatching {
                                    activitiesRepository?.getPhysicalActivities(forceRefresh = true)?.getOrThrow()
                                }
                            }
                            val investmentsDeferred = async {
                                runCatching {
                                    investmentsRepository?.getFullPortfolio(forceRefresh = true)?.getOrThrow()
                                }
                            }
                            val sabdekhoDeferred = async {
                                runCatching {
                                    sabdekhoRepository?.getMediaLibrary(
                                        limit = 60,
                                        offset = 0,
                                        type = "all",
                                        status = "WATCHING",
                                        forceRefresh = true
                                    )?.getOrThrow()
                                }
                            }

                            val moneyRes = moneyDeferred.await()
                            val activitiesRes = activitiesDeferred.await()
                            val investmentsRes = investmentsDeferred.await()
                            val sabdekhoRes = sabdekhoDeferred.await()

                            val failures = listOfNotNull(
                                moneyRes?.exceptionOrNull()?.let { "Money: ${it.message}" },
                                activitiesRes?.exceptionOrNull()?.let { "Activities: ${it.message}" },
                                investmentsRes?.exceptionOrNull()?.let { "Investments: ${it.message}" },
                                sabdekhoRes?.exceptionOrNull()?.let { "Sabdekho: ${it.message}" }
                            )

                            if (failures.size == 4) {
                                throw Exception("All services failed to respond: ${failures.first()}")
                            }

                            _state.update { it.copy(syncStepDescription = "Re-hydrating application pages...") }

                            // Trigger data update flow so all active ViewModels re-hydrate with fresh cached data
                            demoDataManager.notifyDataUpdated()
                            delay(300)

                            if (failures.isNotEmpty()) {
                                throw Exception("Partial sync: ${failures.joinToString(", ")}")
                            }
                        }
                    }
                }

                val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
                val timeStr = timeFormat.format(Date())
                _state.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusMessage = "Synced at $timeStr",
                        isLastSyncSuccess = true,
                        syncStepDescription = null
                    )
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "All pages re-hydrated successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                val isPartial = e.message?.startsWith("Partial sync") == true
                val msg = if (isPartial) e.message ?: "Partial sync" else "Sync failed: ${e.localizedMessage ?: "Unknown error"}"
                _state.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusMessage = msg,
                        isLastSyncSuccess = isPartial,
                        syncStepDescription = null
                    )
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}


class SettingsVMFactory(
    private val context: Context,
    private val themeManager: ThemeManager,
    private val appLockManager: AppLockManager,
    private val demoModeManager: DemoModeManager,
    private val demoDataManager: DemoDataManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsVM::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsVM(context, themeManager, appLockManager, demoModeManager, demoDataManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}