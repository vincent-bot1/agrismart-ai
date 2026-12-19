package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.catalog.AcademyCourseModel
import com.example.data.catalog.AcademyLessonModel
import com.example.data.catalog.AcademyQuizModel
import com.example.data.catalog.AcademyReferenceSpec
import com.example.data.catalog.KnowledgeArticleItem
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.catalog.LearningAcademyCourses
import com.example.data.catalog.QuizGradingResult
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyCourseRecordEntity
import com.example.data.local.AcademyDiscussionEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLearningPathEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AcademyQuizAttemptEntity
import com.example.data.local.AppLanguage
import com.example.data.local.CustomCourseEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.SavedLessonEntity
import com.example.data.neon.AdminAcademyStatsDto
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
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
    onBack: (() -> Unit)? = null,
    profile: FarmerProfile = FarmerProfile(language = language, fullName = farmerName),
    academyCourses: List<AcademyCourseRecordEntity> = emptyList(),
    academyEnrollments: List<AcademyEnrollmentEntity> = emptyList(),
    academyLessonStates: List<AcademyLessonStateEntity> = emptyList(),
    academyQuizAttempts: List<AcademyQuizAttemptEntity> = emptyList(),
    academyCertificates: List<AcademyCertificateEntity> = emptyList(),
    academyLearningPaths: List<AcademyLearningPathEntity> = emptyList(),
    academyDiscussions: List<AcademyDiscussionEntity> = emptyList(),
    adminAcademyStats: AdminAcademyStatsDto = AdminAcademyStatsDto(),
    isAcademyBusy: Boolean = false,
    tutorAnswer: String? = null,
    latestQuizResult: QuizGradingResult? = null,
    latestCertVerification: String? = null,
    aiDraftPreview: String? = null,
    onSyncAcademy: () -> Unit = {},
    onEnrollCourse: (courseId: String, courseTitle: String) -> Unit = { _, _ -> },
    onCompleteCourseLesson: (courseId: String, courseTitle: String, lessonId: String, totalLessons: Int, minutes: Int) -> Unit = { _, _, lid, _, _ ->
        onCompleteLesson(lid, 1, 1)
    },
    onToggleSaveCourseLesson: (courseId: String, lessonId: String, lessonTitle: String, summary: String) -> Unit = { _, _, _, _ -> },
    onSubmitCourseQuiz: (
        courseId: String,
        courseTitle: String,
        quiz: AcademyQuizModel,
        selectedOptions: Map<String, String>,
        matchingSelections: Map<String, Map<String, String>>,
        shortAnswers: Map<String, String>
    ) -> Unit = { _, _, _, _, _, _ -> },
    onClearQuizResult: () -> Unit = {},
    onClaimCertificate: (AcademyCourseModel) -> Unit = {},
    onVerifyCertificate: (String) -> Unit = {},
    onSaveCustomPath: (String, String, String, List<String>) -> Unit = { _, _, _, _ -> },
    onAskTutor: (String, String) -> Unit = { _, _ -> },
    onCreateDiscussion: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onReplyDiscussion: (AcademyDiscussionEntity, String) -> Unit = { _, _ -> },
    onMarkHelpfulDiscussion: (AcademyDiscussionEntity) -> Unit = {},
    onReportDiscussion: (AcademyDiscussionEntity, String) -> Unit = { _, _ -> },
    onUpdateAcademyNotificationPrefs: (Boolean, Boolean) -> Unit = { _, _ -> },
    onAdminUpsertCourse: (String, String, String, String, Int, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onAdminGenerateAiDraft: (String, String, String) -> Unit = { _, _, _ -> },
    onAdminReviewCourse: (String, String) -> Unit = { _, _ -> },
    onAdminModerateDiscussion: (AcademyDiscussionEntity, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onAdminRevokeCertificate: (String, String) -> Unit = { _, _ -> },
    initialCourseId: String? = null,
    onClearInitialCourse: () -> Unit = {}
) {
    val context = LocalContext.current
    val s = AppStrings.get(language)
    val ext = AppStringsExtended.get(language)
    val isSw = language == AppLanguage.SWAHILI
    val canAccessStudio = profile.isAdminRole || profile.userRole in listOf("administrator", "content_editor", "agricultural_expert")

    val tabPairs = remember(canAccessStudio, savedLessons.size, ext) {
        buildList {
            add("Home" to ext.academyTabHome)
            add("Courses" to ext.academyTabCourses)
            add("Paths" to ext.academyTabPaths)
            add("AI Tutor" to ext.academyTabTutor)
            add("Progress & Certs" to ext.academyTabProgress)
            add("Community" to ext.academyTabCommunity)
            add("Knowledge Base" to ext.academyTabKb)
            add("Saved" to "${ext.academyTabSaved} (${savedLessons.size})")
            if (canAccessStudio) add("Studio" to ext.academyTabStudio)
        }
    }
    val tabTitles = tabPairs.map { it.first }

    var activeTab by remember { mutableIntStateOf(0) }
    var selectedCategorySlug by remember { mutableStateOf("all") }
    var selectedLevel by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCourse by remember { mutableStateOf<AcademyCourseModel?>(null) }
    var selectedArticle by remember { mutableStateOf<KnowledgeArticleItem?>(null) }
    var kbCategory by remember { mutableStateOf("All") }
    var kbQuery by remember { mutableStateOf("") }

    val publishedCourses = remember(academyCourses, customCourses) {
        val dbCourses = academyCourses
            .filter { it.publicationStatus == "Published" }
            .map { rec ->
                AcademyCourseModel(
                    id = rec.courseId,
                    slug = rec.slug,
                    title = rec.title,
                    description = rec.description,
                    categorySlug = rec.categorySlug,
                    categoryName = rec.categoryName,
                    difficultyLevel = rec.difficultyLevel,
                    objectives = listOf(rec.description.ifBlank { "Apply practical ${rec.categoryName} methods" }),
                    estimatedDurationMinutes = rec.estimatedDurationMinutes,
                    instructorName = rec.instructorName,
                    instructorCredentials = rec.instructorCredentials,
                    passingScorePct = rec.passingScorePct,
                    publicationStatus = rec.publicationStatus,
                    isAiAssistedDraft = rec.isAiAssistedDraft,
                    lessons = listOf(
                        AcademyLessonModel(
                            id = "${rec.courseId}-l1",
                            moduleTitle = "Module 1: Core Lesson",
                            title = rec.lessonTitle.ifBlank { rec.title },
                            summary = rec.description,
                            durationMinutes = rec.estimatedDurationMinutes,
                            writtenContent = rec.lessonContent.ifBlank { rec.description },
                            diagramSteps = listOf("Observe Farm Site", "Prepare Inputs", "Apply Practice", "Record Outcome"),
                            steps = listOf("Assess soil, water and season", "Apply recommended practice safely"),
                            practicalExamples = listOf("Local smallholder adaptation using ${rec.referenceOrg} guidance."),
                            keyPoints = listOf("Keep written records and verify inputs"),
                            reviewQuestions = listOf("How does this practice apply to your farm block?"),
                            furtherReading = listOf(rec.referenceOrg)
                        )
                    ),
                    quiz = AcademyQuizModel(
                        id = "quiz-${rec.courseId}",
                        courseId = rec.courseId,
                        title = "${rec.title} Assessment",
                        passingScorePct = rec.passingScorePct,
                        questions = emptyList()
                    ),
                    references = listOf(
                        AcademyReferenceSpec(
                            referenceTitle = rec.title,
                            sourceOrganization = rec.referenceOrg,
                            sourceUrl = rec.referenceUrl,
                            publicationDate = "2026-01-15",
                            reviewDate = "2026-02-01",
                            author = rec.instructorName,
                            reviewer = "AgriSmart Curriculum Board",
                            verificationStatus = "Approved"
                        )
                    )
                )
            }
        val legacyCms = customCourses.map { c ->
            AcademyCourseModel(
                id = "cms_${c.id}",
                slug = "cms-${c.id}",
                title = c.title,
                description = c.explanation,
                categorySlug = "crop-farming",
                categoryName = c.trackName,
                difficultyLevel = c.level,
                objectives = listOf("Master ${c.trackName} (${c.level})"),
                estimatedDurationMinutes = 15,
                instructorName = "AgriSmart CMS",
                instructorCredentials = c.sourceCitation,
                lessons = listOf(
                    AcademyLessonModel(
                        id = "cms_l_${c.id}",
                        moduleTitle = c.trackName,
                        title = c.title,
                        summary = c.swahiliSummary,
                        durationMinutes = 15,
                        writtenContent = c.explanation,
                        diagramSteps = listOf("Inspect", "Apply", "Verify"),
                        steps = listOf("Follow verified ${c.sourceCitation} guidelines"),
                        practicalExamples = listOf(c.practicalExample),
                        keyPoints = listOf("Record results locally"),
                        reviewQuestions = listOf("What source backs this lesson?"),
                        furtherReading = listOf(c.sourceCitation)
                    )
                ),
                quiz = AcademyQuizModel(id = "quiz_cms_${c.id}", courseId = "cms_${c.id}", title = "${c.title} Check", questions = emptyList()),
                references = listOf(AcademyReferenceSpec(c.title, c.sourceCitation, "https://www.fao.org", "2026-01-01", "2026-02-01", "CMS", "Admin"))
            )
        }
        (dbCourses + legacyCms + LearningAcademyCourses.allCourses).distinctBy { it.id }
    }

    LaunchedEffect(initialCourseId, publishedCourses) {
        if (!initialCourseId.isNullOrBlank()) {
            val matched = publishedCourses.firstOrNull { it.id == initialCourseId }
            if (matched != null) {
                selectedCourse = matched
                onClearInitialCourse()
            }
        }
    }

    val lessonStatesMap = remember(academyLessonStates, progressMap) {
        val base = academyLessonStates.associateBy { it.lessonId }.toMutableMap()
        progressMap.forEach { (lid, lp) ->
            if (lid !in base && lp.completed) {
                base[lid] = AcademyLessonStateEntity(lessonId = lid, courseId = "", isCompleted = true)
            }
        }
        base.toMap()
    }
    val enrollmentsMap = remember(academyEnrollments) { academyEnrollments.associateBy { it.courseId } }
    val certsByCourse = remember(academyCertificates) { academyCertificates.associateBy { it.courseId } }

    if (selectedCourse != null) {
        val activeCourse = selectedCourse!!
        AcademyCourseDetailScreen(
            course = activeCourse,
            enrollment = enrollmentsMap[activeCourse.id],
            lessonStates = lessonStatesMap,
            quizAttempts = academyQuizAttempts.filter { it.courseId == activeCourse.id },
            certificate = certsByCourse[activeCourse.id],
            latestQuizResult = latestQuizResult,
            isBusy = isAcademyBusy,
            defaultLanguageCode = language.code,
            onEnroll = { onEnrollCourse(activeCourse.id, activeCourse.title) },
            onCompleteLesson = { lid, mins ->
                val totalPub = activeCourse.lessons.count { it.publicationStatus == "Published" }.coerceAtLeast(1)
                onCompleteCourseLesson(activeCourse.id, activeCourse.title, lid, totalPub, mins)
            },
            onToggleSaveLesson = { lesson ->
                onToggleSaveCourseLesson(activeCourse.id, lesson.id, lesson.title, lesson.summary)
            },
            onSubmitQuiz = { quiz, sel, matchMap, shortMap ->
                onSubmitCourseQuiz(activeCourse.id, activeCourse.title, quiz, sel, matchMap, shortMap)
            },
            onClearQuizResult = onClearQuizResult,
            onClaimCertificate = { onClaimCertificate(activeCourse) },
            onBack = {
                selectedCourse = null
                onClearQuizResult()
            }
        )
        return
    }

    if (selectedArticle != null) {
        BackHandler { selectedArticle = null }
        KnowledgeArticleDetailScreen(article = selectedArticle!!, onBack = { selectedArticle = null })
        return
    }

    val mergedKbArticles = remember(knowledgeArticles) {
        knowledgeArticles.map { a ->
            KnowledgeArticleItem(a.slug, a.title, a.category, a.description, a.fullLesson, a.language, a.sourceOrganization, a.sourceUrl, a.verificationStatus, a.lastReviewedDate)
        } + KnowledgeBaseCatalog.articles
    }

    val filteredCourses = remember(publishedCourses, selectedCategorySlug, selectedLevel, searchQuery) {
        publishedCourses.filter { c ->
            val catOk = selectedCategorySlug == "all" || c.categorySlug == selectedCategorySlug
            val lvlOk = selectedLevel == "All" || c.difficultyLevel.equals(selectedLevel, ignoreCase = true)
            val qOk = searchQuery.isBlank() ||
                c.title.contains(searchQuery, ignoreCase = true) ||
                c.description.contains(searchQuery, ignoreCase = true) ||
                c.categoryName.contains(searchQuery, ignoreCase = true)
            catOk && lvlOk && qOk
        }
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(
                    title = s.navAcademy,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = onSyncAcademy, modifier = Modifier.testTag("sync_academy_button")) {
                            Icon(Icons.Default.Sync, contentDescription = "Sync Learning Academy")
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollableTabRow(selectedTabIndex = activeTab.coerceAtMost(tabPairs.lastIndex), edgePadding = 8.dp) {
                tabPairs.forEachIndexed { idx, (key, label) ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("academy_tab_${key.lowercase().replace(" ", "_")}")
                    )
                }
            }

            when (tabTitles.getOrNull(activeTab)) {
                "Home" -> AcademyHomeTab(
                    profile = profile,
                    isSw = isSw,
                    publishedCourses = publishedCourses,
                    enrollments = academyEnrollments,
                    lessonStates = lessonStatesMap,
                    certificates = academyCertificates,
                    onOpenCourse = { selectedCourse = it },
                    onOpenCategory = { slug ->
                        selectedCategorySlug = slug
                        activeTab = 1
                    },
                    onOpenAiTutor = { activeTab = 3 },
                    onOpenPaths = { activeTab = 2 }
                )

                "Courses" -> AcademyCatalogTab(
                    courses = filteredCourses,
                    enrollments = enrollmentsMap,
                    selectedCategorySlug = selectedCategorySlug,
                    selectedLevel = selectedLevel,
                    searchQuery = searchQuery,
                    onCategoryChange = { selectedCategorySlug = it },
                    onLevelChange = { selectedLevel = it },
                    onSearchChange = { searchQuery = it },
                    onOpenCourse = { selectedCourse = it }
                )

                "Paths" -> AcademyPathsTab(
                    publishedCourses = publishedCourses,
                    customPaths = academyLearningPaths,
                    onSaveCustomPath = onSaveCustomPath,
                    onOpenCourse = { selectedCourse = it }
                )

                "AI Tutor" -> AcademyTutorTab(
                    profile = profile,
                    tutorAnswer = tutorAnswer,
                    isBusy = isAcademyBusy,
                    publishedCourses = publishedCourses,
                    onAskTutor = onAskTutor,
                    onOpenCourse = { selectedCourse = it }
                )

                "Progress & Certs" -> AcademyProgressCertsTab(
                    profile = profile,
                    enrollments = academyEnrollments,
                    lessonStates = academyLessonStates,
                    quizAttempts = academyQuizAttempts,
                    certificates = academyCertificates,
                    latestCertVerification = latestCertVerification,
                    isBusy = isAcademyBusy,
                    onVerifyCertificate = onVerifyCertificate,
                    onUpdateNotificationPrefs = onUpdateAcademyNotificationPrefs
                )

                "Community" -> AcademyCommunityTab(
                    discussions = academyDiscussions,
                    publishedCourses = publishedCourses,
                    onCreateDiscussion = onCreateDiscussion,
                    onReplyDiscussion = onReplyDiscussion,
                    onMarkHelpful = onMarkHelpfulDiscussion,
                    onReportDiscussion = onReportDiscussion
                )

                "Knowledge Base" -> {
                    val filteredKb = remember(mergedKbArticles, kbCategory, kbQuery) {
                        mergedKbArticles.filter { a ->
                            (kbCategory == "All" || a.category.equals(kbCategory, ignoreCase = true)) &&
                                (kbQuery.isBlank() || a.title.contains(kbQuery, ignoreCase = true) || a.sourceOrganization.contains(kbQuery, ignoreCase = true))
                        }
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            SafetyNoticeCard(
                                text = "Institutional Knowledge Base: Sources cite FAO, KALRO, CGIAR, Universities & Ministries with verification dates.",
                                isWarning = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(kbQuery, { kbQuery = it }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, placeholder = { Text("Search knowledge guides...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KnowledgeBaseCatalog.categories.forEach { cat ->
                                    FilterChip(selected = kbCategory == cat, onClick = { kbCategory = cat }, label = { Text(cat) })
                                }
                            }
                        }
                        items(filteredKb, key = { it.slug }) { article ->
                            Card(modifier = Modifier.fillMaxWidth().clickable { selectedArticle = article }) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TagPill(text = article.category)
                                    Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(article.description, style = MaterialTheme.typography.bodySmall)
                                    Text("${article.sourceOrganization} • Reviewed ${article.lastReviewedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                "Studio" -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                    item {
                        AdminAcademySection(
                            academyStats = adminAcademyStats,
                            academyCourses = academyCourses,
                            discussions = academyDiscussions,
                            certificates = academyCertificates,
                            aiDraftPreview = aiDraftPreview,
                            isBusy = isAcademyBusy,
                            onUpsertCourse = onAdminUpsertCourse,
                            onGenerateAiDraft = onAdminGenerateAiDraft,
                            onReviewCourse = onAdminReviewCourse,
                            onModerateDiscussion = onAdminModerateDiscussion,
                            onRevokeCertificate = onAdminRevokeCertificate
                        )
                    }
                }

                else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (savedLessons.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Personal Learning Library", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text("Bookmark lessons inside any course or save AI Assistant answers for offline reading.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    items(savedLessons, key = { it.id }) { saved ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    TagPill(text = saved.category)
                                    Row {
                                        IconButton(onClick = {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, saved.title)
                                                putExtra(Intent.EXTRA_TEXT, "${saved.title}\n\n${saved.content}")
                                            }
                                            context.startActivity(Intent.createChooser(share, "Share Saved Lesson"))
                                        }) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademyHomeTab(
    profile: FarmerProfile,
    isSw: Boolean,
    publishedCourses: List<AcademyCourseModel>,
    enrollments: List<AcademyEnrollmentEntity>,
    lessonStates: Map<String, AcademyLessonStateEntity>,
    certificates: List<AcademyCertificateEntity>,
    onOpenCourse: (AcademyCourseModel) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenPaths: () -> Unit
) {
    val completedLessons = lessonStates.values.count { it.isCompleted }
    val completedCourses = enrollments.count { it.status == "completed" }
    val recommended = remember(profile, publishedCourses) {
        publishedCourses.filter { c ->
            profile.cropsCultivated.any { crop -> c.title.contains(crop, ignoreCase = true) || c.description.contains(crop, ignoreCase = true) } ||
                profile.livestockKept.any { lv -> c.categorySlug == "livestock-farming" || c.description.contains(lv, ignoreCase = true) }
        }.ifEmpty { publishedCourses.take(3) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_academy_banner),
                contentDescription = "AgriSmart Learning Academy training",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.large)
            )
        }

        // Prominent AI Agricultural Tutor CTA
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAiTutor).testTag("home_ai_tutor_cta"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isSw) "Mwalimu wa Kilimo AI" else "Ask the AI Agricultural Tutor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Step-by-step guidance tailored for ${profile.region}, ${profile.country}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Learner snapshot
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Learning Snapshot • ${publishedCourses.size} Courses • 6 Categories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Enrolled: ${enrollments.size} • Completed Courses: $completedCourses • Completed Lessons: $completedLessons • Certificates: ${certificates.count { it.status == "issued" }}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenPaths, modifier = Modifier.weight(1f)) { Text("Learning Paths (9)") }
                        OutlinedButton(onClick = { onOpenCategory("all") }, modifier = Modifier.weight(1f)) { Text("All Courses") }
                    }
                }
            }
        }

        item { SectionHeader(title = "Featured & Recommended Courses", subtitle = "Adapted for ${profile.country} & global farmers") }
        items(recommended, key = { "rec_${it.id}" }) { course ->
            AcademyCourseSummaryCard(course = course, enrollment = enrollments.firstOrNull { it.courseId == course.id }, onClick = { onOpenCourse(course) })
        }

        item { SectionHeader(title = "6 Academy Subject Categories", subtitle = "66 practical topics from seedbed to agribusiness & AI") }
        items(LearningAcademyCatalog.categories, key = { it.slug }) { cat ->
            Card(modifier = Modifier.fillMaxWidth().clickable { onOpenCategory(cat.slug) }) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TagPill(text = "${cat.topics.size} topics")
                    }
                    Text(cat.description, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        cat.topics.take(5).forEach { topic ->
                            TagPill(text = topic, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademyCatalogTab(
    courses: List<AcademyCourseModel>,
    enrollments: Map<String, AcademyEnrollmentEntity>,
    selectedCategorySlug: String,
    selectedLevel: String,
    searchQuery: String,
    onCategoryChange: (String) -> Unit,
    onLevelChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenCourse: (AcademyCourseModel) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search courses, crops, livestock, soil, agtech...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("academy_course_search")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedCategorySlug == "all", onClick = { onCategoryChange("all") }, label = { Text("All Categories") })
                LearningAcademyCatalog.categories.forEach { cat ->
                    FilterChip(selected = selectedCategorySlug == cat.slug, onClick = { onCategoryChange(cat.slug) }, label = { Text(cat.name) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                    FilterChip(selected = selectedLevel == lvl, onClick = { onLevelChange(lvl) }, label = { Text(lvl) })
                }
            }
        }

        items(courses, key = { it.id }) { course ->
            AcademyCourseSummaryCard(
                course = course,
                enrollment = enrollments[course.id],
                onClick = { onOpenCourse(course) }
            )
        }
    }
}

@Composable
private fun AcademyCourseSummaryCard(
    course: AcademyCourseModel,
    enrollment: AcademyEnrollmentEntity?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("course_card_${course.id}"),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                TagPill(text = course.categoryName)
                TagPill(text = course.difficultyLevel, containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                if (course.isFeatured) TagPill(text = "Featured")
            }
            Text(course.title, style = MaterialTheme.typography.titleMedium)
            Text(course.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            Text("${course.lessons.size} lessons • ${course.estimatedDurationMinutes} min • ${course.instructorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (enrollment != null) {
                LinearProgressIndicator(
                    progress = { enrollment.progressPct / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small)
                )
                Text("${enrollment.status.uppercase()} (${enrollment.progressPct}%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
    Scaffold(topBar = { AgriSubTopBar(title = article.category, onBack = onBack) }) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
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
                Text("Source: ${article.sourceOrganization}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            item { GuideSectionCard("Overview", article.description) }
            item { GuideSectionCard("Full Educational Lesson", article.fullLesson) }
            item {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.sourceUrl))) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Reference Organization (${article.sourceUrl})")
                }
            }
        }
    }
}
