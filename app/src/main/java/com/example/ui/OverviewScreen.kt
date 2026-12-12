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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminActivityLog
import com.example.data.DashboardMetrics
import com.example.data.LogSeverity
import com.example.data.SanamFeatureConfig
import com.example.data.UiState
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun OverviewScreen(
    metrics: DashboardMetrics,
    featureConfigState: UiState<SanamFeatureConfig>,
    logsState: UiState<List<AdminActivityLog>>,
    adminRoleLabel: String,
    onNavigateToUpdates: () -> Unit,
    onNavigateToFeatures: () -> Unit,
    onNavigateToPreview: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    val config = (featureConfigState as? UiState.Success)?.data ?: SanamFeatureConfig()
    val recentLogs = ((logsState as? UiState.Success)?.data ?: emptyList()).take(4)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Hero Status Banner
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_admin_hero),
                            contentDescription = "SANAM AI Master Overview Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            EmeraldPrimary.copy(alpha = 0.92f),
                                            EmeraldPrimary.copy(alpha = 0.70f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = "SANAM AI • LIVE TELEMETRY",
                                    containerColor = PureWhite.copy(alpha = 0.2f),
                                    contentColor = PureWhite
                                )
                                StatusPill(
                                    text = adminRoleLabel.uppercase(),
                                    containerColor = EmeraldVibrant,
                                    contentColor = PureWhite
                                )
                            }
                            Column {
                                Text(
                                    text = "ARSHAD ADMIN PANEL",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Latest live build: ${metrics.latestAvailableVersionLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Key Metrics",
                    subtitle = "Real-time SANAM AI ecosystem health"
                )
            }

            // 6 KPI Cards in 2-column responsive rows
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricTile(
                            title = "Total Registered Users",
                            value = metrics.totalRegisteredUsers.toString(),
                            subtitle = "Accounts",
                            icon = Icons.Filled.Group,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_total_users")
                        )
                        KpiMetricTile(
                            title = "Active Users",
                            value = metrics.activeUsers.toString(),
                            subtitle = "Online now",
                            icon = Icons.Filled.Verified,
                            accentColor = StatusSuccess,
                            accentBg = StatusSuccessBg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_active_users")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricTile(
                            title = "Total App Downloads",
                            value = "%,d".format(metrics.totalAppDownloads),
                            subtitle = "Verified",
                            icon = Icons.Filled.CloudDownload,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_total_downloads")
                        )
                        KpiMetricTile(
                            title = "Pending Updates",
                            value = metrics.pendingUpdatesCount.toString(),
                            subtitle = "Staged APKs",
                            icon = Icons.Filled.PendingActions,
                            accentColor = if (metrics.pendingUpdatesCount > 0) StatusWarning else EmeraldPrimary,
                            accentBg = if (metrics.pendingUpdatesCount > 0) StatusWarningBg else EmeraldSoftContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_pending_updates")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricTile(
                            title = "Current App Version",
                            value = metrics.currentAppVersionLabel,
                            subtitle = "Baseline",
                            icon = Icons.Filled.PhoneAndroid,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_current_version")
                        )
                        KpiMetricTile(
                            title = "Latest Available Version",
                            value = metrics.latestAvailableVersionLabel,
                            subtitle = "Production",
                            icon = Icons.Filled.NewReleases,
                            accentColor = StatusSuccess,
                            accentBg = StatusSuccessBg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_latest_version")
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Quick Controls",
                    subtitle = "Manage releases, features, and security directly on Samsung Android"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onNavigateToUpdates,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("quick_publish_update_button")
                        ) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Publish APK", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onNavigateToFeatures,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("quick_features_button")
                        ) {
                            Icon(Icons.Filled.SettingsApplications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Features", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onNavigateToPreview,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("quick_sanam_preview_button")
                        ) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Test SANAM AI", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onOpenSecurity,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("quick_security_logs_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Security & Logs", maxLines = 1)
                        }
                    }
                }
            }

            item {
                DashboardCard {
                    Text(
                        text = "SANAM AI Active Modules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModuleStatusBadge("AI Chat", config.aiChatEnabled, Modifier.weight(1f))
                        ModuleStatusBadge("Voice", config.voiceAssistantEnabled, Modifier.weight(1f))
                        ModuleStatusBadge("WhatsApp", config.whatsappIntegrationEnabled, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModuleStatusBadge("AI Girl UI", config.aiGirlInterfaceEnabled, Modifier.weight(1f))
                        ModuleStatusBadge("AI Robot UI", config.aiRobotInterfaceEnabled, Modifier.weight(1f))
                        ModuleStatusBadge("Notice", config.announcementActive, Modifier.weight(1f))
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Recent Admin Activity",
                    trailing = {
                        FilledTonalButton(onClick = onOpenSecurity) {
                            Text("View All")
                        }
                    }
                )
            }

            if (recentLogs.isEmpty()) {
                item {
                    DashboardCard {
                        Text(
                            text = "No audit entries recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(recentLogs, key = { it.id }) { log ->
                    DashboardCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.action,
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldPrimary
                            )
                            val (bg, fg) = when (log.parsedSeverity) {
                                LogSeverity.CRITICAL -> StatusDangerBg to StatusDanger
                                LogSeverity.WARNING -> StatusWarningBg to StatusWarning
                                LogSeverity.INFO -> StatusSuccessBg to StatusSuccess
                            }
                            StatusPill(text = log.parsedSeverity.name, containerColor = bg, contentColor = fg)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${log.target} — ${log.details}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${log.actorEmail} • ${formatFirestoreTimestamp(log.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ModuleStatusBadge(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)),
        color = if (enabled) StatusSuccessBg else StatusDangerBg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) StatusSuccess else StatusDanger,
                maxLines = 1
            )
            Text(
                text = if (enabled) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) StatusSuccess else StatusDanger
            )
        }
    }
}
