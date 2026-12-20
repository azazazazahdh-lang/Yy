package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountContainerEntity
import com.example.data.InstanceStatus
import com.example.data.NavTab
import com.example.data.OFFICIAL_VMOS_URL
import com.example.data.OrientationMode
import com.example.data.StreamCodec
import com.example.data.StreamResolution
import com.example.data.StreamSettings
import com.example.data.VamosPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberAfk
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanElectric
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeLauncherScreen(
    prefs: VamosPreferences,
    vpnTunnelState: VpnTunnelState,
    containers: List<AccountContainerEntity>,
    cloudPingMs: Int?,
    isShizukuInstalled: Boolean,
    onUpdateSettings: (StreamSettings) -> Unit,
    onLaunchPlayer: (Long?) -> Unit,
    onNavigateTab: (NavTab) -> Unit,
    onRefreshPing: () -> Unit,
    onCopyUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = prefs.streamSettings
    val activeCount = containers.count { it.status == InstanceStatus.RUNNING.name || it.status == InstanceStatus.AFK.name }
    val pingDisplay = when {
        cloudPingMs == null -> "Midiendo..."
        cloudPingMs < 0 -> "Offline"
        else -> "$cloudPingMs ms"
    }
    val pingColor = when {
        cloudPingMs == null -> InkMuted
        cloudPingMs < 0 -> AmberAfk
        cloudPingMs < 110 -> EmeraldOnline
        else -> AmberAfk
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ObsidianCard)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_cloud_1797788330663),
                    contentDescription = "Vamos Cloud infraestructura en la nube",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianDeep.copy(alpha = 0.28f),
                                    ObsidianDeep.copy(alpha = 0.72f),
                                    ObsidianDeep.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = "CLOUD 24/7 ONLINE", dotColor = EmeraldOnline)
                        IconButton(
                            onClick = onRefreshPing,
                            modifier = Modifier.testTag("refresh_ping_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Medir ping real",
                                tint = CyanElectric
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Vamos Cloud",
                            style = MaterialTheme.typography.displaySmall,
                            color = InkPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Teléfonos Android en la nube 24/7 · Multi-cuenta aislada, proxy automático y HUD 100% táctil.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "cloud.vmoscloud.com",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanElectric
                            )
                            Text(
                                text = "•",
                                color = InkMuted
                            )
                            Text(
                                text = pingDisplay,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = pingColor
                            )
                        }
                    }
                }
            }
        }

        // Pre-Launcher Status Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip(
                    label = "Instancias",
                    value = "$activeCount / ${containers.size}",
                    accent = EmeraldOnline,
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "VPN / Red",
                    value = when {
                        vpnTunnelState.isConnected -> "VPN ON"
                        prefs.proxyEnabled -> "${prefs.activeProxyPing} ms"
                        else -> "Directa"
                    },
                    accent = if (vpnTunnelState.isConnected || prefs.proxyEnabled) EmeraldOnline else AmberAfk,
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "Shizuku",
                    value = if (isShizukuInstalled) "Listo" else "ADB",
                    accent = if (isShizukuInstalled) VioletShizuku else InkSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Primary Pre-Launcher CTA Card
        item {
            GlassCard(borderColor = CyanElectric.copy(alpha = 0.5f), containerColor = ObsidianCardHigh) {
                SectionHeader(
                    title = "Lanzador Previo Inteligente",
                    subtitle = "Configura red, streaming y controles antes de abrir la sesión oficial",
                    icon = Icons.Rounded.Bolt
                )
                Spacer(Modifier.height(12.dp))

                // Checklist rows
                PreLaunchCheckRow(
                    icon = Icons.Rounded.VpnKey,
                    title = when {
                        vpnTunnelState.isConnected -> "VPN del sistema conectada (${vpnTunnelState.activeDnsLabel})"
                        prefs.proxyEnabled -> "Proxy activo: ${prefs.activeProxyHost}:${prefs.activeProxyPort}"
                        else -> "VPN / Proxy no activo (toca para conectar)"
                    },
                    subtitle = when {
                        vpnTunnelState.isConnected -> vpnTunnelState.modeDescription
                        prefs.proxyEnabled -> "${prefs.activeProxyProtocol} · ${prefs.activeProxyCountry} · ${prefs.activeProxyPing} ms"
                        else -> "Solicitará permiso VPN de Android y te permite elegir DNS o proxy"
                    },
                    done = vpnTunnelState.isConnected || prefs.proxyEnabled,
                    onClick = { onNavigateTab(NavTab.NETWORK) }
                )
                Spacer(Modifier.height(8.dp))
                PreLaunchCheckRow(
                    icon = Icons.Rounded.Terminal,
                    title = if (isShizukuInstalled) "Shizuku detectado en el dispositivo" else "Shizuku opcional (comandos ADB listos)",
                    subtitle = if (isShizukuInstalled) "Optimización global de proxy y WebRTC disponible" else "Abre la guía y scripts ADB en la pestaña Shizuku",
                    done = isShizukuInstalled,
                    onClick = { onNavigateTab(NavTab.SHIZUKU) }
                )
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = { onLaunchPlayer(containers.firstOrNull()?.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("launch_vmos_cloud_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanElectric,
                        contentColor = ObsidianDeep
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Lanzar cloud.vmoscloud.com",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OFFICIAL_VMOS_URL))
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_external_browser_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = InkSecondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Navegador", color = InkPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onCopyUrl,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_official_url_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Icon(
                            Icons.Rounded.CloudQueue,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = CyanElectric
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar enlace", color = InkPrimary, maxLines = 1)
                    }
                }
            }
        }

        // Stream Tuning Quick Settings
        item {
            GlassCard {
                SectionHeader(
                    title = "Streaming WebRTC / H.265",
                    subtitle = "Ajusta calidad, FPS y ahorro antes de iniciar sesión",
                    icon = Icons.Rounded.Speed
                )
                Spacer(Modifier.height(10.dp))

                Text("Resolución adaptativa", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StreamResolution.entries.forEach { res ->
                        FilterChip(
                            selected = settings.resolution == res,
                            onClick = { onUpdateSettings(settings.copy(resolution = res)) },
                            label = { Text(res.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("res_chip_${res.label}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Tasa de refresco y códec", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(60, 120).forEach { fps ->
                        FilterChip(
                            selected = settings.fps == fps,
                            onClick = { onUpdateSettings(settings.copy(fps = fps)) },
                            label = { Text("$fps FPS") },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                    StreamCodec.entries.forEach { codec ->
                        FilterChip(
                            selected = settings.codec == codec,
                            onClick = { onUpdateSettings(settings.copy(codec = codec)) },
                            label = { Text(codec.label.removePrefix("WebRTC · ")) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Bloqueo de rotación inicial", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrientationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.rotationMode == mode,
                            onClick = { onUpdateSettings(settings.copy(rotationMode = mode)) },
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
                CompactSwitchRow(
                    title = "Pantalla limpia al entrar",
                    subtitle = "Oculta barras, cámara y grabación para no tapar la web",
                    checked = settings.immersiveCleanStart,
                    onCheckedChange = { onUpdateSettings(settings.copy(immersiveCleanStart = it)) }
                )
                CompactSwitchRow(
                    title = "Ahorro de datos en segundo plano",
                    subtitle = "Reduce bitrate cuando la pantalla está en modo AFK",
                    checked = settings.dataSaver,
                    onCheckedChange = { onUpdateSettings(settings.copy(dataSaver = it)) }
                )
                CompactSwitchRow(
                    title = "Aislamiento de red entre cuentas",
                    subtitle = "Contenedores con perfiles y cookies separados",
                    checked = settings.networkIsolation,
                    onCheckedChange = { onUpdateSettings(settings.copy(networkIsolation = it)) }
                )
            }
        }

        // Official Landing Feature Matrix (Web / APK / PWA / TWA)
        item {
            GlassCard {
                SectionHeader(
                    title = "Web Oficial, APK y Modo PWA/TWA",
                    subtitle = "Paquete base listo para distribución directa e instalación segura",
                    icon = Icons.Rounded.Download
                )
                Spacer(Modifier.height(10.dp))
                FeatureGridItem(
                    icon = Icons.Rounded.Layers,
                    title = "Multi-Cuenta en una sola sesión",
                    desc = "Abre múltiples contenedores aislados con sesiones independientes desde la pestaña Cuentas.",
                    accent = CyanElectric,
                    onClick = { onNavigateTab(NavTab.INSTANCES) }
                )
                Spacer(Modifier.height(8.dp))
                FeatureGridItem(
                    icon = Icons.Rounded.TouchApp,
                    title = "Controles 100% táctiles y macros",
                    desc = "HUD configurable por código compartible, sin depender de teclado, ratón o gamepad.",
                    accent = EmeraldOnline,
                    onClick = { onLaunchPlayer(containers.firstOrNull()?.id) }
                )
                Spacer(Modifier.height(8.dp))
                FeatureGridItem(
                    icon = Icons.Rounded.Shield,
                    title = "Empaquetado TWA / WebView APK",
                    desc = "Incluye manifest.json, assetlinks.json, endpoints WebSocket/REST y guía Gradle paso a paso.",
                    accent = VioletShizuku,
                    onClick = { onNavigateTab(NavTab.SHIZUKU) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun PreLaunchCheckRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    done: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianDeep.copy(alpha = 0.65f),
        border = BorderStroke(
            1.dp,
            if (done) EmeraldOnline.copy(alpha = 0.45f) else ObsidianOutline
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background((if (done) EmeraldOnline else CyanElectric).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (done) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (done) EmeraldOnline else CyanElectric,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianDeep,
                checkedTrackColor = CyanElectric
            )
        )
    }
}

@Composable
private fun FeatureGridItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianDeep.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
            Text(text = desc, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
    }
}
