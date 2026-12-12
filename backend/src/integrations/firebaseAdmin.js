import { cert, getApps, initializeApp } from 'firebase-admin/app';
import { getMessaging } from 'firebase-admin/messaging';

// Credentials are supplied only through the hosting provider's secret manager / env vars.
// Never commit a Firebase service-account JSON file to the repository.
export async function createFirebaseAdmin(config, logger = console) {
  const encoded = config.firebaseServiceAccountBase64;
  const raw = config.firebaseServiceAccountJson || (encoded ? Buffer.from(encoded, 'base64').toString('utf8') : '');
  if (!raw.trim()) {
    logger.warn('[SAHAAY-FCM] Firebase Admin credentials not configured; push delivery disabled.');
    return null;
  }

  let serviceAccount;
  try {
    serviceAccount = JSON.parse(raw);
  } catch {
    throw new Error('FIREBASE_SERVICE_ACCOUNT_JSON/BASE64 is not valid service-account JSON.');
  }
  if (!serviceAccount.project_id || !serviceAccount.client_email || !serviceAccount.private_key) {
    throw new Error('Firebase service-account JSON is missing required fields.');
  }

  const app = getApps().find((item) => item.name === 'sahaay-admin') || initializeApp({
    credential: cert(serviceAccount),
    projectId: serviceAccount.project_id
  }, 'sahaay-admin');
  const messaging = getMessaging(app);

  return {
    async sendToTokens(tokens, alert) {
      if (!tokens.length) return { successCount: 0, failureCount: 0, invalidTokens: [] };
      const epochMs = String(new Date(alert.timestamp).getTime());
      const message = {
        tokens,
        notification: { title: `SAHAAY ${alert.alert_type} ALERT`, body: alert.message },
        data: {
          alert_id: String(alert.alert_id),
          device_id: String(alert.device_id),
          gateway_id: String(alert.gateway_id),
          alert_type: String(alert.alert_type),
          title: `SAHAAY ${alert.alert_type} ALERT`,
          message: String(alert.message),
          timestamp: epochMs,
          source: 'hardware',
          status: String(alert.status || 'RECEIVED'),
          region_name: String(alert.region_name || 'Himalayan Mesh Sector'),
          latitude: alert.latitude == null ? '' : String(alert.latitude),
          longitude: alert.longitude == null ? '' : String(alert.longitude)
        },
        android: { priority: 'high', notification: { channelId: 'sahaay_hazard_warnings' } }
      };
      const result = await messaging.sendEachForMulticast(message);
      const invalidTokens = [];
      result.responses.forEach((response, index) => {
        const code = response.error?.code || '';
        if (code === 'messaging/registration-token-not-registered' || code === 'messaging/invalid-registration-token') {
          invalidTokens.push(tokens[index]);
        }
      });
      return { successCount: result.successCount, failureCount: result.failureCount, invalidTokens };
    }
  };
}
