package com.am.arafat.browserhunter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InternetDiagnosticsTest {
    @Test
    fun reportClearlySeparatesObservedValuesFromUnavailableMetrics() {
        val report = InternetDiagnostics.DiagnosticReport(
            networkType = "Wi-Fi", validated = true, metered = false, vpn = false,
            dnsServers = listOf("192.0.2.1"), ipv4Addresses = listOf("192.0.2.10"),
            ipv6Addresses = emptyList(), signalStrengthValue = null, dnsLookupMs = 17L, dnsError = null,
            probes = listOf(InternetDiagnostics.Probe("www.cloudflare.com", 200, 43L, null)),
            full = false
        )
        val formatted = InternetDiagnostics.format(report)
        assertTrue(formatted.contains("Network: Wi-Fi"))
        assertTrue(formatted.contains("DNS lookup (www.cloudflare.com): 17 ms"))
        assertTrue(formatted.contains("HTTP 200 in 43 ms"))
        assertTrue(formatted.contains("Signal strength (Android-reported, bearer-specific units): Not exposed"))
        assertTrue(formatted.contains("Not measured: download/upload throughput, packet loss, jitter, or ISP identity"))
        assertFalse(formatted.contains("Packet loss: 0%"))
        assertFalse(formatted.contains("Download speed: 0"))
    }

    @Test
    fun unavailableMeasurementsAreNotPresentedAsZero() {
        val report = InternetDiagnostics.DiagnosticReport(
            networkType = "Disconnected / unavailable", validated = null, metered = null, vpn = null,
            dnsServers = emptyList(), ipv4Addresses = emptyList(), ipv6Addresses = emptyList(),
            signalStrengthValue = null, dnsLookupMs = null, dnsError = "UnknownHostException",
            probes = listOf(InternetDiagnostics.Probe("www.cloudflare.com", null, null, "UnknownHostException")),
            full = true
        )
        val formatted = InternetDiagnostics.format(report)
        assertTrue(formatted.contains("Unknown"))
        assertTrue(formatted.contains("Not exposed"))
        assertTrue(formatted.contains("Failed / unavailable"))
        assertFalse(formatted.contains("0 ms"))
    }
}
