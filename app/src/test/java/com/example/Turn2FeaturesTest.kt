package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.SahaayDatabase
import com.example.data.repository.AlertRepositoryImpl
import com.example.data.repository.MapRepositoryImpl
import com.example.data.repository.SyncRepositoryImpl
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.OfflineMapRegion
import com.example.domain.model.OfflineMapStatus
import com.example.domain.model.PacketIngestionResult
import com.example.domain.usecase.CustomDemoAlertRequest
import com.example.domain.usecase.GenerateDemoAlertUseCase
import com.example.domain.usecase.ProcessIncomingAlertUseCase
import com.example.domain.usecase.ValidateAlertPayloadUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Turn2FeaturesTest {

    private lateinit var db: SahaayDatabase
    private lateinit var alertRepo: AlertRepositoryImpl
    private lateinit var mapRepo: MapRepositoryImpl
    private lateinit var syncRepo: SyncRepositoryImpl
    private lateinit var generateDemo: GenerateDemoAlertUseCase
    private lateinit var processIncoming: ProcessIncomingAlertUseCase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SahaayDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        alertRepo = AlertRepositoryImpl(db.alertDao())
        mapRepo = MapRepositoryImpl(db.offlineMapRegionDao())
        syncRepo = SyncRepositoryImpl(db.syncQueueDao())
        generateDemo = GenerateDemoAlertUseCase(alertRepo)
        processIncoming = ProcessIncomingAlertUseCase(
            alertRepository = alertRepo,
            validator = ValidateAlertPayloadUseCase(),
            syncRepository = syncRepo
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `custom demo alert stores distinct DEMO metadata and never queues for backend sync`() = runTest {
        val customTs = 1_760_012_345_000L
        val res = generateDemo.generateCustom(
            CustomDemoAlertRequest(
                alertType = AlertType.LANDSLIDE,
                customMessage = "Road blocked near Kedarnath Sonprayag bridge",
                latitude = 30.6311,
                longitude = 78.9964,
                omitGps = false,
                timestampEpochMs = customTs,
                deviceId = "SAHAAY-DEMO-KEDAR",
                regionName = "Sonprayag Trail"
            )
        )

        assertTrue(res.isSuccess)
        val saved = res.getOrThrow()
        assertTrue(saved.isDemo)
        assertEquals(AlertSource.DEMO, saved.source)
        assertEquals(AlertType.LANDSLIDE, saved.alertType)
        assertTrue(saved.message.startsWith("[DEMO]"))
        assertTrue(saved.regionName.contains("DEMO"))
        assertEquals(30.6311, saved.latitude ?: 0.0, 0.0001)
        assertEquals(78.9964, saved.longitude ?: 0.0, 0.0001)
        assertEquals(customTs, saved.timestampEpochMs)

        // Sync queue MUST remain empty for Demo alerts
        assertEquals(0, syncRepo.observePendingCount().first())
    }

    @Test
    fun `custom demo alert respects omitGps and validates invalid bounds`() = runTest {
        val invalid = generateDemo.generateCustom(
            CustomDemoAlertRequest(
                alertType = AlertType.SOS,
                customMessage = "Out of range GPS",
                latitude = 120.0,
                longitude = 79.0,
                omitGps = false
            )
        )
        assertTrue(invalid.isFailure)

        val noGps = generateDemo.generateCustom(
            CustomDemoAlertRequest(
                alertType = AlertType.MEDICAL,
                customMessage = "Hypothermia triage requested",
                latitude = 30.5,
                longitude = 79.5,
                omitGps = true
            )
        ).getOrThrow()

        assertNull(noGps.latitude)
        assertNull(noGps.longitude)
        assertTrue(noGps.isDemo)
    }

    @Test
    fun `hardware alert packet queues for backend sync while demo packet does not`() = runTest {
        val hwJson = """
            {
              "alert_id": "HW-CHAMOLI-777",
              "device_id": "SAHAAY-NODE-04",
              "gateway_id": "GW-CHAMOLI-NH7",
              "alert_type": "SOS",
              "message": "Distress signal on mountain pass",
              "latitude": 30.55,
              "longitude": 79.56,
              "source": "hardware"
            }
        """.trimIndent()

        val demoJson = """
            {
              "alert_id": "DEMO-CHAMOLI-778",
              "device_id": "SAHAAY-DEMO-04",
              "gateway_id": "GW-DEMO",
              "alert_type": "SOS",
              "message": "[DEMO] Simulated distress",
              "latitude": 30.55,
              "longitude": 79.56,
              "source": "demo"
            }
        """.trimIndent()

        assertTrue(processIncoming.processRawJson(hwJson) is PacketIngestionResult.Accepted)
        assertTrue(processIncoming.processRawJson(demoJson) is PacketIngestionResult.Accepted)

        val pending = syncRepo.getPendingItems()
        assertEquals(1, pending.size)
        assertEquals("HW-CHAMOLI-777", pending.first().entityId)
    }

    @Test
    fun `offline map custom region upsert, progress tracking, and deletion work cleanly`() = runTest {
        mapRepo.ensureSeeded()
        val customRegion = OfflineMapRegion(
            regionId = "custom_kedar_01",
            name = "Kedarnath Sector",
            stateName = "Custom MapLibre Area",
            centerLat = 30.7346,
            centerLon = 79.0669,
            minLat = 30.3846,
            maxLat = 31.0846,
            minLon = 78.6169,
            maxLon = 79.5169,
            minZoom = 6.0,
            maxZoom = 11.0,
            elevationMeters = 3583,
            estimatedSizeMb = 12.5f,
            status = OfflineMapStatus.AVAILABLE,
            isCustomSelection = true,
            lastVerifiedEpochMs = null
        )

        mapRepo.upsertCustomRegion(customRegion)
        mapRepo.updateRegionDownloadProgress(
            regionId = "custom_kedar_01",
            status = OfflineMapStatus.DOWNLOADING,
            progress = 64,
            downloadedBytes = 820_000L,
            completedTiles = 64,
            requiredTiles = 100,
            mapLibreRegionId = 42L,
            errorMessage = null
        )

        val midState = mapRepo.observeMapRegions().first().first { it.regionId == "custom_kedar_01" }
        assertEquals(OfflineMapStatus.DOWNLOADING, midState.status)
        assertEquals(64, midState.downloadProgress)
        assertEquals(42L, midState.mapLibreRegionId)

        mapRepo.updateRegionDownloadProgress(
            regionId = "custom_kedar_01",
            status = OfflineMapStatus.CACHED,
            progress = 100,
            downloadedBytes = 1_450_000L,
            completedTiles = 100,
            requiredTiles = 100,
            mapLibreRegionId = 42L,
            errorMessage = null
        )
        val cachedState = mapRepo.observeMapRegions().first().first { it.regionId == "custom_kedar_01" }
        assertEquals(OfflineMapStatus.CACHED, cachedState.status)
        assertNotNull(cachedState.lastVerifiedEpochMs)

        mapRepo.deleteCustomOrCachedRegion("custom_kedar_01")
        val afterDelete = mapRepo.observeMapRegions().first().any { it.regionId == "custom_kedar_01" }
        assertFalse(afterDelete)
    }
}
