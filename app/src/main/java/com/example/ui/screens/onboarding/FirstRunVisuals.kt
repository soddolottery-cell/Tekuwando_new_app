package com.example.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MutedGoldAccent
import com.example.ui.theme.WarmPaperBg
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp, scalable vector brand emblem for Biruk Taekwondo Academy.
 * Pure vector geometry — sharp at every DPI, zero shadows, light & dark variants.
 * Represents an octagonal dojang crest framing a stylized Taekwondo belt knot.
 */
@Composable
fun BirukLogoMark(
    size: Dp,
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val containerColor = if (inverted) WarmPaperBg else InkNavy
    val strokeColor = if (inverted) InkNavy else WarmPaperBg
    val accentGold = MutedGoldAccent

    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = minOf(w, h) * 0.48f

        // Crisp octagon crest fill
        val octagon = buildOctagonPath(cx, cy, outerR)
        drawPath(path = octagon, color = containerColor)

        // Subtle decorative gold inner octagon line
        val innerOctagon = buildOctagonPath(cx, cy, outerR * 0.84f)
        drawPath(
            path = innerOctagon,
            color = accentGold,
            style = Stroke(width = w * 0.032f, join = StrokeJoin.Round)
        )

        // Minimalist Taekwondo belt-knot mark in the center
        drawBeltKnotGeometry(
            center = Offset(cx, cy),
            unit = w * 0.25f,
            strokeColor = strokeColor,
            goldTipColor = accentGold,
            strokeWidth = w * 0.068f,
            progress = 1f
        )
    }
}

private fun buildOctagonPath(cx: Float, cy: Float, radius: Float): Path {
    val path = Path()
    for (i in 0 until 8) {
        val angleRad = Math.toRadians((i * 45.0) - 22.5)
        val x = cx + (radius * cos(angleRad)).toFloat()
        val y = cy + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawBeltKnotGeometry(
    center: Offset,
    unit: Float,
    strokeColor: Color,
    goldTipColor: Color,
    strokeWidth: Float,
    progress: Float
) {
    val clamped = progress.coerceIn(0f, 1f)

    // Left and right horizontal belt band arms
    val band = Path().apply {
        moveTo(center.x - unit * 1.15f, center.y - unit * 0.22f)
        lineTo(center.x + unit * 1.15f, center.y - unit * 0.22f)
    }
    // Diagonal left & right tails dropping from center knot
    val tails = Path().apply {
        moveTo(center.x - unit * 0.14f, center.y - unit * 0.05f)
        quadraticTo(
            center.x - unit * 0.55f,
            center.y + unit * 0.52f,
            center.x - unit * 0.88f,
            center.y + unit * 0.96f
        )
        moveTo(center.x + unit * 0.14f, center.y - unit * 0.05f)
        quadraticTo(
            center.x + unit * 0.55f,
            center.y + unit * 0.52f,
            center.x + unit * 0.88f,
            center.y + unit * 0.96f
        )
    }

    drawTrimmedPath(band, strokeColor, strokeWidth, clamped)
    drawTrimmedPath(tails, strokeColor, strokeWidth * 0.94f, clamped)

    // Knot center block appears smoothly once band is mostly drawn
    val knotAlpha = ((clamped - 0.35f) / 0.4f).coerceIn(0f, 1f)
    if (knotAlpha > 0f) {
        drawRoundRect(
            color = strokeColor.copy(alpha = knotAlpha),
            topLeft = Offset(center.x - unit * 0.34f, center.y - unit * 0.42f),
            size = Size(unit * 0.68f, unit * 0.44f),
            cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
        )
        // Small decorative gold dan stripe near right belt tip
        if (clamped > 0.88f) {
            drawCircle(
                color = goldTipColor.copy(alpha = ((clamped - 0.88f) / 0.12f).coerceIn(0f, 1f)),
                radius = strokeWidth * 0.34f,
                center = Offset(center.x + unit * 0.72f, center.y + unit * 0.74f)
            )
        }
    }
}

private fun DrawScope.drawTrimmedPath(
    path: Path,
    color: Color,
    strokeWidth: Float,
    progress: Float
) {
    if (progress <= 0f) return
    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (progress >= 0.999f) {
        drawPath(path = path, color = color, style = style)
        return
    }
    val measure = PathMeasure()
    measure.setPath(path, false)
    val length = measure.length
    val dst = Path()
    measure.getSegment(0f, length * progress, dst, true)
    drawPath(path = dst, color = color, style = style)
}

/**
 * Splash vector belt-knot draw-on animation (<= 900ms, never blocks app startup).
 */
@Composable
fun SplashBeltKnotAnimation(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = FirstRunMotion.SPLASH_DRAW_MS,
                    easing = FirstRunMotion.EmphasizedDecelerate
                )
            )
        } else {
            progress.snapTo(1f)
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val cx = w / 2f
        val cy = this.size.height / 2f
        val outerR = minOf(w, this.size.height) * 0.48f

        val octagon = buildOctagonPath(cx, cy, outerR)
        drawPath(
            path = octagon,
            color = MutedGoldAccent.copy(alpha = (progress.value * 1.1f).coerceIn(0.2f, 0.85f)),
            style = Stroke(width = w * 0.025f, join = StrokeJoin.Round)
        )

        drawBeltKnotGeometry(
            center = Offset(cx, cy),
            unit = w * 0.25f,
            strokeColor = WarmPaperBg,
            goldTipColor = MutedGoldAccent,
            strokeWidth = w * 0.064f,
            progress = progress.value
        )
    }
}

/**
 * Subtle 4% opacity diagonal belt-weave geometric pattern for the top Login header band.
 */
@Composable
fun WovenTextureBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isDark) WarmPaperBg.copy(alpha = 0.045f) else InkNavy.copy(alpha = 0.04f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
    ) {
        val step = 18.dp.toPx()
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(
                color = lineColor,
                start = Offset(x, 0f),
                end = Offset(x + size.height, size.height),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = lineColor,
                start = Offset(x + size.height, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.dp.toPx()
            )
            x += step
        }
    }
}

/**
 * Slide 1 Hero Art: authentic flat-vector Taekwondo dojang illustration
 * (generated asset `img_tkd_dojang_hero`), crisp parallax, and top-only 24dp functional scrim.
 */
@Composable
fun WelcomeDojangHeroArt(
    parallaxOffsetPx: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InkNavy)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_tkd_dojang_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = parallaxOffsetPx * FirstRunMotion.PARALLAX_FACTOR
                }
        )
        // Functional top scrim only (ensures crisp light status bar icons on any screen ratio)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            InkNavy.copy(alpha = 0.62f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Slide 2 Hero Art: custom vector belt-journey graphic on deep ink navy.
 * Plays a single calm 600ms belt-tie line draw animation when visible, showing White -> Black
 * with the next belt (Yellow) subtly highlighted. Zero reused photography.
 */
@Composable
fun BeltJourneySlideArt(
    isVisible: Boolean,
    reduceMotion: Boolean,
    parallaxOffsetPx: Float,
    modifier: Modifier = Modifier
) {
    val lineProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(isVisible, reduceMotion) {
        if (reduceMotion) {
            lineProgress.snapTo(1f)
        } else if (isVisible && lineProgress.value < 1f) {
            lineProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = FirstRunMotion.BELT_TIE_ONCE_MS,
                    easing = FirstRunMotion.EmphasizedDecelerate
                )
            )
        }
    }

    val beltColors = remember {
        listOf(
            Color(0xFFF5F3EE), // White
            Color(0xFFE0B83E), // Yellow (next)
            Color(0xFF2E7D4F), // Green
            Color(0xFF2563A8), // Blue
            Color(0xFFB3261E), // Red
            Color(0xFF1C2434)  // Black
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InkNavy),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = parallaxOffsetPx * FirstRunMotion.PARALLAX_FACTOR
                }
                .padding(horizontal = 36.dp)
                .clearAndSetSemantics {}
        ) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.44f
            val pathStartX = w * 0.08f
            val pathEndX = w * 0.92f
            val span = pathEndX - pathStartX
            val step = span / (beltColors.size - 1)

            // Subtle rising baseline curve echoing belt progression
            val points = beltColors.indices.map { i ->
                val x = pathStartX + step * i
                val y = centerY + 34.dp.toPx() - (i * 15.dp.toPx())
                Offset(x, y)
            }

            // Faint dashed track behind active progression
            val trackPath = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = trackPath,
                color = WarmPaperBg.copy(alpha = 0.18f),
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                )
            )

            // Active animated belt-tie line draw-on (plays once, 600ms)
            drawTrimmedPath(
                path = trackPath,
                color = MutedGoldAccent,
                strokeWidth = 3.5.dp.toPx(),
                progress = lineProgress.value
            )

            // Crisp miniature flat belt swatches along the progression
            points.forEachIndexed { index, pt ->
                val nodeReveal = ((lineProgress.value * beltColors.size) - index).coerceIn(0f, 1f)
                val isCurrent = index == 0
                val isNext = index == 1
                val swatchW = if (isCurrent || isNext) 44.dp.toPx() else 34.dp.toPx()
                val swatchH = if (isCurrent || isNext) 14.dp.toPx() else 11.dp.toPx()

                // Halo ring around current (White) and next (Yellow)
                if (isCurrent) {
                    drawCircle(
                        color = WarmPaperBg.copy(alpha = 0.18f * nodeReveal),
                        radius = 30.dp.toPx(),
                        center = pt
                    )
                } else if (isNext) {
                    drawCircle(
                        color = MutedGoldAccent.copy(alpha = 0.22f * nodeReveal),
                        radius = 30.dp.toPx(),
                        center = pt
                    )
                }

                // Belt ribbon bar
                drawRoundRect(
                    color = beltColors[index].copy(alpha = nodeReveal),
                    topLeft = Offset(pt.x - swatchW / 2f, pt.y - swatchH / 2f),
                    size = Size(swatchW, swatchH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                // Clean subtle border for dark Black belt & bright White belt clarity
                drawRoundRect(
                    color = WarmPaperBg.copy(alpha = (if (index == 5) 0.55f else 0.25f) * nodeReveal),
                    topLeft = Offset(pt.x - swatchW / 2f, pt.y - swatchH / 2f),
                    size = Size(swatchW, swatchH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Tiny knot center tick
                drawRect(
                    color = if (index == 0) InkNavy.copy(alpha = 0.22f * nodeReveal)
                    else WarmPaperBg.copy(alpha = 0.28f * nodeReveal),
                    topLeft = Offset(pt.x - 4.dp.toPx(), pt.y - swatchH / 2f),
                    size = Size(8.dp.toPx(), swatchH)
                )
            }

            // Minimal centered vector crest above progression for calm visual anchor
            drawCircle(
                color = WarmPaperBg.copy(alpha = 0.08f),
                radius = 52.dp.toPx(),
                center = Offset(w * 0.5f, h * 0.26f)
            )
            drawBeltKnotGeometry(
                center = Offset(w * 0.5f, h * 0.26f),
                unit = 20.dp.toPx(),
                strokeColor = WarmPaperBg,
                goldTipColor = MutedGoldAccent,
                strokeWidth = 4.5.dp.toPx(),
                progress = lineProgress.value
            )
        }
    }
}

/**
 * Slide 3 Hero Art: composed warm-paper card stack showing clearly labeled sample fee
 * status and a sample coach announcement built from the app's own design language.
 */
@Composable
fun UpdatesCardStackSlideArt(
    copy: FirstRunCopy,
    parallaxOffsetPx: Float,
    modifier: Modifier = Modifier
) {
    val lightPalette = remember { FirstRunPalette.forTheme(isDark = false) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InkNavy),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 312.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 48.dp, bottom = 12.dp)
                .graphicsLayer {
                    translationY = parallaxOffsetPx * FirstRunMotion.PARALLAX_FACTOR
                },
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle "Sample" pill so users understand these are illustrative previews
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = WarmPaperBg.copy(alpha = 0.14f)
            ) {
                Text(
                    text = copy.sampleLabel,
                    color = WarmPaperBg.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // Sample monthly fee card in warm paper
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(FirstRunSpacing.containerRadius),
                color = WarmPaperBg,
                shadowElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = lightPalette.successFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = copy.sampleFeeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = lightPalette.successBg
                        ) {
                            Text(
                                text = copy.sampleFeeStatus,
                                color = lightPalette.successFg,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = lightPalette.hairline)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = copy.sampleFeeAmount,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = InkNavy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Sample coach announcement card in warm paper tinted slightly softer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(FirstRunSpacing.containerRadius),
                color = lightPalette.surface,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = lightPalette.surfaceHigh,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = InkNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = copy.sampleNoticeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = copy.sampleNoticeBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = lightPalette.onSurfaceMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
