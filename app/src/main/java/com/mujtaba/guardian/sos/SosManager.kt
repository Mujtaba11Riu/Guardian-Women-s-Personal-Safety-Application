package com.mujtaba.guardian.sos

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.mujtaba.guardian.data.ContactRepository
import com.mujtaba.guardian.data.UserProfile
import com.mujtaba.guardian.location.LocationHelper
import com.mujtaba.guardian.sms.SmsSender
import java.util.Locale
import kotlin.math.roundToInt

enum class StepState { WAITING, IN_PROGRESS, DONE, FAILED }

/** What the SOS screen shows for each channel. */
data class SosStatus(
    val location: StepState = StepState.WAITING,
    val locationText: String = "Waiting...",
    val sms: StepState = StepState.WAITING,
    val smsText: String = "Waiting...",
    val call: StepState = StepState.WAITING,
    val callText: String = "Waiting..."
)

/**
 * Runs the emergency sequence: 1) location  2) SMS to every VERIFIED contact
 * 3) call the first verified contact. Each step reports its result to the screen.
 */
object SosManager {

    val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.SEND_SMS,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun missingPermissions(context: Context): List<String> =
        REQUIRED_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }

    suspend fun trigger(context: Context, onUpdate: (SosStatus) -> Unit) {
        // Only verified contacts ever receive the user's location
        val contacts = ContactRepository.get(context).verifiedContacts
        val userName = UserProfile.get(context).name.value.ifBlank { "A GUARDIAN user" }

        var status = SosStatus()
        fun update(newStatus: SosStatus) {
            status = newStatus
            onUpdate(newStatus)
        }

        if (contacts.isEmpty()) {
            update(
                SosStatus(
                    StepState.FAILED, "Skipped",
                    StepState.FAILED, "No verified contacts. Add and verify one first.",
                    StepState.FAILED, "No contact to call"
                )
            )
            return
        }

        // 1. Location
        update(status.copy(location = StepState.IN_PROGRESS, locationText = "Getting location..."))
        val location = LocationHelper.getLocation(context)
        update(
            if (location != null) status.copy(
                location = StepState.DONE,
                locationText = "Found, accuracy ±${location.accuracy.roundToInt()} m"
            ) else status.copy(
                location = StepState.FAILED,
                locationText = "Not available (is GPS on?)"
            )
        )

        // 2. SMS (works without internet)
        update(status.copy(sms = StepState.IN_PROGRESS, smsText = "Sending..."))
        val message = buildMessage(userName, location)
        val sent = contacts.count { SmsSender.send(context, it.phone, message) }
        update(
            if (sent > 0) status.copy(
                sms = StepState.DONE,
                smsText = "Sent to $sent of ${contacts.size} contacts"
            ) else status.copy(
                sms = StepState.FAILED,
                smsText = "SMS failed. Check SIM and permission."
            )
        )

        // 3. Call the first verified contact
        val first = contacts.first()
        update(status.copy(call = StepState.IN_PROGRESS, callText = "Calling ${first.name}..."))
        update(
            if (placeCall(context, first.phone)) status.copy(
                call = StepState.DONE,
                callText = "Call started to ${first.name}"
            ) else status.copy(
                call = StepState.FAILED,
                callText = "Could not start the call"
            )
        )
    }

    /** Keeps the SMS short: SMS is not encrypted, so it carries only name + map link. */
    private fun buildMessage(name: String, location: Location?): String {
        val where = if (location != null) {
            // Locale.US so the decimal point is always "." (some languages use ",")
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            val lng = String.format(Locale.US, "%.6f", location.longitude)
            "Location: https://maps.google.com/?q=$lat,$lng"
        } else {
            "Location not available."
        }
        return "EMERGENCY! $name needs help. $where - GUARDIAN"
    }

    private fun placeCall(context: Context, phone: String): Boolean = try {
        val canCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                PackageManager.PERMISSION_GRANTED
        // Without permission we can still open the dialer with the number filled in
        val action = if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$phone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }
}

/**
 * Asks for SMS, call and location permissions when the Home screen opens,
 * so the user is not stopped by popups in the middle of an emergency.
 */
@Composable
fun RequestSosPermissions() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    LaunchedEffect(Unit) {
        val missing = SosManager.missingPermissions(context)
        if (missing.isNotEmpty()) launcher.launch(missing.toTypedArray())
    }
}