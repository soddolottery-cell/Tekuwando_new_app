package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.network.StudentExamResult
import java.util.Locale

/**
 * Clean flat vector Taekwondo belt illustration with woven stitch detail (zero 3D renders).
 * Supports solid and split (two-tone stripe) belts with crisp AA-safe border fallbacks.
 */
@Composable
internal fun FlatVectorBeltIllustration(
    beltName: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val palette = resolveBeltSwatchColors(beltName, isDark)
    val height = if (compact) 16.dp else 64.dp
    Canvas(modifier = modifier.height(height)) {
        val w = size.width
        val h = size.height
        if (compact) {
            val radius = CornerRadius(h * 0.25f, h * 0.25f)
            if (palette.secondary != null) {
                drawRoundRect(color = palette.primary, topLeft = Offset.Zero, size = Size(w, h / 2f + 0.5f), cornerRadius = radius)
                drawRoundRect(color = palette.secondary, topLeft = Offset(0f, h / 2f - 0.5f), size = Size(w, h / 2f + 0.5f), cornerRadius = radius)
            } else {
                drawRoundRect(color = palette.primary, cornerRadius = radius)
            }
            // Center knot band
            val knotW = w * 0.24f
            drawRoundRect(
                color = palette.primary,
                topLeft = Offset((w - knotW) / 2f, 0f),
                size = Size(knotW, h),
                cornerRadius = CornerRadius(h * 0.18f, h * 0.18f)
            )
            // Subtle crisp border (ensures white belt stands out on paper and black on dark ink)
            drawRoundRect(
                color = palette.border,
                style = Stroke(width = 1.1.dp.toPx()),
                cornerRadius = radius
            )
            // Center stitch dashes
            drawLine(
                color = palette.stitch,
                start = Offset(w * 0.1f, h * 0.5f),
                end = Offset(w * 0.34f, h * 0.5f),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = palette.stitch,
                start = Offset(w * 0.66f, h * 0.5f),
                end = Offset(w * 0.9f, h * 0.5f),
                strokeWidth = 0.8.dp.toPx()
            )
        } else {
            // Larger clean tied belt illustration for BeltHero
            val bandH = h * 0.24f
            val bandY = h * 0.22f
            val strokePx = 1.4.dp.toPx()
            // Tails
            val leftTail = Path().apply {
                moveTo(w * 0.44f, bandY + bandH * 0.7f)
                lineTo(w * 0.21f, h * 0.88f)
                lineTo(w * 0.32f, h * 0.94f)
                lineTo(w * 0.50f, bandY + bandH * 0.95f)
                close()
            }
            val rightTail = Path().apply {
                moveTo(w * 0.56f, bandY + bandH * 0.7f)
                lineTo(w * 0.79f, h * 0.88f)
                lineTo(w * 0.68f, h * 0.94f)
                lineTo(w * 0.50f, bandY + bandH * 0.95f)
                close()
            }
            drawPath(leftTail, color = palette.primary)
            drawPath(leftTail, color = palette.border, style = Stroke(width = strokePx))
            drawPath(rightTail, color = palette.secondary ?: palette.primary)
            drawPath(rightTail, color = palette.border, style = Stroke(width = strokePx))

            // Main horizontal belt strap
            val strapRadius = CornerRadius(bandH * 0.25f, bandH * 0.25f)
            drawRoundRect(
                color = palette.primary,
                topLeft = Offset(w * 0.04f, bandY),
                size = Size(w * 0.92f, bandH),
                cornerRadius = strapRadius
            )
            if (palette.secondary != null) {
                drawRoundRect(
                    color = palette.secondary,
                    topLeft = Offset(w * 0.04f, bandY + bandH / 2f),
                    size = Size(w * 0.92f, bandH / 2f),
                    cornerRadius = strapRadius
                )
            }
            drawRoundRect(
                color = palette.border,
                topLeft = Offset(w * 0.04f, bandY),
                size = Size(w * 0.92f, bandH),
                cornerRadius = strapRadius,
                style = Stroke(width = strokePx)
            )
            // Stitch lines
            drawLine(
                color = palette.stitch,
                start = Offset(w * 0.09f, bandY + bandH * 0.34f),
                end = Offset(w * 0.38f, bandY + bandH * 0.34f),
                strokeWidth = 0.9.dp.toPx()
            )
            drawLine(
                color = palette.stitch,
                start = Offset(w * 0.09f, bandY + bandH * 0.68f),
                end = Offset(w * 0.38f, bandY + bandH * 0.68f),
                strokeWidth = 0.9.dp.toPx()
            )
            drawLine(
                color = palette.stitch,
                start = Offset(w * 0.62f, bandY + bandH * 0.34f),
                end = Offset(w * 0.91f, bandY + bandH * 0.34f),
                strokeWidth = 0.9.dp.toPx()
            )
            drawLine(
                color = palette.stitch,
                start = Offset(w * 0.62f, bandY + bandH * 0.68f),
                end = Offset(w * 0.91f, bandY + bandH * 0.68f),
                strokeWidth = 0.9.dp.toPx()
            )

            // Center knot
            val knotW = w * 0.20f
            val knotH = bandH * 1.38f
            val knotLeft = (w - knotW) / 2f
            val knotTop = bandY - (knotH - bandH) / 2f
            val knotRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            drawRoundRect(
                color = palette.primary,
                topLeft = Offset(knotLeft, knotTop),
                size = Size(knotW, knotH),
                cornerRadius = knotRadius
            )
            drawRoundRect(
                color = palette.border,
                topLeft = Offset(knotLeft, knotTop),
                size = Size(knotW, knotH),
                cornerRadius = knotRadius,
                style = Stroke(width = strokePx)
            )
        }
    }
}

private data class BeltSwatchColors(
    val primary: Color,
    val secondary: Color?,
    val border: Color,
    val stitch: Color
)

private fun resolveBeltSwatchColors(beltName: String, isDark: Boolean): BeltSwatchColors {
    val lower = beltName.lowercase(Locale.US)
    val whiteFill = if (isDark) Color(0xFFF5F2EC) else Color(0xFFFFFFFF)
    val whiteBorder = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val yellowFill = Color(0xFFD9A300)
    val yellowBorder = Color(0xFF8A6500)
    val greenFill = Color(0xFF1F7A4D)
    val greenBorder = Color(0xFF145937)
    val blueFill = Color(0xFF1D4ED8)
    val blueBorder = Color(0xFF1E3A8A)
    val redFill = Color(0xFFB91C1C)
    val redBorder = Color(0xFF7F1D1D)
    val blackFill = if (isDark) Color(0xFF0F172A) else Color(0xFF111827)
    val blackBorder = if (isDark) Color(0xFFD4B248) else Color(0xFF0F172A)
    val orangeFill = Color(0xFFC2410C)
    val brownFill = Color(0xFF78350F)
    val purpleFill = Color(0xFF6D28D9)
    val lightStitch = Color.White.copy(alpha = 0.28f)
    val darkStitch = Color(0xFF0F172A).copy(alpha = 0.20f)

    return when {
        "yellow" in lower && "green" in lower -> BeltSwatchColors(yellowFill, greenFill, yellowBorder, darkStitch)
        "green" in lower && "blue" in lower -> BeltSwatchColors(greenFill, blueFill, greenBorder, lightStitch)
        "blue" in lower && "red" in lower -> BeltSwatchColors(blueFill, redFill, blueBorder, lightStitch)
        "red" in lower && "black" in lower -> BeltSwatchColors(redFill, blackFill, redBorder, lightStitch)
        "white" in lower && "yellow" in lower -> BeltSwatchColors(whiteFill, yellowFill, whiteBorder, darkStitch)
        "yellow" in lower -> BeltSwatchColors(yellowFill, null, yellowBorder, darkStitch)
        "green" in lower -> BeltSwatchColors(greenFill, null, greenBorder, lightStitch)
        "blue" in lower -> BeltSwatchColors(blueFill, null, blueBorder, lightStitch)
        "red" in lower || "poom" in lower -> BeltSwatchColors(redFill, null, redBorder, lightStitch)
        "orange" in lower -> BeltSwatchColors(orangeFill, null, Color(0xFF9A3412), lightStitch)
        "purple" in lower -> BeltSwatchColors(purpleFill, null, Color(0xFF5B21B6), lightStitch)
        "brown" in lower -> BeltSwatchColors(brownFill, null, Color(0xFF5A250A), lightStitch)
        "black" in lower || "dan" in lower -> BeltSwatchColors(blackFill, null, blackBorder, Color(0xFFD4B248).copy(alpha = 0.45f))
        else -> BeltSwatchColors(whiteFill, null, whiteBorder, darkStitch)
    }
}

/**
 * Compact tonal BeltHero (~180-200dp). No navy card, no silhouette, no trophy chip, no ring.
 * Rank appears ONCE ("Rank 1 of 12") above a 12-segment progress bar.
 */
@Composable
internal fun BeltHeroCard(
    currentBelt: String,
    rankIndex: Int,
    totalRanks: Int,
    nextBelt: String?,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    onOpenProgressInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalRanks.coerceAtLeast(1)
    val safeRank = (rankIndex + 1).coerceIn(1, safeTotal)
    val progressPct = ((safeRank * 100f) / safeTotal).toInt().coerceIn(0, 100)
    var animated by remember { mutableStateOf(false) }
    LaunchedEffect(safeRank) { animated = true }
    val fillAlpha by animateFloatAsState(
        targetValue = if (animated) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "belt_segments_fill"
    )
    val heroTint = colors.surfaceContainerLow
    val rankLabel = "Rank $safeRank of $safeTotal"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = heroTint,
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_belt_current_card")
            .semantics {
                contentDescription = if (nextBelt != null) {
                    "$currentBelt, $rankLabel, $progressPct percent toward $nextBelt"
                } else {
                    "$currentBelt, highest rank, $rankLabel"
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle 4% woven cotton belt texture confined strictly to hero
            WovenBeltTexture(
                color = beltAccent.accentText.copy(alpha = if (colors.isDark) 0.06f else 0.045f),
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FlatVectorBeltIllustration(
                        beltName = currentBelt,
                        isDark = colors.isDark,
                        compact = false,
                        modifier = Modifier.width(96.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (nextBelt == null) "$currentBelt · Highest rank" else currentBelt.replace("Belt", "belt"),
                            style = DojoProfileType.display.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (nextBelt != null) "Next: ${nextBelt.replace("Belt", "belt")}" else "Keep training for dan milestones",
                            style = DojoProfileType.body,
                            color = colors.inkMuted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = rankLabel,
                            style = DojoProfileType.label.copy(fontSize = 13.sp, color = beltAccent.accentText)
                        )
                    }
                }

                // 12-segment progress bar (current filled, next subtly outlined)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until safeTotal) {
                        val isFilled = i < safeRank
                        val isNext = i == safeRank
                        val segColor = when {
                            isFilled -> beltAccent.accentText.copy(alpha = fillAlpha.coerceAtLeast(0.15f))
                            isNext -> beltAccent.accentText.copy(alpha = 0.25f)
                            else -> beltAccent.trackRemaining
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(segColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (nextBelt != null) {
                            "$progressPct% toward ${nextBelt.replace("Belt", "belt")}"
                        } else {
                            "100% of color belt ranks complete"
                        },
                        style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenProgressInfo,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("belt_progress_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "How progress is calculated",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Optional checklist card shown ONLY when the backend/provider returns real requirement items.
 */
@Composable
internal fun RequirementsChecklistCard(
    nextBelt: String,
    items: List<BeltRequirementItem>,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    onActionClick: (BeltRequirementItem) -> Unit
) {
    if (items.isEmpty()) return
    val metCount = items.count { it.met }
    val allMet = metCount == items.size
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("belt_requirements_checklist")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "To earn your ${nextBelt.replace("Belt", "belt")}",
                    style = DojoProfileType.title.copy(fontSize = 17.sp),
                    color = colors.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$metCount of ${items.size} met",
                    style = DojoProfileType.label,
                    color = if (allMet) colors.activeDot else colors.inkMuted
                )
            }
            items.forEachIndexed { idx, req ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (req.met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (req.met) "Met" else "Pending",
                        tint = if (req.met) colors.activeDot else colors.inkMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = req.label,
                            style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary
                        )
                        if (req.detail.isNotBlank()) {
                            Text(
                                text = req.detail,
                                style = DojoProfileType.caption,
                                color = colors.inkMuted
                            )
                        }
                        if (req.progressFraction != null) {
                            LinearProgressIndicator(
                                progress = { req.progressFraction.coerceIn(0f, 1f) },
                                color = beltAccent.accentText,
                                trackColor = beltAccent.trackRemaining,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                    if (!req.actionLabel.isNullOrBlank()) {
                        Button(
                            onClick = { onActionClick(req) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.inkPrimary,
                                contentColor = colors.buttonInk
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(req.actionLabel, style = DojoProfileType.label.copy(color = colors.buttonInk))
                        }
                    }
                }
                if (idx < items.lastIndex) {
                    HorizontalDivider(color = colors.hairline)
                }
            }
        }
    }
}

/**
 * Vertical Belt Journey rendered directly on the warm-paper background (no card-in-card).
 * Completed ranks collapse into one expandable row; current has a belt-color ring (NO checkmark);
 * future ranks are subtly dimmed without padlocks.
 */
@Composable
internal fun BeltJourneyPath(
    belts: List<String>,
    currentIndex: Int,
    lastPromotionDate: String,
    useEthiopianCalendar: Boolean,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier
) {
    var completedExpanded by remember { mutableStateOf(false) }
    var expandedFutureIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_belt_timeline_card"),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Text(
            text = "Belt journey",
            style = DojoProfileType.title.copy(fontSize = 18.sp),
            color = colors.inkPrimary,
            modifier = Modifier
                .padding(horizontal = 2.dp, vertical = 8.dp)
                .semantics { heading() }
        )

        // Collapsible Completed section (hidden at rank 1)
        if (currentIndex > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { completedExpanded = !completedExpanded }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.activeDot.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.activeDot,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "Completed ($currentIndex)",
                        style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.inkPrimary
                    )
                }
                Icon(
                    imageVector = if (completedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (completedExpanded) "Collapse completed belts" else "Expand completed belts",
                    tint = colors.inkSecondary
                )
            }
            AnimatedVisibility(visible = completedExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    for (idx in 0 until currentIndex) {
                        val rank = belts[idx]
                        BeltJourneyStopRow(
                            rankName = rank,
                            statusLabel = "Completed",
                            subtitle = null,
                            nodeType = BeltStopType.COMPLETED,
                            showConnectorBelow = true,
                            beltAccent = beltAccent,
                            colors = colors,
                            onClick = null
                        )
                    }
                }
            }
        }

        // Current, Next, and Future stops
        for (idx in currentIndex until belts.size) {
            val rank = belts[idx]
            val isCurrent = idx == currentIndex
            val isNext = idx == currentIndex + 1
            val isLast = idx == belts.lastIndex
            val nodeType = when {
                isCurrent -> BeltStopType.CURRENT
                isNext -> BeltStopType.NEXT
                else -> BeltStopType.FUTURE
            }
            val subtitle = when {
                isCurrent && lastPromotionDate.isNotBlank() -> {
                    "Since ${EthiopianDateFormatter.formatPrimaryDate(lastPromotionDate, useEthiopianCalendar)}"
                }
                isCurrent -> "Current belt"
                isNext -> "Next rank in your journey"
                expandedFutureIndex == idx -> "Rank ${idx + 1} of ${belts.size}"
                else -> null
            }
            val statusLabel = when {
                isCurrent -> "Current belt"
                isNext -> "Next"
                else -> ""
            }
            BeltJourneyStopRow(
                rankName = rank,
                statusLabel = statusLabel,
                subtitle = subtitle,
                nodeType = nodeType,
                showConnectorBelow = !isLast,
                beltAccent = beltAccent,
                colors = colors,
                onClick = if (!isCurrent) {
                    { expandedFutureIndex = if (expandedFutureIndex == idx) null else idx }
                } else null
            )
        }
    }
}

private enum class BeltStopType { COMPLETED, CURRENT, NEXT, FUTURE }

@Composable
private fun BeltJourneyStopRow(
    rankName: String,
    statusLabel: String,
    subtitle: String?,
    nodeType: BeltStopType,
    showConnectorBelow: Boolean,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    onClick: (() -> Unit)?
) {
    val talkBackDesc = buildString {
        append(rankName)
        if (statusLabel.isNotBlank()) append(", ").append(statusLabel.lowercase(Locale.US))
        if (!subtitle.isNullOrBlank() && subtitle != statusLabel) append(", ").append(subtitle)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp)
            .semantics { contentDescription = talkBackDesc },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Timeline rail + node
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(10.dp))
            when (nodeType) {
                BeltStopType.COMPLETED -> {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(colors.activeDot.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.activeDot, modifier = Modifier.size(13.dp))
                    }
                }
                BeltStopType.CURRENT -> {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .border(3.dp, beltAccent.accentText, CircleShape)
                            .background(colors.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(beltAccent.accentText)
                        )
                    }
                }
                BeltStopType.NEXT -> {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(2.dp, beltAccent.accentText.copy(alpha = 0.7f), CircleShape)
                            .background(colors.background)
                    )
                }
                BeltStopType.FUTURE -> {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(colors.hairline)
                    )
                }
            }
            if (showConnectorBelow) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(if (nodeType == BeltStopType.CURRENT || nodeType == BeltStopType.NEXT) 44.dp else 32.dp)
                        .background(
                            if (nodeType == BeltStopType.COMPLETED) colors.activeDot.copy(alpha = 0.4f) else colors.hairline
                        )
                )
            }
        }

        // Belt content directly on warm paper (only Current & Next get subtle tonal outline)
        val contentSurfaceColor = when (nodeType) {
            BeltStopType.CURRENT -> colors.surfaceContainerLow
            BeltStopType.NEXT -> Color.Transparent
            else -> Color.Transparent
        }
        val contentBorder = when (nodeType) {
            BeltStopType.NEXT -> BorderStroke(1.dp, beltAccent.accentText.copy(alpha = 0.35f))
            else -> null
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = contentSurfaceColor,
            border = contentBorder,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatVectorBeltIllustration(
                    beltName = rankName,
                    isDark = colors.isDark,
                    compact = true,
                    modifier = Modifier.width(40.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = rankName,
                        style = DojoProfileType.value.copy(
                            fontSize = if (nodeType == BeltStopType.CURRENT) 16.sp else 15.sp,
                            fontWeight = if (nodeType == BeltStopType.CURRENT || nodeType == BeltStopType.NEXT) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = when (nodeType) {
                            BeltStopType.FUTURE -> colors.inkMuted
                            else -> colors.inkPrimary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = DojoProfileType.caption,
                            color = colors.inkMuted
                        )
                    }
                }
                if (nodeType == BeltStopType.CURRENT) {
                    Text(
                        text = "Current",
                        style = DojoProfileType.label,
                        color = beltAccent.accentText
                    )
                } else if (nodeType == BeltStopType.NEXT) {
                    Text(
                        text = "Next",
                        style = DojoProfileType.label,
                        color = colors.inkSecondary
                    )
                }
            }
        }
    }
}

/**
 * Promotion history row showing earned date, belt, examiner, score, and link to exam result.
 */
@Composable
internal fun PromotionHistoryRow(
    result: StudentExamResult,
    useEthiopianCalendar: Boolean,
    colors: DojoProfileColors,
    onClick: () -> Unit
) {
    val dateText = result.publishedAt.ifBlank { result.date }
        .takeIf { it.isNotBlank() }
        ?.let { EthiopianDateFormatter.formatPrimaryDate(it, useEthiopianCalendar) }
        .orEmpty()
    val scoreText = when {
        result.percentage != null -> "${result.percentage.toInt()}%"
        result.score.isNotBlank() -> result.score
        else -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = result.examTitle.ifBlank { "Grading exam" },
                style = DojoProfileType.value.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = listOfNotNull(
                dateText.takeIf { it.isNotBlank() },
                result.examiner.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(text = sub, style = DojoProfileType.caption, color = colors.inkMuted)
            }
        }
        if (scoreText.isNotBlank()) {
            Text(
                text = scoreText,
                style = DojoProfileType.value.copy(fontWeight = FontWeight.SemiBold),
                color = if (result.passed == true) colors.activeDot else colors.inkSecondary
            )
        }
    }
}

@Composable
private fun WovenBeltTexture(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 14.dp.toPx()
        val stroke = 0.9.dp.toPx()
        val total = size.width + size.height
        var offset = -size.height
        while (offset < total) {
            drawLine(
                color = color,
                start = Offset(offset, 0f),
                end = Offset(offset + size.height, size.height),
                strokeWidth = stroke
            )
            offset += step
        }
        var revOffset = 0f
        while (revOffset < total) {
            drawLine(
                color = color.copy(alpha = color.alpha * 0.65f),
                start = Offset(revOffset, 0f),
                end = Offset(revOffset - size.height, size.height),
                strokeWidth = stroke
            )
            revOffset += step * 1.5f
        }
    }
}

