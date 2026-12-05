package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenDark
import com.example.ui.theme.DisconnectedRed
import com.example.ui.theme.DisconnectedRedDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMidnight
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReconnectingAmber
import com.example.ui.theme.UrduFontFamily
import com.example.vpn.VpnConnectionStatus

@Composable
fun HomeScreen(
    uiState: KalamolaUiState,
    onToggleVpn: () -> Unit,
    onToggleLanguage: () -> Unit,
) {
    val strings = uiState.strings
    val primaryFont = if (uiState.isUrdu) UrduFontFamily else PlusJakartaFontFamily
    val layoutDirection = if (uiState.isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr

    val isConnected = uiState.status == VpnConnectionStatus.CONNECTED
    val isBusy = uiState.status == VpnConnectionStatus.CONNECTING ||
        uiState.status == VpnConnectionStatus.RECONNECTING ||
        uiState.status == VpnConnectionStatus.KILL_SWITCH_LOCKED

    val buttonColor by animateColorAsState(
        targetValue = when (uiState.status) {
            VpnConnectionStatus.CONNECTED -> ConnectedGreen
            VpnConnectionStatus.CONNECTING,
            VpnConnectionStatus.RECONNECTING,
            VpnConnectionStatus.KILL_SWITCH_LOCKED -> ReconnectingAmber
            VpnConnectionStatus.DISCONNECTED -> DisconnectedRed
        },
        animationSpec = tween(300),
        label = "power_button_color",
    )

    val buttonBorderColor by animateColorAsState(
        targetValue = when (uiState.status) {
            VpnConnectionStatus.CONNECTED -> ConnectedGreenDark
            VpnConnectionStatus.CONNECTING,
            VpnConnectionStatus.RECONNECTING,
            VpnConnectionStatus.KILL_SWITCH_LOCKED -> ReconnectingAmber
            VpnConnectionStatus.DISCONNECTED -> DisconnectedRedDark
        },
        animationSpec = tween(300),
        label = "power_button_border",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_ring")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isConnected || isBusy) 1.13f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBusy) 850 else 1800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            // Top Dark Green Kashmir Canopy Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(EmeraldDeep, EmeraldMidnight),
                        )
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 540.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Header Bar: Brand + Language Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.kalamola_icon_fg_1796175815822),
                                contentDescription = strings.appTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    color = PureWhite,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = primaryFont,
                                )
                                Text(
                                    text = strings.appSubtitle,
                                    color = EmeraldSoft,
                                    fontSize = 12.sp,
                                    fontFamily = primaryFont,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onToggleLanguage)
                                .testTag("language_toggle_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = "Switch Language",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.switchLangLabel,
                                    color = PureWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = if (uiState.isUrdu) PlusJakartaFontFamily else UrduFontFamily,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // SCO DPI Protection Badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldSoft.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, EmeraldSoft.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("dpi_protection_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = strings.dpiProtectionBadge,
                                tint = EmeraldSoft,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.dpiProtectionBadge,
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = primaryFont,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Main Center Control Card
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // BIG CENTER CONNECT / DISCONNECT BUTTON
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(220.dp),
                            ) {
                                // Outer animated aura ring
                                Box(
                                    modifier = Modifier
                                        .size(196.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(buttonColor.copy(alpha = 0.16f)),
                                )

                                // Main tactile circular button
                                Surface(
                                    shape = CircleShape,
                                    color = buttonColor,
                                    shadowElevation = 12.dp,
                                    border = BorderStroke(4.dp, buttonBorderColor),
                                    modifier = Modifier
                                        .size(174.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onToggleVpn)
                                        .testTag("vpn_toggle_button"),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PowerSettingsNew,
                                            contentDescription = if (isConnected) {
                                                strings.disconnectLabel
                                            } else {
                                                strings.connectLabel
                                            },
                                            tint = PureWhite,
                                            modifier = Modifier.size(54.dp),
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = when (uiState.status) {
                                                VpnConnectionStatus.CONNECTED -> strings.disconnectLabel
                                                VpnConnectionStatus.DISCONNECTED -> strings.connectLabel
                                                else -> strings.connectingLabel
                                            },
                                            color = PureWhite,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = primaryFont,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Connection Status Text
                            val statusText = when (uiState.status) {
                                VpnConnectionStatus.DISCONNECTED -> strings.statusDisconnected
                                VpnConnectionStatus.CONNECTING -> strings.statusConnecting
                                VpnConnectionStatus.CONNECTED -> strings.statusConnected
                                VpnConnectionStatus.RECONNECTING -> strings.statusReconnecting
                                VpnConnectionStatus.KILL_SWITCH_LOCKED -> strings.statusKillSwitch
                            }

                            Text(
                                text = statusText,
                                color = buttonColor,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = primaryFont,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("connection_status_text"),
                            )

                            if (uiState.needsVpnPermission && uiState.status == VpnConnectionStatus.DISCONNECTED) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.permissionHint,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontFamily = primaryFont,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Connected Time Pill
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = strings.connectedTimeLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.connectedTimeLabel,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = primaryFont,
                                        )
                                    }
                                    Text(
                                        text = uiState.formattedDuration,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        modifier = Modifier.testTag("connected_time_text"),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Download & Upload Speed Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SpeedMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ArrowDownward,
                            iconTint = ConnectedGreen,
                            label = strings.downloadLabel,
                            value = uiState.downloadSpeedText,
                            labelFont = primaryFont,
                            testTag = "download_speed_text",
                        )
                        SpeedMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ArrowUpward,
                            iconTint = EmeraldDeep,
                            label = strings.uploadLabel,
                            value = uiState.uploadSpeedText,
                            labelFont = primaryFont,
                            testTag = "upload_speed_text",
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Fixed Server Location Card (No Server List / No Settings)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_info_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldSoft,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = strings.serverLabel,
                                            tint = EmeraldDeep,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = strings.serverLabel,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontFamily = primaryFont,
                                    )
                                    Text(
                                        text = strings.serverValue,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = primaryFont,
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "ChaCha20-Poly1305 Encrypted",
                                tint = ConnectedGreen,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Always-On Protection Summary Footer
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.protectionSummary,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = primaryFont,
                                )
                                Text(
                                    text = strings.noLogsNote,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontFamily = primaryFont,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SpeedMetricCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    labelFont: androidx.compose.ui.text.font.FontFamily,
    testTag: String,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = labelFont,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}
