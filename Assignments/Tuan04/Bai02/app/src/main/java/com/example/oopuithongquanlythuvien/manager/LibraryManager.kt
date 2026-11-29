package com.example.oopuithongquanlythuvien.manager

import com.example.oopuithongquanlythuvien.model.Book
import com.example.oopuithongquanlythuvien.model.LibraryItem
import com.example.oopuithongquanlythuvien.model.ReferenceBook
import com.example.oopuithongquanlythuvien.model.Student

// Đóng gói toàn bộ dữ liệu và nghiệp vụ quản lý thư viện
class LibraryManager {
    private val _books = mutableListOf<LibraryItem>()
    private val _students = mutableListOf<Student>()
    private var _currentStudentId: String = ""

    init {
        seedInitialData()
    }

    private fun seedInitialData() {
        val book1 = Book("B01", "Sách 01", "Nguyễn Nhật Ánh", 220)
        val book2 = ReferenceBook("B02", "Sách 02", "Trần Văn Bình", "Lập trình hướng đối tượng")
        val book3 = Book("B03", "Sách 03", "Tô Hoài", 180)
        val book4 = ReferenceBook("B04", "Sách 04", "Lê Minh Hoàng", "Cấu trúc dữ liệu & Giải thuật")

        _books.addAll(listOf(book1, book2, book3, book4))

        val svA = Student("SV01", "Nguyen Van A", "CNTT01").apply {
            borrowItem(book1)
            borrowItem(book2)
        }
        val svB = Student("SV02", "Nguyen Van B", "CNTT02").apply {
            borrowItem(book3)
        }
        val svC = Student("SV03", "Nguyen Van C", "CNTT03")

        _students.addAll(listOf(svA, svB, svC))
        _currentStudentId = svA.id
    }

    fun getAllBooks(): List<LibraryItem> = _books.toList()

    fun getAvailableBooks(): List<LibraryItem> = _books.filter { it.isAvailable() }

    fun getAllStudents(): List<Student> = _students.toList()

    fun getCurrentStudent(): Student? = _students.find { it.id == _currentStudentId }

    fun selectStudent(studentId: String): Boolean {
        val exists = _students.any { it.id == studentId }
        if (exists) _currentStudentId = studentId
        return exists
    }

    fun borrowBookForCurrentStudent(bookId: String): Boolean {
        val student = getCurrentStudent() ?: return false
        val book = _books.find { it.id == bookId } ?: return false
        return student.borrowItem(book)
    }

    fun returnBookForCurrentStudent(bookId: String): Boolean {
        val student = getCurrentStudent() ?: return false
        val book = _books.find { it.id == bookId } ?: return false
        return student.returnItem(book)
    }

    fun addBook(title: String, author: String, isReference: Boolean, extra: String): LibraryItem? {
        if (title.isBlank() || author.isBlank()) return null
        val nextNumber = _books.size + 1
        val id = "B" + nextNumber.toString().padStart(2, '0')
        val item: LibraryItem = if (isReference) {
            ReferenceBook(id, title.trim(), author.trim(), extra.ifBlank { "Đại cương" })
        } else {
            Book(id, title.trim(), author.trim(), extra.toIntOrNull() ?: 150)
        }
        _books.add(item)
        return item
    }

    fun addStudent(name: String, className: String): Student? {
        if (name.isBlank()) return null
        val nextNumber = _students.size + 1
        val id = "SV" + nextNumber.toString().padStart(2, '0')
        val student = Student(id, name.trim(), className.ifBlank { "CNTT" })
        _students.add(student)
        return student
    }
}

