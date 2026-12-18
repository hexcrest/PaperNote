package com.papernote.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.papernote.app.BuildConfig
import com.papernote.app.domain.model.AppwriteConfig
import com.papernote.app.domain.model.LayoutMode
import com.papernote.app.domain.model.ThemeMode
import com.papernote.app.domain.model.UserSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "papernote_prefs")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ENDPOINT = stringPreferencesKey("appwrite_endpoint")
        val PROJECT_ID = stringPreferencesKey("appwrite_project_id")
        val DATABASE_ID = stringPreferencesKey("appwrite_database_id")
        val FOLDERS_COLLECTION_ID = stringPreferencesKey("appwrite_folders_collection_id")
        val NOTES_COLLECTION_ID = stringPreferencesKey("appwrite_notes_collection_id")
        val BUCKET_ID = stringPreferencesKey("appwrite_bucket_id")

        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")

        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val DEFAULTS_SEEDED = booleanPreferencesKey("defaults_seeded")
    }

    val appwriteConfigFlow: Flow<AppwriteConfig> = kotlinx.coroutines.flow.flowOf(
        AppwriteConfig(
            endpoint = BuildConfig.APPWRITE_ENDPOINT,
            projectId = BuildConfig.APPWRITE_PROJECT_ID,
            databaseId = BuildConfig.APPWRITE_DATABASE_ID,
            foldersCollectionId = BuildConfig.APPWRITE_FOLDERS_COLLECTION_ID,
            notesCollectionId = BuildConfig.APPWRITE_NOTES_COLLECTION_ID,
            bucketId = BuildConfig.APPWRITE_BUCKET_ID
        )
    )

    val userSessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        UserSession(
            userId = prefs[Keys.USER_ID] ?: "",
            email = prefs[Keys.USER_EMAIL] ?: "",
            name = prefs[Keys.USER_NAME] ?: "",
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false
        )
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val layoutModeFlow: Flow<LayoutMode> = context.dataStore.data.map { prefs ->
        runCatching { LayoutMode.valueOf(prefs[Keys.LAYOUT_MODE] ?: LayoutMode.GRID.name) }
            .getOrDefault(LayoutMode.GRID)
    }

    val lastSyncedAtFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNCED_AT] ?: 0L
    }

    val biometricEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.BIOMETRIC_ENABLED] ?: true
    }

    val hasPinFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[Keys.PIN_HASH].isNullOrBlank()
    }

    suspend fun getAppwriteConfig(): AppwriteConfig = appwriteConfigFlow.first()

    suspend fun updateAppwriteConfig(config: AppwriteConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENDPOINT] = config.endpoint.trim()
            prefs[Keys.PROJECT_ID] = config.projectId.trim()
            prefs[Keys.DATABASE_ID] = config.databaseId.trim()
            prefs[Keys.FOLDERS_COLLECTION_ID] = config.foldersCollectionId.trim()
            prefs[Keys.NOTES_COLLECTION_ID] = config.notesCollectionId.trim()
            prefs[Keys.BUCKET_ID] = config.bucketId.trim()
        }
    }

    suspend fun resetAppwriteConfigToDefaults() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ENDPOINT)
            prefs.remove(Keys.PROJECT_ID)
            prefs.remove(Keys.DATABASE_ID)
            prefs.remove(Keys.FOLDERS_COLLECTION_ID)
            prefs.remove(Keys.NOTES_COLLECTION_ID)
            prefs.remove(Keys.BUCKET_ID)
        }
    }

    suspend fun getUserSession(): UserSession = userSessionFlow.first()

    suspend fun saveUserSession(userId: String, email: String, name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_EMAIL] = email
            prefs[Keys.USER_NAME] = name
            prefs[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun clearUserSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            prefs[Keys.IS_LOGGED_IN] = false
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLayoutMode(mode: LayoutMode) {
        context.dataStore.edit { it[Keys.LAYOUT_MODE] = mode.name }
    }

    suspend fun setLastSyncedAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNCED_AT] = timestamp }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun savePin(hash: String, salt: String) {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPin() {
        context.dataStore.edit {
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
        }
    }

    suspend fun getPinCredentials(): Pair<String, String>? {
        val prefs = context.dataStore.data.first()
        val hash = prefs[Keys.PIN_HASH] ?: return null
        val salt = prefs[Keys.PIN_SALT] ?: return null
        return hash to salt
    }

    suspend fun isDefaultsSeeded(): Boolean {
        return context.dataStore.data.first()[Keys.DEFAULTS_SEEDED] ?: false
    }

    suspend fun markDefaultsSeeded() {
        context.dataStore.edit { it[Keys.DEFAULTS_SEEDED] = true }
    }
}
