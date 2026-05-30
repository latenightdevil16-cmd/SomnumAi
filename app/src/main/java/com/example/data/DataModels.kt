package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_settings")
data class LocalSettings(
    @PrimaryKey val id: Int = 1,
    val openRouterApiKey: String = "",
    val profileName: String = "",
    val profileTitle: String = "",
    val isArch: Boolean = false,
    val isOnboarded: Boolean = false,
    val currentTheme: String = "void", // "void", "sakura", "mountain", "paper"
    val currentFont: String = "italic", // "italic", "plain", "times"
    val tone: String = "standard", // "standard", "high", "intimate"
    val alwaysTranslate: Boolean = false,
    val grammarCheck: Boolean = false,
    val spellMode: Boolean = false,
    val dumbAiMode: Boolean = false
)

@Entity(tableName = "companions")
data class CompanionProfile(
    @PrimaryKey val id: String, // e.g. "nova", "aria", "custom_123456"
    val name: String,
    val emoji: String,
    val personality: String,
    val greeting: String,
    val tag: String,
    val voiceIndex: Int? = null,
    val isUserCreated: Boolean = false
)

@Entity(tableName = "chat_sessions")
data class ChatSession(
    @PrimaryKey val id: String, // e.g. "sess_123456"
    val companionId: String,
    val title: String,
    val lastTimestamp: Long,
    val isPinned: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val translation: String? = null
)
