package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ApkAnalyzer
import com.example.data.AppRelease
import com.example.data.ChatMessage
import com.example.data.InterfaceMode
import com.example.data.SanamFeatureConfig
import com.example.data.UiState
import com.example.data.UpdateType
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun SanamPreviewScreen(
    featureConfigState: UiState<SanamFeatureConfig>,
    publishedReleasesState: UiState<List<AppRelease>>,
    clientVersionCode: Long,
    clientVersionName: String,
    lastCheckedTime: String,
    chatMessages: List<ChatMessage>,
    isBusy: Boolean,
    onCheckUpdates: () -> Unit,
    onUpdateNow: (android.content.Context, AppRelease) -> Unit,
    onResetVersionForTesting: () -> Unit,
    onSendChatMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val config = (featureConfigState as? UiState.Success)?.data ?: SanamFeatureConfig()
    val publishedReleases = (publishedReleasesState as? UiState.Success)?.data ?: emptyList()
    val latestRelease = publishedReleases.maxByOrNull { it.versionCode }
    val updateAvailable = latestRelease != null && latestRelease.versionCode > clientVersionCode
    val canInstallUnknown = remember(context) { ApkAnalyzer.canRequestPackageInstalls(context) }

    var chatInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "SANAM AI Client & Update Check",
                    subtitle = "Live client experience synced to ARSHAD ADMIN PANEL",
                    trailing = {
                        TextButton(onClick = onResetVersionForTesting) {
                            Text("Reset v2.4.0")
                        }
                    }
                )
            }

            // SANAM AI Identity & Installed Version Card
            item {
                DashboardCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sanam_avatar),
                            contentDescription = "SANAM AI assistant avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SANAM AI",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = "Installed: v$clientVersionName (Code $clientVersionCode)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Last checked: $lastCheckedTime • Mode: ${InterfaceMode.fromRaw(config.preferredInterfaceMode).label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onCheckUpdates,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("check_updates_button")
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = "Check for SANAM AI updates",
                                tint = EmeraldPrimary
                            )
                        }
                    }
                }
            }

            // Update Available Notification inside SANAM AI
            item {
                if (latestRelease != null && latestRelease.versionCode > clientVersionCode) {
                    val isMandatory = latestRelease.parsedUpdateType == UpdateType.MANDATORY
                    DashboardCard(
                        containerColor = if (isMandatory) StatusDangerBg.copy(alpha = 0.45f) else EmeraldSoftContainer.copy(alpha = 0.7f),
                        borderColor = if (isMandatory) StatusDanger else EmeraldPrimary
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (isMandatory) StatusDanger else EmeraldPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Update Available",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMandatory) StatusDanger else EmeraldPrimary
                                )
                            }
                            StatusPill(
                                text = if (isMandatory) "MANDATORY" else "OPTIONAL",
                                containerColor = if (isMandatory) StatusDanger else EmeraldPrimary,
                                contentColor = PureWhite
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "SANAM AI v${latestRelease.versionName} (${latestRelease.versionCode}) — ${latestRelease.updateTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "What's New:\n${latestRelease.releaseNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SHA-256 Verified • ${ApkAnalyzer.formatBytes(latestRelease.apkSizeBytes)} • User-approved install only",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Filled.Security,
                                        contentDescription = null,
                                        tint = if (canInstallUnknown) StatusSuccess else StatusWarning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (canInstallUnknown) {
                                            "Android install permission ready (never silent)"
                                        } else {
                                            "Android permission check: prompt user before APK install"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (!canInstallUnknown) {
                                    TextButton(onClick = { ApkAnalyzer.openInstallPermissionSettings(context) }) {
                                        Text("Settings")
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onUpdateNow(context, latestRelease) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMandatory) StatusDanger else EmeraldPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("update_now_button")
                        ) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Update Now (v${latestRelease.versionName})")
                        }
                    }
                } else {
                    DashboardCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusSuccess)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SANAM AI is Up to Date",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StatusSuccess
                                )
                                Text(
                                    text = "Publish a higher versionCode in the Updates tab to test the live Update Available banner.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // New Feature Announcement Banner
            if (config.announcementActive && config.announcementTitle.isNotBlank()) {
                item {
                    DashboardCard(containerColor = PureWhite) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = config.announcementTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = config.announcementBody,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Live SANAM AI Gemini Chat Console
            item {
                SectionHeader(
                    title = "SANAM AI Live Assistant",
                    subtitle = if (config.aiChatEnabled) {
                        "Powered by ${config.geminiModel} (App Check)"
                    } else {
                        "AI Chat disabled by administrator"
                    }
                )
            }

            if (!config.aiChatEnabled) {
                item {
                    DashboardCard(containerColor = StatusWarningBg.copy(alpha = 0.6f)) {
                        Text(
                            text = "AI Chat Features are currently turned OFF in ARSHAD ADMIN PANEL -> Features.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusWarning
                        )
                    }
                }
            } else {
                items(chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) EmeraldPrimary else PureWhite,
                            contentColor = if (msg.isUser) PureWhite else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (msg.isStreaming && msg.text.isBlank()) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Message SANAM AI...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sanam_chat_input")
                        )
                        Button(
                            onClick = {
                                val text = chatInput
                                chatInput = ""
                                onSendChatMessage(text)
                            },
                            enabled = chatInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("sanam_chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to SANAM AI")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
