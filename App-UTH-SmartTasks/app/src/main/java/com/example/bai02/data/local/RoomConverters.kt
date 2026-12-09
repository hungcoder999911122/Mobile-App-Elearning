package com.example.bai02.data.local

import androidx.room.TypeConverter
import com.example.bai02.data.model.Subtask
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Chuyển đổi kiểu dữ liệu phức tạp (List<Subtask>) sang JSON String để lưu trong Room.
 */
class RoomConverters {

    private val gson = Gson()
    private val subtaskListType = object : TypeToken<List<Subtask>>() {}.type

    @TypeConverter
    fun fromSubtaskList(subtasks: List<Subtask>?): String {
        return gson.toJson(subtasks ?: emptyList<Subtask>())
    }

    @TypeConverter
    fun toSubtaskList(json: String?): List<Subtask> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            gson.fromJson<List<Subtask>>(json, subtaskListType) ?: emptyList()
        } catch (_: Exception) {
            // Tránh crash nếu dữ liệu JSON cũ bị hỏng
            emptyList()
        }
    }
}

