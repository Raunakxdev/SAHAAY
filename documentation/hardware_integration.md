# LoRa, ESP32, ESP-NOW & SIM7600 Hardware Integration Guide

SAHAAY models the complete mountain telemetry chain in `com.example.hardware`:

`Flood Node (ESP32) -> ESP-NOW -> Hill Hub (ESP32 + SX1262) -> LoRa -> Gateway -> SAHAAY App`
with optional `SIM7600` 4G/SMS cellular backhaul at the gateway.

## Modular Android Transport Adapters
1. **Bluetooth LE (`BluetoothGatewayAdapter`):** Scans/connects via Android `BluetoothAdapter` & GATT (`BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`).
2. **USB Serial (`UsbSerialGatewayAdapter`):** Detects attached USB-UART LoRa bridges (e.g., ESP32/SX1262) via Android `UsbManager`.
3. **Local LAN / Wi-Fi (`LanGatewayAdapter`):** Connects directly to an on-site gateway TCP socket (zero internet required).
4. **MQTT (`MqttGatewayAdapter` + `/backend/src/mqtt/mqttGatewayBridge.js`):** Subscribes to `sahaay/+/alerts` and `sahaay/+/sensors`.
5. **Local REST (`RestGatewayAdapter`):** Receives/polls JSON packets over `/api/v1/alerts` and `/api/v1/sensors/readings`.

> Hardware status remains strictly `Not Configured` / `Not Connected` until a physical interface responds. SAHAAY never fabricates fake sensor connections.

## Standard Wire JSON Packet Formats

### Emergency Alert Packet
```json
{
  "alert_id": "LORA-CHAMOLI-9001",
  "device_id": "SAHAAY-NODE-04",
  "gateway_id": "GW-CHAMOLI-NH7",
  "alert_type": "LANDSLIDE",
  "message": "Boulder fall blocking single-lane carriageway near Helang.",
  "latitude": 30.5214,
  "longitude": 79.5122,
  "timestamp": "2026-11-12T08:15:00Z",
  "source": "hardware",
  "rssi_dbm": -91,
  "snr": 6.2,
  "region_name": "Chamoli Sector"
}
```

### Flood / Landslide Sensor Reading Packet
```json
{
  "reading_id": "SR-CHAMOLI-101",
  "device_id": "FLOOD-NODE-04",
  "hill_hub_id": "HILL-HUB-02",
  "gateway_id": "GW-CHAMOLI-NH7",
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
Packets pass `ValidateAlertPayloadUseCase` / `SahaayHardwareStack.parseSensorReadingJson` before entering Room SQLite, triggering local emergency notifications when applicable, and queuing non-demo records in `sync_queue`.
