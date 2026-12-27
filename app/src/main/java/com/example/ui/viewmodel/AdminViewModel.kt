package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyErrorMessage
import com.example.data.model.ActivityLog
import com.example.data.model.AdminPermission
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.Chapter
import com.example.data.model.ContentSourceType
import com.example.data.model.Course
import com.example.data.model.DriveAccountStatus
import com.example.data.model.GoogleDriveAccount
import com.example.data.model.NotificationCategory
import com.example.data.model.PdfMaterial
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.UserRoleType
import com.example.data.model.VideoLecture
import com.example.data.repository.ImStudyContentRepository
import com.example.data.repository.ImStudyUserRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun <T> Flow<List<T>>.safeList(tag: String, label: String): Flow<List<T>> =
    this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(tag, "Error observing $label", firestoreError ?: error)
        emit(emptyList())
    }

class AdminViewModel(
    private val contentRepo: ImStudyContentRepository,
    private val userRepo: ImStudyUserRepository,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val users: StateFlow<List<UserProfile>> =
        userRepo.observeAllUsers().safeList(TAG, "users")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roles: StateFlow<List<UserRole>> =
        userRepo.observeAllRoles().safeList(TAG, "roles")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val permissions: StateFlow<List<AdminPermission>> =
        userRepo.observeAllPermissions().safeList(TAG, "permissions")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val courses: StateFlow<List<Course>> =
        contentRepo.observeCourses(publishedOnly = false).safeList(TAG, "courses")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val subjects: StateFlow<List<Subject>> =
        contentRepo.observeSubjects(publishedOnly = false).safeList(TAG, "subjects")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chapters: StateFlow<List<Chapter>> =
        contentRepo.observeChapters(publishedOnly = false).safeList(TAG, "chapters")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val videos: StateFlow<List<VideoLecture>> =
        contentRepo.observeVideos(publishedOnly = false).safeList(TAG, "videos")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pdfs: StateFlow<List<PdfMaterial>> =
        contentRepo.observePdfs(publishedOnly = false).safeList(TAG, "pdfs")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val driveAccounts: StateFlow<List<GoogleDriveAccount>> =
        contentRepo.observeDriveAccounts().safeList(TAG, "drive accounts")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> =
        contentRepo.observeNotifications().safeList(TAG, "notifications")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> =
        userRepo.observeActivityLogs().safeList(TAG, "activity logs")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appSettings: StateFlow<AppSettings> =
        contentRepo.observeAppSettings()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(AppSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    private fun handleResult(result: Result<*>, successMsg: String, fallbackErr: String, onSuccess: () -> Unit = {}) {
        if (result.isSuccess) {
            onSuccess()
            _events.tryEmit(successMsg)
        } else {
            _events.tryEmit(friendlyErrorMessage(result.exceptionOrNull()!!, fallbackErr))
        }
    }

    fun saveCourse(
        existingId: String?,
        title: String,
        description: String,
        instructorName: String,
        thumbnailUrl: String,
        published: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = contentRepo.saveCourse(existingId, title, description, instructorName, thumbnailUrl, published)
            handleResult(res, if (existingId == null) "Course created." else "Course updated.", "Failed to save course.") {
                viewModelScope.launch {
                    userRepo.logActivity(
                        if (existingId == null) "CREATE_COURSE" else "UPDATE_COURSE",
                        "course",
                        res.getOrDefault(""),
                        "Course: $title (published=$published)"
                    )
                }
                onDone()
            }
        }
    }

    fun deleteCourse(course: Course) {
        viewModelScope.launch {
            val res = contentRepo.deleteCourse(course.id)
            handleResult(res, "Course deleted.", "Failed to delete course.") {
                viewModelScope.launch {
                    userRepo.logActivity("DELETE_COURSE", "course", course.id, "Deleted ${course.title}")
                }
            }
        }
    }

    fun saveSubject(
        existingId: String?,
        courseId: String,
        title: String,
        description: String,
        sortOrder: Long,
        published: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = contentRepo.saveSubject(existingId, courseId, title, description, sortOrder, published)
            handleResult(res, "Subject saved.", "Failed to save subject.") {
                viewModelScope.launch {
                    userRepo.logActivity(
                        if (existingId == null) "CREATE_SUBJECT" else "UPDATE_SUBJECT",
                        "subject",
                        res.getOrDefault(""),
                        "Subject: $title"
                    )
                }
                onDone()
            }
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch {
            val res = contentRepo.deleteSubject(subject.id)
            handleResult(res, "Subject deleted.", "Failed to delete subject.") {
                viewModelScope.launch {
                    userRepo.logActivity("DELETE_SUBJECT", "subject", subject.id, "Deleted ${subject.title}")
                }
            }
        }
    }

    fun saveChapter(
        existingId: String?,
        courseId: String,
        subjectId: String,
        title: String,
        description: String,
        sortOrder: Long,
        published: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = contentRepo.saveChapter(existingId, courseId, subjectId, title, description, sortOrder, published)
            handleResult(res, "Chapter saved.", "Failed to save chapter.") {
                viewModelScope.launch {
                    userRepo.logActivity(
                        if (existingId == null) "CREATE_CHAPTER" else "UPDATE_CHAPTER",
                        "chapter",
                        res.getOrDefault(""),
                        "Chapter: $title"
                    )
                }
                onDone()
            }
        }
    }

    fun deleteChapter(chapter: Chapter) {
        viewModelScope.launch {
            val res = contentRepo.deleteChapter(chapter.id)
            handleResult(res, "Chapter deleted.", "Failed to delete chapter.") {
                viewModelScope.launch {
                    userRepo.logActivity("DELETE_CHAPTER", "chapter", chapter.id, "Deleted ${chapter.title}")
                }
            }
        }
    }

    fun saveVideo(
        existingId: String?,
        title: String,
        description: String,
        courseId: String,
        subjectId: String,
        chapterId: String,
        topic: String,
        thumbnailUrl: String,
        videoUrl: String,
        driveAccountId: String,
        driveFileId: String,
        sourceType: ContentSourceType,
        durationSeconds: Long,
        published: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = contentRepo.saveVideo(
                existingId, title, description, courseId, subjectId, chapterId, topic,
                thumbnailUrl, videoUrl, driveAccountId, driveFileId, sourceType, durationSeconds, published
            )
            handleResult(res, if (existingId == null) "Video added." else "Video updated.", "Failed to save video.") {
                viewModelScope.launch {
                    userRepo.logActivity(
                        if (existingId == null) "ADD_VIDEO" else "UPDATE_VIDEO",
                        "video",
                        res.getOrDefault(""),
                        "Video: $title (${sourceType.name})"
                    )
                }
                onDone()
            }
        }
    }

    fun toggleVideoPublished(video: VideoLecture) {
        viewModelScope.launch {
            val next = !video.published
            val res = contentRepo.toggleVideoPublished(video.id, next)
            handleResult(res, if (next) "Video published." else "Video unpublished.", "Failed to update status.") {
                viewModelScope.launch {
                    userRepo.logActivity("TOGGLE_VIDEO_PUBLISH", "video", video.id, "${video.title} -> $next")
                }
            }
        }
    }

    fun deleteVideo(video: VideoLecture) {
        viewModelScope.launch {
            val res = contentRepo.deleteVideo(video.id)
            handleResult(res, "Video removed from app (Drive file kept).", "Failed to delete video.") {
                viewModelScope.launch {
                    userRepo.logActivity("DELETE_VIDEO", "video", video.id, "Removed ${video.title}")
                }
            }
        }
    }

    fun savePdf(
        existingId: String?,
        title: String,
        description: String,
        courseId: String,
        subjectId: String,
        chapterId: String,
        topic: String,
        thumbnailUrl: String,
        pdfUrl: String,
        driveAccountId: String,
        driveFileId: String,
        sourceType: ContentSourceType,
        pageCount: Long,
        downloadEnabled: Boolean,
        searchableText: String,
        published: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = contentRepo.savePdf(
                existingId, title, description, courseId, subjectId, chapterId, topic,
                thumbnailUrl, pdfUrl, driveAccountId, driveFileId, sourceType, pageCount,
                downloadEnabled, searchableText, published
            )
            handleResult(res, if (existingId == null) "PDF material added." else "PDF updated.", "Failed to save PDF.") {
                viewModelScope.launch {
                    userRepo.logActivity(
                        if (existingId == null) "ADD_PDF" else "UPDATE_PDF",
                        "pdf",
                        res.getOrDefault(""),
                        "PDF: $title (${sourceType.name})"
                    )
                }
                onDone()
            }
        }
    }

    fun togglePdfPublished(pdf: PdfMaterial) {
        viewModelScope.launch {
            val next = !pdf.published
            val res = contentRepo.togglePdfPublished(pdf.id, next)
            handleResult(res, if (next) "PDF published." else "PDF unpublished.", "Failed to update PDF.") {
                viewModelScope.launch {
                    userRepo.logActivity("TOGGLE_PDF_PUBLISH", "pdf", pdf.id, "${pdf.title} -> $next")
                }
            }
        }
    }

    fun togglePdfDownload(pdf: PdfMaterial) {
        viewModelScope.launch {
            val next = !pdf.downloadEnabled
            val res = contentRepo.togglePdfDownload(pdf.id, next)
            handleResult(res, if (next) "Download enabled." else "Download disabled.", "Failed to update setting.") {
                viewModelScope.launch {
                    userRepo.logActivity("TOGGLE_PDF_DOWNLOAD", "pdf", pdf.id, "${pdf.title} download=$next")
                }
            }
        }
    }

    fun deletePdf(pdf: PdfMaterial) {
        viewModelScope.launch {
            val res = contentRepo.deletePdf(pdf.id)
            handleResult(res, "PDF removed from app.", "Failed to delete PDF.") {
                viewModelScope.launch {
                    userRepo.logActivity("DELETE_PDF", "pdf", pdf.id, "Removed ${pdf.title}")
                }
            }
        }
    }

    fun saveDriveAccount(
        existingId: String?,
        email: String,
        label: String,
        folderId: String,
        folderName: String,
        storageLabel: String,
        fileCount: Long,
        oauthBackendConfigured: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val status = if (oauthBackendConfigured) DriveAccountStatus.CONNECTED else DriveAccountStatus.NEEDS_RECONNECT
            val res = contentRepo.saveDriveAccount(
                existingId, email, label, folderId, folderName, status, storageLabel, fileCount, oauthBackendConfigured
            )
            handleResult(res, "Google Drive account saved.", "Failed to save Drive account.") {
                viewModelScope.launch {
                    userRepo.logActivity(
                        if (existingId == null) "CONNECT_DRIVE" else "UPDATE_DRIVE",
                        "google_drive",
                        res.getOrDefault(""),
                        "$label ($email)"
                    )
                }
                onDone()
            }
        }
    }

    fun updateDriveStatus(account: GoogleDriveAccount, status: DriveAccountStatus) {
        viewModelScope.launch {
            val res = contentRepo.updateDriveStatus(account.id, status)
            handleResult(res, "Drive status updated to ${status.name}.", "Failed to update Drive status.") {
                viewModelScope.launch {
                    userRepo.logActivity("DRIVE_STATUS", "google_drive", account.id, "${account.displayLabel} -> ${status.name}")
                }
            }
        }
    }

    fun deleteDriveAccount(account: GoogleDriveAccount) {
        viewModelScope.launch {
            val res = contentRepo.deleteDriveAccount(account.id)
            handleResult(res, "Drive account removed.", "Failed to remove Drive account.") {
                viewModelScope.launch {
                    userRepo.logActivity("DISCONNECT_DRIVE", "google_drive", account.id, "Removed ${account.accountEmail}")
                }
            }
        }
    }

    fun assignRole(user: UserProfile, role: UserRoleType) {
        viewModelScope.launch {
            val res = userRepo.assignUserRole(user, role)
            handleResult(res, "${user.displayName} is now ${role.name}.", "Failed to assign role.") {
                viewModelScope.launch {
                    userRepo.logActivity("ASSIGN_ROLE", "user_role", user.userId.ifBlank { user.id }, "${user.email} -> ${role.name}")
                }
            }
        }
    }

    fun toggleUserActive(user: UserProfile) {
        viewModelScope.launch {
            val next = !user.active
            val res = userRepo.setUserActiveStatus(user.userId.ifBlank { user.id }, next)
            handleResult(res, if (next) "Student activated." else "Student deactivated.", "Failed to update student.") {
                viewModelScope.launch {
                    userRepo.logActivity("USER_STATUS", "user", user.userId.ifBlank { user.id }, "${user.email} active=$next")
                }
            }
        }
    }

    fun savePermissions(permission: AdminPermission) {
        viewModelScope.launch {
            val res = userRepo.saveAdminPermissions(permission)
            handleResult(res, "Permissions updated.", "Failed to save permissions.") {
                viewModelScope.launch {
                    userRepo.logActivity("UPDATE_PERMISSIONS", "admin_permission", permission.userId, "Updated permissions")
                }
            }
        }
    }

    fun sendNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        senderName: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = contentRepo.sendNotification(title, message, category, "", senderName)
            handleResult(res, "Notification sent to students.", "Failed to send notification.") {
                viewModelScope.launch {
                    userRepo.logActivity("SEND_NOTIFICATION", "notification", res.getOrDefault(""), "$title (${category.name})")
                }
                onDone()
            }
        }
    }

    fun deleteNotification(notification: AppNotification) {
        viewModelScope.launch {
            val res = contentRepo.deleteNotification(notification.id)
            handleResult(res, "Notification deleted.", "Failed to delete notification.")
        }
    }

    fun saveSettings(
        welcomeMessage: String,
        primaryAdminEmail: String,
        driveOAuthClientId: String,
        driveBackendUrl: String,
    ) {
        viewModelScope.launch {
            val res = contentRepo.saveAppSettings(welcomeMessage, primaryAdminEmail, driveOAuthClientId, driveBackendUrl)
            handleResult(res, "App settings saved.", "Failed to save settings.") {
                viewModelScope.launch {
                    userRepo.logActivity("UPDATE_SETTINGS", "app_settings", "general", "Updated app settings")
                }
            }
        }
    }

    companion object {
        private const val TAG = "AdminVM"
    }
}
