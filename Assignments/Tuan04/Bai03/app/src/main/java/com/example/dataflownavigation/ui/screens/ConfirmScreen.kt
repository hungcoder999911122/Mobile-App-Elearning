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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import com.example.dataflownavigation.ui.components.SmartTasksBlue
import com.example.dataflownavigation.ui.components.SmartTasksInputField
import com.example.dataflownavigation.ui.components.SmartTasksPrimaryButton
import com.example.dataflownavigation.ui.components.SmartTasksTopBar
import com.example.dataflownavigation.ui.components.UthSmartTasksHeader

@Composable
fun ConfirmScreen(
    email: String,
    otp: String,
    password: String,
    onBackClick: () -> Unit,
    onSubmitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }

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
            title = "Confirm",
            subtitle = "We are here to help you!"
        )

        Spacer(modifier = Modifier.height(28.dp))

        SmartTasksInputField(
            value = email,
            onValueChange = {},
            placeholder = "Email",
            leadingIcon = Icons.Default.Person,
            readOnly = true
        )

        Spacer(modifier = Modifier.height(14.dp))

        SmartTasksInputField(
            value = otp,
            onValueChange = {},
            placeholder = "OTP",
            leadingIcon = Icons.Default.Email,
            readOnly = true
        )

        Spacer(modifier = Modifier.height(14.dp))

        SmartTasksInputField(
            value = password,
            onValueChange = {},
            placeholder = "Password",
            leadingIcon = Icons.Default.Lock,
            readOnly = true,
            visualTransformation = if (showPassword) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingContent = {
                TextButton(onClick = { showPassword = !showPassword }) {
                    Text(
                        text = if (showPassword) "Hide" else "Show",
                        color = SmartTasksBlue,
                        fontSize = 12.sp
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(26.dp))

        SmartTasksPrimaryButton(
            text = "Submit",
            onClick = onSubmitClick
        )
    }
}

