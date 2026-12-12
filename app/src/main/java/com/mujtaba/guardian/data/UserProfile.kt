package com.mujtaba.guardian.data

import android.content.Context
import com.mujtaba.guardian.security.SecureStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The user's own details (for now just the name, which goes into the SMS
 * messages so contacts know who is asking for help). Stored encrypted in the
 * same private file as the contacts.
 */
class UserProfile private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _name = MutableStateFlow(loadName())
    val name: StateFlow<String> = _name.asStateFlow()

    fun saveName(name: String) {
        val clean = name.trim().take(40)
        prefs.edit().putString(KEY_NAME, SecureStore.encrypt(clean)).apply()
        _name.value = clean
    }

    private fun loadName(): String {
        val encrypted = prefs.getString(KEY_NAME, null) ?: return ""
        return SecureStore.decrypt(encrypted) ?: ""
    }

    companion object {
        private const val PREFS_NAME = "guardian_secure"
        private const val KEY_NAME = "user_name"

        @Volatile
        private var instance: UserProfile? = null

        fun get(context: Context): UserProfile =
            instance ?: synchronized(this) {
                instance ?: UserProfile(context).also { instance = it }
            }
    }
}