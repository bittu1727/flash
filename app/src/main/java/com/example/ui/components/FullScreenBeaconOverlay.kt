package com.example.ui.components

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.signal.BeaconColor
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RescueCrimson
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TorchPureWhite

@Composable
fun FullScreenBeaconOverlay(
    isPulseLit: Boolean,
    isTransmitting: Boolean,
    beaconColor: BeaconColor,
    onSelectColor: (BeaconColor) -> Unit,
    onToggleTransmission: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    // Boost screen brightness to 100% for maximum emergency visibility, then restore on exit
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val previousBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (window != null) {
            val attrs = window.attributes
            attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            window.attributes = attrs
        }
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    val litColor = when (beaconColor) {
        BeaconColor.WHITE -> TorchPureWhite
        BeaconColor.RED -> RescueCrimson
        BeaconColor.AMBER -> BeaconAmber
    }

    val screenBackground by animateColorAsState(
        targetValue = if (isPulseLit) litColor else ObsidianCanvas,
        animationSpec = tween(durationMillis = 45),
        label = "fullscreen_beacon_bg"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackground)
            .testTag("fullscreen_beacon_overlay")
    ) {
        // Subtle top status badge
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
            shape = RoundedCornerShape(50),
            color = ObsidianCanvas.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, TacticalBorder)
        ) {
            Text(
                text = stringResource(R.string.fullscreen_beacon_title),
                style = MaterialTheme.typography.labelMedium,
                color = TorchPureWhite,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Floating tactical bottom dock
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = ObsidianElevated.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, TacticalBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeaconColorChoice(
                        label = stringResource(R.string.beacon_color_red),
                        swatch = RescueCrimson,
                        selected = beaconColor == BeaconColor.RED,
                        testTag = "beacon_color_red",
                        onClick = { onSelectColor(BeaconColor.RED) },
                        modifier = Modifier.weight(1f)
                    )
                    BeaconColorChoice(
                        label = stringResource(R.string.beacon_color_white),
                        swatch = TorchPureWhite,
                        selected = beaconColor == BeaconColor.WHITE,
                        testTag = "beacon_color_white",
                        onClick = { onSelectColor(BeaconColor.WHITE) },
                        modifier = Modifier.weight(1f)
                    )
                    BeaconColorChoice(
                        label = stringResource(R.string.beacon_color_amber),
                        swatch = BeaconAmber,
                        selected = beaconColor == BeaconColor.AMBER,
                        testTag = "beacon_color_amber",
                        onClick = { onSelectColor(BeaconColor.AMBER) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleTransmission,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTransmitting) RescueCrimson else litColor,
                            contentColor = if (!isTransmitting && beaconColor == BeaconColor.WHITE) {
                                ObsidianCanvas
                            } else {
                                TorchPureWhite
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("fullscreen_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isTransmitting) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTransmitting) {
                                stringResource(R.string.action_sos_stop)
                            } else {
                                stringResource(R.string.action_sos_start)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianCanvas,
                            contentColor = TorchPureWhite
                        ),
                        border = BorderStroke(1.dp, TacticalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("exit_fullscreen_beacon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.fullscreen_exit),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BeaconColorChoice(
    label: String,
    swatch: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(testTag)
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) swatch.copy(alpha = 0.2f) else ObsidianCanvas,
        border = BorderStroke(1.dp, if (selected) swatch else TacticalBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatch)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) TorchPureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
