package ru.znanie.parent;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Offline-first REST outbox and lightweight parent polling for family sync. */
public final class CloudSyncClient {
    // Set -PznaykaGatewayUrl=https://YOUR-WORKER.workers.dev when building.
    private static final String BASE_URL = BuildConfig.CLOUD_GATEWAY_URL;
    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile Runnable realtimeListener;
    private static volatile boolean pollInFlight;
    private static long lastParentCursor;
    private static long lastChatCursor;
    private static Context appContext;
    private static volatile boolean registrationInFlight;
    private static final Runnable parentPoll = new Runnable() {
        @Override public void run() {
            if (appContext == null || !configured()) return;
            if (pollInFlight) { MAIN.postDelayed(this, 2000); return; }
            pollInFlight = true;
            IO_POOL.execute(() -> {
                try {
                    String token = prefs(appContext).getString(key("parent", "token"), "");
                    if (token.isEmpty()) return;
                    JSONObject data = request("GET", "/v1/sync/events?after=" + lastParentCursor, token, null);
                    JSONArray events = data.optJSONArray("events");
                    boolean changed = events != null && events.length() > 0;
                    if (changed) {
                        JSONObject last = events.optJSONObject(events.length() - 1);
                        if (last != null) lastParentCursor = Math.max(lastParentCursor, last.optLong("id", lastParentCursor));
                    }
                    JSONObject chat = request("GET", "/v1/chat/messages?after=" + lastChatCursor, token, null);
                    JSONArray messages = chat.optJSONArray("messages");
                    if (messages != null && messages.length() > 0) {
                        JSONObject last = messages.optJSONObject(messages.length() - 1);
                        if (last != null) lastChatCursor = Math.max(lastChatCursor, last.optLong("id", lastChatCursor));
                        changed = true;
                    }
                    Runnable listener = realtimeListener;
                    if (changed && listener != null) MAIN.post(listener);
                } catch (Exception ignored) {
                } finally {
                    pollInFlight = false;
                    MAIN.postDelayed(this, 5000);
                }
            });
        }
    };
    private static final Runnable childRetry = new Runnable() {
        @Override public void run() {
            if (appContext == null) return;
            flushPending(appContext);
            MAIN.postDelayed(this, 30000);
        }
    };
    private CloudSyncClient() {}

    public interface Callback { void done(JSONObject data, String error); }
    private static SharedPreferences prefs(Context c) {
        try {
            MasterKey masterKey = new MasterKey.Builder(c).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            return EncryptedSharedPreferences.create(c, "znayka_cloud_secure", masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) { throw new IllegalStateException("Secure storage unavailable", e); }
    }
    private static String key(String role, String field) { return role + "_" + field; }
    public static boolean configured() { return BASE_URL != null && BASE_URL.startsWith("https://"); }

    private static JSONObject request(String method, String path, String token, JSONObject body) throws Exception {
        Request.Builder builder = new Request.Builder()
            .url(BASE_URL + path)
            .header("Accept", "application/json");
        if (token != null && !token.isEmpty()) builder.header("Authorization", "Bearer " + token);
        RequestBody requestBody = body == null ? null : RequestBody.create(body.toString(), JSON);
        builder.method(method, requestBody);
        try (Response response = HTTP.newCall(builder.build()).execute()) {
            String responseText = response.body() == null ? "" : response.body().string();
            JSONObject result = responseText.isEmpty() ? new JSONObject() : new JSONObject(responseText);
            if (!response.isSuccessful()) {
                throw new Exception(result.optString("error", "HTTP " + response.code()));
            }
            return result;
        }
    }

    public static void ensureRegistered(Context context, String appRole) {
        if (!configured() || !("parent".equals(appRole) || "student".equals(appRole))) return;
        String role = "parent".equals(appRole) ? "parent" : "child";
        Context applicationContext = context.getApplicationContext();
        SharedPreferences p = prefs(applicationContext);
        String token = p.getString(key(role, "token"), "");
        if (!token.isEmpty()) { if ("parent".equals(role)) connectRealtime(applicationContext, token); if ("child".equals(role)) { appContext = applicationContext; flushPending(applicationContext); MAIN.removeCallbacks(childRetry); MAIN.postDelayed(childRetry, 30000); } return; }
        if (registrationInFlight) return;
        registrationInFlight = true;
        IO_POOL.execute(() -> {
            boolean registered = false;
            try {
                String deviceId = p.getString(key(role, "device"), "");
                if (deviceId.isEmpty()) {
                    deviceId = UUID.randomUUID().toString().replace("-", "");
                    p.edit().putString(key(role, "device"), deviceId).apply();
                }
                JSONObject body = new JSONObject().put("deviceId", deviceId).put("role", role);
                JSONObject result = request("POST", "/v1/devices/register", null, body);
                String newToken = result.getString("deviceToken");
                p.edit().putString(key(role, "token"), newToken).apply();
                registered = true;
                if ("parent".equals(role)) connectRealtime(applicationContext, newToken); else { appContext = applicationContext; flushPending(applicationContext); MAIN.removeCallbacks(childRetry); MAIN.postDelayed(childRetry, 30000); }
            } catch (Exception ignored) {
            } finally {
                registrationInFlight = false;
                if (!registered) MAIN.postDelayed(() -> ensureRegistered(applicationContext, appRole), 30000);
            }
        });
    }
    public static void createPairCode(Context context, Callback callback) {
        withToken(context, "child", "/v1/pair/create", "POST", new JSONObject(), callback);
    }
    public static void joinPair(Context context, String code, Callback callback) {
        try { withToken(context, "parent", "/v1/pair/join", "POST", new JSONObject().put("code", code), callback); }
        catch (Exception e) { callback.done(null, e.getMessage()); }
    }
    public static void sendProgress(Context context, String student, int points, int lessons) {
        try {
            JSONObject payload = new JSONObject().put("student", student).put("points", points).put("lessons", lessons);
            enqueueEvent(context, "progress.snapshot", payload);
        } catch (Exception ignored) { }
    }

    /** Queue a child learning event for the paired parent device. Payload must contain no secrets. */
    public static void sendLearningEvent(Context context, String type, JSONObject payload) {
        if (type == null || !type.matches("[a-z][a-z0-9_.-]{1,63}") || payload == null) return;
        enqueueEvent(context, type, payload);
    }

    private static void enqueueEvent(Context context, String type, JSONObject payload) {
        try {
            JSONObject event = new JSONObject()
                .put("eventId", UUID.randomUUID().toString().replace("-", ""))
                .put("type", type)
                .put("payload", payload);
            SharedPreferences p = prefs(context);
            JSONArray pending;
            try { pending = new JSONArray(p.getString("pending_events", "[]")); } catch (Exception e) { pending = new JSONArray(); }
            if (pending.length() >= 100) {
                JSONArray trimmed = new JSONArray();
                for (int i = Math.max(0, pending.length() - 99); i < pending.length(); i++) trimmed.put(pending.get(i));
                pending = trimmed;
            }
            pending.put(event);
            p.edit().putString("pending_events", pending.toString()).apply();
            flushPending(context);
        } catch (Exception ignored) { }
    }
    private static void flushPending(Context context) {
        if (!configured()) return;
        IO_POOL.execute(() -> {
            try {
                SharedPreferences p = prefs(context);
                String token = p.getString(key("child", "token"), "");
                if (token.isEmpty()) return;
                JSONArray pending = new JSONArray(p.getString("pending_events", "[]"));
                if (pending.length() == 0) return;
                JSONObject response = request("POST", "/v1/sync/events", token, new JSONObject().put("events", pending));
                if (response.optInt("accepted", -1) >= 0) p.edit().putString("pending_events", "[]").apply();
            } catch (Exception ignored) { }
        });
    }
    public static void setRealtimeListener(Runnable listener) { realtimeListener = listener; }
    public static void loadEvents(Context context, Callback callback) {
        withToken(context, "parent", "/v1/sync/events?after=0", "GET", null, callback);
    }
    public static void loadFamilySettings(Context context, Callback callback) {
        withToken(context, "parent", "/v1/family/settings", "GET", null, callback);
    }
    public static void saveFamilySettings(Context context, JSONObject settings, Callback callback) {
        withToken(context, "parent", "/v1/family/settings", "PUT", settings, callback);
    }
    public static void loadChatMessages(Context context, long after, Callback callback) {
        withToken(context, "parent", "/v1/chat/messages?after=" + Math.max(0, after), "GET", null, callback);
    }
    public static void sendChatMessage(Context context, String message, Callback callback) {
        try {
            JSONObject payload = new JSONObject()
                .put("messageId", UUID.randomUUID().toString().replace("-", ""))
                .put("body", message == null ? "" : message);
            withToken(context, "parent", "/v1/chat/messages", "POST", payload, callback);
        } catch (Exception e) {
            callback.done(null, e.getMessage());
        }
    }
    private static void withToken(Context context, String role, String path, String method, JSONObject body, Callback callback) {
        if (!configured()) { callback.done(null, "Сервер ещё не настроен"); return; }
        IO_POOL.execute(() -> {
            try {
                String token = prefs(context).getString(key(role, "token"), "");
                if (token.isEmpty()) throw new Exception("Устройство ещё регистрируется. Повтори через несколько секунд.");
                JSONObject data = request(method, path, token, body);
                MAIN.post(() -> callback.done(data, null));
            } catch (Exception e) { MAIN.post(() -> callback.done(null, e.getMessage())); }
        });
    }
    private static void connectRealtime(Context context, String token) {
        if (!configured()) return;
        appContext = context.getApplicationContext();
        MAIN.removeCallbacks(parentPoll);
        MAIN.post(parentPoll);
    }
}
