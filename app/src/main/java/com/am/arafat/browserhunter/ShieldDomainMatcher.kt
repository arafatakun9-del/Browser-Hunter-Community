package com.am.arafat.browserhunter

import java.util.Collections
import java.util.HashSet
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Immutable in-memory Shield index. Request-thread verdicts are memoized in a
 * small bounded cache so repeated third-party hosts become O(1) lookups.
 * The rules snapshot is never mutated after publication.
 */
internal class ShieldDomainIndex(
    threatDomains: Set<String>,
    adDomains: Set<String>,
    val version: Long
) {
    private val threatRules: Set<String> = Collections.unmodifiableSet(HashSet(threatDomains))
    private val adRules: Set<String> = Collections.unmodifiableSet(HashSet(adDomains))
    private val verdictCache = ConcurrentHashMap<String, Int>(512)
    private val cacheOrder = java.util.ArrayDeque<String>()
    private val cacheLock = Any()

    val threatCount: Int get() = threatRules.size
    val adCount: Int get() = adRules.size
    internal val cachedHostCount: Int get() = verdictCache.size

    fun isThreat(host: String): Boolean = (verdict(host) and THREAT_BIT) != 0
    fun isAd(host: String): Boolean = (verdict(host) and AD_BIT) != 0

    private fun verdict(host: String): Int {
        val candidate = host.trim().trimEnd('.').lowercase(Locale.ROOT)
        // DNS host names are limited to 253 octets. Reject malformed oversized
        // inputs before they can occupy entries in the bounded request cache.
        if (candidate.isEmpty() || candidate.length > MAX_HOST_LENGTH ||
            candidate.startsWith(".") || candidate.contains("..")) return 0
        verdictCache[candidate]?.let { return it }

        val computed = (if (ShieldDomainMatcher.matches(candidate, threatRules)) THREAT_BIT else 0) or
            (if (ShieldDomainMatcher.matches(candidate, adRules)) AD_BIT else 0)

        // Only cache misses take this lock. The hot path is a concurrent map read.
        synchronized(cacheLock) {
            verdictCache[candidate]?.let { return it }
            while (verdictCache.size >= MAX_CACHE_ENTRIES) {
                val oldest = cacheOrder.pollFirst() ?: break
                verdictCache.remove(oldest)
            }
            verdictCache[candidate] = computed
            cacheOrder.addLast(candidate)
        }
        return computed
    }

    companion object {
        internal const val MAX_CACHE_ENTRIES = 4096
        internal const val MAX_HOST_LENGTH = 253
        private const val THREAT_BIT = 1
        private const val AD_BIT = 2
    }
}

/** Exact-host and subdomain matching with DNS label boundaries. */
internal object ShieldDomainMatcher {
    fun matches(host: String, rules: Set<String>): Boolean {
        var candidate = host.trim().trimEnd('.').lowercase(Locale.ROOT)
        if (candidate.isEmpty()) return false
        while (candidate.isNotEmpty()) {
            if (rules.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }
}
