package com.finsure.mobile.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import com.finsure.mobile.core.haptics.HapticIntensity
import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.SecureCredentialStore
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.core.sms.SmsIngestClient
import com.finsure.mobile.core.sms.readRecentInbox
import com.finsure.mobile.core.util.BackupIo
import com.finsure.mobile.data.model.ApplyCategorizationResultDto
import com.finsure.mobile.data.model.CategoryRuleDto
import com.finsure.mobile.data.model.ConnectorStatusDto
import com.finsure.mobile.data.model.IngestEventDto
import com.finsure.mobile.data.model.ProviderCardDto
import com.finsure.mobile.data.model.RulePreviewResultDto
import com.finsure.mobile.data.repository.AdminBackupRepository
import com.finsure.mobile.data.repository.AppearanceRepository
import com.finsure.mobile.data.repository.CategoriesRepository
import com.finsure.mobile.data.repository.ConnectionsRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import com.finsure.mobile.data.repository.SettingsRepository
import com.finsure.mobile.data.repository.SmsIngestRepository
import com.finsure.mobile.data.repository.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SettingsUiState(
    val hasDob: Boolean = false,
    val providers: List<ProviderCardDto> = emptyList(),
    val connectors: Map<String, ConnectorStatusDto> = emptyMap(),
    val rules: List<CategoryRuleDto> = emptyList(),
    val standardCategories: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val busyId: String? = null,
    val isApplyingRules: Boolean = false,
    val isRetryingSms: Boolean = false,
    val isLoadingSmsActivity: Boolean = false,
    val smsEvents: List<IngestEventDto> = emptyList(),
    val cachedSmsToken: String? = null,
    val zerodhaSessionExpired: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val connectionsRepository: ConnectionsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val preferences: PreferencesRepository,
    private val smsIngest: SmsIngestRepository,
    private val smsClient: SmsIngestClient,
    private val credentialStore: SecureCredentialStore,
    private val adminBackupRepository: AdminBackupRepository,
    private val appearanceRepository: AppearanceRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = preferences.themeModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.DARK,
    )

    val themeSwitchingEnabled: StateFlow<Boolean> = appearanceRepository.themeSwitchingEnabled

    val isPrivacyMasked: StateFlow<Boolean> = preferences.isPrivacyMaskedState

    val isScreenPrivacy: StateFlow<Boolean> = preferences.isScreenPrivacyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val isBiometricLockEnabled: StateFlow<Boolean> = preferences.isBiometricLockEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val isHapticsEnabled: StateFlow<Boolean> = preferences.isHapticsEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    val hapticIntensity: StateFlow<HapticIntensity> = preferences.hapticIntensityFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HapticIntensity.BALANCED,
    )

    val isSoundEnabled: StateFlow<Boolean> = preferences.isSoundEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val isAutoForwardSms: StateFlow<Boolean> = preferences.isAutoForwardSmsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val alertsEnabled: StateFlow<Boolean> = preferences.alertsEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    /** Starts true so the first-launch notification prompt never flashes before prefs load. */
    val notificationsAsked: StateFlow<Boolean> = preferences.notificationsAskedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    init {
        refresh()
        viewModelScope.launch {
            val token = credentialStore.loadSmsToken()
            _uiState.update { it.copy(cachedSmsToken = token) }
        }
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            coroutineScope {
                val secretsD = async { settingsRepository.statementSecretsStatus() }
                val connectionsD = async { connectionsRepository.connections() }
                val rulesD = async { categoriesRepository.rules() }
                val standardD = async { categoriesRepository.standard() }
                val growwD = async { connectionsRepository.connectorStatus("groww") }
                val mfcD = async { connectionsRepository.connectorStatus("mfcentral") }
                val zerodhaD = async { connectionsRepository.connectorStatus("zerodha") }

                val secrets = secretsD.await()
                val connections = connectionsD.await()
                val rules = rulesD.await()
                val standard = standardD.await()
                val loadedConnectors = buildMap {
                    growwD.await().getOrNull()?.let { put("groww", it) }
                    mfcD.await().getOrNull()?.let { put("mfcentral", it) }
                    zerodhaD.await().getOrNull()?.let { put("zerodha", it) }
                }

                _uiState.update {
                    val zerodhaNowConnected = loadedConnectors["zerodha"]?.tokenConnected == true
                    it.copy(
                        hasDob = secrets.getOrNull()?.hasDob ?: it.hasDob,
                        providers = connections.getOrNull()?.providers ?: it.providers,
                        connectors = if (loadedConnectors.isNotEmpty()) loadedConnectors else it.connectors,
                        zerodhaSessionExpired = !zerodhaNowConnected && it.zerodhaSessionExpired,
                        rules = rules.getOrNull() ?: it.rules,
                        standardCategories = standard.getOrNull() ?: it.standardCategories,
                        isLoading = false,
                        errorMessage = listOfNotNull(
                            connections.exceptionOrNull(),
                            secrets.exceptionOrNull(),
                            rules.exceptionOrNull(),
                            standard.exceptionOrNull(),
                        ).firstOrNull()?.userMessage(),
                    )
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun showFeedback(message: String) {
        _uiState.update { it.copy(feedbackMessage = message, errorMessage = null) }
    }

    fun setThemeMode(mode: ThemeMode) {
        if (!appearanceRepository.themeSwitchingEnabled.value) return
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setThemeSwitchingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appearanceRepository.setThemeSwitchingEnabled(enabled).fold(
                onSuccess = {
                    showFeedback(
                        if (it.themeSwitchingEnabled) {
                            "Users can switch theme"
                        } else {
                            "Theme switching turned off — everyone stays on dark"
                        },
                    )
                },
                onFailure = { showFeedback(it.userMessage()) },
            )
        }
    }

    fun setPrivacyMasked(masked: Boolean) {
        viewModelScope.launch { preferences.setPrivacyMasked(masked) }
    }

    fun setScreenPrivacy(enabled: Boolean) {
        viewModelScope.launch { preferences.setScreenPrivacy(enabled) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBiometricLockEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        viewModelScope.launch { preferences.setHapticIntensity(intensity) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSoundEnabled(enabled) }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setAlertsEnabled(enabled) }
    }

    fun markNotificationsAsked() {
        viewModelScope.launch { preferences.setNotificationsAsked(true) }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            settingsRepository.changePassword(currentPassword, newPassword).fold(
                onSuccess = {
                    _uiState.update { it.copy(feedbackMessage = "Password updated") }
                    onSuccess()
                },
                onFailure = { err -> onError(err.userMessage()) },
            )
        }
    }

    fun saveDob(dobIso: String, onDone: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            settingsRepository.setStatementDob(dobIso).fold(
                onSuccess = {
                    _uiState.update { it.copy(hasDob = true, feedbackMessage = "Statement DOB saved") }
                    onDone()
                },
                onFailure = { err -> onError(err.userMessage()) },
            )
        }
    }

    fun clearDob(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.clearStatementDob().fold(
                onSuccess = {
                    _uiState.update { it.copy(hasDob = false, feedbackMessage = "Statement DOB cleared") }
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun syncConnection(connectionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = connectionId, errorMessage = null) }
            connectionsRepository.syncNow(connectionId).fold(
                onSuccess = {
                    _uiState.update { it.copy(busyId = null, feedbackMessage = "Sync completed") }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun toggleAutoSync(connectionId: String, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = connectionId) }
            connectionsRepository.setAutoSync(connectionId, enabled).fold(
                onSuccess = {
                    _uiState.update { it.copy(busyId = null) }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun disconnectConnection(connectionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = connectionId) }
            connectionsRepository.disconnect(connectionId).fold(
                onSuccess = {
                    _uiState.update { it.copy(busyId = null, feedbackMessage = "Connection removed") }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun syncConnector(key: String, label: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = "conn_$key", errorMessage = null) }
            connectionsRepository.syncConnector(key).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            busyId = null,
                            zerodhaSessionExpired = key != "zerodha" && it.zerodhaSessionExpired,
                            feedbackMessage = "$label synced",
                        )
                    }
                    refresh()
                },
                onFailure = { err ->
                    val isUnauthorized = (err as? ApiException)?.error == ApiError.Unauthorized
                    if (key == "zerodha" && isUnauthorized) {
                        _uiState.update { state ->
                            val updatedConnectors = state.connectors.toMutableMap()
                            updatedConnectors["zerodha"]?.let { current ->
                                updatedConnectors["zerodha"] = current.copy(tokenConnected = false)
                            }
                            state.copy(
                                busyId = null,
                                zerodhaSessionExpired = true,
                                connectors = updatedConnectors,
                                errorMessage = "Zerodha Kite session expired — tap Sign in to Kite to renew.",
                            )
                        }
                    } else {
                        _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                    }
                },
            )
        }
    }

    fun signInToZerodha(onOpenUrl: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = "conn_zerodha", errorMessage = null, feedbackMessage = null) }
            connectionsRepository.zerodhaLoginUrl().fold(
                onSuccess = { url ->
                    _uiState.update { it.copy(busyId = null) }
                    onOpenUrl(url)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun disconnectConnector(key: String, label: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = "conn_$key", errorMessage = null) }
            connectionsRepository.disconnectConnector(key).fold(
                onSuccess = {
                    _uiState.update { it.copy(busyId = null, feedbackMessage = "$label disconnected") }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun createCategoryRule(
        pattern: String,
        category: String,
        patternType: String,
        amountMin: String = "",
        amountMax: String = "",
        merchantClean: String = "",
        onDone: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            categoriesRepository.createRule(
                pattern, category, patternType, merchantClean = merchantClean, amountMin = amountMin, amountMax = amountMax,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(feedbackMessage = "Rule added") }
                    refresh()
                    onDone()
                },
                onFailure = { err -> onError(err.userMessage()) },
            )
        }
    }

    fun deleteCategoryRule(ruleId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyId = ruleId) }
            categoriesRepository.deleteRule(ruleId).fold(
                onSuccess = {
                    _uiState.update { it.copy(busyId = null, feedbackMessage = "Rule deleted") }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyId = null, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun applyCategorization(fromDate: String = "", toDate: String = "") {
        if (!com.finsure.mobile.feature.settings.validWindow(fromDate, toDate)) {
            _uiState.update { it.copy(errorMessage = "Use real dates, and keep the start on or before the end.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingRules = true, errorMessage = null) }
            categoriesRepository.applyRules(useLlm = false, fromDate = fromDate, toDate = toDate).fold(
                onSuccess = { res: ApplyCategorizationResultDto ->
                    _uiState.update {
                        it.copy(
                            isApplyingRules = false,
                            feedbackMessage = "Categorized ${res.totalUpdated} transaction(s)",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isApplyingRules = false, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun onSmsPermissionDenied() {
        _uiState.update {
            it.copy(errorMessage = "SMS permission is needed to forward bank SMS to FinOS.")
        }
    }

    fun setAutoForwardSms(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                preferences.setAutoForwardSms(false)
                _uiState.update { it.copy(feedbackMessage = "Auto-forward bank SMS disabled") }
                return@launch
            }
            val key = smsIngest.token().getOrElse { err ->
                _uiState.update { it.copy(errorMessage = "Couldn't enable live SMS: ${err.userMessage()}") }
                return@launch
            }
            credentialStore.saveSmsToken(key)
            _uiState.update { it.copy(cachedSmsToken = key) }
            smsIngest.senderPatterns(key).onSuccess { patterns ->
                credentialStore.saveSmsSenderPatterns(patterns)
            }
            preferences.setAutoForwardSms(true)
            _uiState.update {
                it.copy(feedbackMessage = "Auto-forward enabled for incoming bank SMS", errorMessage = null)
            }
        }
    }

    /**
     * Backfills the last 7 days of inbox SMS. The caller owns the READ_SMS permission
     * prompt; the inbox is read here, off the main thread, only after this is called.
     */
    fun retryRecentSms(context: Context, days: Int = 7) {
        if (_uiState.value.isRetryingSms) return
        _uiState.update { it.copy(isRetryingSms = true, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            val messages = withContext(Dispatchers.IO) { readRecentInbox(context, days) }
            val key = smsIngest.token().getOrElse { err ->
                _uiState.update { it.copy(isRetryingSms = false, errorMessage = err.userMessage()) }
                return@launch
            }
            credentialStore.saveSmsToken(key)
            _uiState.update { it.copy(cachedSmsToken = key) }
            smsIngest.senderPatterns(key).onSuccess { patterns ->
                credentialStore.saveSmsSenderPatterns(patterns)
            }
            if (messages.isEmpty()) {
                _uiState.update {
                    it.copy(isRetryingSms = false, feedbackMessage = "No SMS in the last $days days.")
                }
                return@launch
            }
            val result = smsClient.ingest(messages, key)
            _uiState.update {
                it.copy(
                    isRetryingSms = false,
                    feedbackMessage = result.error ?: buildString {
                        append("Sent ${result.forwarded} of ${result.matched} bank SMS")
                        if (result.failed > 0) append(", ${result.failed} failed")
                        if (result.skipped > 0) append(" (${result.skipped} skipped)")
                    },
                    errorMessage = result.error,
                )
            }
        }
    }

    fun loadSmsActivity() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSmsActivity = true) }
            smsIngest.activity(channel = "sms", limit = 40).fold(
                onSuccess = { events ->
                    _uiState.update { it.copy(isLoadingSmsActivity = false, smsEvents = events) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoadingSmsActivity = false, errorMessage = err.userMessage())
                    }
                },
            )
        }
    }

    fun retrySmsEvent(eventId: String) {
        viewModelScope.launch {
            smsIngest.retryEvent(eventId).fold(
                onSuccess = {
                    _uiState.update { it.copy(feedbackMessage = "Retried SMS event") }
                    loadSmsActivity()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun previewCategoryRule(
        pattern: String,
        patternType: String,
        onResult: (RulePreviewResultDto) -> Unit,
        onError: (String) -> Unit,
        merchantClean: String = "",
        amountMin: String = "",
        amountMax: String = "",
    ) {
        viewModelScope.launch {
            categoriesRepository.previewRule(
                pattern,
                patternType,
                merchantClean = merchantClean,
                amountMin = amountMin,
                amountMax = amountMax,
            ).fold(
                onSuccess = onResult,
                onFailure = { err -> onError(err.userMessage()) },
            )
        }
    }

    fun exportBackupZip(onBytes: (ByteArray) -> Unit) {
        viewModelScope.launch {
            adminBackupRepository.downloadBackupZip().fold(
                onSuccess = { bytes -> onBytes(bytes) },
                onFailure = { err -> _uiState.update { it.copy(errorMessage = err.userMessage()) } },
            )
        }
    }

    /** Writes exported backup bytes to a SAF [Uri] entirely off the main thread. */
    fun saveBackupZipToUri(uri: Uri, bytes: ByteArray) {
        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching {
                    val out = appContext.contentResolver.openOutputStream(uri)
                        ?: error("Couldn't open the selected file for writing.")
                    out.use { BackupIo.writeAll(it, bytes) }
                }.exceptionOrNull()
            }
            if (error == null) {
                _uiState.update { it.copy(feedbackMessage = "Backup ZIP saved.", errorMessage = null) }
            } else {
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "Couldn't save the backup ZIP.")
                }
            }
        }
    }

    /** Reads a selected ZIP [Uri] off the main thread (bounded), then imports it. */
    fun importBackupZipFromUri(uri: Uri) {
        viewModelScope.launch {
            val read = withContext(Dispatchers.IO) {
                runCatching {
                    val input = appContext.contentResolver.openInputStream(uri)
                        ?: error("Couldn't open the selected backup file.")
                    input.use { BackupIo.readBytesBounded(it) }
                }
            }
            read.fold(
                onSuccess = { bytes -> importBackupZip(bytes) },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.message ?: "Couldn't read the backup ZIP.")
                    }
                },
            )
        }
    }

    fun importBackupZip(bytes: ByteArray, fileName: String = "backup.zip") {
        viewModelScope.launch {
            adminBackupRepository.importBackupZip(bytes, fileName).fold(
                onSuccess = { res ->
                    _uiState.update {
                        it.copy(
                            feedbackMessage = "Restored ${res.accountsImported} accounts, ${res.transactionsImported} txns, ${res.billsImported} bills, ${res.rulesImported} rules.",
                        )
                    }
                },
                onFailure = { err -> _uiState.update { it.copy(errorMessage = err.userMessage()) } },
            )
        }
    }
}
