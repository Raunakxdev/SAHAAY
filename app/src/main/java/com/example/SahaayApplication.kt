package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.workers.GatewayHealthWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SahaayApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationManager.ensureChannelsCreated()
        container.connectivityMonitor.startMonitoring()
        container.gatewayManager.startListening()
        appScope.launch {
            container.mapRepository.ensureSeeded()
        }
        GatewayHealthWorker.schedule(this)
    }
}
