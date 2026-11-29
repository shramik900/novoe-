package ru.znanie.parent;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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

public class ParentActivity extends Activity {
    private static final int BG = Color.rgb(246, 248, 252);
    private static final int TEXT = Color.rgb(35, 49, 72);
    private static final int MUTED = Color.rgb(111, 126, 149);
    private static final int ACCENT = Color.rgb(91, 116, 225);
    private LinearLayout root;
    private LinearLayout report;
    private EditText code;

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void gap(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private LinearLayout card() {
        LinearLayout c = column();
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(shape(Color.WHITE, 20));
        c.setElevation(dp(2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(12);
        root.addView(c, p);
        return c;
    }

    private Button button(String title) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(Color.WHITE);
        b.setBackground(shape(ACCENT, 14));
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        CloudSyncClient.setRealtimeListener(this::loadReport);
        CloudSyncClient.ensureRegistered(this, "parent");
        render();
    }

    private void render() {
        root = column();
        root.setBackgroundColor(BG);
        root.setPadding(dp(18), dp(18), dp(18), dp(12));
        setContentView(root);

        TextView brand = text("✦  ЗНАЙКА • РОДИТЕЛЯМ", 13, ACCENT, true);
        root.addView(brand);
        gap(root, 12);
        root.addView(text("Спокойствие за учёбу ребёнка", 25, TEXT, true));
        gap(root, 6);
        root.addView(text("Подключите детское приложение и смотрите учебные результаты в одном месте.", 13, MUTED, false));
        gap(root, 18);

        LinearLayout link = card();
        link.addView(text("ПОДКЛЮЧЕНИЕ РЕБЁНКА", 11, ACCENT, true));
        gap(link, 8);
        link.addView(text("На телефоне ребёнка откройте «Знайка» → Профиль → «Создать код привязки».", 13, MUTED, false));
        gap(link, 12);
        code = new EditText(this);
        code.setSingleLine(true);
        code.setTextColor(TEXT);
        code.setHintTextColor(MUTED);
        code.setHint("Одноразовый код");
        code.setInputType(2 | 4096);
        code.setPadding(dp(12), dp(10), dp(12), dp(10));
        code.setBackground(shape(BG, 12));
        link.addView(code);
        gap(link, 10);
        Button join = button("Подключить ребёнка");
        link.addView(join);
        join.setOnClickListener(v -> {
            String value = code.getText().toString().trim();
            if (value.isEmpty()) { code.setError("Введите код с детского телефона"); return; }
            CloudSyncClient.joinPair(this, value, (data, error) -> {
                if (error != null) {
                    Toast.makeText(this, "Не удалось подключить: " + error, Toast.LENGTH_LONG).show();
                    return;
                }
                code.setText("");
                Toast.makeText(this, "Ребёнок подключён", Toast.LENGTH_LONG).show();
                loadReport();
            });
        });

        LinearLayout reportCard = card();
        reportCard.addView(text("УЧЕБНЫЕ РЕЗУЛЬТАТЫ", 15, TEXT, true));
        gap(reportCard, 8);
        report = reportCard;
        Button refresh = button("Обновить результаты");
        root.addView(refresh);
        refresh.setOnClickListener(v -> loadReport());
        gap(root, 8);
        root.addView(text("Данные доступны после одноразовой привязки. Не передавайте код подключения посторонним.", 11, MUTED, false));
        loadReport();
    }

    private void loadReport() {
        if (report == null) return;
        runOnUiThread(() -> {
            report.removeViews(1, Math.max(0, report.getChildCount() - 1));
            report.addView(text("Загружаем данные…", 12, MUTED, false));
        });
        CloudSyncClient.loadEvents(this, (data, error) -> {
            if (report == null) return;
            report.removeViews(1, Math.max(0, report.getChildCount() - 1));
            if (error != null) {
                report.addView(text("Пока нет данных или подключения: " + error, 12, MUTED, false));
                return;
            }
            JSONArray events = data.optJSONArray("events");
            if (events == null || events.length() == 0) {
                report.addView(text("Пока нет результатов. Они появятся после занятий ребёнка.", 12, MUTED, false));
                return;
            }
            for (int i = events.length() - 1; i >= 0; i--) {
                JSONObject event = events.optJSONObject(i);
                if (event == null) continue;
                JSONObject payload = event.optJSONObject("payload");
                if (payload == null) continue;
                String type = event.optString("event_type", event.optString("type", "progress.snapshot"));
                if ("progress.snapshot".equals(type)) {
                    report.addView(text(payload.optString("student", "Ученик") + " • " +
                        payload.optInt("points", 0) + " баллов • " +
                        payload.optInt("lessons", 0) + " уроков", 14, TEXT, true));
                } else if ("learning.mistake".equals(type)) {
                    report.addView(text("Ошибка • " + payload.optString("subject", "Предмет"), 13, ACCENT, true));
                    report.addView(text(payload.optString("question", "Вопрос"), 12, TEXT, false));
                    report.addView(text("Правильный ответ: " + payload.optString("correctAnswer", "—"), 12, MUTED, false));
                } else {
                    report.addView(text("Учебное событие: " + type, 12, MUTED, false));
                }
                gap(report, 8);
            }
        });
    }

    @Override public void onBackPressed() {
        new AlertDialog.Builder(this)
            .setTitle("Закрыть родительское приложение?")
            .setNegativeButton("Остаться", (d, w) -> d.dismiss())
            .setPositiveButton("Выйти", (d, w) -> finish())
            .show();
    }
}
