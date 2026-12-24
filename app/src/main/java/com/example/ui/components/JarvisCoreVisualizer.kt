package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.state.AssistantVisualState
import com.example.ui.theme.JarvisThemeAccess
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisCoreVisualizer(
    visualState: AssistantVisualState,
    rmsLevel: Float,
    onCoreTap: () -> Unit,
    modifier: Modifier = Modifier,
    coreSize: Dp = 200.dp
) {
    val colors = JarvisThemeAccess.colors
    val targetAccent = when (visualState) {
        AssistantVisualState.IDLE -> colors.arcBlue
        AssistantVisualState.LISTENING -> colors.electricCyan
        AssistantVisualState.THINKING -> colors.listeningSky
        AssistantVisualState.SPEAKING -> colors.speakingTeal
        AssistantVisualState.ERROR -> colors.errorCoral
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "core_accent"
    )

    val transition = rememberInfiniteTransition(label = "jarvis_core_loop")
    val slowRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing)
        ),
        label = "slow_rotation"
    )
    val fastRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing)
        ),
        label = "fast_rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val activeSpeedAngle = when (visualState) {
        AssistantVisualState.THINKING -> fastRotation
        AssistantVisualState.SPEAKING -> fastRotation * 0.6f
        AssistantVisualState.LISTENING -> slowRotation * 1.8f
        else -> slowRotation
    }
    val reactiveBoost = when (visualState) {
        AssistantVisualState.LISTENING -> 1f + rmsLevel * 0.18f
        AssistantVisualState.SPEAKING -> 1.02f + (pulse - 0.88f) * 0.45f
        AssistantVisualState.THINKING -> 0.98f + (pulse - 0.88f) * 0.25f
        else -> 0.96f + (pulse - 0.88f) * 0.12f
    }

    val cdText = when (visualState) {
        AssistantVisualState.LISTENING -> stringResource(R.string.hud_mic_stop_cd)
        AssistantVisualState.SPEAKING -> stringResource(R.string.hud_tts_stop_cd)
        else -> stringResource(R.string.hud_mic_cd)
    }

    Box(
        modifier = modifier
            .size(coreSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accent),
                onClick = onCoreTap
            )
            .testTag("jarvis_core_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (size.minDimension / 2f) * 0.92f

            // Ambient radial glow behind core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (visualState == AssistantVisualState.IDLE) 0.26f else 0.42f),
                        accent.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * reactiveBoost
                ),
                radius = baseRadius * reactiveBoost,
                center = center
            )

            // Outer dashed telemetry ring (ticks)
            val tickRadius = baseRadius * 0.95f
            val tickInner = baseRadius * 0.89f
            val tickCount = 48
            rotate(degrees = slowRotation * 0.5f, pivot = center) {
                for (i in 0 until tickCount) {
                    val angleRad = Math.toRadians((i * 360.0 / tickCount))
                    val start = Offset(
                        center.x + (cos(angleRad) * tickInner).toFloat(),
                        center.y + (sin(angleRad) * tickInner).toFloat()
                    )
                    val end = Offset(
                        center.x + (cos(angleRad) * tickRadius).toFloat(),
                        center.y + (sin(angleRad) * tickRadius).toFloat()
                    )
                    val isMajor = i % 4 == 0
                    drawLine(
                        color = accent.copy(alpha = if (isMajor) 0.85f else 0.28f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 3f else 1.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Segmented counter-rotating arc ring
            val arcRadius = baseRadius * 0.78f
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            rotate(degrees = activeSpeedAngle, pivot = center) {
                val segmentCount = if (visualState == AssistantVisualState.THINKING) 4 else 3
                val sweep = if (visualState == AssistantVisualState.THINKING) 52f else 78f
                val step = 360f / segmentCount
                for (i in 0 until segmentCount) {
                    drawArc(
                        color = accent.copy(alpha = 0.9f),
                        startAngle = i * step,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
            }

            // Inner orbital ring
            val innerArcRadius = baseRadius * 0.61f * reactiveBoost.coerceAtMost(1.06f)
            val innerArcSize = Size(innerArcRadius * 2f, innerArcRadius * 2f)
            val innerTopLeft = Offset(center.x - innerArcRadius, center.y - innerArcRadius)
            rotate(degrees = -activeSpeedAngle * 1.4f, pivot = center) {
                drawArc(
                    color = colors.iceCyan.copy(alpha = 0.55f),
                    startAngle = 15f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent.copy(alpha = 0.65f),
                    startAngle = 195f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
            }

            // Solid crystalline nucleus disc
            val coreDiscRadius = baseRadius * 0.42f * reactiveBoost.coerceAtMost(1.08f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.iceCyan.copy(alpha = 0.35f),
                        colors.panelElevated.copy(alpha = 0.95f),
                        colors.voidBlack
                    ),
                    center = center,
                    radius = coreDiscRadius
                ),
                radius = coreDiscRadius,
                center = center
            )
            drawCircle(
                color = accent,
                radius = coreDiscRadius,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }

        // Center interactive icon
        val icon = when (visualState) {
            AssistantVisualState.IDLE -> Icons.Rounded.Mic
            AssistantVisualState.LISTENING -> Icons.Rounded.GraphicEq
            AssistantVisualState.THINKING -> Icons.Rounded.Stop
            AssistantVisualState.SPEAKING -> Icons.Rounded.Stop
            AssistantVisualState.ERROR -> Icons.Rounded.WarningAmber
        }
        Icon(
            imageVector = icon,
            contentDescription = cdText,
            tint = if (visualState == AssistantVisualState.ERROR) colors.errorCoral else colors.iceCyan,
            modifier = Modifier.size(36.dp)
        )
    }
}
