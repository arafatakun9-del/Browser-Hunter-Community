package com.am.arafat.browserhunter

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import java.net.InetAddress
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * On-demand diagnostics based on supported Android network APIs and ordinary
 * HTTPS requests. It never fabricates throughput, packet-loss or ISP values.
 */
internal object InternetDiagnostics {
    data class Probe(val host: String, val responseCode: Int?, val elapsedMs: Long?, val error: String?)

    data class DiagnosticReport(
        val networkType: String,
        val validated: Boolean?,
        val metered: Boolean?,
        val vpn: Boolean?,
        val dnsServers: List<String>,
        val ipv4Addresses: List<String>,
        val ipv6Addresses: List<String>,
        val signalStrengthValue: Int?,
        val dnsLookupMs: Long?,
        val dnsError: String?,
        val probes: List<Probe>,
        val full: Boolean
    )

    fun inspect(context: Context, full: Boolean): DiagnosticReport {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork
        val capabilities = network?.let(connectivity::getNetworkCapabilities)
        val properties = network?.let(connectivity::getLinkProperties)
        val networkType = when {
            capabilities == null -> "Disconnected / unavailable"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Other network"
        }
        val dnsServers = properties?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
        val addresses = properties?.linkAddresses.orEmpty().mapNotNull { it.address.hostAddress }
        val ipv4 = addresses.filterNot { it.contains(':') }
        val ipv6 = addresses.filter { it.contains(':') }
        val signal = if (Build.VERSION.SDK_INT >= 29) capabilities?.signalStrength?.takeIf { it != Int.MIN_VALUE } else null

        var dnsMs: Long? = null
        var dnsError: String? = null
        try {
            val start = SystemClock.elapsedRealtime()
            InetAddress.getAllByName("www.cloudflare.com")
            dnsMs = (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L)
        } catch (error: Exception) {
            dnsError = error.javaClass.simpleName
        }

        val targets = if (full) listOf(
            "www.cloudflare.com" to "/cdn-cgi/trace",
            "www.google.com" to "/generate_204",
            "www.wikipedia.org" to "/"
        ) else listOf("www.cloudflare.com" to "/cdn-cgi/trace")
        val probes = targets.map { (host, path) -> probe(host, path) }
        return DiagnosticReport(
            networkType,
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            if (network == null) null else connectivity.isActiveNetworkMetered,
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            dnsServers, ipv4, ipv6, signal, dnsMs, dnsError, probes, full
        )
    }

    private fun probe(host: String, path: String): Probe {
        var connection: HttpsURLConnection? = null
        return try {
            val start = SystemClock.elapsedRealtime()
            connection = URL("https://$host$path").openConnection() as HttpsURLConnection
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            connection.setRequestProperty("Range", "bytes=0-0")
            connection.connect()
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            stream?.use { it.read() }
            Probe(host, code, (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L), null)
        } catch (error: Exception) {
            Probe(host, null, null, error.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    fun format(report: DiagnosticReport): String = buildString {
        append(if (report.full) "FULL DIAGNOSTICS" else "QUICK TEST")
        append("\nNetwork: ").append(report.networkType)
        append("\nInternet validated by Android: ").append(report.validated?.let { if (it) "Yes" else "No" } ?: "Unknown")
        append("\nMetered connection: ").append(report.metered?.let { if (it) "Yes" else "No" } ?: "Unknown")
        append("\nVPN: ").append(report.vpn?.let { if (it) "Yes" else "No" } ?: "Unknown")
        append("\nDNS servers: ").append(report.dnsServers.takeIf { it.isNotEmpty() }?.joinToString() ?: "Not exposed")
        append("\nLocal IPv4: ").append(report.ipv4Addresses.takeIf { it.isNotEmpty() }?.joinToString() ?: "Not exposed")
        append("\nLocal IPv6: ").append(report.ipv6Addresses.takeIf { it.isNotEmpty() }?.joinToString() ?: "Not exposed")
        append("\nSignal strength (Android-reported, bearer-specific units): ")
        append(report.signalStrengthValue?.toString() ?: "Not exposed by this network/device")
        append("\nDNS lookup (www.cloudflare.com): ")
        append(report.dnsLookupMs?.let { "$it ms" } ?: "Failed / unavailable (" + (report.dnsError ?: "unknown") + ")")
        append("\nHTTPS reachability:")
        if (report.probes.isEmpty()) append("\n• No endpoint result")
        report.probes.forEach { probe ->
            append("\n• ").append(probe.host).append(": ")
            if (probe.responseCode != null) {
                append("HTTP ").append(probe.responseCode).append(" in ").append(probe.elapsedMs).append(" ms")
            } else {
                append("Failed / unavailable (").append(probe.error ?: "unknown").append(')')
            }
        }
        append("\n\nNot measured: download/upload throughput, packet loss, jitter, or ISP identity. No estimate is substituted for a measurement.")
        append("\nFor throughput, use the official Cloudflare Speed Test button in Internet Center.")
    }
}
