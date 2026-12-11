package com.example.bai02.ui.screens.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.model.CreateTaskRequest
import com.example.bai02.data.model.CreateTaskUiState
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.TaskDateOption
import com.example.bai02.data.model.TaskPriority
import com.example.bai02.data.repository.NetworkTaskRepository
import com.example.bai02.data.repository.TaskRepository
import com.example.bai02.worker.DeadlineCalculator
import com.example.bai02.worker.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * ViewModel quản lý trạng thái form, validation và gọi API tạo công việc mới
 * cho màn hình CreateTaskScreen (kiến trúc MVVM).
 */
class CreateTaskViewModel(
    private val repository: TaskRepository = NetworkTaskRepository(),
    private val notificationScheduler: NotificationScheduler? = null,
    private val settingsStorage: SettingsStorage? = null,
    private val ownerIdProvider: () -> String = { "" }
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTaskUiState())
    val uiState: StateFlow<CreateTaskUiState> = _uiState.asStateFlow()

    fun onTitleChange(newTitle: String) {
        _uiState.update { current ->
            current.copy(
                title = newTitle,
                titleError = if (newTitle.isNotBlank()) null else current.titleError,
                errorMessage = null
            )
        }
    }

    fun onNoteChange(newNote: String) {
        _uiState.update { it.copy(note = newNote, errorMessage = null) }
    }

    fun onCategorySelected(category: TaskCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onDateSelected(date: TaskDateOption) {
        _uiState.update { it.copy(selectedDate = date) }
    }

    fun onTimeSelected(hour: Int, minute: Int) {
        val formattedTime = String.format(Locale.US, "%02d:%02d", hour, minute)
        _uiState.update { it.copy(selectedTime = formattedTime) }
    }

    fun onRemindToggle(enabled: Boolean) {
        _uiState.update { current ->
            val nextOffset = if (enabled) {
                if (current.reminderOffsetMinutes >= 0) current.reminderOffsetMinutes else defaultReminderOffset
            } else {
                -1
            }
            current.copy(
                isRemindEnabled = enabled,
                reminderOffsetMinutes = nextOffset
            )
        }
    }

    fun onReminderOffsetSelected(offsetMinutes: Int) {
        _uiState.update {
            it.copy(
                isRemindEnabled = offsetMinutes >= 0,
                reminderOffsetMinutes = offsetMinutes
            )
        }
    }

    private var defaultReminderOffset: Int = 15

    fun resetForm() {
        _uiState.value = CreateTaskUiState()
        val storage = settingsStorage ?: return
        viewModelScope.launch {
            val settings = runCatching { storage.getInitialSettings() }.getOrNull() ?: return@launch
            defaultReminderOffset = settings.defaultReminderOffsetMinutes.takeIf { it >= 0 } ?: 15
            val enabled = settings.defaultReminderEnabled
            _uiState.update { current ->
                if (current.title.isNotEmpty() || current.note.isNotEmpty()) {
                    current
                } else {
                    current.copy(
                        isRemindEnabled = enabled,
                        reminderOffsetMinutes = if (enabled) defaultReminderOffset else -1
                    )
                }
            }
        }
    }

    fun onPrioritySelected(priority: TaskPriority) {
        _uiState.update { it.copy(selectedPriority = priority) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Kiểm tra dữ liệu hợp lệ và gửi yêu cầu tạo công việc lên API (POST /mock/teach/tasks).
     */
    fun submitTask() {
        val currentState = _uiState.value

        // 1. Chống gửi trùng khi request trước đó đang xử lý
        if (currentState.isSubmitting) return

        // 2. Kiểm tra tên công việc không được để trống
        val trimmedTitle = currentState.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update {
                it.copy(titleError = "Vui lòng nhập tên công việc")
            }
            return
        }

        val trimmedNote = currentState.note.trim().takeIf { it.isNotEmpty() }
        val request = CreateTaskRequest(
            title = trimmedTitle,
            des = trimmedNote,
            category = currentState.selectedCategory.name,
            date = currentState.selectedDate.key,
            time = currentState.selectedTime,
            priority = currentState.selectedPriority.apiValue,
            remind = currentState.isRemindEnabled && currentState.reminderOffsetMinutes >= 0,
            reminderOffsetMinutes = if (currentState.isRemindEnabled) currentState.reminderOffsetMinutes else -1,
            done = false
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    titleError = null,
                    errorMessage = null
                )
            }

            val result = repository.createTask(request)
            result.onSuccess { createdTask ->
                val settings = settingsStorage?.let { runCatching { it.getInitialSettings() }.getOrNull() }
                val deadlineMillis = DeadlineCalculator.calculateDeadlineMillis(
                    createdTask.date,
                    createdTask.time
                )
                val isGuest = ownerIdProvider().isBlank()
                val ownerId = ownerIdProvider().ifBlank { "guest" }
                if (request.remind && request.reminderOffsetMinutes >= 0) {
                    val upcomingEnabled = settings?.notifyUpcoming ?: true
                    if (upcomingEnabled) {
                        val reminderMillis = DeadlineCalculator.calculateReminderTimeMillis(
                            deadlineMillis,
                            request.reminderOffsetMinutes
                        )
                        notificationScheduler?.scheduleTaskReminder(
                            taskId = createdTask.id,
                            deadlineMillis = deadlineMillis,
                            reminderTimeMillis = reminderMillis,
                            taskTitle = createdTask.title,
                            taskTime = createdTask.time,
                            ownerId = ownerId,
                            isGuest = isGuest
                        )
                    }
                }
                if (settings?.notifyOverdue != false) {
                    notificationScheduler?.scheduleOverdueCheck(
                        taskId = createdTask.id,
                        deadlineMillis = deadlineMillis,
                        taskTitle = createdTask.title,
                        taskTime = createdTask.time,
                        ownerId = ownerId,
                        isGuest = isGuest
                    )
                }
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        isSuccess = true,
                        errorMessage = null
                    )
                }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = exception.localizedMessage
                            ?: "Không thể tạo công việc. Vui lòng thử lại!"
                    )
                }
            }
        }
    }

    class Factory(
        private val repository: TaskRepository,
        private val notificationScheduler: NotificationScheduler? = null,
        private val settingsStorage: SettingsStorage? = null,
        private val ownerIdProvider: () -> String = { "" }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CreateTaskViewModel::class.java)) {
                return CreateTaskViewModel(
                    repository = repository,
                    notificationScheduler = notificationScheduler,
                    settingsStorage = settingsStorage,
                    ownerIdProvider = ownerIdProvider
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}