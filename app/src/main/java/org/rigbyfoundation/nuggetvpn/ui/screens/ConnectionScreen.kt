package org.rigbyfoundation.nuggetvpn.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.rigbyfoundation.nuggetvpn.R
import org.rigbyfoundation.nuggetvpn.data.models.IpInfo
import org.rigbyfoundation.nuggetvpn.data.models.VpnState
import org.rigbyfoundation.nuggetvpn.ui.components.PowerButton
import org.rigbyfoundation.nuggetvpn.ui.theme.NuggetAmber
import org.rigbyfoundation.nuggetvpn.ui.theme.NuggetGreen
import org.rigbyfoundation.nuggetvpn.ui.theme.NuggetOrange
import org.rigbyfoundation.nuggetvpn.ui.theme.NuggetRed
import org.rigbyfoundation.nuggetvpn.util.formatDuration
import org.rigbyfoundation.nuggetvpn.util.formatSpeed

@Composable
fun ConnectionScreen(
    vpnState: VpnState,
    onToggleVpn: () -> Unit,
    duration: Long,
    uploadSpeed: Long,
    downloadSpeed: Long,
    ipInfo: IpInfo?,
    isCheckingIp: Boolean,
    onCheckIp: () -> Unit,
    onOpenOnlineServers: () -> Unit = {},
    activeProfileName: String? = null,
    activeProfileProtocol: String? = null,
    activeProfilePing: Long? = null,
    onRefreshPing: () -> Unit = {},
    isDarkTheme: Boolean = true,
    bottomInsetPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val isConnected = vpnState == VpnState.CONNECTED
    val isConnecting = vpnState == VpnState.CONNECTING

    val infiniteTransition = rememberInfiniteTransition(label = "bg_ambient")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftPhase"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )

    val ambientColor by animateColorAsState(
        targetValue = when {
            isConnected -> NuggetGreen
            isConnecting -> NuggetAmber
            else -> if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
        },
        animationSpec = tween(600),
        label = "ambientColor"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Generated background artwork — vivid in both Dark & Light modes
        Image(
            painter = painterResource(id = R.drawable.img_connection_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (isDarkTheme) 0.62f else 0.46f
        )

        // Theme-adaptive gradient scrim that preserves the background art in Light & Dark modes
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDarkTheme) {
                            listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.78f)
                            )
                        } else {
                            listOf(
                                Color(0xFFF8FAFC).copy(alpha = 0.52f),
                                Color(0xFFE2E8F0).copy(alpha = 0.24f),
                                Color(0xFFF8FAFC).copy(alpha = 0.60f)
                            )
                        }
                    )
                )
        )

        // Blended animated Canvas aurora + orbital network nodes (aligned to center button)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f - 18.dp.toPx()
            val auraRadius = (size.minDimension * 0.58f) * auraPulse

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientColor.copy(
                            alpha = when {
                                isConnected -> if (isDarkTheme) 0.28f else 0.32f
                                isConnecting -> if (isDarkTheme) 0.24f else 0.28f
                                else -> if (isDarkTheme) 0.16f else 0.22f
                            }
                        ),
                        NuggetOrange.copy(alpha = if (isConnected) 0.12f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = Offset(centerX, centerY)
            )

            val orbitRadius = size.minDimension * 0.37f
            drawCircle(
                color = ambientColor.copy(alpha = if (isDarkTheme) 0.14f else 0.24f),
                radius = orbitRadius,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = ambientColor.copy(alpha = if (isDarkTheme) 0.08f else 0.15f),
                radius = orbitRadius * 1.26f,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.dp.toPx())
            )

            for (i in 0 until 6) {
                val angle = driftPhase + (i * PI.toFloat() / 3f)
                val r = if (i % 2 == 0) orbitRadius else orbitRadius * 1.26f
                val nodeX = centerX + cos(angle) * r
                val nodeY = centerY + sin(angle) * r
                drawCircle(
                    color = ambientColor.copy(
                        alpha = when {
                            isConnected -> if (isDarkTheme) 0.55f else 0.65f
                            else -> if (isDarkTheme) 0.30f else 0.42f
                        }
                    ),
                    radius = if (i % 2 == 0) 3.8.dp.toPx() else 2.6.dp.toPx(),
                    center = Offset(nodeX, nodeY)
                )
            }
        }

        // 1) Top active server pill (fixed below TopBar)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 80.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.72f else 0.85f),
                modifier = Modifier
                    .border(
                        1.dp,
                        ambientColor.copy(alpha = 0.35f),
                        RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onOpenOnlineServers)
                    .testTag("active_server_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ambientColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activeProfileName ?: "Select a server",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp)
                    )
                    if (!activeProfileProtocol.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = activeProfileProtocol.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2) Center PowerButton assembly — strictly anchored at Alignment.Center so it NEVER moves when stats appear!
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-8).dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Fixed-height slot ABOVE PowerButton for live ping ms badge (prevents any layout shift)
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .padding(bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isConnected,
                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f)
                ) {
                    val pingColor = when {
                        activeProfilePing == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        activeProfilePing < 120 -> NuggetGreen
                        activeProfilePing < 250 -> NuggetAmber
                        else -> NuggetRed
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.78f else 0.88f),
                        modifier = Modifier
                            .border(
                                1.dp,
                                pingColor.copy(alpha = 0.45f),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable(onClick = onRefreshPing)
                            .testTag("connection_ping_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = "Ping Latency",
                                tint = pingColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeProfilePing != null) "$activeProfilePing ms" else "Checking ping...",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = pingColor
                            )
                        }
                    }
                }
            }

            // Animated Power Button (never shifts position)
            PowerButton(
                isConnected = isConnected,
                isConnecting = isConnecting,
                onClick = onToggleVpn
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Status Headline
            Text(
                text = when (vpnState) {
                    VpnState.CONNECTED -> "Connected & Protected"
                    VpnState.CONNECTING -> "Establishing Tunnel..."
                    VpnState.DISCONNECTING -> "Disconnecting..."
                    VpnState.DISCONNECTED -> "Tap to connect"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = when (vpnState) {
                    VpnState.CONNECTED -> NuggetGreen
                    VpnState.CONNECTING -> NuggetAmber
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // World Server Selector Pill (Custom Server & Free Online Server)
            FilledTonalButton(
                onClick = onOpenOnlineServers,
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("connection_servers_button"),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.78f else 0.88f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Servers",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Custom & Free Servers",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // 3) Bottom Traffic Stats Card (anchored at BottomCenter above bottom nav, zero impact on PowerButton position)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = bottomInsetPadding.calculateBottomPadding() + 14.dp
                )
        ) {
            AnimatedVisibility(
                visible = isConnected,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.82f else 0.90f),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatItem(
                            icon = Icons.Default.ArrowUpward,
                            iconColor = NuggetRed,
                            label = "Upload",
                            value = uploadSpeed.formatSpeed()
                        )
                        StatItem(
                            icon = Icons.Default.ArrowDownward,
                            iconColor = NuggetGreen,
                            label = "Download",
                            value = downloadSpeed.formatSpeed()
                        )
                        StatItem(
                            icon = Icons.Default.Timer,
                            iconColor = MaterialTheme.colorScheme.primary,
                            label = "Duration",
                            value = duration.formatDuration()
                        )
                        StatItem(
                            icon = Icons.Default.Language,
                            iconColor = MaterialTheme.colorScheme.primary,
                            label = "IP Check",
                            value = if (isCheckingIp) "..." else ipInfo?.ip ?: "Tap",
                            onClick = onCheckIp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(onClick = onClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                } else {
                    Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                }
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
