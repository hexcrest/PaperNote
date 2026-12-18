package com.papernote.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sync_ops")
data class PendingSyncOpEntity(
    @PrimaryKey val opId: String,
    val entityType: String, // "NOTE", "FOLDER", "FILE"
    val entityId: String,
    val action: String, // "DELETE"
    val createdAt: Long = System.currentTimeMillis()
)
