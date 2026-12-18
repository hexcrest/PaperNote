package com.papernote.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.papernote.app.BuildConfig
import com.papernote.app.domain.model.SyncState
import com.papernote.app.domain.model.SyncStatusInfo
import com.papernote.app.domain.model.ThemeMode
import com.papernote.app.domain.model.UserSession
import com.papernote.app.ui.components.PinDialog
import com.papernote.app.update.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userSession: UserSession,
    syncStatus: SyncStatusInfo,
    updateState: UpdateUiState,
    lastSyncedAt: Long,
    themeMode: ThemeMode,
    hasPin: Boolean,
    biometricEnabled: Boolean,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onSyncNow: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onExportJson: (android.net.Uri) -> Unit,
    onImportJson: (android.net.Uri) -> Unit,
    onExportMarkdownZip: (android.net.Uri) -> Unit
) {
    var showPinSetupDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportJson(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportJson(uri) }

    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) onExportMarkdownZip(uri) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cloud Account & Sync Section
            SettingsCard(title = "Account & Cloud Sync") {
                if (userSession.isLoggedIn) {
                    Text(
                        text = userSession.name.ifBlank { userSession.email },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = userSession.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val lastSyncStr = if (lastSyncedAt > 0L) {
                        SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(lastSyncedAt))
                    } else "Never synced"
                    Text(
                        text = "Last synced: $lastSyncStr",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onSyncNow,
                            enabled = syncStatus.state != SyncState.SYNCING,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CloudSync, contentDescription = null)
                            Text("  Sync Now")
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Sign Out")
                        }
                    }
                } else {
                    Text(
                        text = "Sign in or create an account to back up and sync your notes, folders, checklists, and media across devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign In / Create Account")
                    }
                }
            }

            // Appearance
            SettingsCard(title = "Appearance") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Paper",
                        ThemeMode.OLED_DARK to "OLED Dark"
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size)
                        ) { Text(label) }
                    }
                }
            }

            // Privacy & Note Lock
            SettingsCard(title = "Privacy & Locked Notes") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biometric Unlock", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Use Fingerprint / Face unlock for locked notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = biometricEnabled, onCheckedChange = onBiometricChange)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { showPinSetupDialog = true }) {
                        Icon(Icons.Outlined.Lock, contentDescription = null)
                        Text(if (hasPin) "  Change App PIN" else "  Set App PIN")
                    }
                    if (hasPin) {
                        TextButton(onClick = onClearPin) {
                            Text("Remove PIN", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Offline Backup & Export
            SettingsCard(title = "Offline Backup & Export") {
                OutlinedButton(
                    onClick = { exportJsonLauncher.launch("papernote_backup.json") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null)
                    Text("  Export All Notes (.json)")
                }
                OutlinedButton(
                    onClick = { exportZipLauncher.launch("papernote_markdown.zip") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FolderZip, contentDescription = null)
                    Text("  Export Markdown Archive (.zip)")
                }
                OutlinedButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Text("  Import Backup (.json)")
                }
            }

            // App Updates (GitHub Releases)
            SettingsCard(title = "App & Updates") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PaperNote v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val statusText = when (updateState) {
                            is UpdateUiState.Checking -> "Checking GitHub Releases..."
                            is UpdateUiState.UpToDate -> "You are on the latest version"
                            is UpdateUiState.UpdateAvailable -> "v${updateState.release.versionName} is available"
                            is UpdateUiState.Downloading -> "Downloading update..."
                            is UpdateUiState.ReadyToInstall -> "Ready to install v${updateState.release.versionName}"
                            is UpdateUiState.Error -> updateState.message
                            UpdateUiState.Idle -> "Check GitHub for new releases"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (updateState is UpdateUiState.Error) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                Button(
                    onClick = onCheckForUpdates,
                    enabled = updateState !is UpdateUiState.Checking && updateState !is UpdateUiState.Downloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (updateState is UpdateUiState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Checking...")
                    } else {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Check for Updates")
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPinSetupDialog) {
        PinDialog(
            title = if (hasPin) "Change App PIN" else "Set App PIN",
            subtitle = "Choose a 4-6 digit fallback PIN for locked notes",
            confirmMode = true,
            onSubmit = { pin ->
                onSetPin(pin)
                showPinSetupDialog = false
            },
            onDismiss = { showPinSetupDialog = false }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
