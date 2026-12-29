package com.finsure.mobile.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyFormatter {

    fun formatInr(
        amount: Double,
        showDecimals: Boolean = false,
        showPlusSign: Boolean = false,
    ): String {
        val absValue = abs(amount)
        val totalPaise = (absValue * 100.0).roundToLong()
        val whole = if (showDecimals) totalPaise / 100 else absValue.roundToLong()
        val paise = (totalPaise % 100).toInt()
        val wholeStr = formatIndianInteger(whole)
        val formatted = if (showDecimals) {
            "$wholeStr.${paise.toString().padStart(2, '0')}"
        } else {
            wholeStr
        }
        return when {
            amount < -0.004 -> "\u2212\u20B9$formatted"
            showPlusSign && amount > 0.004 -> "+\u20B9$formatted"
            else -> "\u20B9$formatted"
        }
    }

    /**
     * A foreign-currency value, e.g. "$25.00". Falls back to the code prefix
     * ("USD 25.00") when the JVM has no symbol for it.
     */
    fun formatFx(amount: Double, currencyCode: String): String {
        val symbol = try {
            java.util.Currency.getInstance(currencyCode.uppercase(Locale.US)).symbol
        } catch (_: Exception) {
            "${currencyCode.uppercase(Locale.US)} "
        }
        val value = String.format(Locale.US, "%,.2f", abs(amount))
        val sign = if (amount < 0) "\u2212" else ""
        return "$sign$symbol$value"
    }

    /**
     * Settled-FX secondary label. Avoids repeating a currency code that [formatFx]
     * already includes, so "USD 25.00" never becomes "USD 25.00 USD".
     */
    fun formatFxSecondary(fxText: String, currencyCode: String): String {
        val code = currencyCode.trim().uppercase(Locale.US)
        if (code.isEmpty()) return fxText
        if (fxText.uppercase(Locale.US).contains(code)) return fxText
        return "$fxText $code"
    }

    private fun formatIndianInteger(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val lastThree = raw.takeLast(3)
        val rest = raw.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    fun formatPercent(pct: Double, showPlusSign: Boolean = true): String {
        val absStr = String.format(Locale.US, "%.1f", abs(pct))
        return when {
            pct < -0.05 -> "\u2212$absStr%"
            showPlusSign && pct > 0.05 -> "+$absStr%"
            else -> "$absStr%"
        }
    }

    fun formatRelativeSync(isoTimestamp: String?): Pair<String, Boolean> {
        if (isoTimestamp.isNullOrBlank()) return "Not synced yet" to true
        return try {
            val instant = Instant.parse(isoTimestamp)
            val now = Instant.now()
            val minutes = ChronoUnit.MINUTES.between(instant, now).coerceAtLeast(0)
            val hours = ChronoUnit.HOURS.between(instant, now).coerceAtLeast(0)
            val days = ChronoUnit.DAYS.between(instant, now).coerceAtLeast(0)
            val label = when {
                minutes < 2 -> "Updated just now"
                minutes < 60 -> "Updated ${minutes}m ago"
                hours < 24 -> "Updated ${hours}h ago"
                else -> "Synced ${days}d ago"
            }
            label to (hours >= 24)
        } catch (_: Exception) {
            "Synced $isoTimestamp" to false
        }
    }

    fun formatShortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        return try {
            val parsed = LocalDate.parse(isoDate.take(10))
            val pattern = if (parsed.year == LocalDate.now().year) "dd MMM" else "dd MMM yy"
            parsed.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
        } catch (_: Exception) {
            isoDate
        }
    }

    /** Inbox millis → the backend's ISO 8601 `received_at` (local time, no zone). */
    fun formatIngestTimestamp(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US))
}
