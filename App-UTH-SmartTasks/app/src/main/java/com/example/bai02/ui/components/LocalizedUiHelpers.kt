package com.example.bai02.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.bai02.R
import com.example.bai02.data.model.DayActivity
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.TaskDateOption
import com.example.bai02.data.model.TaskFilterType
import com.example.bai02.data.model.TaskPriority
import com.example.bai02.data.model.UserProfile

@Composable
fun TaskCategory.localizedName(): String = when (id) {
    TaskCategory.HOC_TAP.id -> stringResource(R.string.category_study)
    TaskCategory.CUOC_SONG.id -> stringResource(R.string.category_life)
    else -> name
}

@Composable
fun TaskFilterType.localizedLabel(): String = when (this) {
    TaskFilterType.ALL -> stringResource(R.string.filter_all)
    TaskFilterType.STUDY -> stringResource(R.string.category_study)
    TaskFilterType.LIFE -> stringResource(R.string.category_life)
}

@Composable
fun TaskDateOption.localizedLabel(): String = when (this) {
    TaskDateOption.TODAY -> stringResource(R.string.date_today)
    TaskDateOption.TOMORROW -> stringResource(R.string.date_tomorrow)
    TaskDateOption.THIS_WEEK -> stringResource(R.string.date_this_week)
}

@Composable
fun TaskPriority.localizedLabel(): String = when (this) {
    TaskPriority.LOW -> stringResource(R.string.priority_low)
    TaskPriority.MEDIUM -> stringResource(R.string.priority_medium)
    TaskPriority.HIGH -> stringResource(R.string.priority_high)
}

@Composable
fun Task.localizedDate(): String? {
    val raw = date?.trim() ?: return null
    return when {
        raw.equals("Hôm nay", ignoreCase = true) || raw.equals("Today", ignoreCase = true) ->
            stringResource(R.string.date_today)
        raw.equals("Ngày mai", ignoreCase = true) || raw.equals("Tomorrow", ignoreCase = true) ->
            stringResource(R.string.date_tomorrow)
        raw.equals("Tuần này", ignoreCase = true) || raw.equals("This week", ignoreCase = true) ->
            stringResource(R.string.date_this_week)
        else -> date
    }
}

@Composable
fun Task.localizedFormattedDateTime(): String {
    val d = localizedDate()
    return if (!d.isNullOrBlank()) "$d, $time" else time
}

@Composable
fun Task.localizedPriorityText(): String = when (priorityText.trim().lowercase()) {
    "ưu tiên thấp", "low priority" -> stringResource(R.string.priority_display_low)
    "ưu tiên cao", "high priority" -> stringResource(R.string.priority_display_high)
    "ưu tiên vừa", "medium priority" -> stringResource(R.string.priority_display_medium)
    else -> priorityText
}

@Composable
fun Task.localizedRemindText(): String = when (remindText.trim().lowercase()) {
    "trước 15 phút", "15 min before" -> stringResource(R.string.remind_before_15m)
    "không nhắc", "no reminder" -> stringResource(R.string.remind_none)
    else -> remindText
}

@Composable
fun DayActivity.localizedDayLabel(): String = when (dayLabel) {
    "T2" -> stringResource(R.string.day_mon)
    "T3" -> stringResource(R.string.day_tue)
    "T4" -> stringResource(R.string.day_wed)
    "T5" -> stringResource(R.string.day_thu)
    "T6" -> stringResource(R.string.day_fri)
    "T7" -> stringResource(R.string.day_sat)
    "CN" -> stringResource(R.string.day_sun)
    else -> dayLabel
}

@Composable
fun UserProfile.localizedFullName(): String =
    if (!isGoogleLinked && fullName.equals("Khách", ignoreCase = true)) {
        stringResource(R.string.guest_default_name)
    } else {
        fullName
    }

@Composable
fun UserProfile.localizedGreetingText(): String {
    val resolvedGreeting = if (!isGoogleLinked && greetingName.equals("Khách!", ignoreCase = true)) {
        "${stringResource(R.string.guest_default_name)}!"
    } else {
        greetingName
    }
    return stringResource(R.string.home_greeting_format, resolvedGreeting)
}

