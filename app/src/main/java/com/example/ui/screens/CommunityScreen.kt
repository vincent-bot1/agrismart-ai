package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AppLanguage
import com.example.data.local.CommunityCommentEntity
import com.example.data.local.CommunityPostEntity
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.TagPill

@Composable
fun CommunityScreen(
    language: AppLanguage,
    posts: List<CommunityPostEntity>,
    commentsByPost: Map<Long, List<CommunityCommentEntity>>,
    onCreatePost: (category: String, title: String, body: String, imageUri: String?) -> Unit,
    onLikePost: (Long) -> Unit,
    onReportPost: (Long, String) -> Unit,
    onAddComment: (Long, String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var showCreateDialog by remember { mutableStateOf(false) }
    var reportingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navCommunity, onBack = onBack)
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("community_post_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create post")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (posts.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (isSw) "Hakuna machapisho kwa sasa." else "No community discussions yet. Tap + to share your farm tip!",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            items(posts, key = { it.id }) { post ->
                val comments = commentsByPost[post.id].orEmpty()
                CommunityPostCard(
                    post = post,
                    comments = comments,
                    onLike = { onLikePost(post.id) },
                    onReport = { reportingPost = post },
                    onComment = { txt -> onAddComment(post.id, txt) }
                )
            }
        }
    }

    if (showCreateDialog) {
        CreatePostDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { cat, title, body, uri ->
                onCreatePost(cat, title, body, uri)
                showCreateDialog = false
            }
        )
    }

    if (reportingPost != null) {
        var reason by remember { mutableStateOf("Misinformation / Unsafe advice") }
        AlertDialog(
            onDismissRequest = { reportingPost = null },
            title = { Text("Report Content") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Flag '${reportingPost!!.title}' for moderator review:")
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportPost(reportingPost!!.id, reason.ifBlank { "Flagged by farmer" })
                    reportingPost = null
                }) { Text("Submit Report") }
            },
            dismissButton = { TextButton(onClick = { reportingPost = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPostEntity,
    comments: List<CommunityCommentEntity>,
    onLike: () -> Unit,
    onReport: () -> Unit,
    onComment: (String) -> Unit
) {
    var expandedComments by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                    Text(post.authorLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TagPill(text = post.category)
            }

            Text(post.title, style = MaterialTheme.typography.titleMedium)
            Text(post.body, style = MaterialTheme.typography.bodyMedium)

            if (!post.imageUriString.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(post.imageUriString),
                    contentDescription = "Farmer shared photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onLike) {
                        Icon(Icons.Default.ThumbUp, contentDescription = "Like")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${post.likesCount}")
                    }
                    TextButton(onClick = { expandedComments = !expandedComments }) {
                        Icon(Icons.Default.Comment, contentDescription = "Comments")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${comments.size}")
                    }
                }
                IconButton(onClick = onReport) {
                    Icon(Icons.Default.Flag, contentDescription = "Report misinformation", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (expandedComments) {
                HorizontalDivider()
                comments.forEach { c ->
                    Column(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text(c.authorName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(c.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        placeholder = { Text("Add a helpful comment...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                onComment(commentDraft)
                                commentDraft = ""
                            }
                        }
                    ) { Text("Post") }
                }
            }
        }
    }
}

@Composable
private fun CreatePostDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit
) {
    var category by remember { mutableStateOf("Experience") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) imageUri = uri }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share With Farmers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Experience", "Question", "Soil & Pest").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(body, { body = it }, label = { Text("Share details or question...") }, minLines = 3)
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageUri == null) "Attach Farm Photo (Optional)" else "Photo Attached")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSave(category, title.trim(), body.trim(), imageUri?.toString())
                    }
                }
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
