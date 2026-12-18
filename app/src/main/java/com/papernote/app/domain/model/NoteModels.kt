package com.papernote.app.domain.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class NoteColor(
    val key: String,
    val label: String,
    val lightColor: Color,
    val darkColor: Color
) {
    DEFAULT("DEFAULT", "Paper", Color(0xFFFFFFFF), Color(0xFF1E1E1E)),
    WARM_AMBER("WARM_AMBER", "Amber", Color(0xFFFEF3C7), Color(0xFF332811)),
    SAGE("SAGE", "Sage", Color(0xFFDCFCE7), Color(0xFF142B1D)),
    SKY("SKY", "Sky", Color(0xFFE0F2FE), Color(0xFF122638)),
    ROSE("ROSE", "Rose", Color(0xFFFFE4E6), Color(0xFF351720)),
    LAVENDER("LAVENDER", "Lavender", Color(0xFFF3E8FF), Color(0xFF281A38)),
    SAND("SAND", "Sand", Color(0xFFF5EFE6), Color(0xFF292520));

    companion object {
        fun fromKey(key: String?): NoteColor = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

@Serializable
data class ChecklistItem(
    val id: String,
    val text: String,
    val isChecked: Boolean = false,
    val order: Int = 0
)

@Serializable
enum class AttachmentType {
    IMAGE, AUDIO, DRAWING
}

@Serializable
data class AttachmentRef(
    val id: String,
    val type: AttachmentType,
    val fileId: String = "",
    val localPath: String = "",
    val fileName: String,
    val mimeType: String,
    val durationMs: Long = 0L
)

@Serializable
enum class FormatStyle {
    BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, H1, H2, BULLET, NUMBERED
}

@Serializable
data class RichSpan(
    val start: Int,
    val end: Int,
    val style: FormatStyle
)

@Serializable
data class Note(
    val id: String,
    val folderId: String? = null,
    val title: String = "",
    val content: String = "",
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
    val isDirty: Boolean = true
)

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val iconName: String = "folder",
    val colorHex: String = "#F59E0B",
    val sortOrder: Int = 0,
    val isSystem: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isDirty: Boolean = true
)

enum class SmartFolder(val id: String, val label: String) {
    ALL_NOTES("smart_all", "All Notes"),
    PINNED("smart_pinned", "Pinned"),
    RECENTLY_DELETED("smart_trash", "Recently Deleted")
}

data class AppwriteConfig(
    val endpoint: String,
    val projectId: String,
    val databaseId: String,
    val foldersCollectionId: String,
    val notesCollectionId: String,
    val bucketId: String
)

data class UserSession(
    val userId: String = "",
    val email: String = "",
    val name: String = "",
    val isLoggedIn: Boolean = false
)

enum class SyncState {
    IDLE, SYNCING, SUCCESS, ERROR
}

data class SyncStatusInfo(
    val state: SyncState = SyncState.IDLE,
    val message: String? = null,
    val lastSyncedAt: Long = 0L
)

enum class ThemeMode {
    SYSTEM, LIGHT, OLED_DARK
}

enum class LayoutMode {
    GRID, LIST
}

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val folders: List<Folder> = emptyList(),
    val notes: List<Note> = emptyList()
)
