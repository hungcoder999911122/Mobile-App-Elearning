package com.example.bai02.data.repository

import com.example.bai02.data.local.entity.TaskEntity
import com.example.bai02.data.model.Subtask
import com.google.android.gms.tasks.Task as GmsTask
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Hợp đồng đồng bộ Task hai chiều giữa Room Local và Remote Cloud (Firestore).
 */
interface RemoteTaskSyncDataSource {
    suspend fun pushTask(uid: String, task: TaskEntity)
    suspend fun pullTasks(uid: String): List<TaskEntity>
}

/**
 * Triển khai đồng bộ với Cloud Firestore theo đường dẫn `users/{uid}/tasks/{taskId}`.
 */
class FirestoreEntitySyncDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : RemoteTaskSyncDataSource {

    override suspend fun pushTask(uid: String, task: TaskEntity) {
        val docRef = firestore
            .collection(COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_TASKS)
            .document(task.id)

        val payload = mapOf(
            "id" to task.id,
            "title" to task.title,
            "description" to task.description,
            "categoryId" to task.categoryId,
            "time" to task.time,
            "date" to task.date,
            "deadlineMillis" to task.deadlineMillis,
            "priority" to task.priority,
            "isUrgent" to task.isUrgent,
            "isCompleted" to task.isCompleted,
            "remindText" to task.remindText,
            "reminderTimeMillis" to task.reminderTimeMillis,
            "subtasks" to task.subtasks.map { sub ->
                mapOf(
                    "id" to sub.id,
                    "title" to sub.title,
                    "isCompleted" to sub.isCompleted
                )
            },
            "isDeleted" to task.isDeleted,
            "updatedAt" to task.updatedAt
        )

        docRef.set(payload).awaitResult()
    }

    override suspend fun pullTasks(uid: String): List<TaskEntity> {
        val snapshot = firestore
            .collection(COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_TASKS)
            .get()
            .awaitResult()

        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getString("id") ?: doc.id
            val title = doc.getString("title") ?: return@mapNotNull null
            val categoryId = doc.getString("categoryId") ?: "cat_hoc_tap"
            val time = doc.getString("time") ?: "09:00"

            @Suppress("UNCHECKED_CAST")
            val rawSubtasks = doc.get("subtasks") as? List<Map<String, Any?>> ?: emptyList()
            val subtasks = rawSubtasks.mapIndexed { index, map ->
                Subtask(
                    id = map["id"]?.toString() ?: index.toString(),
                    title = map["title"]?.toString() ?: "",
                    isCompleted = map["isCompleted"] as? Boolean ?: false
                )
            }

            TaskEntity(
                id = id,
                title = title,
                description = doc.getString("description"),
                categoryId = categoryId,
                time = time,
                date = doc.getString("date"),
                deadlineMillis = doc.getLong("deadlineMillis"),
                priority = doc.getString("priority") ?: "Ưu tiên vừa",
                isUrgent = doc.getBoolean("isUrgent") ?: false,
                isCompleted = doc.getBoolean("isCompleted") ?: false,
                remindText = doc.getString("remindText") ?: "Trước 15 phút",
                reminderTimeMillis = doc.getLong("reminderTimeMillis"),
                subtasks = subtasks,
                isSynced = true,
                updatedAt = doc.getLong("updatedAt") ?: 0L,
                ownerId = uid,
                isDeleted = doc.getBoolean("isDeleted") ?: false
            )
        }
    }

    companion object {
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_TASKS = "tasks"
    }
}

private suspend fun <T> GmsTask<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

