package com.mujtaba.guardian

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mujtaba.guardian.screens.RegistrationScreen
import com.mujtaba.guardian.screens.SplashScreen
import com.mujtaba.guardian.screens.WelcomeScreen

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val REGISTER = "register"
    const val HOME = "home"
}

@Composable
fun GuardianNavHost() {
    val nav = rememberNavController()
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
                onCreateAccount = {
                    nav.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.HOME) {
            // Placeholder, agle step mein asli Home screen (SOS button) banayenge
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Home screen yahan aayegi")
            }
        }
    }
}