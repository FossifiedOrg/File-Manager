package org.fossified.filemanager.core.common

import java.util.Locale

/**
 * Pure Kotlin SI (base-1000) byte size formatter matching Android 8+ storage reporting.
 */
object ByteSizeFormatter {
    private const val KB = 1_000L
    private const val MB = 1_000_000L
    private const val GB = 1_000_000_000L
    private const val TB = 1_000_000_000_000L

    fun format(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        return when {
            safeBytes < KB -> "$safeBytes B"
            safeBytes < MB -> formatUnit(safeBytes.toDouble() / KB, "KB")
            safeBytes < GB -> formatUnit(safeBytes.toDouble() / MB, "MB")
            safeBytes < TB -> formatUnit(safeBytes.toDouble() / GB, "GB")
            else -> formatUnit(safeBytes.toDouble() / TB, "TB")
        }
    }

    /** Formats capacity values without trailing `.00` decimals (e.g., `64 GB`, `20.01 GB`). */
    fun formatCapacity(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        val (value, unit) = when {
            safeBytes < KB -> return "$safeBytes B"
            safeBytes < MB -> (safeBytes.toDouble() / KB) to "KB"
            safeBytes < GB -> (safeBytes.toDouble() / MB) to "MB"
            safeBytes < TB -> (safeBytes.toDouble() / GB) to "GB"
            else -> (safeBytes.toDouble() / TB) to "TB"
        }
        val rounded = String.format(Locale.US, "%.2f", value)
        val trimmed = rounded.trimEnd('0').trimEnd('.')
        return "$trimmed $unit"
    }

    private fun formatUnit(value: Double, unit: String): String {
        return if (value >= 100.0) {
            String.format(Locale.US, "%.0f %s", value, unit)
        } else if (value >= 10.0) {
            String.format(Locale.US, "%.1f %s", value, unit)
        } else {
            String.format(Locale.US, "%.2f %s", value, unit)
        }
    }
}
