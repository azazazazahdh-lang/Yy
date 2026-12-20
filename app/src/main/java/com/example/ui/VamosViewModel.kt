package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountContainerEntity
import com.example.data.InstanceStatus
import com.example.data.MacroStep
import com.example.data.OFFICIAL_VMOS_URL
import com.example.data.PreferencesStore
import com.example.data.ProxyNode
import com.example.data.ProxyProtocol
import com.example.data.ProxyScannerService
import com.example.data.ProxySortMode
import com.example.data.PublicIpInfo
import com.example.data.RedeemedCodeEntity
import com.example.data.SavedProxyEntity
import com.example.data.SecurityAndSystemUtils
import com.example.data.SeedAndDocs
import com.example.data.SessionLogEntity
import com.example.data.StreamSettings
import com.example.data.TouchMacroEntity
import com.example.data.TouchProfile
import com.example.data.VamosDatabase
import com.example.data.VamosPreferences
import com.example.data.VamosRepository
import com.example.data.VpnConfig
import com.example.vpn.VamosVpnService
import com.example.vpn.VpnTunnelState
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NetworkUiState(
    val isScanning: Boolean = false,
    val statusText: String = "Listo para buscar nodos públicos gratuitos",
    val nodes: List<ProxyNode> = emptyList(),
    val sourcesSummary: List<String> = emptyList(),
    val errorNote: String? = null,
    val sortMode: ProxySortMode = ProxySortMode.FASTEST,
    val protocolFilter: ProxyProtocol? = null,
    val testingNodeId: String? = null,
    val lastTestOutput: String? = null,
    val pickedApkName: String? = null,
    val pickedApkSizeKb: Long = 0L,
    val publicIpInfo: PublicIpInfo? = null,
    val isCheckingIp: Boolean = false,
    val ipCheckError: String? = null,
    val pendingOvpnNode: ProxyNode? = null
)

class VamosViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx: Context = application.applicationContext
    private val db = VamosDatabase.getInstance(ctx)
    private val repository = VamosRepository(db.dao())
    private val prefsStore = PreferencesStore(ctx)
    private val proxyScanner = ProxyScannerService()

    val prefs: StateFlow<VamosPreferences> = prefsStore.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VamosPreferences()
    )

    val containers: StateFlow<List<AccountContainerEntity>> = repository.containers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedProxies: StateFlow<List<SavedProxyEntity>> = repository.savedProxies.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val macros: StateFlow<List<TouchMacroEntity>> = repository.macros.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val redeemedCodes: StateFlow<List<RedeemedCodeEntity>> = repository.redeemedCodes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val sessionLogs: StateFlow<List<SessionLogEntity>> = repository.sessionLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _networkState = MutableStateFlow(NetworkUiState())
    val networkState: StateFlow<NetworkUiState> = _networkState.asStateFlow()

    val vpnTunnelState: StateFlow<VpnTunnelState> = VamosVpnService.state

    private val _cloudPingMs = MutableStateFlow<Int?>(null)
    val cloudPingMs: StateFlow<Int?> = _cloudPingMs.asStateFlow()

    private val _isShizukuInstalled = MutableStateFlow(SecurityAndSystemUtils.isShizukuInstalled(ctx))
    val isShizukuInstalled: StateFlow<Boolean> = _isShizukuInstalled.asStateFlow()

    private val _shizukuLog = MutableStateFlow(
        listOf(
            "[VamosOS] Consola Shizuku/ADB inicializada.",
            "[INFO] Comprueba que Shizuku esté activo para aplicar cambios globales."
        )
    )
    val shizukuLog: StateFlow<List<String>> = _shizukuLog.asStateFlow()

    private val _storageInfo = MutableStateFlow(SecurityAndSystemUtils.getStorageInfo(ctx))
    val storageInfo: StateFlow<SecurityAndSystemUtils.StorageInfo> = _storageInfo.asStateFlow()

    private val _totpState = MutableStateFlow("000000" to 30)
    val totpState: StateFlow<Pair<String, Int>> = _totpState.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _activeContainerId = MutableStateFlow<Long?>(null)
    val activeContainerId: StateFlow<Long?> = _activeContainerId.asStateFlow()

    private val _playerOpen = MutableStateFlow(false)
    val playerOpen: StateFlow<Boolean> = _playerOpen.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val p = prefsStore.prefsFlow.first()
            if (p.pinEnabled && p.pinHash.isNotBlank()) {
                _isAppLocked.value = true
            }
            measureCloudPing()
            checkPublicIp(viaActiveProxy = false)
        }
        viewModelScope.launch {
            while (true) {
                val secret = prefs.value.totpSecret.ifBlank { "JBSWY3DPEHPK3PXP" }
                _totpState.value = SecurityAndSystemUtils.generateTotpCode(secret)
                delay(1000L)
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun refreshSystemStatus() {
        _isShizukuInstalled.value = SecurityAndSystemUtils.isShizukuInstalled(ctx)
        _storageInfo.value = SecurityAndSystemUtils.getStorageInfo(ctx)
        measureCloudPing()
    }

    fun measureCloudPing() {
        viewModelScope.launch {
            val ping = proxyScanner.measureCloudTargetPing("cloud.vmoscloud.com", 443)
            _cloudPingMs.value = if (ping > 0) ping else -1
        }
    }

    fun updateStreamSettings(settings: StreamSettings) {
        viewModelScope.launch {
            prefsStore.updateStreamSettings(settings)
        }
    }

    fun openCloudPlayer(containerId: Long? = null) {
        val target = containerId ?: _activeContainerId.value ?: containers.value.firstOrNull()?.id
        _activeContainerId.value = target
        _playerOpen.value = true
        val cName = containers.value.firstOrNull { it.id == target }?.name ?: "Sesión Principal"
        viewModelScope.launch {
            repository.logSession(cName, "Streaming WebView abierto", OFFICIAL_VMOS_URL)
        }
        measureCloudPing()
    }

    fun switchActiveContainer(containerId: Long) {
        _activeContainerId.value = containerId
        val cName = containers.value.firstOrNull { it.id == containerId }?.name ?: "Contenedor"
        viewModelScope.launch {
            repository.logSession(cName, "Cambio rápido de cuenta aislada", OFFICIAL_VMOS_URL)
        }
        showMessage("Cambiado a $cName")
    }

    fun closeCloudPlayer() {
        _playerOpen.value = false
    }

    fun createContainer(
        name: String,
        emailHint: String,
        regionCode: String,
        androidVersion: String,
        specTier: String,
        customUrl: String = OFFICIAL_VMOS_URL
    ) {
        val cleanName = name.trim().ifBlank { "Cuenta Cloud #${containers.value.size + 1}" }
        val cleanUrl = if (customUrl.startsWith("http://") || customUrl.startsWith("https://")) {
            customUrl.trim()
        } else OFFICIAL_VMOS_URL
        viewModelScope.launch {
            val key = "vamos_profile_${System.currentTimeMillis()}"
            repository.insertContainer(
                AccountContainerEntity(
                    name = cleanName,
                    emailHint = emailHint.trim().ifBlank { "Sesión aislada" },
                    profileKey = key,
                    targetUrl = cleanUrl,
                    regionCode = regionCode,
                    status = InstanceStatus.RUNNING.name,
                    androidVersion = androidVersion,
                    specTier = specTier
                )
            )
            repository.logSession(cleanName, "Nuevo contenedor aislado creado", cleanUrl)
            showMessage("Contenedor \"$cleanName\" listo")
        }
    }

    fun updateContainerStatus(container: AccountContainerEntity, newStatus: InstanceStatus) {
        viewModelScope.launch {
            repository.updateContainer(
                container.copy(
                    status = newStatus.name,
                    afkEnabled = if (newStatus == InstanceStatus.AFK) true else if (newStatus == InstanceStatus.STOPPED) false else container.afkEnabled,
                    lastActiveMillis = System.currentTimeMillis()
                )
            )
            repository.logSession(container.name, "Estado -> ${newStatus.label}", "api.vmoscloud.com")
            showMessage("${container.name}: ${newStatus.label}")
        }
    }

    fun updateContainerConfig(updated: AccountContainerEntity) {
        viewModelScope.launch {
            repository.updateContainer(updated)
            showMessage("Ajustes de ${updated.name} guardados")
        }
    }

    fun deleteContainer(id: Long) {
        viewModelScope.launch {
            repository.deleteContainerById(id)
            if (_activeContainerId.value == id) _activeContainerId.value = null
            showMessage("Instancia eliminada")
        }
    }

    // Proxy / VPN Real Scanner
    fun setProtocolFilter(protocol: ProxyProtocol?) {
        _networkState.value = _networkState.value.copy(protocolFilter = protocol)
    }

    fun toggleProxySortMode() {
        val next = if (_networkState.value.sortMode == ProxySortMode.FASTEST) {
            ProxySortMode.SLOWEST
        } else {
            ProxySortMode.FASTEST
        }
        val current = _networkState.value.nodes
        _networkState.value = _networkState.value.copy(
            sortMode = next,
            nodes = sortNodes(current, next)
        )
    }

    private fun sortNodes(nodes: List<ProxyNode>, mode: ProxySortMode): List<ProxyNode> {
        return when (mode) {
            ProxySortMode.FASTEST -> nodes.sortedWith(compareByDescending<ProxyNode> { it.isReachable }.thenBy { it.pingMs })
            ProxySortMode.SLOWEST -> nodes.sortedWith(compareByDescending<ProxyNode> { it.isReachable }.thenByDescending { it.pingMs })
        }
    }

    fun scanPublicProxies() {
        if (_networkState.value.isScanning) return
        val filter = _networkState.value.protocolFilter
        val country = prefs.value.vpnConfig.selectedCountry
        viewModelScope.launch {
            _networkState.value = _networkState.value.copy(
                isScanning = true,
                errorNote = null,
                statusText = "Conectando a fuentes públicas..."
            )
            val result = proxyScanner.fetchAndMeasureProxies(
                selectedProtocol = filter,
                countryCode = country,
                maxCandidates = 26,
                onProgress = { status ->
                    _networkState.value = _networkState.value.copy(statusText = status)
                }
            )
            val reachableCount = result.nodes.count { it.isReachable }
            val sorted = sortNodes(result.nodes, _networkState.value.sortMode)
            _networkState.value = _networkState.value.copy(
                isScanning = false,
                nodes = sorted,
                sourcesSummary = result.sourcesChecked,
                errorNote = result.errorNote,
                statusText = if (reachableCount > 0) {
                    "$reachableCount nodos activos encontrados (${result.nodes.size} probados)"
                } else {
                    "Búsqueda finalizada (${result.nodes.size} encontrados)"
                }
            )
            if (reachableCount > 0) {
                showMessage("$reachableCount servidores activos ordenados por ping")
            }
        }
    }

    fun updateVpnConfig(config: VpnConfig) {
        viewModelScope.launch {
            prefsStore.updateVpnConfig(config)
            // If tunnel is already active, seamlessly reconnect with updated DNS / MTU / Scope
            if (vpnTunnelState.value.isConnected) {
                startSystemVpnService(overrideConfig = config)
            }
        }
    }

    fun startSystemVpnService(
        overrideNode: ProxyNode? = null,
        overrideConfig: VpnConfig? = null
    ) {
        val p = prefs.value
        val cfg = overrideConfig ?: p.vpnConfig
        val host = overrideNode?.host ?: if (p.proxyEnabled) p.activeProxyHost else ""
        val port = overrideNode?.port ?: if (p.proxyEnabled) p.activeProxyPort else 0
        val protocol = overrideNode?.protocol?.name ?: if (p.proxyEnabled) p.activeProxyProtocol else "DNS"

        if (overrideNode != null) {
            viewModelScope.launch {
                prefsStore.setActiveProxy(overrideNode, true)
                repository.saveProxy(overrideNode)
                SecurityAndSystemUtils.applyWebViewProxy(overrideNode.host, overrideNode.port, overrideNode.protocol) { ok, note ->
                    appendShizukuLog(if (ok) "[WEBVIEW] $note" else "[AVISO] $note")
                }
            }
        } else if (host.isNotBlank() && port > 0) {
            val proto = runCatching { ProxyProtocol.valueOf(protocol) }.getOrDefault(ProxyProtocol.HTTP)
            SecurityAndSystemUtils.applyWebViewProxy(host, port, proto) { ok, note ->
                appendShizukuLog(if (ok) "[WEBVIEW] $note" else "[AVISO] $note")
            }
        }

        VamosVpnService.startVpn(
            context = ctx,
            host = host,
            port = port,
            protocol = protocol,
            dnsLabel = cfg.dnsPreset.label,
            dnsPrimary = cfg.dnsPreset.primary,
            dnsSecondary = cfg.dnsPreset.secondary,
            mtu = cfg.mtu,
            appOnly = cfg.scopeMode.appOnly,
            autoReconnect = cfg.autoReconnect
        )
        appendShizukuLog("[VPN] Túnel iniciado · DNS ${cfg.dnsPreset.label} (${cfg.dnsPreset.primary}) · MTU ${cfg.mtu}" + if (host.isNotBlank()) " · Proxy $host:$port" else "")
        showMessage(
            if (host.isNotBlank()) "VPN conectada con proxy $host:$port"
            else "VPN segura conectada (DNS ${cfg.dnsPreset.label})"
        )
        viewModelScope.launch {
            delay(800L)
            checkPublicIp(viaActiveProxy = host.isNotBlank())
        }
    }

    fun disconnectSystemVpn() {
        VamosVpnService.stopVpn(ctx)
        appendShizukuLog("[VPN] Túnel desconectado por el usuario.")
        showMessage("VPN desconectada")
    }

    fun rotateToNextProxy() {
        val reachable = _networkState.value.nodes.filter {
            it.isReachable && (it.protocol == ProxyProtocol.HTTP || it.protocol == ProxyProtocol.HTTPS || it.protocol == ProxyProtocol.SOCKS5)
        }
        if (reachable.isEmpty()) {
            showMessage("Busca proxies primero para rotar de IP")
            return
        }
        val currentAddr = "${prefs.value.activeProxyHost}:${prefs.value.activeProxyPort}"
        val idx = reachable.indexOfFirst { it.address == currentAddr }
        val nextNode = reachable[(idx + 1) % reachable.size]
        startSystemVpnService(overrideNode = nextNode)
    }

    fun addManualProxy(host: String, portStr: String, protocol: ProxyProtocol, country: String) {
        val cleanHost = host.trim()
        val port = portStr.trim().toIntOrNull()
        if (cleanHost.isEmpty() || port == null || port !in 1..65535) {
            showMessage("Ingresa host/IP válido y puerto (1-65535)")
            return
        }
        val node = ProxyNode(
            id = "MANUAL_${protocol.name}_$cleanHost:$port",
            host = cleanHost,
            port = port,
            country = country.trim().uppercase().ifBlank { "MANUAL" },
            protocol = protocol,
            source = "Manual",
            pingMs = 0,
            isReachable = true
        )
        _networkState.value = _networkState.value.copy(nodes = listOf(node) + _networkState.value.nodes)
        viewModelScope.launch {
            repository.saveProxy(node)
        }
        showMessage("Proxy manual agregado: $cleanHost:$port")
    }

    fun checkPublicIp(viaActiveProxy: Boolean = false) {
        val p = prefs.value
        val activeNode = if (viaActiveProxy && p.proxyEnabled && p.activeProxyHost.isNotBlank() && p.activeProxyPort > 0) {
            ProxyNode(
                id = "ACTIVE",
                host = p.activeProxyHost,
                port = p.activeProxyPort,
                country = p.activeProxyCountry,
                protocol = runCatching { ProxyProtocol.valueOf(p.activeProxyProtocol) }.getOrDefault(ProxyProtocol.HTTP),
                source = "Activo",
                pingMs = p.activeProxyPing,
                isReachable = true
            )
        } else null

        viewModelScope.launch {
            _networkState.value = _networkState.value.copy(isCheckingIp = true, ipCheckError = null)
            val res = proxyScanner.fetchPublicIpInfo(activeNode)
            res.onSuccess { info ->
                _networkState.value = _networkState.value.copy(
                    isCheckingIp = false,
                    publicIpInfo = info,
                    ipCheckError = null
                )
            }.onFailure { err ->
                _networkState.value = _networkState.value.copy(
                    isCheckingIp = false,
                    ipCheckError = if (activeNode != null) "Proxy no respondió al consultar IP (${err.message})" else "No se pudo consultar la IP pública"
                )
            }
        }
    }

    fun setPendingOvpnNode(node: ProxyNode?) {
        _networkState.value = _networkState.value.copy(pendingOvpnNode = node)
    }

    fun writePendingOvpnToUri(uri: Uri) {
        val node = _networkState.value.pendingOvpnNode ?: return
        _networkState.value = _networkState.value.copy(pendingOvpnNode = null)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val decoded = Base64.decode(node.ovpnBase64, Base64.DEFAULT)
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(decoded)
                    out.flush()
                } ?: error("No se pudo abrir archivo destino")
            }.onSuccess {
                showMessage("Archivo .ovpn guardado · ábrelo en OpenVPN Connect")
            }.onFailure {
                showMessage("Error al guardar .ovpn: ${it.message}")
            }
        }
    }

    fun selectFastestAndApply() {
        val fastest = _networkState.value.nodes.firstOrNull {
            it.isReachable && (it.protocol == ProxyProtocol.HTTP || it.protocol == ProxyProtocol.HTTPS || it.protocol == ProxyProtocol.SOCKS5)
        } ?: _networkState.value.nodes.firstOrNull { it.isReachable }
        if (fastest == null) {
            showMessage("Primero busca servidores activos")
            return
        }
        applyProxyNode(fastest)
    }

    fun applyProxyNode(node: ProxyNode) {
        viewModelScope.launch {
            prefsStore.setActiveProxy(node, true)
            repository.saveProxy(node)
            appendShizukuLog("[PROXY] Nodo seleccionado: ${node.address} (${node.protocol.label}, ${node.pingMs} ms)")
            SecurityAndSystemUtils.applyWebViewProxy(node.host, node.port, node.protocol) { ok, note ->
                appendShizukuLog(if (ok) "[WEBVIEW] $note" else "[AVISO] $note")
                showMessage(if (ok) "Proxy ${node.host} activo en WebView" else "Proxy guardado")
            }
            appendShizukuLog("[CMD] settings put global http_proxy ${node.address}")
            if (vpnTunnelState.value.isConnected) {
                startSystemVpnService(overrideNode = node)
            }
        }
    }

    fun disableProxy() {
        viewModelScope.launch {
            prefsStore.setActiveProxy(null, false)
            SecurityAndSystemUtils.clearWebViewProxy { _, note ->
                appendShizukuLog("[WEBVIEW] $note")
            }
            if (vpnTunnelState.value.isConnected) {
                startSystemVpnService(overrideNode = null)
            }
            showMessage("Proxy desactivado · conexión directa")
        }
    }

    fun testProxyNode(node: ProxyNode) {
        viewModelScope.launch {
            _networkState.value = _networkState.value.copy(testingNodeId = node.id, lastTestOutput = null)
            val res = proxyScanner.testProxyConnection(node)
            val msg = res.getOrElse { "Sin respuesta directa: ${it.message ?: "timeout"}" }
            _networkState.value = _networkState.value.copy(testingNodeId = null, lastTestOutput = msg)
            showMessage(msg)
        }
    }

    fun saveProxyFavorite(node: ProxyNode) {
        viewModelScope.launch {
            repository.saveProxy(node)
            showMessage("Proxy guardado en favoritos")
        }
    }

    fun removeSavedProxy(addressKey: String) {
        viewModelScope.launch {
            repository.deleteSavedProxy(addressKey)
        }
    }

    // File / APK Picker & Storage Tools
    fun onApkPicked(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            var name = "archivo.apk"
            var sizeBytes = 0L
            ctx.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            _networkState.value = _networkState.value.copy(
                pickedApkName = name,
                pickedApkSizeKb = sizeBytes / 1024L
            )
            appendShizukuLog("[APK] Listo para carga remota: $name (${sizeBytes / 1024L} KB)")
            showMessage("Archivo cargado: $name")
        }
    }

    fun syncClipboardFromDevice() {
        val text = SecurityAndSystemUtils.readFromClipboard(ctx)
        viewModelScope.launch {
            prefsStore.setSyncedClipboard(text)
            showMessage(if (text.isNotBlank()) "Portapapeles sincronizado" else "Portapapeles vacío")
        }
    }

    fun pushTextToClipboard(text: String) {
        SecurityAndSystemUtils.copyToClipboard(ctx, "VamosCloud", text)
        viewModelScope.launch {
            prefsStore.setSyncedClipboard(text)
            showMessage("Texto copiado y sincronizado")
        }
    }

    fun cleanAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freedMb = SecurityAndSystemUtils.clearAppCache(ctx)
            _storageInfo.value = SecurityAndSystemUtils.getStorageInfo(ctx)
            showMessage("Caché limpiada · ${"%.2f".format(freedMb)} MB liberados")
        }
    }

    // Shizuku Console
    fun appendShizukuLog(line: String) {
        _shizukuLog.value = (_shizukuLog.value + line).takeLast(60)
    }

    fun executeOrCopyShizukuCommand(command: String, title: String) {
        val installed = SecurityAndSystemUtils.isShizukuInstalled(ctx)
        _isShizukuInstalled.value = installed
        SecurityAndSystemUtils.copyToClipboard(ctx, title, command)
        appendShizukuLog("$ $command")
        if (installed) {
            appendShizukuLog("[SHIZUKU] Paquete moe.shizuku.privileged.api detectado. Comando copiado listo para shell ADB/Shizuku.")
            showMessage("Comando listo y copiado (Shizuku detectado)")
        } else {
            appendShizukuLog("[AVISO] Shizuku no instalado. Comando copiado para ejecutar vía ADB inalámbrico.")
            showMessage("Comando copiado (instala Shizuku para ejecución directa)")
        }
    }

    fun clearShizukuLog() {
        _shizukuLog.value = listOf("[VamosOS] Consola limpiada.")
    }

    // Touch Macros & Profiles
    fun saveMacro(name: String, steps: List<MacroStep>, loop: Boolean) {
        if (steps.isEmpty()) {
            showMessage("Graba al menos un toque para guardar la macro")
            return
        }
        viewModelScope.launch {
            val json = SecurityAndSystemUtils.encodeMacroSteps(steps)
            val totalMs = steps.sumOf { it.delayMs }
            repository.insertMacro(
                TouchMacroEntity(
                    name = name.trim().ifBlank { "Macro Táctil #${macros.value.size + 1}" },
                    stepsJson = json,
                    loopEnabled = loop,
                    stepCount = steps.size,
                    totalDurationMs = totalMs
                )
            )
            showMessage("Macro guardada (${steps.size} pasos)")
        }
    }

    fun deleteMacro(id: Long) {
        viewModelScope.launch {
            repository.deleteMacroById(id)
            showMessage("Macro eliminada")
        }
    }

    fun saveTouchProfile(profile: TouchProfile) {
        val code = SecurityAndSystemUtils.encodeTouchProfile(profile)
        viewModelScope.launch {
            prefsStore.setTouchProfileJson(code)
            showMessage("Perfil táctil guardado")
        }
    }

    fun importTouchProfileCode(code: String): TouchProfile? {
        val decoded = SecurityAndSystemUtils.decodeTouchProfile(code)
        if (decoded != null) {
            viewModelScope.launch {
                prefsStore.setTouchProfileJson(code.trim())
            }
            showMessage("Perfil \"${decoded.name}\" importado")
        } else {
            showMessage("Código de perfil inválido")
        }
        return decoded
    }

    // Security & Billing
    fun enablePin(pin: String) {
        if (pin.length < 4) {
            showMessage("El PIN debe tener al menos 4 dígitos")
            return
        }
        val salt = SecurityAndSystemUtils.generateSalt()
        val hash = SecurityAndSystemUtils.hashPin(pin, salt)
        viewModelScope.launch {
            prefsStore.setPin(true, hash, salt)
            showMessage("Bloqueo por PIN activado")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            prefsStore.setPin(false)
            _isAppLocked.value = false
            showMessage("Bloqueo por PIN desactivado")
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val p = prefs.value
        val candidate = SecurityAndSystemUtils.hashPin(pin, p.pinSalt)
        return if (candidate == p.pinHash) {
            _isAppLocked.value = false
            true
        } else {
            false
        }
    }

    fun lockAppNow() {
        if (prefs.value.pinEnabled) {
            _isAppLocked.value = true
        } else {
            showMessage("Configura un PIN primero para bloquear la sesión")
        }
    }

    fun toggleTotp(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setTotp(enabled)
            showMessage(if (enabled) "2FA TOTP activado" else "2FA TOTP desactivado")
        }
    }

    fun regenerateTotpSecret() {
        val secret = SecurityAndSystemUtils.generateBase32Secret()
        viewModelScope.launch {
            prefsStore.setTotp(true, secret)
            showMessage("Nueva llave secreta 2FA generada")
        }
    }

    fun revokeSession(id: Long) {
        viewModelScope.launch {
            repository.revokeSession(id)
            showMessage("Sesión revocada")
        }
    }

    fun revokeAllSessions() {
        viewModelScope.launch {
            repository.revokeAllSessions()
            showMessage("Todas las sesiones fueron revocadas")
        }
    }

    fun selectPlan(planId: String) {
        viewModelScope.launch {
            prefsStore.setPlan(planId)
            val name = SeedAndDocs.billingPlans.firstOrNull { it.id == planId }?.name ?: planId
            showMessage("Plan activo actualizado: $name")
        }
    }

    fun updateAlertThreshold(pct: Int) {
        viewModelScope.launch {
            prefsStore.setAlertThreshold(pct)
        }
    }

    fun redeemGiftCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        val match = SeedAndDocs.validGiftCodes[code]
        if (match == null) {
            showMessage("Código no válido. Prueba: VAMOS2026, CLOUDPRO, AFK247 o SHIZUKU")
            return
        }
        viewModelScope.launch {
            val inserted = repository.redeemCode(code, match.first, match.second)
            if (inserted) {
                prefsStore.addCredits(match.first)
                showMessage("¡Canjeado! +${match.first} créditos agregados")
            } else {
                showMessage("Este código ya fue canjeado")
            }
        }
    }

    fun copyText(label: String, text: String) {
        SecurityAndSystemUtils.copyToClipboard(ctx, label, text)
        showMessage("Copiado: $label")
    }
}
