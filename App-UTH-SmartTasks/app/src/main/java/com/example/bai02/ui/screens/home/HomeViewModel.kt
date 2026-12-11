package com.example.bai02.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.model.DateTextFormatter
import com.example.bai02.data.model.HomeTab
import com.example.bai02.data.model.HomeUiState
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.TaskFilterType
import com.example.bai02.data.model.WeeklyActivity
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.NotificationRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.worker.DeadlineCalculator
import com.example.bai02.worker.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel quản lý trạng thái dữ liệu và logic nghiệp vụ cho màn hình Home.
 * Kế thừa từ ViewModel() giúp dữ liệu sống sót qua các sự kiện cấu hình (Configuration Changes).
 */
class HomeViewModel(
    private val repository: TaskRepository = NetworkTaskRepository(),
    private val profileStorage: UserProfileStorage? = null,
    private val notificationScheduler: NotificationScheduler? = null,
    private val settingsStorage: SettingsStorage? = null,
    private val notificationRepository: NotificationRepository? = null,
    private val ownerIdProvider: () -> String = { "" },
    private val achievementTextProvider: (Int) -> Pair<String, String> = { count ->
        "Làm tốt lắm!" to "Bạn đã xong $count việc trong hôm nay."
    }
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
                val settings = settingsStorage?.let { runCatching { it.getInitialSettings() }.getOrNull() }
                val rawOwnerId = ownerIdProvider()
                val isGuest = rawOwnerId.isBlank()
                val ownerId = rawOwnerId.ifBlank { "guest" }
                if (updatedTask.isCompleted) {
                    notificationScheduler?.cancelTaskReminder(updatedTask.id)
                    if (settings?.notifyAchievement != false && notificationRepository != null) {
                        val todayKey = WeeklyActivity.todayDateKey()
                        val todayCount = profileStorage?.dailyCompletedCountsFlow?.first()?.get(todayKey)
                            ?: _uiState.value.tasks.count { it.isCompleted }
                        val (title, message) = achievementTextProvider(todayCount.coerceAtLeast(1))
                        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                        notificationRepository.upsertByEventKey(
                            NotificationItem(
                                id = "achievement_${todayKey}_${ownerId}",
                                type = NotificationType.GREAT_JOB,
                                title = title,
                                message = message,
                                timeText = timeText,
                                isUnread = true,
                                relatedTaskId = updatedTask.id,
                                ownerId = ownerId,
                                eventKey = "achievement_${todayKey}_${ownerId}"
                            )
                        )
                    }
                } else {
                    val deadline = DeadlineCalculator.calculateDeadlineMillis(updatedTask.date, updatedTask.time)
                    if ((settings?.notifyUpcoming != false) && updatedTask.reminderOffsetMinutes >= 0) {
                        notificationScheduler?.scheduleTaskReminder(
                            taskId = updatedTask.id,
                            deadlineMillis = deadline,
                            reminderTimeMillis = DeadlineCalculator.calculateReminderTimeMillis(
                                deadline,
                                updatedTask.reminderOffsetMinutes
                            ),
                            taskTitle = updatedTask.title,
                            taskTime = updatedTask.time,
                            ownerId = ownerId,
                            isGuest = isGuest
                        )
                    }
                    if (settings?.notifyOverdue != false) {
                        notificationScheduler?.scheduleOverdueCheck(
                            taskId = updatedTask.id,
                            deadlineMillis = deadline,
                            taskTitle = updatedTask.title,
                            taskTime = updatedTask.time,
                            ownerId = ownerId,
                            isGuest = isGuest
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
        private val settingsStorage: SettingsStorage? = null,
        private val notificationRepository: NotificationRepository? = null,
        private val ownerIdProvider: () -> String = { "" },
        private val achievementTextProvider: (Int) -> Pair<String, String> = { count ->
            "Làm tốt lắm!" to "Bạn đã xong $count việc trong hôm nay."
        }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                return HomeViewModel(
                    repository = repository,
                    profileStorage = profileStorage,
                    notificationScheduler = notificationScheduler,
                    settingsStorage = settingsStorage,
                    notificationRepository = notificationRepository,
                    ownerIdProvider = ownerIdProvider,
                    achievementTextProvider = achievementTextProvider
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

