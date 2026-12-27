package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.AdminPermission
import com.example.data.model.AppConstants
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.Chapter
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
import com.example.ui.components.BrandedProgressBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose500
import com.example.ui.theme.SkyCyan400
import com.example.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

enum class AdminSection(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    MANAGE_STUDENTS("Manage Students", Icons.Default.People),
    MANAGE_ADMINS("Manage Admins", Icons.Default.AdminPanelSettings),
    ASSIGN_ROLE("Assign Admin Role", Icons.Default.PersonAdd),
    DRIVE_ACCOUNTS("Google Drive Accounts", Icons.Default.CloudQueue),
    UPLOAD_VIDEOS("Upload Videos", Icons.Default.VideoCall),
    MANAGE_VIDEOS("Manage Videos", Icons.Default.VideoLibrary),
    UPLOAD_PDFS("Upload Study Materials", Icons.Default.UploadFile),
    MANAGE_PDFS("Manage PDFs", Icons.Default.AutoStories),
    MANAGE_COURSES("Manage Courses", Icons.Default.School),
    MANAGE_SUBJECTS("Manage Subjects", Icons.Default.LibraryBooks),
    NOTIFICATIONS("Notifications", Icons.Default.Notifications),
    APP_SETTINGS("App Settings", Icons.Default.Settings),
    ACTIVITY_LOGS("Activity Logs", Icons.Default.History),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    adminViewModel: AdminViewModel,
    currentRole: UserRoleType,
    currentUserName: String,
    users: List<UserProfile>,
    roles: List<UserRole>,
    permissions: List<AdminPermission>,
    courses: List<Course>,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    driveAccounts: List<GoogleDriveAccount>,
    notifications: List<AppNotification>,
    activityLogs: List<ActivityLog>,
    appSettings: AppSettings,
    onSwitchToStudent: () -> Unit,
    onLogout: () -> Unit,
) {
    var selectedSection by remember { mutableStateOf(AdminSection.DASHBOARD) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val drawerContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(
                text = "IM STUDY ADMIN",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Text(
                text = currentRole.name.replace("_", " "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(AdminSection.entries) { sec ->
                    NavigationDrawerItem(
                        label = { Text(sec.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(sec.icon, null) },
                        selected = selectedSection == sec,
                        onClick = {
                            selectedSection = sec
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.testTag("admin_nav_${sec.name.lowercase()}"),
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
                label = { Text("Student View") },
                icon = { Icon(Icons.Default.MenuBook, null) },
                selected = false,
                onClick = onSwitchToStudent,
            )
            NavigationDrawerItem(
                label = { Text("Logout") },
                icon = { Icon(Icons.AutoMirrored.Filled.Logout, null) },
                selected = false,
                onClick = onLogout,
            )
        }
    }

    val scaffoldBody: @Composable (Boolean) -> Unit = { showMenuBtn ->
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(selectedSection.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        if (showMenuBtn) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("admin_menu_button"),
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Open admin menu")
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onSwitchToStudent, modifier = Modifier.testTag("admin_to_student_btn")) {
                            Icon(Icons.Default.School, contentDescription = "Switch to Student Panel")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Navy900,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = SkyCyan400,
                    ),
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background),
            ) {
                when (selectedSection) {
                    AdminSection.DASHBOARD -> AdminDashboardOverview(
                        users = users,
                        roles = roles,
                        videos = videos,
                        pdfs = pdfs,
                        driveAccounts = driveAccounts,
                        activityLogs = activityLogs,
                        onNavigate = { selectedSection = it },
                    )
                    AdminSection.MANAGE_STUDENTS -> ManageStudentsScreen(users, adminViewModel)
                    AdminSection.MANAGE_ADMINS -> ManageAdminsScreen(
                        users = users,
                        roles = roles,
                        permissions = permissions,
                        isSuperAdmin = currentRole.isSuperAdmin,
                        adminViewModel = adminViewModel,
                    )
                    AdminSection.ASSIGN_ROLE -> AssignRoleScreen(
                        users = users,
                        isSuperAdmin = currentRole.isSuperAdmin,
                        adminViewModel = adminViewModel,
                    )
                    AdminSection.DRIVE_ACCOUNTS -> AdminDriveScreen(
                        driveAccounts = driveAccounts,
                        videos = videos,
                        pdfs = pdfs,
                        appSettings = appSettings,
                        adminViewModel = adminViewModel,
                    )
                    AdminSection.UPLOAD_VIDEOS -> AdminUploadVideoScreen(
                        courses = courses,
                        subjects = subjects,
                        chapters = chapters,
                        driveAccounts = driveAccounts,
                        adminViewModel = adminViewModel,
                        onSaved = { selectedSection = AdminSection.MANAGE_VIDEOS },
                    )
                    AdminSection.MANAGE_VIDEOS -> AdminManageVideosScreen(
                        videos = videos,
                        courses = courses,
                        adminViewModel = adminViewModel,
                        onAddNew = { selectedSection = AdminSection.UPLOAD_VIDEOS },
                    )
                    AdminSection.UPLOAD_PDFS -> AdminUploadPdfScreen(
                        courses = courses,
                        subjects = subjects,
                        chapters = chapters,
                        driveAccounts = driveAccounts,
                        adminViewModel = adminViewModel,
                        onSaved = { selectedSection = AdminSection.MANAGE_PDFS },
                    )
                    AdminSection.MANAGE_PDFS -> AdminManagePdfsScreen(
                        pdfs = pdfs,
                        courses = courses,
                        adminViewModel = adminViewModel,
                        onAddNew = { selectedSection = AdminSection.UPLOAD_PDFS },
                    )
                    AdminSection.MANAGE_COURSES -> AdminManageCoursesScreen(courses, adminViewModel)
                    AdminSection.MANAGE_SUBJECTS -> AdminManageSubjectsChaptersScreen(
                        courses = courses,
                        subjects = subjects,
                        chapters = chapters,
                        adminViewModel = adminViewModel,
                    )
                    AdminSection.NOTIFICATIONS -> AdminNotificationsScreen(
                        notifications = notifications,
                        senderName = currentUserName,
                        adminViewModel = adminViewModel,
                    )
                    AdminSection.APP_SETTINGS -> AdminAppSettingsScreen(
                        appSettings = appSettings,
                        isSuperAdmin = currentRole.isSuperAdmin,
                        adminViewModel = adminViewModel,
                    )
                    AdminSection.ACTIVITY_LOGS -> AdminActivityLogsScreen(activityLogs)
                }
            }
        }
    }

    BoxWithConstraints {
        if (maxWidth >= 900.dp) {
            PermanentNavigationDrawer(
                drawerContent = { PermanentDrawerSheet(Modifier.width(260.dp)) { drawerContent() } },
            ) { scaffoldBody(false) }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = { ModalDrawerSheet(Modifier.width(280.dp)) { drawerContent() } },
            ) { scaffoldBody(true) }
        }
    }
}

@Composable
private fun AdminDashboardOverview(
    users: List<UserProfile>,
    roles: List<UserRole>,
    videos: List<VideoLecture>,
    pdfs: List<PdfMaterial>,
    driveAccounts: List<GoogleDriveAccount>,
    activityLogs: List<ActivityLog>,
    onNavigate: (AdminSection) -> Unit,
) {
    val studentCount = users.count { it.roleType == UserRoleType.STUDENT }
    val activeStudents = users.count { it.roleType == UserRoleType.STUDENT && it.active }
    val adminCount = roles.count { it.roleType.isAdminOrAbove }.coerceAtLeast(
        users.count { it.roleType.isAdminOrAbove }
    )
    val connectedDrives = driveAccounts.count { it.accountStatus == DriveAccountStatus.CONNECTED }
    val totalViews = videos.sumOf { it.viewCount }
    val totalReads = pdfs.sumOf { it.readCount }
    val maxAnalytics = (totalViews + totalReads).coerceAtLeast(1L)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Students", studentCount.toString(), "$activeStudents active", Icons.Default.People, Modifier.weight(1f)) {
                    onNavigate(AdminSection.MANAGE_STUDENTS)
                }
                StatCard("Admins", adminCount.toString(), "RBAC protected", Icons.Default.AdminPanelSettings, Modifier.weight(1f)) {
                    onNavigate(AdminSection.MANAGE_ADMINS)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Videos", videos.size.toString(), "${videos.count { it.published }} published", Icons.Default.VideoLibrary, Modifier.weight(1f)) {
                    onNavigate(AdminSection.MANAGE_VIDEOS)
                }
                StatCard("PDF Notes", pdfs.size.toString(), "${pdfs.count { it.published }} published", Icons.Default.AutoStories, Modifier.weight(1f)) {
                    onNavigate(AdminSection.MANAGE_PDFS)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Google Drives", driveAccounts.size.toString(), "$connectedDrives connected", Icons.Default.CloudQueue, Modifier.weight(1f)) {
                    onNavigate(AdminSection.DRIVE_ACCOUNTS)
                }
                StatCard("Total Views", totalViews.toString(), "$totalReads PDF reads", Icons.Default.CheckCircle, Modifier.weight(1f)) {
                    onNavigate(AdminSection.ACTIVITY_LOGS)
                }
            }
        }
        // Analytics Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Engagement Analytics", style = MaterialTheme.typography.titleMedium)
                    Text("Video Watch Views ($totalViews)", style = MaterialTheme.typography.bodySmall)
                    BrandedProgressBar(percent = ((totalViews * 100L) / maxAnalytics).toInt(), height = 8.dp)
                    Text("PDF Material Reads ($totalReads)", style = MaterialTheme.typography.bodySmall)
                    BrandedProgressBar(percent = ((totalReads * 100L) / maxAnalytics).toInt(), height = 8.dp)
                }
            }
        }
        // Quick Actions
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onNavigate(AdminSection.UPLOAD_VIDEOS) }, Modifier.weight(1f)) {
                    Icon(Icons.Default.VideoCall, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Video")
                }
                OutlinedButton(onClick = { onNavigate(AdminSection.UPLOAD_PDFS) }, Modifier.weight(1f)) {
                    Icon(Icons.Default.UploadFile, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add PDF")
                }
            }
        }
        item {
            Text("Recent Admin Activity", style = MaterialTheme.typography.titleMedium)
        }
        if (activityLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "No activity recorded yet",
                    message = "Admin actions are logged here automatically for audit safety.",
                )
            }
        } else {
            items(activityLogs.take(5), key = { it.id }) { log ->
                ActivityLogRow(log)
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ManageStudentsScreen(users: List<UserProfile>, adminViewModel: AdminViewModel) {
    var query by remember { mutableStateOf("") }
    val students = users.filter {
        it.roleType == UserRoleType.STUDENT &&
            (query.isBlank() || it.displayName.contains(query, true) || it.email.contains(query, true))
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search students by name or email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (students.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.People, "No students found", "Registered students appear here after signing in.")
            }
        } else {
            items(students, key = { it.id }) { s ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.displayName.ifBlank { "Student" }, style = MaterialTheme.typography.titleSmall)
                            Text(s.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (s.mobileNumber.isNotBlank()) {
                                Text(s.mobileNumber, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        StatusPill(
                            text = if (s.active) "Active" else "Blocked",
                            containerColor = if (s.active) Emerald100 else Rose100,
                            contentColor = if (s.active) Emerald500 else Rose500,
                        )
                        IconButton(onClick = { adminViewModel.toggleUserActive(s) }) {
                            Icon(
                                if (s.active) Icons.Default.Block else Icons.Default.CheckCircle,
                                contentDescription = if (s.active) "Deactivate student" else "Activate student",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageAdminsScreen(
    users: List<UserProfile>,
    roles: List<UserRole>,
    permissions: List<AdminPermission>,
    isSuperAdmin: Boolean,
    adminViewModel: AdminViewModel,
) {
    val admins = users.filter { u ->
        u.roleType.isAdminOrAbove || roles.any { it.userId == u.userId && it.roleType.isAdminOrAbove }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (admins.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.AdminPanelSettings, "No admins yet", "Use Assign Admin Role to promote a registered user.")
            }
        } else {
            items(admins, key = { it.id }) { admin ->
                val uid = admin.userId.ifBlank { admin.id }
                val roleDoc = roles.firstOrNull { it.userId == uid }
                val displayRole = roleDoc?.roleType ?: admin.roleType
                val perm = permissions.firstOrNull { it.userId == uid } ?: AdminPermission(userId = uid)
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(admin.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(admin.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = displayRole.name.replace("_", " "),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (isSuperAdmin && displayRole == UserRoleType.ADMIN) {
                            Text("Permissions", style = MaterialTheme.typography.labelMedium)
                            PermissionToggleRow("Manage Videos", perm.canManageVideos) {
                                adminViewModel.savePermissions(perm.copy(canManageVideos = it))
                            }
                            PermissionToggleRow("Manage PDFs", perm.canManagePdfs) {
                                adminViewModel.savePermissions(perm.copy(canManagePdfs = it))
                            }
                            PermissionToggleRow("Manage Drive Accounts", perm.canManageDrive) {
                                adminViewModel.savePermissions(perm.copy(canManageDrive = it))
                            }
                            OutlinedButton(
                                onClick = { adminViewModel.assignRole(admin, UserRoleType.STUDENT) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Remove Admin Access") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AssignRoleScreen(
    users: List<UserProfile>,
    isSuperAdmin: Boolean,
    adminViewModel: AdminViewModel,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = if (isSuperAdmin) "Only Super Admins can promote or revoke Admin & Super Admin roles. Every change is audited."
                    else "Super Admin privileges are required to assign or revoke admin roles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
        items(users, key = { it.id }) { u ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(u.roleType.name.replace("_", " "), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
                    }
                    if (isSuperAdmin) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { adminViewModel.assignRole(u, UserRoleType.STUDENT) },
                                enabled = u.roleType != UserRoleType.STUDENT,
                                modifier = Modifier.weight(1f),
                            ) { Text("Student", maxLines = 1) }
                            Button(
                                onClick = { adminViewModel.assignRole(u, UserRoleType.ADMIN) },
                                enabled = u.roleType != UserRoleType.ADMIN,
                                modifier = Modifier.weight(1f),
                            ) { Text("Admin", maxLines = 1) }
                            OutlinedButton(
                                onClick = { adminViewModel.assignRole(u, UserRoleType.SUPER_ADMIN) },
                                enabled = u.roleType != UserRoleType.SUPER_ADMIN,
                                modifier = Modifier.weight(1f),
                            ) { Text("Super", maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNotificationsScreen(
    notifications: List<AppNotification>,
    senderName: String,
    adminViewModel: AdminViewModel,
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NotificationCategory.ANNOUNCEMENT) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Send Notification to All Students", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NotificationCategory.entries.forEach { cat ->
                            OutlinedButton(
                                onClick = { category = cat },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (category == cat) "• ${cat.label.substringBefore(" ")}" else cat.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            adminViewModel.sendNotification(title, message, category, senderName) {
                                title = ""; message = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Broadcast (${category.label})") }
                }
            }
        }
        items(notifications, key = { it.id }) { n ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        StatusPill(n.category.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { adminViewModel.deleteNotification(n) }) {
                        Icon(Icons.Default.Delete, "Delete notification")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAppSettingsScreen(
    appSettings: AppSettings,
    isSuperAdmin: Boolean,
    adminViewModel: AdminViewModel,
) {
    var welcomeMsg by remember(appSettings.welcomeMessage) { mutableStateOf(appSettings.welcomeMessage) }
    var primaryAdmin by remember(appSettings.primaryAdminEmail) { mutableStateOf(appSettings.primaryAdminEmail) }
    var oauthClientId by remember(appSettings.driveOAuthClientId) { mutableStateOf(appSettings.driveOAuthClientId) }
    var backendUrl by remember(appSettings.driveBackendUrl) { mutableStateOf(appSettings.driveBackendUrl) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Platform Identity", style = MaterialTheme.typography.titleMedium)
                    Text("App Name: ${AppConstants.APP_NAME}", style = MaterialTheme.typography.bodyMedium)
                    Text("Developer: ${AppConstants.DEVELOPER_NAME}", style = MaterialTheme.typography.bodyMedium)
                    Text("Email: ${AppConstants.DEVELOPER_EMAIL}", style = MaterialTheme.typography.bodyMedium)
                    Text("Mobile: ${AppConstants.DEVELOPER_MOBILE}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configuration", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = welcomeMsg, onValueChange = { welcomeMsg = it }, label = { Text("Home Banner Tagline") }, modifier = Modifier.fillMaxWidth(), enabled = isSuperAdmin)
                    OutlinedTextField(value = primaryAdmin, onValueChange = { primaryAdmin = it }, label = { Text("Primary Admin Email") }, modifier = Modifier.fillMaxWidth(), enabled = isSuperAdmin)
                    OutlinedTextField(value = oauthClientId, onValueChange = { oauthClientId = it }, label = { Text("Google Drive OAuth Web Client ID (public)") }, modifier = Modifier.fillMaxWidth(), enabled = isSuperAdmin)
                    OutlinedTextField(value = backendUrl, onValueChange = { backendUrl = it }, label = { Text("Secure Drive Streaming Backend URL") }, modifier = Modifier.fillMaxWidth(), enabled = isSuperAdmin)
                    Text(
                        text = "Security note: Never paste OAuth client secrets or refresh tokens here. Store secrets on your backend server only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { adminViewModel.saveSettings(welcomeMsg, primaryAdmin, oauthClientId, backendUrl) },
                        enabled = isSuperAdmin,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (isSuperAdmin) "Save Settings" else "Super Admin Required") }
                }
            }
        }
    }
}

@Composable
private fun AdminActivityLogsScreen(logs: List<ActivityLog>) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (logs.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.History, "No audit logs yet", "Every administrative create, update, role, and delete action is logged immutably.")
            }
        } else {
            items(logs, key = { it.id }) { log ->
                ActivityLogRow(log)
            }
        }
    }
}

@Composable
private fun ActivityLogRow(log: ActivityLog) {
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(log.action.replace("_", " "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(formatTimestamp(log.createdAt?.toDate()?.time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(2.dp))
            Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("By: ${log.actorName} (${log.actorEmail})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
