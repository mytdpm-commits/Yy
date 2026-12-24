package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.ui.state.AssistantVisualState
import com.example.ui.theme.JarvisThemeAccess
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceWaveform(
    visualState: AssistantVisualState,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val colors = JarvisThemeAccess.colors
    val targetColor = when (visualState) {
        AssistantVisualState.IDLE -> colors.arcBlue.copy(alpha = 0.55f)
        AssistantVisualState.LISTENING -> colors.electricCyan
        AssistantVisualState.THINKING -> colors.listeningSky
        AssistantVisualState.SPEAKING -> colors.speakingTeal
        AssistantVisualState.ERROR -> colors.errorCoral
    }
    val barColor by animateColorAsState(targetColor, tween(260), label = "wave_color")

    val transition = rememberInfiniteTransition(label = "waveform_phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing)
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val barCount = 32
        val gap = 5.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normalizedPos = i.toFloat() / (barCount - 1)
            val envelope = sin(normalizedPos * PI).toFloat() // tapered edges
            val rawAmplitude = when (visualState) {
                AssistantVisualState.IDLE -> 0.14f + 0.08f * abs(sin(phase + i * 0.35f))
                AssistantVisualState.LISTENING -> (0.18f + rmsLevel * 0.85f) * (0.55f + 0.45f * abs(sin(phase * 2.2f + i * 0.55f)))
                AssistantVisualState.THINKING -> 0.25f + 0.4f * abs(sin(phase * 2f - i * 0.42f))
                AssistantVisualState.SPEAKING -> 0.32f + 0.62f * abs(sin(phase * 2.8f + i * 0.48f))
                AssistantVisualState.ERROR -> 0.12f + 0.1f * if (i % 4 == 0) abs(sin(phase * 3f)) else 0f
            }
            val barHeight = (size.height * (rawAmplitude * envelope).coerceIn(0.08f, 0.96f))
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = barColor.copy(alpha = (0.35f + 0.65f * envelope)),
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
