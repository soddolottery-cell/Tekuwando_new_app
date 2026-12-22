package com.example.ui.screens.student

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.network.JsonParsers
import com.example.core.network.StudentStatus
import com.example.ui.components.decodeDataImageBitmap
import kotlin.math.ceil

/**
 * Faint traditional seigaiha (layered wave) texture drawn at 4-5% opacity for a calm dojo craft feel.
 */
@Composable
internal fun SeigaihaHeaderPattern(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = 26.dp.toPx()
        val stroke = Stroke(width = 1.dp.toPx())
        val stepX = radius * 2f
        val stepY = radius * 0.92f
        val rows = ceil(size.height / stepY).toInt() + 2
        val cols = ceil(size.width / stepX).toInt() + 2

        for (r in 0..rows) {
            val offsetX = if (r % 2 == 0) 0f else radius
            val cy = r * stepY
            for (c in -1..cols) {
                val cx = c * stepX + offsetX
                for (ring in 1..3) {
                    val rr = radius * (ring / 3f)
                    drawArc(
                        color = color,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - rr, cy - rr),
                        size = Size(rr * 2f, rr * 2f),
                        style = stroke
                    )
                }
            }
        }
    }
}

/**
 * Read-only circular member avatar: real photo when available, or initials ONLY (never person icon).
 * Wrapped in a crisp thin ring derived from the member's current belt color.
 */
@Composable
internal fun DojoMemberAvatar(
    fullName: String,
    photoUrl: String,
    ringColor: Color,
    surfaceColor: Color,
    initialsColor: Color,
    size: Dp = 76.dp,
    ringWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val initials = remember(fullName) {
        fullName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "M" }
    }
    val resolvedUrl = remember(photoUrl) { JsonParsers.normalizePhotoUrl(photoUrl) }
    val dataBitmap = remember(resolvedUrl) { decodeDataImageBitmap(resolvedUrl) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(ringWidth, ringColor, CircleShape)
            .padding(if (size >= 48.dp) 3.dp else 1.5.dp)
            .clip(CircleShape)
            .background(surfaceColor),
        contentAlignment = Alignment.Center
    ) {
        when {
            dataBitmap != null -> {
                Image(
                    bitmap = dataBitmap,
                    contentDescription = "$fullName photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            resolvedUrl.isNotBlank() -> {
                AsyncImage(
                    model = resolvedUrl,
                    contentDescription = "$fullName photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            else -> {
                Text(
                    text = initials,
                    style = if (size >= 48.dp) {
                        DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        DojoProfileType.label.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = initialsColor
                )
            }
        }
    }
}

/**
 * Full-bleed warm identity header (never a card-in-a-card).
 * Shows real photo / initials-only avatar with belt-colored ring, bold name, quiet Active dot,
 * and subtle tap-to-copy Member ID using the same font family.
 */
@Composable
internal fun ProfileHeader(
    fullName: String,
    studentId: String,
    photoUrl: String,
    status: StudentStatus,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    idCopied: Boolean,
    onCopyId: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = status == StudentStatus.ACTIVE
    val dotColor = if (isActive) colors.activeDot else colors.inkMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.headerSurface)
            .testTag("student_my_profile_card")
    ) {
        SeigaihaHeaderPattern(
            color = colors.patternTint,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = DojoProfileSpacing.xl,
                    vertical = DojoProfileSpacing.xl
                ),
            verticalArrangement = Arrangement.spacedBy(DojoProfileSpacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.lg)
            ) {
                DojoMemberAvatar(
                    fullName = fullName,
                    photoUrl = photoUrl,
                    ringColor = beltAccent.ringColor,
                    surfaceColor = colors.surface,
                    initialsColor = colors.inkPrimary,
                    size = 76.dp,
                    ringWidth = 2.dp,
                    modifier = Modifier.testTag("student_profile_passport_photo")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DojoProfileSpacing.xs)
                ) {
                    Text(
                        text = fullName,
                        style = DojoProfileType.display.copy(
                            fontSize = DojoProfileType.title.fontSize * 1.15f,
                            lineHeight = 29.sp
                        ),
                        color = colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = status.label,
                            style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkSecondary
                        )
                    }

                    if (studentId.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onCopyId)
                                .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
                                .semantics {
                                    contentDescription = if (idCopied) "ID copied" else "Copy member ID $studentId"
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ID $studentId",
                                style = DojoProfileType.body,
                                color = colors.inkMuted
                            )
                            Icon(
                                imageVector = if (idCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = if (idCopied) colors.activeDot else colors.inkMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            if (idCopied) {
                                Text(
                                    text = "Copied",
                                    style = DojoProfileType.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.activeDot
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Belt as the calm hero element: 12-segment horizontal belt strip (animated 300ms ease-out fill)
 * with current rank highlighted, next belt subtly hinted, and safe contrast for White/Black belts.
 */
@Composable
internal fun BeltProgress(
    currentBelt: String,
    rankIndex: Int,
    totalRanks: Int,
    nextBelt: String?,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    onOpenBeltProgress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalRanks.coerceAtLeast(1)
    val safeRank = (rankIndex + 1).coerceIn(1, safeTotal)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val fillFraction by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "profile_belt_strip_fill"
    )

    val containerMod = modifier
        .fillMaxWidth()
        .then(
            if (onOpenBeltProgress != null) {
                Modifier
                    .clip(RoundedCornerShape(DojoProfileSpacing.controlRadius))
                    .clickable(onClick = onOpenBeltProgress)
            } else Modifier
        )
        .padding(vertical = DojoProfileSpacing.md)

    Column(
        modifier = containerMod,
        verticalArrangement = Arrangement.spacedBy(DojoProfileSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$currentBelt · Rank $safeRank of $safeTotal",
                style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onOpenBeltProgress != null) {
                Text(
                    text = "Journey",
                    style = DojoProfileType.label,
                    color = beltAccent.accentText,
                    modifier = Modifier.padding(start = DojoProfileSpacing.sm)
                )
            }
        }

        // 12-segment horizontal belt strip (authentic subtle bordered look for White Belt)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val litCount = (safeRank * fillFraction).coerceAtLeast(0f)
            for (i in 1..safeTotal) {
                val isCurrent = i == safeRank
                val isAchieved = i <= litCount && i < safeRank
                val isLit = isCurrent || isAchieved
                val isNext = i == safeRank + 1

                val targetFill = when {
                    isCurrent -> beltAccent.fill
                    isAchieved -> beltAccent.fill.copy(alpha = 0.72f)
                    isNext -> beltAccent.trackRemaining.copy(alpha = 0.85f)
                    else -> beltAccent.trackRemaining
                }
                val segColor by animateColorAsState(
                    targetValue = targetFill,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    label = "belt_seg_$i"
                )
                val segBorder = when {
                    isCurrent -> BorderStroke(1.25.dp, beltAccent.border)
                    isAchieved -> BorderStroke(0.75.dp, beltAccent.border.copy(alpha = 0.65f))
                    isNext -> BorderStroke(0.75.dp, beltAccent.border.copy(alpha = 0.4f))
                    else -> null
                }

                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = segColor,
                    border = segBorder,
                    modifier = Modifier
                        .weight(if (isCurrent) 1.6f else 1f)
                        .height(if (isCurrent) 12.dp else if (isLit) 9.dp else 7.dp)
                ) {}
            }
        }

        Text(
            text = if (!nextBelt.isNullOrBlank()) "Next: $nextBelt" else "Highest academy rank",
            style = DojoProfileType.caption,
            color = colors.inkMuted
        )
    }
}

/**
 * Clean section header with optional trailing compact text action (e.g. "Edit").
 */
@Composable
internal fun SectionHeader(
    title: String,
    colors: DojoProfileColors,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = DojoProfileSpacing.xl,
                end = if (actionLabel != null) DojoProfileSpacing.md else DojoProfileSpacing.xl,
                top = DojoProfileSpacing.xl,
                bottom = DojoProfileSpacing.xs
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = DojoProfileType.label.copy(letterSpacing = 0.6.sp),
            color = colors.inkMuted,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(DojoProfileSpacing.controlRadius))
                    .clickable(onClick = onAction)
                    .padding(horizontal = DojoProfileSpacing.md)
                    .let { if (actionTestTag != null) it.testTag(actionTestTag) else it },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = colors.linkTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = actionLabel,
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.linkTint
                )
            }
        }
    }
}

/**
 * Plain divided list row with NO icon boxes. Icons appear only where they carry a real action
 * (e.g. phone → dial/copy). Small muted label above, larger tabular value below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InfoRow(
    label: String,
    value: String,
    colors: DojoProfileColors,
    supportingText: String? = null,
    valueColor: Color = colors.inkPrimary,
    trailingActionIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingActionDesc: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val interactiveMod = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
    } else Modifier

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .then(interactiveMod)
                .padding(horizontal = DojoProfileSpacing.xl, vertical = DojoProfileSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.md)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = DojoProfileType.caption,
                    color = colors.inkMuted
                )
                Text(
                    text = value,
                    style = DojoProfileType.value,
                    color = valueColor
                )
                if (!supportingText.isNullOrBlank()) {
                    Text(
                        text = supportingText,
                        style = DojoProfileType.caption,
                        color = colors.inkMuted
                    )
                }
            }

            if (trailingActionIcon != null) {
                Icon(
                    imageVector = trailingActionIcon,
                    contentDescription = trailingActionDesc,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = colors.hairline,
                modifier = Modifier.padding(horizontal = DojoProfileSpacing.xl)
            )
        }
    }
}

/**
 * Calm, honest empty state row (e.g., missing coach with "Request a coach" link,
 * or missing emergency contact with gentle warm warning tint).
 */
@Composable
internal fun EmptyStateRow(
    label: String,
    message: String,
    actionLabel: String? = null,
    isWarning: Boolean = false,
    colors: DojoProfileColors,
    onAction: (() -> Unit)? = null,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rowBg = if (isWarning) colors.warningBg else Color.Transparent
    val msgColor = if (isWarning) colors.warningText else colors.inkSecondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
                .padding(horizontal = DojoProfileSpacing.xl, vertical = DojoProfileSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.md)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = DojoProfileType.caption,
                    color = if (isWarning) colors.warningText.copy(alpha = 0.85f) else colors.inkMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isWarning) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = colors.warningText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = message,
                        style = DojoProfileType.value.copy(
                            fontWeight = if (isWarning) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = msgColor
                    )
                }
            }
            if (actionLabel != null && onAction != null) {
                Text(
                    text = actionLabel,
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isWarning) colors.warningText else colors.linkTint,
                    modifier = Modifier.padding(start = DojoProfileSpacing.sm)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = colors.hairline,
                modifier = Modifier.padding(horizontal = DojoProfileSpacing.xl)
            )
        }
    }
}

/**
 * Real Telegram connection row: linked handle, or clean outlined "Link Telegram" button.
 */
@Composable
internal fun TelegramConnectionRow(
    linked: Boolean,
    username: String,
    colors: DojoProfileColors,
    onLinkTelegram: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = DojoProfileSpacing.xl, vertical = DojoProfileSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.md)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Telegram",
                style = DojoProfileType.caption,
                color = colors.inkMuted
            )
            if (linked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.activeDot)
                    )
                    Text(
                        text = username.takeIf { it.isNotBlank() }?.let { "@${it.removePrefix("@")}" } ?: "Connected",
                        style = DojoProfileType.value,
                        color = colors.inkPrimary
                    )
                }
            } else {
                Text(
                    text = "Get class reminders and receipts",
                    style = DojoProfileType.body,
                    color = colors.inkSecondary
                )
            }
        }

        if (!linked) {
            OutlinedButton(
                onClick = onLinkTelegram,
                shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                border = BorderStroke(1.dp, colors.inkPrimary.copy(alpha = 0.28f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkPrimary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("profile_link_telegram_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Link Telegram",
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Convenience helper for dial icon reuse in Contact section.
 */
internal fun dialIcon() = Icons.Default.Call
