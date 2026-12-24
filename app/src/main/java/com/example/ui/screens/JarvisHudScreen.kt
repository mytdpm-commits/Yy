package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ConversationMessageEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.HudHeader
import com.example.ui.components.JarvisCoreVisualizer
import com.example.ui.components.VoiceWaveform
import com.example.ui.state.AssistantVisualState
import com.example.ui.state.JarvisUiState
import com.example.ui.state.PendingMemoryPrompt
import com.example.ui.theme.JarvisThemeAccess

@Composable
fun JarvisHudScreen(
    uiState: JarvisUiState,
    onMicActivate: () -> Unit,
    onStopAll: () -> Unit,
    onSendText: (String) -> Unit,
    onRepeatLast: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onRetryLast: () -> Unit,
    onDismissError: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onApproveMemory: () -> Unit,
    onDismissMemory: () -> Unit,
    onQuickCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val itemCount = uiState.messages.size + if (uiState.streamingReply.isNotEmpty()) 1 else 0
    LaunchedEffect(itemCount, uiState.streamingReply.length) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    val onCoreTap = {
        when (uiState.visualState) {
            AssistantVisualState.LISTENING,
            AssistantVisualState.THINKING,
            AssistantVisualState.SPEAKING -> onStopAll()
            else -> onMicActivate()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp
        val isCompactHeight = maxHeight < 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            HudHeader(
                clockTime = uiState.clockTime,
                clockDate = uiState.clockDate,
                apiStatus = uiState.apiStatus
            )

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CoreStatusSection(
                            uiState = uiState,
                            onCoreTap = onCoreTap,
                            coreSizeDp = 216
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        ConversationPanel(
                            uiState = uiState,
                            listState = listState,
                            onSpeakMessage = onSpeakMessage,
                            onRetryLast = onRetryLast,
                            onDismissError = onDismissError,
                            onRequestMicPermission = onRequestMicPermission,
                            onApproveMemory = onApproveMemory,
                            onDismissMemory = onDismissMemory,
                            onStopAll = onStopAll,
                            onRepeatLast = onRepeatLast,
                            modifier = Modifier.weight(1f)
                        )
                        QuickCommandRow(onQuickCommand = onQuickCommand)
                        ComposerBar(
                            text = inputText,
                            onTextChange = { inputText = it },
                            isListening = uiState.visualState == AssistantVisualState.LISTENING,
                            isThinking = uiState.visualState == AssistantVisualState.THINKING,
                            onMicClick = onMicActivate,
                            onSend = {
                                if (inputText.isNotBlank()) {
                                    onSendText(inputText)
                                    inputText = ""
                                }
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally)
                ) {
                    CoreStatusSection(
                        uiState = uiState,
                        onCoreTap = onCoreTap,
                        coreSizeDp = if (isCompactHeight) 136 else 168
                    )
                    ConversationPanel(
                        uiState = uiState,
                        listState = listState,
                        onSpeakMessage = onSpeakMessage,
                        onRetryLast = onRetryLast,
                        onDismissError = onDismissError,
                        onRequestMicPermission = onRequestMicPermission,
                        onApproveMemory = onApproveMemory,
                        onDismissMemory = onDismissMemory,
                        onStopAll = onStopAll,
                        onRepeatLast = onRepeatLast,
                        modifier = Modifier.weight(1f)
                    )
                    QuickCommandRow(onQuickCommand = onQuickCommand)
                    ComposerBar(
                        text = inputText,
                        onTextChange = { inputText = it },
                        isListening = uiState.visualState == AssistantVisualState.LISTENING,
                        isThinking = uiState.visualState == AssistantVisualState.THINKING,
                        onMicClick = onMicActivate,
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendText(inputText)
                                inputText = ""
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CoreStatusSection(
    uiState: JarvisUiState,
    onCoreTap: () -> Unit,
    coreSizeDp: Int
) {
    val colors = JarvisThemeAccess.colors
    val stateLabel = when (uiState.visualState) {
        AssistantVisualState.IDLE -> stringResource(R.string.state_idle)
        AssistantVisualState.LISTENING -> stringResource(R.string.state_listening)
        AssistantVisualState.THINKING -> stringResource(R.string.state_thinking)
        AssistantVisualState.SPEAKING -> stringResource(R.string.state_speaking)
        AssistantVisualState.ERROR -> stringResource(R.string.state_error)
    }
    val stateSubtitle = when (uiState.visualState) {
        AssistantVisualState.IDLE -> stringResource(R.string.state_idle_te)
        AssistantVisualState.LISTENING -> stringResource(R.string.state_listening_te)
        AssistantVisualState.THINKING -> stringResource(R.string.state_thinking_te)
        AssistantVisualState.SPEAKING -> stringResource(R.string.state_speaking_te)
        AssistantVisualState.ERROR -> stringResource(R.string.state_error_te)
    }
    val stateColor = when (uiState.visualState) {
        AssistantVisualState.IDLE -> colors.arcBlue
        AssistantVisualState.LISTENING -> colors.electricCyan
        AssistantVisualState.THINKING -> colors.listeningSky
        AssistantVisualState.SPEAKING -> colors.speakingTeal
        AssistantVisualState.ERROR -> colors.errorCoral
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        JarvisCoreVisualizer(
            visualState = uiState.visualState,
            rmsLevel = uiState.rmsLevel,
            onCoreTap = onCoreTap,
            coreSize = coreSizeDp.dp
        )

        Spacer(Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = stateColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, stateColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = stateColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Text(
                text = uiState.activeModelUsed,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = if (uiState.liveTranscript.isNotBlank()) uiState.liveTranscript else stateSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = if (uiState.liveTranscript.isNotBlank()) colors.iceCyan else colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2
        )

        Spacer(Modifier.height(6.dp))

        VoiceWaveform(
            visualState = uiState.visualState,
            rmsLevel = uiState.rmsLevel,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun ConversationPanel(
    uiState: JarvisUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSpeakMessage: (String) -> Unit,
    onRetryLast: () -> Unit,
    onDismissError: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onApproveMemory: () -> Unit,
    onDismissMemory: () -> Unit,
    onStopAll: () -> Unit,
    onRepeatLast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JarvisThemeAccess.colors
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
        // Error alert banner in Telugu
        AnimatedVisibility(
            visible = uiState.lastError != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.lastError?.let { errorMsg ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("error_banner"),
                    borderColor = colors.errorCoral,
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    contentPadding = 10.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Error",
                            tint = colors.errorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.iceCyan
                            )
                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uiState.micPermissionDenied) {
                                    TextButton(
                                        onClick = onRequestMicPermission,
                                        modifier = Modifier.testTag("grant_mic_button")
                                    ) {
                                        Text(
                                            stringResource(R.string.hud_grant_permission),
                                            color = colors.electricCyan
                                        )
                                    }
                                }
                                if (uiState.lastPromptForRetry != null) {
                                    TextButton(
                                        onClick = onRetryLast,
                                        modifier = Modifier.testTag("retry_prompt_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = colors.electricCyan
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            stringResource(R.string.hud_retry),
                                            color = colors.electricCyan
                                        )
                                    }
                                }
                                TextButton(onClick = onDismissError) {
                                    Text(
                                        stringResource(R.string.hud_dismiss),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Permission-gated memory prompt
        AnimatedVisibility(visible = uiState.pendingMemoryPrompt != null) {
            uiState.pendingMemoryPrompt?.let { pending ->
                MemoryApprovalCard(
                    prompt = pending,
                    onApprove = onApproveMemory,
                    onDismiss = onDismissMemory
                )
            }
        }

        // Active speaking/thinking controls bar
        AnimatedVisibility(visible = uiState.isSpeaking || uiState.visualState == AssistantVisualState.THINKING) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.visualState == AssistantVisualState.THINKING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.electricCyan
                    )
                    Text(
                        text = stringResource(R.string.state_thinking_te),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.electricCyan
                    )
                }
                OutlinedButton(
                    onClick = onStopAll,
                    border = BorderStroke(1.dp, colors.errorCoral),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("stop_speaking_button")
                ) {
                    Icon(
                        Icons.Rounded.Stop,
                        contentDescription = stringResource(R.string.hud_tts_stop_cd),
                        tint = colors.errorCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.hud_stop_speaking_btn),
                        color = colors.errorCoral,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Live conversation display
        if (uiState.messages.isEmpty() && uiState.streamingReply.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    borderColor = colors.hudBorder
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.electricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.hud_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.iceCyan
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.hud_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("conversation_list"),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = uiState.messages, key = { it.id }) { msg ->
                    MessageBubble(
                        message = msg,
                        onSpeak = { onSpeakMessage(msg.content) },
                        onRepeat = onRepeatLast,
                        isLastModelMessage = msg.role == "model" && msg.id == uiState.messages.lastOrNull { it.role == "model" }?.id
                    )
                }
                if (uiState.streamingReply.isNotEmpty()) {
                    item(key = "streaming_reply") {
                        StreamingBubble(text = uiState.streamingReply)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ConversationMessageEntity,
    onSpeak: () -> Unit,
    onRepeat: () -> Unit,
    isLastModelMessage: Boolean
) {
    val colors = JarvisThemeAccess.colors
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) colors.arcBlue.copy(alpha = 0.25f) else colors.panelGlass,
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    message.isSummary -> colors.speakingTeal.copy(alpha = 0.6f)
                    isUser -> colors.electricCyan.copy(alpha = 0.5f)
                    else -> colors.hudBorder
                }
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = when {
                        message.isSummary -> "MEMORY SUMMARY"
                        isUser -> "SIR"
                        else -> "JARVIS"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = if (isUser) colors.electricCyan else colors.speakingTeal
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.iceCyan
                )
                if (!isUser) {
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = colors.electricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (isLastModelMessage) {
                            IconButton(
                                onClick = onRepeat,
                                modifier = Modifier.testTag("repeat_last_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = stringResource(R.string.hud_tts_repeat_cd),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingBubble(text: String) {
    val colors = JarvisThemeAccess.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
            color = colors.panelGlass,
            border = BorderStroke(1.dp, colors.electricCyan.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = "JARVIS • STREAMING",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = colors.electricCyan
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.iceCyan
                )
            }
        }
    }
}

@Composable
private fun MemoryApprovalCard(
    prompt: PendingMemoryPrompt,
    onApprove: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = JarvisThemeAccess.colors
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .testTag("memory_approval_card"),
        borderColor = colors.electricCyan,
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = null,
                tint = colors.electricCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.hud_memory_prompt_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.iceCyan,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = prompt.content,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(containerColor = colors.electricCyan, contentColor = colors.voidBlack),
                modifier = Modifier.testTag("approve_memory_button")
            ) {
                Text(stringResource(R.string.hud_memory_save))
            }
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, colors.hudBorder)
            ) {
                Text(stringResource(R.string.hud_memory_skip), color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun QuickCommandRow(onQuickCommand: (String) -> Unit) {
    val colors = JarvisThemeAccess.colors
    val commands = listOf(
        stringResource(R.string.cmd_hi),
        stringResource(R.string.cmd_listen),
        stringResource(R.string.cmd_repeat),
        stringResource(R.string.cmd_help),
        stringResource(R.string.cmd_stop)
    )
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(commands) { cmd ->
            Surface(
                onClick = { onQuickCommand(cmd) },
                shape = RoundedCornerShape(999.dp),
                color = colors.panelGlass,
                border = BorderStroke(1.dp, colors.hudBorder),
                modifier = Modifier.testTag("quick_cmd_chip")
            ) {
                Text(
                    text = cmd,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.iceCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ComposerBar(
    text: String,
    onTextChange: (String) -> Unit,
    isListening: Boolean,
    isThinking: Boolean,
    onMicClick: () -> Unit,
    onSend: () -> Unit
) {
    val colors = JarvisThemeAccess.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .weight(1f)
                .testTag("chat_input_field"),
            placeholder = {
                Text(
                    text = stringResource(R.string.hud_input_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.electricCyan,
                unfocusedBorderColor = colors.hudBorder,
                focusedContainerColor = colors.panelGlass,
                unfocusedContainerColor = colors.panelGlass,
                focusedTextColor = colors.iceCyan,
                unfocusedTextColor = colors.iceCyan,
                cursorColor = colors.electricCyan
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() })
        )

        FilledIconButton(
            onClick = onMicClick,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (isListening) colors.electricCyan else colors.panelElevated,
                contentColor = if (isListening) colors.voidBlack else colors.electricCyan
            ),
            modifier = Modifier.size(48.dp).testTag("mic_activate_button")
        ) {
            Icon(
                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isListening) stringResource(R.string.hud_mic_stop_cd) else stringResource(R.string.hud_mic_cd)
            )
        }

        FilledIconButton(
            onClick = onSend,
            enabled = text.isNotBlank() && !isThinking,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = colors.electricCyan,
                contentColor = colors.voidBlack,
                disabledContainerColor = colors.panelElevated,
                disabledContentColor = colors.textMuted
            ),
            modifier = Modifier.size(48.dp).testTag("send_message_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.hud_send_cd)
            )
        }
    }
}
