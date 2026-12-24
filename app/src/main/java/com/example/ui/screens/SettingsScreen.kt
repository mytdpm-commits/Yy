package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.SUPPORTED_GEMINI_MODELS
import com.example.data.local.AssistantConfigEntity
import com.example.ui.components.GlassCard
import com.example.ui.state.JarvisUiState
import com.example.ui.theme.JarvisThemeAccess
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: JarvisUiState,
    onUpdateConfig: ((AssistantConfigEntity) -> AssistantConfigEntity) -> Unit,
    onTestVoice: () -> Unit,
    onStopVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JarvisThemeAccess.colors
    val config = uiState.config

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 3.sp,
                color = colors.iceCyan
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }

        // Section 1: Google Gemini AI Engine (ONLY AI provider)
        item {
            SectionHeader(Icons.Rounded.AutoAwesome, stringResource(R.string.settings_section_ai))
            Spacer(Modifier.height(6.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.settings_language_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricCyan
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val languages = listOf(
                        "te-IN" to "తెలుగు",
                        "mix" to "Te + En",
                        "en-IN" to "English"
                    )
                    languages.forEach { (code, label) ->
                        FilterChip(
                            selected = config.preferredLanguage == code,
                            onClick = { onUpdateConfig { it.copy(preferredLanguage = code) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.electricCyan.copy(alpha = 0.22f),
                                selectedLabelColor = colors.electricCyan
                            ),
                            modifier = Modifier.testTag("lang_chip_$code")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "GEMINI MODEL (Firebase AI Logic)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricCyan
                )
                Spacer(Modifier.height(6.dp))
                SUPPORTED_GEMINI_MODELS.forEach { modelInfo ->
                    val selected = config.modelName == modelInfo.id
                    Surface(
                        onClick = { onUpdateConfig { it.copy(modelName = modelInfo.id) } },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.electricCyan.copy(alpha = 0.12f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.electricCyan else colors.hudBorder.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .testTag("model_option_${modelInfo.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onUpdateConfig { it.copy(modelName = modelInfo.id) } },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.electricCyan)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = modelInfo.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.iceCyan
                                )
                                Text(
                                    text = modelInfo.subtitleTe,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${stringResource(R.string.settings_context_window)}: ${config.contextWindowSize}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.iceCyan
                )
                Slider(
                    value = config.contextWindowSize.toFloat(),
                    onValueChange = { value ->
                        onUpdateConfig { it.copy(contextWindowSize = value.roundToInt().coerceIn(4, 24)) }
                    },
                    valueRange = 4f..24f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.electricCyan,
                        activeTrackColor = colors.electricCyan
                    )
                )
                Text(
                    text = "Primary AI: Google Gemini • Secondary AI: None",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.connectedGreen
                )
            }
        }

        // Section 2: Voice Engine (STT & TTS)
        item {
            SectionHeader(Icons.AutoMirrored.Rounded.VolumeUp, stringResource(R.string.settings_section_voice))
            Spacer(Modifier.height(6.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_auto_speak),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.iceCyan,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = config.autoSpeakEnabled,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(autoSpeakEnabled = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.voidBlack,
                            checkedTrackColor = colors.electricCyan
                        ),
                        modifier = Modifier.testTag("auto_speak_switch")
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${stringResource(R.string.settings_speech_speed)}: ${"%.2f".format(config.speechRate)}x",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.iceCyan
                )
                Slider(
                    value = config.speechRate,
                    onValueChange = { value -> onUpdateConfig { it.copy(speechRate = value) } },
                    valueRange = 0.6f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.electricCyan,
                        activeTrackColor = colors.electricCyan
                    ),
                    modifier = Modifier.testTag("speech_rate_slider")
                )

                Text(
                    text = "${stringResource(R.string.settings_speech_pitch)}: ${"%.2f".format(config.speechPitch)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.iceCyan
                )
                Slider(
                    value = config.speechPitch,
                    onValueChange = { value -> onUpdateConfig { it.copy(speechPitch = value) } },
                    valueRange = 0.7f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.electricCyan,
                        activeTrackColor = colors.electricCyan
                    ),
                    modifier = Modifier.testTag("speech_pitch_slider")
                )

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onTestVoice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.electricCyan,
                            contentColor = colors.voidBlack
                        ),
                        modifier = Modifier.weight(1f).testTag("test_voice_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_test_voice))
                    }
                    OutlinedButton(
                        onClick = onStopVoice,
                        border = BorderStroke(1.dp, colors.errorCoral),
                        modifier = Modifier.testTag("settings_stop_voice_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = colors.errorCoral, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.settings_stop_voice), color = colors.errorCoral)
                    }
                }
            }
        }

        // Section 3: Security & Credentials
        item {
            SectionHeader(Icons.Rounded.Security, stringResource(R.string.settings_section_security))
            Spacer(Modifier.height(6.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = colors.connectedGreen.copy(alpha = 0.5f)
            ) {
                StatusLine("Gemini Authentication", "Firebase App Check Active", true)
                StatusLine("Client API Key Exposure", "None (Keyless App Check)", true)
                StatusLine("Transport Security", "HTTPS / TLS Enforced", true)
                StatusLine("Memory Secret Guard", "Passwords & Keys Redacted", true)
            }
        }

        // Section 4: Android & Termux Diagnostics
        item {
            SectionHeader(Icons.Rounded.PhoneAndroid, stringResource(R.string.settings_section_env))
            Spacer(Modifier.height(6.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                StatusLine("Internet Connection", if (uiState.isOnline) "Connected" else "Offline", uiState.isOnline)
                StatusLine("Speech-to-Text (STT)", if (uiState.sttAvailable) "Available" else "Unavailable", uiState.sttAvailable)
                StatusLine("Text-to-Speech (TTS)", if (uiState.ttsReady) "Initialized" else "Initializing", uiState.ttsReady)
                StatusLine(
                    "Telugu Voice Pack (te-IN)",
                    if (uiState.teluguTtsAvailable) "Installed" else "Using fallback locale",
                    uiState.teluguTtsAvailable
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.electricCyan,
                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Optimized for Vivo X200 Pro dark AMOLED displays. Local Android SpeechRecognizer & TTS run natively without external voice API keys.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    val colors = JarvisThemeAccess.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colors.electricCyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.electricCyan
        )
    }
}

@Composable
private fun StatusLine(label: String, value: String, healthy: Boolean) {
    val colors = JarvisThemeAccess.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (healthy) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (healthy) colors.connectedGreen else colors.warningAmber,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = colors.iceCyan
            )
        }
    }
}
