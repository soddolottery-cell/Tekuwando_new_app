package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAcademyText
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated

@Composable
fun rememberSkeletonPulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "academy_skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "academy_skeleton_alpha"
    )
    return alpha
}

@Composable
fun AcademySkeletonBox(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    cornerRadius: Dp = 10.dp
) {
    val colors = AcademyTheme.colors
    val pulseAlpha = rememberSkeletonPulseAlpha()
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .alpha(pulseAlpha)
            .background(colors.divider)
    )
}

@Composable
fun AcademyDashboardSkeleton(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("academy_dashboard_skeleton"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AcademySurfaceCard(cornerRadius = 20.dp, contentPadding = 18.dp) {
            AcademySkeletonBox(modifier = Modifier.fillMaxWidth(0.45f), height = 14.dp)
            AcademySkeletonBox(modifier = Modifier.fillMaxWidth(0.72f), height = 24.dp)
            AcademySkeletonBox(modifier = Modifier.fillMaxWidth(), height = 10.dp)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(2) {
                AcademySurfaceCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    contentPadding = 14.dp
                ) {
                    AcademySkeletonBox(modifier = Modifier.size(32.dp), height = 32.dp, cornerRadius = 8.dp)
                    AcademySkeletonBox(modifier = Modifier.fillMaxWidth(0.65f), height = 18.dp)
                    AcademySkeletonBox(modifier = Modifier.fillMaxWidth(0.85f), height = 12.dp)
                }
            }
        }
        AcademyListSkeleton(itemCount = 3)
    }
}

@Composable
fun AcademyListSkeleton(
    itemCount: Int = 3,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("academy_list_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(itemCount.coerceIn(1, 6)) {
            AcademySurfaceCard(cornerRadius = 16.dp, contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AcademySkeletonBox(modifier = Modifier.size(40.dp), height = 40.dp, cornerRadius = 12.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AcademySkeletonBox(modifier = Modifier.fillMaxWidth(0.68f), height = 15.dp)
                        AcademySkeletonBox(modifier = Modifier.fillMaxWidth(0.45f), height = 12.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun AcademyOfflineBanner(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("academy_offline_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colors.warningBg,
        border = BorderStroke(1.dp, colors.warningAccent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = title ?: text.offlineBannerTitle,
                tint = colors.warningFg,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title ?: text.offlineBannerTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.warningFg
                )
                Text(
                    text = subtitle ?: text.offlineBannerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warningFg
                )
            }
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("academy_offline_retry_button")
                ) {
                    Text(
                        text = text.retryLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.warningFg
                    )
                }
            }
        }
    }
}

@Composable
fun AcademyEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    EmptyStateCard(
        title = title,
        subtitle = subtitle,
        icon = icon,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = modifier
    )
}

@Composable
fun AcademyErrorState(
    title: String = "Unable to Load Data",
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    AcademySurfaceCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        borderColor = colors.errorFg.copy(alpha = 0.3f),
        contentPadding = 22.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.errorBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = title,
                    tint = colors.errorFg,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (colors.isDark) NavyElevated else NavyDeep,
                        contentColor = GoldBright
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text.retryLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
