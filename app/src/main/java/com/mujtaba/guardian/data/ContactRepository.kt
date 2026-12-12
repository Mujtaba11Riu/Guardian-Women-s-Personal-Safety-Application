package com.mujtaba.guardian.data

import android.content.Context
import com.mujtaba.guardian.security.SecureStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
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

    /** Will be called by the SMS verification step (next part of the project). */
    fun markVerified(id: String) {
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