package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppConstants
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
import com.example.data.model.VideoLecture
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ImStudyContentRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    // --- READ STREAMS (STUDENT: published == true strictly aligned with firestore.rules) ---

    fun observeCourses(publishedOnly: Boolean): Flow<List<Course>> {
        val base = db.collection("courses")
        val query = if (publishedOnly) base.whereEqualTo("published", true) else base
        return query.snapshots().map { snap ->
            snap.toObjects(Course::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeSubjects(publishedOnly: Boolean): Flow<List<Subject>> {
        val base = db.collection("subjects")
        val query = if (publishedOnly) base.whereEqualTo("published", true) else base
        return query.snapshots().map { snap ->
            snap.toObjects(Subject::class.java, ESTIMATE).sortedBy { it.sortOrder }
        }
    }

    fun observeChapters(publishedOnly: Boolean): Flow<List<Chapter>> {
        val base = db.collection("chapters")
        val query = if (publishedOnly) base.whereEqualTo("published", true) else base
        return query.snapshots().map { snap ->
            snap.toObjects(Chapter::class.java, ESTIMATE).sortedBy { it.sortOrder }
        }
    }

    fun observeVideos(publishedOnly: Boolean): Flow<List<VideoLecture>> {
        val base = db.collection("videos")
        val query = if (publishedOnly) base.whereEqualTo("published", true) else base
        return query.snapshots().map { snap ->
            snap.toObjects(VideoLecture::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observePdfs(publishedOnly: Boolean): Flow<List<PdfMaterial>> {
        val base = db.collection("pdf_materials")
        val query = if (publishedOnly) base.whereEqualTo("published", true) else base
        return query.snapshots().map { snap ->
            snap.toObjects(PdfMaterial::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeNotifications(): Flow<List<AppNotification>> =
        db.collection("notifications").snapshots().map { snap ->
            snap.toObjects(AppNotification::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeDriveAccounts(): Flow<List<GoogleDriveAccount>> =
        db.collection("google_drive_accounts").snapshots().map { snap ->
            snap.toObjects(GoogleDriveAccount::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAppSettings(): Flow<AppSettings> =
        db.collection("app_settings").document("general").snapshots().map { snap ->
            snap.toObject(AppSettings::class.java, ESTIMATE) ?: AppSettings(id = "general")
        }

    // --- COURSES CRUD ---

    suspend fun saveCourse(
        existingId: String?,
        title: String,
        description: String,
        instructorName: String,
        thumbnailUrl: String,
        published: Boolean,
    ): Result<String> {
        val cleanTitle = title.trim().take(160)
        val cleanDesc = description.trim().take(2000)
        val cleanInstructor = instructorName.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Course title is required."))
        if (cleanInstructor.isEmpty()) return Result.failure(IllegalArgumentException("Instructor name is required."))

        val ref = if (existingId.isNullOrBlank()) db.collection("courses").document()
        else db.collection("courses").document(existingId)
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = buildMap<String, Any> {
                    put("title", cleanTitle)
                    put("description", cleanDesc)
                    put("instructorName", cleanInstructor)
                    if (thumbnailUrl.isNotBlank()) put("thumbnailUrl", thumbnailUrl.trim().take(1000))
                    put("published", published)
                    put("createdBy", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("title", cleanTitle)
                    put("description", cleanDesc)
                    put("instructorName", cleanInstructor)
                    put("thumbnailUrl", thumbnailUrl.trim().take(1000))
                    put("published", published)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> = deleteDoc("courses", courseId)

    // --- SUBJECTS CRUD ---

    suspend fun saveSubject(
        existingId: String?,
        courseId: String,
        title: String,
        description: String,
        sortOrder: Long,
        published: Boolean,
    ): Result<String> {
        val cleanTitle = title.trim().take(160)
        if (courseId.isBlank() || cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Course and subject title are required."))
        }
        val ref = if (existingId.isNullOrBlank()) db.collection("subjects").document()
        else db.collection("subjects").document(existingId)
        return try {
            requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = buildMap<String, Any> {
                    put("courseId", courseId)
                    put("title", cleanTitle)
                    if (description.isNotBlank()) put("description", description.trim().take(1000))
                    put("sortOrder", sortOrder.coerceIn(0L, 10000L))
                    put("published", published)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = mapOf<String, Any>(
                    "courseId" to courseId,
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> = deleteDoc("subjects", subjectId)

    // --- CHAPTERS CRUD ---

    suspend fun saveChapter(
        existingId: String?,
        courseId: String,
        subjectId: String,
        title: String,
        description: String,
        sortOrder: Long,
        published: Boolean,
    ): Result<String> {
        val cleanTitle = title.trim().take(160)
        if (courseId.isBlank() || subjectId.isBlank() || cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Course, subject, and chapter title are required."))
        }
        val ref = if (existingId.isNullOrBlank()) db.collection("chapters").document()
        else db.collection("chapters").document(existingId)
        return try {
            requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = buildMap<String, Any> {
                    put("courseId", courseId)
                    put("subjectId", subjectId)
                    put("title", cleanTitle)
                    if (description.isNotBlank()) put("description", description.trim().take(1000))
                    put("sortOrder", sortOrder.coerceIn(0L, 10000L))
                    put("published", published)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = mapOf<String, Any>(
                    "courseId" to courseId,
                    "subjectId" to subjectId,
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteChapter(chapterId: String): Result<Unit> = deleteDoc("chapters", chapterId)

    // --- VIDEOS CRUD ---

    suspend fun saveVideo(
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
    ): Result<String> {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Video title is required."))
        if (courseId.isBlank() || subjectId.isBlank() || chapterId.isBlank()) {
            return Result.failure(IllegalArgumentException("Select a course, subject, and chapter."))
        }
        val ref = if (existingId.isNullOrBlank()) db.collection("videos").document()
        else db.collection("videos").document(existingId)
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = buildMap<String, Any> {
                    put("title", cleanTitle)
                    put("description", description.trim().take(4000))
                    put("courseId", courseId)
                    put("subjectId", subjectId)
                    put("chapterId", chapterId)
                    put("topic", topic.trim().take(200))
                    if (thumbnailUrl.isNotBlank()) put("thumbnailUrl", thumbnailUrl.trim().take(1000))
                    put("videoUrl", videoUrl.trim().take(2000))
                    if (driveAccountId.isNotBlank()) put("driveAccountId", driveAccountId.trim().take(128))
                    if (driveFileId.isNotBlank()) put("driveFileId", driveFileId.trim().take(256))
                    put("sourceType", sourceType.name)
                    put("durationSeconds", durationSeconds.coerceIn(0L, 86400L))
                    put("published", published)
                    put("viewCount", 0L)
                    put("createdBy", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = mapOf<String, Any>(
                    "title" to cleanTitle,
                    "description" to description.trim().take(4000),
                    "courseId" to courseId,
                    "subjectId" to subjectId,
                    "chapterId" to chapterId,
                    "topic" to topic.trim().take(200),
                    "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                    "videoUrl" to videoUrl.trim().take(2000),
                    "driveAccountId" to driveAccountId.trim().take(128),
                    "driveFileId" to driveFileId.trim().take(256),
                    "sourceType" to sourceType.name,
                    "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleVideoPublished(videoId: String, published: Boolean): Result<Unit> =
        updatePublished("videos", videoId, published)

    suspend fun incrementVideoView(videoId: String): Result<Unit> = try {
        requireUserId()
        db.collection("videos").document(videoId)
            .update("viewCount", FieldValue.increment(1L)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "videos/$videoId")
        Result.failure(e)
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> = deleteDoc("videos", videoId)

    // --- PDF MATERIALS CRUD ---

    suspend fun savePdf(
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
    ): Result<String> {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("PDF title is required."))
        if (courseId.isBlank() || subjectId.isBlank() || chapterId.isBlank()) {
            return Result.failure(IllegalArgumentException("Select a course, subject, and chapter."))
        }
        val ref = if (existingId.isNullOrBlank()) db.collection("pdf_materials").document()
        else db.collection("pdf_materials").document(existingId)
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = buildMap<String, Any> {
                    put("title", cleanTitle)
                    put("description", description.trim().take(4000))
                    put("courseId", courseId)
                    put("subjectId", subjectId)
                    put("chapterId", chapterId)
                    put("topic", topic.trim().take(200))
                    if (thumbnailUrl.isNotBlank()) put("thumbnailUrl", thumbnailUrl.trim().take(1000))
                    put("pdfUrl", pdfUrl.trim().take(2000))
                    if (driveAccountId.isNotBlank()) put("driveAccountId", driveAccountId.trim().take(128))
                    if (driveFileId.isNotBlank()) put("driveFileId", driveFileId.trim().take(256))
                    put("sourceType", sourceType.name)
                    put("pageCount", pageCount.coerceIn(1L, 10000L))
                    put("downloadEnabled", downloadEnabled)
                    if (searchableText.isNotBlank()) put("searchableText", searchableText.trim().take(20000))
                    put("published", published)
                    put("readCount", 0L)
                    put("createdBy", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = mapOf<String, Any>(
                    "title" to cleanTitle,
                    "description" to description.trim().take(4000),
                    "courseId" to courseId,
                    "subjectId" to subjectId,
                    "chapterId" to chapterId,
                    "topic" to topic.trim().take(200),
                    "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                    "pdfUrl" to pdfUrl.trim().take(2000),
                    "driveAccountId" to driveAccountId.trim().take(128),
                    "driveFileId" to driveFileId.trim().take(256),
                    "sourceType" to sourceType.name,
                    "pageCount" to pageCount.coerceIn(1L, 10000L),
                    "downloadEnabled" to downloadEnabled,
                    "searchableText" to searchableText.trim().take(20000),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun togglePdfPublished(pdfId: String, published: Boolean): Result<Unit> =
        updatePublished("pdf_materials", pdfId, published)

    suspend fun togglePdfDownload(pdfId: String, enabled: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("pdf_materials").document(pdfId)
            .update(mapOf("downloadEnabled" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "pdf_materials/$pdfId")
        Result.failure(e)
    }

    suspend fun incrementPdfRead(pdfId: String): Result<Unit> = try {
        requireUserId()
        db.collection("pdf_materials").document(pdfId)
            .update("readCount", FieldValue.increment(1L)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "pdf_materials/$pdfId")
        Result.failure(e)
    }

    suspend fun deletePdf(pdfId: String): Result<Unit> = deleteDoc("pdf_materials", pdfId)

    // --- GOOGLE DRIVE ACCOUNTS (metadata only, no tokens stored on client) ---

    suspend fun saveDriveAccount(
        existingId: String?,
        accountEmail: String,
        displayLabel: String,
        folderId: String,
        folderName: String,
        status: DriveAccountStatus,
        storageUsedLabel: String,
        fileCount: Long,
        oauthBackendConfigured: Boolean,
    ): Result<String> {
        val cleanEmail = accountEmail.trim().take(200)
        val cleanLabel = displayLabel.trim().take(120)
        if (!cleanEmail.contains("@") || cleanLabel.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a valid Google account email and label."))
        }
        val ref = if (existingId.isNullOrBlank()) db.collection("google_drive_accounts").document()
        else db.collection("google_drive_accounts").document(existingId)
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = mapOf<String, Any>(
                    "accountEmail" to cleanEmail,
                    "displayLabel" to cleanLabel,
                    "folderId" to folderId.trim().take(256),
                    "folderName" to folderName.trim().take(200),
                    "status" to status.name,
                    "storageUsedLabel" to storageUsedLabel.trim().take(60),
                    "fileCount" to fileCount.coerceAtLeast(0L),
                    "oauthBackendConfigured" to oauthBackendConfigured,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val payload = mapOf<String, Any>(
                    "accountEmail" to cleanEmail,
                    "displayLabel" to cleanLabel,
                    "folderId" to folderId.trim().take(256),
                    "folderName" to folderName.trim().take(200),
                    "status" to status.name,
                    "storageUsedLabel" to storageUsedLabel.trim().take(60),
                    "fileCount" to fileCount.coerceAtLeast(0L),
                    "oauthBackendConfigured" to oauthBackendConfigured,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateDriveStatus(accountId: String, status: DriveAccountStatus): Result<Unit> = try {
        requireUserId()
        db.collection("google_drive_accounts").document(accountId)
            .update(mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "google_drive_accounts/$accountId")
        Result.failure(e)
    }

    suspend fun deleteDriveAccount(accountId: String): Result<Unit> =
        deleteDoc("google_drive_accounts", accountId)

    // --- NOTIFICATIONS ---

    suspend fun sendNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        targetId: String = "",
        senderName: String,
    ): Result<String> {
        val cleanTitle = title.trim().take(160)
        val cleanMessage = message.trim().take(2000)
        if (cleanTitle.isEmpty() || cleanMessage.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and message are required."))
        }
        val ref = db.collection("notifications").document()
        return try {
            val uid = requireUserId()
            val payload = buildMap<String, Any> {
                put("title", cleanTitle)
                put("message", cleanMessage)
                put("type", category.name)
                if (targetId.isNotBlank()) put("targetId", targetId.trim().take(128))
                put("createdBy", uid)
                put("createdByName", senderName.ifBlank { "Admin" }.take(120))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> =
        deleteDoc("notifications", notificationId)

    // --- APP SETTINGS ---

    suspend fun saveAppSettings(
        welcomeMessage: String,
        primaryAdminEmail: String,
        driveOAuthClientId: String,
        driveBackendUrl: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("app_settings").document("general")
        val payload = buildMap<String, Any> {
            put("appName", AppConstants.APP_NAME)
            put("developerName", AppConstants.DEVELOPER_NAME)
            put("developerEmail", AppConstants.DEVELOPER_EMAIL)
            put("developerMobile", AppConstants.DEVELOPER_MOBILE)
            put("primaryAdminEmail", primaryAdminEmail.trim().take(200))
            put("welcomeMessage", welcomeMessage.trim().take(500))
            if (driveOAuthClientId.isNotBlank()) put("driveOAuthClientId", driveOAuthClientId.trim().take(300))
            if (driveBackendUrl.isNotBlank()) put("driveBackendUrl", driveBackendUrl.trim().take(500))
            put("updatedBy", uid)
            put("updatedAt", FieldValue.serverTimestamp())
        }
        ref.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/general")
        Result.failure(e)
    }

    private suspend fun updatePublished(collection: String, docId: String, published: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection(collection).document(docId)
            .update(mapOf("published" to published, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "$collection/$docId")
        Result.failure(e)
    }

    private suspend fun deleteDoc(collection: String, docId: String): Result<Unit> = try {
        requireUserId()
        require(docId.isNotBlank()) { "Document ID cannot be blank." }
        db.collection(collection).document(docId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$collection/$docId")
        Result.failure(e)
    }
}
