package com.example.bai02.data.repository

import com.example.bai02.data.model.ProfileUiState
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.model.UserStats
import com.example.bai02.data.model.WeeklyActivity

/**
 * Interface Repository cho màn hình Profile (OOP - Abstraction).
 */
interface ProfileRepository {
    fun getProfileUiState(): ProfileUiState
    fun syncUserData(): ProfileUiState
}

/**
 * Triển khai mẫu phục vụ Preview/Test nhanh khi không có DataStore.
 */
class FakeProfileRepository : ProfileRepository {
    private var currentState = ProfileUiState(
        user = UserProfile(),
        stats = UserStats(
            completedTasks = 2,
            pendingTasks = 4,
            completionPercentage = 33,
            streakDays = 2
        ),
        weeklyActivity = WeeklyActivity.fromDailyCounts(
            dailyCounts = mapOf(WeeklyActivity.todayDateKey() to 2)
        ),
        lastSyncTimeMillis = System.currentTimeMillis()
    )

    override fun getProfileUiState(): ProfileUiState = currentState

    override fun syncUserData(): ProfileUiState {
        currentState = currentState.copy(lastSyncTimeMillis = System.currentTimeMillis())
        return currentState
    }
}
