package com.example.bai02.worker

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Tiện ích tính toán mốc thời gian deadline và thời điểm nhắc việc (trước 15 phút).
 */
object DeadlineCalculator {

    const val REMINDER_OFFSET_MILLIS = 15L * 60L * 1000L
    const val DAILY_SUMMARY_HOUR = 21
    const val DAILY_SUMMARY_MINUTE = 0

    /**
     * Quy đổi chuỗi ngày ([dateText]) và giờ ([timeText], định dạng HH:mm) thành epoch millis.
     * Trả về null nếu không phân tích được thời gian hợp lệ.
     */
    fun calculateDeadlineMillis(
        dateText: String?,
        timeText: String?,
        referenceMillis: Long = System.currentTimeMillis()
    ): Long? {
        val timeParts = parseHourMinute(timeText) ?: return null
        val (hour, minute) = timeParts

        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val normalizedDate = dateText?.trim().orEmpty()
        when {
            normalizedDate.isEmpty() ||
                normalizedDate.equals("today", ignoreCase = true) ||
                normalizedDate.equals("Hôm nay", ignoreCase = true) ||
                normalizedDate.equals("Today", ignoreCase = true) -> {
                // Giữ nguyên ngày hiện tại
            }

            normalizedDate.equals("tomorrow", ignoreCase = true) ||
                normalizedDate.equals("Ngày mai", ignoreCase = true) ||
                normalizedDate.equals("Tomorrow", ignoreCase = true) -> {
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }

            normalizedDate.equals("this_week", ignoreCase = true) ||
                normalizedDate.equals("Tuần này", ignoreCase = true) ||
                normalizedDate.equals("This week", ignoreCase = true) -> {
                // Chọn Chủ Nhật cuối tuần hiện tại (hoặc giữ nguyên nếu hôm nay đã là Chủ Nhật)
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val daysUntilSunday = if (dayOfWeek == Calendar.SUNDAY) 0 else (Calendar.SATURDAY - dayOfWeek + 1)
                cal.add(Calendar.DAY_OF_MONTH, daysUntilSunday)
            }

            else -> {
                val parsedDate = parseExplicitDate(normalizedDate) ?: return null
                cal.set(
                    parsedDate.get(Calendar.YEAR),
                    parsedDate.get(Calendar.MONTH),
                    parsedDate.get(Calendar.DAY_OF_MONTH)
                )
            }
        }

        return cal.timeInMillis
    }

    /**
     * Thời điểm nhắc trước hạn chót 15 phút.
     */
    fun calculateReminderTimeMillis(deadlineMillis: Long?): Long? =
        deadlineMillis?.minus(REMINDER_OFFSET_MILLIS)

    /**
     * Thời điểm nhắc trước hạn chót theo [offsetMinutes] (-1 là tắt nhắc nhở).
     */
    fun calculateReminderTimeMillis(deadlineMillis: Long?, offsetMinutes: Int): Long? {
        if (offsetMinutes < 0 || deadlineMillis == null) return null
        return deadlineMillis - (offsetMinutes.toLong() * 60_000L)
    }

    /**
     * Tính độ trễ (ms) từ [nowMillis] đến 21:00 gần nhất.
     */
    fun calculateNextDailySummaryDelayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, DAILY_SUMMARY_HOUR)
            set(Calendar.MINUTE, DAILY_SUMMARY_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= nowMillis) {
            target.add(Calendar.DAY_OF_MONTH, 1)
        }
        return (target.timeInMillis - nowMillis).coerceAtLeast(0L)
    }

    private fun parseHourMinute(timeText: String?): Pair<Int, Int>? {
        val raw = timeText?.trim() ?: return null
        val parts = raw.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    private fun parseExplicitDate(dateText: String): Calendar? {
        val patterns = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy")
        for (pattern in patterns) {
            try {
                val formatter = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val date = formatter.parse(dateText) ?: continue
                return Calendar.getInstance().apply { time = date }
            } catch (_: Exception) {
                // Thử định dạng tiếp theo
            }
        }
        return null
    }
}

