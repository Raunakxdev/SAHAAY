package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.navigation.SahaayAppRoot
import com.example.ui.theme.SahaayTheme
import com.example.ui.theme.SoftIvory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = SoftIvory.toArgb(),
                darkScrim = SoftIvory.toArgb()
            )
        )
        val container = (application as SahaayApplication).container
        val initialOnboardingDone = runBlocking {
            container.profileRepository.userProfile.first().onboardingCompleted
        }

        setContent {
            SahaayTheme {
                SahaayAppRoot(
                    container = container,
                    onboardingCompleted = initialOnboardingDone
                )
            }
        }
    }
}
