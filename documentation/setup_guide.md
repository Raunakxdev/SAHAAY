# SAHAAY Setup & Deployment Guide

## 1. Android Application (`/app`)
- **Language / UI:** Kotlin + Jetpack Compose (Material 3)
- **Min / Target SDK:** API 24 (Android 7.0) to API 36 (Android 16)
- **Build & Unit Tests:**
  ```bash
  gradle assembleDebug
  gradle :app:testDebugUnitTest
  ```

## 2. PostgreSQL Database (`/database`)
1. Create database in PostgreSQL 15+:
   ```bash
   psql -U postgres -c "CREATE DATABASE sahaay_db;"
   ```
2. Apply core schema and migrations in order:
   ```bash
   psql -U postgres -d sahaay_db -f database/schema/001_initial_schema.sql
   psql -U postgres -d sahaay_db -f database/migrations/002_sync_and_indexes.sql
   psql -U postgres -d sahaay_db -f database/migrations/003_sensors_and_heartbeats.sql
   ```

## 3. Node.js Backend Server (`/backend`)
1. Configure environment:
   ```bash
   cd backend
   cp .env.example .env
   # Set DATABASE_URL and a 32+ character JWT_SECRET inside .env
   ```
2. Install dependencies, run tests, and start server:
   ```bash
   npm install
   node --test tests/api.test.js
   npm start
   ```
3. To connect the Android app (optional): open **Profile -> Device & Technical Settings -> Server Backup & Sync**, enter your server URL (e.g., `http://10.0.2.2:4000` on Android Emulator or your gateway LAN IP), and register or sign in. All offline features operate with zero server dependency.

## 4. Physical Hardware & External Services Notes
- Physical **ESP32 (ESP-NOW)**, **SX1262/RFM95W LoRa**, and **SIM7600** hardware modules are required for live over-the-air sensor reception and cellular gateway backhaul; unattached hardware stays accurately marked **Not Connected / Not Configured**.
- Downloading online MapLibre tile regions requires internet connectivity and a remote tile style URL in **Map Settings**; when offline, SAHAAY renders its bundled local Himalayan corridor style (`asset://map/himalaya_style.json`).
