package com.barisdincer.circlekeep.data

const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
private const val NINE_AM_MILLIS: Long = 9L * 60L * 60L * 1000L

/**
 * Pure Kotlin local-calendar day math using an explicit [utcOffsetMillis]
 * so reminder and grouping logic stays deterministic and KMP-portable.
 */
object LocalCalendarMath {
    fun dayIndex(timestampMillis: Long, utcOffsetMillis: Long = 0L): Long {
        return (timestampMillis + utcOffsetMillis).floorDiv(DAY_MILLIS)
    }

    fun dayStartMillis(timestampMillis: Long, utcOffsetMillis: Long = 0L): Long {
        val index = dayIndex(timestampMillis, utcOffsetMillis)
        return index * DAY_MILLIS - utcOffsetMillis
    }

    fun calendarDaysBetween(
        startMillis: Long,
        endMillis: Long,
        utcOffsetMillis: Long = 0L,
    ): Long {
        return (dayIndex(endMillis, utcOffsetMillis) - dayIndex(startMillis, utcOffsetMillis))
            .coerceAtLeast(0L)
    }

    fun snoozeDaysFromNowAtNine(
        nowMillis: Long,
        daysFromNow: Int,
        utcOffsetMillis: Long = 0L,
    ): Long {
        val safeDays = daysFromNow.coerceAtLeast(1)
        val targetDayIndex = dayIndex(nowMillis, utcOffsetMillis) + safeDays
        return targetDayIndex * DAY_MILLIS + NINE_AM_MILLIS - utcOffsetMillis
    }

    fun atNineAmOnLocalDay(
        timestampMillis: Long,
        utcOffsetMillis: Long = 0L,
    ): Long {
        val targetDayIndex = dayIndex(timestampMillis, utcOffsetMillis)
        return targetDayIndex * DAY_MILLIS + NINE_AM_MILLIS - utcOffsetMillis
    }
}
