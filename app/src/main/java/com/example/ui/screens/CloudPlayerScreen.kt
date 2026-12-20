package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.net.http.SslError
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig
import com.example.data.AccountContainerEntity
import com.example.data.OFFICIAL_VMOS_URL
import com.example.data.OrientationMode
import com.example.data.SecurityAndSystemUtils
import com.example.data.StreamSettings
import com.example.data.VamosPreferences
import com.example.ui.theme.AmberAfk
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.VioletShizuku
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudPlayerScreen(
    containers: List<AccountContainerEntity>,
    activeContainerId: Long?,
    prefs: VamosPreferences,
    cloudPingMs: Int?,
    onSwitchContainer: (Long) -> Unit,
    onUpdateSettings: (StreamSettings) -> Unit,
    onDisableProxy: () -> Unit,
    onMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val streamSettings = prefs.streamSettings
    val activeContainer = containers.firstOrNull { it.id == activeContainerId } ?: containers.firstOrNull()
    val targetUrl = activeContainer?.targetUrl?.ifBlank { OFFICIAL_VMOS_URL } ?: OFFICIAL_VMOS_URL

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var recreateToken by remember { mutableIntStateOf(0) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var pageErrorMessage by remember { mutableStateOf<String?>(null) }
    var pageErrorCode by remember { mutableStateOf<String?>(null) }
    var showConsoleDialog by remember { mutableStateOf(false) }
    val consoleLogs = remember { mutableStateListOf<String>() }

    var isRecordingCloud by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var snapshotBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var barsVisible by remember { mutableStateOf(!streamSettings.immersiveCleanStart) }
    var showTelemetry by remember { mutableStateOf(streamSettings.showTelemetryHud) }
    var orientationMode by remember { mutableStateOf(streamSettings.rotationMode) }

    // File chooser support for uploads inside cloud.vmoscloud.com
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        filePathCallback?.onReceiveValue(uris.toTypedArray())
        filePathCallback = null
    }

    LaunchedEffect(orientationMode) {
        activity?.requestedOrientation = when (orientationMode) {
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Ensure no stale dead proxy lingers on WebView when proxy is disabled
    LaunchedEffect(prefs.proxyEnabled) {
        if (!prefs.proxyEnabled) {
            SecurityAndSystemUtils.clearWebViewProxy { _, _ -> }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
        }
    }

    LaunchedEffect(isRecordingCloud) {
        if (isRecordingCloud) {
            recordSeconds = 0
            while (isRecordingCloud) {
                delay(1000L)
                recordSeconds++
            }
        }
    }

    fun reloadDirectWithoutProxy() {
        pageErrorMessage = null
        pageErrorCode = null
        onDisableProxy()
        SecurityAndSystemUtils.clearWebViewProxy { _, _ ->
            activity?.runOnUiThread {
                webViewRef?.stopLoading()
                webViewRef?.loadUrl(targetUrl)
            }
        }
        consoleLogs.add("[FIX] Proxy limpiado -> recargando $targetUrl")
        onMessage("Proxy desactivado · recargando directo")
    }

    fun openInExternalBrowser() {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webViewRef?.url ?: targetUrl))
            context.startActivity(intent)
        }.onFailure {
            onMessage("No se pudo abrir navegador externo")
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Collapsible Top Bar + Telemetry
            AnimatedVisibility(
                visible = barsVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBase)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_player_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Salir al lanzador", tint = InkPrimary)
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            containers.forEach { c ->
                                val isSelected = c.id == activeContainer?.id
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) CyanElectric else ObsidianCard,
                                    border = BorderStroke(1.dp, if (isSelected) CyanElectric else ObsidianOutline),
                                    modifier = Modifier.clickable {
                                        pageErrorMessage = null
                                        pageErrorCode = null
                                        onSwitchContainer(c.id)
                                    }
                                ) {
                                    Text(
                                        text = c.name.take(14),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) ObsidianDeep else InkPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { showConsoleDialog = true }) {
                            Icon(
                                Icons.Rounded.BugReport,
                                contentDescription = "Ver consola y errores",
                                tint = if (pageErrorMessage != null || consoleLogs.any { it.startsWith("[ERR") }) AmberAfk else InkMuted
                            )
                        }
                        IconButton(onClick = { openInExternalBrowser() }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Abrir en Chrome",
                                tint = CyanElectric
                            )
                        }
                        IconButton(
                            onClick = {
                                pageErrorMessage = null
                                pageErrorCode = null
                                webViewRef?.reload()
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Recargar streaming", tint = CyanElectric)
                        }
                        IconButton(
                            onClick = {
                                orientationMode = when (orientationMode) {
                                    OrientationMode.AUTO -> OrientationMode.LANDSCAPE
                                    OrientationMode.LANDSCAPE -> OrientationMode.PORTRAIT
                                    OrientationMode.PORTRAIT -> OrientationMode.AUTO
                                }
                                onUpdateSettings(streamSettings.copy(rotationMode = orientationMode))
                                onMessage("Rotación: ${orientationMode.label}")
                            }
                        ) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = "Bloquear rotación", tint = InkPrimary)
                        }
                        IconButton(
                            onClick = { showTelemetry = !showTelemetry },
                            modifier = Modifier.testTag("toggle_telemetry_button")
                        ) {
                            Icon(
                                if (showTelemetry) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "Mostrar/ocultar telemetría",
                                tint = InkSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                barsVisible = false
                                onMessage("Controles ocultos · pulsa el botón flotante para mostrarlos")
                            },
                            modifier = Modifier.testTag("hide_all_bars_button")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Ocultar todas las barras", tint = CyanElectric)
                        }
                    }

                    if (showTelemetry) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pingLabel = when {
                                cloudPingMs == null -> "-- ms"
                                cloudPingMs < 0 -> "OFF"
                                else -> "$cloudPingMs ms"
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                TelemetryBadge("PING $pingLabel", if ((cloudPingMs ?: 999) < 120) EmeraldOnline else AmberAfk)
                                TelemetryBadge("${streamSettings.resolution.label} · ${streamSettings.fps} FPS", CyanElectric)
                                if (prefs.proxyEnabled) {
                                    TelemetryBadge("PROXY ON", AmberAfk)
                                }
                            }
                            if (isRecordingCloud) {
                                TelemetryBadge("REC ${recordSeconds / 60}:${"%02d".format(recordSeconds % 60)}", CrimsonAlert)
                            }
                        }
                    }
                }
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = CyanElectric,
                    trackColor = ObsidianDeep
                )
            }

            // WebView container with Error Recovery Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                key(activeContainer?.id, recreateToken) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
                            WebView(ctx).apply {
                                setBackgroundColor(android.graphics.Color.parseColor("#0B111B"))

                                val ws = this.settings
                                ws.javaScriptEnabled = true
                                ws.domStorageEnabled = true
                                ws.databaseEnabled = true
                                ws.cacheMode = WebSettings.LOAD_DEFAULT
                                ws.mediaPlaybackRequiresUserGesture = false
                                ws.useWideViewPort = true
                                ws.loadWithOverviewMode = true
                                ws.allowContentAccess = true
                                ws.allowFileAccess = true
                                ws.javaScriptCanOpenWindowsAutomatically = true
                                ws.setSupportMultipleWindows(false)
                                ws.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    ws.safeBrowsingEnabled = false
                                }

                                // Strip "; wv" marker so cloud SPAs & Cloudflare do not serve a blank page
                                val cleanUa = ws.userAgentString
                                    .replace("; wv", "")
                                    .replace("Version/4.0 ", "")
                                ws.userAgentString = cleanUa

                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        pageErrorMessage = null
                                        pageErrorCode = null
                                        consoleLogs.add("[LOAD] $url")
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        consoleLogs.add("[OK] Página cargada: $url")
                                        CookieManager.getInstance().flush()
                                        // Detect if SPA stayed completely blank after rendering
                                        view?.postDelayed({
                                            view.evaluateJavascript(
                                                "(function(){try{var b=document.body;return b?(b.innerText||'').trim().length+':'+b.children.length:'0:0';}catch(e){return 'ERR';}})();"
                                            ) { raw ->
                                                val clean = raw?.trim('"').orEmpty()
                                                if (clean == "0:0" || clean == "ERR") {
                                                    consoleLogs.add("[WARN] Página sin contenido visible ($clean)")
                                                    if (pageErrorMessage == null) {
                                                        pageErrorCode = "En blanco"
                                                        pageErrorMessage = "La web cargó pero no muestra contenido visible dentro de WebView (posible bloqueo de script, cookie o WebRTC).\n\nPulsa \"Abrir en Chrome\" para usarla al 100%."
                                                    }
                                                }
                                            }
                                        }, 2500L)
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val uri = request?.url ?: return false
                                        val scheme = uri.scheme?.lowercase().orEmpty()
                                        return if (scheme == "http" || scheme == "https") {
                                            false
                                        } else {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }.onFailure {
                                                consoleLogs.add("[WARN] Esquema externo no soportado: $uri")
                                            }
                                            true
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            val desc = error?.description?.toString().orEmpty()
                                            val code = error?.errorCode?.toString().orEmpty()
                                            pageErrorCode = "Error $code"
                                            pageErrorMessage = buildString {
                                                append("No se pudo cargar cloud.vmoscloud.com")
                                                if (desc.isNotBlank()) append(" ($desc)")
                                                if (prefs.proxyEnabled) {
                                                    append("\n\nTienes un proxy activo (${prefs.activeProxyHost}:${prefs.activeProxyPort}). Es muy probable que ese proxy gratuito no responda.")
                                                }
                                            }
                                            consoleLogs.add("[ERROR] Main frame $code: $desc (${request.url})")
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: WebResourceResponse?
                                    ) {
                                        if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                            val status = errorResponse?.statusCode ?: 0
                                            pageErrorCode = "HTTP $status"
                                            pageErrorMessage = "El servidor respondió con código HTTP $status al cargar la web."
                                            consoleLogs.add("[ERROR] HTTP $status en ${request.url}")
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        handler?.cancel()
                                        pageErrorCode = "SSL"
                                        pageErrorMessage = "Error de certificado SSL (${error?.primaryError}). Si usas un proxy público, desactívalo y vuelve a intentar."
                                        consoleLogs.add("[ERROR] SSL ${error?.url}")
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        consoleLogs.add("[ERROR] Proceso WebView reiniciado por el sistema")
                                        recreateToken++
                                        return true
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                    }

                                    override fun onPermissionRequest(request: PermissionRequest?) {
                                        request?.grant(request.resources)
                                    }

                                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                        if (consoleMessage != null) {
                                            val prefix = when (consoleMessage.messageLevel()) {
                                                ConsoleMessage.MessageLevel.ERROR -> "[ERR-JS]"
                                                ConsoleMessage.MessageLevel.WARNING -> "[WARN-JS]"
                                                else -> "[JS]"
                                            }
                                            if (consoleLogs.size > 80) consoleLogs.removeAt(0)
                                            consoleLogs.add("$prefix ${consoleMessage.message()}")
                                        }
                                        return super.onConsoleMessage(consoleMessage)
                                    }

                                    override fun onShowFileChooser(
                                        webView: WebView?,
                                        callback: ValueCallback<Array<Uri>>?,
                                        fileChooserParams: FileChooserParams?
                                    ): Boolean {
                                        filePathCallback?.onReceiveValue(null)
                                        filePathCallback = callback
                                        runCatching {
                                            fileChooserLauncher.launch(arrayOf("*/*"))
                                        }.onFailure {
                                            filePathCallback?.onReceiveValue(null)
                                            filePathCallback = null
                                        }
                                        return true
                                    }
                                }

                                if (prefs.proxyEnabled) {
                                    consoleLogs.add("[INFO] Cargando con proxy ${prefs.activeProxyHost}:${prefs.activeProxyPort}")
                                }
                                loadUrl(targetUrl)
                                webViewRef = this
                            }
                        },
                        update = { wv ->
                            webViewRef = wv
                        }
                    )
                }

                // Helpful Error Recovery Card instead of leaving a blank white screen!
                pageErrorMessage?.let { errorMsg ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianDeep.copy(alpha = 0.96f))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CrimsonAlert,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Página no cargada (${pageErrorCode ?: "Red"})",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (prefs.proxyEnabled) {
                                Button(
                                    onClick = { reloadDirectWithoutProxy() },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = ObsidianDeep)
                                ) {
                                    Text("Quitar proxy y cargar directo", fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = {
                                    pageErrorMessage = null
                                    pageErrorCode = null
                                    webViewRef?.clearCache(true)
                                    webViewRef?.loadUrl(targetUrl)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Limpiar caché y reintentar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { openInExternalBrowser() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Abrir en Chrome / Navegador", color = InkPrimary)
                            }
                        }
                    }
                }
            }

            // Collapsible Bottom Bar
            AnimatedVisibility(
                visible = barsVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBase)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val nextSync = !streamSettings.syncMultiAccount
                            onUpdateSettings(streamSettings.copy(syncMultiAccount = nextSync))
                            onMessage(if (nextSync) "Sincronización multi-cuenta ON" else "Sincronización OFF")
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Sync,
                            contentDescription = "Sincronizar cuentas",
                            tint = if (streamSettings.syncMultiAccount) EmeraldOnline else InkMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            val wv = webViewRef
                            if (wv != null && wv.width > 0 && wv.height > 0) {
                                runCatching {
                                    val bmp = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
                                    val c = Canvas(bmp)
                                    wv.draw(c)
                                    snapshotBitmap = bmp
                                    onMessage("Captura en la nube generada")
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Capturar pantalla", tint = CyanElectric)
                    }
                    IconButton(onClick = { isRecordingCloud = !isRecordingCloud }) {
                        Icon(
                            Icons.Rounded.FiberManualRecord,
                            contentDescription = "Grabación en nube",
                            tint = if (isRecordingCloud) CrimsonAlert else InkSecondary
                        )
                    }
                    Surface(
                        onClick = { barsVisible = false },
                        shape = RoundedCornerShape(50),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.testTag("hide_bottom_bar_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ocultar", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                        }
                    }
                }
            }
        }

        // Translucent restore handle when all bars are hidden
        if (!barsVisible) {
            Surface(
                onClick = { barsVisible = true },
                shape = RoundedCornerShape(50),
                color = ObsidianDeep.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .testTag("show_all_bars_button")
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.FullscreenExit,
                        contentDescription = "Mostrar controles",
                        tint = CyanElectric.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Console / Error Inspector Dialog
        if (showConsoleDialog) {
            AlertDialog(
                onDismissRequest = { showConsoleDialog = false },
                containerColor = ObsidianCard,
                title = { Text("Consola WebView / Diagnóstico", color = InkPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (consoleLogs.isEmpty()) "Sin registros todavía." else consoleLogs.takeLast(14).joinToString("\n"),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = InkSecondary
                        )
                        if (prefs.proxyEnabled) {
                            OutlinedButton(
                                onClick = {
                                    showConsoleDialog = false
                                    reloadDirectWithoutProxy()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Quitar proxy y recargar", color = EmeraldOnline)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                showConsoleDialog = false
                                openInExternalBrowser()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Abrir en Chrome externo", color = CyanElectric)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showConsoleDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
                    ) {
                        Text("Cerrar")
                    }
                }
            )
        }

        // Snapshot preview dialog
        snapshotBitmap?.let { bmp ->
            AlertDialog(
                onDismissRequest = { snapshotBitmap = null },
                containerColor = ObsidianCard,
                title = { Text("Captura de pantalla", color = InkPrimary) },
                text = {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Vista previa captura",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { snapshotBitmap = null },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianDeep)
                    ) {
                        Text("Listo")
                    }
                }
            )
        }
    }
}

@Composable
private fun TelemetryBadge(text: String, color: Color) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
