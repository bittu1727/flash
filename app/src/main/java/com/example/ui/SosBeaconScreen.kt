package com.example.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery4Bar
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.signal.SignalMode
import com.example.ui.components.BeaconReactor
import com.example.ui.components.ContextualControlsCard
import com.example.ui.components.EmergencyDialDialog
import com.example.ui.components.FullScreenBeaconOverlay
import com.example.ui.components.ModeSelectorRow
import com.example.ui.components.MorseTimelineVisualizer
import com.example.ui.components.QuickActionButtonsRow
import com.example.ui.components.UtilityTogglesRow
import com.example.ui.components.accentColorForMode
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RescueCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TacticalBorder
import com.example.viewmodel.SosBeaconUiState
import com.example.viewmodel.SosBeaconViewModel

@Composable
fun SosBeaconScreen(
    viewModel: SosBeaconViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Keep the screen awake while transmitting an active emergency signal
    val context = LocalContext.current
    DisposableEffect(uiState.isTransmitting) {
        val window = (context as? Activity)?.window
        if (uiState.isTransmitting) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val accent = accentColorForMode(uiState.mode)
    val shouldFlashScreenGlow = uiState.isPulseLit &&
        (uiState.screenSyncEnabled || !uiState.hasHardwareFlash)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(ObsidianElevated, ObsidianCanvas)
                        )
                    )
                    // Ambient tactical glow synced with live flash pulse
                    val glowAlpha = when {
                        shouldFlashScreenGlow -> 0.34f
                        uiState.isPulseLit -> 0.16f
                        uiState.isTransmitting -> 0.08f
                        else -> 0.04f
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.32f),
                            radius = size.maxDimension * 0.72f
                        )
                    )
                }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWide = maxWidth >= 640.dp

                if (isWide) {
                    WideCockpitLayout(
                        uiState = uiState,
                        accent = accent,
                        viewModel = viewModel
                    )
                } else {
                    CompactCockpitLayout(
                        uiState = uiState,
                        accent = accent,
                        viewModel = viewModel
                    )
                }
            }
        }

        // Full-Screen Beacon Overlay
        AnimatedVisibility(
            visible = uiState.isFullScreenBeaconOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            FullScreenBeaconOverlay(
                isPulseLit = uiState.isPulseLit,
                isTransmitting = uiState.isTransmitting,
                beaconColor = uiState.beaconColor,
                onSelectColor = viewModel::selectBeaconColor,
                onToggleTransmission = viewModel::toggleTransmission,
                onExit = viewModel::closeFullScreenBeacon
            )
        }

        // Emergency Dial Dialog
        if (uiState.isEmergencyDialSheetOpen) {
            EmergencyDialDialog(
                onDismiss = { viewModel.setEmergencyDialSheetOpen(false) }
            )
        }
    }
}

@Composable
private fun CompactCockpitLayout(
    uiState: SosBeaconUiState,
    accent: Color,
    viewModel: SosBeaconViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TelemetryTopBar(uiState = uiState, accent = accent)

            BeaconReactor(
                mode = uiState.mode,
                isTransmitting = uiState.isTransmitting,
                isPulseLit = uiState.isPulseLit,
                cycleCount = uiState.cycleCount,
                onToggle = viewModel::toggleTransmission
            )

            if (uiState.mode == SignalMode.SOS || uiState.mode == SignalMode.CUSTOM_MORSE) {
                MorseTimelineVisualizer(
                    sequence = uiState.encodedMorse,
                    activeElementId = uiState.activeElementId,
                    isTransmitting = uiState.isTransmitting,
                    accentColor = accent
                )
            }

            ModeSelectorRow(
                selectedMode = uiState.mode,
                onSelectMode = viewModel::selectMode
            )

            ContextualControlsCard(
                uiState = uiState,
                onUnitDurationChange = viewModel::updateUnitDurationMs,
                onStrobeHzChange = viewModel::updateStrobeHz,
                onTorchStrengthChange = viewModel::updateTorchStrength,
                onCustomMessageChange = viewModel::updateCustomMessage,
                onToggleLoopCustomMorse = viewModel::toggleLoopCustomMorse
            )

            UtilityTogglesRow(
                audioEnabled = uiState.audioToneEnabled,
                screenSyncEnabled = uiState.screenSyncEnabled,
                hapticsEnabled = uiState.hapticsEnabled,
                onToggleAudio = viewModel::toggleAudioTone,
                onToggleScreenSync = viewModel::toggleScreenSync,
                onToggleHaptics = viewModel::toggleHaptics
            )

            QuickActionButtonsRow(
                onOpenFullScreenBeacon = viewModel::openFullScreenBeacon,
                onOpenEmergencyDial = { viewModel.setEmergencyDialSheetOpen(true) }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WideCockpitLayout(
    uiState: SosBeaconUiState,
    accent: Color,
    viewModel: SosBeaconViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TelemetryTopBar(uiState = uiState, accent = accent)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BeaconReactor(
                    mode = uiState.mode,
                    isTransmitting = uiState.isTransmitting,
                    isPulseLit = uiState.isPulseLit,
                    cycleCount = uiState.cycleCount,
                    onToggle = viewModel::toggleTransmission
                )
                if (uiState.mode == SignalMode.SOS || uiState.mode == SignalMode.CUSTOM_MORSE) {
                    MorseTimelineVisualizer(
                        sequence = uiState.encodedMorse,
                        activeElementId = uiState.activeElementId,
                        isTransmitting = uiState.isTransmitting,
                        accentColor = accent
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ModeSelectorRow(
                    selectedMode = uiState.mode,
                    onSelectMode = viewModel::selectMode
                )
                ContextualControlsCard(
                    uiState = uiState,
                    onUnitDurationChange = viewModel::updateUnitDurationMs,
                    onStrobeHzChange = viewModel::updateStrobeHz,
                    onTorchStrengthChange = viewModel::updateTorchStrength,
                    onCustomMessageChange = viewModel::updateCustomMessage,
                    onToggleLoopCustomMorse = viewModel::toggleLoopCustomMorse
                )
                UtilityTogglesRow(
                    audioEnabled = uiState.audioToneEnabled,
                    screenSyncEnabled = uiState.screenSyncEnabled,
                    hapticsEnabled = uiState.hapticsEnabled,
                    onToggleAudio = viewModel::toggleAudioTone,
                    onToggleScreenSync = viewModel::toggleScreenSync,
                    onToggleHaptics = viewModel::toggleHaptics
                )
                QuickActionButtonsRow(
                    onOpenFullScreenBeacon = viewModel::openFullScreenBeacon,
                    onOpenEmergencyDial = { viewModel.setEmergencyDialSheetOpen(true) }
                )
            }
        }
    }
}

@Composable
private fun TelemetryTopBar(
    uiState: SosBeaconUiState,
    accent: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (uiState.isTransmitting) accent else SignalEmerald)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live Status Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (uiState.isTransmitting) accent.copy(alpha = 0.18f) else GraphiteSurface,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isTransmitting) accent.copy(alpha = 0.7f) else TacticalBorder
                    ),
                    modifier = Modifier.testTag("transmission_status_badge")
                ) {
                    Text(
                        text = if (uiState.isTransmitting) {
                            stringResource(R.string.status_transmitting)
                        } else {
                            stringResource(R.string.status_standby)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isTransmitting) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Battery Telemetry Pill
                val batteryColor = when {
                    uiState.batteryPercent <= 15 -> RescueCrimson
                    uiState.batteryPercent <= 35 -> BeaconAmber
                    else -> SignalEmerald
                }
                val batteryIcon = when {
                    uiState.batteryPercent <= 15 -> Icons.Rounded.BatteryAlert
                    uiState.batteryPercent >= 80 -> Icons.Rounded.BatteryFull
                    else -> Icons.Rounded.Battery4Bar
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GraphiteSurface,
                    border = BorderStroke(1.dp, TacticalBorder),
                    modifier = Modifier.testTag("battery_telemetry_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = batteryIcon,
                            contentDescription = null,
                            tint = batteryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.battery_format, uiState.batteryPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Hardware Flash Readiness Indicator Strip
        val flashBadgeColor = when {
            uiState.isCameraBusy -> RescueCrimson
            uiState.hasHardwareFlash -> SignalEmerald
            else -> BeaconAmber
        }
        val flashLabel = when {
            uiState.isCameraBusy -> stringResource(R.string.status_camera_busy)
            uiState.hasHardwareFlash -> stringResource(R.string.status_flash_ready)
            else -> stringResource(R.string.status_screen_fallback)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (uiState.hasHardwareFlash && !uiState.isCameraBusy) {
                    Icons.Rounded.FlashOn
                } else {
                    Icons.Rounded.FlashOff
                },
                contentDescription = null,
                tint = flashBadgeColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = flashLabel,
                style = MaterialTheme.typography.labelSmall,
                color = flashBadgeColor,
                modifier = Modifier.testTag("hardware_flash_status")
            )
        }
    }
}
