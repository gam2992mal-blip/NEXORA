package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.LocalStrings
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraGradient
import com.example.ui.theme.NexoraPurple
import com.example.viewmodel.NexoraViewModel

@Composable
fun ExploreAndReelsScreen(
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    onOpenCreateChannel: () -> Unit,
    onOpenCreateReel: () -> Unit,
    onStartChatWithUser: (PublicProfile) -> Unit,
    onOpenProfile: (PublicProfile) -> Unit,
) {
    val s = LocalStrings.current
    val postsState by viewModel.publicPosts.collectAsState()
    val profilesState by viewModel.activeProfiles.collectAsState()
    val channelsState by viewModel.channels.collectAsState()
    val followingState by viewModel.following.collectAsState()

    var query by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var activeChannel by remember { mutableStateOf<Channel?>(null) }

    if (activeChannel != null) {
        BackHandler { activeChannel = null }
        ChannelDetailScreen(
            channel = activeChannel!!,
            viewModel = viewModel,
            myProfile = myProfile,
            onBack = { activeChannel = null },
        )
        return
    }

    val posts = (postsState as? UiState.Success)?.data ?: emptyList()
    val profiles = (profilesState as? UiState.Success)?.data ?: emptyList()
    val channels = (channelsState as? UiState.Success)?.data ?: emptyList()
    val followingIds = (followingState as? UiState.Success)?.data?.map { it.targetUid }?.toSet() ?: emptySet()

    val q = query.trim().lowercase()
    val filteredProfiles = profiles.filter {
        q.isBlank() || it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
    }
    val filteredChannels = channels.filter {
        q.isBlank() || it.name.lowercase().contains(q) || it.handle.lowercase().contains(q) || it.description.lowercase().contains(q)
    }
    val reels = posts.filter { it.mediaType == "SHORT_VIDEO" }
    val trendingTags = remember(posts) {
        posts.flatMap { it.hashtags }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(10)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.searchHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("explore_search_input"),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            listOf(s.tabDiscover, s.tabReels, s.tabChannels, s.tabPeople).forEachIndexed { idx, label ->
                item {
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("explore_tab_$idx"),
                    )
                }
            }
        }

        when (tab) {
            1 -> {
                if (reels.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            title = s.tabReels,
                            body = s.emptyReels,
                            ctaLabel = s.createReelTitle,
                            onCtaClick = onOpenCreateReel,
                        )
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val reel = reels[page]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF172554), Color(0xFF3B0764), Color(0xFF0F172A))
                                    )
                                )
                                .border(1.dp, NexoraGradient, RoundedCornerShape(28.dp))
                                .padding(20.dp),
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Rounded.SmartDisplay, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
                                Spacer(Modifier.height(12.dp))
                                Text(reel.content, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                if (reel.mediaUrl.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(reel.mediaUrl, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF93C5FD), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarCircle(reel.authorName, reel.authorColorHex, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(reel.authorName, color = Color.White, fontWeight = FontWeight.Bold)
                                            UserBadgesRow(reel.authorVerified, reel.authorFounder)
                                        }
                                        Text("@${reel.authorUsername}", color = Color.White.copy(0.75f))
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.launchAction { viewModel.socialRepo.toggleLikePost(reel) } },
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = Color.White)
                                        Text("${reel.likesCount}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Button(
                            onClick = onOpenCreateChannel,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.createChannel)
                        }
                    }
                    if (filteredChannels.isEmpty()) {
                        item { EmptyStateCard(s.tabChannels, s.emptyChannels) }
                    } else {
                        items(filteredChannels, key = { it.id }) { ch ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                    .clickable { activeChannel = ch },
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NexoraGradient),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = Color.White)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                                UserBadgesRow(ch.verified, false)
                                            }
                                            Text("@${ch.handle} • ${ch.membersCount} ${s.members}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (ch.description.isNotBlank()) {
                                                Text(ch.description, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    OutlinedButton(onClick = { viewModel.launchAction { viewModel.socialRepo.joinChannel(ch) } }) {
                                        Text(s.subscribe)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (tab == 0 && trendingTags.isNotEmpty()) {
                        item {
                            Text(s.trendingTopics, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(trendingTags) { (tag, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                            .clickable { query = tag },
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Tag, contentDescription = null, tint = NexoraBlue, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("$tag ($count)", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(s.suggestedAccounts, style = MaterialTheme.typography.titleLarge)
                    }
                    if (filteredProfiles.isEmpty()) {
                        item { EmptyStateCard(s.tabPeople, s.emptyPeople) }
                    } else {
                        items(filteredProfiles, key = { it.userId }) { user ->
                            val isMe = user.userId == viewModel.currentUserId
                            val isFollowing = user.userId in followingIds
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .clickable { onOpenProfile(user) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        AvatarCircle(user.displayName, user.avatarColorHex, size = 44.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(user.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                UserBadgesRow(user.verified, user.founderBadge)
                                            }
                                            Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (!isMe) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onStartChatWithUser(user) }) {
                                                Icon(Icons.Rounded.Message, contentDescription = s.newDirectChat, tint = NexoraPurple)
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.launchAction { viewModel.socialRepo.toggleFollow(user, isFollowing) } },
                                            ) {
                                                Text(if (isFollowing) s.following else s.follow)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelDetailScreen(
    channel: Channel,
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    onBack: () -> Unit,
) {
    val s = LocalStrings.current
    val posts by viewModel.observeChannelPosts(channel.id).collectAsState(initial = emptyList<ChannelPost>())
    var draft by remember { mutableStateOf("") }
    val canPost = channel.ownerId == viewModel.currentUserId || viewModel.isOwner

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(channel.name, style = MaterialTheme.typography.titleLarge)
                Text("@${channel.handle} • ${channel.membersCount} ${s.members}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(posts, key = { it.id }) { p ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(p.authorName, style = MaterialTheme.typography.labelLarge, color = NexoraBlue)
                        Spacer(Modifier.height(4.dp))
                        Text(p.text, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(formatRelativeTime(p.createdAt, s.isArabic), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (canPost) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(s.broadcast) },
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        val txt = draft
                        draft = ""
                        viewModel.launchAction {
                            viewModel.socialRepo.publishChannelPost(
                                channel.id,
                                myProfile?.displayName ?: "Channel Owner",
                                txt,
                            )
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = s.send, tint = NexoraBlue)
                }
            }
        }
    }
}
