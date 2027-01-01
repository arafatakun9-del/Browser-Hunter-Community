package com.am.arafat.browserhunter

import java.net.IDN
import java.util.Locale

/**
 * Conservative parser for the supported URLhaus hosts, Phishing Army domains,
 * and AdGuard/Adblock host-list formats. Unsupported rules are ignored rather
 * than broadened into potentially disruptive parent-domain blocks.
 */
internal object ShieldFeedParser {
    private const val MAX_DOMAINS = 250000
    private val domainPattern = Regex(
        "(?=.{1,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}"
    )

    fun parse(content: String): Set<String> {
        val result = LinkedHashSet<String>()
        for (raw in content.lineSequence()) {
            if (result.size >= MAX_DOMAINS) break
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("!") || line.startsWith("#") ||
                line.startsWith("[") || line.startsWith("@@")) continue

            when {
                line.startsWith("||") -> {
                    val rule = line.removePrefix("||")
                        .substringBefore('^').substringBefore('$').substringBefore('/')
                    addIfValid(rule, result)
                }
                isHostsEntry(line) -> {
                    val fields = line.substringBefore(" #").split(Regex("\\s+"))
                    // Hosts files can map one address to multiple aliases.
                    fields.drop(1).forEach { addIfValid(it, result) }
                }
                else -> {
                    // Canonical domains-only feeds may carry a trailing comment.
                    val candidate = line.substringBefore(" #").trim()
                    if (!candidate.contains(Regex("\\s"))) addIfValid(candidate, result)
                }
            }
        }
        return result
    }

    private fun isHostsEntry(line: String): Boolean {
        val first = line.split(Regex("\\s+"), limit = 2).firstOrNull().orEmpty().lowercase(Locale.ROOT)
        return first == "0.0.0.0" || first == "127.0.0.1" ||
            first == "::" || first == "::1" || first.matches(Regex("127(?:\\.[0-9]{1,3}){3}"))
    }

    private fun addIfValid(raw: String, result: MutableSet<String>) {
        val candidate = raw.trim().trimEnd('.')
        if (candidate.isEmpty() || candidate == "localhost" ||
            candidate == "localhost.localdomain" || candidate == "broadcasthost") return
        val ascii = try {
            IDN.toASCII(candidate, IDN.USE_STD3_ASCII_RULES).lowercase(Locale.ROOT)
        } catch (_: IllegalArgumentException) {
            return
        }
        if (domainPattern.matches(ascii)) result.add(ascii)
    }
}
