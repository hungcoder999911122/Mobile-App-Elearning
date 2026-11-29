package com.example.oopuithongquanlythuvien.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.oopuithongquanlythuvien.ui.theme.NavInactiveGray
import com.example.oopuithongquanlythuvien.ui.theme.PrimaryBlue

enum class LibraryTab(val label: String) {
    MANAGE("Quản lý"),
    BOOKS("DS Sách"),
    STUDENTS("Sinh viên")
}

@Composable
fun BottomNavBar(
    selectedTab: LibraryTab,
    onTabSelected: (LibraryTab) -> Unit
) {
    NavigationBar(containerColor = Color.White) {
        LibraryTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = { TabIcon(tab = tab) },
                label = { Text(text = tab.label, fontSize = 12.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryBlue,
                    selectedTextColor = PrimaryBlue,
                    unselectedIconColor = NavInactiveGray,
                    unselectedTextColor = NavInactiveGray,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun TabIcon(tab: LibraryTab) {
    val tint = LocalContentColor.current
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            LibraryTab.MANAGE -> {
                val roof = Path().apply {
                    moveTo(w * 0.12f, h * 0.48f)
                    lineTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.48f)
                    lineTo(w * 0.78f, h * 0.48f)
                    lineTo(w * 0.78f, h * 0.86f)
                    lineTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.22f, h * 0.48f)
                    close()
                }
                drawPath(path = roof, color = tint, style = stroke)
            }

            LibraryTab.BOOKS -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.2f, h * 0.12f),
                    size = Size(w * 0.6f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.34f, h * 0.36f), Offset(w * 0.66f, h * 0.36f), w * 0.08f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), w * 0.08f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.68f), Offset(w * 0.54f, h * 0.68f), w * 0.08f, StrokeCap.Round)
            }

            LibraryTab.STUDENTS -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.18f,
                    center = Offset(w * 0.5f, h * 0.32f),
                    style = stroke
                )
                val body = Path().apply {
                    moveTo(w * 0.2f, h * 0.86f)
                    quadraticTo(w * 0.5f, h * 0.56f, w * 0.8f, h * 0.86f)
                }
                drawPath(path = body, color = tint, style = stroke)
            }
        }
    }
}
