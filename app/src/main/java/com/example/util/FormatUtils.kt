package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FormatUtils {

    private val russianLocale = Locale.Builder().setLanguage("ru").setRegion("RU").build()

    fun normalizePhoneNumber(raw: String): String {
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus && digits.isNotEmpty()) "+$digits" else digits
    }

    fun phoneDigits(raw: String): String = raw.filter { it.isDigit() }

    fun numbersMatch(first: String, second: String): Boolean {
        val left = phoneDigits(first)
        val right = phoneDigits(second)
        if (left.isEmpty() || right.isEmpty()) return false
        if (left == right) return true
        val compareLen = minOf(10, left.length, right.length)
        if (compareLen < 7) return false
        return left.takeLast(compareLen) == right.takeLast(compareLen)
    }

    fun normalizeCallerName(raw: String): String {
        return raw.trim()
            .lowercase(russianLocale)
            .replace(Regex("[\"«»„“”]"), "")
            .replace(Regex("\\s+"), " ")
    }

    fun namesMatch(ruleName: String, incomingName: String): Boolean {
        val rule = normalizeCallerName(ruleName)
        val incoming = normalizeCallerName(incomingName)
        if (rule.isEmpty() || incoming.isEmpty()) return false
        if (rule == incoming) return true
        if (rule.length < 3) return false
        return incoming.contains(rule)
    }

    fun formatDisplayDateTime(timestampMillis: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val timeFmt = SimpleDateFormat("HH:mm", russianLocale)
        val timeStr = timeFmt.format(Date(timestampMillis))

        return when {
            isSameDay(now, target) -> "Сегодня, $timeStr"
            isYesterday(now, target) -> "Вчера, $timeStr"
            now.get(Calendar.YEAR) == target.get(Calendar.YEAR) -> {
                val dateFmt = SimpleDateFormat("d MMM", russianLocale)
                "${dateFmt.format(Date(timestampMillis))}, $timeStr"
            }
            else -> {
                val dateFmt = SimpleDateFormat("d MMM yyyy", russianLocale)
                "${dateFmt.format(Date(timestampMillis))}, $timeStr"
            }
        }
    }

    fun formatDateOnly(timestampMillis: Long): String {
        return SimpleDateFormat("d MMMM yyyy", russianLocale).format(Date(timestampMillis))
    }

    fun formatTimeOnly(timestampMillis: Long): String {
        return SimpleDateFormat("HH:mm:ss", russianLocale).format(Date(timestampMillis))
    }

    fun formatDuration(durationMillis: Long): String {
        val totalSeconds = (durationMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatTotalDurationCompact(durationMillis: Long): String {
        val totalMinutes = (durationMillis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        val seconds = ((durationMillis % 60_000L) / 1000L).coerceAtLeast(0L)
        return when {
            hours > 0 -> "${hours} ч ${minutes} мин"
            totalMinutes > 0 -> "${totalMinutes} мин"
            else -> "${seconds} сек"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 КБ"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(russianLocale, "%.1f МБ", mb)
            kb >= 1.0 -> String.format(russianLocale, "%.0f КБ", kb)
            else -> "$bytes Б"
        }
    }

    fun initialsFor(name: String, phone: String): String {
        val cleanName = name.trim()
        if (cleanName.isNotEmpty()) {
            val parts = cleanName.split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.isNotEmpty() -> parts[0].take(2).uppercase(russianLocale)
                else -> "?"
            }
        }
        val digits = phone.filter { it.isDigit() }
        return if (digits.isNotEmpty()) digits.takeLast(2) else "#"
    }

    fun callStateLabelRu(state: String): String = when (state) {
        "RINGING" -> "Входящий звонок"
        "OFFHOOK" -> "Активный разговор"
        "IDLE" -> "Ожидание звонка"
        else -> state
    }

    fun parseWaveform(raw: String, targetBars: Int = 44): List<Float> {
        val parsed = raw.split(",")
            .mapNotNull { it.trim().toFloatOrNull()?.coerceIn(0.08f, 1f) }
        if (parsed.isEmpty()) {
            return List(targetBars) { idx ->
                val t = idx.toFloat() / targetBars.toFloat()
                (0.2f + 0.55f * kotlin.math.abs(kotlin.math.sin(t * 9.5f)) * (0.65f + 0.35f * kotlin.math.cos(t * 4.2f)))
                    .coerceIn(0.14f, 0.95f)
            }
        }
        if (parsed.size == targetBars) return parsed
        return List(targetBars) { i ->
            val srcIndex = ((i.toFloat() / targetBars) * parsed.size).toInt().coerceIn(0, parsed.lastIndex)
            parsed[srcIndex]
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun isYesterday(now: Calendar, target: Calendar): Boolean {
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameDay(yesterday, target)
    }
}
