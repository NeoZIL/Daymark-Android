package dev.neozil.daymark.core

/** Pure progress calculations shared by the UI and future analytics features. */
object HabitProgress {
    fun completedCount(completionStates: List<Boolean>): Int =
        completionStates.count { it }

    fun ratio(completionStates: List<Boolean>): Float =
        if (completionStates.isEmpty()) 0f
        else completedCount(completionStates).toFloat() / completionStates.size.toFloat()

    fun percent(completionStates: List<Boolean>): Int =
        (ratio(completionStates) * 100).toInt()
}
