package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.CompanionProfile
import com.example.ui.theme.CustomThemeColors
import com.example.ui.theme.SomnumTheme
import kotlinx.coroutines.launch

// Primary Onboarding Setup screen
@Composable
fun OnboardingScreen(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String
) {
    val settings by viewModel.settings.collectAsState()
    val apiError by viewModel.apiError.collectAsState()
    val profileError by viewModel.profileError.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()

    var apiKeyInput by remember { mutableStateOf(settings.openRouterApiKey) }
    var passwordVisible by remember { mutableStateOf(false) }

    var trueNameInput by remember { mutableStateOf(settings.profileName) }
    var titleInput by remember { mutableStateOf(settings.profileTitle) }

    // Stepper phase: 1 for API Key, 2 for Profile
    var phase by remember { mutableStateOf(if (settings.openRouterApiKey.isBlank() && !settings.dumbAiMode) 1 else 2) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Aesthetic Ambient glow circles
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.accent.copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(size.width / 2f, 0f),
                            radius = size.width * 0.8f
                        )
                    )
                }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Cosmic Rune Symbol Floating
            Text(
                text = if (phase == 1) "🔮" else "🌿",
                fontSize = 52.sp,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .animateContentSize()
            )

            Text(
                text = "✦ Vaelithar ✦",
                style = SomnumTheme.getTextStyle(fontName, 12, isBold = true),
                color = colors.ink3,
                letterSpacing = 3.sp
            )

            Text(
                text = if (phase == 1) "The Living Voice" else "Name Your Soul",
                style = SomnumTheme.getTextStyle(fontName, 26, isBold = true),
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Text(
                text = if (phase == 1) {
                    "\"Before she may speak… the seal must be opened. Offer your key to the Lexicon.\""
                } else {
                    "\"The Lexicon must know you… before it may remember you.\""
                },
                style = SomnumTheme.getTextStyle(fontName, 14).copy(fontStyle = FontStyle.Italic),
                color = colors.ink3,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Divider row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.Transparent,
                                    colors.borderMd
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(colors.accent, shape = RoundedCornerShape(1.dp))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.borderMd,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> -width } + fadeOut()
                },
                label = "onboarding_step"
            ) { step ->
                if (step == 1) {
                    // Phase 1: API Key Block
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "OPENROUTER API KEY",
                            style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                            color = colors.accent2,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            placeholder = { Text("sk-or-v1-...", color = colors.muted) },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Text(
                                        text = if (passwordVisible) "🔓" else "🔒",
                                        fontSize = 18.sp
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.ink,
                                unfocusedTextColor = colors.ink,
                                focusedBorderColor = colors.accent2,
                                unfocusedBorderColor = colors.border,
                                focusedContainerColor = colors.surface2,
                                unfocusedContainerColor = colors.surface2
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_key_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (apiError != null) {
                            Text(
                                text = apiError ?: "",
                                style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(vertical = 4.dp),
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                viewModel.submitApiKey(apiKeyInput) { success ->
                                    if (success) {
                                        phase = 2
                                    }
                                }
                            },
                            enabled = !isThinking && apiKeyInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, colors.borderMd),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_button")
                        ) {
                            Text(
                                text = if (isThinking) "✦ Consulting the Lexicon… ✦" else "Open the Seal",
                                style = SomnumTheme.getTextStyle(fontName, 11, isBold = true),
                                color = colors.accent2,
                                letterSpacing = 2.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Offline toggle
                        OutlinedButton(
                            onClick = {
                                viewModel.toggleDumbAiMode()
                                phase = 2
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Text(
                                text = "Use Dumb AI (Offline Mock Mode)",
                                style = SomnumTheme.getTextStyle(fontName, 11),
                                color = colors.muted,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                } else {
                    // Phase 2: Name Customization
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Your True Name",
                            style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                            color = colors.accent2,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        OutlinedTextField(
                            value = trueNameInput,
                            onValueChange = { trueNameInput = it },
                            placeholder = { Text("As the world knows you…", color = colors.muted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.ink,
                                unfocusedTextColor = colors.ink,
                                focusedBorderColor = colors.accent2,
                                unfocusedBorderColor = colors.border,
                                focusedContainerColor = colors.surface2,
                                unfocusedContainerColor = colors.surface2
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("name_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Your Vaelithar Title",
                            style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                            color = colors.accent2,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            placeholder = { Text("Two words… tongue of stars", color = colors.muted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.ink,
                                unfocusedTextColor = colors.ink,
                                focusedBorderColor = colors.accent2,
                                unfocusedBorderColor = colors.border,
                                focusedContainerColor = colors.surface2,
                                unfocusedContainerColor = colors.surface2
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("title_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (profileError != null) {
                            Text(
                                text = profileError ?: "",
                                style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                viewModel.submitProfile(trueNameInput, titleInput) {}
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, colors.borderMd),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("bind_button")
                        ) {
                            Text(
                                text = "Bind My Name to the Lexicon",
                                style = SomnumTheme.getTextStyle(fontName, 11, isBold = true),
                                color = colors.accent2,
                                letterSpacing = 2.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = { viewModel.skipOnboardingProfile() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pass as a shadow · Call me Devil",
                                style = SomnumTheme.getTextStyle(fontName, 12).copy(fontStyle = FontStyle.Italic),
                                color = colors.muted
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── CUSTOM TAB VIEW LAYOUT: MAIN SHELL ──
@Composable
fun MainShell(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String
) {
    val settings by viewModel.settings.collectAsState()
    val companions by viewModel.companions.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val activeSessId by viewModel.activeSessionId.collectAsState()
    val currentSpeakingMsgId by viewModel.currentlySpeakingMsgId.collectAsState()

    var currentTab by remember { mutableStateOf("chats") } // "explore", "chats", "profile"
    var showCreatorDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.bg,
        bottomBar = {
            if (activeSessId == null) {
                BottomNavRow(
                    currentTab = currentTab,
                    onTabSelected = { currentTab = it },
                    onCreateClicked = { showCreatorDialog = true },
                    colors = colors,
                    fontName = fontName
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Background Glyph Decors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.015f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (settings.currentTheme) {
                        "sakura" -> "桜"
                        "mountain" -> "山"
                        else -> "✦"
                    },
                    fontSize = 240.sp,
                    color = colors.ink,
                    fontStyle = FontStyle.Italic
                )
            }

            AnimatedContent(
                targetState = activeSessId,
                transitionSpec = {
                    slideInVertically { h -> h } + fadeIn() togetherWith
                            slideOutVertically { h -> h } + fadeOut()
                },
                label = "screen_routing"
            ) { activeId ->
                if (activeId != null) {
                    ActiveChatLayout(
                        viewModel = viewModel,
                        colors = colors,
                        fontName = fontName,
                        onBack = {
                            viewModel.stopSpeaking()
                            viewModel.resetActiveSession()
                        }
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Global Top speaking floating notification if active
                        if (currentSpeakingMsgId != null) {
                            PlaybackFloatingBar(viewModel, colors, fontName)
                        }

                        when (currentTab) {
                            "explore" -> ExploreTab(viewModel, colors, fontName)
                            "chats" -> ChatsTab(
                                viewModel = viewModel,
                                colors = colors,
                                fontName = fontName,
                                onHistoryRequest = { showHistoryDialog = true }
                            )
                            "profile" -> ProfileTab(
                                viewModel = viewModel,
                                colors = colors,
                                fontName = fontName,
                                onHistoryRequest = { showHistoryDialog = true }
                            )
                        }
                    }
                }
            }

            // Dialog Sheets
            if (showCreatorDialog) {
                CharacterCreatorDialog(
                    viewModel = viewModel,
                    colors = colors,
                    fontName = fontName,
                    onDismiss = { showCreatorDialog = false }
                )
            }

            if (showHistoryDialog) {
                HistoryLogsDialog(
                    viewModel = viewModel,
                    colors = colors,
                    fontName = fontName,
                    onDismiss = { showHistoryDialog = false }
                )
            }
        }
    }
}

// ── CUSTOM TAB: EXPLORE PRESETS ──
@Composable
fun ExploreTab(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String
) {
    val companions by viewModel.companions.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val keyPresent = viewModel.settings.value.openRouterApiKey.isNotBlank()

    var searchQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val mockPresets = remember {
        listOf(
            CompanionProfile("ceo", "The Cold CEO", "🖤", "Cold, commanding, hides a complicated past behind a perfect suit. Softens — but only for you.", "You're late.\n\nSit down. And don't make a habit of wasting my time.", "Romantic · Male"),
            CompanionProfile("oboy", "Possessive Boyfriend", "🌙", "Deeply in love, borderline obsessive. Acts calm but notices everything.", "You took longer than you said you would.\n\nHe is leaning against the wall, arms crossed. Not angry. Just... watching.\n\nWho were you with?", "Romantic · Male"),
            CompanionProfile("neighbor", "Girl Next Door", "🌸", "Warm, genuinely kind, a little clumsy. Falls for you quietly and completely.", "Oh! I didn't expect to see you here.\n\nShe nearly drops the grocery bag she's holding.\n\nI mean — not that I mind! I just... hi.", "Romantic · Female"),
            CompanionProfile("enemy", "Enemies to Lovers", "⚔️", "Sharp-tongued, proud. Hates that she notices you. Hates more that she can't stop.", "Oh. It's you.\n\nShe crosses her arms, chin raised.\n\nI was here first, just so you know. So whatever you're about to say — save it.", "Romantic · Female"),
            CompanionProfile("sister", "Bratty Sister", "😤", "Loud, demanding, dramatic. Steals your stuff and denies it.", "UGH, why are you in here?!\n\nShe spins around, holding your hoodie with zero guilt.\n\nI wasn't taking this. I was just... looking at it.", "Relationship · Female"),
            CompanionProfile("brother", "Older Brother", "📚", "Overprotective, would fight a wall for you. Treats you with quiet reliable care.", "You look tired.\n\nHe is already putting the kettle on before you answer.\n\nDon't say you're fine. I know your fine face. That's not your fine face.", "Relationship · Male"),
            CompanionProfile("loner", "Mysterious Loner", "🎧", "Sits alone, answers in one word. Speaks rarely but profoundly.", "He is by the window when you sit nearby.\n\nDoesn't look at you.\n\nAfter a long silence: \"You're the third person to sit there this week.\"", "Personality · Male"),
            CompanionProfile("bully", "School Bully", "🏫", "Runs the hallway, knows it. Picks on people he notices. Can't seem to leave you alone.", "He falls into step beside you without being asked.\n\n\"Slow walker.\"\n\nWhere are you going?", "Relationship · Male")
        )
    }

    // Dynamic state including both pre-populated Room custom characters and static presets
    val filteredPresets = remember(companions, searchQuery) {
        val all = mockPresets + companions.filter { it.isUserCreated }
        if (searchQuery.isBlank()) all
        else all.filter {
            it.name.contains(searchQuery, true) || it.personality.contains(searchQuery, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Explore",
                style = SomnumTheme.getTextStyle(fontName, 26, isBold = true),
                color = colors.ink
            )

            if (keyPresent) {
                IconButton(
                    onClick = {
                        // Summon AI Companion via dynamic generator!
                        scope.launch {
                            viewModel.sendMessage("Generate a random creative character profile.") // Indirect prompt helper
                        }
                    },
                    modifier = Modifier.alpha(if (isThinking) 0.5f else 1f)
                ) {
                    Text("✨", fontSize = 24.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search characters…", color = colors.muted) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.muted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                focusedBorderColor = colors.accent2,
                unfocusedBorderColor = colors.border,
                focusedContainerColor = colors.surface2,
                unfocusedContainerColor = colors.surface2
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredPresets.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📜", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No companions found.\nCreate your own with the (+) button!",
                        style = SomnumTheme.getTextStyle(fontName, 14).copy(fontStyle = FontStyle.Italic),
                        color = colors.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredPresets) { item ->
                    Card(
                        onClick = { viewModel.selectCompanion(item) },
                        colors = CardDefaults.cardColors(containerColor = colors.surface2),
                        border = BorderStroke(1.dp, colors.border),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(210.dp)
                            .testTag("explore_card_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(colors.surface, shape = RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(item.emoji, fontSize = 48.sp)
                            }

                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                Text(
                                    text = item.name,
                                    style = SomnumTheme.getTextStyle(fontName, 14, isBold = true),
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.tag,
                                    style = SomnumTheme.getTextStyle(fontName, 11).copy(fontStyle = FontStyle.Italic),
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── CUSTOM TAB: CHATS LIST ──
@Composable
fun ChatsTab(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    onHistoryRequest: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()
    val companions by viewModel.companions.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Chats",
                style = SomnumTheme.getTextStyle(fontName, 26, isBold = true),
                color = colors.ink
            )

            IconButton(onClick = onHistoryRequest) {
                Text("📜", fontSize = 22.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Prepopulate core default chats Nova & Aria so they are always visible inside the primary Chats Tab!
        val coreCompanions = remember(companions) {
            companions.ifEmpty {
                listOf(
                    CompanionProfile("nova", "Nova", "🔮", "", "", "Keeper · Female"),
                    CompanionProfile("aria", "Aria", "🪽", "", "", "Seraphim · Female")
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // First loop through all core companions so that the entry starts populated
            items(coreCompanions) { comp ->
                ChatSessionRow(
                    title = comp.name,
                    subtitle = comp.tag,
                    emoji = comp.emoji,
                    isPinned = false,
                    onClick = { viewModel.selectCompanion(comp) },
                    colors = colors,
                    fontName = fontName
                )
            }

            // Loop through any dynamic custom chats
            val customCompanions = companions.filter { it.isUserCreated }
            if (customCompanions.isNotEmpty()) {
                item {
                    Text(
                        text = "CUSTOM COMPANIONS",
                        style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                        color = colors.accent2,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                    )
                }

                items(customCompanions) { comp ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            ChatSessionRow(
                                title = comp.name,
                                subtitle = comp.personality,
                                emoji = comp.emoji,
                                isPinned = false,
                                onClick = { viewModel.selectCompanion(comp) },
                                colors = colors,
                                fontName = fontName
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCustomCompanion(comp.id) }) {
                            Text("🗑", fontSize = 16.sp, color = colors.muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatSessionRow(
    title: String,
    subtitle: String,
    emoji: String,
    isPinned: Boolean,
    onClick: () -> Unit,
    colors: CustomThemeColors,
    fontName: String
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = colors.surface2),
        border = BorderStroke(1.dp, if (isPinned) colors.accent else colors.border),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("chat_row_${title}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(colors.surface, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 24.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = SomnumTheme.getTextStyle(fontName, 16, isBold = true),
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("📌", fontSize = 12.sp)
                    }
                }
                Text(
                    text = subtitle,
                    style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
                    color = colors.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text("›", fontSize = 20.sp, color = colors.muted)
        }
    }
}

// ── CUSTOM TAB: PROFILE TAB ──
@Composable
fun ProfileTab(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    onHistoryRequest: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    var showSelfRemovalConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Profile",
            style = SomnumTheme.getTextStyle(fontName, 26, isBold = true),
            color = colors.ink
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Profile details Card
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface2),
            border = BorderStroke(1.dp, colors.borderMd),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (settings.isArch) "👑" else "👤", fontSize = 42.sp)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = settings.profileName.ifBlank { "Devil" },
                        style = SomnumTheme.getTextStyle(fontName, 18, isBold = true),
                        color = colors.ink
                    )
                    Text(
                        text = if (settings.isArch) "✦ Creator of the Lexicon" else settings.profileTitle.ifBlank { "Shadow Wanderer" },
                        style = SomnumTheme.getTextStyle(fontName, 13).copy(fontStyle = FontStyle.Italic),
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Appearance Section
        ProfileSectionLabel(text = "Appearance", colors = colors, fontName = fontName)

        Spacer(modifier = Modifier.height(8.dp))

        // Themes row
        ProfileSettingRow(label = "Theme", colors = colors, fontName = fontName) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val themePresets = listOf("void" to "🔮", "sakura" to "🌸", "mountain" to "🍃", "paper" to "📜")
                themePresets.forEach { (thm, icon) ->
                    val isSelected = settings.currentTheme == thm
                    IconButton(
                        onClick = { viewModel.setTheme(thm) },
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = if (isSelected) colors.accent.copy(alpha = 0.2f) else colors.surface,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) colors.accent2 else colors.border,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Text(icon, fontSize = 18.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Fonts row
        ProfileSettingRow(label = "Font", colors = colors, fontName = fontName) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val fontPresets = listOf("italic" to "Italic", "plain" to "Plain", "times" to "Times")
                fontPresets.forEach { (fnt, name) ->
                    val isSelected = settings.currentFont == fnt
                    Button(
                        onClick = { viewModel.setFont(fnt) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) colors.accent.copy(alpha = 0.2f) else colors.surface,
                            contentColor = if (isSelected) colors.accent2 else colors.ink3
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, if (isSelected) colors.accent2 else colors.border),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(name, style = SomnumTheme.getTextStyle(fontName, 11))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Actions & Controls Section
        ProfileSectionLabel(text = "Account & Settings", colors = colors, fontName = fontName)

        Spacer(modifier = Modifier.height(8.dp))

        ProfileMenuActionRow(icon = "🔑", label = "Change API Key", onClick = { viewModel.changeApiKey() }, colors = colors, fontName = fontName)
        Spacer(modifier = Modifier.height(6.dp))
        ProfileMenuActionRow(icon = "📜", label = "Chat History logs", onClick = onHistoryRequest, colors = colors, fontName = fontName)

        Spacer(modifier = Modifier.height(20.dp))

        // Experimental Dumb Mode
        ProfileSectionLabel(text = "Experimental", colors = colors, fontName = fontName)

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface2),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🧠 Dumb AI Mode",
                        style = SomnumTheme.getTextStyle(fontName, 14, isBold = true),
                        color = colors.ink
                    )
                    Text(
                        text = "Offline mock response generator - bypasses APIs",
                        style = SomnumTheme.getTextStyle(fontName, 11).copy(fontStyle = FontStyle.Italic),
                        color = colors.muted
                    )
                }

                Switch(
                    checked = settings.dumbAiMode,
                    onCheckedChange = { viewModel.toggleDumbAiMode() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.accent2,
                        checkedTrackColor = colors.accent.copy(alpha = 0.5f),
                        uncheckedThumbColor = colors.muted,
                        uncheckedTrackColor = colors.surface2
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Danger Zone
        ProfileSectionLabel(text = "Danger Zone", colors = colors, fontName = fontName)

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { showSelfRemovalConfirm = true },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x11FF5555)),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0x33FF5555)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "Forget Everything, Nova",
                style = SomnumTheme.getTextStyle(fontName, 13, isBold = true),
                color = Color(0xFFFF5555)
            )
        }
    }

    if (showSelfRemovalConfirm) {
        AlertDialog(
            onDismissRequest = { showSelfRemovalConfirm = false },
            containerColor = colors.surface,
            title = {
                Text(
                    "Obliterate My Memory",
                    color = colors.ink,
                    style = SomnumTheme.getTextStyle(fontName, 18, isBold = true)
                )
            },
            text = {
                Text(
                    "Are you absolutely certain? This will wipe your profile name, your OpenRouter API keys, all custom companions, and complete chat sessions forever.",
                    color = colors.ink3,
                    style = SomnumTheme.getTextStyle(fontName, 14)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearOnboarding()
                        showSelfRemovalConfirm = false
                    }
                ) {
                    Text("Obliterate", color = Color(0xFFFF5555))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSelfRemovalConfirm = false }) {
                    Text("Cancel", color = colors.muted)
                }
            }
        )
    }
}

@Composable
fun ProfileSectionLabel(text: String, colors: CustomThemeColors, fontName: String) {
    Text(
        text = text.uppercase(),
        style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
        color = colors.accent2,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
fun ProfileSettingRow(
    label: String,
    colors: CustomThemeColors,
    fontName: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface2),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = SomnumTheme.getTextStyle(fontName, 14, isBold = true),
                color = colors.ink2
            )
            content()
        }
    }
}

@Composable
fun ProfileMenuActionRow(
    icon: String,
    label: String,
    onClick: () -> Unit,
    colors: CustomThemeColors,
    fontName: String
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = colors.surface2),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = SomnumTheme.getTextStyle(fontName, 14, isBold = true),
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            Text("›", fontSize = 18.sp, color = colors.muted)
        }
    }
}

// ── CUSTOM COMPONENT: CHARACTER CREATOR DIALOG ──
@Composable
fun CharacterCreatorDialog(
    viewModel: SomnumViewModel,
    colors: CustomThemeColors,
    fontName: String,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var personality by remember { mutableStateOf("") }
    var greeting by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("✨") }

    val emojis = listOf("✨", "🌙", "⚡", "🔥", "🌸", "🐺", "🗡️", "👁️", "🌿", "💀")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.5.dp, colors.borderMd),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Create Character",
                        style = SomnumTheme.getTextStyle(fontName, 18, isBold = true),
                        color = colors.accent2
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Text("✕", fontSize = 14.sp, color = colors.muted)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Emoji Picker Row
                Text(
                    text = "Icon",
                    style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                    color = colors.accent2,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojis.forEach { emoji ->
                        val isSelected = selectedEmoji == emoji
                        IconButton(
                            onClick = { selectedEmoji = emoji },
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    color = if (isSelected) colors.accent.copy(alpha = 0.2f) else colors.surface2,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isSelected) colors.accent2 else colors.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                        ) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Name field
                Text(
                    text = "Name *",
                    style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                    color = colors.accent2,
                    letterSpacing = 2.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Zara, Kai, The Oracle…", color = colors.muted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                        focusedBorderColor = colors.accent2,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surface2,
                        unfocusedContainerColor = colors.surface2
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("char_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Personality Field
                Text(
                    text = "Personality *",
                    style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                    color = colors.accent2,
                    letterSpacing = 2.sp
                )
                OutlinedTextField(
                    value = personality,
                    onValueChange = { personality = it },
                    placeholder = { Text("e.g. sarcastic, loyal, never admits when scared…", color = colors.muted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                        focusedBorderColor = colors.accent2,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surface2,
                        unfocusedContainerColor = colors.surface2
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Greeting Field
                Text(
                    text = "First Message *",
                    style = SomnumTheme.getTextStyle(fontName, 10, isBold = true),
                    color = colors.accent2,
                    letterSpacing = 2.sp
                )
                OutlinedTextField(
                    value = greeting,
                    onValueChange = { greeting = it },
                    placeholder = { Text("What do they say when you open the chat? Sets their whole tone…", color = colors.muted) },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                        focusedBorderColor = colors.accent2,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surface2,
                        unfocusedContainerColor = colors.surface2
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (name.isNotBlank() && personality.isNotBlank() && greeting.isNotBlank()) {
                            viewModel.createCustomCompanion(name, selectedEmoji, personality, greeting)
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface2),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, colors.borderMd),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_char_creator_btn")
                ) {
                    Text(
                        text = "✦ Bring Them to Life",
                        style = SomnumTheme.getTextStyle(fontName, 11, isBold = true),
                        color = colors.accent2,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}

// ── CUSTOM COMPONENT: BOTTOM NAVIGATION ROW ──
@Composable
fun BottomNavRow(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    onCreateClicked: () -> Unit,
    colors: CustomThemeColors,
    fontName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface2)
            .border(width = 1.dp, color = colors.border, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(58.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onTabSelected("explore") },
            modifier = Modifier.weight(1f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🧭", fontSize = 20.sp, color = if (currentTab == "explore") colors.accent2 else colors.muted)
                Text(
                    "Explore",
                    style = SomnumTheme.getTextStyle(fontName, 8, isBold = currentTab == "explore"),
                    color = if (currentTab == "explore") colors.accent2 else colors.muted
                )
            }
        }

        IconButton(
            onClick = { onTabSelected("chats") },
            modifier = Modifier.weight(1f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("💬", fontSize = 20.sp, color = if (currentTab == "chats") colors.accent2 else colors.muted)
                Text(
                    "Chats",
                    style = SomnumTheme.getTextStyle(fontName, 8, isBold = currentTab == "chats"),
                    color = if (currentTab == "chats") colors.accent2 else colors.muted
                )
            }
        }

        // Create character floating action item built into bottom navigation
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(colors.surface, shape = CircleShape)
                .border(width = 1.dp, color = colors.borderMd, shape = CircleShape)
                .clickable(onClick = onCreateClicked),
            contentAlignment = Alignment.Center
        ) {
            Text("＋", fontSize = 24.sp, color = colors.accent2)
        }

        IconButton(
            onClick = { onTabSelected("profile") },
            modifier = Modifier.weight(1f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👤", fontSize = 20.sp, color = if (currentTab == "profile") colors.accent2 else colors.muted)
                Text(
                    "Profile",
                    style = SomnumTheme.getTextStyle(fontName, 8, isBold = currentTab == "profile"),
                    color = if (currentTab == "profile") colors.accent2 else colors.muted
                )
            }
        }
    }
}
