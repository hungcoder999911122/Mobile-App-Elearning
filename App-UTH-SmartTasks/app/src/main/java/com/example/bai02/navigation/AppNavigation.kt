package com.example.bai02.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.local.AppSessionManager
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.UserProfileManager
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.repository.AuthRepository
import com.example.bai02.data.repository.FirebaseAuthRepository
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.NotificationRepository
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.example.bai02.data.repository.RoomNotificationRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.ui.screens.auth.LoginScreen
import com.example.bai02.ui.screens.create.CreateTaskScreen
import com.example.bai02.ui.screens.create.CreateTaskViewModel
import com.example.bai02.ui.screens.detail.DetailScreen
import com.example.bai02.ui.screens.detail.DetailViewModel
import com.example.bai02.ui.screens.home.HomeScreen
import com.example.bai02.ui.screens.home.HomeViewModel
import com.example.bai02.ui.screens.notifications.NotificationViewModel
import com.example.bai02.ui.screens.onboarding.MainOnboardingScreen
import com.example.bai02.ui.screens.onboarding.StartScreen
import com.example.bai02.ui.screens.profile.ProfileScreen
import com.example.bai02.worker.NotificationScheduler
import com.example.bai02.worker.WorkManagerNotificationScheduler
import kotlinx.coroutines.delay

// =========================================================================
// 1. OOP ROUTE DEFINITION (Sealed Hierarchy)
// =========================================================================

sealed class AppScreen(val route: String) {
    data object Start : AppScreen("start_screen")
    data object Onboarding : AppScreen("onboarding_screen")
    data object Login : AppScreen("login_screen")
    data object Home : AppScreen("home_screen")
    data object CreateTask : AppScreen("create_task_screen")
    data object Profile : AppScreen("profile_screen")
    data class Detail(val taskId: String, val fromScreenName: String = "Trang chủ") : AppScreen("detail_screen")
}

// =========================================================================
// 2. OOP NAVIGATION CONTROLLER (State & Backstack Manager)
// =========================================================================

class AppNavigator(initialScreen: AppScreen = AppScreen.Start) {
    private val backStack = mutableStateListOf<AppScreen>(initialScreen)

    val currentScreen: AppScreen
        get() = backStack.lastOrNull() ?: AppScreen.Start

    val canGoBack: Boolean
        get() = backStack.size > 1

    fun navigateTo(screen: AppScreen) {
        if (currentScreen != screen) {
            backStack.add(screen)
        }
    }

    fun popBackStack(): Boolean {
        return if (canGoBack) {
            backStack.removeAt(backStack.size - 1)
            true
        } else {
            false
        }
    }

    fun navigateAndClear(screen: AppScreen) {
        backStack.clear()
        backStack.add(screen)
    }
}

/**
 * ViewModel giữ trạng thái điều hướng sống sót qua Configuration Changes (xoay màn hình).
 */
class AppNavigationViewModel : ViewModel() {
    val navigator = AppNavigator(AppScreen.Start)
    var hasResolvedStartDestination: Boolean = false
}

/**
 * Xác định màn hình đích sau Splash dựa trên trạng thái Onboarding và Đăng nhập.
 */
internal fun resolveStartDestination(
    hasCompletedOnboarding: Boolean,
    isLoggedIn: Boolean
): AppScreen = when {
    !hasCompletedOnboarding -> AppScreen.Onboarding
    isLoggedIn -> AppScreen.Home
    else -> AppScreen.Login
}

// =========================================================================
// 3. HÀM ĐIỀU HƯỚNG CHÍNH CỦA ỨNG DỤNG (AppNavigation)
// =========================================================================
@Composable
fun AppNavigation(
    navViewModel: AppNavigationViewModel = viewModel(),
    settingsManager: SettingsStorage? = null,
    profileStorage: UserProfileStorage? = null,
    taskRepository: TaskRepository? = null,
    notificationRepository: NotificationRepository? = null,
    notificationScheduler: NotificationScheduler? = null,
    onSyncNotificationSchedules: suspend () -> Unit = {}
) {
    val context = LocalContext.current
    val resolvedSettingsStorage = remember(context, settingsManager) {
        settingsManager ?: SettingsManager(context.applicationContext)
    }
    val resolvedProfileStorage = remember(context, profileStorage) {
        profileStorage ?: UserProfileManager(context.applicationContext)
    }
    val database = remember(context) {
        AppDatabase.getInstance(context.applicationContext)
    }
    val resolvedTaskRepository = remember(database, taskRepository) {
        taskRepository ?: OfflineFirstTaskRepository(
            taskDao = database.taskDao(),
            categoryDao = database.categoryDao()
        )
    }
    val resolvedNotificationRepository = remember(database, notificationRepository) {
        notificationRepository ?: RoomNotificationRepository(database.notificationDao())
    }
    val resolvedScheduler = remember(context, notificationScheduler) {
        notificationScheduler ?: WorkManagerNotificationScheduler(context.applicationContext)
    }
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            repository = resolvedTaskRepository,
            profileStorage = resolvedProfileStorage,
            notificationScheduler = resolvedScheduler,
            settingsStorage = resolvedSettingsStorage
        )
    )
    val notificationViewModel: NotificationViewModel = viewModel(
        factory = NotificationViewModel.Factory(
            notificationRepository = resolvedNotificationRepository
        )
    )
    val sessionManager = remember(context) { AppSessionManager(context) }
    val authRepository: AuthRepository = remember { FirebaseAuthRepository() }
    val navigator = navViewModel.navigator

    // Xử lý nút Back vật lý của hệ điều hành Android
    BackHandler(enabled = navigator.canGoBack) {
        navigator.popBackStack()
    }

    // Chỉ điều hướng từ StartScreen 1 lần duy nhất khi khởi động app
    LaunchedEffect(Unit) {
        if (!navViewModel.hasResolvedStartDestination && navigator.currentScreen == AppScreen.Start) {
            delay(3000L)
            val isLoggedIn = authRepository.currentUser != null || sessionManager.isDemoSignedIn()
            val destination = resolveStartDestination(
                hasCompletedOnboarding = sessionManager.hasCompletedOnboarding(),
                isLoggedIn = isLoggedIn
            )
            navViewModel.hasResolvedStartDestination = true
            navigator.navigateAndClear(destination)
        }
    }

    AnimatedContent(
        targetState = navigator.currentScreen,
        transitionSpec = {
            (slideInHorizontally(
                animationSpec = tween(350, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth -> fullWidth }
            ) + fadeIn(animationSpec = tween(350))) togetherWith (
                slideOutHorizontally(
                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                    targetOffsetX = { fullWidth -> -fullWidth / 4 }
                ) + fadeOut(animationSpec = tween(300))
            )
        },
        label = "AppScreenTransition"
    ) { screen ->
        when (screen) {
            // 1. Màn hình Chào (Splash/Start)
            AppScreen.Start -> {
                StartScreen()
            }

            // 2. Màn hình Hướng dẫn (Onboarding)
            AppScreen.Onboarding -> {
                MainOnboardingScreen(
                    onFinished = {
                        sessionManager.setOnboardingCompleted(true)
                        navigator.navigateAndClear(AppScreen.Login)
                    }
                )
            }

            // 3. Màn hình Đăng nhập (Login)
            AppScreen.Login -> {
                LoginScreen(
                    showBackButton = navigator.canGoBack,
                    onLoginSuccess = {
                        sessionManager.setDemoSignedIn(true)
                        navigator.navigateAndClear(AppScreen.Home)
                    },
                    onGuestLogin = {
                        navigator.navigateAndClear(AppScreen.Home)
                    },
                    onBackClick = {
                        navigator.popBackStack()
                    }
                )
            }

            // 4. Màn hình Trang chủ (Home)
            AppScreen.Home -> {
                HomeScreen(
                    viewModel = homeViewModel,
                    notificationViewModel = notificationViewModel,
                    settingsStorage = resolvedSettingsStorage,
                    onSyncNotificationSchedules = onSyncNotificationSchedules,
                    onAddNewTaskClick = {
                        navigator.navigateTo(AppScreen.CreateTask)
                    },
                    onNavigateToProfile = {
                        navigator.navigateTo(AppScreen.Profile)
                    },
                    onTaskClick = { taskId, fromScreenName ->
                        navigator.navigateTo(AppScreen.Detail(taskId = taskId, fromScreenName = fromScreenName))
                    }
                )
            }

            // 5. Màn hình Tạo công việc mới (CreateTask)
            AppScreen.CreateTask -> {
                val createTaskViewModel: CreateTaskViewModel = viewModel(
                    factory = CreateTaskViewModel.Factory(
                        repository = resolvedTaskRepository,
                        notificationScheduler = resolvedScheduler,
                        settingsStorage = resolvedSettingsStorage
                    )
                )
                CreateTaskScreen(
                    viewModel = createTaskViewModel,
                    onNavigateBack = {
                        navigator.popBackStack()
                    },
                    onTaskCreated = {
                        navigator.popBackStack()
                        homeViewModel.fetchTasks()
                    }
                )
            }

            // 6. Màn hình Hồ sơ cá nhân (Profile)
            AppScreen.Profile -> {
                ProfileScreen(
                    profileStorage = resolvedProfileStorage,
                    taskRepository = resolvedTaskRepository,
                    onNavigateBackToSettings = {
                        navigator.popBackStack()
                    },
                    onLogoutClick = {
                        authRepository.signOut()
                        sessionManager.setDemoSignedIn(false)
                        NetworkTaskRepository.clearCache()
                        navigator.navigateAndClear(AppScreen.Login)
                    }
                )
            }

            // 7. Màn hình Chi tiết công việc (Detail)
            is AppScreen.Detail -> {
                val detailViewModel: DetailViewModel = viewModel(
                    key = "detail_${screen.taskId}",
                    factory = DetailViewModel.Factory(
                        repository = resolvedTaskRepository,
                        profileStorage = resolvedProfileStorage,
                        notificationScheduler = resolvedScheduler,
                        settingsStorage = resolvedSettingsStorage
                    )
                )
                DetailScreen(
                    taskId = screen.taskId,
                    fromScreenName = screen.fromScreenName,
                    viewModel = detailViewModel,
                    onNavigateBack = {
                        navigator.popBackStack()
                    },
                    onTaskDeleted = {
                        navigator.popBackStack()
                        homeViewModel.fetchTasks()
                    },
                    onTaskUpdated = {
                        homeViewModel.fetchTasks()
                    }
                )
            }
        }
    }
}
