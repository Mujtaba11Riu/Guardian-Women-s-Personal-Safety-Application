package com.mujtaba.guardian

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mujtaba.guardian.components.BottomTab
import com.mujtaba.guardian.screens.HomeScreen
import com.mujtaba.guardian.screens.RegistrationScreen
import com.mujtaba.guardian.screens.SplashScreen
import com.mujtaba.guardian.screens.WelcomeScreen
import com.mujtaba.guardian.ui.theme.GuardianNavy

import com.mujtaba.guardian.screens.SosActivatedScreen

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val REGISTER = "register"
    const val HOME = "home"
    const val CONTACTS = "contacts"
    const val LOCATION = "location"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val SOS = "sos"
}

@Composable
fun GuardianNavHost() {
    val nav = rememberNavController()
    var userName by remember { mutableStateOf("") }

    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                nav.navigate(Routes.WELCOME) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onGetStarted = { nav.navigate(Routes.REGISTER) },
                onLogin = { nav.navigate(Routes.REGISTER) },
                onCreateAccount = { nav.navigate(Routes.REGISTER) }
            )
        }
        composable(Routes.REGISTER) {
            RegistrationScreen(
                onBack = { nav.popBackStack() },
                onLogin = { nav.popBackStack() },
                onCreateAccount = { name ->
                    userName = name
                    nav.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                userName = userName,
                onSosActivated = { nav.navigate(Routes.SOS) },
                onContacts = { nav.navigate(Routes.CONTACTS) },
                onLiveLocation = { nav.navigate(Routes.LOCATION) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onTabSelected = { tab ->
                    when (tab) {
                        BottomTab.Home -> Unit
                        BottomTab.Contacts -> nav.navigate(Routes.CONTACTS)
                        BottomTab.Location -> nav.navigate(Routes.LOCATION)
                        BottomTab.Profile -> nav.navigate(Routes.PROFILE)
                    }
                }
            )
        }
        composable(Routes.CONTACTS) { PlaceholderScreen("Contacts screen yahan aayegi") }
        composable(Routes.LOCATION) { PlaceholderScreen("Live Location screen yahan aayegi") }
        composable(Routes.PROFILE) { PlaceholderScreen("Profile screen yahan aayegi") }
        composable(Routes.SETTINGS) { PlaceholderScreen("Safety Settings screen yahan aayegi") }
        composable(Routes.SOS) {
            SosActivatedScreen(onCancelled = { nav.popBackStack() })
        }
    }
}

@Composable
private fun PlaceholderScreen(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GuardianNavy),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White)
    }
}