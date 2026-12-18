package com.papernote.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papernote.app.backup.BackupManager
import com.papernote.app.data.local.PreferencesManager
import com.papernote.app.data.remote.AppwriteAuthRepository
import com.papernote.app.data.remote.AppwriteClientManager
import com.papernote.app.data.remote.AppwriteSyncRepository
import com.papernote.app.data.repository.NoteRepository
import com.papernote.app.domain.model.AppwriteConfig
import com.papernote.app.domain.model.AttachmentType
import com.papernote.app.domain.model.Folder
import com.papernote.app.domain.model.LayoutMode
import com.papernote.app.domain.model.Note
import com.papernote.app.domain.model.NoteColor
import com.papernote.app.domain.model.SmartFolder
import com.papernote.app.domain.model.SyncStatusInfo
import com.papernote.app.domain.model.ThemeMode
import com.papernote.app.domain.model.UserSession
import com.papernote.app.reminder.ReminderScheduler
import com.papernote.app.security.SecurityHelper
import com.papernote.app.update.AppReleaseInfo
import com.papernote.app.update.AppUpdateManager
import com.papernote.app.update.UpdateUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FolderFilter {
    data class Smart(val folder: SmartFolder) : FolderFilter
    data class Custom(val folderId: String) : FolderFilter
}

enum class AttachmentFilter(val label: String) {
    IMAGES("Images"),
    AUDIO("Voice Memos"),
    DRAWINGS("Drawings"),
    CHECKLISTS("Checklists"),
    LOCKED("Locked")
}

data class HomeUiState(
    val notes: List<Note> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val folderFilter: FolderFilter = FolderFilter.Smart(SmartFolder.ALL_NOTES),
    val searchQuery: String = "",
    val selectedColor: NoteColor? = null,
    val selectedLabel: String? = null,
    val selectedAttachmentFilter: AttachmentFilter? = null,
    val allLabels: List<String> = emptyList(),
    val allNotesCount: Int = 0,
    val pinnedCount: Int = 0,
    val trashCount: Int = 0,
    val folderCounts: Map<String, Int> = emptyMap(),
    val layoutMode: LayoutMode = LayoutMode.GRID
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: NoteRepository,
    private val authRepository: AppwriteAuthRepository,
    private val syncRepository: AppwriteSyncRepository,
    private val clientManager: AppwriteClientManager,
    private val preferencesManager: PreferencesManager,
    private val backupManager: BackupManager,
    private val reminderScheduler: ReminderScheduler,
    private val appUpdateManager: AppUpdateManager
) : ViewModel() {

    private val _folderFilter = MutableStateFlow<FolderFilter>(FolderFilter.Smart(SmartFolder.ALL_NOTES))
    private val _searchQuery = MutableStateFlow("")
    private val _selectedColor = MutableStateFlow<NoteColor?>(null)
    private val _selectedLabel = MutableStateFlow<String?>(null)
    private val _selectedAttachmentFilter = MutableStateFlow<AttachmentFilter?>(null)

    private val _selectedNoteIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedNoteIds: StateFlow<Set<String>> = _selectedNoteIds.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    val userSession: StateFlow<UserSession> = authRepository.userSessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val themeMode: StateFlow<ThemeMode> = preferencesManager.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val appwriteConfig: StateFlow<AppwriteConfig> = preferencesManager.appwriteConfigFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppwriteConfig("", "", "", "", "", "")
        )

    val syncStatus: StateFlow<SyncStatusInfo> = syncRepository.syncStatus

    val lastSyncedAt: StateFlow<Long> = preferencesManager.lastSyncedAtFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val hasPin: StateFlow<Boolean> = preferencesManager.hasPinFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val biometricEnabled: StateFlow<Boolean> = preferencesManager.biometricEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val updateState: StateFlow<UpdateUiState> = appUpdateManager.state

    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.observeActiveNotes(),
        repository.observeTrashedNotes(),
        repository.observeFolders(),
        preferencesManager.layoutModeFlow,
        combine(
            _folderFilter,
            _searchQuery,
            _selectedColor,
            _selectedLabel,
            _selectedAttachmentFilter
        ) { folderFilter, query, color, label, attFilter ->
            FilterTuple(folderFilter, query, color, label, attFilter)
        }
    ) { activeNotes, trashedNotes, folders, layoutMode, filters ->
        val folderMap = folders.associateBy { it.id }
        val baseNotes = when (val ff = filters.folderFilter) {
            is FolderFilter.Smart -> when (ff.folder) {
                SmartFolder.ALL_NOTES -> activeNotes
                SmartFolder.PINNED -> activeNotes.filter { it.isPinned }
                SmartFolder.RECENTLY_DELETED -> trashedNotes
            }
            is FolderFilter.Custom -> activeNotes.filter { it.folderId == ff.folderId }
        }

        val queryLower = filters.query.trim().lowercase()
        val filtered = baseNotes.filter { note ->
            val matchesQuery = if (queryLower.isEmpty()) {
                true
            } else {
                val folderName = note.folderId?.let { folderMap[it]?.name } ?: ""
                note.title.lowercase().contains(queryLower) ||
                    (!note.isLocked && note.content.lowercase().contains(queryLower)) ||
                    (!note.isLocked && note.checklist.any { it.text.lowercase().contains(queryLower) }) ||
                    note.labels.any { it.lowercase().contains(queryLower) } ||
                    note.color.label.lowercase().contains(queryLower) ||
                    folderName.lowercase().contains(queryLower)
            }
            val matchesColor = filters.color == null || note.color == filters.color
            val matchesLabel = filters.label == null || note.labels.contains(filters.label)
            val matchesAttachment = when (filters.attachmentFilter) {
                null -> true
                AttachmentFilter.IMAGES -> note.attachments.any { it.type == AttachmentType.IMAGE }
                AttachmentFilter.AUDIO -> note.attachments.any { it.type == AttachmentType.AUDIO }
                AttachmentFilter.DRAWINGS -> note.attachments.any { it.type == AttachmentType.DRAWING }
                AttachmentFilter.CHECKLISTS -> note.checklist.isNotEmpty() || note.isChecklistMode
                AttachmentFilter.LOCKED -> note.isLocked
            }
            matchesQuery && matchesColor && matchesLabel && matchesAttachment
        }

        val countsByFolder = activeNotes
            .mapNotNull { it.folderId }
            .groupingBy { it }
            .eachCount()

        val allLabels = activeNotes.flatMap { it.labels }.distinct().sorted()

        HomeUiState(
            notes = filtered,
            folders = folders,
            folderFilter = filters.folderFilter,
            searchQuery = filters.query,
            selectedColor = filters.color,
            selectedLabel = filters.label,
            selectedAttachmentFilter = filters.attachmentFilter,
            allLabels = allLabels,
            allNotesCount = activeNotes.size,
            pinnedCount = activeNotes.count { it.isPinned },
            trashCount = trashedNotes.size,
            folderCounts = countsByFolder,
            layoutMode = layoutMode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private data class FilterTuple(
        val folderFilter: FolderFilter,
        val query: String,
        val color: NoteColor?,
        val label: String?,
        val attachmentFilter: AttachmentFilter?
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultFolders()
            val session = authRepository.verifyActiveSession()
            if (session.isLoggedIn) {
                syncRepository.syncAll()
            }
            appUpdateManager.checkForUpdates(silent = true)
        }
    }

    fun selectFolder(filter: FolderFilter) {
        _folderFilter.value = filter
        _selectedNoteIds.value = emptySet()
    }

    fun toggleNoteSelection(noteId: String) {
        val current = _selectedNoteIds.value
        _selectedNoteIds.value = if (current.contains(noteId)) current - noteId else current + noteId
    }

    fun selectAllVisibleNotes() {
        val visibleIds = homeUiState.value.notes.map { it.id }.toSet()
        _selectedNoteIds.value = if (_selectedNoteIds.value.size == visibleIds.size && visibleIds.isNotEmpty()) {
            emptySet()
        } else {
            visibleIds
        }
    }

    fun clearSelection() {
        _selectedNoteIds.value = emptySet()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleColorFilter(color: NoteColor) {
        _selectedColor.value = if (_selectedColor.value == color) null else color
    }

    fun toggleLabelFilter(label: String) {
        _selectedLabel.value = if (_selectedLabel.value == label) null else label
    }

    fun toggleAttachmentFilter(filter: AttachmentFilter) {
        _selectedAttachmentFilter.value = if (_selectedAttachmentFilter.value == filter) null else filter
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedColor.value = null
        _selectedLabel.value = null
        _selectedAttachmentFilter.value = null
    }

    fun toggleLayoutMode() {
        viewModelScope.launch {
            val current = homeUiState.value.layoutMode
            val next = if (current == LayoutMode.GRID) LayoutMode.LIST else LayoutMode.GRID
            preferencesManager.setLayoutMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val session = preferencesManager.getUserSession()
            if (!session.isLoggedIn) {
                _toastEvents.tryEmit("Sign in to Appwrite Cloud to sync")
                return@launch
            }
            val result = syncRepository.syncAll()
            if (result.isSuccess) {
                _toastEvents.tryEmit("Synced with Appwrite Cloud")
            } else {
                _toastEvents.tryEmit("Sync error: ${result.exceptionOrNull()?.message ?: "Offline"}")
            }
        }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = authRepository.login(email, password)
            _authLoading.value = false
            res.onSuccess {
                syncRepository.syncAll()
                _toastEvents.tryEmit("Signed in & restoring notes...")
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "Login failed"
            }
        }
    }

    fun signUp(name: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = authRepository.signUp(name, email, password)
            _authLoading.value = false
            res.onSuccess {
                syncRepository.syncAll()
                _toastEvents.tryEmit("Account created & synced!")
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "Registration failed"
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun logout(clearLocalCache: Boolean = false) {
        viewModelScope.launch {
            authRepository.logout()
            if (clearLocalCache) {
                repository.clearLocalDataOnLogout()
            }
            _toastEvents.tryEmit("Signed out")
        }
    }

    fun updateAppwriteConfig(config: AppwriteConfig) {
        viewModelScope.launch {
            preferencesManager.updateAppwriteConfig(config)
            clientManager.invalidate()
            _toastEvents.tryEmit("Appwrite Cloud Settings saved")
        }
    }

    fun resetAppwriteConfig() {
        viewModelScope.launch {
            preferencesManager.resetAppwriteConfigToDefaults()
            clientManager.invalidate()
            _toastEvents.tryEmit("Reset to BuildConfig defaults")
        }
    }

    fun createFolder(name: String, colorHex: String = "#F59E0B") {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val nextOrder = (homeUiState.value.folders.maxOfOrNull { it.sortOrder } ?: 1) + 1
            repository.saveFolder(
                Folder(
                    id = NoteRepository.newId("fld"),
                    name = clean,
                    colorHex = colorHex,
                    sortOrder = nextOrder,
                    isSystem = false
                )
            )
        }
    }

    fun renameFolder(folder: Folder, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.saveFolder(folder.copy(name = clean))
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            if ((_folderFilter.value as? FolderFilter.Custom)?.folderId == folderId) {
                _folderFilter.value = FolderFilter.Smart(SmartFolder.ALL_NOTES)
            }
            repository.deleteFolder(folderId)
        }
    }

    fun togglePin(noteId: String) {
        viewModelScope.launch { repository.togglePin(noteId) }
    }

    fun moveToTrash(noteId: String) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(noteId)
            repository.moveToTrash(noteId)
            _toastEvents.tryEmit("Moved to Recently Deleted")
        }
    }

    fun restoreFromTrash(noteId: String) {
        viewModelScope.launch {
            repository.restoreFromTrash(noteId)
            _toastEvents.tryEmit("Note restored")
        }
    }

    fun deleteForever(noteId: String) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(noteId)
            repository.deleteForever(noteId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            _toastEvents.tryEmit("Trash emptied")
        }
    }

    fun moveNoteToFolder(note: Note, folderId: String?) {
        viewModelScope.launch {
            repository.saveNote(note.copy(folderId = folderId))
        }
    }

    fun bulkTogglePin() {
        val ids = _selectedNoteIds.value
        if (ids.isEmpty()) return
        val selectedNotes = homeUiState.value.notes.filter { ids.contains(it.id) }
        val targetPinned = !selectedNotes.all { it.isPinned }
        viewModelScope.launch {
            repository.bulkSetPinned(ids, targetPinned)
            _selectedNoteIds.value = emptySet()
            _toastEvents.tryEmit(
                if (targetPinned) "Pinned ${ids.size} note(s)" else "Unpinned ${ids.size} note(s)"
            )
        }
    }

    fun bulkSetColor(color: NoteColor) {
        val ids = _selectedNoteIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.bulkSetColor(ids, color)
            _selectedNoteIds.value = emptySet()
            _toastEvents.tryEmit("Updated color for ${ids.size} note(s)")
        }
    }

    fun bulkMoveToFolder(folderId: String?, folderName: String) {
        val ids = _selectedNoteIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.bulkMoveToFolder(ids, folderId)
            _selectedNoteIds.value = emptySet()
            _toastEvents.tryEmit("Moved ${ids.size} note(s) to $folderName")
        }
    }

    fun bulkMoveToTrash() {
        val ids = _selectedNoteIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { reminderScheduler.cancelReminder(it) }
            repository.bulkMoveToTrash(ids)
            _selectedNoteIds.value = emptySet()
            _toastEvents.tryEmit("Moved ${ids.size} note(s) to Recently Deleted")
        }
    }

    fun bulkRestoreFromTrash() {
        val ids = _selectedNoteIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.bulkRestoreFromTrash(ids)
            _selectedNoteIds.value = emptySet()
            _toastEvents.tryEmit("Restored ${ids.size} note(s)")
        }
    }

    fun bulkDeleteForever() {
        val ids = _selectedNoteIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { reminderScheduler.cancelReminder(it) }
            repository.bulkDeleteForever(ids)
            _selectedNoteIds.value = emptySet()
            _toastEvents.tryEmit("Permanently deleted ${ids.size} note(s)")
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            val salt = SecurityHelper.generateSalt()
            val hash = SecurityHelper.hashPin(pin, salt)
            preferencesManager.savePin(hash, salt)
            _toastEvents.tryEmit("App PIN saved")
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            preferencesManager.clearPin()
            _toastEvents.tryEmit("App PIN removed")
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val creds = preferencesManager.getPinCredentials() ?: return false
        return SecurityHelper.verifyPin(pin, creds.first, creds.second)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setBiometricEnabled(enabled) }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportJsonToUri(uri)
                .onSuccess { count -> _toastEvents.tryEmit("Exported $count notes to JSON") }
                .onFailure { _toastEvents.tryEmit("Export failed: ${it.message}") }
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            backupManager.importJsonFromUri(uri)
                .onSuccess { count -> _toastEvents.tryEmit("Imported $count notes") }
                .onFailure { _toastEvents.tryEmit("Import failed: ${it.message}") }
        }
    }

    fun exportMarkdownZip(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportMarkdownZipToUri(uri)
                .onSuccess { count -> _toastEvents.tryEmit("Exported $count notes to Markdown ZIP") }
                .onFailure { _toastEvents.tryEmit("ZIP export failed: ${it.message}") }
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            appUpdateManager.checkForUpdates(silent = false)
        }
    }

    fun downloadAndInstallUpdate(release: AppReleaseInfo) {
        viewModelScope.launch {
            appUpdateManager.downloadAndInstall(release)
        }
    }

    fun installDownloadedApk(apkFile: File) {
        appUpdateManager.launchInstaller(apkFile)
    }

    fun canInstallPackages(): Boolean = appUpdateManager.canRequestPackageInstalls()

    fun dismissUpdatePrompt() {
        appUpdateManager.dismissPrompt()
    }
}
