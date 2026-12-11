package com.example.bai02.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationUiState
import com.example.bai02.data.repository.NotificationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý danh sách thông báo.
 * Khi có [notificationRepository] (Room), dữ liệu được quan sát qua Flow và lưu bền vững.
 */
class NotificationViewModel(
    initialNotifications: List<NotificationItem> = NotificationItem.getSampleNotifications(),
    private val autoClearDelayMillis: Long = DEFAULT_AUTO_CLEAR_DELAY_MS,
    private val notificationRepository: NotificationRepository? = null,
    private val ownerIdProvider: () -> String = { "" }
) : ViewModel() {

    constructor() : this(
        initialNotifications = NotificationItem.getSampleNotifications(),
        autoClearDelayMillis = DEFAULT_AUTO_CLEAR_DELAY_MS,
        notificationRepository = null
    )

    private val _uiState = MutableStateFlow(
        NotificationUiState(
            notifications = if (notificationRepository != null) emptyList() else initialNotifications
        )
    )
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private var autoClearJob: Job? = null
    private var observeJob: Job? = null

    init {
        observeRoomNotifications()
    }

    private fun resolvedOwnerId(): String = ownerIdProvider().trim().ifEmpty { "guest" }

    fun refreshSession() {
        observeRoomNotifications()
    }

    private fun observeRoomNotifications() {
        val repo = notificationRepository ?: return
        observeJob?.cancel()
        val ownerId = resolvedOwnerId()
        observeJob = viewModelScope.launch {
            repo.observeNotifications(ownerId).collect { list ->
                _uiState.update { it.copy(notifications = list) }
            }
        }
    }

    /**
     * Chỉ giữ hành vi đếm ngược làm rỗng cho chế độ sample/test (khi chưa gắn Room).
     */
    fun onNotificationTabOpened() {
        if (notificationRepository != null) return
        if (autoClearJob != null || _uiState.value.isEmpty) return

        autoClearJob = viewModelScope.launch {
            delay(autoClearDelayMillis)
            _uiState.update { it.copy(notifications = emptyList()) }
        }
    }

    fun markAllAsRead() {
        if (notificationRepository != null) {
            viewModelScope.launch {
                notificationRepository.markAllAsRead(resolvedOwnerId())
            }
        } else {
            _uiState.update { it.markAllAsRead() }
        }
    }

    fun markAsRead(notificationId: String) {
        if (notificationRepository != null) {
            viewModelScope.launch {
                notificationRepository.markAsRead(notificationId)
            }
        } else {
            _uiState.update { it.markAsRead(notificationId) }
        }
    }

    class Factory(
        private val notificationRepository: NotificationRepository,
        private val ownerIdProvider: () -> String = { "" }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NotificationViewModel::class.java)) {
                return NotificationViewModel(
                    initialNotifications = emptyList(),
                    autoClearDelayMillis = DEFAULT_AUTO_CLEAR_DELAY_MS,
                    notificationRepository = notificationRepository,
                    ownerIdProvider = ownerIdProvider
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        const val DEFAULT_AUTO_CLEAR_DELAY_MS = 10_000L
    }
}
