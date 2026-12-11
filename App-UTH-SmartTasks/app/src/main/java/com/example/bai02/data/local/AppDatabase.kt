package com.example.bai02.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 5,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        private const val DATABASE_NAME = "uth_todo_database"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_ownerId ON tasks(ownerId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasOwnerId = false
                db.query("PRAGMA table_info(`tasks`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx) == "ownerId") {
                            hasOwnerId = true
                            break
                        }
                    }
                }
                if (!hasOwnerId) {
                    db.execSQL("ALTER TABLE `tasks` ADD COLUMN `ownerId` TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_ownerId` ON `tasks` (`ownerId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasIsDeleted = false
                db.query("PRAGMA table_info(`tasks`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx) == "isDeleted") {
                            hasIsDeleted = true
                            break
                        }
                    }
                }
                if (!hasIsDeleted) {
                    db.execSQL("ALTER TABLE `tasks` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "tasks", "reminderOffsetMinutes", "INTEGER NOT NULL DEFAULT 15")
                addColumnIfMissing(db, "notifications", "relatedTaskId", "TEXT")
                addColumnIfMissing(db, "notifications", "ownerId", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "notifications", "eventKey", "TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_ownerId` ON `notifications` (`ownerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_eventKey` ON `notifications` (`eventKey`)")
            }

            private fun addColumnIfMissing(
                db: SupportSQLiteDatabase,
                tableName: String,
                columnName: String,
                definition: String
            ) {
                var exists = false
                db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx) == columnName) {
                            exists = true
                            break
                        }
                    }
                }
                if (!exists) {
                    db.execSQL("ALTER TABLE `$tableName` ADD COLUMN `$columnName` $definition")
                }
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

