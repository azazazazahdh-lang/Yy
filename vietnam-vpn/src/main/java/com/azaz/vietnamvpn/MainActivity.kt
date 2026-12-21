package com.azaz.vietnamvpn

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.system.measureTimeMillis

private const val VPN_GATE_API = "https://www.vpngate.net/api/iphone/"
private const val MAX_TESTED_RELAYS = 24

private data class VietnamRelay(
    val host: String,
    val ip: String,
    val pingMs: Int,
    val reportedSpeedBps: Long,
    val ovpnBase64: String,
    val measuredPingMs: Int? = null
) {
    val speedMbps: Double get() = reportedSpeedBps / 1_000_000.0
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                VietnamVpnScreen()
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun VietnamVpnScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var relays by remember { mutableStateOf<List<VietnamRelay>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Busca relays comunitarios gratuitos ubicados en Vietnam.") }
    var lastUpdated by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Vietnam VPN Gratis", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Solo muestra servidores VPN Gate identificados en Vietnam (VN).")
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "Aviso: son relays voluntarios, no un proveedor comercial. El operador del relay puede observar metadatos; no uses esta VPN para banca, contraseñas ni datos sensibles. Requiere OpenVPN for Android para importar y conectar el perfil.",
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            message = "Consultando relays de Vietnam y midiendo latencia desde este dispositivo…"
                            try {
                                val result = fetchVietnamRelays()
                                relays = result
                                lastUpdated = java.text.SimpleDateFormat(
                                    "HH:mm:ss",
                                    java.util.Locale.getDefault()
                                ).format(java.util.Date())
                                message = if (result.isEmpty()) {
                                    "VPN Gate no publicó relays activos de Vietnam en esta consulta. Inténtalo más tarde."
                                } else {
                                    "Ordenados por latencia medida desde tu teléfono; si no responde la prueba, se usa el ping reportado por VPN Gate."
                                }
                            } catch (error: Exception) {
                                message = "No se pudo consultar VPN Gate: ${error.message ?: "error de red"}"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Buscar y probar servidores")
                    }
                }
            }
            item {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (lastUpdated.isNotBlank()) Text("Última búsqueda: $lastUpdated")
            }
            items(relays, key = { it.host }) { relay ->
                Card {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("🇻🇳  ${relay.host}", fontWeight = FontWeight.Bold)
                        Text("IP: ${relay.ip}")
                        Text(
                            "Latencia: ${relay.measuredPingMs?.let { "$it ms (medida aquí)" } ?: "${relay.pingMs} ms (reportada)"}"
                        )
                        Text("Velocidad reportada: ${"%.2f".format(relay.speedMbps)} Mbps")
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        val config = android.util.Base64.decode(
                                            relay.ovpnBase64,
                                            android.util.Base64.DEFAULT
                                        )
                                        val profileDir = File(context.cacheDir, "profiles").apply { mkdirs() }
                                        val profile = File(profileDir, "Vietnam-${relay.host}.ovpn")
                                        profile.writeBytes(config)
                                        val uri: Uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.files",
                                            profile
                                        )
                                        val openProfile = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/x-openvpn-profile")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(openProfile, "Importar perfil en OpenVPN")
                                        )
                                    } catch (_: ActivityNotFoundException) {
                                        message = "Instala OpenVPN for Android y vuelve a importar el perfil."
                                    } catch (error: Exception) {
                                        message = "No se pudo abrir el perfil: ${error.message ?: "error"}"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Importar en OpenVPN")
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchVietnamRelays(): List<VietnamRelay> = withContext(Dispatchers.IO) {
    val connection = (URL(VPN_GATE_API).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "VietnamVpnGratis/1.0")
    }
    val csv = try {
        if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        connection.disconnect()
    }

    val candidates = csv.lineSequence()
        .drop(2)
        .filter { it.isNotBlank() && !it.startsWith("*") }
        .mapNotNull { line ->
            val columns = parseCsvLine(line)
            if (columns.size < 15 || !columns[6].equals("VN", ignoreCase = true)) return@mapNotNull null
            val host = columns[1].trim()
            val profile = columns.last().trim()
            val speed = columns[4].trim().toLongOrNull() ?: 0L
            if (host.isBlank() || profile.isBlank()) return@mapNotNull null
            VietnamRelay(
                host = host,
                ip = host,
                pingMs = columns[3].trim().toIntOrNull() ?: 9999,
                reportedSpeedBps = speed,
                ovpnBase64 = profile
            )
        }
        .sortedByDescending { it.reportedSpeedBps }
        .take(MAX_TESTED_RELAYS)
        .toList()

    val semaphore = Semaphore(8)
    coroutineScope {
        candidates.map { relay ->
            async {
                semaphore.withPermit {
                    val ping = measureTcpPing(relay.host, 443, 1800)
                    relay.copy(measuredPingMs = ping.takeIf { it > 0 })
                }
            }
        }.awaitAll()
    }.sortedWith(
        compareBy<VietnamRelay> { it.measuredPingMs == null }
            .thenBy { it.measuredPingMs ?: it.pingMs }
            .thenByDescending { it.reportedSpeedBps }
    )
}

private fun measureTcpPing(host: String, port: Int, timeoutMs: Int): Int {
    return try {
        Socket().use { socket ->
            measureTimeMillis {
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }.toInt().coerceAtLeast(1)
        }
    } catch (_: Exception) {
        -1
    }
}

private fun parseCsvLine(line: String): List<String> {
    val fields = mutableListOf<String>()
    val current = StringBuilder()
    var quoted = false
    var index = 0
    while (index < line.length) {
        when (val char = line[index]) {
            '"' -> {
                if (quoted && index + 1 < line.length && line[index + 1] == '"') {
                    current.append('"')
                    index++
                } else {
                    quoted = !quoted
                }
            }
            ',' -> if (quoted) current.append(char) else {
                fields += current.toString()
                current.setLength(0)
            }
            else -> current.append(char)
        }
        index++
    }
    fields += current.toString()
    return fields
}
