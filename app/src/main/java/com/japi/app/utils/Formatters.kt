package com.japi.app.utils

import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes < 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var i = 0
    while (value >= 1024 && i < units.lastIndex) {
        value /= 1024
        i++
    }
    return if (i == 0) "$bytes B" else String.format(Locale.getDefault(), "%.2f %s", value, units[i])
}

fun fmt(value: Double, digits: Int = 1): String =
    String.format(Locale.getDefault(), "%.${digits}f", value)

fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val days = totalSeconds / 86_400
    val hours = (totalSeconds % 86_400) / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    val time = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    return if (days > 0) "${days}d $time" else time
}

fun formatDateTime(ms: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(Date(ms))
