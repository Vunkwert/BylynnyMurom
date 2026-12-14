package ru.murom.bylynny.util

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

object ValidationUtils {
    private val RUSSIAN_NAME_REGEX = Regex("^[а-яА-ЯёЁ]+(?:[\\s-][а-яА-ЯёЁ]+)*$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidRussianName(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.length in 2..40 && RUSSIAN_NAME_REGEX.matches(trimmed)
    }

    fun isValidEmail(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isNotEmpty() && EMAIL_REGEX.matches(trimmed)
    }

    fun isValidRussianPhone(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        if (!trimmed.matches(Regex("^[+\\d\\s()-]+$"))) return false
        val digitsOnly = trimmed.filter { it.isDigit() }
        return digitsOnly.length == 11 && (digitsOnly.startsWith("7") || digitsOnly.startsWith("8"))
    }

    fun isValidIsoDate(dateStr: String): Boolean {
        if (!dateStr.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return false
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        return try {
            sdf.parse(dateStr) != null
        } catch (_: ParseException) {
            false
        }
    }

    fun isValidTimeHm(timeStr: String): Boolean {
        return timeStr.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$"))
    }

    fun isValidNonNegativeInt(raw: String): Boolean {
        if (raw.isBlank()) return true
        val parsed = raw.trim().toIntOrNull() ?: return false
        return parsed >= 0
    }
}