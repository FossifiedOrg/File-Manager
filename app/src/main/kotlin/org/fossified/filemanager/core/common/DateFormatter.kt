package org.fossified.filemanager.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Thread-safe timestamp formatter using `java.time` (native on Android 9+ / API 28+).
 */
object DateFormatter {
    private val rowFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM/dd/yyyy, HH:mm", Locale.US)
    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US)

    fun formatTimestamp(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        if (epochMillis <= 0L) return "—"
        return rowFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
    }

    fun formatShortDate(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        if (epochMillis <= 0L) return "—"
        return shortDateFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
    }
}
