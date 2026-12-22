package com.example.ui.screens.student

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlowButton
import com.example.ui.components.HeroPoster
import com.example.ui.components.HeroPosterFit
import com.example.ui.theme.CoachProfileDefaults
import com.example.ui.theme.MidnightPalette
import com.example.ui.theme.MidnightSpacing
import com.example.ui.theme.rememberMidnightPalette
import com.example.ui.theme.rememberReducedEffects

/**
 * Meet Your Coach screen featuring a collapsing coach_trophy.webp header (360dp -> 120dp bar, fade 70%).
 * Strictly avoids inventing Dan ranks or achievements: displays only verified records or an honest note.
 */
@Composable
fun MeetYourCoachScreen(
    onBack: () -> Unit,
    coachName: String = CoachProfileDefaults.COACH_NAME,
    coachTitle: String = CoachProfileDefaults.COACH_TITLE,
    verifiedDanRank: String? = CoachProfileDefaults.verifiedDanRank,
    bio: String = CoachProfileDefaults.SHORT_BIO,
    achievements: List<String> = CoachProfileDefaults.verifiedAchievements,
    telegramUrl: String = CoachProfileDefaults.TELEGRAM_URL
) {
    val palette = rememberMidnightPalette()
    val reducedEffects = rememberReducedEffects()
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val headerHeightDp by remember {
        derivedStateOf {
            val shrink = (scrollState.value / 2.2f).dp
            (360.dp - shrink).coerceAtLeast(120.dp)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.ink)
            .testTag("meet_your_coach_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Spacer matching full expanded header so content starts cleanly below the fade
            Spacer(Modifier.height(320.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = MidnightSpacing.lg)
                    .padding(bottom = MidnightSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(MidnightSpacing.md)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = coachName,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (verifiedDanRank != null) "$coachTitle · $verifiedDanRank" else coachTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.goldTextSafe
                        )
                        if (verifiedDanRank != null) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified rank",
                                tint = palette.gold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = bio,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = palette.textSecondary
                )

                // Verified achievements section (never fabricates medals or titles)
                Surface(
                    shape = RoundedCornerShape(MidnightSpacing.containerRadius),
                    color = palette.surface1,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(MidnightSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(MidnightSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Achievements",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (achievements.isEmpty()) {
                            Text(
                                text = "Verified competition and coaching milestones will appear here once confirmed by the academy.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        } else {
                            achievements.forEachIndexed { idx, item ->
                                if (idx > 0) HorizontalDivider(color = palette.hairline)
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(MidnightSpacing.xs))

                GlowButton(
                    label = "Message on Telegram",
                    palette = palette,
                    reducedEffects = reducedEffects,
                    showArrow = true,
                    modifier = Modifier.testTag("coach_telegram_button"),
                    onClick = {
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(telegramUrl)))
                        }.isSuccess
                        if (!opened) {
                            Toast.makeText(context, "Unable to open Telegram right now", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        // Collapsing photographic header (360dp -> 120dp bar, fade 70%)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeightDp)
                .align(Alignment.TopCenter)
        ) {
            HeroPoster(
                imageRes = R.drawable.coach_trophy,
                aspectRatio = 2f / 3f,
                topOffset = 0.dp,
                fadeStart = 0.70f,
                fit = HeroPosterFit.FILL_CROP,
                alignment = Alignment.TopCenter,
                glow = palette.isDark,
                reducedEffects = reducedEffects,
                imageContentDescription = "$coachName holding a trophy",
                baseColor = palette.ink,
                goldGlowColor = palette.gold
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 8.dp, top = 4.dp)
                        .size(MidnightSpacing.minTouchTarget)
                        .clip(CircleShape)
                        .background(palette.chipContainer)
                        .testTag("coach_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.chipContent
                    )
                }
            }
        }
    }
}
