package com.truecamhd.myapp.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight SharedPreferences wrapper persisting auth token and active account selection.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().putString(KEY_TOKEN, value?.trim()).apply()
        }

    var activeAccount: String?
        get() = prefs.getString(KEY_ACTIVE_ACCOUNT, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_ACCOUNT, value?.trim()).apply()
        }

    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().putString(KEY_USERNAME, value?.trim()).apply()
        }

    fun saveSession(token: String, activeAccount: String? = null, username: String? = null) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token.trim())
            if (!activeAccount.isNullOrBlank()) {
                putString(KEY_ACTIVE_ACCOUNT, activeAccount.trim())
            }
            if (!username.isNullOrBlank()) {
                putString(KEY_USERNAME, username.trim())
            }
            apply()
        }
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "my_truecamhd_session"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_ACTIVE_ACCOUNT = "active_account"
        private const val KEY_USERNAME = "username"
    }
}
