-- Migration 003: Sensor Readings (Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway) & Device Heartbeats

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

CREATE INDEX IF NOT EXISTS idx_sensor_readings_device_recorded ON sensor_readings (device_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_sensor_readings_gateway ON sensor_readings (gateway_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_device_heartbeats_device_recorded ON device_heartbeats (device_id, recorded_at DESC);
