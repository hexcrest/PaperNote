package com.papernote.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.papernote.app.update.AppReleaseInfo
import com.papernote.app.update.UpdateUiState
import java.io.File
import java.util.Locale

@Composable
fun AppUpdateDialog(
    updateState: UpdateUiState,
    canInstallPackages: Boolean,
    onDownloadAndInstall: (AppReleaseInfo) -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit
) {
    when (updateState) {
        is UpdateUiState.UpdateAvailable -> {
            val release = updateState.release
            val sizeMb = String.format(Locale.US, "%.1f MB", release.apkSizeBytes / (1024f * 1024f))
            AlertDialog(
                onDismissRequest = onDismiss,
                icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
                title = { Text("Update Available • v${release.versionName}") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "${release.title} ($sizeMb)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (release.releaseNotes.isNotBlank()) {
                            Text(
                                text = release.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { onDownloadAndInstall(release) }) {
                        Text("Download & Install")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                }
            )
        }

        is UpdateUiState.Downloading -> {
            val downloadedMb = String.format(Locale.US, "%.1f", updateState.downloadedBytes / (1024f * 1024f))
            val totalMb = String.format(Locale.US, "%.1f", updateState.totalBytes / (1024f * 1024f))
            val percent = (updateState.progress * 100).toInt()
            AlertDialog(
                onDismissRequest = {},
                icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
                title = { Text("Downloading v${updateState.release.versionName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { updateState.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$downloadedMb / $totalMb MB", style = MaterialTheme.typography.labelMedium)
                            Text("$percent%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
                title = { Text("Ready to Install v${updateState.release.versionName}") },
                text = {
                    Column {
                        Text(
                            text = if (canInstallPackages) {
                                "PaperNote.apk is downloaded and ready. Tap Install Now to update."
                            } else {
                                "Permission to install unknown apps is needed to auto-install this update. Tap Allow & Install, enable permission for PaperNote, and return."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                },
                confirmButton = {
                    Button(onClick = { onInstallApk(updateState.apkFile) }) {
                        Text(if (canInstallPackages) "Install Now" else "Allow & Install")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            )
        }

        else -> Unit
    }
}
