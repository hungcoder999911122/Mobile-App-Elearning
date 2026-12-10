package com.example.bai02.data.model

/**
 * Trạng thái giao diện toàn màn hình Profile (OOP - State Holder Pattern).
 */
data class ProfileUiState(
    val user: UserProfile = UserProfile(),
    val stats: UserStats = UserStats(),
    val weeklyActivity: WeeklyActivity = WeeklyActivity(),
    val lastSyncTimeMillis: Long? = null,
    val isLoading: Boolean = false,
    val isEditDialogVisible: Boolean = false
) {
    fun toggleGoogleLink(): ProfileUiState {
        return this.copy(user = user.copy(isGoogleLinked = !user.isGoogleLinked))
    }
}
