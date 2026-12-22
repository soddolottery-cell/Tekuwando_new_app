package com.example.ui.screens.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BeltConstants
import java.util.Locale

/**
 * Legacy Belt Rank route updated to reuse the warm-paper BeltHeroCard & BeltJourneyPath
 * components so navigating from any deep-link or test shares one cohesive design.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentBeltProgressScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onOpenExams: (() -> Unit)? = null,
    onOpenAchievements: (() -> Unit)? = null,
    useEthiopianCalendar: Boolean = true
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = rememberDojoProfileColors()
    val student = state.portalData?.student
    val currentBelt = student?.belt?.ifBlank { "White Belt" } ?: "White Belt"
    val currentIndex = remember(currentBelt) {
        BeltConstants.belts.indexOfFirst {
            it.equals(currentBelt, ignoreCase = true) ||
                currentBelt.lowercase(Locale.US).contains(it.substringBefore(" ").lowercase(Locale.US))
        }.coerceAtLeast(0)
    }
    val nextBelt = BeltConstants.belts.getOrNull(currentIndex + 1)
    val beltAccent = remember(currentBelt, colors.isDark) {
        resolveDojoBeltAccent(currentBelt, colors.isDark)
    }
    var showInfo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Progress",
                    style = DojoProfileType.title,
                    color = colors.inkPrimary
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.inkPrimary
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.background,
                titleContentColor = colors.inkPrimary
            )
        )

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) },
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    BeltHeroCard(
                        currentBelt = currentBelt,
                        rankIndex = currentIndex,
                        totalRanks = BeltConstants.belts.size,
                        nextBelt = nextBelt,
                        beltAccent = beltAccent,
                        colors = colors,
                        onOpenProgressInfo = { showInfo = true }
                    )
                }
                item {
                    BeltJourneyPath(
                        belts = BeltConstants.belts,
                        currentIndex = currentIndex,
                        lastPromotionDate = student?.lastPromotionDate.orEmpty(),
                        useEthiopianCalendar = useEthiopianCalendar,
                        beltAccent = beltAccent,
                        colors = colors
                    )
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
    if (showInfo) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showInfo = false },
            containerColor = colors.surface,
            title = { Text("How progress is calculated", style = DojoProfileType.title, color = colors.inkPrimary) },
            text = {
                Text(
                    "Your rank progress reflects your current standing across ${BeltConstants.belts.size} belt ranks (${currentIndex + 1} of ${BeltConstants.belts.size}).",
                    style = DojoProfileType.body,
                    color = colors.inkSecondary
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showInfo = false }) {
                    Text("Got it", color = beltAccent.accentText, style = DojoProfileType.label)
                }
            }
        )
    }
}
