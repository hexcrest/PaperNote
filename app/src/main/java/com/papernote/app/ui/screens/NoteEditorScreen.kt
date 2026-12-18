package com.papernote.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.papernote.app.domain.model.AttachmentRef
import com.papernote.app.domain.model.AttachmentType
import com.papernote.app.domain.model.Folder
import com.papernote.app.domain.model.FormatStyle
import com.papernote.app.domain.model.NoteColor
import com.papernote.app.domain.model.ThemeMode
import com.papernote.app.media.MediaHelper
import com.papernote.app.media.VoiceMemoController
import com.papernote.app.ui.components.DrawingCanvasDialog
import com.papernote.app.ui.components.RichTextVisualTransformation
import com.papernote.app.ui.viewmodel.NoteEditorState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    state: NoteEditorState,
    folders: List<Folder>,
    themeMode: ThemeMode,
    onTitleChange: (String) -> Unit,
    onBodyChange: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
    onApplyFormat: (FormatStyle) -> Unit,
    onToggleChecklistMode: () -> Unit,
    onAddChecklistItem: () -> Unit,
    onChecklistTextChange: (String, String) -> Unit,
    onChecklistToggle: (String) -> Unit,
    onChecklistRemove: (String) -> Unit,
    onAddAttachment: (AttachmentRef) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSetColor: (NoteColor) -> Unit,
    onSetFolder: (String?) -> Unit,
    onAddLabel: (String) -> Unit,
    onRemoveLabel: (String) -> Unit,
    onTogglePin: () -> Unit,
    onToggleLock: () -> Unit,
    onSetReminder: (Long?) -> Unit,
    onMoveToTrash: () -> Unit,
    onBackAndSave: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val voiceController = remember { VoiceMemoController() }

    DisposableEffect(Unit) {
        onDispose { voiceController.releaseAll() }
    }

    BackHandler {
        onBackAndSave()
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showFormatBar by remember { mutableStateOf(true) }
    var showColorSheet by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showLabelsDialog by remember { mutableStateOf(false) }
    var showDrawingDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingReminderDateMillis by remember { mutableStateOf<Long?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }

    var isRecordingAudio by remember { mutableStateOf(false) }
    var playingAudioId by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            MediaHelper.importImageFromUri(context, uri)?.let(onAddAttachment)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            MediaHelper.importCameraFile(context, file)?.let(onAddAttachment)
        }
        pendingCameraFile = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, file) = MediaHelper.createCameraOutputUri(context)
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (voiceController.startRecording(context) != null) {
                isRecordingAudio = true
            }
        } else {
            Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        showDatePicker = true
    }

    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.OLED_DARK -> true
    }
    val bgColor = if (state.color == NoteColor.DEFAULT) {
        MaterialTheme.colorScheme.background
    } else {
        if (isDark) state.color.darkColor else state.color.lightColor
    }

    Scaffold(
        containerColor = bgColor,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBackAndSave) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Save & Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePin()
                    }) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = "Pin",
                            tint = if (state.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            showDatePicker = true
                        }
                    }) {
                        Icon(
                            Icons.Outlined.Alarm,
                            contentDescription = "Reminder",
                            tint = if (state.reminderAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onToggleLock) {
                        Icon(
                            if (state.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = "Lock Note",
                            tint = if (state.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Move to Folder") },
                                leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Color Theme") },
                                leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showColorSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit #Labels") },
                                leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showLabelsDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.isChecklistMode) "Hide Checklist" else "Show Checklist") },
                                leadingIcon = { Icon(Icons.Outlined.CheckBox, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleChecklistMode()
                                }
                            )
                            if (!state.isNewNote) {
                                DropdownMenuItem(
                                    text = { Text("Move to Trash", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onMoveToTrash()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                AnimatedVisibility(visible = isRecordingAudio) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text("Recording voice memo...", color = MaterialTheme.colorScheme.error)
                            }
                            TextButton(onClick = {
                                isRecordingAudio = false
                                voiceController.stopRecording()?.let(onAddAttachment)
                            }) {
                                Icon(Icons.Outlined.Stop, contentDescription = null)
                                Text(" Stop & Save")
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showFormatBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { onApplyFormat(FormatStyle.H1) }) { Text("H1", fontWeight = FontWeight.Bold) }
                        TextButton(onClick = { onApplyFormat(FormatStyle.H2) }) { Text("H2", fontWeight = FontWeight.SemiBold) }
                        IconButton(onClick = { onApplyFormat(FormatStyle.BOLD) }) {
                            Icon(Icons.Outlined.FormatBold, contentDescription = "Bold")
                        }
                        IconButton(onClick = { onApplyFormat(FormatStyle.ITALIC) }) {
                            Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic")
                        }
                        IconButton(onClick = { onApplyFormat(FormatStyle.UNDERLINE) }) {
                            Icon(Icons.Outlined.FormatUnderlined, contentDescription = "Underline")
                        }
                        IconButton(onClick = { onApplyFormat(FormatStyle.STRIKETHROUGH) }) {
                            Icon(Icons.Outlined.FormatStrikethrough, contentDescription = "Strikethrough")
                        }
                        IconButton(onClick = { onApplyFormat(FormatStyle.BULLET) }) {
                            Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = "Bullet list")
                        }
                        IconButton(onClick = { onApplyFormat(FormatStyle.NUMBERED) }) {
                            Icon(Icons.Outlined.FormatListNumbered, contentDescription = "Numbered list")
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        IconButton(onClick = { showFormatBar = !showFormatBar }) {
                            Icon(
                                Icons.Outlined.FormatSize,
                                contentDescription = "Formatting",
                                tint = if (showFormatBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onToggleChecklistMode) {
                            Icon(
                                Icons.Outlined.CheckBox,
                                contentDescription = "Checklist",
                                tint = if (state.isChecklistMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                val (uri, file) = MediaHelper.createCameraOutputUri(context)
                                pendingCameraFile = file
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = "Camera")
                        }
                        IconButton(onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Outlined.Image, contentDescription = "Gallery")
                        }
                        IconButton(onClick = {
                            if (isRecordingAudio) {
                                isRecordingAudio = false
                                voiceController.stopRecording()?.let(onAddAttachment)
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                if (voiceController.startRecording(context) != null) {
                                    isRecordingAudio = true
                                }
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }) {
                            Icon(
                                if (isRecordingAudio) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                contentDescription = "Voice Memo",
                                tint = if (isRecordingAudio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { showDrawingDialog = true }) {
                            Icon(Icons.Outlined.Brush, contentDescription = "Freehand Drawing")
                        }
                        IconButton(onClick = { showColorSheet = true }) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Note Color")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Folder, Reminder, Labels metadata row
            val folderName = state.folderId?.let { id -> folders.firstOrNull { it.id == id }?.name }
            if (folderName != null || state.reminderAt != null || state.labels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    if (folderName != null) {
                        AssistChip(
                            onClick = { showFolderDialog = true },
                            label = { Text(folderName) },
                            leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (state.reminderAt != null) {
                        val remStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(state.reminderAt))
                        AssistChip(
                            onClick = { onSetReminder(null) },
                            label = { Text("$remStr ×") },
                            leadingIcon = { Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    state.labels.forEach { lbl ->
                        AssistChip(
                            onClick = { onRemoveLabel(lbl) },
                            label = { Text("#$lbl ×") }
                        )
                    }
                }
            }

            // Title input
            Box(modifier = Modifier.fillMaxWidth()) {
                if (state.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
                BasicTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(14.dp))

            // Visual attachments (Images & Drawings)
            val visualAttachments = state.attachments.filter {
                it.type == AttachmentType.IMAGE || it.type == AttachmentType.DRAWING
            }
            if (visualAttachments.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    items(visualAttachments, key = { it.id }) { att ->
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                .clickable {
                                    if (att.localPath.isNotBlank()) previewImagePath = att.localPath
                                }
                        ) {
                            AsyncImage(
                                model = File(att.localPath),
                                contentDescription = att.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(26.dp)
                                    .clickable { onRemoveAttachment(att.id) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Remove",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Voice memos list
            val audioAttachments = state.attachments.filter { it.type == AttachmentType.AUDIO }
            if (audioAttachments.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    audioAttachments.forEach { audio ->
                        val isPlaying = playingAudioId == audio.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                IconButton(onClick = {
                                    if (isPlaying) {
                                        voiceController.stopPlayback()
                                        playingAudioId = null
                                    } else {
                                        playingAudioId = audio.id
                                        voiceController.playAudio(audio.localPath) {
                                            playingAudioId = null
                                        }
                                    }
                                }) {
                                    Icon(
                                        if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                        contentDescription = "Play voice memo",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Voice Memo", style = MaterialTheme.typography.titleMedium)
                                    val secs = (audio.durationMs / 1000L).coerceAtLeast(1L)
                                    Text("${secs}s", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    if (isPlaying) voiceController.stopPlayback()
                                    onRemoveAttachment(audio.id)
                                }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Delete memo")
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Swipeable Checklist (checked items slide to bottom)
            if (state.isChecklistMode || state.checklist.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    state.checklist.forEach { item ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                                    onChecklistRemove(item.id)
                                    true
                                } else false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {}
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .padding(vertical = 2.dp)
                            ) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onChecklistToggle(item.id)
                                    }
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (item.text.isEmpty()) {
                                        Text(
                                            text = "List item",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                    BasicTextField(
                                        value = item.text,
                                        onValueChange = { onChecklistTextChange(item.id, it) },
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = if (item.isChecked) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                IconButton(onClick = { onChecklistRemove(item.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove item", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    TextButton(onClick = onAddChecklistItem) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add list item")
                    }
                }
            }

            // Rich Text Note Body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 120.dp)
            ) {
                if (state.bodyValue.text.isEmpty()) {
                    Text(
                        text = "Start writing...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
                BasicTextField(
                    value = state.bodyValue,
                    onValueChange = onBodyChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    visualTransformation = remember(state.richSpans) {
                        RichTextVisualTransformation(state.richSpans)
                    },
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showColorSheet) {
        ModalBottomSheet(onDismissRequest = { showColorSheet = false }) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Note Color", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    NoteColor.entries.forEach { color ->
                        val swatch = if (isDark) color.darkColor else color.lightColor
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (state.color == color) 3.dp else 1.dp,
                                        color = if (state.color == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onSetColor(color)
                                        showColorSheet = false
                                    }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(color.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Select Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onSetFolder(null)
                            showFolderDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("All Notes (No Folder)") }
                    folders.forEach { folder ->
                        OutlinedButton(
                            onClick = {
                                onSetFolder(folder.id)
                                showFolderDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(folder.name) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLabelsDialog) {
        var newLabel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLabelsDialog = false },
            title = { Text("Note #Labels") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newLabel,
                            onValueChange = { newLabel = it },
                            label = { Text("Add label (e.g. ideas)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            onAddLabel(newLabel)
                            newLabel = ""
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.labels.forEach { lbl ->
                            AssistChip(onClick = { onRemoveLabel(lbl) }, label = { Text("#$lbl ×") })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLabelsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showDrawingDialog) {
        DrawingCanvasDialog(
            onDismiss = { showDrawingDialog = false },
            onSaveBitmap = { bmp ->
                val ref = MediaHelper.saveDrawingBitmap(context, bmp)
                onAddAttachment(ref)
                showDrawingDialog = false
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.reminderAt ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pendingReminderDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                    showTimePicker = true
                }) { Text("Next") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance()
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = (cal.get(Calendar.MINUTE) + 5) % 60
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val baseCal = Calendar.getInstance().apply {
                        timeInMillis = pendingReminderDateMillis ?: System.currentTimeMillis()
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onSetReminder(baseCal.timeInMillis)
                    showTimePicker = false
                }) { Text("Set Reminder") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    val imgPath = previewImagePath
    if (imgPath != null) {
        Dialog(
            onDismissRequest = { previewImagePath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { previewImagePath = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(imgPath),
                    contentDescription = "Attachment Preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
