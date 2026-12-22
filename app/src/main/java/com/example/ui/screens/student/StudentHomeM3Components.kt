package com.example.ui.screens.student

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.network.AcademyAnnouncement
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.BillingCycleStatus
import com.example.core.network.CurrentPeriodFeeState
import com.example.ui.components.RealisticTaekwondoBeltIllustration
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme

/**
 * Subtle woven cotton belt texture drawn at 4% opacity on tonal hero surfaces.
 */
@Composable
internal fun BeltWeavePattern(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 14.dp.toPx()
        val stroke = 0.85.dp.toPx()
        var y = 0f
        while (y < size.height + step) {
            drawLine(
                color = color,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = stroke
            )
            y += step
        }
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(
                color = color.copy(alpha = color.alpha * 0.65f),
                start = Offset(x, 0f),
                end = Offset(x + size.height, size.height),
                strokeWidth = stroke
            )
            x += step * 1.4f
        }
    }
}

/**
 * Clean Material 3 small collapsing TopAppBar on warm paper / deep ink.
 * Left: 40.dp circular avatar with belt-color ring (taps to Profile).
 * Center: Greeting + first name, with muted Ethiopian date & plain Student ID (no chip).
 * Right: ONE notifications bell (no duplicate refresh icon; pull-to-refresh handles sync).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudentHomeTopAppBar(
    greeting: String,
    firstName: String,
    fullName: String,
    studentId: String,
    photoUrl: String,
    ethiopianDateLabel: String?,
    unreadNotifs: Int,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    scrollBehavior: TopAppBarScrollBehavior,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    TopAppBar(
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            scrolledContainerColor = colors.headerSurface,
            titleContentColor = colors.inkPrimary,
            actionIconContentColor = colors.inkPrimary
        ),
        navigationIcon = {
            Box(
                modifier = Modifier
                    .padding(start = 12.dp, end = 6.dp)
                    .size(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenProfile)
                    .semantics { contentDescription = "Open profile" }
                    .testTag("student_header_avatar"),
                contentAlignment = Alignment.Center
            ) {
                DojoMemberAvatar(
                    fullName = fullName,
                    photoUrl = photoUrl,
                    ringColor = beltAccent.ringColor,
                    surfaceColor = colors.surface,
                    initialsColor = colors.inkPrimary,
                    size = 40.dp,
                    ringWidth = 1.75.dp
                )
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "$greeting, $firstName",
                    style = DojoProfileType.title.copy(fontSize = 18.sp, lineHeight = 22.sp),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("student_dashboard_welcome")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!ethiopianDateLabel.isNullOrBlank()) {
                        Text(
                            text = ethiopianDateLabel,
                            style = DojoProfileType.caption,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (!ethiopianDateLabel.isNullOrBlank() && studentId.isNotBlank()) {
                        Text(
                            text = "·",
                            style = DojoProfileType.caption,
                            color = colors.inkMuted.copy(alpha = 0.65f)
                        )
                    }
                    if (studentId.isNotBlank()) {
                        Text(
                            text = "ID $studentId",
                            style = DojoProfileType.caption,
                            color = colors.inkMuted,
                            maxLines = 1,
                            modifier = Modifier.testTag("dashboard_student_id")
                        )
                    }
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("student_dashboard_notifications_bell")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotifs > 0) {
                            Badge(
                                containerColor = colors.goldHighlight,
                                contentColor = Color(0xFF0F172A)
                            ) {
                                Text(
                                    text = if (unreadNotifs > 99) "99+" else unreadNotifs.toString(),
                                    style = DojoProfileType.caption.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = if (unreadNotifs > 0) {
                            "$unreadNotifs unread notifications"
                        } else {
                            "Notifications, all caught up"
                        },
                        tint = colors.inkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    )
}

/**
 * Compact "Up next" single-row strip shown only when genuinely relevant
 * (upcoming exam, unpaid fee due, or next training class).
 */
@Composable
internal fun UpNextStrip(
    label: String,
    title: String,
    meta: String,
    actionLabel: String,
    isUrgent: Boolean = false,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isUrgent) colors.warningBg else colors.headerSurface
    val accent = if (isUrgent) colors.warningText else colors.inkPrimary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(0.75.dp, if (isUrgent) colors.warningText.copy(alpha = 0.25f) else colors.hairline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (meta.isNotBlank()) "$label · $meta" else label,
                    style = DojoProfileType.label.copy(fontSize = 11.sp),
                    color = if (isUrgent) colors.warningText else colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = actionLabel,
                style = DojoProfileType.label.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact tonal Belt Progress Card (~156-176.dp tall):
 * Left: compact belt vector illustration on subtle pedestal.
 * Right: belt name, next belt, 12-segment animated strip, single "Rank X of Y · N% to next belt",
 * and subtle "Belt journey" link (entire card clickable).
 */
@Composable
internal fun HomeBeltProgressCard(
    currentBelt: String,
    rankIndex: Int,
    totalRanks: Int,
    nextBelt: String?,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    onOpenBeltJourney: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalRanks.coerceAtLeast(1)
    val safeRank = (rankIndex + 1).coerceIn(1, safeTotal)
    val pct = ((safeRank.toFloat() / safeTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val fillFraction by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "home_belt_segments_fill"
    )

    val a11yDescription = if (!nextBelt.isNullOrBlank()) {
        "$currentBelt, rank $safeRank of $safeTotal, $pct percent toward $nextBelt. Tap to view belt journey."
    } else {
        "$currentBelt, rank $safeRank of $safeTotal, highest academy rank. Tap to view belt journey."
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.headerSurface,
        border = BorderStroke(0.75.dp, colors.hairline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 152.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenBeltJourney)
            .semantics { contentDescription = a11yDescription }
            .testTag("dashboard_belt_hero_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            BeltWeavePattern(
                color = colors.patternTint,
                modifier = Modifier.matchParentSize()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: cropped realistic belt illustration on subtle calm tonal pedestal
                Box(
                    modifier = Modifier
                        .width(102.dp)
                        .height(82.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (colors.isDark) Color(0xFF172236) else colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    RealisticTaekwondoBeltIllustration(
                        belt = currentBelt,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                    )
                }

                // Right: crisp single-source belt info + 12-segment strip + subtle link
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentBelt,
                        style = DojoProfileType.title,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!nextBelt.isNullOrBlank()) "Next: $nextBelt" else "Highest academy rank",
                        style = DojoProfileType.caption,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    // 12-segment horizontal belt strip (animated 300ms ease-out fill)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val litCount = (safeRank * fillFraction).coerceAtLeast(0f)
                        for (i in 1..safeTotal) {
                            val isCurrent = i == safeRank
                            val isAchieved = i <= litCount && i < safeRank
                            val targetColor = when {
                                isCurrent -> beltAccent.fill
                                isAchieved -> beltAccent.fill.copy(alpha = 0.72f)
                                else -> beltAccent.trackRemaining
                            }
                            val segColor by animateColorAsState(
                                targetValue = targetColor,
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                                label = "home_belt_seg_$i"
                            )
                            Surface(
                                shape = RoundedCornerShape(2.dp),
                                color = segColor,
                                border = if (isCurrent) BorderStroke(1.dp, beltAccent.border) else null,
                                modifier = Modifier
                                    .weight(if (isCurrent) 1.5f else 1f)
                                    .height(if (isCurrent) 9.dp else 6.dp)
                            ) {}
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rank $safeRank of $safeTotal · $pct%",
                            style = DojoProfileType.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenBeltJourney)
                                .padding(horizontal = 4.dp)
                                .testTag("view_belt_journey_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Journey",
                                style = DojoProfileType.label,
                                color = beltAccent.accentText,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = beltAccent.accentText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Fee Status Row (single line feel, zero repeated words, AA contrast states).
 * States supported by backend enum: Paid, Pending, Unpaid (with "Pay now" button).
 */
@Composable
internal fun FeeStatusRow(
    billingState: CurrentPeriodFeeState,
    colors: DojoProfileColors,
    onOpenFeeDetails: () -> Unit,
    onPayNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = AcademyTheme.colors
    val amountText = billingState.feeAmount?.let { formatCurrency(it, billingState.currency) } ?: "Check fee"
    val labelText = if (billingState.periodLabel.isNotBlank()) {
        "${billingState.periodLabel} fee · $amountText"
    } else {
        "Monthly fee · $amountText"
    }

    val (statusLabel, statusColor, statusIcon) = when (billingState.status) {
        BillingCycleStatus.PAID -> Triple("Paid", ext.successFg, Icons.Rounded.CheckCircle)
        BillingCycleStatus.PENDING -> Triple("Pending", ext.warningFg, Icons.Rounded.Schedule)
        BillingCycleStatus.UNPAID -> Triple("Unpaid", ext.errorFg, Icons.Rounded.ErrorOutline)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(0.75.dp, colors.hairline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenFeeDetails)
            .testTag("dashboard_fee_status_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = labelText,
                    style = DojoProfileType.value.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = statusLabel,
                        style = DojoProfileType.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                        maxLines = 1
                    )
                }
            }

            if (billingState.status == BillingCycleStatus.UNPAID) {
                Button(
                    onClick = onPayNow,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.inkPrimary,
                        contentColor = colors.buttonInk
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Pay now",
                        style = DojoProfileType.label.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = "Details",
                    style = DojoProfileType.label,
                    color = colors.inkMuted,
                    maxLines = 1
                )
            }
        }
    }
}

internal data class HomeShortcutItem(
    val title: String,
    val liveStatus: String,
    val icon: ImageVector,
    val iconTint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Simple 2x2 tonal shortcut grid with distinct meaningful Material Rounded icons
 * and one-line live status. No chevron circles, no duplicate notification bell.
 */
@Composable
internal fun HomeShortcutsGrid(
    items: List<HomeShortcutItem>,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cols = if (maxWidth < 290.dp || fontScale >= 1.5f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        HomeShortcutTile(
                            item = item,
                            colors = colors,
                            modifier = Modifier.weight(1f)
                        )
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
private fun HomeShortcutTile(
    item: HomeShortcutItem,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(0.75.dp, colors.hairline),
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = item.iconTint,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = item.title,
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.liveStatus,
                    style = DojoProfileType.caption,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Optional text-first dojo news / announcement card (no icon tile, no chevron circle).
 */
@Composable
internal fun DojoAnnouncementCard(
    announcement: AcademyAnnouncement,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(announcement.publishedAt) {
        AnnouncementTimeUtils.formatReadableDate(announcement.publishedAt)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(0.75.dp, colors.hairline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (dateLabel.isNotBlank()) {
                Text(
                    text = dateLabel,
                    style = DojoProfileType.caption,
                    color = colors.inkMuted
                )
            }
            Text(
                text = announcement.title,
                style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (announcement.body.isNotBlank()) {
                Text(
                    text = announcement.body.trim(),
                    style = DojoProfileType.body,
                    color = colors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
