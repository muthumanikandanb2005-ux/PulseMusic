package com.manikandan.data.parser

internal fun formatDurationMmSs(seconds: Int?): String {
    if (seconds == null || seconds < 0) return ""
    val mins = seconds / 60
    val secs = seconds % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
