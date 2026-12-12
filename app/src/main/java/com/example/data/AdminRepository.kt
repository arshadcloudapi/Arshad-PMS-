package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun requireUserEmail(): String {
        return auth.currentUser?.email?.takeIf { it.isNotBlank() }
            ?: "admin@sanamai.app"
    }

    suspend fun resolveAccessAndBootstrap(
        uid: String,
        email: String,
        displayName: String
    ): Result<AdminMember?> {
        val isBootstrap = email.equals(MASTER_ADMIN_EMAIL, ignoreCase = true)
        return try {
            val adminRef = db.collection("admins").document(uid)
            val existingAdmin = adminRef.get().await()
                .toObject(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            if (existingAdmin != null) {
                if (isBootstrap) {
                    ensureInitialWorkspaceSeeded(uid, email, displayName)
                }
                return Result.success(existingAdmin)
            }

            if (isBootstrap) {
                val safeName = displayName.ifBlank { "Arshad Ali" }.take(80)
                val payload = mapOf(
                    "uid" to uid,
                    "email" to email.take(120),
                    "displayName" to safeName,
                    "role" to AdminRole.MASTER_ADMIN.name,
                    "active" to true,
                    "addedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                adminRef.set(payload).await()
                ensureInitialWorkspaceSeeded(uid, email, safeName)
                val created = adminRef.get().await()
                    .toObject(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(created)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$uid")
            Result.failure(e)
        }
    }

    private suspend fun ensureInitialWorkspaceSeeded(
        uid: String,
        email: String,
        displayName: String
    ) {
        val configRef = db.collection("config").document("sanam_features")
        val configSnap = configRef.get().await()
        if (!configSnap.exists()) {
            val configPayload = mapOf(
                "aiChatEnabled" to true,
                "voiceAssistantEnabled" to true,
                "aiGirlInterfaceEnabled" to true,
                "aiRobotInterfaceEnabled" to true,
                "preferredInterfaceMode" to InterfaceMode.DUAL.name,
                "whatsappIntegrationEnabled" to true,
                "whatsappSupportNumber" to "+15550199",
                "geminiModel" to GeminiModelOption.HYDROGEN.modelId,
                "geminiThinkingLevel" to ThinkingOption.LOW.name,
                "geminiMaxTokens" to 4096L,
                "geminiSystemPrompt" to "You are SANAM AI, a responsive and helpful intelligent Android companion.",
                "announcementActive" to true,
                "announcementTitle" to "SANAM AI v2.5 Update Ready",
                "announcementBody" to "Dual AI Girl & Robot interface, faster Gemini streaming, and Samsung One UI optimization.",
                "currentBaselineVersionName" to "2.4.0",
                "currentBaselineVersionCode" to 24L,
                "totalDownloads" to 14820L,
                "ownerUid" to uid,
                "updatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            configRef.set(configPayload).await()
        }

        val releasesSnap = db.collection("releases").limit(1).get().await()
        if (releasesSnap.isEmpty) {
            val baselinePayload = mapOf(
                "ownerUid" to uid,
                "applicationId" to SANAM_AI_PACKAGE_ID,
                "versionName" to "2.4.0",
                "versionCode" to 24L,
                "updateTitle" to "SANAM AI Foundation Release",
                "releaseNotes" to "• Core AI Chat & Voice Assistant\n• WhatsApp quick-reply bridge\n• Stability improvements for Galaxy devices",
                "updateType" to UpdateType.OPTIONAL.name,
                "status" to ReleaseStatus.PUBLISHED.name,
                "apkFileName" to "sanam-ai-v2.4.0-signed.apk",
                "apkSizeBytes" to 22480900L,
                "sha256Checksum" to "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
                "downloadUrl" to "https://releases.sanamai.app/sanam-ai-v2.4.0.apk",
                "downloadCount" to 14820L,
                "rollbackReason" to "",
                "rollbackTargetVersion" to "",
                "publishedByLabel" to displayName.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("releases").document("release_v24").set(baselinePayload).await()
        }

        val usersSnap = db.collection("sanamUsers").limit(1).get().await()
        if (usersSnap.isEmpty) {
            val initialUsers = listOf(
                Triple("user_arshad_s24", "Arshad Ali", "arshadalibaker@gmail.com") to Triple(UserStatus.ACTIVE.name, "Samsung Galaxy S24 Ultra", true),
                Triple("user_aisha_a55", "Aisha Siddiqui", "aisha.s@sanamai.app") to Triple(UserStatus.BETA.name, "Samsung Galaxy A55 5G", true),
                Triple("user_omar_zfold", "Omar Farooq", "omar.f@sanamai.app") to Triple(UserStatus.ACTIVE.name, "Samsung Galaxy Z Fold6", true),
                Triple("user_zara_s23", "Zara Malik", "zara.m@sanamai.app") to Triple(UserStatus.ACTIVE.name, "Samsung Galaxy S23", false),
                Triple("user_bilal_m34", "Bilal Raza", "bilal.r@sanamai.app") to Triple(UserStatus.SUSPENDED.name, "Samsung Galaxy M34", false)
            )
            initialUsers.forEachIndexed { idx, (identity, meta) ->
                val (docId, name, userEmail) = identity
                val (status, device, isNowActive) = meta
                val verCode = if (status == UserStatus.BETA.name) 25L else 24L
                val verName = if (status == UserStatus.BETA.name) "2.5.0-beta" else "2.4.0"
                val userPayload = mapOf(
                    "ownerUid" to uid,
                    "userId" to docId,
                    "displayName" to name,
                    "email" to userEmail,
                    "status" to status,
                    "appVersionName" to verName,
                    "appVersionCode" to verCode,
                    "deviceModel" to device,
                    "activeNow" to isNowActive,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("sanamUsers").document(docId).set(userPayload).await()
            }
        }

        val logsSnap = db.collection("adminLogs").limit(1).get().await()
        if (logsSnap.isEmpty) {
            val logPayload = mapOf(
                "actorUid" to uid,
                "actorEmail" to email.take(120),
                "action" to "WORKSPACE_INITIALIZED",
                "target" to "SANAM AI Control Plane",
                "details" to "Master Admin authenticated via Google Identity and initialized release governance.",
                "severity" to LogSeverity.INFO.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("adminLogs").document().set(logPayload).await()
        }
    }

    fun observeFeatureConfig(): Flow<SanamFeatureConfig?> = flow {
        requireUserId()
        val path = "config/sanam_features"
        emitAll(
            db.collection("config").document("sanam_features")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(SanamFeatureConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    (firestoreError ?: (error as? Exception))?.let {
                        handleFirestoreError(it, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdminReleases(isBootstrapMaster: Boolean): Flow<List<AppRelease>> = flow {
        val uid = requireUserId()
        val path = "releases"
        val query = if (isBootstrapMaster) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("ownerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppRelease::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.versionCode }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    (firestoreError ?: (error as? Exception))?.let {
                        if (auth.currentUser?.uid == uid) handleFirestoreError(it, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublishedReleases(): Flow<List<AppRelease>> = flow {
        val uid = requireUserId()
        val path = "releases"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", ReleaseStatus.PUBLISHED.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppRelease::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.versionCode }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    (firestoreError ?: (error as? Exception))?.let {
                        if (auth.currentUser?.uid == uid) handleFirestoreError(it, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSanamUsers(isBootstrapMaster: Boolean): Flow<List<SanamUserRecord>> = flow {
        val uid = requireUserId()
        val path = "sanamUsers"
        val query = if (isBootstrapMaster) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("ownerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SanamUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    (firestoreError ?: (error as? Exception))?.let {
                        if (auth.currentUser?.uid == uid) handleFirestoreError(it, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdminLogs(isBootstrapMaster: Boolean): Flow<List<AdminActivityLog>> = flow {
        val uid = requireUserId()
        val path = "adminLogs"
        val query = if (isBootstrapMaster) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("actorUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    (firestoreError ?: (error as? Exception))?.let {
                        if (auth.currentUser?.uid == uid) handleFirestoreError(it, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdmins(isBootstrapMaster: Boolean): Flow<List<AdminMember>> = flow {
        val uid = requireUserId()
        val path = "admins"
        val query = if (isBootstrapMaster) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("uid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.email }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    (firestoreError ?: (error as? Exception))?.let {
                        if (auth.currentUser?.uid == uid) handleFirestoreError(it, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrPublishRelease(
        versionName: String,
        versionCode: Long,
        updateTitle: String,
        releaseNotes: String,
        updateType: UpdateType,
        publishImmediately: Boolean,
        apkFileName: String,
        apkSizeBytes: Long,
        sha256Checksum: String,
        downloadUrl: String,
        publisherName: String
    ): Result<Unit> {
        var docPath = "releases"
        return try {
            val uid = requireUserId()
            val cleanVersionName = versionName.trim().take(32)
            val cleanTitle = updateTitle.trim().take(120)
            val cleanNotes = releaseNotes.trim().take(2000)
            val cleanFileName = apkFileName.trim().ifBlank { "sanam-ai-v$cleanVersionName.apk" }.take(160)
            val cleanSha = sha256Checksum.trim().ifBlank { "pending_sha256_verification" }.take(128)
            val cleanUrl = downloadUrl.trim().take(500)

            require(cleanVersionName.isNotEmpty()) { "Version name is required." }
            require(versionCode in 1..1_000_000L) { "Version code must be between 1 and 1,000,000." }
            require(cleanTitle.isNotEmpty()) { "Update title is required." }
            require(cleanNotes.isNotEmpty()) { "Release notes are required." }
            require(
                cleanUrl.isEmpty() || cleanUrl.startsWith("https://") || cleanUrl.startsWith("local://")
            ) { "Download URL must use HTTPS." }

            val status = if (publishImmediately) ReleaseStatus.PUBLISHED.name else ReleaseStatus.DRAFT.name
            val docRef = db.collection("releases").document("release_v${versionCode}_${System.currentTimeMillis() % 10000}")
            docPath = docRef.path

            val payload = mapOf(
                "ownerUid" to uid,
                "applicationId" to SANAM_AI_PACKAGE_ID,
                "versionName" to cleanVersionName,
                "versionCode" to versionCode,
                "updateTitle" to cleanTitle,
                "releaseNotes" to cleanNotes,
                "updateType" to updateType.name,
                "status" to status,
                "apkFileName" to cleanFileName,
                "apkSizeBytes" to apkSizeBytes.coerceIn(0L, 500_000_000L),
                "sha256Checksum" to cleanSha,
                "downloadUrl" to cleanUrl,
                "downloadCount" to 0L,
                "rollbackReason" to "",
                "rollbackTargetVersion" to "",
                "publishedByLabel" to publisherName.ifBlank { "Master Admin" }.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            logAdminActionInternal(
                actorUid = uid,
                action = if (publishImmediately) "PUBLISH_UPDATE" else "STAGE_DRAFT_UPDATE",
                target = "v$cleanVersionName ($versionCode)",
                details = "${updateType.label}: $cleanTitle | SHA-256 ${cleanSha.take(12)}...",
                severity = if (updateType == UpdateType.MANDATORY) LogSeverity.WARNING else LogSeverity.INFO
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishDraftRelease(release: AppRelease): Result<Unit> {
        val docPath = "releases/${release.id}"
        return try {
            val uid = requireUserId()
            require(release.id.isNotBlank()) { "Release ID missing." }
            db.collection("releases").document(release.id).update(
                mapOf(
                    "status" to ReleaseStatus.PUBLISHED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminActionInternal(
                actorUid = uid,
                action = "PUBLISH_STAGED_UPDATE",
                target = "v${release.versionName} (${release.versionCode})",
                details = "Promoted staged APK ${release.apkFileName} to active production rollout.",
                severity = LogSeverity.INFO
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rollbackRelease(
        release: AppRelease,
        reason: String,
        targetVersion: String
    ): Result<Unit> {
        val docPath = "releases/${release.id}"
        return try {
            val uid = requireUserId()
            require(release.id.isNotBlank()) { "Release ID missing." }
            val cleanReason = reason.trim().ifBlank { "Rolled back by administrator" }.take(300)
            val cleanTarget = targetVersion.trim().take(64)

            db.collection("releases").document(release.id).update(
                mapOf(
                    "status" to ReleaseStatus.ROLLED_BACK.name,
                    "rollbackReason" to cleanReason,
                    "rollbackTargetVersion" to cleanTarget,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            logAdminActionInternal(
                actorUid = uid,
                action = "ROLLBACK_RELEASE",
                target = "v${release.versionName} (${release.versionCode})",
                details = "Reason: $cleanReason" + if (cleanTarget.isNotBlank()) " -> Fallback $cleanTarget" else "",
                severity = LogSeverity.CRITICAL
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordClientUpdateDownload(release: AppRelease): Result<Unit> {
        val docPath = "releases/${release.id}"
        return try {
            requireUserId()
            require(release.id.isNotBlank()) { "Release ID missing." }
            db.collection("releases").document(release.id).update(
                mapOf(
                    "downloadCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("config").document("sanam_features").update(
                mapOf(
                    "totalDownloads" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFeatureConfig(
        updated: SanamFeatureConfig,
        auditSummary: String
    ): Result<Unit> {
        val docPath = "config/sanam_features"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "aiChatEnabled" to updated.aiChatEnabled,
                "voiceAssistantEnabled" to updated.voiceAssistantEnabled,
                "aiGirlInterfaceEnabled" to updated.aiGirlInterfaceEnabled,
                "aiRobotInterfaceEnabled" to updated.aiRobotInterfaceEnabled,
                "preferredInterfaceMode" to updated.preferredInterfaceMode,
                "whatsappIntegrationEnabled" to updated.whatsappIntegrationEnabled,
                "whatsappSupportNumber" to updated.whatsappSupportNumber.trim().take(32),
                "geminiModel" to updated.geminiModel,
                "geminiThinkingLevel" to updated.geminiThinkingLevel,
                "geminiMaxTokens" to updated.geminiMaxTokens.coerceIn(256L, 8192L),
                "geminiSystemPrompt" to updated.geminiSystemPrompt.trim().take(500),
                "announcementActive" to updated.announcementActive,
                "announcementTitle" to updated.announcementTitle.trim().take(100),
                "announcementBody" to updated.announcementBody.trim().take(500),
                "currentBaselineVersionName" to updated.currentBaselineVersionName.trim().take(32),
                "currentBaselineVersionCode" to updated.currentBaselineVersionCode.coerceIn(1L, 1_000_000L),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("config").document("sanam_features").update(payload).await()
            logAdminActionInternal(
                actorUid = uid,
                action = "UPDATE_FEATURES",
                target = "SANAM AI Config",
                details = auditSummary.take(500),
                severity = LogSeverity.INFO
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserStatus(user: SanamUserRecord, newStatus: UserStatus): Result<Unit> {
        val docPath = "sanamUsers/${user.id}"
        return try {
            val uid = requireUserId()
            require(user.id.isNotBlank()) { "User document ID missing." }
            db.collection("sanamUsers").document(user.id).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminActionInternal(
                actorUid = uid,
                action = "UPDATE_USER_ACCESS",
                target = user.displayName,
                details = "Changed account status from ${user.status} to ${newStatus.name}.",
                severity = if (newStatus == UserStatus.SUSPENDED) LogSeverity.WARNING else LogSeverity.INFO
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSanamUser(
        displayName: String,
        email: String,
        deviceModel: String,
        status: UserStatus,
        appVersionName: String,
        appVersionCode: Long
    ): Result<Unit> {
        var docPath = "sanamUsers"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            val cleanEmail = email.trim().take(120)
            val cleanDevice = deviceModel.trim().ifBlank { "Samsung Galaxy S24" }.take(80)
            require(cleanName.isNotEmpty()) { "Display name is required." }
            require(cleanEmail.contains("@") && cleanEmail.length >= 3) { "Valid email is required." }

            val docRef = db.collection("sanamUsers").document("user_${System.currentTimeMillis()}")
            docPath = docRef.path
            val payload = mapOf(
                "ownerUid" to uid,
                "userId" to docRef.id,
                "displayName" to cleanName,
                "email" to cleanEmail,
                "status" to status.name,
                "appVersionName" to appVersionName.trim().ifBlank { "2.4.0" }.take(32),
                "appVersionCode" to appVersionCode.coerceIn(1L, 1_000_000L),
                "deviceModel" to cleanDevice,
                "activeNow" to true,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            logAdminActionInternal(
                actorUid = uid,
                action = "REGISTER_USER",
                target = cleanName,
                details = "Registered user on $cleanDevice with status ${status.name}.",
                severity = LogSeverity.INFO
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logSecurityEvent(action: String, target: String, details: String, severity: LogSeverity): Result<Unit> {
        return try {
            val uid = requireUserId()
            logAdminActionInternal(uid, action, target, details, severity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminLogs")
            Result.failure(e)
        }
    }

    private suspend fun logAdminActionInternal(
        actorUid: String,
        action: String,
        target: String,
        details: String,
        severity: LogSeverity
    ) {
        val docRef = db.collection("adminLogs").document()
        val payload = mapOf(
            "actorUid" to actorUid,
            "actorEmail" to requireUserEmail().take(120),
            "action" to action.take(80),
            "target" to target.take(120),
            "details" to details.take(500),
            "severity" to severity.name,
            "createdAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
