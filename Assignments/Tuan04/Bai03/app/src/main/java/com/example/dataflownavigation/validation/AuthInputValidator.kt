package com.example.dataflownavigation.validation

object AuthInputValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val OTP_LENGTH = 5
    const val MIN_PASSWORD_LENGTH = 6

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Please enter your email"
            !EMAIL_REGEX.matches(trimmed) -> "Invalid email format"
            else -> null
        }
    }

    fun validateOtp(otp: String): String? {
        return when {
            otp.length < OTP_LENGTH -> "Please enter all $OTP_LENGTH digits"
            !otp.all { it.isDigit() } -> "OTP must contain digits only"
            else -> null
        }
    }

    fun validatePasswords(password: String, confirmPassword: String): String? {
        return when {
            password.isEmpty() -> "Please enter a new password"
            password.length < MIN_PASSWORD_LENGTH ->
                "Password must be at least $MIN_PASSWORD_LENGTH characters"
            confirmPassword != password -> "Passwords do not match"
            else -> null
        }
    }
}

