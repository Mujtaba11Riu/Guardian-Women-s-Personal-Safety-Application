package com.mujtaba.guardian.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.components.BottomTab
import com.mujtaba.guardian.components.GuardianBottomBar
import com.mujtaba.guardian.data.ContactRepository
import com.mujtaba.guardian.data.PhoneUtils
import com.mujtaba.guardian.data.TrustedContact
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted

private val CardBorder = Color(0xFF1E3D63)
private val PendingAmber = Color(0xFFFFB547)
private val RelationSuggestions = listOf("Father", "Mother", "Brother", "Sister", "Husband", "Friend")

@Composable
fun TrustedContactsScreen(onTabSelected: (BottomTab) -> Unit) {
    val context = LocalContext.current
    val repo = remember { ContactRepository.get(context) }
    val contacts by repo.contacts.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TrustedContact?>(null) }
    var toDelete by remember { mutableStateOf<TrustedContact?>(null) }

    val verifiedCount = contacts.count { it.isVerified }
    val canAddMore = contacts.size < ContactRepository.MAX_CONTACTS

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

            Text(
                text = "Trusted Contacts",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "These people receive your SOS alerts",
                color = TextMuted,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(16.dp))

            InfoBanner(verified = verifiedCount, total = contacts.size)

            Spacer(Modifier.height(16.dp))

            if (contacts.isEmpty()) {
                EmptyState()
            } else {
                contacts.forEach { contact ->
                    ContactCard(
                        contact = contact,
                        onEdit = { editing = contact },
                        onDelete = { toDelete = contact }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { showAddDialog = true },
                enabled = canAddMore,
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
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (canAddMore) "Add New Contact"
                    else "Maximum ${ContactRepository.MAX_CONTACTS} contacts",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(24.dp))
        }

        GuardianBottomBar(selected = BottomTab.Contacts, onSelect = onTabSelected)
    }

    if (showAddDialog) {
        ContactDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, relation -> repo.add(name, phone, relation) }
        )
    }

    editing?.let { contact ->
        ContactDialog(
            initial = contact,
            onDismiss = { editing = null },
            onSave = { name, phone, relation -> repo.update(contact.id, name, phone, relation) }
        )
    }

    toDelete?.let { contact ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = GuardianCard,
            title = { Text("Remove contact?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${contact.name} will no longer receive your SOS alerts.",
                    color = TextMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repo.delete(contact.id)
                    toDelete = null
                }) { Text("Remove", color = SosRed, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Cancel", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun InfoBanner(verified: Int, total: Int) {
    val ready = verified > 0
    val accent = if (ready) GuardianGreen else PendingAmber
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = if (ready) "$verified of $total contacts will receive alerts"
                else "No verified contacts yet",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Only Verified contacts get your location. This stops strangers " +
                        "from being added to receive it.",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GuardianCard)
            .padding(vertical = 32.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(GuardianGreen.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Person, contentDescription = null, tint = GuardianGreen)
        }
        Spacer(Modifier.height(12.dp))
        Text("No contacts yet", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Add your father, brother or a close friend so they can be alerted in an emergency.",
            color = TextMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ContactCard(
    contact: TrustedContact,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GuardianCard)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(GuardianNavy),
            contentAlignment = Alignment.Center
        ) {
            Text(contact.initials, color = GuardianGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = contact.name,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                StatusBadge(verified = contact.isVerified)
            }
            Spacer(Modifier.height(3.dp))
            val sub = listOf(contact.relation, PhoneUtils.display(contact.phone))
                .filter { it.isNotBlank() }
                .joinToString("  ·  ")
            Text(text = sub, color = TextMuted, fontSize = 13.sp, maxLines = 1)
        }

        IconButton(onClick = onEdit) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit ${contact.name}", tint = TextMuted)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Remove ${contact.name}", tint = SosRed)
        }
    }
}

@Composable
private fun StatusBadge(verified: Boolean) {
    val color = if (verified) GuardianGreen else PendingAmber
    Text(
        text = if (verified) "Verified" else "Pending",
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/**
 * Add / edit dialog. [onSave] returns null on success (dialog closes)
 * or an error message (shown under the fields).
 */
@Composable
private fun ContactDialog(
    initial: TrustedContact?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, relation: String) -> String?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.let { PhoneUtils.display(it.phone) } ?: "") }
    var relation by remember { mutableStateOf(initial?.relation ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GuardianCard,
        title = {
            Text(
                text = if (initial == null) "Add Trusted Contact" else "Edit Contact",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                DialogField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = "Full name"
                )
                Spacer(Modifier.height(10.dp))
                DialogField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    label = "Mobile number (03XX XXXXXXX)",
                    keyboardType = KeyboardType.Phone
                )
                Spacer(Modifier.height(10.dp))
                DialogField(
                    value = relation,
                    onValueChange = { relation = it; error = null },
                    label = "Relation"
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RelationSuggestions.forEach { r ->
                        val selected = relation.equals(r, ignoreCase = true)
                        Text(
                            text = r,
                            color = if (selected) GuardianNavy else TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) GuardianGreen else GuardianNavy)
                                .clickable { relation = r; error = null }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (initial != null && initial.isVerified) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Changing the number will require verification again.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = SosRed, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = onSave(name, phone, relation)
                if (result == null) onDismiss() else error = result
            }) { Text("Save", color = GuardianGreen, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

@Composable
private fun DialogField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = GuardianNavy,
            unfocusedContainerColor = GuardianNavy,
            focusedBorderColor = GuardianGreen,
            unfocusedBorderColor = CardBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = GuardianGreen,
            unfocusedLabelColor = TextMuted,
            cursorColor = GuardianGreen
        )
    )
}