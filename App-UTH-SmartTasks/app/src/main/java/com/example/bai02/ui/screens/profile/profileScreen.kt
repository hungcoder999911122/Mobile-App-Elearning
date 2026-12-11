package com.example.bai02.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bai02.R
import com.example.bai02.data.local.UserProfileManager
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.data.model.DayActivity
import com.example.bai02.data.model.ProfileUiState
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.model.UserStats
import com.example.bai02.data.model.WeeklyActivity
import com.example.bai02.data.repository.FakeProfileRepository
import com.example.bai02.data.repository.ProfileRepository
import com.example.bai02.ui.components.localizedGuestDisplayName
import com.example.bai02.ui.components.localizedWeekdayLabel

/**
 * =========================================================================
 * MÀN HÌNH HỒ SƠ CÁ NHÂN (ProfileScreen)
 * Áp dụng kiến trúc OOP & Clean UI Architecture:
 * - Đóng gói dữ liệu người dùng, thống kê và biểu đồ trong ProfileUiState.
 * - Tách biệt Stateful Composable và Stateless Composable (State Hoisting).
 * - Sử dụng ProfileRepository để hỗ trợ mở rộng Firebase/Room sau này.
 * =========================================================================
 */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    profileStorage: UserProfileStorage? = null,
    taskRepository: TaskRepository = remember { NetworkTaskRepository() },
    onNavigateBackToSettings: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val resolvedStorage = remember(context, profileStorage) {
        profileStorage ?: UserProfileManager(context.applicationContext)
    }
    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModel.Factory(
            profileStorage = resolvedStorage,
            taskRepository = taskRepository
        )
    )
    val uiState by profileViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        profileViewModel.refreshStats()
    }

    ProfileScreenContent(
        uiState = uiState,
        modifier = modifier,
        onBackClick = onNavigateBackToSettings,
        onEditClick = profileViewModel::openEditDialog,
        onChangeAvatarClick = profileViewModel::openEditDialog,
        onSyncClick = profileViewModel::syncUserData,
        onPrivacyClick = { /* Chưa triển khai trong phạm vi Issue #19 */ },
        onLogoutClick = {
            profileViewModel.onLogout()
            onLogoutClick()
        },
        onDismissEditDialog = profileViewModel::dismissEditDialog,
        onSaveProfile = profileViewModel::saveProfile
    )
}

/**
 * Stateless Composable: Chịu trách nhiệm render toàn bộ giao diện từ ProfileUiState
 */
@Composable
fun ProfileScreenContent(
    uiState: ProfileUiState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onChangeAvatarClick: () -> Unit,
    onSyncClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDismissEditDialog: () -> Unit = {},
    onSaveProfile: (fullName: String, greetingName: String, email: String) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val isDebuggable = (context.applicationInfo.flags and
        android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            ProfileTopAppBar(
                onBackClick = onBackClick,
                onEditClick = onEditClick
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // 1. Avatar lớn, Tên, Email và Badge Liên kết Google
            item {
                ProfileHeaderSection(
                    user = uiState.user,
                    onChangeAvatarClick = onChangeAvatarClick
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            // 2. 3 Thẻ thống kê: Việc đã xong, Chuỗi liên tiếp, Đúng hạn
            item {
                StatsRowSection(stats = uiState.stats)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            // 3. Card Biểu đồ hoạt động: "Tuần này" (18/22 việc)
            item {
                WeeklyActivityCard(weeklyActivity = uiState.weeklyActivity)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            // 4. Nhóm cài đặt: Đồng bộ dữ liệu & Quyền riêng tư
            item {
                val syncTimeText = if (uiState.lastSyncTimeMillis != null) {
                    stringResource(R.string.profile_sync_just_now)
                } else {
                    stringResource(R.string.profile_sync_never)
                }
                SettingsActionCard(
                    lastSyncTime = syncTimeText,
                    onSyncClick = onSyncClick,
                    onPrivacyClick = onPrivacyClick
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            // 5. Nút Đăng xuất
            item {
                LogoutButton(onLogoutClick = onLogoutClick)
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
            // 👉 Nút thử nghiệm Crashlytics chỉ hiển thị ở bản Debug
            if (isDebuggable) {
                item {
                    Button(
                        onClick = {
                            // Cố tình ném ra ngoại lệ RuntimeException để gây crash app
                            throw RuntimeException("Test Crashlytics thành công từ UTH Todo!")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(
                            text = "⚠️ ${stringResource(R.string.profile_crashlytics_test)}",
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (uiState.isEditDialogVisible) {
        EditProfileDialog(
            user = uiState.user,
            onDismiss = onDismissEditDialog,
            onSave = onSaveProfile
        )
    }
}

// =========================================================================
// CÁC THÀNH PHẦN GIAO DIỆN CON (COMPONENTS)
// =========================================================================

/**
 * 1. Thanh tiêu đề trên cùng (Top App Bar): Nút "< Cài đặt", Tiêu đề "Hồ sơ", Nút "Sửa"
 */
@Composable
fun ProfileTopAppBar(
    onBackClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Nút quay lại: "< Cài đặt"
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onBackClick() }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                contentDescription = stringResource(R.string.nav_settings),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.nav_settings),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Tiêu đề chính giữa: "Hồ sơ" (căn giữa tuyệt đối theo chiều ngang)
        Text(
            text = stringResource(R.string.profile_title),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )

        // Nút "Sửa" bên phải
        Text(
            text = stringResource(R.string.profile_edit),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onEditClick() }
                .padding(vertical = 4.dp, horizontal = 4.dp)
        )
    }
}

/**
 * 2. Khối Avatar, Thông tin cá nhân và Nhãn liên kết Google
 */
@Composable
fun ProfileHeaderSection(
    user: UserProfile,
    onChangeAvatarClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Avatar tròn lớn kèm nút Camera nhỏ ở góc dưới phải
        Box(
            modifier = Modifier.size(96.dp),
            contentAlignment = Alignment.Center
        ) {
            // Vòng tròn Avatar chính
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.initials,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp
                )
            }

            // Nút Camera nhỏ ở góc dưới bên phải
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .clickable { onChangeAvatarClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = stringResource(R.string.profile_change_avatar_desc),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tên người dùng
        Text(
            text = localizedGuestDisplayName(user),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Email hoặc trạng thái chưa liên kết tài khoản
        Text(
            text = user.email.ifBlank { stringResource(R.string.profile_guest_unlinked) },
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Nhãn trạng thái liên kết tài khoản Google
        if (user.isGoogleLinked) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFE6F4EA))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF16A34A),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profile_google_linked),
                        color = Color(0xFF16A34A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * 3. Hàng 3 thẻ thống kê: "Việc đã xong", "Đang chờ", "Hoàn thành"
 */
@Composable
fun StatsRowSection(stats: UserStats) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatItemCard(
            value = stats.completedTasksText,
            label = stringResource(R.string.profile_stat_completed),
            modifier = Modifier.weight(1f)
        )
        StatItemCard(
            value = stats.pendingTasksText,
            label = stringResource(R.string.profile_stat_pending),
            modifier = Modifier.weight(1f)
        )
        StatItemCard(
            value = stats.completionPercentageText,
            label = stringResource(R.string.profile_stat_completion_rate),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StatItemCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 16.dp, horizontal = 6.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 4. Card Biểu đồ hoạt động "Tuần này"
 */
@Composable
fun WeeklyActivityCard(weeklyActivity: WeeklyActivity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile_weekly_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.profile_weekly_summary, weeklyActivity.totalCompleted),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val maxCount = weeklyActivity.maxCountInWeek

                weeklyActivity.days.forEach { day ->
                    DayBarItem(
                        day = day,
                        barHeightFraction = day.calculateBarFraction(maxCount)
                    )
                }
            }
        }
    }
}

@Composable
fun DayBarItem(
    day: DayActivity,
    barHeightFraction: Float
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        val barColor = when {
            day.isCurrentDay -> MaterialTheme.colorScheme.primary
            day.isPastDay && day.completedCount > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else -> MaterialTheme.colorScheme.outlineVariant
        }

        Box(
            modifier = Modifier.height(72.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight(barHeightFraction.coerceIn(0.12f, 1f))
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = localizedWeekdayLabel(day.dayLabel),
            fontSize = 11.sp,
            fontWeight = if (day.isCurrentDay) FontWeight.Bold else FontWeight.Normal,
            color = if (day.isCurrentDay) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

/**
 * 5. Card Cài đặt: Đồng bộ dữ liệu & Quyền riêng tư
 */
@Composable
fun SettingsActionCard(
    lastSyncTime: String,
    onSyncClick: () -> Unit,
    onPrivacyClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSyncClick() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.profile_sync_data),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = lastSyncTime,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPrivacyClick() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.profile_privacy),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * 6. Nút Đăng xuất
 */
@Composable
fun LogoutButton(onLogoutClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onLogoutClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = stringResource(R.string.profile_logout),
                tint = Color(0xFFDC2626),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.profile_logout),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFDC2626)
            )
        }
    }
}

/**
 * Dialog chỉnh sửa thông tin cá nhân lưu vào local DataStore.
 */
@Composable
private fun EditProfileDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (fullName: String, greetingName: String, email: String) -> Unit
) {
    var fullName by remember(user.fullName) { mutableStateOf(user.fullName) }
    var greetingName by remember(user.greetingName) { mutableStateOf(user.greetingName) }
    var email by remember(user.email) { mutableStateOf(user.email) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.profile_edit_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(stringResource(R.string.profile_edit_full_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = greetingName,
                    onValueChange = { greetingName = it },
                    label = { Text(stringResource(R.string.profile_edit_greeting_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.profile_edit_email)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(fullName, greetingName, email) }) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

// =========================================================================
// PREVIEW
// =========================================================================
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ProfileScreenPreview() {
    ProfileScreen()
}

