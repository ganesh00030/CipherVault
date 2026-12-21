package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM encrypted_notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<EncryptedNoteEntity>>

    @Query("SELECT * FROM encrypted_notes ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllNotesSnapshot(): List<EncryptedNoteEntity>

    @Query("SELECT * FROM encrypted_notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: String): EncryptedNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: EncryptedNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<EncryptedNoteEntity>)

    @Query("DELETE FROM encrypted_notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    @Query("DELETE FROM encrypted_notes WHERE id IN (:ids)")
    suspend fun deleteNotesByIds(ids: List<String>)

    @Query("DELETE FROM encrypted_notes WHERE trashedAt > 0")
    suspend fun emptyTrash()

    @Query("DELETE FROM encrypted_notes WHERE trashedAt > 0 AND trashedAt <= :cutoffMillis")
    suspend fun purgeExpiredTrash(cutoffMillis: Long): Int

    @Query("UPDATE encrypted_notes SET isArchived = :archived, trashedAt = 0, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun setNotesArchived(ids: List<String>, archived: Boolean, updatedAt: Long)

    @Query("UPDATE encrypted_notes SET trashedAt = :trashedAt, isArchived = 0, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun setNotesTrashed(ids: List<String>, trashedAt: Long, updatedAt: Long)

    @Query("UPDATE encrypted_notes SET categoryId = :categoryId, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun moveNotesCategory(ids: List<String>, categoryId: String, updatedAt: Long)

    @Query("DELETE FROM encrypted_notes")
    suspend fun deleteAllNotes()

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, createdAt ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllCategoriesSnapshot(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("UPDATE encrypted_notes SET categoryId = :fallbackCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun reassignNotesCategory(deletedCategoryId: String, fallbackCategoryId: String)

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeSyncLogs(): Flow<List<SyncLogEntity>>

    @Insert
    suspend fun insertSyncLog(log: SyncLogEntity)

    @Query("DELETE FROM sync_logs")
    suspend fun deleteAllSyncLogs()
}
