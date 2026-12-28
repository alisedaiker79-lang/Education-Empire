package com.example.domain.simulation

import com.example.domain.model.Season
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class GameDateTime(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int,
    val hour: Int,
    val minute: Int,
    val second: Int,
    val dayOfYear: Int,
    val isLeapYear: Boolean,
    val academicTerm: String,
    val isHoliday: Boolean,
    val season: Season,
    val sunFactor: Float // 0f = deep night, 1f = bright noon
) {
    val formattedDate: String
        get() = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month, year)

    val formattedTime: String
        get() = String.format(Locale.getDefault(), "%02d:%02d:%02d", hour, minute, second)

    val formattedShortDate: String
        get() {
            val monthNames = arrayOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
            val m = monthNames.getOrElse(month - 1) { "Ene" }
            return "$dayOfMonth $m $year"
        }

    val dayPhaseLabel: String
        get() = when {
            hour in 6..8 -> "Amanecer"
            hour in 9..17 -> "Día"
            hour in 18..20 -> "Atardecer"
            else -> "Noche"
        }
}

object RealTimeClock {
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun computeGameDateTime(
        realCreatedAtEpochMs: Long,
        startYear: Int,
        currentEpochMs: Long
    ): GameDateTime {
        val elapsedMs = (currentEpochMs - realCreatedAtEpochMs).coerceAtLeast(0L)
        val anchorCal = Calendar.getInstance(utcZone).apply {
            clear()
            set(Calendar.YEAR, startYear)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            // Start at 09:00 AM so first frame shows crisp daylight campus!
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val gameMillis = anchorCal.timeInMillis + elapsedMs
        val cal = Calendar.getInstance(utcZone).apply { timeInMillis = gameMillis }

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val isLeap = isLeapYear(year)

        val season = when (month) {
            12, 1, 2 -> Season.WINTER
            3, 4, 5 -> Season.SPRING
            6, 7, 8 -> Season.SUMMER
            else -> Season.AUTUMN
        }

        val isHoliday = (month == 7 || month == 8) ||
            (month == 12 && day >= 22) ||
            (month == 1 && day <= 7)

        val term = when {
            isHoliday && (month == 7 || month == 8) -> "Vacaciones de Verano"
            isHoliday -> "Vacaciones de Navidad"
            month in 9..12 -> "1.er Trimestre"
            month in 1..3 -> "2.º Trimestre"
            else -> "3.er Trimestre"
        }

        val hourFloat = hour + minute / 60f + second / 3600f
        // Sun curve: sunrise ~6:30, noon ~13:00, sunset ~20:00
        val sunPhase = ((hourFloat - 6.0) / 14.0) * PI
        val rawSun = if (hourFloat in 5.5f..20.5f) sin(sunPhase).toFloat().coerceIn(0f, 1f) else 0f
        val sunFactor = rawSun.coerceIn(0f, 1f)

        return GameDateTime(
            year = year,
            month = month,
            dayOfMonth = day,
            hour = hour,
            minute = minute,
            second = second,
            dayOfYear = dayOfYear,
            isLeapYear = isLeap,
            academicTerm = term,
            isHoliday = isHoliday,
            season = season,
            sunFactor = sunFactor
        )
    }

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun computeSunDirection(hourFloat: Float): FloatArray {
        val angle = ((hourFloat - 6f) / 12f) * PI.toFloat()
        val x = cos(angle) * 0.8f
        val y = sin(angle).coerceAtLeast(0.18f)
        val z = 0.45f
        val len = kotlin.math.sqrt(x * x + y * y + z * z)
        return floatArrayOf(x / len, y / len, z / len)
    }

    fun formatElapsedDuration(elapsedSeconds: Long): String {
        val secs = elapsedSeconds.coerceAtLeast(0L)
        val days = secs / 86_400L
        val hours = (secs % 86_400L) / 3_600L
        val mins = (secs % 3_600L) / 60L
        val remSecs = secs % 60L
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            if (mins > 0 || hours > 0 || days > 0) append("${mins}m ")
            append("${remSecs}s")
        }.trim()
    }
}
