package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.DriveAccountStatus
import com.example.data.model.GoogleDriveAccount
import com.example.data.model.PdfMaterial
import com.example.data.model.VideoLecture
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose500
import com.example.ui.viewmodel.AdminViewModel

@Composable
fun AdminDriveScreen(
    driveAccounts: List<GoogleDriveAccount>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    appSettings: AppSettings,
    adminViewModel: AdminViewModel,
) {
    var email by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var folderName by remember { mutableStateOf("IM Study Lectures") }
    var folderId by remember { mutableStateOf("") }
    var storageLabel by remember { mutableStateOf("0 MB / 15 GB") }
    var backendReady by remember { mutableStateOf(appSettings.driveBackendUrl.isNotBlank()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Multi-Account Google Drive Security", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Add multiple Google Drive account references here. OAuth 2.0 refresh tokens and Drive API secrets must stay strictly on your backend server — never inside the Android APK. Configure your public Client ID and backend URL in App Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connect Google Drive Account", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Account Label (e.g. Physics Drive)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Google Account Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = folderId, onValueChange = { folderId = it }, label = { Text("Google Drive Folder ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("OAuth backend proxy configured")
                        Switch(checked = backendReady, onCheckedChange = { backendReady = it })
                    }
                    Button(
                        onClick = {
                            adminViewModel.saveDriveAccount(
                                existingId = null,
                                email = email,
                                label = label,
                                folderId = folderId,
                                folderName = folderName,
                                storageLabel = storageLabel,
                                fileCount = 0L,
                                oauthBackendConfigured = backendReady,
                            ) {
                                email = ""; label = ""; folderId = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Drive Account")
                    }
                }
            }
        }

        if (driveAccounts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.CloudQueue,
                    title = "No Google Drive accounts added",
                    message = "Connect one or more Google accounts to organize videos and PDFs across multiple Drive storages.",
                )
            }
        } else {
            items(driveAccounts, key = { it.id }) { acc ->
                val linkedVideos = videos.count { it.driveAccountId == acc.id }
                val linkedPdfs = pdfs.count { it.driveAccountId == acc.id }
                val (pillBg, pillFg) = when (acc.accountStatus) {
                    DriveAccountStatus.CONNECTED -> Emerald100 to Emerald500
                    DriveAccountStatus.NEEDS_RECONNECT -> Amber100 to Amber500
                    DriveAccountStatus.DISCONNECTED -> Rose100 to Rose500
                }
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    if (acc.accountStatus == DriveAccountStatus.CONNECTED) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    null,
                                    tint = pillFg,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(acc.displayLabel, style = MaterialTheme.typography.titleSmall)
                                    Text(acc.accountEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            StatusPill(acc.accountStatus.name.replace("_", " "), pillBg, pillFg)
                        }
                        Text(
                            text = "Folder: ${acc.folderName.ifBlank { "Root" }} • $linkedVideos videos • $linkedPdfs PDFs • ${acc.storageUsedLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    adminViewModel.updateDriveStatus(
                                        acc,
                                        if (acc.accountStatus == DriveAccountStatus.CONNECTED) DriveAccountStatus.DISCONNECTED else DriveAccountStatus.CONNECTED,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Refresh, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (acc.accountStatus == DriveAccountStatus.CONNECTED) "Disconnect" else "Reconnect")
                            }
                            IconButton(onClick = { adminViewModel.deleteDriveAccount(acc) }) {
                                Icon(Icons.Default.Delete, "Remove Drive account")
                            }
                        }
                    }
                }
            }
        }
    }
}
