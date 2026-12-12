package com.example.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object IndiaFormatters {
    private val istZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val indiaLocale: Locale = Locale("en", "IN")

    fun formatDateTimeIst(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm 'IST'", indiaLocale)
        sdf.timeZone = istZone
        return sdf.format(Date(epochMs))
    }

    fun formatDateOnlyIst(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", indiaLocale)
        sdf.timeZone = istZone
        return sdf.format(Date(epochMs))
    }

    fun formatTimeOnlyIst(epochMs: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss 'IST'", indiaLocale)
        sdf.timeZone = istZone
        return sdf.format(Date(epochMs))
    }

    fun formatCoordinates(latitude: Double?, longitude: Double?): String {
        if (latitude == null || longitude == null) return "Location unavailable"
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.4f° %s, %.4f° %s",
            kotlin.math.abs(latitude),
            latDir,
            kotlin.math.abs(longitude),
            lonDir
        )
    }

    /**
     * Normalizes 10-digit Indian mobile numbers into +91 XXXXX XXXXX format.
     * Returns null if invalid.
     */
    fun normalizeIndianMobile(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        val tenDigits = when {
            digits.length == 10 && digits.first() in '6'..'9' -> digits
            digits.length == 12 && digits.startsWith("91") && digits[2] in '6'..'9' -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") && digits[1] in '6'..'9' -> digits.substring(1)
            else -> return null
        }
        return "+91 ${tenDigits.substring(0, 5)} ${tenDigits.substring(5)}"
    }

    fun isValidIndianMobileInput(raw: String): Boolean = normalizeIndianMobile(raw) != null

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
