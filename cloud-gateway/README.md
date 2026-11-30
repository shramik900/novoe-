# Znayka Cloud Gateway

Realtime relay for the native Android app. Uses HTTPS REST for durable sync and Socket.IO for low-latency notifications. PostgreSQL is the source of truth; Android must keep its own local outbox and retry when connectivity returns.

## Deploy

Deploy this directory as a Render Blueprint using `render.yaml`, or run the Docker image on any host with PostgreSQL.

Required environment:
- `DATABASE_URL`: PostgreSQL connection string
- `PORT`: optional, defaults to 8080
- `PGSSLMODE`: set to `require` for hosted PostgreSQL
- `ALLOWED_ORIGINS`: optional comma-separated browser origins; native Android clients do not rely on browser CORS

Health check: `GET /health`.

## API

1. Register each installation: `POST /v1/devices/register` with `{ "deviceId": "stable-random-install-id", "role": "child" }` or `parent`. Store the returned device token securely on-device (Android Keystore-backed encrypted storage).
2. Child creates a one-time pairing code: `POST /v1/pair/create` with bearer token. Code expires after 10 minutes.
3. Parent joins: `POST /v1/pair/join` with bearer token and `{ "code": "..." }`.
4. Child sends queued events: `POST /v1/sync/events` with bearer token and `{ "events": [{ "eventId": "unique-id-123", "type": "lesson.completed", "payload": { "lessonId": "..." } }] }`.
5. Parent loads missed events: `GET /v1/sync/events?after=0`. Use the returned `nextCursor` as the next cursor.
6. Both devices connect to Socket.IO using `auth: { token }`; listen for `sync:events` and fetch REST events after the last cursor. Socket messages are notifications; the REST log is authoritative.

## Security / production notes

- Device tokens are random, stored hashed on the server, and must be kept in Android Keystore-backed storage on clients.
- Pairing codes are single-use, short-lived, and stored hashed.
- Parent devices can read family events but cannot write child progress. Child devices are the only event writers in this initial MVP.
- TLS must be enabled at the hosting provider. Never expose the database publicly.
- Add account recovery, device revocation, per-family quotas, audit/retention policy, and stricter abuse protection before public release.
- The registration endpoint is an MVP bootstrap flow, not a complete identity system. Before public launch, add verified parent identity / rate-limited enrollment and a recovery flow. Do not treat an unpaired installation as proof of a real parent.
- This server does not yet connect to Android app code; the Android client still needs local outbox, token storage, REST retry, cursor handling, and Socket.IO integration.
