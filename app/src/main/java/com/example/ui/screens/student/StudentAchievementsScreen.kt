package com.example.ui.screens.student

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.BeltConstants
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.TaekwondoBeltGraphic
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite

private data class CertificatePreviewItem(
    val title: String,
    val subtitle: String,
    val detailLine: String,
    val dateLabel: String
)

@Composable
fun StudentAchievementsScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val student = state.portalData?.student
    val studentName = student?.fullName?.takeIf { it.isNotBlank() } ?: "Academy Athlete"
    val studentId = student?.studentId.orEmpty()
    val currentBelt = student?.belt?.ifBlank { "White Belt" } ?: "White Belt"
    val beltIndex = BeltConstants.belts.indexOfFirst {
        it.equals(currentBelt, ignoreCase = true) ||
            currentBelt.lowercase().contains(it.substringBefore(" ").lowercase())
    }.coerceAtLeast(0)
    val achievedBelts = BeltConstants.belts.take(beltIndex + 1).reversed()
    val passedCertificates = state.allExamResults().filter {
        it.passed == true || it.result.equals("PASS", ignoreCase = true)
    }
    val attendedSessions = state.portalData?.attendanceRecords.orEmpty().count {
        it.status.equals("present", ignoreCase = true) || it.status.equals("late", ignoreCase = true)
    }
    val trainingMilestones = listOf(10, 25, 50, 100)
    val previewItemState = remember { mutableStateOf<CertificatePreviewItem?>(null) }

    previewItemState.value?.let { preview ->
        DigitalCertificateDialog(
            studentName = studentName,
            studentId = studentId,
            certificate = preview,
            onDismiss = { previewItemState.value = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "HONORS & RANKS",
            title = text.achievements,
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("student_achievements_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isLoading && state.portalData == null) {
                    item { LoadingStateCard("Loading achievements…") }
                } else if (state.errorMessage != null && state.portalData == null) {
                    item {
                        ErrorStateCard(
                            message = state.errorMessage.orEmpty(),
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                } else {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = NavyDeep),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_achievements_summary_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(NavyElevated, NavyDeep)))
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(14.dp), color = GoldContainer) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = text.achievements,
                                        tint = NavyDeep,
                                        modifier = Modifier.padding(12.dp).size(28.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("OFFICIAL RECORD", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                                    Text(
                                        text = "${achievedBelts.size} Belt Milestone${if (achievedBelts.size == 1) "" else "s"} • ${passedCertificates.size} Passed Exam${if (passedCertificates.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "Current Rank: $currentBelt • $attendedSessions Training Sessions",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AcademySectionHeader(
                            title = "Belt Rank Certificates",
                            icon = Icons.Default.MilitaryTech,
                            badgeText = achievedBelts.size.toString()
                        )
                    }

                    items(achievedBelts) { rank ->
                        val isCurrent = rank.equals(BeltConstants.belts[beltIndex], ignoreCase = true)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, if (isCurrent) GoldPrimary.copy(alpha = 0.65f) else colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    previewItemState.value = CertificatePreviewItem(
                                        title = "$rank Rank Recognition",
                                        subtitle = "Biruk Taekwondo Academy Curriculum Milestone",
                                        detailLine = if (isCurrent) "Active Academy Rank" else "Completed Curriculum Rank",
                                        dateLabel = if (isCurrent && !student?.lastPromotionDate.isNullOrBlank()) {
                                            "Promoted: ${formatAchievementDate(student?.lastPromotionDate.orEmpty())}"
                                        } else ""
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isCurrent) colors.goldChipBg else colors.successBg
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MilitaryTech,
                                            contentDescription = rank,
                                            tint = if (isCurrent) colors.goldChipFg else colors.successFg,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(rank, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                        TaekwondoBeltGraphic(belt = rank, height = 7.dp, modifier = Modifier.width(72.dp))
                                        Text(
                                            text = if (isCurrent) "Active Academy Rank • Tap to view" else "Completed Curriculum Rank • Tap to view",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                Surface(shape = RoundedCornerShape(50), color = if (isCurrent) NavyDeep else colors.successBg) {
                                    Text(
                                        text = if (isCurrent) "ACTIVE" else "EARNED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCurrent) GoldBright else colors.successFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        AcademySectionHeader(
                            title = "Examination Certificates",
                            icon = Icons.Default.Verified,
                            badgeText = passedCertificates.size.toString()
                        )
                    }

                    if (passedCertificates.isEmpty()) {
                        item {
                            StudentEmptyStateCard(
                                icon = Icons.Default.Verified,
                                title = "No Exam Certificates Yet",
                                description = "Certificates appear here automatically once your published examination results pass.",
                                testTag = "student_achievements_no_certs_card"
                            )
                        }
                    } else {
                        items(passedCertificates, key = { it.id.ifBlank { "${it.examTitle}_${it.date}" } }) { res ->
                            val scoreLabel = res.percentage?.let { "${it.toInt()}%" }
                                ?: res.score.ifBlank { res.result.ifBlank { "Passed" } }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        previewItemState.value = CertificatePreviewItem(
                                            title = res.examTitle.ifBlank { "Academy Examination" },
                                            subtitle = res.targetBelt.ifBlank { "Official Grading Certificate" },
                                            detailLine = "Score: $scoreLabel • PASS",
                                            dateLabel = formatAchievementDate(res.date)
                                        )
                                    }
                                    .testTag("student_certificate_${res.id}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = GoldPrimary)
                                            Text(
                                                text = res.examTitle.ifBlank { "Academy Examination" },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary
                                            )
                                        }
                                        Surface(shape = RoundedCornerShape(50), color = colors.successBg) {
                                            Text(
                                                text = "PASSED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.successFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = colors.divider)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = "Score: $scoreLabel",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.brandHeading
                                        )
                                        if (res.date.isNotBlank()) {
                                            Text(
                                                text = formatAchievementDate(res.date),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                    if (res.targetBelt.isNotBlank()) {
                                        Text("Target Rank: ${res.targetBelt}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        AcademySectionHeader(
                            title = "Training Attendance Awards",
                            icon = Icons.Default.FactCheck,
                            badgeText = "$attendedSessions classes"
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_training_milestones_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            trainingMilestones.forEach { target ->
                                val unlocked = attendedSessions >= target
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (unlocked) colors.goldChipBg else colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (unlocked) GoldPrimary else colors.divider),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = "$target sessions",
                                            tint = if (unlocked) GoldPrimary else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$target+",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (unlocked) colors.goldChipFg else colors.textPrimary
                                        )
                                        Text(
                                            text = if (unlocked) "Earned" else "Classes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unlocked) colors.goldChipFg else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        AcademySectionHeader(
                            title = "Tournament Honors",
                            icon = Icons.Default.EmojiEvents
                        )
                    }

                    item {
                        StudentEmptyStateCard(
                            icon = Icons.Default.EmojiEvents,
                            title = "Tournament Medals & Awards",
                            description = "Official tournament medals and stamped physical Kukkiwon / Academy certificates appear here once verified and published by Academy Administration.",
                            testTag = "student_achievements_tournaments_card"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalCertificateDialog(
    studentName: String,
    studentId: String,
    certificate: CertificatePreviewItem,
    onDismiss: () -> Unit
) {
    val colors = AcademyTheme.colors
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 480.dp)
                .testTag("student_certificate_preview_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(NavyElevated, NavyDeep)))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AcademyLogoBadge(size = 36.dp)
                        Column {
                            Text("CERTIFICATE RECORD", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                            Text("Biruk Taekwondo Academy", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        }
                    }
                    AcademyIconButton(onClick = onDismiss, icon = Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(44.dp))
                    Text(certificate.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, textAlign = TextAlign.Center)
                    Text(certificate.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, textAlign = TextAlign.Center)
                    HorizontalDivider(color = colors.divider)
                    Text("Awarded To", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Text(
                        text = if (studentId.isNotBlank()) "$studentName ($studentId)" else studentName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.brandHeading,
                        textAlign = TextAlign.Center
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.goldChipBg) {
                        Text(
                            text = certificate.detailLine,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.goldChipFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    if (certificate.dateLabel.isNotBlank()) {
                        Text(
                            text = certificate.dateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                    }
                    Text(
                        text = "Official stamped print certificates are issued through Academy Administration.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val textBody = "Biruk Taekwondo Academy Certificate Record\nAthlete: $studentName ($studentId)\nAchievement: ${certificate.title}\nDetail: ${certificate.detailLine}"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, certificate.title)
                                    putExtra(Intent.EXTRA_TEXT, textBody)
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share Achievement")) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun formatAchievementDate(raw: String): String {
    val iso = raw.trim().take(10)
    if (iso.isBlank()) return ""
    return runCatching {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { isLenient = false }
        val formatter = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.US)
        parser.parse(iso)?.let { formatter.format(it) } ?: iso
    }.getOrDefault(iso)
}
