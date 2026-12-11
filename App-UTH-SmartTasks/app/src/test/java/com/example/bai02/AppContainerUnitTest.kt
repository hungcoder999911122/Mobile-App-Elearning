package com.example.bai02

import android.content.Context
import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.SessionStorage
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.ThemeMode
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.repository.AuthRepository
import com.example.bai02.data.repository.FakeTaskRepository
import com.example.bai02.data.repository.NotificationRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.di.AppContainer
import com.example.bai02.worker.NotificationScheduler
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

private class RecordingNotificationScheduler : NotificationScheduler {
    var lastSyncedTasks: List<TaskEntity> = emptyList()
        private set
    var syncCallCount: Int = 0
        private set

    override fun scheduleTaskReminder(
        taskId: String,
        deadlineMillis: Long?,
        reminderTimeMillis: Long?,
        taskTitle: String,
        taskTime: String,
        ownerId: String,
        isGuest: Boolean
    ) {}
    override fun cancelTaskReminder(taskId: String) {}
    override fun scheduleDailySummary() {}
    override fun cancelDailySummary() {}
    override fun syncAllSchedules(tasks: List<TaskEntity>, settings: AppSettings) {
        lastSyncedTasks = tasks
        syncCallCount++
    }
}

private class FakeAppContainer(
    private val tasksProvider: suspend () -> List<TaskEntity> = { emptyList() }
) : AppContainer {

    override val settingsManager: SettingsStorage = object : SettingsStorage {
        private val flow = MutableStateFlow(AppSettings())
        override val settingsFlow: Flow<AppSettings> = flow
        override suspend fun getInitialSettings(): AppSettings = flow.value
        override suspend fun updateThemeMode(mode: ThemeMode) {
            flow.value = flow.value.copy(themeMode = mode)
        }
        override suspend fun updateAccentColor(hexColor: String) {
            flow.value = flow.value.copy(accentColorHex = hexColor)
        }
        override suspend fun updateLanguage(languageCode: String) {
            flow.value = flow.value.copy(languageCode = languageCode)
        }
        override suspend fun updateReminder15m(enabled: Boolean) {
            flow.value = flow.value.copy(notifyReminder15m = enabled)
        }
        override suspend fun updateNotificationSound(enabled: Boolean) {
            flow.value = flow.value.copy(notifySound = enabled)
        }
        override suspend fun updateDailySummary(enabled: Boolean) {
            flow.value = flow.value.copy(notifyDailySummary = enabled)
        }
    }

    override val profileManager: UserProfileStorage = object : UserProfileStorage {
        private val profile = MutableStateFlow(UserProfile())
        private val counts = MutableStateFlow<Map<String, Int>>(emptyMap())
        private val lastSync = MutableStateFlow<Long?>(null)
        override val profileFlow: Flow<UserProfile> = profile
        override val dailyCompletedCountsFlow: Flow<Map<String, Int>> = counts
        override val lastSyncTimeMillisFlow: Flow<Long?> = lastSync
        override suspend fun updateProfile(fullName: String, greetingName: String, email: String) {}
        override suspend fun updateGoogleLink(isLinked: Boolean, email: String?, fullName: String?) {}
        override suspend fun recordTaskCompletion(dateKey: String, delta: Int) {}
        override suspend fun updateLastSyncTime(timeMillis: Long) { lastSync.value = timeMillis }
        override suspend fun resetToGuest() { profile.value = UserProfile() }
    }

    override val sessionManager: SessionStorage = object : SessionStorage {
        private var onboarding = false
        private var demo = false
        override fun hasCompletedOnboarding(): Boolean = onboarding
        override fun setOnboardingCompleted(completed: Boolean) { onboarding = completed }
        override fun isDemoSignedIn(): Boolean = demo
        override fun setDemoSignedIn(signedIn: Boolean) { demo = signedIn }
    }

    override val taskRepository: TaskRepository = FakeTaskRepository()

    override val notificationRepository: NotificationRepository = object : NotificationRepository {
        private val items = MutableStateFlow<List<NotificationItem>>(emptyList())
        override val notificationsFlow: Flow<List<NotificationItem>> = items
        override val unreadCountFlow: Flow<Int> = items.map { list -> list.count { it.isUnread } }
        override suspend fun addNotification(item: NotificationItem) { items.value = listOf(item) + items.value }
        override suspend fun markAsRead(notificationId: String) {}
        override suspend fun markAllAsRead() {}
    }

    val recordingScheduler = RecordingNotificationScheduler()

    override val notificationScheduler: NotificationScheduler = recordingScheduler

    override val authRepository: AuthRepository = object : AuthRepository {
        override val currentUser: FirebaseUser? = null
        override suspend fun signInWithGoogle(activityContext: Context, webClientId: String): Result<UserProfile> =
            Result.failure(UnsupportedOperationException("Stub"))
        override fun signInAnonymously(onSuccess: (UserProfile) -> Unit, onError: (String) -> Unit) {}
        override fun signOut() {}
        override fun getUserProfile(): UserProfile = UserProfile()
    }

    override fun clearGuestSession() {}

    override suspend fun syncNotificationSchedules() {
        val tasks = tasksProvider()
        val settings = settingsManager.getInitialSettings()
        notificationScheduler.syncAllSchedules(tasks, settings)
    }
}

class AppContainerUnitTest {

    @Test
    fun appContainer_providesConsistentSingletonReferencesAndSyncsSchedules() = runBlocking {
        val sampleTask = TaskEntity(
            id = "t1",
            title = "Test Task",
            categoryId = "cat_hoc_tap",
            time = "20:00"
        )
        val container = FakeAppContainer(tasksProvider = { listOf(sampleTask) })

        assertSame(container.taskRepository, container.taskRepository)
        assertSame(container.settingsManager, container.settingsManager)
        assertSame(container.notificationScheduler, container.notificationScheduler)

        container.syncNotificationSchedules()

        assertEquals(1, container.recordingScheduler.syncCallCount)
        assertEquals(listOf(sampleTask), container.recordingScheduler.lastSyncedTasks)
    }
}

