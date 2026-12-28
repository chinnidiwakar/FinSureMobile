package com.finsure.mobile.core.sms

/**
 * Recognises utility-bill app notifications (APEPDCL Eastern Power) before
 * anything leaves the device. Mirrors FinOS's parse_utility_bill_sms guard:
 * the notification must mention electricity plus an account number, an amount
 * due, and a due date.
 */
object UtilityBillNotification {
    const val SENDER = "APEPDCL"

    private val accountRegex = Regex(
        """\b(?:SCNO|Service\s+Number)\s*[:\-]?\s*([A-Za-z0-9]{6,})""",
        RegexOption.IGNORE_CASE,
    )
    private val amountRegex = Regex(
        """Total\s+due\s+amount\s*(?:Rs\.?|INR)?\s*([\d,]+(?:\.\d+)?)""",
        RegexOption.IGNORE_CASE,
    )
    private val dueDateRegex = Regex(
        """due\s+date\s*\(\s*\d{1,2}[-/]\d{1,2}[-/]\d{4}\s*\)""",
        RegexOption.IGNORE_CASE,
    )
    private val whitespaceRegex = Regex("""\s+""")

    fun isUtilityBillNotification(text: String): Boolean {
        if (text.isBlank()) return false
        val normalized = text.replace(whitespaceRegex, " ").trim()
        if (!normalized.contains("electricity", ignoreCase = true)) return false
        return accountRegex.containsMatchIn(normalized) &&
            amountRegex.containsMatchIn(normalized) &&
            dueDateRegex.containsMatchIn(normalized)
    }
}
