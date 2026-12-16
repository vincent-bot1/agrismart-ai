package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AcademyCatalog
import com.example.data.catalog.CropCatalog
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.catalog.LivestockCatalog
import com.example.data.local.CommunityPostEntity
import com.example.data.local.CustomCourseEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.MarketEntryEntity
import com.example.data.neon.AdminDashboardSnapshot
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

import com.example.data.local.HealthKnowledgeEntity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    userRole: String = "farmer",
    adminSnapshot: AdminDashboardSnapshot? = null,
    isAdminLoading: Boolean = false,
    allPosts: List<CommunityPostEntity>,
    marketEntries: List<MarketEntryEntity>,
    customCourses: List<CustomCourseEntity>,
    knowledgeArticles: List<KnowledgeArticleEntity>,
    localHealthKnowledge: List<HealthKnowledgeEntity> = emptyList(),
    onRefreshMonitoring: () -> Unit = {},
    onUpdateUserRole: (userId: String, role: String, expertVerified: Boolean, status: String) -> Unit = { _, _, _, _ -> },
    onToggleProvider: (providerKey: String, enabled: Boolean) -> Unit = { _, _ -> },
    onTriggerCron: (String) -> Unit = {},
    onReviewRemoteHealthReport: (targetType: String, remoteId: String, reviewerNotes: String, status: String) -> Unit = { _, _, _, _ -> },
    onVerifyRemoteHealthKb: (kind: String, remoteId: String, decision: String) -> Unit = { _, _, _ -> },
    onVerifyLocalHealthKb: (id: Long, decision: String) -> Unit = { _, _ -> },
    onResolveRemoteExpertReview: (reviewId: String, notes: String) -> Unit = { _, _ -> },
    onToggleHidePost: (Long, Boolean) -> Unit,
    onClearReports: (Long) -> Unit,
    onDeleteMarketEntry: (Long) -> Unit,
    onAddCustomCourse: (
        title: String,
        trackName: String,
        level: String,
        sourceCitation: String,
        explanation: String,
        practicalExample: String,
        swahiliSummary: String
    ) -> Unit,
    onDeleteCustomCourse: (Long) -> Unit,
    onAddKnowledgeArticle: (
        title: String,
        category: String,
        description: String,
        fullLesson: String,
        languageCode: String,
        sourceOrg: String,
        sourceUrl: String,
        verificationStatus: String
    ) -> Unit,
    onVerifyKnowledgeArticle: (Long, String) -> Unit,
    onDeleteKnowledgeArticle: (Long) -> Unit,
    onModerateMarketplaceListing: (listingId: String, decision: String, verifyListing: Boolean, reason: String) -> Unit = { _, _, _, _ -> },
    onReviewSupplierApp: (supplierId: String, decision: String, notes: String) -> Unit = { _, _, _ -> },
    onResolveMarketplaceReport: (reportId: String, status: String, notes: String) -> Unit = { _, _, _ -> },
    onModerateMarketPriceRecord: (recordId: String, decision: String) -> Unit = { _, _ -> },
    academyCourses: List<com.example.data.local.AcademyCourseRecordEntity> = emptyList(),
    academyDiscussions: List<com.example.data.local.AcademyDiscussionEntity> = emptyList(),
    academyCertificates: List<com.example.data.local.AcademyCertificateEntity> = emptyList(),
    academyAiDraftPreview: String? = null,
    isAcademyBusy: Boolean = false,
    onAcademyUpsertCourse: (String, String, String, String, Int, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onAcademyGenerateAiDraft: (String, String, String) -> Unit = { _, _, _ -> },
    onAcademyReviewCourse: (String, String) -> Unit = { _, _ -> },
    onAcademyModerateDiscussion: (com.example.data.local.AcademyDiscussionEntity, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onAcademyRevokeCertificate: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    var courseTitle by remember { mutableStateOf("") }
    var courseTrack by remember { mutableStateOf("Climate-Smart Farming") }
    var courseLevel by remember { mutableStateOf("Beginner") }
    var courseCitation by remember { mutableStateOf("KALRO / FAO") }
    var courseExplanation by remember { mutableStateOf("") }
    var courseExample by remember { mutableStateOf("") }
    var courseSwahili by remember { mutableStateOf("") }

    var kbTitle by remember { mutableStateOf("") }
    var kbCategory by remember { mutableStateOf("Soil Management") }
    var kbDesc by remember { mutableStateOf("") }
    var kbLesson by remember { mutableStateOf("") }
    var kbLang by remember { mutableStateOf("en") }
    var kbOrg by remember { mutableStateOf("KALRO") }
    var kbUrl by remember { mutableStateOf("https://www.kalro.org") }
    var kbStatus by remember { mutableStateOf("Reference Cited — Pending Local Review") }

    val hasAccess = isAdmin || userRole in setOf("administrator", "content_editor", "agricultural_expert")

    LaunchedEffect(hasAccess) {
        if (hasAccess) onRefreshMonitoring()
    }

    Scaffold(
        topBar = {
            AgriSubTopBar(
                title = "Admin & System Monitoring",
                onBack = onBack,
                actions = {
                    if (hasAccess) {
                        IconButton(onClick = onRefreshMonitoring, enabled = !isAdminLoading) {
                            if (isAdminLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh monitoring metrics")
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!hasAccess) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                SafetyNoticeCard(
                    text = "Access Denied: Administrator, Content Editor, or Verified Agricultural Expert role is required.",
                    isWarning = true
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Platform Health & Production Telemetry",
                    subtitle = "Neon Postgres, AI Usage, Cron Runs & Object Storage (${userRole.uppercase()})"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Users", "${adminSnapshot?.totalUsers ?: 1}", Modifier.weight(1f))
                    StatTile("Active", "${adminSnapshot?.activeFarmers ?: 1}", Modifier.weight(1f))
                    StatTile("Farms", "${adminSnapshot?.totalFarms ?: 1}", Modifier.weight(1f))
                    StatTile("Crops", "${adminSnapshot?.activeCrops ?: CropCatalog.allCrops.size}", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Herd Heads", "${adminSnapshot?.livestockHeads ?: 0}", Modifier.weight(1f))
                    StatTile("AI 30d", "${adminSnapshot?.aiRequests30d ?: 0}", Modifier.weight(1f))
                    StatTile("Fail 24h", "${adminSnapshot?.failedOps24h ?: 0}", Modifier.weight(1f))
                    StatTile("KB Stale", "${adminSnapshot?.staleArticles ?: 0}", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                val storageKb = ((adminSnapshot?.storageBytes ?: 0L) / 1024L)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("S3 Files", "${adminSnapshot?.storedFilesCount ?: 0}", Modifier.weight(1f))
                    StatTile("Storage", "${storageKb}KB", Modifier.weight(1f))
                    StatTile("Wx Alerts", "${adminSnapshot?.activeWeatherAlerts ?: 0}", Modifier.weight(1f))
                    StatTile("Flagged", "${allPosts.count { it.reportedCount > 0 }}", Modifier.weight(1f))
                }
            }

            // Missing Credentials Diagnostics & Country Coverage
            if (adminSnapshot != null && adminSnapshot.missingCredentials.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Missing Server Credentials (${adminSnapshot.missingCredentials.size})", style = MaterialTheme.typography.titleSmall)
                            adminSnapshot.missingCredentials.forEach { cred ->
                                Text("• ${cred.key}: ${cred.purpose}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (adminSnapshot != null && (adminSnapshot.countryCoverage.isNotEmpty() || adminSnapshot.notificationDeliveries.isNotEmpty())) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (adminSnapshot.countryCoverage.isNotEmpty()) {
                                Text("Global Farm Coverage", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    adminSnapshot.countryCoverage.forEach { cc ->
                                        TagPill(text = "${cc.country}: ${cc.farmsCount}")
                                    }
                                }
                            }
                            if (adminSnapshot.notificationDeliveries.isNotEmpty()) {
                                Text("Notification Delivery Status (30d)", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    adminSnapshot.notificationDeliveries.forEach { nd ->
                                        TagPill(text = "${nd.deliveryStatus}: ${nd.total}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Data Providers Control (Enable / Disable)
            if (adminSnapshot != null && adminSnapshot.providers.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    SectionHeader(
                        title = "External Intelligence & Data Providers",
                        subtitle = "Enable or pause Open-Meteo, Gemini AI, WFP Market Feed & Email delivery"
                    )
                }
                items(adminSnapshot.providers, key = { "prov_${it.providerKey}" }) { prov ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(prov.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${prov.category.uppercase()} • Status: ${prov.lastStatus}" +
                                        (if (prov.envKey.isNotBlank()) " • Secret: ${prov.envKey}" else " • Keyless"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prov.enabled,
                                onCheckedChange = { onToggleProvider(prov.providerKey, it) },
                                modifier = Modifier.testTag("provider_switch_${prov.providerKey}")
                            )
                        }
                    }
                }
            }

            // Autonomous Cron Runner & Execution History
            item {
                HorizontalDivider()
                SectionHeader(
                    title = "Autonomous Cron Jobs",
                    subtitle = "Trigger 6h weather hazard sync, daily tips, weekly summaries, and monthly P&L digests"
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("weather", "daily", "weekly", "monthly").forEach { job ->
                        OutlinedButton(
                            onClick = { onTriggerCron(job) }
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(job.replaceFirstChar { it.uppercase() }, maxLines = 1)
                        }
                    }
                }
            }

            if (adminSnapshot != null && adminSnapshot.cronRuns.isNotEmpty()) {
                items(adminSnapshot.cronRuns.take(5), key = { "cron_${it.jobName}_${it.periodKey}" }) { run ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${run.jobName.uppercase()} • ${run.periodKey}", style = MaterialTheme.typography.titleSmall)
                                Text("Attempts: ${run.attempts} • ${run.startedAt.take(19)}", style = MaterialTheme.typography.bodySmall)
                                if (run.errorMessage.isNotBlank()) {
                                    Text(run.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            TagPill(text = run.status)
                        }
                    }
                }
            }

            // User Role & Expert Verification Management
            if (adminSnapshot != null && adminSnapshot.users.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    SectionHeader(
                        title = "User Roles & Expert Verification",
                        subtitle = "Server-enforced RBAC roles (never elevated via client self-signup)"
                    )
                }
                items(adminSnapshot.users.take(12), key = { "usr_${it.userId}" }) { user ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.fullName.ifBlank { user.email }, style = MaterialTheme.typography.titleSmall)
                                    Text("${user.email} • ${user.accountStatus}", style = MaterialTheme.typography.bodySmall)
                                }
                                TagPill(text = if (user.expertVerified) "${user.role} ✓" else user.role)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("farmer", "agricultural_expert", "content_editor", "administrator").forEach { roleOpt ->
                                    FilterChip(
                                        selected = user.role == roleOpt,
                                        onClick = { onUpdateUserRole(user.userId, roleOpt, user.expertVerified, user.accountStatus) },
                                        label = { Text(roleOpt.replace("_", " ")) }
                                    )
                                }
                                FilterChip(
                                    selected = user.expertVerified,
                                    onClick = { onUpdateUserRole(user.userId, user.role, !user.expertVerified, user.accountStatus) },
                                    label = { Text(if (user.expertVerified) "Verified Expert" else "Verify Expert") }
                                )
                            }
                        }
                    }
                }
            }

            // Academy Course CMS
            item {
                HorizontalDivider()
                SectionHeader(
                    title = "Academy Course CMS",
                    subtitle = "Publish new agricultural courses directly (${LivestockCatalog.allLivestock.size} livestock tracks available)"
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(courseTitle, { courseTitle = it }, label = { Text("Lesson / Course Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(courseTrack, { courseTrack = it }, label = { Text("Course Track") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                                FilterChip(selected = courseLevel == lvl, onClick = { courseLevel = lvl }, label = { Text(lvl) })
                            }
                        }
                        OutlinedTextField(courseCitation, { courseCitation = it }, label = { Text("Verified Source Citation") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(courseExplanation, { courseExplanation = it }, label = { Text("Lesson Explanation") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        OutlinedTextField(courseExample, { courseExample = it }, label = { Text("Practical Field Example") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        OutlinedTextField(courseSwahili, { courseSwahili = it }, label = { Text("Kiswahili Summary (Optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Button(
                            onClick = {
                                if (courseTitle.isNotBlank() && courseExplanation.isNotBlank()) {
                                    onAddCustomCourse(
                                        courseTitle,
                                        courseTrack,
                                        courseLevel,
                                        courseCitation,
                                        courseExplanation,
                                        courseExample.ifBlank { "Apply on a 0.25-acre demonstration plot first." },
                                        courseSwahili
                                    )
                                    courseTitle = ""
                                    courseExplanation = ""
                                    courseExample = ""
                                    courseSwahili = ""
                                }
                            },
                            enabled = courseTitle.isNotBlank() && courseExplanation.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("publish_cms_course_button")
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Course to Academy")
                        }
                    }
                }
            }

            if (customCourses.isNotEmpty()) {
                items(customCourses, key = { "cms_${it.id}" }) { course ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.title, style = MaterialTheme.typography.titleSmall)
                                Text("${course.trackName} • ${course.level} • ${course.sourceCitation}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeleteCustomCourse(course.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete custom course")
                            }
                        }
                    }
                }
            }

            // Knowledge Base Source & Verification Governance
            item {
                HorizontalDivider()
                SectionHeader(
                    title = "Knowledge Base Governance",
                    subtitle = "Source organization, URL, review date & editorial verification"
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(kbTitle, { kbTitle = it }, label = { Text("Article Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KnowledgeBaseCatalog.categories.filter { it != "All" }.forEach { cat ->
                                FilterChip(selected = kbCategory == cat, onClick = { kbCategory = cat }, label = { Text(cat) })
                            }
                        }
                        OutlinedTextField(kbDesc, { kbDesc = it }, label = { Text("Short Summary") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(kbLesson, { kbLesson = it }, label = { Text("Full Practical Lesson & Reasoning") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(kbOrg, { kbOrg = it }, label = { Text("Source Organization") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(kbUrl, { kbUrl = it }, label = { Text("Source URL") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("en" to "English", "sw" to "Kiswahili").forEach { (code, label) ->
                                FilterChip(selected = kbLang == code, onClick = { kbLang = code }, label = { Text(label) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Reference Cited — Pending Local Review",
                                "Verified Institutional Source",
                                "Draft — Unreviewed"
                            ).forEach { st ->
                                FilterChip(selected = kbStatus == st, onClick = { kbStatus = st }, label = { Text(st) })
                            }
                        }
                        Button(
                            onClick = {
                                if (kbTitle.isNotBlank() && kbLesson.isNotBlank()) {
                                    onAddKnowledgeArticle(kbTitle, kbCategory, kbDesc, kbLesson, kbLang, kbOrg, kbUrl, kbStatus)
                                    kbTitle = ""
                                    kbDesc = ""
                                    kbLesson = ""
                                }
                            },
                            enabled = kbTitle.isNotBlank() && kbLesson.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Knowledge Article")
                        }
                    }
                }
            }

            items(knowledgeArticles, key = { "kb_${it.id}" }) { art ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(art.title, style = MaterialTheme.typography.titleSmall)
                        Text("${art.category} • ${art.sourceOrganization}", style = MaterialTheme.typography.bodySmall)
                        Text("Status: ${art.verificationStatus} • Reviewed: ${art.lastReviewedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onVerifyKnowledgeArticle(art.id, "Verified Institutional Source") }) {
                                Text("Mark Reviewed")
                            }
                            IconButton(onClick = { onDeleteKnowledgeArticle(art.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete knowledge article")
                            }
                        }
                    }
                }
            }

            item {
                AdminHealthQcSection(
                    adminSnapshot = adminSnapshot,
                    localHealthKnowledge = localHealthKnowledge,
                    onReviewRemoteHealthReport = onReviewRemoteHealthReport,
                    onVerifyRemoteHealthKb = onVerifyRemoteHealthKb,
                    onVerifyLocalHealthKb = onVerifyLocalHealthKb,
                    onResolveRemoteExpertReview = onResolveRemoteExpertReview
                )
            }

            item {
                AdminMarketplaceSection(
                    adminSnapshot = adminSnapshot,
                    onModerateListing = onModerateMarketplaceListing,
                    onReviewSupplier = onReviewSupplierApp,
                    onResolveReport = onResolveMarketplaceReport,
                    onModerateMarketPrice = onModerateMarketPriceRecord
                )
            }

            item {
                AdminAcademySection(
                    academyStats = adminSnapshot?.academyStats ?: com.example.data.neon.AdminAcademyStatsDto(),
                    academyCourses = academyCourses,
                    discussions = academyDiscussions,
                    certificates = academyCertificates,
                    aiDraftPreview = academyAiDraftPreview,
                    isBusy = isAcademyBusy,
                    onUpsertCourse = onAcademyUpsertCourse,
                    onGenerateAiDraft = onAcademyGenerateAiDraft,
                    onReviewCourse = onAcademyReviewCourse,
                    onModerateDiscussion = onAcademyModerateDiscussion,
                    onRevokeCertificate = onAcademyRevokeCertificate
                )
            }

            // Community Moderation Queue
            item {
                HorizontalDivider()
                SectionHeader(title = "Community Moderation Queue")
            }

            items(allPosts, key = { it.id }) { post ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (post.reportedCount > 0) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(post.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = if (post.isHiddenByMod) "Hidden" else "Visible")
                        }
                        Text("By ${post.authorName} • Reports: ${post.reportedCount}", style = MaterialTheme.typography.bodySmall)
                        if (post.reportReason.isNotBlank()) {
                            Text("Reason: ${post.reportReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onToggleHidePost(post.id, !post.isHiddenByMod) }) {
                                Icon(if (post.isHiddenByMod) Icons.Default.Restore else Icons.Default.VisibilityOff, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (post.isHiddenByMod) "Restore" else "Hide")
                            }
                            if (post.reportedCount > 0) {
                                OutlinedButton(onClick = { onClearReports(post.id) }) { Text("Clear Flags") }
                            }
                        }
                    }
                }
            }

            // Market Entries & Recent Audit Logs
            item {
                HorizontalDivider()
                SectionHeader(title = "Market Price Entries")
            }
            items(marketEntries, key = { it.id }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.commodity, style = MaterialTheme.typography.titleSmall)
                            Text("${entry.marketLocation} • ${entry.sourceLabel}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteMarketEntry(entry.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete market entry")
                        }
                    }
                }
            }

            if (adminSnapshot != null && adminSnapshot.auditLogs.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    SectionHeader(title = "Recent Security Audit Log")
                }
                items(adminSnapshot.auditLogs.take(10).size) { idx ->
                    val log = adminSnapshot.auditLogs[idx]
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${log.action} • ${log.resourceTable}", style = MaterialTheme.typography.titleSmall)
                            Text("Actor: ${log.actorRole} (${log.actorUserId.take(12)}) • ${log.createdAt.take(19)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
