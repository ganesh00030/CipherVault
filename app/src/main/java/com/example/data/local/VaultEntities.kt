package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "encrypted_notes")
data class EncryptedNoteEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val isPinned: Boolean,
    val lockMode: String,
    val titleCiphertext: String,
    val titleIv: String,
    val bodyCiphertext: String,
    val bodyIv: String,
    val noteSalt: String,
    val wordCount: Int,
    val charCount: Int,
    val checklistTotal: Int,
    val checklistDone: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val versionHash: String,
    val isArchived: Boolean = false,
    val trashedAt: Long = 0L,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val isDefault: Boolean,
    val createdAt: Long,
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val action: String,
    val status: String,
    val detail: String,
)
