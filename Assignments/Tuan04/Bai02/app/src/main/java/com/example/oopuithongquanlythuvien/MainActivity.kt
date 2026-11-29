package com.example.oopuithongquanlythuvien

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.oopuithongquanlythuvien.manager.LibraryManager
import com.example.oopuithongquanlythuvien.ui.components.BottomNavBar
import com.example.oopuithongquanlythuvien.ui.components.LibraryTab
import com.example.oopuithongquanlythuvien.ui.screens.BookListScreen
import com.example.oopuithongquanlythuvien.ui.screens.ManageScreen
import com.example.oopuithongquanlythuvien.ui.screens.StudentListScreen
import com.example.oopuithongquanlythuvien.ui.theme.OOPUIThongQuanLyThuVienTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OOPUIThongQuanLyThuVienTheme(dynamicColor = false) {
                LibraryApp()
            }
        }
    }
}

@Composable
fun LibraryApp() {
    val manager = remember { LibraryManager() }
    var selectedTab by remember { mutableStateOf(LibraryTab.MANAGE) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Đọc dữ liệu mới nhất mỗi khi refreshTrigger thay đổi
    val currentStudent = remember(refreshTrigger) { manager.getCurrentStudent() }
    val allStudents = remember(refreshTrigger) { manager.getAllStudents() }
    val allBooks = remember(refreshTrigger) { manager.getAllBooks() }
    val availableBooks = remember(refreshTrigger) { manager.getAvailableBooks() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = {
            BottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        when (selectedTab) {
            LibraryTab.MANAGE -> ManageScreen(
                currentStudent = currentStudent,
                allStudents = allStudents,
                availableBooks = availableBooks,
                onSelectStudent = { studentId ->
                    manager.selectStudent(studentId)
                    refreshTrigger++
                },
                onBorrowBook = { bookId ->
                    manager.borrowBookForCurrentStudent(bookId)
                    refreshTrigger++
                },
                onReturnBook = { bookId ->
                    manager.returnBookForCurrentStudent(bookId)
                    refreshTrigger++
                },
                modifier = Modifier.padding(innerPadding)
            )

            LibraryTab.BOOKS -> BookListScreen(
                books = allBooks,
                onAddBook = { title, author, isRef, extra ->
                    manager.addBook(title, author, isRef, extra)
                    refreshTrigger++
                },
                modifier = Modifier.padding(innerPadding)
            )

            LibraryTab.STUDENTS -> StudentListScreen(
                students = allStudents,
                currentStudentId = currentStudent?.id,
                onSelectAndOpenManage = { studentId ->
                    manager.selectStudent(studentId)
                    selectedTab = LibraryTab.MANAGE
                    refreshTrigger++
                },
                onAddStudent = { name, className ->
                    manager.addStudent(name, className)
                    refreshTrigger++
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
