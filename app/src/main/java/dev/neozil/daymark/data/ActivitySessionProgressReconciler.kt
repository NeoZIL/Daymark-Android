package dev.neozil.daymark.data

/** Result of retrying pending completed-session progress handoffs. */
data class ActivityProgressReconciliationReport(
    val pendingCount: Int,
    val syncedCount: Int,
    val failedCount: Int,
    val deletedCount: Int = 0,
    val failedDeletionCount: Int = 0
)

/**
 * Bridges the separate legacy activity and habit databases through a durable
 * outbox. Completion is committed first, the habit DB upserts by stable session
 * ID, then the activity DB acknowledges. Repeating the work is idempotent.
 */
class ActivitySessionProgressReconciler(
    private val activityStore: ActivitySessionStore,
    private val habitStore: HabitStore
) {
    fun reconcilePending(): ActivityProgressReconciliationReport {
        var deleted = 0
        var failedDeletion = 0
        activityStore.getPendingDeletions().forEach { sessionId ->
            try {
                check(habitStore.deleteActivitySessionLogBySource(sessionId))
                check(activityStore.completePendingDeletion(sessionId))
                deleted++
            } catch (_: Exception) {
                failedDeletion++
            }
        }

        val pending = activityStore.getPendingProgress()
        var synced = 0
        var failed = 0

        pending.forEach { item ->
            try {
                val date = item.logDate
                    ?: throw IllegalStateException("A completed activity is missing its progress date.")
                val minutes = ((item.endAt - item.startAt) / 60_000L)
                    .coerceAtMost(Int.MAX_VALUE.toLong())
                    .toInt()
                require(minutes > 0) { "A completed activity must contribute at least one minute." }

                habitStore.upsertActivitySessionLog(
                    sourceSessionId = item.sessionId,
                    habitId = item.habitId,
                    date = date,
                    amount = minutes,
                    loggedAt = item.endAt,
                    included = item.included
                )
                check(activityStore.markProgressLogSynced(item.sessionId)) {
                    "The completed activity could not be acknowledged after its progress row was saved."
                }
                synced++
            } catch (_: Exception) {
                // Leave the item pending. The next refresh attempts it again.
                failed++
            }
        }
        return ActivityProgressReconciliationReport(
            pendingCount = pending.size,
            syncedCount = synced,
            failedCount = failed,
            deletedCount = deleted,
            failedDeletionCount = failedDeletion
        )
    }
}
