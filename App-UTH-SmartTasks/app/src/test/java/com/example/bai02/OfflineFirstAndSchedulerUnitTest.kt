package com.example.bai02

import com.example.bai02.data.local.dao.CategoryDao
import com.example.bai02.data.local.dao.TaskDao
import com.example.bai02.data.local.entity.CategoryEntity
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.TaskDto
import com.example.bai02.data.network.TaskApiService
import com.example.bai02.data.repository.NotificationRepository
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.example.bai02.ui.screens.notifications.NotificationViewModel
import com.example.bai02.worker.DeadlineCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.util.Calendar

private class FakeTaskDao : TaskDao {
    private val items = MutableStateFlow<List<TaskEntity>>(emptyList())

    override fun observeAllTasks(): Flow<List<TaskEntity>> =
        items.map { list -> list.filterNot { it.isDeleted } }

    override fun observeTasksByOwner(ownerId: String): Flow<List<TaskEntity>> =
        items.map { list -> list.filter { it.ownerId == ownerId && !it.isDeleted } }

    override fun observeTasksByOwner(ownerId: String): Flow<List<TaskEntity>> =
        items.map { list -> list.filter { it.ownerId == ownerId } }

    override fun observeTaskById(taskId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId && !it.isDeleted } }

    override fun observeTaskByIdForOwner(taskId: String, ownerId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId && it.ownerId == ownerId && !it.isDeleted } }

    override fun observeTaskByIdForOwner(taskId: String, ownerId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId && it.ownerId == ownerId } }

    override fun observeTasksByCategory(categoryId: String): Flow<List<TaskEntity>> =
        items.map { list -> list.filter { it.categoryId == categoryId && !it.isDeleted } }

    override suspend fun getTasksByOwner(ownerId: String): List<TaskEntity> =
        items.value.filter { it.ownerId == ownerId }

    override suspend fun getPendingSyncTasks(ownerId: String): List<TaskEntity> =
        items.value.filter { it.ownerId == ownerId && !it.isSynced }

    override suspend fun upsertTask(task: TaskEntity) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) current[idx] = task else current.add(0, task)
        items.value = current
    }

    override suspend fun upsertTasks(tasks: List<TaskEntity>) {
        tasks.forEach { upsertTask(it) }
    }

    override suspend fun updateTaskCompleted(taskId: String, isCompleted: Boolean, updatedAt: Long) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == taskId }
        if (idx >= 0) {
            current[idx] = current[idx].copy(isCompleted = isCompleted, isSynced = false, updatedAt = updatedAt)
            items.value = current
        }
    }

    override suspend fun markSoftDeleted(taskId: String, ownerId: String, updatedAt: Long) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == taskId && it.ownerId == ownerId }
        if (idx >= 0) {
            current[idx] = current[idx].copy(isDeleted = true, isSynced = false, updatedAt = updatedAt)
            items.value = current
        }
    }

    override suspend fun deleteTaskById(taskId: String) {
        items.value = items.value.filterNot { it.id == taskId }
    }

    override suspend fun deleteTaskByIdForOwner(taskId: String, ownerId: String) {
        items.value = items.value.filterNot { it.id == taskId && it.ownerId == ownerId }
    }

    override suspend fun deleteTasksByOwner(ownerId: String) {
        items.value = items.value.filterNot { it.ownerId == ownerId }
    }

    override suspend fun deleteAllTasks() {
        items.value = emptyList()
    }
}

private class FakeCategoryDao : CategoryDao {
    private val items = MutableStateFlow<List<CategoryEntity>>(emptyList())

    override fun observeAllCategories(): Flow<List<CategoryEntity>> = items

    override suspend fun getCategoryById(categoryId: String): CategoryEntity? =
        items.value.firstOrNull { it.id == categoryId }

    override suspend fun upsertCategory(category: CategoryEntity) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == category.id }
        if (idx >= 0) current[idx] = category else current.add(category)
        items.value = current
    }

    override suspend fun upsertCategories(categories: List<CategoryEntity>) {
        categories.forEach { upsertCategory(it) }
    }

    override suspend fun deleteCategoryById(categoryId: String) {
        items.value = items.value.filterNot { it.id == categoryId }
    }
}

private class StubTaskApiService(
    private val shouldFail: Boolean = false,
    private val remoteList: List<TaskDto> = emptyList()
) : TaskApiService {
    override suspend fun getTasks(status: Int?, delay: String?): List<TaskDto> {
        if (shouldFail) throw IOException("Offline")
        return remoteList
    }

    override suspend fun getTaskDetail(id: String, delay: String?): TaskDto {
        if (shouldFail) throw IOException("Offline")
        return remoteList.first { it.id.toString() == id }
    }

    override suspend fun createTask(request: CreateTaskRequest): Response<ResponseBody> {
        if (shouldFail) throw IOException("Offline")
        return Response.success("{}".toResponseBody(null))
    }

    override suspend fun updateTask(id: String, body: Map<String, @JvmSuppressWildcards Any?>): TaskDto {
        if (shouldFail) throw IOException("Offline")
        return remoteList.firstOrNull { it.id.toString() == id }
            ?: TaskDto(id = id.toIntOrNull() ?: 0, title = "Updated", category = "Học tập", time = "09:00", done = false)
    }

    override suspend fun deleteTask(id: String): Response<Unit> {
        if (shouldFail) throw IOException("Offline")
        return Response.success(Unit)
    }
}

private class FakeNotificationRepository : NotificationRepository {
    private val state = MutableStateFlow<List<NotificationItem>>(emptyList())
    override val notificationsFlow: Flow<List<NotificationItem>> = state
    override val unreadCountFlow: Flow<Int> = state.map { list -> list.count { it.isUnread } }

    override suspend fun addNotification(item: NotificationItem) {
        state.value = listOf(item) + state.value
    }

    override suspend fun markAsRead(notificationId: String) {
        state.value = state.value.map { if (it.id == notificationId) it.markAsRead() else it }
    }

    override suspend fun markAllAsRead() {
        state.value = state.value.map { it.markAsRead() }
    }
}

class OfflineFirstAndSchedulerUnitTest {

    @Test
    fun offlineRepository_createsUpdatesAndDeletesTasksWithoutInternet() = runBlocking {
        val taskDao = FakeTaskDao()
        val categoryDao = FakeCategoryDao()
        val repo = OfflineFirstTaskRepository(
            taskDao = taskDao,
            categoryDao = categoryDao,
            apiService = StubTaskApiService(shouldFail = true)
        )

        val createResult = repo.createTask(
            CreateTaskRequest(
                title = "Làm báo cáo Offline",
                des = "Kiểm tra Room",
                category = "Học tập",
                date = "Hôm nay",
                time = "20:00",
                priority = "high",
                remind = true,
                done = false
            )
        )
        assertTrue(createResult.isSuccess)
        val created = createResult.getOrThrow()

        val savedTasks = repo.observeTasks().first()
        assertEquals(1, savedTasks.size)
        assertEquals("Làm báo cáo Offline", savedTasks.first().title)
        assertFalse(savedTasks.first().isCompleted)

        repo.updateTaskDone(created.id, true)
        assertTrue(repo.observeTasks().first().first().isCompleted)

        repo.deleteTask(created.id)
        assertTrue(repo.observeTasks().first().isEmpty())
    }

    @Test
    fun offlineRepository_doesNotOverwriteExistingLocalTasksOnRefresh() = runBlocking {
        val taskDao = FakeTaskDao()
        val categoryDao = FakeCategoryDao()
        taskDao.upsertTask(
            TaskEntity(
                id = "1",
                title = "Tiêu đề người dùng đã sửa",
                categoryId = "study",
                time = "18:00",
                date = "Hôm nay",
                isSynced = false
            )
        )
        val repo = OfflineFirstTaskRepository(
            taskDao = taskDao,
            categoryDao = categoryDao,
            apiService = StubTaskApiService(
                shouldFail = false,
                remoteList = listOf(
                    TaskDto(id = 1, title = "Tiêu đề cũ trên server", category = "Học tập", time = "09:00", done = false),
                    TaskDto(id = 2, title = "Task mới từ server", category = "Cuộc sống", time = "10:00", done = false)
                )
            )
        )

        val refreshed = repo.getTasks(forceRefresh = true).getOrThrow()
        assertEquals(2, refreshed.size)
        assertEquals("Tiêu đề người dùng đã sửa", refreshed.first { it.id == "1" }.title)
        assertEquals("Task mới từ server", refreshed.first { it.id == "2" }.title)
    }

    @Test
    fun deadlineCalculator_computes15MinReminderAndDailySummaryDelay() {
        val ref = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val deadline = DeadlineCalculator.calculateDeadlineMillis("Hôm nay", "14:30", ref)
        assertNotNull(deadline)
        val reminder = DeadlineCalculator.calculateReminderTimeMillis(deadline)
        assertEquals(deadline!! - 15 * 60 * 1000L, reminder)
        assertNull(DeadlineCalculator.calculateDeadlineMillis("Hôm nay", "invalid", ref))

        val before21h = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(60 * 60 * 1000L, DeadlineCalculator.calculateNextDailySummaryDelayMillis(before21h))

        val after21h = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 21, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(23 * 60 * 60 * 1000L + 30 * 60 * 1000L, DeadlineCalculator.calculateNextDailySummaryDelayMillis(after21h))
    }

    @Test
    fun notificationRepository_persistsAndMarksRead() = runBlocking {
        val repo = FakeNotificationRepository()
        repo.addNotification(
            NotificationItem(
                id = "n1",
                type = NotificationType.UPCOMING_DEADLINE,
                title = "Sắp đến hạn",
                message = "Làm bài tập lúc 20:00.",
                timeText = "19:45",
                isUnread = true
            )
        )
        assertEquals(1, repo.unreadCountFlow.first())

        repo.markAsRead("n1")
        assertEquals(0, repo.unreadCountFlow.first())
    }
}

