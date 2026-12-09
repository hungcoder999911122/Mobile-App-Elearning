package com.example.bai02.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.bai02.data.local.dao.CategoryDao
import com.example.bai02.data.local.dao.NotificationDao
import com.example.bai02.data.local.dao.TaskDao
import com.example.bai02.data.local.entity.CategoryEntity
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.local.entity.TaskEntity

/**
 * Cơ sở dữ liệu Room trung tâm của UTH Todo (Singleton).
 * Không dùng fallbackToDestructiveMigration để bảo toàn dữ liệu người dùng khi nâng cấp schema.
 */
@Database(
    entities = [
        TaskEntity::class,
        CategoryEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        private const val DATABASE_NAME = "uth_todo_database"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}

