package com.example.data

object SeedAndDocs {

    val regions = listOf(
        CloudRegion("US-E", "Virginia (US-East)", "🇺🇸", "28-45 ms"),
        CloudRegion("US-W", "Oregón (US-West)", "🇺🇸", "38-60 ms"),
        CloudRegion("MX-C", "CDMX (México)", "🇲🇽", "32-55 ms"),
        CloudRegion("BR-S", "São Paulo (Brasil)", "🇧🇷", "60-90 ms"),
        CloudRegion("EU-W", "Fráncfort (EU)", "🇩🇪", "95-130 ms"),
        CloudRegion("SG-A", "Singapur (Asia)", "🇸🇬", "140-190 ms"),
        CloudRegion("JP-T", "Tokio (Japón)", "🇯🇵", "130-175 ms")
    )

    val validGiftCodes = mapOf(
        "VAMOS2026" to (500 to "Bono de bienvenida +500 créditos"),
        "CLOUDPRO" to (300 to "Bono streaming 1080p +300 créditos"),
        "AFK247" to (250 to "Bono granja 24/7 +250 créditos"),
        "SHIZUKU" to (200 to "Bono optimización Shizuku +200 créditos")
    )

    val billingPlans = listOf(
        BillingPlan(
            id = "starter",
            name = "Starter Cloud",
            priceMonthly = "$5.99/mes",
            specs = "4 vCPU · 4 GB RAM · 32 GB",
            instances = "Hasta 2 instancias",
            highlights = listOf("Streaming WebRTC 720p · 60 FPS", "Controles 100% táctiles", "Proxy HTTP/SOCKS5 manual")
        ),
        BillingPlan(
            id = "pro",
            name = "Pro Multi-Cuenta",
            priceMonthly = "$14.99/mes",
            specs = "6 vCPU · 8 GB RAM · 64 GB",
            instances = "Hasta 6 instancias aisladas",
            highlights = listOf("H.265 adaptativo 1080p · 120 FPS", "Macros táctiles en bucle y sync", "Escáner Proxy/VPN + Shizuku"),
            isRecommended = true
        ),
        BillingPlan(
            id = "farm",
            name = "Farm 24/7 Elite",
            priceMonthly = "$34.99/mes",
            specs = "8 vCPU · 12 GB RAM · 128 GB",
            instances = "Hasta 15 instancias 24/7",
            highlights = listOf("Encendido/apagado programado", "Aislamiento de red dedicado", "Grabación y capturas en la nube")
        )
    )

    fun buildShizukuCommands(proxyHost: String, proxyPort: Int): List<ShizukuCommandTemplate> {
        val targetProxy = if (proxyHost.isNotBlank() && proxyPort > 0) "$proxyHost:$proxyPort" else "127.0.0.1:8080"
        return listOf(
            ShizukuCommandTemplate(
                id = "apply_proxy",
                category = "Red y Proxy",
                title = "Aplicar Proxy HTTP global",
                description = "Enruta el tráfico del sistema Android a través del nodo más veloz seleccionado.",
                command = "settings put global http_proxy $targetProxy",
                riskLevel = "Avanzado"
            ),
            ShizukuCommandTemplate(
                id = "clear_proxy",
                category = "Red y Proxy",
                title = "Restaurar red directa (quitar proxy)",
                description = "Elimina el proxy global del sistema para recuperar la IP original.",
                command = "settings put global http_proxy :0 && settings delete global global_http_proxy_host && settings delete global global_http_proxy_port",
                riskLevel = "Seguro"
            ),
            ShizukuCommandTemplate(
                id = "dns_tls",
                category = "Red y Proxy",
                title = "Activar DNS privado (Cloudflare)",
                description = "Reduce latencia de resolución DNS y bloquea fugas DNS del contenedor.",
                command = "settings put global private_dns_mode hostname && settings put global private_dns_specifier one.one.one.one",
                riskLevel = "Seguro"
            ),
            ShizukuCommandTemplate(
                id = "net_buf",
                category = "Aceleración",
                title = "Optimizar buffers TCP para WebRTC",
                description = "Ajusta tamaños de buffer de lectura/escritura TCP y desactiva el modo ahorro de Wi-Fi.",
                command = "settings put global wifi_sleep_policy 2 && settings put global adaptive_battery_management_enabled 0 && cmd netpolicy set restrict-background false",
                riskLevel = "Avanzado"
            ),
            ShizukuCommandTemplate(
                id = "anim_zero",
                category = "Contenedores",
                title = "Acelerar interfaz (animaciones 0x)",
                description = "Reduce carga GPU/CPU para priorizar 60/120 FPS dentro del streaming.",
                command = "settings put global window_animation_scale 0.0 && settings put global transition_animation_scale 0.0 && settings put global animator_duration_scale 0.0",
                riskLevel = "Seguro"
            ),
            ShizukuCommandTemplate(
                id = "dex_compile",
                category = "Contenedores",
                title = "Pre-compilar WebView y app (Speed)",
                description = "Optimiza AOT del paquete de Vamos Cloud para menor latencia de inicio.",
                command = "cmd package compile -m speed-profile -f com.aistudio.vamoscloud.vmtkxq",
                riskLevel = "Seguro"
            ),
            ShizukuCommandTemplate(
                id = "trim_cache",
                category = "Mantenimiento",
                title = "Liberar cachés globales del sistema",
                description = "Ejecuta limpieza segura de cachés temporales para recuperar espacio.",
                command = "pm trim-caches 1024M",
                riskLevel = "Seguro"
            ),
            ShizukuCommandTemplate(
                id = "battery_whitelist",
                category = "AFK 24/7",
                title = "Whitelist Doze (evitar cierre AFK)",
                description = "Impide que Android suspenda el contenedor durante sesiones largas en segundo plano.",
                command = "dumpsys deviceidle whitelist +com.aistudio.vamoscloud.vmtkxq",
                riskLevel = "Seguro"
            )
        )
    }

    val apiEndpoints = listOf(
        ApiEndpointDoc(
            method = "WSS",
            path = "wss://stream.vmoscloud.com/v2/webrtc/signal",
            category = "Streaming WebRTC",
            description = "Señalización SDP/ICE bidireccional para H.265/H.264 adaptativo 360p–1080p.",
            payloadSample = """{"op":"offer","instanceId":"vm_01","codec":"h265","fps":120,"res":"1080p"}"""
        ),
        ApiEndpointDoc(
            method = "POST",
            path = "https://api.vmoscloud.com/v1/instances/{id}/power",
            category = "Instancias & AFK",
            description = "Control de ciclo de vida: start, restart, suspend, reset, delete.",
            payloadSample = """{"action":"restart","afkMode":true,"region":"US-E"}"""
        ),
        ApiEndpointDoc(
            method = "POST",
            path = "https://api.vmoscloud.com/v1/instances/{id}/schedule",
            category = "Automatización",
            description = "Programa encendido/apagado diario y modo ahorro de datos/batería.",
            payloadSample = """{"on":"08:00","off":"23:30","tz":"America/Mexico_City","autoReconnect":true}"""
        ),
        ApiEndpointDoc(
            method = "POST",
            path = "https://api.vmoscloud.com/v1/touch/macro/sync",
            category = "Controles Táctiles",
            description = "Sincroniza eventos táctiles o macros JSON entre múltiples cuentas aisladas.",
            payloadSample = """{"targets":["vm_01","vm_02"],"loop":true,"steps":[{"t":"tap","x":0.84,"y":0.76,"d":500}]}"""
        ),
        ApiEndpointDoc(
            method = "POST",
            path = "https://api.vmoscloud.com/v1/files/apk/install",
            category = "Archivos & APK",
            description = "Sube e instala un APK remotamente o sincroniza el portapapeles de la VM.",
            payloadSample = """{"instanceId":"vm_01","sha256":"...","silentInstall":true}"""
        ),
        ApiEndpointDoc(
            method = "GET",
            path = "https://api.proxyscrape.com/v2/?request=displayproxies",
            category = "Proxy Público (Real)",
            description = "Endpoint público real usado por la app para obtener nodos HTTP/SOCKS5 activos.",
            payloadSample = """?protocol=http&timeout=3500&country=all&ssl=all"""
        ),
        ApiEndpointDoc(
            method = "GET",
            path = "https://www.vpngate.net/api/iphone/",
            category = "VPN Gate (Real)",
            description = "Listado CSV público real de servidores VPN Gate con ping y perfiles OpenVPN.",
            payloadSample = """CSV columnas: HostName, IP, Score, Ping, Speed, CountryShort, OpenVPN_ConfigData"""
        )
    )

    val pwaManifestJson = """
{
  "name": "Vamos Cloud",
  "short_name": "VamosCloud",
  "start_url": "https://cloud.vmoscloud.com/?source=pwa",
  "display": "fullscreen",
  "orientation": "any",
  "background_color": "#070B11",
  "theme_color": "#00E5FF",
  "icons": [
    { "src": "/icons/icon-192.png", "sizes": "192x192", "type": "image/png" },
    { "src": "/icons/icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any maskable" }
  ]
}
""".trimIndent()

    val assetLinksJson = """
[{
  "relation": ["delegate_permission/common.handle_all_urls"],
  "target": {
    "namespace": "android_app",
    "package_name": "com.aistudio.vamoscloud.vmtkxq",
    "sha256_cert_fingerprints": ["AA:BB:CC:DD:...:ZZ"]
  }
}]
""".trimIndent()

    val buildApkSteps = listOf(
        "1. Configura tu landing PWA" to "Publica manifest.json y sw.js en tu dominio con HTTPS y verify /assetlinks.json en /.well-known/.",
        "2. Elige modo TWA o WebView" to "Usa este APK nativo (WebView + ProxyController + HUD táctil) o Bubblewrap CLI para TWA puro sin barra de navegador.",
        "3. Firma con Keystore Release" to "Genera tu .jks con keytool y obtén la huella SHA-256 para validar Digital Asset Links.",
        "4. Compila APK/AAB" to "Ejecuta ./gradlew assembleRelease o bundleRelease para generar el paquete listo para distribución.",
        "5. Integra Shizuku (Opcional)" to "Instala Shizuku desde Play Store o GitHub, inícialo por Depuración Inalámbrica ADB y autoriza Vamos Cloud.",
        "6. Publica y actualiza" to "Habilita distribución directa del APK desde tu web oficial con verificación de checksum SHA-256."
    )
}
