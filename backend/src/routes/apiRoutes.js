import { Router } from 'express';

export function createApiRouter({ controllers, requireAuth, requireGatewayKey }) {
  const router = Router();

  // Authentication
  router.post('/auth/register', controllers.register);
  router.post('/auth/login', controllers.login);

  // User Profile
  router.get('/profile', requireAuth, controllers.getProfile);
  router.put('/profile', requireAuth, controllers.updateProfile);

  // Device token registration and authenticated push test
  router.post('/notifications/fcm-token', requireAuth, controllers.registerFcmToken);
  router.delete('/notifications/fcm-token', requireAuth, controllers.removeFcmToken);
  router.post('/notifications/test-push', requireAuth, controllers.sendTestPush);

  // ESP32 Box 2 -> backend -> Firebase Cloud Messaging
  router.post('/gateway/alerts', requireGatewayKey, controllers.gatewayAlert);

  // Emergency Alerts & History
  router.post('/alerts', requireAuth, controllers.createAlert);
  router.get('/alerts', requireAuth, controllers.listAlerts);
  router.get('/alerts/history', requireAuth, controllers.listAlerts);
  router.patch('/alerts/:alertId/status', requireAuth, controllers.updateAlertStatus);

  // Offline Synchronization Batch Endpoint
  router.post('/sync/batch', requireAuth, controllers.syncBatch);

  // ESP32 gateway ingestion uses a dedicated API key, not a user's JWT.
  router.post('/gateway/telemetry', requireGatewayKey, controllers.gatewayTelemetry);

  // Field Sensor Telemetry (legacy authenticated app endpoint)
  router.post('/sensors/readings', requireAuth, controllers.createSensorReading);
  router.get('/sensors/readings', requireAuth, controllers.listSensorReadings);

  // Gateways & Devices
  router.post('/gateways', requireAuth, controllers.registerGateway);
  router.get('/gateways', requireAuth, controllers.listGateways);
  router.get('/gateways/status', requireAuth, controllers.gatewayStatuses);
  router.post('/gateways/:gatewayId/heartbeat', requireAuth, controllers.gatewayHeartbeat);
  router.post('/devices', requireAuth, controllers.registerDevice);
  router.get('/devices', requireAuth, controllers.listDevices);
  router.get('/devices/status', requireAuth, controllers.deviceStatuses);
  router.post('/devices/:deviceId/heartbeat', requireAuth, controllers.deviceHeartbeat);

  // Notifications Audit Log
  router.get('/notifications', requireAuth, controllers.listNotifications);

  return router;
}
