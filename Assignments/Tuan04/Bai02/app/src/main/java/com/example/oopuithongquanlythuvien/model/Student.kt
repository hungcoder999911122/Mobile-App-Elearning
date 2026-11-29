package com.example.oopuithongquanlythuvien.model

// Kế thừa Person & Đóng gói danh sách sách đang mượn
class Student(
    id: String,
    name: String,
    private val _className: String = "CNTT"
) : Person(id, name) {

    private val _borrowedItems = mutableListOf<LibraryItem>()

    val className: String get() = _className

    // Trả về bản sao chỉ đọc để bảo vệ dữ liệu nội bộ
    fun getBorrowedItems(): List<LibraryItem> = _borrowedItems.toList()

    fun borrowItem(item: LibraryItem): Boolean {
        if (_borrowedItems.any { it.id == item.id }) return false
        if (item.borrow()) {
            _borrowedItems.add(item)
            return true
        }
        return false
    }

    fun returnItem(item: LibraryItem): Boolean {
        val removed = _borrowedItems.removeAll { it.id == item.id }
        if (removed) {
            item.returnItem()
        }
        return removed
    }

    override fun getRole(): String = "Sinh viên"

    override fun getDisplayInfo(): String =
        "$name (MSSV: $id - Lớp: $_className) • Đang mượn: ${_borrowedItems.size} quyển"
}

