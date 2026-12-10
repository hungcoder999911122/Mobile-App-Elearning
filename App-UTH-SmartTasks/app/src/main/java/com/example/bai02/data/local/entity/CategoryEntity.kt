package com.example.bai02.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Bảng lưu trữ danh mục công việc (không lưu trực tiếp ImageVector/Color của Compose).
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val iconKey: String,
    val iconColorHex: String,
    val iconBgColorHex: String,
    val tagBgColorHex: String,
    val tagTextColorHex: String
)

