package com.example.oopuithongquanlythuvien.model

// Trừu tượng & Đóng gói: Lớp cơ sở cho người dùng thư viện
abstract class Person(
    private val _id: String,
    private var _name: String
) {
    val id: String get() = _id
    val name: String get() = _name

    fun updateName(newName: String) {
        if (newName.isNotBlank()) {
            _name = newName.trim()
        }
    }

    // Đa hình: Lớp con tự định nghĩa vai trò và thông tin hiển thị
    abstract fun getRole(): String
    abstract fun getDisplayInfo(): String
}

