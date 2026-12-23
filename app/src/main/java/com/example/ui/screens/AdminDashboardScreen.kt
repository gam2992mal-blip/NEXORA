package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LocalStrings
import com.example.data.PlatformConfig
import com.example.data.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.GradientButton
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.FounderGold
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraPurple
import com.example.viewmodel.NexoraViewModel

@Composable
fun AdminDashboardScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    if (!viewModel.isOwner) {
        SecondaryScaffold(title = s.adminTitle, onBack = onBack) {
            Text("Authorized owner account required.", color = MaterialTheme.colorScheme.error)
        }
        return
    }

    val profilesState by viewModel.activeProfiles.collectAsState()
    val postsState by viewModel.publicPosts.collectAsState()
    val channelsState by viewModel.channels.collectAsState()
    val storiesState by viewModel.stories.collectAsState()
    val reportsState = viewModel.adminReports?.collectAsState()?.value
    val verificationsState = viewModel.adminVerifications?.collectAsState()?.value
    val usersState = viewModel.adminUsers?.collectAsState()?.value
    val auditState = viewModel.adminAuditLogs?.collectAsState()?.value
    val configState by viewModel.platformConfig.collectAsState()

    val profiles = (profilesState as? UiState.Success)?.data ?: emptyList()
    val posts = (postsState as? UiState.Success)?.data ?: emptyList()
    val channels = (channelsState as? UiState.Success)?.data ?: emptyList()
    val stories = (storiesState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val verifications = (verificationsState as? UiState.Success)?.data ?: emptyList()
    val privateUsers = (usersState as? UiState.Success)?.data ?: emptyList()
    val auditLogs = (auditState as? UiState.Success)?.data ?: emptyList()
    val config = (configState as? UiState.Success)?.data ?: PlatformConfig()

    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        s.adminTabStats,
        s.adminTabUsers,
        s.adminTabReports,
        s.adminTabVerify,
        s.adminTabAnnounce,
        s.adminTabReleases,
        s.adminTabConfig,
        s.adminTabAudit,
    )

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
            Column {
                Text(s.adminTitle, style = MaterialTheme.typography.headlineMedium)
                Text("${s.founderLabel}: ${config.founderNameEn} • ${config.developerBrandEn}", style = MaterialTheme.typography.labelSmall, color = FounderGold)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp),
        ) {
            tabs.forEachIndexed { idx, label ->
                item {
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_$idx"),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                0 -> {
                    item {
                        val metrics = listOf(
                            "Registered Users" to privateUsers.size.coerceAtLeast(profiles.size),
                            "Public Posts" to posts.size,
                            "Public Channels" to channels.size,
                            "Active Stories" to stories.size,
                            "Open Reports" to reports.count { it.status == "OPEN" },
                            "Pending Verify" to verifications.count { it.status == "PENDING" },
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            metrics.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (label, value) ->
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text("$value", style = MaterialTheme.typography.headlineLarge, color = NexoraBlue)
                                                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                        ) {
                            Column {
                                Text("Live Platform Distribution", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(14.dp))
                                val bars = listOf(
                                    privateUsers.size.coerceAtLeast(profiles.size).toFloat(),
                                    posts.size.toFloat(),
                                    channels.size.toFloat(),
                                    stories.size.toFloat(),
                                    reports.size.toFloat(),
                                )
                                val maxVal = (bars.maxOrNull() ?: 1f).coerceAtLeast(1f)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp),
                                ) {
                                    val barWidth = size.width / (bars.size * 1.8f)
                                    val gap = (size.width - barWidth * bars.size) / (bars.size + 1)
                                    bars.forEachIndexed { idx, v ->
                                        val h = (v / maxVal) * (size.height - 16f)
                                        val x = gap + idx * (barWidth + gap)
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(listOf(NexoraBlue, NexoraPurple)),
                                            topLeft = Offset(x, size.height - h.coerceAtLeast(8f)),
                                            size = Size(barWidth, h.coerceAtLeast(8f)),
                                            cornerRadius = CornerRadius(12f, 12f),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    listOf("Users", "Posts", "Ch.", "Story", "Rep.").forEach {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Note: Private DMs are cryptographically isolated from admin reads by Firestore security rules.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                1 -> {
                    items(profiles, key = { it.userId }) { u ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarCircle(u.displayName, u.avatarColorHex, size = 38.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                                            UserBadgesRow(u.verified, u.founderBadge)
                                        }
                                        Text("@${u.username} • ${if (u.suspended) "SUSPENDED" else "ACTIVE"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.adminToggleVerify(u) } }) {
                                        Text(if (u.verified) "Unverify" else "Verify")
                                    }
                                    if (!u.founderBadge) {
                                        OutlinedButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.adminToggleSuspend(u) } }) {
                                            Text(if (u.suspended) "Restore" else "Suspend")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (reports.isEmpty()) item { Text("No moderation reports filed.") }
                    items(reports, key = { it.id }) { rep ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${rep.targetType} • ${rep.status}", style = MaterialTheme.typography.labelLarge, color = FounderGold)
                                Text(rep.reason, style = MaterialTheme.typography.bodyLarge)
                                Text("By ${rep.reporterName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (rep.status == "OPEN") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.adminResolveReport(rep, "RESOLVED") } }) { Text("Resolve") }
                                        OutlinedButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.adminResolveReport(rep, "DISMISSED") } }) { Text("Dismiss") }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (verifications.isEmpty()) item { Text("No verification requests pending.") }
                    items(verifications, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${req.displayName} (@${req.username})", style = MaterialTheme.typography.titleMedium)
                                Text("${req.requestedBadge} • ${req.status}", style = MaterialTheme.typography.labelLarge, color = NexoraBlue)
                                Text(req.reason, style = MaterialTheme.typography.bodyMedium)
                                if (req.status == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.adminHandleVerification(req, true) } }) { Text("Approve") }
                                        OutlinedButton(onClick = { viewModel.launchAction { viewModel.msgAdminRepo.adminHandleVerification(req, false) } }) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        var titleEn by remember { mutableStateOf("") }
                        var titleAr by remember { mutableStateOf("") }
                        var bodyEn by remember { mutableStateOf("") }
                        var bodyAr by remember { mutableStateOf("") }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("العنوان (AR)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bodyEn, onValueChange = { bodyEn = it }, label = { Text("Body (EN)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(value = bodyAr, onValueChange = { bodyAr = it }, label = { Text("النص (AR)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            GradientButton(
                                text = "Publish Official Announcement",
                                enabled = titleEn.isNotBlank() && titleAr.isNotBlank() && bodyEn.isNotBlank() && bodyAr.isNotBlank(),
                                onClick = {
                                    viewModel.launchAction("Announcement published") {
                                        viewModel.msgAdminRepo.adminPublishAnnouncement(titleEn, titleAr, bodyEn, bodyAr)
                                    }
                                    titleEn = ""; titleAr = ""; bodyEn = ""; bodyAr = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                5 -> {
                    item {
                        var ver by remember { mutableStateOf("1.0.0") }
                        var code by remember { mutableStateOf("1") }
                        var size by remember { mutableStateOf("Pending build") }
                        var date by remember { mutableStateOf("2026-12-22") }
                        var notes by remember { mutableStateOf("") }
                        var apkUrl by remember { mutableStateOf("") }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = ver, onValueChange = { ver = it }, label = { Text("Version Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Version Code") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = size, onValueChange = { size = it }, label = { Text("File Size") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Release Date") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Release Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(value = apkUrl, onValueChange = { apkUrl = it }, label = { Text("Verified HTTPS APK URL (optional)") }, modifier = Modifier.fillMaxWidth())
                            GradientButton(
                                text = "Save APK Release",
                                enabled = ver.isNotBlank(),
                                onClick = {
                                    viewModel.launchAction("Release updated") {
                                        viewModel.msgAdminRepo.adminPublishRelease(
                                            ver, code.toLongOrNull() ?: 1L, size, date, notes, apkUrl
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                6 -> {
                    item {
                        var fEn by remember(config.founderNameEn) { mutableStateOf(config.founderNameEn) }
                        var fAr by remember(config.founderNameAr) { mutableStateOf(config.founderNameAr) }
                        var bEn by remember(config.developerBrandEn) { mutableStateOf(config.developerBrandEn) }
                        var bAr by remember(config.developerBrandAr) { mutableStateOf(config.developerBrandAr) }
                        var maint by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = fEn, onValueChange = { fEn = it }, label = { Text("Founder Name (EN)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = fAr, onValueChange = { fAr = it }, label = { Text("اسم المؤسس (AR)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bEn, onValueChange = { bEn = it }, label = { Text("Developer Brand (EN)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bAr, onValueChange = { bAr = it }, label = { Text("العلامة المطوّرة (AR)") }, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(s.maintenanceMode, style = MaterialTheme.typography.titleMedium)
                                Switch(checked = maint, onCheckedChange = { maint = it })
                            }
                            GradientButton(
                                text = "Save Platform Identity",
                                onClick = {
                                    viewModel.launchAction("Identity saved") {
                                        viewModel.msgAdminRepo.adminSavePlatformConfig(fEn, fAr, bEn, bAr, maint)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                7 -> {
                    if (auditLogs.isEmpty()) item { Text("No audit events yet.") }
                    items(auditLogs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(log.action, fontWeight = FontWeight.Bold, color = NexoraBlue)
                                Text(log.targetSummary, style = MaterialTheme.typography.bodyMedium)
                                Text(formatRelativeTime(log.createdAt, s.isArabic), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
