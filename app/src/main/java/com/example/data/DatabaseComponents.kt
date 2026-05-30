package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalSettingsDao {
    @Query("SELECT * FROM local_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<LocalSettings?>

    @Query("SELECT * FROM local_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): LocalSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: LocalSettings)

    @Update
    suspend fun updateSettings(settings: LocalSettings)
}

@Dao
interface CompanionDao {
    @Query("SELECT * FROM companions")
    fun getAllCompanionsFlow(): Flow<List<CompanionProfile>>

    @Query("SELECT * FROM companions WHERE id = :id LIMIT 1")
    suspend fun getCompanionById(id: String): CompanionProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanion(companion: CompanionProfile)

    @Query("DELETE FROM companions WHERE id = :id")
    suspend fun deleteCompanion(id: String)
}

@Dao
interface ChatSessionDao {
    @Query("SELECT * FROM chat_sessions ORDER BY isPinned DESC, lastTimestamp DESC")
    fun getAllSessionsFlow(): Flow<List<ChatSession>>

    @Query("SELECT * FROM chat_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): ChatSession?

    @Query("SELECT * FROM chat_sessions WHERE companionId = :companionId LIMIT 1")
    suspend fun getSessionByCompanion(companionId: String): ChatSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSession)

    @Update
    suspend fun updateSession(session: ChatSession)

    @Query("DELETE FROM chat_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesFlow(sessionId: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessages(sessionId: String): List<ChatMessage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Update
    suspend fun updateMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)
}

@Database(
    entities = [LocalSettings::class, CompanionProfile::class, ChatSession::class, ChatMessage::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun localSettingsDao(): LocalSettingsDao
    abstract fun companionDao(): CompanionDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
}
