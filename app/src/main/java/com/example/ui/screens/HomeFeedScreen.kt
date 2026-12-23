package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Announcement
import com.example.data.LocalStrings
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.PublicProfile
import com.example.data.Story
import com.example.data.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NexoraLogoMark
import com.example.ui.components.ReportDialog
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.FounderGold
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraGradient
import com.example.ui.theme.NexoraPurple
import com.example.ui.theme.StoryGradients
import com.example.viewmodel.NexoraViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    unreadNotifications: Int,
    onOpenNotifications: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenProfile: (PublicProfile) -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val postsState by viewModel.publicPosts.collectAsState()
    val storiesState by viewModel.stories.collectAsState()
    val announcementsState by viewModel.announcements.collectAsState()
    val savedState by viewModel.savedPosts.collectAsState()
    val followingState by viewModel.following.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var commentPost by remember { mutableStateOf<Post?>(null) }
    var reportPost by remember { mutableStateOf<Post?>(null) }

    val savedIds = (savedState as? UiState.Success)?.data?.map { it.postId }?.toSet() ?: emptySet()
    val followingIds = (followingState as? UiState.Success)?.data?.map { it.targetUid }?.toSet() ?: emptySet()

    val posts = when (val st = postsState) {
        is UiState.Success -> when (selectedTab) {
            1 -> st.data.filter { it.authorId in followingIds || it.authorId == viewModel.currentUserId }
            2 -> st.data.sortedByDescending { it.likesCount * 2 + it.commentsCount * 3 }
            else -> st.data
        }
        else -> emptyList()
    }
    val stories = (storiesState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Brand Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NexoraLogoMark(size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(s.appName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text(s.slogan, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenCalls, modifier = Modifier.testTag("open_calls_button")) {
                    Icon(Icons.Rounded.Phone, contentDescription = s.callsTitle, tint = MaterialTheme.colorScheme.onSurface)
                }
                Box {
                    IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("open_notifications_button")) {
                        Icon(Icons.Rounded.Notifications, contentDescription = s.notifications, tint = MaterialTheme.colorScheme.onSurface)
                    }
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444)),
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Stories Row
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(70.dp)
                                .clickable(onClick = onOpenCreateStory)
                                .testTag("add_story_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(2.dp, NexoraGradient, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = s.addStory, tint = NexoraBlue, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = s.addStory,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    items(stories, key = { it.id }) { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(70.dp)
                                .clickable {
                                    activeStory = story
                                    viewModel.launchAction { viewModel.socialRepo.incrementStoryView(story.id) }
                                },
                        ) {
                            AvatarCircle(
                                name = story.authorName,
                                colorHex = if (story.authorFounder) "#D97706" else "#2563EB",
                                size = 56.dp,
                                showStoryRing = true,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = story.authorName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Official Announcement Banner
            if (announcements.isNotEmpty()) {
                item {
                    val ann: Announcement = announcements.first()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(NexoraBlue.copy(0.22f), NexoraPurple.copy(0.22f))))
                            .border(1.dp, NexoraGradient, RoundedCornerShape(18.dp)),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = FounderGold, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (s.isArabic) ann.titleAr else ann.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (s.isArabic) ann.bodyAr else ann.bodyEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Feed Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(s.feedForYou, s.feedFollowing, s.feedTrending).forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label) },
                            modifier = Modifier.testTag("feed_tab_$idx"),
                        )
                    }
                }
            }

            // Posts List
            when {
                postsState is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(0.5f))
                        }
                    }
                }
                postsState is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Text(
                                text = (postsState as UiState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
                posts.isEmpty() -> {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStateCard(
                                title = s.emptyFeedTitle,
                                body = s.emptyFeedBody,
                                ctaLabel = s.createFirstPost,
                                onCtaClick = onOpenCreatePost,
                            )
                        }
                    }
                }
                else -> {
                    items(posts, key = { it.id }) { post ->
                        val isMine = post.authorId == viewModel.currentUserId
                        val isSaved = post.id in savedIds
                        PostCard(
                            post = post,
                            isSaved = isSaved,
                            canManage = isMine || viewModel.isOwner,
                            onAuthorClick = {
                                onOpenProfile(
                                    PublicProfile(
                                        userId = post.authorId,
                                        displayName = post.authorName,
                                        username = post.authorUsername,
                                        avatarColorHex = post.authorColorHex,
                                        verified = post.authorVerified,
                                        founderBadge = post.authorFounder,
                                    )
                                )
                            },
                            onLikeClick = {
                                viewModel.launchAction { viewModel.socialRepo.toggleLikePost(post) }
                            },
                            onCommentClick = { commentPost = post },
                            onSaveClick = {
                                viewModel.launchAction(if (isSaved) null else s.saved) {
                                    viewModel.socialRepo.toggleSavePost(post, isSaved)
                                }
                            },
                            onShareClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${post.authorName} (@${post.authorUsername}) on NEXORA:\n${post.content}")
                                }
                                context.startActivity(Intent.createChooser(intent, s.share))
                            },
                            onReportClick = { reportPost = post },
                            onPinClick = {
                                viewModel.launchAction { viewModel.socialRepo.togglePinPost(post) }
                            },
                            onDeleteClick = {
                                viewModel.launchAction { viewModel.socialRepo.deletePost(post) }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    // Story Viewer Dialog
    activeStory?.let { story ->
        StoryViewerDialog(
            story = story,
            onDismiss = { activeStory = null },
        )
    }

    // Comments Bottom Sheet
    commentPost?.let { post ->
        val comments by viewModel.observeComments(post.id).collectAsState(initial = emptyList())
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { commentPost = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("${s.comments} (${comments.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                if (comments.isEmpty()) {
                    Text(
                        text = if (s.isArabic) "كن أول من يعلّق." else "Be the first to comment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    comments.forEach { c: PostComment ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.authorName, style = MaterialTheme.typography.labelLarge)
                                    UserBadgesRow(c.authorVerified, false)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        formatRelativeTime(c.createdAt, s.isArabic),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(c.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text(s.writeComment) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        enabled = commentText.isNotBlank() && myProfile != null,
                        onClick = {
                            val profile = myProfile ?: return@TextButton
                            val txt = commentText
                            commentText = ""
                            viewModel.launchAction { viewModel.socialRepo.addComment(post, profile, txt) }
                        },
                    ) {
                        Text(s.send, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Report Dialog
    reportPost?.let { post ->
        ReportDialog(
            targetLabel = post.authorName,
            onDismiss = { reportPost = null },
            onSubmit = { reason ->
                val targetId = post.id
                reportPost = null
                viewModel.launchAction(s.requestSubmitted) {
                    viewModel.msgAdminRepo.submitReport(
                        reporterName = myProfile?.displayName ?: "Member",
                        targetType = "POST",
                        targetId = targetId,
                        reason = reason,
                    )
                }
            },
        )
    }
}

@Composable
fun PostCard(
    post: Post,
    isSaved: Boolean,
    canManage: Boolean,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: () -> Unit,
    onPinClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (post.pinned) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = FounderGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.pinned, style = MaterialTheme.typography.labelSmall, color = FounderGold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick),
                ) {
                    AvatarCircle(name = post.authorName, colorHex = post.authorColorHex, size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            UserBadgesRow(post.authorVerified, post.authorFounder)
                        }
                        Text(
                            text = "@${post.authorUsername} • ${formatRelativeTime(post.createdAt, s.isArabic)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (canManage) {
                    Row {
                        IconButton(onClick = onPinClick) {
                            Icon(Icons.Rounded.PushPin, contentDescription = s.pin, tint = if (post.pinned) FounderGold else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDeleteClick) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    IconButton(onClick = onReportClick) {
                        Icon(Icons.Rounded.Flag, contentDescription = s.report, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (post.mediaType == "SHORT_VIDEO" || post.mediaType == "PHOTO_NOTE") {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(NexoraGradient.let { Brush.linearGradient(listOf(NexoraBlue.copy(0.25f), NexoraPurple.copy(0.25f))) })
                        .border(1.dp, NexoraBlue.copy(0.4f), RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.SmartDisplay, contentDescription = null, tint = NexoraBlue, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (post.mediaType == "SHORT_VIDEO") s.mediaTypeReel else s.mediaTypePhotoNote,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (post.mediaUrl.isNotBlank()) {
                                Text(
                                    text = post.mediaUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexoraBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (post.hashtags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    post.hashtags.take(5).forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexoraBlue,
                        )
                    }
                }
            }

            if (post.locationLabel.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(post.locationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLikeClick) {
                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = Color(0xFFF43F5E), modifier = Modifier.size(20.dp))
                    }
                    Text("${post.likesCount}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onCommentClick) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = s.comments, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    Text("${post.commentsCount}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSaveClick) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = s.save,
                            tint = if (isSaved) FounderGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onShareClick) {
                        Icon(Icons.Rounded.Share, contentDescription = s.share, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryViewerDialog(story: Story, onDismiss: () -> Unit) {
    val grad = StoryGradients[story.gradientIndex.toInt().coerceIn(0, StoryGradients.lastIndex)]
    var progress by remember { mutableStateOf(0f) }

    LaunchedEffect(story.id) {
        val steps = 50
        repeat(steps) {
            delay(80)
            progress = (it + 1) / steps.toFloat()
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(grad))
                .padding(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarCircle(name = story.authorName, colorHex = "#0F172A", size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(story.authorName, color = Color.White, fontWeight = FontWeight.Bold)
                                UserBadgesRow(story.authorVerified, story.authorFounder)
                            }
                            Text("@${story.authorUsername}", color = Color.White.copy(0.8f), fontSize = 12.sp)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = story.textContent,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White.copy(0.85f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${story.viewsCount} views • 24h", color = Color.White.copy(0.85f), fontSize = 12.sp)
                }
            }
        }
    }
}
