package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.R
import com.example.core.i18n.AcademyLanguage
import com.example.ui.theme.CoachProfileDefaults
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MidnightMotion
import com.example.ui.theme.MidnightPalette
import com.example.ui.theme.MidnightSpacing
import com.example.ui.theme.NotoSansEthiopicFontFamily
import kotlin.math.cos
import kotlin.math.sin

enum class HeroPosterFit {
    FILL_WIDTH_TOP,
    FILL_CROP
}

/**
 * 6-layer cinematic poster backdrop used on Onboarding, Login, and Meet Your Coach:
 * 1) Base ink (#0B1220)
 * 2) Downsampled offline WebP photo (FillWidthTop padded by topOffset, or FillCrop)
 * 3) Bottom fade gradient starting strictly at [fadeStart] -> 100% of computed image height
 * 4) Top 96dp scrim (ink 70% -> 0%) for crisp light status-bar icons
 * 5) Optional top-right gold radial glow (8-14% alpha, disabled in reduced-effects mode)
 * 6) Foreground content slot (text stays below the fade, never over a face)
 */
@Composable
fun HeroPoster(
    @DrawableRes imageRes: Int,
    aspectRatio: Float,
    topOffset: Dp = 0.dp,
    fadeStart: Float = 0.65f,
    fit: HeroPosterFit = HeroPosterFit.FILL_WIDTH_TOP,
    alignment: Alignment = Alignment.TopCenter,
    glow: Boolean = false,
    reducedEffects: Boolean = false,
    parallaxOffsetPx: Float = 0f,
    imageContentDescription: String? = null,
    baseColor: Color = MidnightPalette.Dark.ink,
    goldGlowColor: Color = MidnightPalette.Dark.gold,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val painter = rememberAsyncImagePainter(
        model = remember(imageRes, context) {
            ImageRequest.Builder(context)
                .data(imageRes)
                .crossfade(!reducedEffects)
                .allowHardware(true)
                .build()
        }
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        val posterHeight = when (fit) {
            HeroPosterFit.FILL_WIDTH_TOP -> (maxWidth / aspectRatio.coerceAtLeast(0.4f))
            HeroPosterFit.FILL_CROP -> maxHeight
        }

        // Layer 2: Photo decoded off main thread via Coil
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topOffset)
                .height(posterHeight)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    if (!reducedEffects) {
                        translationY = parallaxOffsetPx * MidnightMotion.PARALLAX_FACTOR
                    }
                }
        ) {
            Image(
                painter = painter,
                contentDescription = imageContentDescription,
                contentScale = if (fit == HeroPosterFit.FILL_WIDTH_TOP) {
                    ContentScale.FillWidth
                } else {
                    ContentScale.Crop
                },
                alignment = alignment,
                modifier = Modifier.fillMaxSize()
            )

            // Layer 3: Exact bottom fade from fadeStart to 100% into ink
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            fadeStart.coerceIn(0.1f, 0.95f) to Color.Transparent,
                            1f to baseColor
                        )
                    )
            )
        }

        // Solid ink floor below image height when FillWidthTop is shorter than viewport
        if (fit == HeroPosterFit.FILL_WIDTH_TOP) {
            val totalImageBottom = topOffset + posterHeight
            if (totalImageBottom < maxHeight) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeight - totalImageBottom + 2.dp)
                        .align(Alignment.BottomCenter)
                        .background(baseColor)
                )
            }
        }

        // Layer 4: Top 96dp scrim (ink 70% -> 0%) for light status-bar icon legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            baseColor.copy(alpha = 0.72f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Layer 5: Optional top-right gold radial glow (continues photo light leak)
        if (glow && !reducedEffects) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    goldGlowColor.copy(alpha = 0.14f),
                                    goldGlowColor.copy(alpha = 0.04f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.96f, size.height * 0.02f),
                                radius = size.width * 0.65f
                            ),
                            center = Offset(size.width * 0.96f, size.height * 0.02f),
                            radius = size.width * 0.65f
                        )
                    }
            )
        }

        // Layer 6: Foreground content slot
        content()
    }
}

/**
 * Primary pill CTA with subtle soft gold halo (the ONLY glow allowed in Midnight Dojang).
 * Halo fades in once and is completely disabled when [reducedEffects] is true.
 */
@Composable
fun GlowButton(
    label: String,
    onClick: () -> Unit,
    palette: MidnightPalette = MidnightPalette.Dark,
    reducedEffects: Boolean = false,
    isLoading: Boolean = false,
    loadingLabel: String = "Signing in…",
    showArrow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haloAlpha = remember { Animatable(if (reducedEffects) 0f else 0f) }

    LaunchedEffect(reducedEffects, palette.isDark) {
        if (reducedEffects || !palette.isDark) {
            haloAlpha.snapTo(0f)
        } else {
            haloAlpha.animateTo(
                targetValue = 0.30f,
                animationSpec = tween(durationMillis = 360, easing = MidnightMotion.EmphasizedDecelerate)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (haloAlpha.value > 0f) {
                    val glowColor = palette.gold.copy(alpha = haloAlpha.value)
                    val spread = MidnightSpacing.ctaHaloBlur.toPx()
                    drawRoundRect(
                        color = glowColor.copy(alpha = haloAlpha.value * 0.45f),
                        topLeft = Offset(-spread * 0.35f, 4.dp.toPx()),
                        size = Size(size.width + spread * 0.7f, size.height + spread * 0.35f),
                        cornerRadius = CornerRadius(size.height, size.height)
                    )
                    drawRoundRect(
                        color = glowColor.copy(alpha = haloAlpha.value * 0.25f),
                        topLeft = Offset(-spread * 0.65f, 2.dp.toPx()),
                        size = Size(size.width + spread * 1.3f, size.height + spread * 0.8f),
                        cornerRadius = CornerRadius(size.height * 1.2f, size.height * 1.2f)
                    )
                }
            }
    ) {
        Button(
            onClick = onClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.gold,
                contentColor = palette.onGold,
                disabledContainerColor = palette.gold.copy(alpha = 0.7f),
                disabledContentColor = palette.onGold
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                disabledElevation = 0.dp
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MidnightSpacing.ctaHeight)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = palette.onGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = loadingLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        fadeIn(tween(if (reducedEffects) 0 else MidnightMotion.FAST_MS))
                            .togetherWith(fadeOut(tween(if (reducedEffects) 0 else 120)))
                    },
                    label = "glow_cta_label"
                ) { text ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showArrow) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vector octagonal Biruk Taekwondo crest with belt-knot mark and glowing gold underline
 * (reference: myRookie centered mark). Sharp at every DPI, zero shadows.
 */
@Composable
fun MidnightBrandLogo(
    size: Dp = 44.dp,
    drawProgress: Float = 1f,
    showGlowUnderline: Boolean = true,
    reducedEffects: Boolean = false,
    palette: MidnightPalette = MidnightPalette.Dark,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clearAndSetSemantics {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.46f

            val oct = buildMidnightOctagon(cx, cy, r)
            drawPath(
                path = oct,
                color = palette.textPrimary.copy(alpha = 0.08f)
            )
            drawPath(
                path = oct,
                color = palette.goldDeepDecorative.copy(alpha = (drawProgress * 1.1f).coerceIn(0.25f, 0.9f)),
                style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
            )

            // Stylized belt knot
            val unit = w * 0.23f
            val strokeW = w * 0.075f
            val band = Path().apply {
                moveTo(cx - unit * 1.1f, cy - unit * 0.18f)
                lineTo(cx + unit * 1.1f, cy - unit * 0.18f)
            }
            val tails = Path().apply {
                moveTo(cx - unit * 0.12f, cy - unit * 0.02f)
                quadraticTo(cx - unit * 0.52f, cy + unit * 0.52f, cx - unit * 0.85f, cy + unit * 0.95f)
                moveTo(cx + unit * 0.12f, cy - unit * 0.02f)
                quadraticTo(cx + unit * 0.52f, cy + unit * 0.52f, cx + unit * 0.85f, cy + unit * 0.95f)
            }
            drawMidnightTrimmedPath(band, palette.textPrimary, strokeW, drawProgress)
            drawMidnightTrimmedPath(tails, palette.textPrimary, strokeW * 0.92f, drawProgress)
            if (drawProgress > 0.45f) {
                val a = ((drawProgress - 0.45f) / 0.4f).coerceIn(0f, 1f)
                drawRoundRect(
                    color = palette.textPrimary.copy(alpha = a),
                    topLeft = Offset(cx - unit * 0.34f, cy - unit * 0.38f),
                    size = Size(unit * 0.68f, unit * 0.42f),
                    cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
                )
            }
        }

        if (showGlowUnderline) {
            Box(
                modifier = Modifier
                    .width(size * 0.56f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        if (reducedEffects) palette.gold
                        else palette.gold.copy(alpha = drawProgress.coerceIn(0.4f, 1f))
                    )
            )
        }
    }
}

private fun buildMidnightOctagon(cx: Float, cy: Float, radius: Float): Path {
    val path = Path()
    for (i in 0 until 8) {
        val angle = Math.toRadians((i * 45.0) - 22.5)
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawMidnightTrimmedPath(
    path: Path,
    color: Color,
    strokeWidth: Float,
    progress: Float
) {
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0f) return
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (p >= 0.999f) {
        drawPath(path = path, color = color, style = stroke)
        return
    }
    val measure = PathMeasure()
    measure.setPath(path, false)
    val dst = Path()
    measure.getSegment(0f, measure.length * p, dst, true)
    drawPath(path = dst, color = color, style = stroke)
}

/**
 * Shared compact Midnight language chip ("English ▾" / "አማርኛ ▾" / "Afaan Oromoo ▾").
 */
@Composable
fun MidnightLanguageChip(
    language: AcademyLanguage,
    palette: MidnightPalette = MidnightPalette.Dark,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labelFont = if (language == AcademyLanguage.AM) NotoSansEthiopicFontFamily else InterFontFamily
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = palette.chipContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = MidnightSpacing.minTouchTarget)
            .semantics {
                role = Role.Button
                contentDescription = "Language: ${language.nativeLabel}. Tap to change."
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = palette.chipContent.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = language.nativeLabel,
                color = palette.chipContent,
                fontFamily = labelFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.chipContent.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Shared Midnight Dojang M3 language modal sheet with native + English names.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MidnightLanguageSheet(
    selectedLanguage: AcademyLanguage,
    title: String,
    palette: MidnightPalette = MidnightPalette.Dark,
    onSelect: (AcademyLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = MidnightSpacing.sheetRadius,
            topEnd = MidnightSpacing.sheetRadius
        ),
        containerColor = palette.surface1,
        contentColor = palette.textPrimary,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.hairline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MidnightSpacing.lg)
                .padding(bottom = MidnightSpacing.lg)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = MidnightSpacing.md)
            )
            AcademyLanguage.values().forEachIndexed { index, option ->
                val isSelected = option == selectedLanguage
                val english = when (option) {
                    AcademyLanguage.EN -> "English"
                    AcademyLanguage.AM -> "Amharic"
                    AcademyLanguage.OM -> "Oromo"
                }
                val label = if (option == AcademyLanguage.EN) "English" else "${option.nativeLabel} · $english"
                val font = if (option == AcademyLanguage.AM) NotoSansEthiopicFontFamily else InterFontFamily

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MidnightSpacing.cardRadius))
                        .semantics {
                            selected = isSelected
                            role = Role.RadioButton
                        }
                        .clickable {
                            onSelect(option)
                            onDismiss()
                        },
                    color = if (isSelected) palette.surface2 else Color.Transparent,
                    shape = RoundedCornerShape(MidnightSpacing.cardRadius)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = MidnightSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            fontFamily = font,
                            fontSize = 16.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.gold,
                                unselectedColor = palette.textSecondary.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
                if (index < AcademyLanguage.values().lastIndex && !isSelected && AcademyLanguage.values()[index + 1] != selectedLanguage) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = MidnightSpacing.md),
                        color = palette.hairline
                    )
                }
            }
        }
    }
}

/**
 * Reusable "From your coach" card used on Student Home and Student Profile.
 * Uses the bundled 512px coach_avatar.webp crop and routes directly to Meet Your Coach.
 */
@Composable
fun CoachCard(
    onReadMore: () -> Unit,
    modifier: Modifier = Modifier,
    coachName: String = CoachProfileDefaults.COACH_NAME,
    message: String = CoachProfileDefaults.WELCOME_NOTE,
    palette: MidnightPalette = MidnightPalette.of(isDark = true)
) {
    val context = LocalContext.current
    val avatarPainter = rememberAsyncImagePainter(
        model = remember(context) {
            ImageRequest.Builder(context)
                .data(R.drawable.coach_avatar)
                .crossfade(true)
                .build()
        }
    )

    Surface(
        onClick = onReadMore,
        shape = RoundedCornerShape(MidnightSpacing.cardRadius),
        color = palette.surface1,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MidnightSpacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = avatarPainter,
                contentDescription = "Head coach $coachName",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "From your coach",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.goldTextSafe,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Read more",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
