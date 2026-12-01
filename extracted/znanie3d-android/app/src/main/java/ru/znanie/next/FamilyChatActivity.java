package ru.znanie.next;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/** Family chat screen for a paired child device. */
public class FamilyChatActivity extends Activity {
    private static final int BG = Color.rgb(247, 249, 253);
    private static final int TEXT = Color.rgb(39, 53, 78);
    private static final int MUTED = Color.rgb(119, 133, 155);
    private static final int ACCENT = Color.rgb(91, 116, 225);
    private static final int SOFT = Color.rgb(235, 239, 255);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout messages;
    private ScrollView scroll;
    private EditText input;
    private Button send;
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            loadMessages();
            handler.postDelayed(this, 5000);
        }
    };

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));
        setContentView(root);

        TextView title = label("Чат с родителем", 22, TEXT, true);
        title.setContentDescription("Чат с родителем");
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(52)));
        root.addView(label("Личные сообщения внутри семейной пары Знайки", 12, MUTED, false));

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, dp(12), 0, dp(12));
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.VERTICAL);
        composer.setPadding(dp(12), dp(10), dp(12), dp(10));
        composer.setBackground(shape(Color.WHITE, 18));
        input = new EditText(this);
        input.setTextColor(TEXT);
        input.setHintTextColor(MUTED);
        input.setHint("Напиши родителю…");
        input.setMinLines(1);
        input.setMaxLines(4);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackground(shape(BG, 12));
        composer.addView(input, new LinearLayout.LayoutParams(-1, -2));
        View gap = new View(this);
        composer.addView(gap, new LinearLayout.LayoutParams(1, dp(8)));
        send = new Button(this);
        send.setText("Отправить");
        send.setAllCaps(false);
        send.setTextColor(Color.WHITE);
        send.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        send.setBackground(shape(ACCENT, 14));
        composer.addView(send, new LinearLayout.LayoutParams(-1, dp(48)));
        root.addView(composer, new LinearLayout.LayoutParams(-1, -2));

        send.setOnClickListener(v -> sendMessage());
    }

    @Override protected void onResume() {
        super.onResume();
        loadMessages();
        handler.removeCallbacks(refresh);
        handler.postDelayed(refresh, 5000);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    private void sendMessage() {
        String value = input.getText().toString().trim();
        if (value.isEmpty()) {
            input.setError("Напиши сообщение");
            return;
        }
        if (value.length() > 4000) {
            input.setError("Максимум 4000 символов");
            return;
        }
        send.setEnabled(false);
        CloudSyncClient.sendChatMessage(this, value, (data, error) -> {
            send.setEnabled(true);
            if (error != null) {
                Toast.makeText(this, "Не удалось отправить: " + error, Toast.LENGTH_LONG).show();
                return;
            }
            input.setText("");
            loadMessages();
        });
    }

    private void loadMessages() {
        CloudSyncClient.loadChatMessages(this, 0, (data, error) -> {
            if (isFinishing() || messages == null) return;
            messages.removeAllViews();
            if (error != null) {
                TextView notice = label(error.contains("device_not_paired")
                    ? "Сначала попроси родителя подключить это устройство в родительском приложении."
                    : "Не удалось загрузить чат: " + error, 13, MUTED, false);
                notice.setPadding(dp(12), dp(14), dp(12), dp(14));
                messages.addView(notice);
                return;
            }
            JSONArray items = data == null ? null : data.optJSONArray("messages");
            if (items == null || items.length() == 0) {
                messages.addView(label("Пока сообщений нет. Напиши родителю первым!", 13, MUTED, false));
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                boolean fromChild = "child".equals(item.optString("senderRole"));
                LinearLayout bubble = new LinearLayout(this);
                bubble.setOrientation(LinearLayout.VERTICAL);
                bubble.setPadding(dp(14), dp(11), dp(14), dp(11));
                bubble.setBackground(shape(fromChild ? SOFT : Color.WHITE, 16));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    fromChild ? dp(290) : -1, -2);
                params.gravity = fromChild ? Gravity.RIGHT : Gravity.LEFT;
                params.bottomMargin = dp(8);
                messages.addView(bubble, params);
                bubble.addView(label(fromChild ? "Вы" : "Родитель", 11, ACCENT, true));
                TextView body = label(item.optString("body", ""), 14, TEXT, false);
                body.setPadding(0, dp(5), 0, dp(5));
                bubble.addView(body);
                bubble.addView(label(item.optString("createdAt", ""), 10, MUTED, false));
            }
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        });
    }
}
