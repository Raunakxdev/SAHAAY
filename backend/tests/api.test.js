import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import test from 'node:test';
import { createAuthMiddleware } from '../src/middleware/auth.js';
import { createSahaayService } from '../src/services/sahaayService.js';
import { verifyJwt } from '../src/utils/crypto.js';
import {
  normalizeIndianMobile,
  validateAlertInput,
  validateDeviceHeartbeatInput,
  validateSensorReadingInput
} from '../src/utils/validators.js';

function createInMemoryRepos() {
  const users = new Map();
  const alerts = new Map();
  const gateways = new Map();
  const devices = new Map();
  const heartbeats = [];
  const sensorReadings = new Map();
  const notifications = [];
  const syncLogs = [];

  return {
    users: {
      async findByMobile(mobile) {
        return [...users.values()].find((u) => u.mobile_number === mobile) || null;
      },
      async findById(id) {
        const u = users.get(id);
        if (!u) return null;
        const { password_hash: _, ...safe } = u;
        return safe;
      },
      async create({ name, mobile_number, password_hash, profile_image }) {
        const user_id = crypto.randomUUID();
        const record = { user_id, name, mobile_number, password_hash, profile_image, role: 'responder', created_at: new Date().toISOString() };
        users.set(user_id, record);
        const { password_hash: _, ...safe } = record;
        return safe;
      },
      async updateProfile(id, { name, profile_image }) {
        const u = users.get(id);
        if (!u) return null;
        if (name) u.name = name;
        if (profile_image !== undefined) u.profile_image = profile_image;
        const { password_hash: _, ...safe } = u;
        return safe;
      }
    },
    alerts: {
      async insertIfUnique(alert) {
        if (alerts.has(alert.alert_id)) return { inserted: false, alert: null };
        alerts.set(alert.alert_id, alert);
        return { inserted: true, alert };
      },
      async list({ type = null, status = null, limit = 100 } = {}) {
        return [...alerts.values()]
          .filter((a) => (!type || a.alert_type === type) && (!status || a.status === status))
          .slice(0, limit);
      },
      async updateStatus(alertId, status) {
        const existing = alerts.get(alertId);
        if (!existing) return null;
        existing.status = status;
        return existing;
      }
    },
    gateways: {
      async upsert(gw) {
        const row = { ...gw, status: 'ONLINE', last_heartbeat: new Date().toISOString() };
        gateways.set(gw.gateway_id, row);
        return row;
      },
      async list() { return [...gateways.values()]; },
      async recordHeartbeat(id) {
        const gw = gateways.get(id);
        if (!gw) return null;
        gw.status = 'ONLINE';
        gw.last_heartbeat = new Date().toISOString();
        return gw;
      },
      async getStatusList() {
        return [...gateways.values()].map((gw) => ({
          ...gw,
          live_status: gw.last_heartbeat ? 'ONLINE' : 'OFFLINE'
        }));
      }
    },
    devices: {
      async upsert(d) {
        const row = { ...d, last_seen_at: new Date().toISOString() };
        devices.set(d.device_id, row);
        return row;
      },
      async list() { return [...devices.values()]; },
      async recordHeartbeat(hb) {
        const existing = devices.get(hb.device_id) || { device_id: hb.device_id };
        devices.set(hb.device_id, {
          ...existing,
          gateway_id: hb.gateway_id || existing.gateway_id || null,
          battery_pct: hb.battery_pct ?? existing.battery_pct ?? null,
          firmware_ver: hb.firmware_ver || existing.firmware_ver || '1.0.0',
          last_seen_at: new Date().toISOString()
        });
        const entry = { heartbeat_id: crypto.randomUUID(), ...hb, recorded_at: new Date().toISOString() };
        heartbeats.push(entry);
        return entry;
      },
      async getStatusList() {
        return [...devices.values()].map((d) => {
          const latest = [...heartbeats].reverse().find((h) => h.device_id === d.device_id);
          return {
            ...d,
            node_role: latest?.node_role || 'FLOOD_NODE',
            transport_protocol: latest?.transport_protocol || 'LORA',
            signal_dbm: latest?.signal_dbm ?? null,
            live_status: d.last_seen_at ? 'ONLINE' : 'OFFLINE'
          };
        });
      }
    },
    sensorReadings: {
      async insertIfUnique(reading) {
        if (sensorReadings.has(reading.reading_id)) return { inserted: false, reading: null };
        sensorReadings.set(reading.reading_id, reading);
        return { inserted: true, reading };
      },
      async list({ deviceId = null, sensorKind = null, limit = 100 } = {}) {
        return [...sensorReadings.values()]
          .filter((r) => (!deviceId || r.device_id === deviceId) && (!sensorKind || r.sensor_kind === sensorKind))
          .slice(0, limit);
      }
    },
    notifications: {
      async create(entry) {
        notifications.push(entry);
        return entry;
      },
      async listByUser(userId) {
        return notifications.filter((n) => n.user_id === userId);
      }
    },
    syncLogs: {
      async record(entry) {
        syncLogs.push(entry);
        return entry;
      }
    }
  };
}

test('Indian mobile normalization & alert/sensor validation', () => {
  assert.equal(normalizeIndianMobile('9876543210'), '+91 9876543210');
  assert.equal(normalizeIndianMobile('+919876543210'), '+91 9876543210');
  assert.equal(normalizeIndianMobile('12345'), null);

  const demoRejected = validateAlertInput({
    alert_id: 'DEMO-1',
    device_id: 'SAHAAY-DEMO-001',
    alert_type: 'SOS',
    message: '[DEMO] test',
    source: 'demo'
  });
  assert.equal(demoRejected.valid, false);

  const invalidMoisture = validateSensorReadingInput({
    reading_id: 'SR-BAD-1',
    device_id: 'FLOOD-NODE-01',
    sensor_kind: 'FLOOD_NODE',
    soil_moisture_pct: 145
  });
  assert.equal(invalidMoisture.valid, false);

  const validSensor = validateSensorReadingInput({
    reading_id: 'SR-OK-1',
    device_id: 'FLOOD-NODE-01',
    hill_hub_id: 'HILL-HUB-01',
    gateway_id: 'GW-CHAMOLI',
    sensor_kind: 'FLOOD_NODE',
    water_level_cm: 275.5,
    battery_pct: 84,
    rssi_dbm: -88
  });
  assert.equal(validSensor.valid, true);
  assert.equal(validSensor.value.threshold_breached, true);

  const badHb = validateDeviceHeartbeatInput('NODE-1', { transport_protocol: 'ZIGBEE' });
  assert.equal(badHb.valid, false);
});

test('Auth registration, login, JWT verification, and offline sync idempotency', async () => {
  const jwtSecret = 'test-secret-key-32-chars-minimum-length';
  const repos = createInMemoryRepos();
  const emitted = [];
  const io = { emit: (event, data) => emitted.push({ event, data }) };
  const service = createSahaayService({ repos, jwtSecret, io });

  // 1. Register + verify JWT
  const reg = await service.registerUser({
    name: 'Aarav Rawat',
    mobile_number: '9876543210',
    password: 'StrongPassword123'
  });
  assert.equal(reg.user.mobile_number, '+91 9876543210');
  const claims = verifyJwt(reg.token, jwtSecret);
  assert.equal(claims.sub, reg.user.user_id);

  // 2. Auth middleware accepts valid token & rejects missing token
  const authMw = createAuthMiddleware(jwtSecret);
  let nextCalled = false;
  const reqValid = { headers: { authorization: `Bearer ${reg.token}` } };
  authMw(reqValid, { status: () => ({ json: () => {} }) }, () => { nextCalled = true; });
  assert.equal(nextCalled, true);
  assert.equal(reqValid.user.user_id, reg.user.user_id);

  // 3. Batch sync accepts hardware alerts & sensor readings, ignores duplicates, and rejects demo alerts
  const sync1 = await service.syncBatch({
    alerts: [
      {
        alert_id: 'HW-CHAMOLI-1',
        device_id: 'SAHAAY-NODE-1',
        gateway_id: 'GW-CHAMOLI',
        alert_type: 'LANDSLIDE',
        message: 'Slope movement above NH-7',
        latitude: 30.4021,
        longitude: 79.3210,
        source: 'hardware'
      },
      {
        alert_id: 'DEMO-LEAK-ATTEMPT',
        device_id: 'SAHAAY-DEMO-001',
        alert_type: 'SOS',
        message: '[DEMO] Test alert',
        source: 'demo'
      }
    ],
    sensor_readings: [
      {
        reading_id: 'SR-CHAMOLI-101',
        device_id: 'FLOOD-NODE-04',
        hill_hub_id: 'HILL-HUB-02',
        gateway_id: 'GW-CHAMOLI',
        sensor_kind: 'FLOOD_NODE',
        water_level_cm: 290,
        soil_moisture_pct: 68.5,
        battery_pct: 91,
        rssi_dbm: -86,
        snr_db: 7.4
      }
    ]
  }, reg.user.user_id);

  assert.deepEqual(sync1.accepted_ids, ['HW-CHAMOLI-1']);
  assert.deepEqual(sync1.accepted_reading_ids, ['SR-CHAMOLI-101']);
  assert.equal(sync1.rejected.length, 1);
  assert.equal(emitted.length, 2);

  // Duplicate retry is idempotent
  const sync2 = await service.syncBatch({
    alerts: [
      {
        alert_id: 'HW-CHAMOLI-1',
        device_id: 'SAHAAY-NODE-1',
        gateway_id: 'GW-CHAMOLI',
        alert_type: 'LANDSLIDE',
        message: 'Slope movement above NH-7',
        latitude: 30.4021,
        longitude: 79.3210,
        source: 'hardware'
      }
    ],
    sensor_readings: [
      {
        reading_id: 'SR-CHAMOLI-101',
        device_id: 'FLOOD-NODE-04',
        gateway_id: 'GW-CHAMOLI',
        sensor_kind: 'FLOOD_NODE',
        water_level_cm: 290
      }
    ]
  }, reg.user.user_id);
  assert.deepEqual(sync2.duplicate_ids, ['HW-CHAMOLI-1']);
  assert.deepEqual(sync2.duplicate_reading_ids, ['SR-CHAMOLI-101']);
  assert.equal(sync2.accepted_ids.length, 0);

  // 4. Status update + Gateway registration + Heartbeat + Sensor direct endpoint + Device Heartbeat
  const updated = await service.updateAlertStatus('HW-CHAMOLI-1', 'ACKNOWLEDGED');
  assert.equal(updated.status, 'ACKNOWLEDGED');

  const gw = await service.registerGateway({
    gateway_id: 'GW-CHAMOLI',
    name: 'Chamoli Ridge LoRa Relay',
    transport_kind: 'MQTT',
    region_name: 'Uttarakhand Sector'
  }, reg.user.user_id);
  assert.equal(gw.status, 'ONLINE');

  const srDirect = await service.ingestSensorReading({
    reading_id: 'SR-CHAMOLI-102',
    device_id: 'FLOOD-NODE-04',
    hill_hub_id: 'HILL-HUB-02',
    gateway_id: 'GW-CHAMOLI',
    sensor_kind: 'FLOOD_NODE',
    water_level_cm: 310.0,
    battery_pct: 90,
    rssi_dbm: -84
  }, reg.user.user_id);
  assert.equal(srDirect.inserted, true);
  const readingsList = await service.listSensorReadings({ deviceId: 'FLOOD-NODE-04' });
  assert.equal(readingsList.length, 2);

  await service.recordDeviceHeartbeat('FLOOD-NODE-04', {
    gateway_id: 'GW-CHAMOLI',
    node_role: 'FLOOD_NODE',
    transport_protocol: 'ESP_NOW',
    battery_pct: 90,
    signal_dbm: -62
  });
  const devStatuses = await service.getDeviceStatuses();
  assert.equal(devStatuses[0].device_id, 'FLOOD-NODE-04');
  assert.equal(devStatuses[0].live_status, 'ONLINE');
  assert.equal(devStatuses[0].transport_protocol, 'ESP_NOW');

  const gwStatuses = await service.getGatewayStatuses();
  assert.equal(gwStatuses[0].live_status, 'ONLINE');
});

