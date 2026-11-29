package com.example.oopuithongquanlythuvien.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.oopuithongquanlythuvien.model.LibraryItem
import com.example.oopuithongquanlythuvien.model.Student
import com.example.oopuithongquanlythuvien.ui.theme.BorderGray
import com.example.oopuithongquanlythuvien.ui.theme.BurgundyCheck
import com.example.oopuithongquanlythuvien.ui.theme.ListContainerGray
import com.example.oopuithongquanlythuvien.ui.theme.PrimaryBlue

@Composable
fun ManageScreen(
    currentStudent: Student?,
    allStudents: List<Student>,
    availableBooks: List<LibraryItem>,
    onSelectStudent: (String) -> Unit,
    onBorrowBook: (String) -> Unit,
    onReturnBook: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showChangeStudentDialog by remember { mutableStateOf(false) }
    var showBorrowBookDialog by remember { mutableStateOf(false) }
    var selectedBookForDetail by remember { mutableStateOf<LibraryItem?>(null) }

    val borrowedBooks = currentStudent?.getBorrowedItems().orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hệ thống\nQuản lý Thư viện",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 26.sp,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Mục Sinh viên
        Text(
            text = "Sinh viên",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .border(1.dp, BorderGray, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = currentStudent?.name ?: "Chưa chọn sinh viên",
                    fontSize = 15.sp,
                    color = Color.Black
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = { showChangeStudentDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(44.dp)
            ) {
                Text(text = "Thay đổi", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Mục Danh sách sách
        Text(
            text = "Danh sách sách",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(ListContainerGray)
                .padding(14.dp)
        ) {
            if (borrowedBooks.isEmpty()) {
                Text(
                    text = "Bạn chưa mượn quyển sách nào.\nNhấn 'Thêm' để bắt đầu hành trình đọc sách!",
                    fontSize = 14.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(borrowedBooks, key = { it.id }) { book ->
                        BorrowedBookItem(
                            book = book,
                            onUncheck = { onReturnBook(book.id) },
                            onClickDetail = { selectedBookForDetail = book }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { showBorrowBookDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .width(160.dp)
                .height(46.dp)
        ) {
            Text(text = "Thêm", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }

    // Dialog đổi sinh viên
    if (showChangeStudentDialog) {
        AlertDialog(
            onDismissRequest = { showChangeStudentDialog = false },
            title = { Text("Chọn sinh viên", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allStudents, key = { it.id }) { student ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectStudent(student.id)
                                    showChangeStudentDialog = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (student.id == currentStudent?.id) {
                                    PrimaryBlue.copy(alpha = 0.12f)
                                } else {
                                    Color(0xFFF5F5F5)
                                }
                            )
                        ) {
                            Text(
                                text = student.getDisplayInfo(),
                                modifier = Modifier.padding(12.dp),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangeStudentDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }

    // Dialog mượn thêm sách
    if (showBorrowBookDialog) {
        AlertDialog(
            onDismissRequest = { showBorrowBookDialog = false },
            title = { Text("Chọn sách để mượn", fontWeight = FontWeight.Bold) },
            text = {
                if (availableBooks.isEmpty()) {
                    Text("Hiện không còn sách trống trong thư viện.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableBooks, key = { it.id }) { book ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onBorrowBook(book.id)
                                        showBorrowBookDialog = false
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(book.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text(
                                        text = "${book.getCategory()} • ${book.author}",
                                        fontSize = 13.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBorrowBookDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }

    // Dialog hiển thị thông tin sách (Đa hình: gọi getDetails())
    selectedBookForDetail?.let { book ->
        AlertDialog(
            onDismissRequest = { selectedBookForDetail = null },
            title = { Text("Thông tin sách", fontWeight = FontWeight.Bold) },
            text = { Text(text = book.getDetails(), fontSize = 14.sp, lineHeight = 22.sp) },
            confirmButton = {
                TextButton(onClick = { selectedBookForDetail = null }) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Composable
private fun BorrowedBookItem(
    book: LibraryItem,
    onUncheck: () -> Unit,
    onClickDetail: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickDetail),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BurgundyCheck)
                    .clickable(onClick = onUncheck),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.15f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.78f)
                        lineTo(size.width * 0.85f, size.height * 0.24f)
                    }
                    drawPath(
                        path = path,
                        color = Color.White,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = book.title,
                fontSize = 15.sp,
                color = Color.Black,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

