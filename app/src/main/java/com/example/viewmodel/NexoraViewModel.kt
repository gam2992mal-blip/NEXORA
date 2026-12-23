package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Announcement
import com.example.data.AppRelease
import com.example.data.AuditLog
import com.example.data.BlockEdge
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.FOUNDER_OWNER_EMAIL
import com.example.data.FollowEdge
import com.example.data.MessagingAndAdminRepository
import com.example.data.NotificationItem
import com.example.data.PlatformConfig
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.data.ReportItem
import com.example.data.SavedPost
import com.example.data.SocialRepository
import com.example.data.Story
import com.example.data.UiState
import com.example.data.VerificationRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NexoraViewModel(
    val socialRepo: SocialRepository,
    val msgAdminRepo: MessagingAndAdminRepository,
    val currentUserId: String,
) : ViewModel() {

    val isOwner: Boolean = Firebase.auth.currentUser?.let {
        it.email.equals(FOUNDER_OWNER_EMAIL, ignoreCase = true) && it.isEmailVerified
    } ?: false

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val myProfile: StateFlow<UiState<PublicProfile?>> = socialRepo.observePublicProfile(currentUserId).asUiState("myProfile")
    val myPrivateUser: StateFlow<UiState<PrivateUser?>> = socialRepo.observePrivateUser(currentUserId).asUiState("myPrivateUser")
    val activeProfiles: StateFlow<UiState<List<PublicProfile>>> = socialRepo.observeActiveProfiles(currentUserId).asUiState("profiles")
    val publicPosts: StateFlow<UiState<List<Post>>> = socialRepo.observePublicPosts(currentUserId).asUiState("publicPosts")
    val myPosts: StateFlow<UiState<List<Post>>> = socialRepo.observeMyPosts(currentUserId).asUiState("myPosts")
    val savedPosts: StateFlow<UiState<List<SavedPost>>> = socialRepo.observeSavedPosts(currentUserId).asUiState("savedPosts")
    val following: StateFlow<UiState<List<FollowEdge>>> = socialRepo.observeFollowing(currentUserId).asUiState("following")
    val blocked: StateFlow<UiState<List<BlockEdge>>> = socialRepo.observeBlocked(currentUserId).asUiState("blocked")
    val stories: StateFlow<UiState<List<Story>>> = socialRepo.observeStories(currentUserId).asUiState("stories")
    val channels: StateFlow<UiState<List<Channel>>> = socialRepo.observePublicChannels(currentUserId).asUiState("channels")
    val conversations: StateFlow<UiState<List<Conversation>>> = msgAdminRepo.observeConversations(currentUserId).asUiState("conversations")
    val notifications: StateFlow<UiState<List<NotificationItem>>> = msgAdminRepo.observeNotifications(currentUserId).asUiState("notifications")
    val announcements: StateFlow<UiState<List<Announcement>>> = msgAdminRepo.observeActiveAnnouncements(currentUserId).asUiState("announcements")
    val latestRelease: StateFlow<UiState<AppRelease?>> = msgAdminRepo.observeLatestRelease(currentUserId).asUiState("latestRelease")
    val platformConfig: StateFlow<UiState<PlatformConfig?>> = msgAdminRepo.observePlatformConfig(currentUserId).asUiState("platformConfig")

    // Admin streams (attached only for verified owner/admin)
    val adminReports: StateFlow<UiState<List<ReportItem>>>? =
        if (isOwner) msgAdminRepo.observeAllReportsForAdmin(currentUserId).asUiState("adminReports") else null
    val adminVerifications: StateFlow<UiState<List<VerificationRequest>>>? =
        if (isOwner) msgAdminRepo.observeAllVerificationRequestsForAdmin(currentUserId).asUiState("adminVerifications") else null
    val adminUsers: StateFlow<UiState<List<PrivateUser>>>? =
        if (isOwner) msgAdminRepo.observeAllUsersForAdmin(currentUserId).asUiState("adminUsers") else null
    val adminAuditLogs: StateFlow<UiState<List<AuditLog>>>? =
        if (isOwner) msgAdminRepo.observeAuditLogsForAdmin(currentUserId).asUiState("adminAuditLogs") else null

    init {
        viewModelScope.launch {
            socialRepo.ensureCurrentUserProfile().onFailure { err ->
                Log.w("NexoraVM", "Profile bootstrap warning", err)
            }
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> =
        socialRepo.observeComments(postId, currentUserId)

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        msgAdminRepo.observeMessages(conversationId, currentUserId)

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> =
        socialRepo.observeChannelPosts(channelId, currentUserId)

    fun clearToast() {
        _toastMessage.value = null
    }

    fun notify(msg: String) {
        _toastMessage.value = msg
    }

    fun launchAction(successMsg: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            block()
                .onSuccess { if (successMsg != null) _toastMessage.value = successMsg }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Operation failed" }
        }
    }

    fun openDirectChat(target: PublicProfile, myName: String, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            msgAdminRepo.createDirectConversation(target, myName)
                .onSuccess { id -> onOpened(id) }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Unable to start chat" }
        }
    }

    fun createGroupChat(title: String, desc: String, members: List<String>, creatorName: String, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            msgAdminRepo.createGroupConversation(title, desc, members, creatorName)
                .onSuccess { id -> onOpened(id) }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Unable to create group" }
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("NexoraVM", "Stream error on $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )
}
