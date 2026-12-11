package com.example.bai02.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.bai02.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO thao tác dữ liệu bảng tasks.
 */
@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeTasksByOwner(ownerId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskById(taskId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :taskId AND ownerId = :ownerId LIMIT 1")
    fun observeTaskByIdForOwner(taskId: String, ownerId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId ORDER BY updatedAt DESC")
    fun observeTasksByCategory(categoryId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId")
    suspend fun getTasksByOwner(ownerId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId AND isSynced = 0")
    suspend fun getPendingSyncTasks(ownerId: String): List<TaskEntity>

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Upsert
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET isCompleted = :isCompleted, isSynced = 0, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskCompleted(
        taskId: String,
        isCompleted: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE tasks SET isDeleted = 1, isSynced = 0, updatedAt = :updatedAt WHERE id = :taskId AND ownerId = :ownerId")
    suspend fun markSoftDeleted(
        taskId: String,
        ownerId: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE id = :taskId AND ownerId = :ownerId")
    suspend fun deleteTaskByIdForOwner(taskId: String, ownerId: String)

    @Query("DELETE FROM tasks WHERE ownerId = :ownerId")
    suspend fun deleteTasksByOwner(ownerId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

