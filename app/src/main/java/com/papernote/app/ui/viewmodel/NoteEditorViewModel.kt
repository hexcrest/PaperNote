package com.papernote.app.ui.viewmodel

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papernote.app.data.repository.NoteRepository
import com.papernote.app.domain.model.AttachmentRef
import com.papernote.app.domain.model.ChecklistItem
import com.papernote.app.domain.model.FormatStyle
import com.papernote.app.domain.model.Note
import com.papernote.app.domain.model.NoteColor
import com.papernote.app.domain.model.RichSpan
import com.papernote.app.reminder.ReminderScheduler
import com.papernote.app.ui.components.RichTextEditorHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NoteEditorState(
    val noteId: String = "",
    val folderId: String? = null,
    val title: String = "",
    val bodyValue: TextFieldValue = TextFieldValue(""),
    val richSpans: List<RichSpan> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val attachments: List<AttachmentRef> = emptyList(),
    val labels: List<String> = emptyList(),
    val color: NoteColor = NoteColor.DEFAULT,
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val isChecklistMode: Boolean = false,
    val reminderAt: Long? = null,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isLoaded: Boolean = false,
    val isNewNote: Boolean = true
)

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    private val repository: NoteRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _state = MutableStateFlow(NoteEditorState())
    val state: StateFlow<NoteEditorState> = _state.asStateFlow()

    fun loadNote(noteId: String?, defaultFolderId: String?, startChecklist: Boolean = false) {
        viewModelScope.launch {
            if (noteId == null || noteId == "new") {
                val now = System.currentTimeMillis()
                val newId = NoteRepository.newId("note")
                _state.value = NoteEditorState(
                    noteId = newId,
                    folderId = defaultFolderId,
                    isChecklistMode = startChecklist,
                    checklist = if (startChecklist) {
                        listOf(ChecklistItem(id = NoteRepository.newId("chk"), text = "", order = 0))
                    } else emptyList(),
                    createdAt = now,
                    updatedAt = now,
                    isLoaded = true,
                    isNewNote = true
                )
            } else {
                val existing = repository.getNoteById(noteId)
                if (existing != null) {
                    _state.value = NoteEditorState(
                        noteId = existing.id,
                        folderId = existing.folderId,
                        title = existing.title,
                        bodyValue = TextFieldValue(existing.content, TextRange(existing.content.length)),
                        richSpans = existing.richSpans,
                        checklist = sortChecklist(existing.checklist),
                        attachments = existing.attachments,
                        labels = existing.labels,
                        color = existing.color,
                        isPinned = existing.isPinned,
                        isLocked = existing.isLocked,
                        isChecklistMode = existing.isChecklistMode,
                        reminderAt = existing.reminderAt,
                        isTrashed = existing.isTrashed,
                        trashedAt = existing.trashedAt,
                        createdAt = existing.createdAt,
                        updatedAt = existing.updatedAt,
                        isLoaded = true,
                        isNewNote = false
                    )
                }
            }
        }
    }

    fun updateTitle(title: String) {
        _state.value = _state.value.copy(title = title)
    }

    fun updateBody(newValue: TextFieldValue) {
        val current = _state.value
        val adjustedSpans = RichTextEditorHelper.adjustSpansForTextChange(
            oldText = current.bodyValue.text,
            newText = newValue.text,
            spans = current.richSpans
        )
        _state.value = current.copy(
            bodyValue = newValue,
            richSpans = adjustedSpans
        )
    }

    fun applyFormatStyle(style: FormatStyle) {
        val current = _state.value
        if (style == FormatStyle.BULLET || style == FormatStyle.NUMBERED) {
            val updatedValue = RichTextEditorHelper.insertListPrefix(
                current.bodyValue,
                numbered = (style == FormatStyle.NUMBERED)
            )
            updateBody(updatedValue)
            return
        }
        val updatedSpans = RichTextEditorHelper.toggleStyleSpan(
            text = current.bodyValue.text,
            selection = current.bodyValue.selection,
            style = style,
            currentSpans = current.richSpans
        )
        _state.value = current.copy(richSpans = updatedSpans)
    }

    fun toggleChecklistMode() {
        val current = _state.value
        val nextMode = !current.isChecklistMode
        val items = if (nextMode && current.checklist.isEmpty()) {
            val lines = current.bodyValue.text.lines().filter { it.isNotBlank() }
            if (lines.isNotEmpty()) {
                lines.mapIndexed { idx, line ->
                    ChecklistItem(id = NoteRepository.newId("chk"), text = line.trim(), order = idx)
                }
            } else {
                listOf(ChecklistItem(id = NoteRepository.newId("chk"), text = "", order = 0))
            }
        } else current.checklist

        _state.value = current.copy(
            isChecklistMode = nextMode,
            checklist = sortChecklist(items)
        )
    }

    fun addChecklistItem(text: String = "") {
        val current = _state.value
        val nextOrder = (current.checklist.maxOfOrNull { it.order } ?: -1) + 1
        val item = ChecklistItem(
            id = NoteRepository.newId("chk"),
            text = text,
            isChecked = false,
            order = nextOrder
        )
        _state.value = current.copy(
            isChecklistMode = true,
            checklist = sortChecklist(current.checklist + item)
        )
    }

    fun updateChecklistItemText(itemId: String, text: String) {
        val current = _state.value
        _state.value = current.copy(
            checklist = current.checklist.map {
                if (it.id == itemId) it.copy(text = text) else it
            }
        )
    }

    fun toggleChecklistItem(itemId: String) {
        val current = _state.value
        val updated = current.checklist.map {
            if (it.id == itemId) it.copy(isChecked = !it.isChecked) else it
        }
        _state.value = current.copy(checklist = sortChecklist(updated))
    }

    fun removeChecklistItem(itemId: String) {
        val current = _state.value
        _state.value = current.copy(
            checklist = current.checklist.filterNot { it.id == itemId }
        )
    }

    fun addAttachment(attachment: AttachmentRef) {
        val current = _state.value
        _state.value = current.copy(attachments = current.attachments + attachment)
    }

    fun removeAttachment(attachmentId: String) {
        val current = _state.value
        _state.value = current.copy(
            attachments = current.attachments.filterNot { it.id == attachmentId }
        )
    }

    fun setColor(color: NoteColor) {
        _state.value = _state.value.copy(color = color)
    }

    fun setFolder(folderId: String?) {
        _state.value = _state.value.copy(folderId = folderId)
    }

    fun addLabel(raw: String) {
        val clean = raw.trim().removePrefix("#").replace(" ", "_")
        if (clean.isBlank()) return
        val current = _state.value
        if (!current.labels.contains(clean)) {
            _state.value = current.copy(labels = current.labels + clean)
        }
    }

    fun removeLabel(label: String) {
        val current = _state.value
        _state.value = current.copy(labels = current.labels - label)
    }

    fun togglePin() {
        _state.value = _state.value.copy(isPinned = !_state.value.isPinned)
    }

    fun toggleLock() {
        _state.value = _state.value.copy(isLocked = !_state.value.isLocked)
    }

    fun setReminder(triggerAtMillis: Long?) {
        val current = _state.value
        _state.value = current.copy(reminderAt = triggerAtMillis)
        if (triggerAtMillis != null && triggerAtMillis > System.currentTimeMillis()) {
            reminderScheduler.scheduleReminder(
                noteId = current.noteId,
                title = current.title,
                preview = current.bodyValue.text.take(120),
                triggerAtMillis = triggerAtMillis
            )
        } else {
            reminderScheduler.cancelReminder(current.noteId)
        }
    }

    fun saveNow(onDone: () -> Unit = {}) {
        val current = _state.value
        if (!current.isLoaded) {
            onDone()
            return
        }
        val isEmptyNew = current.isNewNote &&
            current.title.isBlank() &&
            current.bodyValue.text.isBlank() &&
            current.checklist.all { it.text.isBlank() } &&
            current.attachments.isEmpty()

        if (isEmptyNew) {
            onDone()
            return
        }

        viewModelScope.launch {
            val cleanedChecklist = current.checklist.filter { it.text.isNotBlank() || !it.isChecked }
            val note = Note(
                id = current.noteId,
                folderId = current.folderId,
                title = current.title.trim(),
                content = current.bodyValue.text,
                richSpans = current.richSpans,
                checklist = cleanedChecklist,
                attachments = current.attachments,
                labels = current.labels,
                color = current.color,
                isPinned = current.isPinned,
                isLocked = current.isLocked,
                isChecklistMode = current.isChecklistMode,
                reminderAt = current.reminderAt,
                isTrashed = current.isTrashed,
                trashedAt = current.trashedAt,
                createdAt = current.createdAt,
                updatedAt = System.currentTimeMillis(),
                isDirty = true
            )
            repository.saveNote(note)
            if (note.reminderAt != null && note.reminderAt > System.currentTimeMillis() && !note.isTrashed) {
                reminderScheduler.scheduleReminder(
                    noteId = note.id,
                    title = note.title,
                    preview = note.content.take(120),
                    triggerAtMillis = note.reminderAt
                )
            }
            _state.value = current.copy(isNewNote = false)
            onDone()
        }
    }

    private fun sortChecklist(items: List<ChecklistItem>): List<ChecklistItem> {
        return items.sortedWith(compareBy<ChecklistItem> { it.isChecked }.thenBy { it.order })
    }
}
