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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.LocalStrings
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.FounderGold
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraGradient
import com.example.ui.theme.NexoraPurple
import com.example.viewmodel.NexoraViewModel

@Composable
fun MessagesScreen(
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    initialConversationId: String? = null,
    onConsumeInitialId: () -> Unit = {},
    onOpenCalls: () -> Unit,
) {
    val s = LocalStrings.current
    val convState by viewModel.conversations.collectAsState()
    val profilesState by viewModel.activeProfiles.collectAsState()

    val conversations = (convState as? UiState.Success)?.data ?: emptyList()
    val otherProfiles = ((profilesState as? UiState.Success)?.data ?: emptyList())
        .filter { it.userId != viewModel.currentUserId }

    var activeConvId by remember(initialConversationId) { mutableStateOf(initialConversationId) }
    var showNewDirect by remember { mutableStateOf(false) }
    var showNewGroup by remember { mutableStateOf(false) }

    val activeConversation = conversations.firstOrNull { it.id == activeConvId }
    if (activeConversation != null) {
        BackHandler {
            activeConvId = null
            onConsumeInitialId()
        }
        ChatRoomScreen(
            conversation = activeConversation,
            viewModel = viewModel,
            myProfile = myProfile,
            onBack = {
                activeConvId = null
                onConsumeInitialId()
            },
            onOpenCalls = onOpenCalls,
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(s.messagesTitle, style = MaterialTheme.typography.headlineLarge)
            Row {
                IconButton(onClick = { showNewDirect = true }, modifier = Modifier.testTag("new_direct_chat_button")) {
                    Icon(Icons.Rounded.AddComment, contentDescription = s.newDirectChat, tint = NexoraBlue)
                }
                IconButton(onClick = { showNewGroup = true }, modifier = Modifier.testTag("new_group_chat_button")) {
                    Icon(Icons.Rounded.GroupAdd, contentDescription = s.newGroupChat, tint = NexoraPurple)
                }
            }
        }

        if (conversations.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    title = s.emptyMessagesTitle,
                    body = s.emptyMessagesBody,
                    ctaLabel = s.newDirectChat,
                    onCtaClick = { showNewDirect = true },
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(conversations, key = { it.id }) { conv ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .clickable { activeConvId = conv.id },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarCircle(
                                name = conv.title,
                                colorHex = if (conv.conversationType == "GROUP") "#7C3AED" else "#2563EB",
                                size = 46.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(conv.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        formatRelativeTime(conv.updatedAt, s.isArabic),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = conv.lastMessageText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDirect) {
        AlertDialog(
            onDismissRequest = { showNewDirect = false },
            title = { Text(s.newDirectChat) },
            text = {
                if (otherProfiles.isEmpty()) {
                    Text(s.emptyPeople)
                } else {
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        items(otherProfiles, key = { it.userId }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewDirect = false
                                        viewModel.openDirectChat(user, myProfile?.displayName ?: "Member") { id ->
                                            activeConvId = id
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AvatarCircle(user.displayName, user.avatarColorHex, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNewDirect = false }) { Text(s.close) } },
        )
    }

    if (showNewGroup) {
        var groupTitle by remember { mutableStateOf("") }
        var selectedUids by remember { mutableStateOf(setOf<String>()) }
        AlertDialog(
            onDismissRequest = { showNewGroup = false },
            title = { Text(s.newGroupChat) },
            text = {
                Column {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        placeholder = { Text(s.groupTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(otherProfiles, key = { it.userId }) { user ->
                            val checked = user.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedUids = if (checked) selectedUids - user.userId else selectedUids + user.userId
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selectedUids = if (it) selectedUids + user.userId else selectedUids - user.userId
                                })
                                Text(user.displayName)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = groupTitle.isNotBlank(),
                    onClick = {
                        showNewGroup = false
                        viewModel.createGroupChat(
                            title = groupTitle,
                            desc = "NEXORA group",
                            members = selectedUids.toList(),
                            creatorName = myProfile?.displayName ?: "Member",
                        ) { id -> activeConvId = id }
                    },
                ) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { showNewGroup = false }) { Text(s.cancel) } },
        )
    }
}

@Composable
private fun ChatRoomScreen(
    conversation: Conversation,
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    onBack: () -> Unit,
    onOpenCalls: () -> Unit,
) {
    val s = LocalStrings.current
    val messages by viewModel.observeMessages(conversation.id).collectAsState(initial = emptyList<ChatMessage>())
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<ChatMessage?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Chat Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    AvatarCircle(conversation.title, if (conversation.conversationType == "GROUP") "#7C3AED" else "#2563EB", size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(conversation.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (conversation.disappearingEnabled) s.disappearingOn else "${conversation.memberUids.size} ${s.members}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.toggleDisappearing(conversation) } }) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Disappearing", tint = if (conversation.disappearingEnabled) FounderGold else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onOpenCalls) {
                        Icon(Icons.Rounded.Phone, contentDescription = s.callsTitle, tint = NexoraBlue)
                    }
                    IconButton(onClick = onOpenCalls) {
                        Icon(Icons.Rounded.Videocam, contentDescription = s.callsTitle, tint = NexoraPurple)
                    }
                }
                if (conversation.pinnedMessageText.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = FounderGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(conversation.pinnedMessageText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Messages
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == viewModel.currentUserId
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isMine) NexoraGradient else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surface)
                            )
                            .border(
                                width = if (isMine) 0.dp else 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column {
                            if (!isMine && conversation.conversationType == "GROUP") {
                                Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = NexoraBlue)
                            }
                            if (msg.replyToText.isNotBlank()) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(bottom = 4.dp),
                                ) {
                                    Text(
                                        text = msg.replyToText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) Color.White.copy(0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (msg.deletedForEveryone) "🚫 Message deleted" else msg.text,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatRelativeTime(msg.createdAt, s.isArabic),
                                    color = if (isMine) Color.White.copy(0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                )
                                if (msg.edited) {
                                    Text(" • ${s.edited}", color = if (isMine) Color.White.copy(0.7f) else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                                if (msg.reactionEmoji.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(msg.reactionEmoji, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (!msg.deletedForEveryone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            listOf("❤️", "👍", "🔥").forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .clickable {
                                            viewModel.launchAction {
                                                viewModel.msgAdminRepo.reactToMessage(conversation.id, msg.id, emoji)
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }
                            IconButton(onClick = { replyTo = msg }) {
                                Icon(Icons.Rounded.Reply, contentDescription = s.reply, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.pinMessage(conversation, msg) } }) {
                                Icon(Icons.Rounded.PushPin, contentDescription = s.pin, modifier = Modifier.size(16.dp), tint = if (msg.pinned) FounderGold else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isMine) {
                                IconButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.deleteMessageForEveryone(conversation.id, msg.id) } }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = s.delete, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
            replyTo?.let { rt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("${s.reply}: ${rt.text}", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { replyTo = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewModel.notify(s.voiceNoteLabel) }) {
                    Icon(Icons.Rounded.Mic, contentDescription = s.voiceNoteLabel, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(s.messageHint) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                )
                IconButton(
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.testTag("send_message_button"),
                    onClick = {
                        val txt = draft
                        val rep = replyTo?.text ?: ""
                        draft = ""
                        replyTo = null
                        viewModel.launchAction {
                            viewModel.msgAdminRepo.sendMessage(
                                conversation = conversation,
                                senderName = myProfile?.displayName ?: "Member",
                                text = txt,
                                replyToText = rep,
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
