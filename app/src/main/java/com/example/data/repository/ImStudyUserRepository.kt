package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ActivityLog
import com.example.data.model.AdminPermission
import com.example.data.model.AppConstants
import com.example.data.model.PdfReadingProgress
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.UserRoleType
import com.example.data.model.VideoWatchProgress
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

class ImStudyUserRepository(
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

    suspend fun ensureUserProfileAndRole(): Result<UserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated."))
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        return try {
            val isBootstrap = user.isEmailVerified && AppConstants.isBootstrapSuperAdminEmail(user.email)
            val existingSnap = userRef.get().await()
            val email = (user.email ?: "unknown@example.com").take(200)
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@")).take(120)
            val photoUrl = user.photoUrl?.toString().orEmpty().take(1000)

            val profile = if (!existingSnap.exists()) {
                val role = if (isBootstrap) UserRoleType.SUPER_ADMIN.name else UserRoleType.STUDENT.name
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    put("email", email)
                    if (photoUrl.isNotBlank()) put("photoUrl", photoUrl)
                    put("role", role)
                    put("active", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                userRef.set(payload).await()
                if (isBootstrap) {
                    ensureBootstrapRoleDoc(uid, email, displayName)
                }
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    email = email,
                    photoUrl = photoUrl,
                    role = role,
                    active = true,
                )
            } else {
                val parsed = existingSnap.toObject(UserProfile::class.java, ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, displayName = displayName, email = email)
                if (isBootstrap) {
                    ensureBootstrapRoleDoc(uid, email, parsed.displayName.ifBlank { displayName })
                }
                parsed
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    private suspend fun ensureBootstrapRoleDoc(uid: String, email: String, displayName: String) {
        val roleRef = db.collection("user_roles").document(uid)
        val roleSnap = roleRef.get().await()
        if (!roleSnap.exists()) {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "email" to email,
                "displayName" to displayName,
                "role" to UserRoleType.SUPER_ADMIN.name,
                "assignedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roleRef.set(payload).await()
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId).snapshots().map { snap ->
            snap.toObject(UserProfile::class.java, ESTIMATE)
        }

    fun observeUserRole(userId: String): Flow<UserRole?> =
        db.collection("user_roles").document(userId).snapshots().map { snap ->
            snap.toObject(UserRole::class.java, ESTIMATE)
        }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots().map { snap ->
            snap.toObjects(UserProfile::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAllRoles(): Flow<List<UserRole>> =
        db.collection("user_roles").snapshots().map { snap ->
            snap.toObjects(UserRole::class.java, ESTIMATE)
                .sortedBy { it.role }
        }

    fun observeAllPermissions(): Flow<List<AdminPermission>> =
        db.collection("admin_permissions").snapshots().map { snap ->
            snap.toObjects(AdminPermission::class.java, ESTIMATE)
        }

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        db.collection("activity_logs").snapshots().map { snap ->
            snap.toObjects(ActivityLog::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    suspend fun updateOwnProfile(displayName: String, mobileNumber: String): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = displayName.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty."))
        val payload = mapOf<String, Any>(
            "displayName" to cleanName,
            "mobileNumber" to mobileNumber.trim().take(25),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("users").document(uid).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun setUserActiveStatus(targetUserId: String, active: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(targetUserId)
            .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
        Result.failure(e)
    }

    suspend fun assignUserRole(
        targetUser: UserProfile,
        newRole: UserRoleType,
    ): Result<Unit> = try {
        val actorUid = requireUserId()
        val targetUid = targetUser.userId.ifBlank { targetUser.id }
        val roleRef = db.collection("user_roles").document(targetUid)
        val existingRole = roleRef.get().await()

        if (newRole == UserRoleType.STUDENT) {
            if (existingRole.exists()) roleRef.delete().await()
            val permRef = db.collection("admin_permissions").document(targetUid)
            if (permRef.get().await().exists()) permRef.delete().await()
        } else {
            if (!existingRole.exists()) {
                roleRef.set(
                    mapOf<String, Any>(
                        "userId" to targetUid,
                        "email" to targetUser.email.take(200),
                        "displayName" to targetUser.displayName.ifBlank { targetUser.email }.take(120),
                        "role" to newRole.name,
                        "assignedBy" to actorUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                roleRef.update(
                    mapOf<String, Any>(
                        "email" to targetUser.email.take(200),
                        "displayName" to targetUser.displayName.ifBlank { targetUser.email }.take(120),
                        "role" to newRole.name,
                        "assignedBy" to actorUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            if (newRole == UserRoleType.ADMIN || newRole == UserRoleType.SUPER_ADMIN) {
                saveAdminPermissions(
                    AdminPermission(
                        userId = targetUid,
                        canManageStudents = true,
                        canManageVideos = true,
                        canManagePdfs = true,
                        canManageCourses = true,
                        canManageDrive = newRole == UserRoleType.SUPER_ADMIN,
                        canSendNotifications = true,
                    )
                )
            }
        }
        db.collection("users").document(targetUid)
            .update(mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "user_roles/${targetUser.id}")
        Result.failure(e)
    }

    suspend fun saveAdminPermissions(permission: AdminPermission): Result<Unit> = try {
        val actorUid = requireUserId()
        val ref = db.collection("admin_permissions").document(permission.userId)
        val payload = mapOf<String, Any>(
            "userId" to permission.userId,
            "canManageStudents" to permission.canManageStudents,
            "canManageVideos" to permission.canManageVideos,
            "canManagePdfs" to permission.canManagePdfs,
            "canManageCourses" to permission.canManageCourses,
            "canManageDrive" to permission.canManageDrive,
            "canSendNotifications" to permission.canSendNotifications,
            "updatedBy" to actorUid,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admin_permissions/${permission.userId}")
        Result.failure(e)
    }

    suspend fun logActivity(
        action: String,
        targetType: String,
        targetId: String,
        details: String,
    ): Result<Unit> = try {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = db.collection("activity_logs").document()
        val payload = mapOf<String, Any>(
            "actorUid" to user.uid,
            "actorEmail" to (user.email ?: "").take(200),
            "actorName" to (user.displayName ?: user.email ?: "Admin").take(120),
            "action" to action.trim().take(120),
            "targetType" to targetType.trim().take(80),
            "targetId" to targetId.trim().take(128),
            "details" to details.trim().take(1000),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "activity_logs")
        Result.failure(e)
    }

    // --- PER-USER VIDEO WATCH PROGRESS (Resume Watching) ---

    fun observeVideoProgress(userId: String): Flow<List<VideoWatchProgress>> =
        db.collection("users").document(userId).collection("video_watch_progress")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoWatchProgress::class.java, ESTIMATE)
                    .sortedByDescending { it.lastWatchedAt?.seconds ?: 0L }
            }

    suspend fun saveVideoProgress(
        videoId: String,
        videoTitle: String,
        courseId: String,
        thumbnailUrl: String,
        positionMs: Long,
        durationMs: Long,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safePos = positionMs.coerceIn(0L, 86_400_000L)
        val safeDur = durationMs.coerceIn(0L, 86_400_000L)
        val pct = if (safeDur > 0L) ((safePos * 100L) / safeDur).coerceIn(0L, 100L) else 0L
        val completed = pct >= 92L
        val ref = db.collection("users").document(uid)
            .collection("video_watch_progress").document(videoId)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("videoId", videoId)
                put("videoTitle", videoTitle.trim().take(200).ifEmpty { "Lecture" })
                put("courseId", courseId)
                if (thumbnailUrl.isNotBlank()) put("thumbnailUrl", thumbnailUrl.trim().take(1000))
                put("positionMs", safePos)
                put("durationMs", safeDur)
                put("progressPercent", pct)
                put("completed", completed)
                put("lastWatchedAt", FieldValue.serverTimestamp())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
        } else {
            val payload = mapOf<String, Any>(
                "videoTitle" to videoTitle.trim().take(200).ifEmpty { "Lecture" },
                "courseId" to courseId,
                "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                "positionMs" to safePos,
                "durationMs" to safeDur,
                "progressPercent" to pct,
                "completed" to completed,
                "lastWatchedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(payload).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/video_watch_progress/$videoId")
        Result.failure(e)
    }

    // --- PER-USER PDF READING PROGRESS (Last Read Page) ---

    fun observePdfProgress(userId: String): Flow<List<PdfReadingProgress>> =
        db.collection("users").document(userId).collection("pdf_reading_progress")
            .snapshots()
            .map { snap ->
                snap.toObjects(PdfReadingProgress::class.java, ESTIMATE)
                    .sortedByDescending { it.lastReadAt?.seconds ?: 0L }
            }

    suspend fun savePdfProgress(
        pdfId: String,
        pdfTitle: String,
        courseId: String,
        thumbnailUrl: String,
        lastPage: Int,
        totalPages: Int,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeTotal = totalPages.coerceIn(1, 10000).toLong()
        val safePage = lastPage.coerceIn(1, safeTotal.toInt()).toLong()
        val pct = ((safePage * 100L) / safeTotal).coerceIn(0L, 100L)
        val ref = db.collection("users").document(uid)
            .collection("pdf_reading_progress").document(pdfId)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("pdfId", pdfId)
                put("pdfTitle", pdfTitle.trim().take(200).ifEmpty { "Study Material" })
                put("courseId", courseId)
                if (thumbnailUrl.isNotBlank()) put("thumbnailUrl", thumbnailUrl.trim().take(1000))
                put("lastPage", safePage)
                put("totalPages", safeTotal)
                put("progressPercent", pct)
                put("lastReadAt", FieldValue.serverTimestamp())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
        } else {
            val payload = mapOf<String, Any>(
                "pdfTitle" to pdfTitle.trim().take(200).ifEmpty { "Study Material" },
                "courseId" to courseId,
                "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                "lastPage" to safePage,
                "totalPages" to safeTotal,
                "progressPercent" to pct,
                "lastReadAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(payload).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/pdf_reading_progress/$pdfId")
        Result.failure(e)
    }
}
