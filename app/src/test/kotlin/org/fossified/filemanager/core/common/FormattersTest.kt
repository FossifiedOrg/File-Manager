package org.fossified.filemanager.core.common

import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatsByteSizesWithSiUnits() {
        assertEquals("0 B", ByteSizeFormatter.format(-5L))
        assertEquals("0 B", ByteSizeFormatter.format(0L))
        assertEquals("999 B", ByteSizeFormatter.format(999L))
        assertEquals("277 KB", ByteSizeFormatter.format(277_000L))
        assertEquals("1.25 MB", ByteSizeFormatter.format(1_250_000L))
        assertEquals("20.0 GB", ByteSizeFormatter.format(20_010_000_000L))
    }

    @Test
    fun formatsCapacityWithoutTrailingZeros() {
        assertEquals("64 GB", ByteSizeFormatter.formatCapacity(64_000_000_000L))
        assertEquals("20.01 GB", ByteSizeFormatter.formatCapacity(20_010_000_000L))
        assertEquals("50 GB", ByteSizeFormatter.formatCapacity(50_000_000_000L))
    }

    @Test
    fun formatsTimestampDeterministically() {
        assertEquals("—", DateFormatter.formatTimestamp(0L, ZoneOffset.UTC))
        // 2026-10-27T22:11:00Z
        assertEquals("10/27/2026, 22:11", DateFormatter.formatTimestamp(1_793_139_060_000L, ZoneOffset.UTC))
    }

    @Test
    fun formatsShortDateDeterministically() {
        assertEquals("—", DateFormatter.formatShortDate(0L, ZoneOffset.UTC))
        assertEquals("10/27/2026", DateFormatter.formatShortDate(1_793_139_060_000L, ZoneOffset.UTC))
    }
}
