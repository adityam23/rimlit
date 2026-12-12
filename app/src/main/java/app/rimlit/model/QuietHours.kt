package app.rimlit.model

const val MINUTES_PER_DAY = 24 * 60

enum class QuietScope {
    ALL,

    SCREEN_OFF,
}

data class QuietHours(
    val enabled: Boolean = false,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 7 * 60,
    val scope: QuietScope = QuietScope.ALL,
) {
    fun mutes(minuteOfDay: Int, lockScreen: Boolean): Boolean =
        enabled && (scope == QuietScope.ALL || lockScreen) && covers(minuteOfDay)

    private fun covers(minute: Int): Boolean = when {
        startMinute == endMinute -> true
        startMinute < endMinute -> minute in startMinute until endMinute
        else -> minute >= startMinute || minute < endMinute
    }
}
