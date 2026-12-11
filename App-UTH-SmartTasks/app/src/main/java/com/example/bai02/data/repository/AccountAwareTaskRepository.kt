package com.example.bai02.data.repository

import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.HomeUiState
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import kotlinx.coroutines.flow.Flow

/**
 * Repository điều phối tự động theo trạng thái tài khoản:
 * - Guest (chưa đăng nhập hoặc Anonymous) -> [guestRepository] (lưu trên RAM).
 * - Tài khoản Google thật -> [authenticatedRepository] (Room theo `uid` + Cloud Firestore).
 */
class AccountAwareTaskRepository(
    private val isAuthenticatedUser: () -> Boolean,
    private val guestRepository: InMemoryGuestTaskRepository,
    private val authenticatedRepository: TaskRepository
) : TaskRepository {

    private val activeRepository: TaskRepository
        get() = if (isAuthenticatedUser()) authenticatedRepository else guestRepository

    override fun getInitialHomeUiState(): HomeUiState = activeRepository.getInitialHomeUiState()

    override fun observeTasks(): Flow<List<Task>> = activeRepository.observeTasks()

    override fun observeCategories(): Flow<List<TaskCategory>> = activeRepository.observeCategories()

    override suspend fun getTasks(
        status: Int?,
        delay: String?,
        forceRefresh: Boolean
    ): Result<List<Task>> = activeRepository.getTasks(status, delay, forceRefresh)

    override suspend fun getTaskDetail(id: String): Result<Task> = activeRepository.getTaskDetail(id)

    override suspend fun createTask(request: CreateTaskRequest): Result<Task> =
        activeRepository.createTask(request)

    override suspend fun updateTaskDone(id: String, isDone: Boolean): Result<Task> =
        activeRepository.updateTaskDone(id, isDone)

    override suspend fun updateTask(id: String, fields: Map<String, Any?>): Result<Task> =
        activeRepository.updateTask(id, fields)

    override suspend fun deleteTask(id: String): Result<Unit> =
        activeRepository.deleteTask(id)

    fun clearGuestSession() {
        guestRepository.clear()
    }
}

