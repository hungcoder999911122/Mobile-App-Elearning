package com.example.dataflownavigation.navigation

import android.net.Uri

object Routes {
    const val FORGET_PASSWORD = "forget_password"

    const val ARG_EMAIL = "email"
    const val ARG_OTP = "otp"
    const val ARG_PASSWORD = "password"

    const val VERIFY_CODE = "verify_code/{$ARG_EMAIL}"
    const val RESET_PASSWORD = "reset_password/{$ARG_EMAIL}/{$ARG_OTP}"
    const val CONFIRM = "confirm/{$ARG_EMAIL}/{$ARG_OTP}/{$ARG_PASSWORD}"

    fun verifyCode(email: String): String =
        "verify_code/${Uri.encode(email)}"

    fun resetPassword(email: String, otp: String): String =
        "reset_password/${Uri.encode(email)}/${Uri.encode(otp)}"

    fun confirm(email: String, otp: String, password: String): String =
        "confirm/${Uri.encode(email)}/${Uri.encode(otp)}/${Uri.encode(password)}"
}

object ResultKeys {
    const val EMAIL = "result_email"
    const val OTP = "result_otp"
    const val PASSWORD = "result_password"
}

