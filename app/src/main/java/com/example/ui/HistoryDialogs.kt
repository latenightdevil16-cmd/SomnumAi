package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ChatSession
import com.example.ui.theme.CustomThemeColors
import com.example.ui.theme.SomnumTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HistoryLogsDialog(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    onDismiss: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()
    val companions by viewModel.companions.collectAsState()

    var filterType by remember { mutableStateOf("all") } // "all", "nova", "aria"
    var renameTargetSessionId by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val filteredSessions = remember(sessions, filterType) {
        sessions.filter { sess ->
            when (filterType) {
                "nova" -> sess.companionId == "nova"
                "aria" -> sess.companionId == "aria"
                else -> true
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.5.dp, colors.borderMd),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chat History",
                        style = SomnumTheme.getTextStyle(fontName, 18, isBold = true),
                        color = colors.accent2
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Text("✕", fontSize = 14.sp, color = colors.muted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Filter Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filterOptions = listOf("all" to "All", "nova" to "🔮 Nova", "aria" to "🪽 Aria")
                    filterOptions.forEach { (type, label) ->
                        val isSelected = filterType == type
                        Button(
                            onClick = { filterType = type },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) colors.accent.copy(alpha = 0.2f) else colors.surface2,
                                contentColor = if (isSelected) colors.accent2 else colors.ink3
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) colors.accent2 else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Text(label, style = SomnumTheme.getTextStyle(fontName, 11), maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (filteredSessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📜", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No conversations yet.\nYour exchanges will be remembered here.",
                                style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredSessions) { session ->
                            val comp = companions.find { it.id == session.companionId }
                            val emoji = comp?.emoji ?: "🔮"

                            Card(
                                colors = CardDefaults.cardColors(containerColor = colors.surface2),
                                border = BorderStroke(1.dp, if (session.isPinned) colors.accent2 else colors.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(emoji, fontSize = 22.sp, modifier = Modifier.padding(6.dp))

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                viewModel.selectSession(session)
                                                onDismiss()
                                            }
                                    ) {
                                        Text(
                                            text = session.title,
                                            style = SomnumTheme.getTextStyle(fontName, 14, isBold = true),
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (session.companionId == "nova") "Nova" else "Aria",
                                            style = SomnumTheme.getTextStyle(fontName, 11).copy(fontStyle = FontStyle.Italic),
                                            color = colors.muted,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }

                                    // Action buttons for history list item
                                    IconButton(
                                        onClick = { viewModel.togglePinSession(session.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Text(if (session.isPinned) "📌" else "📍", fontSize = 12.sp, color = colors.accent2)
                                    }

                                    IconButton(
                                        onClick = {
                                            renameTargetSessionId = session.id
                                            renameInput = session.title
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Text("✏️", fontSize = 12.sp, color = colors.muted)
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteSession(session.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Text("🗑", fontSize = 12.sp, color = colors.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Rename Session popups
    if (renameTargetSessionId != null) {
        AlertDialog(
            onDismissRequest = { renameTargetSessionId = null },
            title = { Text("Rename conversation", style = SomnumTheme.getTextStyle(fontName, 16, isBold = true), color = colors.ink) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                        focusedBorderColor = colors.accent2,
                        unfocusedBorderColor = colors.border
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sid = renameTargetSessionId
                        if (sid != null && renameInput.isNotBlank()) {
                            viewModel.renameSession(sid, renameInput)
                        }
                        renameTargetSessionId = null
                    }
                ) {
                    Text("Save", color = colors.accent2)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetSessionId = null }) {
                    Text("Cancel", color = colors.muted)
                }
            },
            containerColor = colors.surface
        )
    }
}

// ── CUSTOM AUDIOPLAYBACK CONTROLLER FLOATING HEADER DOCK ──
@Composable
fun PlaybackFloatingBar(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String
) {
    val currentlySpeaking by viewModel.currentlySpeakingMsgId.collectAsState()
    val playProgress by viewModel.playbackProgress.collectAsState()
    val playTime by viewModel.playbackTime.collectAsState()
    val playSpeed by viewModel.playbackSpeed.collectAsState()
    val isSpeedOpen by viewModel.speedPanelOpen.collectAsState()
    val activeCompanion by viewModel.activeCompanion.collectAsState()

    var isPaused by remember { mutableStateOf(false) }

    // Run active time progression simulation inside the Composable when speech is executing
    LaunchedEffect(currentlySpeaking, isPaused) {
        if (currentlySpeaking != null && !isPaused) {
            var counter = 0f
            while (currentlySpeaking != null && !isPaused && counter < 1f) {
                delay(200)
                counter += 0.015f * playSpeed
                viewModel.playbackProgress.value = counter.coerceAtMost(1f)
                val totalSeconds = (counter * 30).toInt()
                val m = totalSeconds / 60
                val s = (totalSeconds % 60).toString().padStart(2, '0')
                viewModel.playbackTime.value = "$m:$s"
            }
            if (counter >= 1f) {
                viewModel.stopSpeaking()
            }
        }
    }

    val speakerEmoji = if (isPaused) "🔇" else "🔊"
    val companionEmoji = activeCompanion?.emoji ?: "🔮"
    val companionName = activeCompanion?.name ?: "Nova"

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface2),
        border = BorderStroke(1.2.dp, colors.borderMd),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .testTag("audio_playback_floating_bar")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Char icon
                Text(companionEmoji, fontSize = 24.sp, modifier = Modifier.padding(horizontal = 4.dp))

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Now Speaking: $companionName",
                        style = SomnumTheme.getTextStyle(fontName, 12, isBold = true),
                        color = colors.ink
                    )

                    // Audio progress bar track
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { playProgress },
                            color = colors.accent2,
                            trackColor = colors.border,
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = playTime,
                            style = SomnumTheme.getTextStyle("plain", 10),
                            color = colors.muted
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Speed factor modifier btn
                Button(
                    onClick = { viewModel.speedPanelOpen.value = !isSpeedOpen },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("${playSpeed}X", style = SomnumTheme.getTextStyle("plain", 9, isBold = true), color = colors.accent2)
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Play/Pause modifier triggers
                IconButton(
                    onClick = {
                        isPaused = !isPaused
                        if (isPaused) viewModel.stopSpeaking()
                        else viewModel.speak(currentlySpeaking ?: 0L, "Continuing speech stream...")
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Text(if (isPaused) "▶" else "⏸", fontSize = 14.sp, color = colors.accent2)
                }

                // Stop speak
                IconButton(
                    onClick = { viewModel.stopSpeaking() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Text("✕", fontSize = 14.sp, color = Color(0xFFFF5555))
                }
            }

            AnimatedVisibility(visible = isSpeedOpen) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Playback Speed",
                            style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                            color = colors.muted,
                            letterSpacing = 1.sp
                        )
                        Text(
                            "${playSpeed}X",
                            style = SomnumTheme.getTextStyle("plain", 11, isBold = true),
                            color = colors.accent2
                        )
                    }

                    Slider(
                        value = playSpeed,
                        onValueChange = { viewModel.setPlaybackSpeed(it) },
                        valueRange = 0.5f..2.5f,
                        steps = 4,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent2,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
