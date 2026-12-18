package com.papernote.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.papernote.app.reminder.ReminderScheduler
import com.papernote.app.ui.components.AppUpdateDialog
import com.papernote.app.ui.screens.AuthScreen
import com.papernote.app.ui.screens.HomeScreen
import com.papernote.app.ui.screens.NoteEditorScreen
import com.papernote.app.ui.screens.SettingsScreen
import com.papernote.app.ui.theme.PaperNoteTheme
import com.papernote.app.ui.viewmodel.MainViewModel
import com.papernote.app.ui.viewmodel.NoteEditorViewModel
import com.papernote.app.update.UpdateUiState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialReminderNoteId = intent?.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID)

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                mainViewModel.toastEvents.collect { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            PaperNoteTheme(themeMode = themeMode) {
                val navController = rememberNavController()
                val homeState by mainViewModel.homeUiState.collectAsStateWithLifecycle()
                val selectedNoteIds by mainViewModel.selectedNoteIds.collectAsStateWithLifecycle()
                val userSession by mainViewModel.userSession.collectAsStateWithLifecycle()
                val syncStatus by mainViewModel.syncStatus.collectAsStateWithLifecycle()
                val lastSyncedAt by mainViewModel.lastSyncedAt.collectAsStateWithLifecycle()
                val hasPin by mainViewModel.hasPin.collectAsStateWithLifecycle()
                val biometricEnabled by mainViewModel.biometricEnabled.collectAsStateWithLifecycle()
                val authLoading by mainViewModel.authLoading.collectAsStateWithLifecycle()
                val authError by mainViewModel.authError.collectAsStateWithLifecycle()
                val updateState by mainViewModel.updateState.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, updateState) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val ready = updateState as? UpdateUiState.ReadyToInstall
                            if (ready != null && mainViewModel.canInstallPackages()) {
                                mainViewModel.installDownloadedApk(ready.apkFile)
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(initialReminderNoteId) {
                    if (!initialReminderNoteId.isNullOrBlank()) {
                        navController.navigate("editor/$initialReminderNoteId?folderId=&checklist=false")
                    }
                }

                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            uiState = homeState,
                            selectedNoteIds = selectedNoteIds,
                            userSession = userSession,
                            syncStatus = syncStatus,
                            themeMode = themeMode,
                            hasPin = hasPin,
                            biometricEnabled = biometricEnabled,
                            onSelectFolder = mainViewModel::selectFolder,
                            onSearchQueryChange = mainViewModel::updateSearchQuery,
                            onToggleColorFilter = mainViewModel::toggleColorFilter,
                            onToggleLabelFilter = mainViewModel::toggleLabelFilter,
                            onToggleAttachmentFilter = mainViewModel::toggleAttachmentFilter,
                            onClearFilters = mainViewModel::clearFilters,
                            onToggleLayoutMode = mainViewModel::toggleLayoutMode,
                            onSyncNow = mainViewModel::syncNow,
                            onCreateFolder = mainViewModel::createFolder,
                            onDeleteFolder = mainViewModel::deleteFolder,
                            onOpenNote = { noteId ->
                                navController.navigate("editor/$noteId?folderId=&checklist=false")
                            },
                            onCreateNewNote = { folderId, startChecklist ->
                                val fid = folderId ?: ""
                                navController.navigate("editor/new?folderId=$fid&checklist=$startChecklist")
                            },
                            onTogglePin = mainViewModel::togglePin,
                            onMoveToTrash = mainViewModel::moveToTrash,
                            onRestoreFromTrash = mainViewModel::restoreFromTrash,
                            onDeleteForever = mainViewModel::deleteForever,
                            onEmptyTrash = mainViewModel::emptyTrash,
                            onToggleSelection = mainViewModel::toggleNoteSelection,
                            onSelectAll = mainViewModel::selectAllVisibleNotes,
                            onClearSelection = mainViewModel::clearSelection,
                            onBulkTogglePin = mainViewModel::bulkTogglePin,
                            onBulkSetColor = mainViewModel::bulkSetColor,
                            onBulkMoveToFolder = mainViewModel::bulkMoveToFolder,
                            onBulkMoveToTrash = mainViewModel::bulkMoveToTrash,
                            onBulkRestoreFromTrash = mainViewModel::bulkRestoreFromTrash,
                            onBulkDeleteForever = mainViewModel::bulkDeleteForever,
                            onOpenAuth = { navController.navigate("auth") },
                            onOpenSettings = { navController.navigate("settings") },
                            onVerifyPin = mainViewModel::verifyPin
                        )
                    }

                    composable(
                        route = "editor/{noteId}?folderId={folderId}&checklist={checklist}",
                        arguments = listOf(
                            navArgument("noteId") { type = NavType.StringType },
                            navArgument("folderId") { type = NavType.StringType; defaultValue = "" },
                            navArgument("checklist") { type = NavType.BoolType; defaultValue = false }
                        )
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getString("noteId") ?: "new"
                        val folderId = backStackEntry.arguments?.getString("folderId")?.takeIf { it.isNotBlank() }
                        val checklist = backStackEntry.arguments?.getBoolean("checklist") ?: false

                        val editorViewModel: NoteEditorViewModel = hiltViewModel()
                        val editorState by editorViewModel.state.collectAsStateWithLifecycle()

                        LaunchedEffect(noteId, folderId, checklist) {
                            editorViewModel.loadNote(noteId, folderId, checklist)
                        }

                        NoteEditorScreen(
                            state = editorState,
                            folders = homeState.folders,
                            themeMode = themeMode,
                            onTitleChange = editorViewModel::updateTitle,
                            onBodyChange = editorViewModel::updateBody,
                            onApplyFormat = editorViewModel::applyFormatStyle,
                            onToggleChecklistMode = editorViewModel::toggleChecklistMode,
                            onAddChecklistItem = { editorViewModel.addChecklistItem("") },
                            onChecklistTextChange = editorViewModel::updateChecklistItemText,
                            onChecklistToggle = editorViewModel::toggleChecklistItem,
                            onChecklistRemove = editorViewModel::removeChecklistItem,
                            onAddAttachment = editorViewModel::addAttachment,
                            onRemoveAttachment = editorViewModel::removeAttachment,
                            onSetColor = editorViewModel::setColor,
                            onSetFolder = editorViewModel::setFolder,
                            onAddLabel = editorViewModel::addLabel,
                            onRemoveLabel = editorViewModel::removeLabel,
                            onTogglePin = editorViewModel::togglePin,
                            onToggleLock = editorViewModel::toggleLock,
                            onSetReminder = editorViewModel::setReminder,
                            onMoveToTrash = {
                                mainViewModel.moveToTrash(editorState.noteId)
                                navController.popBackStack()
                            },
                            onBackAndSave = {
                                editorViewModel.saveNow {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable("auth") {
                        AuthScreen(
                            isLoading = authLoading,
                            errorMessage = authError,
                            onLogin = { email, password ->
                                mainViewModel.login(email, password) {
                                    navController.popBackStack()
                                }
                            },
                            onSignUp = { name, email, password ->
                                mainViewModel.signUp(name, email, password) {
                                    navController.popBackStack()
                                }
                            },
                            onClearError = mainViewModel::clearAuthError,
                            onContinueOffline = { navController.popBackStack() }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            userSession = userSession,
                            syncStatus = syncStatus,
                            updateState = updateState,
                            lastSyncedAt = lastSyncedAt,
                            themeMode = themeMode,
                            hasPin = hasPin,
                            biometricEnabled = biometricEnabled,
                            onBack = { navController.popBackStack() },
                            onOpenAuth = { navController.navigate("auth") },
                            onLogout = { mainViewModel.logout(clearLocalCache = false) },
                            onSyncNow = mainViewModel::syncNow,
                            onCheckForUpdates = mainViewModel::checkForUpdates,
                            onThemeChange = mainViewModel::setThemeMode,
                            onBiometricChange = mainViewModel::setBiometricEnabled,
                            onSetPin = mainViewModel::setPin,
                            onClearPin = mainViewModel::clearPin,
                            onExportJson = mainViewModel::exportJson,
                            onImportJson = mainViewModel::importJson,
                            onExportMarkdownZip = mainViewModel::exportMarkdownZip
                        )
                    }
                }

                AppUpdateDialog(
                    updateState = updateState,
                    canInstallPackages = mainViewModel.canInstallPackages(),
                    onDownloadAndInstall = mainViewModel::downloadAndInstallUpdate,
                    onInstallApk = mainViewModel::installDownloadedApk,
                    onDismiss = mainViewModel::dismissUpdatePrompt
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}
