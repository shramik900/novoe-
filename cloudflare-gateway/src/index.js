import { validateChatMessageInput, normalizeChatCursor } from "./chat-validation.js";
import { normalizeFamilySettings, validateFamilySettingsInput } from "./family-settings.js";

const json = (data, status = 200) => new Response(JSON.stringify(data), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "access-control-allow-origin": "*", "access-control-allow-headers": "authorization,content-type", "access-control-allow-methods": "GET,POST,OPTIONS" } });
const randomToken = () => { const bytes = crypto.getRandomValues(new Uint8Array(32)); return btoa(String.fromCharCode(...bytes)).replace(/\+/g,"-").replace(/\//g,"_").replace(/=+$/g,""); };
const hash = async value => Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value)))).map(x=>x.toString(16).padStart(2,"0")).join("");
const validId = value => typeof value === "string" && /^[a-zA-Z0-9_-]{8,80}$/.test(value);
async function body(req) { try { return await req.json(); } catch { return {}; } }
async function auth(req, env) {
  const header = req.headers.get("authorization") || "";
  const token = header.startsWith("Bearer ") ? header.slice(7) : "";
  if (!token) return null;
  return env.DB.prepare("SELECT id, role, family_id FROM devices WHERE token_hash=?").bind(await hash(token)).first();
}
export default {
  async fetch(req, env) {
    if (req.method === "OPTIONS") return new Response(null,{status:204,headers:{"access-control-allow-origin":"*","access-control-allow-headers":"authorization,content-type","access-control-allow-methods":"GET,POST,OPTIONS"}});
    const url = new URL(req.url), path = url.pathname;
    try {
      if (path === "/health" && req.method === "GET") {
        await env.DB.prepare("SELECT 1").first();
        return json({ok:true,service:"znayka-cloud-gateway",provider:"cloudflare-d1"});
      }
      if (path === "/v1/devices/register" && req.method === "POST") {
        const {deviceId,role} = await body(req);
        if (!validId(deviceId) || !["child","parent"].includes(role)) return json({error:"invalid_device_or_role"},400);
        const existing = await env.DB.prepare("SELECT id FROM devices WHERE id=?").bind(deviceId).first();
        if (existing) return json({error:"device_already_registered"},409);
        const token = randomToken();
        await env.DB.prepare("INSERT INTO devices(id,token_hash,role,created_at) VALUES(?,?,?,CURRENT_TIMESTAMP)").bind(deviceId,await hash(token),role).run();
        return json({deviceId,deviceToken:token,role},201);
      }
      if (path.startsWith("/v1/")) {
        const device = await auth(req,env);
        if (!device) return json({error:"missing_or_invalid_device_token"},401);
        if (path !== "/v1/pair/create" && path !== "/v1/pair/join" && path !== "/v1/tutor/ask" && path !== "/v1/voice/synthesize" && !device.family_id) return json({error:"device_not_paired"},409);
        if (path === "/v1/voice/synthesize" && req.method === "POST") {
          const input = await body(req);
          const text = String(input.text || "").trim();
          const voice = String(input.voice || "warm_female");
          const language = String(input.language || "ru");
          const voices = {
            warm_female: "21m00Tcm4TlvDq8ikWAM",
            bright_female: "MF3mGyEYCl7XYWbV9V6O",
            calm_male: "ErXwobaYiN019PkySvjV",
            friendly_male: "TxGEqnHWrfWFTfGW9XjX"
          };
          if (text.length < 2 || text.length > 4000 || !voices[voice]) return json({error:"invalid_voice_request"},400);
          if (language !== "ru") return json({error:"tatar_voice_not_ready",message:"Татарская озвучка ещё не подключена: для неё готовится отдельный голос с проверкой носителем языка."},422);
          if (!env.ELEVENLABS_API_KEY) return json({error:"voice_provider_not_configured",message:"Облачная озвучка пока не подключена. Добавь секрет ELEVENLABS_API_KEY в Cloudflare Worker → Settings → Variables and Secrets."},503);
          const upstream = await fetch("https://api.elevenlabs.io/v1/text-to-speech/" + voices[voice] + "?output_format=mp3_44100_128", {
            method: "POST",
            headers: {
              "xi-api-key": env.ELEVENLABS_API_KEY,
              "content-type": "application/json",
              "accept": "audio/mpeg"
            },
            body: JSON.stringify({
              text,
              model_id: "eleven_multilingual_v2",
              voice_settings: { stability: 0.48, similarity_boost: 0.78, style: 0.3, use_speaker_boost: true }
            })
          });
          if (!upstream.ok) {
            const detail = await upstream.text();
            return json({error:"voice_provider_error",message:"Сервис озвучки вернул ошибку (" + upstream.status + "). Проверь ключ и доступность голоса.",providerDetail:detail.slice(0,300)},502);
          }
          return new Response(upstream.body, {
            status: 200,
            headers: {
              "content-type": "audio/mpeg",
              "cache-control": "no-store",
              "access-control-allow-origin": "*"
            }
          });
        }
        if (path === "/v1/tutor/ask" && req.method === "POST") {
          const input = await body(req);
          const question = String(input.question || "").trim();
          const grade = Number(input.grade || 1);
          const subject = String(input.subject || "Школьный предмет").slice(0, 100);
          const topic = String(input.topic || "").slice(0, 160);
          if (question.length < 2 || question.length > 1500 || !Number.isInteger(grade) || grade < 1 || grade > 11) {
            return json({error:"invalid_tutor_question"},400);
          }
          if (!env.AI || typeof env.AI.run !== "function") {
            return json({error:"tutor_ai_not_configured",message:"Workers AI binding is not enabled for this Worker."},503);
          }
          const prompt = "Ты — доброжелательный школьный помощник приложения Знайка. Объясняй на русском простым языком с учётом класса. Не выдумывай факты и не выдавай ответ без объяснения. Если вопрос опасный, личный или не учебный — вежливо откажись и предложи обратиться к взрослому. Ученик: " + grade + " класс. Предмет: " + subject + ". Тема: " + topic + ". Вопрос: " + question;
          const result = await env.AI.run("@cf/meta/llama-3.1-8b-instruct", {
            messages: [
              { role: "system", content: "Ты школьный репетитор. Давай короткие, точные, пошаговые объяснения, примеры и один вопрос для самопроверки." },
              { role: "user", content: prompt }
            ],
            max_tokens: 700,
            temperature: 0.25
          });
          const answer = String(result?.response || result?.choices?.[0]?.message?.content || "").trim();
          if (!answer) return json({error:"tutor_empty_response"},502);
          return json({answer});
        }
        if (path === "/v1/pair/create" && req.method === "POST") {
          if (device.role !== "child") return json({error:"child_device_required"},403);
          if (device.family_id) return json({error:"already_paired"},409);
          const code = Array.from(crypto.getRandomValues(new Uint8Array(4))).map(x=>x.toString(16).padStart(2,"0")).join("").toUpperCase();
          await env.DB.prepare("INSERT INTO pair_codes(code_hash,child_device_id,expires_at) VALUES(?,?,datetime('now','+10 minutes'))").bind(await hash(code),device.id).run();
          return json({code,expiresInSeconds:600},201);
        }
        if (path === "/v1/pair/join" && req.method === "POST") {
          if (device.role !== "parent") return json({error:"parent_device_required"},403);
          if (device.family_id) return json({error:"already_paired"},409);
          const code = String((await body(req)).code || "").replace(/\s/g,"").toUpperCase();
          if (!/^[A-F0-9]{8}$/.test(code)) return json({error:"invalid_pair_code"},400);
          const pair = await env.DB.prepare("UPDATE pair_codes SET used_at=CURRENT_TIMESTAMP WHERE code_hash=? AND used_at IS NULL AND expires_at>CURRENT_TIMESTAMP RETURNING child_device_id").bind(await hash(code)).first();
          if (!pair) return json({error:"pair_code_expired_or_invalid"},404);
          const child = await env.DB.prepare("SELECT family_id FROM devices WHERE id=?").bind(pair.child_device_id).first();
          if (!child || child.family_id) return json({error:"child_device_pair_conflict"},409);
          const familyId = crypto.randomUUID();
          await env.DB.batch([
            env.DB.prepare("INSERT INTO families(id,created_at) VALUES(?,CURRENT_TIMESTAMP)").bind(familyId),
            env.DB.prepare("UPDATE devices SET family_id=? WHERE id=? AND family_id IS NULL").bind(familyId,pair.child_device_id),
            env.DB.prepare("UPDATE devices SET family_id=? WHERE id=? AND family_id IS NULL").bind(familyId,device.id)
          ]);
          return json({paired:true,familyId});
        }
        if (path === "/v1/family/settings" && req.method === "GET") {
          // Create the agreed family default on first read: 3 h 30 min = 210 minutes.
          await env.DB.prepare(
            "INSERT OR IGNORE INTO family_settings(family_id,allow_learning,allow_games,allow_olympiads,daily_limit_minutes,updated_at) VALUES(?,1,1,1,210,CURRENT_TIMESTAMP)"
          ).bind(device.family_id).run();
          const row = await env.DB.prepare(
            "SELECT allow_learning,allow_games,allow_olympiads,daily_limit_minutes FROM family_settings WHERE family_id=?"
          ).bind(device.family_id).first();
          return json({ settings: normalizeFamilySettings(row) });
        }
        if (path === "/v1/family/settings" && req.method === "PUT") {
          if (device.role !== "parent") return json({error:"parent_device_required"},403);
          const settings = validateFamilySettingsInput(await body(req));
          if (!settings) return json({error:"invalid_family_settings"},400);
          await env.DB.prepare(
            "INSERT INTO family_settings(family_id,allow_learning,allow_games,allow_olympiads,daily_limit_minutes,updated_at) VALUES(?,?,?,?,?,CURRENT_TIMESTAMP) ON CONFLICT(family_id) DO UPDATE SET allow_learning=excluded.allow_learning,allow_games=excluded.allow_games,allow_olympiads=excluded.allow_olympiads,daily_limit_minutes=excluded.daily_limit_minutes,updated_at=CURRENT_TIMESTAMP"
          ).bind(device.family_id,Number(settings.allowLearning),Number(settings.allowGames),Number(settings.allowOlympiads),settings.dailyLimitMinutes).run();
          return json({settings});
        }
        if (path === "/v1/chat/messages" && req.method === "POST") {
          const input = validateChatMessageInput(await body(req));
          if (!input) return json({error:"invalid_chat_message"},400);
          const inserted = await env.DB.prepare(
            "INSERT OR IGNORE INTO chat_messages(family_id,sender_device_id,sender_role,message_id,body,created_at) VALUES(?,?,?,?,?,CURRENT_TIMESTAMP)"
          ).bind(device.family_id,device.id,device.role,input.messageId,input.body).run();
          const row = await env.DB.prepare(
            "SELECT id,message_id,sender_role,body,created_at,read_at FROM chat_messages WHERE sender_device_id=? AND message_id=?"
          ).bind(device.id,input.messageId).first();
          if (!row) return json({error:"chat_message_not_saved"},500);
          return json({message:{id:row.id,messageId:row.message_id,senderRole:row.sender_role,body:row.body,createdAt:row.created_at,readAt:row.read_at},duplicate:Number(inserted.meta?.changes || 0) === 0},Number(inserted.meta?.changes || 0) === 0 ? 200 : 201);
        }
        if (path === "/v1/chat/messages" && req.method === "GET") {
          const after = normalizeChatCursor(url.searchParams.get("after"));
          const result = await env.DB.prepare(
            "SELECT id,message_id,sender_role,body,created_at,read_at FROM chat_messages WHERE family_id=? AND id>? ORDER BY id ASC LIMIT 100"
          ).bind(device.family_id,after).all();
          const messages = (result.results || []).map(row=>({
            id:row.id,
            messageId:row.message_id,
            senderRole:row.sender_role,
            body:row.body,
            createdAt:row.created_at,
            readAt:row.read_at
          }));
          return json({messages,nextCursor:messages.length?messages[messages.length-1].id:after});
        }
        if (path === "/v1/sync/events" && req.method === "POST") {
          if (device.role !== "child") return json({error:"child_write_only"},403);
          const events = (await body(req)).events;
          if (!Array.isArray(events) || events.length < 1 || events.length > 100) return json({error:"events_must_be_array_of_1_to_100"},400);
          const stmts = [];
          for (const event of events) {
            if (!validId(event?.eventId) || typeof event?.type !== "string" || !/^[a-z][a-z0-9_.-]{1,63}$/.test(event.type) || !event.payload || typeof event.payload !== "object" || Array.isArray(event.payload)) return json({error:"invalid_event"},400);
            stmts.push(env.DB.prepare("INSERT OR IGNORE INTO sync_events(family_id,device_id,event_id,event_type,payload,created_at) VALUES(?,?,?,?,?,CURRENT_TIMESTAMP)").bind(device.family_id,device.id,event.eventId,event.type,JSON.stringify(event.payload)));
          }
          const results = await env.DB.batch(stmts);
          const accepted = results.reduce((sum,result)=>sum + Number(result.meta?.changes || 0),0);
          return json({accepted});
        }
        if (path === "/v1/sync/events" && req.method === "GET") {
          const after = Math.max(0,Number.parseInt(url.searchParams.get("after")||"0",10)||0);
          const result = await env.DB.prepare("SELECT id,event_id,event_type,payload,created_at FROM sync_events WHERE family_id=? AND id>? ORDER BY id ASC LIMIT 500").bind(device.family_id,after).all();
          const events = (result.results||[]).map(row=>({...row,payload:JSON.parse(row.payload)}));
          return json({events,nextCursor:events.length?events[events.length-1].id:after});
        }
      }
      return json({error:"not_found"},404);
    } catch (e) { return json({error:"internal_server_error",detail:String(e?.message||e)},500); }
  }
};
