package com.example.bai02.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.bai02.data.model.Subtask

/**
 * Bảng lưu trữ công việc (SQLite/Room).
 */
@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["ownerId"])
    ]
)
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String? = null,
    val categoryId: String,
    val time: String,
    val date: String? = null,
    val deadlineMillis: Long? = null,
    val priority: String = "Ưu tiên vừa",
    val isUrgent: Boolean = false,
    val isCompleted: Boolean = false,
    val remindText: String = "Trước 15 phút",
    val reminderOffsetMinutes: Int = 15,
    val reminderTimeMillis: Long? = null,
    val subtasks: List<Subtask> = emptyList(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val ownerId: String = DEFAULT_GUEST_OWNER_ID,
    val isDeleted: Boolean = false
) {
    companion object {
        const val DEFAULT_GUEST_OWNER_ID = "guest"
    }
}

