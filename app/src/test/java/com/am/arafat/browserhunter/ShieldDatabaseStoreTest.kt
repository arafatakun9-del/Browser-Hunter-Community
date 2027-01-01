package com.am.arafat.browserhunter

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldDatabaseStoreTest {
    @Test fun replacesAllDatabaseFilesAfterStaging() {
        val dir = createTempDir(prefix = "shield-store-")
        try {
            val hosts = File(dir, "hosts.txt").apply { writeText("old-host") }
            val ads = File(dir, "ads.txt").apply { writeText("old-ad") }
            assertTrue(ShieldDatabaseStore.replaceBatch(linkedMapOf(
                hosts to "new-host",
                ads to "new-ad"
            )))
            assertEquals("new-host", hosts.readText())
            assertEquals("new-ad", ads.readText())
            assertFalse(File(dir, "hosts.txt.bak").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun restoresPreviousDatabaseWhenPromotionFails() {
        val dir = createTempDir(prefix = "shield-store-rollback-")
        try {
            val hosts = File(dir, "hosts.txt").apply { writeText("trusted-hosts") }
            val ads = File(dir, "ads.txt").apply { writeText("trusted-ads") }
            var calls = 0
            val result = ShieldDatabaseStore.replaceBatch(linkedMapOf(
                hosts to "unvalidated-hosts",
                ads to "unvalidated-ads"
            )) { source, target ->
                calls++
                if (calls == 4) false else source.renameTo(target)
            }
            assertFalse(result)
            assertEquals("trusted-hosts", hosts.readText())
            assertEquals("trusted-ads", ads.readText())
            assertFalse(File(dir, "hosts.txt.bak").exists())
            assertFalse(File(dir, "ads.txt.bak").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun restoresEarlierBackupWhenLaterBackupRenameFails() {
        val dir = createTempDir(prefix = "shield-store-backup-rollback-")
        try {
            val hosts = File(dir, "hosts.txt").apply { writeText("trusted-hosts") }
            val ads = File(dir, "ads.txt").apply { writeText("trusted-ads") }
            var calls = 0
            val result = ShieldDatabaseStore.replaceBatch(linkedMapOf(
                hosts to "new-hosts",
                ads to "new-ads"
            )) { source, target ->
                calls++
                if (calls == 2) false else source.renameTo(target)
            }
            assertFalse(result)
            assertEquals("trusted-hosts", hosts.readText())
            assertEquals("trusted-ads", ads.readText())
            assertFalse(File(dir, "hosts.txt.bak").exists())
            assertFalse(File(dir, "ads.txt.bak").exists())
        } finally {
            dir.deleteRecursively()
        }
    }
}
