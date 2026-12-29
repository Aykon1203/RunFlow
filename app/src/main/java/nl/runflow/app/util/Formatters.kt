package nl.runflow.app.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
    private val nlLocale = Locale("nl", "NL")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", nlLocale)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", nlLocale)

    fun formatDistanceKm(meters: Double): String {
        val km = meters / 1000.0
        return String.format(nlLocale, "%.2f", km)
    }

    fun formatDistanceShortKm(meters: Double): String {
        val km = meters / 1000.0
        return String.format(nlLocale, "%.1f", km)
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatPace(secondsPerKm: Double): String {
        if (secondsPerKm <= 0.0 || secondsPerKm.isNaN() || secondsPerKm.isInfinite() || secondsPerKm > 3599.0) {
            return "--:--"
        }
        val rounded = secondsPerKm.roundToInt()
        val minutes = rounded / 60
        val seconds = rounded % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun formatDateTime(millis: Long): String {
        val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        return dateTimeFormatter.format(zoned).replaceFirstChar { it.uppercase(nlLocale) }
    }

    fun formatShortDate(millis: Long): String {
        val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        return shortDateFormatter.format(zoned)
    }

    fun defaultRunTitle(startedAtMillis: Long): String {
        val hour = Instant.ofEpochMilli(startedAtMillis).atZone(ZoneId.systemDefault()).hour
        return when (hour) {
            in 5..11 -> "Ochtendloop"
            in 12..17 -> "Middagloop"
            in 18..21 -> "Avondloop"
            else -> "Nachtloop"
        }
    }

    fun formatDurationSpokenDutch(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        val parts = mutableListOf<String>()
        if (hours > 0) parts += "$hours uur"
        if (minutes > 0) parts += if (minutes == 1L) "1 minuut" else "$minutes minuten"
        if (seconds > 0 || parts.isEmpty()) {
            parts += if (seconds == 1L) "1 seconde" else "$seconds seconden"
        }
        return parts.joinToString(" en ")
    }

    fun formatPaceSpokenDutch(secondsPerKm: Double): String {
        if (secondsPerKm <= 0.0 || secondsPerKm.isNaN() || secondsPerKm.isInfinite() || secondsPerKm > 3599.0) {
            return "onbekend"
        }
        val rounded = secondsPerKm.roundToInt()
        val minutes = rounded / 60
        val seconds = rounded % 60
        return if (seconds == 0) {
            "$minutes minuten per kilometer"
        } else {
            "$minutes minuten $seconds per kilometer"
        }
    }
}
