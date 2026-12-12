# SAHAAY Backend REST & Realtime API Documentation

Base URL: `http://<server-host>:4000/api/v1`

All protected endpoints expect `Authorization: Bearer <jwt_token>`.

## Authentication
- `POST /api/v1/auth/register` — Registers a responder with `name`, Indian `+91` `mobile_number`, and `password` (`6+` chars). Returns `{ token, user }`.
- `POST /api/v1/auth/login` — Authenticates `+91` `mobile_number` and `password`. Returns `{ token, user }`.

Example login request:
```bash
curl -X POST http://localhost:4000/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"mobile_number":"+91 9876543210","password":"StrongPassword123"}'
```

## Profile
- `GET /api/v1/profile` — Returns authenticated user profile.
- `PUT /api/v1/profile` — Updates `name` and optional `profile_image`.

## Emergency Alerts & History
- `POST /api/v1/alerts` — Validates and persists a single hardware alert packet (`201 Created`, idempotent `200` on duplicate `alert_id`). Rejects `source: "demo"`.
- `GET /api/v1/alerts` & `GET /api/v1/alerts/history` — Supports `?type=SOS|LANDSLIDE|MEDICAL|GENERAL`, `?status=...`, `?limit=...`.
- `PATCH /api/v1/alerts/:alertId/status` — Updates alert delivery lifecycle (`RECEIVED`, `DELAYED`, `ACKNOWLEDGED`, `RESOLVED`). Emits `alert:status` over Socket.IO.

Example alert ingestion:
```json
POST /api/v1/alerts
{
  "alert_id": "LORA-CHAMOLI-9001",
  "device_id": "SAHAAY-NODE-04",
  "gateway_id": "GW-CHAMOLI-NH7",
  "alert_type": "LANDSLIDE",
  "message": "Boulder fall blocking carriageway near Helang.",
  "latitude": 30.5214,
  "longitude": 79.5122,
  "source": "hardware",
  "region_name": "Chamoli Sector"
}
```

## Field Sensor Readings
- `POST /api/v1/sensors/readings` — Validates and stores telemetry from Flood Nodes / Landslide Nodes (`201 Created`, idempotent `200` on duplicate `reading_id`). Emits `sensor:reading` over Socket.IO.
- `GET /api/v1/sensors/readings` — Lists recent sensor readings. Supports `?device_id=...`, `?sensor_kind=FLOOD_NODE|LANDSLIDE_NODE|WEATHER_NODE|MULTI_SENSOR`, `?limit=...`.

Example sensor reading payload (`Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway`):
```json
POST /api/v1/sensors/readings
{
  "reading_id": "SR-CHAMOLI-101",
  "device_id": "FLOOD-NODE-04",
  "hill_hub_id": "HILL-HUB-02",
  "gateway_id": "GW-CHAMOLI",
  "sensor_kind": "FLOOD_NODE",
  "water_level_cm": 290.5,
  "soil_moisture_pct": 68.5,
  "tilt_deg": 2.1,
  "rainfall_mm": 18.4,
  "battery_pct": 91,
  "rssi_dbm": -86,
  "snr_db": 7.4,
  "hop_chain": "Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway",
  "recorded_at": "2026-11-12T08:15:00Z"
}
```

## Offline Synchronization
- `POST /api/v1/sync/batch` — Accepts `{ alerts: [...], sensor_readings: [...] }` queued while the Android client was offline. Returns:
  ```json
  {
    "accepted_ids": ["HW-101"],
    "duplicate_ids": ["HW-100"],
    "rejected": [],
    "accepted_reading_ids": ["SR-CHAMOLI-101"],
    "duplicate_reading_ids": [],
    "rejected_readings": [],
    "remote_alerts": [...]
  }
  ```

## LoRa Gateways, Field Devices & Heartbeats
- `POST /api/v1/gateways` — Registers or updates a gateway (`BLUETOOTH_LE`, `USB_SERIAL`, `LOCAL_LAN`, `MQTT`, `REST`).
- `GET /api/v1/gateways` — Lists registered gateways.
- `GET /api/v1/gateways/status` — Returns gateways with computed `live_status` (`ONLINE` if heartbeat within 5 minutes, else `OFFLINE`).
- `POST /api/v1/gateways/:gatewayId/heartbeat` — Marks gateway `ONLINE` and refreshes `last_heartbeat`.
- `POST /api/v1/devices` & `GET /api/v1/devices` — Registers/lists LoRa & ESP32 field nodes.
- `GET /api/v1/devices/status` — Returns devices merged with latest heartbeat telemetry and computed `live_status`.
- `POST /api/v1/devices/:deviceId/heartbeat` — Records a heartbeat for `FLOOD_NODE`, `HILL_HUB`, `GATEWAY`, or `FIELD_NODE` across `ESP_NOW`, `LORA`, `BLE`, `USB_SERIAL`, `MQTT`, `REST`, or `SIM7600`.

## Notifications
- `GET /api/v1/notifications` — Returns audit log of dispatched notifications for the authenticated user.

## Socket.IO Events
- `alert:new` — Broadcast when a new hardware alert is ingested via REST, Batch Sync, or MQTT.
- `alert:status` — Broadcast when alert acknowledgement/resolution status changes.
- `sensor:reading` — Broadcast when new field sensor telemetry is recorded.
