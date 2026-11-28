package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.components.ComponentCard

/** Màn hình danh sách các UI Components theo nhóm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentsListScreen(
    onNavigate: (String) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "UI Components List",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF2196F3)
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Nhóm 1: Display
            item {
                Text("Display", color = Color.Gray, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            item {
                ComponentCard(
                    title = "Text",
                    subtitle = "Displays text",
                    onClick = { onNavigate("detail_screen") }
                )
            }
            item {
                ComponentCard(
                    title = "Image",
                    subtitle = "Displays an image",
                    onClick = { onNavigate("image_detail") }
                )
            }

            // Nhóm 2: Input
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Input", color = Color.Gray, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            item {
                ComponentCard(
                    title = "TextField",
                    subtitle = "Input field for text",
                    onClick = { onNavigate("textfield_detail") }
                )
            }
            item {
                ComponentCard(
                    title = "PasswordField",
                    subtitle = "Input field for passwords",
                    onClick = { onNavigate("password_field_detail") }
                )
            }

            // Nhóm 3: Layout
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Layout", color = Color.Gray, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            item {
                ComponentCard(
                    title = "Column",
                    subtitle = "Arranges elements vertically",
                    onClick = { onNavigate("column_layout_detail") }
                )
            }
            item {
                ComponentCard(
                    title = "Row",
                    subtitle = "Arranges elements horizontally",
                    onClick = { onNavigate("row_layout_detail") }
                )
            }

            // Thẻ hồng cuối danh sách (Tự tìm hiểu -> Button)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                ComponentCard(
                    title = "Button",
                    subtitle = "Tự tìm hiểu: Nút bấm và các biến thể Material 3",
                    containerColor = Color(0xFFF9B8B8),
                    onClick = { onNavigate("button_detail") }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

