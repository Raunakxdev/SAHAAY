package com.example

import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.usecase.ValidateAlertPayloadUseCase
import com.example.utils.IndiaFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateAlertPayloadUseCaseTest {

    private val fixedNowMs = 1_760_000_000_000L
    private val validator = ValidateAlertPayloadUseCase(nowProvider = { fixedNowMs })

    @Test
    fun `valid hardware LoRa payload parses and validates correctly`() {
        val raw = """
            {
              "alert_id": "LORA-001",
              "device_id": "SAHAAY-DEVICE-001",
              "gateway_id": "GATEWAY-001",
              "alert_type": "SOS",
              "message": "Emergency assistance required",
              "latitude": 30.4021,
              "longitude": 79.3210,
              "timestamp": "$fixedNowMs",
              "source": "hardware",
              "status": "RECEIVED"
            }
        """.trimIndent()

        val payload = validator.parseJson(raw).getOrThrow()
        val alert = validator.validate(payload).getOrThrow()

        assertEquals("LORA-001", alert.alertId)
        assertEquals("SAHAAY-DEVICE-001", alert.deviceId)
        assertEquals(AlertType.SOS, alert.alertType)
        assertEquals(AlertSource.HARDWARE, alert.source)
        assertFalse(alert.isDemo)
        assertTrue(alert.hasCoordinates)
        assertEquals(AlertDeliveryStatus.RECEIVED, alert.status)
    }

    @Test
    fun `missing GPS coordinates are preserved as null and never invented`() {
        val raw = """
            {
              "alert_id": "LORA-NOGPS-002",
              "device_id": "SAHAAY-DEVICE-002",
              "gateway_id": "GATEWAY-001",
              "alert_type": "LANDSLIDE",
              "message": "Slope sensor triggered",
              "latitude": null,
              "longitude": null,
              "source": "hardware"
            }
        """.trimIndent()

        val payload = validator.parseJson(raw).getOrThrow()
        val alert = validator.validate(payload).getOrThrow()

        assertNull(alert.latitude)
        assertNull(alert.longitude)
        assertFalse(alert.hasCoordinates)
        assertEquals("Location unavailable", IndiaFormatters.formatCoordinates(alert.latitude, alert.longitude))
    }

    @Test
    fun `invalid JSON and missing required fields are rejected`() {
        assertTrue(validator.parseJson("{not-valid-json").isFailure)

        val missingDevice = validator.parseJson(
            """{"alert_id":"A1","device_id":"","alert_type":"SOS","message":"Help"}"""
        ).getOrThrow()
        assertTrue(validator.validate(missingDevice).isFailure)

        val partialGps = validator.parseJson(
            """{"alert_id":"A2","device_id":"DEV-1","alert_type":"SOS","message":"Help","latitude":30.4,"longitude":null}"""
        ).getOrThrow()
        assertTrue(validator.validate(partialGps).isFailure)
    }

    @Test
    fun `delayed packet older than 5 minutes is flagged as DELAYED`() {
        val tenMinsAgo = fixedNowMs - (10 * 60 * 1000L)
        val raw = """
            {
              "alert_id": "LORA-DELAY-003",
              "device_id": "SAHAAY-DEVICE-003",
              "gateway_id": "GATEWAY-002",
              "alert_type": "MEDICAL",
              "message": "Delayed relay packet",
              "timestamp": "$tenMinsAgo",
              "source": "hardware"
            }
        """.trimIndent()

        val alert = validator.validate(validator.parseJson(raw).getOrThrow()).getOrThrow()
        assertTrue(alert.isDelayedPacket)
        assertEquals(AlertDeliveryStatus.DELAYED, alert.status)
    }

    @Test
    fun `India formatting validates +91 numbers and IST DD_MM_YYYY format`() {
        assertEquals("+91 98765 43210", IndiaFormatters.normalizeIndianMobile("9876543210"))
        assertEquals("+91 98765 43210", IndiaFormatters.normalizeIndianMobile("+91 98765-43210"))
        assertNull(IndiaFormatters.normalizeIndianMobile("12345"))

        val formatted = IndiaFormatters.formatDateTimeIst(1_760_000_000_000L)
        assertTrue(formatted.endsWith("IST"))
        assertTrue(formatted.contains("/"))
    }
}
