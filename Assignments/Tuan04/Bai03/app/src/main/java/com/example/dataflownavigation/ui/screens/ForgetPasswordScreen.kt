package com.example.dataflownavigation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dataflownavigation.ui.components.ErrorMessageText
import com.example.dataflownavigation.ui.components.ResultCardBackground
import com.example.dataflownavigation.ui.components.SmartTasksInputField
import com.example.dataflownavigation.ui.components.SmartTasksPrimaryButton
import com.example.dataflownavigation.ui.components.SmartTasksTopBar
import com.example.dataflownavigation.ui.components.UthSmartTasksHeader
import com.example.dataflownavigation.validation.AuthInputValidator

@Composable
fun ForgetPasswordScreen(
    returnedEmail: String?,
    returnedOtp: String?,
    returnedPassword: String?,
    onNextClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var email by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SmartTasksTopBar(showBackButton = false)

        Spacer(modifier = Modifier.height(24.dp))

        UthSmartTasksHeader(
            title = "Forget Password?",
            subtitle = "Enter your Email, we will send you a verification code."
        )

        Spacer(modifier = Modifier.height(28.dp))

        SmartTasksInputField(
            value = email,
            onValueChange = {
                email = it
                errorMessage = null
            },
            placeholder = "Your Email",
            leadingIcon = Icons.Default.Email
        )

        ErrorMessageText(message = errorMessage)

        Spacer(modifier = Modifier.height(24.dp))

        SmartTasksPrimaryButton(
            text = "Next",
            onClick = {
                val trimmedEmail = email.trim()
                val validationError = AuthInputValidator.validateEmail(trimmedEmail)
                if (validationError != null) {
                    errorMessage = validationError
                } else {
                    onNextClick(trimmedEmail)
                }
            }
        )

        if (!returnedEmail.isNullOrBlank() &&
            !returnedOtp.isNullOrBlank() &&
            !returnedPassword.isNullOrBlank()
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            ReturnedDataSummaryCard(
                email = returnedEmail,
                otp = returnedOtp,
                password = returnedPassword
            )
        }
    }
}

@Composable
private fun ReturnedDataSummaryCard(
    email: String,
    otp: String,
    password: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ResultCardBackground)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Thông tin từ màn hình 4",
            color = Color(0xFFC62828),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Email: $email",
            color = Color(0xFF1E232C),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "OTP: $otp",
            color = Color(0xFF1E232C),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Password: $password",
            color = Color(0xFF1E232C),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

