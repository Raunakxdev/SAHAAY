# SAHAAY Architecture Overview

**Tagline:** CONNECTING PEOPLE. PROTECTING LIVES.

SAHAAY is an offline-first emergency communication application engineered for remote mountainous regions of India.

## 1. End-to-End Hardware & Full-Stack Architecture

```
+-----------------------------------------------------------------------+
| Field Telemetry Chain (Optional Physical Hardware)                    |
|   Flood / Tilt Node (ESP32)                                           |
|     -> ESP-NOW (2.4 GHz) -> Hill Hub (ESP32 + SX1262)                 |
|     -> LoRa (868 MHz)    -> Gateway (+ optional SIM7600 4G/SMS)       |
+-----------------------------------+-----------------------------------+
                                    | BLE GATT / USB-OTG / LAN / MQTT / REST
+-----------------------------------v-----------------------------------+
|                SAHAAY Native Android App (Kotlin/Compose)             |
|                                                                       |
|  Presentation (M3, Soft Ivory / Midnight Black / Neon Lime)           |
|    Home | Map (+ Pin Filters & Full-Screen Detail) | History | Profile|
|                                                                       |
|  Domain & UseCases                                                    |
|    ValidateAlertPayloadUseCase | ProcessIncomingAlertUseCase          |
|    SahaayHardwareStack (ESP32/ESP-NOW/LoRa/SIM7600 frame parsing)     |
|    GenerateDemoAlertUseCase (Isolated Demo Sandbox)                   |
|                                                                       |
|  Local Persistence (Authoritative Primary Store — Room SQLite v3)     |
|    alerts | sensor_readings | offline_map_regions | emergency_contacts|
|    sms_dispatch_logs | sync_queue                                     |
|    Jetpack DataStore + MapLibre Native OfflineManager                 |
+-----------------------------------+-----------------------------------+
                                    | Optional Sync (WorkManager + Retrofit)
                                    | Never blocks offline usage; Demo excluded
+-----------------------------------v-----------------------------------+
|              SAHAAY Backend Server (/backend Node.js + Express)        |
|                                                                       |
|  REST API (/api/v1) + Socket.IO Realtime Broadcast + MQTT Bridge      |
|  PostgreSQL (/database/schema & migrations 001..003)                  |
+-----------------------------------------------------------------------+
```

## 2. Offline-First Principles
1. **No Mandatory Login:** Launch, emergency reception, offline MapLibre navigation, History filtering, and Demo Mode operate with zero internet and zero server account.
2. **Idempotent Storage:** Alerts (`alert_id`) and sensor readings (`reading_id`) use deterministic primary keys in both Room SQLite and PostgreSQL (`ON CONFLICT DO NOTHING`).
3. **Demo vs. Hardware Isolation:** Demo alerts (`is_demo = true`, `[DEMO]` tag) are never added to `sync_queue`, never transmitted via SMS, and rejected by `/api/v1/sync/batch`.
