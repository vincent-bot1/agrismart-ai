package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AcademyCourseModel
import com.example.data.catalog.AcademyLessonModel
import com.example.data.catalog.AcademyQuestionType
import com.example.data.catalog.AcademyQuizModel
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.catalog.QuizGradingResult
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AcademyQuizAttemptEntity
import com.example.data.local.AppLanguage
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill

@Composable
fun AcademyCourseDetailScreen(
    course: AcademyCourseModel,
    enrollment: AcademyEnrollmentEntity?,
    lessonStates: Map<String, AcademyLessonStateEntity>,
    quizAttempts: List<AcademyQuizAttemptEntity>,
    certificate: AcademyCertificateEntity?,
    latestQuizResult: QuizGradingResult?,
    isBusy: Boolean,
    defaultLanguageCode: String,
    onEnroll: () -> Unit,
    onCompleteLesson: (lessonId: String, minutes: Int) -> Unit,
    onToggleSaveLesson: (AcademyLessonModel) -> Unit,
    onSubmitQuiz: (
        quiz: AcademyQuizModel,
        selectedOptions: Map<String, String>,
        matchingSelections: Map<String, Map<String, String>>,
        shortAnswers: Map<String, String>
    ) -> Unit,
    onClearQuizResult: () -> Unit,
    onClaimCertificate: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = remember(defaultLanguageCode) {
        val lang = AppLanguage.entries.firstOrNull { it.code.equals(defaultLanguageCode, ignoreCase = true) }
            ?: AppLanguage.ENGLISH
        AppStringsExtended.get(lang)
    }
    val publishedLessons = remember(course) {
        course.lessons.filter { it.publicationStatus == "Published" }.ifEmpty { course.lessons }
    }
    var selectedLessonIndex by remember(course.id) { mutableIntStateOf(0) }
    var showQuizView by remember(course.id) { mutableStateOf(false) }
    var selectedLang by remember(course.id, defaultLanguageCode) { mutableStateOf(defaultLanguageCode) }

    val completedIds = remember(lessonStates, publishedLessons) {
        publishedLessons.map { it.id }.filter { lessonStates[it]?.isCompleted == true }.toSet()
    }
    val passedQuizIds = remember(quizAttempts) {
        quizAttempts.filter { it.passed }.map { it.quizId }.toSet()
    }
    val certEligible = LearningAcademyCatalog.canIssueCertificate(course, completedIds, passedQuizIds)
    val progressPct = if (publishedLessons.isEmpty()) 0 else ((completedIds.size * 100) / publishedLessons.size)

    BackHandler {
        if (showQuizView) {
            showQuizView = false
            onClearQuizResult()
        } else {
            onBack()
        }
    }

    if (showQuizView) {
        AcademyQuizRunnerScreen(
            course = course,
            quiz = course.quiz,
            latestResult = latestQuizResult,
            isBusy = isBusy,
            onSubmit = { sel, matchMap, shortMap ->
                onSubmitQuiz(course.quiz, sel, matchMap, shortMap)
            },
            onJumpToLesson = { lessonId ->
                val idx = publishedLessons.indexOfFirst { it.id == lessonId }
                if (idx >= 0) selectedLessonIndex = idx
                showQuizView = false
                onClearQuizResult()
            },
            onBack = {
                showQuizView = false
                onClearQuizResult()
            }
        )
        return
    }

    val currentLesson = publishedLessons.getOrNull(selectedLessonIndex)

    fun exportCourseNotes() {
        val notes = buildString {
            appendLine("AgriSmart AI Learning Academy — ${course.title}")
            appendLine("Category: ${course.categoryName} | Difficulty: ${course.difficultyLevel}")
            appendLine("Instructor: ${course.instructorName} (${course.instructorCredentials})")
            appendLine("\nLearning Objectives:")
            course.objectives.forEach { appendLine("• $it") }
            publishedLessons.forEachIndexed { idx, l ->
                appendLine("\n--- Lesson ${idx + 1}: ${l.title} ---")
                appendLine(l.writtenContent)
                appendLine("Steps:\n" + l.steps.mapIndexed { i, st -> "${i + 1}. $st" }.joinToString("\n"))
                appendLine("Practical Examples:\n" + l.practicalExamples.joinToString("\n• ", prefix = "• "))
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AgriSmart Notes: ${course.title}")
            putExtra(Intent.EXTRA_TEXT, notes)
        }
        context.startActivity(Intent.createChooser(intent, "Share / Download Course Notes"))
    }

    Scaffold(
        topBar = {
            AgriSubTopBar(
                title = course.categoryName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { exportCourseNotes() }) {
                        Icon(Icons.Default.Download, contentDescription = "Export course notes")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Course header & enrollment card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(text = course.difficultyLevel)
                            TagPill(
                                text = "${course.estimatedDurationMinutes} min",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            TagPill(
                                text = "Pass ${course.passingScorePct}%",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(course.title, style = MaterialTheme.typography.headlineSmall)
                        Text(course.description, style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                "${course.instructorName} • ${course.instructorCredentials}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressPct / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                        Text(
                            "${completedIds.size}/${publishedLessons.size} published lessons completed ($progressPct%)",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onEnroll,
                                modifier = Modifier.weight(1f).testTag("enroll_course_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (enrollment == null) ext.enrollAction else "${ext.enrollAction} (${enrollment.status})")
                            }
                            OutlinedButton(
                                onClick = { showQuizView = true },
                                modifier = Modifier.weight(1f).testTag("open_course_quiz_button")
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${ext.courseQuizLabel} (${course.quiz.questions.size})")
                            }
                        }
                    }
                }
            }

            // Objectives & References
            item {
                GuideSectionCard(
                    title = "Course Learning Objectives",
                    body = course.objectives.joinToString("\n• ", prefix = "• ")
                )
            }

            if (course.references.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Reputable Institutional References", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            course.references.forEach { ref ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${ref.referenceTitle} (${ref.sourceOrganization})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Reviewed: ${ref.reviewDate} • Status: ${ref.verificationStatus} • Author: ${ref.author}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (ref.sourceUrl.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ref.sourceUrl))) } },
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(ref.sourceUrl, maxLines = 1)
                                        }
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }

            // Multilingual switcher (keeps original text intact)
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    listOf("en" to "English (Original)", "sw" to "Kiswahili", "fr" to "Français", "es" to "Español").forEach { (code, label) ->
                        FilterChip(
                            selected = selectedLang == code,
                            onClick = { selectedLang = code },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Module & lesson pills
            item {
                Text("Course Modules & Lessons", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    publishedLessons.forEachIndexed { idx, l ->
                        val done = l.id in completedIds
                        FilterChip(
                            selected = selectedLessonIndex == idx,
                            onClick = { selectedLessonIndex = idx },
                            leadingIcon = if (done) {
                                { Icon(Icons.Default.CheckCircle, contentDescription = "Completed", modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text("${idx + 1}. ${l.title.take(28)}") }
                        )
                    }
                }
            }

            // Active Lesson Content
            if (currentLesson != null) {
                val lessonState = lessonStates[currentLesson.id]
                val isDone = lessonState?.isCompleted == true
                val isSaved = lessonState?.isSaved == true

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TagPill(text = currentLesson.moduleTitle)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${currentLesson.durationMinutes} min", style = MaterialTheme.typography.labelSmall)
                                    IconButton(onClick = { onToggleSaveLesson(currentLesson) }) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Save lesson",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Text(currentLesson.title, style = MaterialTheme.typography.titleLarge)
                            Text(currentLesson.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            val translation = if (selectedLang != "en") currentLesson.translations[selectedLang] else null
                            if (translation != null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TagPill(text = "Translated (${selectedLang.uppercase()}) • Original preserved below")
                                        Text(translation.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(translation.summary, style = MaterialTheme.typography.bodySmall)
                                        Text("Key Note: ${translation.keyPointsNote}", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else if (selectedLang != "en") {
                                SafetyNoticeCard(
                                    text = "No verified ${selectedLang.uppercase()} translation stored for this lesson yet; showing original English agricultural reference text.",
                                    isWarning = false
                                )
                            }

                            GuideSectionCard("Core Lesson Content", currentLesson.writtenContent)

                            if (currentLesson.diagramSteps.isNotEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Visual Field Workflow Diagram", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        currentLesson.diagramSteps.forEachIndexed { idx, stepLabel ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = MaterialTheme.shapes.small,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Step ${idx + 1}: $stepLabel",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                )
                                            }
                                            if (idx < currentLesson.diagramSteps.lastIndex) {
                                                Icon(
                                                    Icons.Default.ArrowDownward,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.align(Alignment.CenterHorizontally).size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            currentLesson.table?.let { tbl ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(tbl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            tbl.headers.forEach { h ->
                                                Text(h, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            }
                                        }
                                        HorizontalDivider()
                                        tbl.rows.forEach { row ->
                                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                                row.forEach { cell ->
                                                    Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            GuideSectionCard("Step-by-Step Practical Guide", currentLesson.steps.mapIndexed { i, st -> "${i + 1}. $st" }.joinToString("\n"))
                            GuideSectionCard("Kenya & International Practical Examples", currentLesson.practicalExamples.joinToString("\n• ", prefix = "• "))
                            GuideSectionCard("Key Takeaways", currentLesson.keyPoints.joinToString("\n• ", prefix = "• "))
                            GuideSectionCard("Self-Review Questions & Further Reading", (currentLesson.reviewQuestions + currentLesson.furtherReading).joinToString("\n• ", prefix = "• "))

                            if (currentLesson.media.isNotEmpty()) {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Multimedia, Transcripts & Licenses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        currentLesson.media.forEach { m ->
                                            TagPill(text = "${m.mediaType.uppercase()} • ${m.licenseAttribution}")
                                            Text(m.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            if (m.captionText.isNotBlank()) Text("Caption: ${m.captionText}", style = MaterialTheme.typography.bodySmall)
                                            if (m.transcriptText.isNotBlank()) Text("Transcript: ${m.transcriptText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { onCompleteLesson(currentLesson.id, currentLesson.durationMinutes) },
                                modifier = Modifier.fillMaxWidth().testTag("complete_lesson_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isDone) "Lesson Completed (Log Study Again)" else "Mark Lesson Completed")
                            }
                        }
                    }
                }
            }

            // Certificate eligibility & claiming section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (certificate != null && certificate.status == "issued") {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Course Completion Certificate", style = MaterialTheme.typography.titleMedium)
                        }
                        if (certificate != null && certificate.status == "issued") {
                            Text("Issued Reference: ${certificate.certificateRef}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Learner: ${certificate.learnerDisplayName} • Completed: ${certificate.completionDate}", style = MaterialTheme.typography.bodySmall)
                            Text(LearningAcademyCatalog.PLATFORM_CERT_DISCLAIMER, style = MaterialTheme.typography.labelSmall)
                        } else {
                            Text(
                                "Requirement: Complete all ${publishedLessons.size} published lessons AND score ≥${course.passingScorePct}% on the course assessment.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = onClaimCertificate,
                                enabled = certEligible,
                                modifier = Modifier.fillMaxWidth().testTag("claim_certificate_button")
                            ) {
                                Text(if (certEligible) "Claim Completion Certificate" else "Complete Lessons & Pass Quiz to Unlock")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AcademyQuizRunnerScreen(
    course: AcademyCourseModel,
    quiz: AcademyQuizModel,
    latestResult: QuizGradingResult?,
    isBusy: Boolean,
    onSubmit: (
        selectedOptions: Map<String, String>,
        matchingSelections: Map<String, Map<String, String>>,
        shortAnswers: Map<String, String>
    ) -> Unit,
    onJumpToLesson: (String) -> Unit,
    onBack: () -> Unit
) {
    var randomizeOrder by remember(quiz.id) { mutableStateOf(quiz.randomizeQuestions) }
    val questions = remember(quiz.id, randomizeOrder) {
        if (randomizeOrder) quiz.questions.shuffled() else quiz.questions
    }
    val selectedOptions = remember(quiz.id) { mutableStateMapOf<String, String>() }
    val matchingSelections = remember(quiz.id) { mutableStateMapOf<String, Map<String, String>>() }
    val shortAnswers = remember(quiz.id) { mutableStateMapOf<String, String>() }

    Scaffold(
        topBar = { AgriSubTopBar(title = quiz.title, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SafetyNoticeCard(
                    text = "Pass requirement: ${quiz.passingScorePct}% • Correct answers remain hidden until you submit.",
                    isWarning = false
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Randomize Question Order", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = randomizeOrder, onCheckedChange = { randomizeOrder = it })
                }
            }

            items(questions, key = { it.id }) { q ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagPill(text = q.type.label)
                        Text(q.prompt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        when (q.type) {
                            AcademyQuestionType.SHORT_ANSWER -> {
                                OutlinedTextField(
                                    value = shortAnswers[q.id].orEmpty(),
                                    onValueChange = { shortAnswers[q.id] = it },
                                    label = { Text("Your concise answer") },
                                    modifier = Modifier.fillMaxWidth().testTag("quiz_short_${q.id}")
                                )
                            }
                            AcademyQuestionType.MATCHING -> {
                                val currentMap = matchingSelections[q.id].orEmpty()
                                q.options.forEach { leftItem ->
                                    Text("Match '${leftItem.label}':", style = MaterialTheme.typography.labelLarge)
                                    q.matchingTargets.forEach { target ->
                                        val chosen = currentMap[leftItem.label] == target
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    matchingSelections[q.id] = currentMap + (leftItem.label to target)
                                                }
                                        ) {
                                            RadioButton(
                                                selected = chosen,
                                                onClick = { matchingSelections[q.id] = currentMap + (leftItem.label to target) }
                                            )
                                            Text(target, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            else -> {
                                q.options.forEach { opt ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedOptions[q.id] = opt.id }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        RadioButton(
                                            selected = selectedOptions[q.id] == opt.id,
                                            onClick = { selectedOptions[q.id] = opt.id }
                                        )
                                        Text(opt.label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onSubmit(selectedOptions.toMap(), matchingSelections.toMap(), shortAnswers.toMap()) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("submit_academy_quiz_button")
                ) {
                    Text(if (isBusy) "Grading..." else "Submit Assessment")
                }
            }

            if (latestResult != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (latestResult.passed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (latestResult.passed) {
                                    "Passed: ${latestResult.scorePct}% (${latestResult.pointsEarned}/${latestResult.pointsTotal})"
                                } else {
                                    "Score: ${latestResult.scorePct}% — Need ${quiz.passingScorePct}% to pass"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            latestResult.feedbackItems.forEach { fb ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = (if (fb.isCorrect) "✓ " else "✗ ") + fb.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(fb.explanation, style = MaterialTheme.typography.bodySmall)
                                    if (!fb.isCorrect && fb.recommendedLessonId.isNotBlank()) {
                                        OutlinedButton(onClick = { onJumpToLesson(fb.recommendedLessonId) }) {
                                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Review Linked Lesson")
                                        }
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
