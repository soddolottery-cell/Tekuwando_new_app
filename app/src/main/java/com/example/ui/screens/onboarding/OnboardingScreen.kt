package com.example.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.imageLoader
import coil.request.ImageRequest
import com.example.R
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.LocalAcademyLanguage
import com.example.ui.components.GlowButton
import com.example.ui.components.HeroPoster
import com.example.ui.components.HeroPosterFit
import com.example.ui.components.MidnightBrandLogo
import com.example.ui.components.MidnightLanguageChip
import com.example.ui.components.MidnightLanguageSheet
import com.example.ui.theme.CoachProfileDefaults
import com.example.ui.theme.MidnightMotion
import com.example.ui.theme.MidnightPalette
import com.example.ui.theme.MidnightSpacing
import com.example.ui.theme.rememberReducedEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
private data class MidnightSlide(
    val headline: String,
    val highlightedWord: String?,
    val body: String,
    val caption: String? = null
)

/**
 * Midnight Dojang 3-page immersive onboarding (reference: myRookie dark welcome style).
 * - Always dark ink (#0B1220) canvas with light status/navigation bar icons
 * - Top row: quiet tonal Skip (left, hidden on P3), centered vector logo with gold underline,
 *   language chip (right: "English ▾")
 * - Left-aligned large headline (brand word "Biruk" in gold), generous breathing room
 * - Fixed CTA zone at the bottom (pill GlowButton NEVER jumps between pages)
 * - Pill page indicator only (no "01/03" chip, no fake drag handle, no consent checkbox)
 */
@Composable
fun OnboardingScreen(
    onCompleteToLogin: () -> Unit,
    onOpenSelfRegister: () -> Unit,
    onToggleLanguage: (() -> Unit)? = null,
    onSelectLanguage: ((AcademyLanguage) -> Unit)? = null,
    onOpenCoach: (() -> Unit)? = null,
    viewModel: OnboardingViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = MidnightPalette.Dark
    val reducedEffects = rememberReducedEffects()
    val language = LocalAcademyLanguage.current
    val copy = remember(language) { FirstRunCopy.of(language) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val verifiedCoachCaption = remember {
        CoachProfileDefaults.verifiedDanRank?.let { dan ->
            "Head coach ${CoachProfileDefaults.COACH_NAME} · $dan"
        }
    }

    val slides = remember(copy, verifiedCoachCaption) {
        listOf(
            MidnightSlide(
                headline = copy.slide1Headline,
                highlightedWord = when (language) {
                    AcademyLanguage.EN -> "Biruk"
                    AcademyLanguage.AM -> "ብሩክ"
                    AcademyLanguage.OM -> "Biruuk"
                },
                body = when (language) {
                    AcademyLanguage.EN -> "Your dojang, in your pocket."
                    AcademyLanguage.AM -> "ዶጃንግዎ በኪስዎ።"
                    AcademyLanguage.OM -> "Doojaangii keessan kiisii keessatti."
                },
                caption = verifiedCoachCaption
            ),
            MidnightSlide(
                headline = copy.slide2Headline,
                highlightedWord = null,
                body = when (language) {
                    AcademyLanguage.EN -> "Track attendance, exams and promotions."
                    AcademyLanguage.AM -> "ክትትልን፣ ፈተናዎችን እና እድገቶችን ይከታተሉ።"
                    AcademyLanguage.OM -> "Hordoffii, qormaatafi guddina hordofaa."
                }
            ),
            MidnightSlide(
                headline = copy.slide3Headline,
                highlightedWord = null,
                body = when (language) {
                    AcademyLanguage.EN -> "Coach updates, monthly fees and receipts in one place."
                    AcademyLanguage.AM -> "የአሰልጣኝ መረጃ፣ ወርሃዊ ክፍያ እና ደረሰኞች በአንድ ቦታ።"
                    AcademyLanguage.OM -> "Beeksisa leenjisaa, kaffaltii ji'aafi nagahee bakka tokkootti."
                }
            )
        )
    }

    val pagerState = rememberPagerState(
        initialPage = state.currentPage.coerceIn(0, slides.lastIndex),
        pageCount = { slides.size }
    )

    // Prefetch next page WebP off main thread for instant zero-jank swipes
    LaunchedEffect(pagerState.currentPage) {
        viewModel.onPageSettled(pagerState.currentPage)
        val nextRes = when (pagerState.currentPage) {
            0 -> R.drawable.onb_2_belts
            1 -> R.drawable.onb_3_dojang
            else -> R.drawable.login_athlete
        }
        context.imageLoader.enqueue(
            ImageRequest.Builder(context)
                .data(nextRes)
                .build()
        )
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
        scope.launch {
            if (reducedEffects) pagerState.scrollToPage(prev)
            else pagerState.animateScrollToPage(prev)
        }
    }

    LaunchedEffect(state.lastLanguageChangeNotice) {
        val changedTo = state.lastLanguageChangeNotice ?: return@LaunchedEffect
        val changedCopy = FirstRunCopy.of(changedTo)
        snackbarHostState.showSnackbar(
            String.format(changedCopy.languageChangedFormat, changedTo.nativeLabel)
        )
        viewModel.clearLanguageNotice()
    }

    if (state.isLanguageSheetOpen && onSelectLanguage != null) {
        MidnightLanguageSheet(
            selectedLanguage = language,
            title = copy.languageTitle,
            palette = palette,
            onSelect = { selected ->
                onSelectLanguage(selected)
                viewModel.onLanguageChanged(selected)
            },
            onDismiss = viewModel::onDismissLanguageSheet
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.ink)
            .testTag("onboarding_screen")
    ) {
        // Full-bleed photographic poster pager (one subject per page, exact fades)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val parallaxPx = pageOffset * 48f

            when (page) {
                0 -> HeroPoster(
                    imageRes = R.drawable.onb_1_coach,
                    aspectRatio = 1f,
                    topOffset = 72.dp,
                    fadeStart = 0.72f,
                    fit = HeroPosterFit.FILL_WIDTH_TOP,
                    alignment = Alignment.TopCenter,
                    glow = true,
                    reducedEffects = reducedEffects,
                    parallaxOffsetPx = parallaxPx,
                    imageContentDescription = "Head coach ${CoachProfileDefaults.COACH_NAME} looking up, wearing medals",
                    baseColor = palette.ink,
                    goldGlowColor = palette.gold
                ) {}

                1 -> {
                    // Optional calm 300ms belt-knot settle on first view of P2
                    val knotScale = remember { Animatable(if (reducedEffects) 1f else 1.04f) }
                    LaunchedEffect(pagerState.currentPage, reducedEffects) {
                        if (pagerState.currentPage == 1 && !reducedEffects) {
                            knotScale.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = MidnightMotion.BELT_KNOT_MS,
                                    easing = MidnightMotion.EmphasizedDecelerate
                                )
                            )
                        } else if (reducedEffects) {
                            knotScale.snapTo(1f)
                        }
                    }
                    HeroPoster(
                        imageRes = R.drawable.onb_2_belts,
                        aspectRatio = 2f / 3f,
                        topOffset = 0.dp,
                        fadeStart = 0.62f,
                        fit = HeroPosterFit.FILL_WIDTH_TOP,
                        alignment = Alignment.TopCenter,
                        glow = false,
                        reducedEffects = reducedEffects,
                        parallaxOffsetPx = parallaxPx,
                        imageContentDescription = "Belts from white to black",
                        baseColor = palette.ink,
                        modifier = Modifier.graphicsLayer {
                            scaleX = knotScale.value
                            scaleY = knotScale.value
                        }
                    ) {}
                }

                else -> HeroPoster(
                    imageRes = R.drawable.onb_3_dojang,
                    aspectRatio = 2f / 3f,
                    topOffset = 0.dp,
                    fadeStart = 0.55f,
                    fit = HeroPosterFit.FILL_CROP,
                    alignment = Alignment.TopEnd,
                    glow = true,
                    reducedEffects = reducedEffects,
                    parallaxOffsetPx = parallaxPx,
                    imageContentDescription = null, // Decorative textured backdrop plate
                    baseColor = palette.ink,
                    goldGlowColor = palette.gold
                ) {}
            }
        }

        // Top overlay row: Skip (left), Logo with glow underline (center), LanguageChip (right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = MidnightSpacing.md, vertical = MidnightSpacing.xs)
                .align(Alignment.TopCenter)
        ) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = pagerState.currentPage < slides.lastIndex,
                    enter = fadeIn(tween(if (reducedEffects) 0 else MidnightMotion.FAST_MS)),
                    exit = fadeOut(tween(if (reducedEffects) 0 else MidnightMotion.FAST_MS))
                ) {
                    Surface(
                        onClick = {
                            viewModel.onSkip()
                            onCompleteToLogin()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.chipContainer,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = MidnightSpacing.minTouchTarget)
                            .testTag("onboarding_skip_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = copy.skip,
                                color = palette.chipContent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            MidnightBrandLogo(
                size = 36.dp,
                showGlowUnderline = true,
                reducedEffects = reducedEffects,
                palette = palette,
                modifier = Modifier.align(Alignment.Center)
            )

            MidnightLanguageChip(
                language = language,
                palette = palette,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .testTag("onboarding_language_toggle"),
                onClick = {
                    if (onSelectLanguage != null) viewModel.onOpenLanguageSheet()
                    else onToggleLanguage?.invoke()
                }
            )
        }

        // Foreground left-aligned text zone + fixed bottom CTA (NEVER moves between pages)
        val slide = slides[pagerState.currentPage]
        val isLastPage = pagerState.currentPage == slides.lastIndex
        val headlineAlpha = remember { Animatable(if (reducedEffects) 1f else 0f) }
        val bodyAlpha = remember { Animatable(if (reducedEffects) 1f else 0f) }

        LaunchedEffect(pagerState.currentPage, reducedEffects) {
            if (reducedEffects) {
                headlineAlpha.snapTo(1f)
                bodyAlpha.snapTo(1f)
            } else {
                headlineAlpha.snapTo(0.2f)
                bodyAlpha.snapTo(0f)
                launch {
                    headlineAlpha.animateTo(1f, tween(220, easing = MidnightMotion.EmphasizedDecelerate))
                }
                delay(MidnightMotion.HEADLINE_STAGGER_MS.toLong())
                bodyAlpha.animateTo(1f, tween(240, easing = MidnightMotion.EmphasizedDecelerate))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = MidnightSpacing.lg)
                .padding(bottom = MidnightSpacing.lg)
        ) {
            // Scrollable text zone so 200% font scale never clips the fixed CTA below
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 148.dp, max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Bottom
            ) {
                val annotatedHeadline = remember(slide, palette.gold, palette.textPrimary) {
                    buildAnnotatedString {
                        val word = slide.highlightedWord
                        if (word != null && slide.headline.contains(word)) {
                            val idx = slide.headline.indexOf(word)
                            append(slide.headline.substring(0, idx))
                            withStyle(SpanStyle(color = palette.gold)) {
                                append(word)
                            }
                            append(slide.headline.substring(idx + word.length))
                        } else {
                            append(slide.headline)
                        }
                    }
                }

                Text(
                    text = annotatedHeadline,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = headlineAlpha.value }
                        .semantics { heading() }
                )

                if (slide.caption != null) {
                    Spacer(Modifier.height(MidnightSpacing.xs))
                    Text(
                        text = slide.caption,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.goldTextSafe,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = onOpenCoach != null) { onOpenCoach?.invoke() }
                            .graphicsLayer { alpha = bodyAlpha.value }
                    )
                }

                Spacer(Modifier.height(MidnightSpacing.sm))

                Text(
                    text = slide.body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    ),
                    color = palette.textSecondary,
                    textAlign = TextAlign.Start,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = bodyAlpha.value }
                )
            }

            Spacer(Modifier.height(MidnightSpacing.lg))

            // Fixed pill page indicator ONLY (no "01/03" chip, no fake drag handle)
            MidnightPageDots(
                currentPage = pagerState.currentPage,
                totalPages = slides.size,
                copy = copy,
                palette = palette,
                reducedEffects = reducedEffects,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(Modifier.height(MidnightSpacing.lg))

            // Fixed glowing gold pill CTA — identical Y position across all 3 pages
            GlowButton(
                label = if (isLastPage) copy.signIn else copy.next,
                palette = palette,
                reducedEffects = reducedEffects,
                showArrow = !isLastPage,
                modifier = Modifier.testTag("onboarding_get_started_button"),
                onClick = {
                    if (!isLastPage) {
                        val nextPage = pagerState.currentPage + 1
                        scope.launch {
                            if (reducedEffects) pagerState.scrollToPage(nextPage)
                            else pagerState.animateScrollToPage(nextPage)
                        }
                    } else {
                        viewModel.onComplete()
                        onCompleteToLogin()
                    }
                }
            )

            Spacer(Modifier.height(MidnightSpacing.sm))

            // Reserved secondary slot so primary CTA never shifts vertically between pages
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MidnightSpacing.minTouchTarget),
                contentAlignment = Alignment.Center
            ) {
                if (isLastPage) {
                    OutlinedButton(
                        onClick = {
                            viewModel.onComplete()
                            onOpenSelfRegister()
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.hairline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.surface1,
                            contentColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MidnightSpacing.minTouchTarget)
                            .testTag("onboarding_register_button")
                    ) {
                        Text(
                            text = copy.joinAcademy,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = MidnightSpacing.md, end = MidnightSpacing.md)
        )
    }
}

@Composable
private fun MidnightPageDots(
    currentPage: Int,
    totalPages: Int,
    copy: FirstRunCopy,
    palette: MidnightPalette,
    reducedEffects: Boolean,
    modifier: Modifier = Modifier
) {
    val announcement = remember(currentPage, copy) {
        String.format(copy.pageAnnouncementFormat, currentPage + 1)
    }
    Row(
        modifier = modifier.semantics {
            contentDescription = announcement
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalPages) { index ->
            val isActive = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isActive) 24.dp else 8.dp,
                animationSpec = tween(if (reducedEffects) 0 else MidnightMotion.FAST_MS),
                label = "midnight_dot_width"
            )
            val color by animateColorAsState(
                targetValue = if (isActive) palette.gold else palette.hairline,
                animationSpec = tween(if (reducedEffects) 0 else MidnightMotion.FAST_MS),
                label = "midnight_dot_color"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
