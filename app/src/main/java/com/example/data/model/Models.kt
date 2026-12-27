package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRoleType {
    STUDENT,
    ADMIN,
    SUPER_ADMIN;

    val isAdminOrAbove: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val isSuperAdmin: Boolean get() = this == SUPER_ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRoleType =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class ContentSourceType {
    URL,
    GOOGLE_DRIVE,
    DEVICE_UPLOAD;

    companion object {
        fun fromRaw(raw: String?): ContentSourceType =
            entries.firstOrNull { it.name == raw } ?: URL
    }
}

enum class DriveAccountStatus {
    CONNECTED,
    NEEDS_RECONNECT,
    DISCONNECTED;

    companion object {
        fun fromRaw(raw: String?): DriveAccountStatus =
            entries.firstOrNull { it.name == raw } ?: NEEDS_RECONNECT
    }
}

enum class NotificationCategory(val label: String) {
    NEW_VIDEO("New Video"),
    NEW_PDF("New PDF"),
    NEW_COURSE("New Course"),
    ANNOUNCEMENT("Announcement");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val mobileNumber: String = "",
    val photoUrl: String = "",
    val role: String = UserRoleType.STUDENT.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleType: UserRoleType get() = UserRoleType.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class UserRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRoleType.STUDENT.name,
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleType: UserRoleType get() = UserRoleType.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class AdminPermission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val canManageStudents: Boolean = true,
    val canManageVideos: Boolean = true,
    val canManagePdfs: Boolean = true,
    val canManageCourses: Boolean = true,
    val canManageDrive: Boolean = false,
    val canSendNotifications: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val instructorName: String = "",
    val thumbnailUrl: String = "",
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val description: String = "",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val description: String = "",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoLecture(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val topic: String = "",
    val thumbnailUrl: String = "",
    val videoUrl: String = "",
    val driveAccountId: String = "",
    val driveFileId: String = "",
    val sourceType: String = ContentSourceType.URL.name,
    val durationSeconds: Long = 0L,
    val published: Boolean = true,
    val viewCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val source: ContentSourceType get() = ContentSourceType.fromRaw(sourceType)
}

@Keep
@IgnoreExtraProperties
data class VideoWatchProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val videoTitle: String = "",
    val courseId: String = "",
    val thumbnailUrl: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val progressPercent: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val lastWatchedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PdfMaterial(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val topic: String = "",
    val thumbnailUrl: String = "",
    val pdfUrl: String = "",
    val driveAccountId: String = "",
    val driveFileId: String = "",
    val sourceType: String = ContentSourceType.URL.name,
    val pageCount: Long = 1L,
    val downloadEnabled: Boolean = false,
    val searchableText: String = "",
    val published: Boolean = true,
    val readCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val source: ContentSourceType get() = ContentSourceType.fromRaw(sourceType)
}

@Keep
@IgnoreExtraProperties
data class PdfReadingProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pdfId: String = "",
    val pdfTitle: String = "",
    val courseId: String = "",
    val thumbnailUrl: String = "",
    val lastPage: Long = 1L,
    val totalPages: Long = 1L,
    val progressPercent: Long = 0L,
    @ServerTimestamp val lastReadAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GoogleDriveAccount(
    @DocumentId val id: String = "",
    val accountEmail: String = "",
    val displayLabel: String = "",
    val folderId: String = "",
    val folderName: String = "",
    val status: String = DriveAccountStatus.CONNECTED.name,
    val storageUsedLabel: String = "0 MB / 15 GB",
    val fileCount: Long = 0L,
    val oauthBackendConfigured: Boolean = false,
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val accountStatus: DriveAccountStatus get() = DriveAccountStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = NotificationCategory.ANNOUNCEMENT.name,
    val targetId: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val category: NotificationCategory get() = NotificationCategory.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorName: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val appName: String = "IM Study App",
    val developerName: String = "Mausam Kumari",
    val developerEmail: String = "mausam091998@gmail.com",
    val developerMobile: String = "8198941209",
    val primaryAdminEmail: String = "madhubalachoudhary2@gmail.com",
    val welcomeMessage: String = "Learn • Watch • Read • Grow",
    val driveOAuthClientId: String = "",
    val driveBackendUrl: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class SearchResultType(val label: String) {
    VIDEO("Video"),
    PDF("PDF"),
    COURSE("Course"),
    SUBJECT("Subject"),
    CHAPTER("Chapter"),
}

data class SearchResultItem(
    val id: String,
    val type: SearchResultType,
    val title: String,
    val subtitle: String,
    val topic: String = "",
)

object AppConstants {
    const val APP_NAME = "IM Study App"
    const val TAGLINE = "Learn • Watch • Read • Grow"
    const val DEVELOPER_NAME = "Mausam Kumari"
    const val DEVELOPER_EMAIL = "mausam091998@gmail.com"
    const val DEVELOPER_MOBILE = "8198941209"
    const val PRIMARY_ADMIN_EMAIL = "madhubalachoudhary2@gmail.com"
    const val OWNER_BOOTSTRAP_EMAIL = "themask96086@gmail.com"
    val PLAYBACK_SPEEDS = listOf(0.5f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    fun isBootstrapSuperAdminEmail(email: String?): Boolean {
        val normalized = email?.trim()?.lowercase().orEmpty()
        return normalized == PRIMARY_ADMIN_EMAIL || normalized == OWNER_BOOTSTRAP_EMAIL
    }
}
