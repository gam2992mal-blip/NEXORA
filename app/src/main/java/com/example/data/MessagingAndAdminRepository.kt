package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MessagingAndAdminRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- CONVERSATIONS & REAL-TIME MESSAGES ---
    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations").whereArrayContains("memberUids", uid).limit(50).snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "conversations", uid)

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid).limit(100).snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "conversations/$conversationId/messages", uid)

    suspend fun createDirectConversation(target: PublicProfile, myName: String): Result<String> =
        try {
            val uid = requireUserId()
            val members = listOf(uid, target.userId).distinct().sorted()
            val docId = "dm_${members.joinToString("_")}".replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(120)
            val docRef = db.collection("conversations").document(docId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "conversationType" to "DIRECT",
                        "title" to target.displayName.take(100),
                        "description" to "Private chat with @${target.username}",
                        "memberUids" to members,
                        "adminUids" to members,
                        "createdBy" to uid,
                        "lastMessageText" to "Conversation started",
                        "lastMessageSenderId" to uid,
                        "disappearingEnabled" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                docRef.collection("messages").document().set(
                    mapOf(
                        "conversationId" to docId,
                        "senderId" to uid,
                        "senderName" to myName.take(80),
                        "text" to "Started a direct chat on NEXORA",
                        "messageType" to "SYSTEM",
                        "edited" to false,
                        "deletedForEveryone" to false,
                        "pinned" to false,
                        "memberUids" to members,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }

    suspend fun createGroupConversation(
        title: String,
        description: String,
        selectedMemberUids: List<String>,
        creatorName: String,
    ): Result<String> = try {
        val uid = requireUserId()
        require(title.trim().length in 1..100) { "Group title required" }
        val members = (selectedMemberUids + uid).distinct().take(50)
        val docRef = db.collection("conversations").document()
        docRef.set(
            mapOf(
                "conversationType" to "GROUP",
                "title" to title.trim(),
                "description" to description.trim().take(300),
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "createdBy" to uid,
                "lastMessageText" to "$creatorName created the group",
                "lastMessageSenderId" to uid,
                "disappearingEnabled" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations")
        Result.failure(e)
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        replyToText: String = "",
    ): Result<Unit> = runMutation(OperationType.CREATE, "conversations/${conversation.id}/messages") {
        val uid = requireUserId()
        val clean = text.trim()
        require(clean.isNotEmpty() && clean.length <= 2000) { "Message must be 1-2000 chars" }
        val validType = if (messageType in listOf("TEXT", "VOICE_NOTE", "ATTACHMENT", "SYSTEM")) messageType else "TEXT"
        val payload = mutableMapOf<String, Any>(
            "conversationId" to conversation.id,
            "senderId" to uid,
            "senderName" to senderName.take(80),
            "text" to clean,
            "messageType" to validType,
            "edited" to false,
            "deletedForEveryone" to false,
            "pinned" to false,
            "memberUids" to conversation.memberUids,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (replyToText.isNotBlank()) payload["replyToText"] = replyToText.take(300)
        db.collection("conversations").document(conversation.id)
            .collection("messages").document().set(payload).await()
        db.collection("conversations").document(conversation.id).update(
            mapOf(
                "lastMessageText" to clean.take(500),
                "lastMessageSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun reactToMessage(conversationId: String, messageId: String, emoji: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId).update(
                    mapOf("reactionEmoji" to emoji.take(16), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
        }

    suspend fun pinMessage(conversation: Conversation, message: ChatMessage): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/${conversation.id}/messages/${message.id}") {
            requireUserId()
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(message.id).update(
                    mapOf("pinned" to !message.pinned, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "pinnedMessageText" to if (!message.pinned) message.text.take(500) else "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun editMessage(conversationId: String, messageId: String, newText: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            requireUserId()
            val clean = newText.trim()
            require(clean.length in 1..2000) { "Message cannot be empty" }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId).update(
                    mapOf("text" to clean, "edited" to true, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
        }

    suspend fun deleteMessageForEveryone(conversationId: String, messageId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId).update(
                    mapOf("text" to "", "deletedForEveryone" to true, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
        }

    suspend fun toggleDisappearing(conversation: Conversation): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/${conversation.id}") {
            requireUserId()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "disappearingEnabled" to !conversation.disappearingEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- NOTIFICATIONS ---
    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications").whereEqualTo("recipientUid", uid).limit(50).snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "notifications", uid)

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "notifications/$notifId") {
            requireUserId()
            db.collection("notifications").document(notifId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- REPORTS & VERIFICATION REQUESTS ---
    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        reason: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        require(reason.trim().length in 3..500) { "Please provide a clear reason (3+ chars)" }
        val safeType = if (targetType in listOf("POST", "USER", "CHANNEL", "GROUP")) targetType else "POST"
        db.collection("reports").document().set(
            mapOf(
                "reporterId" to uid,
                "reporterName" to reporterName.take(80),
                "targetType" to safeType,
                "targetId" to targetId.take(128),
                "reason" to reason.trim(),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun submitVerificationRequest(
        profile: PublicProfile,
        requestedBadge: String,
        reason: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "verification_requests") {
        val uid = requireUserId()
        require(reason.trim().length in 3..500) { "Reason required (3+ chars)" }
        val safeBadge = if (requestedBadge in listOf("VERIFIED", "CREATOR", "BUSINESS")) requestedBadge else "VERIFIED"
        db.collection("verification_requests").document().set(
            mapOf(
                "userId" to uid,
                "displayName" to profile.displayName.take(80),
                "username" to profile.username.take(32),
                "reason" to reason.trim(),
                "requestedBadge" to safeBadge,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- ANNOUNCEMENTS, RELEASES, PLATFORM CONFIG ---
    fun observeActiveAnnouncements(uid: String): Flow<List<Announcement>> =
        db.collection("announcements").whereEqualTo("active", true).limit(10).snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "announcements", uid)

    fun observeLatestRelease(uid: String): Flow<AppRelease?> =
        db.collection("app_releases").whereEqualTo("latest", true).limit(5).snapshots()
            .map { snap ->
                snap.toObjects(AppRelease::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .maxByOrNull { it.versionCode }
            }
            .logAndRethrow(OperationType.LIST, "app_releases", uid)

    fun observePlatformConfig(uid: String): Flow<PlatformConfig?> =
        db.collection("platform_config").document(PLATFORM_CONFIG_DOC_ID).snapshots()
            .map { it.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.GET, "platform_config/$PLATFORM_CONFIG_DOC_ID", uid)

    // --- OWNER ADMIN OPERATIONS ---
    fun observeAllReportsForAdmin(uid: String): Flow<List<ReportItem>> =
        db.collection("reports").limit(60).snapshots()
            .map { snap ->
                snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "reports", uid)

    fun observeAllVerificationRequestsForAdmin(uid: String): Flow<List<VerificationRequest>> =
        db.collection("verification_requests").limit(60).snapshots()
            .map { snap ->
                snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "verification_requests", uid)

    fun observeAllUsersForAdmin(uid: String): Flow<List<PrivateUser>> =
        db.collection("users").limit(80).snapshots()
            .map { it.toObjects(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "users", uid)

    fun observeAuditLogsForAdmin(uid: String): Flow<List<AuditLog>> =
        db.collection("audit_logs").limit(60).snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "audit_logs", uid)

    suspend fun adminToggleVerify(target: PublicProfile): Result<Unit> =
        runMutation(OperationType.UPDATE, "public_profiles/${target.userId}") {
            val uid = requireUserId()
            val next = !target.verified
            db.collection("public_profiles").document(target.userId).update(
                mapOf("verified" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAudit(uid, if (next) "USER_VERIFIED" else "USER_UNVERIFIED", "${target.displayName} (@${target.username})")
        }

    suspend fun adminToggleSuspend(target: PublicProfile): Result<Unit> =
        runMutation(OperationType.UPDATE, "public_profiles/${target.userId}") {
            val uid = requireUserId()
            val next = !target.suspended
            db.collection("public_profiles").document(target.userId).update(
                mapOf("suspended" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAudit(uid, if (next) "USER_SUSPENDED" else "USER_RESTORED", "${target.displayName} (@${target.username})")
        }

    suspend fun adminResolveReport(report: ReportItem, status: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "reports/${report.id}") {
            val uid = requireUserId()
            db.collection("reports").document(report.id).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAudit(uid, "REPORT_$status", "${report.targetType}:${report.targetId}")
        }

    suspend fun adminHandleVerification(req: VerificationRequest, approve: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "verification_requests/${req.id}") {
            val uid = requireUserId()
            val status = if (approve) "APPROVED" else "REJECTED"
            db.collection("verification_requests").document(req.id).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (approve) {
                db.collection("public_profiles").document(req.userId).update(
                    mapOf(
                        "verified" to true,
                        "accountType" to if (req.requestedBadge == "VERIFIED") "FREE" else req.requestedBadge,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            logAudit(uid, "VERIFY_$status", "${req.displayName} (${req.requestedBadge})")
        }

    suspend fun adminPublishAnnouncement(
        titleEn: String,
        titleAr: String,
        bodyEn: String,
        bodyAr: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "announcements") {
        val uid = requireUserId()
        db.collection("announcements").document().set(
            mapOf(
                "authorId" to uid,
                "titleEn" to titleEn.trim().take(120),
                "titleAr" to titleAr.trim().take(120),
                "bodyEn" to bodyEn.trim().take(1000),
                "bodyAr" to bodyAr.trim().take(1000),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(uid, "ANNOUNCEMENT_PUBLISHED", titleEn.trim().take(120))
    }

    suspend fun adminPublishRelease(
        versionName: String,
        versionCode: Long,
        fileSizeLabel: String,
        releaseDate: String,
        releaseNotes: String,
        apkUrl: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "app_releases") {
        val uid = requireUserId()
        val id = "v_${versionName.replace(Regex("[^a-zA-Z0-9]"), "_")}".take(40)
        db.collection("app_releases").document(id).set(
            mapOf(
                "versionName" to versionName.trim().take(32),
                "versionCode" to versionCode.coerceAtLeast(1L),
                "fileSizeLabel" to fileSizeLabel.trim().take(40),
                "releaseDate" to releaseDate.trim().take(40),
                "releaseNotes" to releaseNotes.trim().take(1500),
                "apkUrl" to apkUrl.trim().take(500),
                "latest" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(uid, "RELEASE_PUBLISHED", "v$versionName ($versionCode)")
    }

    suspend fun adminSavePlatformConfig(
        founderNameEn: String,
        founderNameAr: String,
        developerBrandEn: String,
        developerBrandAr: String,
        maintenanceMode: Boolean,
    ): Result<Unit> = runMutation(OperationType.WRITE, "platform_config/$PLATFORM_CONFIG_DOC_ID") {
        val uid = requireUserId()
        db.collection("platform_config").document(PLATFORM_CONFIG_DOC_ID).set(
            mapOf(
                "founderNameEn" to founderNameEn.trim().take(80),
                "founderNameAr" to founderNameAr.trim().take(80),
                "developerBrandEn" to developerBrandEn.trim().take(60),
                "developerBrandAr" to developerBrandAr.trim().take(60),
                "maintenanceMode" to maintenanceMode,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(uid, "PLATFORM_CONFIG_UPDATED", "Founder: $founderNameEn | Maintenance: $maintenanceMode")
    }

    private suspend fun logAudit(actorUid: String, action: String, targetSummary: String) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "action" to action.take(120),
                    "targetSummary" to targetSummary.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }

    private suspend inline fun runMutation(
        op: OperationType,
        path: String,
        block: () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
