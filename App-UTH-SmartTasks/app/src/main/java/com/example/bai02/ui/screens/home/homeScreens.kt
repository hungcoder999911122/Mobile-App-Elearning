package com.example.bai02.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.bai02.R
import com.example.bai02.ui.components.localizedCategoryName
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.model.HomeTab
import com.example.bai02.data.model.HomeUiState
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.TaskFilterType
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.repository.FakeTaskRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.ui.components.CustomBottomBar
import com.example.bai02.ui.components.TaskCardItem
import com.example.bai02.ui.screens.notifications.NotificationContent
import com.example.bai02.ui.screens.notifications.NotificationViewModel
import com.example.bai02.ui.screens.settings.SettingsScreen
import com.example.bai02.ui.screens.tasks.TaskListContent
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
/**
 * =========================================================================
 * MÀN HÌNH CHÍNH (HomeScreen)
 * Áp dụng mô hình OOP & Clean UI Architecture:
 * 1. Tách biệt hoàn toàn Model và State khỏi tầng hiển thị Composable.
 * 2. Sử dụng State Hoisting: UI chỉ hiển thị dữ liệu và bắn sự kiện ra ngoài.
 * 3. Hỗ trợ Dependency Injection thông qua Repository Interface.
 * =========================================================================
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
    notificationViewModel: NotificationViewModel = viewModel(),
    settingsStorage: SettingsStorage? = null,
    onSyncNotificationSchedules: suspend () -> Unit = {},
    onAddNewTaskClick: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onTaskClick: (taskId: String, fromScreenName: String) -> Unit = { _, _ -> }
) {
    // 1. Lắng nghe StateFlow từ ViewModel và tự động cập nhật UI khi có dữ liệu mới
    val uiState by viewModel.uiState.collectAsState()
    val notificationUiState by notificationViewModel.uiState.collectAsState()
    HomeScreenContent(
        uiState = uiState,
        notificationViewModel = notificationViewModel,
        settingsStorage = settingsStorage,
        onSyncNotificationSchedules = onSyncNotificationSchedules,
        hasUnreadNotifications = notificationUiState.hasUnread,
        unreadNotificationCount = notificationUiState.notifications.count { it.isUnread },
        modifier = modifier,
        onToggleTask = { taskId ->
            viewModel.onToggleTask(taskId)
        },
        onSelectTab = { selectedTab ->
            viewModel.onSelectTab(selectedTab)
        },
        onSearchQueryChange = { query ->
            viewModel.onSearchQueryChange(query)
        },
        onSelectFilter = { filter ->
            viewModel.onSelectFilter(filter)
        },
        onAddNewTaskClick = onAddNewTaskClick,
        onNavigateToProfile = onNavigateToProfile,
        onTaskClick = onTaskClick,
        onRetryClick = {
            viewModel.fetchTasks(forceRefresh = true)
        }
    )
}

/**
 * Stateless Composable: Chịu trách nhiệm render thuần túy giao diện dựa trên HomeUiState.
 * Rất dễ viết Unit Test, UI Test và Preview.
 */
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    modifier: Modifier = Modifier,
    notificationViewModel: NotificationViewModel? = null,
    settingsStorage: SettingsStorage? = null,
    onSyncNotificationSchedules: suspend () -> Unit = {},
    hasUnreadNotifications: Boolean = uiState.hasUnreadNotifications,
    unreadNotificationCount: Int = 0,
    onToggleTask: (String) -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onSearchQueryChange: (String) -> Unit = {},
    onSelectFilter: (TaskFilterType) -> Unit = {},
    onAddNewTaskClick: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onTaskClick: (taskId: String, fromScreenName: String) -> Unit = { _, _ -> },
    onRetryClick: () -> Unit = {}
) {
    // 1. Quản lý trạng thái thông báo phản hồi "Tuyệt, đã xong một việc!" dùng chung cho toàn bộ màn hình
    var toastTrigger by remember { mutableIntStateOf(0) }
    var showCompletionToast by remember { mutableStateOf(false) }

    // 2. Coroutine tự động đếm ngược 2 giây rồi ẩn thông báo
    LaunchedEffect(toastTrigger) {
        if (toastTrigger > 0) {
            showCompletionToast = true
            delay(2000L)
            showCompletionToast = false
        }
    }

    // 3. Hàm bọc sự kiện hoàn thành task: nếu việc chưa hoàn thành thì kích hoạt Toast
    val handleToggleTask: (String) -> Unit = { taskId ->
        val task = uiState.tasks.find { it.id == taskId }
        if (task != null && !task.isCompleted) {
            toastTrigger++
        }
        onToggleTask(taskId)
    }

    val homeTitle = stringResource(R.string.nav_home)
    val notificationsTitle = stringResource(R.string.notifications_title)
    val context = androidx.compose.ui.platform.LocalContext.current
    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                CustomBottomBar(
                    selectedTab = uiState.selectedTab,
                    onTabSelected = onSelectTab,
                    onAddClick = onAddNewTaskClick,
                    unreadNotificationCount = unreadNotificationCount
                )
            }
        ) { paddingValues ->
            when (uiState.selectedTab) {
                HomeTab.TASKS -> {
                    val tasksTabTitle = stringResource(R.string.nav_tasks)
                    // Hiển thị màn hình Danh sách khi người dùng chọn tab TASKS ("Danh sách")
                    TaskListContent(
                        uiState = uiState,
                        modifier = Modifier.padding(paddingValues),
                        onToggleTask = handleToggleTask,
                        onSearchQueryChange = onSearchQueryChange,
                        onSelectFilter = onSelectFilter,
                        onTaskClick = { taskId -> onTaskClick(taskId, tasksTabTitle) },
                        onRetryClick = onRetryClick
                    )
                }
                HomeTab.NOTIFICATIONS -> {
                    NotificationContent(
                        modifier = Modifier.padding(paddingValues),
                        viewModel = notificationViewModel ?: viewModel(),
                        settingsStorage = settingsStorage,
                        onSyncNotificationSchedules = onSyncNotificationSchedules,
                        onAddNewTaskClick = onAddNewTaskClick,
                        onNavigateToSettings = { onSelectTab(HomeTab.SETTINGS) },
                        onNotificationTaskClick = { taskId ->
                            if (uiState.tasks.any { it.id == taskId }) {
                                onTaskClick(taskId, notificationsTitle)
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.notifications_task_unavailable),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
                HomeTab.SETTINGS -> {
                    SettingsScreen(
                        modifier = Modifier.padding(paddingValues),
                        settingsStorage = settingsStorage,
                        userInitials = uiState.user.initials,
                        onSyncNotificationSchedules = onSyncNotificationSchedules,
                        onNavigateToProfile = onNavigateToProfile
                    )
                }
                else -> {
                    // Hiển thị màn hình Trang chủ cho tab HOME và các tab mặc định
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .padding(horizontal = 20.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(16.dp)) }

                        // 1. Header (Avatar MA + Lời chào người dùng + Thông báo có badge)
                        item {
                            TopHeaderSection(
                                user = uiState.user,
                                dateText = uiState.dateText,
                                hasUnreadNotifications = hasUnreadNotifications,
                                onAvatarClick = onNavigateToProfile,
                                onNotificationClick = { onSelectTab(HomeTab.NOTIFICATIONS) }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(20.dp)) }

                        // 2. Card Tiến độ hôm nay (Circular Donut Chart tính toán tự động bằng OOP)
                        item {
                            ProgressBannerCard(uiState = uiState)
                        }

                        item { Spacer(modifier = Modifier.height(20.dp)) }

                        // 3. Danh mục công việc (Số việc còn lại tự động tính qua hàm getRemainingTasksCount)
                        item {
                            CategoriesSection(
                                categories = uiState.categories,
                                getRemainingCount = { category -> uiState.getRemainingTasksCount(category) }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(24.dp)) }

                        // 4. Tiêu đề danh sách: "Việc hôm nay" - "Xem tất cả" (bấm xem tất cả chuyển sang tab Danh sách)
                        item {
                            TaskListHeaderSection(
                                onSeeAllClick = { onSelectTab(HomeTab.TASKS) }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(14.dp)) }

                        // 5. XỬ LÝ 4 TRẠNG THÁI HIỂN THỊ DANH SÁCH:
                        when {
                            // TRẠNG THÁI 1: ĐANG TẢI DỮ LIỆU TỪ API (LOADING)
                            uiState.isLoading -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 3.dp
                                        )
                                    }
                                }
                            }
                            // TRẠNG THÁI 2: XẢY RA LỖI (ERROR - HTTP 500, MẤT MẠNG...)
                            uiState.errorMessage != null -> {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp)
                                            .background(Color(0xFFFFF0F0), RoundedCornerShape(12.dp))
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_load_error),
                                            color = Color(0xFFD32F2F),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = uiState.errorMessage ?: "",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = onRetryClick,
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                        ) {
                                            Text(stringResource(R.string.common_retry))
                                        }
                                    }
                                }
                            }
                            // TRẠNG THÁI 3: DANH SÁCH RỖNG (EMPTY)
                            uiState.tasks.isEmpty() -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 30.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_empty_tasks),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                            // TRẠNG THÁI 4: HIỂN THỊ DANH SÁCH THÀNH CÔNG TỪ API (SUCCESS)
                            else -> {
                                items(items = uiState.tasks, key = { it.id }) { task ->
                                    TaskCardItem(
                                        task = task,
                                        onToggleComplete = { handleToggleTask(task.id) },
                                        onTaskClick = { onTaskClick(task.id, homeTitle) }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                        // Khoảng đệm phía cuối danh sách
                        item { Spacer(modifier = Modifier.height(30.dp)) }
                    }
                }
            }
        }

        // =========================================================================
        // VIÊN THUỐC THÔNG BÁO NỔI PHÍA TRÊN DÙNG CHUNG: "Tuyệt, đã xong một việc!"
        // =========================================================================
        AnimatedVisibility(
            visible = showCompletionToast,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300)),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(250)),
            modifier = Modifier
                .statusBarsPadding()
                .align(Alignment.TopCenter)
                .offset(y = 12.dp)
                .zIndex(99f)
        ) {
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        spotColor = Color(0x66000000)
                    )
                    .clip(CircleShape)
                    .background(Color(0xFF22262B))
                    .padding(horizontal = 22.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.home_task_completed_toast),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// =========================================================================
// CÁC THÀNH PHẦN GIAO DIỆN CON (COMPONENTS)
// =========================================================================

/**
 * 1. Tiêu đề trên cùng (Header): Nhận đối tượng UserProfile để hiển thị avatar và lời chào
 */
@Composable
fun TopHeaderSection(
    user: UserProfile,
    dateText: String,
    hasUnreadNotifications: Boolean,
    onAvatarClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar hình tròn với Initials tính toán từ UserProfile
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { onAvatarClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.initials,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = dateText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val displayGreetingName = if (!user.isGoogleLinked && user.greetingName == "Khách!") {
                    "${stringResource(R.string.guest_name)}!"
                } else {
                    user.greetingName
                }
                Text(
                    text = stringResource(R.string.home_greeting, displayGreetingName),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Nút chuông thông báo có chấm đỏ (Badge)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .clickable { onNotificationClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.nav_notifications),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
            if (hasUnreadNotifications) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-10).dp, y = 10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
        }
    }
}

/**
 * 2. Banner Tiến độ: Dữ liệu (tỉ lệ, phần trăm, chuỗi hiển thị) được tính toán tự động từ HomeUiState
 */
@Composable
fun ProgressBannerCard(uiState: HomeUiState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(24.dp),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_today_progress),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.home_progress_count,
                        uiState.completedTasksCount,
                        uiState.totalTasksCount
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                val currentLang = LocalConfiguration.current.locales[0]?.language ?: "vi"
                Text(
                    // Đọc giá trị từ Firebase Remote Config gửi xuống theo ngôn ngữ hiện tại
                    text = com.example.bai02.data.repository.RemoteConfigManager.getBannerMessage(currentLang),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Biểu đồ hình tròn Donut hiển thị % tiến độ tính toán từ OOP
            Box(
                modifier = Modifier.size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { uiState.progressRatio },
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.28f),
                    strokeWidth = 6.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "${uiState.progressPercentage}%",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

/**
 * 3. Danh mục công việc: Hiển thị danh sách các Category dưới dạng cột cân đối
 */
@Composable
fun CategoriesSection(
    categories: List<TaskCategory>,
    getRemainingCount: (TaskCategory) -> Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        categories.forEach { category ->
            CategoryCardItem(
                category = category,
                remainingCount = getRemainingCount(category),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun CategoryCardItem(
    category: TaskCategory,
    remainingCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // Icon trong hộp vuông bo tròn
            val categoryName = localizedCategoryName(category)
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(category.iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = categoryName,
                    tint = category.iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = categoryName,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Số lượng việc còn lại được tính toán động (OOP)
            Text(
                text = stringResource(R.string.home_remaining_tasks, remainingCount),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 4. Header phần danh sách công việc
 */
@Composable
fun TaskListHeaderSection(onSeeAllClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_today_tasks),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.home_see_all),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onSeeAllClick() }
        )
    }
}

// =========================================================================
// PREVIEW
// =========================================================================
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenDesignPreview() {
    HomeScreen()
}
