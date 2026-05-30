package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.ui.theme.CustomThemeColors
import com.example.ui.theme.SomnumTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveChatLayout(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val companion by viewModel.activeCompanion.collectAsState()
    val messages by viewModel.activeMessages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()

    var messageInput by remember { mutableStateOf("") }
    var inChatSettingsOpen by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Auto-scroll to bottom of chat when new message spawns
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    if (companion == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Chat Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface2)
                .drawBehind {
                    // Underline gradient
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, colors.accent2, Color.Transparent)
                        ),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.ArrowBack,
                    contentDescription = "Return back to chats list",
                    tint = colors.ink3
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(colors.surface, shape = CircleShape)
                    .border(width = 1.dp, color = colors.border, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(companion?.emoji ?: "🔮", fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = companion?.name ?: "Nova",
                    style = SomnumTheme.getTextStyle(fontName, 15, isBold = true),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = companion?.personality ?: "Keeper of the Vaelithar Lexicon",
                    style = SomnumTheme.getTextStyle(fontName, 11).copy(fontStyle = FontStyle.Italic),
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = { inChatSettingsOpen = true }) {
                Text("⋯", fontSize = 22.sp, color = colors.ink3)
            }
        }

        // Dialog message lists scroll area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(messages) { msg ->
                ChatMessageBubble(
                    msg = msg,
                    viewModel = viewModel,
                    colors = colors,
                    fontName = fontName,
                    isNova = companion?.id == "nova"
                )
            }

            if (isThinking) {
                item {
                    ThinkingIndicatorBubble(colors = colors, fontName = fontName)
                }
            }
        }

        // Input text row
        Surface(
            color = colors.surface2,
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = { Text("Write a message…", color = colors.muted) },
                        maxLines = 5,
                        textStyle = SomnumTheme.getTextStyle(fontName, 15),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.ink,
                            unfocusedTextColor = colors.ink,
                            focusedBorderColor = colors.accent2,
                            unfocusedBorderColor = colors.border,
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                viewModel.sendMessage(messageInput)
                                messageInput = ""
                                keyboardController?.hide()
                            }
                        },
                        enabled = messageInput.isNotBlank() && !isThinking,
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                colors.accent.copy(alpha = if (messageInput.isNotBlank()) 0.2f else 0.05f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(width = 1.dp, color = colors.borderMd, shape = RoundedCornerShape(12.dp))
                    ) {
                        Text(companion?.emoji ?: "⟁", fontSize = 20.sp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Enter to send, Shift+Enter for new line",
                        style = SomnumTheme.getTextStyle(fontName, 9),
                        color = colors.muted
                    )
                    Text(
                        text = settings.tone.uppercase(),
                        style = SomnumTheme.getTextStyle(fontName, 9, isBold = true),
                        color = colors.accent2,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }

    if (inChatSettingsOpen) {
        ActiveChatConfigSheet(
            viewModel = viewModel,
            colors = colors,
            fontName = fontName,
            companionName = companion?.name ?: "Nova",
            isNova = companion?.id == "nova",
            onDismiss = { inChatSettingsOpen = false }
        )
    }
}

@Composable
fun ChatMessageBubble(
    msg: ChatMessage,
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    isNova: Boolean
) {
    val isUser = msg.role == "user"
    val currentlySpeaking by viewModel.currentlySpeakingMsgId.collectAsState()
    val speakRate by viewModel.playbackSpeed.collectAsState()
    val isSpeaking = currentlySpeaking == msg.id
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .background(
                    color = if (isUser) colors.surface2 else colors.surface,
                    shape = if (isUser) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp) else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) colors.border else colors.borderMd,
                    shape = if (isUser) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp) else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
                )
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = msg.content,
                    style = SomnumTheme.getTextStyle(fontName, 15),
                    color = if (isUser) colors.ink2 else colors.ink,
                    lineHeight = 22.sp
                )

                // Optional Vaelithar translation block
                if (msg.translation != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.accent.copy(alpha = 0.08f), shape = RoundedCornerShape(8.dp))
                            .border(width = 1.dp, color = colors.border, shape = RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "✦ Vaelithar",
                                style = SomnumTheme.getTextStyle(fontName, 8, isBold = true),
                                color = colors.accent2,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = msg.translation,
                                style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
                                color = colors.accent2,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Message control actions
        Row(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .alpha(0.8f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isUser) {
                // Speech TTS trigger
                IconButton(
                    onClick = { viewModel.speak(msg.id, msg.content, speakRate) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Text(
                        if (isSpeaking) "⏸" else "🔊",
                        fontSize = 11.sp,
                        color = if (isSpeaking) colors.accent2 else colors.muted
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Rate triggers
                IconButton(
                    onClick = { viewModel.toggleLikeMessage(msg) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Text("👍", fontSize = 11.sp, color = if (msg.isLiked) colors.gold else colors.muted)
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = { viewModel.toggleDislikeMessage(msg) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Text("👎", fontSize = 11.sp, color = if (msg.isDisliked) Color(0xFFFF5555) else colors.muted)
                }
                
                Spacer(modifier = Modifier.width(4.dp))
            }

            IconButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Lexicon", msg.content))
                },
                modifier = Modifier.size(28.dp)
            ) {
                Text("📋", fontSize = 11.sp, color = colors.muted)
            }
        }
    }
}

@Composable
fun ThinkingIndicatorBubble(colors: CustomThemeColors, fontName: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "The lexicon stirs",
            style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
            color = colors.muted
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val infiniteTransition = rememberInfiniteTransition(label = "think_dots")
            val offsets = listOf(0, 150, 300)
            offsets.forEach { delayMs ->
                val alpha by infiniteTransition.animateFloat(
                    initialValue = 0.2f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 600, delayMillis = delayMs),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "dot_pulse"
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(colors.accent2.copy(alpha = alpha), shape = CircleShape)
                )
            }
        }
    }
}

@Composable
fun ActiveChatConfigSheet(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    companionName: String,
    isNova: Boolean,
    onDismiss: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.5.dp, colors.borderMd),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Config: $companionName",
                        style = SomnumTheme.getTextStyle(fontName, 16, isBold = true),
                        color = colors.accent2
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Text("✕", fontSize = 14.sp, color = colors.muted)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tone selection Row
                Text(
                    text = "Tone",
                    style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                    color = colors.accent2,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tonePresets = listOf("standard" to "Standard", "high" to "High", "intimate" to "Intimate")
                    tonePresets.forEach { (tn, name) ->
                        val isSelected = settings.tone == tn
                        Button(
                            onClick = { viewModel.setTone(tn) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) colors.accent.copy(alpha = 0.2f) else colors.surface2,
                                contentColor = if (isSelected) colors.accent2 else colors.ink3
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) colors.accent2 else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(name, style = SomnumTheme.getTextStyle(fontName, 10))
                        }
                    }
                }

                if (isNova) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // ALWAYS TRANSLATE TOGGLE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Always Translate",
                                style = SomnumTheme.getTextStyle(fontName, 13, isBold = true),
                                color = colors.ink2
                            )
                            Text(
                                "Add Vaelithar below each response",
                                style = SomnumTheme.getTextStyle(fontName, 10).copy(fontStyle = FontStyle.Italic),
                                color = colors.muted
                            )
                        }
                        Switch(
                            checked = settings.alwaysTranslate,
                            onCheckedChange = { viewModel.toggleAlwaysTranslate() },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accent2, checkedTrackColor = colors.accent)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // GRAMMAR CHECK TOGGLE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Grammar Check",
                                style = SomnumTheme.getTextStyle(fontName, 13, isBold = true),
                                color = colors.ink2
                            )
                            Text(
                                "Auto-critique written Vaelithar inputs",
                                style = SomnumTheme.getTextStyle(fontName, 10).copy(fontStyle = FontStyle.Italic),
                                color = colors.muted
                            )
                        }
                        Switch(
                            checked = settings.grammarCheck,
                            onCheckedChange = { viewModel.toggleGrammarCheck() },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accent2, checkedTrackColor = colors.accent)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // SPELL MODE TOGGLE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Spell Mode",
                                style = SomnumTheme.getTextStyle(fontName, 13, isBold = true),
                                color = colors.ink2
                            )
                            Text(
                                "Format responses as mystical incantations",
                                style = SomnumTheme.getTextStyle(fontName, 10).copy(fontStyle = FontStyle.Italic),
                                color = colors.muted
                            )
                        }
                        Switch(
                            checked = settings.spellMode,
                            onCheckedChange = { viewModel.toggleSpellMode() },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accent2, checkedTrackColor = colors.accent)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.border)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Clear Conversation Option
                OutlinedButton(
                    onClick = {
                        viewModel.clearActiveChat()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0x33FF5555)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5555)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "↺ Clear Conversation",
                        style = SomnumTheme.getTextStyle(fontName, 11, isBold = true),
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}
