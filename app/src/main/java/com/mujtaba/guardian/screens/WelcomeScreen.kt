package com.mujtaba.guardian.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mujtaba.guardian.R
import com.mujtaba.guardian.ui.theme.GuardianCard
import com.mujtaba.guardian.ui.theme.GuardianGreen
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.ui.theme.SosRed
import com.mujtaba.guardian.ui.theme.TextMuted

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
    onCreateAccount: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GuardianNavy)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // Illustration: ring + shield + floating chips
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(328.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(305.dp)
            ) {
                drawCircle(
                    color = Color(0xFF1C3858),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Image(
                painter = painterResource(R.drawable.ic_guardian_shield),
                contentDescription = "Guardian logo",
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(135.dp)
            )

            FloatingChip(
                label = "GPS",
                dotColor = GuardianGreen,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 44.dp, y = 93.dp)
            )
            FloatingChip(
                label = "SMS",
                dotColor = GuardianGreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-47).dp, y = 60.dp)
            )
            FloatingChip(
                label = "SOS",
                dotColor = SosRed,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .align(Alignment.TopEnd)
                    .offset(x = (-27).dp, y = 237.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Your Safety,\nOur Priority",
            color = Color.White,
            fontSize = 30.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "One tap alerts your trusted family and shares your live location, even when you can't use your phone.",
            color = TextMuted,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(Modifier.weight(1f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
        ) {
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GuardianGreen,
                    contentColor = GuardianNavy
                )
            ) {
                Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onLogin,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, GuardianGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GuardianGreen)
                ) {
                    Text("Login", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onCreateAccount,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, Color(0xFF254060)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("Create Account", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun FloatingChip(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(GuardianCard)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}