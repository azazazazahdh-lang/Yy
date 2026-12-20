package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ProxyInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VpnTunnelState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val uptimeSeconds: Long = 0L,
    val activeHost: String = "",
    val activePort: Int = 0,
    val activeProtocol: String = "DNS",
    val activeDnsLabel: String = "Cloudflare",
    val activeDnsIp: String = "1.1.1.1",
    val activeMtu: Int = 1400,
    val scopeLabel: String = "Solo Vamos Cloud",
    val modeDescription: String = "Desconectada",
    val lastError: String? = null
)

class VamosVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var timerJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                disconnectTunnel()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_CONNECT -> {
                val host = intent.getStringExtra(EXTRA_HOST).orEmpty().trim()
                val port = intent.getIntExtra(EXTRA_PORT, 0)
                val protocol = intent.getStringExtra(EXTRA_PROTOCOL) ?: "HTTP"
                val dnsLabel = intent.getStringExtra(EXTRA_DNS_LABEL) ?: "Cloudflare"
                val dnsPrimary = intent.getStringExtra(EXTRA_DNS_PRIMARY) ?: "1.1.1.1"
                val dnsSecondary = intent.getStringExtra(EXTRA_DNS_SECONDARY) ?: "1.0.0.1"
                val mtu = intent.getIntExtra(EXTRA_MTU, 1400).coerceIn(1200, 1500)
                val appOnly = intent.getBooleanExtra(EXTRA_APP_ONLY, true)
                val autoReconnect = intent.getBooleanExtra(EXTRA_AUTO_RECONNECT, true)

                connectTunnel(
                    host = host,
                    port = port,
                    protocol = protocol,
                    dnsLabel = dnsLabel,
                    dnsPrimary = dnsPrimary,
                    dnsSecondary = dnsSecondary,
                    mtu = mtu,
                    appOnly = appOnly,
                    autoReconnect = autoReconnect
                )
            }
        }
        return START_STICKY
    }

    private fun connectTunnel(
        host: String,
        port: Int,
        protocol: String,
        dnsLabel: String,
        dnsPrimary: String,
        dnsSecondary: String,
        mtu: Int,
        appOnly: Boolean,
        autoReconnect: Boolean
    ) {
        _state.value = _state.value.copy(isConnecting = true, lastError = null)
        createNotificationChannel()

        try {
            // Close any previous tunnel before establishing a new one
            closeVpnFd()

            val hasHttpProxy = host.isNotBlank() && port in 1..65535 &&
                (protocol.equals("HTTP", true) || protocol.equals("HTTPS", true))

            val builder = Builder()
                .setSession("Vamos Cloud VPN")
                .setMtu(mtu)
                .addAddress("10.8.0.2", 32)
                .addDnsServer(dnsPrimary)
                .addDnsServer(dnsSecondary)
                .setBlocking(false)

            // Split tunneling: keep only Vamos Cloud or apply across system without blackholing raw TCP/UDP
            if (appOnly) {
                runCatching { builder.addAllowedApplication(packageName) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
                if (hasHttpProxy) {
                    builder.setHttpProxy(ProxyInfo.buildDirectProxy(host, port))
                }
            }

            val descriptor = builder.establish()
                ?: throw IllegalStateException("Android no permitió crear la interfaz VPN (permiso denegado o revocado).")

            vpnInterface = descriptor

            val modeDesc = when {
                hasHttpProxy && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    "Túnel VPN + Proxy $host:$port ($dnsLabel)"
                hasHttpProxy ->
                    "Túnel DNS $dnsLabel (Proxy activo en WebView)"
                else ->
                    "Túnel VPN seguro · DNS $dnsLabel ($dnsPrimary)"
            }

            val notification = buildNotification(
                title = "Vamos Cloud VPN conectada",
                body = if (hasHttpProxy) "Proxy $host:$port · DNS $dnsLabel" else "DNS seguro $dnsLabel ($dnsPrimary)"
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            _state.value = VpnTunnelState(
                isConnected = true,
                isConnecting = false,
                uptimeSeconds = 0L,
                activeHost = host,
                activePort = port,
                activeProtocol = if (hasHttpProxy) protocol else "DNS-VPN",
                activeDnsLabel = dnsLabel,
                activeDnsIp = dnsPrimary,
                activeMtu = mtu,
                scopeLabel = if (appOnly) "Solo Vamos Cloud" else "Sistema (Proxy+DNS)",
                modeDescription = modeDesc,
                lastError = null
            )

            timerJob?.cancel()
            timerJob = scope.launch {
                while (_state.value.isConnected) {
                    delay(1000L)
                    val next = _state.value.uptimeSeconds + 1L
                    _state.value = _state.value.copy(uptimeSeconds = next)
                }
            }
        } catch (t: Throwable) {
            closeVpnFd()
            _state.value = VpnTunnelState(
                isConnected = false,
                isConnecting = false,
                modeDescription = "Error al conectar",
                lastError = t.message ?: "No se pudo iniciar la VPN"
            )
            if (!autoReconnect) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun disconnectTunnel() {
        timerJob?.cancel()
        timerJob = null
        closeVpnFd()
        stopForeground(STOP_FOREGROUND_REMOVE)
        _state.value = VpnTunnelState(
            isConnected = false,
            isConnecting = false,
            modeDescription = "Desconectada"
        )
    }

    private fun closeVpnFd() {
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    override fun onRevoke() {
        disconnectTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        disconnectTunnel()
        scope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Vamos Cloud VPN",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Estado del túnel VPN y proxy de Vamos Cloud"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = Intent(this, VamosVpnService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPending = PendingIntent.getService(
            this,
            1,
            disconnectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(0, "Desconectar", disconnectPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "vamos_cloud_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"

        const val EXTRA_HOST = "extra_host"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_PROTOCOL = "extra_protocol"
        const val EXTRA_DNS_LABEL = "extra_dns_label"
        const val EXTRA_DNS_PRIMARY = "extra_dns_primary"
        const val EXTRA_DNS_SECONDARY = "extra_dns_secondary"
        const val EXTRA_MTU = "extra_mtu"
        const val EXTRA_APP_ONLY = "extra_app_only"
        const val EXTRA_AUTO_RECONNECT = "extra_auto_reconnect"

        private val _state = MutableStateFlow(VpnTunnelState())
        val state: StateFlow<VpnTunnelState> = _state.asStateFlow()

        fun startVpn(
            context: Context,
            host: String,
            port: Int,
            protocol: String,
            dnsLabel: String,
            dnsPrimary: String,
            dnsSecondary: String,
            mtu: Int,
            appOnly: Boolean,
            autoReconnect: Boolean
        ) {
            val intent = Intent(context, VamosVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_HOST, host)
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_PROTOCOL, protocol)
                putExtra(EXTRA_DNS_LABEL, dnsLabel)
                putExtra(EXTRA_DNS_PRIMARY, dnsPrimary)
                putExtra(EXTRA_DNS_SECONDARY, dnsSecondary)
                putExtra(EXTRA_MTU, mtu)
                putExtra(EXTRA_APP_ONLY, appOnly)
                putExtra(EXTRA_AUTO_RECONNECT, autoReconnect)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isConnected = false,
                    isConnecting = false,
                    lastError = err.message ?: "No se pudo iniciar el servicio VPN"
                )
            }
        }

        fun stopVpn(context: Context) {
            val intent = Intent(context, VamosVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            runCatching { context.startService(intent) }
        }
    }
}
