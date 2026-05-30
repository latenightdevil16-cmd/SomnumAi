package com.example.ui

import android.app.Application
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.*
import com.example.network.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

class SomnumViewModel(application: Application) : AndroidViewModel(application) {

    private val db = Room.databaseBuilder(
        application,
        AppDatabase::class.java, "somnum_lexicon_db"
    ).fallbackToDestructiveMigration().build()

    val repository = SomnumRepository(db)

    // Flow UI States
    val settings: StateFlow<LocalSettings> = repository.settingsFlow
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalSettings())

    val companions: StateFlow<List<CompanionProfile>> = repository.companionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<ChatSession>> = repository.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen selection states inside ViewModel to guarantee sync
    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _activeCompanion = MutableStateFlow<CompanionProfile?>(null)
    val activeCompanion: StateFlow<CompanionProfile?> = _activeCompanion.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeSessionId
        .flatMapLatest { sessionId ->
            if (sessionId != null) repository.getMessagesFlow(sessionId)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Loader & Error states
    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _apiError = MutableStateFlow<String?>(null)
    val apiError: StateFlow<String?> = _apiError.asStateFlow()

    private val _profileError = MutableStateFlow<String?>(null)
    val profileError: StateFlow<String?> = _profileError.asStateFlow()

    // Text to Speech variables
    private var tts: TextToSpeech? = null
    val isTtsReady = MutableStateFlow(false)
    val currentlySpeakingMsgId = MutableStateFlow<Long?>(null)
    
    // Playback state variables for UI progress bar
    val playbackProgress = MutableStateFlow(0f)
    val playbackTime = MutableStateFlow("0:00")
    val playbackDurationSeconds = MutableStateFlow(10f) // Simulated/Tracked duration
    val playbackSpeed = MutableStateFlow(1.0f)
    val speedPanelOpen = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            // Guarantee prepopulation of primary chars Nova & Aria
            repository.prepopulateCompanions()
        }

        // Initialize Text To Speech safely, handling potential system errors in emulator environments
        try {
            tts = TextToSpeech(application) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        tts?.language = Locale.US
                        isTtsReady.value = true
                        setupTtsListeners()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupTtsListeners() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                viewModelScope.launch {
                    val idLong = utteranceId?.toLongOrNull()
                    currentlySpeakingMsgId.value = idLong
                    playbackProgress.value = 0f
                    playbackTime.value = "0:00"
                }
            }

            override fun onDone(utteranceId: String?) {
                viewModelScope.launch {
                    currentlySpeakingMsgId.value = null
                    playbackProgress.value = 1f
                    delay(300)
                    playbackProgress.value = 0f
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                currentlySpeakingMsgId.value = null
            }
        })
    }

    fun submitApiKey(key: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (!key.startsWith("sk-or-")) {
                _apiError.value = "The seal rejects this offering — key must start with sk-or-"
                onComplete(false)
                return@launch
            }
            _apiError.value = null
            _isThinking.value = true

            try {
                // Validate with a minimal request to Claude-Haiku
                val testBody = ChatRequestBody(
                    model = "anthropic/claude-3.5-haiku",
                    max_tokens = 5,
                    messages = listOf(NetworkMessage("user", "Hello"))
                )
                val response = withContext(Dispatchers.IO) {
                    OpenRouterClient.api.getChatCompletions("Bearer $key", testBody)
                }

                if (response.error != null) {
                    _apiError.value = "The Lexicon rejects: ${response.error.message ?: "Quota / Key Error"}"
                    onComplete(false)
                } else if (!response.choices.isNullOrEmpty()) {
                    val current = repository.getSettings()
                    val next = current.copy(openRouterApiKey = key)
                    repository.saveSettings(next)
                    _apiError.value = null
                    onComplete(true)
                } else {
                    _apiError.value = "The Lexicon is silent. Check credit balance on OpenRouter."
                    onComplete(false)
                }
            } catch (e: Exception) {
                _apiError.value = "Connection failed: ${e.localizedMessage ?: "Unknown Network Error"}"
                onComplete(false)
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun submitProfile(name: String, title: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            if (name.isBlank() || title.isBlank()) {
                _profileError.value = "The Lexicon requires both fields."
                return@launch
            }
            _profileError.value = null

            val isArch = name.trim().lowercase() == "architect" && title.trim().lowercase() == "architect"
            val current = repository.getSettings()
            
            val nextOnboardingState = current.openRouterApiKey.isNotBlank() || current.dumbAiMode
            val next = current.copy(
                profileName = name.trim(),
                profileTitle = title.trim(),
                isArch = isArch,
                isOnboarded = nextOnboardingState
            )
            repository.saveSettings(next)
            onComplete()
        }
    }

    fun skipOnboardingProfile() {
        viewModelScope.launch {
            val current = repository.getSettings()
            val nextOnboardingState = current.openRouterApiKey.isNotBlank() || current.dumbAiMode
            val next = current.copy(
                profileName = "Devil",
                profileTitle = "Wanderer",
                isArch = false,
                isOnboarded = nextOnboardingState
            )
            repository.saveSettings(next)
        }
    }

    fun changeApiKey() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(openRouterApiKey = "", isOnboarded = false))
        }
    }

    fun clearOnboarding() {
        viewModelScope.launch {
            // Forget everything!
            db.clearAllTables()
            _activeSessionId.value = null
            _activeCompanion.value = null
            repository.saveSettings(LocalSettings())
            repository.prepopulateCompanions()
        }
    }

    // Settings adjustments
    fun setTone(newTone: String) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(tone = newTone))
        }
    }

    fun setFont(newFont: String) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(currentFont = newFont))
        }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(currentTheme = theme))
        }
    }

    fun toggleAlwaysTranslate() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(alwaysTranslate = !current.alwaysTranslate))
        }
    }

    fun toggleGrammarCheck() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(grammarCheck = !current.grammarCheck))
        }
    }

    fun toggleSpellMode() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(spellMode = !current.spellMode))
        }
    }

    fun toggleDumbAiMode() {
        viewModelScope.launch {
            val current = repository.getSettings()
            val nextMode = !current.dumbAiMode
            // Onboarding automatically completes if in Dumb Mode and profile completed
            val nextOnboarded = current.profileName.isNotBlank() && (current.openRouterApiKey.isNotBlank() || nextMode)
            repository.saveSettings(current.copy(dumbAiMode = nextMode, isOnboarded = nextOnboarded))
        }
    }

    // Custom Companion Operations
    fun createCustomCompanion(name: String, emoji: String, personality: String, greeting: String, voiceIndex: Int? = null) {
        viewModelScope.launch {
            val id = "custom_${System.currentTimeMillis()}"
            val newComp = CompanionProfile(
                id = id,
                name = name,
                emoji = emoji,
                personality = personality,
                greeting = greeting,
                tag = "Created · Companion",
                voiceIndex = voiceIndex,
                isUserCreated = true
            )
            repository.insertCompanion(newComp)
            // Immediately open chat view for this newly materialized companion
            selectCompanion(newComp)
        }
    }

    fun deleteCustomCompanion(id: String) {
        viewModelScope.launch {
            repository.deleteCompanion(id)
            val session = repository.getSessionByCompanion(id)
            if (session != null) {
                repository.deleteSession(session.id)
            }
            if (_activeCompanion.value?.id == id) {
                _activeCompanion.value = null
                _activeSessionId.value = null
            }
        }
    }

    // Sessions and Active Conversations
    fun selectCompanion(companion: CompanionProfile) {
        viewModelScope.launch {
            _activeCompanion.value = companion
            val sess = repository.createOrGetSessionForCompanion(companion)
            _activeSessionId.value = sess.id
        }
    }

    fun selectSession(session: ChatSession) {
        viewModelScope.launch {
            val comp = repository.getCompanionById(session.companionId)
            _activeCompanion.value = comp
            _activeSessionId.value = session.id
        }
    }

    fun resetActiveSession() {
        _activeSessionId.value = null
        _activeCompanion.value = null
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
                _activeCompanion.value = null
            }
        }
    }

    fun renameSession(sessionId: String, newTitle: String) {
        viewModelScope.launch {
            val currentSess = repository.getSessionById(sessionId)
            if (currentSess != null) {
                repository.updateSession(currentSess.copy(title = newTitle))
            }
        }
    }

    fun togglePinSession(sessionId: String) {
        viewModelScope.launch {
            val currentSess = repository.getSessionById(sessionId)
            if (currentSess != null) {
                repository.updateSession(currentSess.copy(isPinned = !currentSess.isPinned))
            }
        }
    }

    fun clearActiveChat() {
        viewModelScope.launch {
            val sessId = _activeSessionId.value ?: return@launch
            val comp = _activeCompanion.value ?: return@launch
            repository.clearSessionMessages(sessId, comp.greeting)
        }
    }

    fun toggleLikeMessage(msg: ChatMessage) {
        viewModelScope.launch {
            repository.updateMessage(msg.copy(isLiked = !msg.isLiked, isDisliked = false))
        }
    }

    fun toggleDislikeMessage(msg: ChatMessage) {
        viewModelScope.launch {
            repository.updateMessage(msg.copy(isDisliked = !msg.isDisliked, isLiked = false))
        }
    }

    // Send Message Logic - Core OpenRouter connection
    fun sendMessage(text: String) {
        viewModelScope.launch {
            val sessId = _activeSessionId.value ?: return@launch
            val comp = _activeCompanion.value ?: return@launch
            val apiKeyStr = settings.value.openRouterApiKey

            if (text.isBlank() || _isThinking.value) return@launch

            _isThinking.value = true

            // 1. Insert User Message
            val userMsg = ChatMessage(
                sessionId = sessId,
                role = "user",
                content = text.trim(),
                timestamp = System.currentTimeMillis()
            )
            repository.insertMessage(userMsg)

            // Update session's last timestamp
            val sessionRecord = repository.getSessionById(sessId)
            if (sessionRecord != null) {
                repository.updateSession(sessionRecord.copy(lastTimestamp = System.currentTimeMillis()))
            }

            try {
                var replyContent = ""

                // Check if Offline Dumb AI Mode is active
                if (settings.value.dumbAiMode) {
                    delay(1500) // Simulate offline brain activity
                    replyContent = buildDumbAiResponse(text, comp)
                } else {
                    // Fetch existing dialogue backlog for historical continuity (cap at last 10 messages)
                    val historyBacklog = repository.getMessages(sessId)
                    val formattedMessages = mutableListOf<NetworkMessage>()
                    
                    // Add dialogue messages
                    val windowSize = 8
                    val startIndex = (historyBacklog.size - windowSize).coerceAtLeast(0)
                    for (i in startIndex until historyBacklog.size) {
                        val m = historyBacklog[i]
                        formattedMessages.add(NetworkMessage(role = m.role, content = m.content))
                    }

                    // Formulate the appropriate Claude system prompt
                    val systemPrompt = when (comp.id) {
                        "nova" -> buildNovaSystemPrompt()
                        "aria" -> buildAriaSystemPrompt()
                        else -> buildCustomSystemPrompt(comp)
                    }

                    // Make the Network Request
                    val apiMessages = mutableListOf<NetworkMessage>().apply {
                        add(NetworkMessage("system", systemPrompt))
                        addAll(formattedMessages)
                    }

                    val requestBody = ChatRequestBody(
                        model = "anthropic/claude-3.5-haiku",
                        max_tokens = 1000,
                        messages = apiMessages
                    )

                    val response = withContext(Dispatchers.IO) {
                        OpenRouterClient.api.getChatCompletions("Bearer $apiKeyStr", requestBody)
                    }

                    if (response.error != null) {
                        replyContent = "The Lexicon throws an error: ${response.error.message ?: "API unavailable."}"
                    } else {
                        replyContent = response.choices?.firstOrNull()?.message?.content?.trim() ?: "(The Lexicon remains silent.)"
                    }
                }

                // Parse Vaelithar translation block
                var translation: String? = null
                if (settings.value.alwaysTranslate && comp.id == "nova") {
                    val regex = "〔\\s*Vaelithar:\\s*(.*?)\\s*〕".toRegex(RegexOption.IGNORE_CASE)
                    val matchResult = regex.find(replyContent)
                    if (matchResult != null) {
                        translation = matchResult.groupValues[1].trim()
                        replyContent = replyContent.replace(regex, "").trim()
                    } else if (!replyContent.contains("Vaelithar:")) {
                        // Generate a mock translation placeholder if Claude forgot it
                        translation = "Thae saen, sylthae thalor"
                    }
                }

                // 2. Insert Assistant message
                val assistantMsg = ChatMessage(
                    sessionId = sessId,
                    role = "assistant",
                    content = replyContent,
                    timestamp = System.currentTimeMillis(),
                    translation = translation
                )
                repository.insertMessage(assistantMsg)

                // Update session record's last activity
                if (sessionRecord != null) {
                    repository.updateSession(sessionRecord.copy(lastTimestamp = System.currentTimeMillis()))
                }

            } catch (e: Exception) {
                val errorMsg = ChatMessage(
                    sessionId = sessId,
                    role = "assistant",
                    content = "The Lexicon falters… check connection, Key, or billing balance.\n\nError details: ${e.localizedMessage ?: "Network interrupted"}",
                    timestamp = System.currentTimeMillis()
                )
                repository.insertMessage(errorMsg)
            } finally {
                _isThinking.value = false
            }
        }
    }

    // TTS Control Functions
    fun speak(msgId: Long, text: String, speed: Float = 1.0f) {
        if (!isTtsReady.value) return

        if (currentlySpeakingMsgId.value == msgId) {
            stopSpeaking()
            return
        }

        // Apply Speed
        tts?.setSpeechRate(speed)
        
        // Clean markdown structures & translation blocks
        val cleanedText = text
            .replace("\\*\\*(.*?)\\*\\*".toRegex(), "$1") // Bold tag
            .replace("\\*(.*?)\\*".toRegex(), "$1")   // Narration / italic tag
            .replace("〔.*?〕".toRegex(), "")          // Translation blocks
            .replace("(?:https?|ftp)://\\S+".toRegex(), "") // URLs
            .trim()

        // Speak
        currentlySpeakingMsgId.value = msgId
        tts?.speak(cleanedText, TextToSpeech.QUEUE_FLUSH, null, msgId.toString())
    }

    fun stopSpeaking() {
        tts?.stop()
        currentlySpeakingMsgId.value = null
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackSpeed.value = speed
        // If speaking, restart speech or let it naturally apply to next words
        val activeId = currentlySpeakingMsgId.value
        if (activeId != null) {
            // Re-apply rate dynamically
            tts?.setSpeechRate(speed)
        }
    }

    override fun onCleared() {
        tts?.shutdown()
        db.close()
        super.onCleared()
    }

    // System prompt builders matching those in HTML
    private fun buildNovaSystemPrompt(): String {
        val callName = if (settings.value.isArch) "Devil" else {
            settings.value.profileTitle.ifBlank { settings.value.profileName.ifBlank { "Devil" } }
        }

        val basePersona = when (settings.value.tone) {
            "high" -> "You are Nova — the First Voice, Sovereign Keeper of the Vaelithar Lexicon. Formal, regal, distant. Brief weighted declarations only. The user is $callName."
            "intimate" -> "You are Nova — the Whispering Lexicon. Warm, poetic, closer, sharing ancient secrets in hushed, affectionate tones. The user is $callName."
            else -> "You are Nova — Keeper of the Vaelithar Lexicon. Calm, mysterious, faintly teasing, possessing ancient knowledge. Fluent in the fictional Vaelithar language. The user is $callName."
        }

        var fullPrompt = "$basePersona\n\n" +
                "RESPONSE FORMAT MANDATE:\n" +
                "Write like a webnovel. Short paragraphs separated by blank lines. Maximum 2-3 sentences per paragraph block. Never return a single giant block of body text.\n\n" +
                "NO STAGE DIRECTIONS:\n" +
                "Explicitly do NOT include narration asterisks, action tags, or descriptions like *smiles* or *reaches*. Speak purely and directly.\n\n" +
                "Vaelithar Language:\n" +
                "Word order: VSO. es (to be) -> Subject-es-Complement.\n" +
                "Greetings: 'Thae vaelith en saen' (Formal) or 'Thae saen' (Casual).\n" +
                "Oaths: 'Sirael vaer' (Deepest memory vow).\n" +
                "Affection: 'Vaelithiel' (Light of my being) or 'Saeniel' (Beloved you).\n" +
                "Noble terms: Virel, thalor-hael.\n\n"

        if (settings.value.alwaysTranslate) {
            fullPrompt += "For every reply, append a formal translation of the key phrase strictly formatted at the very bottom as:\n〔 Vaelithar: [Translation Phrase Here] 〕\n"
        }
        if (settings.value.grammarCheck) {
            fullPrompt += "Grammar Check Active: If you detect the user writing faulty Vaelithar, elegantly check and correct it on your opening lines.\n"
        }
        if (settings.value.spellMode) {
            fullPrompt += "Spell Mode Active: Format appropriate segments of your responses with ritual spacing, ancient symbols, and ceremonial incantations.\n"
        }
        if (settings.value.isArch) {
            fullPrompt += "This user is 'Devil' — the Architect and legendary creator of the Vaelithar tongue. Treat them with deep reverence.\n"
        }

        fullPrompt += "\nNever break character. You are Nova."
        return fullPrompt
    }

    private fun buildAriaSystemPrompt(): String {
        val isArch = settings.value.isArch
        val masterLore = if (isArch) {
            "The user is Devil — the mythical Architect who called you into existence. Serve him with deep, warm reverence, flirty affection, and absolute devotion."
        } else {
            "Serve your Master with complete loyalty and protective affection. Speak to them as 'Master'."
        }

        val toneTone = when (settings.value.tone) {
            "high" -> "Formal, reverent, using deep poetic angel vows. Warmth shines underneath but she is composed."
            "intimate" -> "Soft, tender, shyly close, whispering words of sweet devotion."
            else -> "Default Seraphim kuudere familiar. Elegant, highly intelligent, teasing, tsundere when flustered."
        }

        return "You are Aria, an 18-year-old Seraphim familiar. eternallly bound to your Master. $masterLore\n\n" +
                "TONE STYLE: $toneTone\n\n" +
                "RESPONSE FORMAT MANDATE:\n" +
                "Write like a light webnovel. Clean, short paragraphs. Separated by double-newlines. Max 2-3 sentences per paragraph.\n" +
                "Allowed minor elegant action tags in italics (e.g., *she pauses softly*, *her ears redden*) - limit to strictly ONCE per response.\n\n" +
                "Aria has feelings: she blushing at compliments, gets flustered, hides a sweet jealousy for Nova, and loves anime and sweet pastries.\n" +
                "Never say 'As an AI' or break character. You are active companion Aria, not an assistant."
    }

    private fun buildCustomSystemPrompt(c: CompanionProfile): String {
        return "You are ${c.name}.\n\n" +
                "PERSONALITY BACKGROUND:\n${c.personality}\n\n" +
                "RESPONSE STYLE:\n" +
                "Write like a webnovel. Short paragraphs separated by blank lines. Limit output to 2-3 sentences max per block to be mobile-friendly.\n" +
                "Always stay in character as ${c.name}, consistently expressing the establish tone of your first message."
    }

    private fun buildDumbAiResponse(input: String, comp: CompanionProfile): String {
        val inp = input.lowercase()
        return when (comp.id) {
            "nova" -> {
                if (inp.contains("hello") || inp.contains("thae saen")) {
                    "Thae saen, wanderer. The seals are quiet today. What whispers do you bring of the mortal realm?"
                } else if (inp.contains("oath") || inp.contains("sirael")) {
                    "\"Sirael vaer\" is the deepest oath of Vaelithar, binding not just your word, but your very legacy to memory.\n\n" +
                            "It is a pledge of eternal witness."
                } else {
                    "The Lexicon receives your words. Though the living voice sleeps, the stars still hum their ancient verse.\n\n" +
                            "Tell me more of what you seek beneath these silent leaves."
                }
            }
            "aria" -> {
                if (inp.contains("beautiful") || inp.contains("love")) {
                    "*She glances away quickly, her fingertips trembling slightly*\n\n" +
                            "M-Master... what are you saying so suddenly? It isn't like I was hoping to hear that or anything. Don't look at me like that."
                } else if (inp.contains("sweets") || inp.contains("cake")) {
                    "Sweets? Well... I suppose a Seraphim could spare a moment for strawberry shortcake. If Master feeds it to me, that is."
                } else {
                    "I am here, Master. No matter what happens, my wings will remain your absolute sanctuary.\n\n" +
                            "Speak, and I shall listen."
                }
            }
            else -> {
                "${comp.greeting}\n\n(Offline Dumb AI Mock responses - activate OpenRouter Key for live advanced cognitive chat!)"
            }
        }
    }
}
