package com.example.ui.screens.admin.exams

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.network.AdminExamDraft
import com.example.core.network.ExamQuestion
import com.example.core.network.OnlineExam
import com.example.core.network.QuestionType
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite

@Composable
private fun examDialogFieldColors() = AcademyTheme.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.brandHeading,
        unfocusedBorderColor = colors.divider,
        focusedLabelColor = colors.brandHeading,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.brandHeading
    )
}

private val EXAM_BELT_PRESETS = listOf(
    "All Belts",
    "White Belt",
    "Yellow Belt",
    "Green Belt",
    "Blue Belt",
    "Red Belt",
    "Black Belt"
)

@Composable
internal fun CreateExamDialog(
    isSubmitting: Boolean,
    initialExam: OnlineExam? = null,
    onDismiss: () -> Unit,
    onCreate: (AdminExamDraft) -> Unit
) {
    var title by remember(initialExam?.id) { mutableStateOf(initialExam?.title.orEmpty()) }
    var category by remember(initialExam?.id) { mutableStateOf(initialExam?.category?.ifBlank { "Belt Theory" } ?: "Belt Theory") }
    var targetBelt by remember(initialExam?.id) { mutableStateOf(initialExam?.targetBelt?.ifBlank { "All Belts" } ?: "Yellow Belt") }
    var eligibleGroups by remember(initialExam?.id) { mutableStateOf(initialExam?.eligibleGroups.orEmpty()) }
    var eligibleStudentIds by remember(initialExam?.id) { mutableStateOf(initialExam?.eligibleStudentIds.orEmpty()) }
    var instructions by remember(initialExam?.id) {
        mutableStateOf(
            initialExam?.instructions?.ifBlank { "Answer all questions honestly before the timer expires." }
                ?: "Answer all questions honestly before the timer expires."
        )
    }
    var duration by remember(initialExam?.id) { mutableStateOf((initialExam?.durationMinutes ?: 30).toString()) }
    var totalMarks by remember(initialExam?.id) { mutableStateOf((initialExam?.totalMarks ?: 100).toString()) }
    var passingMarks by remember(initialExam?.id) { mutableStateOf((initialExam?.passingMarks ?: 60).toString()) }
    var startAt by remember(initialExam?.id) { mutableStateOf(initialExam?.startAt.orEmpty()) }
    var closeAt by remember(initialExam?.id) { mutableStateOf(initialExam?.closeAt.orEmpty()) }
    var publishNow by remember(initialExam?.id) { mutableStateOf(initialExam?.isPublished ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val colors = AcademyTheme.colors
    val fieldColors = examDialogFieldColors()
    val fieldShape = RoundedCornerShape(14.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        title = {
            Text(
                text = if (initialExam == null) "Create Online Examination" else "Edit Online Examination",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.errorFg,
                        modifier = Modifier.testTag("create_exam_validation_error")
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Exam Title *") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("create_exam_title_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Target Belt Rank",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EXAM_BELT_PRESETS) { preset ->
                        val selected = targetBelt.equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { targetBelt = preset },
                            label = { Text(preset, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldBright,
                                containerColor = colors.surfaceSubtle,
                                labelColor = colors.textPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.divider,
                                selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = targetBelt,
                    onValueChange = { targetBelt = it },
                    label = { Text("Target Belt Rank (comma-separated allowed)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eligibleGroups,
                    onValueChange = { eligibleGroups = it },
                    label = { Text("Eligible Groups (Optional)") },
                    placeholder = { Text("e.g. Junior Class, Senior Class") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("create_exam_groups_input")
                )
                OutlinedTextField(
                    value = eligibleStudentIds,
                    onValueChange = { eligibleStudentIds = it },
                    label = { Text("Specific Student IDs (Optional)") },
                    placeholder = { Text("e.g. BTA-101, BTA-104") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("create_exam_student_ids_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = duration,
                        onValueChange = {
                            duration = it.filter(Char::isDigit)
                            validationError = null
                        },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = totalMarks,
                        onValueChange = {
                            totalMarks = it.filter(Char::isDigit)
                            validationError = null
                        },
                        label = { Text("Total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = passingMarks,
                        onValueChange = {
                            passingMarks = it.filter(Char::isDigit)
                            validationError = null
                        },
                        label = { Text("Pass") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions") },
                    maxLines = 3,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = startAt,
                    onValueChange = { startAt = it },
                    label = { Text("Start Date/Time ISO (Optional)") },
                    placeholder = { Text("2026-11-25T09:00:00Z") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = closeAt,
                    onValueChange = { closeAt = it },
                    label = { Text("Close Date/Time ISO (Optional)") },
                    placeholder = { Text("2026-11-26T18:00:00Z") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = publishNow, onCheckedChange = { publishNow = it })
                    Text("Publish immediately to students", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dur = duration.toIntOrNull() ?: 0
                    val total = totalMarks.toIntOrNull() ?: 0
                    val pass = passingMarks.toIntOrNull() ?: -1
                    when {
                        title.isBlank() -> validationError = "Enter an examination title."
                        dur <= 0 -> validationError = "Duration must be at least 1 minute."
                        total <= 0 -> validationError = "Total marks must be greater than 0."
                        pass < 0 || pass > total -> validationError = "Passing marks must be between 0 and $total."
                        else -> {
                            validationError = null
                            onCreate(
                                AdminExamDraft(
                                    title = title.trim(),
                                    category = category.trim().ifBlank { "Belt Theory" },
                                    targetBelt = targetBelt.trim(),
                                    instructions = instructions.trim(),
                                    startAt = startAt.trim(),
                                    closeAt = closeAt.trim(),
                                    durationMinutes = dur,
                                    totalMarks = total,
                                    passingMarks = pass,
                                    isPublished = publishNow,
                                    eligibleGroups = eligibleGroups.trim(),
                                    eligibleStudentIds = eligibleStudentIds.trim(),
                                    isClosed = initialExam?.isClosed ?: false
                                )
                            )
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_create_exam_button")
            ) {
                Text("Save Exam", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@Composable
internal fun AddQuestionDialog(
    examTitle: String,
    isSubmitting: Boolean,
    initialQuestion: ExamQuestion? = null,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onAdd: (String, QuestionType, String, String, Int) -> Unit
) {
    var questionText by remember(initialQuestion?.id) { mutableStateOf(initialQuestion?.questionText.orEmpty()) }
    var type by remember(initialQuestion?.id) { mutableStateOf(initialQuestion?.type ?: QuestionType.MCQ) }
    var optionsRaw by remember(initialQuestion?.id) {
        mutableStateOf(
            if (initialQuestion != null && initialQuestion.type == QuestionType.MCQ) {
                initialQuestion.options.joinToString("\n")
            } else {
                ""
            }
        )
    }
    var correctAnswer by remember(initialQuestion?.id) { mutableStateOf(initialQuestion?.selectedAnswer.orEmpty()) }
    var marks by remember(initialQuestion?.id) { mutableStateOf((initialQuestion?.marks ?: 5).toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedMcqOptions = remember(optionsRaw) {
        optionsRaw.split("\n", ",").map { it.trim() }.filter { it.isNotBlank() }
    }

    val colors = AcademyTheme.colors
    val fieldColors = examDialogFieldColors()
    val fieldShape = RoundedCornerShape(14.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        title = {
            Text(
                text = if (initialQuestion == null) "Add Question • $examTitle"
                else "Edit Question • $examTitle",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeError = validationError ?: errorMessage
                if (!activeError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.errorBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.errorFg,
                            modifier = Modifier.padding(10.dp).testTag("add_question_validation_error")
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QuestionType.entries) { qType ->
                        val selected = type == qType
                        FilterChip(
                            selected = selected,
                            onClick = {
                                type = qType
                                validationError = null
                                if (qType == QuestionType.TRUE_FALSE && correctAnswer !in listOf("True", "False")) {
                                    correctAnswer = "True"
                                }
                            },
                            label = { Text(qType.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldBright,
                                containerColor = colors.surfaceSubtle,
                                labelColor = colors.textPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.divider,
                                selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = questionText,
                    onValueChange = {
                        questionText = it
                        validationError = null
                    },
                    label = { Text("Question Prompt *") },
                    minLines = 2,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("add_question_prompt_input")
                )
                if (type == QuestionType.MCQ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${parsedMcqOptions.size}/6 options (4–6 recommended)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (parsedMcqOptions.size > 6) colors.errorFg else colors.textSecondary
                        )
                        if (optionsRaw.isBlank()) {
                            TextButton(
                                onClick = {
                                    optionsRaw = "Option A\nOption B\nOption C\nOption D"
                                    if (correctAnswer.isBlank()) correctAnswer = "Option A"
                                    validationError = null
                                }
                            ) {
                                Text("4-Option Template", color = colors.brandHeading)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = optionsRaw,
                        onValueChange = {
                            optionsRaw = it
                            validationError = null
                        },
                        label = { Text("Options (one per line or comma-separated)") },
                        minLines = 3,
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("add_question_options_input")
                    )
                    if (parsedMcqOptions.isNotEmpty()) {
                        Text(
                            text = "Tap option to set Correct Answer:",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(parsedMcqOptions) { opt ->
                                val selected = correctAnswer.equals(opt, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        correctAnswer = opt
                                        validationError = null
                                    },
                                    label = { Text(opt) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = GoldBright,
                                        containerColor = colors.surfaceSubtle,
                                        labelColor = colors.textPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = colors.divider,
                                        selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                    )
                                )
                            }
                        }
                    }
                } else if (type == QuestionType.TRUE_FALSE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("True", "False").forEach { choice ->
                            val selected = correctAnswer.equals(choice, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    correctAnswer = choice
                                    validationError = null
                                },
                                label = { Text(choice) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyDeep,
                                    selectedLabelColor = GoldBright,
                                    containerColor = colors.surfaceSubtle,
                                    labelColor = colors.textPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.divider,
                                    selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                )
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = correctAnswer,
                    onValueChange = {
                        correctAnswer = it
                        validationError = null
                    },
                    label = { Text(if (type == QuestionType.TRUE_FALSE) "Correct Answer (True or False)" else "Correct Answer *") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("add_question_correct_input")
                )
                OutlinedTextField(
                    value = marks,
                    onValueChange = { marks = it.filter(Char::isDigit) },
                    label = { Text("Marks") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedAnswer = correctAnswer.trim()
                    val matchedOption = parsedMcqOptions.firstOrNull {
                        it.equals(trimmedAnswer, ignoreCase = true)
                    }
                    when {
                        questionText.isBlank() -> validationError = "Enter the question prompt."
                        type == QuestionType.MCQ && parsedMcqOptions.size < 2 ->
                            validationError = "Provide at least 2 options for Multiple Choice."
                        type == QuestionType.MCQ && parsedMcqOptions.size > 6 ->
                            validationError = "Provide at most 6 options for Multiple Choice."
                        trimmedAnswer.isBlank() ->
                            validationError = "Specify the expected correct answer."
                        type == QuestionType.MCQ && matchedOption == null ->
                            validationError = "Correct answer must match one of the provided options."
                        type == QuestionType.TRUE_FALSE &&
                            !trimmedAnswer.equals("true", ignoreCase = true) &&
                            !trimmedAnswer.equals("false", ignoreCase = true) ->
                            validationError = "Correct answer must be True or False."
                        else -> {
                            validationError = null
                            val normalizedAnswer = when (type) {
                                QuestionType.MCQ -> matchedOption ?: trimmedAnswer
                                QuestionType.TRUE_FALSE -> if (trimmedAnswer.equals("true", ignoreCase = true)) "True" else "False"
                                QuestionType.SHORT_ANSWER -> trimmedAnswer
                            }
                            onAdd(questionText.trim(), type, optionsRaw, normalizedAnswer, marks.toIntOrNull() ?: 5)
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_add_question_button")
            ) {
                Text(if (initialQuestion == null) "Add Question" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@Composable
internal fun ManageExamQuestionsDialog(
    exam: OnlineExam,
    questions: List<ExamQuestion>,
    isLoading: Boolean,
    isSubmitting: Boolean,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onDismiss: () -> Unit,
    onAddQuestion: () -> Unit,
    onEditQuestion: (ExamQuestion) -> Unit = {},
    onDeleteQuestion: (String) -> Unit
) {
    val colors = AcademyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        modifier = Modifier.testTag("manage_exam_questions_dialog"),
        title = {
            Text(
                text = "Questions • ${exam.title}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.errorBg,
                        modifier = Modifier.fillMaxWidth().testTag("manage_questions_error")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.errorFg,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRetry) { Text("Retry", color = colors.errorFg) }
                        }
                    }
                }
                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = colors.brandHeading, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Loading questions…", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                } else if (questions.isEmpty()) {
                    Text(
                        text = "No questions added to this examination yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    questions.forEachIndexed { idx, q ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier.fillMaxWidth().testTag("admin_question_item_${q.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Q${idx + 1}. ${q.questionText}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${q.type.label} • ${q.marks} mk" + if (q.options.isNotEmpty()) " • ${q.options.size} options" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = colors.textSecondary
                                    )
                                    if (q.selectedAnswer.isNotBlank()) {
                                        Text(
                                            text = "Answer Key: ${q.selectedAnswer}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.successFg
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { onEditQuestion(q) },
                                        enabled = !isSubmitting,
                                        modifier = Modifier.testTag("edit_question_button_${q.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit question",
                                            tint = colors.iconTint
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteQuestion(q.id) },
                                        enabled = !isSubmitting,
                                        modifier = Modifier.testTag("delete_question_button_${q.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete question",
                                            tint = ErrorRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.divider)
                OutlinedButton(
                    onClick = onAddQuestion,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("manage_questions_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add New Question")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Done", color = colors.brandHeading, fontWeight = FontWeight.SemiBold) }
        }
    )
}

@Composable
internal fun PreviewExamDialog(
    exam: OnlineExam,
    questions: List<ExamQuestion>,
    isLoading: Boolean,
    errorMessage: String? = null,
    onDismiss: () -> Unit
) {
    val colors = AcademyTheme.colors
    var showAnswerKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        modifier = Modifier.testTag("admin_preview_exam_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = colors.iconTint)
                Column {
                    Text("Student Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(exam.title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.goldChipBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${exam.durationMinutes} min • ${exam.eligibilitySummary()} • Pass ${exam.passingMarks}/${exam.totalMarks}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.goldChipFg
                        )
                        if (exam.instructions.isNotBlank()) {
                            Text(exam.instructions, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Highlight Correct Answer Key", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Switch(
                        checked = showAnswerKey,
                        onCheckedChange = { showAnswerKey = it },
                        modifier = Modifier.testTag("preview_answer_key_switch")
                    )
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                }
                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = colors.brandHeading, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    }
                } else if (questions.isEmpty()) {
                    Text(
                        text = "No questions added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    questions.forEachIndexed { idx, q ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Q${idx + 1}. ${q.questionText} (${q.marks} mk)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                q.options.forEach { opt ->
                                    val isKey = showAnswerKey && opt.equals(q.selectedAnswer, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isKey) colors.successBg else colors.cardSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isKey) "✓ $opt" else "• $opt",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isKey) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isKey) colors.successFg else colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (showAnswerKey && q.type == QuestionType.SHORT_ANSWER && q.selectedAnswer.isNotBlank()) {
                                    Text(
                                        text = "Model Answer: ${q.selectedAnswer}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.successFg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Close Preview", color = colors.brandHeading, fontWeight = FontWeight.SemiBold) }
        }
    )
}

@Composable
internal fun DeleteOrArchiveExamDialog(
    exam: OnlineExam,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AcademyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        modifier = Modifier.testTag("delete_archive_exam_dialog"),
        title = {
            Text(
                text = "Archive or Delete Examination?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "Archive hides '${exam.title}' from active schedules while preserving student attempt records & grades. Deleting removes the exam cleanly if it has no submissions.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onArchive,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_archive_exam_button")
                ) {
                    Text("Archive")
                }
                Button(
                    onClick = onDelete,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = PureWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_delete_exam_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}
