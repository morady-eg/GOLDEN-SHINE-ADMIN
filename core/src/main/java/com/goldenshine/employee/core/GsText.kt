package com.goldenshine.employee.core

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToLong

/**
 * Display-only Arabic text helpers, ported one-for-one from the Flutter app so the two builds read
 * the same. Nothing here changes a stored value: times are stored 24-hour and only shown 12-hour.
 */
object GsText {
    private val TIME_24 = Regex(
        """(?<![\d:])([01]?\d|2[0-3]):([0-5]\d)(?::[0-5]\d)?(?![\d:])(?!\s(?:[صم](?![\u0600-\u06FF])|صباح|مساء))"""
    )

    /**
     * The net with its sign. A negative net is money the person owes, so it must keep its minus:
     * printing it positive would read as money due to him.
     */
    fun moneySigned(value: Number): String {
        val rounded = kotlin.math.abs(value.toDouble()).roundToLong()
        val text = money(rounded)
        return if (value.toDouble() < 0 && rounded > 0) "-$text" else text
    }

    /** "23:59" -> "11:59 م", "00:05" -> "12:05 ص". Stored values stay 24-hour. */
    fun t12(value: String): String = TIME_24.replace(value) { match ->
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2]
        val suffix = if (hour >= 12) "م" else "ص"
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        "$hour12:$minute $suffix"
    }

    private val TITLE_WORD = Regex(
        """^\s*(?:مستر|ميستر|مسترر|الأستاذ|الاستاذ|أستاذ|استاذ|اوستا|المهندس|مهندس|الحاج|حاج|المعلم|معلم|الدكتور|دكتور)(?:\s*[./:\-،]+\s*|\s+)"""
    )
    private val TITLE_M = Regex("""^\s*م\s*[./:\-]+\s*""")

    /** Drops a leading honorific for display only; the stored name is untouched. */
    fun cleanName(name: String): String {
        var value = name.trim()
        repeat(4) {
            val next = value.replaceFirst(TITLE_WORD, "").replaceFirst(TITLE_M, "")
            if (next == value || next.trim().isEmpty()) return value
            value = next.trim()
        }
        return value
    }

    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /**
     * A number the technician typed, or null when it is not one.
     *
     * Arabic-Indic digits and the Arabic decimal separator (٫) are typed on an Arabic keyboard, and a
     * naive `toDoubleOrNull` turns both into null. In this app null used to become 0.0, which is a
     * loan request for zero pounds - so the conversion lives here, once, and callers must refuse a
     * null instead of defaulting it.
     */
    fun parseAmount(value: String?): Double? {
        if (value.isNullOrBlank()) return null
        val cleaned = latinDigits(value.trim())
            .replace(",", "")
            .replace('\u066B', '.')   // ٫ Arabic decimal separator
            .replace('\u060C', '.')   // ، Arabic comma used as a decimal point on some keyboards
            .trim()
        return cleaned.toDoubleOrNull()
    }

    fun latinDigits(value: String): String {
        val out = StringBuilder(value.length)
        for (ch in value) {
            val ai = ARABIC_DIGITS.indexOf(ch)
            val pi = PERSIAN_DIGITS.indexOf(ch)
            when {
                ai >= 0 -> out.append(ai)
                pi >= 0 -> out.append(pi)
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    /** Accept Egyptian mobile numbers in local or complete country-code form, never a truncated local number. */
    fun isCompleteMobile(value: String): Boolean {
        val cleaned = latinDigits(value.trim()).replace(Regex("[ ()-]"), "")
        return Regex("(?:0|\\+20|0020|20)1[0125][0-9]{8}").matches(cleaned)
    }

    /**
     * The sign-in identity the server uses for a phone number: 01012345678 -> 201012345678@gs.local.
     * Same transformation as the Flutter client, so both builds sign into the same accounts.
     */
    fun phoneToEmail(phone: String): String {
        var digits = latinDigits(phone).filter { it.isDigit() }
        if (digits.startsWith("0020")) {
            digits = digits.substring(2)
        } else if (digits.startsWith("0")) {
            digits = "2$digits"
        }
        return "$digits@gs.local"
    }

    /** "اليوم 5:35 م" / "أمس 9:10 ص" / "28 نوفمبر 5:35 م". */
    fun humanStamp(raw: String, today: LocalDate = GsClock.now().toLocalDate()): String {
        val stamp = GsClock.toLocalDateTime(raw)
        val that = stamp?.toLocalDate() ?: runCatching { LocalDate.parse(raw.trim()) }.getOrNull() ?: return "—"
        val months = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
        )
        val label = when (java.time.temporal.ChronoUnit.DAYS.between(that, today)) {
            0L -> "اليوم"
            1L -> "أمس"
            else -> "${that.dayOfMonth} ${months[that.monthValue - 1]}${if (that.year != today.year) " ${that.year}" else ""}"
        }
        if (stamp == null) return label
        val (time, period) = clockLabel(stamp)
        return "$label $time $period"
    }

    fun clockLabel(now: LocalDateTime): Pair<String, String> {
        val hour12 = if (now.hour % 12 == 0) 12 else now.hour % 12
        val suffix = if (now.hour >= 12) "م" else "ص"
        return "$hour12:${now.minute.toString().padStart(2, '0')}" to suffix
    }

    /**
     * A whole-pound amount with its thousands separated: 1234567.0 -> "1,234,567". The same rounding and
     * grouping the Flutter payslip prints, so the two screens read identically.
     */
    fun money(value: Number): String {
        val digits = kotlin.math.abs(value.toDouble()).roundToLong().toString()
        val out = StringBuilder(digits.length + digits.length / 3)
        for (i in digits.indices) {
            if (i > 0 && (digits.length - i) % 3 == 0) out.append(',')
            out.append(digits[i])
        }
        return out.toString()
    }
}
