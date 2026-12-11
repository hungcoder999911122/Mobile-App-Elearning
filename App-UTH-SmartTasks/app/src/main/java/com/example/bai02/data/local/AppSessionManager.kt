package com.example.bai02.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Abstraction giúp kiểm thử (Unit Test) luồng Onboarding/Session mà không phụ thuộc Android Context.
 */
interface SessionStorage {
    fun hasCompletedOnboarding(): Boolean
    fun setOnboardingCompleted(completed: Boolean)
    fun isDemoSignedIn(): Boolean
    fun setDemoSignedIn(signedIn: Boolean)
    fun isGuestSessionActive(): Boolean = false
    fun setGuestSessionActive(active: Boolean) {}
}

/**
 * Quản lý trạng thái phiên làm việc và Onboarding bằng SharedPreferences.
 * Trạng thái Guest chỉ giữ trên RAM để khi khởi động lại app sẽ vào màn hình Login.
 */
class AppSessionManager(context: Context) : SessionStorage {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var guestSessionActive: Boolean = false

    override fun hasCompletedOnboarding(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    override fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    override fun isDemoSignedIn(): Boolean =
        prefs.getBoolean(KEY_DEMO_SIGNED_IN, false)

    override fun setDemoSignedIn(signedIn: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_SIGNED_IN, signedIn).apply()
    }

    override fun isGuestSessionActive(): Boolean = guestSessionActive

    override fun setGuestSessionActive(active: Boolean) {
        guestSessionActive = active
    }

    companion object {
        private const val PREFS_NAME = "uth_smart_tasks_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_DEMO_SIGNED_IN = "demo_signed_in"
    }
}

