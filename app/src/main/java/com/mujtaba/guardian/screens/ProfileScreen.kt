package com.mujtaba.guardian.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.components.BottomTab
import com.mujtaba.guardian.components.GuardianBottomBar
import com.mujtaba.guardian.data.ContactRepository
import com.mujtaba.guardian.data.PhoneUtils
import com.mujtaba.guardian.data.UserProfile
import com.mujtaba.guardian.security.AccountManager
import com.mujtaba.guardian.security.PinManager
import com.mujtaba.guardian.sos.SosManager
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.TextMuted

private val ProfileBorder = Color(0xFF1E3D63)
private val ProfileAmber = Color(0xFFFFB547)

@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    onOpenContacts: () -> Unit,
    onLogout: () -> Unit,
    onTabSelected: (BottomTab) -> Unit
) {
    val context = LocalContext.current
    val profile = remember { UserProfile.get(context) }
    val name by profile.name.collectAsState()
    val contacts by remember { ContactRepository.get(context) }.contacts.collectAsState()
    // Read once each time the screen opens
    val hasPin = remember { PinManager.hasPin(context) }
    val permissionsOk = remember { SosManager.missingPermissions(context).isEmpty() }

    var editingName by remember { mutableStateOf(false) }

    val initials = name.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercase() }.ifBlank { "G" }
    val verified = contacts.filter { it.isVerified }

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
            Text("Profile", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))

            // Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(GuardianCard)
                        .border(2.dp, GuardianGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, color = GuardianGreen, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Text(name.ifBlank { "GUARDIAN user" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Edit name",
                    color = GuardianGreen,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { editingName = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            // Emergency contacts
            SectionTitle("Emergency Contacts")
            ProfileCard(onClick = onOpenContacts) {
                if (contacts.isEmpty()) {
                    Text("No contacts added yet. Tap to add.", color = TextMuted, fontSize = 14.sp)
                } else {
                    contacts.forEach { c ->
                        Row(modifier = Modifier.padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(PhoneUtils.display(c.phone), color = TextMuted, fontSize = 12.sp)
                            }
                            Text(
                                if (c.isVerified) "Verified" else "Pending",
                                color = if (c.isVerified) GuardianGreen else ProfileAmber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Account security
            SectionTitle("Account Security")
            ProfileCard(onClick = onOpenSettings) {
                SecurityLine("PIN Lock", if (hasPin) "On" else "Off", hasPin)
                SecurityLine("Data encryption", "AES-256 (Keystore)", true)
                SecurityLine("Verified contacts", "${verified.size} of ${contacts.size}", verified.isNotEmpty())
                SecurityLine("Permissions", if (permissionsOk) "All allowed" else "Missing", permissionsOk)
                SecurityLine("Two-Step Verification", "Phase 2 (Firebase)", false)
            }
            Spacer(Modifier.height(6.dp))
            Text("Tap a card to manage it.", color = TextMuted, fontSize = 12.sp)

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Log out",
                color = Color(0xFFFF5263),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFFFF5263), RoundedCornerShape(16.dp))
                    .clickable {
                        AccountManager.logout(context)
                        onLogout()
                    }
                    .padding(vertical = 14.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))
        }

        GuardianBottomBar(selected = BottomTab.Profile, onSelect = onTabSelected)
    }

    if (editingName) {
        var newName by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            containerColor = GuardianCard,
            title = { Text("Edit name", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("This name is used in your SOS messages.", color = TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { if (it.length <= 40) newName = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GuardianNavy,
                            unfocusedContainerColor = GuardianNavy,
                            focusedBorderColor = GuardianGreen,
                            unfocusedBorderColor = ProfileBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = GuardianGreen
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        profile.saveName(newName)
                        editingName = false
                    }
                ) { Text("Save", color = GuardianGreen, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) { Text("Cancel", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ProfileCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GuardianCard)
            .border(1.dp, ProfileBorder, shape)
            .clickable { onClick() }
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun SecurityLine(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            color = if (ok) GuardianGreen else ProfileAmber,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}