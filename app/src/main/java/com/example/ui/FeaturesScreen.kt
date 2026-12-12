package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Announcement
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GeminiModelOption
import com.example.data.InterfaceMode
import com.example.data.SanamFeatureConfig
import com.example.data.ThinkingOption
import com.example.data.UiState
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeaturesScreen(
    featureConfigState: UiState<SanamFeatureConfig>,
    geminiDiagnostic: UiState<String>?,
    isBusy: Boolean,
    onSaveConfig: (SanamFeatureConfig, String) -> Unit,
    onRunGeminiDiagnostic: () -> Unit
) {
    val remoteConfig = (featureConfigState as? UiState.Success)?.data ?: SanamFeatureConfig()
    var draft by remember(remoteConfig) { mutableStateOf(remoteConfig) }

    LaunchedEffect(remoteConfig) {
        draft = remoteConfig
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
                    title = "SANAM AI Feature Controls",
                    subtitle = "Remote toggles & Gemini runtime settings synced live"
                )
            }

            item {
                DashboardCard {
                    Text(
                        text = "Core Assistant Modules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))

                    FeatureToggleRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "AI Chat Features",
                        subtitle = "Enable live conversational Gemini chat inside SANAM AI",
                        checked = draft.aiChatEnabled,
                        testTag = "toggle_ai_chat",
                        onCheckedChange = { draft = draft.copy(aiChatEnabled = it) }
                    )
                    FeatureToggleRow(
                        icon = Icons.Filled.Mic,
                        title = "Voice Assistant",
                        subtitle = "Hands-free voice interaction & speech responses",
                        checked = draft.voiceAssistantEnabled,
                        testTag = "toggle_voice_assistant",
                        onCheckedChange = { draft = draft.copy(voiceAssistantEnabled = it) }
                    )
                    FeatureToggleRow(
                        icon = Icons.Filled.SmartToy,
                        title = "WhatsApp Integration",
                        subtitle = "Allow WhatsApp quick-reply & bridge handoff",
                        checked = draft.whatsappIntegrationEnabled,
                        testTag = "toggle_whatsapp",
                        onCheckedChange = { draft = draft.copy(whatsappIntegrationEnabled = it) }
                    )

                    if (draft.whatsappIntegrationEnabled) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draft.whatsappSupportNumber,
                            onValueChange = { draft = draft.copy(whatsappSupportNumber = it) },
                            label = { Text("WhatsApp Bridge Number") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whatsapp_number_input")
                        )
                    }
                }
            }

            item {
                DashboardCard {
                    Text(
                        text = "AI Girl & Robot Interface",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))

                    FeatureToggleRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = "AI Girl Interface",
                        subtitle = "Expressive human-companion persona UI",
                        checked = draft.aiGirlInterfaceEnabled,
                        testTag = "toggle_ai_girl",
                        onCheckedChange = { draft = draft.copy(aiGirlInterfaceEnabled = it) }
                    )
                    FeatureToggleRow(
                        icon = Icons.Filled.SmartToy,
                        title = "AI Robot Interface",
                        subtitle = "Cybernetic holographic robot persona UI",
                        checked = draft.aiRobotInterfaceEnabled,
                        testTag = "toggle_ai_robot",
                        onCheckedChange = { draft = draft.copy(aiRobotInterfaceEnabled = it) }
                    )

                    Spacer(Modifier.height(8.dp))
                    Text("Default Client Interface Mode", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InterfaceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draft.preferredInterfaceMode == mode.name,
                                onClick = { draft = draft.copy(preferredInterfaceMode = mode.name) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }

            item {
                DashboardCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gemini API Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "APP CHECK SECURED",
                            containerColor = EmeraldSoftContainer,
                            contentColor = EmeraldPrimary
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    Surface(
                        color = EmeraldSoftContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Private Gemini API keys are never exposed or stored in client UI. Requests authenticate via Firebase AI Logic & App Check.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Active Gemini Model", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GeminiModelOption.entries.forEach { option ->
                            FilterChip(
                                selected = draft.geminiModel == option.modelId,
                                onClick = {
                                    val adjustedThinking =
                                        if (option != GeminiModelOption.FLASH_LITE &&
                                            draft.geminiThinkingLevel == ThinkingOption.MINIMAL.name
                                        ) ThinkingOption.LOW.name else draft.geminiThinkingLevel
                                    draft = draft.copy(
                                        geminiModel = option.modelId,
                                        geminiThinkingLevel = adjustedThinking
                                    )
                                },
                                label = { Text(option.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Thinking Level", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThinkingOption.entries.forEach { thinking ->
                            val allowed = !(thinking == ThinkingOption.MINIMAL &&
                                draft.geminiModel != GeminiModelOption.FLASH_LITE.modelId)
                            FilterChip(
                                selected = draft.geminiThinkingLevel == thinking.name,
                                enabled = allowed,
                                onClick = { draft = draft.copy(geminiThinkingLevel = thinking.name) },
                                label = { Text(thinking.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.geminiSystemPrompt,
                        onValueChange = { draft = draft.copy(geminiSystemPrompt = it) },
                        label = { Text("SANAM AI System Instruction") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_system_prompt_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRunGeminiDiagnostic,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_gemini_connection_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Test Live Gemini Connection")
                    }

                    when (geminiDiagnostic) {
                        is UiState.Loading -> {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Pinging Gemini via Firebase AI Logic...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UiState.Success -> {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = StatusSuccessBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Gemini Live: ${geminiDiagnostic.data}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusSuccess,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        is UiState.Error -> {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = StatusDangerBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = geminiDiagnostic.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusDanger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        null -> {}
                    }
                }
            }

            item {
                DashboardCard {
                    FeatureToggleRow(
                        icon = Icons.AutoMirrored.Filled.Announcement,
                        title = "New Feature Announcements",
                        subtitle = "Broadcast banner inside SANAM AI client",
                        checked = draft.announcementActive,
                        testTag = "toggle_announcement",
                        onCheckedChange = { draft = draft.copy(announcementActive = it) }
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = draft.announcementTitle,
                        onValueChange = { draft = draft.copy(announcementTitle = it) },
                        label = { Text("Announcement Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_title_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = draft.announcementBody,
                        onValueChange = { draft = draft.copy(announcementBody = it) },
                        label = { Text("Announcement Message") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_body_input")
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val summary = "Chat=${draft.aiChatEnabled}, Voice=${draft.voiceAssistantEnabled}, " +
                            "Mode=${draft.preferredInterfaceMode}, WhatsApp=${draft.whatsappIntegrationEnabled}, " +
                            "Model=${draft.geminiModel}"
                        onSaveConfig(draft, summary)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_features_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Syncing Configuration...")
                    } else {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save & Sync to SANAM AI", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun FeatureToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = EmeraldPrimary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
