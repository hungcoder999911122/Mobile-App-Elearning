package com.example.bai02.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.bai02.R
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.TaskDateOption
import com.example.bai02.data.model.TaskFilterType
import com.example.bai02.data.model.TaskPriority
import com.example.bai02.data.model.UserProfile

@Composable
fun localizedCategoryName(category: TaskCategory): String = when (category.id) {
    TaskCategory.HOC_TAP.id -> stringResource(R.string.category_study)
    TaskCategory.CUOC_SONG.id -> stringResource(R.string.category_life)
    else -> category.name
}

@Composable
fun localizedCategoryTagColors(category: TaskCategory): Pair<Color, Color> = when (category.id) {
    TaskCategory.HOC_TAP.id -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    TaskCategory.CUOC_SONG.id -> Color(0xFFE67E22).copy(alpha = 0.14f) to Color(0xFFE67E22)
    else -> category.tagBgColor to category.tagTextColor
}

@Composable
fun localizedFilterLabel(filter: TaskFilterType): String = when (filter) {
    TaskFilterType.ALL -> stringResource(R.string.filter_all)
    TaskFilterType.STUDY -> stringResource(R.string.category_study)
    TaskFilterType.LIFE -> stringResource(R.string.category_life)
}

@Composable
fun localizedPriorityOption(priority: TaskPriority): String = when (priority) {
    TaskPriority.LOW -> stringResource(R.string.priority_low)
    TaskPriority.MEDIUM -> stringResource(R.string.priority_medium)
    TaskPriority.HIGH -> stringResource(R.string.priority_high)
}

@Composable
fun localizedPriorityBadge(priorityText: String, isUrgent: Boolean): String {
    val normalized = priorityText.trim().lowercase()
    return when {
        isUrgent || normalized in listOf("high", "urgent", "gấp", "gap", "cao", "ưu tiên cao") ->
            stringResource(R.string.priority_badge_high)
        normalized in listOf("low", "thấp", "thap", "ưu tiên thấp") ->
            stringResource(R.string.priority_badge_low)
        else -> stringResource(R.string.priority_badge_medium)
    }
}

@Composable
fun localizedDateOption(dateOption: TaskDateOption): String = when (dateOption) {
    TaskDateOption.TODAY -> stringResource(R.string.create_date_today)
    TaskDateOption.TOMORROW -> stringResource(R.string.create_date_tomorrow)
    TaskDateOption.THIS_WEEK -> stringResource(R.string.create_date_this_week)
}

@Composable
fun localizedDateText(dateText: String?): String {
    val raw = dateText?.trim().orEmpty()
    return when (raw.lowercase()) {
        "today", "hôm nay" -> stringResource(R.string.create_date_today)
        "tomorrow", "ngày mai" -> stringResource(R.string.create_date_tomorrow)
        "this_week", "this week", "tuần này" -> stringResource(R.string.create_date_this_week)
        else -> raw
    }
}

@Composable
fun localizedTaskDateTime(date: String?, time: String): String {
    val localizedDate = localizedDateText(date)
    return if (localizedDate.isNotBlank()) "$localizedDate, $time" else time
}

@Composable
fun localizedRemindText(remindText: String): String {
    return when (remindText.trim().lowercase()) {
        "none", "không nhắc", "no reminder" -> stringResource(R.string.create_remind_none)
        "before_15m", "trước 15 phút", "15 minutes before" -> stringResource(R.string.create_remind_before_15m)
        else -> remindText
    }
}

@Composable
fun localizedWeekdayLabel(dayLabel: String): String = when (dayLabel.trim().uppercase()) {
    "T2", "MON" -> stringResource(R.string.weekday_mon)
    "T3", "TUE" -> stringResource(R.string.weekday_tue)
    "T4", "WED" -> stringResource(R.string.weekday_wed)
    "T5", "THU" -> stringResource(R.string.weekday_thu)
    "T6", "FRI" -> stringResource(R.string.weekday_fri)
    "T7", "SAT" -> stringResource(R.string.weekday_sat)
    "CN", "SUN" -> stringResource(R.string.weekday_sun)
    else -> dayLabel
}

@Composable
fun localizedDetailSourceName(fromScreenName: String): String = when (fromScreenName.trim().lowercase()) {
    "trang chủ", "home" -> stringResource(R.string.nav_home)
    "danh sách", "tasks" -> stringResource(R.string.tasks_title)
    "thông báo", "notifications" -> stringResource(R.string.notifications_title)
    else -> fromScreenName
}

@Composable
fun localizedGuestDisplayName(user: UserProfile): String {
    return if (!user.isGoogleLinked && (user.fullName.isBlank() || user.fullName == "Khách" || user.fullName == "Guest")) {
        stringResource(R.string.guest_name)
    } else {
        user.fullName
    }
}

private val UPCOMING_VI_REGEX = Regex("^(.+?)\\s+lúc\\s+([^.]+)\\.$")
private val UPCOMING_EN_REGEX = Regex("^(.+?)\\s+at\\s+([^.]+)\\.$")
private val OVERDUE_VI_REGEX = Regex("^(.+?)\\s+đã quá hạn\\s+\\(([^)]+)\\)\\.$")
private val OVERDUE_EN_REGEX = Regex("^(.+?)\\s+is overdue\\s+\\(([^)]+)\\)\\.$")
private val ACHIEVEMENT_VI_REGEX = Regex("^Bạn đã xong\\s+(\\d+)\\s+việc trong hôm nay\\.$")
private val ACHIEVEMENT_EN_REGEX = Regex("^You completed\\s+(\\d+)\\s+tasks today\\.$")
private val SUMMARY_VI_REGEX = Regex("^Bạn đã hoàn thành\\s+(\\d+)\\s+việc,\\s+còn\\s+(\\d+)\\s+việc đang chờ\\.$")
private val SUMMARY_EN_REGEX = Regex("^You completed\\s+(\\d+)\\s+tasks,\\s+with\\s+(\\d+)\\s+pending\\.$")

@Composable
fun localizedNotificationText(item: NotificationItem): Pair<String, String> {
    val localizedTitle = when (item.type) {
        NotificationType.UPCOMING_DEADLINE -> stringResource(R.string.notifications_upcoming_title)
        NotificationType.OVERDUE -> stringResource(R.string.notifications_overdue_title)
        NotificationType.REMINDER -> stringResource(R.string.notifications_reminder_title)
        NotificationType.GREAT_JOB -> {
            val isDailySummary = item.eventKey?.startsWith("daily_summary_") == true ||
                item.title.equals("Tổng kết cuối ngày", ignoreCase = true) ||
                item.title.equals("Daily summary", ignoreCase = true)
            if (isDailySummary) {
                stringResource(R.string.notifications_daily_summary_title)
            } else {
                stringResource(R.string.notifications_achievement_title)
            }
        }
    }

    val msg = item.message.trim()
    val localizedMessage = when (item.type) {
        NotificationType.UPCOMING_DEADLINE,
        NotificationType.REMINDER -> {
            val match = UPCOMING_VI_REGEX.matchEntire(msg) ?: UPCOMING_EN_REGEX.matchEntire(msg)
            if (match != null) {
                val resId = if (item.type == NotificationType.REMINDER) {
                    R.string.notifications_reminder_message
                } else {
                    R.string.notifications_upcoming_message
                }
                stringResource(resId, match.groupValues[1], match.groupValues[2])
            } else {
                item.message
            }
        }

        NotificationType.OVERDUE -> {
            val match = OVERDUE_VI_REGEX.matchEntire(msg) ?: OVERDUE_EN_REGEX.matchEntire(msg)
            if (match != null) {
                stringResource(R.string.notifications_overdue_message, match.groupValues[1], match.groupValues[2])
            } else {
                item.message
            }
        }

        NotificationType.GREAT_JOB -> {
            val summaryMatch = SUMMARY_VI_REGEX.matchEntire(msg) ?: SUMMARY_EN_REGEX.matchEntire(msg)
            val achieveMatch = ACHIEVEMENT_VI_REGEX.matchEntire(msg) ?: ACHIEVEMENT_EN_REGEX.matchEntire(msg)
            when {
                summaryMatch != null -> stringResource(
                    R.string.notifications_daily_summary_message,
                    summaryMatch.groupValues[1].toIntOrNull() ?: 0,
                    summaryMatch.groupValues[2].toIntOrNull() ?: 0
                )
                achieveMatch != null -> stringResource(
                    R.string.notifications_achievement_message,
                    achieveMatch.groupValues[1].toIntOrNull() ?: 1
                )
                else -> item.message
            }
        }
    }

    return localizedTitle to localizedMessage
}

