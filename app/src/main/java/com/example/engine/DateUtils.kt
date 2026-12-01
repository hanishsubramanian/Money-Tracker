package com.example.engine

import com.example.model.PeriodRange
import com.example.model.ViewMode
import java.util.Calendar
import java.util.Locale

/**
 * Strict local date utilities storing dates exclusively as plain "YYYY-MM-DD" strings
 * using local device Calendar fields (never UTC ISO-8601 shifts).
 */
object DateUtils {

    private val fullMonths = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val shortMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val shortWeekdays = listOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )

    fun todayDateString(): String {
        val cal = Calendar.getInstance()
        return formatDateString(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayTriple(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance()
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDateString(year: Int, month: Int, day: Int): String {
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = daysInMonth(year, safeMonth)
        val safeDay = day.coerceIn(1, maxDay)
        return String.format(Locale.US, "%04d-%02d-%02d", year, safeMonth, safeDay)
    }

    fun parseDateString(dateStr: String?): Triple<Int, Int, Int>? {
        if (dateStr.isNullOrBlank()) return null
        val parts = dateStr.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1900..2200 || m !in 1..12) return null
        val maxDay = daysInMonth(y, m)
        if (d !in 1..maxDay) return null
        return Triple(y, m, d)
    }

    fun isValidDateString(dateStr: String?): Boolean = parseDateString(dateStr) != null

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun monthName(month: Int): String = fullMonths.getOrElse(month - 1) { "January" }

    fun shortMonthName(month: Int): String = shortMonths.getOrElse(month - 1) { "Jan" }

    fun formatMonthYear(year: Int, month: Int): String = "${monthName(month)} $year"

    fun formatShortMonthYear(year: Int, month: Int): String = "${shortMonthName(month)} $year"

    fun formatDateHeader(dateStr: String): String {
        val parsed = parseDateString(dateStr) ?: return dateStr
        val (y, m, d) = parsed
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
        }
        val dow = shortWeekdays.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        return String.format(Locale.US, "%s, %02d %s %04d", dow, d, shortMonthName(m), y)
    }

    fun monthStartDate(year: Int, month: Int): String = formatDateString(year, month, 1)

    fun monthEndDate(year: Int, month: Int): String = formatDateString(year, month, daysInMonth(year, month))

    fun localDateFromUtcPickerMillis(utcMillis: Long): String {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return formatDateString(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH) + 1,
            utcCal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun utcPickerMillisFromLocalDate(dateStr: String): Long {
        val (y, m, d) = parseDateString(dateStr) ?: todayTriple()
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
        }
        return utcCal.timeInMillis
    }

    fun getPeriodRange(
        anchorYear: Int,
        anchorMonth: Int,
        anchorDay: Int,
        viewMode: ViewMode
    ): PeriodRange {
        val clampedDay = anchorDay.coerceIn(1, daysInMonth(anchorYear, anchorMonth))
        return when (viewMode) {
            ViewMode.DAILY -> {
                val dateStr = formatDateString(anchorYear, anchorMonth, clampedDay)
                val label = String.format(
                    Locale.US,
                    "%02d %s %04d",
                    clampedDay,
                    shortMonthName(anchorMonth),
                    anchorYear
                )
                PeriodRange(dateStr, dateStr, label, anchorYear, anchorMonth, clampedDay)
            }

            ViewMode.WEEKLY -> {
                val cal = Calendar.getInstance().apply {
                    firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.YEAR, anchorYear)
                    set(Calendar.MONTH, anchorMonth - 1)
                    set(Calendar.DAY_OF_MONTH, clampedDay)
                }
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val offsetToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
                val startCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offsetToMonday) }
                val endCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 6) }

                val sY = startCal.get(Calendar.YEAR)
                val sM = startCal.get(Calendar.MONTH) + 1
                val sD = startCal.get(Calendar.DAY_OF_MONTH)
                val eY = endCal.get(Calendar.YEAR)
                val eM = endCal.get(Calendar.MONTH) + 1
                val eD = endCal.get(Calendar.DAY_OF_MONTH)

                val startStr = formatDateString(sY, sM, sD)
                val endStr = formatDateString(eY, eM, eD)
                val label = if (sY == eY) {
                    String.format(
                        Locale.US,
                        "%02d %s – %02d %s %d",
                        sD, shortMonthName(sM), eD, shortMonthName(eM), eY
                    )
                } else {
                    String.format(
                        Locale.US,
                        "%02d %s %d – %02d %s %d",
                        sD, shortMonthName(sM), sY, eD, shortMonthName(eM), eY
                    )
                }
                PeriodRange(startStr, endStr, label, anchorYear, anchorMonth, clampedDay)
            }

            ViewMode.MONTHLY -> {
                val startStr = monthStartDate(anchorYear, anchorMonth)
                val endStr = monthEndDate(anchorYear, anchorMonth)
                PeriodRange(
                    startStr,
                    endStr,
                    "${monthName(anchorMonth)} $anchorYear",
                    anchorYear,
                    anchorMonth,
                    clampedDay
                )
            }

            ViewMode.THREE_MONTHS -> {
                val startCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, anchorYear)
                    set(Calendar.MONTH, anchorMonth - 1)
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -2)
                }
                val sY = startCal.get(Calendar.YEAR)
                val sM = startCal.get(Calendar.MONTH) + 1
                val startStr = monthStartDate(sY, sM)
                val endStr = monthEndDate(anchorYear, anchorMonth)
                val label = if (sY == anchorYear) {
                    "${shortMonthName(sM)} – ${shortMonthName(anchorMonth)} $anchorYear"
                } else {
                    "${shortMonthName(sM)} $sY – ${shortMonthName(anchorMonth)} $anchorYear"
                }
                PeriodRange(startStr, endStr, label, anchorYear, anchorMonth, clampedDay)
            }

            ViewMode.SIX_MONTHS -> {
                val startCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, anchorYear)
                    set(Calendar.MONTH, anchorMonth - 1)
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -5)
                }
                val sY = startCal.get(Calendar.YEAR)
                val sM = startCal.get(Calendar.MONTH) + 1
                val startStr = monthStartDate(sY, sM)
                val endStr = monthEndDate(anchorYear, anchorMonth)
                val label = if (sY == anchorYear) {
                    "${shortMonthName(sM)} – ${shortMonthName(anchorMonth)} $anchorYear"
                } else {
                    "${shortMonthName(sM)} $sY – ${shortMonthName(anchorMonth)} $anchorYear"
                }
                PeriodRange(startStr, endStr, label, anchorYear, anchorMonth, clampedDay)
            }

            ViewMode.YEARLY -> {
                val startStr = formatDateString(anchorYear, 1, 1)
                val endStr = formatDateString(anchorYear, 12, 31)
                PeriodRange(startStr, endStr, "$anchorYear", anchorYear, anchorMonth, clampedDay)
            }
        }
    }

    fun shiftAnchor(
        anchorYear: Int,
        anchorMonth: Int,
        anchorDay: Int,
        viewMode: ViewMode,
        delta: Int
    ): Triple<Int, Int, Int> {
        val clampedDay = anchorDay.coerceIn(1, daysInMonth(anchorYear, anchorMonth))
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, anchorYear)
            set(Calendar.MONTH, anchorMonth - 1)
            set(Calendar.DAY_OF_MONTH, clampedDay)
        }
        when (viewMode) {
            ViewMode.DAILY -> cal.add(Calendar.DAY_OF_MONTH, delta)
            ViewMode.WEEKLY -> cal.add(Calendar.DAY_OF_MONTH, delta * 7)
            ViewMode.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, delta)
            }
            ViewMode.THREE_MONTHS -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, delta * 3)
            }
            ViewMode.SIX_MONTHS -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, delta * 6)
            }
            ViewMode.YEARLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.YEAR, delta)
            }
        }
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
