package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayLesson
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.AcademyCatalog
import com.example.data.catalog.AcademyLesson
import com.example.data.catalog.KnowledgeArticleItem
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.catalog.QuizQuestion
import com.example.data.local.AppLanguage
import com.example.data.local.CustomCourseEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.SavedLessonEntity
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill

@Composable
fun AcademyScreen(
    language: AppLanguage,
    farmerName: String,
    progressMap: Map<String, LessonProgressEntity>,
    customCourses: List<CustomCourseEntity>,
    savedLessons: List<SavedLessonEntity>,
    knowledgeArticles: List<KnowledgeArticleEntity>,
    onCompleteLesson: (lessonId: String, score: Int, total: Int) -> Unit,
    onDeleteSavedLesson: (Long) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedLevel by remember { mutableStateOf("All") }
    var selectedLesson by remember { mutableStateOf<AcademyLesson?>(null) }
    var selectedArticle by remember { mutableStateOf<KnowledgeArticleItem?>(null) }
    var kbCategory by remember { mutableStateOf("All") }
    var kbQuery by remember { mutableStateOf("") }

    val mergedLessons = remember(customCourses) {
        val cmsLessons = customCourses.map { c ->
            AcademyLesson(
                id = "cms_${c.id}",
                trackName = c.trackName,
                title = c.title,
                durationMinutes = 8,
                objectives = listOf("Master ${c.trackName} fundamentals at ${c.level} level"),
                explanation = c.explanation,
                practicalExample = c.practicalExample,
                steps = listOf("Apply local field assessment", "Follow verified ${c.sourceCitation} guidelines"),
                commonMistakes = listOf("Skipping soil & water checks before planting"),
                keyTakeaways = listOf("Verify local conditions and keep records"),
                quiz = listOf(
                    QuizQuestion(
                        "What verified source backs this CMS course?",
                        listOf(c.sourceCitation, "Unverified rumour", "Guesswork"),
                        0,
                        "Course material cites ${c.sourceCitation}."
                    )
                ),
                level = c.level,
                sourceCitation = c.sourceCitation,
                swahiliSummary = c.swahiliSummary
            )
        }
        val leveledCatalog = AcademyCatalog.allLessons.mapIndexed { idx, l ->
            val lvl = when (idx % 3) {
                0 -> "Beginner"
                1 -> "Intermediate"
                else -> "Advanced"
            }
            l.copy(level = lvl)
        }
        cmsLessons + leveledCatalog
    }

    val mergedKbArticles = remember(knowledgeArticles) {
        val dbItems = knowledgeArticles.map { a ->
            KnowledgeArticleItem(
                slug = a.slug,
                title = a.title,
                category = a.category,
                description = a.description,
                fullLesson = a.fullLesson,
                language = a.language,
                sourceOrganization = a.sourceOrganization,
                sourceUrl = a.sourceUrl,
                verificationStatus = a.verificationStatus,
                lastReviewedDate = a.lastReviewedDate
            )
        }
        dbItems + KnowledgeBaseCatalog.articles
    }

    if (selectedLesson != null) {
        BackHandler { selectedLesson = null }
        LessonDetailScreen(
            lesson = selectedLesson!!,
            farmerName = farmerName,
            isSwahili = isSw,
            existingProgress = progressMap[selectedLesson!!.id],
            onSubmitQuiz = { score, total ->
                onCompleteLesson(selectedLesson!!.id, score, total)
            },
            onBack = { selectedLesson = null }
        )
        return
    }

    if (selectedArticle != null) {
        BackHandler { selectedArticle = null }
        KnowledgeArticleDetailScreen(
            article = selectedArticle!!,
            onBack = { selectedArticle = null }
        )
        return
    }

    val filteredLessons = remember(mergedLessons, selectedLevel) {
        mergedLessons.filter { selectedLevel == "All" || it.level == selectedLevel }
    }
    val filteredKb = remember(mergedKbArticles, kbCategory, kbQuery) {
        mergedKbArticles.filter { a ->
            val catOk = kbCategory == "All" || a.category.equals(kbCategory, ignoreCase = true)
            val qOk = kbQuery.isBlank() ||
                a.title.contains(kbQuery, ignoreCase = true) ||
                a.description.contains(kbQuery, ignoreCase = true) ||
                a.sourceOrganization.contains(kbQuery, ignoreCase = true)
            catOk && qOk
        }
    }
    val completedCount = progressMap.values.count { it.completed }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navAcademy, onBack = onBack)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (isSw) "Kozi (${mergedLessons.size})" else "Courses (${mergedLessons.size})") }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (isSw) "Maarifa (${mergedKbArticles.size})" else "Knowledge Base") }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(if (isSw) "Maktaba (${savedLessons.size})" else "Saved (${savedLessons.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            Image(
                                painter = painterResource(id = R.drawable.img_academy_banner),
                                contentDescription = "Modern agricultural greenhouse training",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(MaterialTheme.shapes.large)
                            )
                        }

                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            if (isSw) "Maendeleo ya Chuo" else "Academy Progress & Certificates",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            "$completedCount / ${mergedLessons.size} completed",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (mergedLessons.isEmpty()) 0f else completedCount.toFloat() / mergedLessons.size },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("All", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                                    FilterChip(
                                        selected = selectedLevel == lvl,
                                        onClick = { selectedLevel = lvl },
                                        label = { Text(lvl) }
                                    )
                                }
                            }
                        }

                        items(filteredLessons, key = { it.id }) { lesson ->
                            val prog = progressMap[lesson.id]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedLesson = lesson }
                                    .testTag("lesson_card_${lesson.id}"),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (prog?.completed == true) Icons.Default.CheckCircle else Icons.Default.PlayLesson,
                                        contentDescription = null,
                                        tint = if (prog?.completed == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TagPill(text = lesson.trackName)
                                            TagPill(
                                                text = lesson.level,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Source: ${lesson.sourceCitation} • ${lesson.durationMinutes} min",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (prog?.completed == true) {
                                            Text(
                                                "Certificate Earned • Quiz: ${prog.quizScore}/${prog.totalQuestions}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            SafetyNoticeCard(
                                text = "Source & Verification Tracking: Every guide lists its originating institution (KALRO, FAO, Egerton, JKUAT, Ministry of Agriculture), reference portal, verification status, and last review date.",
                                isWarning = false
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = kbQuery,
                                onValueChange = { kbQuery = it },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                placeholder = { Text("Search verified-source guides...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KnowledgeBaseCatalog.categories.forEach { cat ->
                                    FilterChip(selected = kbCategory == cat, onClick = { kbCategory = cat }, label = { Text(cat) })
                                }
                            }
                        }
                        items(filteredKb, key = { it.slug }) { article ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedArticle = article },
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TagPill(text = article.category)
                                        TagPill(
                                            text = article.language.uppercase(),
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(article.description, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Source: ${article.sourceOrganization} • Reviewed: ${article.lastReviewedDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TagPill(
                                        text = article.verificationStatus,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (savedLessons.isEmpty()) {
                            item {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Personal Learning Library", style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(
                                            "Tap 'Save Lesson' on any answer in the AI Assistant to build your offline personal study library.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                        items(savedLessons, key = { it.id }) { saved ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TagPill(text = saved.category)
                                            TagPill(text = saved.sourceCitation, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, saved.title)
                                                        putExtra(Intent.EXTRA_TEXT, "${saved.title}\n\n${saved.content}")
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Share Saved Lesson"))
                                                }
                                            ) {
                                                Icon(Icons.Default.Download, contentDescription = "Share saved lesson")
                                            }
                                            IconButton(onClick = { onDeleteSavedLesson(saved.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete saved lesson")
                                            }
                                        }
                                    }
                                    Text(saved.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(saved.content, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KnowledgeArticleDetailScreen(
    article: KnowledgeArticleItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        topBar = { AgriSubTopBar(title = article.category, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill(text = article.verificationStatus)
                    TagPill(text = "Reviewed ${article.lastReviewedDate}", containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(article.title, style = MaterialTheme.typography.headlineSmall)
                Text("Source Organization: ${article.sourceOrganization}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            item { GuideSectionCard("Overview", article.description) }
            item { GuideSectionCard("Full Educational Lesson", article.fullLesson) }
            item {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.sourceUrl)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Reference Organization Portal (${article.sourceUrl})")
                }
            }
        }
    }
}

@Composable
private fun LessonDetailScreen(
    lesson: AcademyLesson,
    farmerName: String,
    isSwahili: Boolean,
    existingProgress: LessonProgressEntity?,
    onSubmitQuiz: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedAnswers = remember(lesson.id) { mutableStateMapOf<Int, Int>() }
    var submitted by remember(lesson.id) { mutableStateOf(false) }

    fun shareLearningNotes() {
        val noteText = buildString {
            appendLine("AgriSmart AI Learning Notes — ${lesson.title}")
            appendLine("Track: ${lesson.trackName} (${lesson.level})")
            appendLine("Source: ${lesson.sourceCitation}")
            appendLine("\nExplanation:\n${lesson.explanation}")
            appendLine("\nKiswahili Summary:\n${lesson.swahiliSummary}")
            appendLine("\nPractical Example:\n${lesson.practicalExample}")
            appendLine("\nSteps:\n" + lesson.steps.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n"))
            appendLine("\nKey Takeaways:\n" + lesson.keyTakeaways.joinToString("\n• ", prefix = "• "))
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AgriSmart Notes: ${lesson.title}")
            putExtra(Intent.EXTRA_TEXT, noteText)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Export / Save Learning Notes"))
    }

    Scaffold(
        topBar = {
            AgriSubTopBar(
                title = lesson.trackName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { shareLearningNotes() }) {
                        Icon(Icons.Default.Download, contentDescription = "Export learning notes")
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
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill(text = lesson.level)
                    TagPill(text = lesson.sourceCitation, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
            }

            if (existingProgress?.completed == true || submitted) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = "Certificate", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Certificate of Completion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Awarded to $farmerName for completing '${lesson.title}' (${lesson.level} Level).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item { GuideSectionCard("Learning Objectives", lesson.objectives.joinToString("\n• ", prefix = "• ")) }
            item { GuideSectionCard(if (isSwahili) "Maelezo (English)" else "Explanation", lesson.explanation) }
            item { GuideSectionCard("Muhtasari wa Kiswahili", lesson.swahiliSummary) }
            item { GuideSectionCard("African Field Example", lesson.practicalExample) }
            item { GuideSectionCard("Step-by-Step Guide", lesson.steps.mapIndexed { idx, step -> "${idx + 1}. $step" }.joinToString("\n")) }
            item { GuideSectionCard("Common Mistakes", lesson.commonMistakes.joinToString("\n• ", prefix = "• ")) }
            item { GuideSectionCard("Key Takeaways", lesson.keyTakeaways.joinToString("\n• ", prefix = "• ")) }

            item {
                OutlinedButton(
                    onClick = { shareLearningNotes() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download / Share Offline Learning Notes")
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Knowledge Test", style = MaterialTheme.typography.titleMedium)
                        lesson.quiz.forEachIndexed { qIdx, q ->
                            Text("${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall)
                            q.options.forEachIndexed { oIdx, option ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !submitted) { selectedAnswers[qIdx] = oIdx }
                                        .padding(vertical = 2.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedAnswers[qIdx] == oIdx,
                                        onClick = { if (!submitted) selectedAnswers[qIdx] = oIdx }
                                    )
                                    Text(option, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (submitted) {
                                val isCorrect = selectedAnswers[qIdx] == q.correctIndex
                                Text(
                                    text = (if (isCorrect) "Correct: " else "Review: ") + q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val score = lesson.quiz.indices.count { i -> selectedAnswers[i] == lesson.quiz[i].correctIndex }
                                submitted = true
                                onSubmitQuiz(score, lesson.quiz.size)
                            },
                            enabled = selectedAnswers.size == lesson.quiz.size,
                            modifier = Modifier.fillMaxWidth().testTag("submit_quiz_button")
                        ) {
                            Text(if (submitted) "Certificate Unlocked" else "Submit Test & Earn Certificate")
                        }
                    }
                }
            }
        }
    }
}
