package com.mujtaba.guardian.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

/**
 * Sends plain SMS through the phone's SIM card. SMS goes over the cellular
 * network, so it works even when there is no mobile data or Wi-Fi.
 *
 * Note: SMS is NOT encrypted. The carrier can read it, so messages from this
 * app carry only the minimum (a name, a code or a map link).
 */
object SmsSender {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Returns true if the message was handed to the phone's SMS system,
     * false if permission is missing or sending failed (no SIM, airplane mode...).
     * true means "queued for sending", not "delivered".
     */
    fun send(context: Context, phone: String, message: String): Boolean {
        if (!hasPermission(context)) return false
        return try {
            val smsManager: SmsManager =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }

            // One SMS holds about 160 characters. Longer text is split into
            // parts and joined again on the receiver's phone.
            val parts = smsManager.divideMessage(message)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(phone, null, message, null, null)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}