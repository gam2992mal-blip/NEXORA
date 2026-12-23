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
import kotlin.math.abs

class SocialRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun isFounderOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(FOUNDER_OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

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

    // --- BOOTSTRAP & PROFILES ---
    suspend fun ensureCurrentUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val user = auth.currentUser!!
        val pubRef = db.collection("public_profiles").document(uid)
        val privRef = db.collection("users").document(uid)
        return try {
            val founder = isFounderOwner()
            val pubSnap = pubRef.get().await()
            if (!pubSnap.exists()) {
                val baseName = if (founder) "Gamal Moussa" else (user.displayName?.takeIf { it.isNotBlank() } ?: "NEXORA User")
                val rawHandle = if (founder) "gamal_gentle" else baseName.lowercase()
                    .replace(Regex("[^a-z0-9]"), "_")
                    .trim('_')
                    .take(18)
                    .ifBlank { "nexora_${uid.take(6)}" }
                val palette = listOf("#2563EB", "#7C3AED", "#0891B2", "#059669", "#D97706", "#DB2777")
                val colorHex = palette[abs(uid.hashCode()) % palette.size]
                val bio = if (founder) "Founder & Developer of NEXORA — GENTLE | تواصل، شارك، اكتشف" else "Connecting on NEXORA"
                pubRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to baseName.take(80),
                        "username" to rawHandle.take(32),
                        "bio" to bio,
                        "avatarColorHex" to colorHex,
                        "verified" to founder,
                        "founderBadge" to founder,
                        "accountType" to if (founder) "CREATOR" else "FREE",
                        "privateAccount" to false,
                        "suspended" to false,
                        "followersCount" to 0L,
                        "followingCount" to 0L,
                        "postsCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val privSnap = privRef.get().await()
            if (!privSnap.exists()) {
                privRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to (user.email ?: "").take(160),
                        "phoneNumber" to "",
                        "countryCode" to "+20",
                        "phoneVerified" to false,
                        "twoFactorEnabled" to false,
                        "preferredLanguage" to "en",
                        "darkMode" to true,
                        "notifMessages" to true,
                        "notifLikes" to true,
                        "notifFollows" to true,
                        "notifCalls" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    fun observePublicProfile(userId: String): Flow<PublicProfile?> =
        db.collection("public_profiles").document(userId).snapshots()
            .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.GET, "public_profiles/$userId", auth.currentUser?.uid ?: "")

    fun observePrivateUser(userId: String): Flow<PrivateUser?> =
        db.collection("users").document(userId).snapshots()
            .map { it.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.GET, "users/$userId", userId)

    fun observeActiveProfiles(uid: String): Flow<List<PublicProfile>> =
        db.collection("public_profiles").whereEqualTo("suspended", false).limit(50).snapshots()
            .map { snap ->
                snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.founderBadge }
            }
            .logAndRethrow(OperationType.LIST, "public_profiles", uid)

    suspend fun updatePublicProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarColorHex: String,
        privateAccount: Boolean,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "public_profiles") {
        val uid = requireUserId()
        require(displayName.trim().length in 1..80) { "Display name must be 1-80 characters" }
        require(username.trim().length in 2..32) { "Username must be 2-32 characters" }
        require(bio.trim().length <= 280) { "Bio max 280 characters" }
        db.collection("public_profiles").document(uid).update(
            mapOf(
                "displayName" to displayName.trim(),
                "username" to username.trim().lowercase().replace(Regex("\\s+"), "_"),
                "bio" to bio.trim(),
                "avatarColorHex" to avatarColorHex,
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun updatePrivateSettings(
        phoneNumber: String? = null,
        countryCode: String? = null,
        twoFactorEnabled: Boolean? = null,
        preferredLanguage: String? = null,
        darkMode: Boolean? = null,
        notifMessages: Boolean? = null,
        notifLikes: Boolean? = null,
        notifFollows: Boolean? = null,
        notifCalls: Boolean? = null,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        phoneNumber?.let { updates["phoneNumber"] = it.trim().take(32) }
        countryCode?.let { updates["countryCode"] = it.trim().take(10) }
        twoFactorEnabled?.let { updates["twoFactorEnabled"] = it }
        preferredLanguage?.let { if (it in listOf("en", "ar")) updates["preferredLanguage"] = it }
        darkMode?.let { updates["darkMode"] = it }
        notifMessages?.let { updates["notifMessages"] = it }
        notifLikes?.let { updates["notifLikes"] = it }
        notifFollows?.let { updates["notifFollows"] = it }
        notifCalls?.let { updates["notifCalls"] = it }
        db.collection("users").document(uid).update(updates).await()
    }

    // --- POSTS & SHORT VIDEOS ---
    fun observePublicPosts(uid: String): Flow<List<Post>> =
        db.collection("posts").whereEqualTo("visibility", "PUBLIC").limit(60).snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<Post> { it.pinned }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .logAndRethrow(OperationType.LIST, "posts", uid)

    fun observeMyPosts(uid: String): Flow<List<Post>> =
        db.collection("posts").whereEqualTo("authorId", uid).limit(40).snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<Post> { it.pinned }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .logAndRethrow(OperationType.LIST, "posts", uid)

    suspend fun createPost(
        profile: PublicProfile,
        content: String,
        hashtagsRaw: String,
        locationLabel: String,
        mediaType: String,
        mediaUrl: String,
        visibility: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "posts") {
        val uid = requireUserId()
        val trimmedContent = content.trim()
        require(trimmedContent.length in 1..2000) { "Post content required (max 2000 chars)" }
        val tags = hashtagsRaw.split(",", " ", "#")
            .map { it.trim().lowercase().replace(Regex("[^a-z0-9_\\u0600-\\u06FF]"), "") }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        val validMedia = if (mediaType in listOf("TEXT", "SHORT_VIDEO", "PHOTO_NOTE")) mediaType else "TEXT"
        val validVis = if (visibility in listOf("PUBLIC", "PRIVATE")) visibility else "PUBLIC"
        val payload = mapOf(
            "authorId" to uid,
            "authorName" to profile.displayName.ifBlank { "NEXORA User" }.take(80),
            "authorUsername" to profile.username.ifBlank { "user" }.take(32),
            "authorVerified" to profile.verified,
            "authorFounder" to (profile.founderBadge && isFounderOwner()),
            "authorColorHex" to profile.avatarColorHex.ifBlank { "#2563EB" },
            "content" to trimmedContent,
            "hashtags" to tags,
            "locationLabel" to locationLabel.trim().take(120),
            "mediaType" to validMedia,
            "mediaUrl" to mediaUrl.trim().take(500),
            "visibility" to validVis,
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "viewsCount" to 0L,
            "pinned" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("posts").document().set(payload).await()
        db.collection("public_profiles").document(uid).update(
            mapOf("postsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun togglePinPost(post: Post): Result<Unit> = runMutation(OperationType.UPDATE, "posts/${post.id}") {
        requireUserId()
        db.collection("posts").document(post.id).update(
            mapOf("pinned" to !post.pinned, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun deletePost(post: Post): Result<Unit> = runMutation(OperationType.DELETE, "posts/${post.id}") {
        val uid = requireUserId()
        db.collection("posts").document(post.id).delete().await()
        if (post.authorId == uid) {
            db.collection("public_profiles").document(uid).update(
                mapOf("postsCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun toggleLikePost(post: Post, reaction: String = "LIKE"): Result<Boolean> =
        try {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
            val snap = likeRef.get().await()
            if (snap.exists()) {
                likeRef.delete().await()
                val nextCount = (post.likesCount - 1L).coerceAtLeast(0L)
                db.collection("posts").document(post.id).update(
                    mapOf("likesCount" to nextCount, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                Result.success(false)
            } else {
                val safeReaction = if (reaction in listOf("LIKE", "LOVE", "FIRE", "CLAP")) reaction else "LIKE"
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "reaction" to safeReaction,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("posts").document(post.id).update(
                    mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                if (post.authorId != uid) {
                    createNotification(
                        recipientUid = post.authorId,
                        actorName = auth.currentUser?.displayName ?: "Member",
                        notifType = "LIKE",
                        title = "New reaction on your post",
                        body = post.content.take(90),
                    )
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/likes")
            Result.failure(e)
        }

    fun observeComments(postId: String, uid: String): Flow<List<PostComment>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId).limit(60).snapshots()
            .map { snap ->
                snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "posts/$postId/comments", uid)

    suspend fun addComment(post: Post, profile: PublicProfile, text: String): Result<Unit> =
        runMutation(OperationType.CREATE, "posts/${post.id}/comments") {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.length in 1..800) { "Comment must be 1-800 characters" }
            db.collection("posts").document(post.id).collection("comments").document().set(
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to profile.displayName.take(80),
                    "authorUsername" to profile.username.take(32),
                    "authorVerified" to profile.verified,
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("posts").document(post.id).update(
                mapOf("commentsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (post.authorId != uid) {
                createNotification(
                    recipientUid = post.authorId,
                    actorName = profile.displayName,
                    notifType = "COMMENT",
                    title = "${profile.displayName} commented",
                    body = clean.take(90),
                )
            }
        }

    // --- SAVED POSTS, FOLLOW, BLOCK ---
    fun observeSavedPosts(uid: String): Flow<List<SavedPost>> =
        db.collection("users").document(uid).collection("saved_posts").snapshots()
            .map { it.toObjects(SavedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "users/$uid/saved_posts", uid)

    suspend fun toggleSavePost(post: Post, isCurrentlySaved: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "users/saved_posts") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("saved_posts").document(post.id)
            if (isCurrentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "postId" to post.id,
                        "authorName" to post.authorName.take(80),
                        "previewText" to post.content.take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }

    fun observeFollowing(uid: String): Flow<List<FollowEdge>> =
        db.collection("users").document(uid).collection("following").snapshots()
            .map { it.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "users/$uid/following", uid)

    suspend fun toggleFollow(target: PublicProfile, isCurrentlyFollowing: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "users/following") {
            val uid = requireUserId()
            if (target.userId == uid) return@runMutation
            val ref = db.collection("users").document(uid).collection("following").document(target.userId)
            if (isCurrentlyFollowing) {
                ref.delete().await()
                val nextFollowers = (target.followersCount - 1L).coerceAtLeast(0L)
                db.collection("public_profiles").document(target.userId).update(
                    mapOf("followersCount" to nextFollowers, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "targetUid" to target.userId,
                        "targetName" to target.displayName.take(80),
                        "targetUsername" to target.username.take(32),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("public_profiles").document(target.userId).update(
                    mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                createNotification(
                    recipientUid = target.userId,
                    actorName = auth.currentUser?.displayName ?: "Member",
                    notifType = "FOLLOW",
                    title = "New follower on NEXORA",
                    body = "${auth.currentUser?.displayName ?: "Someone"} started following you.",
                )
            }
        }

    fun observeBlocked(uid: String): Flow<List<BlockEdge>> =
        db.collection("users").document(uid).collection("blocked").snapshots()
            .map { it.toObjects(BlockEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "users/$uid/blocked", uid)

    suspend fun blockUser(targetUid: String, targetName: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/blocked/$targetUid") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("blocked").document(targetUid).set(
                mapOf(
                    "blockedUid" to targetUid,
                    "blockedName" to targetName.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun unblockUser(targetUid: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/blocked/$targetUid") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("blocked").document(targetUid).delete().await()
        }

    // --- STORIES ---
    fun observeStories(uid: String): Flow<List<Story>> =
        db.collection("stories").whereEqualTo("visibility", "PUBLIC").limit(40).snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMillis > now }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "stories", uid)

    suspend fun createStory(profile: PublicProfile, textContent: String, gradientIndex: Int): Result<Unit> =
        runMutation(OperationType.CREATE, "stories") {
            val uid = requireUserId()
            val clean = textContent.trim()
            require(clean.length in 1..280) { "Story must be 1-280 characters" }
            val expires = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            db.collection("stories").document().set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to profile.displayName.take(80),
                    "authorUsername" to profile.username.take(32),
                    "authorVerified" to profile.verified,
                    "authorFounder" to profile.founderBadge,
                    "textContent" to clean,
                    "gradientIndex" to gradientIndex.coerceIn(0, 5).toLong(),
                    "visibility" to "PUBLIC",
                    "viewsCount" to 0L,
                    "expiresAtMillis" to expires,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun incrementStoryView(storyId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "stories/$storyId") {
            requireUserId()
            db.collection("stories").document(storyId).update(
                mapOf("viewsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- CHANNELS ---
    fun observePublicChannels(uid: String): Flow<List<Channel>> =
        db.collection("channels").whereEqualTo("channelType", "PUBLIC").limit(40).snapshots()
            .map { snap ->
                snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.membersCount }
            }
            .logAndRethrow(OperationType.LIST, "channels", uid)

    suspend fun createChannel(
        name: String,
        handle: String,
        description: String,
        category: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "channels") {
        val uid = requireUserId()
        require(name.trim().length in 2..80) { "Channel name 2-80 chars" }
        val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(40)
        require(cleanHandle.length >= 2) { "Handle must be at least 2 characters" }
        db.collection("channels").document().set(
            mapOf(
                "ownerId" to uid,
                "name" to name.trim(),
                "handle" to cleanHandle,
                "description" to description.trim().take(400),
                "channelType" to "PUBLIC",
                "category" to category.ifBlank { "Community" }.take(40),
                "membersCount" to 1L,
                "verified" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun joinChannel(channel: Channel): Result<Unit> =
        runMutation(OperationType.UPDATE, "channels/${channel.id}") {
            requireUserId()
            db.collection("channels").document(channel.id).update(
                mapOf("membersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    fun observeChannelPosts(channelId: String, uid: String): Flow<List<ChannelPost>> =
        db.collection("channels").document(channelId).collection("posts")
            .whereEqualTo("channelId", channelId).limit(50).snapshots()
            .map { snap ->
                snap.toObjects(ChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "channels/$channelId/posts", uid)

    suspend fun publishChannelPost(channelId: String, authorName: String, text: String): Result<Unit> =
        runMutation(OperationType.CREATE, "channels/$channelId/posts") {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.length in 1..2000) { "Broadcast text required" }
            db.collection("channels").document(channelId).collection("posts").document().set(
                mapOf(
                    "channelId" to channelId,
                    "authorId" to uid,
                    "authorName" to authorName.take(80),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun createNotification(
        recipientUid: String,
        actorName: String,
        notifType: String,
        title: String,
        body: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "notifications") {
        val uid = requireUserId()
        db.collection("notifications").document().set(
            mapOf(
                "recipientUid" to recipientUid,
                "actorId" to uid,
                "actorName" to actorName.take(80),
                "notifType" to notifType,
                "title" to title.take(120),
                "body" to body.take(300),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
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
