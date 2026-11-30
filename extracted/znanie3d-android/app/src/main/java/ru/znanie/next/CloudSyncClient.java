package ru.znanie.next;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import org.json.JSONArray;
import org.json.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.util.concurrent.TimeUnit;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Offline-first child event outbox for family sync. */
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
    private static final Object OUTBOX_LOCK = new Object();
    private static Context appContext;
    private static volatile boolean registrationInFlight;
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
        if (!configured() || !"student".equals(appRole)) return;
        String role = "child";
        Context applicationContext = context.getApplicationContext();
        SharedPreferences p = prefs(applicationContext);
        String token = p.getString(key(role, "token"), "");
        if (!token.isEmpty()) { appContext = applicationContext; scheduleSync(applicationContext); schedulePeriodicSync(applicationContext); return; }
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
                appContext = applicationContext;
                scheduleSync(applicationContext);
                schedulePeriodicSync(applicationContext);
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
    public static void loadFamilySettings(Context context, Callback callback) {
        withToken(context, "child", "/v1/family/settings", "GET", null, callback);
    }
    public static void saveFamilySettings(Context context, JSONObject settings, Callback callback) {
        withToken(context, "child", "/v1/family/settings", "PUT", settings, callback);
    }
    public static void loadChatMessages(Context context, long after, Callback callback) {
        withToken(context, "child", "/v1/chat/messages?after=" + Math.max(0, after), "GET", null, callback);
    }
    public static void sendChatMessage(Context context, String message, Callback callback) {
        try {
            JSONObject payload = new JSONObject()
                .put("messageId", UUID.randomUUID().toString().replace("-", ""))
                .put("body", message == null ? "" : message);
            withToken(context, "child", "/v1/chat/messages", "POST", payload, callback);
        } catch (Exception e) {
            callback.done(null, e.getMessage());
        }
    }

    public static void askTutor(Context context, String question, int grade, String subject, String topic, Callback callback) {
        try {
            JSONObject payload = new JSONObject()
                .put("question", question == null ? "" : question)
                .put("grade", Math.max(1, Math.min(11, grade)))
                .put("subject", subject == null ? "Школьный предмет" : subject)
                .put("topic", topic == null ? "" : topic);
            withToken(context, "child", "/v1/tutor/ask", "POST", payload, callback);
        } catch (Exception e) {
            callback.done(null, e.getMessage());
        }
    }

    public interface AudioCallback { void done(byte[] audio, String error); }

    /** Requests branded speech audio from the Cloudflare gateway; Android only plays the returned file. */
    public static void synthesizeSpeech(Context context, String text, String voice, String language, AudioCallback callback) {
        if (!configured()) { callback.done(null, "Голосовой сервер ещё не настроен."); return; }
        IO_POOL.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String token = prefs(context).getString(key("child", "token"), "");
                if (token.isEmpty()) throw new Exception("Устройство ещё регистрируется. Повтори через несколько секунд.");
                JSONObject payload = new JSONObject()
                    .put("text", text == null ? "" : text)
                    .put("voice", voice == null ? "warm_female" : voice)
                    .put("language", language == null ? "ru" : language);
                conn = (HttpURLConnection) new URL(BASE_URL + "/v1/voice/synthesize").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("Accept", "audio/mpeg");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }
                int status = conn.getResponseCode();
                if (status < 200 || status >= 300) {
                    java.io.InputStream err = conn.getErrorStream();
                    StringBuilder message = new StringBuilder();
                    if (err != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(err, StandardCharsets.UTF_8))) {
                        String line; while ((line = reader.readLine()) != null) message.append(line);
                    }
                    JSONObject problem = message.length() == 0 ? new JSONObject() : new JSONObject(message.toString());
                    throw new Exception(problem.optString("message", problem.optString("error", "Не удалось создать озвучку (HTTP " + status + ").")));
                }
                byte[] audio;
                try (java.io.InputStream input = conn.getInputStream(); java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192]; int count;
                    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                    audio = output.toByteArray();
                }
                if (audio.length == 0) throw new Exception("Сервис вернул пустую аудиозапись.");
                MAIN.post(() -> callback.done(audio, null));
            } catch (Exception e) {
                String error = e.getMessage() == null ? "Ошибка голосового сервиса." : e.getMessage();
                MAIN.post(() -> callback.done(null, error));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void sendProgress(Context context, String student, int points, int lessons) {
        try {
            JSONObject payload = new JSONObject().put("student", student).put("points", points).put("lessons", lessons);
            enqueueEvent(context, "progress.snapshot", payload);
        } catch (Exception ignored) { }
    }

    /** Queue a child learning event for the paired family account. Payload must contain no secrets. */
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
            synchronized (OUTBOX_LOCK) {
                JSONArray pending;
                try { pending = new JSONArray(p.getString("pending_events", "[]")); } catch (Exception e) { pending = new JSONArray(); }
                if (pending.length() >= 100) {
                    JSONArray trimmed = new JSONArray();
                    for (int i = Math.max(0, pending.length() - 99); i < pending.length(); i++) trimmed.put(pending.get(i));
                    pending = trimmed;
                }
                pending.put(event);
                p.edit().putString("pending_events", pending.toString()).apply();
            }
            scheduleSync(context);
        } catch (Exception ignored) { }
    }
    private static void scheduleSync(Context context) {
        if (!configured()) return;
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        OneTimeWorkRequest work = new OneTimeWorkRequest.Builder(CloudSyncWorker.class)
            .setConstraints(constraints)
            .build();
        WorkManager.getInstance(context.getApplicationContext())
            .enqueueUniqueWork("znayka-cloud-outbox", ExistingWorkPolicy.APPEND_OR_REPLACE, work);
    }

    private static void schedulePeriodicSync(Context context) {
        if (!configured()) return;
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        PeriodicWorkRequest work = new PeriodicWorkRequest.Builder(
            CloudSyncWorker.class, 15, java.util.concurrent.TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build();
        WorkManager.getInstance(context.getApplicationContext())
            .enqueueUniquePeriodicWork("znayka-cloud-periodic-sync",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP, work);
    }

    /** Synchronous worker entry point. Returns false so WorkManager applies exponential retry. */
    public static boolean flushPendingNow(Context context) {
        if (!configured()) return true;
        try {
            SharedPreferences p = prefs(context.getApplicationContext());
            String token = p.getString(key("child", "token"), "");
            if (token.isEmpty()) return false;
            JSONArray pending;
            synchronized (OUTBOX_LOCK) {
                pending = new JSONArray(p.getString("pending_events", "[]"));
            }
            if (pending.length() == 0) return true;
            Set<String> sentIds = new HashSet<>();
            for (int i = 0; i < pending.length(); i++) {
                JSONObject sent = pending.optJSONObject(i);
                if (sent != null) sentIds.add(sent.optString("eventId", ""));
            }
            JSONObject response = request("POST", "/v1/sync/events", token,
                new JSONObject().put("events", pending));
            if (response.optInt("accepted", -1) < 0) return false;
            synchronized (OUTBOX_LOCK) {
                JSONArray latest = new JSONArray(p.getString("pending_events", "[]"));
                JSONArray remaining = new JSONArray();
                for (int i = 0; i < latest.length(); i++) {
                    JSONObject queued = latest.optJSONObject(i);
                    if (queued == null || !sentIds.contains(queued.optString("eventId", ""))) {
                        remaining.put(latest.get(i));
                    }
                }
                p.edit().putString("pending_events", remaining.toString()).apply();
            }
            return true;
        } catch (Exception ignored) {
            return false;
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
}
