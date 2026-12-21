package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AcademyLanguage
import com.example.core.network.JsonParsers
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.components.decodeDataImageBitmap
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite
import java.util.Calendar

internal fun timeOfDayGreeting(language: AcademyLanguage, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
    return when {
        hourOfDay < 12 -> when (language) {
            AcademyLanguage.AM -> "እንደምን አደሩ"
            AcademyLanguage.OM -> "Akkam bultan"
            AcademyLanguage.EN -> "Good morning"
        }
        hourOfDay < 17 -> when (language) {
            AcademyLanguage.AM -> "እንደምን ዋሉ"
            AcademyLanguage.OM -> "Akkam ooltan"
            AcademyLanguage.EN -> "Good afternoon"
        }
        else -> when (language) {
            AcademyLanguage.AM -> "እንደምን አመሹ"
            AcademyLanguage.OM -> "Akkam galgalaa'an"
            AcademyLanguage.EN -> "Good evening"
        }
    }
}

internal fun studentFirstName(fullName: String): String {
    return fullName.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: "Athlete"
}

internal fun motivationalMessageForBelt(belt: String, language: AcademyLanguage): String {
    val lower = belt.lowercase()
    return when (language) {
        AcademyLanguage.AM -> when {
            "black" in lower -> "በዲሲፕሊን እና በምሳሌነት ይምሩ።"
            "red" in lower || "poom" in lower -> "ለጥቁር ቀበቶ ዝግጁ ይሁኑ።"
            else -> "ጽናትና ልምምድ ስኬትን ያመጣል።"
        }
        AcademyLanguage.OM -> when {
            "black" in lower -> "Naamusaafi fakkeenyummaan hoogganaa."
            "red" in lower || "poom" in lower -> "Qabattoo gurraachaaf qophaa'aa."
            else -> "Leenjiin guyyaa guyyaa cimina ijaara."
        }
        AcademyLanguage.EN -> when {
            "black" in lower -> "Lead with courtesy and discipline."
            "red" in lower || "poom" in lower -> "Refine precision every session."
            else -> "Consistency builds confidence and skill."
        }
    }
}

@Composable
internal fun StudentHomeHeader(
    greeting: String,
    firstName: String,
    fullName: String,
    studentId: String,
    photoUrl: String,
    unreadNotifs: Int,
    ethiopianDateLabel: String?,
    isRefreshing: Boolean,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavyDeep)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("student_header_avatar")
                ) {
                    StudentAvatar(
                        fullName = fullName,
                        photoUrl = photoUrl,
                        size = 42
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$greeting,",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = firstName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("student_dashboard_welcome")
                        )
                        if (studentId.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NavyElevated,
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("dashboard_student_id")
                            ) {
                                Text(
                                    text = "ID $studentId",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (!ethiopianDateLabel.isNullOrBlank()) {
                        Text(
                            text = ethiopianDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("student_dashboard_notifications_bell")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs > 0) {
                                    Badge(containerColor = GoldPrimary, contentColor = NavyDeep) {
                                        Text(unreadNotifs.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = PureWhite,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("student_dashboard_refresh")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = GoldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh portal",
                                tint = PureWhite,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = com.example.ui.theme.AcademyNavyBorder)
    }
}

internal data class StudentModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconFg: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
internal fun ModuleTileGrid(tiles: List<StudentModuleTile>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 600.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { mod ->
                        StudentModuleCard(tile = mod, modifier = Modifier.weight(1f))
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentModuleCard(
    tile: StudentModuleTile,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Card(
        modifier = modifier
            .heightIn(min = 96.dp)
            .testTag(tile.testTag)
            .clickable(onClick = tile.onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tile.iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = tile.iconFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun UpcomingItemRowCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    badgeLabel: String? = null,
    badgeTone: AcademyBadgeTone = AcademyBadgeTone.INFO,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconBg: Color? = null,
    iconFg: Color? = null
) {
    val colors = AcademyTheme.colors
    AcademySurfaceCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg ?: colors.goldChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = eyebrow,
                    tint = iconFg ?: colors.goldChipFg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.brandHeading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeLabel.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        AcademyStatusBadge(label = badgeLabel, tone = badgeTone)
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun StudentAvatar(
    fullName: String,
    photoUrl: String,
    size: Int = 52
) {
    val initials = fullName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "ST" }

    val resolvedUrl = JsonParsers.normalizePhotoUrl(photoUrl)
    val dataBitmap = androidx.compose.runtime.remember(resolvedUrl) { decodeDataImageBitmap(resolvedUrl) }

    when {
        dataBitmap != null -> {
            Image(
                bitmap = dataBitmap,
                contentDescription = "$fullName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape)
            )
        }
        resolvedUrl.isNotBlank() -> {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = "$fullName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape)
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .background(NavyElevated)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldBright
                )
            }
        }
    }
}
