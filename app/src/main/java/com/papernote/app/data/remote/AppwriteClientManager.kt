package com.papernote.app.data.remote

import android.content.Context
import com.papernote.app.data.local.PreferencesManager
import com.papernote.app.domain.model.AppwriteConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import io.appwrite.Client
import io.appwrite.services.Account
import io.appwrite.services.Databases
import io.appwrite.services.Storage
import javax.inject.Inject
import javax.inject.Singleton

data class AppwriteServices(
    val config: AppwriteConfig,
    val client: Client,
    val account: Account,
    val databases: Databases,
    val storage: Storage
)

@Singleton
class AppwriteClientManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager
) {
    @Volatile
    private var cachedServices: AppwriteServices? = null

    suspend fun getServices(): AppwriteServices {
        val currentConfig = preferencesManager.getAppwriteConfig()
        val existing = cachedServices
        if (existing != null && existing.config == currentConfig) {
            return existing
        }
        return synchronized(this) {
            val recheck = cachedServices
            if (recheck != null && recheck.config == currentConfig) {
                recheck
            } else {
                val client = Client(context)
                    .setEndpoint(currentConfig.endpoint)
                    .setProject(currentConfig.projectId)
                val built = AppwriteServices(
                    config = currentConfig,
                    client = client,
                    account = Account(client),
                    databases = Databases(client),
                    storage = Storage(client)
                )
                cachedServices = built
                built
            }
        }
    }

    fun invalidate() {
        cachedServices = null
    }
}
