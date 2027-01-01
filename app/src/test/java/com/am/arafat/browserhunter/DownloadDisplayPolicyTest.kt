package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadDisplayPolicyTest {
    @Test fun progressIsUnknownUntilTotalSizeIsKnown() {
        assertNull(DownloadDisplayPolicy.progressPercent(512, -1))
        assertEquals("512 B downloaded • total size unknown", DownloadDisplayPolicy.progressText(512, 0))
    }

    @Test fun progressIsClampedToTheValidRange() {
        assertEquals(0, DownloadDisplayPolicy.progressPercent(-10, 100))
        assertEquals(50, DownloadDisplayPolicy.progressPercent(50, 100))
        assertEquals(100, DownloadDisplayPolicy.progressPercent(150, 100))
    }

    @Test fun byteFormattingUsesReadableBinaryUnits() {
        assertEquals("0 B", DownloadDisplayPolicy.formatBytes(0))
        assertEquals("1.0 KB", DownloadDisplayPolicy.formatBytes(1024))
        assertEquals("1.0 MB", DownloadDisplayPolicy.formatBytes(1024L * 1024L))
        assertEquals("Unknown size", DownloadDisplayPolicy.formatBytes(-1))
    }
}
