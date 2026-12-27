package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyErrorMessage
import com.example.data.model.AppConstants
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.Chapter
import com.example.data.model.Course
import com.example.data.model.PdfMaterial
import com.example.data.model.PdfReadingProgress
import com.example.data.model.SearchResultItem
import com.example.data.model.SearchResultType
import com.example.data.model.Subject
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.UserRoleType
import com.example.data.model.VideoLecture
import com.example.data.model.VideoWatchProgress
import com.example.data.repository.ImStudyContentRepository
import com.example.data.repository.ImStudyUserRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun <T> Flow<T>.toSafeUiState(tag: String, label: String): Flow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(tag, "Error observing $label", root)
            emit(UiState.Error(friendlyErrorMessage(root, "Failed to load $label")))
        }

class StudentViewModel(
    private val contentRepo: ImStudyContentRepository,
    private val userRepo: ImStudyUserRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _profileBootstrapped = MutableStateFlow(false)
    val profileBootstrapped: StateFlow<Boolean> = _profileBootstrapped.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = userRepo.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Profile error", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val userRoleDoc: StateFlow<UserRole?> = userRepo.observeUserRole(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Role error", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val effectiveRole: StateFlow<UserRoleType> = combine(userProfile, userRoleDoc) { profile, roleDoc ->
        val authUser = Firebase.auth.currentUser
        when {
            authUser?.isEmailVerified == true && AppConstants.isBootstrapSuperAdminEmail(authUser.email) ->
                UserRoleType.SUPER_ADMIN
            roleDoc != null -> roleDoc.roleType
            profile != null && profile.roleType == UserRoleType.STUDENT -> UserRoleType.STUDENT
            else -> UserRoleType.STUDENT
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserRoleType.STUDENT)

    val coursesState: StateFlow<UiState<List<Course>>> =
        contentRepo.observeCourses(publishedOnly = true)
            .toSafeUiState(TAG, "courses")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val subjectsState: StateFlow<UiState<List<Subject>>> =
        contentRepo.observeSubjects(publishedOnly = true)
            .toSafeUiState(TAG, "subjects")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chaptersState: StateFlow<UiState<List<Chapter>>> =
        contentRepo.observeChapters(publishedOnly = true)
            .toSafeUiState(TAG, "chapters")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val videosState: StateFlow<UiState<List<VideoLecture>>> =
        contentRepo.observeVideos(publishedOnly = true)
            .toSafeUiState(TAG, "videos")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pdfsState: StateFlow<UiState<List<PdfMaterial>>> =
        contentRepo.observePdfs(publishedOnly = true)
            .toSafeUiState(TAG, "PDF materials")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val watchProgress: StateFlow<List<VideoWatchProgress>> =
        userRepo.observeVideoProgress(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val readingProgress: StateFlow<List<PdfReadingProgress>> =
        userRepo.observePdfProgress(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> =
        contentRepo.observeNotifications()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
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

    val searchResults: StateFlow<List<SearchResultItem>> = combine(
        _searchQuery,
        videosState,
        pdfsState,
        coursesState,
        combine(subjectsState, chaptersState) { s, c -> s to c },
    ) { query, vState, pState, cState, subChap ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@combine emptyList()
        val (sState, chState) = subChap
        val results = mutableListOf<SearchResultItem>()
        (vState as? UiState.Success)?.data?.forEach { v ->
            if (v.title.lowercase().contains(q) || v.topic.lowercase().contains(q) || v.description.lowercase().contains(q)) {
                results.add(SearchResultItem(v.id, SearchResultType.VIDEO, v.title, v.description.take(80), v.topic))
            }
        }
        (pState as? UiState.Success)?.data?.forEach { p ->
            if (p.title.lowercase().contains(q) || p.topic.lowercase().contains(q) || p.description.lowercase().contains(q) || p.searchableText.lowercase().contains(q)) {
                results.add(SearchResultItem(p.id, SearchResultType.PDF, p.title, "${p.pageCount} pages • ${p.topic.ifBlank { "PDF" }}", p.topic))
            }
        }
        (cState as? UiState.Success)?.data?.forEach { c ->
            if (c.title.lowercase().contains(q) || c.description.lowercase().contains(q) || c.instructorName.lowercase().contains(q)) {
                results.add(SearchResultItem(c.id, SearchResultType.COURSE, c.title, c.instructorName))
            }
        }
        (sState as? UiState.Success)?.data?.forEach { s ->
            if (s.title.lowercase().contains(q) || s.description.lowercase().contains(q)) {
                results.add(SearchResultItem(s.id, SearchResultType.SUBJECT, s.title, s.description.take(60)))
            }
        }
        (chState as? UiState.Success)?.data?.forEach { ch ->
            if (ch.title.lowercase().contains(q) || ch.description.lowercase().contains(q)) {
                results.add(SearchResultItem(ch.id, SearchResultType.CHAPTER, ch.title, ch.description.take(60)))
            }
        }
        results
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val res = userRepo.ensureUserProfileAndRole()
            if (res.isFailure) {
                res.exceptionOrNull()?.let { _events.tryEmit(friendlyErrorMessage(it, "Could not sync profile.")) }
            }
            _profileBootstrapped.value = true
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateProfile(displayName: String, mobileNumber: String) {
        viewModelScope.launch {
            val res = userRepo.updateOwnProfile(displayName, mobileNumber)
            _events.tryEmit(
                if (res.isSuccess) "Profile updated successfully."
                else friendlyErrorMessage(res.exceptionOrNull()!!, "Failed to update profile.")
            )
        }
    }

    fun recordVideoProgress(
        video: VideoLecture,
        positionMs: Long,
        durationMs: Long,
    ) {
        viewModelScope.launch {
            userRepo.saveVideoProgress(
                videoId = video.id,
                videoTitle = video.title,
                courseId = video.courseId,
                thumbnailUrl = video.thumbnailUrl,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }
    }

    fun incrementVideoView(videoId: String) {
        viewModelScope.launch { contentRepo.incrementVideoView(videoId) }
    }

    fun recordPdfProgress(pdf: PdfMaterial, lastPage: Int, totalPages: Int) {
        viewModelScope.launch {
            userRepo.savePdfProgress(
                pdfId = pdf.id,
                pdfTitle = pdf.title,
                courseId = pdf.courseId,
                thumbnailUrl = pdf.thumbnailUrl,
                lastPage = lastPage,
                totalPages = totalPages,
            )
        }
    }

    fun incrementPdfRead(pdfId: String) {
        viewModelScope.launch { contentRepo.incrementPdfRead(pdfId) }
    }

    companion object {
        private const val TAG = "StudentVM"
    }
}
