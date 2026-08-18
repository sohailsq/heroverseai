package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "heroverse_session")

/**
 * Persists the signed-in session.
 *
 * The OkHttp interceptor needs the token synchronously on a background thread,
 * so the current value is mirrored into [cachedToken] on every write and on the
 * first read. DataStore remains the source of truth across process restarts.
 *
 * Note this stores the JWT in plain DataStore, which is adequate for a bearer
 * token scoped to this app's sandbox but is not hardware-backed; move to
 * EncryptedSharedPreferences or the Keystore if the token ever grants more.
 */
class SessionStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("auth_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("user_email")
        val DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val CATALOG_VERSION = stringPreferencesKey("catalog_version")
    }

    @Volatile
    var cachedToken: String? = null
        private set

    val session: Flow<Session?> = context.sessionDataStore.data.map { prefs ->
        cachedToken = prefs[Keys.TOKEN]
        prefs.toSession()
    }

    val catalogVersion: Flow<String?> =
        context.sessionDataStore.data.map { it[Keys.CATALOG_VERSION] }

    private fun Preferences.toSession(): Session? {
        val token = this[Keys.TOKEN] ?: return null
        return Session(
            token = token,
            userId = this[Keys.USER_ID].orEmpty(),
            email = this[Keys.EMAIL].orEmpty(),
            displayName = this[Keys.DISPLAY_NAME].orEmpty()
        )
    }

    /**
     * Loads the persisted token into [cachedToken].
     *
     * Call once at startup: the OkHttp interceptor reads the token synchronously
     * and would otherwise send the first request of a cold launch unauthenticated.
     */
    suspend fun prime() {
        cachedToken = context.sessionDataStore.data.first()[Keys.TOKEN]
    }

    suspend fun save(session: Session) {
        cachedToken = session.token
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = session.token
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.DISPLAY_NAME] = session.displayName
        }
    }

    suspend fun clear() {
        cachedToken = null
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.DISPLAY_NAME)
        }
    }

    suspend fun saveCatalogVersion(version: String) {
        context.sessionDataStore.edit { it[Keys.CATALOG_VERSION] = version }
    }
}

data class Session(
    val token: String,
    val userId: String,
    val email: String,
    val displayName: String
)
