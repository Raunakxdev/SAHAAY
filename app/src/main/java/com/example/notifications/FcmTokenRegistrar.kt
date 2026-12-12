package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.SahaayApplication
import com.example.data.remote.FcmTokenRequest
import kotlinx.coroutines.flow.first

object FcmTokenRegistrar {
    suspend fun register(context: Context, token: String) {
        val app = context.applicationContext as SahaayApplication
        val preferences = app.container.preferencesDataStore
        preferences.saveFcmToken(token)
        val session = preferences.backendSessionConfig.first()
        if (!session.isAuthenticated || session.serverBaseUrl.isBlank()) {
            Log.d("SAHAAY_FCM", "Token saved locally; sign in to the SAHAAY backend to register it.")
            return
        }
        val api = app.container.backendClient.createService(session.serverBaseUrl).getOrElse {
            Log.e("SAHAAY_FCM", "Cannot create backend client", it)
            return
        }
        val response = api.registerFcmToken("Bearer ${session.authToken}", FcmTokenRequest(token))
        if (response.isSuccessful) {
            Log.d("SAHAAY_FCM", "FCM token registered with SAHAAY backend.")
        } else {
            Log.e("SAHAAY_FCM", "FCM token registration failed: HTTP ${response.code()}")
        }
    }
}
