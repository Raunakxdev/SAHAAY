import crypto from 'node:crypto';

export function loadConfig(env = process.env) {
  const nodeEnv = env.NODE_ENV || 'development';
  const jwtSecret = env.JWT_SECRET || (nodeEnv === 'test' ? crypto.randomBytes(32).toString('hex') : '');

  if (!jwtSecret) {
    throw new Error('JWT_SECRET environment variable is required outside test mode.');
  }

  return {
    port: Number(env.PORT || 4000),
    nodeEnv,
    corsOrigin: env.CORS_ORIGIN || '*',
    databaseUrl: env.DATABASE_URL || '',
    jwtSecret,
    jwtExpiresInSeconds: Number(env.JWT_EXPIRES_IN_SECONDS || 7 * 24 * 60 * 60),
    gatewayApiKey: env.GATEWAY_API_KEY || '',
    firebaseServiceAccountJson: env.FIREBASE_SERVICE_ACCOUNT_JSON || '',
    firebaseServiceAccountBase64: env.FIREBASE_SERVICE_ACCOUNT_BASE64 || '',
    mqttBrokerUrl: env.MQTT_BROKER_URL || '',
    mqttTopicFilter: env.MQTT_TOPIC_FILTER || 'sahaay/+/alerts',
    mqttUsername: env.MQTT_USERNAME || '',
    mqttPassword: env.MQTT_PASSWORD || '',
    smsWebhookUrl: env.SMS_GATEWAY_WEBHOOK_URL || '',
    smsApiKey: env.SMS_GATEWAY_API_KEY || ''
  };
}
