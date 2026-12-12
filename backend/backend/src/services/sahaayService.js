import { hashPassword, signJwt, verifyPassword } from '../utils/crypto.js';
import {
  normalizeIndianMobile,
  validateAlertInput,
  validateDeviceHeartbeatInput,
  validateGatewayInput,
  validateSensorReadingInput,
  validateStatusPatch
} from '../utils/validators.js';

export function createSahaayService({ repos, jwtSecret, jwtExpiresInSeconds = 604800, io = null, smsGateway = null, firebaseAdmin = null }) {
  const sendAlertPush = async (userId, alert) => {
    if (!userId || !firebaseAdmin || !repos.fcmTokens) return { sent: 0, failed: 0 };
    const tokens = await repos.fcmTokens.listByUser(userId);
    if (!tokens.length) return { sent: 0, failed: 0 };
    const result = await firebaseAdmin.sendToTokens(tokens, alert);
    for (const token of result.invalidTokens || []) await repos.fcmTokens.deleteToken(token);
    await repos.notifications.create({ user_id: userId, alert_id: alert.alert_id, channel: 'FCM', delivery_state: result.successCount ? 'DISPATCHED' : 'FAILED', detail: `FCM ${result.successCount} delivered, ${result.failureCount} failed` });
    return { sent: result.successCount, failed: result.failureCount };
  };
  return {
    async registerUser({ name, mobile_number, password, profile_image = null }) {
      const cleanName = String(name || '').trim();
      const normalizedMobile = normalizeIndianMobile(mobile_number);
      if (!cleanName || !normalizedMobile || String(password || '').length < 6) {
        const err = new Error('Valid name, +91 mobile number, and 6+ character password are required');
        err.statusCode = 400;
        throw err;
      }

      const existing = await repos.users.findByMobile(normalizedMobile);
      if (existing) {
        const err = new Error('Mobile number is already registered');
        err.statusCode = 409;
        throw err;
      }

      const password_hash = hashPassword(password);
      const user = await repos.users.create({
        name: cleanName,
        mobile_number: normalizedMobile,
        password_hash,
        profile_image
      });
      const token = signJwt(
        { sub: user.user_id, mobile_number: user.mobile_number, role: user.role },
        jwtSecret,
        jwtExpiresInSeconds
      );
      return { token, user };
    },

    async loginUser({ mobile_number, password }) {
      const normalizedMobile = normalizeIndianMobile(mobile_number);
      if (!normalizedMobile || !password) {
        const err = new Error('Valid +91 mobile number and password are required');
        err.statusCode = 400;
        throw err;
      }

      const userRow = await repos.users.findByMobile(normalizedMobile);
      if (!userRow || !verifyPassword(password, userRow.password_hash)) {
        const err = new Error('Invalid credentials');
        err.statusCode = 401;
        throw err;
      }

      const token = signJwt(
        { sub: userRow.user_id, mobile_number: userRow.mobile_number, role: userRow.role },
        jwtSecret,
        jwtExpiresInSeconds
      );
      const { password_hash: _, ...safeUser } = userRow;
      return { token, user: safeUser };
    },

    async getProfile(userId) {
      const user = await repos.users.findById(userId);
      if (!user) {
        const err = new Error('User not found');
        err.statusCode = 404;
        throw err;
      }
      return user;
    },

    async updateProfile(userId, payload) {
      const updated = await repos.users.updateProfile(userId, {
        name: payload?.name ? String(payload.name).trim() : null,
        profile_image: payload?.profile_image ?? null
      });
      if (!updated) {
        const err = new Error('User not found');
        err.statusCode = 404;
        throw err;
      }
      return updated;
    },

    async ingestAlert(rawPayload, userId = null) {
      const check = validateAlertInput(rawPayload);
      if (!check.valid) {
        const err = new Error(check.error);
        err.statusCode = 400;
        throw err;
      }
      const { inserted, alert } = await repos.alerts.insertIfUnique(check.value, userId);
      if (inserted && alert) {
        if (io) {
          io.emit('alert:new', alert);
        }
        await repos.notifications.create({
          user_id: userId,
          alert_id: alert.alert_id,
          channel: 'SOCKET',
          delivery_state: 'DISPATCHED',
          detail: `${alert.alert_type} from ${alert.device_id}`
        });
        if (smsGateway?.isConfigured()) {
          await smsGateway.dispatchEmergencySms({ alert, recipients: [] }).catch(() => null);
        }
        await sendAlertPush(userId, alert).catch((err) => {
          console.error('[SAHAAY-FCM] Push delivery failed:', err.message);
        });
      }
      return { inserted, alert_id: check.value.alert_id, alert };
    },

    async ingestGatewayAlert(rawPayload) {
      const gatewayId = String(rawPayload?.gateway_id || '').trim();
      if (!gatewayId) {
        const err = new Error('Missing gateway_id');
        err.statusCode = 400;
        throw err;
      }
      const ownerUserId = await repos.gateways.findOwnerUserId(gatewayId);
      if (!ownerUserId) {
        const err = new Error(`Gateway ${gatewayId} is not registered to a SAHAAY user. Register it in the app first.`);
        err.statusCode = 409;
        throw err;
      }
      return this.ingestAlert({ ...rawPayload, source: 'hardware' }, ownerUserId);
    },

    async registerFcmToken(userId, token, platform = 'ANDROID') {
      const cleanToken = String(token || '').trim();
      if (cleanToken.length < 50 || cleanToken.length > 4096) {
        const err = new Error('Invalid FCM registration token');
        err.statusCode = 400;
        throw err;
      }
      return repos.fcmTokens.upsert(userId, cleanToken, String(platform || 'ANDROID').toUpperCase());
    },

    async removeFcmToken(userId, token) {
      const cleanToken = String(token || '').trim();
      if (!cleanToken) {
        const err = new Error('Missing FCM token');
        err.statusCode = 400;
        throw err;
      }
      await repos.fcmTokens.delete(userId, cleanToken);
      return { removed: true };
    },

    async sendTestPush(userId) {
      if (!firebaseAdmin) {
        const err = new Error('Firebase Admin is not configured on this backend');
        err.statusCode = 503;
        throw err;
      }
      const result = await sendAlertPush(userId, {
        alert_id: `FCM-TEST-${Date.now()}`, device_id: 'SAHAAY-BACKEND', gateway_id: 'SAHAAY-CLOUD',
        alert_type: 'GENERAL', message: 'Firebase push notification test successful.',
        timestamp: new Date().toISOString(), status: 'RECEIVED', region_name: 'SAHAAY Test'
      });
      return { configured: true, ...result };
    },

    async listAlerts(filters = {}) {
      return repos.alerts.list(filters);
    },

    async updateAlertStatus(alertId, status) {
      const validStatus = validateStatusPatch(status);
      if (!validStatus) {
        const err = new Error('Invalid status value');
        err.statusCode = 400;
        throw err;
      }
      const updated = await repos.alerts.updateStatus(alertId, validStatus);
      if (!updated) {
        const err = new Error('Alert not found');
        err.statusCode = 404;
        throw err;
      }
      if (io) {
        io.emit('alert:status', updated);
      }
      return updated;
    },

    async ingestSensorReading(rawPayload, userId = null) {
      const check = validateSensorReadingInput(rawPayload);
      if (!check.valid) {
        const err = new Error(check.error);
        err.statusCode = 400;
        throw err;
      }
      const { inserted, reading } = await repos.sensorReadings.insertIfUnique(check.value, userId);
      if (inserted && reading) {
        if (io) {
          io.emit('sensor:reading', reading);
        }
        if (reading.threshold_breached) {
          await repos.notifications.create({
            user_id: userId,
            alert_id: null,
            channel: 'SOCKET',
            delivery_state: 'DISPATCHED',
            detail: `Threshold breached on ${reading.device_id} (${reading.sensor_kind})`
          });
        }
      }
      return { inserted, reading_id: check.value.reading_id, reading };
    },

    async listSensorReadings(filters = {}) {
      return repos.sensorReadings.list(filters);
    },

    async syncBatch(alertsOrPayload = [], userId = null, sensorReadingsArg = []) {
      const alertsArray = Array.isArray(alertsOrPayload)
        ? alertsOrPayload
        : (Array.isArray(alertsOrPayload?.alerts) ? alertsOrPayload.alerts : []);
      const sensorReadingsArray = Array.isArray(alertsOrPayload)
        ? (Array.isArray(sensorReadingsArg) ? sensorReadingsArg : [])
        : (Array.isArray(alertsOrPayload?.sensor_readings) ? alertsOrPayload.sensor_readings : []);

      const accepted_ids = [];
      const duplicate_ids = [];
      const rejected = [];

      for (const item of alertsArray) {
        const check = validateAlertInput(item);
        if (!check.valid) {
          rejected.push({ alert_id: item?.alert_id || null, reason: check.error });
          continue;
        }
        const { inserted, alert } = await repos.alerts.insertIfUnique(check.value, userId);
        if (inserted) {
          accepted_ids.push(check.value.alert_id);
          if (io && alert) io.emit('alert:new', alert);
        } else {
          duplicate_ids.push(check.value.alert_id);
        }
      }

      const accepted_reading_ids = [];
      const duplicate_reading_ids = [];
      const rejected_readings = [];

      if (repos.sensorReadings) {
        for (const item of sensorReadingsArray) {
          const check = validateSensorReadingInput(item);
          if (!check.valid) {
            rejected_readings.push({ reading_id: item?.reading_id || null, reason: check.error });
            continue;
          }
          const { inserted, reading } = await repos.sensorReadings.insertIfUnique(check.value, userId);
          if (inserted) {
            accepted_reading_ids.push(check.value.reading_id);
            if (io && reading) io.emit('sensor:reading', reading);
          } else {
            duplicate_reading_ids.push(check.value.reading_id);
          }
        }
      }

      await repos.syncLogs.record({
        user_id: userId,
        accepted_count: accepted_ids.length + accepted_reading_ids.length,
        duplicate_count: duplicate_ids.length + duplicate_reading_ids.length,
        rejected_count: rejected.length + rejected_readings.length
      });

      const remote_alerts = await repos.alerts.list({ limit: 50 });
      return {
        accepted_ids,
        duplicate_ids,
        rejected,
        accepted_reading_ids,
        duplicate_reading_ids,
        rejected_readings,
        remote_alerts
      };
    },

    async registerGateway(payload, userId = null) {
      const check = validateGatewayInput(payload);
      if (!check.valid) {
        const err = new Error(check.error);
        err.statusCode = 400;
        throw err;
      }
      return repos.gateways.upsert(check.value, userId);
    },

    async listGateways() {
      return repos.gateways.list();
    },

    async getGatewayStatuses() {
      return repos.gateways.getStatusList();
    },

    async recordGatewayHeartbeat(gatewayId) {
      const gw = await repos.gateways.recordHeartbeat(gatewayId);
      if (!gw) {
        const err = new Error('Gateway not found');
        err.statusCode = 404;
        throw err;
      }
      return gw;
    },

    async registerDevice(payload, userId = null) {
      const deviceId = String(payload?.device_id || '').trim();
      if (!deviceId || deviceId.length < 3) {
        const err = new Error('Valid device_id (3+ chars) required');
        err.statusCode = 400;
        throw err;
      }
      return repos.devices.upsert({
        device_id: deviceId,
        gateway_id: payload?.gateway_id || null,
        owner_user_id: userId,
        firmware_ver: payload?.firmware_ver || '1.0.0',
        battery_pct: payload?.battery_pct ?? null
      });
    },

    async listDevices() {
      return repos.devices.list();
    },

    async getDeviceStatuses() {
      return repos.devices.getStatusList();
    },

    async recordDeviceHeartbeat(deviceId, payload) {
      const check = validateDeviceHeartbeatInput(deviceId, payload);
      if (!check.valid) {
        const err = new Error(check.error);
        err.statusCode = 400;
        throw err;
      }
      return repos.devices.recordHeartbeat(check.value);
    },

    async listNotifications(userId) {
      return repos.notifications.listByUser(userId);
    }
  };
}

