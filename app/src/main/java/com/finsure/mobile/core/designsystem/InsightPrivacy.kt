package com.finsure.mobile.core.designsystem

private val INSIGHT_AMOUNT = Regex("""(?:₹|\$)?\d[\d,]*(?:\.\d+)?%?""")

/** Hide figures inside insight titles and bodies while privacy mode is on. */
fun maskInsightCopy(text: String, masked: Boolean): String {
    if (!masked || text.isEmpty()) return text
    return INSIGHT_AMOUNT.replace(text, "••••")
}
