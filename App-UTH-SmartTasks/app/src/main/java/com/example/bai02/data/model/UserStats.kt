package com.example.bai02.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Chỉ số thống kê cá nhân được tính từ công việc thực tế của người dùng.
 */
data class UserStats(
    val completedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val completionPercentage: Int = 0,
    val streakDays: Int = 0
) {
    val completedTasksText: String
        get() = "$completedTasks"

    val pendingTasksText: String
        get() = "$pendingTasks"

    val completionPercentageText: String
        get() = "$completionPercentage%"
}

/**
 * Hoạt động của từng ngày trong tuần (T2 -> CN).
 */
data class DayActivity(
    val dayLabel: String,
    val completedCount: Int,
    val isCurrentDay: Boolean = false,
    val isPastDay: Boolean = false
) {
    fun calculateBarFraction(maxCount: Int): Float {
        if (completedCount <= 0 || maxCount <= 0) return 0.12f
        return (completedCount.toFloat() / maxCount).coerceIn(0.18f, 1.0f)
    }
}

/**
 * Biểu đồ hoạt động tuần hiện tại, tự động xác định ngày hiện tại và số việc xong mỗi ngày.
 */
data class WeeklyActivity(
    val totalCompleted: Int = 0,
    val days: List<DayActivity> = emptyWeek()
) {
    val maxCountInWeek: Int
        get() = (days.maxOfOrNull { it.completedCount } ?: 0).coerceAtLeast(1)

    companion object {
        private val DAY_LABELS = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

        fun emptyWeek(): List<DayActivity> =
            DAY_LABELS.map { DayActivity(dayLabel = it, completedCount = 0) }

        fun formatDateKey(calendar: Calendar): String {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return formatter.format(calendar.time)
        }

        fun todayDateKey(referenceDate: Calendar = Calendar.getInstance()): String =
            formatDateKey(referenceDate)

        /**
         * Xây dựng danh sách 7 ngày (T2 -> CN) của tuần chứa [referenceDate].
         */
        fun fromDailyCounts(
            dailyCounts: Map<String, Int>,
            referenceDate: Calendar = Calendar.getInstance()
        ): WeeklyActivity {
            val todayCal = (referenceDate.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Quy đổi Calendar.DAY_OF_WEEK (CN=1, T2=2..T7=7) sang chỉ số 0..6 (T2=0..CN=6)
            val todayIndex = when (todayCal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }

            val mondayCal = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, -todayIndex)
            }

            val days = DAY_LABELS.mapIndexed { index, label ->
                val dayCal = (mondayCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, index)
                }
                val dateKey = formatDateKey(dayCal)
                val count = dailyCounts[dateKey] ?: 0
                DayActivity(
                    dayLabel = label,
                    completedCount = count,
                    isCurrentDay = index == todayIndex,
                    isPastDay = index < todayIndex
                )
            }

            return WeeklyActivity(
                totalCompleted = days.sumOf { it.completedCount },
                days = days
            )
        }

        /**
         * Tính chuỗi ngày liên tiếp có hoàn thành ít nhất 1 công việc tính từ hôm nay trở về trước.
         */
        fun calculateStreakDays(
            dailyCounts: Map<String, Int>,
            referenceDate: Calendar = Calendar.getInstance()
        ): Int {
            var streak = 0
            val cursor = (referenceDate.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            while ((dailyCounts[formatDateKey(cursor)] ?: 0) > 0) {
                streak++
                cursor.add(Calendar.DAY_OF_MONTH, -1)
            }
            return streak
        }

        /**
         * Tính UserStats thực tế từ danh sách task hiện có và lịch sử ngày hoàn thành.
         */
        fun computeUserStats(
            tasks: List<Task>,
            dailyCounts: Map<String, Int>,
            referenceDate: Calendar = Calendar.getInstance()
        ): UserStats {
            val completed = tasks.count { it.isCompleted }
            val total = tasks.size
            val pending = (total - completed).coerceAtLeast(0)
            val percentage = if (total > 0) ((completed * 100f) / total).toInt() else 0
            val streak = calculateStreakDays(dailyCounts, referenceDate)

            return UserStats(
                completedTasks = completed,
                pendingTasks = pending,
                completionPercentage = percentage,
                streakDays = streak
            )
        }
    }
}
