package com.mujtaba.guardian.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.security.PinManager
import com.mujtaba.guardian.sos.SosManager
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted

private val SettingsBorder = Color(0xFF1E3D63)
private val WarnAmber = Color(0xFFFFB547)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    // Changing this number makes the screen re-read PIN and permission status
    var refresh by remember { mutableIntStateOf(0) }
    var showPinDialog by remember { mutableStateOf(false) }

    val hasPin = remember(refresh) { PinManager.hasPin(context) }
    val missing = remember(refresh) { SosManager.missingPermissions(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refresh++ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GuardianNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.width(4.dp))
            Text("Safety Settings", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))

        // ---- Cancel PIN ----
        SettingsCard(
            title = "Cancel PIN",
            status = if (hasPin) "PIN is set" else "No PIN set: anyone holding your phone can cancel an SOS",
            ok = hasPin
        ) {
            Text(
                "The PIN is needed to stop an active alert, so an attacker cannot simply switch it off. " +
                        "Only a salted hash of the PIN is stored, never the PIN itself.",
                color = TextMuted, fontSize = 13.sp
            )
            Spacer(Modifier.height(12.dp))
            GreenButton(text = if (hasPin) "Change PIN" else "Set PIN") { showPinDialog = true }
        }

        Spacer(Modifier.height(14.dp))

        // ---- Permissions ----
        SettingsCard(
            title = "Permissions",
            status = if (missing.isEmpty()) "All permissions granted" else "${missing.size} permission(s) missing",
            ok = missing.isEmpty()
        ) {
            PermissionLine("Send SMS", "android.permission.SEND_SMS" !in missing)
            PermissionLine("Phone calls", "android.permission.CALL_PHONE" !in missing)
            PermissionLine(
                "Location",
                "android.permission.ACCESS_FINE_LOCATION" !in missing ||
                        "android.permission.ACCESS_COARSE_LOCATION" !in missing
            )
            if (missing.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                GreenButton(text = "Grant permissions") {
                    permissionLauncher.launch(missing.toTypedArray())
                }
                TextButton(onClick = {
                    // If the user tapped "Don't allow" twice, Android stops showing the popup.
                    // Then the only way is the app's page in phone Settings.
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.parse("package:${context.packageName}"))
                    )
                }) { Text("Open phone settings", color = TextMuted, fontSize = 13.sp) }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---- Volume trigger ----
        SettingsCard(
            title = "Volume Button SOS",
            status = "Press Volume Up 3 times to send an alert",
            ok = true
        ) {
            Text("Available in the next update.", color = TextMuted, fontSize = 13.sp)
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showPinDialog) {
        SetPinDialog(
            needsCurrent = hasPin,
            onDismiss = { showPinDialog = false },
            onSaved = {
                showPinDialog = false
                refresh++
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    status: String,
    ok: Boolean,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, SettingsBorder, shape)
            .padding(16.dp)
    ) {
        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(status, color = if (ok) GuardianGreen else WarnAmber, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun PermissionLine(name: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(name, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            if (granted) "Allowed" else "Missing",
            color = if (granted) GuardianGreen else SosRed,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GreenButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = GuardianGreen, contentColor = GuardianNavy)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun SetPinDialog(needsCurrent: Boolean, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GuardianCard,
        title = {
            Text(if (needsCurrent) "Change PIN" else "Set PIN", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                if (needsCurrent) {
                    PinField(current, { current = it; error = null }, "Current PIN")
                    Spacer(Modifier.height(10.dp))
                }
                PinField(newPin, { newPin = it; error = null }, "New PIN (4-6 digits)")
                Spacer(Modifier.height(10.dp))
                PinField(confirm, { confirm = it; error = null }, "Confirm new PIN")
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = SosRed, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // Changing the PIN needs the old one, otherwise anyone could reset it
                val currentError = if (needsCurrent) PinManager.verify(context, current) else null
                error = when {
                    currentError != null -> currentError
                    newPin != confirm -> "New PINs do not match"
                    else -> PinManager.setPin(context, newPin)
                }
                if (error == null) onSaved()
            }) { Text("Save", color = GuardianGreen, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

@Composable
private fun PinField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) onValueChange(it) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = GuardianNavy,
            unfocusedContainerColor = GuardianNavy,
            focusedBorderColor = GuardianGreen,
            unfocusedBorderColor = SettingsBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = GuardianGreen,
            unfocusedLabelColor = TextMuted,
            cursorColor = GuardianGreen
        )
    )
}