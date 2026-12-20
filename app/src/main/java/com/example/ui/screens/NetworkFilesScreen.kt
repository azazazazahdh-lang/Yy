package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DnsPreset
import com.example.data.ProxyNode
import com.example.data.ProxyProtocol
import com.example.data.SavedProxyEntity
import com.example.data.SecurityAndSystemUtils
import com.example.data.VamosPreferences
import com.example.data.VpnConfig
import com.example.data.VpnScopeMode
import com.example.ui.NetworkUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberAfk
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.VioletShizuku
import com.example.vpn.VpnTunnelState

private val countryOptions = listOf(
    "all" to "Global",
    "US" to "🇺🇸 US",
    "MX" to "🇲🇽 MX",
    "BR" to "🇧🇷 BR",
    "DE" to "🇩🇪 DE",
    "ES" to "🇪🇸 ES",
    "JP" to "🇯🇵 JP",
    "SG" to "🇸🇬 SG",
    "NL" to "🇳🇱 NL"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkFilesScreen(
    prefs: VamosPreferences,
    vpnTunnelState: VpnTunnelState,
    networkState: NetworkUiState,
    savedProxies: List<SavedProxyEntity>,
    storageInfo: SecurityAndSystemUtils.StorageInfo,
    isShizukuInstalled: Boolean,
    onConnectVpn: (ProxyNode?) -> Unit,
    onDisconnectVpn: () -> Unit,
    onUpdateVpnConfig: (VpnConfig) -> Unit,
    onCheckIp: (Boolean) -> Unit,
    onRotateProxy: () -> Unit,
    onAddManualProxy: (String, String, ProxyProtocol, String) -> Unit,
    onPrepareOvpnExport: (ProxyNode) -> Unit,
    onOvpnUriSelected: (android.net.Uri) -> Unit,
    onSetProtocolFilter: (ProxyProtocol?) -> Unit,
    onScanProxies: () -> Unit,
    onToggleSort: () -> Unit,
    onSelectFastest: () -> Unit,
    onApplyProxy: (ProxyNode) -> Unit,
    onDisableProxy: () -> Unit,
    onTestProxy: (ProxyNode) -> Unit,
    onSaveFavorite: (ProxyNode) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onApkPicked: (android.net.Uri) -> Unit,
    onSyncClipboardFromDevice: () -> Unit,
    onPushClipboard: (String) -> Unit,
    onCleanCache: () -> Unit,
    onExecuteShizuku: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingVpnNode by remember { mutableStateOf<ProxyNode?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }

    // Android System VPN Consent Dialog Launcher (triggers real "Solicitud de conexión" prompt!)
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onConnectVpn(pendingVpnNode)
        } else {
            onShowMessage("Permiso VPN cancelado por el usuario")
        }
        pendingVpnNode = null
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Continue regardless — VPN still functions */ }

    fun requestAndConnectVpn(node: ProxyNode? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            pendingVpnNode = node
            vpnConsentLauncher.launch(prepareIntent)
        } else {
            onConnectVpn(node)
        }
    }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onApkPicked(uri)
    }
    val ovpnSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-openvpn-profile")
    ) { uri ->
        if (uri != null) onOvpnUriSelected(uri)
    }

    var clipDraft by remember(prefs.syncedClipboardText) { mutableStateOf(prefs.syncedClipboardText) }
    val vpnConfig = prefs.vpnConfig
    val isConnected = vpnTunnelState.isConnected
    val uptimeLabel = remember(vpnTunnelState.uptimeSeconds) {
        val m = vpnTunnelState.uptimeSeconds / 60
        val s = vpnTunnelState.uptimeSeconds % 60
        "%02d:%02d".format(m, s)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real VPN Hero Power Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(ObsidianCard)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_network_shield_1797788331701),
                    contentDescription = "Escudo VPN del sistema",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianDeep.copy(alpha = 0.72f),
                                    ObsidianDeep.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = when {
                                isConnected -> "VPN ACTIVA · $uptimeLabel"
                                vpnTunnelState.isConnecting -> "CONECTANDO..."
                                else -> "VPN DESCONECTADA"
                            },
                            dotColor = if (isConnected) EmeraldOnline else if (vpnTunnelState.isConnecting) AmberAfk else CrimsonAlert
                        )
                        StatusPill(
                            label = "DNS ${vpnConfig.dnsPreset.primary}",
                            dotColor = CyanElectric
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Big tactile VPN Power Button (triggers real Android VpnService.prepare prompt!)
                    Surface(
                        onClick = {
                            if (isConnected) onDisconnectVpn() else requestAndConnectVpn(null)
                        },
                        shape = CircleShape,
                        color = if (isConnected) EmeraldContainer else CyanContainer,
                        border = BorderStroke(
                            2.5.dp,
                            if (isConnected) EmeraldOnline else CyanElectric
                        ),
                        modifier = Modifier
                            .size(92.dp)
                            .testTag("vpn_power_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (vpnTunnelState.isConnecting) {
                                CircularProgressIndicator(color = CyanElectric, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = if (isConnected) "Desconectar VPN" else "Conectar VPN",
                                    tint = if (isConnected) EmeraldOnline else CyanElectric,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (isConnected) "VPN Conectada · Pulsa para desconectar" else "Pulsa para conectar la VPN",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isConnected) {
                            vpnTunnelState.modeDescription
                        } else if (prefs.proxyEnabled) {
                            "Listo con proxy ${prefs.activeProxyHost}:${prefs.activeProxyPort} + DNS ${vpnConfig.dnsPreset.label}"
                        } else {
                            "Solicitará permiso VPN de Android · DNS ${vpnConfig.dnsPreset.label} + proxy opcional"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    vpnTunnelState.lastError?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(text = it, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricChip(
                            label = "Alcance",
                            value = if (vpnConfig.scopeMode.appOnly) "Solo App" else "Sistema",
                            accent = CyanElectric,
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            label = "MTU",
                            value = "${vpnConfig.mtu}",
                            accent = VioletShizuku,
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            label = "Protocolo",
                            value = if (isConnected) vpnTunnelState.activeProtocol else if (prefs.proxyEnabled) prefs.activeProxyProtocol else "DNS",
                            accent = if (isConnected) EmeraldOnline else AmberAfk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Public IP Verification Card
        item {
            GlassCard(borderColor = CyanElectric.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tu IP pública actual", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        }
                        Spacer(Modifier.height(4.dp))
                        val ipInfo = networkState.publicIpInfo
                        Text(
                            text = ipInfo?.ip?.ifBlank { "Sin verificar" } ?: "Sin verificar",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = if (ipInfo?.viaProxy == true) EmeraldOnline else InkPrimary
                        )
                        if (ipInfo != null && ipInfo.ip.isNotBlank()) {
                            Text(
                                text = listOf(ipInfo.country, ipInfo.city, ipInfo.isp)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ") + if (ipInfo.viaProxy) " [Vía Proxy]" else " [Directa]",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ipInfo.viaProxy) EmeraldOnline else InkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        networkState.ipCheckError?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = AmberAfk)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onCheckIp(prefs.proxyEnabled) },
                            enabled = !networkState.isCheckingIp,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("verify_ip_button"),
                            border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.5f))
                        ) {
                            if (networkState.isCheckingIp) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CyanElectric)
                            } else {
                                Text("Verificar IP", color = CyanElectric, maxLines = 1)
                            }
                        }
                        if (networkState.nodes.any { it.isReachable }) {
                            OutlinedButton(
                                onClick = {
                                    val prepare = VpnService.prepare(context)
                                    if (prepare != null) {
                                        vpnConsentLauncher.launch(prepare)
                                    } else {
                                        onRotateProxy()
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("rotate_ip_button"),
                                border = BorderStroke(1.dp, VioletShizuku.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = VioletShizuku, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rotar IP", color = InkPrimary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Advanced VPN Settings (DNS, Split Tunnel Scope, MTU, Auto-reconnect)
        item {
            GlassCard {
                SectionHeader(
                    title = "Ajustes Avanzados de VPN",
                    subtitle = "DNS privado, split-tunneling, MTU y reconexión automática",
                    icon = Icons.Rounded.Shield
                )
                Spacer(Modifier.height(10.dp))

                Text("Servidor DNS seguro", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DnsPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = vpnConfig.dnsPreset == preset,
                            onClick = { onUpdateVpnConfig(vpnConfig.copy(dnsPreset = preset)) },
                            leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text("${preset.label} · ${preset.tagline}") },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric,
                                selectedLeadingIconColor = CyanElectric
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Alcance del túnel (Split Tunnel)", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VpnScopeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = vpnConfig.scopeMode == mode,
                            onClick = { onUpdateVpnConfig(vpnConfig.copy(scopeMode = mode)) },
                            label = { Text(mode.label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("MTU del túnel", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1280, 1400, 1500).forEach { mtuVal ->
                        FilterChip(
                            selected = vpnConfig.mtu == mtuVal,
                            onClick = { onUpdateVpnConfig(vpnConfig.copy(mtu = mtuVal)) },
                            label = { Text("$mtuVal bytes") },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-reconexión ante caída", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text("Mantiene el túnel vivo durante sesiones AFK", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Switch(
                        checked = vpnConfig.autoReconnect,
                        onCheckedChange = { onUpdateVpnConfig(vpnConfig.copy(autoReconnect = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = EmeraldOnline)
                    )
                }
            }
        }

        // Public Proxy / VPN Scanner Card
        item {
            GlassCard(
                borderColor = if (prefs.proxyEnabled) EmeraldOnline.copy(alpha = 0.5f) else CyanElectric.copy(alpha = 0.4f),
                containerColor = ObsidianCardHigh
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.proxyEnabled) "Proxy: ${prefs.activeProxyHost}:${prefs.activeProxyPort}" else "Sin proxy HTTP/SOCKS5",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (prefs.proxyEnabled) EmeraldOnline else InkPrimary
                        )
                        Text(
                            text = if (prefs.proxyEnabled) {
                                "${prefs.activeProxyProtocol} · ${prefs.activeProxyCountry} · Ping ${prefs.activeProxyPing} ms"
                            } else "Escanea servidores reales o agrega uno manualmente",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { showManualDialog = true },
                            modifier = Modifier.testTag("add_manual_proxy_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Agregar proxy manual", tint = CyanElectric)
                        }
                        if (prefs.proxyEnabled) {
                            TextButton(onClick = onDisableProxy) {
                                Text("Quitar", color = CrimsonAlert)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("País / Región", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    countryOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = vpnConfig.selectedCountry == code,
                            onClick = { onUpdateVpnConfig(vpnConfig.copy(selectedCountry = code)) },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Protocolo / Fuente", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = networkState.protocolFilter == null,
                        onClick = { onSetProtocolFilter(null) },
                        label = { Text("Todos") },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanContainer, selectedLabelColor = CyanElectric)
                    )
                    listOf(ProxyProtocol.HTTP, ProxyProtocol.SOCKS5, ProxyProtocol.VPNGATE).forEach { proto ->
                        FilterChip(
                            selected = networkState.protocolFilter == proto,
                            onClick = { onSetProtocolFilter(proto) },
                            label = { Text(proto.label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanContainer, selectedLabelColor = CyanElectric)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onScanProxies,
                    enabled = !networkState.isScanning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("scan_proxies_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
                ) {
                    if (networkState.isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianDeep, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Escaneando servidores...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buscar Proxies y VPN Gratis", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val fastest = networkState.nodes.firstOrNull {
                                it.isReachable && (it.protocol == ProxyProtocol.HTTP || it.protocol == ProxyProtocol.HTTPS || it.protocol == ProxyProtocol.SOCKS5)
                            }
                            if (fastest != null) {
                                requestAndConnectVpn(fastest)
                            } else {
                                onSelectFastest()
                            }
                        },
                        enabled = networkState.nodes.any { it.isReachable },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_fastest_proxy_button"),
                        border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Conectar rápido", color = InkPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onToggleSort,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("toggle_proxy_sort_button"),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(networkState.sortMode.label, color = InkPrimary, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(text = networkState.statusText, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                if (networkState.sourcesSummary.isNotEmpty()) {
                    Text(
                        text = "Fuentes: ${networkState.sourcesSummary.joinToString(" · ")}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric
                    )
                }
                networkState.errorNote?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = AmberAfk)
                }
                networkState.lastTestOutput?.let {
                    Text(text = it, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
                }

                if (prefs.proxyEnabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onExecuteShizuku(
                                "settings put global http_proxy ${prefs.activeProxyHost}:${prefs.activeProxyPort}",
                                "Proxy Shizuku Global"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, VioletShizuku.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = VioletShizuku, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isShizukuInstalled) "Aplicar a nivel sistema con Shizuku" else "Copiar comando Shizuku/ADB",
                            color = InkPrimary
                        )
                    }
                }
            }
        }

        // Scanned Proxy & VPN Gate Results
        if (networkState.nodes.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Servidores encontrados (${networkState.nodes.size})",
                    subtitle = "Orden: ${networkState.sortMode.label} · VPN Gate incluye archivo .ovpn"
                )
            }
            items(networkState.nodes.take(18), key = { it.id }) { node ->
                ProxyNodeCard(
                    node = node,
                    isTesting = networkState.testingNodeId == node.id,
                    isActive = prefs.proxyEnabled && prefs.activeProxyHost == node.host && prefs.activeProxyPort == node.port,
                    onConnectWithVpn = { requestAndConnectVpn(node) },
                    onTest = { onTestProxy(node) },
                    onSave = { onSaveFavorite(node) },
                    onExportOvpn = {
                        onPrepareOvpnExport(node)
                        ovpnSaver.launch("vamos_${node.host.replace(".", "_")}.ovpn")
                    }
                )
            }
        }

        // Saved Proxies
        if (savedProxies.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Favoritos guardados (${savedProxies.size})",
                    subtitle = "Conecta rápido con un toque"
                )
            }
            items(savedProxies, key = { it.addressKey }) { saved ->
                val node = ProxyNode(
                    id = saved.addressKey,
                    host = saved.host,
                    port = saved.port,
                    country = saved.country,
                    protocol = runCatching { ProxyProtocol.valueOf(saved.protocol) }.getOrDefault(ProxyProtocol.HTTP),
                    source = saved.source,
                    pingMs = saved.pingMs,
                    isReachable = true
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saved.addressKey, fontFamily = JetBrainsMonoFamily, color = InkPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("${saved.protocol} · ${saved.country} · ${saved.pingMs} ms", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        Row {
                            TextButton(onClick = { requestAndConnectVpn(node) }) { Text("VPN", color = EmeraldOnline) }
                            IconButton(onClick = { onRemoveFavorite(saved.addressKey) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar proxy guardado", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }

        // Files, APK Picker & Synced Clipboard
        item {
            GlassCard {
                SectionHeader(
                    title = "Archivos, APK y Portapapeles",
                    subtitle = "Selector sin permisos invasivos (SAF) y sincronización directa",
                    icon = Icons.Rounded.UploadFile
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pick_apk_button"),
                    border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = CyanElectric)
                    Spacer(Modifier.width(8.dp))
                    Text("Seleccionar APK / archivo para nube", color = InkPrimary)
                }
                networkState.pickedApkName?.let { fileName ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Listo: $fileName (${networkState.pickedApkSizeKb} KB)",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldOnline
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = clipDraft,
                    onValueChange = { clipDraft = it },
                    label = { Text("Portapapeles sincronizado") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSyncClipboardFromDevice,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanElectric)
                        Spacer(Modifier.width(4.dp))
                        Text("Leer", color = InkPrimary)
                    }
                    Button(
                        onClick = { onPushClipboard(clipDraft) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
                    ) {
                        Text("Enviar/Copiar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Storage & Cache Cleaner
        item {
            GlassCard {
                SectionHeader(
                    title = "Almacenamiento y Caché",
                    subtitle = "Lectura real del dispositivo y limpieza de caché local",
                    icon = Icons.Rounded.Storage
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Libre: ${"%.1f".format(storageInfo.availableGb)} GB de ${"%.1f".format(storageInfo.totalGb)} GB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "${storageInfo.usedPct}%",
                        fontFamily = JetBrainsMonoFamily,
                        color = if (storageInfo.usedPct > 85) CrimsonAlert else CyanElectric
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (storageInfo.usedPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = CyanElectric,
                    trackColor = ObsidianDeep
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Caché de la app: ${"%.2f".format(storageInfo.appCacheMb)} MB",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                    Button(
                        onClick = onCleanCache,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("clean_cache_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletShizuku, contentColor = InkPrimary)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Limpiar caché")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showManualDialog) {
        ManualProxyDialog(
            onDismiss = { showManualDialog = false },
            onAdd = { host, port, proto, country ->
                onAddManualProxy(host, port, proto, country)
                showManualDialog = false
            }
        )
    }
}

@Composable
private fun ProxyNodeCard(
    node: ProxyNode,
    isTesting: Boolean,
    isActive: Boolean,
    onConnectWithVpn: () -> Unit,
    onTest: () -> Unit,
    onSave: () -> Unit,
    onExportOvpn: () -> Unit
) {
    val pingColor = when {
        !node.isReachable -> CrimsonAlert
        node.pingMs < 150 -> EmeraldOnline
        node.pingMs < 400 -> AmberAfk
        else -> CrimsonAlert
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) CyanContainer.copy(alpha = 0.45f) else ObsidianCard,
        border = BorderStroke(1.dp, if (isActive) CyanElectric else ObsidianOutline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = node.address,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${node.protocol.label} · ${node.country} · ${node.source}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = if (node.isReachable) "${node.pingMs} ms" else "TIMEOUT",
                    dotColor = pingColor
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (node.protocol == ProxyProtocol.VPNGATE && node.ovpnBase64.isNotBlank()) {
                    Button(
                        onClick = onExportOvpn,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletShizuku, contentColor = InkPrimary)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Guardar .ovpn", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onConnectWithVpn,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isActive) EmeraldOnline else CyanElectric,
                            contentColor = ObsidianDeep
                        )
                    ) {
                        Text(if (isActive) "VPN Activa" else "Conectar VPN", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onTest,
                        enabled = !isTesting,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CyanElectric)
                        } else {
                            Text("Probar IP", color = InkPrimary)
                        }
                    }
                }
                IconButton(onClick = onSave) {
                    Icon(Icons.Rounded.BookmarkBorder, contentDescription = "Guardar proxy", tint = InkSecondary)
                }
            }
        }
    }
}

@Composable
private fun ManualProxyDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, ProxyProtocol, String) -> Unit
) {
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8080") }
    var country by remember { mutableStateOf("US") }
    var protocol by remember { mutableStateOf(ProxyProtocol.HTTP) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Agregar Proxy / Servidor manual", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("IP o Hostname") },
                    placeholder = { Text("ej. 45.77.12.34") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = port,
                        onValueChange = { if (it.all(Char::isDigit)) port = it },
                        label = { Text("Puerto") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it.take(4) },
                        label = { Text("País") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ProxyProtocol.HTTP, ProxyProtocol.SOCKS5).forEach { p ->
                        FilterChip(
                            selected = protocol == p,
                            onClick = { protocol = p },
                            label = { Text(p.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(host, port, protocol, country) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
            ) {
                Text("Agregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = InkMuted) }
        }
    )
}
