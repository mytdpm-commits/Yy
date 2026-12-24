package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JarvisThemeAccess

@Composable
fun HudBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = JarvisThemeAccess.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        colors.panelElevated.copy(alpha = 0.45f),
                        colors.voidBlack
                    ),
                    radius = 1200f
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStep = 44.dp.toPx()
            val gridColor = colors.hudGridLine.copy(alpha = 0.35f)
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 0.7f
                )
                x += gridStep
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.7f
                )
                y += gridStep
            }

            // Corner HUD framing reticles
            val corner = 20.dp.toPx()
            val margin = 12.dp.toPx()
            val tickColor = colors.electricCyan.copy(alpha = 0.32f)
            val stroke = 2.dp.toPx()

            // Top-left
            drawLine(tickColor, Offset(margin, margin), Offset(margin + corner, margin), stroke)
            drawLine(tickColor, Offset(margin, margin), Offset(margin, margin + corner), stroke)
            // Top-right
            drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin - corner, margin), stroke)
            drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin, margin + corner), stroke)
            // Bottom-left
            drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin + corner, size.height - margin), stroke)
            drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin, size.height - margin - corner), stroke)
            // Bottom-right
            drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - corner, size.height - margin), stroke)
            drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - corner), stroke)
        }
        content()
    }
}
