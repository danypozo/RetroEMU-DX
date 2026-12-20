package com.example

import org.json.JSONObject
import java.io.File

object SmartFallbackDns : okhttp3.Dns {
    private val staticHostMap = mapOf(
        "raw.githubusercontent.com" to listOf("185.199.108.133", "185.199.109.133", "185.199.110.133", "185.199.111.133"),
        "api.github.com" to listOf("140.82.112.5", "140.82.113.5", "140.82.114.5", "140.82.121.4", "140.82.121.5"),
        "github.com" to listOf("140.82.121.4", "140.82.121.3"),
        "cdn.jsdelivr.net" to listOf("104.16.85.20", "104.16.86.20", "104.16.87.20", "104.16.88.20"),
        "fastly.jsdelivr.net" to listOf("151.101.1.229", "151.101.65.229", "151.101.129.229", "151.101.193.229"),
        "gcore.jsdelivr.net" to listOf("104.18.22.84", "104.18.23.84"),
        "archive.org" to listOf("207.241.224.2", "207.241.228.153"),
        "ia801503.us.archive.org" to listOf("207.241.228.153", "207.241.224.2"),
        "ia601503.us.archive.org" to listOf("207.241.228.153", "207.241.224.2"),
        "es.wikipedia.org" to listOf("208.80.154.224", "91.198.174.192"),
        "en.wikipedia.org" to listOf("208.80.154.224", "91.198.174.192"),
        "wikipedia.org" to listOf("208.80.154.224", "91.198.174.192"),
        "raw.githack.com" to listOf("104.21.73.125", "172.67.199.186"),
        "glcdn.githack.com" to listOf("104.21.73.125", "172.67.199.186"),
        "raw.gitmirror.com" to listOf("104.21.18.219", "172.67.182.164"),
        "ghproxy.net" to listOf("104.21.84.18", "172.67.159.208")
    )

    override fun lookup(hostname: String): List<java.net.InetAddress> {
        val lowerHost = hostname.lowercase()

        // 1. Try system DNS first
        try {
            val systemAddresses = okhttp3.Dns.SYSTEM.lookup(hostname)
            if (systemAddresses.isNotEmpty()) {
                return systemAddresses
            }
        } catch (_: Exception) {}

        // 2. Try hardcoded static fallback IPs for critical retro services
        val staticIps = staticHostMap[lowerHost]
        if (!staticIps.isNullOrEmpty()) {
            val list = mutableListOf<java.net.InetAddress>()
            for (ip in staticIps) {
                try {
                    val addr = java.net.InetAddress.getByAddress(hostname, java.net.InetAddress.getByName(ip).address)
                    list.add(addr)
                } catch (_: Exception) {}
            }
            if (list.isNotEmpty()) return list
        }

        // 3. DNS-over-HTTPS fallback via Cloudflare 1.1.1.1
        try {
            val dohList = resolveViaDoH(hostname)
            if (dohList.isNotEmpty()) return dohList
        } catch (_: Exception) {}

        throw java.net.UnknownHostException("No address associated with hostname $hostname (Smart DNS fallback failed)")
    }

    private fun resolveViaDoH(hostname: String): List<java.net.InetAddress> {
        val list = mutableListOf<java.net.InetAddress>()
        try {
            val url = java.net.URL("https://1.1.1.1/dns-query?name=$hostname&type=A")
            val conn = url.openConnection() as java.net.HttpURLConnection
            conn.setRequestProperty("Accept", "application/dns-json")
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)
                val answers = json.optJSONArray("Answer")
                if (answers != null) {
                    for (i in 0 until answers.length()) {
                        val obj = answers.getJSONObject(i)
                        val ip = obj.optString("data")
                        if (ip.isNotBlank() && ip.contains(".")) {
                            try {
                                val rawBytes = java.net.InetAddress.getByName(ip).address
                                list.add(java.net.InetAddress.getByAddress(hostname, rawBytes))
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return list
    }
}

sealed class BoxartScrapeResult {
    data class AlreadyExists(val file: File) : BoxartScrapeResult()
    data class Downloaded(val file: File, val matchedName: String, val matchedUrl: String) : BoxartScrapeResult()
    data class NotFound(val rom: RomItem, val attemptedUrls: List<String>, val reason: String) : BoxartScrapeResult()
}

data class BoxartSearchResult(
    val title: String,
    val imageUrl: String,
    val systemTag: String,
    val isRecommended: Boolean = false,
    val score: Int = 0,
    val matchReason: String? = null,
    val mediaType: String = "BOXART", // "BOXART", "WHEEL", "VIDEO", "DESCRIPTION"
    val contentText: String? = null,
    val previewImageUrl: String? = null,
    val isLocal: Boolean = false,
    val durationSeconds: Int = 0,
    val durationText: String? = null
)
