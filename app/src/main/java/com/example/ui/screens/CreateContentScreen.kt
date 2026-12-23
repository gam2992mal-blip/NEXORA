package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.data.LocalStrings
import com.example.data.PublicProfile
import com.example.ui.components.GradientButton
import com.example.ui.theme.StoryGradients
import com.example.viewmodel.NexoraViewModel

enum class CreateMode { POST, STORY, REEL, CHANNEL }

@Composable
fun CreateContentScreen(
    initialMode: CreateMode = CreateMode.POST,
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    onPublished: () -> Unit,
) {
    val s = LocalStrings.current
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var content by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) } // Public by default
    var gradientIdx by remember { mutableIntStateOf(0) }
    var chName by remember { mutableStateOf("") }
    var chHandle by remember { mutableStateOf("") }
    var chDesc by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(s.navCreate, style = MaterialTheme.typography.headlineLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                CreateMode.POST to s.mediaTypeText,
                CreateMode.STORY to s.storiesTitle,
                CreateMode.REEL to s.mediaTypeReel,
                CreateMode.CHANNEL to s.tabChannels,
            ).forEach { (m, label) ->
                FilterChip(
                    selected = mode == m,
                    onClick = { mode = m },
                    label = { Text(label) },
                )
            }
        }

        when (mode) {
            CreateMode.POST, CreateMode.REEL -> {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text(s.postPlaceholder) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_post_input"),
                )
                if (mode == CreateMode.REEL) {
                    OutlinedTextField(
                        value = mediaUrl,
                        onValueChange = { mediaUrl = it },
                        placeholder = { Text(s.videoUrlHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = hashtags,
                    onValueChange = { hashtags = it },
                    placeholder = { Text(s.hashtagsHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    placeholder = { Text(s.locationHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isPublic,
                        onClick = { isPublic = true },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.visibilityPublic) },
                    )
                    FilterChip(
                        selected = !isPublic,
                        onClick = { isPublic = false },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.visibilityPrivate) },
                    )
                }
                GradientButton(
                    text = s.publish,
                    enabled = content.isNotBlank() && myProfile != null,
                    testTag = "publish_post_button",
                    onClick = {
                        val profile = myProfile ?: return@GradientButton
                        viewModel.launchAction(if (s.isArabic) "تم النشر بنجاح" else "Published to NEXORA") {
                            viewModel.socialRepo.createPost(
                                profile = profile,
                                content = content,
                                hashtagsRaw = hashtags,
                                locationLabel = location,
                                mediaType = if (mode == CreateMode.REEL) "SHORT_VIDEO" else "TEXT",
                                mediaUrl = mediaUrl,
                                visibility = if (isPublic) "PUBLIC" else "PRIVATE",
                            )
                        }
                        content = ""
                        hashtags = ""
                        location = ""
                        mediaUrl = ""
                        onPublished()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            CreateMode.STORY -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(StoryGradients[gradientIdx]))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = content.ifBlank { s.storyHint },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StoryGradients.forEachIndexed { idx, colors ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(colors))
                                .border(
                                    width = if (gradientIdx == idx) 3.dp else 1.dp,
                                    color = if (gradientIdx == idx) Color.White else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { gradientIdx = idx },
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(280) },
                    placeholder = { Text(s.storyHint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                GradientButton(
                    text = s.publish,
                    enabled = content.isNotBlank() && myProfile != null,
                    onClick = {
                        val profile = myProfile ?: return@GradientButton
                        viewModel.launchAction(if (s.isArabic) "تم نشر القصة (24 ساعة)" else "24h story published") {
                            viewModel.socialRepo.createStory(profile, content, gradientIdx)
                        }
                        content = ""
                        onPublished()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            CreateMode.CHANNEL -> {
                OutlinedTextField(
                    value = chName,
                    onValueChange = { chName = it },
                    placeholder = { Text(s.channelNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = chHandle,
                    onValueChange = { chHandle = it },
                    placeholder = { Text(s.channelHandleHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = chDesc,
                    onValueChange = { chDesc = it },
                    placeholder = { Text(s.channelDescHint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                GradientButton(
                    text = s.createChannelTitle,
                    enabled = chName.trim().length >= 2 && chHandle.trim().length >= 2,
                    onClick = {
                        viewModel.launchAction(if (s.isArabic) "تم إطلاق القناة العامة" else "Public channel launched") {
                            viewModel.socialRepo.createChannel(chName, chHandle, chDesc, "Community")
                        }
                        chName = ""
                        chHandle = ""
                        chDesc = ""
                        onPublished()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.width(1.dp))
    }
}
