package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Dynamic fabric palette resolved from any academy Taekwondo belt rank name.
 * Supports solid ranks, intermediate split/poom belts, tip stripes, and Dan Black Belts.
 */
@Immutable
data class TaekwondoBeltPalette(
    val primaryBase: Color,
    val primaryLight: Color,
    val primaryDark: Color,
    val secondaryBase: Color,
    val secondaryLight: Color,
    val secondaryDark: Color,
    val stitchColor: Color,
    val edgeHighlight: Color,
    val shadowColor: Color,
    val isSplit: Boolean = false,
    val isBlackBelt: Boolean = false,
    val danBars: Int = 0,
    val tipStripeColor: Color? = null,
    val rankLabel: String = ""
)

fun resolveTaekwondoBeltPalette(belt: String): TaekwondoBeltPalette {
    val lower = belt.lowercase(Locale.US)

    val white = Triple(Color(0xFFF3F5F8), Color(0xFFFFFFFF), Color(0xFFCBD5E1))
    val yellow = Triple(Color(0xFFEAB308), Color(0xFFFDE047), Color(0xFFA16207))
    val orange = Triple(Color(0xFFF97316), Color(0xFFFDBA74), Color(0xFF9A3412))
    val green = Triple(Color(0xFF16A34A), Color(0xFF4ADE80), Color(0xFF14532D))
    val blue = Triple(Color(0xFF2563EB), Color(0xFF60A5FA), Color(0xFF1E3A8A))
    val purple = Triple(Color(0xFF7C3AED), Color(0xFFA78BFA), Color(0xFF4C1D95))
    val brown = Triple(Color(0xFF854D0E), Color(0xFFB45309), Color(0xFF451A03))
    val red = Triple(Color(0xFFDC2626), Color(0xFFF87171), Color(0xFF7F1D1D))
    val black = Triple(Color(0xFF1B2230), Color(0xFF333E52), Color(0xFF0A0E16))

    val isDanBlack = ("black" in lower && "poom" !in lower) || "dan" in lower
    val danBars = when {
        "5th dan" in lower || "5 dan" in lower -> 5
        "4th dan" in lower || "4 dan" in lower -> 4
        "3rd dan" in lower || "3 dan" in lower -> 3
        "2nd dan" in lower || "2 dan" in lower -> 2
        "1st dan" in lower || "1 dan" in lower || isDanBlack -> 1
        else -> 0
    }

    val (primary, secondary, isSplit) = when {
        "poom" in lower || ("red" in lower && "black" in lower) -> Triple(red, black, true)
        isDanBlack -> Triple(black, black, false)
        "blue-red" in lower || ("blue" in lower && "red" in lower) -> Triple(blue, red, true)
        "green-blue" in lower || ("green" in lower && "blue" in lower) -> Triple(green, blue, true)
        "yellow-green" in lower || ("yellow" in lower && "green" in lower) -> Triple(yellow, green, true)
        "white-yellow" in lower || ("white" in lower && "yellow" in lower) -> Triple(white, yellow, true)
        "red" in lower -> Triple(red, red, false)
        "brown" in lower -> Triple(brown, brown, false)
        "purple" in lower -> Triple(purple, purple, false)
        "blue" in lower -> Triple(blue, blue, false)
        "green" in lower -> Triple(green, green, false)
        "orange" in lower -> Triple(orange, orange, false)
        "yellow" in lower -> Triple(yellow, yellow, false)
        else -> Triple(white, white, false)
    }

    val tipStripeColor = when {
        !isSplit && !isDanBlack && ("stripe" in lower || "tip" in lower || "high" in lower) -> when {
            "white" in lower -> yellow.first
            "yellow" in lower -> green.first
            "green" in lower -> blue.first
            "blue" in lower -> red.first
            "red" in lower -> black.first
            else -> null
        }
        else -> null
    }

    val stitchColor = when {
        isDanBlack -> Color(0xFFD4AF37).copy(alpha = 0.38f)
        primary == white -> Color(0xFF94A3B8).copy(alpha = 0.58f)
        primary == yellow -> Color(0xFF854D0E).copy(alpha = 0.42f)
        else -> Color(0xFFFFFFFF).copy(alpha = 0.32f)
    }

    val edgeHighlight = when {
        isDanBlack -> Color(0xFF64748B).copy(alpha = 0.48f)
        primary == white -> Color(0xFFFFFFFF).copy(alpha = 0.9f)
        else -> Color(0xFFFFFFFF).copy(alpha = 0.34f)
    }

    return TaekwondoBeltPalette(
        primaryBase = primary.first,
        primaryLight = primary.second,
        primaryDark = primary.third,
        secondaryBase = secondary.first,
        secondaryLight = secondary.second,
        secondaryDark = secondary.third,
        stitchColor = stitchColor,
        edgeHighlight = edgeHighlight,
        shadowColor = Color(0xFF020611),
        isSplit = isSplit,
        isBlackBelt = isDanBlack,
        danBars = danBars,
        tipStripeColor = tipStripeColor,
        rankLabel = belt.ifBlank { "White Belt" }
    )
}

/**
 * Scalable authentic Taekwondo belt vector illustration rendered cleanly on Compose Canvas
 * with a transparent background. Features:
 * - Symmetrical wrapped waist straps with inner back-wrap depth
 * - Naturally angled draping hanging belt ends with tailored beveled tips
 * - Realistic central flat-wrapped martial arts knot with overlapping folds & creases
 * - Subtle woven cotton crosshatch texture & parallel stitched seams
 * - Soft ambient occlusion drop shadows & directional fabric highlights
 * - Full support for solid belts, split/poom belts, tip stripes, and gold embroidered Dan bars
 */
@Composable
fun RealisticTaekwondoBeltIllustration(
    belt: String,
    modifier: Modifier = Modifier
) {
    val palette = remember(belt) { resolveTaekwondoBeltPalette(belt) }

    Canvas(
        modifier = modifier
            .aspectRatio(2.65f)
            .semantics {
                contentDescription = "${palette.rankLabel} Taekwondo belt illustration"
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val knotCenterY = h * 0.33f
        val strapH = h * 0.21f
        val tailW = w * 0.094f
        val knotW = w * 0.148f
        val knotH = h * 0.295f

        val strokeThin = (w * 0.0028f).coerceAtLeast(0.8f)
        val stitchStroke = (w * 0.0024f).coerceAtLeast(0.7f)
        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf((w * 0.011f).coerceAtLeast(3f), (w * 0.0075f).coerceAtLeast(2f)),
            phase = 0f
        )

        // 1. Soft floor / card ambient drop shadow beneath the entire belt assembly
        drawBeltAmbientShadow(cx, knotCenterY, w, h, strapH, tailW, palette.shadowColor)

        // 2. Inner/back waist wrap layer (peeks delicately behind front straps for 3D double-wrap realism)
        drawBackWrapLayer(cx, knotCenterY, w, strapH, palette, strokeThin)

        // 3. Left & Right symmetrical front belt wraps tapering smoothly into the knot
        drawWaistWrapHalf(
            isLeft = true,
            cx = cx,
            cy = knotCenterY,
            w = w,
            strapH = strapH,
            palette = palette,
            strokeThin = strokeThin,
            stitchStroke = stitchStroke,
            dashEffect = dashEffect
        )
        drawWaistWrapHalf(
            isLeft = false,
            cx = cx,
            cy = knotCenterY,
            w = w,
            strapH = strapH,
            palette = palette,
            strokeThin = strokeThin,
            stitchStroke = stitchStroke,
            dashEffect = dashEffect
        )

        // 4. Right hanging belt tail (rendered slightly behind the left edge near the knot for natural overlap)
        drawHangingTail(
            isLeft = false,
            cx = cx,
            knotCenterY = knotCenterY,
            w = w,
            h = h,
            tailW = tailW,
            palette = palette,
            strokeThin = strokeThin,
            stitchStroke = stitchStroke,
            dashEffect = dashEffect
        )

        // 5. Left hanging belt tail (slightly warmer front highlight, subtle organic asymmetry)
        drawHangingTail(
            isLeft = true,
            cx = cx,
            knotCenterY = knotCenterY,
            w = w,
            h = h,
            tailW = tailW,
            palette = palette,
            strokeThin = strokeThin,
            stitchStroke = stitchStroke,
            dashEffect = dashEffect
        )

        // 6. Central Taekwondo square/pillow knot with realistic shadow, overlapping folds & stitching
        drawCentralBeltKnot(
            cx = cx,
            cy = knotCenterY,
            knotW = knotW,
            knotH = knotH,
            palette = palette,
            strokeThin = strokeThin,
            stitchStroke = stitchStroke,
            dashEffect = dashEffect
        )
    }
}

private fun DrawScope.drawBeltAmbientShadow(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    strapH: Float,
    tailW: Float,
    shadowColor: Color
) {
    // Wrap shadow
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(shadowColor.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(cx, cy + strapH * 0.72f),
            radius = w * 0.46f
        ),
        topLeft = Offset(w * 0.04f, cy - strapH * 0.1f),
        size = Size(w * 0.92f, strapH * 1.65f)
    )
    // Tail shadows
    val leftTailShadow = Path().apply {
        moveTo(cx - tailW * 0.45f, cy + h * 0.1f)
        lineTo(w * 0.25f, h * 0.94f)
        lineTo(w * 0.35f, h * 0.97f)
        lineTo(cx + tailW * 0.1f, cy + h * 0.16f)
        close()
    }
    val rightTailShadow = Path().apply {
        moveTo(cx + tailW * 0.45f, cy + h * 0.1f)
        lineTo(w * 0.75f, h * 0.95f)
        lineTo(w * 0.65f, h * 0.98f)
        lineTo(cx - tailW * 0.1f, cy + h * 0.16f)
        close()
    }
    drawPath(leftTailShadow, shadowColor.copy(alpha = 0.26f))
    drawPath(rightTailShadow, shadowColor.copy(alpha = 0.26f))
}

private fun DrawScope.drawBackWrapLayer(
    cx: Float,
    cy: Float,
    w: Float,
    strapH: Float,
    palette: TaekwondoBeltPalette,
    strokeThin: Float
) {
    val backPath = Path().apply {
        moveTo(w * 0.055f, cy - strapH * 0.38f)
        quadraticTo(cx, cy - strapH * 0.88f, w * 0.945f, cy - strapH * 0.38f)
        lineTo(w * 0.935f, cy + strapH * 0.22f)
        quadraticTo(cx, cy - strapH * 0.12f, w * 0.065f, cy + strapH * 0.22f)
        close()
    }
    drawPath(
        path = backPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.primaryDark.copy(alpha = 0.95f),
                palette.primaryBase.copy(alpha = 0.9f),
                palette.primaryDark
            ),
            startY = cy - strapH * 0.8f,
            endY = cy + strapH * 0.2f
        )
    )
    drawPath(
        path = backPath,
        color = palette.shadowColor.copy(alpha = 0.22f),
        style = Stroke(width = strokeThin)
    )
}

private fun DrawScope.drawWaistWrapHalf(
    isLeft: Boolean,
    cx: Float,
    cy: Float,
    w: Float,
    strapH: Float,
    palette: TaekwondoBeltPalette,
    strokeThin: Float,
    stitchStroke: Float,
    dashEffect: PathEffect
) {
    val sign = if (isLeft) -1f else 1f
    val outerX = cx + sign * (w * 0.455f)
    val outerCurveX = cx + sign * (w * 0.482f)
    val midX = cx + sign * (w * 0.25f)
    val innerX = cx + sign * (w * 0.045f)

    val topOuterY = cy - strapH * 0.34f
    val botOuterY = cy + strapH * 0.46f
    val topInnerY = cy - strapH * 0.56f
    val botInnerY = cy + strapH * 0.38f

    val path = Path().apply {
        moveTo(innerX, topInnerY)
        cubicTo(
            cx + sign * (w * 0.16f), cy - strapH * 0.62f,
            midX + sign * (w * 0.08f), cy - strapH * 0.56f,
            outerX, topOuterY
        )
        // Soft rounded outer fold wrap edge
        cubicTo(
            outerCurveX, topOuterY + strapH * 0.12f,
            outerCurveX, botOuterY - strapH * 0.10f,
            outerX, botOuterY
        )
        cubicTo(
            midX + sign * (w * 0.08f), cy + strapH * 0.32f,
            cx + sign * (w * 0.16f), cy + strapH * 0.32f,
            innerX, botInnerY
        )
        close()
    }

    val topGrad = Brush.verticalGradient(
        colors = listOf(
            palette.primaryLight,
            palette.primaryBase,
            palette.primaryDark
        ),
        startY = cy - strapH * 0.62f,
        endY = cy + strapH * 0.48f
    )
    drawPath(path = path, brush = topGrad)

    // Split/Poom lower fabric half + subtle woven crosshatch texture clipped cleanly inside the strap
    clipPath(path) {
        if (palette.isSplit) {
            val splitPath = Path().apply {
                moveTo(innerX, cy - strapH * 0.08f)
                cubicTo(
                    cx + sign * (w * 0.16f), cy - strapH * 0.14f,
                    midX + sign * (w * 0.08f), cy - strapH * 0.12f,
                    outerCurveX, cy + strapH * 0.05f
                )
                lineTo(outerCurveX, botOuterY + strapH * 0.25f)
                lineTo(innerX, botInnerY + strapH * 0.25f)
                close()
            }
            drawPath(
                path = splitPath,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.secondaryLight, palette.secondaryBase, palette.secondaryDark),
                    startY = cy - strapH * 0.14f,
                    endY = cy + strapH * 0.55f
                )
            )
            // Center split seam
            val seamLine = Path().apply {
                moveTo(innerX, cy - strapH * 0.08f)
                cubicTo(
                    cx + sign * (w * 0.16f), cy - strapH * 0.14f,
                    midX + sign * (w * 0.08f), cy - strapH * 0.12f,
                    outerCurveX, cy + strapH * 0.05f
                )
            }
            drawPath(seamLine, palette.shadowColor.copy(alpha = 0.28f), style = Stroke(width = strokeThin))
        }

        // Subtle cotton fabric diagonal weave lines
        drawFabricWeaveTexture(
            left = minOf(innerX, outerCurveX),
            top = cy - strapH * 0.7f,
            right = maxOf(innerX, outerCurveX),
            bottom = cy + strapH * 0.6f,
            spacing = (w * 0.014f).coerceAtLeast(5f),
            tint = if (palette.isBlackBelt) PureWhite.copy(alpha = 0.045f) else palette.shadowColor.copy(alpha = 0.04f)
        )

        // Outer curve bend shading for genuine wrapped thickness
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (isLeft) {
                    listOf(palette.shadowColor.copy(alpha = 0.30f), Color.Transparent)
                } else {
                    listOf(Color.Transparent, palette.shadowColor.copy(alpha = 0.30f))
                },
                startX = if (isLeft) outerCurveX else midX + sign * (w * 0.06f),
                endX = if (isLeft) midX + sign * (w * 0.06f) else outerCurveX
            ),
            topLeft = Offset(minOf(innerX, outerCurveX), cy - strapH),
            size = Size(kotlin.math.abs(outerCurveX - innerX), strapH * 2.2f)
        )

        // Soft cast shadow immediately beside the central knot
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (isLeft) {
                    listOf(Color.Transparent, palette.shadowColor.copy(alpha = 0.34f))
                } else {
                    listOf(palette.shadowColor.copy(alpha = 0.34f), Color.Transparent)
                },
                startX = if (isLeft) cx - w * 0.14f else innerX,
                endX = if (isLeft) innerX else cx + w * 0.14f
            ),
            topLeft = Offset(cx + if (isLeft) -w * 0.14f else 0f, cy - strapH),
            size = Size(w * 0.14f, strapH * 2.2f)
        )

        // 4 authentic parallel martial-arts stitch rows curving along the strap
        val rowOffsets = floatArrayOf(-0.32f, -0.10f, 0.12f, 0.32f)
        for (factor in rowOffsets) {
            val stitchPath = Path().apply {
                moveTo(innerX, cy + strapH * (factor - 0.10f))
                cubicTo(
                    cx + sign * (w * 0.16f), cy + strapH * (factor - 0.14f),
                    midX + sign * (w * 0.08f), cy + strapH * (factor - 0.12f),
                    outerCurveX - sign * (w * 0.008f), cy + strapH * (factor + 0.05f)
                )
            }
            drawPath(
                path = stitchPath,
                color = palette.stitchColor,
                style = Stroke(width = stitchStroke, pathEffect = dashEffect, cap = StrokeCap.Round)
            )
        }
    }

    // Fine outer edge contour & specular rim
    drawPath(path = path, color = palette.shadowColor.copy(alpha = 0.34f), style = Stroke(width = strokeThin))
    val topHighlight = Path().apply {
        moveTo(innerX, topInnerY + strokeThin * 0.9f)
        cubicTo(
            cx + sign * (w * 0.16f), cy - strapH * 0.62f + strokeThin,
            midX + sign * (w * 0.08f), cy - strapH * 0.56f + strokeThin,
            outerX - sign * (w * 0.006f), topOuterY + strokeThin
        )
    }
    drawPath(topHighlight, palette.edgeHighlight, style = Stroke(width = strokeThin, cap = StrokeCap.Round))
}

private fun DrawScope.drawHangingTail(
    isLeft: Boolean,
    cx: Float,
    knotCenterY: Float,
    w: Float,
    h: Float,
    tailW: Float,
    palette: TaekwondoBeltPalette,
    strokeThin: Float,
    stitchStroke: Float,
    dashEffect: PathEffect
) {
    val sign = if (isLeft) -1f else 1f
    val rootInnerX = cx + sign * (w * 0.005f)
    val rootOuterX = cx + sign * (w * 0.068f)
    val rootY = knotCenterY + h * 0.045f

    // Slight organic length variance (authentic tied belt never hangs mathematically frozen)
    val tipBottomY = if (isLeft) h * 0.90f else h * 0.92f
    val tipOuterX = cx + sign * (if (isLeft) w * 0.252f else w * 0.264f)
    val tipInnerX = tipOuterX - sign * tailW
    val tipOuterY = tipBottomY - h * 0.062f

    // Graceful heavy-fabric drape curves
    val outerCurveC1 = Offset(cx + sign * w * 0.115f, knotCenterY + h * 0.24f)
    val outerCurveC2 = Offset(cx + sign * w * 0.195f, h * 0.56f)
    val innerCurveC1 = Offset(cx + sign * w * 0.042f, knotCenterY + h * 0.26f)
    val innerCurveC2 = Offset(cx + sign * w * 0.102f, h * 0.58f)

    val tailPath = Path().apply {
        moveTo(rootInnerX, rootY)
        lineTo(rootOuterX, rootY - h * 0.02f)
        cubicTo(
            outerCurveC1.x, outerCurveC1.y,
            outerCurveC2.x, outerCurveC2.y,
            tipOuterX, tipOuterY
        )
        // Tailored belt end straight cut angled cleanly perpendicular to drape
        lineTo(tipInnerX, tipBottomY)
        cubicTo(
            innerCurveC2.x, innerCurveC2.y,
            innerCurveC1.x, innerCurveC1.y,
            rootInnerX, rootY
        )
        close()
    }

    val startGradX = minOf(rootInnerX, tipOuterX)
    val endGradX = maxOf(rootInnerX, tipOuterX)
    drawPath(
        path = tailPath,
        brush = Brush.linearGradient(
            colors = if (isLeft) {
                listOf(palette.primaryLight, palette.primaryBase, palette.primaryDark)
            } else {
                listOf(palette.primaryDark, palette.primaryBase, palette.primaryLight)
            },
            start = Offset(startGradX, rootY),
            end = Offset(endGradX, tipBottomY)
        )
    )

    clipPath(tailPath) {
        // Split / Poom half length along tail
        if (palette.isSplit) {
            val midRootX = (rootInnerX + rootOuterX) * 0.5f
            val midTipX = (tipInnerX + tipOuterX) * 0.5f
            val midTipY = (tipOuterY + tipBottomY) * 0.5f
            val splitHalf = Path().apply {
                moveTo(midRootX, rootY - h * 0.02f)
                lineTo(rootOuterX, rootY - h * 0.02f)
                cubicTo(
                    outerCurveC1.x, outerCurveC1.y,
                    outerCurveC2.x, outerCurveC2.y,
                    tipOuterX, tipOuterY
                )
                lineTo(midTipX, midTipY)
                cubicTo(
                    (innerCurveC2.x + outerCurveC2.x) * 0.5f, (innerCurveC2.y + outerCurveC2.y) * 0.5f,
                    (innerCurveC1.x + outerCurveC1.x) * 0.5f, (innerCurveC1.y + outerCurveC1.y) * 0.5f,
                    midRootX, rootY - h * 0.02f
                )
                close()
            }
            drawPath(
                path = splitHalf,
                brush = Brush.linearGradient(
                    colors = listOf(palette.secondaryLight, palette.secondaryBase, palette.secondaryDark),
                    start = Offset(midRootX, rootY),
                    end = Offset(tipOuterX, tipBottomY)
                )
            )
            // Center seam line
            val splitSeam = Path().apply {
                moveTo(midRootX, rootY - h * 0.02f)
                cubicTo(
                    (innerCurveC1.x + outerCurveC1.x) * 0.5f, (innerCurveC1.y + outerCurveC1.y) * 0.5f,
                    (innerCurveC2.x + outerCurveC2.x) * 0.5f, (innerCurveC2.y + outerCurveC2.y) * 0.5f,
                    midTipX, midTipY
                )
            }
            drawPath(splitSeam, palette.shadowColor.copy(alpha = 0.25f), style = Stroke(width = strokeThin))
        }

        // Woven fabric crosshatch texture
        drawFabricWeaveTexture(
            left = minOf(rootInnerX, tipOuterX) - 6f,
            top = rootY,
            right = maxOf(rootInnerX, tipOuterX) + 6f,
            bottom = tipBottomY + 4f,
            spacing = (w * 0.013f).coerceAtLeast(5f),
            tint = if (palette.isBlackBelt) PureWhite.copy(alpha = 0.045f) else palette.shadowColor.copy(alpha = 0.045f)
        )

        // Subtle longitudinal center crease / fold shading for authentic heavy dobok belt feel
        val crease = Path().apply {
            val midRootX = (rootInnerX + rootOuterX) * 0.5f
            val midTipX = (tipInnerX + tipOuterX) * 0.5f
            val midTipY = (tipOuterY + tipBottomY) * 0.5f
            moveTo(midRootX, rootY)
            cubicTo(
                (innerCurveC1.x + outerCurveC1.x) * 0.5f, (innerCurveC1.y + outerCurveC1.y) * 0.5f,
                (innerCurveC2.x + outerCurveC2.x) * 0.5f, (innerCurveC2.y + outerCurveC2.y) * 0.5f,
                midTipX, midTipY
            )
        }
        drawPath(
            path = crease,
            color = if (palette.isBlackBelt) PureWhite.copy(alpha = 0.07f) else palette.primaryLight.copy(alpha = 0.35f),
            style = Stroke(width = tailW * 0.22f, cap = StrokeCap.Round)
        )

        // Authentic 4 parallel stitching lines running down the entire hanging belt tail
        val tailFractions = floatArrayOf(0.14f, 0.38f, 0.62f, 0.86f)
        for (t in tailFractions) {
            val sX = rootInnerX + (rootOuterX - rootInnerX) * t
            val sY = rootY + ((rootY - h * 0.02f) - rootY) * t
            val c1x = innerCurveC1.x + (outerCurveC1.x - innerCurveC1.x) * t
            val c1y = innerCurveC1.y + (outerCurveC1.y - innerCurveC1.y) * t
            val c2x = innerCurveC2.x + (outerCurveC2.x - innerCurveC2.x) * t
            val c2y = innerCurveC2.y + (outerCurveC2.y - innerCurveC2.y) * t
            val eX = tipInnerX + (tipOuterX - tipInnerX) * t
            val eY = tipBottomY + (tipOuterY - tipBottomY) * t
            val stitch = Path().apply {
                moveTo(sX, sY)
                cubicTo(c1x, c1y, c2x, c2y, eX, eY - h * 0.015f)
            }
            drawPath(
                path = stitch,
                color = palette.stitchColor,
                style = Stroke(width = stitchStroke, pathEffect = dashEffect, cap = StrokeCap.Round)
            )
        }

        // Tailored tip stripe for intermediate/striped belts or Gold Dan Bars for Black Belts on the right tail
        if (!isLeft && palette.danBars > 0) {
            val barCount = palette.danBars.coerceAtMost(5)
            val tipDx = tipOuterX - tipInnerX
            val tipDy = tipOuterY - tipBottomY
            val normLen = kotlin.math.hypot(tipDx.toDouble(), tipDy.toDouble()).toFloat().coerceAtLeast(1f)
            // Unit vector pointing back up the tail perpendicular to the cut tip
            val ux = (if (tipDy < 0f) tipDy else -tipDy) / normLen
            val uy = -kotlin.math.abs(tipDx) / normLen
            val barThickness = (h * 0.032f).coerceAtLeast(3.5f)
            val barGap = (h * 0.026f).coerceAtLeast(2.5f)
            val startOffset = h * 0.07f

            for (i in 0 until barCount) {
                val dist = startOffset + i * (barThickness + barGap)
                val p1 = Offset(tipInnerX + ux * dist, tipBottomY + uy * dist)
                val p2 = Offset(tipOuterX + ux * dist, tipOuterY + uy * dist)
                val p3 = Offset(tipOuterX + ux * (dist + barThickness), tipOuterY + uy * (dist + barThickness))
                val p4 = Offset(tipInnerX + ux * (dist + barThickness), tipBottomY + uy * (dist + barThickness))
                val barPath = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    close()
                }
                drawPath(
                    path = barPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFB8860B), GoldBright, Color(0xFFD4AF37)),
                        start = p1,
                        end = p2
                    )
                )
            }
        } else if (!isLeft && palette.tipStripeColor != null) {
            val tipDx = tipOuterX - tipInnerX
            val tipDy = tipOuterY - tipBottomY
            val normLen = kotlin.math.hypot(tipDx.toDouble(), tipDy.toDouble()).toFloat().coerceAtLeast(1f)
            val ux = (if (tipDy < 0f) tipDy else -tipDy) / normLen
            val uy = -kotlin.math.abs(tipDx) / normLen
            val d1 = h * 0.055f
            val d2 = d1 + h * 0.09f
            val stripePath = Path().apply {
                moveTo(tipInnerX + ux * d1, tipBottomY + uy * d1)
                lineTo(tipOuterX + ux * d1, tipOuterY + uy * d1)
                lineTo(tipOuterX + ux * d2, tipOuterY + uy * d2)
                lineTo(tipInnerX + ux * d2, tipBottomY + uy * d2)
                close()
            }
            drawPath(stripePath, palette.tipStripeColor)
        }

        // Ambient occlusion shadow immediately underneath the central knot
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.shadowColor.copy(alpha = 0.56f), Color.Transparent),
                startY = rootY - h * 0.04f,
                endY = rootY + h * 0.22f
            ),
            topLeft = Offset(minOf(rootInnerX, tipOuterX) - 10f, rootY - h * 0.04f),
            size = Size(w * 0.35f, h * 0.28f)
        )
    }

    // Crisp outer tail outline & subtle lit edge highlight
    drawPath(tailPath, palette.shadowColor.copy(alpha = 0.36f), style = Stroke(width = strokeThin, join = StrokeJoin.Round))
    val litEdge = Path().apply {
        moveTo(if (isLeft) rootInnerX else rootOuterX, if (isLeft) rootY else rootY - h * 0.02f)
        if (isLeft) {
            cubicTo(innerCurveC1.x, innerCurveC1.y, innerCurveC2.x, innerCurveC2.y, tipInnerX, tipBottomY)
        } else {
            cubicTo(outerCurveC1.x, outerCurveC1.y, outerCurveC2.x, outerCurveC2.y, tipOuterX, tipOuterY)
        }
    }
    drawPath(litEdge, palette.edgeHighlight, style = Stroke(width = strokeThin, cap = StrokeCap.Round))
}

private fun DrawScope.drawCentralBeltKnot(
    cx: Float,
    cy: Float,
    knotW: Float,
    knotH: Float,
    palette: TaekwondoBeltPalette,
    strokeThin: Float,
    stitchStroke: Float,
    dashEffect: PathEffect
) {
    // 1. Soft shadow halo anchoring knot firmly over wraps and tail roots
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.shadowColor.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy + knotH * 0.16f),
            radius = knotW * 0.72f
        ),
        topLeft = Offset(cx - knotW * 0.75f, cy - knotH * 0.58f),
        size = Size(knotW * 1.5f, knotH * 1.45f)
    )

    // 2. Sculpted trapezoidal-pillow knot silhouette (authentic wide-top flat martial arts knot)
    val knotPath = Path().apply {
        moveTo(cx - knotW * 0.42f, cy - knotH * 0.48f)
        cubicTo(
            cx - knotW * 0.15f, cy - knotH * 0.56f,
            cx + knotW * 0.15f, cy - knotH * 0.56f,
            cx + knotW * 0.42f, cy - knotH * 0.48f
        )
        cubicTo(
            cx + knotW * 0.54f, cy - knotH * 0.16f,
            cx + knotW * 0.52f, cy + knotH * 0.24f,
            cx + knotW * 0.36f, cy + knotH * 0.46f
        )
        cubicTo(
            cx + knotW * 0.12f, cy + knotH * 0.56f,
            cx - knotW * 0.12f, cy + knotH * 0.56f,
            cx - knotW * 0.36f, cy + knotH * 0.46f
        )
        cubicTo(
            cx - knotW * 0.52f, cy + knotH * 0.24f,
            cx - knotW * 0.54f, cy - knotH * 0.16f,
            cx - knotW * 0.42f, cy - knotH * 0.48f
        )
        close()
    }

    drawPath(
        path = knotPath,
        brush = Brush.linearGradient(
            colors = listOf(palette.primaryLight, palette.primaryBase, palette.primaryDark),
            start = Offset(cx - knotW * 0.45f, cy - knotH * 0.5f),
            end = Offset(cx + knotW * 0.45f, cy + knotH * 0.5f)
        )
    )

    clipPath(knotPath) {
        // Split / Poom diagonal band across the knot face
        if (palette.isSplit) {
            val splitBand = Path().apply {
                moveTo(cx - knotW * 0.6f, cy + knotH * 0.04f)
                lineTo(cx + knotW * 0.6f, cy - knotH * 0.14f)
                lineTo(cx + knotW * 0.6f, cy + knotH * 0.6f)
                lineTo(cx - knotW * 0.6f, cy + knotH * 0.6f)
                close()
            }
            drawPath(
                path = splitBand,
                brush = Brush.linearGradient(
                    colors = listOf(palette.secondaryLight, palette.secondaryBase, palette.secondaryDark),
                    start = Offset(cx - knotW * 0.4f, cy),
                    end = Offset(cx + knotW * 0.4f, cy + knotH * 0.5f)
                )
            )
        }

        // Woven texture clipped cleanly inside the knot
        drawFabricWeaveTexture(
            left = cx - knotW * 0.6f,
            top = cy - knotH * 0.6f,
            right = cx + knotW * 0.6f,
            bottom = cy + knotH * 0.6f,
            spacing = (knotW * 0.09f).coerceAtLeast(4f),
            tint = if (palette.isBlackBelt) PureWhite.copy(alpha = 0.055f) else palette.shadowColor.copy(alpha = 0.05f)
        )

        // Authentic overlapping diagonal tuck fold shadow inside knot
        val foldPath = Path().apply {
            moveTo(cx - knotW * 0.52f, cy + knotH * 0.12f)
            cubicTo(
                cx - knotW * 0.10f, cy + knotH * 0.02f,
                cx + knotW * 0.16f, cy - knotH * 0.14f,
                cx + knotW * 0.48f, cy - knotH * 0.34f
            )
        }
        drawPath(
            path = foldPath,
            color = palette.shadowColor.copy(alpha = 0.38f),
            style = Stroke(width = strokeThin * 2.2f, cap = StrokeCap.Round)
        )
        drawPath(
            path = foldPath,
            color = palette.edgeHighlight.copy(alpha = 0.55f),
            style = Stroke(width = strokeThin * 0.9f, cap = StrokeCap.Round)
        )

        // Curved horizontal knot stitch lines
        val rows = floatArrayOf(-0.26f, -0.02f, 0.22f)
        for (r in rows) {
            val sPath = Path().apply {
                moveTo(cx - knotW * 0.46f, cy + knotH * (r + 0.08f))
                quadraticTo(cx, cy + knotH * (r - 0.10f), cx + knotW * 0.46f, cy + knotH * (r - 0.06f))
            }
            drawPath(
                path = sPath,
                color = palette.stitchColor,
                style = Stroke(width = stitchStroke, pathEffect = dashEffect, cap = StrokeCap.Round)
            )
        }

        // Subtle curved top-left specular cushion highlight
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = if (palette.isBlackBelt) 0.15f else 0.24f), Color.Transparent),
                center = Offset(cx - knotW * 0.18f, cy - knotH * 0.22f),
                radius = knotW * 0.42f
            ),
            topLeft = Offset(cx - knotW * 0.55f, cy - knotH * 0.55f),
            size = Size(knotW * 0.85f, knotH * 0.65f)
        )
    }

    // Crisp outer knot outline & upper specular edge
    drawPath(knotPath, palette.shadowColor.copy(alpha = 0.42f), style = Stroke(width = strokeThin * 1.15f))
    val knotRim = Path().apply {
        moveTo(cx - knotW * 0.38f, cy - knotH * 0.44f)
        quadraticTo(cx, cy - knotH * 0.52f, cx + knotW * 0.38f, cy - knotH * 0.44f)
    }
    drawPath(knotRim, palette.edgeHighlight, style = Stroke(width = strokeThin, cap = StrokeCap.Round))
}

private fun DrawScope.drawFabricWeaveTexture(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    spacing: Float,
    tint: Color
) {
    val span = (bottom - top).coerceAtLeast(1f)
    var x = left - span
    while (x <= right + span) {
        drawLine(
            color = tint,
            start = Offset(x, top),
            end = Offset(x + span * 0.65f, bottom),
            strokeWidth = 0.8f
        )
        x += spacing
    }
}

/**
 * Compact crisp Taekwondo mini-belt graphic for lists, chips, and badges.
 * Features realistic knot silhouette, subtle stitching, split dual-colors, and gold Dan bars.
 */
@Composable
fun TaekwondoBeltMiniGraphic(
    belt: String,
    modifier: Modifier = Modifier
) {
    val palette = remember(belt) { resolveTaekwondoBeltPalette(belt) }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val corner = CornerRadius(h * 0.28f, h * 0.28f)

        // Top & bottom halves (supports split / poom belts)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(palette.primaryLight, palette.primaryBase, palette.primaryDark)),
            topLeft = Offset.Zero,
            size = Size(w, if (palette.isSplit) h * 0.54f else h),
            cornerRadius = corner
        )
        if (palette.isSplit) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(palette.secondaryLight, palette.secondaryBase, palette.secondaryDark)),
                topLeft = Offset(0f, h * 0.46f),
                size = Size(w, h * 0.54f),
                cornerRadius = corner
            )
        }
        // Subtle stitched lines
        drawLine(palette.stitchColor, Offset(3f, h * 0.24f), Offset(w - 3f, h * 0.24f), strokeWidth = 0.8f)
        drawLine(palette.stitchColor, Offset(3f, h * 0.76f), Offset(w - 3f, h * 0.76f), strokeWidth = 0.8f)

        // Sculpted center knot
        val knotW = (h * 1.18f).coerceAtMost(w * 0.28f)
        val knotLeft = cx - knotW * 0.5f
        drawRoundRect(
            color = palette.shadowColor.copy(alpha = 0.28f),
            topLeft = Offset(knotLeft - 1.2f, 0f),
            size = Size(knotW + 2.4f, h),
            cornerRadius = CornerRadius(h * 0.26f, h * 0.26f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(palette.primaryLight, palette.primaryBase, palette.primaryDark),
                start = Offset(knotLeft, 0f),
                end = Offset(knotLeft + knotW, h)
            ),
            topLeft = Offset(knotLeft, 0f),
            size = Size(knotW, h),
            cornerRadius = CornerRadius(h * 0.24f, h * 0.24f)
        )
        // Diagonal fold hint inside mini knot
        drawLine(
            color = palette.shadowColor.copy(alpha = 0.26f),
            start = Offset(knotLeft + 1.5f, cy + h * 0.14f),
            end = Offset(knotLeft + knotW - 1.5f, cy - h * 0.18f),
            strokeWidth = 0.9f
        )

        // Gold Dan stripes on Black Belts
        if (palette.danBars > 0 && w > 28.dp.toPx()) {
            val barW = (w * 0.055f).coerceIn(2.dp.toPx(), 4.dp.toPx())
            val gap = (w * 0.04f).coerceIn(1.5.dp.toPx(), 3.dp.toPx())
            for (i in 0 until palette.danBars.coerceAtMost(5)) {
                val x = w - (w * 0.11f) - i * (barW + gap)
                drawRect(
                    color = GoldBright,
                    topLeft = Offset(x, h * 0.12f),
                    size = Size(barW, h * 0.76f)
                )
            }
        }
        // Subtle outline so White Belts pop cleanly on light or dark backgrounds
        drawRoundRect(
            color = palette.edgeHighlight.copy(alpha = 0.45f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(w - 1f, h - 1f),
            cornerRadius = corner,
            style = Stroke(width = 0.9f)
        )
    }
}

/**
 * Low-opacity vector Taekwondo high-kick athlete silhouette rendered cleanly on Canvas
 * as a refined sports achievement card watermark.
 */
@Composable
private fun TaekwondoKickerWatermark(
    modifier: Modifier = Modifier,
    color: Color = PureWhite.copy(alpha = 0.055f)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Head tilted dynamically into side-kick counterbalance
        drawCircle(
            color = color,
            radius = h * 0.095f,
            center = Offset(w * 0.42f, h * 0.24f)
        )

        // Dynamic martial artist body silhouette (leaning torso, extended high kick, pivot leg, guard arms, belt tail)
        val figure = Path().apply {
            // Neck -> rear shoulder -> leaning back guard arm
            moveTo(w * 0.42f, h * 0.34f)
            lineTo(w * 0.31f, h * 0.40f)
            cubicTo(w * 0.22f, h * 0.44f, w * 0.18f, h * 0.50f, w * 0.14f, h * 0.56f)
            lineTo(w * 0.19f, h * 0.59f)
            cubicTo(w * 0.24f, h * 0.54f, w * 0.28f, h * 0.49f, w * 0.34f, h * 0.47f)

            // Torso side -> hip -> standing pivot leg
            lineTo(w * 0.40f, h * 0.62f)
            lineTo(w * 0.34f, h * 0.94f)
            lineTo(w * 0.41f, h * 0.95f)
            lineTo(w * 0.47f, h * 0.68f)

            // Extended high side-kick leg shooting cleanly upward right!
            lineTo(w * 0.72f, h * 0.44f)
            lineTo(w * 0.92f, h * 0.22f)
            // Flexed martial-arts foot blade
            lineTo(w * 0.96f, h * 0.18f)
            lineTo(w * 0.92f, h * 0.13f)
            lineTo(w * 0.86f, h * 0.18f)
            lineTo(w * 0.66f, h * 0.36f)
            lineTo(w * 0.52f, h * 0.49f)

            // Front chambered guard arm & dobok lapel returning to neck
            lineTo(w * 0.55f, h * 0.39f)
            lineTo(w * 0.63f, h * 0.44f)
            lineTo(w * 0.66f, h * 0.39f)
            lineTo(w * 0.53f, h * 0.31f)
            close()
        }
        drawPath(path = figure, color = color)

        // Flowing dynamic waist belt tail trailing opposite the kick
        val trailingBelt = Path().apply {
            moveTo(w * 0.38f, h * 0.58f)
            cubicTo(w * 0.27f, h * 0.63f, w * 0.18f, h * 0.67f, w * 0.08f, h * 0.66f)
            lineTo(w * 0.10f, h * 0.70f)
            cubicTo(w * 0.20f, h * 0.71f, w * 0.30f, h * 0.66f, w * 0.40f, h * 0.61f)
            close()
        }
        drawPath(path = trailingBelt, color = color.copy(alpha = color.alpha * 0.85f))
    }
}

/**
 * Premium navy-gradient sports achievement card showcasing a realistic Taekwondo belt illustration,
 * subtle kicking athlete watermark, smooth progress animations, and an automatic celebration pulse
 * whenever the student advances to a new belt rank.
 *
 * Displays only real, available academy data.
 */
@Composable
fun TaekwondoBeltAchievementCard(
    currentBelt: String,
    rankIndex: Int,
    totalRanks: Int,
    nextBelt: String? = null,
    lastPromotionDate: String = "",
    completedExamsCount: Int? = null,
    showViewJourneyAction: Boolean = true,
    compactHomeLayout: Boolean = false,
    onViewJourney: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalRanks.coerceAtLeast(1)
    val safeRank = (rankIndex + 1).coerceIn(1, safeTotal)
    val targetProgress = (safeRank.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val palette = remember(currentBelt) { resolveTaekwondoBeltPalette(currentBelt) }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "belt_progress_fraction"
    )

    // Subtle celebration pulse triggered cleanly on rank advancement (or initial reveal)
    var lastCelebratedRank by remember { mutableIntStateOf(safeRank) }
    val beltScale = remember { Animatable(0.95f) }
    val shimmerProgress = remember { Animatable(-0.5f) }
    val ringPulse = remember { Animatable(0f) }

    LaunchedEffect(currentBelt, safeRank) {
        val promoted = safeRank > lastCelebratedRank
        lastCelebratedRank = safeRank
        if (promoted) {
            launch {
                beltScale.snapTo(0.88f)
                beltScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow)
                )
            }
            launch {
                ringPulse.snapTo(0f)
                ringPulse.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            }
            launch {
                shimmerProgress.snapTo(-0.4f)
                shimmerProgress.animateTo(1.5f, tween(1100, easing = LinearEasing))
            }
        } else {
            launch {
                beltScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                shimmerProgress.snapTo(-0.4f)
                shimmerProgress.animateTo(1.5f, tween(950, easing = FastOutSlowInEasing))
            }
        }
    }

    val formattedPromotionDate = remember(lastPromotionDate) {
        formatAchievementDate(lastPromotionDate)
    }

    val shape = RoundedCornerShape(if (compactHomeLayout) 24.dp else 22.dp)
    val clickableModifier = if (onViewJourney != null) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                onClickLabel = "View belt journey",
                onClick = onViewJourney
            )
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = if (compactHomeLayout) 0.28f else 0.30f)),
        modifier = clickableModifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyElevated, NavySurface, NavyDeep),
                        start = Offset(0f, 0f),
                        end = Offset(700f, 900f)
                    )
                )
        ) {
            // Subtle ambient glow + celebration pulse + metallic shimmer sweep
            Canvas(modifier = Modifier.matchParentSize()) {
                val glowCenterY = if (compactHomeLayout) size.height * 0.44f else size.height * 0.38f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldPrimary.copy(alpha = if (compactHomeLayout) 0.12f else 0.11f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, glowCenterY),
                        radius = size.width * 0.56f
                    ),
                    radius = size.width * 0.56f,
                    center = Offset(size.width * 0.5f, glowCenterY)
                )

                val pulse = ringPulse.value
                if (pulse in 0.01f..0.99f) {
                    val alpha = (1f - pulse) * 0.35f
                    drawCircle(
                        color = GoldBright.copy(alpha = alpha),
                        radius = size.minDimension * (0.28f + pulse * 0.55f),
                        center = Offset(size.width * 0.5f, glowCenterY),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                val s = shimmerProgress.value
                if (s in -0.35f..1.45f) {
                    val sx = size.width * s
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                PureWhite.copy(alpha = 0.055f),
                                GoldBright.copy(alpha = 0.045f),
                                Color.Transparent
                            ),
                            start = Offset(sx - size.width * 0.22f, 0f),
                            end = Offset(sx + size.width * 0.22f, size.height)
                        ),
                        size = size
                    )
                }
            }

            // Ultra-low-opacity Taekwondo kicking athlete vector watermark
            TaekwondoKickerWatermark(
                color = PureWhite.copy(alpha = 0.05f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(
                        width = if (compactHomeLayout) 142.dp else 165.dp,
                        height = if (compactHomeLayout) 136.dp else 160.dp
                    )
                    .padding(end = 2.dp)
            )

            if (compactHomeLayout) {
                val pct = (animatedProgress * 100f).toInt().coerceIn(0, 100)
                val nextLabel = if (!nextBelt.isNullOrBlank()) "Next: $nextBelt" else "Highest academy rank"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = 15.dp,
                            bottom = if (showViewJourneyAction && onViewJourney != null) 4.dp else 15.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Eyebrow + single rank indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary)
                            )
                            Text(
                                text = "My belt",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp
                                ),
                                color = GoldBright
                            )
                        }
                        Text(
                            text = "Rank $safeRank / $safeTotal",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PureWhite.copy(alpha = 0.80f)
                        )
                    }

                    // Centered current belt name (shown once)
                    Text(
                        text = palette.rankLabel,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    // Centered realistic Taekwondo belt illustration
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RealisticTaekwondoBeltIllustration(
                            belt = currentBelt,
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .graphicsLayer {
                                    scaleX = beltScale.value
                                    scaleY = beltScale.value
                                }
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    // Overall belt journey label + percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belt journey",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = PureWhite.copy(alpha = 0.72f)
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = GoldBright
                        )
                    }

                    // Integrated horizontal segmented rank progress track
                    BeltSegmentedRankTrack(
                        currentRank = safeRank,
                        totalRanks = safeTotal
                    )

                    // Footer: next belt goal + compact View journey link (48.dp touch target)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = nextLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = PureWhite.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        if (showViewJourneyAction && onViewJourney != null) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onViewJourney)
                                    .padding(horizontal = 4.dp)
                                    .testTag("view_belt_journey_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "View journey",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldBright
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header row: eyebrow + crisp rank badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary)
                            )
                            Text(
                                text = "BELT ACHIEVEMENT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = GoldBright
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = "RANK $safeRank / $safeTotal",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = GoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Flagship realistic vector Taekwondo belt showcase stage
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RealisticTaekwondoBeltIllustration(
                            belt = currentBelt,
                            modifier = Modifier
                                .fillMaxWidth(0.94f)
                                .graphicsLayer {
                                    scaleX = beltScale.value
                                    scaleY = beltScale.value
                                }
                        )
                    }

                    // Current belt title + next belt + percentage ring readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = palette.rankLabel,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val nextLabel = if (!nextBelt.isNullOrBlank()) {
                                "Next: $nextBelt"
                            } else {
                                "Highest academy rank"
                            }
                            Text(
                                text = nextLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 4.5.dp.toPx()
                                drawArc(
                                    color = PureWhite.copy(alpha = 0.14f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(GoldPrimary, GoldBright, GoldPrimary)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${(animatedProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = GoldBright
                            )
                        }
                    }

                    // Integrated segmented track for visual consistency with Home
                    BeltSegmentedRankTrack(
                        currentRank = safeRank,
                        totalRanks = safeTotal
                    )

                    // Real available completed requirements metadata pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AchievementMetricChip(
                            icon = Icons.Default.EmojiEvents,
                            text = "$safeRank of $safeTotal ranks",
                            tint = GoldBright
                        )
                        if (completedExamsCount != null && completedExamsCount > 0) {
                            AchievementMetricChip(
                                icon = Icons.Default.School,
                                text = "$completedExamsCount exam${if (completedExamsCount == 1) "" else "s"} passed",
                                tint = PureWhite.copy(alpha = 0.9f)
                            )
                        } else if (formattedPromotionDate.isNotBlank()) {
                            AchievementMetricChip(
                                icon = Icons.Default.CheckCircle,
                                text = "Promoted $formattedPromotionDate",
                                tint = PureWhite.copy(alpha = 0.9f)
                            )
                        }
                    }

                    // Optional primary CTA to open full Belt Journey timeline
                    if (showViewJourneyAction && onViewJourney != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GoldPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onViewJourney)
                                .testTag("view_belt_journey_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "View Belt Journey",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = NavyDeep
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = NavyDeep,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeltSegmentedRankTrack(
    currentRank: Int,
    totalRanks: Int,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalRanks.coerceIn(1, 20)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..safeTotal) {
            val isAchieved = i < currentRank
            val isCurrent = i == currentRank
            val targetColor = when {
                isCurrent -> GoldBright
                isAchieved -> GoldPrimary.copy(alpha = 0.90f)
                else -> PureWhite.copy(alpha = 0.16f)
            }
            val barColor by androidx.compose.animation.animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                label = "belt_segment_$i"
            )
            Box(
                modifier = Modifier
                    .weight(if (isCurrent) 1.35f else 1f)
                    .height(if (isCurrent) 7.dp else 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun AchievementMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = PureWhite.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = PureWhite.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatAchievementDate(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    val prefix = clean.substringBefore('T').take(10)
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = parser.parse(prefix) ?: return@runCatching prefix
        SimpleDateFormat("MMM yyyy", Locale.US).format(parsed)
    }.getOrElse { prefix }
}
