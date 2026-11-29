import { randomBytes, randomUUID, createHash } from "node:crypto";
import { Driver } from "@ydbjs/core";
import { query } from "@ydbjs/query";
import { MetadataCredentialsProvider } from "@ydbjs/auth/metadata";

const connectionString = process.env.YDB_CONNECTION_STRING;
let driverPromise;
async function db() {
  if (!connectionString) throw new Error("YDB_CONNECTION_STRING is not configured");
  if (!driverPromise) {
    driverPromise = (async () => {
      const d = new Driver(connectionString, {
        credentialsProvider: new MetadataCredentialsProvider()
      });
      await d.ready();
      return { driver: d, sql: query(d) };
    })();
  }
  return driverPromise;
}
const sha = value => createHash("sha256").update(value).digest("hex");
const token = () => randomBytes(32).toString("base64url");
const validId = v => typeof v === "string" && /^[a-zA-Z0-9_-]{8,80}$/.test(v);
const response = (statusCode, data) => ({
  statusCode,
  headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "access-control-allow-origin": "*", "access-control-allow-headers": "authorization,content-type", "access-control-allow-methods": "GET,POST,OPTIONS" },
  body: JSON.stringify(data)
});
const parseBody = event => {
  if (!event?.body) return {};
  try { return JSON.parse(event.isBase64Encoded ? Buffer.from(event.body, "base64").toString("utf8") : event.body); }
  catch { return {}; }
};
const routePath = event => event?.path || event?.url || "/";
const method = event => String(event?.httpMethod || event?.requestContext?.http?.method || event?.method || "GET").toUpperCase();
async function authenticate(event, sql) {
  const h = event?.headers || {};
  const raw = h.authorization || h.Authorization || "";
  const accessToken = raw.startsWith("Bearer ") ? raw.slice(7) : "";
  if (!accessToken) return null;
  const rows = await sql`SELECT device_id, role, family_id FROM devices WHERE token_hash = ${sha(accessToken)}`;
  return rows?.[0] || null;
}
export async function handler(event) {
  const path = routePath(event).split("?")[0];
  const verb = method(event);
  if (verb === "OPTIONS") return response(204, {});
  try {
    const { sql } = await db();
    if (path === "/health" && verb === "GET") {
      await sql`SELECT 1 AS ok`;
      return response(200, { ok: true, service: "znayka-yandex-cloud-gateway", provider: "yandex-ydb" });
    }
    if (path === "/v1/devices/register" && verb === "POST") {
      const { deviceId, role } = parseBody(event);
      if (!validId(deviceId) || !["child", "parent"].includes(role)) return response(400, { error: "invalid_device_or_role" });
      const found = await sql`SELECT device_id FROM devices WHERE device_id = ${deviceId}`;
      if (found.length) return response(409, { error: "device_already_registered" });
      const deviceToken = token();
      await sql`INSERT INTO devices (device_id, token_hash, role, created_at_ms) VALUES (${deviceId}, ${sha(deviceToken)}, ${role}, ${Date.now()})`;
      return response(201, { deviceId, deviceToken, role });
    }
    if (!path.startsWith("/v1/")) return response(404, { error: "not_found" });
    const device = await authenticate(event, sql);
    if (!device) return response(401, { error: "missing_or_invalid_device_token" });
    const familyId = device.family_id;
    if (path !== "/v1/pair/create" && path !== "/v1/pair/join" && !familyId) return response(409, { error: "device_not_paired" });

    if (path === "/v1/pair/create" && verb === "POST") {
      if (device.role !== "child") return response(403, { error: "child_device_required" });
      if (familyId) return response(409, { error: "already_paired" });
      const code = randomBytes(4).toString("hex").toUpperCase();
      await sql`UPSERT INTO pair_codes (code_hash, child_device_id, expires_at_ms, used) VALUES (${sha(code)}, ${device.device_id}, ${Date.now() + 600000}, false)`;
      return response(201, { code, expiresInSeconds: 600 });
    }
    if (path === "/v1/pair/join" && verb === "POST") {
      if (device.role !== "parent") return response(403, { error: "parent_device_required" });
      if (familyId) return response(409, { error: "already_paired" });
      const code = String(parseBody(event).code || "").replace(/\\s/g, "").toUpperCase();
      if (!/^[A-F0-9]{8}$/.test(code)) return response(400, { error: "invalid_pair_code" });
      const pairs = await sql`SELECT child_device_id, expires_at_ms, used FROM pair_codes WHERE code_hash = ${sha(code)}`;
      const pair = pairs?.[0];
      if (!pair || pair.used || Number(pair.expires_at_ms) <= Date.now()) return response(404, { error: "pair_code_expired_or_invalid" });
      const children = await sql`SELECT family_id FROM devices WHERE device_id = ${pair.child_device_id}`;
      if (!children.length || children[0].family_id) return response(409, { error: "child_device_pair_conflict" });
      const newFamilyId = randomUUID();
      await sql`UPSERT INTO families (family_id, created_at_ms) VALUES (${newFamilyId}, ${Date.now()})`;
      await sql`UPDATE pair_codes SET used = true WHERE code_hash = ${sha(code)}`;
      await sql`UPDATE devices SET family_id = ${newFamilyId} WHERE device_id = ${pair.child_device_id}`;
      await sql`UPDATE devices SET family_id = ${newFamilyId} WHERE device_id = ${device.device_id}`;
      return response(200, { paired: true, familyId: newFamilyId });
    }
    if (path === "/v1/sync/events" && verb === "POST") {
      if (device.role !== "child") return response(403, { error: "child_write_only" });
      const events = parseBody(event).events;
      if (!Array.isArray(events) || events.length < 1 || events.length > 100) return response(400, { error: "events_must_be_array_of_1_to_100" });
      for (let i = 0; i < events.length; i++) {
        const e = events[i];
        if (!validId(e?.eventId) || typeof e?.type !== "string" || !/^[a-z][a-z0-9_.-]{1,63}$/.test(e.type) || !e.payload || typeof e.payload !== "object" || Array.isArray(e.payload)) return response(400, { error: "invalid_event" });
        await sql`UPSERT INTO sync_events (family_id, event_id, seq, device_id, event_type, payload_json, created_at_ms) VALUES (${familyId}, ${e.eventId}, ${Date.now() * 1000 + i}, ${device.device_id}, ${e.type}, ${JSON.stringify(e.payload)}, ${Date.now()})`;
      }
      return response(200, { accepted: events.length });
    }
    if (path === "/v1/sync/events" && verb === "GET") {
      if (device.role !== "parent") return response(403, { error: "parent_read_only" });
      const qs = event?.queryStringParameters || {};
      const after = Math.max(0, Number.parseInt(qs.after || "0", 10) || 0);
      const rows = await sql`SELECT event_id, event_type, payload_json, created_at_ms, seq FROM sync_events WHERE family_id = ${familyId} AND seq > ${after} ORDER BY seq LIMIT 500`;
      const events = rows.map(r => ({ id: Number(r.seq), event_id: r.event_id, event_type: r.event_type, type: r.event_type, payload: JSON.parse(r.payload_json), created_at: r.created_at_ms }));
      return response(200, { events, nextCursor: events.length ? events[events.length - 1].id : after });
    }
    return response(404, { error: "not_found" });
  } catch (error) {
    console.error("znayka gateway error", error?.message || error);
    return response(500, { error: "internal_server_error" });
  }
}
