package com.example.dataflownavigation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dataflownavigation.ui.components.ErrorMessageText
import com.example.dataflownavigation.ui.components.SmartTasksBlue
import com.example.dataflownavigation.ui.components.SmartTasksInputField
import com.example.dataflownavigation.ui.components.SmartTasksPrimaryButton
import com.example.dataflownavigation.ui.components.SmartTasksTopBar
import com.example.dataflownavigation.ui.components.UthSmartTasksHeader
import com.example.dataflownavigation.validation.AuthInputValidator

@Composable
fun ResetPasswordScreen(
    onBackClick: () -> Unit,
    onNextClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirmPassword by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SmartTasksTopBar(
            showBackButton = true,
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(24.dp))

        UthSmartTasksHeader(
            title = "Create new password",
            subtitle = "Your new password must be different from previously used password"
        )

        Spacer(modifier = Modifier.height(28.dp))

        SmartTasksInputField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            placeholder = "Password",
            leadingIcon = Icons.Default.Lock,
            visualTransformation = if (showPassword) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingContent = {
                PasswordVisibilityToggle(
                    visible = showPassword,
                    onToggle = { showPassword = !showPassword }
                )
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        SmartTasksInputField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                errorMessage = null
            },
            placeholder = "Confirm Password",
            leadingIcon = Icons.Default.Lock,
            visualTransformation = if (showConfirmPassword) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingContent = {
                PasswordVisibilityToggle(
                    visible = showConfirmPassword,
                    onToggle = { showConfirmPassword = !showConfirmPassword }
                )
            }
        )

        ErrorMessageText(message = errorMessage)

        Spacer(modifier = Modifier.height(26.dp))

        SmartTasksPrimaryButton(
            text = "Next",
            onClick = {
                val validationError =
                    AuthInputValidator.validatePasswords(password, confirmPassword)
                if (validationError != null) {
                    errorMessage = validationError
                } else {
                    onNextClick(password)
                }
            }
        )
    }
}

@Composable
private fun PasswordVisibilityToggle(
    visible: Boolean,
    onToggle: () -> Unit
) {
    TextButton(onClick = onToggle) {
        Text(
            text = if (visible) "Hide" else "Show",
            color = SmartTasksBlue,
            fontSize = 12.sp
        )
    }
}

