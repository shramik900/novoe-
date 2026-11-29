'use strict';

const http = require('node:http');
const crypto = require('node:crypto');
const express = require('express');
const helmet = require('helmet');
const cors = require('cors');
const { Pool } = require('pg');
const { Server } = require('socket.io');

const PORT = Number(process.env.PORT || 8080);
const DATABASE_URL = process.env.DATABASE_URL;
const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || '').split(',').map(s => s.trim()).filter(Boolean);
if (!DATABASE_URL) throw new Error('DATABASE_URL is required');

const pool = new Pool({
  connectionString: DATABASE_URL,
  ssl: process.env.PGSSLMODE === 'disable' ? false : { rejectUnauthorized: false },
  max: 10,
  idleTimeoutMillis: 30000
});

const app = express();
app.disable('x-powered-by');
app.use(helmet());
app.use(cors({ origin: ALLOWED_ORIGINS.length ? ALLOWED_ORIGINS : false }));
app.use(express.json({ limit: '128kb' }));

const server = http.createServer(app);
const io = new Server(server, {
  cors: { origin: ALLOWED_ORIGINS.length ? ALLOWED_ORIGINS : false },
  maxHttpBufferSize: 128 * 1024
});

const randomToken = () => crypto.randomBytes(32).toString('base64url');
const hash = value => crypto.createHash('sha256').update(value).digest('hex');
const makeCode = () => crypto.randomBytes(4).toString('hex').toUpperCase();
const validId = value => typeof value === 'string' && /^[a-zA-Z0-9_-]{8,80}$/.test(value);

async function initDb() {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS families (
      id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
      created_at TIMESTAMPTZ NOT NULL DEFAULT now()
    );
    CREATE TABLE IF NOT EXISTS devices (
      id TEXT PRIMARY KEY,
      token_hash TEXT NOT NULL UNIQUE,
      role TEXT NOT NULL CHECK (role IN ('child','parent')),
      family_id UUID REFERENCES families(id) ON DELETE CASCADE,
      created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
      last_seen_at TIMESTAMPTZ
    );
    CREATE TABLE IF NOT EXISTS pair_codes (
      code_hash TEXT PRIMARY KEY,
      child_device_id TEXT NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
      expires_at TIMESTAMPTZ NOT NULL,
      used_at TIMESTAMPTZ
    );
    CREATE TABLE IF NOT EXISTS sync_events (
      id BIGSERIAL PRIMARY KEY,
      family_id UUID NOT NULL REFERENCES families(id) ON DELETE CASCADE,
      device_id TEXT NOT NULL REFERENCES devices(id),
      event_id TEXT NOT NULL,
      event_type TEXT NOT NULL,
      payload JSONB NOT NULL,
      created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
      UNIQUE(device_id, event_id)
    );
    CREATE INDEX IF NOT EXISTS sync_events_family_id_id_idx ON sync_events(family_id, id);
  `);
}

async function authenticate(req, res, next) {
  try {
    const bearer = req.headers.authorization || '';
    const token = bearer.startsWith('Bearer ') ? bearer.slice(7) : '';
    if (!token) return res.status(401).json({ error: 'missing_device_token' });
    const result = await pool.query(
      'SELECT id, role, family_id FROM devices WHERE token_hash = $1',
      [hash(token)]
    );
    if (!result.rowCount) return res.status(401).json({ error: 'invalid_device_token' });
    req.device = result.rows[0];
    await pool.query('UPDATE devices SET last_seen_at = now() WHERE id = $1', [req.device.id]);
    next();
  } catch (error) { next(error); }
}

function requirePaired(req, res, next) {
  if (!req.device.family_id) return res.status(409).json({ error: 'device_not_paired' });
  next();
}

app.get('/health', async (_req, res) => {
  try { await pool.query('SELECT 1'); res.json({ ok: true, service: 'znayka-cloud-gateway' }); }
  catch { res.status(503).json({ ok: false }); }
});

app.post('/v1/devices/register', async (req, res, next) => {
  try {
    const { deviceId, role } = req.body || {};
    if (!validId(deviceId) || !['child', 'parent'].includes(role))
      return res.status(400).json({ error: 'invalid_device_or_role' });
    const token = randomToken();
    await pool.query(
      `INSERT INTO devices(id, token_hash, role) VALUES($1,$2,$3)
       ON CONFLICT(id) DO NOTHING`,
      [deviceId, hash(token), role]
    );
    const found = await pool.query('SELECT token_hash, role FROM devices WHERE id=$1', [deviceId]);
    if (found.rows[0].token_hash !== hash(token))
      return res.status(409).json({ error: 'device_already_registered' });
    res.status(201).json({ deviceId, deviceToken: token, role });
  } catch (error) { next(error); }
});

app.post('/v1/pair/create', authenticate, async (req, res, next) => {
  try {
    if (req.device.role !== 'child') return res.status(403).json({ error: 'child_device_required' });
    if (req.device.family_id) return res.status(409).json({ error: 'already_paired' });
    const code = makeCode();
    await pool.query(
      'INSERT INTO pair_codes(code_hash, child_device_id, expires_at) VALUES($1,$2,now()+interval \'10 minutes\')',
      [hash(code), req.device.id]
    );
    res.status(201).json({ code, expiresInSeconds: 600 });
  } catch (error) { next(error); }
});

app.post('/v1/pair/join', authenticate, async (req, res, next) => {
  const client = await pool.connect();
  try {
    if (req.device.role !== 'parent') return res.status(403).json({ error: 'parent_device_required' });
    if (req.device.family_id) return res.status(409).json({ error: 'already_paired' });
    const code = String((req.body || {}).code || '').replace(/\s/g, '').toUpperCase();
    if (!/^[A-F0-9]{8}$/.test(code)) return res.status(400).json({ error: 'invalid_pair_code' });
    await client.query('BEGIN');
    const pair = await client.query(
      `SELECT child_device_id FROM pair_codes
       WHERE code_hash=$1 AND used_at IS NULL AND expires_at > now()
       FOR UPDATE`, [hash(code)]
    );
    if (!pair.rowCount) {
      await client.query('ROLLBACK');
      return res.status(404).json({ error: 'pair_code_expired_or_invalid' });
    }
    const childId = pair.rows[0].child_device_id;
    const family = await client.query('INSERT INTO families DEFAULT VALUES RETURNING id');
    const familyId = family.rows[0].id;
    await client.query('UPDATE devices SET family_id=$1 WHERE id=$2 AND family_id IS NULL', [familyId, childId]);
    const childCheck = await client.query('SELECT family_id FROM devices WHERE id=$1', [childId]);
    if (childCheck.rows[0]?.family_id !== familyId) throw new Error('child_device_pair_conflict');
    await client.query('UPDATE devices SET family_id=$1 WHERE id=$2', [familyId, req.device.id]);
    await client.query('UPDATE pair_codes SET used_at=now() WHERE code_hash=$1', [hash(code)]);
    await client.query('COMMIT');
    res.json({ paired: true, familyId });
  } catch (error) {
    await client.query('ROLLBACK').catch(() => {});
    next(error);
  } finally { client.release(); }
});

app.post('/v1/sync/events', authenticate, requirePaired, async (req, res, next) => {
  try {
    if (req.device.role !== 'child') return res.status(403).json({ error: 'child_write_only' });
    const events = req.body?.events;
    if (!Array.isArray(events) || events.length < 1 || events.length > 100)
      return res.status(400).json({ error: 'events_must_be_array_of_1_to_100' });
    const inserted = [];
    for (const event of events) {
      if (!validId(event?.eventId) || typeof event?.type !== 'string' ||
          !/^[a-z][a-z0-9_.-]{1,63}$/.test(event.type) ||
          !event.payload || typeof event.payload !== 'object' || Array.isArray(event.payload))
        return res.status(400).json({ error: 'invalid_event' });
      const result = await pool.query(
        `INSERT INTO sync_events(family_id,device_id,event_id,event_type,payload)
         VALUES($1,$2,$3,$4,$5::jsonb)
         ON CONFLICT(device_id,event_id) DO NOTHING RETURNING id,event_id,event_type,payload,created_at`,
        [req.device.family_id, req.device.id, event.eventId, event.type, JSON.stringify(event.payload)]
      );
      if (result.rowCount) inserted.push(result.rows[0]);
    }
    if (inserted.length) io.to('family:' + req.device.family_id).emit('sync:events', inserted);
    res.json({ accepted: inserted.length });
  } catch (error) { next(error); }
});

app.get('/v1/sync/events', authenticate, requirePaired, async (req, res, next) => {
  try {
    const after = Math.max(0, Number.parseInt(req.query.after || '0', 10) || 0);
    const result = await pool.query(
      `SELECT id,event_id,event_type,payload,created_at FROM sync_events
       WHERE family_id=$1 AND id>$2 ORDER BY id ASC LIMIT 500`,
      [req.device.family_id, after]
    );
    res.json({ events: result.rows, nextCursor: result.rows.at(-1)?.id || after });
  } catch (error) { next(error); }
});

io.use(async (socket, next) => {
  try {
    const token = socket.handshake.auth?.token;
    if (!token) return next(new Error('unauthorized'));
    const result = await pool.query(
      'SELECT id,role,family_id FROM devices WHERE token_hash=$1',
      [hash(token)]
    );
    if (!result.rowCount || !result.rows[0].family_id) return next(new Error('unauthorized'));
    socket.device = result.rows[0];
    next();
  } catch (error) { next(error); }
});

io.on('connection', socket => {
  const familyRoom = 'family:' + socket.device.family_id;
  socket.join(familyRoom);
  socket.emit('sync:ready', { role: socket.device.role });
});

app.use((err, _req, res, _next) => {
  console.error(err);
  res.status(500).json({ error: 'internal_server_error' });
});

initDb().then(() => {
  server.listen(PORT, '0.0.0.0', () => console.log('Znayka gateway listening on ' + PORT));
}).catch(error => {
  console.error('Database initialization failed', error);
  process.exit(1);
});

process.on('SIGTERM', async () => {
  server.close();
  await pool.end();
  process.exit(0);
});
