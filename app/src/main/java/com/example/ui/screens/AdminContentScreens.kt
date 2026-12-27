package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.ContentSourceType
import com.example.data.model.Course
import com.example.data.model.GoogleDriveAccount
import com.example.data.model.PdfMaterial
import com.example.data.model.Subject
import com.example.data.model.VideoLecture
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald500
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedId }?.second ?: "Select..."
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = { onSelect(id); expanded = false },
                )
            }
        }
    }
}

@Composable
fun AdminManageCoursesScreen(courses: List<Course>, adminViewModel: AdminViewModel) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var instructor by remember { mutableStateOf("Mausam Kumari") }
    var thumbUrl by remember { mutableStateOf("") }
    var published by remember { mutableStateOf(true) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create New Course", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = thumbUrl, onValueChange = { thumbUrl = it }, label = { Text("Thumbnail URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Publish immediately")
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                    Button(
                        onClick = {
                            adminViewModel.saveCourse(null, title, description, instructor, thumbUrl, published) {
                                title = ""; description = ""; thumbUrl = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Save Course")
                    }
                }
            }
        }
        if (courses.isEmpty()) {
            item { EmptyStateCard(Icons.Default.School, "No courses yet", "Create a course above to start organizing subjects and lectures.") }
        } else {
            items(courses, key = { it.id }) { c ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.title, style = MaterialTheme.typography.titleSmall)
                            Text("By ${c.instructorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = if (c.published) "Published" else "Draft",
                            containerColor = if (c.published) Emerald100 else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (c.published) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = { adminViewModel.deleteCourse(c) }) {
                            Icon(Icons.Default.Delete, "Delete course")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminManageSubjectsChaptersScreen(
    courses: List<Course>,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    adminViewModel: AdminViewModel,
) {
    var selectedCourseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var subjectTitle by remember { mutableStateOf("") }
    var selectedSubjectId by remember(subjects, selectedCourseId) {
        mutableStateOf(subjects.firstOrNull { it.courseId == selectedCourseId }?.id.orEmpty())
    }
    var chapterTitle by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Subject", style = MaterialTheme.typography.titleMedium)
                    SimpleDropdown("Course", courses.map { it.id to it.title }, selectedCourseId) { selectedCourseId = it }
                    OutlinedTextField(value = subjectTitle, onValueChange = { subjectTitle = it }, label = { Text("Subject Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            adminViewModel.saveSubject(null, selectedCourseId, subjectTitle, "", subjects.size.toLong(), true) {
                                subjectTitle = ""
                            }
                        },
                        enabled = selectedCourseId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Create Subject") }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Chapter", style = MaterialTheme.typography.titleMedium)
                    val filteredSubjects = subjects.filter { it.courseId == selectedCourseId }
                    SimpleDropdown("Subject", filteredSubjects.map { it.id to it.title }, selectedSubjectId) { selectedSubjectId = it }
                    OutlinedTextField(value = chapterTitle, onValueChange = { chapterTitle = it }, label = { Text("Chapter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            adminViewModel.saveChapter(null, selectedCourseId, selectedSubjectId, chapterTitle, "", chapters.size.toLong(), true) {
                                chapterTitle = ""
                            }
                        },
                        enabled = selectedCourseId.isNotBlank() && selectedSubjectId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Create Chapter") }
                }
            }
        }
        if (subjects.isEmpty()) {
            item { EmptyStateCard(Icons.Default.LibraryBooks, "No subjects yet", "Create a course first, then add subjects and chapters.") }
        } else {
            items(subjects, key = { it.id }) { s ->
                val chs = chapters.filter { it.subjectId == s.id }
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { adminViewModel.deleteSubject(s) }) { Icon(Icons.Default.Delete, "Delete subject") }
                        }
                        chs.forEach { ch ->
                            Row(Modifier.fillMaxWidth().padding(start = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("• ${ch.title}", style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { adminViewModel.deleteChapter(ch) }) { Icon(Icons.Default.Delete, "Delete chapter") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUploadVideoScreen(
    courses: List<Course>,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    driveAccounts: List<GoogleDriveAccount>,
    adminViewModel: AdminViewModel,
    onSaved: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var durationSec by remember { mutableStateOf("600") }
    var courseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var subjectId by remember(subjects, courseId) { mutableStateOf(subjects.firstOrNull { it.courseId == courseId }?.id.orEmpty()) }
    var chapterId by remember(chapters, subjectId) { mutableStateOf(chapters.firstOrNull { it.subjectId == subjectId }?.id.orEmpty()) }
    var sourceType by remember { mutableStateOf(ContentSourceType.URL) }
    var driveAccountId by remember(driveAccounts) { mutableStateOf(driveAccounts.firstOrNull()?.id.orEmpty()) }
    var driveFileId by remember { mutableStateOf("") }
    var published by remember { mutableStateOf(true) }

    // Zero-permission Photo Picker for device videos (Google Play policy compliant)
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            videoUrl = uri.toString()
            sourceType = ContentSourceType.DEVICE_UPLOAD
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Video Lecture", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    SimpleDropdown("Course", courses.map { it.id to it.title }, courseId) { courseId = it }
                    SimpleDropdown("Subject", subjects.filter { it.courseId == courseId }.map { it.id to it.title }, subjectId) { subjectId = it }
                    SimpleDropdown("Chapter", chapters.filter { it.subjectId == subjectId }.map { it.id to it.title }, chapterId) { chapterId = it }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ContentSourceType.entries.forEach { src ->
                            OutlinedButton(
                                onClick = { sourceType = src },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (sourceType == src) "• ${src.name.substringBefore("_")}" else src.name.substringBefore("_"), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }

                    if (sourceType == ContentSourceType.DEVICE_UPLOAD) {
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.VideoCall, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (videoUrl.startsWith("content://")) "Video Selected (Change)" else "Pick Video from Device")
                        }
                    } else if (sourceType == ContentSourceType.GOOGLE_DRIVE) {
                        SimpleDropdown(
                            "Google Drive Account",
                            driveAccounts.map { it.id to "${it.displayLabel} (${it.accountEmail})" },
                            driveAccountId,
                        ) { driveAccountId = it }
                        OutlinedTextField(value = driveFileId, onValueChange = { driveFileId = it }, label = { Text("Google Drive File ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }

                    OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Video Stream URL (MP4 / HLS / Content URI)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = thumbnailUrl, onValueChange = { thumbnailUrl = it }, label = { Text("Thumbnail URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = durationSec, onValueChange = { ch -> durationSec = ch.filter { it.isDigit() } }, label = { Text("Duration (seconds)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Publish immediately")
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                    Button(
                        onClick = {
                            adminViewModel.saveVideo(
                                existingId = null,
                                title = title,
                                description = description,
                                courseId = courseId,
                                subjectId = subjectId,
                                chapterId = chapterId,
                                topic = topic,
                                thumbnailUrl = thumbnailUrl,
                                videoUrl = videoUrl,
                                driveAccountId = driveAccountId,
                                driveFileId = driveFileId,
                                sourceType = sourceType,
                                durationSeconds = durationSec.toLongOrNull() ?: 0L,
                                published = published,
                                onDone = onSaved,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Video Lecture") }
                }
            }
        }
    }
}

@Composable
fun AdminManageVideosScreen(
    videos: List<VideoLecture>,
    courses: List<Course>,
    adminViewModel: AdminViewModel,
    onAddNew: () -> Unit,
) {
    val courseMap = remember(courses) { courses.associateBy { it.id } }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = onAddNew, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.VideoCall, null)
                Spacer(Modifier.width(6.dp))
                Text("Upload New Video")
            }
        }
        if (videos.isEmpty()) {
            item { EmptyStateCard(Icons.Default.VideoLibrary, "No videos uploaded", "Add a lecture from URL, device, or Google Drive.") }
        } else {
            items(videos, key = { it.id }) { v ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(v.title, style = MaterialTheme.typography.titleSmall)
                            Text("${courseMap[v.courseId]?.title ?: "Course"} • ${v.viewCount} views • ${v.source.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { adminViewModel.toggleVideoPublished(v) }) {
                            Icon(if (v.published) Icons.Default.Visibility else Icons.Default.VisibilityOff, "Toggle publish")
                        }
                        IconButton(onClick = { adminViewModel.deleteVideo(v) }) {
                            Icon(Icons.Default.Delete, "Remove from app")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUploadPdfScreen(
    courses: List<Course>,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    driveAccounts: List<GoogleDriveAccount>,
    adminViewModel: AdminViewModel,
    onSaved: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var pdfUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var pageCount by remember { mutableStateOf("20") }
    var searchableText by remember { mutableStateOf("") }
    var courseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var subjectId by remember(subjects, courseId) { mutableStateOf(subjects.firstOrNull { it.courseId == courseId }?.id.orEmpty()) }
    var chapterId by remember(chapters, subjectId) { mutableStateOf(chapters.firstOrNull { it.subjectId == subjectId }?.id.orEmpty()) }
    var sourceType by remember { mutableStateOf(ContentSourceType.URL) }
    var driveAccountId by remember(driveAccounts) { mutableStateOf(driveAccounts.firstOrNull()?.id.orEmpty()) }
    var driveFileId by remember { mutableStateOf("") }
    var downloadEnabled by remember { mutableStateOf(false) }
    var published by remember { mutableStateOf(true) }
    var pickedCount by remember { mutableStateOf(0) }

    // Zero-permission SAF multi-PDF picker
    val multiPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            pickedCount = uris.size
            pdfUrl = uris.first().toString()
            sourceType = ContentSourceType.DEVICE_UPLOAD
            if (uris.size > 1 && courseId.isNotBlank() && subjectId.isNotBlank() && chapterId.isNotBlank()) {
                uris.drop(1).forEachIndexed { idx, extraUri ->
                    adminViewModel.savePdf(
                        existingId = null,
                        title = "${title.ifBlank { "Study Material" }} (${idx + 2})",
                        description = description,
                        courseId = courseId,
                        subjectId = subjectId,
                        chapterId = chapterId,
                        topic = topic,
                        thumbnailUrl = thumbnailUrl,
                        pdfUrl = extraUri.toString(),
                        driveAccountId = driveAccountId,
                        driveFileId = driveFileId,
                        sourceType = ContentSourceType.DEVICE_UPLOAD,
                        pageCount = pageCount.toLongOrNull() ?: 1L,
                        downloadEnabled = downloadEnabled,
                        searchableText = searchableText,
                        published = published,
                    )
                }
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Upload PDF Study Material", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("PDF Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    SimpleDropdown("Course", courses.map { it.id to it.title }, courseId) { courseId = it }
                    SimpleDropdown("Subject", subjects.filter { it.courseId == courseId }.map { it.id to it.title }, subjectId) { subjectId = it }
                    SimpleDropdown("Chapter", chapters.filter { it.subjectId == subjectId }.map { it.id to it.title }, chapterId) { chapterId = it }

                    OutlinedButton(
                        onClick = { multiPdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.UploadFile, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedCount > 0) "$pickedCount PDF(s) Selected" else "Pick One or Multiple PDFs")
                    }

                    if (driveAccounts.isNotEmpty()) {
                        SimpleDropdown("Google Drive Account (optional)", driveAccounts.map { it.id to it.displayLabel }, driveAccountId) {
                            driveAccountId = it; sourceType = ContentSourceType.GOOGLE_DRIVE
                        }
                        OutlinedTextField(value = driveFileId, onValueChange = { driveFileId = it }, label = { Text("Drive File ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }

                    OutlinedTextField(value = pdfUrl, onValueChange = { pdfUrl = it }, label = { Text("Direct HTTPS PDF URL or Device URI") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pageCount, onValueChange = { ch -> pageCount = ch.filter { it.isDigit() } }, label = { Text("Total Pages") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = searchableText, onValueChange = { searchableText = it }, label = { Text("Key Terms / Search Index Notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Allow student PDF download")
                        Switch(checked = downloadEnabled, onCheckedChange = { downloadEnabled = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Publish immediately")
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                    Button(
                        onClick = {
                            adminViewModel.savePdf(
                                existingId = null,
                                title = title,
                                description = description,
                                courseId = courseId,
                                subjectId = subjectId,
                                chapterId = chapterId,
                                topic = topic,
                                thumbnailUrl = thumbnailUrl,
                                pdfUrl = pdfUrl,
                                driveAccountId = driveAccountId,
                                driveFileId = driveFileId,
                                sourceType = sourceType,
                                pageCount = pageCount.toLongOrNull() ?: 1L,
                                downloadEnabled = downloadEnabled,
                                searchableText = searchableText,
                                published = published,
                                onDone = onSaved,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save PDF Study Material") }
                }
            }
        }
    }
}

@Composable
fun AdminManagePdfsScreen(
    pdfs: List<PdfMaterial>,
    courses: List<Course>,
    adminViewModel: AdminViewModel,
    onAddNew: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val courseMap = remember(courses) { courses.associateBy { it.id } }
    val filtered = pdfs.filter { query.isBlank() || it.title.contains(query, true) || it.topic.contains(query, true) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search PDFs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(onClick = onAddNew, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.UploadFile, null)
                Spacer(Modifier.width(6.dp))
                Text("Upload New PDF")
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyStateCard(Icons.Default.AutoStories, "No PDFs found", "Upload study materials to display them in the book reader.") }
        } else {
            items(filtered, key = { it.id }) { p ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.title, style = MaterialTheme.typography.titleSmall)
                            Text("${courseMap[p.courseId]?.title ?: "Course"} • ${p.pageCount}p • ${p.readCount} reads", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { adminViewModel.togglePdfDownload(p) }) {
                            Icon(Icons.Default.Download, "Toggle download", tint = if (p.downloadEnabled) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { adminViewModel.togglePdfPublished(p) }) {
                            Icon(if (p.published) Icons.Default.Visibility else Icons.Default.VisibilityOff, "Toggle publish")
                        }
                        IconButton(onClick = { adminViewModel.deletePdf(p) }) {
                            Icon(Icons.Default.Delete, "Delete PDF")
                        }
                    }
                }
            }
        }
    }
}
