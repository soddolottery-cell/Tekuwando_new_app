package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.TaekwondoBeltGraphic
import com.example.ui.theme.AcademyNavyBorder
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite

@Composable
fun StudentBeltProgressScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onOpenExams: (() -> Unit)? = null,
    onOpenAchievements: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val student = state.portalData?.student
    val currentBelt = student?.belt?.ifBlank { "White Belt" } ?: "White Belt"
    val currentIndex = BeltConstants.belts.indexOfFirst {
        it.equals(currentBelt, ignoreCase = true) ||
            currentBelt.lowercase().contains(it.substringBefore(" ").lowercase())
    }.coerceAtLeast(0)
    val totalBelts = BeltConstants.belts.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "BELT STATUS",
            title = text.beltRank,
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Clean Current Belt Color Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, AcademyNavyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_belt_current_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CURRENT BELT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                            Text(
                                text = "${currentIndex + 1} / $totalBelts",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }

                        Text(
                            text = currentBelt,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )

                        TaekwondoBeltGraphic(
                            belt = currentBelt,
                            height = 22.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Pure Belt List (Color + Name + Status only)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_belt_timeline_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        BeltConstants.belts.forEachIndexed { index, rank ->
                            val isCurrent = index == currentIndex
                            val isAchieved = index < currentIndex
                            val isLast = index == BeltConstants.belts.lastIndex

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isCurrent -> GoldPrimary
                                                    isAchieved -> colors.successBg
                                                    else -> colors.surfaceSubtle
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isAchieved || isCurrent) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (isCurrent) NavyDeep else colors.successFg,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.textSecondary.copy(alpha = 0.45f))
                                            )
                                        }
                                    }
                                    if (!isLast) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(34.dp)
                                                .background(
                                                    if (isAchieved) colors.successFg.copy(alpha = 0.45f) else colors.divider
                                                )
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrent) colors.goldChipBg else colors.surfaceSubtle.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        width = if (isCurrent) 1.5.dp else 0.dp,
                                        color = if (isCurrent) GoldPrimary else colors.cardSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (isLast) 0.dp else 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        TaekwondoBeltGraphic(
                                            belt = rank,
                                            height = 12.dp,
                                            modifier = Modifier.width(38.dp)
                                        )
                                        Text(
                                            text = rank,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isCurrent) colors.goldChipFg else colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        when {
                                            isCurrent -> AcademyStatusBadge(label = "Current", tone = AcademyBadgeTone.GOLD)
                                            isAchieved -> AcademyStatusBadge(label = "Done", tone = AcademyBadgeTone.SUCCESS)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
