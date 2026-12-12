package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ApkAnalyzer
import com.example.data.ApkInspectionResult
import com.example.data.AppRelease
import com.example.data.ReleaseStatus
import com.example.data.SANAM_AI_PACKAGE_ID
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
fun UpdatesScreen(
    releasesState: UiState<List<AppRelease>>,
    inspectedApk: ApkInspectionResult?,
    isInspectingApk: Boolean,
    isDraftingNotes: Boolean,
    draftedNotesEvent: String?,
    isBusy: Boolean,
    onSelectApkUri: (android.content.Context, android.net.Uri) -> Unit,
    onClearInspectedApk: () -> Unit,
    onDraftNotesWithAi: (String, String, Boolean) -> Unit,
    onConsumeDraftedNotes: () -> Unit,
    onCreateOrPublish: (String, String, String, String, UpdateType, Boolean, String) -> Unit,
    onPublishDraft: (AppRelease) -> Unit,
    onRollbackRelease: (AppRelease, String, String) -> Unit
) {
    val context = LocalContext.current
    val releases = (releasesState as? UiState.Success)?.data ?: emptyList()
    val latestPublished = releases.firstOrNull { it.parsedStatus == ReleaseStatus.PUBLISHED }
    val suggestedNextCode = ((releases.maxOfOrNull { it.versionCode } ?: 24L) + 1L).toString()

    var versionName by rememberSaveable { mutableStateOf("2.5.0") }
    var versionCode by rememberSaveable { mutableStateOf(suggestedNextCode) }
    var updateTitle by rememberSaveable { mutableStateOf("SANAM AI Core & Voice Upgrade") }
    var releaseNotes by rememberSaveable { mutableStateOf("") }
    var downloadUrl by rememberSaveable { mutableStateOf("") }
    var selectedUpdateType by rememberSaveable { mutableStateOf(UpdateType.OPTIONAL) }
    var rollbackTargetDialog by remember { mutableStateOf<AppRelease?>(null) }

    LaunchedEffect(inspectedApk) {
        inspectedApk?.let { apk ->
            apk.detectedVersionName?.takeIf { it.isNotBlank() }?.let { versionName = it }
            apk.detectedVersionCode?.takeIf { it > 0L }?.let { versionCode = it.toString() }
        }
    }

    LaunchedEffect(draftedNotesEvent) {
        if (!draftedNotesEvent.isNullOrBlank()) {
            releaseNotes = draftedNotesEvent
            onConsumeDraftedNotes()
        }
    }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSelectApkUri(context, uri)
        }
    }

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
                    title = "APK Update Management",
                    subtitle = "App ID: $SANAM_AI_PACKAGE_ID • Signing key locked"
                )
            }

            item {
                DashboardCard {
                    Text(
                        text = "Upload & Configure New Release",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))

                    // Zero-permission SAF APK Picker
                    OutlinedButton(
                        onClick = {
                            apkPickerLauncher.launch(
                                arrayOf("application/vnd.android.package-archive", "*/*")
                            )
                        },
                        enabled = !isInspectingApk && !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("upload_apk_button")
                    ) {
                        if (isInspectingApk) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Verifying APK & SHA-256...")
                        } else {
                            Icon(Icons.Filled.UploadFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Select New APK File (SHA-256 Verified)")
                        }
                    }

                    if (inspectedApk != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = EmeraldSoftContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = inspectedApk.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = EmeraldPrimary
                                        )
                                    }
                                    TextButton(onClick = onClearInspectedApk) {
                                        Text("Clear")
                                    }
                                }
                                Text(
                                    text = "Size: ${ApkAnalyzer.formatBytes(inspectedApk.sizeBytes)}" +
                                        (inspectedApk.detectedPackageName?.let { " • Pkg: $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "SHA-256: ${inspectedApk.sha256Checksum.take(24)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = versionName,
                            onValueChange = { versionName = it },
                            label = { Text("Version Name") },
                            placeholder = { Text("2.5.0") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("version_name_input")
                        )
                        OutlinedTextField(
                            value = versionCode,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() }) versionCode = input
                            },
                            label = { Text("Version Code") },
                            placeholder = { Text(suggestedNextCode) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("version_code_input")
                        )
                    }

                    latestPublished?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Must increment above active versionCode ${it.versionCode} (v${it.versionName})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = updateTitle,
                        onValueChange = { updateTitle = it },
                        label = { Text("Update Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_title_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = releaseNotes,
                        onValueChange = { releaseNotes = it },
                        label = { Text("What's New / Release Notes") },
                        placeholder = { Text("• Faster Gemini AI streaming\n• Improved Samsung One UI voice assistant") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("release_notes_input")
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onDraftNotesWithAi(
                                    versionName,
                                    updateTitle,
                                    selectedUpdateType == UpdateType.MANDATORY
                                )
                            },
                            enabled = !isDraftingNotes,
                            modifier = Modifier.testTag("ai_draft_notes_button")
                        ) {
                            if (isDraftingNotes) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Drafting with Gemini...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Draft Notes with Gemini")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = downloadUrl,
                        onValueChange = { downloadUrl = it },
                        label = { Text("HTTPS APK URL (Optional)") },
                        placeholder = { Text("https://releases.sanamai.app/sanam-ai-v2.5.0.apk") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("https_apk_url_input")
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Rollout Policy",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedUpdateType == UpdateType.OPTIONAL,
                            onClick = { selectedUpdateType = UpdateType.OPTIONAL },
                            label = { Text("Optional Update") },
                            modifier = Modifier.testTag("optional_update_chip")
                        )
                        FilterChip(
                            selected = selectedUpdateType == UpdateType.MANDATORY,
                            onClick = { selectedUpdateType = UpdateType.MANDATORY },
                            label = { Text("Mandatory Update") },
                            modifier = Modifier.testTag("mandatory_update_chip")
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onCreateOrPublish(
                                    versionName,
                                    versionCode,
                                    updateTitle,
                                    releaseNotes.ifBlank { "• Stability & performance improvements" },
                                    selectedUpdateType,
                                    false,
                                    downloadUrl
                                )
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("stage_draft_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Pending")
                        }
                        Button(
                            onClick = {
                                onCreateOrPublish(
                                    versionName,
                                    versionCode,
                                    updateTitle,
                                    releaseNotes.ifBlank { "• Stability & performance improvements" },
                                    selectedUpdateType,
                                    true,
                                    downloadUrl
                                )
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("publish_update_button")
                        ) {
                            Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publish Update")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Update History & Rollbacks",
                    subtitle = "${releases.size} tracked releases"
                )
            }

            if (releases.isEmpty()) {
                item {
                    DashboardCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(Modifier.width(10.dp))
                            Text("No APK releases published yet.")
                        }
                    }
                }
            } else {
                items(releases, key = { it.id }) { release ->
                    ReleaseHistoryCard(
                        release = release,
                        isBusy = isBusy,
                        onPublishDraft = { onPublishDraft(release) },
                        onRequestRollback = { rollbackTargetDialog = release }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    rollbackTargetDialog?.let { target ->
        RollbackDialog(
            release = target,
            fallbackVersion = releases
                .firstOrNull { it.id != target.id && it.parsedStatus == ReleaseStatus.PUBLISHED }
                ?.let { "v${it.versionName} (${it.versionCode})" } ?: "v2.4.0 (24)",
            onDismiss = { rollbackTargetDialog = null },
            onConfirmRollback = { reason, fallback ->
                onRollbackRelease(target, reason, fallback)
                rollbackTargetDialog = null
            }
        )
    }
}

@Composable
private fun ReleaseHistoryCard(
    release: AppRelease,
    isBusy: Boolean,
    onPublishDraft: () -> Unit,
    onRequestRollback: () -> Unit
) {
    val (statusBg, statusFg) = when (release.parsedStatus) {
        ReleaseStatus.PUBLISHED -> StatusSuccessBg to StatusSuccess
        ReleaseStatus.DRAFT -> StatusWarningBg to StatusWarning
        ReleaseStatus.ROLLED_BACK -> StatusDangerBg to StatusDanger
    }

    DashboardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "v${release.versionName} (Code ${release.versionCode})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = release.updateTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldPrimary
                )
            }
            StatusPill(
                text = release.parsedStatus.label,
                containerColor = statusBg,
                contentColor = statusFg
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
                text = release.parsedUpdateType.label,
                containerColor = if (release.parsedUpdateType == UpdateType.MANDATORY) StatusDangerBg else EmeraldSoftContainer,
                contentColor = if (release.parsedUpdateType == UpdateType.MANDATORY) StatusDanger else EmeraldPrimary
            )
            StatusPill(
                text = "${release.downloadCount} downloads",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = release.releaseNotes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = "APK: ${release.apkFileName} (${ApkAnalyzer.formatBytes(release.apkSizeBytes)})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "SHA-256: ${release.sha256Checksum.take(28)}... • ${formatFirestoreTimestamp(release.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (release.parsedStatus == ReleaseStatus.ROLLED_BACK && release.rollbackReason.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = StatusDangerBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rollback Info: ${release.rollbackReason}" +
                        if (release.rollbackTargetVersion.isNotBlank()) " (Fallback: ${release.rollbackTargetVersion})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusDanger,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (release.parsedStatus != ReleaseStatus.ROLLED_BACK) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (release.parsedStatus == ReleaseStatus.DRAFT) {
                    Button(
                        onClick = onPublishDraft,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Publish Live")
                    }
                }
                OutlinedButton(
                    onClick = onRequestRollback,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rollback", color = StatusDanger)
                }
            }
        }
    }
}

@Composable
private fun RollbackDialog(
    release: AppRelease,
    fallbackVersion: String,
    onDismiss: () -> Unit,
    onConfirmRollback: (String, String) -> Unit
) {
    var reason by remember { mutableStateOf("Critical bug or compatibility safeguard") }
    var target by remember { mutableStateOf(fallbackVersion) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rollback v${release.versionName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Rolling back prevents SANAM AI clients from receiving this release and logs an audit alert.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rollback Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Fallback Target Version") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRollback(reason, target) },
                colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
            ) {
                Text("Confirm Rollback")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
