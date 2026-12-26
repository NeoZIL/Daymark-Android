package dev.neozil.daymark.core

import java.time.LocalDate

/** Pure calculations shared by the tracker, calendar, and insights. */
object HabitProgress {
    // Retained for the small legacy overview until every screen consumes goal-based data.
    fun completedCount(completionStates: List<Boolean>): Int = completionStates.count { it }

    fun ratio(completionStates: List<Boolean>): Float =
        if (completionStates.isEmpty()) 0f
        else completedCount(completionStates).toFloat() / completionStates.size.toFloat()

    fun percent(completionStates: List<Boolean>): Int = (ratio(completionStates) * 100).toInt()

    fun isComplete(total: Int, target: Int): Boolean = total >= target.coerceAtLeast(1)

    fun progressRatio(total: Int, target: Int): Float =
        (total.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)

    fun completedCount(totals: Map<String, Int>, habits: List<HabitRecord>): Int =
        habits.count { isComplete(totals[it.id] ?: 0, it.target) }

    fun ratio(totals: Map<String, Int>, habits: List<HabitRecord>): Float =
        if (habits.isEmpty()) 0f else completedCount(totals, habits).toFloat() / habits.size

    fun currentStreak(
        habitId: String,
        target: Int,
        history: List<HabitDaySummary>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val completedDates = history.asSequence()
            .filter { isComplete(it.habitTotals[habitId] ?: 0, target) }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .toSet()
        var cursor = if (today in completedDates) today else today.minusDays(1)
        var streak = 0
        while (cursor in completedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun currentStreak(
        habit: HabitRecord,
        history: List<HabitDaySummary>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (!habit.goalEnabled || habit.scheduleDays.isEmpty()) return 0
        val totals = history.associate { it.date to (it.habitTotals[habit.id] ?: 0) }
        val todayComplete = isComplete(totals[today.toString()] ?: 0, habit.target)
        var cursor = if (todayComplete || today.dayOfWeek.value in habit.scheduleDays) today else today.minusDays(1)
        if (!todayComplete && cursor == today) cursor = today.minusDays(1)
        var streak = 0
        var guard = 0
        while (guard++ < 3700) {
            if (cursor.dayOfWeek.value in habit.scheduleDays) {
                if (!isComplete(totals[cursor.toString()] ?: 0, habit.target)) break
                streak++
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun longestStreak(habit: HabitRecord, history: List<HabitDaySummary>): Int {
        if (!habit.goalEnabled || habit.scheduleDays.isEmpty()) return 0
        val first = runCatching { LocalDate.parse(habit.createdOn) }.getOrNull()
            ?: history.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.minOrNull()
            ?: return 0
        val last = history.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.maxOrNull()
            ?: return 0
        val totals = history.associate { it.date to (it.habitTotals[habit.id] ?: 0) }
        var best = 0
        var run = 0
        var date = first
        while (!date.isAfter(last)) {
            if (date.dayOfWeek.value in habit.scheduleDays) {
                if (isComplete(totals[date.toString()] ?: 0, habit.target)) {
                    run++
                    if (run > best) best = run
                } else run = 0
            }
            date = date.plusDays(1)
        }
        return best
    }

    fun longestStreak(habitId: String, target: Int, history: List<HabitDaySummary>): Int {
        val dates = history.asSequence()
            .filter { isComplete(it.habitTotals[habitId] ?: 0, target) }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .distinct()
            .sorted()
            .toList()
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        dates.forEach { date ->
            run = if (previous?.plusDays(1) == date) run + 1 else 1
            if (run > best) best = run
            previous = date
        }
        return best
    }
}
