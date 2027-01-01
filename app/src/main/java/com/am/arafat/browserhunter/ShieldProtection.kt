package com.am.arafat.browserhunter

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.concurrent.Executors

/**
 * Shield feeds are checked on app open and, when the user opts in, by a
 * network-constrained WorkManager task. No always-running service is used.
 */
object ShieldProtection {
    private const val PREFS = "browser_hunter_data"
    private const val LAST_CHECK_DAY = "shield_last_check_epoch_day"
    private const val MAX_SOURCE_BYTES = 5 * 1024 * 1024
    private const val MAX_DATABASE_BYTES = ShieldDatabaseBudget.MAX_DATABASE_BYTES
    private const val MAX_DOMAINS = 250000
    private val executor = Executors.newSingleThreadExecutor()

    private data class Feed(val url: String, val isThreatFeed: Boolean)

    private val feeds = listOf(
        Feed("https://urlhaus.abuse.ch/downloads/hostfile/", true),
        Feed("https://phishing.army/download/phishing_army_blocklist.txt", true),
        Feed("https://adguardteam.github.io/HostlistsRegistry/assets/filter_1.txt", false)
    )

    /** Called once from Activity creation. Offline launches make no request and are not recorded. */
    fun checkOnAppOpen(context: Context) {
        val app = context.applicationContext
        if (!hasInternet(app)) return
        val today = localDayKey()
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!ShieldUpdatePolicy.shouldCheck(prefs.getLong(LAST_CHECK_DAY, Long.MIN_VALUE), today, true)) return
        executor.execute { updateFeeds(app, today) }
    }

    /** WorkManager entry point. The worker runs only when its network constraint is met. */
    internal fun updateForBackground(context: Context): Boolean {
        val app = context.applicationContext
        if (!hasInternet(app)) return false
        return updateFeeds(app, localDayKey())
    }

    /** User-triggered update. It also runs only while the app is open and connected. */
    fun updateNow(context: Context, onComplete: ((Boolean) -> Unit)? = null) {
        val app = context.applicationContext
        if (!hasInternet(app)) {
            onComplete?.invoke(false)
            return
        }
        executor.execute {
            val success = updateFeeds(app, localDayKey())
            onComplete?.let { callback ->
                android.os.Handler(android.os.Looper.getMainLooper()).post { callback(success) }
            }
        }
    }

    // Calendar is available on the app's minSdk (24); java.time is not.
    private fun localDayKey(): Long {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.YEAR) * 366L + calendar.get(Calendar.DAY_OF_YEAR)
    }

    private fun hasInternet(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Returns true only if every configured source completed a valid check.
     * A partial failure leaves the previous database intact and allows retry
     * on the next app launch. Identical content is not rewritten.
     */
    @Synchronized
    private fun updateFeeds(context: Context, checkedDay: Long): Boolean {
        val merged = LinkedHashSet<String>()
        val threatDomains = LinkedHashSet<String>()
        val adDomains = LinkedHashSet<String>()
        var successfulSources = 0

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val sourceSnapshots = ArrayList<Set<String>>(feeds.size)
        val validators = ArrayList<Pair<String?, String?>>(feeds.size)

        for ((index, feed) in feeds.withIndex()) {
            var connection: HttpURLConnection? = null
            try {
                val cached = readDomains(File(context.filesDir, "shield/source_$index.txt"))
                connection = (URL(feed.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 18000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "BrowserHunter/2.0 (local threat-list updater)")
                    prefs.getString("shield_feed_${index}_etag", null)?.let { setRequestProperty("If-None-Match", it) }
                    prefs.getString("shield_feed_${index}_last_modified", null)?.let { setRequestProperty("If-Modified-Since", it) }
                }
                val status = connection.responseCode
                val parsed = if (status in 200..299) {
                    val bytes = connection.inputStream.use { it.readBytesLimited(MAX_SOURCE_BYTES) }
                    parseDomains(bytes.toString(Charsets.UTF_8))
                } else emptySet()
                val resolved = ShieldFeedCachePolicy.resolve(status, parsed, cached) ?: return false
                sourceSnapshots.add(resolved)
                validators.add(
                    (connection.getHeaderField("ETag") ?: prefs.getString("shield_feed_${index}_etag", null)) to
                    (connection.getHeaderField("Last-Modified") ?: prefs.getString("shield_feed_${index}_last_modified", null))
                )
                merged.addAll(resolved)
                if (feed.isThreatFeed) threatDomains.addAll(resolved) else adDomains.addAll(resolved)
                successfulSources++
            } catch (_: Exception) {
                return false
            } finally {
                connection?.disconnect()
            }
        }

        if (successfulSources != feeds.size || merged.isEmpty() || threatDomains.isEmpty() || adDomains.isEmpty()) return false
        val dir = File(context.filesDir, "shield")
        if (!dir.exists() && !dir.mkdirs()) return false
        // Keep only the three canonical source snapshots on disk. The old merged
        // hosts/threats/ads files duplicated the same domains and multiplied storage.
        val sourceContents = sourceSnapshots.map { domains ->
            domains.sorted().joinToString("\n", postfix = "\n")
        }
        if (!ShieldDatabaseBudget.withinLimit(sourceContents)) return false

        // These derived files are no longer read by Browser Hunter; remove legacy
        // copies before promoting the compact source-only database.
        for (legacyName in listOf("hosts.txt", "threats.txt", "ads.txt")) {
            val legacy = File(dir, legacyName)
            if (legacy.exists() && !legacy.delete()) return false
        }

        val databaseFiles = linkedMapOf<File, String>()
        for ((index, content) in sourceContents.withIndex()) {
            databaseFiles[File(dir, "source_$index.txt")] = content
        }
        // The combined UTF-8 payload of all active source files is capped at 6 MiB.
        // Transaction staging files are temporary and removed after promotion.
        if (!ShieldDatabaseStore.replaceBatch(databaseFiles)) return false

        val editor = prefs.edit()
            .putLong("shield_last_update", System.currentTimeMillis())
            .putInt("shield_source_count", successfulSources)
            .putInt("shield_domain_count", merged.size.coerceAtMost(MAX_DOMAINS))
            .putLong(LAST_CHECK_DAY, checkedDay)
        for ((index, validator) in validators.withIndex()) {
            if (validator.first != null) editor.putString("shield_feed_${index}_etag", validator.first)
            if (validator.second != null) editor.putString("shield_feed_${index}_last_modified", validator.second)
            editor.putInt("shield_source_domains_${index}", sourceSnapshots[index].size)
        }
        editor.apply()
        return true
    }

    private fun parseDomains(content: String): Set<String> = ShieldFeedParser.parse(content)

    private fun InputStream.readBytesLimited(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > limit) throw IllegalStateException("Source exceeds size limit")
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    fun domains(context: Context): Set<String> =
        (0..2).flatMap { sourceDomains(context, it) }.toSet()

    /** Individual validated source snapshot: 0 URLhaus, 1 phishing.army, 2 AdGuard. */
    fun sourceDomains(context: Context, sourceIndex: Int): Set<String> {
        require(sourceIndex in 0..2)
        if (!sourceDatabaseWithinBudget(context)) return emptySet()
        return readDomains(File(context.filesDir, "shield/source_$sourceIndex.txt"))
    }

    // Only URLhaus and phishing.army entries count as known-threat signals.
    fun threatDomains(context: Context): Set<String> =
        (0..1).flatMap { sourceDomains(context, it) }.toSet()

    // AdGuard host-based blocking rules are kept separate from malware/phishing verdicts.
    fun adDomains(context: Context): Set<String> = sourceDomains(context, 2)

    private fun sourceDatabaseWithinBudget(context: Context): Boolean {
        val dir = File(context.filesDir, "shield")
        var total = 0L
        for (index in 0..2) {
            val file = File(dir, "source_$index.txt")
            if (!file.exists()) continue
            val length = file.length()
            if (length > MAX_DATABASE_BYTES - total) return false
            total += length
        }
        return total <= MAX_DATABASE_BYTES
    }

    private fun readDomains(file: File): Set<String> {
        if (!file.exists() || file.length() > MAX_DATABASE_BYTES) return emptySet()
        return try { file.readLines().filter { it.isNotBlank() }.toSet() } catch (_: Exception) { emptySet() }
    }
}

/** Resolves conditional HTTP responses without discarding a validated source snapshot. */
internal object ShieldFeedCachePolicy {
    fun resolve(statusCode: Int, downloaded: Set<String>, cached: Set<String>): Set<String>? =
        when (statusCode) {
            HttpURLConnection.HTTP_NOT_MODIFIED -> cached.takeIf { it.isNotEmpty() }
            in 200..299 -> downloaded.takeIf { it.isNotEmpty() }
            else -> null
        }
}

/** Small pure policy so the once-per-local-day rule can be regression-tested. */
internal object ShieldUpdatePolicy {
    fun shouldCheck(lastSuccessfulDay: Long, today: Long, connected: Boolean): Boolean =
        connected && lastSuccessfulDay != today
}


/** Aggregate UTF-8 size policy for the active on-device Shield source database. */
internal object ShieldDatabaseBudget {
    const val MAX_DATABASE_BYTES = 6L * 1024L * 1024L

    fun totalUtf8Bytes(contents: Iterable<String>): Long {
        var total = 0L
        for (content in contents) {
            val size = content.toByteArray(Charsets.UTF_8).size.toLong()
            if (size > MAX_DATABASE_BYTES - total) return MAX_DATABASE_BYTES + 1L
            total += size
        }
        return total
    }

    fun withinLimit(contents: Iterable<String>): Boolean =
        totalUtf8Bytes(contents) <= MAX_DATABASE_BYTES
}
