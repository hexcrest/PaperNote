package com.papernote.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.papernote.app.domain.model.AttachmentRef
import com.papernote.app.domain.model.ChecklistItem
import com.papernote.app.domain.model.Note
import com.papernote.app.domain.model.NoteColor
import com.papernote.app.domain.model.RichSpan

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val folderId: String?,
    val title: String,
    val content: String,
    val richSpansJson: String,
    val checklistJson: String,
    val attachmentsJson: String,
    val labelsJson: String,
    val colorKey: String,
    val isPinned: Boolean,
    val isLocked: Boolean,
    val isChecklistMode: Boolean,
    val reminderAt: Long?,
    val isTrashed: Boolean,
    val trashedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val isDirty: Boolean
) {
    fun toDomain(
        richSpans: List<RichSpan>,
        checklist: List<ChecklistItem>,
        attachments: List<AttachmentRef>,
        labels: List<String>
    ): Note = Note(
        id = id,
        folderId = folderId,
        title = title,
        content = content,
        richSpans = richSpans,
        checklist = checklist,
        attachments = attachments,
        labels = labels,
        color = NoteColor.fromKey(colorKey),
        isPinned = isPinned,
        isLocked = isLocked,
        isChecklistMode = isChecklistMode,
        reminderAt = reminderAt,
        isTrashed = isTrashed,
        trashedAt = trashedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDirty = isDirty
    )
}
