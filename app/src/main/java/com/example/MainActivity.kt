package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NavTab
import com.example.data.OFFICIAL_VMOS_URL
import com.example.ui.VamosViewModel
import com.example.ui.screens.CloudPlayerScreen
import com.example.ui.screens.HomeLauncherScreen
import com.example.ui.screens.InstancesScreen
import com.example.ui.screens.NetworkFilesScreen
import com.example.ui.screens.PinLockOverlay
import com.example.ui.screens.SecurityPlansScreen
import com.example.ui.screens.ShizukuDocsScreen
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.VamosCloudTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VamosCloudTheme {
                VamosCloudApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: NavTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItemSpec(NavTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItemSpec(NavTab.INSTANCES, Icons.Rounded.Layers, Icons.Outlined.Layers),
    NavItemSpec(NavTab.NETWORK, Icons.Rounded.Public, Icons.Outlined.Public),
    NavItemSpec(NavTab.SHIZUKU, Icons.Rounded.Terminal, Icons.Outlined.Terminal),
    NavItemSpec(NavTab.SECURITY, Icons.Rounded.Security, Icons.Outlined.Security)
)

@Composable
private fun VamosCloudApp(viewModel: VamosViewModel = viewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val containers by viewModel.containers.collectAsStateWithLifecycle()
    val savedProxies by viewModel.savedProxies.collectAsStateWithLifecycle()
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val redeemedCodes by viewModel.redeemedCodes.collectAsStateWithLifecycle()
    val sessionLogs by viewModel.sessionLogs.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val vpnTunnelState by viewModel.vpnTunnelState.collectAsStateWithLifecycle()
    val cloudPingMs by viewModel.cloudPingMs.collectAsStateWithLifecycle()
    val isShizukuInstalled by viewModel.isShizukuInstalled.collectAsStateWithLifecycle()
    val shizukuLog by viewModel.shizukuLog.collectAsStateWithLifecycle()
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()
    val totpState by viewModel.totpState.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val activeContainerId by viewModel.activeContainerId.collectAsStateWithLifecycle()
    val playerOpen by viewModel.playerOpen.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (currentTab != NavTab.HOME && !playerOpen) {
        BackHandler { currentTab = NavTab.HOME }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianDeep)) {
        if (playerOpen) {
            CloudPlayerScreen(
                containers = containers,
                activeContainerId = activeContainerId,
                prefs = prefs,
                cloudPingMs = cloudPingMs,
                onSwitchContainer = viewModel::switchActiveContainer,
                onUpdateSettings = viewModel::updateStreamSettings,
                onDisableProxy = viewModel::disableProxy,
                onMessage = viewModel::showMessage,
                onClose = viewModel::closeCloudPlayer
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 680.dp

                Scaffold(
                    containerColor = ObsidianDeep,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ObsidianCardHigh,
                                contentColor = InkPrimary
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(containerColor = ObsidianBase) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = item.tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.tab.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_${item.tab.route}"),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CyanElectric,
                                            selectedTextColor = CyanElectric,
                                            indicatorColor = CyanContainer,
                                            unselectedIconColor = InkMuted,
                                            unselectedTextColor = InkMuted
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = ObsidianBase,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = item.tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.tab.label
                                            )
                                        },
                                        label = { Text(item.tab.label, maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = CyanElectric,
                                            selectedTextColor = CyanElectric,
                                            indicatorColor = CyanContainer,
                                            unselectedIconColor = InkMuted,
                                            unselectedTextColor = InkMuted
                                        )
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Crossfade(
                                targetState = currentTab,
                                label = "main_tab_crossfade",
                                modifier = Modifier.widthIn(max = 720.dp)
                            ) { tab ->
                                when (tab) {
                                    NavTab.HOME -> HomeLauncherScreen(
                                        prefs = prefs,
                                        vpnTunnelState = vpnTunnelState,
                                        containers = containers,
                                        cloudPingMs = cloudPingMs,
                                        isShizukuInstalled = isShizukuInstalled,
                                        onUpdateSettings = viewModel::updateStreamSettings,
                                        onLaunchPlayer = viewModel::openCloudPlayer,
                                        onNavigateTab = { currentTab = it },
                                        onRefreshPing = viewModel::refreshSystemStatus,
                                        onCopyUrl = { viewModel.copyText("URL oficial", OFFICIAL_VMOS_URL) }
                                    )
                                    NavTab.INSTANCES -> InstancesScreen(
                                        containers = containers,
                                        onOpenInPlayer = viewModel::openCloudPlayer,
                                        onCreateContainer = viewModel::createContainer,
                                        onUpdateStatus = viewModel::updateContainerStatus,
                                        onUpdateConfig = viewModel::updateContainerConfig,
                                        onDeleteContainer = viewModel::deleteContainer
                                    )
                                    NavTab.NETWORK -> NetworkFilesScreen(
                                        prefs = prefs,
                                        vpnTunnelState = vpnTunnelState,
                                        networkState = networkState,
                                        savedProxies = savedProxies,
                                        storageInfo = storageInfo,
                                        isShizukuInstalled = isShizukuInstalled,
                                        onConnectVpn = { node -> viewModel.startSystemVpnService(overrideNode = node) },
                                        onDisconnectVpn = viewModel::disconnectSystemVpn,
                                        onUpdateVpnConfig = viewModel::updateVpnConfig,
                                        onCheckIp = viewModel::checkPublicIp,
                                        onRotateProxy = viewModel::rotateToNextProxy,
                                        onAddManualProxy = viewModel::addManualProxy,
                                        onPrepareOvpnExport = viewModel::setPendingOvpnNode,
                                        onOvpnUriSelected = viewModel::writePendingOvpnToUri,
                                        onSetProtocolFilter = viewModel::setProtocolFilter,
                                        onScanProxies = viewModel::scanPublicProxies,
                                        onToggleSort = viewModel::toggleProxySortMode,
                                        onSelectFastest = viewModel::selectFastestAndApply,
                                        onApplyProxy = viewModel::applyProxyNode,
                                        onDisableProxy = viewModel::disableProxy,
                                        onTestProxy = viewModel::testProxyNode,
                                        onSaveFavorite = viewModel::saveProxyFavorite,
                                        onRemoveFavorite = viewModel::removeSavedProxy,
                                        onApkPicked = viewModel::onApkPicked,
                                        onSyncClipboardFromDevice = viewModel::syncClipboardFromDevice,
                                        onPushClipboard = viewModel::pushTextToClipboard,
                                        onCleanCache = viewModel::cleanAppCache,
                                        onExecuteShizuku = viewModel::executeOrCopyShizukuCommand,
                                        onShowMessage = viewModel::showMessage
                                    )
                                    NavTab.SHIZUKU -> ShizukuDocsScreen(
                                        prefs = prefs,
                                        isShizukuInstalled = isShizukuInstalled,
                                        shizukuLog = shizukuLog,
                                        onExecuteCommand = viewModel::executeOrCopyShizukuCommand,
                                        onClearLog = viewModel::clearShizukuLog,
                                        onCopyText = viewModel::copyText
                                    )
                                    NavTab.SECURITY -> SecurityPlansScreen(
                                        prefs = prefs,
                                        totpState = totpState,
                                        sessionLogs = sessionLogs,
                                        redeemedCodes = redeemedCodes,
                                        onToggleTotp = viewModel::toggleTotp,
                                        onRegenerateTotp = viewModel::regenerateTotpSecret,
                                        onEnablePin = viewModel::enablePin,
                                        onDisablePin = viewModel::disablePin,
                                        onLockNow = viewModel::lockAppNow,
                                        onToggleNetworkIsolation = { enabled ->
                                            viewModel.updateStreamSettings(prefs.streamSettings.copy(networkIsolation = enabled))
                                        },
                                        onRevokeSession = viewModel::revokeSession,
                                        onRevokeAllSessions = viewModel::revokeAllSessions,
                                        onSelectPlan = viewModel::selectPlan,
                                        onUpdateAlertThreshold = viewModel::updateAlertThreshold,
                                        onRedeemCode = viewModel::redeemGiftCode,
                                        onCopyText = viewModel::copyText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isAppLocked) {
            PinLockOverlay(onUnlockAttempt = viewModel::unlockWithPin)
        }
    }
}
