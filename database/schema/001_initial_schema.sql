-- ============================================================================
-- SAHAAY Emergency Communication System — PostgreSQL Core Schema
-- Version: 1.0
-- Regional Defaults: India (+91), Asia/Kolkata (IST, UTC+05:30)
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Users Table (Optional Server Accounts; Android app works 100% offline without registration)
CREATE TABLE IF NOT EXISTS users (
    user_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(120) NOT NULL,
    mobile_number  VARCHAR(20)  NOT NULL UNIQUE,
    password_hash  TEXT         NOT NULL,
    profile_image  TEXT,
    role           VARCHAR(32)  NOT NULL DEFAULT 'responder',
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Emergency Contacts per User
CREATE TABLE IF NOT EXISTS emergency_contacts (
    contact_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID         NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    name           VARCHAR(120) NOT NULL,
    phone_number   VARCHAR(20)  NOT NULL,
    relation       VARCHAR(64)  NOT NULL DEFAULT 'Emergency Contact',
    is_primary     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 3. LoRa Gateways Registry
CREATE TABLE IF NOT EXISTS gateways (
    gateway_id     VARCHAR(64)  PRIMARY KEY,
    owner_user_id  UUID         REFERENCES users(user_id) ON DELETE SET NULL,
    name           VARCHAR(120) NOT NULL,
    transport_kind VARCHAR(32)  NOT NULL CHECK (transport_kind IN ('BLUETOOTH_LE', 'USB_SERIAL', 'LOCAL_LAN', 'MQTT', 'REST')),
    region_name    VARCHAR(120) NOT NULL,
    latitude       DOUBLE PRECISION CHECK (latitude IS NULL OR (latitude BETWEEN -90 AND 90)),
    longitude      DOUBLE PRECISION CHECK (longitude IS NULL OR (longitude BETWEEN -180 AND 180)),
    status         VARCHAR(32)  NOT NULL DEFAULT 'REGISTERED',
    last_heartbeat TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 4. Field LoRa Transceiver Devices
CREATE TABLE IF NOT EXISTS devices (
    device_id      VARCHAR(64)  PRIMARY KEY,
    gateway_id     VARCHAR(64)  REFERENCES gateways(gateway_id) ON DELETE SET NULL,
    owner_user_id  UUID         REFERENCES users(user_id) ON DELETE SET NULL,
    firmware_ver   VARCHAR(32)  DEFAULT '1.0.0',
    battery_pct    INTEGER      CHECK (battery_pct IS NULL OR (battery_pct BETWEEN 0 AND 100)),
    last_seen_at   TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 5. Emergency Alerts (Authoritative Server Copy; Idempotent on alert_id)
CREATE TABLE IF NOT EXISTS alerts (
    alert_id       VARCHAR(96)  PRIMARY KEY,
    device_id      VARCHAR(64)  NOT NULL,
    gateway_id     VARCHAR(64)  NOT NULL,
    submitted_by   UUID         REFERENCES users(user_id) ON DELETE SET NULL,
    alert_type     VARCHAR(24)  NOT NULL CHECK (alert_type IN ('SOS', 'LANDSLIDE', 'MEDICAL', 'GENERAL')),
    message        TEXT         NOT NULL,
    latitude       DOUBLE PRECISION CHECK (latitude IS NULL OR (latitude BETWEEN -90 AND 90)),
    longitude      DOUBLE PRECISION CHECK (longitude IS NULL OR (longitude BETWEEN -180 AND 180)),
    source         VARCHAR(24)  NOT NULL DEFAULT 'hardware' CHECK (source IN ('hardware')),
    status         VARCHAR(24)  NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('PENDING', 'RECEIVED', 'DELAYED', 'ACKNOWLEDGED', 'RESOLVED')),
    region_name    VARCHAR(140) NOT NULL DEFAULT 'Himalayan Mesh Sector',
    rssi_dbm       INTEGER,
    snr_db         DOUBLE PRECISION,
    is_delayed     BOOLEAN      NOT NULL DEFAULT FALSE,
    occurred_at    TIMESTAMPTZ  NOT NULL,
    received_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 6. Notification / Dispatch Audit Log
CREATE TABLE IF NOT EXISTS notifications (
    notification_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID         REFERENCES users(user_id) ON DELETE CASCADE,
    alert_id        VARCHAR(96)  REFERENCES alerts(alert_id) ON DELETE CASCADE,
    channel         VARCHAR(32)  NOT NULL CHECK (channel IN ('PUSH', 'SOCKET', 'SMS', 'LOCAL')),
    delivery_state  VARCHAR(32)  NOT NULL DEFAULT 'DISPATCHED',
    detail          TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 7. Offline Synchronization Audit Logs
CREATE TABLE IF NOT EXISTS sync_logs (
    sync_log_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID         REFERENCES users(user_id) ON DELETE SET NULL,
    accepted_count  INTEGER      NOT NULL DEFAULT 0,
    duplicate_count INTEGER      NOT NULL DEFAULT 0,
    rejected_count  INTEGER      NOT NULL DEFAULT 0,
    client_platform VARCHAR(32)  NOT NULL DEFAULT 'android',
    synced_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 8. Field Sensor Readings (Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway -> Server)
CREATE TABLE IF NOT EXISTS sensor_readings (
    reading_id         VARCHAR(96)      PRIMARY KEY,
    device_id          VARCHAR(64)      NOT NULL,
    hill_hub_id        VARCHAR(64),
    gateway_id         VARCHAR(64)      NOT NULL,
    sensor_kind        VARCHAR(32)      NOT NULL CHECK (sensor_kind IN ('FLOOD_NODE', 'LANDSLIDE_NODE', 'WEATHER_NODE', 'MULTI_SENSOR')),
    water_level_cm     DOUBLE PRECISION,
    soil_moisture_pct  DOUBLE PRECISION CHECK (soil_moisture_pct IS NULL OR (soil_moisture_pct BETWEEN 0 AND 100)),
    tilt_deg           DOUBLE PRECISION,
    rainfall_mm        DOUBLE PRECISION,
    battery_pct        INTEGER          CHECK (battery_pct IS NULL OR (battery_pct BETWEEN 0 AND 100)),
    rssi_dbm           INTEGER,
    snr_db             DOUBLE PRECISION,
    hop_chain          VARCHAR(140)     NOT NULL DEFAULT 'Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway',
    threshold_breached BOOLEAN          NOT NULL DEFAULT FALSE,
    submitted_by       UUID             REFERENCES users(user_id) ON DELETE SET NULL,
    recorded_at        TIMESTAMPTZ      NOT NULL,
    received_at        TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

-- 9. Device & Gateway Heartbeat Telemetry
CREATE TABLE IF NOT EXISTS device_heartbeats (
    heartbeat_id       UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    device_id          VARCHAR(64) NOT NULL,
    gateway_id         VARCHAR(64),
    node_role          VARCHAR(32) NOT NULL DEFAULT 'FLOOD_NODE' CHECK (node_role IN ('FLOOD_NODE', 'HILL_HUB', 'GATEWAY', 'FIELD_NODE')),
    transport_protocol VARCHAR(32) NOT NULL DEFAULT 'LORA' CHECK (transport_protocol IN ('ESP_NOW', 'LORA', 'BLE', 'USB_SERIAL', 'MQTT', 'REST', 'SIM7600')),
    battery_pct        INTEGER     CHECK (battery_pct IS NULL OR (battery_pct BETWEEN 0 AND 100)),
    signal_dbm         INTEGER,
    firmware_ver       VARCHAR(32),
    status             VARCHAR(24) NOT NULL DEFAULT 'ONLINE',
    recorded_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

