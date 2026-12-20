package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vamosDataStore: DataStore<Preferences> by preferencesDataStore(name = "vamos_cloud_prefs")

data class VamosPreferences(
    val streamSettings: StreamSettings = StreamSettings(),
    val activeProxyHost: String = "",
    val activeProxyPort: Int = 0,
    val activeProxyProtocol: String = ProxyProtocol.HTTP.name,
    val activeProxyCountry: String = "",
    val activeProxyPing: Int = 0,
    val proxyEnabled: Boolean = false,
    val vpnConfig: VpnConfig = VpnConfig(),
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val totpEnabled: Boolean = true,
    val totpSecret: String = "JBSWY3DPEHPK3PXP",
    val creditsBalance: Int = 1250,
    val activePlanId: String = "pro",
    val usageAlertThresholdPct: Int = 80,
    val referralCode: String = "VAMOS-9X4K2",
    val customProfileJson: String = "",
    val syncedClipboardText: String = "",
    val launchUrl: String = OFFICIAL_VMOS_URL
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val RESOLUTION = stringPreferencesKey("stream_resolution")
        val FPS = intPreferencesKey("stream_fps")
        val CODEC = stringPreferencesKey("stream_codec")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val ROTATION_MODE = stringPreferencesKey("rotation_mode")
        val SHOW_HUD = booleanPreferencesKey("show_hud")
        val SHOW_TOUCH = booleanPreferencesKey("show_touch")
        val SYNC_MULTI = booleanPreferencesKey("sync_multi")
        val NET_ISOLATION = booleanPreferencesKey("net_isolation")
        val IMMERSIVE_CLEAN = booleanPreferencesKey("immersive_clean")

        val PROXY_HOST = stringPreferencesKey("proxy_host")
        val PROXY_PORT = intPreferencesKey("proxy_port")
        val PROXY_PROTO = stringPreferencesKey("proxy_proto")
        val PROXY_COUNTRY = stringPreferencesKey("proxy_country")
        val PROXY_PING = intPreferencesKey("proxy_ping")
        val PROXY_ENABLED = booleanPreferencesKey("proxy_enabled")

        val VPN_DNS = stringPreferencesKey("vpn_dns_preset")
        val VPN_SCOPE = stringPreferencesKey("vpn_scope_mode")
        val VPN_MTU = intPreferencesKey("vpn_mtu")
        val VPN_AUTO_RECONNECT = booleanPreferencesKey("vpn_auto_reconnect")
        val VPN_COUNTRY = stringPreferencesKey("vpn_country")

        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val TOTP_ENABLED = booleanPreferencesKey("totp_enabled")
        val TOTP_SECRET = stringPreferencesKey("totp_secret")

        val CREDITS = intPreferencesKey("credits_balance")
        val PLAN_ID = stringPreferencesKey("active_plan_id")
        val ALERT_PCT = intPreferencesKey("usage_alert_pct")
        val REFERRAL = stringPreferencesKey("referral_code")
        val TOUCH_PROFILE_JSON = stringPreferencesKey("touch_profile_json")
        val CLIPBOARD_SYNC = stringPreferencesKey("clipboard_sync")
        val LAUNCH_URL = stringPreferencesKey("launch_url")
    }

    val prefsFlow: Flow<VamosPreferences> = context.vamosDataStore.data.map { p ->
        VamosPreferences(
            streamSettings = StreamSettings(
                resolution = runCatching {
                    StreamResolution.valueOf(p[Keys.RESOLUTION] ?: StreamResolution.R720.name)
                }.getOrDefault(StreamResolution.R720),
                fps = p[Keys.FPS] ?: 60,
                codec = runCatching {
                    StreamCodec.valueOf(p[Keys.CODEC] ?: StreamCodec.WEBRTC_H265.name)
                }.getOrDefault(StreamCodec.WEBRTC_H265),
                batterySaver = p[Keys.BATTERY_SAVER] ?: true,
                dataSaver = p[Keys.DATA_SAVER] ?: false,
                autoReconnect = p[Keys.AUTO_RECONNECT] ?: true,
                rotationMode = runCatching {
                    OrientationMode.valueOf(p[Keys.ROTATION_MODE] ?: OrientationMode.AUTO.name)
                }.getOrDefault(OrientationMode.AUTO),
                showTelemetryHud = p[Keys.SHOW_HUD] ?: true,
                showTouchControls = p[Keys.SHOW_TOUCH] ?: false,
                syncMultiAccount = p[Keys.SYNC_MULTI] ?: false,
                networkIsolation = p[Keys.NET_ISOLATION] ?: true,
                immersiveCleanStart = p[Keys.IMMERSIVE_CLEAN] ?: false
            ),
            activeProxyHost = p[Keys.PROXY_HOST] ?: "",
            activeProxyPort = p[Keys.PROXY_PORT] ?: 0,
            activeProxyProtocol = p[Keys.PROXY_PROTO] ?: ProxyProtocol.HTTP.name,
            activeProxyCountry = p[Keys.PROXY_COUNTRY] ?: "",
            activeProxyPing = p[Keys.PROXY_PING] ?: 0,
            proxyEnabled = p[Keys.PROXY_ENABLED] ?: false,
            vpnConfig = VpnConfig(
                dnsPreset = runCatching {
                    DnsPreset.valueOf(p[Keys.VPN_DNS] ?: DnsPreset.CLOUDFLARE.name)
                }.getOrDefault(DnsPreset.CLOUDFLARE),
                scopeMode = runCatching {
                    VpnScopeMode.valueOf(p[Keys.VPN_SCOPE] ?: VpnScopeMode.APP_ONLY.name)
                }.getOrDefault(VpnScopeMode.APP_ONLY),
                mtu = p[Keys.VPN_MTU] ?: 1400,
                autoReconnect = p[Keys.VPN_AUTO_RECONNECT] ?: true,
                selectedCountry = p[Keys.VPN_COUNTRY] ?: "all"
            ),
            pinEnabled = p[Keys.PIN_ENABLED] ?: false,
            pinHash = p[Keys.PIN_HASH] ?: "",
            pinSalt = p[Keys.PIN_SALT] ?: "",
            totpEnabled = p[Keys.TOTP_ENABLED] ?: true,
            totpSecret = p[Keys.TOTP_SECRET] ?: "JBSWY3DPEHPK3PXP",
            creditsBalance = p[Keys.CREDITS] ?: 1250,
            activePlanId = p[Keys.PLAN_ID] ?: "pro",
            usageAlertThresholdPct = p[Keys.ALERT_PCT] ?: 80,
            referralCode = p[Keys.REFERRAL] ?: "VAMOS-9X4K2",
            customProfileJson = p[Keys.TOUCH_PROFILE_JSON] ?: "",
            syncedClipboardText = p[Keys.CLIPBOARD_SYNC] ?: "",
            launchUrl = p[Keys.LAUNCH_URL] ?: OFFICIAL_VMOS_URL
        )
    }

    suspend fun updateStreamSettings(settings: StreamSettings) {
        context.vamosDataStore.edit { p ->
            p[Keys.RESOLUTION] = settings.resolution.name
            p[Keys.FPS] = settings.fps
            p[Keys.CODEC] = settings.codec.name
            p[Keys.BATTERY_SAVER] = settings.batterySaver
            p[Keys.DATA_SAVER] = settings.dataSaver
            p[Keys.AUTO_RECONNECT] = settings.autoReconnect
            p[Keys.ROTATION_MODE] = settings.rotationMode.name
            p[Keys.SHOW_HUD] = settings.showTelemetryHud
            p[Keys.SHOW_TOUCH] = settings.showTouchControls
            p[Keys.SYNC_MULTI] = settings.syncMultiAccount
            p[Keys.NET_ISOLATION] = settings.networkIsolation
            p[Keys.IMMERSIVE_CLEAN] = settings.immersiveCleanStart
        }
    }

    suspend fun setActiveProxy(node: ProxyNode?, enabled: Boolean) {
        context.vamosDataStore.edit { p ->
            if (node != null && enabled) {
                p[Keys.PROXY_HOST] = node.host
                p[Keys.PROXY_PORT] = node.port
                p[Keys.PROXY_PROTO] = node.protocol.name
                p[Keys.PROXY_COUNTRY] = node.country
                p[Keys.PROXY_PING] = node.pingMs
                p[Keys.PROXY_ENABLED] = true
            } else {
                p[Keys.PROXY_ENABLED] = false
            }
        }
    }

    suspend fun updateVpnConfig(config: VpnConfig) {
        context.vamosDataStore.edit { p ->
            p[Keys.VPN_DNS] = config.dnsPreset.name
            p[Keys.VPN_SCOPE] = config.scopeMode.name
            p[Keys.VPN_MTU] = config.mtu
            p[Keys.VPN_AUTO_RECONNECT] = config.autoReconnect
            p[Keys.VPN_COUNTRY] = config.selectedCountry
        }
    }

    suspend fun setPin(enabled: Boolean, hash: String = "", salt: String = "") {
        context.vamosDataStore.edit { p ->
            p[Keys.PIN_ENABLED] = enabled
            if (hash.isNotEmpty()) p[Keys.PIN_HASH] = hash
            if (salt.isNotEmpty()) p[Keys.PIN_SALT] = salt
        }
    }

    suspend fun setTotp(enabled: Boolean, secret: String? = null) {
        context.vamosDataStore.edit { p ->
            p[Keys.TOTP_ENABLED] = enabled
            if (!secret.isNullOrBlank()) p[Keys.TOTP_SECRET] = secret
        }
    }

    suspend fun addCredits(delta: Int) {
        context.vamosDataStore.edit { p ->
            p[Keys.CREDITS] = ((p[Keys.CREDITS] ?: 1250) + delta).coerceAtLeast(0)
        }
    }

    suspend fun setPlan(planId: String) {
        context.vamosDataStore.edit { p -> p[Keys.PLAN_ID] = planId }
    }

    suspend fun setAlertThreshold(pct: Int) {
        context.vamosDataStore.edit { p -> p[Keys.ALERT_PCT] = pct.coerceIn(10, 100) }
    }

    suspend fun setTouchProfileJson(json: String) {
        context.vamosDataStore.edit { p -> p[Keys.TOUCH_PROFILE_JSON] = json }
    }

    suspend fun setSyncedClipboard(text: String) {
        context.vamosDataStore.edit { p -> p[Keys.CLIPBOARD_SYNC] = text }
    }

    suspend fun setLaunchUrl(url: String) {
        context.vamosDataStore.edit { p -> p[Keys.LAUNCH_URL] = url }
    }
}
