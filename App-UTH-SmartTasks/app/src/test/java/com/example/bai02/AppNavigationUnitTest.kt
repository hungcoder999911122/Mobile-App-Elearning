package com.example.bai02

import com.example.bai02.navigation.AppNavigator
import com.example.bai02.navigation.AppScreen
import com.example.bai02.navigation.resolveStartDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationUnitTest {

    @Test
    fun `first launch without onboarding routes to Onboarding`() {
        val destination = resolveStartDestination(
            hasCompletedOnboarding = false,
            isLoggedIn = false
        )
        assertEquals(AppScreen.Onboarding, destination)
    }

    @Test
    fun `subsequent launch after onboarding without login routes to Login`() {
        val destination = resolveStartDestination(
            hasCompletedOnboarding = true,
            isLoggedIn = false
        )
        assertEquals(AppScreen.Login, destination)
    }

    @Test
    fun `subsequent launch after onboarding and logged in routes to Home`() {
        val destination = resolveStartDestination(
            hasCompletedOnboarding = true,
            isLoggedIn = true
        )
        assertEquals(AppScreen.Home, destination)
    }

    @Test
    fun `navigateAndClear clears backstack so Login cannot pop back to Onboarding`() {
        val navigator = AppNavigator(AppScreen.Start)
        navigator.navigateAndClear(AppScreen.Onboarding)
        navigator.navigateAndClear(AppScreen.Login)

        assertEquals(AppScreen.Login, navigator.currentScreen)
        assertFalse(navigator.canGoBack)
        assertFalse(navigator.popBackStack())
    }

    @Test
    fun `navigateTo pushes to backstack and popBackStack returns to previous screen`() {
        val navigator = AppNavigator(AppScreen.Home)
        navigator.navigateTo(AppScreen.Detail(taskId = "42", fromScreenName = "Trang chủ"))

        assertTrue(navigator.canGoBack)
        assertEquals(AppScreen.Detail(taskId = "42", fromScreenName = "Trang chủ"), navigator.currentScreen)

        assertTrue(navigator.popBackStack())
        assertEquals(AppScreen.Home, navigator.currentScreen)
        assertFalse(navigator.canGoBack)
    }
}

