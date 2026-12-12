import pg from 'pg';

const { Pool } = pg;

export function createDbPool(databaseUrl) {
  if (!databaseUrl) {
    throw new Error('DATABASE_URL must be configured to connect PostgreSQL.');
  }
  return new Pool({
    connectionString: databaseUrl,
    max: 15,
    idleTimeoutMillis: 30000,
    connectionTimeoutMillis: 5000
  });
}
