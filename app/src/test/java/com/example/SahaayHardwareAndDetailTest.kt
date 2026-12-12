package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.SahaayDatabase
import com.example.data.repository.AlertRepositoryImpl
import com.example.data.repository.SensorRepositoryImpl
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.EmergencyAlert
import com.example.hardware.protocol.SahaayHardwareStack
import com.example.presentation.alerts.EmergencyAlertDetailScreen
import com.example.presentation.map.MapViewModel
import com.example.ui.theme.SahaayTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SahaayHardwareAndDetailTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun cleanUpDemoAlerts() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val container = (context as SahaayApplication).container
        runBlocking {
            container.alertRepository.resetAllDemoAlerts()
        }
    }

    @Test
    fun `sensor reading parser validates ESP-NOW LoRa frames and persists idempotently to Room`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SahaayDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val sensorRepo = SensorRepositoryImpl(db.sensorReadingDao())

            val validJson = """
                {
                  "reading_id": "SR-TEST-9001",
                  "device_id": "FLOOD-NODE-04",
                  "hill_hub_id": "HILL-HUB-02",
                  "gateway_id": "GW-CHAMOLI",
                  "sensor_kind": "FLOOD_NODE",
                  "water_level_cm": 280.0,
                  "soil_moisture_pct": 72.5,
                  "battery_pct": 88,
                  "rssi_dbm": -89
                }
            """.trimIndent()

            val parsed = SahaayHardwareStack.parseSensorReadingJson(validJson)
            assertTrue(parsed.isSuccess)
            val reading = parsed.getOrThrow()
            assertTrue(reading.thresholdBreached)
            assertEquals("FLOOD-NODE-04", reading.deviceId)

            assertTrue(sensorRepo.insertIfUnique(reading))
            assertFalse(sensorRepo.insertIfUnique(reading))

            val stored = sensorRepo.observeRecentReadings().first()
            assertEquals(1, stored.size)
            assertEquals("SR-TEST-9001", stored.first().readingId)

            val demoRejected = SahaayHardwareStack.parseSensorReadingJson(
                """{"reading_id":"SR-DEMO","device_id":"FLOOD-1","source":"demo","water_level_cm":120}"""
            )
            assertTrue(demoRejected.isFailure)

            val stages = SahaayHardwareStack.describeArchitectureStages(ConnectionStateLabel.NOT_CONFIGURED)
            assertEquals(4, stages.size)
            assertTrue(stages.all { it.connectionState != ConnectionStateLabel.CONNECTED })
        } finally {
            db.close()
        }
    }

    @Test
    fun `emergency alert detail view renders summary and updates status when Got It is tapped`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val container = (context as SahaayApplication).container
        val testAlert = EmergencyAlert(
            alertId = "MAP-PIN-DETAIL-01",
            deviceId = "SAHAAY-NODE-07",
            gatewayId = "GW-CHAMOLI",
            alertType = AlertType.LANDSLIDE,
            message = "Debris slide across NH-7 corridor near Helang",
            timestampEpochMs = 1_760_000_000_000L,
            latitude = 30.5214,
            longitude = 79.5122,
            source = AlertSource.DEMO,
            status = AlertDeliveryStatus.RECEIVED,
            isDemo = true,
            regionName = "Chamoli Sector"
        )
        runBlocking {
            AlertRepositoryImpl(container.database.alertDao()).insertIfUnique(testAlert)
        }

        val vm = MapViewModel(
            alertRepository = container.alertRepository,
            mapRepository = container.mapRepository,
            deviceLocationProvider = container.deviceLocationProvider,
            offlineDownloadManager = container.offlineMapDownloadManager,
            preferencesDataStore = container.preferencesDataStore,
            profileRepository = container.profileRepository,
            smsDispatcher = container.smsDispatcher,
            syncRepository = container.syncRepository
        )

        var centeredId: String? = null
        composeTestRule.setContent {
            SahaayTheme {
                EmergencyAlertDetailScreen(
                    alertId = testAlert.alertId,
                    viewModel = vm,
                    onBack = {},
                    onCenterOnMap = { centeredId = it }
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Debris slide across NH-7 corridor near Helang")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("alert_detail_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("alert_detail_screen")
            .performScrollToNode(hasTestTag("alert_detail_actions_card"))
        composeTestRule.onNodeWithTag("detail_acknowledge_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("alert_detail_screen")
            .performScrollToIndex(0)

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Alert acknowledged and saved locally.")
                .fetchSemanticsNodes().isNotEmpty()
        }

        val updated = runBlocking {
            container.alertRepository.getAllAlertsSnapshot().first { it.alertId == testAlert.alertId }
        }
        assertEquals(AlertDeliveryStatus.ACKNOWLEDGED, updated.status)

        composeTestRule.onNodeWithTag("alert_detail_screen")
            .performScrollToNode(hasTestTag("alert_detail_actions_card"))
        composeTestRule.onNodeWithTag("detail_center_on_map_button").performClick()
        assertEquals(testAlert.alertId, centeredId)
    }
}
