package com.example.bai02.data.repository

import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.HomeUiState
import com.example.bai02.data.model.Subtask
import com.example.bai02.data.model.SubtaskDto
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.model.toDomainTask
import com.example.bai02.data.network.RetrofitClient
import com.example.bai02.data.network.TaskApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Repository trên RAM dành riêng cho chế độ Khách (Dùng thử).
 * - Khi có mạng: nạp dữ liệu mẫu ban đầu từ Mock API vào RAM để trải nghiệm nhanh.
 * - Khi tắt mạng: vẫn cho phép dùng hoàn toàn trên RAM (tạo/sửa/xóa/tích hoàn thành).
 * - Không ghi vào Room hay Cloud Firestore; toàn bộ dữ liệu bị xóa khi đăng xuất hoặc tắt app.
 */
class InMemoryGuestTaskRepository(
    private val apiService: TaskApiService = RetrofitClient.taskApiService
) : TaskRepository {

    private val tasksFlow = MutableStateFlow<List<Task>>(emptyList())
    private val categoriesFlow = MutableStateFlow(TaskCategory.getDefaultCategories())

    @Volatile
    private var hasAttemptedRemoteSeed: Boolean = false

    fun clear() {
        tasksFlow.value = emptyList()
        hasAttemptedRemoteSeed = false
    }

    override fun getInitialHomeUiState(): HomeUiState {
        return HomeUiState(
            user = UserProfile(),
            hasUnreadNotifications = false,
            categories = categoriesFlow.value,
            tasks = tasksFlow.value
        )
    }

    override fun observeTasks(): Flow<List<Task>> = tasksFlow.asStateFlow()

    override fun observeCategories(): Flow<List<TaskCategory>> = flowOf(categoriesFlow.value)

    override suspend fun getTasks(
        status: Int?,
        delay: String?,
        forceRefresh: Boolean
    ): Result<List<Task>> {
        if (!hasAttemptedRemoteSeed || forceRefresh) {
            hasAttemptedRemoteSeed = true
            try {
                val remoteTasks = apiService.getTasks(status = status, delay = delay)
                    .map { it.toDomainTask() }
                if (tasksFlow.value.isEmpty() || forceRefresh) {
                    tasksFlow.value = remoteTasks
                }
            } catch (_: Exception) {
                // Offline hoặc lỗi mạng: vẫn giữ danh sách hiện có trên RAM để Guest trải nghiệm bình thường
            }
        }
        return Result.success(tasksFlow.value)
    }

    override suspend fun getTaskDetail(id: String): Result<Task> {
        val local = tasksFlow.value.firstOrNull { it.id == id }
        return if (local != null) {
            Result.success(local)
        } else {
            Result.failure(NoSuchElementException("Không tìm thấy công việc với ID: $id"))
        }
    }

    override suspend fun createTask(request: CreateTaskRequest): Result<Task> {
        val nextId = UUID.randomUUID().toString()
        val created = request.toDomainTask(id = nextId)
        tasksFlow.update { current -> listOf(created) + current }
        return Result.success(created)
    }

    override suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task> {
        return updateTask(id, mapOf("done" to isDone))
    }

    override suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task> {
        val existing = tasksFlow.value.firstOrNull { it.id == id }
            ?: return Result.failure(NoSuchElementException("Không tìm thấy công việc với ID: $id"))

        var updated = existing
        if (fields.containsKey("done")) {
            updated = updated.copy(isCompleted = fields["done"] as? Boolean ?: updated.isCompleted)
        }
        if (fields.containsKey("title")) {
            updated = updated.copy(title = fields["title"] as? String ?: updated.title)
        }
        if (fields.containsKey("note")) {
            updated = updated.copy(note = fields["note"] as? String)
        }
        if (fields.containsKey("subtasks")) {
            @Suppress("UNCHECKED_CAST")
            val subDtoList = fields["subtasks"] as? List<SubtaskDto>
            if (subDtoList != null) {
                updated = updated.copy(
                    subtasks = subDtoList.mapIndexed { idx, s ->
                        Subtask(
                            id = s.id?.toString() ?: idx.toString(),
                            title = s.title ?: "",
                            isCompleted = s.done == true
                        )
                    }
                )
            }
        }

        tasksFlow.update { list -> list.map { if (it.id == id) updated else it } }
        return Result.success(updated)
    }

    override suspend fun deleteTask(id: String): Result<Unit> {
        tasksFlow.update { list -> list.filterNot { it.id == id } }
        return Result.success(Unit)
    }
}

