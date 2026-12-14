package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.signal.SignalMode
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.GraphiteContainer
import com.example.ui.theme.GraphiteHighlight
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RescueCrimson
import com.example.ui.theme.RescueCrimsonContainer
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TorchPureWhite
import com.example.viewmodel.SosBeaconUiState
import kotlin.math.roundToInt

@Composable
fun ModeSelectorRow(
    selectedMode: SignalMode,
    onSelectMode: (SignalMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = GraphiteSurface,
        border = BorderStroke(1.dp, TacticalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModePill(
                label = stringResource(R.string.mode_sos),
                icon = Icons.Rounded.Sos,
                selected = selectedMode == SignalMode.SOS,
                accent = RescueCrimson,
                testTag = "mode_sos_button",
                onClick = { onSelectMode(SignalMode.SOS) },
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = stringResource(R.string.mode_strobe),
                icon = Icons.Rounded.Bolt,
                selected = selectedMode == SignalMode.STROBE,
                accent = SafetyOrange,
                testTag = "mode_strobe_button",
                onClick = { onSelectMode(SignalMode.STROBE) },
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = stringResource(R.string.mode_torch),
                icon = Icons.Rounded.FlashlightOn,
                selected = selectedMode == SignalMode.TORCH,
                accent = TorchPureWhite,
                testTag = "mode_torch_button",
                onClick = { onSelectMode(SignalMode.TORCH) },
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = stringResource(R.string.mode_morse),
                icon = Icons.Rounded.Sensors,
                selected = selectedMode == SignalMode.CUSTOM_MORSE,
                accent = BeaconAmber,
                testTag = "mode_morse_button",
                onClick = { onSelectMode(SignalMode.CUSTOM_MORSE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent
    val borderColor = if (selected) accent.copy(alpha = 0.7f) else Color.Transparent
    val contentColor = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(testTag)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContextualControlsCard(
    uiState: SosBeaconUiState,
    onUnitDurationChange: (Int) -> Unit,
    onStrobeHzChange: (Int) -> Unit,
    onTorchStrengthChange: (Int) -> Unit,
    onCustomMessageChange: (String) -> Unit,
    onToggleLoopCustomMorse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = accentColorForMode(uiState.mode)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = GraphiteSurface,
        border = BorderStroke(1.dp, TacticalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.mode) {
                SignalMode.SOS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sos_speed_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.unit_ms_format, uiState.unitDurationMs),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeedPresetChip(
                            label = stringResource(R.string.speed_slow),
                            selected = uiState.unitDurationMs >= 280,
                            accent = accent,
                            testTag = "speed_slow_chip",
                            onClick = { onUnitDurationChange(320) },
                            modifier = Modifier.weight(1f)
                        )
                        SpeedPresetChip(
                            label = stringResource(R.string.speed_standard),
                            selected = uiState.unitDurationMs in 160..279,
                            accent = accent,
                            testTag = "speed_standard_chip",
                            onClick = { onUnitDurationChange(200) },
                            modifier = Modifier.weight(1f)
                        )
                        SpeedPresetChip(
                            label = stringResource(R.string.speed_fast),
                            selected = uiState.unitDurationMs < 160,
                            accent = accent,
                            testTag = "speed_fast_chip",
                            onClick = { onUnitDurationChange(120) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Slider(
                        value = uiState.unitDurationMs.toFloat(),
                        onValueChange = { onUnitDurationChange((it / 10f).roundToInt() * 10) },
                        valueRange = 100f..400f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = GraphiteHighlight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sos_speed_slider")
                    )
                }

                SignalMode.STROBE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.strobe_frequency_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.strobe_hz_format, uiState.strobeHz),
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                    }

                    Slider(
                        value = uiState.strobeHz.toFloat(),
                        onValueChange = { onStrobeHzChange(it.roundToInt()) },
                        valueRange = 1f..15f,
                        steps = 13,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = GraphiteHighlight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("strobe_frequency_slider")
                    )

                    Text(
                        text = stringResource(R.string.strobe_warning_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SignalMode.TORCH -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.torch_intensity_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.maxTorchStrength > 1) {
                            Text(
                                text = stringResource(
                                    R.string.torch_level_format,
                                    uiState.torchStrength,
                                    uiState.maxTorchStrength
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }
                    }

                    if (uiState.maxTorchStrength > 1) {
                        Slider(
                            value = uiState.torchStrength.toFloat(),
                            onValueChange = { onTorchStrengthChange(it.roundToInt()) },
                            valueRange = 1f..uiState.maxTorchStrength.toFloat(),
                            steps = (uiState.maxTorchStrength - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = TorchPureWhite,
                                activeTrackColor = TorchPureWhite,
                                inactiveTrackColor = GraphiteHighlight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("torch_strength_slider")
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.torch_fixed_power),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SignalMode.CUSTOM_MORSE -> {
                    Text(
                        text = stringResource(R.string.morse_input_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = uiState.customMessage,
                        onValueChange = onCustomMessageChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.morse_input_placeholder),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters
                        ),
                        textStyle = MaterialTheme.typography.labelLarge,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = TacticalBorder,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = accent,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_morse_input")
                    )

                    val presets = listOf(
                        stringResource(R.string.morse_preset_help),
                        stringResource(R.string.morse_preset_med),
                        stringResource(R.string.morse_preset_water),
                        stringResource(R.string.morse_preset_here)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val selected = uiState.customMessage == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onCustomMessageChange(preset) },
                                label = {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = GraphiteContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = accent
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = TacticalBorder,
                                    selectedBorderColor = accent
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("morse_preset_${preset.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.morse_loop_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = uiState.loopCustomMorse,
                            onCheckedChange = { onToggleLoopCustomMorse() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianCanvas,
                                checkedTrackColor = accent,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = GraphiteContainer
                            ),
                            modifier = Modifier.testTag("morse_loop_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedPresetChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else GraphiteContainer,
        border = BorderStroke(1.dp, if (selected) accent else TacticalBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun UtilityTogglesRow(
    audioEnabled: Boolean,
    screenSyncEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleAudio: () -> Unit,
    onToggleScreenSync: () -> Unit,
    onToggleHaptics: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UtilityToggleCard(
            label = stringResource(R.string.toggle_audio_whistle),
            icon = if (audioEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            active = audioEnabled,
            accent = RescueCrimson,
            testTag = "toggle_audio_button",
            onClick = onToggleAudio,
            modifier = Modifier.weight(1f)
        )
        UtilityToggleCard(
            label = stringResource(R.string.toggle_screen_sync),
            icon = Icons.Rounded.PhoneAndroid,
            active = screenSyncEnabled,
            accent = BeaconAmber,
            testTag = "toggle_screen_sync_button",
            onClick = onToggleScreenSync,
            modifier = Modifier.weight(1f)
        )
        UtilityToggleCard(
            label = stringResource(R.string.toggle_haptics),
            icon = Icons.Rounded.Vibration,
            active = hapticsEnabled,
            accent = SafetyOrange,
            testTag = "toggle_haptics_button",
            onClick = onToggleHaptics,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun UtilityToggleCard(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag(testTag)
            .clickable(role = Role.Switch, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.16f) else GraphiteSurface,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.75f) else TacticalBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun QuickActionButtonsRow(
    onOpenFullScreenBeacon: () -> Unit,
    onOpenEmergencyDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onOpenFullScreenBeacon,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TacticalBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = GraphiteContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("fullscreen_beacon_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Fullscreen,
                contentDescription = stringResource(R.string.cd_fullscreen_beacon),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_fullscreen_beacon),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }

        Button(
            onClick = onOpenEmergencyDial,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RescueCrimsonContainer,
                contentColor = RescueCrimson
            ),
            border = BorderStroke(1.dp, RescueCrimson.copy(alpha = 0.6f)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("emergency_dial_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = stringResource(R.string.cd_emergency_dial),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_emergency_dial),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}
