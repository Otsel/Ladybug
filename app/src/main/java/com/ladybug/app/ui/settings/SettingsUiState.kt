package com.ladybug.app.ui.settings

import android.net.Uri
import com.ladybug.app.data.healthconnect.HealthConnectStatus
import com.ladybug.app.domain.model.LadybugBackup
import com.ladybug.app.domain.model.LocalDataStats
import com.ladybug.app.domain.model.ThemeMode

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
