package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountContainerEntity
import com.example.data.InstanceStatus
import com.example.data.OFFICIAL_VMOS_URL
import com.example.data.SeedAndDocs
import com.example.ui.components.GlassCard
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstancesScreen(
    containers: List<AccountContainerEntity>,
    onOpenInPlayer: (Long) -> Unit,
    onCreateContainer: (name: String, emailHint: String, region: String, androidVer: String, spec: String, url: String) -> Unit,
    onUpdateStatus: (AccountContainerEntity, InstanceStatus) -> Unit,
    onUpdateConfig: (AccountContainerEntity) -> Unit,
    onDeleteContainer: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingContainer by remember { mutableStateOf<AccountContainerEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianCard)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_multi_node_1797788331291),
                    contentDescription = "Contenedores multi-cuenta aislados",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianDeep.copy(alpha = 0.94f),
                                    ObsidianDeep.copy(alpha = 0.58f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(label = "${containers.size} PERFILES AISLADOS", dotColor = CyanElectric)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Multi-Cuenta & AFK",
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "Sesiones independientes, granja 24/7 y región configurable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_container_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanElectric,
                                contentColor = ObsidianDeep
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nueva")
                        }
                    }
                }
            }
        }

        if (containers.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Sin contenedores creados", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            "Crea tu primer perfil aislado para abrir una cuenta independiente de Vamos Cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }
            }
        } else {
            items(containers, key = { it.id }) { container ->
                InstanceCard(
                    container = container,
                    onOpen = { onOpenInPlayer(container.id) },
                    onStatusChange = { status -> onUpdateStatus(container, status) },
                    onConfigure = { editingContainer = container },
                    onDelete = { onDeleteContainer(container.id) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showCreateDialog) {
        CreateContainerDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, hint, region, androidVer, spec, url ->
                onCreateContainer(name, hint, region, androidVer, spec, url)
                showCreateDialog = false
            }
        )
    }

    editingContainer?.let { target ->
        ContainerSettingsDialog(
            container = target,
            onDismiss = { editingContainer = null },
            onSave = { updated ->
                onUpdateConfig(updated)
                editingContainer = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstanceCard(
    container: AccountContainerEntity,
    onOpen: () -> Unit,
    onStatusChange: (InstanceStatus) -> Unit,
    onConfigure: () -> Unit,
    onDelete: () -> Unit
) {
    val status = runCatching { InstanceStatus.valueOf(container.status) }.getOrDefault(InstanceStatus.STANDBY)
    val statusColor = when (status) {
        InstanceStatus.RUNNING -> EmeraldOnline
        InstanceStatus.AFK -> AmberAfk
        InstanceStatus.STANDBY -> CyanElectric
        InstanceStatus.RESTARTING -> VioletShizuku
        InstanceStatus.STOPPED -> CrimsonAlert
    }
    val region = SeedAndDocs.regions.firstOrNull { it.code == container.regionCode }

    GlassCard(
        borderColor = if (status == InstanceStatus.AFK) AmberAfk.copy(alpha = 0.45f) else ObsidianOutline
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = container.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${container.emailHint} · ${container.androidVersion} · ${container.specTier}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(label = status.label.uppercase(), dotColor = statusColor)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${region?.flag ?: "🌐"} ${region?.code ?: container.regionCode}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = CyanElectric
            )
            Text(
                text = "⏱ ${container.scheduleOn}–${container.scheduleOff}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            if (container.autoReconnect) {
                Text(
                    text = "Auto-Reconexión",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldOnline
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onOpen,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("open_instance_${container.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanElectric,
                    contentColor = ObsidianDeep
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Abrir Streaming", fontWeight = FontWeight.Bold, maxLines = 1)
            }
            IconButton(
                onClick = onConfigure,
                modifier = Modifier.testTag("config_instance_${container.id}")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Configurar instancia", tint = InkSecondary)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_instance_${container.id}")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Borrar instancia", tint = CrimsonAlert)
            }
        }

        Spacer(Modifier.height(8.dp))
        // Lifecycle Actions (Encender, AFK, Reiniciar, Suspender, Restaurar)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LifecycleMiniChip("Encender", Icons.Rounded.PowerSettingsNew, EmeraldOnline) {
                onStatusChange(InstanceStatus.RUNNING)
            }
            LifecycleMiniChip("AFK 24/7", Icons.Rounded.Bedtime, AmberAfk) {
                onStatusChange(InstanceStatus.AFK)
            }
            LifecycleMiniChip("Reiniciar", Icons.Rounded.Refresh, VioletShizuku) {
                onStatusChange(InstanceStatus.RESTARTING)
            }
            LifecycleMiniChip("Suspender", Icons.Rounded.Pause, CyanElectric) {
                onStatusChange(InstanceStatus.STANDBY)
            }
            LifecycleMiniChip("Restaurar", Icons.Rounded.Restore, InkSecondary) {
                onStatusChange(InstanceStatus.STOPPED)
            }
        }
    }
}

@Composable
private fun LifecycleMiniChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkPrimary, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateContainerDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emailHint by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf(OFFICIAL_VMOS_URL) }
    var selectedRegion by remember { mutableStateOf("US-E") }
    var selectedAndroid by remember { mutableStateOf("Android 13") }
    var selectedSpec by remember { mutableStateOf("6 vCPU · 8 GB RAM") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Nueva cuenta aislada", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del perfil") },
                    placeholder = { Text("Ej. Cuenta Principal #4") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_container_name_input")
                )
                OutlinedTextField(
                    value = emailHint,
                    onValueChange = { emailHint = it },
                    label = { Text("Etiqueta / correo de referencia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = { Text("URL destino") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Región del servidor", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedAndDocs.regions.take(5).forEach { r ->
                        FilterChip(
                            selected = selectedRegion == r.code,
                            onClick = { selectedRegion = r.code },
                            label = { Text("${r.flag} ${r.code}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Android 12", "Android 13", "Android 14").forEach { ver ->
                        FilterChip(
                            selected = selectedAndroid == ver,
                            onClick = { selectedAndroid = ver },
                            label = { Text(ver) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("4 vCPU · 6 GB RAM", "6 vCPU · 8 GB RAM", "8 vCPU · 12 GB RAM").forEach { s ->
                        FilterChip(
                            selected = selectedSpec == s,
                            onClick = { selectedSpec = s },
                            label = { Text(s.substringBefore(" ·")) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, emailHint, selectedRegion, selectedAndroid, selectedSpec, customUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep),
                modifier = Modifier.testTag("confirm_create_container_button")
            ) {
                Text("Crear perfil")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = InkMuted) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContainerSettingsDialog(
    container: AccountContainerEntity,
    onDismiss: () -> Unit,
    onSave: (AccountContainerEntity) -> Unit
) {
    var scheduleOn by remember { mutableStateOf(container.scheduleOn) }
    var scheduleOff by remember { mutableStateOf(container.scheduleOff) }
    var regionCode by remember { mutableStateOf(container.regionCode) }
    var autoReconnect by remember { mutableStateOf(container.autoReconnect) }
    var batterySaver by remember { mutableStateOf(container.batterySaver) }
    var afkEnabled by remember { mutableStateOf(container.afkEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = CyanElectric)
                Spacer(Modifier.width(8.dp))
                Text(container.name, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Programación diaria (ON / OFF)", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scheduleOn,
                        onValueChange = { scheduleOn = it },
                        label = { Text("Encender") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = scheduleOff,
                        onValueChange = { scheduleOff = it },
                        label = { Text("Apagar") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Región", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedAndDocs.regions.forEach { r ->
                        FilterChip(
                            selected = regionCode == r.code,
                            onClick = { regionCode = r.code },
                            label = { Text("${r.flag} ${r.code}") }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo AFK / Granja 24/7", color = InkPrimary)
                    Switch(checked = afkEnabled, onCheckedChange = { afkEnabled = it }, colors = SwitchDefaults.colors(checkedTrackColor = AmberAfk))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-reconexión WebRTC", color = InkPrimary)
                    Switch(checked = autoReconnect, onCheckedChange = { autoReconnect = it }, colors = SwitchDefaults.colors(checkedTrackColor = CyanElectric))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Ahorro batería y datos", color = InkPrimary)
                    Switch(checked = batterySaver, onCheckedChange = { batterySaver = it }, colors = SwitchDefaults.colors(checkedTrackColor = EmeraldOnline))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        container.copy(
                            scheduleOn = scheduleOn.trim().ifBlank { "08:00" },
                            scheduleOff = scheduleOff.trim().ifBlank { "23:30" },
                            regionCode = regionCode,
                            autoReconnect = autoReconnect,
                            batterySaver = batterySaver,
                            afkEnabled = afkEnabled
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar", color = InkMuted) }
        }
    )
}
