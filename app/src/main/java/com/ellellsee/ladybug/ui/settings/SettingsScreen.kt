package com.ellellsee.ladybug.ui.settings

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.data.healthconnect.HealthConnectAvailability
import com.ellellsee.ladybug.data.healthconnect.HealthConnectManager
import com.ellellsee.ladybug.data.healthconnect.HealthConnectStatus
import com.ellellsee.ladybug.domain.model.LadybugBackup
import com.ellellsee.ladybug.domain.model.LocalDataStats
import com.ellellsee.ladybug.domain.model.ThemeMode
import com.ellellsee.ladybug.ui.cycle.formatPhaseTimestamp
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import kotlinx.coroutines.flow.collectLatest

private const val GOOGLE_DRIVE_PACKAGE = "com.google.android.apps.docs"
private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.onExportToUri(uri)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onImportFromUri(uri)
        }
    }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthConnectPermissionsResult(granted)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshHealthConnectStatus()
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is SettingsEffect.ShareBackup -> {
                    launchBackupShareIntent(
                        context = context,
                        uri = effect.uri,
                        preferGoogleDrive = effect.preferGoogleDrive
                    )
                }
            }
        }
    }

    SettingsContent(
        state = state,
        onThemeModeSelected = viewModel::onThemeModeSelected,
        onRequestHealthConnectPermissions = {
            healthConnectPermissionLauncher.launch(HealthConnectManager.REQUIRED_PERMISSIONS)
        },
        onSyncHealthConnect = viewModel::onSyncHealthConnect,
        onInstallHealthConnect = {
            val marketUri = Uri.parse(
                "market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
            )
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, marketUri))
            }
        },
        onToggleWeightUnit = viewModel::onToggleWeightUnit,
        onToggleLutealMaintenance = viewModel::onToggleLutealMaintenance,
        onExportToFile = { createDocumentLauncher.launch(viewModel.defaultBackupFileName()) },
        onUploadToGoogleDrive = { viewModel.onShareBackup(preferGoogleDrive = true) },
        onShareBackup = { viewModel.onShareBackup(preferGoogleDrive = false) },
        onImportBackup = { openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        onConfirmImportBackup = viewModel::onConfirmImportBackup,
        onDismissImportConfirm = viewModel::onDismissImportConfirm,
        onRequestResetData = viewModel::onRequestResetData,
        onConfirmResetData = viewModel::onConfirmResetData,
        onDismissResetConfirm = viewModel::onDismissResetConfirm,
        onDismissFeedback = viewModel::onDismissFeedback,
        modifier = modifier
    )
}

private fun launchBackupShareIntent(
    context: Context,
    uri: Uri,
    preferGoogleDrive: Boolean
) {
    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Ladybug Backup")
        putExtra(Intent.EXTRA_TEXT, "Ladybug local nutrition & cycle backup file.")
        clipData = ClipData.newRawUri("Ladybug Backup", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    if (preferGoogleDrive) {
        val driveIntent = Intent(baseIntent).setPackage(GOOGLE_DRIVE_PACKAGE)
        if (driveIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(driveIntent)
            return
        }
    }

    val chooser = Intent.createChooser(baseIntent, "Share or upload Ladybug backup")
    context.startActivity(chooser)
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onRequestHealthConnectPermissions: () -> Unit,
    onSyncHealthConnect: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onToggleWeightUnit: (Boolean) -> Unit,
    onToggleLutealMaintenance: (Boolean) -> Unit,
    onExportToFile: () -> Unit,
    onUploadToGoogleDrive: () -> Unit,
    onShareBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onConfirmImportBackup: () -> Unit,
    onDismissImportConfirm: () -> Unit,
    onRequestResetData: () -> Unit,
    onConfirmResetData: () -> Unit,
    onDismissResetConfirm: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AnimatedVisibility(visible = state.isBusy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        // Feedback banner
        val feedback = state.feedback
        AnimatedVisibility(visible = feedback != null) {
            if (feedback != null) {
                SettingsFeedbackBanner(
                    feedback = feedback,
                    onDismiss = onDismissFeedback
                )
            }
        }

        // Appearance Card (Light / Dark / Auto)
        AppearanceSettingsCard(
            selectedMode = state.themeMode,
            onModeSelected = onThemeModeSelected
        )

        // Health Connect Sync Card
        HealthConnectSettingsCard(
            status = state.healthConnectStatus,
            lastSyncMillis = state.lastHealthConnectSyncMillis,
            isBusy = state.isBusy,
            onRequestPermissions = onRequestHealthConnectPermissions,
            onSyncNow = onSyncHealthConnect,
            onInstallUpdate = onInstallHealthConnect
        )

        // Data Backup, Share / Google Drive, & Import Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Backup & Data Portability",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatStatsSummary(state.dataStats),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Export all of your profile metrics, daily logs, meals, and cycle timeline as a JSON file—save locally, upload directly to Google Drive, share, or restore from a backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Save Backup File (Device or Google Drive via SAF)
                Button(
                    onClick = onExportToFile,
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Export Backup File",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Upload to Google Drive & Share row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onUploadToGoogleDrive,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Google Drive",
                            maxLines = 1
                        )
                    }

                    FilledTonalButton(
                        onClick = onShareBackup,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share File",
                            maxLines = 1
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))

                // Import Backup (Device or Google Drive via SAF)
                OutlinedButton(
                    onClick = onImportBackup,
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Import Backup (Device or Drive)",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // General Preferences Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Measurement Units",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Used across Metrics, Weigh-Ins, and Profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = state.useImperialWeight,
                            onClick = { onToggleWeightUnit(true) },
                            label = { Text("lbs") }
                        )
                        FilterChip(
                            selected = !state.useImperialWeight,
                            onClick = { onToggleWeightUnit(false) },
                            label = { Text("kg") }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Luteal Maintenance Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Shift deficit goals to maintenance during your luteal phase",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.enableLutealMaintenance,
                        onCheckedChange = onToggleLutealMaintenance
                    )
                }
            }
        }

        // Danger Zone — Complete User Data Reset Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Reset User Data",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Start fresh from onboarding",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Permanently deletes your profile, goals, logged meals, weigh-ins, and cycle history from this device. Export a backup above if you may want to restore later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = onRequestResetData,
                    enabled = !state.isBusy,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reset All User Data",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Local-first privacy footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Ladybug v0.1.0 • Local-first & private by default",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    // Import Confirmation Dialog
    val pendingImport = state.pendingImportBackup
    if (pendingImport != null) {
        ImportBackupConfirmationDialog(
            backup = pendingImport,
            onConfirm = onConfirmImportBackup,
            onDismiss = onDismissImportConfirm
        )
    }

    // Complete Reset Confirmation Dialog
    if (state.showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissResetConfirm,
            title = { Text("Reset all user data?") },
            text = {
                Text(
                    "This will permanently erase your profile, goals, daily logs, logged meals, weigh-ins, and cycle history, and return you to the welcome onboarding screen. This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmResetData) {
                    Text(
                        text = "Reset Everything",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissResetConfirm) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsFeedbackBanner(
    feedback: SettingsFeedback,
    onDismiss: () -> Unit
) {
    val containerColor = if (feedback.isError) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (feedback.isError) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.secondary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (feedback.isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = feedback.message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ImportBackupConfirmationDialog(
    backup: LadybugBackup,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val exportedLabel = formatPhaseTimestamp(backup.exportedAtMillis)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Ladybug backup?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Exported $exportedLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Contains ${backup.dailyLogs.size} daily logs, ${backup.mealEntries.size} meals, and ${backup.cyclePhaseEvents.size} cycle phase records.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Importing will replace your current local data on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Import & Replace", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AppearanceSettingsCard(
    selectedMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = selectedMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    val modeIcon = when (mode) {
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                    }
                    SegmentedButton(
                        selected = mode == selectedMode,
                        onClick = { onModeSelected(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ThemeMode.entries.size
                        ),
                        icon = {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = mode.label,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealthConnectSettingsCard(
    status: HealthConnectStatus,
    lastSyncMillis: Long?,
    isBusy: Boolean,
    onRequestPermissions: () -> Unit,
    onSyncNow: () -> Unit,
    onInstallUpdate: () -> Unit
) {
    val statusBadgeText = when {
        status.availability == HealthConnectAvailability.UNAVAILABLE -> "Unavailable"
        status.availability == HealthConnectAvailability.UPDATE_REQUIRED -> "Update Needed"
        status.hasAllPermissions -> "Connected"
        status.hasAnyPermission -> "Partial"
        else -> "Not Connected"
    }
    val statusBadgeContainer = when {
        status.hasAnyPermission && status.availability == HealthConnectAvailability.AVAILABLE ->
            MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val statusBadgeColor = when {
        status.hasAnyPermission && status.availability == HealthConnectAvailability.AVAILABLE ->
            MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Health Connect",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (lastSyncMillis != null) {
                                "Last synced ${formatPhaseTimestamp(lastSyncMillis)}"
                            } else {
                                "Sync weight, macros & cycle"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBadgeContainer
                ) {
                    Text(
                        text = statusBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusBadgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Import weigh-ins, macros logged in apps like MyFitnessPal, and menstruation or ovulation logs from apps like Natural Cycles—all processed privately on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (status.availability == HealthConnectAvailability.AVAILABLE) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HealthPermissionBadge("Weight", status.hasWeightPermission)
                    HealthPermissionBadge("Macros & Meals", status.hasNutritionPermission)
                    HealthPermissionBadge("Cycle Data", status.hasCyclePermission)
                }

                if (status.hasAnyPermission) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Now", fontWeight = FontWeight.SemiBold)
                        }
                        FilledTonalButton(
                            onClick = onRequestPermissions,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Permissions", maxLines = 1)
                        }
                    }
                } else {
                    Button(
                        onClick = onRequestPermissions,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HealthAndSafety,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connect Health Connect", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else if (status.availability == HealthConnectAvailability.UPDATE_REQUIRED) {
                FilledTonalButton(
                    onClick = onInstallUpdate,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Install / Update Health Connect")
                }
            } else {
                Text(
                    text = "Health Connect is not available on this device (requires Android 9+ with Health Connect support).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HealthPermissionBadge(label: String, granted: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (granted) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
            1.dp,
            if (granted) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (granted) FontWeight.SemiBold else FontWeight.Normal,
                color = if (granted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatStatsSummary(stats: LocalDataStats): String =
    "${stats.dailyLogCount} daily logs • ${stats.mealCount} meals • ${stats.cycleEventCount} phase logs"

@Preview(name = "Settings Screen (Light)", showSystemUi = true)
@Composable
private fun SettingsScreenPreview() {
    LadybugTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SettingsContent(
                state = SettingsUiState(
                    dataStats = LocalDataStats(
                        dailyLogCount = 14,
                        mealCount = 32,
                        cycleEventCount = 4
                    ),
                    themeMode = ThemeMode.SYSTEM,
                    healthConnectStatus = HealthConnectStatus(
                        availability = HealthConnectAvailability.AVAILABLE,
                        grantedPermissions = HealthConnectManager.REQUIRED_PERMISSIONS
                    ),
                    useImperialWeight = true,
                    enableLutealMaintenance = true
                ),
                onThemeModeSelected = {},
                onRequestHealthConnectPermissions = {},
                onSyncHealthConnect = {},
                onInstallHealthConnect = {},
                onToggleWeightUnit = {},
                onToggleLutealMaintenance = {},
                onExportToFile = {},
                onUploadToGoogleDrive = {},
                onShareBackup = {},
                onImportBackup = {},
                onConfirmImportBackup = {},
                onDismissImportConfirm = {},
                onRequestResetData = {},
                onConfirmResetData = {},
                onDismissResetConfirm = {},
                onDismissFeedback = {}
            )
        }
    }
}

@Preview(name = "Settings Screen (Dark)", showSystemUi = true)
@Composable
private fun SettingsScreenDarkPreview() {
    LadybugTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SettingsContent(
                state = SettingsUiState(
                    dataStats = LocalDataStats(
                        dailyLogCount = 14,
                        mealCount = 32,
                        cycleEventCount = 4
                    ),
                    themeMode = ThemeMode.DARK,
                    healthConnectStatus = HealthConnectStatus(
                        availability = HealthConnectAvailability.AVAILABLE,
                        grantedPermissions = emptySet()
                    ),
                    useImperialWeight = true,
                    enableLutealMaintenance = true
                ),
                onThemeModeSelected = {},
                onRequestHealthConnectPermissions = {},
                onSyncHealthConnect = {},
                onInstallHealthConnect = {},
                onToggleWeightUnit = {},
                onToggleLutealMaintenance = {},
                onExportToFile = {},
                onUploadToGoogleDrive = {},
                onShareBackup = {},
                onImportBackup = {},
                onConfirmImportBackup = {},
                onDismissImportConfirm = {},
                onRequestResetData = {},
                onConfirmResetData = {},
                onDismissResetConfirm = {},
                onDismissFeedback = {}
            )
        }
    }
}
