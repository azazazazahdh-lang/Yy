package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RedeemedCodeEntity
import com.example.data.SeedAndDocs
import com.example.data.SessionLogEntity
import com.example.data.VamosPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberAfk
import com.example.ui.theme.CrimsonAlert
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
import com.example.ui.theme.VioletShizuku

@Composable
fun SecurityPlansScreen(
    prefs: VamosPreferences,
    totpState: Pair<String, Int>,
    sessionLogs: List<SessionLogEntity>,
    redeemedCodes: List<RedeemedCodeEntity>,
    onToggleTotp: (Boolean) -> Unit,
    onRegenerateTotp: () -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onToggleNetworkIsolation: (Boolean) -> Unit,
    onRevokeSession: (Long) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSelectPlan: (String) -> Unit,
    onUpdateAlertThreshold: (Int) -> Unit,
    onRedeemCode: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPinDialog by remember { mutableStateOf(false) }
    var giftCodeInput by remember { mutableStateOf("") }
    val (totpCode, secondsLeft) = totpState

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 2FA TOTP Card (Real RFC-6238!)
        item {
            GlassCard(borderColor = CyanElectric.copy(alpha = 0.4f)) {
                SectionHeader(
                    title = "Autenticación 2FA (TOTP Real)",
                    subtitle = "Código temporal RFC-6238 de 6 dígitos cada 30 segundos",
                    icon = Icons.Rounded.VerifiedUser,
                    trailing = {
                        Switch(
                            checked = prefs.totpEnabled,
                            onCheckedChange = onToggleTotp,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = EmeraldOnline)
                        )
                    }
                )
                if (prefs.totpEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianDeep)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${totpCode.take(3)} ${totpCode.takeLast(3)}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = CyanElectric,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = "Expira en ${secondsLeft}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (secondsLeft <= 6) AmberAfk else InkMuted
                            )
                        }
                        Row {
                            IconButton(onClick = { onCopyText("Código 2FA", totpCode) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar código 2FA", tint = InkPrimary)
                            }
                            IconButton(onClick = onRegenerateTotp) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Regenerar llave 2FA", tint = VioletShizuku)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (secondsLeft / 30f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (secondsLeft <= 6) AmberAfk else CyanElectric,
                        trackColor = ObsidianDeep
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Semilla Base32: ${prefs.totpSecret}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }
        }

        // Session Lock & Network Isolation
        item {
            GlassCard {
                SectionHeader(
                    title = "Bloqueo y Aislamiento",
                    subtitle = "Protege tus cuentas con PIN SHA-256 y red aislada",
                    icon = Icons.Rounded.Security
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bloqueo por PIN local", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text(
                            if (prefs.pinEnabled) "PIN configurado y cifrado (SHA-256 + salt)" else "Desactivado",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = prefs.pinEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showPinDialog = true else onDisablePin()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = CyanElectric)
                    )
                }
                if (prefs.pinEnabled) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onLockNow,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanElectric)
                        Spacer(Modifier.width(6.dp))
                        Text("Bloquear sesión ahora", color = InkPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aislamiento de red estricto", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text("Evita cruce de cookies/WebRTC entre contenedores", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Switch(
                        checked = prefs.streamSettings.networkIsolation,
                        onCheckedChange = onToggleNetworkIsolation,
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = EmeraldOnline)
                    )
                }
            }
        }

        // Credits, Usage Alert & Referral
        item {
            GlassCard(borderColor = AmberAfk.copy(alpha = 0.4f)) {
                SectionHeader(
                    title = "Créditos, Alertas y Referidos",
                    subtitle = "Controla consumo y canjea códigos de regalo",
                    icon = Icons.Rounded.CardGiftcard
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Saldo disponible", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        Text(
                            text = "${prefs.creditsBalance} CR",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = AmberAfk
                        )
                    }
                    StatusPill(
                        label = (SeedAndDocs.billingPlans.firstOrNull { it.id == prefs.activePlanId }?.name ?: "PRO").uppercase(),
                        dotColor = CyanElectric
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Alerta de consumo al ${prefs.usageAlertThresholdPct}% del plan",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Slider(
                    value = prefs.usageAlertThresholdPct.toFloat(),
                    onValueChange = { onUpdateAlertThreshold(it.toInt()) },
                    valueRange = 20f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = CyanElectric,
                        activeTrackColor = CyanElectric
                    )
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = giftCodeInput,
                        onValueChange = { giftCodeInput = it },
                        label = { Text("Código de regalo") },
                        placeholder = { Text("VAMOS2026") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("gift_code_input")
                    )
                    Button(
                        onClick = {
                            onRedeemCode(giftCodeInput)
                            giftCodeInput = ""
                        },
                        modifier = Modifier.heightIn(min = 52.dp).testTag("redeem_gift_code_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberAfk, contentColor = ObsidianDeep)
                    ) {
                        Text("Canjear", fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "Códigos demo: VAMOS2026 · CLOUDPRO · AFK247 · SHIZUKU",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )

                if (redeemedCodes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Canjeados: ${redeemedCodes.joinToString(", ") { "${it.code} (+${it.rewardCredits})" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldOnline
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onCopyText(
                            "Enlace referido",
                            "Únete a Vamos Cloud con mi código ${prefs.referralCode}: https://cloud.vmoscloud.com/?ref=${prefs.referralCode}"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanElectric)
                    Spacer(Modifier.width(6.dp))
                    Text("Copiar enlace referido (${prefs.referralCode})", color = InkPrimary)
                }
            }
        }

        // Billing Plans
        item {
            SectionHeader(
                title = "Planes Vamos Cloud",
                subtitle = "Elige capacidad para streaming y granjas AFK 24/7",
                icon = Icons.Rounded.WorkspacePremium
            )
        }
        items(SeedAndDocs.billingPlans, key = { it.id }) { plan ->
            val selected = prefs.activePlanId == plan.id
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) CyanContainer.copy(alpha = 0.4f) else ObsidianCard,
                border = BorderStroke(1.dp, if (selected) CyanElectric else if (plan.isRecommended) VioletShizuku else ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(plan.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text("${plan.specs} · ${plan.instances}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        Text(
                            text = plan.priceMonthly,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = CyanElectric
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    plan.highlights.forEach { h ->
                        Text("• $h", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSelectPlan(plan.id) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) EmeraldOnline else CyanElectric,
                            contentColor = ObsidianDeep
                        )
                    ) {
                        Text(if (selected) "Plan Actual" else "Seleccionar ${plan.name}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Active Sessions / Revocation Log
        item {
            GlassCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sesiones recientes (${sessionLogs.count { it.isActive }} activas)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    TextButton(onClick = onRevokeAllSessions) {
                        Text("Revocar todas", color = CrimsonAlert)
                    }
                }
                Spacer(Modifier.height(6.dp))
                sessionLogs.take(6).forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${log.containerName} · ${log.event}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (log.isActive) InkPrimary else InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(log.endpoint, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                        if (log.isActive) {
                            IconButton(onClick = { onRevokeSession(log.id) }) {
                                Icon(Icons.Rounded.Logout, contentDescription = "Revocar sesión", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            Text("Revocada", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showPinDialog) {
        var pinText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Configurar PIN de bloqueo", color = InkPrimary) },
            text = {
                OutlinedTextField(
                    value = pinText,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinText = it },
                    label = { Text("PIN (4 a 8 dígitos)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEnablePin(pinText)
                        showPinDialog = false
                    },
                    enabled = pinText.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
                ) {
                    Text("Activar PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancelar", color = InkMuted) }
            }
        )
    }
}
