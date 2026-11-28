package com.example.myapplication.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.screens.ButtonDetailScreen
import com.example.myapplication.ui.screens.ColumnLayoutScreen
import com.example.myapplication.ui.screens.ComponentsListScreen
import com.example.myapplication.ui.screens.ImageDetailScreen
import com.example.myapplication.ui.screens.PasswordFieldScreen
import com.example.myapplication.ui.screens.RowLayoutScreen
import com.example.myapplication.ui.screens.TextDetailScreen
import com.example.myapplication.ui.screens.TextFieldScreen
import com.example.myapplication.ui.screens.WelcomeScreen

/** Điều hướng chính giữa các màn hình trong ứng dụng. */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "welcome_screen"
    ) {
        composable("welcome_screen") {
            WelcomeScreen(
                onNavigateToList = { navController.navigate("list_screen") }
            )
        }
        composable("list_screen") {
            ComponentsListScreen(
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("detail_screen") {
            TextDetailScreen(onBackClick = { navController.popBackStack() })
        }
        composable("image_detail") {
            ImageDetailScreen(onBackClick = { navController.popBackStack() })
        }
        composable("textfield_detail") {
            TextFieldScreen(onBackClick = { navController.popBackStack() })
        }
        composable("password_field_detail") {
            PasswordFieldScreen(onBackClick = { navController.popBackStack() })
        }
        composable("column_layout_detail") {
            ColumnLayoutScreen(onBackClick = { navController.popBackStack() })
        }
        composable("row_layout_detail") {
            RowLayoutScreen(onBackClick = { navController.popBackStack() })
        }
        composable("button_detail") {
            ButtonDetailScreen(onBackClick = { navController.popBackStack() })
        }
    }
}

