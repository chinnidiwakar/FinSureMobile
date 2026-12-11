package com.finsure.mobile.core.util

enum class NetWorthTimeframe(val label: String, val months: Long?) {
    ONE_MONTH("1M", 1),
    THREE_MONTHS("3M", 3),
    SIX_MONTHS("6M", 6),
    ONE_YEAR("1Y", 12),
    ALL("ALL", null),
}
