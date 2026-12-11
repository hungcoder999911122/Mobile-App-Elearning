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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.bai02.R
import com.example.bai02.data.local.SessionStorage
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.repository.AuthRepository
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.NotificationRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.di.AppContainer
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
import kotlinx.coroutines.launch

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
    appContainer: AppContainer,
    navViewModel: AppNavigationViewModel = viewModel(),
    settingsManager: SettingsStorage = appContainer.settingsManager,
    profileStorage: UserProfileStorage = appContainer.profileManager,
    sessionManager: SessionStorage = appContainer.sessionManager,
    taskRepository: TaskRepository = appContainer.taskRepository,
    notificationRepository: NotificationRepository = appContainer.notificationRepository,
    notificationScheduler: NotificationScheduler = appContainer.notificationScheduler,
    authRepository: AuthRepository = appContainer.authRepository,
    onSyncNotificationSchedules: suspend () -> Unit = appContainer::syncNotificationSchedules
) {
    val context = LocalContext.current
    val ownerIdProvider: () -> String = {
        authRepository.currentUser?.takeIf { !it.isAnonymous }?.uid.orEmpty()
    }
    val achievementTextProvider: (Int) -> Pair<String, String> = { count ->
        context.getString(R.string.notifications_achievement_title) to
            context.getString(R.string.notifications_achievement_message, count)
    }
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            repository = taskRepository,
            profileStorage = profileStorage,
            notificationScheduler = notificationScheduler,
            settingsStorage = settingsManager,
            notificationRepository = notificationRepository,
            ownerIdProvider = ownerIdProvider,
            achievementTextProvider = achievementTextProvider
        )
    )
    val notificationViewModel: NotificationViewModel = viewModel(
        factory = NotificationViewModel.Factory(
            notificationRepository = notificationRepository,
            ownerIdProvider = ownerIdProvider
        )
    )
    val navigator = navViewModel.navigator
    val coroutineScope = rememberCoroutineScope()

    // Xử lý nút Back vật lý của hệ điều hành Android
    BackHandler(enabled = navigator.canGoBack) {
        navigator.popBackStack()
    }

    // Chỉ điều hướng từ StartScreen 1 lần duy nhất khi khởi động app
    LaunchedEffect(Unit) {
        if (!navViewModel.hasResolvedStartDestination && navigator.currentScreen == AppScreen.Start) {
            delay(3000L)
            val currentUser = authRepository.currentUser
            val isLoggedIn = currentUser != null && !currentUser.isAnonymous
            if (isLoggedIn) {
                profileStorage.syncFromAuthProfile(authRepository.getUserProfile())
                appContainer.refreshTaskSession()
                homeViewModel.fetchTasks(forceRefresh = true)
            } else {
                sessionManager.setDemoSignedIn(false)
                sessionManager.setGuestSessionActive(false)
                profileStorage.resetToGuest()
                appContainer.clearGuestSession()
            }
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
                    authRepository = authRepository,
                    showBackButton = navigator.canGoBack,
                    onLoginSuccess = { profile ->
                        coroutineScope.launch {
                            sessionManager.setGuestSessionActive(false)
                            sessionManager.setDemoSignedIn(false)
                            profileStorage.syncFromAuthProfile(profile)
                            appContainer.refreshTaskSession()
                            notificationViewModel.refreshSession()
                            homeViewModel.fetchTasks(forceRefresh = true)
                            navigator.navigateAndClear(AppScreen.Home)
                        }
                    },
                    onGuestLogin = {
                        coroutineScope.launch {
                            authRepository.signOut()
                            sessionManager.setDemoSignedIn(false)
                            sessionManager.setGuestSessionActive(true)
                            profileStorage.resetToGuest()
                            appContainer.clearGuestSession()
                            notificationViewModel.refreshSession()
                            homeViewModel.fetchTasks()
                            navigator.navigateAndClear(AppScreen.Home)
                        }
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
                    settingsStorage = settingsManager,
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
                        repository = taskRepository,
                        notificationScheduler = notificationScheduler,
                        settingsStorage = settingsManager,
                        ownerIdProvider = ownerIdProvider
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
                    profileStorage = profileStorage,
                    taskRepository = taskRepository,
                    onNavigateBackToSettings = {
                        navigator.popBackStack()
                    },
                    onLogoutClick = {
                        coroutineScope.launch {
                            authRepository.signOut()
                            authRepository.clearCredentialState(context)
                            sessionManager.setDemoSignedIn(false)
                            sessionManager.setGuestSessionActive(false)
                            profileStorage.resetToGuest()
                            appContainer.clearGuestSession()
                            notificationViewModel.refreshSession()
                            NetworkTaskRepository.clearCache()
                            navigator.navigateAndClear(AppScreen.Login)
                        }
                    }
                )
            }

            // 7. Màn hình Chi tiết công việc (Detail)
            is AppScreen.Detail -> {
                val detailViewModel: DetailViewModel = viewModel(
                    key = "detail_${screen.taskId}",
                    factory = DetailViewModel.Factory(
                        repository = taskRepository,
                        profileStorage = profileStorage,
                        notificationScheduler = notificationScheduler,
                        settingsStorage = settingsManager,
                        notificationRepository = notificationRepository,
                        ownerIdProvider = ownerIdProvider,
                        achievementTextProvider = achievementTextProvider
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
