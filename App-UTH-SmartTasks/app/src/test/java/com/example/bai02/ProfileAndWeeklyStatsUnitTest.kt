package com.example.bai02

import com.example.bai02.data.local.UserProfileManager
import com.example.bai02.data.local.UserProfileStorage
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import com.example.bai02.data.model.UserProfile
import com.example.bai02.data.model.WeeklyActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

private class FakeUserProfileStorage : UserProfileStorage {
    private val _profile = MutableStateFlow(UserProfile())
    private val _dailyCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _lastSync = MutableStateFlow<Long?>(null)

    override val profileFlow: Flow<UserProfile> = _profile
    override val dailyCompletedCountsFlow: Flow<Map<String, Int>> = _dailyCounts
    override val lastSyncTimeMillisFlow: Flow<Long?> = _lastSync

    override suspend fun updateProfile(fullName: String, greetingName: String, email: String) {
        val cleanName = fullName.trim().ifEmpty { UserProfileManager.DEFAULT_GUEST_NAME }
        val cleanGreeting = greetingName.trim().ifEmpty { "$cleanName!" }
        _profile.value = _profile.value.copy(
            fullName = cleanName,
            greetingName = cleanGreeting,
            email = email.trim()
        )
    }

    override suspend fun updateGoogleLink(isLinked: Boolean, email: String?, fullName: String?) {
        _profile.value = _profile.value.copy(
            isGoogleLinked = isLinked,
            email = email ?: _profile.value.email,
            fullName = fullName ?: _profile.value.fullName
        )
    }

    override suspend fun recordTaskCompletion(dateKey: String, delta: Int) {
        val updated = _dailyCounts.value.toMutableMap()
        val next = ((updated[dateKey] ?: 0) + delta).coerceAtLeast(0)
        if (next == 0) updated.remove(dateKey) else updated[dateKey] = next
        _dailyCounts.value = updated
    }

    override suspend fun updateLastSyncTime(timeMillis: Long) {
        _lastSync.value = timeMillis
    }

    override suspend fun resetToGuest() {
        _profile.value = UserProfile()
    }
}

class ProfileAndWeeklyStatsUnitTest {

    @Test
    fun userProfile_defaultsToGuestWithInitialK() {
        val guest = UserProfile()
        assertEquals("Khách", guest.fullName)
        assertEquals("K", guest.initials)
        assertFalse(guest.isGoogleLinked)

        val twoWords = UserProfile(fullName = "Nguyễn Hùng")
        assertEquals("NH", twoWords.initials)
    }

    @Test
    fun weeklyActivity_detectsCurrentDayAndSumsCountsForWeek() {
        // Thứ Tư 2026-12-09 (tuần từ T2 2026-12-07 đến CN 2026-12-13)
        val wednesday = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 9, 10, 0, 0)
        }
        val counts = mapOf(
            "2026-12-07" to 3, // T2
            "2026-12-09" to 2, // T4 (hôm nay)
            "2026-12-10" to 5  // T5
        )

        val weekly = WeeklyActivity.fromDailyCounts(counts, referenceDate = wednesday)
        assertEquals(7, weekly.days.size)
        assertEquals(10, weekly.totalCompleted)

        // T2 là ngày quá khứ
        assertTrue(weekly.days[0].isPastDay)
        assertFalse(weekly.days[0].isCurrentDay)
        assertEquals(3, weekly.days[0].completedCount)

        // T4 là ngày hiện tại
        assertTrue(weekly.days[2].isCurrentDay)
        assertFalse(weekly.days[2].isPastDay)
        assertEquals(2, weekly.days[2].completedCount)

        // T5 là ngày tương lai
        assertFalse(weekly.days[3].isCurrentDay)
        assertFalse(weekly.days[3].isPastDay)
    }

    @Test
    fun computeUserStats_calculatesCompletedPendingRateAndStreak() {
        val wednesday = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 9, 10, 0, 0)
        }
        val tasks = listOf(
            Task(id = "1", title = "A", category = TaskCategory.HOC_TAP, time = "08:00", isCompleted = true),
            Task(id = "2", title = "B", category = TaskCategory.HOC_TAP, time = "09:00", isCompleted = true),
            Task(id = "3", title = "C", category = TaskCategory.CUOC_SONG, time = "10:00", isCompleted = false),
            Task(id = "4", title = "D", category = TaskCategory.CUOC_SONG, time = "11:00", isCompleted = false)
        )
        val counts = mapOf(
            "2026-12-08" to 1,
            "2026-12-09" to 2
        )

        val stats = WeeklyActivity.computeUserStats(tasks, counts, referenceDate = wednesday)
        assertEquals(2, stats.completedTasks)
        assertEquals(2, stats.pendingTasks)
        assertEquals(50, stats.completionPercentage)
        assertEquals(2, stats.streakDays)
    }

    @Test
    fun fakeUserProfileStorage_updatesProfileAndRecordsDailyCompletions() = runBlocking {
        val storage = FakeUserProfileStorage()
        storage.updateProfile(fullName = "Minh Tuấn", greetingName = "Tuấn!", email = "tuan@uth.edu.vn")

        val updated = storage.profileFlow.first()
        assertEquals("Minh Tuấn", updated.fullName)
        assertEquals("MT", updated.initials)
        assertEquals("tuan@uth.edu.vn", updated.email)

        storage.recordTaskCompletion("2026-12-10", 1)
        storage.recordTaskCompletion("2026-12-10", 1)
        storage.recordTaskCompletion("2026-12-10", -1)
        assertEquals(1, storage.dailyCompletedCountsFlow.first()["2026-12-10"])

        storage.resetToGuest()
        assertEquals("Khách", storage.profileFlow.first().fullName)
    }
}

