package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.SahaayDatabase
import com.example.data.repository.AlertRepositoryImpl
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.PacketIngestionResult
import com.example.domain.usecase.ProcessIncomingAlertUseCase
import com.example.domain.usecase.ValidateAlertPayloadUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SahaayDatabaseTest {

    private lateinit var db: SahaayDatabase
    private lateinit var repository: AlertRepositoryImpl
    private lateinit var processIncoming: ProcessIncomingAlertUseCase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SahaayDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AlertRepositoryImpl(db.alertDao())
        processIncoming = ProcessIncomingAlertUseCase(repository, ValidateAlertPayloadUseCase())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `duplicate alerts are rejected and demo reset preserves hardware alerts`() = runTest {
        val hwAlert = EmergencyAlert(
            alertId = "HW-100",
            deviceId = "SAHAAY-DEVICE-001",
            gatewayId = "GATEWAY-001",
            alertType = AlertType.SOS,
            message = "Real hardware SOS",
            timestampEpochMs = 1_760_000_000_000L,
            latitude = 30.4021,
            longitude = 79.3210,
            source = AlertSource.HARDWARE,
            status = AlertDeliveryStatus.RECEIVED,
            isDemo = false,
            regionName = "Chamoli, Uttarakhand"
        )
        val demoAlert = hwAlert.copy(
            alertId = "DEMO-100",
            deviceId = "SAHAAY-DEMO-001",
            source = AlertSource.DEMO,
            isDemo = true
        )

        assertTrue(repository.insertIfUnique(hwAlert))
        assertFalse(repository.insertIfUnique(hwAlert)) // duplicate ignored!
        assertTrue(repository.insertIfUnique(demoAlert))

        val allBefore = repository.observeAllAlerts().first()
        assertEquals(2, allBefore.size)

        repository.resetAllDemoAlerts()

        val allAfter = repository.observeAllAlerts().first()
        assertEquals(1, allAfter.size)
        assertEquals("HW-100", allAfter.first().alertId)
        assertFalse(allAfter.first().isDemo)
    }

    @Test
    fun `raw json ingestion rejects duplicate packet and saves valid packet`() = runTest {
        val json = """
            {
              "alert_id": "LORA-INGEST-1",
              "device_id": "SAHAAY-NODE-9",
              "gateway_id": "GW-CHAMOLI",
              "alert_type": "LANDSLIDE",
              "message": "Rockfall detected",
              "latitude": null,
              "longitude": null,
              "source": "hardware"
            }
        """.trimIndent()

        val first = processIncoming.processRawJson(json)
        val second = processIncoming.processRawJson(json)

        assertTrue(first is PacketIngestionResult.Accepted)
        assertTrue(second is PacketIngestionResult.DuplicateIgnored)
    }
}
