package com.example.bai02.data.local.mapper

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bai02.data.local.entity.CategoryEntity
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory

/**
 * Chuyển đổi qua lại giữa Room Entity và Domain Model.
 */

fun TaskEntity.toDomain(category: TaskCategory? = null): Task {
    val resolvedCategory = category
        ?: TaskCategory.getDefaultCategories().firstOrNull { it.id == categoryId }
        ?: TaskCategory.HOC_TAP

    return Task(
        id = id,
        title = title,
        category = resolvedCategory,
        time = time,
        date = date,
        isUrgent = isUrgent,
        isCompleted = isCompleted,
        note = description,
        priorityText = priority,
        remindText = remindText,
        reminderOffsetMinutes = reminderOffsetMinutes,
        subtasks = subtasks
    )
}

fun Task.toEntity(
    deadlineMillis: Long? = null,
    reminderTimeMillis: Long? = null,
    isSynced: Boolean = false,
    updatedAt: Long = System.currentTimeMillis(),
    ownerId: String = TaskEntity.DEFAULT_GUEST_OWNER_ID,
    isDeleted: Boolean = false
): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = note,
    categoryId = category.id,
    time = time,
    date = date,
    deadlineMillis = deadlineMillis,
    priority = priorityText,
    isUrgent = isUrgent,
    isCompleted = isCompleted,
    remindText = remindText,
    reminderOffsetMinutes = reminderOffsetMinutes,
    reminderTimeMillis = reminderTimeMillis,
    subtasks = subtasks,
    isSynced = isSynced,
    updatedAt = updatedAt,
    ownerId = ownerId,
    isDeleted = isDeleted
)

fun CategoryEntity.toDomain(): TaskCategory = TaskCategory(
    id = id,
    name = name,
    icon = resolveCategoryIcon(iconKey),
    iconColor = parseHexColor(iconColorHex, Color(0xFF2F69FE)),
    iconBgColor = parseHexColor(iconBgColorHex, Color(0xFFEBF1FF)),
    tagBgColor = parseHexColor(tagBgColorHex, Color(0xFFEDF2FE)),
    tagTextColor = parseHexColor(tagTextColorHex, Color(0xFF2F69FE))
)

fun TaskCategory.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    iconKey = resolveIconKey(this),
    iconColorHex = iconColor.toHexString(),
    iconBgColorHex = iconBgColor.toHexString(),
    tagBgColorHex = tagBgColor.toHexString(),
    tagTextColorHex = tagTextColor.toHexString()
)

fun NotificationEntity.toDomain(): NotificationItem {
    val parsedType = NotificationType.entries.firstOrNull { it.name == type }
        ?: NotificationType.REMINDER
    return NotificationItem(
        id = id,
        type = parsedType,
        title = title,
        message = message,
        timeText = timeText,
        isUnread = isUnread,
        relatedTaskId = relatedTaskId,
        createdAt = createdAt,
        ownerId = ownerId,
        eventKey = eventKey
    )
}

fun NotificationItem.toEntity(createdAt: Long = this.createdAt): NotificationEntity =
    NotificationEntity(
        id = id,
        title = title,
        message = message,
        type = type.name,
        timeText = timeText,
        createdAt = createdAt,
        isUnread = isUnread,
        relatedTaskId = relatedTaskId,
        ownerId = ownerId,
        eventKey = eventKey
    )

private fun resolveCategoryIcon(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "school" -> Icons.Default.School
    "home" -> Icons.Outlined.Home
    else -> Icons.Outlined.Folder
}

private fun resolveIconKey(category: TaskCategory): String = when (category.id) {
    TaskCategory.HOC_TAP.id -> "school"
    TaskCategory.CUOC_SONG.id -> "home"
    else -> "folder"
}

internal fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

internal fun Color.toHexString(): String =
    String.format("#%08X", toArgb())

