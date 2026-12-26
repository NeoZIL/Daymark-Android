package dev.neozil.daymark.core

import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

enum class TrackingMode(val key: String) {
    CHECK_IN("check_in"), COUNTER("counter"), AMOUNT("amount"), SESSION("session"), MEASUREMENT("measurement");

    companion object {
        fun fromKey(key: String?): TrackingMode = entries.firstOrNull { it.key == key } ?: CHECK_IN
        fun fromLegacy(kind: HabitKind): TrackingMode = when (kind) {
            HabitKind.CHECK -> CHECK_IN
            HabitKind.COUNT -> COUNTER
            HabitKind.AMOUNT -> AMOUNT
        }
    }
}

enum class WidgetLayout(val key: String) {
    EXPRESSIVE("expressive"), COMPACT("compact"), MINIMAL("minimal");
    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: EXPRESSIVE
    }
}

enum class ProgressStyle(val key: String) {
    DOTTED_RING("dotted_ring"), BAR("bar"), NUMBER("number"), BATTERY("battery");
    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: DOTTED_RING
    }
}

enum class MeasurementFrequency(val key: String) {
    DAILY("daily"), WEEKLY("weekly"), MONTHLY("monthly");
    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: DAILY
    }
}

data class DailyGoalStatus(
    val eligibleCount: Int,
    val completedCount: Int,
    val percent: Int
) {
    val hasGoals: Boolean get() = eligibleCount > 0
    val allReached: Boolean get() = hasGoals && completedCount == eligibleCount
}

/** One equally weighted item in the Today daily-goal breakdown. */
data class DailyGoalContribution(
    val id: String,
    val title: String,
    val progress: Float,
    val accentColor: Long? = null
) {
    val isComplete: Boolean get() = progress >= 0.999f
}

object DailyGoalProgress {
    fun eligible(habits: List<HabitRecord>, date: LocalDate): List<HabitRecord> =
        habits.filter { habit ->
            !habit.archived &&
                habit.goalEnabled &&
                habit.countsTowardDailyGoal &&
                date.dayOfWeek.value in habit.scheduleDays
        }

    fun evaluate(
        habits: List<HabitRecord>,
        totals: Map<String, Int>,
        date: LocalDate
    ): DailyGoalStatus {
        val goals = eligible(habits, date)
        val completed = goals.count { habit ->
            HabitProgress.isComplete(totals[habit.id] ?: 0, habit.target)
        }
        return DailyGoalStatus(
            eligibleCount = goals.size,
            completedCount = completed,
            percent = if (goals.isEmpty()) 0 else (completed * 100 / goals.size)
        )
    }

    /** Evaluates a composite daily goal using each item's real partial progress. */
    fun evaluateContributions(items: List<DailyGoalContribution>): DailyGoalStatus {
        val safeItems = items.map { it.copy(progress = it.progress.coerceIn(0f, 1f)) }
        if (safeItems.isEmpty()) return DailyGoalStatus(0, 0, 0)
        val completed = safeItems.count { it.isComplete }
        val average = safeItems.map { it.progress }.average()
        return DailyGoalStatus(
            eligibleCount = safeItems.size,
            completedCount = completed,
            percent = (average * 100.0).roundToInt().coerceIn(0, 100)
        )
    }
}

/** A curated, searchable symbol catalogue. Keys are stable and stored with each habit. */
data class HabitSymbol(val key: String, val label: String, val category: String)

object HabitSymbolLibrary {
    val all: List<HabitSymbol> = listOf(
        "check|Check|General", "star|Star|General", "flag|Flag|General", "target|Target|General",
        "heart|Heart|Health", "pulse|Pulse|Health", "scale|Scale|Health", "pill|Medicine|Health",
        "thermometer|Temperature|Health", "brain|Brain|Health", "eye|Eye care|Health",
        "droplet|Water|Food & drink", "apple|Apple|Food & drink", "coffee|Coffee|Food & drink",
        "utensils|Meals|Food & drink", "flame|Calories|Food & drink", "salad|Vegetables|Food & drink",
        "milk|Milk|Food & drink", "moon|Sleep|Rest", "bed|Bedtime|Rest", "sun|Wake up|Rest",
        "footprints|Steps|Fitness", "walk|Walking|Fitness", "run|Running|Fitness",
        "bike|Cycling|Fitness", "dumbbell|Workout|Fitness", "yoga|Yoga|Fitness",
        "stretch|Stretching|Fitness", "swim|Swimming|Fitness", "sports|Sports|Fitness",
        "book|Reading|Learning", "book-open|Study|Learning", "graduation|Learning|Learning",
        "pencil|Writing|Learning", "language|Language|Learning", "lightbulb|Ideas|Learning",
        "calculator|Math|Learning", "laptop|Computer|Productivity", "briefcase|Work|Productivity",
        "clock|Time|Productivity", "calendar|Planning|Productivity", "list|Checklist|Productivity",
        "mail|Email|Productivity", "code|Coding|Productivity", "wallet|Wallet|Finance",
        "bank|Banking|Finance", "coins|Savings|Finance", "chart|Investing|Finance",
        "receipt|Expenses|Finance", "home|Home|Lifestyle", "shower|Shower|Lifestyle",
        "tooth|Dental care|Lifestyle", "plant|Plants|Lifestyle", "music|Music|Lifestyle",
        "headphones|Listening|Lifestyle", "camera|Photography|Lifestyle", "game|Gaming|Lifestyle",
        "mountain|Hiking|Outdoors", "tree|Nature|Outdoors", "compass|Explore|Outdoors",
        "waves|Swimming|Outdoors", "cloud|Weather|Outdoors", "flower|Garden|Outdoors",
        "paw|Pet care|Lifestyle", "brush|Grooming|Lifestyle", "shirt|Laundry|Lifestyle",
        "car|Driving|Travel", "train|Train|Travel", "plane|Travel|Travel",
        "map|Places|Travel", "meditation|Meditation|Mindfulness", "leaf|Calm|Mindfulness",
        "smile|Mood|Mindfulness", "journal|Journal|Mindfulness", "breathing|Breathing|Mindfulness",
        "hands|Gratitude|Mindfulness", "phone|Screen time|Digital wellbeing",
        "bell|Reminders|General", "gift|Reward|General", "trophy|Achievement|General",
        "shield|Avoid|General", "lock|Focus|Productivity", "fire|Streak|General",
        "message|Connect|Social", "people|Family|Social", "chat|Conversation|Social",
        "handshake|Community|Social", "volunteer|Volunteer|Social"
    ).mapNotNull { row ->
        val parts = row.split("|")
        if (parts.size == 3) HabitSymbol(parts[0], parts[1], parts[2]) else null
    }

    fun search(query: String, category: String? = null): List<HabitSymbol> {
        val needle = query.trim().lowercase(Locale.ROOT)
        return all.filter { symbol ->
            (category == null || symbol.category == category) &&
                (needle.isBlank() || symbol.label.lowercase(Locale.ROOT).contains(needle) ||
                    symbol.key.lowercase(Locale.ROOT).contains(needle))
        }
    }

    val categories: List<String> get() = all.map { it.category }.distinct()
}

data class Appreciation(val message: String, val animation: String)

object AppreciationLibrary {
    private val messages = listOf(
        "That's another promise kept!", "Look at you showing up!", "One step closer!",
        "Brilliant work!", "You're building momentum!", "Nicely done!",
        "A little progress goes a long way.", "That effort counts.", "You made it happen!",
        "Your future self says thanks.", "Another small win!", "Consistency looks good on you.",
        "You showed up for yourself.", "That's how habits grow.", "Keep that good energy!",
        "A win worth celebrating!", "You are finding your rhythm.", "Well done, genuinely.",
        "Progress, not perfection.", "You kept your word today.", "That's a strong finish!",
        "Look at that progress!", "You earned that little victory.", "A good choice, made real.",
        "That's the power of showing up.", "Your momentum is growing!", "A lovely bit of progress.",
        "Task complete. Nicely done!", "You did what you set out to do.", "Take a moment to enjoy the win."
    )
    private val animations = listOf(
        "pop", "sparkle", "confetti", "soft_fireworks", "star_burst", "pulse", "ripple",
        "bounce", "petals", "glow", "check_morph", "tiny_fireworks", "floating_stars",
        "shimmer", "celebration_wave", "burst", "soft_sparkles", "confetti_drift",
        "radiant_ring", "gentle_scale", "ribbon", "twinkle"
    )

    fun entries(): List<Appreciation> = messages.mapIndexed { index, message ->
        Appreciation(message, animations[index % animations.size])
    }

    fun durationMillis(message: String): Long = when {
        message.length > 60 -> 10_000L
        message.length > 38 -> 7_000L
        else -> 4_000L
    }
}

/** Returns a conversion only when the units are known and belong to the same dimension. */
object UnitConversions {
    private data class UnitDef(val dimension: String, val factor: Double)
    private val units = mapOf(
        "ml" to UnitDef("volume", 1.0), "l" to UnitDef("volume", 1000.0),
        "cup" to UnitDef("volume", 236.5882365), "fl oz" to UnitDef("volume", 29.5735296),
        "g" to UnitDef("mass", 1.0), "kg" to UnitDef("mass", 1000.0),
        "lb" to UnitDef("mass", 453.59237), "oz" to UnitDef("mass", 28.3495231),
        "m" to UnitDef("distance", 1.0), "km" to UnitDef("distance", 1000.0),
        "mi" to UnitDef("distance", 1609.344),
        "s" to UnitDef("time", 1.0), "min" to UnitDef("time", 60.0),
        "h" to UnitDef("time", 3600.0),
        "kcal" to UnitDef("energy", 1.0), "cal" to UnitDef("energy", 0.001)
    )

    fun convert(value: Double, fromUnit: String, toUnit: String): Double? {
        val from = units[fromUnit.trim().lowercase(Locale.ROOT)] ?: return null
        val to = units[toUnit.trim().lowercase(Locale.ROOT)] ?: return null
        if (from.dimension != to.dimension) return null
        return value * from.factor / to.factor
    }
}
