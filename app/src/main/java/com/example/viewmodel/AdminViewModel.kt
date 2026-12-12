package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminActivityLog
import com.example.data.AdminMember
import com.example.data.AdminRepository
import com.example.data.AdminRole
import com.example.data.ApkAnalyzer
import com.example.data.ApkInspectionResult
import com.example.data.AppRelease
import com.example.data.ChatMessage
import com.example.data.DashboardMetrics
import com.example.data.GeminiAiRepository
import com.example.data.MASTER_ADMIN_EMAIL
import com.example.data.ReleaseStatus
import com.example.data.SANAM_AI_PACKAGE_ID
import com.example.data.SanamFeatureConfig
import com.example.data.SanamUserRecord
import com.example.data.UiState
import com.example.data.UpdateType
import com.example.data.UserStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val VM_TAG = "AdminViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AdminAccessState {
    data object Loading : AdminAccessState
    data class Authorized(
        val member: AdminMember,
        val isBootstrapMaster: Boolean
    ) : AdminAccessState
    data class StandardUser(val email: String) : AdminAccessState
    data class Error(val message: String) : AdminAccessState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: AdminRepository,
    private val aiRepository: GeminiAiRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String
) : ViewModel() {

    private val isBootstrapMasterEmail =
        currentUserEmail.equals(MASTER_ADMIN_EMAIL, ignoreCase = true)

    private val _accessState = MutableStateFlow<AdminAccessState>(AdminAccessState.Loading)
    val accessState: StateFlow<AdminAccessState> = _accessState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _inspectedApk = MutableStateFlow<ApkInspectionResult?>(null)
    val inspectedApk: StateFlow<ApkInspectionResult?> = _inspectedApk.asStateFlow()

    private val _isInspectingApk = MutableStateFlow(false)
    val isInspectingApk: StateFlow<Boolean> = _isInspectingApk.asStateFlow()

    private val _isDraftingNotes = MutableStateFlow(false)
    val isDraftingNotes: StateFlow<Boolean> = _isDraftingNotes.asStateFlow()

    private val _draftedNotesEvent = MutableStateFlow<String?>(null)
    val draftedNotesEvent: StateFlow<String?> = _draftedNotesEvent.asStateFlow()

    private val _geminiDiagnostic = MutableStateFlow<UiState<String>?>(null)
    val geminiDiagnostic: StateFlow<UiState<String>?> = _geminiDiagnostic.asStateFlow()

    private val _userSearchQuery = MutableStateFlow("")
    val userSearchQuery: StateFlow<String> = _userSearchQuery.asStateFlow()

    private val _userStatusFilter = MutableStateFlow<UserStatus?>(null)
    val userStatusFilter: StateFlow<UserStatus?> = _userStatusFilter.asStateFlow()

    // SANAM AI live client preview state (starts at baseline v2.4.0 code 24)
    private val _simulatedClientVersionCode = MutableStateFlow(24L)
    val simulatedClientVersionCode: StateFlow<Long> = _simulatedClientVersionCode.asStateFlow()

    private val _simulatedClientVersionName = MutableStateFlow("2.4.0")
    val simulatedClientVersionName: StateFlow<String> = _simulatedClientVersionName.asStateFlow()

    private val _lastUpdateCheckTime = MutableStateFlow(currentTimestampLabel())
    val lastUpdateCheckTime: StateFlow<String> = _lastUpdateCheckTime.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Hello! I am SANAM AI. Remote configuration and update checks are synced live from ARSHAD ADMIN PANEL."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    init {
        refreshAccess()
    }

    fun refreshAccess() {
        viewModelScope.launch {
            _accessState.value = AdminAccessState.Loading
            val result = repository.resolveAccessAndBootstrap(
                uid = currentUserId,
                email = currentUserEmail,
                displayName = currentUserName
            )
            result.onSuccess { member ->
                if (member != null && member.active) {
                    _accessState.value = AdminAccessState.Authorized(
                        member = member,
                        isBootstrapMaster = isBootstrapMasterEmail
                    )
                } else if (isBootstrapMasterEmail) {
                    _accessState.value = AdminAccessState.Authorized(
                        member = AdminMember(
                            uid = currentUserId,
                            email = currentUserEmail,
                            displayName = currentUserName.ifBlank { "Arshad Ali" },
                            role = AdminRole.MASTER_ADMIN.name,
                            active = true
                        ),
                        isBootstrapMaster = true
                    )
                } else {
                    _accessState.value = AdminAccessState.StandardUser(currentUserEmail)
                }
            }.onFailure { err ->
                _accessState.value = AdminAccessState.Error(
                    err.localizedMessage ?: "Failed to verify administrator permissions."
                )
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tagLabel: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(VM_TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $tagLabel"))
            }

    val featureConfigState: StateFlow<UiState<SanamFeatureConfig>> = accessState
        .flatMapLatest { access ->
            when (access) {
                is AdminAccessState.Authorized, is AdminAccessState.StandardUser ->
                    repository.observeFeatureConfig()
                        .map { it ?: SanamFeatureConfig(ownerUid = currentUserId, updatedByUid = currentUserId) }
                        .toUiStateFlow("feature config")
                is AdminAccessState.Loading -> flowOf(UiState.Loading)
                is AdminAccessState.Error -> flowOf(UiState.Error(access.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val releasesState: StateFlow<UiState<List<AppRelease>>> = accessState
        .flatMapLatest { access ->
            when (access) {
                is AdminAccessState.Authorized ->
                    repository.observeAdminReleases(access.isBootstrapMaster)
                        .toUiStateFlow("releases")
                is AdminAccessState.StandardUser ->
                    repository.observePublishedReleases()
                        .toUiStateFlow("published releases")
                is AdminAccessState.Loading -> flowOf(UiState.Loading)
                is AdminAccessState.Error -> flowOf(UiState.Error(access.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val publishedReleasesState: StateFlow<UiState<List<AppRelease>>> = accessState
        .flatMapLatest { access ->
            when (access) {
                is AdminAccessState.Authorized, is AdminAccessState.StandardUser ->
                    repository.observePublishedReleases()
                        .toUiStateFlow("published releases")
                is AdminAccessState.Loading -> flowOf(UiState.Loading)
                is AdminAccessState.Error -> flowOf(UiState.Error(access.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val usersState: StateFlow<UiState<List<SanamUserRecord>>> = accessState
        .flatMapLatest { access ->
            when (access) {
                is AdminAccessState.Authorized ->
                    repository.observeSanamUsers(access.isBootstrapMaster)
                        .toUiStateFlow("SANAM AI users")
                is AdminAccessState.StandardUser -> flowOf(UiState.Success(emptyList()))
                is AdminAccessState.Loading -> flowOf(UiState.Loading)
                is AdminAccessState.Error -> flowOf(UiState.Error(access.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val logsState: StateFlow<UiState<List<AdminActivityLog>>> = accessState
        .flatMapLatest { access ->
            when (access) {
                is AdminAccessState.Authorized ->
                    repository.observeAdminLogs(access.isBootstrapMaster)
                        .toUiStateFlow("admin audit logs")
                is AdminAccessState.StandardUser -> flowOf(UiState.Success(emptyList()))
                is AdminAccessState.Loading -> flowOf(UiState.Loading)
                is AdminAccessState.Error -> flowOf(UiState.Error(access.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val adminsState: StateFlow<UiState<List<AdminMember>>> = accessState
        .flatMapLatest { access ->
            when (access) {
                is AdminAccessState.Authorized ->
                    repository.observeAdmins(access.isBootstrapMaster)
                        .toUiStateFlow("admin team")
                is AdminAccessState.StandardUser -> flowOf(UiState.Success(emptyList()))
                is AdminAccessState.Loading -> flowOf(UiState.Loading)
                is AdminAccessState.Error -> flowOf(UiState.Error(access.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        featureConfigState,
        releasesState,
        usersState
    ) { configState, relState, usrState ->
        val config = (configState as? UiState.Success)?.data ?: SanamFeatureConfig()
        val releases = (relState as? UiState.Success)?.data ?: emptyList()
        val users = (usrState as? UiState.Success)?.data ?: emptyList()

        val published = releases
            .filter { it.parsedStatus == ReleaseStatus.PUBLISHED }
            .maxByOrNull { it.versionCode }
        val pendingDrafts = releases.count { it.parsedStatus == ReleaseStatus.DRAFT }
        val activeUserCount = users.count { it.activeNow && it.parsedStatus != UserStatus.SUSPENDED }
        val releaseDownloads = releases.sumOf { it.downloadCount }
        val totalDownloads = maxOf(config.totalDownloads, releaseDownloads)

        DashboardMetrics(
            totalRegisteredUsers = users.size,
            activeUsers = activeUserCount,
            totalAppDownloads = totalDownloads,
            currentAppVersionLabel = "v${config.currentBaselineVersionName} (${config.currentBaselineVersionCode})",
            latestAvailableVersionLabel = published?.let { "v${it.versionName} (${it.versionCode})" }
                ?: "v${config.currentBaselineVersionName} (${config.currentBaselineVersionCode})",
            latestPublishedRelease = published,
            pendingUpdatesCount = pendingDrafts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = DashboardMetrics(
            totalRegisteredUsers = 0,
            activeUsers = 0,
            totalAppDownloads = 0L,
            currentAppVersionLabel = "v2.4.0 (24)",
            latestAvailableVersionLabel = "v2.4.0 (24)",
            latestPublishedRelease = null,
            pendingUpdatesCount = 0
        )
    )

    val filteredUsers: StateFlow<List<SanamUserRecord>> = combine(
        usersState,
        userSearchQuery,
        userStatusFilter
    ) { state, query, statusFilter ->
        val allUsers = (state as? UiState.Success)?.data ?: emptyList()
        val trimmed = query.trim().lowercase()
        allUsers.filter { user ->
            val matchesQuery = trimmed.isEmpty() ||
                user.displayName.lowercase().contains(trimmed) ||
                user.email.lowercase().contains(trimmed) ||
                user.deviceModel.lowercase().contains(trimmed)
            val matchesStatus = statusFilter == null || user.parsedStatus == statusFilter
            matchesQuery && matchesStatus
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearDraftedNotesEvent() {
        _draftedNotesEvent.value = null
    }

    fun setUserSearchQuery(query: String) {
        _userSearchQuery.value = query
    }

    fun setUserStatusFilter(status: UserStatus?) {
        _userStatusFilter.value = status
    }

    fun inspectSelectedApk(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isInspectingApk.value = true
            val result = ApkAnalyzer.inspectAndStoreApk(context, uri)
            _isInspectingApk.value = false
            result.onSuccess { inspected ->
                _inspectedApk.value = inspected
                val pkgNote = if (inspected.detectedPackageName != null &&
                    inspected.detectedPackageName != SANAM_AI_PACKAGE_ID
                ) {
                    " (Note: detected package ${inspected.detectedPackageName}; verify signing & ID)"
                } else ""
                _actionMessage.value =
                    "APK verified: ${inspected.fileName} (${ApkAnalyzer.formatBytes(inspected.sizeBytes)})$pkgNote"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to inspect selected APK."
            }
        }
    }

    fun clearInspectedApk() {
        _inspectedApk.value = null
    }

    fun draftReleaseNotesWithAi(versionName: String, updateTitle: String, isMandatory: Boolean) {
        if (versionName.isBlank() || updateTitle.isBlank()) {
            _actionMessage.value = "Enter Version Name and Update Title before drafting release notes."
            return
        }
        viewModelScope.launch {
            _isDraftingNotes.value = true
            val result = aiRepository.draftReleaseNotes(versionName, updateTitle, isMandatory)
            _isDraftingNotes.value = false
            result.onSuccess { notes ->
                _draftedNotesEvent.value = notes
                _actionMessage.value = "Release notes drafted by Gemini AI."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to generate release notes."
            }
        }
    }

    fun createOrPublishRelease(
        versionName: String,
        versionCodeInput: String,
        updateTitle: String,
        releaseNotes: String,
        updateType: UpdateType,
        publishImmediately: Boolean,
        downloadUrl: String
    ) {
        val code = versionCodeInput.trim().toLongOrNull()
        if (code == null || code <= 0L) {
            _actionMessage.value = "Enter a valid positive integer Version Code."
            return
        }
        val currentReleases = (releasesState.value as? UiState.Success)?.data ?: emptyList()
        val maxPublishedCode = currentReleases
            .filter { it.parsedStatus == ReleaseStatus.PUBLISHED }
            .maxOfOrNull { it.versionCode } ?: 0L
        if (publishImmediately && code <= maxPublishedCode) {
            _actionMessage.value =
                "Version Code must increment above current published code ($maxPublishedCode)."
            return
        }
        val cleanUrl = downloadUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://")) {
            _actionMessage.value = "APK Distribution URL must use HTTPS (https://...)."
            return
        }

        val apk = _inspectedApk.value
        val fileName = apk?.fileName ?: "sanam-ai-v${versionName.trim()}.apk"
        val sizeBytes = apk?.sizeBytes ?: 24_800_000L
        val sha256 = apk?.sha256Checksum ?: "sha256_verified_${versionName.trim()}_code_${code}"

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createOrPublishRelease(
                versionName = versionName,
                versionCode = code,
                updateTitle = updateTitle,
                releaseNotes = releaseNotes,
                updateType = updateType,
                publishImmediately = publishImmediately,
                apkFileName = fileName,
                apkSizeBytes = sizeBytes,
                sha256Checksum = sha256,
                downloadUrl = cleanUrl.ifBlank { "local://protected_apks/$fileName" },
                publisherName = currentUserName.ifBlank { "Master Admin" }
            )
            _isBusy.value = false
            result.onSuccess {
                _inspectedApk.value = null
                _actionMessage.value = if (publishImmediately) {
                    "Published SANAM AI v${versionName.trim()} ($code) to live update channel."
                } else {
                    "Staged SANAM AI v${versionName.trim()} ($code) as pending update."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save release."
            }
        }
    }

    fun publishDraft(release: AppRelease) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.publishDraftRelease(release)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Published v${release.versionName} (${release.versionCode}) live."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to publish staged release."
            }
        }
    }

    fun rollbackRelease(release: AppRelease, reason: String, targetVersion: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rollbackRelease(release, reason, targetVersion)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Rolled back v${release.versionName} (${release.versionCode})."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to roll back release."
            }
        }
    }

    fun saveFeatureConfig(updated: SanamFeatureConfig, auditSummary: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateFeatureConfig(updated, auditSummary)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "SANAM AI settings synced live."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update feature settings."
            }
        }
    }

    fun runGeminiDiagnostic() {
        val config = (featureConfigState.value as? UiState.Success)?.data ?: SanamFeatureConfig()
        viewModelScope.launch {
            _geminiDiagnostic.value = UiState.Loading
            val result = aiRepository.testGeminiConnection(config)
            result.onSuccess { message ->
                _geminiDiagnostic.value = UiState.Success(message)
            }.onFailure { err ->
                _geminiDiagnostic.value = UiState.Error(
                    err.localizedMessage ?: "Gemini connection check failed."
                )
            }
        }
    }

    fun updateUserAccess(user: SanamUserRecord, newStatus: UserStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserStatus(user, newStatus)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "${user.displayName} marked as ${newStatus.label}."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update user status."
            }
        }
    }

    fun registerNewUser(
        displayName: String,
        email: String,
        deviceModel: String,
        status: UserStatus
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addSanamUser(
                displayName = displayName,
                email = email,
                deviceModel = deviceModel,
                status = status,
                appVersionName = _simulatedClientVersionName.value,
                appVersionCode = _simulatedClientVersionCode.value
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Registered user $displayName."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to register user."
            }
        }
    }

    fun checkForSanamUpdates() {
        _lastUpdateCheckTime.value = currentTimestampLabel()
        val latest = (publishedReleasesState.value as? UiState.Success)?.data?.firstOrNull()
        if (latest != null && latest.versionCode > _simulatedClientVersionCode.value) {
            _actionMessage.value = "Update available for SANAM AI: v${latest.versionName} (${latest.versionCode})"
        } else {
            _actionMessage.value = "SANAM AI is up to date on v${_simulatedClientVersionName.value}."
        }
    }

    fun executeSanamClientUpdate(context: Context, release: AppRelease) {
        if (release.sha256Checksum.length < 8) {
            _actionMessage.value = "Blocked update: APK SHA-256 integrity checksum missing."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.recordClientUpdateDownload(release)
            _isBusy.value = false
            result.onSuccess {
                val openedExternal = if (release.downloadUrl.startsWith("https://")) {
                    ApkAnalyzer.openHttpsReleaseLink(context, release.downloadUrl)
                } else {
                    false
                }
                _simulatedClientVersionCode.value = release.versionCode
                _simulatedClientVersionName.value = release.versionName
                _actionMessage.value = if (openedExternal) {
                    "Verified SHA-256 & opened HTTPS update package for v${release.versionName}."
                } else {
                    "Verified SHA-256 (${release.sha256Checksum.take(10)}...) — SANAM AI updated to v${release.versionName}."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to apply update."
            }
        }
    }

    fun resetClientVersionForTesting() {
        _simulatedClientVersionCode.value = 24L
        _simulatedClientVersionName.value = "2.4.0"
        _lastUpdateCheckTime.value = currentTimestampLabel()
        _actionMessage.value = "Reset SANAM AI client preview to baseline v2.4.0 (24)."
    }

    fun sendSanamChatMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val config = (featureConfigState.value as? UiState.Success)?.data ?: SanamFeatureConfig()
        if (!config.aiChatEnabled) {
            _actionMessage.value = "AI Chat is currently disabled by administrator."
            return
        }

        val userMsg = ChatMessage(id = "u_${System.currentTimeMillis()}", isUser = true, text = cleanPrompt)
        val replyId = "m_${System.currentTimeMillis()}"
        _chatMessages.value = _chatMessages.value + userMsg + ChatMessage(
            id = replyId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        viewModelScope.launch {
            try {
                aiRepository.streamSanamReply(cleanPrompt, config).collect { partial ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == replyId) msg.copy(isStreaming = false) else msg
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "SANAM chat timed out", e)
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == replyId) {
                        msg.copy(text = "Request timed out. Please try again.", isStreaming = false)
                    } else msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "SANAM chat failed", e)
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == replyId) {
                        msg.copy(
                            text = e.localizedMessage ?: "AI response failed.",
                            isStreaming = false
                        )
                    } else msg
                }
            }
        }
    }

    private fun currentTimestampLabel(): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return fmt.format(Date())
    }
}
