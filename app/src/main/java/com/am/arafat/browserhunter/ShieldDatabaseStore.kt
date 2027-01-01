package com.am.arafat.browserhunter

import java.io.File

/**
 * Replaces a related set of Shield database files as one recoverable operation.
 * All new contents are staged first; existing files are backed up before promotion.
 * If a rename fails, already-promoted files are removed and backups are restored.
 */
internal object ShieldDatabaseStore {
    fun replaceBatch(
        contents: Map<File, String>,
        rename: (File, File) -> Boolean = { source, target -> source.renameTo(target) }
    ): Boolean {
        if (contents.isEmpty()) return false
        val staged = linkedMapOf<File, File>()
        val backups = linkedMapOf<File, File>()
        val promoted = mutableListOf<File>()
        try {
            for ((target, content) in contents) {
                val parent = target.parentFile ?: return false
                if (!parent.exists() && !parent.mkdirs()) return false
                val temp = File(parent, target.name + ".txn")
                if (temp.exists() && !temp.delete()) return false
                temp.writeText(content, Charsets.UTF_8)
                staged[target] = temp
            }
            for (target in contents.keys) {
                if (target.exists()) {
                    val backup = File(target.parentFile, target.name + ".bak")
                    if (backup.exists() && !backup.delete()) {
                        // A previous transaction's backup could not be cleared.
                        // Restore every target already moved by this transaction.
                        restore(backups, rename)
                        return false
                    }
                    if (!rename(target, backup)) {
                        restore(backups, rename)
                        return false
                    }
                    backups[target] = backup
                }
            }
            for ((target, temp) in staged) {
                if (!rename(temp, target)) {
                    promoted.forEach { it.delete() }
                    restore(backups, rename)
                    return false
                }
                promoted.add(target)
            }
            backups.values.forEach { it.delete() }
            return true
        } catch (_: Exception) {
            promoted.forEach { it.delete() }
            restore(backups, rename)
            return false
        } finally {
            staged.values.forEach { if (it.exists()) it.delete() }
        }
    }

    private fun restore(backups: Map<File, File>, rename: (File, File) -> Boolean) {
        for ((target, backup) in backups.entries.toList().asReversed()) {
            if (backup.exists()) {
                if (target.exists()) target.delete()
                rename(backup, target)
            }
        }
    }
}
