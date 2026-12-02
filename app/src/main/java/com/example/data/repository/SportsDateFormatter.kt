package com.example.data.repository

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * API-24-safe date/time utilities converting UTC sports timestamps into Minnesota Central Time.
 */
object SportsDateFormatter {
  private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")
  private val centralZone: TimeZone = TimeZone.getTimeZone("America/Chicago")

  private val isoPatterns =
    listOf(
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm'Z'",
      "yyyy-MM-dd",
    )

  fun parseIsoUtcToMillis(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    for (pattern in isoPatterns) {
      try {
        val parser =
          SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = utcZone
            isLenient = false
          }
        val date = parser.parse(trimmed)
        if (date != null) return date.time
      } catch (_: ParseException) {
        // Try next pattern
      }
    }
    return null
  }

  fun currentYear(nowMillis: Long = System.currentTimeMillis()): Int {
    val cal = Calendar.getInstance(centralZone).apply { timeInMillis = nowMillis }
    return cal.get(Calendar.YEAR)
  }

  fun formatDateLabel(
    utcMillis: Long?,
    fallbackOfficialDate: String? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val millis = utcMillis ?: parseIsoUtcToMillis(fallbackOfficialDate) ?: return "TBD"
    val nowCal = Calendar.getInstance(centralZone).apply { timeInMillis = nowMillis }
    val gameCal = Calendar.getInstance(centralZone).apply { timeInMillis = millis }

    val dayDiff = calendarDayDiff(nowCal, gameCal)
    return when {
      dayDiff == 0 -> "Today"
      dayDiff == 1 -> "Tomorrow"
      dayDiff == -1 -> "Yesterday"
      gameCal.get(Calendar.YEAR) != nowCal.get(Calendar.YEAR) -> {
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
          .apply { timeZone = centralZone }
          .format(Date(millis))
      }
      else -> {
        SimpleDateFormat("EEE, MMM d", Locale.US)
          .apply { timeZone = centralZone }
          .format(Date(millis))
      }
    }
  }

  fun formatTimeLabel(utcMillis: Long?, startTimeTbd: Boolean = false): String {
    if (startTimeTbd || utcMillis == null) return "Time TBD"
    val cal = Calendar.getInstance(centralZone).apply { timeInMillis = utcMillis }
    // MLB placeholder midnight/early-AM TBD times occasionally come in as 03:33 UTC
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    if (hour == 22 && minute == 33 || hour == 21 && minute == 33) return "Time TBD"
    val formatted =
      SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = centralZone }.format(Date(utcMillis))
    return "$formatted CT"
  }

  fun formatCountdown(utcMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String? {
    if (utcMillis == null) return null
    val nowCal = Calendar.getInstance(centralZone).apply { timeInMillis = nowMillis }
    val gameCal = Calendar.getInstance(centralZone).apply { timeInMillis = utcMillis }
    val dayDiff = calendarDayDiff(nowCal, gameCal)
    return when {
      dayDiff < 0 -> null
      dayDiff == 0 -> "TODAY"
      dayDiff == 1 -> "TOMORROW"
      dayDiff in 2..14 -> "IN $dayDiff DAYS"
      else -> {
        val weeks = (dayDiff / 7.0).roundToInt()
        if (weeks <= 8) "IN ${weeks}W" else SimpleDateFormat("MMM d", Locale.US)
          .apply { timeZone = centralZone }
          .format(Date(utcMillis))
          .uppercase(Locale.US)
      }
    }
  }

  fun formatLastUpdated(nowMillis: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("h:mm a", Locale.US)
      .apply { timeZone = centralZone }
      .format(Date(nowMillis))
  }

  private fun calendarDayDiff(from: Calendar, to: Calendar): Int {
    val startFrom =
      (from.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val startTo =
      (to.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val diffMs = startTo.timeInMillis - startFrom.timeInMillis
    return (diffMs / (24.0 * 60.0 * 60.0 * 1000.0)).roundToInt()
  }
}
