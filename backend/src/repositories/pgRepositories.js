import crypto from 'node:crypto';

export function createPgRepositories(pool) {
  return {
    users: {
      async findByMobile(mobileNumber) {
        const { rows } = await pool.query(
          'SELECT user_id, name, mobile_number, password_hash, profile_image, role, created_at FROM users WHERE mobile_number = $1 LIMIT 1',
          [mobileNumber]
        );
        return rows[0] || null;
      },
      async findById(userId) {
        const { rows } = await pool.query(
          'SELECT user_id, name, mobile_number, profile_image, role, created_at FROM users WHERE user_id = $1 LIMIT 1',
          [userId]
        );
        return rows[0] || null;
      },
      async create({ name, mobile_number, password_hash, profile_image = null }) {
        const { rows } = await pool.query(
          `INSERT INTO users (name, mobile_number, password_hash, profile_image)
           VALUES ($1, $2, $3, $4)
           RETURNING user_id, name, mobile_number, profile_image, role, created_at`,
          [name, mobile_number, password_hash, profile_image]
        );
        return rows[0];
      },
      async updateProfile(userId, { name, profile_image }) {
        const { rows } = await pool.query(
          `UPDATE users
           SET name = COALESCE($2, name),
               profile_image = COALESCE($3, profile_image)
           WHERE user_id = $1
           RETURNING user_id, name, mobile_number, profile_image, role, created_at`,
          [userId, name, profile_image]
        );
        return rows[0] || null;
      }
    },

    fcmTokens: {
      async upsert(userId, token, platform = 'ANDROID') {
        const { rows } = await pool.query(
          `INSERT INTO user_fcm_tokens (token_hash, user_id, token, platform, last_seen_at)
           VALUES ($1, $2, $3, $4, NOW())
           ON CONFLICT (token_hash) DO UPDATE SET user_id = EXCLUDED.user_id, token = EXCLUDED.token, platform = EXCLUDED.platform, last_seen_at = NOW()
           RETURNING user_id, platform, created_at, last_seen_at`,
          [crypto.createHash('sha256').update(token).digest('hex'), userId, token, platform]
        );
        return rows[0];
      },
      async listByUser(userId) {
        const { rows } = await pool.query('SELECT token FROM user_fcm_tokens WHERE user_id = $1', [userId]);
        return rows.map((row) => row.token);
      },
      async delete(userId, token) {
        await pool.query('DELETE FROM user_fcm_tokens WHERE user_id = $1 AND token_hash = $2', [userId, crypto.createHash('sha256').update(token).digest('hex')]);
      },
      async deleteToken(token) {
        await pool.query('DELETE FROM user_fcm_tokens WHERE token_hash = $1', [crypto.createHash('sha256').update(token).digest('hex')]);
      }
    },

    alerts: {
      async insertIfUnique(alert, userId = null) {
        const { rows } = await pool.query(
          `INSERT INTO alerts (
             alert_id, device_id, gateway_id, submitted_by, alert_type,
             message, latitude, longitude, source, status, region_name, occurred_at
           )
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, 'hardware', $9, $10, $11)
           ON CONFLICT (alert_id) DO NOTHING
           RETURNING alert_id, device_id, gateway_id, alert_type, message, latitude, longitude,
                     source, status, region_name, occurred_at AS timestamp`,
          [
            alert.alert_id,
            alert.device_id,
            alert.gateway_id,
            userId,
            alert.alert_type,
            alert.message,
            alert.latitude,
            alert.longitude,
            alert.status,
            alert.region_name,
            alert.timestamp
          ]
        );
        return { inserted: rows.length > 0, alert: rows[0] || null };
      },

      async list({ type = null, status = null, limit = 100 } = {}) {
        const { rows } = await pool.query(
          `SELECT alert_id, device_id, gateway_id, alert_type, message, latitude, longitude,
                  source, status, region_name, occurred_at AS timestamp
           FROM alerts
           WHERE ($1::text IS NULL OR alert_type = $1)
             AND ($2::text IS NULL OR status = $2)
           ORDER BY occurred_at DESC
           LIMIT $3`,
          [type, status, limit]
        );
        return rows;
      },

      async updateStatus(alertId, status) {
        const { rows } = await pool.query(
          `UPDATE alerts SET status = $2 WHERE alert_id = $1
           RETURNING alert_id, device_id, gateway_id, alert_type, message, latitude, longitude,
                     source, status, region_name, occurred_at AS timestamp`,
          [alertId, status]
        );
        return rows[0] || null;
      }
    },

    gateways: {
      async upsert(gateway, userId = null) {
        const { rows } = await pool.query(
          `INSERT INTO gateways (gateway_id, owner_user_id, name, transport_kind, region_name, latitude, longitude, status, last_heartbeat)
           VALUES ($1, $2, $3, $4, $5, $6, $7, 'ONLINE', NOW())
           ON CONFLICT (gateway_id) DO UPDATE SET
             owner_user_id = COALESCE(EXCLUDED.owner_user_id, gateways.owner_user_id),
             name = EXCLUDED.name,
             transport_kind = EXCLUDED.transport_kind,
             region_name = EXCLUDED.region_name,
             latitude = EXCLUDED.latitude,
             longitude = EXCLUDED.longitude,
             status = 'ONLINE',
             last_heartbeat = NOW()
           RETURNING *`,
          [
            gateway.gateway_id,
            userId,
            gateway.name,
            gateway.transport_kind,
            gateway.region_name,
            gateway.latitude,
            gateway.longitude
          ]
        );
        return rows[0];
      },

      async findOwnerUserId(gatewayId) {
        const { rows } = await pool.query('SELECT owner_user_id FROM gateways WHERE gateway_id = $1 LIMIT 1', [gatewayId]);
        return rows[0]?.owner_user_id || null;
      },

      async list() {
        const { rows } = await pool.query('SELECT * FROM gateways ORDER BY created_at DESC');
        return rows;
      },

      async recordHeartbeat(gatewayId) {
        const { rows } = await pool.query(
          `UPDATE gateways SET status = 'ONLINE', last_heartbeat = NOW() WHERE gateway_id = $1 RETURNING *`,
          [gatewayId]
        );
        return rows[0] || null;
      },

      async getStatusList() {
        const { rows } = await pool.query(
          `SELECT gateway_id, name, transport_kind, region_name, latitude, longitude, last_heartbeat,
                  CASE
                    WHEN last_heartbeat IS NOT NULL AND last_heartbeat > NOW() - INTERVAL '5 minutes' THEN 'ONLINE'
                    ELSE 'OFFLINE'
                  END AS live_status
           FROM gateways
           ORDER BY last_heartbeat DESC NULLS LAST, created_at DESC`
        );
        return rows;
      }
    },

    devices: {
      async upsert({ device_id, gateway_id = null, owner_user_id = null, firmware_ver = '1.0.0', battery_pct = null }) {
        const { rows } = await pool.query(
          `INSERT INTO devices (device_id, gateway_id, owner_user_id, firmware_ver, battery_pct, last_seen_at)
           VALUES ($1, $2, $3, $4, $5, NOW())
           ON CONFLICT (device_id) DO UPDATE SET
             gateway_id = COALESCE(EXCLUDED.gateway_id, devices.gateway_id),
             firmware_ver = COALESCE(EXCLUDED.firmware_ver, devices.firmware_ver),
             battery_pct = COALESCE(EXCLUDED.battery_pct, devices.battery_pct),
             last_seen_at = NOW()
           RETURNING *`,
          [device_id, gateway_id, owner_user_id, firmware_ver, battery_pct]
        );
        return rows[0];
      },

      async list() {
        const { rows } = await pool.query('SELECT * FROM devices ORDER BY created_at DESC');
        return rows;
      },

      async recordHeartbeat({ device_id, gateway_id = null, node_role = 'FLOOD_NODE', transport_protocol = 'LORA', battery_pct = null, signal_dbm = null, firmware_ver = null, status = 'ONLINE' }) {
        await pool.query(
          `INSERT INTO devices (device_id, gateway_id, firmware_ver, battery_pct, last_seen_at)
           VALUES ($1, $2, COALESCE($3, '1.0.0'), $4, NOW())
           ON CONFLICT (device_id) DO UPDATE SET
             gateway_id = COALESCE(EXCLUDED.gateway_id, devices.gateway_id),
             firmware_ver = COALESCE(EXCLUDED.firmware_ver, devices.firmware_ver),
             battery_pct = COALESCE(EXCLUDED.battery_pct, devices.battery_pct),
             last_seen_at = NOW()`,
          [device_id, gateway_id, firmware_ver, battery_pct]
        );
        const { rows } = await pool.query(
          `INSERT INTO device_heartbeats (device_id, gateway_id, node_role, transport_protocol, battery_pct, signal_dbm, firmware_ver, status)
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
           RETURNING *`,
          [device_id, gateway_id, node_role, transport_protocol, battery_pct, signal_dbm, firmware_ver, status]
        );
        return rows[0];
      },

      async getStatusList() {
        const { rows } = await pool.query(
          `SELECT d.device_id, d.gateway_id, d.firmware_ver, d.battery_pct, d.last_seen_at,
                  hb.node_role, hb.transport_protocol, hb.signal_dbm,
                  CASE
                    WHEN d.last_seen_at IS NOT NULL AND d.last_seen_at > NOW() - INTERVAL '5 minutes' THEN 'ONLINE'
                    ELSE 'OFFLINE'
                  END AS live_status
           FROM devices d
           LEFT JOIN LATERAL (
             SELECT node_role, transport_protocol, signal_dbm
             FROM device_heartbeats h
             WHERE h.device_id = d.device_id
             ORDER BY h.recorded_at DESC
             LIMIT 1
           ) hb ON TRUE
           ORDER BY d.last_seen_at DESC NULLS LAST, d.created_at DESC`
        );
        return rows;
      }
    },

    sensorReadings: {
      async insertIfUnique(reading, userId = null) {
        const { rows } = await pool.query(
          `INSERT INTO sensor_readings (
             reading_id, device_id, hill_hub_id, gateway_id, sensor_kind,
             water_level_cm, soil_moisture_pct, tilt_deg, rainfall_mm,
             soil_moisture_raw_adc, rainfall_raw_adc, tilt_switch, mq135_raw_adc, mq135_voltage, mq135_digital_alarm, air_quality_status, air_quality_calibrated,
             battery_pct, rssi_dbm, snr_db, hop_chain, threshold_breached, submitted_by, recorded_at
           )
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17, $18, $19, $20, $21, $22, $23, $24)
           ON CONFLICT (reading_id) DO NOTHING
           RETURNING *`,
          [
            reading.reading_id,
            reading.device_id,
            reading.hill_hub_id,
            reading.gateway_id,
            reading.sensor_kind,
            reading.water_level_cm,
            reading.soil_moisture_pct,
            reading.tilt_deg,
            reading.rainfall_mm,
            reading.soil_moisture_raw_adc,
            reading.rainfall_raw_adc,
            reading.tilt_switch,
            reading.mq135_raw_adc,
            reading.mq135_voltage,
            reading.mq135_digital_alarm,
            reading.air_quality_status,
            reading.air_quality_calibrated,
            reading.battery_pct,
            reading.rssi_dbm,
            reading.snr_db,
            reading.hop_chain,
            reading.threshold_breached,
            userId,
            reading.recorded_at
          ]
        );
        return { inserted: rows.length > 0, reading: rows[0] || null };
      },

      async list({ deviceId = null, sensorKind = null, limit = 100 } = {}) {
        const { rows } = await pool.query(
          `SELECT * FROM sensor_readings
           WHERE ($1::text IS NULL OR device_id = $1)
             AND ($2::text IS NULL OR sensor_kind = $2)
           ORDER BY recorded_at DESC
           LIMIT $3`,
          [deviceId, sensorKind, limit]
        );
        return rows;
      }
    },

    notifications: {
      async create({ user_id = null, alert_id = null, channel = 'SOCKET', delivery_state = 'DISPATCHED', detail = null }) {
        const { rows } = await pool.query(
          `INSERT INTO notifications (user_id, alert_id, channel, delivery_state, detail)
           VALUES ($1, $2, $3, $4, $5)
           RETURNING *`,
          [user_id, alert_id, channel, delivery_state, detail]
        );
        return rows[0];
      },
      async listByUser(userId) {
        const { rows } = await pool.query(
          'SELECT * FROM notifications WHERE user_id = $1 ORDER BY created_at DESC LIMIT 100',
          [userId]
        );
        return rows;
      }
    },

    syncLogs: {
      async record({ user_id = null, accepted_count, duplicate_count, rejected_count }) {
        const { rows } = await pool.query(
          `INSERT INTO sync_logs (user_id, accepted_count, duplicate_count, rejected_count)
           VALUES ($1, $2, $3, $4)
           RETURNING *`,
          [user_id, accepted_count, duplicate_count, rejected_count]
        );
        return rows[0];
      }
    }
  };
}

