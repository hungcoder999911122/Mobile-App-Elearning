package com.example.oopuithongquanlythuvien.model

// Trừu tượng & Đóng gói: Lớp cha cho mọi tài liệu trong thư viện
abstract class LibraryItem(
    private val _id: String,
    private var _title: String,
    private var _author: String
) : Borrowable {

    private var _isBorrowed: Boolean = false

    val id: String get() = _id
    val title: String get() = _title
    val author: String get() = _author

    override fun isAvailable(): Boolean = !_isBorrowed

    override fun borrow(): Boolean {
        if (_isBorrowed) return false
        _isBorrowed = true
        return true
    }

    override fun returnItem(): Boolean {
        if (!_isBorrowed) return false
        _isBorrowed = false
        return true
    }

    // Phương thức trừu tượng để lớp con ghi đè (Đa hình)
    abstract fun getCategory(): String
    abstract fun getDetails(): String
}

