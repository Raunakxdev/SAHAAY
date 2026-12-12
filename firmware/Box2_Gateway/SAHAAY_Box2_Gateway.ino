
#include <Arduino.h>
#include <SPI.h>
#include <Wire.h>
#include <RadioLib.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <WiFi.h>
#include <HTTPClient.h>
#include <ArduinoJson.h>

const char* WIFI_SSID = "50shadesOfGray";
const char* WIFI_PASSWORD = "2237443815";
const char* BACKEND_URL = "http://10.230.179.220:4000/api/v1/gateway/alerts";
const char* GATEWAY_ID = "SAHAAY-BOX2-GW";
const char* DEVICE_ID = "SAHAAY-BOX2";
const char* GATEWAY_API_KEY = "f655e5f44c287a8afcce15837f20ae423b525b33ae92b10f3913bbd0213fc651
";
#define LORA_NSS 5
#define LORA_DIO0 26
#define LORA_RESET 14
#define OLED_SDA 21
#define OLED_SCL 22
#define OLED_ADDRESS 0x3C
#define FIRE_RED 25
#define FIRE_GREEN 16

#define FLOOD_RED 27
#define FLOOD_GREEN 32

#define LANDSLIDE_RED 12
#define LANDSLIDE_GREEN 13
(base) vaibhavpandey@vaibhavs-MacBook-Air sahaay (1) % cd "$HOME/Downloads/sahaay (1)" && sed -n '1,220p' app/src/main/java/com/example/workers/SahaayWorkers.kt
package com.example.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.SahaayApplication
import com.example.data.remote.BackendAlertDto
import com.example.data.remote.SyncBatchRequest
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.model.SmsDeliveryState
import com.example.domain.model.SyncRecordState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Offline-safe periodic worker that verifies local Room map seed integrity,
 * refreshes hardware telemetry, and updates pending SMS dispatch logs when cellular
 * connectivity returns.
 */
class GatewayHealthWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SahaayApplication ?: return Result.success()
        val container = app.container
        return runCatching {
            container.mapRepository.ensureSeeded()
            container.connectivityMonitor.refresh()
            val snapshot = container.connectivityMonitor.readCurrentSnapshot()
            if (snapshot.cellularSimReady && !snapshot.isAirplaneMode) {
                val pending = container.smsRepository.getPendingLogs()
                for (log in pending) {
                    if (log.state == SmsDeliveryState.BLOCKED_AIRPLANE_MODE ||
                        log.state == SmsDeliveryState.FAILED_NO_CELLULAR
                    ) {
                        container.smsRepository.updateDispatchState(
                            id = log.id,
                            state = SmsDeliveryState.PENDING,
                            reason = "Cellular signal restored — ready for retry"
                        )
                    }
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "sahaay_offline_health_monitor"

        fun schedule(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<GatewayHealthWorker>(15, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}

/**
 * Optional Connectivity Layer Worker:
 * Runs only when network connectivity is available AND the user has configured
 * a SAHAAY backend server URL + JWT token. Performs idempotent batch synchronization
 * without ever deleting local emergency records.
 */
class BackendSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override suspend fun doWork(): Result {
        val app = applicationContext as? SahaayApplication ?: return Result.success()
        val container = app.container
        val session = container.profileRepository.backendSessionConfig.first()
        if (!session.isAuthenticated || !session.autoSyncEnabled) {
            return Result.success()
        }

        val api = container.backendClient.createService(session.serverBaseUrl)
            .getOrElse { return Result.success() }
        val bearer = "Bearer ${session.authToken}"

        val pending = container.syncRepository.getPendingItems()
        val alertDtos = mutableListOf<BackendAlertDto>()
        val itemIdsByAlertId = mutableMapOf<String, Long>()
        val sensorDtos = mutableListOf<com.example.data.remote.BackendSensorReadingDto>()
        val itemIdsByReadingId = mutableMapOf<String, Long>()
        val statusUpdates = mutableListOf<Triple<Long, String, String>>()

        for (item in pending) {
            if (item.entityType == "ALERT" && item.operation == "STATUS_UPDATE") {
                statusUpdates += Triple(item.id, item.entityId, item.payloadJson.trim())
            } else if (item.entityType == "ALERT") {
                val payload = runCatching {
                    json.decodeFromString(GatewayAlertPayload.serializer(), item.payloadJson)
                }.getOrNull()
                if (payload != null && payload.source != "demo") {
                    val alertId = payload.alertId ?: continue
                    alertDtos += BackendAlertDto(
                        alertId = alertId,
                        deviceId = payload.deviceId ?: "SAHAAY-DEVICE",
                        gatewayId = payload.gatewayId ?: "GATEWAY-001",
                        alertType = payload.alertType ?: "GENERAL",
                        message = payload.message ?: "",
                        latitude = payload.latitude,
                        longitude = payload.longitude,
                        timestamp = payload.timestamp ?: Instant.now().toString(),
                        source = "hardware",
                        status = payload.status ?: "RECEIVED",
                        regionName = payload.regionName
                    )
                    itemIdsByAlertId[alertId] = item.id
                }
            } else if (item.entityType == "SENSOR_READING") {
                val payload = runCatching {
                    json.decodeFromString(com.example.domain.model.SensorReadingWirePayload.serializer(), item.payloadJson)
                }.getOrNull()
                val readingId = payload?.readingId
                if (payload != null && !readingId.isNullOrBlank() && payload.source != "demo") {
                    sensorDtos += com.example.data.remote.BackendSensorReadingDto(
                        readingId = readingId,
                        deviceId = payload.deviceId ?: "FLOOD-NODE-01",
                        hillHubId = payload.hillHubId,
                        gatewayId = payload.gatewayId ?: "GATEWAY-001",
                        sensorKind = payload.sensorKind ?: "FLOOD_NODE",
                        waterLevelCm = payload.waterLevelCm,
                        soilMoisturePct = payload.soilMoisturePct,
                        tiltDeg = payload.tiltDeg,
                        rainfallMm = payload.rainfallMm,
                        batteryPct = payload.batteryPct,
                        rssiDbm = payload.rssiDbm,
                        snrDb = payload.snrDb,
                        hopChain = payload.hopChain,
                        thresholdBreached = payload.thresholdBreached == true,
                        recordedAt = payload.recordedAt ?: payload.timestamp ?: Instant.now().toString()
                    )
                    itemIdsByReadingId[readingId] = item.id
                }
            }
        }

        return runCatching {
            statusUpdates.forEach { (queueId, alertId, nextStatus) ->
                val patchRes = api.updateAlertStatus(
                    bearer,
                    alertId,
                    com.example.data.remote.AlertStatusPatchRequest(nextStatus)
                )
                if (patchRes.isSuccessful) {
                    container.syncRepository.markItemState(queueId, SyncRecordState.SYNCED, null)
                }
            }

            val response = api.syncBatch(bearer, SyncBatchRequest(alerts = alertDtos, sensorReadings = sensorDtos))
            if (response.isSuccessful) {
                val body = response.body()
                val syncedSet = ((body?.acceptedIds ?: emptyList()) + (body?.duplicateIds ?: emptyList())).toSet()
                itemIdsByAlertId.forEach { (alertId, queueId) ->
                    if (alertId in syncedSet || alertDtos.any { it.alertId == alertId }) {
                        container.syncRepository.markItemState(queueId, SyncRecordState.SYNCED, null)
                    }
                }
                val syncedReadings = ((body?.acceptedReadingIds ?: emptyList()) + (body?.duplicateReadingIds ?: emptyList())).toSet()
                itemIdsByReadingId.forEach { (readingId, queueId) ->
                    if (readingId in syncedReadings || sensorDtos.any { it.readingId == readingId }) {
                        container.syncRepository.markItemState(queueId, SyncRecordState.SYNCED, null)
                    }
                }
                // Merge remote alerts into local Room DB safely (idempotent duplicate protection)
                body?.remoteAlerts?.forEach { remote ->
                    val parsedMs = runCatching { Instant.parse(remote.timestamp).toEpochMilli() }
                        .getOrDefault(System.currentTimeMillis())
                    container.alertRepository.insertIfUnique(
                        EmergencyAlert(
                            alertId = remote.alertId,
                            deviceId = remote.deviceId,
                            gatewayId = remote.gatewayId,
                            alertType = AlertType.fromWire(remote.alertType),
                            message = remote.message,
                            timestampEpochMs = parsedMs,
                            latitude = remote.latitude,
                            longitude = remote.longitude,
                            source = AlertSource.HARDWARE,
                            status = AlertDeliveryStatus.fromWire(remote.status),
                            isDemo = false,
                            regionName = remote.regionName ?: "Remote Gateway Sector"
                        )
                    )
                }
                container.profileRepository.saveBackendSessionConfig(
                    session.copy(lastSyncEpochMs = System.currentTimeMillis())
                )
                Result.success()
            } else {
                pending.forEach {
                    container.syncRepository.markItemState(
(base) vaibhavpandey@vaibhavs-MacBook-Air sahaay (1) % 

#define BUZZER_PIN 33

#define SCREEN_WIDTH 128
#define SCREEN_HEIGHT 64
#define OLED_RESET -1

SX1278 radio = new Module(LORA_NSS, LORA_DIO0, LORA_RESET);

Adafruit_SSD1306 display(
  SCREEN_WIDTH,
  SCREEN_HEIGHT,
  &Wire,
  OLED_RESET
);

bool loraWorking = false;
bool oledWorking = false;

bool fireActive = false;
bool floodActive = false;
bool landslideActive = false;

unsigned long landslideStartTime = 0;

void updateOutputs() {
  digitalWrite(FIRE_RED, fireActive ? HIGH : LOW);
  digitalWrite(FIRE_GREEN, fireActive ? LOW : HIGH);

  digitalWrite(FLOOD_RED, floodActive ? HIGH : LOW);
  digitalWrite(FLOOD_GREEN, floodActive ? LOW : HIGH);

  digitalWrite(LANDSLIDE_RED, landslideActive ? HIGH : LOW);
  digitalWrite(LANDSLIDE_GREEN, landslideActive ? LOW : HIGH);

  digitalWrite(
    BUZZER_PIN,
    (fireActive || floodActive || landslideActive) ? HIGH : LOW
  );
}

void updateDisplay() {
  if (!oledWorking) return;

  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);

  display.setTextSize(2);
  display.setCursor(20, 0);
  display.println("SAHAAY");

  display.drawFastHLine(0, 21, 128, SSD1306_WHITE);

  display.setTextSize(1);
  display.setCursor(0, 26);

  if (!fireActive && !floodActive && !landslideActive) {
    display.println("SYSTEM STATUS: READY");
    display.println();
    display.println("Monitoring disasters");
    display.println("LoRa: CONNECTED");
  } else {
    display.println("!!! WARNING !!!");
    display.println();

    if (fireActive) {
      display.println("FIRE: ACTIVE");
    }

    if (floodActive) {
      display.println("FLOOD: ACTIVE");
    }

    if (landslideActive) {
      display.println("LANDSLIDE: ACTIVE");
    }

    display.println();
    display.println("TAKE PRECAUTIONS!");
  }

  display.display();
}

void initializeLoRa() {
  ConfigLoRa_t config;

  config.frequency = 433000000;
  config.bandwidth = 125000;
  config.spreadingFactor = 9;
  config.codingRate = 7;
  config.syncWord = 0x12;
  config.power = 10;
  config.preambleLength = 8;

  int state = radio.begin(config);

  if (state == RADIOLIB_ERR_NONE) {
    loraWorking = true;
    Serial.println("LoRa initialized successfully");
  } else {
    loraWorking = false;
    Serial.print("LoRa initialization failed: ");
    Serial.println(state);
  }
}

void processMessage(String message) {
  message.trim();

  Serial.print("RECEIVED: ");
  Serial.println(message);

  if (message == "FIRE_ON") {
    fireActive = true;
    Serial.println("FIRE ALERT ACTIVE");
  }
  else if (message == "FIRE_OFF") {
    fireActive = false;
    Serial.println("FIRE ALERT CLEARED");
  }
  else if (message == "FLOOD_ON") {
    floodActive = true;
    Serial.println("FLOOD ALERT ACTIVE");
  }
  else if (message == "FLOOD_OFF") {
    floodActive = false;
    Serial.println("FLOOD ALERT CLEARED");
  }
  else if (message == "LANDSLIDE_ON") {
    if (!landslideActive) {
      landslideStartTime = millis();
    }

    landslideActive = true;
    Serial.println("LANDSLIDE ALERT ACTIVE");
  }
  else if (message == "LANDSLIDE_OFF") {
    landslideActive = false;
    Serial.println("LANDSLIDE ALERT CLEARED");
  }
  else {
    Serial.println("UNKNOWN MESSAGE");
    return;
  }

  updateOutputs();
  updateDisplay();
}

void setup() {
  Serial.begin(115200);

  pinMode(FIRE_RED, OUTPUT);
  pinMode(FIRE_GREEN, OUTPUT);

  pinMode(FLOOD_RED, OUTPUT);
  pinMode(FLOOD_GREEN, OUTPUT);

  pinMode(LANDSLIDE_RED, OUTPUT);
  pinMode(LANDSLIDE_GREEN, OUTPUT);

  pinMode(BUZZER_PIN, OUTPUT);

  fireActive = false;
  floodActive = false;
  landslideActive = false;

  updateOutputs();

  Wire.begin(OLED_SDA, OLED_SCL);

  oledWorking = display.begin(
    SSD1306_SWITCHCAPVCC,
    OLED_ADDRESS
  );

  if (oledWorking) {
    Serial.println("OLED initialized successfully");
    updateDisplay();
  } else {
    Serial.println("OLED initialization failed");
  }

  SPI.begin(18, 19, 23, LORA_NSS);

  initializeLoRa();

  updateDisplay();

  Serial.println();
  Serial.println("==============================");
  Serial.println("SAHAAY BOX 2 READY");
  Serial.println("WAITING FOR ALERTS");
  Serial.println("==============================");
}

void loop() {
  if (loraWorking) {
    String message;

    int state = radio.receive(message);

    if (state == RADIOLIB_ERR_NONE) {
      processMessage(message);
    }
    else if (state != RADIOLIB_ERR_RX_TIMEOUT) {
      Serial.print("LoRa receive error: ");
      Serial.println(state);
    }
  }

  if (landslideActive &&
      millis() - landslideStartTime >= 6500) {

    landslideActive = false;

    Serial.println("LANDSLIDE BACKUP RESET");

    updateOutputs();
    updateDisplay();
  }
}
