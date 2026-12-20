package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.system.measureTimeMillis

class ProxyScannerService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    data class ScanResult(
        val nodes: List<ProxyNode>,
        val sourcesChecked: List<String>,
        val errorNote: String? = null
    )

    suspend fun fetchPublicIpInfo(proxyNode: ProxyNode? = null): Result<PublicIpInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val httpClient = if (proxyNode != null) {
                val pType = if (proxyNode.protocol == ProxyProtocol.SOCKS5) Proxy.Type.SOCKS else Proxy.Type.HTTP
                OkHttpClient.Builder()
                    .proxy(Proxy(pType, InetSocketAddress(proxyNode.host, proxyNode.port)))
                    .connectTimeout(6, TimeUnit.SECONDS)
                    .readTimeout(6, TimeUnit.SECONDS)
                    .build()
            } else {
                client
            }

            // Primary: ipwho.is returns IP, country, city, ISP without API key
            val geoResult = runCatching {
                val req = Request.Builder()
                    .url("https://ipwho.is/")
                    .header("User-Agent", "VamosCloud/1.0")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val json = JSONObject(resp.body?.string().orEmpty())
                    if (!json.optBoolean("success", true)) error("Geo lookup rejected")
                    PublicIpInfo(
                        ip = json.optString("ip"),
                        country = json.optString("country") + (json.optString("country_code").takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                        city = json.optString("city"),
                        isp = json.optJSONObject("connection")?.optString("isp").orEmpty(),
                        viaProxy = proxyNode != null,
                        checkedAtMillis = System.currentTimeMillis()
                    )
                }
            }.getOrNull()

            if (geoResult != null && geoResult.ip.isNotBlank()) {
                return@runCatching geoResult
            }

            // Fallback: api.ipify.org
            val req = Request.Builder()
                .url("https://api.ipify.org?format=text")
                .header("User-Agent", "VamosCloud/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val ip = resp.body?.string()?.trim().orEmpty()
                PublicIpInfo(
                    ip = ip,
                    country = if (proxyNode != null) proxyNode.country else "Detectada",
                    city = "",
                    isp = "",
                    viaProxy = proxyNode != null,
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
        }
    }

    suspend fun fetchAndMeasureProxies(
        selectedProtocol: ProxyProtocol? = null,
        countryCode: String = "all",
        maxCandidates: Int = 28,
        onProgress: (String) -> Unit = {}
    ): ScanResult = withContext(Dispatchers.IO) {
        val rawCandidates = mutableListOf<ProxyNode>()
        val sourcesOk = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val countryParam = countryCode.ifBlank { "all" }
        val countryLabel = if (countryParam.equals("all", true)) "GLOBAL" else countryParam.uppercase()

        // 1. ProxyScrape HTTP API (works natively with Android VpnService.Builder.setHttpProxy!)
        if (selectedProtocol == null || selectedProtocol == ProxyProtocol.HTTP || selectedProtocol == ProxyProtocol.HTTPS) {
            onProgress("Consultando ProxyScrape API ($countryLabel · HTTP)...")
            runCatching {
                val url = "https://api.proxyscrape.com/v2/?request=displayproxies&protocol=http&timeout=3000&country=$countryParam&ssl=all&anonymity=all"
                val text = fetchText(url)
                val parsed = parseHostPortLines(text, ProxyProtocol.HTTP, "ProxyScrape", countryLabel, 14)
                rawCandidates.addAll(parsed)
                if (parsed.isNotEmpty()) sourcesOk.add("ProxyScrape HTTP (${parsed.size})")
            }.onFailure { errors.add("ProxyScrape HTTP no respondió") }
        }

        // 2. ProxyScrape SOCKS5 API
        if (selectedProtocol == null || selectedProtocol == ProxyProtocol.SOCKS5) {
            onProgress("Consultando ProxyScrape API ($countryLabel · SOCKS5)...")
            runCatching {
                val url = "https://api.proxyscrape.com/v2/?request=displayproxies&protocol=socks5&timeout=3000&country=$countryParam"
                val text = fetchText(url)
                val parsed = parseHostPortLines(text, ProxyProtocol.SOCKS5, "ProxyScrape", countryLabel, 10)
                rawCandidates.addAll(parsed)
                if (parsed.isNotEmpty()) sourcesOk.add("ProxyScrape SOCKS5 (${parsed.size})")
            }.onFailure { errors.add("ProxyScrape SOCKS5 no respondió") }
        }

        // 3. GitHub public proxy list (extra diversity when global)
        if ((selectedProtocol == null || selectedProtocol == ProxyProtocol.HTTP) && countryParam.equals("all", true)) {
            onProgress("Consultando repositorio GitHub de proxies...")
            runCatching {
                val url = "https://raw.githubusercontent.com/TheSpeedX/PROXY-List/master/http.txt"
                val text = fetchText(url)
                val parsed = parseHostPortLines(text, ProxyProtocol.HTTP, "GitHub", "GLOBAL", 8)
                rawCandidates.addAll(parsed)
                if (parsed.isNotEmpty()) sourcesOk.add("GitHub (${parsed.size})")
            }.onFailure { errors.add("GitHub list no respondió") }
        }

        // 4. VPN Gate Public API (with real .ovpn base64 configs!)
        if (selectedProtocol == null || selectedProtocol == ProxyProtocol.VPNGATE) {
            onProgress("Consultando VPN Gate (servidores OpenVPN públicos)...")
            runCatching {
                val url = "https://www.vpngate.net/api/iphone/"
                val text = fetchText(url)
                val parsed = parseVpnGateCsv(text, countryParam, 10)
                rawCandidates.addAll(parsed)
                if (parsed.isNotEmpty()) sourcesOk.add("VPN Gate (${parsed.size})")
            }.onFailure { errors.add("VPN Gate no respondió") }
        }

        val uniqueCandidates = rawCandidates
            .distinctBy { "${it.host}:${it.port}" }
            .take(maxCandidates)

        if (uniqueCandidates.isEmpty()) {
            return@withContext ScanResult(
                nodes = emptyList(),
                sourcesChecked = sourcesOk,
                errorNote = errors.joinToString(" · ").ifBlank { "Sin conexión o sin nodos para $countryLabel" }
            )
        }

        onProgress("Midiendo ping TCP real en ${uniqueCandidates.size} servidores...")

        val semaphore = Semaphore(10)
        val measured = coroutineScope {
            uniqueCandidates.map { node ->
                async {
                    semaphore.withPermit {
                        if (node.protocol == ProxyProtocol.VPNGATE && node.ovpnBase64.isNotBlank()) {
                            // Keep VPN Gate reported ping if TCP probe port 443 is filtered
                            val probe = measureTcpPing(node.host, node.port, timeoutMs = 1400)
                            if (probe > 0) {
                                node.copy(pingMs = probe, isReachable = true)
                            } else {
                                node.copy(isReachable = node.pingMs in 1..2000)
                            }
                        } else {
                            val ping = measureTcpPing(node.host, node.port, timeoutMs = 1700)
                            node.copy(
                                pingMs = if (ping >= 0) ping else 9999,
                                isReachable = ping >= 0
                            )
                        }
                    }
                }
            }.awaitAll()
        }

        val sorted = measured.sortedWith(compareByDescending<ProxyNode> { it.isReachable }.thenBy { it.pingMs })
        ScanResult(
            nodes = sorted,
            sourcesChecked = sourcesOk,
            errorNote = if (errors.isNotEmpty() && sorted.none { it.isReachable }) errors.joinToString(" · ") else null
        )
    }

    suspend fun measureCloudTargetPing(host: String = "cloud.vmoscloud.com", port: Int = 443): Int =
        withContext(Dispatchers.IO) {
            measureTcpPing(host, port, timeoutMs = 2500)
        }

    suspend fun testProxyConnection(node: ProxyNode): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val proxyType = when (node.protocol) {
                ProxyProtocol.SOCKS5 -> Proxy.Type.SOCKS
                else -> Proxy.Type.HTTP
            }
            val proxyClient = OkHttpClient.Builder()
                .proxy(Proxy(proxyType, InetSocketAddress(node.host, node.port)))
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder().url("https://api.ipify.org?format=text").build()
            var ipBody = ""
            val elapsed = measureTimeMillis {
                proxyClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    ipBody = resp.body?.string()?.trim().orEmpty()
                }
            }
            "IP verificada por proxy: $ipBody (${elapsed} ms)"
        }
    }

    private fun fetchText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VamosCloud/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    private fun parseHostPortLines(
        text: String,
        protocol: ProxyProtocol,
        source: String,
        defaultCountry: String,
        limit: Int
    ): List<ProxyNode> {
        return text.lineSequence()
            .map { it.trim() }
            .filter { it.contains(":") && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split(":")
                if (parts.size < 2) return@mapNotNull null
                val host = parts[0].trim()
                val port = parts[1].trim().toIntOrNull() ?: return@mapNotNull null
                if (host.isEmpty() || port !in 1..65535) return@mapNotNull null
                ProxyNode(
                    id = "${protocol.name}_$host:$port",
                    host = host,
                    port = port,
                    country = defaultCountry,
                    protocol = protocol,
                    source = source,
                    pingMs = 9999,
                    isReachable = false
                )
            }
            .take(limit)
            .toList()
    }

    private fun parseVpnGateCsv(csv: String, countryFilter: String, limit: Int): List<ProxyNode> {
        return csv.lineSequence()
            .drop(2)
            .filter { it.isNotBlank() && !it.startsWith("*") }
            .mapNotNull { line ->
                val cols = line.split(",")
                if (cols.size < 15) return@mapNotNull null
                val host = cols[1].trim()
                val countryLong = cols[5].trim().ifBlank { cols[6].trim() }
                val countryShort = cols[6].trim().ifBlank { "GLOBAL" }
                if (!countryFilter.equals("all", true) && !countryShort.equals(countryFilter, true)) {
                    return@mapNotNull null
                }
                val pingVal = cols[3].trim().toIntOrNull() ?: 9999
                val ovpnB64 = cols.lastOrNull()?.trim().orEmpty()
                if (host.isEmpty()) return@mapNotNull null
                ProxyNode(
                    id = "VPNGATE_$host:443",
                    host = host,
                    port = 443,
                    country = "$countryShort · ${countryLong.take(12)}",
                    protocol = ProxyProtocol.VPNGATE,
                    source = "VPN Gate",
                    pingMs = pingVal,
                    isReachable = true,
                    ovpnBase64 = ovpnB64
                )
            }
            .take(limit)
            .toList()
    }

    private fun measureTcpPing(host: String, port: Int, timeoutMs: Int): Int {
        return try {
            Socket().use { socket ->
                val elapsed = measureTimeMillis {
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                elapsed.toInt().coerceAtLeast(1)
            }
        } catch (_: Exception) {
            -1
        }
    }
}
