package com.mujtaba.guardian.data

enum class ContactStatus { PENDING, VERIFIED }

data class TrustedContact(
    val id: String,
    val name: String,
    /** Always stored in international format, e.g. +923001234567 */
    val phone: String,
    val relation: String,
    val status: ContactStatus = ContactStatus.PENDING
) {
    val isVerified: Boolean get() = status == ContactStatus.VERIFIED

    val initials: String
        get() = name.trim().split(" ").filter { it.isNotBlank() }
            .take(2).joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }
}

object PhoneUtils {
    /**
     * Accepts Pakistani mobile numbers in the common ways people type them
     * (0300 1234567, 03001234567, +92 300 1234567, 00923001234567)
     * and returns +923001234567, or null if the number is not valid.
     */
    fun normalizePk(input: String): String? {
        val d = input.filter { it.isDigit() || it == '+' }
        return when {
            Regex("^03\\d{9}$").matches(d) -> "+92" + d.drop(1)
            Regex("^\\+923\\d{9}$").matches(d) -> d
            Regex("^923\\d{9}$").matches(d) -> "+$d"
            Regex("^00923\\d{9}$").matches(d) -> "+" + d.drop(2)
            else -> null
        }
    }

    /** +923001234567 -> 0300 1234567 (easier to read on screen) */
    fun display(phone: String): String =
        if (phone.startsWith("+92") && phone.length == 13) {
            val local = "0" + phone.drop(3)
            local.take(4) + " " + local.drop(4)
        } else phone
}