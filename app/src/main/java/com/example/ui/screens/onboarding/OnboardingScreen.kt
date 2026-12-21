package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
import com.example.ui.theme.AcademyNavyElevated
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyNavySecondary
import com.example.ui.theme.AcademyTextPrimary
import com.example.ui.theme.AcademyTextSecondary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.PureWhite
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val stepIndexLabel: String,
    val titleEn: String,
    val titleAm: String,
    val titleOm: String,
    val bodyEn: String,
    val bodyAm: String,
    val bodyOm: String,
    val icon: ImageVector,
    val useStudioEmblemHero: Boolean = false
) {
    fun title(lang: AcademyLanguage): String = when (lang) {
        AcademyLanguage.AM -> titleAm
        AcademyLanguage.OM -> titleOm
        AcademyLanguage.EN -> titleEn
    }

    fun body(lang: AcademyLanguage): String = when (lang) {
        AcademyLanguage.AM -> bodyAm
        AcademyLanguage.OM -> bodyOm
        AcademyLanguage.EN -> bodyEn
    }
}

private val onboardingSlides = listOf(
    OnboardingSlide(
        stepIndexLabel = "01 / 03",
        titleEn = "Welcome to Biruk Taekwondo Academy",
        titleAm = "ወደ ብሩክ ቴኳንዶ አካዳሚ እንኳን ደህና መጡ",
        titleOm = "Baga Gara Akkaadaamii Teekwaandoo Biruuk Nagaan Dhuftan",
        bodyEn = "Train with discipline, honor, and international Taekwondo standards across every belt level.",
        bodyAm = "በዲሲፕሊን፣ በክብር እና በዓለም አቀፍ የቴኳንዶ ደረጃ በሁሉም የቀበቶ ደረጃዎች ይሰልጥኑ።",
        bodyOm = "Sadarkaa qabattoo hundarratti naamusaa fi kabaja istaandardii idil-addunyaatiin leenji'aa.",
        icon = Icons.Default.SportsMartialArts,
        useStudioEmblemHero = false
    ),
    OnboardingSlide(
        stepIndexLabel = "02 / 03",
        titleEn = "Track your training, attendance and belt progress",
        titleAm = "ልምምድዎን፣ ክትትልዎን እና የቀበቶ እድገትዎን ይከታተሉ",
        titleOm = "Leenjii, hordoffii fi guddina qabattoo keessanii hordofaa",
        bodyEn = "Discover training schedules, monitor attendance, and follow every promotion milestone from White to Black Belt.",
        bodyAm = "የልምምድ መርሃ ግብርን ይመልከቱ፣ ክትትልዎን ይቆጣጠሩ፣ ከነጭ እስከ ጥቁር ቀበቶ እድገትዎን ይከታተሉ።",
        bodyOm = "Sagantaa leenjii, hordoffii ji'aa fi imala qabattoo adii irraa gara gurraachaatti hordofaa.",
        icon = Icons.Default.MilitaryTech,
        useStudioEmblemHero = true
    ),
    OnboardingSlide(
        stepIndexLabel = "03 / 03",
        titleEn = "Stay connected with coaches, payments and academy announcements",
        titleAm = "ከአሰልጣኞች፣ ክፍያዎች እና የአካዳሚ ማስታወቂያዎች ጋር ይገናኙ",
        titleOm = "Leenjiftoota, kaffaltii fi beeksisawwan akkaadaamii waliin wal qunnamaa",
        bodyEn = "Achieve your goals with clear monthly fees, coach exam feedback, and timely academy updates.",
        bodyAm = "በኢትዮጵያ ቀን መቁጠሪያ ወርሃዊ ክፍያ፣ የአሰልጣኝ አስተያየት እና ፈጣን ማሳወቂያዎችን ያግኙ።",
        bodyOm = "Kaffaltii ji'aa kalaandarii Itoophiyaatiin, yaada leenjisaa fi yaadachiisa hatattamaa argadhaa.",
        icon = Icons.Default.Campaign,
        useStudioEmblemHero = false
    )
)

@Composable
fun OnboardingScreen(
    onCompleteToLogin: () -> Unit,
    onOpenSelfRegister: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val language = LocalAcademyLanguage.current
    val txt = LocalAcademyText.current
    val colors = AcademyTheme.colors
    val pagerState = rememberPagerState(pageCount = { onboardingSlides.size })
    val scope = rememberCoroutineScope()
    val currentSlide = onboardingSlides[pagerState.currentPage]
    val isLast = pagerState.currentPage == onboardingSlides.lastIndex
    val isFirst = pagerState.currentPage == 0

    // Crisp editorial contrast sheet: elevated secondary navy in dark mode, clean white in light mode
    val sheetBackground = if (colors.isDark) AcademyNavySecondary else PureWhite
    val sheetHeadingColor = if (colors.isDark) AcademyTextPrimary else AcademyNavyPrimary
    val sheetBodyColor = if (colors.isDark) AcademyTextSecondary else colors.textSecondary
    val inactiveDotColor = if (colors.isDark) AcademyTextSecondary.copy(alpha = 0.28f) else colors.divider

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AcademyNavyPrimary)
    ) {
        val heroHeight = (maxHeight * 0.44f).coerceIn(200.dp, 360.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AcademyNavyPrimary)
        ) {
            // Top Stage: Full-bleed Taekwondo photography or centered studio medallion
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .background(AcademyNavyPrimary)
            ) {
                AnimatedContent(
                    targetState = currentSlide.useStudioEmblemHero,
                    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
                    label = "onboarding_hero_stage"
                ) { isStudioMode ->
                    if (isStudioMode) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(top = 36.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AcademyNavySecondary,
                                    border = BorderStroke(1.dp, com.example.ui.theme.AcademyNavyBorder),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.size(116.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        AcademyLogoBadge(size = 88.dp)
                                    }
                                }
                                Text(
                                    text = "DISCIPLINE  •  HONOR  •  EXCELLENCE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = AcademyGoldSecondary
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_dojang_hero_1795080459651),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                AcademyNavyPrimary.copy(alpha = 0.68f),
                                                AcademyNavyPrimary.copy(alpha = 0.24f),
                                                AcademyNavyPrimary.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AcademyLogoBadge(size = 70.dp)
                                Text(
                                    text = txt.academyTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AcademyTextPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Clean top utility bar inside safe status area
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AcademyNavySecondary.copy(alpha = 0.86f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleLanguage() }
                            .testTag("onboarding_language_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Switch language",
                                tint = AcademyGoldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${language.shortLabel} → ${language.next().shortLabel}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AcademyTextPrimary
                            )
                        }
                    }

                    TextButton(
                        onClick = onCompleteToLogin,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = txt.skip,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = AcademyGoldSecondary
                        )
                    }
                }
            }

            // Bottom Elevated Clean Sheet (borderless, calm spacing, strong CTA hierarchy)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = sheetBackground,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Subtle top grab/accent bar
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (colors.isDark) AcademyGoldPrimary.copy(alpha = 0.45f)
                                    else AcademyNavyPrimary.copy(alpha = 0.14f)
                                )
                        )

                        Spacer(Modifier.height(20.dp))

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val slide = onboardingSlides[page]
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                .absoluteValue.coerceIn(0f, 1f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = 1f - (pageOffset * 0.25f)
                                        translationY = pageOffset * 16f
                                    }
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (colors.isDark) AcademyNavyElevated else colors.goldChipBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = slide.icon,
                                            contentDescription = null,
                                            tint = if (colors.isDark) AcademyGoldPrimary else AcademyNavyPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = slide.stepIndexLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (colors.isDark) AcademyGoldSecondary else AcademyNavyPrimary
                                        )
                                    }
                                }

                                Text(
                                    text = slide.title(language),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = sheetHeadingColor,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = slide.body(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = sheetBodyColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        // Smooth gold pill pagination indicator
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(onboardingSlides.size) { index ->
                                val active = pagerState.currentPage == index
                                val indicatorWidth by animateDpAsState(
                                    targetValue = if (active) 30.dp else 8.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "onboarding_dot_w_$index"
                                )
                                val indicatorColor by animateColorAsState(
                                    targetValue = if (active) AcademyGoldPrimary else inactiveDotColor,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    label = "onboarding_dot_c_$index"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(indicatorWidth)
                                        .clip(RoundedCornerShape(50))
                                        .background(indicatorColor)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Action zone: Previous + Gold Primary Next/Get Started + Registration link
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(visible = !isFirst) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (colors.isDark) AcademyTextSecondary.copy(alpha = 0.35f) else colors.divider
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = sheetHeadingColor
                                    ),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .widthIn(min = 56.dp)
                                        .testTag("onboarding_previous_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Previous",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (isLast) {
                                        onCompleteToLogin()
                                    } else {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AcademyGoldPrimary,
                                    contentColor = AcademyNavyPrimary
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("onboarding_get_started_button")
                            ) {
                                AnimatedContent(
                                    targetState = if (isLast) txt.getStarted else txt.next,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    },
                                    label = "onboarding_cta_text"
                                ) { ctaLabel ->
                                    Text(
                                        text = ctaLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onOpenSelfRegister,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_register_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                tint = if (colors.isDark) AcademyGoldSecondary else AcademyNavyPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = txt.studentRegistration,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (colors.isDark) AcademyGoldSecondary else AcademyNavyPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
