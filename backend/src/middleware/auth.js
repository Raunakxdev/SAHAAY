import { verifyJwt } from '../utils/crypto.js';

export function createAuthMiddleware(jwtSecret) {
  return function requireAuth(req, res, next) {
    const header = req.headers.authorization || '';
    if (!header.startsWith('Bearer ')) {
      return res.status(401).json({ error: 'Missing or invalid Bearer token' });
    }
    const token = header.slice('Bearer '.length).trim();
    try {
      const claims = verifyJwt(token, jwtSecret);
      req.user = {
        user_id: claims.sub,
        mobile_number: claims.mobile_number,
        role: claims.role || 'responder'
      };
      return next();
    } catch (err) {
      return res.status(401).json({ error: err.message || 'Unauthorized' });
    }
  };
}
