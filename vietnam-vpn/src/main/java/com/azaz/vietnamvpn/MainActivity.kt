package com.azaz.vietnamvpn

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import de.blinkt.openvpn.api.IOpenVPNAPIService
import de.blinkt.openvpn.api.IOpenVPNStatusCallback
import android.os.RemoteException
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
    private var vpnApi: IOpenVPNAPIService? = null
    private var isVpnApiBound = false
    private var pendingConfig: String? = null
    private var permissionStage = PermissionStage.NONE
    private var connectionStatus by mutableStateOf("Desconectada")

    private enum class PermissionStage { NONE, API, VPN }

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val completedStage = permissionStage
            permissionStage = PermissionStage.NONE
            when (completedStage) {
                PermissionStage.API -> {
                    if (result.resultCode == RESULT_OK) requestVpnPermission()
                    else connectionStatus = "Permiso para usar OpenVPN denegado"
                }
                PermissionStage.VPN -> {
                    if (result.resultCode == RESULT_OK) startPendingProfile()
                    else connectionStatus = "Permiso del sistema VPN denegado"
                }
                PermissionStage.NONE -> Unit
            }
        }

    private val statusCallback = object : IOpenVPNStatusCallback.Stub() {
        override fun newStatus(uuid: String?, state: String?, message: String?, level: String?) {
            runOnUiThread {
                connectionStatus = listOfNotNull(state, message).filter { it.isNotBlank() }.joinToString(" · ")
                    .ifBlank { "Estado VPN actualizado" }
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            vpnApi = IOpenVPNAPIService.Stub.asInterface(binder)
            try {
                vpnApi?.registerStatusCallback(statusCallback)
                if (pendingConfig != null) requestApiPermission()
            } catch (error: RemoteException) {
                connectionStatus = "No se pudo registrar el estado VPN: ${error.message ?: "error remoto"}"
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            vpnApi = null
            connectionStatus = "Se perdió la conexión con OpenVPN"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val serviceIntent = Intent(IOpenVPNAPIService::class.java.name)
            .setPackage(OPENVPN_PACKAGE)
        try {
            isVpnApiBound = bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
            if (!isVpnApiBound) {
                connectionStatus = "Instala OpenVPN for Android para habilitar las conexiones."
            }
        } catch (error: SecurityException) {
            connectionStatus = "OpenVPN no permitió el enlace con su servicio: ${error.message ?: "permiso denegado"}"
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                VietnamVpnScreen(
                    connectionStatus = connectionStatus,
                    onConnect = ::connectToRelay,
                    onDisconnect = ::disconnectVpn
                )
            }
        }
    }

    override fun onDestroy() {
        if (isVpnApiBound) {
            try {
                vpnApi?.unregisterStatusCallback(statusCallback)
            } catch (_: RemoteException) {
                // The OpenVPN process may have stopped while this activity was closing.
            }
            unbindService(serviceConnection)
            isVpnApiBound = false
        }
        vpnApi = null
        super.onDestroy()
    }

    private fun connectToRelay(encodedProfile: String) {
        try {
            pendingConfig = String(
                android.util.Base64.decode(encodedProfile, android.util.Base64.DEFAULT),
                Charsets.UTF_8
            )
        } catch (error: IllegalArgumentException) {
            connectionStatus = "El perfil VPN recibido no es válido"
            return
        }

        if (!isVpnApiBound) {
            connectionStatus = "No se encontró OpenVPN for Android. Instálalo y vuelve a intentar."
        } else if (vpnApi != null) {
            requestApiPermission()
        } else {
            connectionStatus = "Conectando con el servicio OpenVPN…"
        }
    }

    private fun requestApiPermission() {
        val service = vpnApi ?: return
        try {
            val permissionIntent = service.prepare(packageName)
            if (permissionIntent != null) {
                permissionStage = PermissionStage.API
                vpnPermissionLauncher.launch(permissionIntent)
            } else {
                requestVpnPermission()
            }
        } catch (error: RemoteException) {
            connectionStatus = "OpenVPN rechazó la solicitud: ${error.message ?: "error remoto"}"
        }
    }

    private fun requestVpnPermission() {
        try {
            val permissionIntent = vpnApi?.prepareVPNService()
            if (permissionIntent != null) {
                permissionStage = PermissionStage.VPN
                vpnPermissionLauncher.launch(permissionIntent)
            } else {
                startPendingProfile()
            }
        } catch (error: RemoteException) {
            connectionStatus = "No se pudo solicitar el permiso VPN: ${error.message ?: "error remoto"}"
        }
    }

    private fun startPendingProfile() {
        val config = pendingConfig ?: return
        try {
            vpnApi?.startVPN(config)
            connectionStatus = "Solicitud enviada; esperando conexión segura…"
        } catch (error: RemoteException) {
            connectionStatus = "No se pudo iniciar el túnel: ${error.message ?: "error remoto"}"
        }
    }

    private fun disconnectVpn() {
        try {
            vpnApi?.disconnect()
            pendingConfig = null
            connectionStatus = "Desconectada"
        } catch (error: RemoteException) {
            connectionStatus = "No se pudo desconectar: ${error.message ?: "error remoto"}"
        }
    }

    companion object {
        private const val OPENVPN_PACKAGE = "de.blinkt.openvpn"
    }
}

@androidx.compose.runtime.Composable
private fun VietnamVpnScreen(
    connectionStatus: String,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit
) {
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
                Card {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("VPN: $connectionStatus")
                        Button(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
                            Text("Desconectar")
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "Aviso: son relays voluntarios, no un proveedor comercial. El operador del relay puede observar metadatos; no uses esta VPN para banca, contraseñas ni datos sensibles. La conexión directa requiere OpenVPN for Android instalado como motor.",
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
                            onClick = { onConnect(relay.ovpnBase64) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Conectar a este servidor")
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
