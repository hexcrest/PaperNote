package com.papernote.app.data.remote

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.papernote.app.data.local.FolderDao
import com.papernote.app.data.local.FolderEntity
import com.papernote.app.data.local.NoteDao
import com.papernote.app.data.local.NoteJsonMapper
import com.papernote.app.data.local.PendingSyncDao
import com.papernote.app.data.local.PreferencesManager
import com.papernote.app.domain.model.AttachmentRef
import com.papernote.app.domain.model.SyncState
import com.papernote.app.domain.model.SyncStatusInfo
import com.papernote.app.worker.NoteSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import io.appwrite.ID
import io.appwrite.Permission
import io.appwrite.Query
import io.appwrite.Role
import io.appwrite.exceptions.AppwriteException
import io.appwrite.models.InputFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppwriteSyncRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clientManager: AppwriteClientManager,
    private val preferencesManager: PreferencesManager,
    private val noteDao: NoteDao,
    private val folderDao: FolderDao,
    private val pendingSyncDao: PendingSyncDao
) {
    private val syncMutex = Mutex()

    private val _syncStatus = MutableStateFlow(SyncStatusInfo())
    val syncStatus: StateFlow<SyncStatusInfo> = _syncStatus.asStateFlow()

    fun enqueueBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<NoteSyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "papernote_cloud_sync",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    suspend fun syncAll(): Result<Unit> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val session = preferencesManager.getUserSession()
            if (!session.isLoggedIn || session.userId.isBlank()) {
                return@withContext Result.success(Unit)
            }

            _syncStatus.value = _syncStatus.value.copy(state = SyncState.SYNCING, message = "Syncing with Appwrite...")

            return@withContext try {
                val services = clientManager.getServices()
                val cfg = services.config
                val userId = session.userId
                val userPermissions = listOf(
                    Permission.read(Role.user(userId)),
                    Permission.update(Role.user(userId)),
                    Permission.delete(Role.user(userId))
                )

                // 1. Purge notes trashed for more than 30 days
                val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
                val expiredNotes = noteDao.getExpiredTrashedNotes(thirtyDaysAgo)
                for (expired in expiredNotes) {
                    noteDao.deleteById(expired.id)
                    runCatching {
                        services.databases.deleteDocument(cfg.databaseId, cfg.notesCollectionId, expired.id)
                    }
                }

                // 2. Process queued remote deletions
                val pendingOps = pendingSyncDao.getAll()
                for (op in pendingOps) {
                    if (op.action == "DELETE") {
                        val deletedOk = runCatching {
                            when (op.entityType) {
                                "NOTE" -> services.databases.deleteDocument(cfg.databaseId, cfg.notesCollectionId, op.entityId)
                                "FOLDER" -> services.databases.deleteDocument(cfg.databaseId, cfg.foldersCollectionId, op.entityId)
                                "FILE" -> services.storage.deleteFile(cfg.bucketId, op.entityId)
                            }
                        }.recoverCatching { err ->
                            if (err is AppwriteException && err.code == 404) Unit else throw err
                        }
                        if (deletedOk.isSuccess) {
                            pendingSyncDao.deleteById(op.opId)
                        }
                    }
                }

                // 3. Push dirty folders
                val dirtyFolders = folderDao.getDirtyFolders()
                for (folder in dirtyFolders) {
                    val data = mapOf<String, Any?>(
                        "userId" to userId,
                        "name" to folder.name,
                        "iconName" to folder.iconName,
                        "colorHex" to folder.colorHex,
                        "sortOrder" to folder.sortOrder,
                        "isSystem" to folder.isSystem,
                        "createdAt" to folder.createdAt,
                        "updatedAt" to folder.updatedAt,
                        "isDeleted" to folder.isDeleted
                    )
                    upsertDocument(
                        databases = services.databases,
                        databaseId = cfg.databaseId,
                        collectionId = cfg.foldersCollectionId,
                        documentId = folder.id,
                        data = data,
                        permissions = userPermissions
                    )
                    folderDao.markSynced(folder.id)
                }

                // 4. Upload local attachments & push dirty notes
                val dirtyNotes = noteDao.getDirtyNotes()
                for (entity in dirtyNotes) {
                    val domainNote = NoteJsonMapper.toDomain(entity)
                    val updatedAttachments = domainNote.attachments.map { att ->
                        if (att.fileId.isBlank() && att.localPath.isNotBlank()) {
                            val localFile = File(att.localPath)
                            if (localFile.exists() && localFile.length() > 0L) {
                                val uploaded = services.storage.createFile(
                                    bucketId = cfg.bucketId,
                                    fileId = ID.unique(),
                                    file = InputFile.fromFile(localFile),
                                    permissions = userPermissions
                                )
                                att.copy(fileId = uploaded.id)
                            } else {
                                att
                            }
                        } else {
                            att
                        }
                    }

                    val noteToPush = if (updatedAttachments != domainNote.attachments) {
                        val updated = domainNote.copy(attachments = updatedAttachments, isDirty = false)
                        noteDao.upsert(NoteJsonMapper.toEntity(updated))
                        updated
                    } else {
                        domainNote
                    }

                    val data = mutableMapOf<String, Any?>(
                        "userId" to userId,
                        "folderId" to noteToPush.folderId,
                        "title" to noteToPush.title,
                        "content" to noteToPush.content,
                        "richSpansJson" to NoteJsonMapper.json.encodeToString(noteToPush.richSpans),
                        "checklistJson" to NoteJsonMapper.json.encodeToString(noteToPush.checklist),
                        "attachmentsJson" to NoteJsonMapper.json.encodeToString(noteToPush.attachments),
                        "labelsJson" to NoteJsonMapper.json.encodeToString(noteToPush.labels),
                        "colorKey" to noteToPush.color.key,
                        "isPinned" to noteToPush.isPinned,
                        "isLocked" to noteToPush.isLocked,
                        "isChecklistMode" to noteToPush.isChecklistMode,
                        "reminderAt" to noteToPush.reminderAt,
                        "isTrashed" to noteToPush.isTrashed,
                        "trashedAt" to noteToPush.trashedAt,
                        "createdAt" to noteToPush.createdAt,
                        "updatedAt" to noteToPush.updatedAt
                    )

                    upsertDocument(
                        databases = services.databases,
                        databaseId = cfg.databaseId,
                        collectionId = cfg.notesCollectionId,
                        documentId = noteToPush.id,
                        data = data,
                        permissions = userPermissions
                    )
                    noteDao.markSynced(noteToPush.id)
                }

                // 5. Pull all remote folders (paginated)
                val remoteFolders = fetchAllDocuments(
                    services = services,
                    collectionId = cfg.foldersCollectionId,
                    userId = userId
                )
                for (doc in remoteFolders) {
                    val map = doc.data
                    val remoteUpdatedAt = map.longOr("updatedAt", System.currentTimeMillis())
                    val local = folderDao.getFolderById(doc.id)
                    if (local == null || (!local.isDirty && remoteUpdatedAt >= local.updatedAt)) {
                        folderDao.upsert(
                            FolderEntity(
                                id = doc.id,
                                name = map.strOr("name", "Untitled"),
                                iconName = map.strOr("iconName", "folder"),
                                colorHex = map.strOr("colorHex", "#F59E0B"),
                                sortOrder = map.longOr("sortOrder", 0L).toInt(),
                                isSystem = map.boolOr("isSystem", false),
                                createdAt = map.longOr("createdAt", remoteUpdatedAt),
                                updatedAt = remoteUpdatedAt,
                                isDeleted = map.boolOr("isDeleted", false),
                                isDirty = false
                            )
                        )
                    }
                }

                // 6. Pull all remote notes (paginated) and restore missing attachments
                val remoteNotes = fetchAllDocuments(
                    services = services,
                    collectionId = cfg.notesCollectionId,
                    userId = userId
                )
                val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }

                for (doc in remoteNotes) {
                    val map = doc.data
                    val remoteUpdatedAt = map.longOr("updatedAt", System.currentTimeMillis())
                    val local = noteDao.getNoteById(doc.id)

                    if (local == null || (!local.isDirty && remoteUpdatedAt >= local.updatedAt)) {
                        val rawAttachmentsJson = map.strOr("attachmentsJson", "[]")
                        val remoteAttachments = runCatching {
                            NoteJsonMapper.json.decodeFromString<List<AttachmentRef>>(rawAttachmentsJson)
                        }.getOrDefault(emptyList())

                        val hydratedAttachments = remoteAttachments.map { att ->
                            val targetFile = File(attachmentsDir, "${att.fileId}_${att.fileName}")
                            val localFile = att.localPath.takeIf { it.isNotBlank() }?.let { File(it) }
                            val resolvedPath = when {
                                localFile != null && localFile.exists() -> localFile.absolutePath
                                targetFile.exists() -> targetFile.absolutePath
                                att.fileId.isNotBlank() -> {
                                    runCatching {
                                        val bytes = services.storage.getFileDownload(
                                            bucketId = cfg.bucketId,
                                            fileId = att.fileId
                                        )
                                        targetFile.writeBytes(bytes)
                                        targetFile.absolutePath
                                    }.getOrDefault("")
                                }
                                else -> ""
                            }
                            att.copy(localPath = resolvedPath)
                        }

                        val entity = com.papernote.app.data.local.NoteEntity(
                            id = doc.id,
                            folderId = map.strOrNull("folderId"),
                            title = map.strOr("title", ""),
                            content = map.strOr("content", ""),
                            richSpansJson = map.strOr("richSpansJson", "[]"),
                            checklistJson = map.strOr("checklistJson", "[]"),
                            attachmentsJson = NoteJsonMapper.json.encodeToString(
                                kotlinx.serialization.builtins.ListSerializer(AttachmentRef.serializer()),
                                hydratedAttachments
                            ),
                            labelsJson = map.strOr("labelsJson", "[]"),
                            colorKey = map.strOr("colorKey", "DEFAULT"),
                            isPinned = map.boolOr("isPinned", false),
                            isLocked = map.boolOr("isLocked", false),
                            isChecklistMode = map.boolOr("isChecklistMode", false),
                            reminderAt = map.longOrNull("reminderAt"),
                            isTrashed = map.boolOr("isTrashed", false),
                            trashedAt = map.longOrNull("trashedAt"),
                            createdAt = map.longOr("createdAt", remoteUpdatedAt),
                            updatedAt = remoteUpdatedAt,
                            isDirty = false
                        )
                        noteDao.upsert(entity)
                    }
                }

                val now = System.currentTimeMillis()
                preferencesManager.setLastSyncedAt(now)
                _syncStatus.value = SyncStatusInfo(
                    state = SyncState.SUCCESS,
                    message = "Synced",
                    lastSyncedAt = now
                )
                Result.success(Unit)
            } catch (e: Exception) {
                _syncStatus.value = _syncStatus.value.copy(
                    state = SyncState.ERROR,
                    message = e.message ?: "Sync failed"
                )
                Result.failure(e)
            }
        }
    }

    private suspend fun upsertDocument(
        databases: io.appwrite.services.Databases,
        databaseId: String,
        collectionId: String,
        documentId: String,
        data: Map<String, Any?>,
        permissions: List<String>
    ) {
        try {
            databases.updateDocument(
                databaseId = databaseId,
                collectionId = collectionId,
                documentId = documentId,
                data = data,
                permissions = permissions
            )
        } catch (e: AppwriteException) {
            if (e.code == 404) {
                databases.createDocument(
                    databaseId = databaseId,
                    collectionId = collectionId,
                    documentId = documentId,
                    data = data,
                    permissions = permissions
                )
            } else {
                throw e
            }
        }
    }

    private suspend fun fetchAllDocuments(
        services: AppwriteServices,
        collectionId: String,
        userId: String
    ): List<io.appwrite.models.Document<Map<String, Any>>> {
        val allDocs = mutableListOf<io.appwrite.models.Document<Map<String, Any>>>()
        var offset = 0
        val pageSize = 100
        while (true) {
            val response = services.databases.listDocuments(
                databaseId = services.config.databaseId,
                collectionId = collectionId,
                queries = listOf(
                    Query.equal("userId", userId),
                    Query.limit(pageSize),
                    Query.offset(offset)
                )
            )
            allDocs.addAll(response.documents)
            if (response.documents.size < pageSize) break
            offset += pageSize
        }
        return allDocs
    }

    private fun Map<String, Any>.strOr(key: String, default: String): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any>.strOrNull(key: String): String? =
        (this[key] as? String)?.takeIf { it.isNotBlank() }

    private fun Map<String, Any>.longOr(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any>.longOrNull(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<String, Any>.boolOr(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default
}
