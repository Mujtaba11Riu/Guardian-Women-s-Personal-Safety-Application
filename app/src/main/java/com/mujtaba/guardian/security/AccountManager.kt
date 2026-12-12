package com.mujtaba.guardian.security

import android.content.Context
import android.util.Base64
import com.mujtaba.guardian.data.UserProfile
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local account on this phone (online login with Firebase comes in Phase 2).
 *  - The password is NEVER stored: only a salted PBKDF2 hash, encrypted with the Keystore key.
 *  - Only one account per phone: registering again cannot overwrite it.
 *  - 5 wrong logins lock login for 30 seconds.
 *  - "Logged in" is remembered, so the user goes straight to Home next time.
 */
object AccountManager {

    private const val PREFS_NAME = "guardian_secure"
    private const val KEY_ACCOUNT = "account"          // encrypted: email|phone|salt|hash
    private const val KEY_SESSION = "session"          // encrypted: "logged_in"
    private const val KEY_FAILS = "login_fail_count"
    private const val KEY_LOCK_UNTIL = "login_lock_until"

    private const val ITERATIONS = 50_000
    private const val MAX_FAILS = 5
    private const val LOCK_MS = 30_000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasAccount(context: Context): Boolean = prefs(context).contains(KEY_ACCOUNT)

    fun isLoggedIn(context: Context): Boolean {
        val session = prefs(context).getString(KEY_SESSION, null) ?: return false
        return hasAccount(context) && SecureStore.decrypt(session) == "logged_in"
    }

    /** Returns null on success, or an error message. */
    fun register(context: Context, name: String, phone: String, email: String, password: String): String? {
        if (hasAccount(context)) return "An account already exists on this phone. Please log in."

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(password, salt)
        val record = listOf(email.trim().lowercase(), phone.trim(), b64(salt), b64(hash)).joinToString("|")

        prefs(context).edit()
            .putString(KEY_ACCOUNT, SecureStore.encrypt(record))
            .putString(KEY_SESSION, SecureStore.encrypt("logged_in"))
            .apply()
        UserProfile.get(context).saveName(name)
        return null
    }

    /** Returns null if email and password are correct, or an error message. */
    fun login(context: Context, email: String, password: String): String? {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val lockUntil = p.getLong(KEY_LOCK_UNTIL, 0L)
        if (now < lockUntil) return "Too many wrong tries. Wait ${(lockUntil - now) / 1000 + 1} seconds."

        val record = p.getString(KEY_ACCOUNT, null)?.let { SecureStore.decrypt(it) }
            ?: return "No account on this phone. Please create one."
        val parts = record.split("|")
        if (parts.size != 4) return "Account data is damaged."
        val savedEmail = parts[0]
        val salt = Base64.decode(parts[2], Base64.NO_WRAP)
        val savedHash = Base64.decode(parts[3], Base64.NO_WRAP)

        val emailOk = email.trim().lowercase() == savedEmail
        val passwordOk = MessageDigest.isEqual(pbkdf2(password, salt), savedHash)

        if (emailOk && passwordOk) {
            p.edit()
                .putInt(KEY_FAILS, 0)
                .putString(KEY_SESSION, SecureStore.encrypt("logged_in"))
                .apply()
            return null
        }

        // Same message for wrong email or wrong password: does not tell an attacker which one was right
        val fails = p.getInt(KEY_FAILS, 0) + 1
        return if (fails >= MAX_FAILS) {
            p.edit().putInt(KEY_FAILS, 0).putLong(KEY_LOCK_UNTIL, now + LOCK_MS).apply()
            "Too many wrong tries. Locked for ${LOCK_MS / 1000} seconds."
        } else {
            p.edit().putInt(KEY_FAILS, fails).apply()
            "Wrong email or password. ${MAX_FAILS - fails} tries left."
        }
    }

    fun logout(context: Context) {
        prefs(context).edit().remove(KEY_SESSION).apply()
    }

    private fun pbkdf2(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun b64(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
}