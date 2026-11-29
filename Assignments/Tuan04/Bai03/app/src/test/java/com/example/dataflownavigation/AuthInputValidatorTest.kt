package com.example.dataflownavigation

import com.example.dataflownavigation.validation.AuthInputValidator
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthInputValidatorTest {

    @Test
    fun validateEmail_validEmail_returnsNull() {
        assertNull(AuthInputValidator.validateEmail("uth@gmail.com"))
    }

    @Test
    fun validateEmail_blankOrInvalid_returnsError() {
        assertNotNull(AuthInputValidator.validateEmail(""))
        assertNotNull(AuthInputValidator.validateEmail("uth-invalid"))
    }

    @Test
    fun validateOtp_fiveDigits_returnsNull() {
        assertNull(AuthInputValidator.validateOtp("12345"))
    }

    @Test
    fun validateOtp_shortOrNonDigit_returnsError() {
        assertNotNull(AuthInputValidator.validateOtp("1234"))
        assertNotNull(AuthInputValidator.validateOtp("12a45"))
    }

    @Test
    fun validatePasswords_matchingAndLongEnough_returnsNull() {
        assertNull(AuthInputValidator.validatePasswords("123456", "123456"))
    }

    @Test
    fun validatePasswords_mismatchOrTooShort_returnsError() {
        assertNotNull(AuthInputValidator.validatePasswords("12345", "12345"))
        assertNotNull(AuthInputValidator.validatePasswords("123456", "654321"))
    }
}

