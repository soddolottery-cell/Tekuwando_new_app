package com.example.ui.screens.onboarding

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.PortalJsonParsers
import com.example.ui.screens.student.DojoProfileColors
import com.example.ui.screens.student.DojoProfileType

/**
 * Calm Ethiopian Calendar date picker dialog backed by exact JDN conversion.
 */
@Composable
internal fun EthiopianDatePickerDialog(
    initialIsoDate: String,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { EthiopianCalendarHelper.today() }
    val currentEthYear = remember(today) { today.year ?: EthiopianCalendarHelper.gregorianToEthiopian(2026, 12, 21).first }
    val initialTriple = remember(initialIsoDate, currentEthYear) {
        val parts = initialIsoDate.split("-")
        if (parts.size == 3) {
            val gy = parts[0].toIntOrNull()
            val gm = parts[1].toIntOrNull()
            val gd = parts[2].toIntOrNull()
            if (gy != null && gm != null && gd != null) {
                EthiopianCalendarHelper.gregorianToEthiopian(gy, gm, gd)
            } else Triple(currentEthYear - 18, 1, 1)
        } else Triple(currentEthYear - 18, 1, 1)
    }

    var ethYear by remember { mutableStateOf(initialTriple.first.toString()) }
    var ethMonth by remember { mutableStateOf(initialTriple.second) }
    var ethDay by remember { mutableStateOf(initialTriple.third.toString()) }
    var localError by remember { mutableStateOf<String?>(null) }

    val monthNames = remember {
        (1..13).map { m -> PortalJsonParsers.ethiopianMonthName(m).ifBlank { "Month $m" } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = copy.ethPickerTitle,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SimpleDropdownField(
                    value = monthNames.getOrElse(ethMonth - 1) { monthNames.first() },
                    options = monthNames,
                    label = copy.monthLabel,
                    colors = colors,
                    onSelect = { selected ->
                        ethMonth = (monthNames.indexOf(selected) + 1).coerceIn(1, 13)
                        localError = null
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = ethDay,
                        onValueChange = {
                            ethDay = it.filter { c -> c.isDigit() }.take(2)
                            localError = null
                        },
                        label = { Text(copy.dayLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ethYear,
                        onValueChange = {
                            ethYear = it.filter { c -> c.isDigit() }.take(4)
                            localError = null
                        },
                        label = { Text(copy.yearLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                }
                if (localError != null) {
                    Text(
                        text = localError.orEmpty(),
                        style = DojoProfileType.caption,
                        color = colors.errorText
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(copy.cancel, color = colors.inkMuted)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val y = ethYear.toIntOrNull()
                    val d = ethDay.toIntOrNull()
                    if (y == null || y < 1900 || y > currentEthYear) {
                        localError = copy.errDobInvalid
                        return@TextButton
                    }
                    val maxDay = EthiopianCalendarHelper.daysInEthiopianMonth(y, ethMonth)
                    if (d == null || d !in 1..maxDay) {
                        localError = copy.errDobInvalid
                        return@TextButton
                    }
                    val (gy, gm, gd) = EthiopianCalendarHelper.ethiopianToGregorian(y, ethMonth, d)
                    val iso = SelfRegistrationValidation.formatIsoDate(gy, gm, gd)
                    if (SelfRegistrationValidation.isFutureIsoDate(iso)) {
                        localError = copy.errDobFuture
                        return@TextButton
                    }
                    onConfirm(iso)
                }
            ) {
                Text(copy.applyDate, color = colors.inkPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/**
 * 20.dp rounded modal bottom sheet for choosing/removing the optional photo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoPickerSheet(
    hasPhoto: Boolean,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    onPickGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.45f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = copy.photoSheetTitle,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onPickGallery()
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.inkPrimary)
                Text(copy.chooseFromGallery, style = DojoProfileType.value, color = colors.inkPrimary)
            }
            if (hasPhoto) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onRemove()
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.errorText)
                    Text(copy.removePhoto, style = DojoProfileType.value, color = colors.errorText)
                }
            }
        }
    }
}

/**
 * 28.dp exit confirmation dialog offering Save draft or Discard.
 */
@Composable
internal fun ExitDraftDialog(
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    onSaveDraft: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = copy.exitTitle,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
        },
        text = {
            Text(
                text = copy.exitMessage,
                style = DojoProfileType.body,
                color = colors.inkSecondary
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDiscard,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(copy.discard, color = colors.errorText, fontWeight = FontWeight.Medium)
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveDraft,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.inkPrimary,
                    contentColor = colors.buttonInk
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(copy.saveDraft, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/**
 * Calm belt-knot line art drawn in Canvas (no trophies, no confetti).
 */
@Composable
private fun BeltKnotLineArt(
    strokeColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Left & right belt straps
        val leftStrap = Path().apply {
            moveTo(w * 0.08f, h * 0.34f)
            quadraticTo(w * 0.28f, h * 0.30f, w * 0.42f, h * 0.36f)
        }
        val rightStrap = Path().apply {
            moveTo(w * 0.92f, h * 0.34f)
            quadraticTo(w * 0.72f, h * 0.30f, w * 0.58f, h * 0.36f)
        }
        drawPath(leftStrap, strokeColor, style = stroke)
        drawPath(rightStrap, strokeColor, style = stroke)

        // Central knot loop
        val knot = Path().apply {
            moveTo(w * 0.40f, h * 0.32f)
            quadraticTo(w * 0.50f, h * 0.24f, w * 0.60f, h * 0.32f)
            lineTo(w * 0.57f, h * 0.48f)
            quadraticTo(w * 0.50f, h * 0.53f, w * 0.43f, h * 0.48f)
            close()
        }
        drawPath(knot, accentColor, style = stroke)

        // Hanging belt tails
        val leftTail = Path().apply {
            moveTo(w * 0.44f, h * 0.49f)
            quadraticTo(w * 0.36f, h * 0.68f, w * 0.26f, h * 0.84f)
            lineTo(w * 0.33f, h * 0.87f)
            quadraticTo(w * 0.42f, h * 0.71f, w * 0.49f, h * 0.52f)
        }
        val rightTail = Path().apply {
            moveTo(w * 0.56f, h * 0.49f)
            quadraticTo(w * 0.64f, h * 0.68f, w * 0.74f, h * 0.84f)
            lineTo(w * 0.67f, h * 0.87f)
            quadraticTo(w * 0.58f, h * 0.71f, w * 0.51f, h * 0.52f)
        }
        drawPath(leftTail, strokeColor, style = stroke)
        drawPath(rightTail, strokeColor, style = stroke)
        drawLine(
            color = accentColor,
            start = Offset(w * 0.43f, h * 0.40f),
            end = Offset(w * 0.57f, h * 0.38f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Replaces the form on successful submit with a calm confirmation, reference number, and 3-step timeline.
 */
@Composable
internal fun RegistrationSuccessStatus(
    referenceId: String,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    onBackToSignIn: () -> Unit,
    onContactAcademy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag("self_register_success_banner"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        BeltKnotLineArt(
            strokeColor = colors.inkPrimary,
            accentColor = colors.goldHighlight,
            modifier = Modifier.size(width = 160.dp, height = 108.dp)
        )
        Text(
            text = copy.successTitle,
            style = DojoProfileType.display.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
            color = colors.inkPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = copy.successBody,
            style = DojoProfileType.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )
        if (referenceId.isNotBlank()) {
            Text(
                text = "${copy.referencePrefix} #$referenceId",
                style = DojoProfileType.label.copy(fontSize = 13.sp, fontFeatureSettings = "tnum"),
                color = colors.inkMuted
            )
        }

        // Calm 3-step timeline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            listOf(
                Triple(copy.timelineSubmitted, true, true),
                Triple(copy.timelineReview, false, false),
                Triple(copy.timelineApproved, false, false)
            ).forEach { (stepLabel, completed, _) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (completed) colors.activeDot else colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        if (completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.inkMuted.copy(alpha = 0.45f))
                            )
                        }
                    }
                    Text(
                        text = stepLabel,
                        style = DojoProfileType.value.copy(
                            fontWeight = if (completed) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (completed) colors.inkPrimary else colors.inkMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onBackToSignIn,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.inkPrimary,
                contentColor = colors.buttonInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("self_reg_back_to_login_button")
        ) {
            Text(copy.backToSignIn, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        }
        OutlinedButton(
            onClick = onContactAcademy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
        ) {
            Text(
                text = copy.contactAcademy,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
        }
    }
}
