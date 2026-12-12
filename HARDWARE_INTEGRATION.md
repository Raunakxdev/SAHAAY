# SAHAAY — LoRa Hardware & Gateway Integration Guide

SAHAAY separates its **Local Offline Core** from its **Gateway Hardware & Optional Connectivity Layer** via the `GatewayAdapter` interface (`com.example.hardware.gateway.GatewayAdapter`).

## Data Flow Architecture

```text
LoRa Sensor / Distress Node
        ↓
LoRa Gateway (SX1262 / Heltec / RAK / Raspberry Pi Field Hub)
        ↓
Android Transport Interface (BLE GATT / USB-OTG Serial / Field Wi-Fi LAN / MQTT / REST)
        ↓
SAHAAY GatewayAdapter + GatewayManager
        ↓
ValidateAlertPayloadUseCase (Schema, GPS bounds, Delayed >5m detection)
        ↓
ProcessIncomingAlertUseCase -> Room Database (Duplicate alert_id prevention)
        ↓
Home Dashboard / Offline Map / History / Local Notification
```

## Common Alert JSON Schema

All hardware adapters normalize incoming packets to the standard SAHAAY payload (`GatewayAlertPayload`):

```json
{
  "alert_id": "unique-id",
  "device_id": "SAHAAY-DEVICE-001",
  "gateway_id": "GATEWAY-001",
  "alert_type": "SOS",
  "message": "Emergency assistance required",
  "latitude": null,
  "longitude": null,
  "timestamp": "1760000000000",
  "source": "hardware",
  "status": "RECEIVED",
  "rssi_dbm": -88,
  "snr": 6.5
}
```

## Transport Adapters & Readiness

1. **Bluetooth LE (`BluetoothGatewayAdapter`)**
   - Uses `BluetoothManager` & `BluetoothAdapter` with Android 12+ `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` runtime permissions.
   - Configured for Nordic UART GATT Service UUID (`6E400001-B5A3-F393-E0A9-E50E24DCCA9E`).
   - *Requires physical paired LoRa BLE peripheral to stream live packets.*

2. **USB Serial OTG (`UsbSerialGatewayAdapter`)**
   - Uses `android.hardware.usb.UsbManager` to enumerate attached USB-OTG serial bridges (CP2102 / CH340 / FT232 at `115200` baud).
   - *Requires physical USB-OTG LoRa transceiver connected to the phone.*

3. **Local Wi-Fi / LAN (`LanGatewayAdapter`)**
   - Connects offline over field Wi-Fi AP (default `192.168.4.1:8080`) using TCP socket reachability without internet access.

4. **MQTT Broker (`MqttGatewayAdapter`)**
   - Modular adapter interface for local Mosquitto or cloud ChirpStack/Meshtastic brokers (`sahaay/+/alerts`).

5. **HTTP REST (`RestGatewayAdapter`)**
   - Optional Retrofit + Moshi polling interface (`GET api/v1/alerts`) for command center synchronization when connectivity exists.
