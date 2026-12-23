package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalStrings
import com.example.data.PlatformConfig
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.GradientButton
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.NexoraLogoMark
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AvatarHexPalette
import com.example.ui.theme.FounderGold
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraGradient
import com.example.ui.theme.NexoraPurple
import com.example.viewmodel.NexoraViewModel
import org.json.JSONObject
import kotlin.math.abs

@Composable
fun ProfileScreen(
    viewModel: NexoraViewModel,
    myProfile: PublicProfile?,
    isArabic: Boolean,
    darkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenWhatsappOtp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val myPostsState by viewModel.myPosts.collectAsState()
    val savedState by viewModel.savedPosts.collectAsState()
    val blockedState by viewModel.blocked.collectAsState()
    val configState by viewModel.platformConfig.collectAsState()

    val myPosts = (myPostsState as? UiState.Success)?.data ?: emptyList()
    val savedPosts = (savedState as? UiState.Success)?.data ?: emptyList()
    val blockedUsers = (blockedState as? UiState.Success)?.data ?: emptyList()
    val config = (configState as? UiState.Success)?.data ?: PlatformConfig()

    var showEdit by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var showVerify by remember { mutableStateOf(false) }
    var showSaved by remember { mutableStateOf(false) }
    var showBlocked by remember { mutableStateOf(false) }

    val profile = myProfile ?: PublicProfile(
        userId = viewModel.currentUserId,
        displayName = if (viewModel.isOwner) config.founderNameEn else "NEXORA Member",
        username = if (viewModel.isOwner) "gamal_gentle" else "member",
        founderBadge = viewModel.isOwner,
        verified = viewModel.isOwner,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        // Cover + Avatar Header
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_profile_cover_1797973182762),
                    contentDescription = "Profile cover",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x990F172A)))),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(onClick = { showQr = true }) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "QR", tint = Color.White)
                    }
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Connect with ${profile.displayName} (@${profile.username}) on NEXORA — https://nexora.app/@${profile.username}")
                        }
                        context.startActivity(Intent.createChooser(intent, s.share))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = s.share, tint = Color.White)
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_settings_button")) {
                        Icon(Icons.Rounded.Settings, contentDescription = s.settings, tint = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(start = 20.dp)
                        .align(Alignment.BottomStart)
                        .offset(y = 36.dp),
                ) {
                    AvatarCircle(
                        name = profile.displayName,
                        colorHex = profile.avatarColorHex,
                        size = 82.dp,
                        showStoryRing = true,
                    )
                }
            }
            Spacer(Modifier.height(44.dp))
        }

        // Identity Info & Stats
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(profile.displayName, style = MaterialTheme.typography.headlineMedium)
                    UserBadgesRow(profile.verified, profile.founderBadge)
                }
                Text(
                    text = "@${profile.username} • ${profile.accountType}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (profile.bio.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(profile.bio, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatPill(s.posts, "${profile.postsCount}", Modifier.weight(1f))
                    StatPill(s.followers, "${profile.followersCount}", Modifier.weight(1f))
                    StatPill(s.following, "${profile.followingCount}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { showEdit = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.editProfile)
                    }
                    if (!profile.verified) {
                        OutlinedButton(onClick = { showVerify = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.verifyAccount)
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // Quick Actions Menu
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (viewModel.isOwner) {
                    ProfileMenuRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        label = s.ownerDashboard,
                        accent = FounderGold,
                        onClick = onOpenAdmin,
                        testTag = "open_owner_dashboard_button",
                    )
                }
                ProfileMenuRow(Icons.Rounded.PhoneAndroid, s.whatsappOtpTitle, Color(0xFF10B981), onOpenWhatsappOtp)
                ProfileMenuRow(Icons.Rounded.Call, s.callsTitle, NexoraBlue, onOpenCalls)
                ProfileMenuRow(Icons.Rounded.Notifications, s.notifications, NexoraPurple, onOpenNotifications)
                ProfileMenuRow(Icons.Rounded.Bookmark, "${s.savedPosts} (${savedPosts.size})", FounderGold, onClick = { showSaved = true })
                ProfileMenuRow(Icons.Rounded.Block, "${s.blockedUsers} (${blockedUsers.size})", Color(0xFFEF4444), onClick = { showBlocked = true })
                ProfileMenuRow(Icons.Rounded.Info, s.aboutApp, NexoraBlue, onOpenAbout)
                ProfileMenuRow(Icons.AutoMirrored.Rounded.Logout, s.signOut, Color(0xFFEF4444), onSignOut)
            }
            Spacer(Modifier.height(20.dp))
        }

        // User's Posts
        item {
            Text(
                text = s.posts,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        items(myPosts, key = { it.id }) { post ->
            PostCard(
                post = post,
                isSaved = false,
                canManage = true,
                onAuthorClick = {},
                onLikeClick = { viewModel.launchAction { viewModel.socialRepo.toggleLikePost(post) } },
                onCommentClick = {},
                onSaveClick = {},
                onShareClick = {},
                onReportClick = {},
                onPinClick = { viewModel.launchAction { viewModel.socialRepo.togglePinPost(post) } },
                onDeleteClick = { viewModel.launchAction { viewModel.socialRepo.deletePost(post) } },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }

    if (showEdit) {
        var name by remember { mutableStateOf(profile.displayName) }
        var handle by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio) }
        var colorHex by remember { mutableStateOf(profile.avatarColorHex) }
        var priv by remember { mutableStateOf(profile.privateAccount) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text(s.editProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, maxLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarHexPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.parseHexColor(hex))
                                    .border(if (colorHex == hex) 2.5.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { colorHex = hex },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.privateAccount)
                        Switch(checked = priv, onCheckedChange = { priv = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showEdit = false
                    viewModel.launchAction(if (s.isArabic) "تم تحديث الملف" else "Profile updated") {
                        viewModel.socialRepo.updatePublicProfile(name, handle, bio, colorHex, priv)
                    }
                }) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text(s.cancel) } },
        )
    }

    if (showQr) {
        AlertDialog(
            onDismissRequest = { showQr = false },
            title = { Text("@${profile.username}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    // Deterministic visual matrix representing user profile handle
                    Canvas(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(12.dp),
                    ) {
                        val grid = 9
                        val cell = size.width / grid
                        val seed = abs(profile.userId.hashCode())
                        for (r in 0 until grid) {
                            for (c in 0 until grid) {
                                val corner = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                                val bit = ((seed shr ((r * 3 + c) % 24)) xor (r * 7 + c * 13)) % 2 == 0
                                if (corner || bit) {
                                    drawRect(
                                        color = if (corner) Color(0xFF2563EB) else Color(0xFF0F172A),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell * 0.85f, cell * 0.85f),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("https://nexora.app/@${profile.username}", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = { TextButton(onClick = { showQr = false }) { Text(s.close) } },
        )
    }

    if (showVerify) {
        var badge by remember { mutableStateOf("VERIFIED") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVerify = false },
            title = { Text(s.verifyAccount) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VERIFIED", "CREATOR", "BUSINESS").forEach { b ->
                            FilterChip(selected = badge == b, onClick = { badge = b }, label = { Text(b) })
                        }
                    }
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, placeholder = { Text(s.reportReasonHint) }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton(enabled = reason.trim().length >= 3, onClick = {
                    showVerify = false
                    viewModel.launchAction(s.requestSubmitted) {
                        viewModel.msgAdminRepo.submitVerificationRequest(profile, badge, reason)
                    }
                }) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { showVerify = false }) { Text(s.cancel) } },
        )
    }

    if (showSaved) {
        AlertDialog(
            onDismissRequest = { showSaved = false },
            title = { Text(s.savedPosts) },
            text = {
                if (savedPosts.isEmpty()) Text("No saved posts yet.")
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedPosts.take(10).forEach { sp ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(sp.authorName, style = MaterialTheme.typography.labelLarge)
                                Text(sp.previewText, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSaved = false }) { Text(s.close) } },
        )
    }

    if (showBlocked) {
        AlertDialog(
            onDismissRequest = { showBlocked = false },
            title = { Text(s.blockedUsers) },
            text = {
                if (blockedUsers.isEmpty()) Text("No blocked accounts.")
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    blockedUsers.forEach { b ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(b.blockedName)
                            TextButton(onClick = { viewModel.launchAction { viewModel.socialRepo.unblockUser(b.blockedUid) } }) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlocked = false }) { Text(s.close) } },
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: NexoraViewModel,
    isArabic: Boolean,
    darkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    val context = LocalContext.current
    val privState by viewModel.myPrivateUser.collectAsState()
    val priv = (privState as? UiState.Success)?.data
    val profile = (viewModel.myProfile.collectAsState().value as? UiState.Success)?.data

    SecondaryScaffold(title = s.settings, onBack = onBack) {
        SettingToggleRow(s.darkMode, darkMode) { onToggleTheme() }
        SettingToggleRow("${s.languageLabel}: ${if (isArabic) "العربية (RTL)" else "English (LTR)"}", isArabic) { onToggleLanguage() }
        SettingToggleRow(s.twoFactorPref, priv?.twoFactorEnabled ?: false) { enabled ->
            viewModel.launchAction { viewModel.socialRepo.updatePrivateSettings(twoFactorEnabled = enabled) }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val json = JSONObject().apply {
                    put("app", "NEXORA by GENTLE")
                    put("userId", viewModel.currentUserId)
                    put("displayName", profile?.displayName ?: "")
                    put("username", profile?.username ?: "")
                    put("email", priv?.email ?: "")
                    put("phoneNumber", priv?.phoneNumber ?: "")
                    put("phoneVerified", priv?.phoneVerified ?: false)
                }.toString(2)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                context.startActivity(Intent.createChooser(intent, s.exportData))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(s.exportData) }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun NotificationsScreen(viewModel: NexoraViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    val state by viewModel.notifications.collectAsState()
    val list = (state as? UiState.Success)?.data ?: emptyList()

    SecondaryScaffold(title = s.notifications, onBack = onBack) {
        if (list.isEmpty()) {
            Text(if (s.isArabic) "لا توجد إشعارات جديدة." else "You're all caught up.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            list.forEach { n ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable {
                            if (!n.read) viewModel.launchAction { viewModel.msgAdminRepo.markNotificationRead(n.id) }
                        },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleMedium)
                        Text(n.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatRelativeTime(n.createdAt, s.isArabic), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun WhatsappOtpScreen(viewModel: NexoraViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    val priv = (viewModel.myPrivateUser.collectAsState().value as? UiState.Success)?.data
    var countryCode by remember(priv?.countryCode) { mutableStateOf(priv?.countryCode ?: "+20") }
    var phone by remember(priv?.phoneNumber) { mutableStateOf(priv?.phoneNumber ?: "") }

    SecondaryScaffold(title = s.whatsappOtpTitle, onBack = onBack) {
        Text(s.whatsappOtpSubtitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HonestNoticeBanner(title = s.whatsappOtpTitle, body = s.whatsappOtpNotice)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = countryCode,
                onValueChange = { countryCode = it.take(6) },
                label = { Text("Code") },
                singleLine = true,
                modifier = Modifier.width(100.dp),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(20) },
                label = { Text("Phone Number") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = "Status: ${if (priv?.phoneVerified == true) "Verified by backend" else "Unverified (awaiting WhatsApp Business API backend)"}",
            style = MaterialTheme.typography.labelLarge,
            color = if (priv?.phoneVerified == true) Color(0xFF10B981) else FounderGold,
        )
        GradientButton(
            text = s.savePhone,
            enabled = phone.trim().length >= 6,
            onClick = {
                viewModel.launchAction(if (s.isArabic) "تم حفظ الرقم (بانتظار التفعيل من الخادم)" else "Phone saved (pending WhatsApp backend verification)") {
                    viewModel.socialRepo.updatePrivateSettings(phoneNumber = phone, countryCode = countryCode)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun CallsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    SecondaryScaffold(title = s.callsTitle, onBack = onBack) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(NexoraGradient),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
        }
        HonestNoticeBanner(title = s.webrtcNoticeTitle, body = s.webrtcNoticeBody)
        Text(
            text = "Recommended infrastructure:\n• LiveKit / Agora / Twilio WebRTC signaling\n• Coturn STUN/TURN relay for NAT traversal\n• FCM high-priority incoming call push payload\n• Runtime CAMERA & RECORD_AUDIO permissions requested on call start",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun AboutNexoraScreen(viewModel: NexoraViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    val context = LocalContext.current
    val config = (viewModel.platformConfig.collectAsState().value as? UiState.Success)?.data ?: PlatformConfig()
    val release = (viewModel.latestRelease.collectAsState().value as? UiState.Success)?.data

    SecondaryScaffold(title = s.aboutApp, onBack = onBack) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            NexoraLogoMark(size = 84.dp)
            Spacer(Modifier.height(12.dp))
            Text("${s.appName} — ${s.appNameSecondary}", style = MaterialTheme.typography.headlineMedium)
            Text(s.slogan, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FounderGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (s.isArabic) "تأسيس وتطوير: ${config.developerBrandAr} (${config.developerBrandEn})"
                        else "Founded & Developed by ${config.developerBrandEn}",
                        style = MaterialTheme.typography.titleMedium,
                        color = FounderGold,
                    )
                    Text(
                        text = "${s.founderLabel}: ${if (s.isArabic) config.founderNameAr else config.founderNameEn}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(s.copyright, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${s.versionLabel}: ${release?.versionName ?: "1.0.0"} (com.nexora.social)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (!release?.apkUrl.isNullOrBlank()) {
                        GradientButton(
                            text = s.downloadApk,
                            leadingContent = { Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White) },
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(release!!.apkUrl))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(s.noApkMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun SecondaryScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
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
            Text(title, style = MaterialTheme.typography.headlineMedium)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}
