package com.example.bai02

import com.example.bai02.data.local.dao.CategoryDao
import com.example.bai02.data.local.dao.TaskDao
import com.example.bai02.data.local.entity.CategoryEntity
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.DateTextFormatter
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.TaskDto
import com.example.bai02.data.network.TaskApiService
import com.example.bai02.data.repository.InMemoryGuestTaskRepository
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.example.bai02.data.repository.SessionAwareTaskRepository
import com.example.bai02.data.repository.TaskRemoteSyncDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.util.Calendar

private class InMemoryFakeTaskDao : TaskDao {
    private val items = MutableStateFlow<List<TaskEntity>>(emptyList())

    override fun observeAllTasks(): Flow<List<TaskEntity>> = items

    override fun observeTasksByOwner(ownerId: String): Flow<List<TaskEntity>> =
        items.map { list -> list.filter { it.ownerId == ownerId } }

    override fun observeTaskById(taskId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId } }

    override fun observeTaskByIdForOwner(taskId: String, ownerId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId && it.ownerId == ownerId } }

    override fun observeTasksByCategory(categoryId: String): Flow<List<TaskEntity>> =
        items.map { list -> list.filter { it.categoryId == categoryId } }

    override suspend fun getTasksByOwner(ownerId: String): List<TaskEntity> =
        items.value.filter { it.ownerId == ownerId }

    override suspend fun getPendingSyncTasks(ownerId: String): List<TaskEntity> =
        items.value.filter { it.ownerId == ownerId && !it.isSynced }

    override suspend fun markSoftDeleted(taskId: String, ownerId: String, updatedAt: Long) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == taskId && it.ownerId == ownerId }
        if (idx >= 0) {
            current[idx] = current[idx].copy(isDeleted = true, isSynced = false, updatedAt = updatedAt)
            items.value = current
        }
    }

    override suspend fun upsertTask(task: TaskEntity) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id && it.ownerId == task.ownerId }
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

private class InMemoryFakeCategoryDao : CategoryDao {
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

private class RecordingApiService(
    private val shouldFail: Boolean = false,
    private val mockTasks: List<TaskDto> = emptyList()
) : TaskApiService {
    var getTasksCalls = 0
        private set

    override suspend fun getTasks(status: Int?, delay: String?): List<TaskDto> {
        getTasksCalls++
        if (shouldFail) throw IOException("Offline")
        return mockTasks
    }

    override suspend fun getTaskDetail(id: String, delay: String?): TaskDto {
        throw IOException("Not used")
    }

    override suspend fun createTask(request: CreateTaskRequest): Response<ResponseBody> {
        throw IOException("Not used")
    }

    override suspend fun updateTask(id: String, body: Map<String, @JvmSuppressWildcards Any?>): TaskDto {
        throw IOException("Not used")
    }

    override suspend fun deleteTask(id: String): Response<Unit> {
        throw IOException("Not used")
    }
}

private class FakeFirestoreSyncDataSource : TaskRemoteSyncDataSource {
    val store = mutableMapOf<String, MutableList<Task>>()

    override suspend fun fetchTasks(ownerId: String): List<Task> =
        store[ownerId]?.toList().orEmpty()

    override suspend fun upsertTask(ownerId: String, task: Task) {
        val list = store.getOrPut(ownerId) { mutableListOf() }
        val idx = list.indexOfFirst { it.id == task.id }
        if (idx >= 0) list[idx] = task else list.add(0, task)
    }

    override suspend fun deleteTask(ownerId: String, taskId: String) {
        store[ownerId]?.removeAll { it.id == taskId }
    }
}

class AuthAndSessionSeparationUnitTest {

    @Test
    fun dateTextFormatter_formatsDynamicDateInVietnameseAndEnglish() {
        val fridayDec11 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 9, 0, 0)
        }
        assertEquals("Thứ Sáu, 11 tháng 12", DateTextFormatter.formatToday("vi", fridayDec11))
        assertEquals("Friday, Dec 11", DateTextFormatter.formatToday("en", fridayDec11))
    }

    @Test
    fun guestRepository_worksOfflineOnRamAndClearsOnLogout() = runBlocking {
        val guestRepo = InMemoryGuestTaskRepository(
            apiService = RecordingApiService(shouldFail = true)
        )

        val initial = guestRepo.getTasks()
        assertTrue(initial.isSuccess)
        assertTrue(initial.getOrThrow().isEmpty())

        val created = guestRepo.createTask(
            CreateTaskRequest(
                title = "Việc dùng thử Offline",
                des = "Chỉ lưu trên RAM",
                category = "Học tập",
                date = "Hôm nay",
                time = "10:00",
                priority = "medium",
                remind = false,
                done = false
            )
        ).getOrThrow()

        assertEquals(1, guestRepo.observeTasks().first().size)
        guestRepo.updateTaskDone(created.id, true)
        assertTrue(guestRepo.observeTasks().first().first().isCompleted)

        guestRepo.clear()
        assertTrue(guestRepo.observeTasks().first().isEmpty())
    }

    @Test
    fun guestRepository_seedsFromMockApiWhenOnline() = runBlocking {
        val mockApi = RecordingApiService(
            shouldFail = false,
            mockTasks = listOf(
                TaskDto(id = 101, title = "Sample Mock Task", category = "Học tập", time = "08:00", done = false)
            )
        )
        val guestRepo = InMemoryGuestTaskRepository(apiService = mockApi)

        val result = guestRepo.getTasks().getOrThrow()
        assertEquals(1, result.size)
        assertEquals("Sample Mock Task", result.first().title)
        assertEquals(1, mockApi.getTasksCalls)
    }

    @Test
    fun googleUserRepository_skipsMockApiAndIsolatesByOwnerId() = runBlocking {
        val mockApi = RecordingApiService(
            shouldFail = false,
            mockTasks = listOf(
                TaskDto(id = 999, title = "Mock Should Not Leak", category = "Học tập", time = "08:00", done = false)
            )
        )
        val firestore = FakeFirestoreSyncDataSource()
        var currentUid = "uid_user_a"

        val userRepo = OfflineFirstTaskRepository(
            taskDao = InMemoryFakeTaskDao(),
            categoryDao = InMemoryFakeCategoryDao(),
            apiService = mockApi,
            ownerIdProvider = { currentUid },
            firestoreSyncDataSource = firestore
        )

        // User A bắt đầu sạch và không gọi Mock API
        val userAInitial = userRepo.getTasks().getOrThrow()
        assertTrue(userAInitial.isEmpty())
        assertEquals(0, mockApi.getTasksCalls)

        userRepo.createTask(
            CreateTaskRequest(
                title = "Task của User A",
                des = "",
                category = "Học tập",
                date = "Hôm nay",
                time = "14:00",
                priority = "high",
                remind = false,
                done = false
            )
        )
        assertEquals(1, userRepo.observeTasks().first().size)
        assertEquals(1, firestore.store["uid_user_a"]?.size)

        // Đổi sang User B -> tách biệt hoàn toàn với User A
        currentUid = "uid_user_b"
        val userBInitial = userRepo.getTasks().getOrThrow()
        assertTrue(userBInitial.isEmpty())
        assertTrue(userRepo.observeTasks().first().isEmpty())
        assertFalse(firestore.store.containsKey("uid_user_b"))
    }

    @Test
    fun sessionAwareRepository_switchesCleanlyBetweenGuestAndGoogleUser() = runBlocking {
        val guestRepo = InMemoryGuestTaskRepository(
            apiService = RecordingApiService(
                shouldFail = false,
                mockTasks = listOf(
                    TaskDto(id = 1, title = "Guest Mock Task", category = "Học tập", time = "09:00", done = false)
                )
            )
        )
        val firestore = FakeFirestoreSyncDataSource()
        var isGoogle = false
        val userRepo = OfflineFirstTaskRepository(
            taskDao = InMemoryFakeTaskDao(),
            categoryDao = InMemoryFakeCategoryDao(),
            apiService = RecordingApiService(shouldFail = true),
            ownerIdProvider = { if (isGoogle) "google_uid_1" else "" },
            firestoreSyncDataSource = firestore
        )
        val sessionRepo = SessionAwareTaskRepository(
            guestRepository = guestRepo,
            userRepository = userRepo,
            isGoogleUserActive = { isGoogle }
        )

        // 1. Đang ở Guest -> thấy task Mock API
        assertEquals(1, sessionRepo.getTasks().getOrThrow().size)
        assertEquals("Guest Mock Task", sessionRepo.observeTasks().first().first().title)

        // 2. Đăng nhập Google -> chuyển sang luồng sạch của Google user
        isGoogle = true
        sessionRepo.refreshSession()
        assertTrue(sessionRepo.getTasks(forceRefresh = true).getOrThrow().isEmpty())
        assertTrue(sessionRepo.observeTasks().first().isEmpty())

        // 3. Đăng xuất -> xóa sạch RAM Guest
        isGoogle = false
        sessionRepo.clearGuestSession()
        assertTrue(sessionRepo.observeTasks().first().isEmpty())
    }
}

