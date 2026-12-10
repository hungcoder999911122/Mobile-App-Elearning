package com.example.bai02.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.model.ProfileUiState
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.WeeklyActivity
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý dữ liệu cá nhân động, thống kê và biểu đồ tuần cho ProfileScreen.
 */
class ProfileViewModel(
    private val profileStorage: UserProfileStorage,
    private val taskRepository: TaskRepository = NetworkTaskRepository()
) : ViewModel() {

    private val _tasksSnapshot = MutableStateFlow<List<Task>>(emptyList())
    private val _uiState = MutableStateFlow(ProfileUiState(isLoading = true))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeProfileAndStats()
        refreshStats()
    }

    private fun observeProfileAndStats() {
        viewModelScope.launch {
            combine(
                profileStorage.profileFlow,
                profileStorage.dailyCompletedCountsFlow,
                profileStorage.lastSyncTimeMillisFlow,
                _tasksSnapshot
            ) { user, dailyCounts, lastSyncMillis, tasks ->
                Triple(
                    user,
                    WeeklyActivity.computeUserStats(tasks, dailyCounts),
                    WeeklyActivity.fromDailyCounts(dailyCounts) to lastSyncMillis
                )
            }.collect { (user, stats, chartAndSync) ->
                val (weeklyActivity, lastSyncMillis) = chartAndSync
                _uiState.update { current ->
                    current.copy(
                        user = user,
                        stats = stats,
                        weeklyActivity = weeklyActivity,
                        lastSyncTimeMillis = lastSyncMillis,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun refreshStats(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val result = taskRepository.getTasks(forceRefresh = forceRefresh)
            result.onSuccess { tasks ->
                _tasksSnapshot.value = tasks
            }
        }
    }

    fun openEditDialog() {
        _uiState.update { it.copy(isEditDialogVisible = true) }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(isEditDialogVisible = false) }
    }

    fun saveProfile(fullName: String, greetingName: String, email: String) {
        _uiState.update { it.copy(isEditDialogVisible = false) }
        viewModelScope.launch {
            profileStorage.updateProfile(
                fullName = fullName,
                greetingName = greetingName,
                email = email
            )
        }
    }

    fun syncUserData() {
        viewModelScope.launch {
            refreshStats(forceRefresh = true)
            profileStorage.updateLastSyncTime()
        }
    }

    fun onLogout() {
        viewModelScope.launch {
            profileStorage.resetToGuest()
        }
    }

    class Factory(
        private val profileStorage: UserProfileStorage,
        private val taskRepository: TaskRepository = NetworkTaskRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
                return ProfileViewModel(
                    profileStorage = profileStorage,
                    taskRepository = taskRepository
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

