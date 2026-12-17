package com.ellellsee.ladybug.ui.settings

import android.net.Uri
import com.ellellsee.ladybug.data.healthconnect.HealthConnectStatus
import com.ellellsee.ladybug.domain.model.LadybugBackup
import com.ellellsee.ladybug.domain.model.LocalDataStats
import com.ellellsee.ladybug.domain.model.ThemeMode

data class SettingsFeedback(
    val message: String,
    val isError: Boolean = false
)

data class SettingsUiState(
    val dataStats: LocalDataStats = LocalDataStats(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val healthConnectStatus: HealthConnectStatus = HealthConnectStatus(),
    val lastHealthConnectSyncMillis: Long? = null,
    val useImperialWeight: Boolean = true,
    val enableLutealMaintenance: Boolean = true,
    val isBusy: Boolean = false,
    val feedback: SettingsFeedback? = null,
    val pendingImportBackup: LadybugBackup? = null,
    val showResetConfirmDialog: Boolean = false
)

sealed interface SettingsEffect {
    data class ShareBackup(
        val uri: Uri,
        val preferGoogleDrive: Boolean
    ) : SettingsEffect
}
