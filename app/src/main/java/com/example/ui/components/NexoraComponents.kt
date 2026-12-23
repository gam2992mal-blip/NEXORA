package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LocalStrings
import com.example.ui.theme.FounderGold
import com.example.ui.theme.FounderGradient
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraGradient
import com.example.ui.theme.NexoraPurple
import com.example.ui.theme.VerifiedSky
import com.example.ui.theme.parseHexColor
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NexoraLogoMark(size: Dp = 44.dp, showGlow: Boolean = true) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .then(
                if (showGlow) Modifier.border(
                    width = 1.5.dp,
                    brush = NexoraGradient,
                    shape = RoundedCornerShape(size * 0.28f),
                ) else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.nexora_app_icon_1797973180826),
            contentDescription = "NEXORA Logo",
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(52.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    brush = if (enabled) NexoraGradient else Brush.linearGradient(
                        listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.3f))
                    ),
                    shape = RoundedCornerShape(16.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                if (leadingContent != null) {
                    leadingContent()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun AvatarCircle(
    name: String,
    colorHex: String,
    size: Dp = 44.dp,
    showStoryRing: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bgColor = remember(colorHex) { parseHexColor(colorHex, NexoraBlue) }
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "N" }
    }
    Box(
        modifier = Modifier
            .size(if (showStoryRing) size + 6.dp else size)
            .then(
                if (showStoryRing) Modifier
                    .border(2.5.dp, NexoraGradient, CircleShape)
                    .padding(3.dp)
                else Modifier
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(bgColor, bgColor.copy(alpha = 0.72f)))
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp,
        )
    }
}

@Composable
fun UserBadgesRow(verified: Boolean, founderBadge: Boolean) {
    if (founderBadge) {
        Spacer(Modifier.width(4.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
        ) {
            Row(
                modifier = Modifier
                    .background(FounderGradient)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Founder",
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = LocalStrings.current.founderBadge,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                )
            }
        }
    } else if (verified) {
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Verified",
            tint = VerifiedSky,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun QuickAppearanceBar(
    isArabic: Boolean,
    darkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleLanguage)
                .testTag("toggle_language_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Language, contentDescription = "Language", modifier = Modifier.size(18.dp), tint = NexoraBlue)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "EN" else "عربي",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("toggle_theme_button"),
        ) {
            Icon(
                imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = "Theme",
                tint = if (darkMode) FounderGold else NexoraPurple,
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    body: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_social_1797973183788),
                contentDescription = null,
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(Modifier.height(18.dp))
                GradientButton(text = ctaLabel, onClick = onCtaClick, modifier = Modifier.fillMaxWidth(0.75f))
            }
        }
    }
}

@Composable
fun HonestNoticeBanner(title: String, body: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, NexoraBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = NexoraBlue,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val s = LocalStrings.current
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${s.report}: $targetLabel") },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                placeholder = { Text(s.reportReasonHint) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (reason.trim().length >= 3) onSubmit(reason.trim()) },
                enabled = reason.trim().length >= 3,
            ) {
                Text(s.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}

fun formatRelativeTime(timestamp: Timestamp?, isArabic: Boolean = false): String {
    val date: Date = timestamp?.toDate() ?: return if (isArabic) "الآن" else "now"
    val diffSec = ((System.currentTimeMillis() - date.time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> if (isArabic) "الآن" else "just now"
        diffSec < 3600 -> if (isArabic) "منذ ${diffSec / 60} د" else "${diffSec / 60}m"
        diffSec < 86400 -> if (isArabic) "منذ ${diffSec / 3600} س" else "${diffSec / 3600}h"
        diffSec < 604800 -> if (isArabic) "منذ ${diffSec / 86400} ي" else "${diffSec / 86400}d"
        else -> SimpleDateFormat("MMM d", if (isArabic) Locale("ar") else Locale.ENGLISH).format(date)
    }
}
