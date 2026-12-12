package com.mujtaba.guardian.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores the cancel PIN safely:
 *  - The PIN itself is NEVER saved. Only a salted PBKDF2 hash is saved.
 *  - That hash is also encrypted with the Keystore key (SecureStore).
 *  - After 5 wrong tries the PIN is locked for 30 seconds (stops guessing).
 */
object PinManager {

    private const val PREFS_NAME = "guardian_secure"
    private const val KEY_PIN = "pin_hash"
    private const val KEY_FAILS = "pin_fail_count"
    private const val KEY_LOCK_UNTIL = "pin_lock_until"

    private const val ITERATIONS = 50_000   // makes each guess slow for an attacker
    private const val MAX_FAILS = 5
    private const val LOCK_MS = 30_000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasPin(context: Context): Boolean = prefs(context).contains(KEY_PIN)

    /** Returns null on success, or an error message. */
    fun setPin(context: Context, pin: String): String? {
        if (!Regex("^\\d{4,6}$").matches(pin)) return "PIN must be 4 to 6 digits"
        if (isWeak(pin)) return "PIN is too easy to guess (like 1111 or 1234)"

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val stored = b64(salt) + ":" + b64(hash)
        prefs(context).edit()
            .putString(KEY_PIN, SecureStore.encrypt(stored))
            .putInt(KEY_FAILS, 0)
            .putLong(KEY_LOCK_UNTIL, 0L)
            .apply()
        return null
    }

    /** Returns null if the PIN is correct, or a message (wrong / locked). */
    fun verify(context: Context, pin: String): String? {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val lockUntil = p.getLong(KEY_LOCK_UNTIL, 0L)
        if (now < lockUntil) {
            return "Too many wrong tries. Wait ${(lockUntil - now) / 1000 + 1} seconds."
        }

        val stored = p.getString(KEY_PIN, null)?.let { SecureStore.decrypt(it) }
            ?: return "No PIN is set"
        val parts = stored.split(":")
        if (parts.size != 2) return "PIN data is damaged. Set a new PIN."
        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val expected = Base64.decode(parts[1], Base64.NO_WRAP)

        // Constant-time comparison of the two hashes
        if (MessageDigest.isEqual(pbkdf2(pin, salt), expected)) {
            p.edit().putInt(KEY_FAILS, 0).apply()
            return null
        }

        val fails = p.getInt(KEY_FAILS, 0) + 1
        return if (fails >= MAX_FAILS) {
            p.edit().putInt(KEY_FAILS, 0).putLong(KEY_LOCK_UNTIL, now + LOCK_MS).apply()
            "Too many wrong tries. Locked for ${LOCK_MS / 1000} seconds."
        } else {
            p.edit().putInt(KEY_FAILS, fails).apply()
            "Wrong PIN. ${MAX_FAILS - fails} tries left."
        }
    }

    private fun isWeak(pin: String): Boolean =
        pin.toSet().size == 1 ||                 // 1111, 000000
                "0123456789".contains(pin) ||    // 1234, 456789
                "9876543210".contains(pin)       // 4321

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun b64(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
}