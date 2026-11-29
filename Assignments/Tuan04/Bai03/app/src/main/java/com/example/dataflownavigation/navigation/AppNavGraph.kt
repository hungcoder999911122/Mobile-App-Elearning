package com.example.dataflownavigation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.dataflownavigation.ui.screens.ConfirmScreen
import com.example.dataflownavigation.ui.screens.ForgetPasswordScreen
import com.example.dataflownavigation.ui.screens.ResetPasswordScreen
import com.example.dataflownavigation.ui.screens.VerifyCodeScreen

@Composable
fun AppNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.FORGET_PASSWORD,
        modifier = modifier
    ) {
        composable(route = Routes.FORGET_PASSWORD) { backStackEntry ->
            val savedStateHandle = backStackEntry.savedStateHandle
            val returnedEmail by savedStateHandle
                .getStateFlow<String?>(ResultKeys.EMAIL, null)
                .collectAsState()
            val returnedOtp by savedStateHandle
                .getStateFlow<String?>(ResultKeys.OTP, null)
                .collectAsState()
            val returnedPassword by savedStateHandle
                .getStateFlow<String?>(ResultKeys.PASSWORD, null)
                .collectAsState()

            ForgetPasswordScreen(
                returnedEmail = returnedEmail,
                returnedOtp = returnedOtp,
                returnedPassword = returnedPassword,
                onNextClick = { email ->
                    navController.navigate(Routes.verifyCode(email))
                }
            )
        }

        composable(
            route = Routes.VERIFY_CODE,
            arguments = listOf(navArgument(Routes.ARG_EMAIL) { type = NavType.StringType })
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString(Routes.ARG_EMAIL).orEmpty()

            VerifyCodeScreen(
                email = email,
                onBackClick = { navController.popBackStack() },
                onNextClick = { otp ->
                    navController.navigate(Routes.resetPassword(email, otp))
                }
            )
        }

        composable(
            route = Routes.RESET_PASSWORD,
            arguments = listOf(
                navArgument(Routes.ARG_EMAIL) { type = NavType.StringType },
                navArgument(Routes.ARG_OTP) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString(Routes.ARG_EMAIL).orEmpty()
            val otp = backStackEntry.arguments?.getString(Routes.ARG_OTP).orEmpty()

            ResetPasswordScreen(
                onBackClick = { navController.popBackStack() },
                onNextClick = { password ->
                    navController.navigate(Routes.confirm(email, otp, password))
                }
            )
        }

        composable(
            route = Routes.CONFIRM,
            arguments = listOf(
                navArgument(Routes.ARG_EMAIL) { type = NavType.StringType },
                navArgument(Routes.ARG_OTP) { type = NavType.StringType },
                navArgument(Routes.ARG_PASSWORD) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString(Routes.ARG_EMAIL).orEmpty()
            val otp = backStackEntry.arguments?.getString(Routes.ARG_OTP).orEmpty()
            val password = backStackEntry.arguments?.getString(Routes.ARG_PASSWORD).orEmpty()

            ConfirmScreen(
                email = email,
                otp = otp,
                password = password,
                onBackClick = { navController.popBackStack() },
                onSubmitClick = {
                    val rootEntry = navController.getBackStackEntry(Routes.FORGET_PASSWORD)
                    rootEntry.savedStateHandle[ResultKeys.EMAIL] = email
                    rootEntry.savedStateHandle[ResultKeys.OTP] = otp
                    rootEntry.savedStateHandle[ResultKeys.PASSWORD] = password
                    navController.popBackStack(Routes.FORGET_PASSWORD, inclusive = false)
                }
            )
        }
    }
}

