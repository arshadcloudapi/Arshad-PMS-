package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminRole
import com.example.data.signOutUser
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceOffWhite
import com.example.viewmodel.AdminAccessState
import com.example.viewmodel.AdminViewModel

enum class AdminDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    UPDATES("Updates", Icons.Filled.SystemUpdate, Icons.Outlined.SystemUpdate, "nav_updates"),
    FEATURES("Features", Icons.Filled.SettingsApplications, Icons.Outlined.SettingsApplications, "nav_features"),
    USERS("Users", Icons.Filled.Group, Icons.Outlined.Group, "nav_users"),
    SANAM_AI("SANAM AI", Icons.Filled.PhoneAndroid, Icons.Outlined.PhoneAndroid, "nav_sanam_ai")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShell(
    viewModel: AdminViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val accessState by viewModel.accessState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val featureConfigState by viewModel.featureConfigState.collectAsStateWithLifecycle()
    val releasesState by viewModel.releasesState.collectAsStateWithLifecycle()
    val publishedReleasesState by viewModel.publishedReleasesState.collectAsStateWithLifecycle()
    val filteredUsers by viewModel.filteredUsers.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val adminsState by viewModel.adminsState.collectAsStateWithLifecycle()
    val inspectedApk by viewModel.inspectedApk.collectAsStateWithLifecycle()
    val isInspectingApk by viewModel.isInspectingApk.collectAsStateWithLifecycle()
    val isDraftingNotes by viewModel.isDraftingNotes.collectAsStateWithLifecycle()
    val draftedNotesEvent by viewModel.draftedNotesEvent.collectAsStateWithLifecycle()
    val geminiDiagnostic by viewModel.geminiDiagnostic.collectAsStateWithLifecycle()
    val userSearchQuery by viewModel.userSearchQuery.collectAsStateWithLifecycle()
    val userStatusFilter by viewModel.userStatusFilter.collectAsStateWithLifecycle()
    val clientVerCode by viewModel.simulatedClientVersionCode.collectAsStateWithLifecycle()
    val clientVerName by viewModel.simulatedClientVersionName.collectAsStateWithLifecycle()
    val lastCheckedTime by viewModel.lastUpdateCheckTime.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()

    var currentDest by rememberSaveable { mutableStateOf(AdminDestination.DASHBOARD) }
    var showSecurityScreen by rememberSaveable { mutableStateOf(false) }

    when (val access = accessState) {
        is AdminAccessState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Verifying ARSHAD ADMIN PANEL session...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        is AdminAccessState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                DashboardCard(modifier = Modifier.widthIn(max = 460.dp)) {
                    Text(
                        text = "Session Verification Error",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = access.message,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.refreshAccess() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Retry")
                        }
                        OutlinedButton(
                            onClick = {
                                signOutUser(credentialManager, scope, onSignedOut)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        is AdminAccessState.StandardUser -> {
            Scaffold(
                containerColor = SurfaceOffWhite,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        title = { Text("SANAM AI Client Portal") },
                        actions = {
                            IconButton(
                                onClick = { signOutUser(credentialManager, scope, onSignedOut) },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign out")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = PureWhite)
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    ActionFeedbackBanner(
                        message = actionMessage,
                        onDismiss = viewModel::clearActionMessage
                    )
                    DashboardCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Standard User Access (${access.email})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Master Admin controls are restricted to authorized administrators. You can test SANAM AI update checks and live features below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SanamPreviewScreen(
                            featureConfigState = featureConfigState,
                            publishedReleasesState = publishedReleasesState,
                            clientVersionCode = clientVerCode,
                            clientVersionName = clientVerName,
                            lastCheckedTime = lastCheckedTime,
                            chatMessages = chatMessages,
                            isBusy = isBusy,
                            onCheckUpdates = viewModel::checkForSanamUpdates,
                            onUpdateNow = viewModel::executeSanamClientUpdate,
                            onResetVersionForTesting = viewModel::resetClientVersionForTesting,
                            onSendChatMessage = viewModel::sendSanamChatMessage
                        )
                    }
                }
            }
        }

        is AdminAccessState.Authorized -> {
            if (showSecurityScreen) {
                SecurityAndLogsScreen(
                    logsState = logsState,
                    adminsState = adminsState,
                    onBack = { showSecurityScreen = false }
                )
                return
            }

            if (currentDest != AdminDestination.DASHBOARD) {
                BackHandler {
                    currentDest = AdminDestination.DASHBOARD
                }
            }

            val roleLabel = AdminRole.fromRaw(access.member.role).label

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = SurfaceOffWhite,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = "ARSHAD ADMIN PANEL",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = "SANAM AI • $roleLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showSecurityScreen = true },
                                    modifier = Modifier.testTag("open_security_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = "Open Security and Audit Logs",
                                        tint = EmeraldPrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    },
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "Sign out"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = PureWhite)
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = PureWhite,
                                tonalElevation = 4.dp
                            ) {
                                AdminDestination.entries.forEach { dest ->
                                    val selected = currentDest == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDest = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = EmeraldPrimary,
                                            selectedTextColor = EmeraldPrimary,
                                            indicatorColor = EmeraldSoftContainer
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = PureWhite,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                AdminDestination.entries.forEach { dest ->
                                    val selected = currentDest == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDest = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = EmeraldPrimary,
                                            selectedTextColor = EmeraldPrimary,
                                            indicatorColor = EmeraldSoftContainer
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            ActionFeedbackBanner(
                                message = actionMessage,
                                onDismiss = viewModel::clearActionMessage
                            )

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (currentDest) {
                                    AdminDestination.DASHBOARD -> OverviewScreen(
                                        metrics = metrics,
                                        featureConfigState = featureConfigState,
                                        logsState = logsState,
                                        adminRoleLabel = roleLabel,
                                        onNavigateToUpdates = { currentDest = AdminDestination.UPDATES },
                                        onNavigateToFeatures = { currentDest = AdminDestination.FEATURES },
                                        onNavigateToPreview = { currentDest = AdminDestination.SANAM_AI },
                                        onOpenSecurity = { showSecurityScreen = true }
                                    )

                                    AdminDestination.UPDATES -> UpdatesScreen(
                                        releasesState = releasesState,
                                        inspectedApk = inspectedApk,
                                        isInspectingApk = isInspectingApk,
                                        isDraftingNotes = isDraftingNotes,
                                        draftedNotesEvent = draftedNotesEvent,
                                        isBusy = isBusy,
                                        onSelectApkUri = viewModel::inspectSelectedApk,
                                        onClearInspectedApk = viewModel::clearInspectedApk,
                                        onDraftNotesWithAi = viewModel::draftReleaseNotesWithAi,
                                        onConsumeDraftedNotes = viewModel::clearDraftedNotesEvent,
                                        onCreateOrPublish = viewModel::createOrPublishRelease,
                                        onPublishDraft = viewModel::publishDraft,
                                        onRollbackRelease = viewModel::rollbackRelease
                                    )

                                    AdminDestination.FEATURES -> FeaturesScreen(
                                        featureConfigState = featureConfigState,
                                        geminiDiagnostic = geminiDiagnostic,
                                        isBusy = isBusy,
                                        onSaveConfig = viewModel::saveFeatureConfig,
                                        onRunGeminiDiagnostic = viewModel::runGeminiDiagnostic
                                    )

                                    AdminDestination.USERS -> UsersScreen(
                                        users = filteredUsers,
                                        searchQuery = userSearchQuery,
                                        statusFilter = userStatusFilter,
                                        isBusy = isBusy,
                                        onSearchChange = viewModel::setUserSearchQuery,
                                        onFilterChange = viewModel::setUserStatusFilter,
                                        onUpdateUserStatus = viewModel::updateUserAccess,
                                        onRegisterUser = viewModel::registerNewUser
                                    )

                                    AdminDestination.SANAM_AI -> SanamPreviewScreen(
                                        featureConfigState = featureConfigState,
                                        publishedReleasesState = publishedReleasesState,
                                        clientVersionCode = clientVerCode,
                                        clientVersionName = clientVerName,
                                        lastCheckedTime = lastCheckedTime,
                                        chatMessages = chatMessages,
                                        isBusy = isBusy,
                                        onCheckUpdates = viewModel::checkForSanamUpdates,
                                        onUpdateNow = viewModel::executeSanamClientUpdate,
                                        onResetVersionForTesting = viewModel::resetClientVersionForTesting,
                                        onSendChatMessage = viewModel::sendSanamChatMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
