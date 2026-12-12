import test from 'node:test';
import assert from 'node:assert/strict';
import { createGatewayAuthMiddleware } from '../src/middleware/gatewayAuth.js';

function runMiddleware(middleware, headers = {}) {
  const req = { headers };
  const res = {
    statusCode: 200,
    body: null,
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(body) {
      this.body = body;
      return this;
    }
  };
  let nextCalled = false;
  middleware(req, res, () => { nextCalled = true; });
  return { res, nextCalled };
}

test('Gateway key accepts the correct key', () => {
  const result = runMiddleware(
    createGatewayAuthMiddleware('test-secret'),
    { 'x-gateway-key': 'test-secret' }
  );
  assert.equal(result.nextCalled, true);
});

test('Gateway key rejects a wrong key', () => {
  const result = runMiddleware(
    createGatewayAuthMiddleware('test-secret'),
    { 'x-gateway-key': 'wrong-secret' }
  );
  assert.equal(result.res.statusCode, 401);
  assert.equal(result.nextCalled, false);
});

test('Gateway key rejects a missing key', () => {
  const result = runMiddleware(createGatewayAuthMiddleware('test-secret'));
  assert.equal(result.res.statusCode, 401);
});

test('Gateway routes fail safely when no key is configured', () => {
  const result = runMiddleware(createGatewayAuthMiddleware(''));
  assert.equal(result.res.statusCode, 503);
});
