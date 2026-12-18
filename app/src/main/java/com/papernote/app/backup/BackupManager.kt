package com.papernote.app.backup

import android.content.Context
import android.net.Uri
import com.papernote.app.data.local.NoteJsonMapper
import com.papernote.app.data.repository.NoteRepository
import com.papernote.app.domain.model.BackupPayload
import com.papernote.app.domain.model.Note
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.BufferedOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: NoteRepository
) {
    suspend fun exportJsonToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val folders = repository.getAllFoldersSnapshot()
            val notes = repository.getAllNotesSnapshot()
            val payload = BackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                folders = folders,
                notes = notes
            )
            val jsonString = NoteJsonMapper.json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonString.toByteArray(Charsets.UTF_8))
            } ?: error("Cannot open output stream")
            notes.size
        }
    }

    suspend fun importJsonFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Cannot open backup file")
            val payload = NoteJsonMapper.json.decodeFromString<BackupPayload>(raw)
            repository.importBackupData(payload.folders, payload.notes)
            payload.notes.size
        }
    }

    suspend fun exportMarkdownZipToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val notes = repository.getAllNotesSnapshot().filter { !it.isTrashed }
            val foldersById = repository.getAllFoldersSnapshot().associateBy { it.id }
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

            context.contentResolver.openOutputStream(uri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zip ->
                    val usedNames = mutableSetOf<String>()
                    for (note in notes) {
                        val folderPrefix = note.folderId
                            ?.let { foldersById[it]?.name }
                            ?.let { sanitizeFileName(it) + "/" }
                            ?: ""
                        val baseTitle = sanitizeFileName(note.title.ifBlank { "Untitled_${note.id.take(6)}" })
                        var entryName = "$folderPrefix$baseTitle.md"
                        var counter = 1
                        while (!usedNames.add(entryName)) {
                            entryName = "$folderPrefix${baseTitle}_$counter.md"
                            counter++
                        }

                        val md = buildMarkdown(note, foldersById[note.folderId]?.name, dateFormat)
                        zip.putNextEntry(ZipEntry(entryName))
                        zip.write(md.toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                }
            } ?: error("Cannot open zip output stream")
            notes.size
        }
    }

    private fun buildMarkdown(note: Note, folderName: String?, dateFormat: SimpleDateFormat): String {
        return buildString {
            append("# ").append(note.title.ifBlank { "Untitled Note" }).append("\n\n")
            if (!folderName.isNullOrBlank()) {
                append("**Folder:** ").append(folderName).append("  \n")
            }
            if (note.labels.isNotEmpty()) {
                append("**Labels:** ").append(note.labels.joinToString(" ") { "#$it" }).append("  \n")
            }
            append("**Updated:** ").append(dateFormat.format(Date(note.updatedAt))).append("\n\n")
            if (note.content.isNotBlank()) {
                append(note.content).append("\n\n")
            }
            if (note.checklist.isNotEmpty()) {
                append("## Checklist\n")
                note.checklist.sortedWith(compareBy({ it.isChecked }, { it.order })).forEach { item ->
                    val box = if (item.isChecked) "[x]" else "[ ]"
                    append("- $box ${item.text}\n")
                }
                append("\n")
            }
        }
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().take(60).ifBlank { "Note" }
    }
}
