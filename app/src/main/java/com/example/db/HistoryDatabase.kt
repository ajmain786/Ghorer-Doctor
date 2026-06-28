package com.example.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "reports")
data class SavedReport(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val filePath: String, // Path of image
    val rawText: String,
    val doctorSpecialty: String,
    val specialtyBn: String,
    val urgencyLevel: String, // e.g. "Normal", "Moderate", "High"
    val analysisBn: String, // Local simple Bengali explanation
    val foodsToEatJson: String, // Moshi list string
    val foodsToAvoidJson: String, // Moshi list string
    val lifestyleJson: String, // Moshi list string
    val timestamp: Long = System.currentTimeMillis(),
    val voicePath: String? = null // Saved MP3 file path
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "doctor" or "user"
    val message: String,
    val audioPath: String? = null, // Path to offline MP3/WAV file
    val timestamp: Long = System.currentTimeMillis()
)

// --- DAO Interface ---

@Dao
interface AppDao {
    // Saved Reports
    @Query("SELECT * FROM reports ORDER BY timestamp DESC")
    fun getAllSavedReports(): Flow<List<SavedReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedReport(report: SavedReport): Long

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: Int): SavedReport?

    @Query("DELETE FROM reports WHERE id = :id")
    suspend fun deleteReportById(id: Int)

    // Chat Messages
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllChatMessages(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()
}

// --- App Database ---

@Database(entities = [SavedReport::class, ChatMessage::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ghorerdaktar_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// --- Repository Implementation ---

class AppRepository(private val appDao: AppDao) {
    val allReports: Flow<List<SavedReport>> = appDao.getAllSavedReports()
    val allChatMessages: Flow<List<ChatMessage>> = appDao.getAllChatMessages()

    suspend fun insertReport(report: SavedReport): Long = appDao.insertSavedReport(report)
    suspend fun getReportById(id: Int): SavedReport? = appDao.getReportById(id)
    suspend fun deleteReportById(id: Int) = appDao.deleteReportById(id)

    suspend fun insertChatMessage(message: ChatMessage): Long = appDao.insertChatMessage(message)
    suspend fun clearChatHistory() = appDao.clearChatHistory()
}
