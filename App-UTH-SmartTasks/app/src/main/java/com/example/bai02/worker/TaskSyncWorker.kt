package com.example.bai02.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.repository.FirestoreSyncDataSource
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.TimeUnit

/**
 * Worker đồng bộ nền các thay đổi công việc chưa được đẩy lên Cloud Firestore (`isSynced = false`).
 * Chỉ chạy khi có kết nối mạng và tự thử lại theo cấp số nhân nếu gặp lỗi tạm thời.
 */
class TaskSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null || currentUser.isAnonymous) {
            return Result.success()
        }

        return try {
            val db = AppDatabase.getInstance(applicationContext)
            val repo = OfflineFirstTaskRepository(
                taskDao = db.taskDao(),
                categoryDao = db.categoryDao(),
                ownerIdProvider = { currentUser.uid },
                firestoreSyncDataSource = FirestoreSyncDataSource()
            )
            repo.syncWithRemote(currentUser.uid)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "uth_todo_firestore_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<TaskSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30L,
                    TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_SYNC_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}

