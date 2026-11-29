package com.example.oopuithongquanlythuvien.model

// Kế thừa LibraryItem: Sách đọc thông thường
class Book(
    id: String,
    title: String,
    author: String,
    private val _pages: Int
) : LibraryItem(id, title, author) {

    val pages: Int get() = _pages

    // Đa hình: Ghi đè cách hiển thị loại và chi tiết sách
    override fun getCategory(): String = "Sách thường"

    override fun getDetails(): String {
        val status = if (isAvailable()) "Còn sẵn" else "Đang được mượn"
        return "Mã: $id\nTên: $title\nLoại: ${getCategory()}\nTác giả: $author\nSố trang: $_pages\nTrạng thái: $status"
    }
}

// Kế thừa LibraryItem: Sách tham khảo / Giáo trình
class ReferenceBook(
    id: String,
    title: String,
    author: String,
    private val _subject: String
) : LibraryItem(id, title, author) {

    val subject: String get() = _subject

    // Đa hình: Trả về thông tin đặc thù theo môn học
    override fun getCategory(): String = "Sách tham khảo"

    override fun getDetails(): String {
        val status = if (isAvailable()) "Còn sẵn" else "Đang được mượn"
        return "Mã: $id\nTên: $title\nLoại: ${getCategory()}\nTác giả: $author\nMôn học: $_subject\nTrạng thái: $status"
    }
}

