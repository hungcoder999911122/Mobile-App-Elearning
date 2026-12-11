package com.example.bai02.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.model.DateTextFormatter
import com.example.bai02.data.model.HomeTab
import com.example.bai02.data.model.HomeUiState
import com.example.bai02.data.model.TaskFilterType
import com.example.bai02.data.model.WeeklyActivity
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.worker.DeadlineCalculator
import com.example.bai02.worker.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý trạng thái dữ liệu và logic nghiệp vụ cho màn hình Home.
 * Kế thừa từ ViewModel() giúp dữ liệu sống sót qua các sự kiện cấu hình (Configuration Changes).
 */
class HomeViewModel(
    private val repository: TaskRepository = NetworkTaskRepository(),
    private val profileStorage: UserProfileStorage? = null,
    private val notificationScheduler: NotificationScheduler? = null,
    private val settingsStorage: SettingsStorage? = null
) : ViewModel() {

    // 1. Quản lý trạng thái nội bộ với MutableStateFlow (Đóng gói Encapsulation)
    private val _uiState = MutableStateFlow(repository.getInitialHomeUiState())

    // 2. StateFlow chỉ đọc công khai cho UI Composable quan sát (Observer Pattern)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        // Quan sát dữ liệu Room (nếu repository hỗ trợ Flow) và tải dữ liệu ban đầu
        observeRoomData()
        fetchTasks()
        observeUserProfile()
        observeDateText()
    }

    private fun observeDateText() {
        val storage = settingsStorage ?: return
        viewModelScope.launch {
            storage.settingsFlow.collect { settings ->
                val formatted = DateTextFormatter.formatToday(settings.languageCode)
                _uiState.update { it.copy(dateText = formatted) }
            }
        }
    }

    private fun observeRoomData() {
        viewModelScope.launch {
            repository.observeTasks().collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            repository.observeCategories().collect { categories ->
                if (categories.isNotEmpty()) {
                    _uiState.update { it.copy(categories = categories) }
                }
            }
        }
    }

    private fun observeUserProfile() {
        val storage = profileStorage ?: return
        viewModelScope.launch {
            storage.profileFlow.collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }

    /**
     * Gọi API lấy danh sách công việc từ server
     *
     * @param status Mô phỏng mã HTTP trả về (ví dụ: 200, 500)
     * @param delay Mô phỏng độ trễ (ví dụ: "3s", "none")
     */
    fun fetchTasks(
        status: Int? = null,
        delay: String? = null,
        forceRefresh: Boolean = false
    ) {
        viewModelScope.launch {
            // Bước 1: Bật trạng thái Loading và xóa thông báo lỗi cũ
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            // Bước 2: Gọi Repository (chạy bất đồng bộ qua Coroutines)
            val result = repository.getTasks(status = status, delay = delay, forceRefresh = forceRefresh)

            // Bước 3: Cập nhật UI State dựa trên kết quả trả về
            result.onSuccess { fetchedTasks ->
                _uiState.update { currentState ->
                    currentState.copy(
                        tasks = fetchedTasks,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            }.onFailure { exception ->
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        errorMessage = exception.localizedMessage ?: "Có lỗi xảy ra khi kết nối máy chủ"
                    )
                }
            }
        }
    }

    /**
     * Xử lý khi người dùng tích chọn hoàn thành công việc
     */
    fun onToggleTask(taskId: String) {
        val currentTask = _uiState.value.tasks.find { it.id == taskId }
        val newDone = if (currentTask != null) !currentTask.isCompleted else true

        // Cập nhật UI ngay lập tức
        _uiState.update { it.toggleTask(taskId) }

        // Gọi cập nhật repository + ghi nhận lịch sử hoàn thành theo ngày + cập nhật lịch nhắc
        viewModelScope.launch {
            val result = repository.updateTaskDone(taskId, newDone)
            if (currentTask != null && currentTask.isCompleted != newDone) {
                profileStorage?.recordTaskCompletion(
                    dateKey = WeeklyActivity.todayDateKey(),
                    delta = if (newDone) 1 else -1
                )
            }
            result.onSuccess { updatedTask ->
                if (updatedTask.isCompleted) {
                    notificationScheduler?.cancelTaskReminder(updatedTask.id)
                } else {
                    val reminderEnabled = settingsStorage?.getInitialSettings()?.notifyReminder15m ?: true
                    if (reminderEnabled) {
                        val deadline = DeadlineCalculator.calculateDeadlineMillis(updatedTask.date, updatedTask.time)
                        notificationScheduler?.scheduleTaskReminder(
                            taskId = updatedTask.id,
                            deadlineMillis = deadline,
                            reminderTimeMillis = DeadlineCalculator.calculateReminderTimeMillis(deadline)
                        )
                    }
                }
            }
        }
    }

    /**
     * Xử lý chuyển tab dưới đáy màn hình
     */
    fun onSelectTab(tab: HomeTab) {
        _uiState.update { it.selectTab(tab) }
    }

    /**
     * Xử lý khi người dùng nhập từ khóa tìm kiếm
     */
    fun onSearchQueryChange(query: String) {
        _uiState.update { it.updateSearchQuery(query) }
    }

    /**
     * Xử lý khi người dùng chọn chip lọc danh mục
     */
    fun onSelectFilter(filter: TaskFilterType) {
        _uiState.update { it.updateFilter(filter) }
    }

    class Factory(
        private val repository: TaskRepository = NetworkTaskRepository(),
        private val profileStorage: UserProfileStorage? = null,
        private val notificationScheduler: NotificationScheduler? = null,
        private val settingsStorage: SettingsStorage? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                return HomeViewModel(
                    repository = repository,
                    profileStorage = profileStorage,
                    notificationScheduler = notificationScheduler,
                    settingsStorage = settingsStorage
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

