const VALID_TYPES = new Set(['SOS', 'LANDSLIDE', 'MEDICAL', 'GENERAL']);
const VALID_STATUSES = new Set(['PENDING', 'RECEIVED', 'DELAYED', 'ACKNOWLEDGED', 'RESOLVED']);
const VALID_TRANSPORTS = new Set(['BLUETOOTH_LE', 'USB_SERIAL', 'LOCAL_LAN', 'MQTT', 'REST']);

export function normalizeIndianMobile(raw) {
  const digits = String(raw || '').replace(/\D/g, '');
  const local10 = digits.length === 12 && digits.startsWith('91')
    ? digits.slice(2)
    : digits.length === 11 && digits.startsWith('0')
      ? digits.slice(1)
      : digits;
  if (!/^[6-9]\d{9}$/.test(local10)) {
    return null;
  }
  return `+91 ${local10}`;
}

export function validateAlertInput(payload) {
  if (!payload || typeof payload !== 'object') {
    return { valid: false, error: 'Alert payload must be a JSON object' };
  }
  const alertId = String(payload.alert_id || '').trim();
  const deviceId = String(payload.device_id || '').trim();
  const gatewayId = String(payload.gateway_id || 'GATEWAY-UNSPECIFIED').trim();
  const alertType = String(payload.alert_type || '').trim().toUpperCase();
  const message = String(payload.message || '').trim();
  const source = String(payload.source || 'hardware').trim().toLowerCase();
  const status = String(payload.status || 'RECEIVED').trim().toUpperCase();

  if (!alertId) return { valid: false, error: 'Missing alert_id' };
  if (!deviceId || deviceId.length < 3) return { valid: false, error: 'Invalid or missing device_id' };
  if (!VALID_TYPES.has(alertType)) return { valid: false, error: `Unsupported alert_type: ${alertType}` };
  if (!message) return { valid: false, error: 'Missing alert message' };
  if (source === 'demo') return { valid: false, error: 'Demo mode alerts cannot be persisted to production backend' };
  if (!VALID_STATUSES.has(status)) return { valid: false, error: `Invalid alert status: ${status}` };

  const lat = payload.latitude ?? null;
  const lon = payload.longitude ?? null;
  if ((lat !== null && lon === null) || (lat === null && lon !== null)) {
    return { valid: false, error: 'Incomplete GPS coordinate pair' };
  }
  if (lat !== null && (typeof lat !== 'number' || lat < -90 || lat > 90)) {
    return { valid: false, error: 'Latitude out of bounds (-90..90)' };
  }
  if (lon !== null && (typeof lon !== 'number' || lon < -180 || lon > 180)) {
    return { valid: false, error: 'Longitude out of bounds (-180..180)' };
  }

  const parsedDate = payload.timestamp ? new Date(payload.timestamp) : new Date();
  if (Number.isNaN(parsedDate.getTime())) {
    return { valid: false, error: 'Invalid timestamp format' };
  }

  return {
    valid: true,
    value: {
      alert_id: alertId,
      device_id: deviceId,
      gateway_id: gatewayId,
      alert_type: alertType,
      message,
      latitude: lat,
      longitude: lon,
      timestamp: parsedDate.toISOString(),
      source: 'hardware',
      status,
      region_name: String(payload.region_name || 'Himalayan Mesh Sector').trim()
    }
  };
}

export function validateStatusPatch(status) {
  const normalized = String(status || '').trim().toUpperCase();
  return VALID_STATUSES.has(normalized) ? normalized : null;
}

export function validateGatewayInput(payload) {
  const gatewayId = String(payload?.gateway_id || '').trim();
  const name = String(payload?.name || '').trim();
  const transportKind = String(payload?.transport_kind || 'REST').trim().toUpperCase();
  const regionName = String(payload?.region_name || 'Uttarakhand Sector').trim();

  if (!gatewayId || !name) {
    return { valid: false, error: 'gateway_id and name are required' };
  }
  if (!VALID_TRANSPORTS.has(transportKind)) {
    return { valid: false, error: `Unsupported transport_kind: ${transportKind}` };
  }
  return {
    valid: true,
    value: {
      gateway_id: gatewayId,
      name,
      transport_kind: transportKind,
      region_name: regionName,
      latitude: payload?.latitude ?? null,
      longitude: payload?.longitude ?? null
    }
  };
}

const VALID_SENSOR_KINDS = new Set(['FLOOD_NODE', 'LANDSLIDE_NODE', 'WEATHER_NODE', 'MULTI_SENSOR']);
const VALID_NODE_ROLES = new Set(['FLOOD_NODE', 'HILL_HUB', 'GATEWAY', 'FIELD_NODE']);
const VALID_PROTOCOLS = new Set(['ESP_NOW', 'LORA', 'BLE', 'USB_SERIAL', 'MQTT', 'REST', 'SIM7600']);

export function validateSensorReadingInput(payload) {
  if (!payload || typeof payload !== 'object') {
    return { valid: false, error: 'Sensor reading payload must be a JSON object' };
  }
  const readingId = String(payload.reading_id || '').trim();
  const deviceId = String(payload.device_id || '').trim();
  const hillHubId = payload.hill_hub_id ? String(payload.hill_hub_id).trim() : null;
  const gatewayId = String(payload.gateway_id || 'GATEWAY-UNSPECIFIED').trim();
  const sensorKind = String(payload.sensor_kind || 'FLOOD_NODE').trim().toUpperCase();
  const source = String(payload.source || 'hardware').trim().toLowerCase();

  if (!readingId) return { valid: false, error: 'Missing reading_id' };
  if (!deviceId || deviceId.length < 3) return { valid: false, error: 'Invalid or missing device_id' };
  if (!VALID_SENSOR_KINDS.has(sensorKind)) return { valid: false, error: `Unsupported sensor_kind: ${sensorKind}` };
  if (source === 'demo') return { valid: false, error: 'Demo sensor readings cannot be persisted to production backend' };

  const numericChecks = [
    ['water_level_cm', payload.water_level_cm, 0, 10000],
    ['soil_moisture_pct', payload.soil_moisture_pct, 0, 100],
    ['tilt_deg', payload.tilt_deg, -90, 90],
    ['rainfall_mm', payload.rainfall_mm, 0, 5000],
    ['battery_pct', payload.battery_pct, 0, 100],
    ['rssi_dbm', payload.rssi_dbm, -160, 0],
    ['snr_db', payload.snr_db, -30, 30]
  ];

  for (const [field, rawVal, min, max] of numericChecks) {
    if (rawVal !== undefined && rawVal !== null) {
      if (typeof rawVal !== 'number' || Number.isNaN(rawVal) || rawVal < min || rawVal > max) {
        return { valid: false, error: `${field} out of valid bounds (${min}..${max})` };
      }
    }
  }

  const parsedDate = payload.recorded_at || payload.timestamp
    ? new Date(payload.recorded_at || payload.timestamp)
    : new Date();
  if (Number.isNaN(parsedDate.getTime())) {
    return { valid: false, error: 'Invalid recorded_at timestamp' };
  }

  const waterLevel = payload.water_level_cm ?? null;
  const tiltDeg = payload.tilt_deg ?? null;
  const thresholdBreached = Boolean(payload.threshold_breached) ||
    (typeof waterLevel === 'number' && waterLevel >= 250) ||
    (typeof tiltDeg === 'number' && Math.abs(tiltDeg) >= 12.0);

  return {
    valid: true,
    value: {
      reading_id: readingId,
      device_id: deviceId,
      hill_hub_id: hillHubId,
      gateway_id: gatewayId,
      sensor_kind: sensorKind,
      water_level_cm: waterLevel,
      soil_moisture_pct: payload.soil_moisture_pct ?? null,
      tilt_deg: tiltDeg,
      rainfall_mm: payload.rainfall_mm ?? null,
      battery_pct: payload.battery_pct !== undefined && payload.battery_pct !== null
        ? Math.round(payload.battery_pct)
        : null,
      rssi_dbm: payload.rssi_dbm !== undefined && payload.rssi_dbm !== null
        ? Math.round(payload.rssi_dbm)
        : null,
      snr_db: payload.snr_db ?? null,
      hop_chain: String(payload.hop_chain || 'Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway').trim(),
      threshold_breached: thresholdBreached,
      recorded_at: parsedDate.toISOString()
    }
  };
}

export function validateDeviceHeartbeatInput(deviceIdParam, payload) {
  const deviceId = String(deviceIdParam || payload?.device_id || '').trim();
  if (!deviceId || deviceId.length < 3) {
    return { valid: false, error: 'Valid device_id (3+ chars) required' };
  }
  const nodeRole = String(payload?.node_role || 'FLOOD_NODE').trim().toUpperCase();
  const protocol = String(payload?.transport_protocol || 'LORA').trim().toUpperCase();
  if (!VALID_NODE_ROLES.has(nodeRole)) {
    return { valid: false, error: `Unsupported node_role: ${nodeRole}` };
  }
  if (!VALID_PROTOCOLS.has(protocol)) {
    return { valid: false, error: `Unsupported transport_protocol: ${protocol}` };
  }
  const battery = payload?.battery_pct ?? null;
  if (battery !== null && (typeof battery !== 'number' || battery < 0 || battery > 100)) {
    return { valid: false, error: 'battery_pct must be between 0 and 100' };
  }
  const signalDbm = payload?.signal_dbm ?? null;
  if (signalDbm !== null && (typeof signalDbm !== 'number' || signalDbm < -160 || signalDbm > 0)) {
    return { valid: false, error: 'signal_dbm must be between -160 and 0' };
  }

  return {
    valid: true,
    value: {
      device_id: deviceId,
      gateway_id: payload?.gateway_id ? String(payload.gateway_id).trim() : null,
      node_role: nodeRole,
      transport_protocol: protocol,
      battery_pct: battery !== null ? Math.round(battery) : null,
      signal_dbm: signalDbm !== null ? Math.round(signalDbm) : null,
      firmware_ver: payload?.firmware_ver ? String(payload.firmware_ver).trim() : null,
      status: String(payload?.status || 'ONLINE').trim().toUpperCase()
    }
  };
}

