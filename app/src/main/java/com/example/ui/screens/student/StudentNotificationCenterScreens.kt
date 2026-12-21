package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AcademyNotification
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.NotificationCategory
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep

@Composable
fun StudentNotificationsScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onOpenDetail: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val notifications = state.allNotifications()
    var selectedCategory by remember { mutableStateOf(NotificationCategory.ALL) }
    val filtered = if (selectedCategory == NotificationCategory.ALL) {
        notifications
    } else {
        notifications.filter { it.category == selectedCategory }
    }
    val unreadCount = notifications.count { !it.isRead }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "INBOX",
            title = text.notifications,
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        // Category Filter Row + Mark All Read action
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardSurface),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
            if (unreadCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$unreadCount unread",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    TextButton(
                        onClick = viewModel::markAllNotificationsRead,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mark_all_notifications_read_button")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.brandHeading)
                        Spacer(Modifier.width(4.dp))
                        Text(text.markAllRead, color = colors.brandHeading, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(NotificationCategory.entries) { cat ->
                    val count = if (cat == NotificationCategory.ALL) {
                        notifications.size
                    } else {
                        notifications.count { it.category == cat }
                    }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = if (count > 0) "${cat.label} $count" else cat.label,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyDeep,
                            selectedLabelColor = GoldBright,
                            containerColor = colors.surfaceSubtle,
                            labelColor = colors.textPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == cat,
                            borderColor = colors.divider,
                            selectedBorderColor = NavyDeep
                        ),
                        modifier = Modifier.testTag("notif_category_${cat.apiValue}")
                    )
                }
            }
        }
        }
        HorizontalDivider(color = colors.divider)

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
                    .testTag("student_notifications_list"),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            item {
                androidx.compose.animation.AnimatedVisibility(visible = !state.notificationActionError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorBg,
                        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.notificationActionError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.errorFg,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when {
                state.isLoading && state.portalData == null && notifications.isEmpty() -> {
                    item { LoadingStateCard("Loading notifications…") }
                }
                state.errorMessage != null && state.portalData == null && notifications.isEmpty() -> {
                    item {
                        ErrorStateCard(
                            message = state.errorMessage.orEmpty(),
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                }
                filtered.isEmpty() -> {
                    item {
                        StudentEmptyStateCard(
                            icon = Icons.Default.Notifications,
                            title = if (selectedCategory == NotificationCategory.ALL) "No Notifications Yet" else "No ${selectedCategory.label} Alerts",
                            description = "Payment, exam, and class updates appear here.",
                            testTag = "student_notifications_empty_card"
                        )
                    }
                }
                else -> {
                    items(filtered, key = { it.id }) { notif ->
                        NotificationCenterCard(
                            notification = notif,
                            onClick = {
                                viewModel.selectNotification(notif)
                                onOpenDetail()
                            },
                            onMarkRead = { viewModel.markNotificationRead(notif.id) }
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun NotificationCenterCard(
    notification: AcademyNotification,
    onClick: () -> Unit,
    onMarkRead: () -> Unit
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val (catBg, catFg) = categoryColors(notification.category)
    val cardBg by animateColorAsState(
        targetValue = if (notification.isRead) colors.cardSurface else colors.goldChipBg,
        animationSpec = tween(220),
        label = "notif_card_bg_${notification.id}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (notification.isRead) colors.divider else GoldPrimary,
        animationSpec = tween(220),
        label = "notif_card_border_${notification.id}"
    )
    val cleanTime = remember(notification.timestamp) {
        AnnouncementTimeUtils.formatDisplayTimestamp(notification.timestamp)
            .ifBlank { notification.timestamp.replace("T", " ").take(16) }
            .ifBlank { "Update" }
    }
    val showBody = notification.message.isNotBlank() &&
        !notification.message.equals("Payment verification status updated.", ignoreCase = true)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("notification_card_${notification.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!notification.isRead) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = catBg) {
                        Text(
                            text = notification.category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = catFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = cleanTime,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            Text(
                text = notification.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.Bold
                ),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (showBody) {
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!notification.isRead) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onMarkRead,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mark_read_button_${notification.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MarkEmailRead,
                            contentDescription = null,
                            tint = colors.brandHeading,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(text.markRead, color = colors.brandHeading, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun StudentNotificationDetailScreen(
    viewModel: StudentPortalViewModel,
    onBack: () -> Unit,
    onOpenRelatedFeature: ((NotificationCategory) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val notification = state.selectedNotification

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "NOTIFICATION DETAIL",
            title = "Message",
            onBack = onBack
        )

        if (notification == null) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                StudentEmptyStateCard(
                    icon = Icons.Default.Notifications,
                    title = "No Notification Selected",
                    description = "Choose a notification to read it.",
                    testTag = "notification_detail_empty"
                )
            }
            return
        }

        val (catBg, catFg) = categoryColors(notification.category)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("notification_detail_view"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = catBg) {
                            Text(
                                text = notification.category.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = catFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = AnnouncementTimeUtils.formatDisplayTimestamp(notification.timestamp)
                                .ifBlank { notification.timestamp.replace("T", " ").take(16) },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textSecondary
                        )
                    }

                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )

                    HorizontalDivider(color = colors.divider)

                    Text(
                        text = notification.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary
                    )

                    if (notification.readAt.isNotBlank() || notification.isRead) {
                        Text(
                            text = if (notification.readAt.isNotBlank()) {
                                "Read ${AnnouncementTimeUtils.formatDisplayTimestamp(notification.readAt).ifBlank { notification.readAt.replace("T", " ").take(16) }}"
                            } else "Read",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.successFg
                        )
                    }

                    val targetCtaLabel = when (notification.category) {
                        NotificationCategory.PAYMENT -> "Open History"
                        NotificationCategory.EXAM_NOTICE -> "Open Exams"
                        NotificationCategory.EXAM_RESULT -> "Open Results"
                        NotificationCategory.TRAINING_SCHEDULE -> "Open Schedule"
                        else -> null
                    }
                    if (onOpenRelatedFeature != null && targetCtaLabel != null) {
                        Button(
                            onClick = { onOpenRelatedFeature(notification.category) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyDeep,
                                contentColor = GoldBright
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("notification_detail_action_button")
                        ) {
                            Text(targetCtaLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryColors(category: NotificationCategory): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> {
    val colors = AcademyTheme.colors
    return when (category) {
        NotificationCategory.PAYMENT -> colors.successBg to colors.successFg
        NotificationCategory.EXAM_NOTICE -> colors.infoBg to colors.infoFg
        NotificationCategory.EXAM_RESULT -> colors.goldChipBg to colors.goldChipFg
        NotificationCategory.TRAINING_SCHEDULE -> colors.warningBg to colors.warningFg
        NotificationCategory.IMPORTANT -> colors.errorBg to colors.errorFg
        NotificationCategory.ALL, NotificationCategory.GENERAL -> colors.surfaceSubtle to colors.textPrimary
    }
}
