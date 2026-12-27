package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppConstants
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.Chapter
import com.example.data.model.Course
import com.example.data.model.PdfMaterial
import com.example.data.model.PdfReadingProgress
import com.example.data.model.SearchResultItem
import com.example.data.model.Subject
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRoleType
import com.example.data.model.VideoLecture
import com.example.data.model.VideoWatchProgress
import com.example.ui.components.BrandedProgressBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LocalOrRemoteImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.RoyalBlue500
import com.example.ui.theme.SkyCyan400
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(
    userProfile: UserProfile?,
    role: UserRoleType,
    appSettings: AppSettings,
    coursesState: UiState<List<Course>>,
    subjectsState: UiState<List<Subject>>,
    chaptersState: UiState<List<Chapter>>,
    videosState: UiState<List<VideoLecture>>,
    pdfsState: UiState<List<PdfMaterial>>,
    watchProgress: List<VideoWatchProgress>,
    readingProgress: List<PdfReadingProgress>,
    notifications: List<AppNotification>,
    searchQuery: String,
    searchResults: List<SearchResultItem>,
    initialLearningSection: Int,
    onLearningSectionChanged: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayVideo: (VideoLecture, Boolean) -> Unit,
    onOpenPdf: (PdfMaterial) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit,
) {
    // Bottom Nav: 0 = Home, 1 = Videos (swipe left -> Study Material), 2 = Study Material, 3 = Profile
    var currentTab by remember { mutableIntStateOf(0) }
    val learningPagerState = rememberPagerState(
        initialPage = initialLearningSection.coerceIn(0, 1),
        pageCount = { 2 },
    )
    val scope = rememberCoroutineScope()

    var showSearchSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var selectedCourse by remember { mutableStateOf<Course?>(null) }

    val courses = (coursesState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val chapters = (chaptersState as? UiState.Success)?.data.orEmpty()
    val videos = (videosState as? UiState.Success)?.data.orEmpty()
    val pdfs = (pdfsState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(learningPagerState.currentPage) {
        onLearningSectionChanged(learningPagerState.currentPage)
    }

    val navigateToTab: (Int) -> Unit = { tab ->
        currentTab = tab
        if (tab == 1) scope.launch { learningPagerState.animateScrollToPage(0) }
        if (tab == 2) scope.launch { learningPagerState.animateScrollToPage(1) }
    }

    val navItems = listOf(
        Triple(0, "Home", Pair(Icons.Default.Home, Icons.Outlined.Home)),
        Triple(1, "Videos", Pair(Icons.Default.VideoLibrary, Icons.Outlined.VideoLibrary)),
        Triple(2, "Materials", Pair(Icons.Default.AutoStories, Icons.Outlined.AutoStories)),
        Triple(3, "Profile", Pair(Icons.Default.Person, Icons.Outlined.Person)),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Scaffold(
            bottomBar = {
                if (!isWide) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (idx, label, icons) ->
                            val selected = currentTab == idx ||
                                (idx == 1 && currentTab == 2 && learningPagerState.currentPage == 0) ||
                                (idx == 2 && currentTab == 1 && learningPagerState.currentPage == 1)
                            val activeCheck = when (currentTab) {
                                1, 2 -> (idx == 1 && learningPagerState.currentPage == 0) ||
                                    (idx == 2 && learningPagerState.currentPage == 1)
                                else -> currentTab == idx
                            }
                            NavigationBarItem(
                                selected = activeCheck,
                                onClick = { navigateToTab(idx) },
                                icon = {
                                    Icon(
                                        imageVector = if (activeCheck) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("student_nav_${label.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding),
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(16.dp))
                        navItems.forEach { (idx, label, icons) ->
                            val activeCheck = when (currentTab) {
                                1, 2 -> (idx == 1 && learningPagerState.currentPage == 0) ||
                                    (idx == 2 && learningPagerState.currentPage == 1)
                                else -> currentTab == idx
                            }
                            NavigationRailItem(
                                selected = activeCheck,
                                onClick = { navigateToTab(idx) },
                                icon = { Icon(if (activeCheck) icons.first else icons.second, label) },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    when (currentTab) {
                        0 -> StudentHomeTab(
                            userProfile = userProfile,
                            role = role,
                            appSettings = appSettings,
                            courses = courses,
                            videos = videos,
                            pdfs = pdfs,
                            watchProgress = watchProgress,
                            readingProgress = readingProgress,
                            notificationCount = notifications.size,
                            isLoading = videosState is UiState.Loading || coursesState is UiState.Loading,
                            onOpenSearch = { showSearchSheet = true },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenCourse = { selectedCourse = it },
                            onPlayVideo = onPlayVideo,
                            onOpenPdf = onOpenPdf,
                            onSeeAllVideos = { navigateToTab(1) },
                            onSeeAllPdfs = { navigateToTab(2) },
                            onOpenAdminPanel = onOpenAdminPanel,
                        )
                        1, 2 -> SwipeLearningHub(
                            pagerState = learningPagerState,
                            courses = courses,
                            subjects = subjects,
                            chapters = chapters,
                            videos = videos,
                            pdfs = pdfs,
                            watchProgress = watchProgress,
                            readingProgress = readingProgress,
                            onOpenSearch = { showSearchSheet = true },
                            onPlayVideo = onPlayVideo,
                            onOpenPdf = onOpenPdf,
                        )
                        3 -> StudentProfileTab(
                            userProfile = userProfile,
                            role = role,
                            videos = videos,
                            pdfs = pdfs,
                            watchProgress = watchProgress,
                            readingProgress = readingProgress,
                            onUpdateProfile = onUpdateProfile,
                            onPlayVideo = onPlayVideo,
                            onOpenPdf = onOpenPdf,
                            onOpenAdminPanel = onOpenAdminPanel,
                            onLogout = onLogout,
                        )
                    }
                }
            }
        }
    }

    if (showSearchSheet) {
        GlobalSearchSheet(
            query = searchQuery,
            results = searchResults,
            videos = videos,
            pdfs = pdfs,
            courses = courses,
            onQueryChange = onSearchQueryChange,
            onSelectVideo = { showSearchSheet = false; onPlayVideo(it, false) },
            onSelectPdf = { showSearchSheet = false; onOpenPdf(it) },
            onSelectCourse = { showSearchSheet = false; selectedCourse = it },
            onDismiss = { showSearchSheet = false },
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            onDismiss = { showNotificationsSheet = false },
        )
    }

    selectedCourse?.let { course ->
        CourseDetailSheet(
            course = course,
            subjects = subjects.filter { it.courseId == course.id },
            chapters = chapters.filter { it.courseId == course.id },
            videos = videos.filter { it.courseId == course.id },
            pdfs = pdfs.filter { it.courseId == course.id },
            watchProgress = watchProgress,
            readingProgress = readingProgress,
            onPlayVideo = { v -> selectedCourse = null; onPlayVideo(v, false) },
            onOpenPdf = { p -> selectedCourse = null; onOpenPdf(p) },
            onDismiss = { selectedCourse = null },
        )
    }
}

@Composable
private fun StudentHomeTab(
    userProfile: UserProfile?,
    role: UserRoleType,
    appSettings: AppSettings,
    courses: List<Course>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    watchProgress: List<VideoWatchProgress>,
    readingProgress: List<PdfReadingProgress>,
    notificationCount: Int,
    isLoading: Boolean,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCourse: (Course) -> Unit,
    onPlayVideo: (VideoLecture, Boolean) -> Unit,
    onOpenPdf: (PdfMaterial) -> Unit,
    onSeeAllVideos: () -> Unit,
    onSeeAllPdfs: () -> Unit,
    onOpenAdminPanel: () -> Unit,
) {
    val videoById = remember(videos) { videos.associateBy { it.id } }
    val pdfById = remember(pdfs) { pdfs.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 900.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    LocalOrRemoteImage(
                        url = userProfile?.photoUrl.orEmpty(),
                        fallbackRes = R.drawable.im_study_icon,
                        contentDescription = "Profile",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Welcome back,",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = userProfile?.displayName?.ifBlank { "Student" } ?: "Student",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (role.isAdminOrAbove) {
                        IconButton(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier.testTag("switch_to_admin_button"),
                        ) {
                            Icon(
                                Icons.Default.AdminPanelSettings,
                                contentDescription = "Open Admin Panel",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("global_search_button")) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("notifications_button")) {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge { Text(notificationCount.coerceAtMost(99).toString()) }
                                }
                            },
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }
                }
            }
        }

        // Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth().height(172.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LocalOrRemoteImage(
                        url = "",
                        fallbackRes = R.drawable.img_hero_learning,
                        contentDescription = "IM Study App learning banner",
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Navy900.copy(alpha = 0.90f), Navy800.copy(alpha = 0.55f), Color.Transparent)
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        StatusPill(
                            text = "IM STUDY APP",
                            containerColor = SkyCyan400.copy(alpha = 0.25f),
                            contentColor = SkyCyan400,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = appSettings.welcomeMessage.ifBlank { AppConstants.TAGLINE },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onSeeAllVideos,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Watch")
                            }
                            FilledTonalButton(
                                onClick = onSeeAllPdfs,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.MenuBook, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Read PDFs")
                            }
                        }
                    }
                }
            }
        }

        if (role.isAdminOrAbove) {
            item {
                Card(
                    onClick = onOpenAdminPanel,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "${role.name.replace("_", " ")} Access Active",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    "Manage students, Drive accounts, videos & PDFs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                            }
                        }
                        TextButton(onClick = onOpenAdminPanel) { Text("Open") }
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        // CONTINUE WATCHING (COMPULSORY RESUME FEATURE)
        if (watchProgress.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Continue Watching",
                    subtitle = "Pick up right where you stopped",
                    actionLabel = "All Videos",
                    onAction = onSeeAllVideos,
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(watchProgress, key = { it.videoId }) { prog ->
                        val video = videoById[prog.videoId]
                        Card(
                            onClick = { video?.let { onPlayVideo(it, false) } },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.width(260.dp),
                        ) {
                            Column {
                                Box(Modifier.fillMaxWidth().height(126.dp)) {
                                    LocalOrRemoteImage(
                                        url = prog.thumbnailUrl,
                                        fallbackRes = R.drawable.img_course_thumb,
                                        contentDescription = prog.videoTitle,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.PlayCircleFilled,
                                            contentDescription = "Continue watching",
                                            tint = Color.White,
                                            modifier = Modifier.size(44.dp),
                                        )
                                    }
                                    StatusPill(
                                        text = "${prog.progressPercent}%",
                                        containerColor = Navy900.copy(alpha = 0.85f),
                                        contentColor = SkyCyan400,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                    )
                                }
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = prog.videoTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    BrandedProgressBar(percent = prog.progressPercent.toInt())
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { video?.let { onPlayVideo(it, false) } },
                                            enabled = video != null,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text("Continue", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { video?.let { onPlayVideo(it, true) } },
                                            enabled = video != null,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Default.Replay, "Restart", Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // MY COURSES
        item {
            SectionHeader(title = "My Courses", subtitle = "${courses.size} published courses")
            Spacer(Modifier.height(10.dp))
            if (courses.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "No courses published yet",
                    message = if (role.isAdminOrAbove) "Open the Admin Panel to create your first course."
                    else "Your instructor will publish courses here soon.",
                    actionLabel = if (role.isAdminOrAbove) "Open Admin Panel" else null,
                    onAction = if (role.isAdminOrAbove) onOpenAdminPanel else null,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(courses, key = { it.id }) { course ->
                        Card(
                            onClick = { onOpenCourse(course) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.width(232.dp),
                        ) {
                            Column {
                                LocalOrRemoteImage(
                                    url = course.thumbnailUrl,
                                    fallbackRes = R.drawable.img_course_thumb,
                                    contentDescription = course.title,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                                )
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = course.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = course.instructorName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // RECENTLY ADDED VIDEOS
        item {
            SectionHeader(
                title = "Recently Added Videos",
                subtitle = "Latest lectures",
                actionLabel = "See All",
                onAction = onSeeAllVideos,
            )
            Spacer(Modifier.height(10.dp))
            if (videos.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.VideoLibrary,
                    title = "Video library is empty",
                    message = "Published lectures will appear here for instant streaming with speed & resume controls.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    videos.take(4).forEach { vid ->
                        val prog = watchProgress.firstOrNull { it.videoId == vid.id }
                        VideoLectureRowCard(vid, prog) { onPlayVideo(vid, false) }
                    }
                }
            }
        }

        // RECENTLY VIEWED PDFS
        if (readingProgress.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recently Viewed PDFs",
                    subtitle = "Resume from your last read page",
                    actionLabel = "Materials",
                    onAction = onSeeAllPdfs,
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(readingProgress, key = { it.pdfId }) { rp ->
                        val pdf = pdfById[rp.pdfId]
                        Card(
                            onClick = { pdf?.let(onOpenPdf) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.width(220.dp),
                        ) {
                            Column {
                                LocalOrRemoteImage(
                                    url = rp.thumbnailUrl,
                                    fallbackRes = R.drawable.img_pdf_cover,
                                    contentDescription = rp.pdfTitle,
                                    modifier = Modifier.fillMaxWidth().height(105.dp),
                                )
                                Column(Modifier.padding(12.dp)) {
                                    Text(rp.pdfTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Page ${rp.lastPage} / ${rp.totalPages}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue500)
                                    Spacer(Modifier.height(6.dp))
                                    BrandedProgressBar(percent = rp.progressPercent.toInt())
                                }
                            }
                        }
                    }
                }
            }
        }

        // STUDY MATERIALS PREVIEW
        item {
            SectionHeader(
                title = "Study Materials",
                subtitle = "Book-like PDF reader with search",
                actionLabel = "Open Library",
                onAction = onSeeAllPdfs,
            )
            Spacer(Modifier.height(10.dp))
            if (pdfs.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.AutoStories,
                    title = "No PDFs uploaded yet",
                    message = "Published PDF books and notes will appear here.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pdfs.take(3).forEach { pdf ->
                        val rp = readingProgress.firstOrNull { it.pdfId == pdf.id }
                        PdfMaterialRowCard(pdf, rp) { onOpenPdf(pdf) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeLearningHub(
    pagerState: androidx.compose.foundation.pager.PagerState,
    courses: List<Course>,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    watchProgress: List<VideoWatchProgress>,
    readingProgress: List<PdfReadingProgress>,
    onOpenSearch: () -> Unit,
    onPlayVideo: (VideoLecture, Boolean) -> Unit,
    onOpenPdf: (PdfMaterial) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val courseMap = remember(courses) { courses.associateBy { it.id } }
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val chapterMap = remember(chapters) { chapters.associateBy { it.id } }

    Column(modifier = Modifier.fillMaxSize().widthIn(max = 900.dp)) {
        // Header + Swipe Tabs
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Learning Hub", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (pagerState.currentPage == 0) "Swipe left for Study Materials" else "Swipe right for Videos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Default.Search, "Search")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                ) {
                    Tab(
                        selected = pagerState.currentPage == 0,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                        modifier = Modifier.testTag("swipe_tab_videos"),
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VideoLibrary, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Videos (${videos.size})", maxLines = 1)
                            }
                        },
                    )
                    Tab(
                        selected = pagerState.currentPage == 1,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                        modifier = Modifier.testTag("swipe_tab_materials"),
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoStories, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Study Material (${pdfs.size})", maxLines = 1)
                            }
                        },
                    )
                }
            }
        }

        // Swipeable HorizontalPager: 0 = Video Library, 1 = PDF Study Material
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            if (page == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (videos.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.VideoLibrary,
                                title = "No videos yet",
                                message = "Swipe left to browse PDF study materials while lectures are being uploaded.",
                            )
                        }
                    } else {
                        items(videos, key = { it.id }) { vid ->
                            val prog = watchProgress.firstOrNull { it.videoId == vid.id }
                            val meta = listOfNotNull(
                                courseMap[vid.courseId]?.title,
                                subjectMap[vid.subjectId]?.title,
                                chapterMap[vid.chapterId]?.title,
                            ).joinToString(" • ")
                            Column {
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                VideoLectureRowCard(vid, prog) { onPlayVideo(vid, false) }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (pdfs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.AutoStories,
                                title = "No study PDFs yet",
                                message = "Swipe right to return to video lectures.",
                            )
                        }
                    } else {
                        items(pdfs, key = { it.id }) { pdf ->
                            val rp = readingProgress.firstOrNull { it.pdfId == pdf.id }
                            val meta = listOfNotNull(
                                courseMap[pdf.courseId]?.title,
                                subjectMap[pdf.subjectId]?.title,
                                chapterMap[pdf.chapterId]?.title,
                            ).joinToString(" • ")
                            Column {
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                PdfMaterialRowCard(pdf, rp) { onOpenPdf(pdf) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoLectureRowCard(
    video: VideoLecture,
    progress: VideoWatchProgress?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                LocalOrRemoteImage(
                    url = video.thumbnailUrl,
                    fallbackRes = R.drawable.img_course_thumb,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.PlayCircleFilled, null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${video.topic.ifBlank { "Lecture" }} • ${formatDuration(video.durationSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (progress != null && progress.progressPercent > 0L) {
                    Spacer(Modifier.height(6.dp))
                    BrandedProgressBar(percent = progress.progressPercent.toInt(), height = 5.dp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (progress.completed) "Completed" else "Resume • ${progress.progressPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (progress.completed) Emerald500 else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun PdfMaterialRowCard(
    pdf: PdfMaterial,
    progress: PdfReadingProgress?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LocalOrRemoteImage(
                url = pdf.thumbnailUrl,
                fallbackRes = R.drawable.img_pdf_cover,
                contentDescription = pdf.title,
                modifier = Modifier
                    .width(78.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = "PDF • ${pdf.pageCount}p",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (pdf.downloadEnabled) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill(
                            text = "Offline OK",
                            containerColor = Emerald100,
                            contentColor = Emerald500,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pdf.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pdf.topic.isNotBlank()) {
                    Text(
                        text = pdf.topic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (progress != null) {
                    Spacer(Modifier.height(6.dp))
                    BrandedProgressBar(percent = progress.progressPercent.toInt(), height = 5.dp)
                    Text(
                        text = "Last page: ${progress.lastPage} / ${progress.totalPages}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentProfileTab(
    userProfile: UserProfile?,
    role: UserRoleType,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    watchProgress: List<VideoWatchProgress>,
    readingProgress: List<PdfReadingProgress>,
    onUpdateProfile: (String, String) -> Unit,
    onPlayVideo: (VideoLecture, Boolean) -> Unit,
    onOpenPdf: (PdfMaterial) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit,
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val videoMap = remember(videos) { videos.associateBy { it.id } }
    val pdfMap = remember(pdfs) { pdfs.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Navy900),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LocalOrRemoteImage(
                        url = userProfile?.photoUrl.orEmpty(),
                        fallbackRes = R.drawable.im_study_icon,
                        contentDescription = "Profile photo",
                        modifier = Modifier.size(80.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = userProfile?.displayName?.ifBlank { "Student" } ?: "Student",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = userProfile?.email.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusPill(
                        text = role.name.replace("_", " "),
                        containerColor = SkyCyan400.copy(alpha = 0.25f),
                        contentColor = SkyCyan400,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profile")
                        }
                        if (role.isAdminOrAbove) {
                            Button(onClick = onOpenAdminPanel) {
                                Icon(Icons.Default.AdminPanelSettings, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Admin Panel")
                            }
                        }
                    }
                }
            }
        }

        // Account details
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Account Details", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    InfoKeyValueRow("Name", userProfile?.displayName.orEmpty().ifBlank { "Not set" })
                    InfoKeyValueRow("Email", userProfile?.email.orEmpty().ifBlank { "Not set" })
                    InfoKeyValueRow("Mobile", userProfile?.mobileNumber.orEmpty().ifBlank { "Not added" })
                    InfoKeyValueRow("Role", role.name.replace("_", " "))
                    InfoKeyValueRow("Videos Watched", "${watchProgress.size}")
                    InfoKeyValueRow("PDFs Read", "${readingProgress.size}")
                }
            }
        }

        // Watch History
        item {
            SectionHeader(title = "Watch History", subtitle = "${watchProgress.size} lectures tracked")
            Spacer(Modifier.height(8.dp))
            if (watchProgress.isEmpty()) {
                Text("No watch history yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    watchProgress.take(8).forEach { wp ->
                        Card(
                            onClick = { videoMap[wp.videoId]?.let { onPlayVideo(it, false) } },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (wp.completed) Icons.Default.CheckCircle else Icons.Default.History,
                                    contentDescription = null,
                                    tint = if (wp.completed) Emerald500 else MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(wp.videoTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${wp.progressPercent}% watched", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reading History
        item {
            SectionHeader(title = "Reading History", subtitle = "${readingProgress.size} PDFs tracked")
            Spacer(Modifier.height(8.dp))
            if (readingProgress.isEmpty()) {
                Text("No PDF reading history yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    readingProgress.take(8).forEach { rp ->
                        Card(
                            onClick = { pdfMap[rp.pdfId]?.let(onOpenPdf) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(rp.pdfTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Page ${rp.lastPage} / ${rp.totalPages} (${rp.progressPercent}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Developer Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("About IM Study App", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    InfoKeyValueRow("Developer", AppConstants.DEVELOPER_NAME)
                    InfoKeyValueRow("Email", AppConstants.DEVELOPER_EMAIL)
                    InfoKeyValueRow("Mobile", AppConstants.DEVELOPER_MOBILE)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("student_logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(userProfile?.displayName.orEmpty()) }
        var mobileInput by remember { mutableStateOf(userProfile?.mobileNumber.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = mobileInput,
                        onValueChange = { mobileInput = it },
                        label = { Text("Mobile Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, mobileInput)
                        showEditDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }
}
