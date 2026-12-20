package com.example.data

const val OFFICIAL_VMOS_URL = "https://cloud.vmoscloud.com/"

enum class NavTab(val route: String, val label: String) {
    HOME("home", "Inicio"),
    INSTANCES("instances", "Cuentas"),
    NETWORK("network", "Red"),
    SHIZUKU("shizuku", "Shizuku"),
    SECURITY("security", "Seguridad")
}

enum class InstanceStatus(val label: String) {
    RUNNING("Activa"),
    AFK("AFK 24/7"),
    STANDBY("Suspendida"),
    RESTARTING("Reiniciando"),
    STOPPED("Apagada")
}

enum class ProxyProtocol(val label: String) {
    HTTP("HTTP"),
    HTTPS("HTTPS"),
    SOCKS5("SOCKS5"),
    VPNGATE("VPN Gate")
}

enum class ProxySortMode(val label: String) {
    FASTEST("Menor ping"),
    SLOWEST("Mayor ping")
}

enum class StreamResolution(val label: String, val bitrateMbps: Float) {
    R360("360p", 1.2f),
    R480("480p", 2.0f),
    R720("720p", 4.5f),
    R1080("1080p", 8.5f)
}

enum class StreamCodec(val label: String) {
    WEBRTC_H265("WebRTC · H.265"),
    WEBRTC_H264("WebRTC · H.264"),
    WEBRTC_AV1("WebRTC · AV1")
}

enum class OrientationMode(val label: String) {
    AUTO("Auto"),
    PORTRAIT("Vertical"),
    LANDSCAPE("Horizontal")
}

data class StreamSettings(
    val resolution: StreamResolution = StreamResolution.R720,
    val fps: Int = 60,
    val codec: StreamCodec = StreamCodec.WEBRTC_H265,
    val batterySaver: Boolean = true,
    val dataSaver: Boolean = false,
    val autoReconnect: Boolean = true,
    val rotationMode: OrientationMode = OrientationMode.AUTO,
    val showTelemetryHud: Boolean = true,
    val showTouchControls: Boolean = false,
    val syncMultiAccount: Boolean = false,
    val networkIsolation: Boolean = true,
    val immersiveCleanStart: Boolean = false
)

enum class DnsPreset(val label: String, val primary: String, val secondary: String, val tagline: String) {
    CLOUDFLARE("Cloudflare", "1.1.1.1", "1.0.0.1", "Más rápido"),
    GOOGLE("Google", "8.8.8.8", "8.8.4.4", "Estable"),
    QUAD9("Quad9", "9.9.9.9", "149.112.112.112", "Seguridad"),
    ADGUARD("AdGuard", "94.140.14.14", "94.140.15.15", "Sin anuncios")
}

enum class VpnScopeMode(val label: String, val appOnly: Boolean) {
    APP_ONLY("Solo Vamos Cloud", true),
    SYSTEM_WIDE("Todo el dispositivo", false)
}

data class VpnConfig(
    val dnsPreset: DnsPreset = DnsPreset.CLOUDFLARE,
    val scopeMode: VpnScopeMode = VpnScopeMode.APP_ONLY,
    val mtu: Int = 1400,
    val autoReconnect: Boolean = true,
    val selectedCountry: String = "all"
)

data class PublicIpInfo(
    val ip: String = "",
    val country: String = "",
    val city: String = "",
    val isp: String = "",
    val viaProxy: Boolean = false,
    val checkedAtMillis: Long = 0L
)

data class CloudRegion(
    val code: String,
    val name: String,
    val flag: String,
    val estPingHint: String
)

data class MacroStep(
    val action: String, // TAP, SWIPE, WAIT
    val xPct: Float,
    val yPct: Float,
    val delayMs: Long
)

data class TouchButtonConfig(
    val id: String,
    val label: String,
    val xPct: Float,
    val yPct: Float,
    val colorHex: String = "#00E5FF"
)

data class TouchProfile(
    val name: String = "Perfil Gamer Táctil",
    val joystickX: Float = 0.16f,
    val joystickY: Float = 0.72f,
    val buttons: List<TouchButtonConfig> = listOf(
        TouchButtonConfig("btn_a", "A", 0.84f, 0.76f),
        TouchButtonConfig("btn_b", "B", 0.73f, 0.83f),
        TouchButtonConfig("btn_x", "X", 0.87f, 0.59f),
        TouchButtonConfig("btn_m", "M1", 0.74f, 0.65f)
    )
)

data class ProxyNode(
    val id: String,
    val host: String,
    val port: Int,
    val country: String,
    val protocol: ProxyProtocol,
    val source: String,
    val pingMs: Int,
    val isReachable: Boolean,
    val ovpnBase64: String = "",
    val isFavorite: Boolean = false
) {
    val address: String get() = "$host:$port"
}

data class ShizukuCommandTemplate(
    val id: String,
    val category: String,
    val title: String,
    val description: String,
    val command: String,
    val riskLevel: String // Seguro, Avanzado
)

data class ApiEndpointDoc(
    val method: String,
    val path: String,
    val category: String,
    val description: String,
    val payloadSample: String
)

data class BillingPlan(
    val id: String,
    val name: String,
    val priceMonthly: String,
    val specs: String,
    val instances: String,
    val highlights: List<String>,
    val isRecommended: Boolean = false
)
