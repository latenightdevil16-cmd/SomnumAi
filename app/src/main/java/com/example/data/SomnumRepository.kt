package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class SomnumRepository(private val db: AppDatabase) {
    val settingsFlow: Flow<LocalSettings?> = db.localSettingsDao().getSettingsFlow()
    val companionsFlow: Flow<List<CompanionProfile>> = db.companionDao().getAllCompanionsFlow()
    val sessionsFlow: Flow<List<ChatSession>> = db.chatSessionDao().getAllSessionsFlow()

    suspend fun getSettings(): LocalSettings {
        var settings = db.localSettingsDao().getSettings()
        if (settings == null) {
            settings = LocalSettings()
            db.localSettingsDao().saveSettings(settings)
        }
        return settings
    }

    suspend fun saveSettings(settings: LocalSettings) {
        db.localSettingsDao().saveSettings(settings)
    }

    suspend fun prepopulateCompanions() {
        val count = db.companionDao().getAllCompanionsFlow().firstOrNull()?.size ?: 0
        if (count == 0) {
            db.companionDao().insertCompanion(
                CompanionProfile(
                    id = "nova",
                    name = "Nova",
                    emoji = "🔮",
                    personality = "Ancient, poetic, slightly mocking yet gentle. Secretive interpreter of the living tongue. Fluent in Vaelithar.",
                    greeting = "Thae saen… your voice reaches the Lexicon.\n\nI have been waiting. Speak.",
                    tag = "Keeper · Female",
                    isUserCreated = false
                )
            )
            db.companionDao().insertCompanion(
                CompanionProfile(
                    id = "aria",
                    name = "Aria",
                    emoji = "🪽",
                    personality = "18-year-old seraphim kuudere. Quietly flustered of compliments, devoted, playful, eats sweets, gets slightly jealous.",
                    greeting = "Master… you called for me.\n\nI've been waiting. What do you need?",
                    tag = "Seraphim · Female",
                    isUserCreated = false
                )
            )
        }
    }

    suspend fun getCompanionById(id: String): CompanionProfile? {
        return db.companionDao().getCompanionById(id)
    }

    suspend fun insertCompanion(companion: CompanionProfile) {
        db.companionDao().insertCompanion(companion)
    }

    suspend fun deleteCompanion(id: String) {
        db.companionDao().deleteCompanion(id)
    }

    suspend fun getSessionById(id: String): ChatSession? {
        return db.chatSessionDao().getSessionById(id)
    }

    suspend fun getSessionByCompanion(companionId: String): ChatSession? {
        return db.chatSessionDao().getSessionByCompanion(companionId)
    }

    suspend fun createOrGetSessionForCompanion(companion: CompanionProfile): ChatSession {
        val existing = db.chatSessionDao().getSessionByCompanion(companion.id)
        if (existing != null) return existing
        
        val newSess = ChatSession(
            id = "sess_${System.currentTimeMillis()}",
            companionId = companion.id,
            title = companion.name,
            lastTimestamp = System.currentTimeMillis()
        )
        db.chatSessionDao().insertSession(newSess)
        
        // Add companion's greeting automatically as first message!
        val greetingMsg = ChatMessage(
            sessionId = newSess.id,
            role = "assistant",
            content = companion.greeting,
            timestamp = System.currentTimeMillis()
        )
        db.chatMessageDao().insertMessage(greetingMsg)
        return newSess
    }

    suspend fun updateSession(session: ChatSession) {
        db.chatSessionDao().updateSession(session)
    }

    suspend fun deleteSession(id: String) {
        db.chatSessionDao().deleteSession(id)
        db.chatMessageDao().deleteMessagesForSession(id)
    }

    fun getMessagesFlow(sessionId: String): Flow<List<ChatMessage>> {
        return db.chatMessageDao().getMessagesFlow(sessionId)
    }

    suspend fun getMessages(sessionId: String): List<ChatMessage> {
        return db.chatMessageDao().getMessages(sessionId)
    }

    suspend fun insertMessage(message: ChatMessage) {
        db.chatMessageDao().insertMessage(message)
    }

    suspend fun updateMessage(message: ChatMessage) {
        db.chatMessageDao().updateMessage(message)
    }

    suspend fun clearSessionMessages(sessionId: String, companionGreeting: String) {
        db.chatMessageDao().deleteMessagesForSession(sessionId)
        // Re-inject greeting
        val greetingMsg = ChatMessage(
            sessionId = sessionId,
            role = "assistant",
            content = companionGreeting,
            timestamp = System.currentTimeMillis()
        )
        db.chatMessageDao().insertMessage(greetingMsg)
    }
}
