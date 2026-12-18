package com.papernote.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.papernote.app.domain.model.LayoutMode
import com.papernote.app.domain.model.Note
import com.papernote.app.domain.model.NoteColor
import com.papernote.app.domain.model.SmartFolder
import com.papernote.app.domain.model.SyncState
import com.papernote.app.domain.model.SyncStatusInfo
import com.papernote.app.domain.model.ThemeMode
import com.papernote.app.domain.model.UserSession
import com.papernote.app.security.SecurityHelper
import com.papernote.app.ui.components.NoteCard
import com.papernote.app.ui.components.PinDialog
import com.papernote.app.ui.viewmodel.AttachmentFilter
import com.papernote.app.ui.viewmodel.FolderFilter
import com.papernote.app.ui.viewmodel.HomeUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    selectedNoteIds: Set<String>,
    userSession: UserSession,
    syncStatus: SyncStatusInfo,
    themeMode: ThemeMode,
    hasPin: Boolean,
    biometricEnabled: Boolean,
    onSelectFolder: (FolderFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleColorFilter: (NoteColor) -> Unit,
    onToggleLabelFilter: (String) -> Unit,
    onToggleAttachmentFilter: (AttachmentFilter) -> Unit,
    onClearFilters: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onSyncNow: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateNewNote: (String?, Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onBulkTogglePin: () -> Unit,
    onBulkSetColor: (NoteColor) -> Unit,
    onBulkMoveToFolder: (String?, String) -> Unit,
    onBulkMoveToTrash: () -> Unit,
    onBulkRestoreFromTrash: () -> Unit,
    onBulkDeleteForever: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val isSelectionMode = selectedNoteIds.isNotEmpty()
    BackHandler(enabled = isSelectionMode) {
        onClearSelection()
    }

    var showFiltersBar by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showBulkColorDialog by remember { mutableStateOf(false) }
    var showBulkFolderDialog by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var lockedNoteToUnlock by remember { mutableStateOf<Note?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.OLED_DARK -> true
    }

    val isTrashView = uiState.folderFilter == FolderFilter.Smart(SmartFolder.RECENTLY_DELETED)
    val currentTitle = when (val ff = uiState.folderFilter) {
        is FolderFilter.Smart -> ff.folder.label
        is FolderFilter.Custom -> uiState.folders.firstOrNull { it.id == ff.folderId }?.name ?: "Folder"
    }
    val folderNameMap = remember(uiState.folders) {
        uiState.folders.associate { it.id to it.name }
    }

    fun handleNoteClick(note: Note) {
        if (!note.isLocked) {
            onOpenNote(note.id)
            return
        }
        val activity = context as? FragmentActivity
        if (biometricEnabled && activity != null && SecurityHelper.canUseBiometrics(context)) {
            SecurityHelper.authenticateBiometric(
                activity = activity,
                onSuccess = { onOpenNote(note.id) },
                onFallbackPin = {
                    if (hasPin) {
                        pinError = null
                        lockedNoteToUnlock = note
                    } else {
                        onOpenNote(note.id)
                    }
                },
                onError = {
                    if (hasPin) {
                        pinError = null
                        lockedNoteToUnlock = note
                    }
                }
            )
        } else if (hasPin) {
            pinError = null
            lockedNoteToUnlock = note
        } else {
            onOpenNote(note.id)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "PaperNote",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    Text(
                        text = if (userSession.isLoggedIn) userSession.email else "Offline Mode • Tap to Sign In",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .clickable {
                                scope.launch { drawerState.close() }
                                if (userSession.isLoggedIn) onOpenSettings() else onOpenAuth()
                            }
                    )

                    Spacer(Modifier.height(16.dp))

                    NavigationDrawerItem(
                        label = { Text("All Notes") },
                        badge = { Text("${uiState.allNotesCount}") },
                        icon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        selected = uiState.folderFilter == FolderFilter.Smart(SmartFolder.ALL_NOTES),
                        onClick = {
                            onSelectFolder(FolderFilter.Smart(SmartFolder.ALL_NOTES))
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Pinned") },
                        badge = { Text("${uiState.pinnedCount}") },
                        icon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        selected = uiState.folderFilter == FolderFilter.Smart(SmartFolder.PINNED),
                        onClick = {
                            onSelectFolder(FolderFilter.Smart(SmartFolder.PINNED))
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Recently Deleted") },
                        badge = { Text("${uiState.trashCount}") },
                        icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        selected = isTrashView,
                        onClick = {
                            onSelectFolder(FolderFilter.Smart(SmartFolder.RECENTLY_DELETED))
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FOLDERS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New Folder", modifier = Modifier.size(18.dp))
                        }
                    }

                    uiState.folders.forEach { folder ->
                        val icon = when (folder.iconName) {
                            "person" -> Icons.Outlined.Person
                            "work" -> Icons.Outlined.WorkOutline
                            else -> Icons.Outlined.Folder
                        }
                        NavigationDrawerItem(
                            label = { Text(folder.name) },
                            badge = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${uiState.folderCounts[folder.id] ?: 0}")
                                    if (!folder.isSystem) {
                                        IconButton(
                                            onClick = { onDeleteFolder(folder.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Delete folder",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            icon = { Icon(icon, contentDescription = null) },
                            selected = uiState.folderFilter == FolderFilter.Custom(folder.id),
                            onClick = {
                                onSelectFolder(FolderFilter.Custom(folder.id))
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    if (uiState.allLabels.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        Text(
                            text = "LABELS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                        uiState.allLabels.forEach { label ->
                            NavigationDrawerItem(
                                label = { Text("#$label") },
                                icon = { Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null) },
                                selected = uiState.selectedLabel == label,
                                onClick = {
                                    onSelectFolder(FolderFilter.Smart(SmartFolder.ALL_NOTES))
                                    onToggleLabelFilter(label)
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    NavigationDrawerItem(
                        label = { Text("Settings") },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    ) {
        Scaffold(
            floatingActionButton = {
                if (!isTrashView && !isSelectionMode) {
                    val activeFolderId = (uiState.folderFilter as? FolderFilter.Custom)?.folderId
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmallFloatingActionButton(
                            onClick = { onCreateNewNote(activeFolderId, true) },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Icon(Icons.Outlined.CheckBox, contentDescription = "New Checklist")
                        }
                        ExtendedFloatingActionButton(
                            onClick = { onCreateNewNote(activeFolderId, false) },
                            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            text = { Text("New Note") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = padding.calculateBottomPadding())
            ) {
                Crossfade(targetState = isSelectionMode, label = "TopBarMode") { selecting ->
                    if (selecting) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                IconButton(onClick = onClearSelection) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Exit selection")
                                }
                                Text(
                                    text = "${selectedNoteIds.size} selected",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onSelectAll) {
                                    Icon(Icons.Outlined.SelectAll, contentDescription = "Select all")
                                }
                                if (!isTrashView) {
                                    IconButton(onClick = onBulkTogglePin) {
                                        Icon(Icons.Outlined.PushPin, contentDescription = "Pin or unpin selected")
                                    }
                                    IconButton(onClick = { showBulkColorDialog = true }) {
                                        Icon(Icons.Outlined.Palette, contentDescription = "Change color")
                                    }
                                    IconButton(onClick = { showBulkFolderDialog = true }) {
                                        Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = "Move to folder")
                                    }
                                    IconButton(onClick = onBulkMoveToTrash) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Move to trash")
                                    }
                                } else {
                                    IconButton(onClick = onBulkRestoreFromTrash) {
                                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore selected")
                                    }
                                    IconButton(onClick = { showBulkDeleteConfirm = true }) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = "Delete selected forever",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Rounded translucent Apple Notes / Keep hybrid search pill
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open folders")
                                }
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (uiState.searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search $currentTitle...",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                                IconButton(onClick = { showFiltersBar = !showFiltersBar }) {
                                    Icon(
                                        Icons.Outlined.FilterList,
                                        contentDescription = "Filter notes",
                                        tint = if (uiState.selectedColor != null || uiState.selectedLabel != null || uiState.selectedAttachmentFilter != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                IconButton(onClick = onToggleLayoutMode) {
                                    Icon(
                                        if (uiState.layoutMode == LayoutMode.GRID) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                                        contentDescription = "Toggle layout"
                                    )
                                }
                                IconButton(onClick = {
                                    if (userSession.isLoggedIn) onSyncNow() else onOpenAuth()
                                }) {
                                    when {
                                        !userSession.isLoggedIn -> Icon(
                                            Icons.Outlined.CloudOff,
                                            contentDescription = "Sign in to sync",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        syncStatus.state == SyncState.SYNCING -> CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp
                                        )
                                        syncStatus.state == SyncState.ERROR -> Icon(
                                            Icons.Outlined.CloudSync,
                                            contentDescription = "Retry sync",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        else -> Icon(
                                            Icons.Outlined.CloudDone,
                                            contentDescription = "Synced",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Expandable color / attachment / label filter bar
                AnimatedVisibility(visible = showFiltersBar || uiState.selectedColor != null || uiState.selectedLabel != null || uiState.selectedAttachmentFilter != null) {
                    Column(modifier = Modifier.padding(bottom = 6.dp)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(AttachmentFilter.entries) { filter ->
                                FilterChip(
                                    selected = uiState.selectedAttachmentFilter == filter,
                                    onClick = { onToggleAttachmentFilter(filter) },
                                    label = { Text(filter.label) }
                                )
                            }
                            items(NoteColor.entries.filter { it != NoteColor.DEFAULT }) { color ->
                                val swatch = if (isDark) color.darkColor else color.lightColor
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (uiState.selectedColor == color) 2.5.dp else 1.dp,
                                            color = if (uiState.selectedColor == color) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable { onToggleColorFilter(color) }
                                )
                            }
                            if (uiState.selectedColor != null || uiState.selectedLabel != null || uiState.selectedAttachmentFilter != null) {
                                item {
                                    TextButton(onClick = onClearFilters) {
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                    }
                }

                // Folder Title Header + Trash Empty button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = currentTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isTrashView) {
                            Text(
                                text = "Notes are permanently deleted after 30 days",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isTrashView && uiState.notes.isNotEmpty()) {
                        TextButton(onClick = { showEmptyTrashConfirm = true }) {
                            Text("Empty Trash", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = syncStatus.state == SyncState.SYNCING,
                    onRefresh = onSyncNow,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.notes.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isTrashView) Icons.Outlined.DeleteOutline else Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (isTrashView) "Trash is empty" else "No notes here yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!isTrashView) {
                                    Text(
                                        text = "Tap + New Note to capture a thought",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    } else if (uiState.layoutMode == LayoutMode.GRID) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 8.dp,
                                bottom = 110.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalItemSpacing = 10.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.notes, key = { it.id }) { note ->
                                NoteCard(
                                    note = note,
                                    folderName = note.folderId?.let { folderNameMap[it] },
                                    themeMode = themeMode,
                                    isTrashMode = isTrashView,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = selectedNoteIds.contains(note.id),
                                    onClick = {
                                        if (isSelectionMode) onToggleSelection(note.id) else handleNoteClick(note)
                                    },
                                    onLongPress = { onToggleSelection(note.id) },
                                    onTogglePin = { onTogglePin(note.id) },
                                    onMoveToTrash = { onMoveToTrash(note.id) },
                                    onRestore = { onRestoreFromTrash(note.id) },
                                    onDeleteForever = { onDeleteForever(note.id) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 8.dp,
                                bottom = 110.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.notes, key = { it.id }) { note ->
                                NoteCard(
                                    note = note,
                                    folderName = note.folderId?.let { folderNameMap[it] },
                                    themeMode = themeMode,
                                    isTrashMode = isTrashView,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = selectedNoteIds.contains(note.id),
                                    onClick = {
                                        if (isSelectionMode) onToggleSelection(note.id) else handleNoteClick(note)
                                    },
                                    onLongPress = { onToggleSelection(note.id) },
                                    onTogglePin = { onTogglePin(note.id) },
                                    onMoveToTrash = { onMoveToTrash(note.id) },
                                    onRestore = { onRestoreFromTrash(note.id) },
                                    onDeleteForever = { onDeleteForever(note.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateFolder(folderName)
                        showNewFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text("Empty Trash?") },
            text = { Text("All notes in Recently Deleted will be permanently erased from this device and Appwrite Cloud.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyTrashConfirm = false
                        onEmptyTrash()
                    }
                ) { Text("Delete Forever", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkColorDialog) {
        AlertDialog(
            onDismissRequest = { showBulkColorDialog = false },
            title = { Text("Color ${selectedNoteIds.size} Note(s)") },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    NoteColor.entries.forEach { color ->
                        val swatch = if (isDark) color.darkColor else color.lightColor
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable {
                                        onBulkSetColor(color)
                                        showBulkColorDialog = false
                                    }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(color.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBulkColorDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkFolderDialog) {
        AlertDialog(
            onDismissRequest = { showBulkFolderDialog = false },
            title = { Text("Move ${selectedNoteIds.size} Note(s)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onBulkMoveToFolder(null, "All Notes")
                            showBulkFolderDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("All Notes (No Folder)") }
                    uiState.folders.forEach { folder ->
                        OutlinedButton(
                            onClick = {
                                onBulkMoveToFolder(folder.id, folder.name)
                                showBulkFolderDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(folder.name) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBulkFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Delete Forever?") },
            text = { Text("Permanently delete ${selectedNoteIds.size} selected note(s) from this device and Appwrite Cloud?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBulkDeleteConfirm = false
                        onBulkDeleteForever()
                    }
                ) { Text("Delete Forever", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    val pendingUnlock = lockedNoteToUnlock
    if (pendingUnlock != null) {
        val activity = context as? FragmentActivity
        PinDialog(
            title = "Unlock Note",
            subtitle = "Enter your PIN to open this locked note",
            showBiometricButton = biometricEnabled && activity != null && SecurityHelper.canUseBiometrics(context),
            errorMessage = pinError,
            onBiometricClick = {
                if (activity != null) {
                    SecurityHelper.authenticateBiometric(
                        activity = activity,
                        onSuccess = {
                            lockedNoteToUnlock = null
                            onOpenNote(pendingUnlock.id)
                        },
                        onFallbackPin = {},
                        onError = { pinError = it }
                    )
                }
            },
            onSubmit = { enteredPin ->
                scope.launch {
                    if (onVerifyPin(enteredPin)) {
                        lockedNoteToUnlock = null
                        onOpenNote(pendingUnlock.id)
                    } else {
                        pinError = "Incorrect PIN"
                    }
                }
            },
            onDismiss = { lockedNoteToUnlock = null }
        )
    }
}
