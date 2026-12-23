package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun todayString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun formatDate(calendar: Calendar): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    /**
     * Returns the last [count] ISO dates (oldest first, ending with today).
     */
    fun lastNDays(count: Int): List<String> {
        val safeCount = count.coerceAtLeast(1)
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(safeCount - 1))
        val result = ArrayList<String>(safeCount)
        repeat(safeCount) {
            result.add(df.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun formatShortDayName(dateStr: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr) ?: return dateStr
            SimpleDateFormat("EEE", Locale.getDefault()).format(parsed)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun currentDayOfWeekName(): String {
        return SimpleDateFormat("EEEE", Locale.US).format(Date())
    }

    fun isValidIsoDate(dateStr: String): Boolean = isoRegex.matches(dateStr.trim())

    fun daysAgoString(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun yesterdayString(): String = daysAgoString(1)

    fun isToday(dateStr: String, today: String = todayString()): Boolean {
        return dateStr.trim() == today
    }

    /**
     * Returns true when [dateStr] is strictly earlier than [today] (a finalized past day).
     */
    fun isPastDate(dateStr: String, today: String = todayString()): Boolean {
        val clean = dateStr.trim()
        if (!isValidIsoDate(clean)) return false
        return clean < today
    }

    fun isFutureDate(dateStr: String, today: String = todayString()): Boolean {
        val clean = dateStr.trim()
        if (!isValidIsoDate(clean)) return false
        return clean > today
    }

    /**
     * Current-day and future-planned entries may be edited by the user, while finalized past
     * days (< today) are strictly read-only.
     */
    fun isEditableDate(dateStr: String, today: String = todayString()): Boolean {
        val clean = dateStr.trim()
        if (!isValidIsoDate(clean)) return false
        return clean >= today
    }
}
