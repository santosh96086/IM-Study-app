package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.model.PdfMaterial
import com.example.data.model.UiState
import com.example.data.model.VideoLecture
import com.example.data.prefs.AppPreferences
import com.example.data.repository.ImStudyContentRepository
import com.example.data.repository.ImStudyUserRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.ImStudyTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.StudentViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ImStudyTheme {
                ImStudyRootApp()
            }
        }
    }
}

private sealed interface ActiveDestination {
    data object StudentHome : ActiveDestination
    data object AdminPanel : ActiveDestination
    data class VideoPlayer(val video: VideoLecture, val startFromBeginning: Boolean) : ActiveDestination
    data class PdfReader(val pdf: PdfMaterial) : ActiveDestination
}

@Composable
private fun ImStudyRootApp() {
    var showSplash by remember { mutableStateOf(true) }
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedImStudyApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedImStudyApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs = remember(context) { AppPreferences(context) }
    val initialLearningSection by prefs.lastLearningSection.collectAsState(initial = 0)

    val studentVm: StudentViewModel = viewModel(
        key = "student_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudentViewModel(ImStudyContentRepository(db), ImStudyUserRepository(db), currentUserId)
            }
        },
    )

    val userProfile by studentVm.userProfile.collectAsStateWithLifecycle()
    val role by studentVm.effectiveRole.collectAsStateWithLifecycle()
    val appSettings by studentVm.appSettings.collectAsStateWithLifecycle()
    val coursesState by studentVm.coursesState.collectAsStateWithLifecycle()
    val subjectsState by studentVm.subjectsState.collectAsStateWithLifecycle()
    val chaptersState by studentVm.chaptersState.collectAsStateWithLifecycle()
    val videosState by studentVm.videosState.collectAsStateWithLifecycle()
    val pdfsState by studentVm.pdfsState.collectAsStateWithLifecycle()
    val watchProgress by studentVm.watchProgress.collectAsStateWithLifecycle()
    val readingProgress by studentVm.readingProgress.collectAsStateWithLifecycle()
    val notifications by studentVm.notifications.collectAsStateWithLifecycle()
    val searchQuery by studentVm.searchQuery.collectAsStateWithLifecycle()
    val searchResults by studentVm.searchResults.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf<ActiveDestination>(ActiveDestination.StudentHome) }

    LaunchedEffect(studentVm) {
        studentVm.events.collectLatest { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val performLogout: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    when (val dest = destination) {
        ActiveDestination.StudentHome -> {
            StudentDashboardScreen(
                userProfile = userProfile,
                role = role,
                appSettings = appSettings,
                coursesState = coursesState,
                subjectsState = subjectsState,
                chaptersState = chaptersState,
                videosState = videosState,
                pdfsState = pdfsState,
                watchProgress = watchProgress,
                readingProgress = readingProgress,
                notifications = notifications,
                searchQuery = searchQuery,
                searchResults = searchResults,
                initialLearningSection = initialLearningSection,
                onLearningSectionChanged = { idx -> scope.launch { prefs.setLastLearningSection(idx) } },
                onSearchQueryChange = studentVm::updateSearchQuery,
                onPlayVideo = { video, restart ->
                    destination = ActiveDestination.VideoPlayer(video, restart)
                },
                onOpenPdf = { pdf ->
                    destination = ActiveDestination.PdfReader(pdf)
                },
                onUpdateProfile = studentVm::updateProfile,
                onOpenAdminPanel = {
                    if (role.isAdminOrAbove) destination = ActiveDestination.AdminPanel
                },
                onLogout = performLogout,
            )
        }

        is ActiveDestination.VideoPlayer -> {
            val playlist = (videosState as? UiState.Success)?.data.orEmpty()
            VideoPlayerScreen(
                video = dest.video,
                savedProgress = watchProgress.firstOrNull { it.videoId == dest.video.id },
                startFromBeginning = dest.startFromBeginning,
                playlist = playlist,
                onSelectVideo = { v, restart -> destination = ActiveDestination.VideoPlayer(v, restart) },
                onSaveProgress = studentVm::recordVideoProgress,
                onIncrementView = studentVm::incrementVideoView,
                onBack = { destination = ActiveDestination.StudentHome },
            )
        }

        is ActiveDestination.PdfReader -> {
            PdfReaderScreen(
                pdf = dest.pdf,
                savedProgress = readingProgress.firstOrNull { it.pdfId == dest.pdf.id },
                onSaveProgress = studentVm::recordPdfProgress,
                onIncrementRead = studentVm::incrementPdfRead,
                onBack = { destination = ActiveDestination.StudentHome },
            )
        }

        ActiveDestination.AdminPanel -> {
            BackHandler { destination = ActiveDestination.StudentHome }
            if (!role.isAdminOrAbove) {
                LaunchedEffect(Unit) { destination = ActiveDestination.StudentHome }
            } else {
                val adminVm: AdminViewModel = viewModel(
                    key = "admin_$currentUserId",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            AdminViewModel(ImStudyContentRepository(db), ImStudyUserRepository(db))
                        }
                    },
                )
                LaunchedEffect(adminVm) {
                    adminVm.events.collectLatest { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
                val users by adminVm.users.collectAsStateWithLifecycle()
                val roles by adminVm.roles.collectAsStateWithLifecycle()
                val permissions by adminVm.permissions.collectAsStateWithLifecycle()
                val courses by adminVm.courses.collectAsStateWithLifecycle()
                val subjects by adminVm.subjects.collectAsStateWithLifecycle()
                val chapters by adminVm.chapters.collectAsStateWithLifecycle()
                val videos by adminVm.videos.collectAsStateWithLifecycle()
                val pdfs by adminVm.pdfs.collectAsStateWithLifecycle()
                val driveAccounts by adminVm.driveAccounts.collectAsStateWithLifecycle()
                val adminNotifications by adminVm.notifications.collectAsStateWithLifecycle()
                val activityLogs by adminVm.activityLogs.collectAsStateWithLifecycle()
                val adminSettings by adminVm.appSettings.collectAsStateWithLifecycle()

                AdminPanelScreen(
                    adminViewModel = adminVm,
                    currentRole = role,
                    currentUserName = userProfile?.displayName ?: "Admin",
                    users = users,
                    roles = roles,
                    permissions = permissions,
                    courses = courses,
                    subjects = subjects,
                    chapters = chapters,
                    videos = videos,
                    pdfs = pdfs,
                    driveAccounts = driveAccounts,
                    notifications = adminNotifications,
                    activityLogs = activityLogs,
                    appSettings = adminSettings,
                    onSwitchToStudent = { destination = ActiveDestination.StudentHome },
                    onLogout = performLogout,
                )
            }
        }
    }
}
