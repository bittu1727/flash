package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.signal.EncodedMorseSequence
import com.example.signal.SignalMode
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.GraphiteContainer
import com.example.ui.theme.GraphiteHighlight
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RescueCrimson
import com.example.ui.theme.RescueCrimsonBright
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TorchPureWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun accentColorForMode(mode: SignalMode): Color = when (mode) {
    SignalMode.SOS -> RescueCrimson
    SignalMode.STROBE -> SafetyOrange
    SignalMode.TORCH -> TorchPureWhite
    SignalMode.CUSTOM_MORSE -> BeaconAmber
}

@Composable
fun BeaconReactor(
    mode: SignalMode,
    isTransmitting: Boolean,
    isPulseLit: Boolean,
    cycleCount: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = accentColorForMode(mode)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "reactor_press_scale"
    )

    val bloomAlpha by animateFloatAsState(
        targetValue = when {
            isPulseLit -> 0.52f
            isTransmitting -> 0.18f
            else -> 0.08f
        },
        animationSpec = tween(durationMillis = if (isPulseLit) 55 else 140),
        label = "reactor_bloom_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "radar_wave")
    val waveProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_progress"
    )

    val buttonFill by animateColorAsState(
        targetValue = when {
            isPulseLit -> accent
            isTransmitting -> accent.copy(alpha = 0.24f)
            else -> GraphiteContainer
        },
        animationSpec = tween(durationMillis = 90),
        label = "button_fill"
    )

    val buttonContentColor by animateColorAsState(
        targetValue = when {
            isPulseLit && mode == SignalMode.TORCH -> ObsidianElevated
            isPulseLit -> TorchPureWhite
            isTransmitting -> if (mode == SignalMode.TORCH) TorchPureWhite else RescueCrimsonBright
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 90),
        label = "button_content_color"
    )

    val centerHeadline = when (mode) {
        SignalMode.SOS -> stringResource(R.string.mode_sos)
        SignalMode.STROBE -> stringResource(R.string.mode_strobe).uppercase()
        SignalMode.TORCH -> stringResource(R.string.mode_torch).uppercase()
        SignalMode.CUSTOM_MORSE -> stringResource(R.string.mode_morse).uppercase()
    }

    val toggleDescription = stringResource(R.string.cd_beacon_toggle)

    Box(
        modifier = modifier.size(264.dp),
        contentAlignment = Alignment.Center
    ) {
        // Tactical dial rings, radar pulse wave, radial ticks, and live flash bloom
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Ambient radial light bloom synced with physical LED pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = bloomAlpha),
                        accent.copy(alpha = bloomAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )

            // Expanding sonar/radar ring while transmitting
            if (isTransmitting) {
                val expandingRadius = maxRadius * (0.56f + 0.42f * waveProgress)
                val ringAlpha = (1f - waveProgress) * 0.55f
                drawCircle(
                    color = accent.copy(alpha = ringAlpha),
                    radius = expandingRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Outer bezel ring
            val bezelRadius = maxRadius * 0.84f
            drawCircle(
                color = if (isTransmitting) accent.copy(alpha = 0.45f) else TacticalBorder,
                radius = bezelRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 36 precision radial bezel ticks
            val tickCount = 36
            for (i in 0 until tickCount) {
                val angleRad = (i * (360.0 / tickCount)) * (PI / 180.0)
                val isMajor = i % 3 == 0
                val innerR = bezelRadius - if (isMajor) 10.dp.toPx() else 5.dp.toPx()
                val outerR = bezelRadius
                val start = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (outerR * cos(angleRad)).toFloat(),
                    y = center.y + (outerR * sin(angleRad)).toFloat()
                )
                val tickColor = when {
                    isPulseLit && isMajor -> accent
                    isTransmitting && isMajor -> accent.copy(alpha = 0.7f)
                    isMajor -> TacticalBorder
                    else -> GraphiteHighlight
                }
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner track ring around the core button
            drawCircle(
                color = if (isPulseLit) accent.copy(alpha = 0.9f) else GraphiteHighlight,
                radius = maxRadius * 0.64f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Tactile Core Trigger Button
        Box(
            modifier = Modifier
                .size(156.dp)
                .scale(pressScale)
                .clip(CircleShape)
                .background(buttonFill)
                .border(
                    width = if (isTransmitting) 3.dp else 2.dp,
                    color = if (isTransmitting) accent else TacticalBorder,
                    shape = CircleShape
                )
                .semantics { contentDescription = toggleDescription }
                .testTag("beacon_power_button")
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = accent),
                    role = Role.Button,
                    onClick = onToggle
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isPulseLit) Icons.Rounded.FlashOn else Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = buttonContentColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = centerHeadline,
                    style = if (mode == SignalMode.SOS) {
                        MaterialTheme.typography.displaySmall
                    } else {
                        MaterialTheme.typography.headlineMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = buttonContentColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isTransmitting) {
                        stringResource(R.string.action_tap_to_halt)
                    } else {
                        stringResource(R.string.action_tap_to_transmit)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = buttonContentColor.copy(alpha = 0.85f)
                )
            }
        }

        // Bottom Cycle Counter Chip when transmitting Morse
        if (isTransmitting && cycleCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
                shape = RoundedCornerShape(50),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = stringResource(R.string.cycle_count_format, cycleCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorseTimelineVisualizer(
    sequence: EncodedMorseSequence,
    activeElementId: Int?,
    isTransmitting: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = GraphiteSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isTransmitting) accentColor.copy(alpha = 0.45f) else TacticalBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sos_pattern_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sequence.normalizedText,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Group elements by character so spacing matches true Morse rhythm
            val groupedByChar = remember(sequence) {
                sequence.elements.groupBy { it.charIndex }.entries.toList()
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groupedByChar.forEach { (_, charElements) ->
                    val letter = charElements.firstOrNull()?.character ?: ' '
                    val isCharActive = charElements.any { it.id == activeElementId }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            charElements.forEach { el ->
                                val isLit = isTransmitting && el.id == activeElementId
                                val pillColor by animateColorAsState(
                                    targetValue = when {
                                        isLit -> accentColor
                                        isCharActive -> accentColor.copy(alpha = 0.35f)
                                        else -> GraphiteHighlight
                                    },
                                    animationSpec = tween(durationMillis = 60),
                                    label = "morse_el_${el.id}"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(if (el.isDash) 22.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCharActive && isTransmitting) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}
