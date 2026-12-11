package com.example.bai02.di

import android.content.Context
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.local.AppSessionManager
import com.example.bai02.data.local.SessionStorage
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.UserProfileManager
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.repository.AccountAwareTaskRepository
import com.example.bai02.data.repository.AuthRepository
import com.example.bai02.data.repository.FirebaseAuthRepository
import com.example.bai02.data.repository.FirestoreSyncDataSource
import com.example.bai02.data.repository.InMemoryGuestTaskRepository
import com.example.bai02.data.repository.NotificationRepository
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.example.bai02.data.repository.RoomNotificationRepository
import com.example.bai02.data.repository.SessionAwareTaskRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.worker.NotificationScheduler
import com.example.bai02.worker.TaskSyncWorker
import com.example.bai02.worker.WorkManagerNotificationScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Container quản lý các phụ thuộc (Dependency Injection) dùng chung toàn ứng dụng.
 */
interface AppContainer {
    val settingsManager: SettingsStorage
    val profileManager: UserProfileStorage
    val sessionManager: SessionStorage
    val taskRepository: TaskRepository
    val notificationRepository: NotificationRepository
    val notificationScheduler: NotificationScheduler
    val authRepository: AuthRepository

    fun refreshTaskSession() {}
    fun clearGuestSession() {}
    suspend fun syncNotificationSchedules()
}

/**
 * Triển khai mặc định khởi tạo các singleton gắn với Application Context.
 */
class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    override val settingsManager: SettingsStorage by lazy {
        SettingsManager(appContext)
    }

    override val profileManager: UserProfileStorage by lazy {
        UserProfileManager(appContext)
    }

    override val sessionManager: SessionStorage by lazy {
        AppSessionManager(appContext)
    }

    private val guestTaskRepository: InMemoryGuestTaskRepository by lazy {
        InMemoryGuestTaskRepository()
    }

    private val userTaskRepository: OfflineFirstTaskRepository by lazy {
        OfflineFirstTaskRepository(
            taskDao = database.taskDao(),
            categoryDao = database.categoryDao(),
            ownerIdProvider = { authRepository.currentUser?.uid.orEmpty() },
            firestoreSyncDataSource = FirestoreSyncDataSource()
        )
    }

    private val sessionAwareTaskRepository: SessionAwareTaskRepository by lazy {
        SessionAwareTaskRepository(
            guestRepository = guestTaskRepository,
            userRepository = userTaskRepository,
            isGoogleUserActive = {
                val user = authRepository.currentUser
                user != null && !user.isAnonymous
            }
        )
    }

    override val taskRepository: TaskRepository
        get() = sessionAwareTaskRepository

    override val notificationRepository: NotificationRepository by lazy {
        RoomNotificationRepository(database.notificationDao())
    }

    override val notificationScheduler: NotificationScheduler by lazy {
        WorkManagerNotificationScheduler(appContext)
    }

    override val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository()
    }

    override fun refreshTaskSession() {
        sessionAwareTaskRepository.refreshSession()
    }

    override fun clearGuestSession() {
        sessionAwareTaskRepository.clearGuestSession()
        notificationScheduler.cancelAllGuestReminders()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching { notificationRepository.clearOwnerNotifications("guest") }
        }
    }

    override suspend fun syncNotificationSchedules() {
        val ownerId = authRepository.currentUser
            ?.takeIf { !it.isAnonymous }
            ?.uid
        val tasks = if (!ownerId.isNullOrBlank()) {
            database.taskDao().observeTasksByOwner(ownerId).first()
        } else {
            emptyList()
        }
        val latestSettings = settingsManager.getInitialSettings()
        notificationScheduler.syncAllSchedules(tasks, latestSettings)
    }
}

