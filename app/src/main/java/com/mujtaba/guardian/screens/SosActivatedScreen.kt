package com.mujtaba.guardian.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.security.PinManager
import com.mujtaba.guardian.sos.SosManager
import com.mujtaba.guardian.sos.SosStatus
import com.mujtaba.guardian.sos.StepState
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted
import kotlinx.coroutines.delay


private val CardBorder = Color(0xFF1E3D63)

@Composable
fun SosActivatedScreen(onCancelled: () -> Unit) {
    val context = LocalContext.current
    var seconds by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf(SosStatus()) }
    var showPinDialog by remember { mutableStateOf(false) }
    var permissionsChecked by remember { mutableStateOf(false) }
    // Saved across screen rotation so the SMS is never sent twice
    var started by rememberSaveable { mutableStateOf(false) }

    // Running timer
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            seconds++
        }
    }

    // If any permission is still missing, ask once, then continue with what was granted
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionsChecked = true }

    LaunchedEffect(Unit) {
        val missing = SosManager.missingPermissions(context)
        if (missing.isEmpty()) permissionsChecked = true
        else permissionLauncher.launch(missing.toTypedArray())
    }

    // The real emergency sequence: location -> SMS -> call
    LaunchedEffect(permissionsChecked) {
        if (permissionsChecked && !started) {
            started = true
            SosManager.trigger(context) { status = it }
        }
    }

    // Back button must not silently cancel an emergency
    BackHandler { showPinDialog = true }

    if (showPinDialog) {
        PinDialog(
            onDismiss = { showPinDialog = false },
            onConfirm = {
                showPinDialog = false
                onCancelled()
            }
        )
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
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            PulsingAlert()

            Spacer(Modifier.height(12.dp))

            Text(
                text = "EMERGENCY ALERT\nACTIVATED",
                color = Color.White,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Your trusted contacts are being notified",
                color = TextMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GuardianCard)
                    .padding(horizontal = 44.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "%02d:%02d".format(seconds / 60, seconds % 60),
                    color = SosRed,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(18.dp))

            StatusRow(title = "GPS Location", subtitle = status.locationText, state = status.location)
            Spacer(Modifier.height(10.dp))
            StatusRow(title = "Emergency SMS", subtitle = status.smsText, state = status.sms)
            Spacer(Modifier.height(10.dp))
            StatusRow(title = "Emergency Call", subtitle = status.callText, state = status.call)

            Spacer(Modifier.height(20.dp))

            OutlinedButton(
                onClick = { showPinDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, SosRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text("Cancel Emergency", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Cancelling requires your PIN to confirm",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))
        }

        // Bottom note bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B223D))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CardBorder)
            )
            Text(
                text = "Cancel only when you are safe",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 18.dp, horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun PulsingAlert() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            listOf(
                130f to 0.05f,
                118f to 0.08f,
                106f to 0.12f,
                94f to 0.18f,
                82f to 0.30f
            ).forEach { (r, a) ->
                drawCircle(
                    color = SosRed.copy(alpha = a),
                    radius = r.dp.toPx() * pulse,
                    center = center
                )
            }
            drawCircle(color = SosRed, radius = 67.dp.toPx(), center = center)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "!",
                color = Color.White,
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "ACTIVE",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp
            )
        }
    }
}

@Composable
private fun StatusRow(title: String, subtitle: String, state: StepState) {
    val shape = RoundedCornerShape(18.dp)
    val done = state == StepState.DONE
    val failed = state == StepState.FAILED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, CardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (done) Color(0xFF163D2E) else Color(0xFF3A2030)),
            contentAlignment = Alignment.Center
        ) {
            when {
                done -> Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Done",
                    tint = GuardianGreen,
                    modifier = Modifier.size(20.dp)
                )
                failed -> Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Failed",
                    tint = SosRed,
                    modifier = Modifier.size(20.dp)
                )
                else -> Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(SosRed)
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(text = subtitle, color = TextMuted, fontSize = 13.sp)
        }

        Text(
            text = when (state) {
                StepState.DONE -> "Done"
                StepState.FAILED -> "Failed"
                StepState.IN_PROGRESS -> "In progress"
                StepState.WAITING -> "Waiting"
            },
            color = if (done) GuardianGreen else SosRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PinDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val context = LocalContext.current
    val hasPin = remember { PinManager.hasPin(context) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GuardianCard,
        title = {
            Text("Cancel emergency?", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                if (!hasPin) {
                    // No PIN yet: allow cancel, but tell the user why that is risky
                    Text(
                        "You have not set a PIN, so anyone can cancel this alert. " +
                                "Set a PIN in Safety Settings.",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                } else {
                    Text("Enter your PIN to stop the alert.", color = TextMuted, fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                pin = it
                                error = null
                            }
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = error != null,
                        supportingText = if (error != null) {
                            { Text(error ?: "", color = SosRed) }
                        } else null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GuardianGreen,
                            unfocusedBorderColor = CardBorder,
                            cursorColor = GuardianGreen
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!hasPin) {
                    onConfirm()
                } else {
                    // Checks the salted hash, with lockout after 5 wrong tries
                    val result = PinManager.verify(context, pin)
                    if (result == null) onConfirm() else error = result
                }
            }) {
                Text("Confirm", color = SosRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep alert active", color = TextMuted)
            }
        }
    )
}