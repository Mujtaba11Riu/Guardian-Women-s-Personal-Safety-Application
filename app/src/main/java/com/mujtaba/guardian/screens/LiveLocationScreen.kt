package com.mujtaba.guardian.screens

import android.Manifest
import android.content.Intent
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.components.BottomTab
import com.mujtaba.guardian.components.GuardianBottomBar
import com.mujtaba.guardian.data.ContactRepository
import com.mujtaba.guardian.data.UserProfile
import com.mujtaba.guardian.location.LocationHelper
import com.mujtaba.guardian.sms.SmsSender
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val LocBorder = Color(0xFF1E3D63)

private fun mapLink(loc: Location): String {
    val lat = String.format(Locale.US, "%.6f", loc.latitude)
    val lng = String.format(Locale.US, "%.6f", loc.longitude)
    return "https://maps.google.com/?q=$lat,$lng"
}

@Composable
fun LiveLocationScreen(onTabSelected: (BottomTab) -> Unit) {
    val context = LocalContext.current
    val repo = remember { ContactRepository.get(context) }

    var location by remember { mutableStateOf<Location?>(null) }
    var hasPermission by remember { mutableStateOf(LocationHelper.hasPermission(context)) }
    var searching by remember { mutableStateOf(true) }
    var tracking by remember { mutableStateOf(true) }        // "Stop Sharing" turns this off
    var refreshKey by remember { mutableIntStateOf(0) }
    var showShareDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasPermission = LocationHelper.hasPermission(context) }

    // Updates the location every 10 seconds, only while this screen is open
    // and tracking is on. Leaving the screen stops it (privacy).
    LaunchedEffect(hasPermission, tracking, refreshKey) {
        if (!hasPermission || !tracking) {
            searching = false
            return@LaunchedEffect
        }
        while (true) {
            searching = true
            LocationHelper.getLocation(context)?.let { location = it }
            searching = false
            delay(10_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GuardianNavy)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text("Live Location", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                "Your location is only used while this screen is open or an SOS is active",
                color = TextMuted, fontSize = 14.sp
            )
            Spacer(Modifier.height(18.dp))

            if (!hasPermission) {
                InfoCard(
                    title = "Location permission needed",
                    body = "Allow location so GUARDIAN can add a map link to your SOS messages."
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Allow location") {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            } else {
                // "Map" card: big pin + coordinates (a real map needs a Google Maps API key)
                LocationCard(location = location, searching = searching, tracking = tracking)

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DataTile("LATITUDE", location?.let { String.format(Locale.US, "%.5f", it.latitude) } ?: "--", Modifier.weight(1f))
                    DataTile("LONGITUDE", location?.let { String.format(Locale.US, "%.5f", it.longitude) } ?: "--", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DataTile("ACCURACY", location?.let { "±${it.accuracy.roundToInt()} m" } ?: "--", Modifier.weight(1f))
                    DataTile(
                        "UPDATED",
                        location?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it.time)) } ?: "--",
                        Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))

                PrimaryButton("Share My Location", enabled = location != null) { showShareDialog = true }
                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        if (tracking) {
                            tracking = false
                            message = "Location updates stopped."
                        } else {
                            tracking = true
                            refreshKey++
                            message = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, if (tracking) SosRed else GuardianGreen)
                ) {
                    Text(
                        if (tracking) "Stop Sharing" else "Start Updating",
                        color = Color.White, fontWeight = FontWeight.SemiBold
                    )
                }

                location?.let { loc ->
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapLink(loc))))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open in Google Maps", color = TextMuted) }
                }

                message?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = GuardianGreen, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        GuardianBottomBar(selected = BottomTab.Location, onSelect = onTabSelected)
    }

    if (showShareDialog) {
        val loc = location
        val verified = repo.verifiedContacts
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            containerColor = GuardianCard,
            title = { Text("Share location", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Send your current location by SMS to ${verified.size} verified contact(s), " +
                            "or share it through another app.",
                    color = TextMuted, fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = verified.isNotEmpty() && loc != null,
                    onClick = {
                        if (loc != null) {
                            val name = UserProfile.get(context).name.value.ifBlank { "A GUARDIAN user" }
                            val text = "$name shared their location: ${mapLink(loc)} - GUARDIAN"
                            val sent = verified.count { SmsSender.send(context, it.phone, text) }
                            message = if (sent > 0) "Location sent to $sent contact(s)."
                            else "SMS failed. Check SMS permission and SIM."
                        }
                        showShareDialog = false
                    }
                ) { Text("Send SMS", color = GuardianGreen, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (loc != null) {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "My location: ${mapLink(loc)}")
                        }
                        context.startActivity(Intent.createChooser(share, "Share location"))
                    }
                    showShareDialog = false
                }) { Text("Other apps", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun LocationCard(location: Location?, searching: Boolean, tracking: Boolean) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, LocBorder, shape)
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(GuardianGreen.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GuardianGreen, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = when {
                !tracking -> "Updates paused"
                location == null && searching -> "Finding your location..."
                location == null -> "Location not found. Is GPS on?"
                else -> "Location found"
            },
            color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (tracking) "Refreshes every 10 seconds" else "Tap Start Updating to resume",
            color = TextMuted, fontSize = 13.sp
        )
    }
}

@Composable
private fun DataTile(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, LocBorder, shape)
            .padding(14.dp)
    ) {
        Text(label, color = TextMuted, fontSize = 11.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, LocBorder, shape)
            .padding(16.dp)
    ) {
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(body, color = TextMuted, fontSize = 13.sp)
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GuardianGreen,
            contentColor = GuardianNavy,
            disabledContainerColor = GuardianCard,
            disabledContentColor = TextMuted
        )
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}