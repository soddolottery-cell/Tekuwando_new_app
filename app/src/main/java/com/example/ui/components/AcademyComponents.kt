package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import coil.compose.AsyncImage
import com.example.core.network.JsonParsers
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite
import java.text.NumberFormat
import java.util.Locale

object BeltConstants {
    val belts = listOf(
        "White Belt",
        "Yellow Belt",
        "Yellow-Green Belt",
        "Green Belt",
        "Green-Blue Belt",
        "Blue Belt",
        "Blue-Red Belt",
        "Red Belt",
        "Red-Black Poom",
        "1st Dan Black Belt",
        "2nd Dan Black Belt",
        "3rd Dan Black Belt"
    )
}

fun formatCurrency(amount: Double, currency: String = "ETB"): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        minimumFractionDigits = 0
    }
    return "${formatter.format(amount)} $currency"
}

enum class AcademyBadgeTone {
    SUCCESS, WARNING, ERROR, INFO, GOLD, NEUTRAL
}

@Composable
fun AcademyCompactHeader(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backTestTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NavyDeep)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp, max = 58.dp)
                .padding(
                    start = if (onBack != null) 4.dp else 14.dp,
                    end = 6.dp,
                    top = 3.dp,
                    bottom = 3.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (onBack != null) 2.dp else 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (onBack != null) {
                    AcademyIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite,
                        modifier = if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier
                    )
                }
                if (leadingContent != null) {
                    leadingContent()
                }
                Column(verticalArrangement = Arrangement.Center) {
                    if (!eyebrow.isNullOrBlank() && subtitle.isNullOrBlank()) {
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = GoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 13.sp
                            ),
                            color = PureWhite.copy(alpha = 0.76f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (actions != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    content = actions
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = com.example.ui.theme.AcademyNavyBorder)
    }
}

@Composable
fun AcademySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    badgeText: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = AcademyTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(colors.goldChipBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.goldChipFg,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(15.dp)
                        .clip(RoundedCornerShape(50))
                        .background(GoldPrimary)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.goldChipBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.goldChipFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.brandHeading
                )
            }
        }
    }
}

@Composable
fun AcademyIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = PureWhite,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    IconButton(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = GoldPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
fun AcademyPrimaryGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = "Working…"
) {
    val colors = AcademyTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GoldPrimary,
            contentColor = NavyDeep,
            disabledContainerColor = colors.divider,
            disabledContentColor = colors.textSecondary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = NavyDeep, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(loadingText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun AcademyPrimaryNavyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = "Working…"
) {
    val colors = AcademyTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(14.dp),
        border = if (colors.isDark && enabled) BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (colors.isDark) NavyElevated else NavyDeep,
            contentColor = GoldBright,
            disabledContainerColor = colors.divider,
            disabledContentColor = colors.textSecondary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = GoldBright, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(loadingText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun AcademySecondaryOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = AcademyTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.brandHeading.copy(alpha = if (enabled) 0.42f else 0.18f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.cardSurface,
            contentColor = colors.brandHeading
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun AcademyDestructiveRedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = PureWhite),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun AcademyInfoCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AcademyTheme.colors.divider,
    containerColor: Color = AcademyTheme.colors.cardSurface,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun AcademyStatusBadge(
    text: String,
    tone: AcademyBadgeTone,
    modifier: Modifier = Modifier,
    textTestTag: String? = null
) {
    val colors = AcademyTheme.colors
    val (bg, fg) = when (tone) {
        AcademyBadgeTone.SUCCESS -> colors.successBg to colors.successFg
        AcademyBadgeTone.WARNING -> colors.warningBg to colors.warningFg
        AcademyBadgeTone.ERROR -> colors.errorBg to colors.errorFg
        AcademyBadgeTone.INFO -> colors.infoBg to colors.infoFg
        AcademyBadgeTone.GOLD -> colors.goldChipBg to colors.goldChipFg
        AcademyBadgeTone.NEUTRAL -> colors.surfaceSubtle to colors.textSecondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .let { if (textTestTag != null) it.testTag(textTestTag) else it }
        )
    }
}

@Composable
fun AcademyFormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    enabled: Boolean = true,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = AcademyTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        enabled = enabled,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.brandHeading,
            unfocusedBorderColor = colors.divider,
            errorBorderColor = colors.errorFg,
            focusedLabelColor = colors.brandHeading,
            unfocusedLabelColor = colors.textSecondary,
            errorLabelColor = colors.errorFg,
            cursorColor = colors.brandHeading,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            disabledTextColor = colors.textSecondary,
            focusedContainerColor = colors.cardSurface,
            unfocusedContainerColor = colors.cardSurface,
            disabledContainerColor = colors.surfaceSubtle
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun AcademyConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    isLoading: Boolean = false,
    dialogTestTag: String? = null,
    confirmTestTag: String? = null
) {
    val colors = AcademyTheme.colors
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        modifier = if (dialogTestTag != null) Modifier.testTag(dialogTestTag) else Modifier,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) ErrorRed else NavyDeep,
                    contentColor = if (destructive) PureWhite else GoldBright
                ),
                modifier = if (confirmTestTag != null) Modifier.testTag(confirmTestTag) else Modifier
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = if (destructive) PureWhite else GoldBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun AcademyLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(16.dp),
        color = NavyDeep,
        border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.7f)),
        shadowElevation = 4.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_taekwondo_badge_1795080458066),
            contentDescription = "Biruk Taekwondo Academy Emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier.padding(3.dp).clip(RoundedCornerShape(13.dp))
        )
    }
}

@Composable
fun EthiopianDateChip(
    dateText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = NavyElevated,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = GoldPrimary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KpiStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = GoldPrimary,
    containerColor: Color = AcademyTheme.colors.cardSurface,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = AcademyTheme.colors
    val resolvedAccent = if (colors.isDark && accentColor == NavyDeep) GoldBright else accentColor
    Card(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(resolvedAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = resolvedAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    status: StudentStatus,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val (bg, fg) = when (status) {
        StudentStatus.ACTIVE -> colors.successBg to colors.successFg
        StudentStatus.INACTIVE -> colors.warningBg to colors.warningFg
        StudentStatus.TERMINATED -> colors.errorBg to colors.errorFg
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun TaekwondoBeltGraphic(
    belt: String,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp
) {
    val lower = belt.lowercase()
    val primaryColor = when {
        "black" in lower -> Color(0xFF111827)
        "poom" in lower -> Color(0xFFDC2626)
        "red" in lower -> Color(0xFFDC2626)
        "blue" in lower -> Color(0xFF2563EB)
        "green" in lower -> Color(0xFF16A34A)
        "yellow" in lower -> Color(0xFFEAB308)
        else -> Color(0xFFF1F5F9)
    }
    val secondaryColor = when {
        "poom" in lower -> Color(0xFF111827)
        "yellow-green" in lower -> Color(0xFF16A34A)
        "green-blue" in lower -> Color(0xFF2563EB)
        "blue-red" in lower -> Color(0xFFDC2626)
        else -> primaryColor
    }
    val danBars = when {
        "3rd dan" in lower -> 3
        "2nd dan" in lower -> 2
        "black" in lower -> 1
        else -> 0
    }
    Canvas(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(4.dp))
    ) {
        val h = size.height
        val w = size.width
        // Top half & bottom half (supports split-color Taekwondo belts!)
        drawRoundRect(
            color = primaryColor,
            topLeft = Offset.Zero,
            size = Size(w, h / 2f + 1f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = secondaryColor,
            topLeft = Offset(0f, h / 2f - 1f),
            size = Size(w, h / 2f + 1f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        // Subtle stitched border lines along top & bottom edge
        val stitchColor = if ("black" in lower) GoldPrimary.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.16f)
        drawLine(stitchColor, Offset(4f, 2.5f), Offset(w - 4f, 2.5f), strokeWidth = 1f)
        drawLine(stitchColor, Offset(4f, h - 2.5f), Offset(w - 4f, h - 2.5f), strokeWidth = 1f)

        // Center Taekwondo belt knot
        val knotW = (h * 1.15f).coerceAtMost(w * 0.22f)
        val knotX = (w - knotW) / 2f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(knotX - 1.5f, 0f),
            size = Size(knotW + 3f, h),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        )
        drawRoundRect(
            color = primaryColor,
            topLeft = Offset(knotX, 0f),
            size = Size(knotW, h),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        )

        // Gold Dan stripes on right tip for Black belts
        if (danBars > 0 && w > 48.dp.toPx()) {
            val barW = 3.dp.toPx()
            val gap = 2.5.dp.toPx()
            for (i in 0 until danBars) {
                val x = w - 8.dp.toPx() - i * (barW + gap)
                drawRect(
                    color = GoldBright,
                    topLeft = Offset(x, 1.5f),
                    size = Size(barW, h - 3f)
                )
            }
        }
    }
}

@Composable
fun BeltBadge(
    belt: String,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val lower = belt.lowercase()
    val (bg, fg, dot) = when {
        "black" in lower -> Triple(NavyDeep, GoldPrimary, GoldPrimary)
        "poom" in lower -> Triple(NavySurface, Color(0xFFF87171), Color(0xFFEF4444))
        "red" in lower -> Triple(colors.errorBg, colors.errorFg, Color(0xFFDC2626))
        "blue" in lower -> Triple(colors.infoBg, colors.infoFg, Color(0xFF2563EB))
        "green" in lower -> Triple(colors.successBg, colors.successFg, Color(0xFF16A34A))
        "yellow" in lower -> Triple(colors.goldChipBg, colors.goldChipFg, Color(0xFFEAB308))
        else -> Triple(colors.surfaceSubtle, colors.textPrimary, Color(0xFFCBD5E1))
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, dot.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TaekwondoBeltGraphic(
                belt = belt,
                height = 8.dp,
                modifier = Modifier.width(20.dp)
            )
            Text(
                text = belt.ifBlank { "White Belt" },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudentListCard(
    student: Student,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_card_${student.studentId}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val initials = student.fullName
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .joinToString("")
                .ifBlank { "ST" }

            val resolvedPhoto = JsonParsers.normalizePhotoUrl(student.photoUrl)
            val dataBitmap = androidx.compose.runtime.remember(resolvedPhoto) { decodeDataImageBitmap(resolvedPhoto) }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(NavyDeep, NavyElevated)))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    dataBitmap != null -> {
                        Image(
                            bitmap = dataBitmap,
                            contentDescription = "${student.fullName} photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    resolvedPhoto.isNotBlank() -> {
                        AsyncImage(
                            model = resolvedPhoto,
                            contentDescription = "${student.fullName} photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    else -> {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GoldPrimary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusPill(status = student.status)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (student.studentId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.surfaceSubtle
                        ) {
                            Text(
                                text = student.studentId,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.brandHeading,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (student.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = student.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeltBadge(belt = student.belt)
                    if (student.telegramLinked) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.infoBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "Telegram linked",
                                    tint = colors.infoFg,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Telegram",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.infoFg
                                )
                            }
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View student profile",
                tint = colors.textSecondary
            )
        }
    }
}

@Composable
fun LoadingStateCard(
    message: String = "Loading academy records…",
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = GoldPrimary,
                trackColor = colors.surfaceSubtle,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    contentDescription = "Error",
                    tint = colors.errorFg,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "Unable to Load Data",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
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
                    Text("Try Again", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(colors.goldChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.goldChipFg,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = NavyDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SuccessBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.successBg,
        border = BorderStroke(1.dp, colors.successFg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.successFg,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.successFg
            )
        }
    }
}
