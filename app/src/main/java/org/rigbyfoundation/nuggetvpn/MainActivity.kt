package org.rigbyfoundation.nuggetvpn

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rigbyfoundation.nuggetvpn.data.models.VpnState
import org.rigbyfoundation.nuggetvpn.ui.components.AddProfileSheet
import org.rigbyfoundation.nuggetvpn.ui.components.OnlineServersSheet
import org.rigbyfoundation.nuggetvpn.ui.components.TopBar
import org.rigbyfoundation.nuggetvpn.ui.navigation.Screen
import org.rigbyfoundation.nuggetvpn.ui.screens.*
import org.rigbyfoundation.nuggetvpn.ui.theme.NuggetVPNTheme
import org.rigbyfoundation.nuggetvpn.viewmodel.MainViewModel
import org.rigbyfoundation.nuggetvpn.vpn.NuggetVpnService

class MainActivity : ComponentActivity() {

    private var pendingVpnToggle = false

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            pendingVpnToggle = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            val theme by vm.themeFlow.collectAsStateWithLifecycle(initialValue = "system")

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_START) {
                        vm.checkRemoteStartupConfigAndServers()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val darkTheme = when (theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            NuggetVPNTheme(darkTheme = darkTheme) {
                val showOnboarding by vm.showOnboarding.collectAsStateWithLifecycle()
                val error by vm.error.collectAsStateWithLifecycle()
                val appControlConfig by vm.appControlConfig.collectAsStateWithLifecycle()
                val updateDialogDismissed by vm.updateDialogDismissed.collectAsStateWithLifecycle()

                val control = appControlConfig
                if (control != null && !control.appEnabled) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        AlertDialog(
                            onDismissRequest = {},
                            properties = DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false
                            ),
                            title = { Text(control.maintenanceTitle) },
                            text = { Text(control.maintenanceMessage) },
                            confirmButton = {
                                Button(onClick = { finishAffinity() }) {
                                    Text("Exit App")
                                }
                            }
                        )
                    }
                } else {
                    if (showOnboarding) {
                        val settings by vm.settings.collectAsStateWithLifecycle()
                        OnboardingScreen(
                            settings = settings,
                            onLogin = { server, user, pass -> vm.login(server, user, pass) },
                            onRegister = { server, user, pass -> vm.register(server, user, pass) },
                            onSkip = { vm.skipOnboarding() },
                            error = error
                        )
                    } else {
                        MainContent(
                            vm = vm,
                            isDarkTheme = darkTheme,
                            onVpnPermissionNeeded = {
                                val intent = VpnService.prepare(this)
                                if (intent != null) {
                                    vpnPermissionLauncher.launch(intent)
                                }
                            }
                        )
                    }

                    if (control != null &&
                        control.appEnabled &&
                        control.latestVersionCode > BuildConfig.VERSION_CODE &&
                        !updateDialogDismissed
                    ) {
                        AlertDialog(
                            onDismissRequest = {
                                if (!control.forceUpdate) {
                                    vm.dismissUpdateDialog()
                                }
                            },
                            properties = DialogProperties(
                                dismissOnBackPress = !control.forceUpdate,
                                dismissOnClickOutside = !control.forceUpdate
                            ),
                            title = { Text(control.updateTitle) },
                            text = { Text(control.updateMessage) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(control.telegramUrl)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            startActivity(intent)
                                        }
                                    }
                                ) {
                                    Text("Download on Telegram")
                                }
                            },
                            dismissButton = if (!control.forceUpdate) {
                                {
                                    TextButton(onClick = { vm.dismissUpdateDialog() }) {
                                        Text("Later")
                                    }
                                }
                            } else null
                        )
                    }
                }
            }

            // Handle pending VPN toggle after permission granted
            LaunchedEffect(pendingVpnToggle) {
                if (pendingVpnToggle) {
                    pendingVpnToggle = false
                    vm.toggleVpn()
                }
            }
        }
    }
}

@Composable
private fun MainContent(
    vm: MainViewModel,
    isDarkTheme: Boolean,
    onVpnPermissionNeeded: () -> Unit
) {
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sources by vm.sources.collectAsStateWithLifecycle()
    val selectedDomain by vm.selectedConfigDomain.collectAsStateWithLifecycle()
    val selectedProfileId by vm.selectedProfileId.collectAsStateWithLifecycle()
    val selectedProxyMode by vm.selectedProxyMode.collectAsStateWithLifecycle()
    val profilePings by vm.profilePings.collectAsStateWithLifecycle()
    val vpnState by vm.vpnState.collectAsStateWithLifecycle()
    val duration by vm.connectionDuration.collectAsStateWithLifecycle()
    val trafficStats by vm.trafficStats.collectAsStateWithLifecycle()
    val ipInfo by vm.ipInfo.collectAsStateWithLifecycle()
    val isCheckingIp by vm.isCheckingIp.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val logLimit by vm.logLimit.collectAsStateWithLifecycle()
    val showAddSheet by vm.showAddSheet.collectAsStateWithLifecycle()
    val showOnlineServersSheet by vm.showOnlineServersSheet.collectAsStateWithLifecycle()
    val onlineServerGroups by vm.onlineServerGroups.collectAsStateWithLifecycle()
    val isLoadingOnlineServers by vm.isLoadingOnlineServers.collectAsStateWithLifecycle()
    val isSyncingFreeServers by vm.isSyncingFreeServers.collectAsStateWithLifecycle()
    val onlineServersError by vm.onlineServersError.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val theme by vm.themeFlow.collectAsStateWithLifecycle(initialValue = "system")
    val context = LocalContext.current

    // Collect Toast messages
    LaunchedEffect(Unit) {
        vm.toastMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Handle VPN permission error
    LaunchedEffect(error) {
        if (error == "VPN_PERMISSION_NEEDED") {
            vm.clearError()
            onVpnPermissionNeeded()
        }
    }

    // Refresh pings when on proxies tab
    LaunchedEffect(activeTab) {
        if (activeTab == "proxies") {
            vm.refreshPings()
        }
    }

    val selectedProfile = profiles.find { it.id == selectedProfileId }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    )
            ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    Screen.entries.forEach { screen ->
                        val isSelected = activeTab == screen.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { vm.setActiveTab(screen.route) },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                    contentDescription = screen.title
                                )
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn() + slideInVertically { it / 8 } togetherWith
                            fadeOut() + slideOutVertically { -it / 8 }
                },
                label = "tab_transition"
            ) { tab ->
                when (tab) {
                    "connection" -> Box(modifier = Modifier.fillMaxSize()) {
                        ConnectionScreen(
                            vpnState = vpnState,
                            onToggleVpn = { vm.toggleVpn() },
                            duration = duration,
                            uploadSpeed = trafficStats.uploadSpeed,
                            downloadSpeed = trafficStats.downloadSpeed,
                            ipInfo = ipInfo,
                            isCheckingIp = isCheckingIp,
                            onCheckIp = { vm.checkIp() },
                            onOpenOnlineServers = { vm.setShowOnlineServersSheet(true) },
                            activeProfileName = selectedProfile?.name,
                            activeProfileProtocol = selectedProfile?.protocol,
                            activeProfilePing = profilePings[selectedProfileId],
                            onRefreshPing = { vm.refreshActiveProfilePing() },
                            isDarkTheme = isDarkTheme,
                            bottomInsetPadding = paddingValues
                        )
                        TopBar(
                            sources = sources,
                            selectedDomain = selectedDomain,
                            isConnected = vpnState == VpnState.CONNECTED,
                            onSourceSelect = { vm.selectSource(it) },
                            onAddClick = { vm.setShowAddSheet(true) },
                            onOnlineServersClick = { vm.setShowOnlineServersSheet(true) },
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                    "configuration" -> ConfigurationScreen(
                        sources = sources,
                        selectedDomain = selectedDomain,
                        onSelectSource = { vm.selectSource(it) },
                        onDeleteSource = { vm.deleteSource(it) },
                        onAdd = { vm.setShowAddSheet(true) },
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(bottom = paddingValues.calculateBottomPadding())
                    )
                    "proxies" -> ProxiesScreen(
                        profiles = profiles,
                        profilePings = profilePings,
                        selectedSourceDomain = selectedDomain,
                        selectedProxyMode = selectedProxyMode,
                        selectedProfileId = selectedProfileId,
                        onSelectProxy = { vm.selectProxy(it) },
                        onSelectAuto = { vm.selectAutoProxy() },
                        isSyncing = isSyncingFreeServers,
                        onSyncFreeList = { vm.syncFreeMultiProtocolServers(silent = false) },
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(bottom = paddingValues.calculateBottomPadding())
                    )
                    "logs" -> LogsScreen(
                        logs = logs,
                        logLimit = logLimit,
                        onLogLimitChange = { vm.setLogLimit(it) },
                        onExportLogs = { vm.exportLogs() },
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(bottom = paddingValues.calculateBottomPadding())
                    )
                    "settings" -> SettingsScreen(
                        theme = theme,
                        onThemeChange = { vm.setTheme(it) },
                        settings = settings,
                        profiles = profiles,
                        onSettingsChange = { vm.updateSettings(it) },
                        isSynced = settings.authToken != null,
                        onConnectSync = { /* Re-show onboarding for sync */ },
                        onDisconnectSync = { vm.disconnectSync() },
                        modifier = Modifier.padding(bottom = paddingValues.calculateBottomPadding())
                    )
                }
            }
        }

        // Add profile bottom sheet
        AddProfileSheet(
            isOpen = showAddSheet,
            onDismiss = { vm.setShowAddSheet(false) },
            onAddProfile = { name, link -> vm.addProfile(name, link) },
            onImportSubscription = { url -> vm.importSubscription(url) },
            onOpenOnlineServers = { vm.setShowOnlineServersSheet(true) }
        )

        // Servers bottom sheet (Custom Server & Free Online Server)
        OnlineServersSheet(
            isOpen = showOnlineServersSheet,
            onDismiss = { vm.setShowOnlineServersSheet(false) },
            serverGroups = onlineServerGroups,
            isLoading = isLoadingOnlineServers,
            errorMessage = onlineServersError,
            selectedServerKey = selectedProfile?.configLink,
            isVpnConnected = vpnState == VpnState.CONNECTED,
            onRefresh = { vm.fetchOnlineServers(silent = false) },
            onSelectServer = { server ->
                vm.connectWithOnlineServer(server)
            },
            customProfiles = profiles,
            profilePings = profilePings,
            selectedProfileId = selectedProfileId,
            onSelectCustomProfile = { profile ->
                vm.connectWithProfile(profile)
            },
            onAddCustomServer = { vm.setShowAddSheet(true) }
        )
    }
}
