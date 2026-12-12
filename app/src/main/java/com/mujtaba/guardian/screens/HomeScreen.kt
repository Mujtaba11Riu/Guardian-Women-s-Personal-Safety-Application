package com.mujtaba.guardian.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.components.BottomTab
import com.mujtaba.guardian.components.GuardianBottomBar
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted

private val CardBorder = Color(0xFF1E3D63)

@Composable
fun HomeScreen(
    userName: String,
    totalContacts: Int,
    verifiedContacts: Int,
    onSosActivated: () -> Unit,
    onContacts: () -> Unit,
    onLiveLocation: () -> Unit,
    onSettings: () -> Unit,
    onTabSelected: (BottomTab) -> Unit
) {
    val words = userName.trim().split(" ").filter { it.isNotBlank() }
    val firstName = words.firstOrNull() ?: "Friend"
    val initials = words.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "G" }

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

            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, $firstName",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Your personal safety companion",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(GuardianCard),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = GuardianGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Status pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF163D2E))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(GuardianGreen)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Protection Ready",
                    color = GuardianGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(8.dp))

            // SOS button
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SosButton(onActivated = onSosActivated)
            }

            Text(
                text = "Hold for emergency assistance",
                color = TextMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            // Status cards (static for now)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    label = "CONTACTS",
                    value = if (verifiedContacts > 0) "$verifiedContacts Ready" else "None ready",
                    sub = when {
                        totalContacts == 0 -> "Add a contact"
                        verifiedContacts == totalContacts -> "All verified"
                        else -> "${totalContacts - verifiedContacts} pending"
                    },
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "GPS",
                    value = "Active",
                    sub = "Accuracy ±5 m",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Quick Access",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickCard(
                    title = "Contacts",
                    subtitle = "$totalContacts trusted",
                    icon = Icons.Filled.Person,
                    onClick = onContacts,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                QuickCard(
                    title = "Live Location",
                    subtitle = "Share live",
                    icon = Icons.Filled.LocationOn,
                    onClick = onLiveLocation,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                QuickCard(
                    title = "Safety Settings",
                    subtitle = "Triggers",
                    icon = Icons.Filled.Settings,
                    onClick = onSettings,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            Spacer(Modifier.height(24.dp))
        }

        GuardianBottomBar(selected = BottomTab.Home, onSelect = onTabSelected)
    }
}

@Composable
private fun SosButton(onActivated: () -> Unit) {
    var holding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val currentOnActivated by rememberUpdatedState(onActivated)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(holding) {
        if (holding) {
            progress.animateTo(1f, tween(durationMillis = 3000, easing = LinearEasing))
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnActivated()
            holding = false
        } else {
            progress.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .size(270.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = center
            // soft glow rings
            listOf(
                135f to 0.05f,
                123f to 0.08f,
                112f to 0.12f,
                100f to 0.20f,
                85f to 0.35f
            ).forEach { (r, a) ->
                drawCircle(color = SosRed.copy(alpha = a), radius = r.dp.toPx(), center = c)
            }
            // main button
            drawCircle(color = SosRed, radius = 70.dp.toPx(), center = c)

            // hold progress arc
            if (progress.value > 0f) {
                val arcSize = 156.dp.toPx()
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    topLeft = Offset(c.x - arcSize / 2f, c.y - arcSize / 2f),
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SOS",
                color = Color.White,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = "HOLD 3s",
                color = Color.White,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, CardBorder, shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(GuardianGreen)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = TextMuted,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(text = sub, color = GuardianGreen, fontSize = 12.sp)
    }
}

@Composable
private fun QuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, CardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0B223D)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = GuardianGreen,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = TextMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}