package com.papernote.app.data.local

import com.papernote.app.domain.model.AttachmentRef
import com.papernote.app.domain.model.ChecklistItem
import com.papernote.app.domain.model.Note
import com.papernote.app.domain.model.RichSpan
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object NoteJsonMapper {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun toDomain(entity: NoteEntity): Note {
        val spans = runCatching { json.decodeFromString<List<RichSpan>>(entity.richSpansJson) }.getOrDefault(emptyList())
        val checklist = runCatching { json.decodeFromString<List<ChecklistItem>>(entity.checklistJson) }.getOrDefault(emptyList())
        val attachments = runCatching { json.decodeFromString<List<AttachmentRef>>(entity.attachmentsJson) }.getOrDefault(emptyList())
        val labels = runCatching { json.decodeFromString<List<String>>(entity.labelsJson) }.getOrDefault(emptyList())
        return entity.toDomain(spans, checklist, attachments, labels)
    }

    fun toEntity(note: Note): NoteEntity = NoteEntity(
        id = note.id,
        folderId = note.folderId,
        title = note.title,
        content = note.content,
        richSpansJson = json.encodeToString(note.richSpans),
        checklistJson = json.encodeToString(note.checklist),
        attachmentsJson = json.encodeToString(note.attachments),
        labelsJson = json.encodeToString(note.labels),
        colorKey = note.color.key,
        isPinned = note.isPinned,
        isLocked = note.isLocked,
        isChecklistMode = note.isChecklistMode,
        reminderAt = note.reminderAt,
        isTrashed = note.isTrashed,
        trashedAt = note.trashedAt,
        createdAt = note.createdAt,
        updatedAt = note.updatedAt,
        isDirty = note.isDirty
    )
}
