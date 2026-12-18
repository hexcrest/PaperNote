package com.papernote.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        FolderEntity::class,
        PendingSyncOpEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PaperNoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
    abstract fun pendingSyncDao(): PendingSyncDao
}
