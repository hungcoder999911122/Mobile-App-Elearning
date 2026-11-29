package com.example.oopuithongquanlythuvien

import com.example.oopuithongquanlythuvien.manager.LibraryManager
import com.example.oopuithongquanlythuvien.model.Book
import com.example.oopuithongquanlythuvien.model.LibraryItem
import com.example.oopuithongquanlythuvien.model.ReferenceBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryOopTest {

    @Test
    fun testPolymorphismAndInheritance() {
        val items: List<LibraryItem> = listOf(
            Book("B1", "Sách A", "Tác giả A", 120),
            ReferenceBook("B2", "Sách B", "Tác giả B", "OOP")
        )

        assertEquals("Sách thường", items[0].getCategory())
        assertTrue(items[0].getDetails().contains("Số trang: 120"))

        assertEquals("Sách tham khảo", items[1].getCategory())
        assertTrue(items[1].getDetails().contains("Môn học: OOP"))
    }

    @Test
    fun testEncapsulationAndBorrowReturnFlow() {
        val manager = LibraryManager()
        val initialStudent = manager.getCurrentStudent()!!
        assertEquals("Nguyen Van A", initialStudent.name)
        assertEquals(2, initialStudent.getBorrowedItems().size)

        // Mượn sách đang có sẵn (B04)
        assertTrue(manager.borrowBookForCurrentStudent("B04"))
        assertEquals(3, manager.getCurrentStudent()!!.getBorrowedItems().size)

        // Không thể mượn lại sách đã có người mượn
        assertFalse(manager.borrowBookForCurrentStudent("B04"))

        // Trả sách B04
        assertTrue(manager.returnBookForCurrentStudent("B04"))
        assertEquals(2, manager.getCurrentStudent()!!.getBorrowedItems().size)
    }

    @Test
    fun testSwitchStudentAndAddEntities() {
        val manager = LibraryManager()
        assertTrue(manager.selectStudent("SV03"))
        assertEquals("Nguyen Van C", manager.getCurrentStudent()?.name)
        assertTrue(manager.getCurrentStudent()!!.getBorrowedItems().isEmpty())

        val newBook = manager.addBook("Sách mới", "Tác giả mới", isReference = true, extra = "Android")
        assertTrue(newBook != null)
        assertTrue(manager.borrowBookForCurrentStudent(newBook!!.id))
        assertEquals(1, manager.getCurrentStudent()!!.getBorrowedItems().size)
    }
}

