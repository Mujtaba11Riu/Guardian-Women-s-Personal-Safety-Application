package com.mujtaba.guardian

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mujtaba.guardian.components.BottomTab
import com.mujtaba.guardian.data.ContactRepository
import com.mujtaba.guardian.screens.HomeScreen
import com.mujtaba.guardian.screens.LiveLocationScreen
import com.mujtaba.guardian.screens.LoginScreen
import com.mujtaba.guardian.screens.ProfileScreen
import com.mujtaba.guardian.screens.RegistrationScreen
import com.mujtaba.guardian.screens.SettingsScreen
import com.mujtaba.guardian.screens.SosActivatedScreen
import com.mujtaba.guardian.screens.SplashScreen
import com.mujtaba.guardian.screens.TrustedContactsScreen
import com.mujtaba.guardian.screens.WelcomeScreen
import com.mujtaba.guardian.sos.RequestSosPermissions
import com.mujtaba.guardian.ui.theme.GuardianNavy
import com.mujtaba.guardian.data.UserProfile
import com.mujtaba.guardian.security.AccountManager

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val REGISTER = "register"
    const val LOGIN = "login"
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
    val context = LocalContext.current
    val userProfile = remember { UserProfile.get(context) }
    val userName by userProfile.name.collectAsState()
    val contactRepo = remember { ContactRepository.get(context) }
    val contacts by contactRepo.contacts.collectAsState()

    // Bottom-bar tabs: go to the tab without piling screens on the back stack
    val onTabSelected: (BottomTab) -> Unit = { tab -> nav.navigateTab(tab) }

    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                // Logged in before -> Home. Has an account -> Login. New user -> Welcome.
                val next = when {
                    AccountManager.isLoggedIn(context) -> Routes.HOME
                    AccountManager.hasAccount(context) -> Routes.LOGIN
                    else -> Routes.WELCOME
                }
                nav.navigate(next) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onGetStarted = { nav.navigate(Routes.REGISTER) },
                onLogin = { nav.navigate(Routes.LOGIN) },
                onCreateAccount = { nav.navigate(Routes.REGISTER) }
            )
        }
        composable(Routes.REGISTER) {
            RegistrationScreen(
                onBack = { nav.popBackStack() },
                onLogin = {
                    nav.navigate(Routes.LOGIN) {
                        popUpTo(Routes.REGISTER) { inclusive = true }
                    }
                },
                onCreateAccount = { name, phone, email, password ->
                    val error = AccountManager.register(context, name, phone, email, password)
                    if (error == null) {
                        nav.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true } // clear the whole back stack
                        }
                    }
                    error
                }
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoggedIn = {
                    nav.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onCreateAccount = {
                    nav.navigate(Routes.REGISTER) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.HOME) {
            RequestSosPermissions()
            HomeScreen(
                userName = userName,
                totalContacts = contacts.size,
                verifiedContacts = contacts.count { it.isVerified },
                onSosActivated = { nav.navigate(Routes.SOS) },
                onContacts = { nav.navigate(Routes.CONTACTS) },
                onLiveLocation = { nav.navigate(Routes.LOCATION) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onTabSelected = onTabSelected
            )
        }
        composable(Routes.CONTACTS) { TrustedContactsScreen(onTabSelected = onTabSelected) }
        composable(Routes.LOCATION) { LiveLocationScreen(onTabSelected = onTabSelected) }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenContacts = { nav.navigateTab(BottomTab.Contacts) },
                onLogout = {
                    nav.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onTabSelected = onTabSelected
            )
        }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SOS) {
            SosActivatedScreen(onCancelled = { nav.popBackStack() })
        }
    }
}

private fun NavHostController.navigateTab(tab: BottomTab) {
    val route = when (tab) {
        BottomTab.Home -> Routes.HOME
        BottomTab.Contacts -> Routes.CONTACTS
        BottomTab.Location -> Routes.LOCATION
        BottomTab.Profile -> Routes.PROFILE
    }
    navigate(route) {
        popUpTo(Routes.HOME)
        launchSingleTop = true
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