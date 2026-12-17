package com.ellellsee.ladybug.ui.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.backup.LadybugBackupSerializer
import com.ellellsee.ladybug.data.healthconnect.HealthConnectManager
import com.ellellsee.ladybug.data.healthconnect.HealthConnectStatus
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.LadybugBackup
import com.ellellsee.ladybug.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private data class SettingsInteractionState(
    val healthConnectStatus: HealthConnectStatus = HealthConnectStatus(),
    val isBusy: Boolean = false,
    val feedback: SettingsFeedback? = null,
    val pendingImportBackup: LadybugBackup? = null,
    val showResetConfirmDialog: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: NutritionRepository,
    private val backupSerializer: LadybugBackupSerializer,
    private val healthConnectManager: HealthConnectManager
) : ViewModel() {

    private val interaction = MutableStateFlow(SettingsInteractionState())
    private val _effects = MutableSharedFlow<SettingsEffect>()
    val effects: SharedFlow<SettingsEffect> = _effects.asSharedFlow()

    init {
        refreshHealthConnectStatus()
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(
            repository.observeLocalDataStats(),
            repository.observeThemeMode(),
            repository.observeMetricsPreferences(),
            repository.observeUserProfile(),
            repository.observeLastHealthConnectSyncMillis()
        ) { stats, themeMode, metricsPrefs, profile, lastHcSync ->
            SettingsUiState(
                dataStats = stats,
                themeMode = themeMode,
                lastHealthConnectSyncMillis = lastHcSync,
                useImperialWeight = metricsPrefs.useImperialWeight,
                enableLutealMaintenance = profile.phasePreferences.enableLutealMaintenance
            )
        },
        interaction
    ) { base, local ->
        base.copy(
            healthConnectStatus = local.healthConnectStatus,
            isBusy = local.isBusy,
            feedback = local.feedback,
            pendingImportBackup = local.pendingImportBackup,
            showResetConfirmDialog = local.showResetConfirmDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val status = healthConnectManager.getStatus()
            interaction.update { it.copy(healthConnectStatus = status) }
        }
    }

    fun onHealthConnectPermissionsResult(grantedPermissions: Set<String>) {
        viewModelScope.launch {
            val status = healthConnectManager.getStatus()
            interaction.update { it.copy(healthConnectStatus = status) }
            if (grantedPermissions.isNotEmpty() || status.hasAnyPermission) {
                onSyncHealthConnect()
            } else {
                interaction.update {
                    it.copy(
                        feedback = SettingsFeedback(
                            message = "No Health Connect permissions were granted.",
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun onSyncHealthConnect() {
        if (interaction.value.isBusy) return
        interaction.update { it.copy(isBusy = true, feedback = null) }

        viewModelScope.launch {
            val result = healthConnectManager.syncLast30Days()
            val refreshedStatus = healthConnectManager.getStatus()
            interaction.update { current ->
                current.copy(
                    healthConnectStatus = refreshedStatus,
                    isBusy = false,
                    feedback = result.fold(
                        onSuccess = { summary ->
                            val message = if (summary.totalItems == 0) {
                                "Health Connect synced—no new weight, macro, or cycle records found in the last 30 days."
                            } else {
                                "Synced ${summary.weightDaysSynced} weigh-ins, ${summary.mealsSynced} meals, and ${summary.cycleEventsSynced} cycle updates."
                            }
                            SettingsFeedback(message)
                        },
                        onFailure = { error ->
                            SettingsFeedback(
                                message = error.message ?: "Health Connect sync failed.",
                                isError = true
                            )
                        }
                    )
                )
            }
        }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun defaultBackupFileName(): String {
        val dateStamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "ladybug-backup-$dateStamp.json"
    }

    fun onToggleWeightUnit(useImperial: Boolean) {
        viewModelScope.launch {
            val currentPrefs = repository.observeMetricsPreferences().first()
            if (currentPrefs.useImperialWeight != useImperial) {
                repository.updateMetricsPreferences(currentPrefs.copy(useImperialWeight = useImperial))
            }
        }
    }

    fun onToggleLutealMaintenance(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLutealMaintenanceEnabled(enabled)
        }
    }

    fun onExportToUri(uri: Uri) {
        if (interaction.value.isBusy) return
        interaction.update { it.copy(isBusy = true, feedback = null) }

        viewModelScope.launch {
            val result = runCatching {
                val backup = repository.exportBackup()
                val json = backupSerializer.encode(backup)
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Could not open destination file for writing.")
                }
            }
            interaction.update { current ->
                current.copy(
                    isBusy = false,
                    feedback = if (result.isSuccess) {
                        SettingsFeedback("Backup exported successfully.")
                    } else {
                        SettingsFeedback(
                            message = result.exceptionOrNull()?.message ?: "Could not export backup.",
                            isError = true
                        )
                    }
                )
            }
        }
    }

    fun onShareBackup(preferGoogleDrive: Boolean) {
        if (interaction.value.isBusy) return
        interaction.update { it.copy(isBusy = true, feedback = null) }

        viewModelScope.launch {
            val result = runCatching {
                val backup = repository.exportBackup()
                val json = backupSerializer.encode(backup)
                val file = withContext(Dispatchers.IO) {
                    val exportDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                    val target = File(exportDir, defaultBackupFileName())
                    target.writeText(json, Charsets.UTF_8)
                    target
                }
                FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file
                )
            }

            result.onSuccess { uri ->
                interaction.update { it.copy(isBusy = false) }
                _effects.emit(SettingsEffect.ShareBackup(uri = uri, preferGoogleDrive = preferGoogleDrive))
            }.onFailure { error ->
                interaction.update {
                    it.copy(
                        isBusy = false,
                        feedback = SettingsFeedback(
                            message = error.message ?: "Failed to prepare backup for sharing.",
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun onImportFromUri(uri: Uri) {
        if (interaction.value.isBusy) return
        interaction.update { it.copy(isBusy = true, feedback = null) }

        viewModelScope.launch {
            val decoded = runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Could not read the selected file.")
                }
                backupSerializer.decode(rawJson).getOrThrow()
            }

            decoded.onSuccess { backup ->
                interaction.update {
                    it.copy(
                        isBusy = false,
                        pendingImportBackup = backup
                    )
                }
            }.onFailure { error ->
                interaction.update {
                    it.copy(
                        isBusy = false,
                        feedback = SettingsFeedback(
                            message = error.message ?: "Selected file is not a valid Ladybug backup.",
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun onDismissImportConfirm() {
        interaction.update { it.copy(pendingImportBackup = null) }
    }

    fun onConfirmImportBackup() {
        val backup = interaction.value.pendingImportBackup ?: return
        interaction.update { it.copy(isBusy = true, pendingImportBackup = null, feedback = null) }

        viewModelScope.launch {
            val result = runCatching {
                repository.importBackup(backup)
            }
            interaction.update {
                it.copy(
                    isBusy = false,
                    feedback = if (result.isSuccess) {
                        SettingsFeedback("Backup imported and restored.")
                    } else {
                        SettingsFeedback(
                            message = result.exceptionOrNull()?.message ?: "Could not restore backup.",
                            isError = true
                        )
                    }
                )
            }
        }
    }

    fun onRequestResetData() {
        interaction.update { it.copy(showResetConfirmDialog = true) }
    }

    fun onDismissResetConfirm() {
        interaction.update { it.copy(showResetConfirmDialog = false) }
    }

    fun onConfirmResetData() {
        interaction.update { it.copy(isBusy = true, showResetConfirmDialog = false, feedback = null) }
        viewModelScope.launch {
            repository.resetAllUserData()
            interaction.update { it.copy(isBusy = false) }
        }
    }

    fun onDismissFeedback() {
        interaction.update { it.copy(feedback = null) }
    }
}
