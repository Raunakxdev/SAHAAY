import cors from 'cors';
import express from 'express';
import { createAuthMiddleware } from './middleware/auth.js';
import { createGatewayAuthMiddleware } from './middleware/gatewayAuth.js';
import { errorHandler, notFoundHandler } from './middleware/errorHandler.js';
import { createSahaayControllers } from './controllers/sahaayController.js';
import { createApiRouter } from './routes/apiRoutes.js';

export function createExpressApp({ config, service }) {
  const app = express();
  app.use(cors({ origin: config.corsOrigin }));
  app.use(express.json({ limit: '2mb' }));

  const controllers = createSahaayControllers(service);
  const requireAuth = createAuthMiddleware(config.jwtSecret);
  const requireGatewayAuth = createGatewayAuthMiddleware(config.gatewayApiKey);

  app.get('/health', controllers.health);
  app.use('/api/v1', createApiRouter({ controllers, requireAuth, requireGatewayKey: requireGatewayAuth }));

  app.use(notFoundHandler);
  app.use(errorHandler);
  return app;
}
