package com.example.util

import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.DistanceUnit
import com.example.model.SportType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object SportFormatters {

    fun haversineMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun calculateCalories(
        sportType: SportType,
        durationSeconds: Long,
        weightKg: Float,
        distanceMeters: Double = 0.0
    ): Int {
        if (durationSeconds <= 0L) return 0
        val hours = durationSeconds / 3600.0
        val metCalories = sportType.met * weightKg.coerceIn(30f, 220f) * hours
        val distanceBoost = if (sportType.usesDistance && distanceMeters > 0) {
            val km = distanceMeters / 1000.0
            when (sportType) {
                SportType.RUNNING -> km * weightKg * 1.03
                SportType.WALKING -> km * weightKg * 0.72
                SportType.HIKING -> km * weightKg * 0.85
                SportType.CYCLING -> km * weightKg * 0.38
                SportType.HIIT -> metCalories
            }
        } else {
            metCalories
        }
        return ((metCalories * 0.4 + distanceBoost * 0.6)).toInt().coerceAtLeast(1)
    }

    fun formatDurationClock(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600
        val minutes = (s % 3600) / 60
        val seconds = s % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationCompact(totalSeconds: Long, strings: AppStrings): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600
        val minutes = (s % 3600) / 60
        return when {
            hours > 0 -> "${hours}${strings.hrUnit} ${minutes}${strings.minUnit}"
            minutes > 0 -> "${minutes}${strings.minUnit}"
            else -> "${s}s"
        }
    }

    fun formatDistanceValue(meters: Double, unit: DistanceUnit): String {
        val value = meters / unit.metersPerUnit
        return String.format(Locale.US, "%.2f", value)
    }

    fun formatDistanceShort(meters: Double, unit: DistanceUnit, strings: AppStrings): String {
        val value = meters / unit.metersPerUnit
        val unitLabel = if (unit == DistanceUnit.KM) strings.kmUnit else strings.miUnit
        return String.format(Locale.US, "%.1f %s", value, unitLabel)
    }

    fun formatPace(secondsPerKm: Int, unit: DistanceUnit): String {
        if (secondsPerKm <= 0) return "--:--"
        val converted = if (unit == DistanceUnit.MI) {
            (secondsPerKm * 1.609344).toInt()
        } else {
            secondsPerKm
        }
        val min = converted / 60
        val sec = converted % 60
        return String.format(Locale.US, "%d:%02d", min, sec)
    }

    fun formatSpeed(speedMps: Float, unit: DistanceUnit): String {
        val value = if (unit == DistanceUnit.MI) {
            speedMps * 2.236936f
        } else {
            speedMps * 3.6f
        }
        return String.format(Locale.US, "%.1f", value.coerceAtLeast(0f))
    }

    fun formatDateTime(millis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.AR) Locale.forLanguageTag("ar") else Locale.US
        val pattern = if (language == AppLanguage.AR) "d MMM • HH:mm" else "MMM d • HH:mm"
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }

    fun unitLabel(unit: DistanceUnit, strings: AppStrings): String =
        if (unit == DistanceUnit.KM) strings.kmUnit else strings.miUnit

    fun speedUnitLabel(unit: DistanceUnit, strings: AppStrings): String =
        if (unit == DistanceUnit.KM) strings.speedKmhUnit else strings.speedMphUnit

    fun paceUnitLabel(unit: DistanceUnit, strings: AppStrings): String =
        if (unit == DistanceUnit.KM) strings.pacePerKmUnit else strings.pacePerMiUnit
}
