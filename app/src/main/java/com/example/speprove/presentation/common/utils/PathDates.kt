package com.example.speprove.presentation.common.utils

import android.content.res.Resources
import com.example.speprove.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private const val MILLIS_PER_DAY = 86_400_000.0
private const val DAYS_PER_WEEK = 7

private fun isoFormat(zone: TimeZone = TimeZone.getDefault()) =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = zone
        isLenient = false
    }

internal fun todayIso(): String = isoFormat().format(Date())

private fun String.toDay(): Calendar? = runCatching { isoFormat().parse(take(10)) }.getOrNull()
    ?.let { date -> Calendar.getInstance().apply { time = date } }

/** Numbered as the API numbers them: 1 is Monday. */
private fun Calendar.weekday(): Int = (get(Calendar.DAY_OF_WEEK) + 5) % DAYS_PER_WEEK + 1

private fun daysFromToday(day: Calendar): Int {
    val today = todayIso().toDay() ?: return 0
    return ((day.timeInMillis - today.timeInMillis) / MILLIS_PER_DAY).roundToInt()
}

internal fun String.weekdayName(resources: Resources): String =
    toDay()?.let { resources.getStringArray(R.array.weekdays)[it.weekday() - 1] }.orEmpty()

internal fun String.toShortDate(): String =
    toDay()?.let { SimpleDateFormat("dd/MM", Locale.US).format(it.time) } ?: this

internal fun String.toFullDate(): String =
    toDay()?.let { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(it.time) } ?: this

/** "Hôm nay", a weekday of this week, "Thứ Hai tới" for next week, else the date. */
internal fun String.dayLabel(resources: Resources): String {
    val day = toDay() ?: return ""
    val distance = daysFromToday(day)
    if (distance == 0) return resources.getString(R.string.path_today)
    val daysToSunday = DAYS_PER_WEEK - (todayIso().toDay()?.weekday() ?: DAYS_PER_WEEK)
    val name = resources.getStringArray(R.array.weekdays)[day.weekday() - 1]
    return when {
        distance <= daysToSunday - DAYS_PER_WEEK -> toShortDate()
        distance <= daysToSunday -> name
        distance <= daysToSunday + DAYS_PER_WEEK -> resources.getString(R.string.path_next_week_day, name)
        else -> toShortDate()
    }
}

/** The same label after other words: "Buổi 3, thứ Sáu". */
internal fun String.dayInSentence(resources: Resources): String =
    dayLabel(resources).replaceFirstChar { it.lowercase() }

/** The date picker counts in UTC. */
internal fun String.toPickerMillis(): Long? =
    runCatching { isoFormat(TimeZone.getTimeZone("UTC")).parse(this)?.time }.getOrNull()

internal fun Long.toIsoDate(): String = isoFormat(TimeZone.getTimeZone("UTC")).format(Date(this))

internal fun Double.toBand(): String = String.format(Locale.US, "%.1f", this)
