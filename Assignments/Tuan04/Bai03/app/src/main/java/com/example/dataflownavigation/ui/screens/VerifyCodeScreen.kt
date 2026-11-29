package com.example.dataflownavigation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dataflownavigation.ui.components.ErrorMessageText
import com.example.dataflownavigation.ui.components.InputBackground
import com.example.dataflownavigation.ui.components.InputBorder
import com.example.dataflownavigation.ui.components.SmartTasksBlue
import com.example.dataflownavigation.ui.components.SmartTasksPrimaryButton
import com.example.dataflownavigation.ui.components.SmartTasksTopBar
import com.example.dataflownavigation.ui.components.UthSmartTasksHeader
import com.example.dataflownavigation.validation.AuthInputValidator

@Composable
fun VerifyCodeScreen(
    email: String,
    onBackClick: () -> Unit,
    onNextClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var otp by rememberSaveable { mutableStateOf("") }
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
            title = "Verify Code",
            subtitle = "Enter the code we just sent you on your registered Email ($email)"
        )

        Spacer(modifier = Modifier.height(28.dp))

        OtpBoxRow(
            otp = otp,
            length = AuthInputValidator.OTP_LENGTH,
            onOtpChange = { newValue ->
                val digitsOnly = newValue.filter { it.isDigit() }
                    .take(AuthInputValidator.OTP_LENGTH)
                otp = digitsOnly
                errorMessage = null
            }
        )

        ErrorMessageText(message = errorMessage)

        Spacer(modifier = Modifier.height(28.dp))

        SmartTasksPrimaryButton(
            text = "Next",
            onClick = {
                val validationError = AuthInputValidator.validateOtp(otp)
                if (validationError != null) {
                    errorMessage = validationError
                } else {
                    onNextClick(otp)
                }
            }
        )
    }
}

@Composable
private fun OtpBoxRow(
    otp: String,
    length: Int,
    onOtpChange: (String) -> Unit
) {
    BasicTextField(
        value = otp,
        onValueChange = onOtpChange,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(length) { index ->
                    val char = otp.getOrNull(index)?.toString() ?: ""
                    val isFocused = index == otp.length && otp.length < length
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(InputBackground)
                            .border(
                                width = if (isFocused) 1.5.dp else 1.dp,
                                color = if (isFocused) SmartTasksBlue else InputBorder,
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E232C)
                        )
                    }
                }
            }
        }
    )
}

