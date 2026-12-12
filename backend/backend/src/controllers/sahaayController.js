export function createSahaayControllers(service) {
  const wrap = (fn) => async (req, res, next) => {
    try {
      await fn(req, res);
    } catch (err) {
      next(err);
    }
  };

  return {
    health: (_req, res) => {
      res.json({ status: 'ok', service: 'sahaay-backend', timestamp: new Date().toISOString() });
    },

    register: wrap(async (req, res) => {
      const result = await service.registerUser(req.body || {});
      res.status(201).json(result);
    }),

    login: wrap(async (req, res) => {
      const result = await service.loginUser(req.body || {});
      res.status(200).json(result);
    }),

    getProfile: wrap(async (req, res) => {
      const user = await service.getProfile(req.user.user_id);
      res.json(user);
    }),

    updateProfile: wrap(async (req, res) => {
      const user = await service.updateProfile(req.user.user_id, req.body || {});
      res.json(user);
    }),

    registerFcmToken: wrap(async (req, res) => {
      const result = await service.registerFcmToken(req.user.user_id, req.body?.token, req.body?.platform);
      res.status(200).json({ registered: true, ...result });
    }),

    removeFcmToken: wrap(async (req, res) => {
      const result = await service.removeFcmToken(req.user.user_id, req.body?.token);
      res.json(result);
    }),

    sendTestPush: wrap(async (req, res) => {
      const result = await service.sendTestPush(req.user.user_id);
      res.json(result);
    }),

    gatewayAlert: wrap(async (req, res) => {
      const result = await service.ingestGatewayAlert(req.body || {});
      res.status(result.inserted ? 201 : 200).json(result);
    }),

    createAlert: wrap(async (req, res) => {
      const result = await service.ingestAlert(req.body || {}, req.user?.user_id || null);
      res.status(result.inserted ? 201 : 200).json(result);
    }),

    listAlerts: wrap(async (req, res) => {
      const alerts = await service.listAlerts({
        type: req.query.type || null,
        status: req.query.status || null,
        limit: Number(req.query.limit || 100)
      });
      res.json(alerts);
    }),

    updateAlertStatus: wrap(async (req, res) => {
      const updated = await service.updateAlertStatus(req.params.alertId, req.body?.status);
      res.json(updated);
    }),

    syncBatch: wrap(async (req, res) => {
      const alerts = Array.isArray(req.body?.alerts) ? req.body.alerts : [];
      const sensorReadings = Array.isArray(req.body?.sensor_readings) ? req.body.sensor_readings : [];
      const result = await service.syncBatch({ alerts, sensor_readings: sensorReadings }, req.user?.user_id || null);
      res.json(result);
    }),

    gatewayTelemetry: wrap(async (req, res) => {
      const payload = { ...(req.body || {}), source: 'hardware' };
      const result = await service.ingestSensorReading(payload, null);
      res.status(result.inserted ? 201 : 200).json(result);
    }),

    createSensorReading: wrap(async (req, res) => {
      const result = await service.ingestSensorReading(req.body || {}, req.user?.user_id || null);
      res.status(result.inserted ? 201 : 200).json(result);
    }),

    listSensorReadings: wrap(async (req, res) => {
      const readings = await service.listSensorReadings({
        deviceId: req.query.device_id || null,
        sensorKind: req.query.sensor_kind || null,
        limit: Number(req.query.limit || 100)
      });
      res.json(readings);
    }),

    registerGateway: wrap(async (req, res) => {
      const gw = await service.registerGateway(req.body || {}, req.user?.user_id || null);
      res.status(201).json(gw);
    }),

    listGateways: wrap(async (_req, res) => {
      const gateways = await service.listGateways();
      res.json(gateways);
    }),

    gatewayStatuses: wrap(async (_req, res) => {
      const statuses = await service.getGatewayStatuses();
      res.json(statuses);
    }),

    gatewayHeartbeat: wrap(async (req, res) => {
      const gw = await service.recordGatewayHeartbeat(req.params.gatewayId);
      res.json(gw);
    }),

    registerDevice: wrap(async (req, res) => {
      const device = await service.registerDevice(req.body || {}, req.user?.user_id || null);
      res.status(201).json(device);
    }),

    listDevices: wrap(async (_req, res) => {
      const devices = await service.listDevices();
      res.json(devices);
    }),

    deviceStatuses: wrap(async (_req, res) => {
      const statuses = await service.getDeviceStatuses();
      res.json(statuses);
    }),

    deviceHeartbeat: wrap(async (req, res) => {
      const hb = await service.recordDeviceHeartbeat(req.params.deviceId, req.body || {});
      res.status(201).json(hb);
    }),

    listNotifications: wrap(async (req, res) => {
      const items = await service.listNotifications(req.user.user_id);
      res.json(items);
    })
  };
}

