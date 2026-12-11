package com.example.bai02

import android.app.Application
import com.example.bai02.data.repository.RemoteConfigManager
import com.example.bai02.di.AppContainer
import com.example.bai02.di.DefaultAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application class khởi tạo [AppContainer] và đồng bộ lịch thông báo một lần khi khởi động tiến trình.
 */
class UthTodoApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appContainer = DefaultAppContainer(this)
        RemoteConfigManager.init()
        applicationScope.launch {
            runCatching { appContainer.syncNotificationSchedules() }
        }
    }
}

