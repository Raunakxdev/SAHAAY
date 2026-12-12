# SAHAAY – IoT-Based Multi-Hazard Early Warning System

**Connecting People. Protecting Lives.**

SAHAAY is an IoT-based disaster monitoring and early warning system designed to detect landslides, floods, and fires.

It combines ESP32 microcontrollers, sensors, LoRa wireless communication, a backend server, and an Android application to deliver disaster alerts.

## Key Features

- Multi-hazard monitoring for landslides, floods, and fires.
- Sensor-based environmental monitoring.
- Wireless communication using LoRa.
- LED and buzzer-based emergency alerts.
- Android application for disaster notifications.
- Node.js and Express backend.
- PostgreSQL database integration.

## System Architecture

### Box 1 – Sensor and Transmitter Unit

- ESP32 microcontroller
- Sensors for hazard monitoring
- LoRa transmitter

Collects sensor readings, processes them, and transmits alert information wirelessly.

### Box 2 – Receiver and Gateway Unit

- ESP32 microcontroller
- LoRa receiver
- LEDs and buzzer
- Display module

Receives alerts, activates local warnings, and communicates with the backend.

## Technology Stack

| Component | Technology |
|---|---|
| Hardware | ESP32, Sensors, LoRa |
| Firmware | Arduino IDE, C/C++ |
| Android | Kotlin, Jetpack Compose |
| Backend | Node.js, Express.js |
| Database | PostgreSQL |
| Notifications | Firebase Cloud Messaging |

## Project Structure

- `app/` – Android application
- `backend/` – Node.js backend
- `database/` – Database migrations
- `documentation/` – Project documentation
- `firmware/Box1_Sensor_Node/` – Box 1 firmware
- `firmware/Box2_Gateway/` – Box 2 firmware

## Working Flow

1. Sensors monitor environmental conditions.
2. Box 1 ESP32 processes sensor readings.
3. LoRa transmits alert information to Box 2.
4. Box 2 receives the alert and activates LEDs and buzzer.
5. The gateway communicates with the backend.
6. The Android application receives disaster alerts.

## Objective

To develop an affordable and connected early warning system that improves disaster awareness and helps communicate potential hazards in vulnerable areas.

## Author

**Raunak Kumar**

GitHub: [Raunakxdev](https://github.com/Raunakxdev)
