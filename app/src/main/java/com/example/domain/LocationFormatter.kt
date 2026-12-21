package com.example.domain

import android.location.Location
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

object LocationFormatter {

    fun formatCoord(value: Double, isLat: Boolean, formatMode: String): String {
        return if (formatMode == "DMS") {
            val hemi = if (isLat) {
                if (value >= 0) "N" else "S"
            } else {
                if (value >= 0) "E" else "W"
            }
            val absVal = abs(value)
            val degrees = floor(absVal).toInt()
            val minutesFull = (absVal - degrees) * 60.0
            val minutes = floor(minutesFull).toInt()
            val seconds = (minutesFull - minutes) * 60.0
            String.format(Locale.US, "%d° %02d' %05.2f\" %s", degrees, minutes, seconds, hemi)
        } else {
            String.format(Locale.US, "%.6f°", value)
        }
    }

    fun formatPair(lat: Double, lon: Double, formatMode: String): String {
        return "${formatCoord(lat, true, formatMode)}, ${formatCoord(lon, false, formatMode)}"
    }

    fun formatTimestamp(ms: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.forLanguageTag("id-ID"))
        return sdf.format(Date(ms))
    }

    fun formatTimeOnly(ms: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(ms))
    }

    fun formatBearing(deg: Float?): String {
        if (deg == null) return "—"
        val normalized = ((deg % 360f) + 360f) % 360f
        val dir = when (normalized) {
            in 337.5f..360f, in 0f..22.5f -> "U"
            in 22.5f..67.5f -> "TL"
            in 67.5f..112.5f -> "T"
            in 112.5f..157.5f -> "TG"
            in 157.5f..202.5f -> "S"
            in 202.5f..247.5f -> "BD"
            in 247.5f..292.5f -> "B"
            else -> "BL"
        }
        return String.format(Locale.US, "%.1f° (%s)", normalized, dir)
    }

    fun formatSpeed(speedMps: Float?): String {
        if (speedMps == null) return "—"
        val kmh = speedMps * 3.6f
        return String.format(Locale.US, "%.1f km/j (%.2f m/d)", kmh, speedMps)
    }

    fun formatAltitude(altMeters: Double?): String {
        if (altMeters == null) return "—"
        return String.format(Locale.US, "%.1f m mdpl", altMeters)
    }

    fun formatAccuracy(accMeters: Float?): String {
        if (accMeters == null) return "—"
        return String.format(Locale.US, "±%.1f m", accMeters)
    }

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }

    fun formatDistance(meters: Float): String {
        return if (meters >= 1000f) {
            String.format(Locale.US, "%.2f km", meters / 1000f)
        } else {
            String.format(Locale.US, "%.1f m", meters)
        }
    }

    fun isValidLatitude(lat: Double?): Boolean = lat != null && lat in -90.0..90.0
    fun isValidLongitude(lon: Double?): Boolean = lon != null && lon in -180.0..180.0
}
