package com.papernote.app.di

import android.content.Context
import androidx.room.Room
import com.papernote.app.data.local.FolderDao
import com.papernote.app.data.local.NoteDao
import com.papernote.app.data.local.PaperNoteDatabase
import com.papernote.app.data.local.PendingSyncDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PaperNoteDatabase {
        return Room.databaseBuilder(
            context,
            PaperNoteDatabase::class.java,
            "papernote.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideNoteDao(db: PaperNoteDatabase): NoteDao = db.noteDao()

    @Provides
    fun provideFolderDao(db: PaperNoteDatabase): FolderDao = db.folderDao()

    @Provides
    fun providePendingSyncDao(db: PaperNoteDatabase): PendingSyncDao = db.pendingSyncDao()
}
