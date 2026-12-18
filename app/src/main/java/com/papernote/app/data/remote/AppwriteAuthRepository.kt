package com.papernote.app.data.remote

import com.papernote.app.data.local.PreferencesManager
import com.papernote.app.domain.model.UserSession
import io.appwrite.ID
import io.appwrite.exceptions.AppwriteException
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppwriteAuthRepository @Inject constructor(
    private val clientManager: AppwriteClientManager,
    private val preferencesManager: PreferencesManager
) {
    val userSessionFlow: Flow<UserSession> = preferencesManager.userSessionFlow

    suspend fun signUp(name: String, email: String, password: String): Result<UserSession> = runCatching {
        val services = clientManager.getServices()
        val cleanName = name.trim().ifBlank { email.substringBefore("@") }
        val cleanEmail = email.trim()

        services.account.create(
            userId = ID.unique(),
            email = cleanEmail,
            password = password,
            name = cleanName
        )
        services.account.createEmailPasswordSession(
            email = cleanEmail,
            password = password
        )
        val user = services.account.get()
        preferencesManager.saveUserSession(
            userId = user.id,
            email = user.email,
            name = user.name
        )
        UserSession(userId = user.id, email = user.email, name = user.name, isLoggedIn = true)
    }

    suspend fun login(email: String, password: String): Result<UserSession> = runCatching {
        val services = clientManager.getServices()
        val cleanEmail = email.trim()
        // If an old session exists on the client, delete it before creating a fresh one
        runCatching { services.account.deleteSession("current") }
        services.account.createEmailPasswordSession(
            email = cleanEmail,
            password = password
        )
        val user = services.account.get()
        preferencesManager.saveUserSession(
            userId = user.id,
            email = user.email,
            name = user.name
        )
        UserSession(userId = user.id, email = user.email, name = user.name, isLoggedIn = true)
    }

    suspend fun verifyActiveSession(): UserSession {
        val local = preferencesManager.getUserSession()
        if (!local.isLoggedIn) return local
        return try {
            val services = clientManager.getServices()
            val user = services.account.get()
            preferencesManager.saveUserSession(user.id, user.email, user.name)
            UserSession(userId = user.id, email = user.email, name = user.name, isLoggedIn = true)
        } catch (e: AppwriteException) {
            if (e.code == 401) {
                preferencesManager.clearUserSession()
                UserSession()
            } else {
                local // Offline or transient error: preserve offline session
            }
        } catch (_: Exception) {
            local
        }
    }

    suspend fun logout() {
        runCatching {
            val services = clientManager.getServices()
            services.account.deleteSession("current")
        }
        preferencesManager.clearUserSession()
    }
}
