package com.example.data.local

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

@Entity(tableName = "local_documents")
data class LocalDocumentEntity(
    @PrimaryKey val docId: String,
    val title: String,
    val category: String, // "model" | "previous_year" | "lba" | "formula_export" | "note_export" | "imported"
    val subjectId: String,
    val examYear: Int,
    val localFileName: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val lastReadPage: Int,
    val downloadedAtMillis: Long,
    val lastOpenedAtMillis: Long,
    val sourceLabel: String,
    val isOfflineDownloaded: Boolean,
)

@Dao
interface LocalDocumentDao {
    @Query("SELECT * FROM local_documents ORDER BY downloadedAtMillis DESC")
    fun observeAllDocuments(): Flow<List<LocalDocumentEntity>>

    @Query("SELECT * FROM local_documents WHERE lastOpenedAtMillis > 0 ORDER BY lastOpenedAtMillis DESC LIMIT 12")
    fun observeRecentDocuments(): Flow<List<LocalDocumentEntity>>

    @Query("SELECT * FROM local_documents WHERE docId = :docId LIMIT 1")
    suspend fun getById(docId: String): LocalDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LocalDocumentEntity)

    @Query("UPDATE local_documents SET lastReadPage = :page, pageCount = CASE WHEN :totalPages > 0 THEN :totalPages ELSE pageCount END, lastOpenedAtMillis = :openedAt WHERE docId = :docId")
    suspend fun updateReadingProgress(docId: String, page: Int, totalPages: Int, openedAt: Long)

    @Query("DELETE FROM local_documents WHERE docId = :docId")
    suspend fun deleteById(docId: String)
}

@Database(
    entities = [LocalDocumentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LocalDocumentDatabase : RoomDatabase() {
    abstract fun documentDao(): LocalDocumentDao

    companion object {
        @Volatile
        private var instance: LocalDocumentDatabase? = null

        fun getInstance(context: Context): LocalDocumentDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalDocumentDatabase::class.java,
                    "sslc_offline_pdfs.db"
                ).build().also { instance = it }
            }
        }
    }
}
