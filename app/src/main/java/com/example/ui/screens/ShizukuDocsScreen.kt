package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SeedAndDocs
import com.example.data.VamosPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoCodeBlock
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
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletShizuku

@Composable
fun ShizukuDocsScreen(
    prefs: VamosPreferences,
    isShizukuInstalled: Boolean,
    shizukuLog: List<String>,
    onExecuteCommand: (String, String) -> Unit,
    onClearLog: () -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var customCommand by remember { mutableStateOf("") }
    val commands = remember(prefs.activeProxyHost, prefs.activeProxyPort) {
        SeedAndDocs.buildShizukuCommands(prefs.activeProxyHost, prefs.activeProxyPort)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(borderColor = VioletShizuku.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shizuku / ADB & Docs", style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                        Text(
                            "Optimización avanzada, endpoints WebSocket/API y guía APK/TWA/PWA.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    StatusPill(
                        label = if (isShizukuInstalled) "SHIZUKU OK" else "MODO ADB",
                        dotColor = if (isShizukuInstalled) EmeraldOnline else AmberAfk
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Comandos" to Icons.Rounded.Terminal, "API / WS" to Icons.Rounded.Api, "Guía APK" to Icons.Rounded.Build)
                        .forEachIndexed { idx, (label, icon) ->
                            FilterChip(
                                selected = selectedSubTab == idx,
                                onClick = { selectedSubTab = idx },
                                label = { Text(label, maxLines = 1) },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("shizuku_tab_$idx"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletContainer,
                                    selectedLabelColor = InkPrimary,
                                    selectedLeadingIconColor = VioletShizuku
                                )
                            )
                        }
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                // Custom Command Input
                item {
                    GlassCard {
                        SectionHeader(
                            title = "Ejecutar comando personalizado",
                            subtitle = "Se copia y registra para shell Shizuku o ADB inalámbrico",
                            icon = Icons.Rounded.Terminal
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customCommand,
                            onValueChange = { customCommand = it },
                            label = { Text("Comando ADB / Shizuku") },
                            placeholder = { Text("settings put global http_proxy host:port") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_shizuku_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (customCommand.isNotBlank()) {
                                    onExecuteCommand(customCommand.trim(), "Comando personalizado")
                                    customCommand = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_custom_shizuku_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletShizuku, contentColor = InkPrimary)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Preparar y copiar comando", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Live Console Log
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianDeep)
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CONSOLA DE SALIDA", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                            IconButton(onClick = onClearLog) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = "Limpiar consola", tint = InkMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        shizukuLog.takeLast(8).forEach { line ->
                            Text(
                                text = line,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = when {
                                    line.startsWith("$") -> CyanElectric
                                    line.startsWith("[PROXY]") || line.startsWith("[WEBVIEW]") -> EmeraldOnline
                                    line.startsWith("[AVISO]") -> AmberAfk
                                    else -> InkSecondary
                                }
                            )
                        }
                    }
                }

                // Command Templates
                items(commands, key = { it.id }) { cmd ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cmd.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = VioletShizuku)
                                StatusPill(
                                    label = cmd.riskLevel.uppercase(),
                                    dotColor = if (cmd.riskLevel == "Seguro") EmeraldOnline else AmberAfk
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(cmd.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text(cmd.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            Spacer(Modifier.height(8.dp))
                            MonoCodeBlock(
                                code = cmd.command,
                                title = "SHELL",
                                onCopy = { onExecuteCommand(cmd.command, cmd.title) }
                            )
                        }
                    }
                }
            }

            1 -> {
                item {
                    SectionHeader(
                        title = "Endpoints REST / WebSocket",
                        subtitle = "Arquitectura de referencia para Vamos Cloud + APIs públicas reales"
                    )
                }
                items(SeedAndDocs.apiEndpoints, key = { it.path }) { ep ->
                    val badgeColor = when (ep.method) {
                        "WSS" -> VioletShizuku
                        "GET" -> EmeraldOnline
                        else -> CyanElectric
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = ep.method, dotColor = badgeColor)
                                Text(ep.category, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = ep.path,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(ep.description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Spacer(Modifier.height(8.dp))
                            MonoCodeBlock(
                                code = ep.payloadSample,
                                title = "PAYLOAD / PARAMS",
                                onCopy = { onCopyText(ep.path, "${ep.method} ${ep.path}\n${ep.payloadSample}") }
                            )
                        }
                    }
                }
            }

            else -> {
                item {
                    GlassCard {
                        SectionHeader(
                            title = "Guía paso a paso: APK / TWA / PWA",
                            subtitle = "Lista para compilar con Gradle o Bubblewrap CLI",
                            icon = Icons.Rounded.Build
                        )
                        Spacer(Modifier.height(8.dp))
                        SeedAndDocs.buildApkSteps.forEach { (title, desc) ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = CyanElectric)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }
                    }
                }
                item {
                    GlassCard {
                        Text("manifest.json (Modo PWA)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Spacer(Modifier.height(6.dp))
                        MonoCodeBlock(
                            code = SeedAndDocs.pwaManifestJson,
                            title = "WEB MANIFEST",
                            onCopy = { onCopyText("manifest.json", SeedAndDocs.pwaManifestJson) }
                        )
                    }
                }
                item {
                    GlassCard {
                        Text("assetlinks.json (Digital Asset Links TWA)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Spacer(Modifier.height(6.dp))
                        MonoCodeBlock(
                            code = SeedAndDocs.assetLinksJson,
                            title = ".well-known/assetlinks.json",
                            onCopy = { onCopyText("assetlinks.json", SeedAndDocs.assetLinksJson) }
                        )
                    }
                }
                item {
                    GlassCard {
                        Text("Comandos Gradle y Bubblewrap", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Spacer(Modifier.height(6.dp))
                        val gradleCmd = "./gradlew assembleRelease\n# o generar AAB para Google Play:\n./gradlew bundleRelease"
                        MonoCodeBlock(
                            code = gradleCmd,
                            title = "BUILD CLI",
                            onCopy = { onCopyText("Comandos Gradle", gradleCmd) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
