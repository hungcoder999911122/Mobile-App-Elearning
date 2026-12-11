package com.example.bai02

import com.example.bai02.data.local.dao.CategoryDao
import com.example.bai02.data.local.dao.TaskDao
import com.example.bai02.data.local.entity.CategoryEntity
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.Task
import com.example.bai02.data.repository.AccountAwareTaskRepository
import com.example.bai02.data.repository.InMemoryGuestTaskRepository
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.example.bai02.data.repository.TaskRemoteSyncDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private class AccountScopedFakeTaskDao : TaskDao {
    private val items = MutableStateFlow<List<TaskEntity>>(emptyList())

    override fun observeAllTasks(): Flow<List<TaskEntity>> =
        items.map { list -> list.filterNot { it.isDeleted } }

    override fun observeTasksByOwner(ownerId: String): Flow<List<TaskEntity>> =
        items.map { list -> list.filter { it.ownerId == ownerId && !it.isDeleted } }

    override fun observeTaskById(taskId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId && !it.isDeleted } }

    override fun observeTaskByIdForOwner(taskId: String, ownerId: String): Flow<TaskEntity?> =
        items.map { list -> list.firstOrNull { it.id == taskId && it.ownerId == ownerId && !it.isDeleted } }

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

private class AccountScopedFakeCategoryDao : CategoryDao {
    private val items = MutableStateFlow<List<CategoryEntity>>(emptyList())
    override fun observeAllCategories(): Flow<List<CategoryEntity>> = items
    override suspend fun getCategoryById(categoryId: String): CategoryEntity? = items.value.firstOrNull { it.id == categoryId }
    override suspend fun upsertCategory(category: CategoryEntity) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == category.id }
        if (idx >= 0) current[idx] = category else current.add(category)
        items.value = current
    }
    override suspend fun upsertCategories(categories: List<CategoryEntity>) { categories.forEach { upsertCategory(it) } }
    override suspend fun deleteCategoryById(categoryId: String) { items.value = items.value.filterNot { it.id == categoryId } }
}

private class FakeAccountScopedRemoteSync(
    var isOnline: Boolean = true
) : TaskRemoteSyncDataSource {
    val cloudStore = mutableMapOf<String, MutableMap<String, Task>>()

    override suspend fun fetchTasks(ownerId: String): List<Task> {
        if (!isOnline) throw IOException("No network")
        return cloudStore[ownerId]?.values?.toList().orEmpty()
    }

    override suspend fun upsertTask(ownerId: String, task: Task) {
        if (!isOnline) throw IOException("No network")
        cloudStore.getOrPut(ownerId) { mutableMapOf() }[task.id] = task
    }

    override suspend fun deleteTask(ownerId: String, taskId: String) {
        if (!isOnline) throw IOException("No network")
        cloudStore[ownerId]?.remove(taskId)
    }
}

class AccountScopedSyncUnitTest {

    @Test
    fun guestRepository_storesInRamAndClearsOnLogout() = runBlocking {
        val guestRepo = InMemoryGuestTaskRepository()

        val created = guestRepo.createTask(
            CreateTaskRequest(
                title = "Việc trải nghiệm Guest",
                category = "Học tập",
                date = "Hôm nay",
                time = "15:00",
                priority = "medium",
                remind = false
            )
        ).getOrThrow()

        assertEquals(1, guestRepo.observeTasks().first().size)
        guestRepo.updateTaskDone(created.id, true)
        assertTrue(guestRepo.observeTasks().first().first().isCompleted)

        guestRepo.clear()
        assertTrue(guestRepo.observeTasks().first().isEmpty())
    }

    @Test
    fun accountAwareRepository_isolatesGuestFromGoogleAndIsolatesUsersByUid() = runBlocking {
        val taskDao = AccountScopedFakeTaskDao()
        val categoryDao = AccountScopedFakeCategoryDao()
        val remoteSync = FakeAccountScopedRemoteSync(isOnline = true)

        var currentUid: String? = null

        val guestRepo = InMemoryGuestTaskRepository()
        val authRepo = OfflineFirstTaskRepository(
            taskDao = taskDao,
            categoryDao = categoryDao,
            ownerIdProvider = { currentUid ?: TaskEntity.DEFAULT_GUEST_OWNER_ID },
            firestoreSyncDataSource = remoteSync
        )
        val accountAwareRepo = AccountAwareTaskRepository(
            isAuthenticatedUser = { currentUid != null },
            guestRepository = guestRepo,
            authenticatedRepository = authRepo
        )

        // 1. Guest tạo task trên RAM
        accountAwareRepo.createTask(
            CreateTaskRequest("Task Guest", null, "Học tập", "Hôm nay", "10:00", "low", false)
        )
        assertEquals(1, accountAwareRepo.observeTasks().first().size)
        assertTrue(taskDao.observeAllTasks().first().isEmpty()) // Không ghi xuống Room

        // 2. Đăng nhập Google User A -> không thấy task của Guest
        currentUid = "uid_user_a"
        assertTrue(accountAwareRepo.observeTasks().first().isEmpty())
        accountAwareRepo.createTask(
            CreateTaskRequest("Task User A", null, "Học tập", "Hôm nay", "11:00", "high", true)
        )
        assertEquals(1, accountAwareRepo.observeTasks().first().size)
        assertEquals(1, remoteSync.cloudStore["uid_user_a"]?.size)

        // 3. Chuyển sang Google User B -> không thấy task của User A
        currentUid = "uid_user_b"
        assertTrue(accountAwareRepo.observeTasks().first().isEmpty())
    }

    @Test
    fun offlineCrudAndConflictResolution_pushesPendingAndAppliesLastWriteWins() = runBlocking {
        val taskDao = AccountScopedFakeTaskDao()
        val categoryDao = AccountScopedFakeCategoryDao()
        val remoteSync = FakeAccountScopedRemoteSync(isOnline = false)

        val repo = OfflineFirstTaskRepository(
            taskDao = taskDao,
            categoryDao = categoryDao,
            ownerIdProvider = { "uid_1" },
            firestoreSyncDataSource = remoteSync
        )

        // Tạo task khi offline -> lưu Room với isSynced = false
        val created = repo.createTask(
            CreateTaskRequest("Offline Task", null, "Cuộc sống", "Hôm nay", "18:00", "medium", false)
        ).getOrThrow()
        assertFalse(taskDao.getTasksByOwner("uid_1").first().isSynced)

        // Có mạng trở lại -> syncWithRemote đẩy task lên Cloud
        remoteSync.isOnline = true
        repo.syncWithRemote("uid_1")
        assertTrue(taskDao.getTasksByOwner("uid_1").first().isSynced)
        assertEquals("Offline Task", remoteSync.cloudStore["uid_1"]?.get(created.id)?.title)

        // Cloud có bản mới hơn -> syncWithRemote kéo về Room
        val cloudNewer = remoteSync.cloudStore["uid_1"]!!.getValue(created.id).copy(
            title = "Updated From Cloud"
        )
        remoteSync.cloudStore["uid_1"]!![created.id] = cloudNewer
        repo.syncWithRemote("uid_1")
        assertEquals("Updated From Cloud", repo.observeTasks().first().first().title)

        // Xóa khi có mạng -> xóa trên cả Room và Cloud
        repo.deleteTask(created.id)
        assertTrue(repo.observeTasks().first().isEmpty())
        assertTrue(remoteSync.cloudStore["uid_1"]?.get(created.id) == null)
    }
}

