package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.data.catalog.AcademyCourseModel
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.catalog.WorkflowLinker
import com.example.data.export.CertificatePdfExporter
import com.example.data.export.QrCodeEncoder
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLearningPathEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AcademyQuizAttemptEntity
import com.example.data.local.FarmerProfile
import com.example.i18n.AppStringsExtended
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademyTutorTab(
    profile: FarmerProfile,
    tutorAnswer: String?,
    isBusy: Boolean,
    publishedCourses: List<AcademyCourseModel>,
    onAskTutor: (question: String, level: String) -> Unit,
    onOpenCourse: (AcademyCourseModel) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var level by remember(profile.experienceLevel) {
        mutableStateOf(
            when {
                profile.experienceLevel.contains("begin", ignoreCase = true) -> "Beginner"
                profile.experienceLevel.contains("adv", ignoreCase = true) || profile.experienceLevel.contains("10", ignoreCase = true) -> "Advanced"
                else -> "Intermediate"
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("AI Agricultural Tutor", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "Ask practical farming questions adapted to your experience (${profile.experienceLevel}) and context (${profile.region}, ${profile.country}). AI responses distinguish established practices from location-specific suggestions.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                            FilterChip(
                                selected = level == lvl,
                                onClick = { level = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Starter Questions", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LearningAcademyCatalog.tutorStarterQuestions.forEach { prompt ->
                    FilterChip(
                        selected = question == prompt,
                        onClick = {
                            question = prompt
                            onAskTutor(prompt, level)
                        },
                        label = { Text(prompt) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Ask the AI Agricultural Tutor") },
                placeholder = { Text("e.g., How do I understand soil pH or prepare a tomato nursery?") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("academy_tutor_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onAskTutor(question, level) },
                enabled = !isBusy && question.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("ask_academy_tutor_button")
            ) {
                Text(if (isBusy) "Thinking..." else "Ask AI Tutor ($level)")
            }
        }

        if (!tutorAnswer.isNullOrBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("academy_tutor_answer_card"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagPill(text = "AI-Generated Educational Guidance • $level")
                        Text(tutorAnswer, style = MaterialTheme.typography.bodyMedium)
                        HorizontalDivider()
                        Text("Related Academy Courses", style = MaterialTheme.typography.labelLarge)
                        publishedCourses.take(3).forEach { c ->
                            OutlinedButton(onClick = { onOpenCourse(c) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Open: ${c.title}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademyPathsTab(
    publishedCourses: List<AcademyCourseModel>,
    customPaths: List<AcademyLearningPathEntity>,
    onSaveCustomPath: (title: String, targetLevel: String, interestTag: String, courseIds: List<String>) -> Unit,
    onOpenCourse: (AcademyCourseModel) -> Unit
) {
    var selectedLevel by remember { mutableStateOf("Beginner") }
    val selectedInterests = remember { mutableStateListOf("Crop Farming") }
    var customTitle by remember { mutableStateOf("") }
    val pickedCourseIds = remember { mutableStateListOf<String>() }

    val recommended = remember(selectedLevel, selectedInterests.toList(), publishedCourses) {
        LearningAcademyCatalog.recommendPaths(
            interests = selectedInterests.toSet(),
            experienceLevel = selectedLevel,
            publishedCourses = publishedCourses
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Personalized Learning Paths",
                subtitle = "Structured sequences built strictly from published academy courses"
            )
            Text("Your Level", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                    FilterChip(selected = selectedLevel == lvl, onClick = { selectedLevel = lvl }, label = { Text(lvl) })
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Focus Interests", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LearningAcademyCatalog.categories.forEach { cat ->
                    val active = cat.name in selectedInterests
                    FilterChip(
                        selected = active,
                        onClick = { if (active) selectedInterests.remove(cat.name) else selectedInterests.add(cat.name) },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        items(recommended, key = { it.slug }) { path ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagPill(text = path.targetLevel)
                        TagPill(text = path.interestTag, containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Text(path.title, style = MaterialTheme.typography.titleMedium)
                    Text(path.description, style = MaterialTheme.typography.bodySmall)
                    path.courseIds.forEachIndexed { idx, cid ->
                        val course = publishedCourses.firstOrNull { it.id == cid }
                        if (course != null) {
                            OutlinedButton(
                                onClick = { onOpenCourse(course) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Step ${idx + 1}: ${course.title}")
                            }
                        }
                    }
                }
            }
        }

        if (customPaths.isNotEmpty()) {
            item {
                SectionHeader(title = "Your Custom Learning Paths")
            }
            items(customPaths, key = { it.slug }) { cp ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TagPill(text = "Custom • ${cp.targetLevel}")
                        Text(cp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val ids = cp.courseIdsCsv.split(",").filter { it.isNotBlank() }
                        ids.forEach { cid ->
                            publishedCourses.firstOrNull { it.id == cid }?.let { c ->
                                TextButtonCourseRow(course = c, onClick = { onOpenCourse(c) })
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Build Custom Learning Path", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Custom Path Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    publishedCourses.forEach { c ->
                        val checked = c.id in pickedCourseIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (checked) pickedCourseIds.remove(c.id) else pickedCourseIds.add(c.id)
                            }
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { if (checked) pickedCourseIds.remove(c.id) else pickedCourseIds.add(c.id) }
                            )
                            Text("${c.title} (${c.difficultyLevel})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Button(
                        onClick = {
                            onSaveCustomPath(
                                customTitle,
                                selectedLevel,
                                selectedInterests.firstOrNull() ?: "Crop Farming",
                                pickedCourseIds.toList()
                            )
                            customTitle = ""
                            pickedCourseIds.clear()
                        },
                        enabled = customTitle.isNotBlank() && pickedCourseIds.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Custom Learning Path")
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonCourseRow(course: AcademyCourseModel, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text(course.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademyProgressCertsTab(
    profile: FarmerProfile,
    enrollments: List<AcademyEnrollmentEntity>,
    lessonStates: List<AcademyLessonStateEntity>,
    quizAttempts: List<AcademyQuizAttemptEntity>,
    certificates: List<AcademyCertificateEntity>,
    latestCertVerification: String?,
    isBusy: Boolean,
    onVerifyCertificate: (String) -> Unit,
    onUpdateNotificationPrefs: (reminders: Boolean, newCourses: Boolean) -> Unit
) {
    val context = LocalContext.current
    val ext = AppStringsExtended.get(profile.language)
    var verifyInput by remember { mutableStateOf("") }

    val completedLessonsCount = lessonStates.count { it.isCompleted }
    val completedCoursesCount = enrollments.count { it.status == "completed" }
    val passedQuizzesCount = quizAttempts.count { it.passed }
    val totalMinutes = enrollments.sumOf { it.learningMinutesRecorded }.coerceAtLeast(lessonStates.sumOf { it.timeSpentSeconds } / 60)

    // Real streak calculation from UTC day timestamps in lessonStates
    val streakDays = remember(lessonStates) {
        WorkflowLinker.calculateAcademyStreakDays(lessonStates)
    }

    val earnedBadges = remember(completedLessonsCount, passedQuizzesCount, certificates) {
        buildList {
            if (completedLessonsCount >= 1) add("First Lesson Completed")
            if (passedQuizzesCount >= 1) add("Assessment Achiever")
            if (certificates.any { it.status == "issued" }) add("Academy Graduate")
            if (streakDays >= 3) add("3-Day Study Streak")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = ext.academyTabProgress, subtitle = "Real recorded completions, quiz scores & study time")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProgressMiniCard("Enrolled", "${enrollments.size}", Modifier.weight(1f))
                ProgressMiniCard("Done", "$completedCoursesCount", Modifier.weight(1f))
                ProgressMiniCard(ext.certificatesLabel, "${certificates.count { it.status == "issued" }}", Modifier.weight(1f))
                ProgressMiniCard(ext.streakLabel, "${streakDays}d", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Recorded Learning Time: $totalMinutes min • Passed Quizzes: $passedQuizzesCount", style = MaterialTheme.typography.bodySmall)
        }

        if (earnedBadges.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Achievement Badges", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            earnedBadges.forEach { TagPill(text = it) }
                        }
                    }
                }
            }
        }

        if (enrollments.isNotEmpty()) {
            item { Text("Active & Completed Courses", style = MaterialTheme.typography.titleMedium) }
            items(enrollments, key = { it.courseId }) { enr ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(enr.courseTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = enr.status.uppercase())
                        }
                        LinearProgressIndicator(
                            progress = { enr.progressPct / 100f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small)
                        )
                        Text("${enr.progressPct}% complete • ${enr.learningMinutesRecorded} min studied", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Certificates
        item {
            SectionHeader(title = "Certificates", subtitle = "Issued only upon completing lessons & passing course quizzes")
            SafetyNoticeCard(text = LearningAcademyCatalog.PLATFORM_CERT_DISCLAIMER, isWarning = false)
        }

        if (certificates.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Certificates Earned Yet",
                    subtitle = "Complete all published lessons and pass the course quiz inside any course to earn a verifiable certificate."
                )
            }
        } else {
            items(certificates, key = { it.certificateRef }) { cert ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("certificate_card_${cert.certificateRef}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(cert.issuingPlatform, style = MaterialTheme.typography.labelLarge)
                            }
                            TagPill(text = cert.status.uppercase())
                        }
                        Text(cert.courseTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Awarded to: ${cert.learnerDisplayName}", style = MaterialTheme.typography.bodyMedium)
                        Text("Completion Date: ${cert.completionDate} • Ref: ${cert.certificateRef}", style = MaterialTheme.typography.labelSmall)

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CertificateQrPreview(
                                    seedText = cert.verificationUrl.ifBlank { cert.certificateRef },
                                    modifier = Modifier.size(84.dp)
                                )
                                Text(ext.scanToVerify, style = MaterialTheme.typography.labelSmall)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Verification Code: ${cert.verificationCode}", style = MaterialTheme.typography.labelSmall)
                                Text(cert.verificationUrl, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                                Button(
                                    onClick = {
                                        CertificatePdfExporter.exportCertificatePdf(context, cert)
                                            .onSuccess { pdf -> CertificatePdfExporter.shareCertificatePdf(context, pdf, cert) }
                                            .onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    "Could not export PDF: ${err.message}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("export_pdf_cert_${cert.certificateRef}")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(ext.exportPdfCert)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "AgriSmart AI Learning Academy Certificate\nLearner: ${cert.learnerDisplayName}\nCourse: ${cert.courseTitle}\nDate: ${cert.completionDate}\nRef: ${cert.certificateRef}\nVerify: ${cert.verificationUrl}\n${LearningAcademyCatalog.PLATFORM_CERT_DISCLAIMER}"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Certificate"))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(ext.shareCertText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Public Verification Lookup
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Verify a Certificate", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = verifyInput,
                        onValueChange = { verifyInput = it },
                        label = { Text("Certificate Reference (e.g. AGRI-ACAD-2026-...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("verify_cert_input")
                    )
                    Button(
                        onClick = { onVerifyCertificate(verifyInput) },
                        enabled = !isBusy && verifyInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("verify_cert_button")
                    ) {
                        Text("Lookup Certificate Status")
                    }
                    if (!latestCertVerification.isNullOrBlank()) {
                        SafetyNoticeCard(text = latestCertVerification, isWarning = false)
                    }
                }
            }
        }

        // Opt-in Learning Notification Settings
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Learning Notification Preferences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Incomplete Course Reminders", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = profile.academyRemindersEnabled,
                            onCheckedChange = { onUpdateNotificationPrefs(it, profile.academyNewCoursesEnabled) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("New Course Alerts", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = profile.academyNewCoursesEnabled,
                            onCheckedChange = { onUpdateNotificationPrefs(profile.academyRemindersEnabled, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun CertificateQrPreview(seedText: String, modifier: Modifier = Modifier) {
    val matrix = remember(seedText) { QrCodeEncoder.encode(seedText) }
    val fg = androidx.compose.ui.graphics.Color.Black
    val bg = androidx.compose.ui.graphics.Color.White
    Canvas(modifier = modifier) {
        drawRect(color = bg)
        val count = matrix.size
        val quietModules = 2f
        val cell = size.width / (count + quietModules * 2f)
        val offset = quietModules * cell
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (matrix[r][c]) {
                    drawRect(
                        color = fg,
                        topLeft = Offset(offset + c * cell, offset + r * cell),
                        size = Size(cell + 0.5f, cell + 0.5f)
                    )
                }
            }
        }
    }
}

