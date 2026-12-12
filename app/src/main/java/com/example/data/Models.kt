package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MASTER_ADMIN_EMAIL = "arshadalibaker@gmail.com"
const val SANAM_AI_PACKAGE_ID = "com.aistudio.sanamai.app"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AdminRole(val label: String) {
    MASTER_ADMIN("Master Admin"),
    RELEASE_MANAGER("Release Manager"),
    VIEWER("Viewer");

    companion object {
        fun fromRaw(raw: String?): AdminRole =
            entries.firstOrNull { it.name == raw } ?: VIEWER
    }
}

enum class ReleaseStatus(val label: String) {
    DRAFT("Pending / Draft"),
    PUBLISHED("Published"),
    ROLLED_BACK("Rolled Back");

    companion object {
        fun fromRaw(raw: String?): ReleaseStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class UpdateType(val label: String) {
    OPTIONAL("Optional Update"),
    MANDATORY("Mandatory Update");

    companion object {
        fun fromRaw(raw: String?): UpdateType =
            entries.firstOrNull { it.name == raw } ?: OPTIONAL
    }
}

enum class UserStatus(val label: String) {
    ACTIVE("Active"),
    BETA("Beta Tester"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): UserStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class InterfaceMode(val label: String) {
    AI_GIRL("AI Girl"),
    AI_ROBOT("AI Robot"),
    DUAL("Dual (Girl + Robot)");

    companion object {
        fun fromRaw(raw: String?): InterfaceMode =
            entries.firstOrNull { it.name == raw } ?: DUAL
    }
}

enum class GeminiModelOption(val modelId: String, val label: String) {
    HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen (Default)"),
    FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite (Ultra Fast)"),
    FLASH_38("gemini-3.8-flash", "Gemini 3.8 Flash");

    companion object {
        fun fromRaw(raw: String?): GeminiModelOption =
            entries.firstOrNull { it.modelId == raw } ?: HYDROGEN
    }
}

enum class ThinkingOption(val label: String) {
    LOW("LOW"),
    MINIMAL("MINIMAL"),
    MEDIUM("MEDIUM");

    companion object {
        fun fromRaw(raw: String?): ThinkingOption =
            entries.firstOrNull { it.name == raw } ?: LOW
    }
}

enum class LogSeverity {
    INFO,
    WARNING,
    CRITICAL;

    companion object {
        fun fromRaw(raw: String?): LogSeverity =
            entries.firstOrNull { it.name == raw } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = AdminRole.VIEWER.name,
    val active: Boolean = true,
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: AdminRole get() = AdminRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class SanamFeatureConfig(
    @DocumentId val id: String = "",
    val aiChatEnabled: Boolean = true,
    val voiceAssistantEnabled: Boolean = true,
    val aiGirlInterfaceEnabled: Boolean = true,
    val aiRobotInterfaceEnabled: Boolean = true,
    val preferredInterfaceMode: String = InterfaceMode.DUAL.name,
    val whatsappIntegrationEnabled: Boolean = true,
    val whatsappSupportNumber: String = "+15550199",
    val geminiModel: String = GeminiModelOption.HYDROGEN.modelId,
    val geminiThinkingLevel: String = ThinkingOption.LOW.name,
    val geminiMaxTokens: Long = 4096L,
    val geminiSystemPrompt: String = "You are SANAM AI, an intelligent, warm, and responsive assistant on Android.",
    val announcementActive: Boolean = true,
    val announcementTitle: String = "SANAM AI Dual Core Live",
    val announcementBody: String = "Switch seamlessly between AI Girl and AI Robot modes with faster Gemini streaming.",
    val currentBaselineVersionName: String = "2.4.0",
    val currentBaselineVersionCode: Long = 24L,
    val totalDownloads: Long = 14820L,
    val ownerUid: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppRelease(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val applicationId: String = SANAM_AI_PACKAGE_ID,
    val versionName: String = "",
    val versionCode: Long = 1L,
    val updateTitle: String = "",
    val releaseNotes: String = "",
    val updateType: String = UpdateType.OPTIONAL.name,
    val status: String = ReleaseStatus.DRAFT.name,
    val apkFileName: String = "",
    val apkSizeBytes: Long = 0L,
    val sha256Checksum: String = "",
    val downloadUrl: String = "",
    val downloadCount: Long = 0L,
    val rollbackReason: String = "",
    val rollbackTargetVersion: String = "",
    val publishedByLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ReleaseStatus get() = ReleaseStatus.fromRaw(status)
    val parsedUpdateType: UpdateType get() = UpdateType.fromRaw(updateType)
}

@Keep
@IgnoreExtraProperties
data class SanamUserRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val status: String = UserStatus.ACTIVE.name,
    val appVersionName: String = "2.4.0",
    val appVersionCode: Long = 24L,
    val deviceModel: String = "Samsung Galaxy S24",
    val activeNow: Boolean = false,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: UserStatus get() = UserStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val target: String = "",
    val details: String = "",
    val severity: String = LogSeverity.INFO.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedSeverity: LogSeverity get() = LogSeverity.fromRaw(severity)
}

data class ApkInspectionResult(
    val fileName: String,
    val sizeBytes: Long,
    val sha256Checksum: String,
    val detectedPackageName: String?,
    val detectedVersionName: String?,
    val detectedVersionCode: Long?,
    val localProtectedPath: String
)

data class DashboardMetrics(
    val totalRegisteredUsers: Int,
    val activeUsers: Int,
    val totalAppDownloads: Long,
    val currentAppVersionLabel: String,
    val latestAvailableVersionLabel: String,
    val latestPublishedRelease: AppRelease?,
    val pendingUpdatesCount: Int
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)
