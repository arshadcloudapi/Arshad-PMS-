package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminActivityLog
import com.example.data.AdminMember
import com.example.data.LogSeverity
import com.example.data.UiState
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.SurfaceOffWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAndLogsScreen(
    logsState: UiState<List<AdminActivityLog>>,
    adminsState: UiState<List<AdminMember>>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val logs = (logsState as? UiState.Success)?.data ?: emptyList()
    val admins = (adminsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = SurfaceOffWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Security & Audit Logs",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to dashboard"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PureWhite,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        title = "Security Posture",
                        subtitle = "Zero-trust controls active for ARSHAD ADMIN PANEL"
                    )
                }

                item {
                    DashboardCard {
                        SecurityControlItem(
                            icon = Icons.Filled.AdminPanelSettings,
                            title = "Role-Based Admin Authentication",
                            detail = "Verified Google Identity via Credential Manager + Firestore RBAC rules."
                        )
                        SecurityControlItem(
                            icon = Icons.Filled.VerifiedUser,
                            title = "APK Integrity & Protected Storage",
                            detail = "SHA-256 checksums computed on upload; staged APKs isolated in private app storage."
                        )
                        SecurityControlItem(
                            icon = Icons.Filled.Https,
                            title = "HTTPS & App Check Attestation",
                            detail = "Cleartext HTTP distribution URLs blocked; Gemini calls attested via App Check."
                        )
                        SecurityControlItem(
                            icon = Icons.Filled.Lock,
                            title = "Private Credentials & Keys Protected",
                            detail = "Zero admin passwords or private Gemini API keys stored or rendered in client UI."
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Authorized Administrators",
                        subtitle = "${admins.size} active role record(s)"
                    )
                }

                items(admins, key = { it.id }) { admin ->
                    DashboardCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = admin.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = admin.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = admin.parsedRole.label,
                                containerColor = EmeraldSoftContainer,
                                contentColor = EmeraldPrimary
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Admin Activity Logs",
                        subtitle = "Immutable audit trail (${logs.size} events)"
                    )
                }

                items(logs, key = { it.id }) { log ->
                    DashboardCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = log.action,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldPrimary
                                )
                            }
                            val (bg, fg) = when (log.parsedSeverity) {
                                LogSeverity.CRITICAL -> StatusDangerBg to StatusDanger
                                LogSeverity.WARNING -> StatusWarningBg to StatusWarning
                                LogSeverity.INFO -> StatusSuccessBg to StatusSuccess
                            }
                            StatusPill(text = log.parsedSeverity.name, containerColor = bg, contentColor = fg)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${log.target}: ${log.details}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${log.actorEmail} • ${formatFirestoreTimestamp(log.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun SecurityControlItem(
    icon: ImageVector,
    title: String,
    detail: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Enabled",
                    tint = StatusSuccess,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
