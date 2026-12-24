package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.state.ApiConnectionStatus
import com.example.ui.theme.JarvisThemeAccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily

@Composable
fun HudHeader(
    clockTime: String,
    clockDate: String,
    apiStatus: ApiConnectionStatus,
    modifier: Modifier = Modifier
) {
    val colors = JarvisThemeAccess.colors
    val targetStatusColor = when (apiStatus) {
        ApiConnectionStatus.READY -> colors.connectedGreen
        ApiConnectionStatus.ACTIVE -> colors.electricCyan
        ApiConnectionStatus.OFFLINE -> colors.warningAmber
        ApiConnectionStatus.ERROR -> colors.errorCoral
    }
    val statusColor by animateColorAsState(targetStatusColor, label = "api_status_color")
    val statusLabel = when (apiStatus) {
        ApiConnectionStatus.READY -> stringResource(R.string.api_status_ready)
        ApiConnectionStatus.ACTIVE -> stringResource(R.string.api_status_active)
        ApiConnectionStatus.OFFLINE -> stringResource(R.string.api_status_offline)
        ApiConnectionStatus.ERROR -> stringResource(R.string.api_status_error)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.hud_brand_title),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 4.sp,
                color = colors.iceCyan
            )
            Text(
                text = stringResource(R.string.hud_brand_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = colors.electricCyan.copy(alpha = 0.85f),
                letterSpacing = 2.sp
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = clockTime,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
                color = colors.iceCyan
            )
            if (clockDate.isNotBlank()) {
                Text(
                    text = clockDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            Surface(
                modifier = Modifier.padding(top = 4.dp),
                shape = RoundedCornerShape(999.dp),
                color = colors.panelGlass,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = statusColor
                    )
                }
            }
        }
    }
}
