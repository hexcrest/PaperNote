package com.papernote.app.data.repository

import com.papernote.app.data.local.FolderDao
import com.papernote.app.data.local.NoteDao
import com.papernote.app.data.local.NoteJsonMapper
import com.papernote.app.data.local.PendingSyncDao
import com.papernote.app.data.local.PendingSyncOpEntity
import com.papernote.app.data.local.PreferencesManager
import com.papernote.app.data.local.toEntity
import com.papernote.app.data.remote.AppwriteSyncRepository
import com.papernote.app.domain.model.Folder
import com.papernote.app.domain.model.Note
import com.papernote.app.domain.model.NoteColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val noteDao: NoteDao,
    private val folderDao: FolderDao,
    private val pendingSyncDao: PendingSyncDao,
    private val preferencesManager: PreferencesManager,
    private val syncRepository: AppwriteSyncRepository
) {
    fun observeActiveNotes(): Flow<List<Note>> =
        noteDao.observeActiveNotes().map { list -> list.map(NoteJsonMapper::toDomain) }

    fun observeTrashedNotes(): Flow<List<Note>> =
        noteDao.observeTrashedNotes().map { list -> list.map(NoteJsonMapper::toDomain) }

    fun observeFolders(): Flow<List<Folder>> =
        folderDao.observeFolders().map { list -> list.map { it.toDomain() } }

    suspend fun getNoteById(id: String): Note? =
        noteDao.getNoteById(id)?.let(NoteJsonMapper::toDomain)

    suspend fun getAllNotesSnapshot(): List<Note> =
        noteDao.getAllNotesSnapshot().map(NoteJsonMapper::toDomain)

    suspend fun getAllFoldersSnapshot(): List<Folder> =
        folderDao.getAllFoldersSnapshot().map { it.toDomain() }

    suspend fun ensureDefaultFolders() {
        if (preferencesManager.isDefaultsSeeded()) return
        val existing = folderDao.getAllFoldersSnapshot()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val defaults = listOf(
                Folder(
                    id = "folder_personal",
                    name = "Personal",
                    iconName = "person",
                    colorHex = "#F59E0B",
                    sortOrder = 0,
                    isSystem = true,
                    createdAt = now,
                    updatedAt = now,
                    isDirty = true
                ),
                Folder(
                    id = "folder_work",
                    name = "Work",
                    iconName = "work",
                    colorHex = "#0EA5E9",
                    sortOrder = 1,
                    isSystem = true,
                    createdAt = now,
                    updatedAt = now,
                    isDirty = true
                )
            )
            folderDao.upsertAll(defaults.map { it.toEntity() })
        }
        preferencesManager.markDefaultsSeeded()
    }

    suspend fun saveNote(note: Note) {
        val updated = note.copy(
            updatedAt = System.currentTimeMillis(),
            isDirty = true
        )
        noteDao.upsert(NoteJsonMapper.toEntity(updated))
        syncRepository.enqueueBackgroundSync()
    }

    suspend fun togglePin(noteId: String) {
        val note = getNoteById(noteId) ?: return
        saveNote(note.copy(isPinned = !note.isPinned))
    }

    suspend fun moveToTrash(noteId: String) {
        val note = getNoteById(noteId) ?: return
        val now = System.currentTimeMillis()
        saveNote(
            note.copy(
                isTrashed = true,
                trashedAt = now,
                isPinned = false,
                reminderAt = null
            )
        )
    }

    suspend fun restoreFromTrash(noteId: String) {
        val note = getNoteById(noteId) ?: return
        saveNote(
            note.copy(
                isTrashed = false,
                trashedAt = null
            )
        )
    }

    suspend fun deleteForever(noteId: String) {
        val note = getNoteById(noteId)
        note?.attachments?.forEach { att ->
            if (att.localPath.isNotBlank()) {
                runCatching { File(att.localPath).delete() }
            }
            if (att.fileId.isNotBlank()) {
                pendingSyncDao.insert(
                    PendingSyncOpEntity(
                        opId = newId("op"),
                        entityType = "FILE",
                        entityId = att.fileId,
                        action = "DELETE"
                    )
                )
            }
        }
        noteDao.deleteById(noteId)
        pendingSyncDao.insert(
            PendingSyncOpEntity(
                opId = newId("op"),
                entityType = "NOTE",
                entityId = noteId,
                action = "DELETE"
            )
        )
        syncRepository.enqueueBackgroundSync()
    }

    suspend fun emptyTrash() {
        val trashed = noteDao.getAllNotesSnapshot().filter { it.isTrashed }
        for (entity in trashed) {
            deleteForever(entity.id)
        }
    }

    suspend fun bulkSetPinned(noteIds: Set<String>, pinned: Boolean) {
        bulkTransformNotes(noteIds) { it.copy(isPinned = pinned) }
    }

    suspend fun bulkSetColor(noteIds: Set<String>, color: NoteColor) {
        bulkTransformNotes(noteIds) { it.copy(color = color) }
    }

    suspend fun bulkMoveToFolder(noteIds: Set<String>, folderId: String?) {
        bulkTransformNotes(noteIds) { it.copy(folderId = folderId) }
    }

    suspend fun bulkMoveToTrash(noteIds: Set<String>) {
        val now = System.currentTimeMillis()
        bulkTransformNotes(noteIds) {
            it.copy(isTrashed = true, trashedAt = now, isPinned = false, reminderAt = null)
        }
    }

    suspend fun bulkRestoreFromTrash(noteIds: Set<String>) {
        bulkTransformNotes(noteIds) {
            it.copy(isTrashed = false, trashedAt = null)
        }
    }

    suspend fun bulkDeleteForever(noteIds: Set<String>) {
        for (id in noteIds) {
            deleteForever(id)
        }
    }

    private suspend fun bulkTransformNotes(noteIds: Set<String>, transform: (Note) -> Note) {
        if (noteIds.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = noteIds.mapNotNull { id ->
            val domain = getNoteById(id) ?: return@mapNotNull null
            NoteJsonMapper.toEntity(transform(domain).copy(updatedAt = now, isDirty = true))
        }
        if (entities.isNotEmpty()) {
            noteDao.upsertAll(entities)
            syncRepository.enqueueBackgroundSync()
        }
    }

    suspend fun saveFolder(folder: Folder) {
        val updated = folder.copy(
            updatedAt = System.currentTimeMillis(),
            isDirty = true
        )
        folderDao.upsert(updated.toEntity())
        syncRepository.enqueueBackgroundSync()
    }

    suspend fun deleteFolder(folderId: String) {
        val folder = folderDao.getFolderById(folderId)?.toDomain() ?: return
        if (folder.isSystem) return
        // Unassign notes in this folder back to All Notes (null folderId)
        val notes = noteDao.getAllNotesSnapshot().filter { it.folderId == folderId }
        for (entity in notes) {
            val domain = NoteJsonMapper.toDomain(entity)
            noteDao.upsert(
                NoteJsonMapper.toEntity(
                    domain.copy(folderId = null, updatedAt = System.currentTimeMillis(), isDirty = true)
                )
            )
        }
        folderDao.upsert(
            folder.copy(
                isDeleted = true,
                updatedAt = System.currentTimeMillis(),
                isDirty = true
            ).toEntity()
        )
        syncRepository.enqueueBackgroundSync()
    }

    suspend fun importBackupData(folders: List<Folder>, notes: List<Note>) {
        val now = System.currentTimeMillis()
        folderDao.upsertAll(folders.map { it.copy(updatedAt = now, isDirty = true).toEntity() })
        noteDao.upsertAll(notes.map { NoteJsonMapper.toEntity(it.copy(updatedAt = now, isDirty = true)) })
        syncRepository.enqueueBackgroundSync()
    }

    suspend fun clearLocalDataOnLogout() {
        noteDao.deleteAll()
        folderDao.deleteAll()
        pendingSyncDao.deleteAll()
    }

    companion object {
        fun newId(prefix: String): String =
            "${prefix}_" + UUID.randomUUID().toString().replace("-", "").take(28)
    }
}
