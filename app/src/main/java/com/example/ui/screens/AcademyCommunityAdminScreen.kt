package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AcademyCourseModel
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyCourseRecordEntity
import com.example.data.local.AcademyDiscussionEntity
import com.example.data.neon.AdminAcademyStatsDto
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

private val STUDY_GROUPS = listOf(
    "All Groups",
    "General Agronomy Learners",
    "Crop & Horticulture Farmers",
    "Dairy & Poultry Keepers",
    "Soil, Water & Climate-Smart"
)

@Composable
fun AcademyCommunityTab(
    discussions: List<AcademyDiscussionEntity>,
    publishedCourses: List<AcademyCourseModel>,
    onCreateDiscussion: (courseId: String, groupName: String, title: String, body: String) -> Unit,
    onReplyDiscussion: (AcademyDiscussionEntity, String) -> Unit,
    onMarkHelpful: (AcademyDiscussionEntity) -> Unit,
    onReportDiscussion: (AcademyDiscussionEntity, String) -> Unit
) {
    var selectedGroup by remember { mutableStateOf("All Groups") }
    var newCourseId by remember { mutableStateOf(publishedCourses.firstOrNull()?.id ?: "") }
    var newGroup by remember { mutableStateOf("General Agronomy Learners") }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }
    val replyDrafts = remember { mutableStateMapOf<Long, String>() }

    val visibleDiscussions = remember(discussions, selectedGroup) {
        discussions.filter { d ->
            !d.isHidden && (selectedGroup == "All Groups" || d.groupName == selectedGroup)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Community Learning & Study Groups",
                subtitle = "Ask course questions, share field outcomes & get instructor replies"
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                STUDY_GROUPS.forEach { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                        label = { Text(grp) }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Start a Course Discussion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        STUDY_GROUPS.drop(1).forEach { grp ->
                            FilterChip(selected = newGroup == grp, onClick = { newGroup = grp }, label = { Text(grp) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        publishedCourses.take(6).forEach { c ->
                            FilterChip(
                                selected = newCourseId == c.id,
                                onClick = { newCourseId = c.id },
                                label = { Text(c.categoryName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Question / Topic Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("academy_discussion_title")
                    )
                    OutlinedTextField(
                        value = newBody,
                        onValueChange = { newBody = it },
                        label = { Text("Share your question or field observation") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("academy_discussion_body")
                    )
                    Button(
                        onClick = {
                            onCreateDiscussion(newCourseId, newGroup, newTitle, newBody)
                            newTitle = ""
                            newBody = ""
                        },
                        enabled = newTitle.isNotBlank() && newBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("post_academy_discussion_button")
                    ) {
                        Text("Post Discussion")
                    }
                }
            }
        }

        if (visibleDiscussions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Discussions Yet",
                    subtitle = "Start the first Q&A thread in your study group above."
                )
            }
        } else {
            items(visibleDiscussions, key = { it.id }) { disc ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(text = disc.groupName)
                            if (disc.isResolved) {
                                TagPill(text = "Resolved", containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Text(disc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("By ${disc.authorDisplayName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(disc.body, style = MaterialTheme.typography.bodySmall)

                        if (disc.repliesText.isNotBlank()) {
                            HorizontalDivider()
                            Text(disc.repliesText, style = MaterialTheme.typography.bodySmall)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onMarkHelpful(disc) }) {
                                Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Helpful (${disc.helpfulCount})")
                            }
                            OutlinedButton(onClick = { onReportDiscussion(disc, "Needs moderation review") }) {
                                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Report")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = replyDrafts[disc.id].orEmpty(),
                                onValueChange = { replyDrafts[disc.id] = it },
                                placeholder = { Text("Add helpful reply...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val txt = replyDrafts[disc.id].orEmpty()
                                    onReplyDiscussion(disc, txt)
                                    replyDrafts[disc.id] = ""
                                },
                                enabled = replyDrafts[disc.id].orEmpty().isNotBlank()
                            ) {
                                Text("Reply")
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
fun AdminAcademySection(
    academyStats: AdminAcademyStatsDto,
    academyCourses: List<AcademyCourseRecordEntity>,
    discussions: List<AcademyDiscussionEntity>,
    certificates: List<AcademyCertificateEntity>,
    aiDraftPreview: String?,
    isBusy: Boolean,
    onUpsertCourse: (
        title: String,
        description: String,
        categorySlug: String,
        difficulty: String,
        passingScore: Int,
        lessonTitle: String,
        lessonContent: String,
        refOrg: String,
        refUrl: String,
        publishImmediately: Boolean
    ) -> Unit,
    onGenerateAiDraft: (topic: String, categorySlug: String, difficulty: String) -> Unit,
    onReviewCourse: (courseId: String, nextStatus: String) -> Unit,
    onModerateDiscussion: (AcademyDiscussionEntity, hide: Boolean, resolve: Boolean) -> Unit,
    onRevokeCertificate: (certRef: String, reason: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var categorySlug by remember { mutableStateOf("crop-farming") }
    var difficulty by remember { mutableStateOf("Beginner") }
    var passingScore by remember { mutableStateOf("70") }
    var lessonTitle by remember { mutableStateOf("") }
    var lessonContent by remember { mutableStateOf("") }
    var refOrg by remember { mutableStateOf("KALRO / FAO") }
    var refUrl by remember { mutableStateOf("https://www.fao.org") }
    var publishNow by remember { mutableStateOf(false) }

    var aiTopic by remember { mutableStateOf("") }
    var revokeRef by remember { mutableStateOf("") }
    var revokeReason by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider()
        SectionHeader(
            title = "Learning Academy Studio & Governance",
            subtitle = "Course builder, AI draft queue (Draft-only), approval workflow & certificate control"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioStatTile("Published", "${academyStats.publishedCourses + academyCourses.count { it.publicationStatus == "Published" }}", Modifier.weight(1f))
            StudioStatTile("Draft/Review", "${academyStats.pendingLessons + academyCourses.count { it.publicationStatus != "Published" }}", Modifier.weight(1f))
            StudioStatTile("Certs", "${academyStats.certificatesIssued + certificates.count { it.status == "issued" }}", Modifier.weight(1f))
            StudioStatTile("Flags", "${academyStats.flaggedDiscussions + discussions.count { it.reportCount > 0 && !it.isHidden }}", Modifier.weight(1f))
        }

        // AI Lesson Draft Generator (strictly locked to Draft)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("AI Lesson Draft Assistant (Locked to Draft)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                SafetyNoticeCard(
                    text = "Governance Rule: AI-assisted lesson drafts always start in Draft status and require human expert/admin approval before publishing.",
                    isWarning = false
                )
                OutlinedTextField(
                    value = aiTopic,
                    onValueChange = { aiTopic = it },
                    label = { Text("Lesson Topic for AI Draft") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("studio_ai_topic_input")
                )
                Button(
                    onClick = {
                        onGenerateAiDraft(aiTopic, categorySlug, difficulty)
                        aiTopic = ""
                    },
                    enabled = !isBusy && aiTopic.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("generate_ai_lesson_draft_button")
                ) {
                    Text(if (isBusy) "Generating Draft..." else "Generate AI Lesson Draft (Draft Only)")
                }
                if (!aiDraftPreview.isNullOrBlank()) {
                    Text(aiDraftPreview, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Course & Lesson Authoring Form
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Create Course & Initial Lesson", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(title, { title = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("studio_course_title_input"))
                OutlinedTextField(description, { description = it }, label = { Text("Course Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LearningAcademyCatalog.categories.forEach { cat ->
                        FilterChip(selected = categorySlug == cat.slug, onClick = { categorySlug = cat.slug }, label = { Text(cat.name) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Beginner", "Intermediate", "Advanced").forEach { d ->
                        FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(passingScore, { passingScore = it }, label = { Text("Pass %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(refOrg, { refOrg = it }, label = { Text("Reference Org") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(refUrl, { refUrl = it }, label = { Text("Reference URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(lessonTitle, { lessonTitle = it }, label = { Text("Lesson 1 Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(lessonContent, { lessonContent = it }, label = { Text("Lesson 1 Practical Content") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Publish Immediately (Human-Authored Only)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = publishNow, onCheckedChange = { publishNow = it })
                }

                Button(
                    onClick = {
                        onUpsertCourse(
                            title, description, categorySlug, difficulty,
                            passingScore.toIntOrNull() ?: 70, lessonTitle, lessonContent,
                            refOrg, refUrl, publishNow
                        )
                        title = ""
                        description = ""
                        lessonTitle = ""
                        lessonContent = ""
                    },
                    enabled = title.isNotBlank() && description.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("studio_save_course_button")
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (publishNow) "Publish Course" else "Save Course as Draft")
                }
            }
        }

        // Content Approval Workflow Queue
        if (academyCourses.isNotEmpty()) {
            Text("Course & AI-Draft Review Workflow", style = MaterialTheme.typography.titleMedium)
            academyCourses.forEach { course ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(text = course.publicationStatus)
                            if (course.isAiAssistedDraft) {
                                TagPill(text = "AI-Assisted Draft", containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Text(course.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${course.categoryName} • ${course.difficultyLevel} • Source: ${course.referenceOrg}", style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Pending review", "Approved", "Published", "Archived").forEach { nextStatus ->
                                OutlinedButton(onClick = { onReviewCourse(course.courseId, nextStatus) }) {
                                    Text(nextStatus)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Flagged Discussion Moderation
        val flaggedDiscussions = discussions.filter { it.reportCount > 0 || it.isHidden }
        if (flaggedDiscussions.isNotEmpty()) {
            Text("Flagged Academy Discussions", style = MaterialTheme.typography.titleMedium)
            flaggedDiscussions.forEach { disc ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${disc.title} (Reports: ${disc.reportCount})", style = MaterialTheme.typography.titleSmall)
                        Text(disc.body, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onModerateDiscussion(disc, !disc.isHidden, disc.isResolved) }) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (disc.isHidden) "Restore" else "Hide")
                            }
                            OutlinedButton(onClick = { onModerateDiscussion(disc, false, true) }) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Resolve")
                            }
                        }
                    }
                }
            }
        }

        // Certificate Revocation
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Certificate Revocation Control", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(revokeRef, { revokeRef = it }, label = { Text("Certificate Ref (AGRI-ACAD-...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(revokeReason, { revokeReason = it }, label = { Text("Reason") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        onRevokeCertificate(revokeRef, revokeReason)
                        revokeRef = ""
                        revokeReason = ""
                    },
                    enabled = revokeRef.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Revoke Certificate")
                }
            }
        }
    }
}

@Composable
private fun StudioStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
