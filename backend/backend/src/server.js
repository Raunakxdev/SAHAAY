import 'dotenv/config';
import http from 'node:http';
import { Server as SocketIOServer } from 'socket.io';
import { createDbPool } from './config/db.js';
import { loadConfig } from './config/env.js';
import { createSmsGateway } from './integrations/smsGateway.js';
import { createFirebaseAdmin } from './integrations/firebaseAdmin.js';
import { startMqttGatewayBridge } from './mqtt/mqttGatewayBridge.js';
import { createPgRepositories } from './repositories/pgRepositories.js';
import { createSahaayService } from './services/sahaayService.js';
import { createExpressApp } from './app.js';

const config = loadConfig();
const pool = createDbPool(config.databaseUrl);
const repos = createPgRepositories(pool);
const firebaseAdmin = await createFirebaseAdmin(config);
const smsGateway = createSmsGateway({
  webhookUrl: config.smsWebhookUrl,
  apiKey: config.smsApiKey
});

const server = http.createServer();
const io = new SocketIOServer(server, {
  cors: { origin: config.corsOrigin }
});

const service = createSahaayService({
  repos,
  jwtSecret: config.jwtSecret,
  jwtExpiresInSeconds: config.jwtExpiresInSeconds,
  io,
  smsGateway,
  firebaseAdmin
});

const app = createExpressApp({ config, service });
server.on('request', app);

const mqttClient = startMqttGatewayBridge({
  brokerUrl: config.mqttBrokerUrl,
  topicFilter: config.mqttTopicFilter,
  username: config.mqttUsername,
  password: config.mqttPassword,
  sahaayService: service
});

server.listen(config.port, () => {
  console.log(`[SAHAAY-BACKEND] Listening on port ${config.port}`);
});

process.on('SIGINT', async () => {
  if (mqttClient) mqttClient.end(true);
  await pool.end();
  server.close(() => process.exit(0));
});
