package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.ActiveHeaderAnnouncement
import com.example.core.network.AnnouncementTimeUtils
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite

@Composable
fun LiveAnnouncementHeaderBanner(
    banner: ActiveHeaderAnnouncement,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NavyDeep,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("live_announcement_header_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(NavyElevated, NavyDeep)))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GoldContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = "New announcement",
                    tint = NavyDeep,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GoldBright
                    ) {
                        Text(
                            text = "LIVE ANNOUNCEMENT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NavyDeep,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NavyElevated
                    ) {
                        Text(
                            text = "${AnnouncementTimeUtils.formatRemainingBannerTime(banner.remainingSeconds)} left",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = GoldBright,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("live_announcement_countdown")
                        )
                    }
                }
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("live_announcement_title")
                )
                if (banner.message.isNotBlank()) {
                    Text(
                        text = banner.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("live_announcement_message")
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_live_announcement_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss announcement",
                    tint = PureWhite.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun StudentAnnouncementsScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val announcements = state.mergedAnnouncements()
    val liveCount = announcements.count {
        AnnouncementTimeUtils.isWithinDisplayWindow(it.publishedAt, state.clockMillis)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "ACADEMY BOARD",
            title = text.announcements,
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("student_announcements_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyDeep),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(colors = listOf(NavyElevated, NavyDeep)))
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "OFFICIAL DOJO NOTICES",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldBright
                                )
                                Text(
                                    text = if (announcements.isEmpty()) "No Notices Posted" else "${announcements.size} Announcement${if (announcements.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                            }
                            if (liveCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = GoldBright
                                ) {
                                    Text(
                                        text = "$liveCount LIVE NOW",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NavyDeep,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    state.isLoading && state.portalData == null -> {
                        item { AcademyListSkeleton(itemCount = 3) }
                    }
                    state.errorMessage != null && state.portalData == null && announcements.isEmpty() -> {
                        item {
                            AcademyErrorState(
                                message = state.errorMessage.orEmpty(),
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }
                    announcements.isEmpty() -> {
                        item {
                            StudentEmptyStateCard(
                                icon = Icons.Default.Campaign,
                                title = "No Announcements Yet",
                                description = "Academy notices and updates appear here.",
                                testTag = "student_announcements_empty_card"
                            )
                        }
                    }
                    else -> {
                        items(announcements, key = { it.id.ifBlank { it.title + it.publishedAt } }) { ann ->
                            val remainingSec = AnnouncementTimeUtils.remainingDisplaySeconds(
                                ann.publishedAt,
                                state.clockMillis
                            )
                            val isLive = remainingSec > 0L
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isLive) colors.goldChipBg.copy(alpha = if (colors.isDark) 0.55f else 0.35f) else colors.cardSurface
                                ),
                                border = BorderStroke(
                                    width = if (isLive) 1.5.dp else 1.dp,
                                    color = if (isLive) GoldPrimary else colors.divider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("announcement_card_${ann.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isLive) NavyDeep else colors.goldChipBg
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Campaign,
                                                    contentDescription = null,
                                                    tint = if (isLive) GoldBright else colors.goldChipFg,
                                                    modifier = Modifier
                                                        .padding(6.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                            Surface(shape = RoundedCornerShape(50), color = colors.surfaceSubtle) {
                                                Text(
                                                    text = ann.category.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.brandHeading,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (isLive) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = NavyDeep
                                            ) {
                                                Text(
                                                    text = "NEW • ${AnnouncementTimeUtils.formatRemainingBannerTime(remainingSec)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = GoldBright,
                                                    modifier = Modifier
                                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                                        .testTag("announcement_live_badge_${ann.id}")
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = ann.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = ann.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )

                                    val meta = listOfNotNull(
                                        ann.author.takeIf { it.isNotBlank() }?.let { "Posted by $it" },
                                        AnnouncementTimeUtils.formatDisplayTimestamp(ann.publishedAt).takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = colors.textSecondary
                                        )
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
fun StudentEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    testTag: String
) {
    val colors = AcademyTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.goldChipBg
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.goldChipFg,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
