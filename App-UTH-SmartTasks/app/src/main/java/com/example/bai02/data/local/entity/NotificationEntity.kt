package com.example.bai02.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bảng lưu trữ lịch sử thông báo của ứng dụng.
 */
@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["ownerId"]),
        Index(value = ["eventKey"])
    ]
)
data class NotificationEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val message: String,
    val type: String,
    val timeText: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isUnread: Boolean = true,
    val relatedTaskId: String? = null,
    val ownerId: String = "",
    val eventKey: String? = null
)

