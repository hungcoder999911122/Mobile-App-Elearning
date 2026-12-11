package com.example.bai02.data.repository

import com.example.bai02.data.local.dao.CategoryDao
import com.example.bai02.data.local.dao.TaskDao
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.local.mapper.toDomain
import com.example.bai02.data.local.mapper.toEntity
import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.DateTextFormatter
import com.example.bai02.data.model.HomeUiState
import com.example.bai02.data.model.Subtask
import com.example.bai02.data.model.SubtaskDto
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.model.toDomainTask
import com.example.bai02.data.network.RetrofitClient
import com.example.bai02.data.network.TaskApiService
import com.example.bai02.worker.DeadlineCalculator
import com.google.android.gms.tasks.Task as GmsTask
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import retrofit2.HttpException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Interface Repository (OOP - Tính trừu tượng Abstraction & Dependency Inversion trong SOLID).
 * Định nghĩa hợp đồng cung cấp dữ liệu cho toàn bộ ứng dụng.
 */
interface TaskRepository {
    fun getInitialHomeUiState(): HomeUiState

    fun observeTasks(): Flow<List<Task>> = emptyFlow()

    fun observeCategories(): Flow<List<TaskCategory>> = emptyFlow()

    /**
     * Lấy danh sách công việc (bất đồng bộ qua mạng).
     */
    suspend fun getTasks(
        status: Int? = null,
        delay: String? = null,
        forceRefresh: Boolean = false
    ): Result<List<Task>>

    /**
     * Lấy thông tin chi tiết một công việc theo ID.
     */
    suspend fun getTaskDetail(id: String): Result<Task>

    /**
     * Tạo công việc mới (POST /mock/teach/tasks)
     */
    suspend fun createTask(request: CreateTaskRequest): Result<Task>

    /**
     * Cập nhật trạng thái hoàn thành (done) của công việc (PATCH /mock/teach/tasks/{id})
     */
    suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task>

    /**
     * Cập nhật các trường thông tin của công việc (PATCH /mock/teach/tasks/{id})
     */
    suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task>

    /**
     * Xóa công việc theo ID (DELETE /mock/teach/tasks/{id})
     */
    suspend fun deleteTask(id: String): Result<Unit>
}

/**
 * Abstraction đồng bộ dữ liệu công việc lên Cloud theo từng user (uid).
 */
interface TaskRemoteSyncDataSource {
    suspend fun fetchTasks(ownerId: String): List<Task>
    suspend fun upsertTask(ownerId: String, task: Task)
    suspend fun deleteTask(ownerId: String, taskId: String)
}

/**
 * Đồng bộ công việc người dùng thật với Cloud Firestore theo đường dẫn users/{uid}/tasks/{taskId}.
 */
class FirestoreSyncDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : TaskRemoteSyncDataSource {

    private fun tasksCollection(ownerId: String) =
        firestore.collection("users").document(ownerId).collection("tasks")

    override suspend fun fetchTasks(ownerId: String): List<Task> {
        val snapshot = tasksCollection(ownerId).get().awaitResult()
        val categoriesById = TaskCategory.getDefaultCategories().associateBy { it.id }
        return snapshot.documents.mapNotNull { doc ->
            val title = doc.getString("title") ?: return@mapNotNull null
            val categoryId = doc.getString("categoryId") ?: TaskCategory.HOC_TAP.id
            val category = categoriesById[categoryId] ?: TaskCategory.HOC_TAP
            val rawSubtasks = doc.get("subtasks") as? List<*>
            val subtasks = rawSubtasks.orEmpty().mapIndexedNotNull { index, item ->
                val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
                Subtask(
                    id = map["id"]?.toString() ?: index.toString(),
                    title = map["title"]?.toString() ?: "",
                    isCompleted = map["isCompleted"] as? Boolean ?: false
                )
            }
            Task(
                id = doc.getString("id") ?: doc.id,
                title = title,
                category = category,
                time = doc.getString("time") ?: "09:00",
                date = doc.getString("date"),
                isUrgent = doc.getBoolean("isUrgent") ?: false,
                isCompleted = doc.getBoolean("isCompleted") ?: false,
                note = doc.getString("note"),
                priorityText = doc.getString("priorityText") ?: "Ưu tiên vừa",
                remindText = doc.getString("remindText") ?: "Trước 15 phút",
                subtasks = subtasks
            )
        }
    }

    override suspend fun upsertTask(ownerId: String, task: Task) {
        val payload = hashMapOf(
            "id" to task.id,
            "title" to task.title,
            "categoryId" to task.category.id,
            "time" to task.time,
            "date" to task.date,
            "isUrgent" to task.isUrgent,
            "isCompleted" to task.isCompleted,
            "note" to task.note,
            "priorityText" to task.priorityText,
            "remindText" to task.remindText,
            "subtasks" to task.subtasks.map { sub ->
                mapOf(
                    "id" to sub.id,
                    "title" to sub.title,
                    "isCompleted" to sub.isCompleted
                )
            },
            "updatedAt" to System.currentTimeMillis()
        )
        tasksCollection(ownerId).document(task.id).set(payload).awaitResult()
    }

    override suspend fun deleteTask(ownerId: String, taskId: String) {
        tasksCollection(ownerId).document(taskId).delete().awaitResult()
    }

    private suspend fun <T> GmsTask<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}

/**
 * Offline-First Repository sử dụng Room (TaskDao, CategoryDao) làm nguồn dữ liệu chính (Single Source of Truth).
 * - Với Google User (ownerId khác rỗng): lọc dữ liệu Room theo ownerId, đồng bộ với Cloud Firestore, bỏ qua Mock API tĩnh.
 * - Với môi trường test mặc định (ownerId rỗng và không có Firestore): giữ tương thích Mock API cho unit test cũ.
 */
class OfflineFirstTaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao,
    private val apiService: TaskApiService = RetrofitClient.taskApiService,
    private val ownerIdProvider: () -> String = { "" },
    private val firestoreSyncDataSource: TaskRemoteSyncDataSource? = null
) : TaskRepository {

    private fun currentOwnerId(): String = ownerIdProvider().trim()

    private fun observeOwnerEntities(ownerId: String): Flow<List<TaskEntity>> =
        if (ownerId.isNotEmpty()) {
            taskDao.observeTasksByOwner(ownerId)
        } else {
            taskDao.observeAllTasks()
        }

    override fun getInitialHomeUiState(): HomeUiState {
        return HomeUiState(
            user = UserProfile(),
            dateText = DateTextFormatter.formatToday(),
            hasUnreadNotifications = false,
            categories = TaskCategory.getDefaultCategories(),
            tasks = emptyList()
        )
    }

    override fun observeCategories(): Flow<List<TaskCategory>> =
        categoryDao.observeAllCategories().map { entities ->
            if (entities.isEmpty()) {
                TaskCategory.getDefaultCategories()
            } else {
                entities.map { it.toDomain() }
            }
        }

    override fun observeTasks(): Flow<List<Task>> {
        val ownerId = currentOwnerId()
        return combine(
            observeOwnerEntities(ownerId),
            observeCategories()
        ) { taskEntities, categories ->
            val categoryMap = categories.associateBy { it.id }
            taskEntities.map { entity ->
                entity.toDomain(category = categoryMap[entity.categoryId])
            }
        }
    }

    private suspend fun ensureDefaultCategoriesSeeded() {
        val current = categoryDao.observeAllCategories().first()
        if (current.isEmpty()) {
            categoryDao.upsertCategories(TaskCategory.getDefaultCategories().map { it.toEntity() })
        }
    }

    override suspend fun getTasks(
        status: Int?,
        delay: String?,
        forceRefresh: Boolean
    ): Result<List<Task>> {
        ensureDefaultCategoriesSeeded()
        val ownerId = currentOwnerId()
        val localEntities = observeOwnerEntities(ownerId).first()

        // Luồng Google User (ownerId != "") -> dùng Room + Firestore, tuyệt đối bỏ qua Mock API tĩnh
        if (ownerId.isNotEmpty()) {
            val remoteSync = firestoreSyncDataSource
            if (remoteSync != null) {
                try {
                    val unsynced = localEntities.filter { !it.isSynced }
                    for (entity in unsynced) {
                        remoteSync.upsertTask(ownerId, entity.toDomain())
                        taskDao.upsertTask(entity.copy(isSynced = true))
                    }

                    if (localEntities.isEmpty() || forceRefresh) {
                        val remoteTasks = remoteSync.fetchTasks(ownerId)
                        val refreshedLocal = observeOwnerEntities(ownerId).first()
                        val existingIds = refreshedLocal.map { it.id }.toSet()
                        val newOnly = remoteTasks
                            .filter { it.id !in existingIds }
                            .map { task ->
                                val deadline = DeadlineCalculator.calculateDeadlineMillis(task.date, task.time)
                                task.toEntity(
                                    ownerId = ownerId,
                                    deadlineMillis = deadline,
                                    reminderTimeMillis = DeadlineCalculator.calculateReminderTimeMillis(deadline),
                                    isSynced = true
                                )
                            }
                        if (newOnly.isNotEmpty()) {
                            taskDao.upsertTasks(newOnly)
                        }
                    }
                } catch (_: Exception) {
                    // Offline: vẫn trả về dữ liệu Room của đúng ownerId
                }
            }
            return Result.success(observeTasks().first())
        }

        if (localEntities.isNotEmpty() && !forceRefresh && status == null) {
            return Result.success(observeTasks().first())
        }

        if (remoteSync != null) {
            return try {
                syncWithRemote(ownerId)
                Result.success(observeTasks().first())
            } catch (e: Exception) {
                onScheduleBackgroundSync()
                if (localEntities.isNotEmpty()) {
                    Result.success(observeTasks().first())
                } else {
                    Result.failure(e)
                }
            }
        }

        return try {
            val dtoList = apiService.getTasks(status = status, delay = delay)
            val remoteTasks = dtoList.map { it.toDomainTask() }

            if (localEntities.isEmpty()) {
                val seeded = remoteTasks.map { task ->
                    val deadline = DeadlineCalculator.calculateDeadlineMillis(task.date, task.time)
                    task.toEntity(
                        ownerId = ownerId,
                        deadlineMillis = deadline,
                        reminderTimeMillis = DeadlineCalculator.calculateReminderTimeMillis(deadline),
                        isSynced = true,
                        ownerId = ownerId
                    )
                }
                taskDao.upsertTasks(seeded)
            } else {
                val existingIds = localEntities.map { it.id }.toSet()
                val newOnly = remoteTasks
                    .filter { it.id !in existingIds }
                    .map { task ->
                        val deadline = DeadlineCalculator.calculateDeadlineMillis(task.date, task.time)
                        task.toEntity(
                            ownerId = ownerId,
                            deadlineMillis = deadline,
                            reminderTimeMillis = DeadlineCalculator.calculateReminderTimeMillis(deadline),
                            isSynced = true,
                            ownerId = ownerId
                        )
                    }
                if (newOnly.isNotEmpty()) {
                    taskDao.upsertTasks(newOnly)
                }
            }

            Result.success(observeTasks().first())
        } catch (e: Exception) {
            if (localEntities.isNotEmpty()) {
                Result.success(observeTasks().first())
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Đồng bộ 2 chiều cho [ownerId]: đẩy các bản ghi `isSynced = false` lên Firestore
     * và kéo dữ liệu mới nhất từ Firestore về Room theo nguyên tắc Last-Write-Wins (`updatedAt`).
     */
    suspend fun syncWithRemote(ownerId: String = ownerIdProvider()) {
        val syncSource = remoteSync ?: return

        // 1. Đẩy toàn bộ thay đổi chưa đồng bộ (tạo/sửa/xóa mềm) lên Cloud
        val pending = taskDao.getPendingSyncTasks(ownerId)
        for (entity in pending) {
            syncSource.pushTask(ownerId, entity)
            taskDao.upsertTask(entity.copy(isSynced = true))
        }

        // 2. Kéo dữ liệu từ Cloud và hòa giải xung đột theo updatedAt (Last-Write-Wins)
        val remoteEntities = syncSource.pullTasks(ownerId)
        val localById = taskDao.getTasksByOwner(ownerId).associateBy { it.id }

        val toUpsert = mutableListOf<TaskEntity>()
        for (remote in remoteEntities) {
            val local = localById[remote.id]
            if (local == null) {
                if (!remote.isDeleted) {
                    toUpsert.add(remote.copy(ownerId = ownerId, isSynced = true))
                }
            } else if (remote.updatedAt > local.updatedAt) {
                toUpsert.add(remote.copy(ownerId = ownerId, isSynced = true))
            }
        }

        if (toUpsert.isNotEmpty()) {
            taskDao.upsertTasks(toUpsert)
        }
    }

    override suspend fun getTaskDetail(id: String): Result<Task> {
        val ownerId = currentOwnerId()
        return try {
            val localEntity = if (ownerId.isNotEmpty()) {
                taskDao.observeTaskByIdForOwner(id, ownerId).first()
            } else {
                taskDao.observeTaskById(id).first()
            }
            if (localEntity != null) {
                val cat = categoryDao.getCategoryById(localEntity.categoryId)?.toDomain()
                return Result.success(localEntity.toDomain(category = cat))
            }

            if (ownerId.isNotEmpty()) {
                return Result.failure(NoSuchElementException("Không tìm thấy công việc với ID: $id"))
            }

            val dto = apiService.getTaskDetail(id)
            val fromDto = dto.toDomainTask()
            val deadline = DeadlineCalculator.calculateDeadlineMillis(fromDto.date, fromDto.time)
            taskDao.upsertTask(
                fromDto.toEntity(
                    ownerId = ownerId,
                    deadlineMillis = deadline,
                    reminderTimeMillis = DeadlineCalculator.calculateReminderTimeMillis(deadline),
                    isSynced = true,
                    ownerId = ownerId
                )
            )
            Result.success(fromDto)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createTask(request: CreateTaskRequest): Result<Task> {
        val ownerId = currentOwnerId()
        return try {
            ensureDefaultCategoriesSeeded()
            val existingTasks = observeOwnerEntities(ownerId).first()
            val maxNumericId = existingTasks.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0
            var candidate = maxNumericId + 1
            val existingIds = existingTasks.map { it.id }.toSet()
            while (candidate.toString() in existingIds) {
                candidate++
            }
            val nextId = candidate.toString()

            val createdTask = request.toDomainTask(id = nextId)
            val deadlineMillis = DeadlineCalculator.calculateDeadlineMillis(createdTask.date, createdTask.time)
            val reminderTimeMillis = if (request.remind) {
                DeadlineCalculator.calculateReminderTimeMillis(deadlineMillis)
            } else {
                null
            }

            val entity = createdTask.toEntity(
                ownerId = ownerId,
                deadlineMillis = deadlineMillis,
                reminderTimeMillis = reminderTimeMillis,
                isSynced = false,
                ownerId = ownerId,
                isDeleted = false
            )
            taskDao.upsertTask(entity)

            // 2. Đồng bộ lên Firestore (Google user) hoặc API (test mode) nếu có mạng
            try {
                if (ownerId.isNotEmpty()) {
                    firestoreSyncDataSource?.let { remote ->
                        remote.upsertTask(ownerId, createdTask)
                        taskDao.upsertTask(entity.copy(isSynced = true))
                    }
                } else {
                    val response = apiService.createTask(request)
                    if (response.isSuccessful) {
                        taskDao.upsertTask(entity.copy(isSynced = true))
                    }
                }
            } catch (_: Exception) {
                onScheduleBackgroundSync()
            }

            Result.success(createdTask)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task> {
        return updateTask(id, mapOf("done" to isDone))
    }

    override suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task> {
        val ownerId = currentOwnerId()
        return try {
            val currentEntity = if (ownerId.isNotEmpty()) {
                taskDao.observeTaskByIdForOwner(id, ownerId).first()
            } else {
                taskDao.observeTaskById(id).first()
            } ?: return Result.failure(Exception("Không tìm thấy công việc với ID: $id"))

            var task = currentEntity.toDomain()
            if (fields.containsKey("done")) {
                task = task.copy(isCompleted = fields["done"] as? Boolean ?: task.isCompleted)
            }
            if (fields.containsKey("title")) {
                task = task.copy(title = fields["title"] as? String ?: task.title)
            }
            if (fields.containsKey("note")) {
                task = task.copy(note = fields["note"] as? String)
            }
            if (fields.containsKey("subtasks")) {
                @Suppress("UNCHECKED_CAST")
                val subDtoList = fields["subtasks"] as? List<SubtaskDto>
                if (subDtoList != null) {
                    task = task.copy(subtasks = subDtoList.mapIndexed { idx, s ->
                        Subtask(
                            id = s.id?.toString() ?: idx.toString(),
                            title = s.title ?: "",
                            isCompleted = s.done == true
                        )
                    })
                }
            }

            val updatedEntity = task.toEntity(
                ownerId = currentEntity.ownerId,
                deadlineMillis = currentEntity.deadlineMillis,
                reminderTimeMillis = currentEntity.reminderTimeMillis,
                isSynced = false,
                updatedAt = System.currentTimeMillis(),
                ownerId = ownerId,
                isDeleted = false
            )
            taskDao.upsertTask(updatedEntity)

            try {
                if (ownerId.isNotEmpty()) {
                    firestoreSyncDataSource?.let { remote ->
                        remote.upsertTask(ownerId, task)
                        taskDao.upsertTask(updatedEntity.copy(isSynced = true))
                    }
                } else {
                    apiService.updateTask(id, fields)
                    taskDao.upsertTask(updatedEntity.copy(isSynced = true))
                }
            } catch (_: Exception) {
                onScheduleBackgroundSync()
            }

            Result.success(task)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteTask(id: String): Result<Unit> {
        val ownerId = currentOwnerId()
        return try {
            if (ownerId.isNotEmpty()) {
                taskDao.deleteTaskByIdForOwner(id, ownerId)
                try {
                    firestoreSyncDataSource?.deleteTask(ownerId, id)
                } catch (_: Exception) {
                    // Đã xóa ở Room
                }
            } else {
                taskDao.deleteTaskById(id)
                try {
                    apiService.deleteTask(id)
                } catch (_: Exception) {
                    // Đã xóa ở Room
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Repository điều phối tự động giữa luồng Khách (RAM + Mock API) và Google User (Room theo uid + Firestore).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionAwareTaskRepository(
    private val guestRepository: InMemoryGuestTaskRepository,
    private val userRepository: OfflineFirstTaskRepository,
    private val isGoogleUserActive: () -> Boolean
) : TaskRepository {

    private val sessionVersion = MutableStateFlow(0)

    private fun activeRepo(): TaskRepository =
        if (isGoogleUserActive()) userRepository else guestRepository

    fun refreshSession() {
        sessionVersion.value += 1
    }

    fun clearGuestSession() {
        guestRepository.clear()
        refreshSession()
    }

    override fun getInitialHomeUiState(): HomeUiState = activeRepo().getInitialHomeUiState()

    override fun observeTasks(): Flow<List<Task>> =
        sessionVersion.flatMapLatest { activeRepo().observeTasks() }

    override fun observeCategories(): Flow<List<TaskCategory>> =
        sessionVersion.flatMapLatest { activeRepo().observeCategories() }

    override suspend fun getTasks(
        status: Int?,
        delay: String?,
        forceRefresh: Boolean
    ): Result<List<Task>> = activeRepo().getTasks(status, delay, forceRefresh)

    override suspend fun getTaskDetail(id: String): Result<Task> =
        activeRepo().getTaskDetail(id)

    override suspend fun createTask(request: CreateTaskRequest): Result<Task> =
        activeRepo().createTask(request)

    override suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task> =
        activeRepo().updateTaskDone(id, isDone)

    override suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task> =
        activeRepo().updateTask(id, fields)

    override suspend fun deleteTask(id: String): Result<Unit> =
        activeRepo().deleteTask(id)
}

/**
 * 1. Triển khai kết nối API thực tế qua mạng (Retrofit)
 * Áp dụng mô hình Repository Pattern kết hợp In-Memory Cache (Single Source of Truth).
 * Vừa gọi mạng thật (GET, PATCH, DELETE) vừa duy trì trạng thái dữ liệu nhất quán,
 * khắc phục hạn chế máy chủ Mock không lưu trữ database thật.
 */
class NetworkTaskRepository(
    private val apiService: TaskApiService = RetrofitClient.taskApiService
) : TaskRepository {

    companion object {
        // Bộ nhớ đệm danh sách công việc dùng chung giữa các màn hình trong ứng dụng
        private val cachedTasks = mutableListOf<Task>()
        private var isInitialized = false

        fun clearCache() {
            cachedTasks.clear()
            isInitialized = false
        }
    }

    override fun getInitialHomeUiState(): HomeUiState {
        return HomeUiState(
            user = UserProfile(),
            dateText = DateTextFormatter.formatToday(),
            hasUnreadNotifications = true,
            categories = TaskCategory.getDefaultCategories(),
            tasks = cachedTasks.toList()
        )
    }

    override suspend fun getTasks(
        status: Int?,
        delay: String?,
        forceRefresh: Boolean
    ): Result<List<Task>> {
        return try {
            // Nếu chưa khởi tạo, có yêu cầu status/delay cụ thể hoặc cần làm mới thì gọi mạng tải về
            if (!isInitialized || status != null || forceRefresh) {
                val dtoList = apiService.getTasks(status = status, delay = delay)
                val domainTasks = dtoList.map { it.toDomainTask() }
                cachedTasks.clear()
                cachedTasks.addAll(domainTasks)
                isInitialized = true
            }
            Result.success(cachedTasks.toList())
        } catch (e: Exception) {
            // Nếu mất mạng nhưng trong cache đã có dữ liệu trước đó, vẫn trả về cache
            if (cachedTasks.isNotEmpty()) {
                Result.success(cachedTasks.toList())
            } else {
                Result.failure(e)
            }
        }
    }

    override suspend fun getTaskDetail(id: String): Result<Task> {
        return try {
            // 1. Gửi request GET /mock/teach/tasks/{id} thật lên server
            val dto = try {
                apiService.getTaskDetail(id)
            } catch (e: Exception) {
                null
            }

            // 2. Tra cứu trong cache để giữ trạng thái mới nhất do người dùng thay đổi
            val cached = cachedTasks.find { it.id == id }

            val task = if (cached != null) {
                if (dto != null) {
                    val fromDto = dto.toDomainTask()
                    cached.copy(
                        note = if (!cached.note.isNullOrBlank()) cached.note else fromDto.note,
                        subtasks = if (cached.subtasks.isNotEmpty()) cached.subtasks else fromDto.subtasks
                    )
                } else {
                    cached
                }
            } else if (dto != null) {
                val fromDto = dto.toDomainTask()
                cachedTasks.add(fromDto)
                fromDto
            } else {
                throw Exception("Không tìm thấy công việc với ID: $id")
            }

            Result.success(task)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createTask(request: CreateTaskRequest): Result<Task> {
        return try {
            // 1. Gửi request POST thật lên server
            val response = apiService.createTask(request)
            if (!response.isSuccessful) {
                return Result.failure(HttpException(response))
            }

            // 2. Vì server Mock không lưu DB thật và có thể trả về dữ liệu tĩnh/trùng ID,
            // ta tạo Task từ chính dữ liệu người dùng nhập với ID duy nhất và lưu vào cache.
            val nextId = generateUniqueTaskId()
            val createdTask = request.toDomainTask(id = nextId)
            cachedTasks.add(0, createdTask)
            Result.success(createdTask)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun generateUniqueTaskId(): String {
        val maxNumericId = cachedTasks.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0
        var candidate = maxNumericId + 1
        while (cachedTasks.any { it.id == candidate.toString() }) {
            candidate++
        }
        return candidate.toString()
    }

    override suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task> {
        return updateTask(id, mapOf("done" to isDone))
    }

    override suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task> {
        return try {
            // 1. GỬI REQUEST HTTP PATCH THẬT LÊN SERVER
            try {
                apiService.updateTask(id, fields)
            } catch (e: Exception) {
                // Log lỗi mạng nếu có nhưng tiếp tục đồng bộ cache
            }

            // 2. CẬP NHẬT CHÍNH XÁC VÀO LOCAL CACHE
            val index = cachedTasks.indexOfFirst { it.id == id }
            if (index != -1) {
                var task = cachedTasks[index]
                if (fields.containsKey("done")) {
                    task = task.copy(isCompleted = fields["done"] as? Boolean ?: task.isCompleted)
                }
                if (fields.containsKey("title")) {
                    task = task.copy(title = fields["title"] as? String ?: task.title)
                }
                if (fields.containsKey("note")) {
                    task = task.copy(note = fields["note"] as? String)
                }
                if (fields.containsKey("subtasks")) {
                    @Suppress("UNCHECKED_CAST")
                    val subDtoList = fields["subtasks"] as? List<SubtaskDto>
                    if (subDtoList != null) {
                        task = task.copy(subtasks = subDtoList.mapIndexed { idx, s ->
                            Subtask(
                                id = s.id?.toString() ?: idx.toString(),
                                title = s.title ?: "",
                                isCompleted = s.done == true
                            )
                        })
                    }
                }
                cachedTasks[index] = task
                Result.success(task)
            } else {
                Result.failure(Exception("Không tìm thấy công việc trong cache với ID: $id"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteTask(id: String): Result<Unit> {
        return try {
            // 1. GỬI REQUEST HTTP DELETE THẬT LÊN SERVER
            try {
                apiService.deleteTask(id)
            } catch (e: Exception) {
                // Tiếp tục xóa ở cache
            }

            // 2. XÓA KHỎI CACHE ĐỂ ĐỒNG BỘ TOÀN BỘ ỨNG DỤNG
            cachedTasks.removeAll { it.id == id }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * 2. Triển khai giả lập (Fake/Mock) dùng khi cần test giao diện độc lập không cần mạng
 */
class FakeTaskRepository : TaskRepository {

    private val fakeTasks = mutableListOf(
        Task(
            id = "1",
            title = "Ôn chương 3 – Cấu trúc dữ liệu",
            category = TaskCategory.HOC_TAP,
            time = "14:00",
            date = "Hôm nay",
            isCompleted = false,
            note = "Tập trung phần cây nhị phân và bảng băm.",
            priorityText = "Ưu tiên vừa",
            remindText = "Trước 15 phút",
            subtasks = listOf(
                Subtask("101", "Đọc lại slide bài giảng", isCompleted = true),
                Subtask("102", "Làm 10 bài tập cuối chương", isCompleted = false)
            )
        ),
        Task(
            id = "2",
            title = "Đi chợ mua đồ cho tuần",
            category = TaskCategory.CUOC_SONG,
            time = "17:30",
            date = "Hôm nay",
            isCompleted = false,
            note = "Mua rau củ, trái cây và gia vị.",
            subtasks = listOf(
                Subtask("201", "Mua thịt và trứng", isCompleted = false),
                Subtask("202", "Mua sữa tươi", isCompleted = true)
            )
        ),
        Task("3", "Gọi điện về nhà", TaskCategory.CUOC_SONG, "21:00", date = "Ngày mai", isCompleted = false),
        Task("4", "Họp nhóm đồ án", TaskCategory.HOC_TAP, "20:00", date = "Tuần này", isUrgent = true, isCompleted = false),
        Task("5", "Tập thể dục 30 phút", TaskCategory.CUOC_SONG, "06:30", date = "Hôm nay", isCompleted = true),
        Task("6", "Nộp bài tập Lập trình di động", TaskCategory.HOC_TAP, "09:00", date = "Hôm nay", isCompleted = true)
    )

    override fun getInitialHomeUiState(): HomeUiState {
        return HomeUiState(
            user = UserProfile(
                fullName = "UTH",
                greetingName = "UTH!",
                customInitials = "MA"
            ),
            dateText = DateTextFormatter.formatToday(),
            hasUnreadNotifications = true,
            categories = listOf(TaskCategory.HOC_TAP, TaskCategory.CUOC_SONG),
            tasks = fakeTasks.toList()
        )
    }

    override suspend fun getTasks(
        status: Int?,
        delay: String?,
        forceRefresh: Boolean
    ): Result<List<Task>> {
        return Result.success(fakeTasks.toList())
    }

    override suspend fun getTaskDetail(id: String): Result<Task> {
        val task = fakeTasks.find { it.id == id }
        return if (task != null) {
            Result.success(task)
        } else {
            Result.failure(Exception("Không tìm thấy công việc với ID: $id"))
        }
    }

    override suspend fun createTask(request: CreateTaskRequest): Result<Task> {
        val nextId = ((fakeTasks.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString()
        val newTask = request.toDomainTask(id = nextId)
        fakeTasks.add(0, newTask)
        return Result.success(newTask)
    }

    override suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task> {
        val index = fakeTasks.indexOfFirst { it.id == id }
        return if (index != -1) {
            val updated = fakeTasks[index].copy(isCompleted = isDone)
            fakeTasks[index] = updated
            Result.success(updated)
        } else {
            Result.failure(Exception("Không tìm thấy công việc với ID: $id"))
        }
    }

    override suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task> {
        val index = fakeTasks.indexOfFirst { it.id == id }
        return if (index != -1) {
            var task = fakeTasks[index]
            if (fields.containsKey("done")) {
                task = task.copy(isCompleted = fields["done"] as? Boolean ?: task.isCompleted)
            }
            if (fields.containsKey("title")) {
                task = task.copy(title = fields["title"] as? String ?: task.title)
            }
            if (fields.containsKey("note")) {
                task = task.copy(note = fields["note"] as? String)
            }
            fakeTasks[index] = task
            Result.success(task)
        } else {
            Result.failure(Exception("Không tìm thấy công việc với ID: $id"))
        }
    }

    override suspend fun deleteTask(id: String): Result<Unit> {
        val removed = fakeTasks.removeAll { it.id == id }
        return if (removed) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("Không tìm thấy công việc để xóa với ID: $id"))
        }
    }
}

