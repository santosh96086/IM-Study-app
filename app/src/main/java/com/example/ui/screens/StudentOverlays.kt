package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.Chapter
import com.example.data.model.Course
import com.example.data.model.NotificationCategory
import com.example.data.model.PdfMaterial
import com.example.data.model.PdfReadingProgress
import com.example.data.model.SearchResultItem
import com.example.data.model.SearchResultType
import com.example.data.model.Subject
import com.example.data.model.VideoLecture
import com.example.data.model.VideoWatchProgress
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    query: String,
    results: List<SearchResultItem>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    courses: List<Course>,
    onQueryChange: (String) -> Unit,
    onSelectVideo: (VideoLecture) -> Unit,
    onSelectPdf: (PdfMaterial) -> Unit,
    onSelectCourse: (Course) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text("Global Search", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search videos, courses, subjects, chapters, PDFs...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
            )
            Spacer(Modifier.height(14.dp))
            if (query.isBlank()) {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "Search IM Study App",
                    message = "Find lectures, topics, PDF notes, courses, subjects, and chapters instantly.",
                )
            } else if (results.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "No matching results",
                    message = "Try a different keyword, topic, or course title.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { "${it.type.name}_${it.id}" }) { item ->
                        Card(
                            onClick = {
                                when (item.type) {
                                    SearchResultType.VIDEO -> videos.firstOrNull { it.id == item.id }?.let(onSelectVideo)
                                    SearchResultType.PDF -> pdfs.firstOrNull { it.id == item.id }?.let(onSelectPdf)
                                    SearchResultType.COURSE -> courses.firstOrNull { it.id == item.id }?.let(onSelectCourse)
                                    else -> Unit
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val icon = when (item.type) {
                                    SearchResultType.VIDEO -> Icons.Default.PlayCircleFilled
                                    SearchResultType.PDF -> Icons.Default.AutoStories
                                    SearchResultType.COURSE -> Icons.Default.School
                                    else -> Icons.Default.MenuBook
                                }
                                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                StatusPill(
                                    text = item.type.label,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<AppNotification>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 280.dp, max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text("Notifications", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            if (notifications.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Notifications,
                    title = "You're all caught up",
                    message = "New videos, PDFs, courses, and announcements from admins will show up here.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(notifications, key = { it.id }) { notif ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusPill(
                                        text = notif.category.label,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = formatTimestamp(notif.createdAt?.toDate()?.time),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailSheet(
    course: Course,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    watchProgress: List<VideoWatchProgress>,
    readingProgress: List<PdfReadingProgress>,
    onPlayVideo: (VideoLecture) -> Unit,
    onOpenPdf: (PdfMaterial) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(course.title, style = MaterialTheme.typography.headlineMedium)
                Text("By ${course.instructorName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                if (course.description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(course.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (subjects.isEmpty() && videos.isEmpty() && pdfs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Campaign,
                        title = "Content coming soon",
                        message = "Subjects, chapters, videos, and PDFs for this course haven't been published yet.",
                    )
                }
            } else {
                subjects.forEach { subj ->
                    item(key = "subj_${subj.id}") {
                        Text(subj.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    val subjChapters = chapters.filter { it.subjectId == subj.id }
                    subjChapters.forEach { chap ->
                        item(key = "chap_${chap.id}") {
                            Text(chap.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                        val chapVideos = videos.filter { it.chapterId == chap.id }
                        items(chapVideos, key = { "v_${it.id}" }) { vid ->
                            VideoLectureRowCard(vid, watchProgress.firstOrNull { it.videoId == vid.id }) { onPlayVideo(vid) }
                        }
                        val chapPdfs = pdfs.filter { it.chapterId == chap.id }
                        items(chapPdfs, key = { "p_${it.id}" }) { pdf ->
                            PdfMaterialRowCard(pdf, readingProgress.firstOrNull { it.pdfId == pdf.id }) { onOpenPdf(pdf) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
