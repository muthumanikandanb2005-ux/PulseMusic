package com.pulse.music.extension

internal fun formatCountWithCommas(count: Number?): String {
    if (count == null) return "0"
    val raw = count.toLong().toString()
    val negative = raw.startsWith("-")
    val digits = if (negative) raw.substring(1) else raw
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return if (negative) "-$grouped" else grouped
}
