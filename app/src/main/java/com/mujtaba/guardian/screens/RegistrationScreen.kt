package com.mujtaba.guardian.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted


// yaha avatar show hoga name ka
@Composable
fun RegistrationScreen(
    onBack: () -> Unit,
    /** Returns null on success, or an error message to show. */
    onCreateAccount: (name: String, phone: String, email: String, password: String) -> String?,
    onLogin: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun validate(): String? = when {
        name.isBlank() -> "Please enter your full name"
        phone.filter { it.isDigit() }.length < 10 -> "Enter a valid phone number"
        !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
            "Enter a valid email address"
        password.length < 8 -> "Password must be at least 8 characters"
        password != confirm -> "Passwords do not match"
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GuardianNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        // Top bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(GuardianCard)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = "Create Account",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Join Guardian",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Set up your protected account in a minute.",
            color = TextMuted,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(20.dp))

        FormField(
            label = "Full Name",
            value = name,
            onValueChange = { name = it; error = null },
            placeholder = "Your full name",
            icon = Icons.Filled.Person,
            keyboardType = KeyboardType.Text
        )
        Spacer(Modifier.height(14.dp))
        FormField(
            label = "Phone Number",
            value = phone,
            onValueChange = { phone = it; error = null },
            placeholder = "+92 300 1234567",
            icon = Icons.Filled.Phone,
            keyboardType = KeyboardType.Phone
        )
        Spacer(Modifier.height(14.dp))
        FormField(
            label = "Email Address",
            value = email,
            onValueChange = { email = it; error = null },
            placeholder = "name@email.com",
            icon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(14.dp))
        FormField(
            label = "Password",
            value = password,
            onValueChange = { password = it; error = null },
            placeholder = "At least 8 characters",
            icon = Icons.Filled.Lock,
            keyboardType = KeyboardType.Password,
            isPassword = true
        )
        Spacer(Modifier.height(14.dp))
        FormField(
            label = "Confirm Password",
            value = confirm,
            onValueChange = { confirm = it; error = null },
            placeholder = "Re-enter password",
            icon = Icons.Filled.Lock,
            keyboardType = KeyboardType.Password,
            isPassword = true,
            imeAction = ImeAction.Done
        )

        Spacer(Modifier.height(18.dp))

        // Info card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0A2038))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon = Icons.Filled.Lock)
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Your contacts and location are shared only during an alert.",
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(text = it, color = SosRed, fontSize = 13.sp)
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                val result = validate()
                error = result ?: onCreateAccount(name.trim(), phone.trim(), email.trim(), password)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = GuardianGreen,
                contentColor = GuardianNavy
            )
        ) {
            Text("Create Account", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Text("Already have an account?  ", color = TextMuted, fontSize = 14.sp)
            Text(
                text = "Log in",
                color = GuardianGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onLogin)
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B223D)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GuardianGreen,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Next
) {
    Text(
        text = label,
        color = TextMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        placeholder = { Text(placeholder, color = TextMuted.copy(alpha = 0.7f)) },
        leadingIcon = { IconBadge(icon) },
        visualTransformation = if (isPassword) PasswordVisualTransformation()
        else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = GuardianCard,
            unfocusedContainerColor = GuardianCard,
            focusedBorderColor = GuardianGreen,
            unfocusedBorderColor = Color(0xFF1E3D63),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = GuardianGreen
        )
    )
}