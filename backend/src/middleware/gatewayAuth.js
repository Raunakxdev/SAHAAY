import crypto from 'node:crypto';

export function createGatewayAuthMiddleware(expectedKey) {
  return function requireGatewayKey(req, res, next) {
    if (!expectedKey) {
      return res.status(503).json({ error: 'Gateway authentication is not configured' });
    }

    const suppliedKey = req.headers['x-gateway-key'];

    if (typeof suppliedKey !== 'string') {
      return res.status(401).json({ error: 'Missing gateway key' });
    }

    const expected = Buffer.from(expectedKey, 'utf8');
    const supplied = Buffer.from(suppliedKey, 'utf8');

    if (
      expected.length !== supplied.length ||
      !crypto.timingSafeEqual(expected, supplied)
    ) {
      return res.status(401).json({ error: 'Invalid gateway key' });
    }

    return next();
  };
}
