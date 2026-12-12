package com.mujtaba.guardian.data

import android.content.Context
import com.mujtaba.guardian.security.SecureStore
import com.mujtaba.guardian.sms.SmsSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

/**
 * Saves trusted contacts on the phone. The whole list is turned into JSON,
 * encrypted with [SecureStore] (Android Keystore, AES-GCM) and only the
 * ciphertext is written to SharedPreferences.
 *
 * Screens observe [contacts], so any change shows up everywhere at once.
 */
class ContactRepository private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _contacts = MutableStateFlow(load())
    val contacts: StateFlow<List<TrustedContact>> = _contacts.asStateFlow()

    /** Only these people will receive SOS alerts. */
    val verifiedContacts: List<TrustedContact>
        get() = _contacts.value.filter { it.isVerified }

    /** Returns null on success, or an error message to show the user. */
    fun add(name: String, phone: String, relation: String): String? {
        val list = _contacts.value
        if (list.size >= MAX_CONTACTS) return "You can add up to $MAX_CONTACTS contacts"
        val error = validate(name, phone, relation, ignoreId = null)
        if (error != null) return error

        val contact = TrustedContact(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            phone = PhoneUtils.normalizePk(phone)!!,
            relation = relation.trim(),
            status = ContactStatus.PENDING // must verify before receiving alerts
        )
        persist(list + contact)
        return null
    }

    fun update(id: String, name: String, phone: String, relation: String): String? {
        val error = validate(name, phone, relation, ignoreId = id)
        if (error != null) return error

        val newPhone = PhoneUtils.normalizePk(phone)!!
        persist(_contacts.value.map { c ->
            if (c.id != id) c
            else c.copy(
                name = name.trim(),
                phone = newPhone,
                relation = relation.trim(),
                // Verification belongs to a number. A new number has to be verified again,
                // otherwise someone could swap a verified contact's number for their own.
                status = if (newPhone == c.phone) c.status else ContactStatus.PENDING
            )
        })
        return null
    }

    fun delete(id: String) {
        persist(_contacts.value.filterNot { it.id == id })
    }

    // ---------------- SMS verification ----------------

    private class PendingCode(val code: String, val expiresAt: Long, var wrongTries: Int = 0)

    private val pendingCodes = mutableMapOf<String, PendingCode>()
    private val lastSentAt = mutableMapOf<String, Long>()
    private val random = SecureRandom()

    /**
     * Sends a random 6-digit code by SMS to the contact. The contact tells the
     * user the code, which proves the number is real and the person agreed.
     * Returns null on success, or an error message.
     */
    fun sendVerificationCode(context: Context, id: String, userName: String): String? {
        val contact = _contacts.value.find { it.id == id } ?: return "Contact not found"
        if (!SmsSender.hasPermission(context)) return "SMS permission is needed to send the code"

        val now = System.currentTimeMillis()
        val last = lastSentAt[id]
        if (last != null && now - last < RESEND_WAIT_MS) {
            val wait = (RESEND_WAIT_MS - (now - last)) / 1000
            return "Please wait $wait seconds before sending again"
        }

        val code = String.format(Locale.US, "%06d", random.nextInt(1_000_000))
        val sender = userName.ifBlank { "A GUARDIAN user" }
        val message = "$sender added you as a trusted contact in the GUARDIAN safety app. " +
                "You will get her location by SMS if she needs help. " +
                "If you agree, tell her this code: $code"

        if (!SmsSender.send(context, contact.phone, message)) {
            return "Could not send SMS. Check your SIM and signal."
        }
        pendingCodes[id] = PendingCode(code, now + CODE_VALID_MS)
        lastSentAt[id] = now
        return null
    }

    /** Checks the code the user typed. Returns null if correct (contact becomes Verified). */
    fun confirmVerificationCode(id: String, entered: String): String? {
        val pending = pendingCodes[id] ?: return "No code sent yet. Tap Send Code first."
        if (System.currentTimeMillis() > pending.expiresAt) {
            pendingCodes.remove(id)
            return "Code expired. Send a new one."
        }
        // Constant-time comparison: takes the same time whether the first digit
        // or the last digit is wrong, so timing reveals nothing about the code.
        val correct = MessageDigest.isEqual(
            entered.trim().toByteArray(), pending.code.toByteArray()
        )
        if (!correct) {
            pending.wrongTries++
            val left = MAX_WRONG_TRIES - pending.wrongTries
            if (left <= 0) {
                pendingCodes.remove(id) // stop guessing: a new code must be sent
                return "Too many wrong tries. Send a new code."
            }
            return "Wrong code. $left tries left."
        }
        pendingCodes.remove(id)
        markVerified(id)
        return null
    }

    private fun markVerified(id: String) {
        persist(_contacts.value.map { if (it.id == id) it.copy(status = ContactStatus.VERIFIED) else it })
    }

    private fun validate(name: String, phone: String, relation: String, ignoreId: String?): String? {
        if (name.isBlank()) return "Please enter a name"
        if (name.trim().length > 40) return "Name is too long"
        if (relation.trim().length > 20) return "Relation is too long"
        val normalized = PhoneUtils.normalizePk(phone)
            ?: return "Enter a valid Pakistani mobile number (03XX XXXXXXX)"
        if (_contacts.value.any { it.phone == normalized && it.id != ignoreId }) {
            return "This number is already in your contacts"
        }
        return null
    }

    private fun persist(list: List<TrustedContact>) {
        val json = JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("relation", c.relation)
                    put("status", c.status.name)
                })
            }
        }.toString()
        prefs.edit().putString(KEY_CONTACTS, SecureStore.encrypt(json)).apply()
        _contacts.value = list
    }

    private fun load(): List<TrustedContact> {
        val encrypted = prefs.getString(KEY_CONTACTS, null) ?: return emptyList()
        val json = SecureStore.decrypt(encrypted) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                TrustedContact(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    phone = o.getString("phone"),
                    relation = o.optString("relation", ""),
                    status = runCatching { ContactStatus.valueOf(o.getString("status")) }
                        .getOrDefault(ContactStatus.PENDING)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        const val MAX_CONTACTS = 5
        private const val CODE_VALID_MS = 10 * 60 * 1000L   // code works for 10 minutes
        private const val RESEND_WAIT_MS = 60 * 1000L       // 1 SMS per minute per contact
        private const val MAX_WRONG_TRIES = 3
        private const val PREFS_NAME = "guardian_secure"
        private const val KEY_CONTACTS = "trusted_contacts"

        @Volatile
        private var instance: ContactRepository? = null

        fun get(context: Context): ContactRepository =
            instance ?: synchronized(this) {
                instance ?: ContactRepository(context).also { instance = it }
            }
    }
}