package org.rigbyfoundation.nuggetvpn.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Connection("connection", "Connect", Icons.Filled.PowerSettingsNew, Icons.Outlined.PowerSettingsNew),
    Configuration("configuration", "Config", Icons.Filled.Storage, Icons.Outlined.Storage),
    Proxies("proxies", "Proxies", Icons.Filled.Public, Icons.Outlined.Public),
    Logs("logs", "Logs", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    Settings("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}
