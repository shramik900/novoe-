package ru.znanie.parent;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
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
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/** Standalone five-tab parent companion app. Existing pairing and event sync stay intact. */
public class ParentActivity extends Activity {
    private static final int BG = Color.rgb(246, 248, 252);
    private static final int TEXT = Color.rgb(35, 49, 72);
    private static final int MUTED = Color.rgb(111, 126, 149);
    private static final int ACCENT = Color.rgb(79, 105, 220);
    private static final int ACCENT_SOFT = Color.rgb(235, 239, 255);
    private static final String STATE_TAB = "parent_selected_tab";

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout navigation;
    private LinearLayout chatHistory;
    private int selectedTab = ParentTabState.HOME;
    private String latestSummary = "Подключите детское приложение, чтобы увидеть учебные события.";

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void gap(LinearLayout parent, int height) {
        View spacer = new View(this);
        parent.addView(spacer, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = column();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(shape(Color.WHITE, 20));
        card.setElevation(dp(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        parent.addView(card, params);
        return card;
    }

    private Button button(String title) {
        Button button = new Button(this);
        button.setText(title);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(Color.WHITE);
        button.setBackground(shape(ACCENT, 14));
        return button;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prepareNotifications();
        if (state != null) {
            selectedTab = ParentTabState.normalize(state.getInt(STATE_TAB, ParentTabState.HOME));
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        CloudSyncClient.setRealtimeListener(this::refreshVisibleData);
        CloudSyncClient.ensureRegistered(this, "parent");
        renderShell();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_TAB, selectedTab);
        super.onSaveInstanceState(outState);
    }

    private void renderShell() {
        root = column();
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout header = column();
        header.setPadding(dp(20), dp(14), dp(20), dp(12));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));
        TextView brand = text("ЗНАЙКА • РОДИТЕЛЯМ", 12, ACCENT, true);
        // Expose the brand consistently to Android accessibility and UI automation.
        brand.setContentDescription("ЗНАЙКА • РОДИТЕЛЯМ");
        brand.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        brand.setFocusable(false);
        brand.setMinHeight(dp(24));
        header.addView(brand);
        gap(header, 5);
        header.addView(text(tabTitle(selectedTab), 25, TEXT, true));
        gap(header, 3);
        header.addView(text("Помогаем ребёнку учиться уверенно", 12, MUTED, false));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        content = column();
        content.setPadding(dp(18), dp(4), dp(18), dp(18));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setGravity(Gravity.CENTER);
        navigation.setPadding(dp(5), dp(8), dp(5), dp(8));
        navigation.setBackgroundColor(Color.WHITE);
        navigation.setElevation(dp(10));
        root.addView(navigation, new LinearLayout.LayoutParams(-1, -2));
        renderNavigation();
        renderTab();
    }

    private String tabTitle(int tab) {
        switch (ParentTabState.normalize(tab)) {
            case ParentTabState.CHILD: return "Ребёнок";
            case ParentTabState.CHAT: return "Чат";
            case ParentTabState.REPORTS: return "Отчёты";
            case ParentTabState.SETTINGS: return "Настройки";
            default: return "Главная";
        }
    }

    private void renderNavigation() {
        navigation.removeAllViews();
        String[] icons = {"⌂", "♙", "✉", "▥", "⚙"};
        String[] labels = {"Главная", "Ребёнок", "Чат", "Отчёты", "Настройки"};
        for (int i = 0; i < ParentTabState.TAB_COUNT; i++) {
            final int tab = i;
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(2), dp(5), dp(2), dp(5));
            item.setBackground(selectedTab == i ? shape(ACCENT_SOFT, 13) : shape(Color.TRANSPARENT, 13));
            TextView icon = text(icons[i], 19, selectedTab == i ? ACCENT : MUTED, true);
            icon.setGravity(Gravity.CENTER);
            TextView label = text(labels[i], 9, selectedTab == i ? ACCENT : MUTED, selectedTab == i);
            label.setGravity(Gravity.CENTER);
            item.addView(icon);
            gap(item, 3);
            item.addView(label);
            item.setContentDescription(labels[i]);
            item.setOnClickListener(v -> selectTab(tab));
            navigation.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }

    private void selectTab(int tab) {
        selectedTab = ParentTabState.normalize(tab);
        renderShell();
    }

    private void renderTab() {
        switch (selectedTab) {
            case ParentTabState.CHILD: renderChild(); break;
            case ParentTabState.CHAT: renderChat(); break;
            case ParentTabState.REPORTS: renderReports(); break;
            case ParentTabState.SETTINGS: renderSettings(); break;
            default: renderHome();
        }
    }

    private void renderHome() {
        LinearLayout hero = card(content);
        hero.setBackground(shape(Color.WHITE, 22));
        hero.addView(text("Ваш семейный учебный центр", 18, TEXT, true));
        gap(hero, 7);
        hero.addView(text("Следите за занятиями, результатами и темами, которые стоит повторить.", 13, MUTED, false));
        gap(hero, 14);
        TextView summary = text(latestSummary, 13, ACCENT, true);
        hero.addView(summary);
        gap(content, 2);

        LinearLayout actions = card(content);
        actions.addView(text("БЫСТРЫЕ ДЕЙСТВИЯ", 11, ACCENT, true));
        gap(actions, 10);
        Button child = button("Подключить или открыть профиль ребёнка");
        actions.addView(child);
        child.setOnClickListener(v -> selectTab(ParentTabState.CHILD));
        gap(actions, 8);
        Button reports = button("Посмотреть учебные отчёты");
        actions.addView(reports);
        reports.setOnClickListener(v -> selectTab(ParentTabState.REPORTS));

        LinearLayout latest = card(content);
        latest.addView(text("ПОСЛЕДНИЕ УЧЕБНЫЕ СОБЫТИЯ", 11, ACCENT, true));
        gap(latest, 8);
        latest.addView(text("Загружаем данные из подключённой синхронизации…", 12, MUTED, false));
        addRefreshButton(content);
        loadEvents(false);
    }

    private void renderChild() {
        LinearLayout profile = card(content);
        profile.addView(text("ПРОФИЛЬ РЕБЁНКА", 11, ACCENT, true));
        gap(profile, 8);
        profile.addView(text("Подключение к детскому приложению «Знайка»", 17, TEXT, true));
        gap(profile, 6);
        profile.addView(text("На телефоне ребёнка откройте «Знайка» → Профиль → «Создать код привязки». Код одноразовый — не передавайте его посторонним.", 13, MUTED, false));
        gap(profile, 12);
        EditText code = new EditText(this);
        code.setSingleLine(true);
        code.setTextColor(TEXT);
        code.setHintTextColor(MUTED);
        code.setHint("Одноразовый код");
        code.setInputType(2 | 4096);
        code.setPadding(dp(12), dp(10), dp(12), dp(10));
        code.setBackground(shape(BG, 12));
        profile.addView(code);
        gap(profile, 10);
        Button join = button("Подключить ребёнка");
        profile.addView(join);
        join.setOnClickListener(v -> {
            String value = code.getText().toString().trim();
            if (value.isEmpty()) {
                code.setError("Введите код с детского телефона");
                return;
            }
            join.setEnabled(false);
            CloudSyncClient.joinPair(this, value, (data, error) -> {
                join.setEnabled(true);
                if (error != null) {
                    Toast.makeText(this, "Не удалось подключить: " + error, Toast.LENGTH_LONG).show();
                    return;
                }
                code.setText("");
                Toast.makeText(this, "Ребёнок подключён", Toast.LENGTH_LONG).show();
                selectTab(ParentTabState.HOME);
            });
        });

        LinearLayout access = card(content);
        access.addView(text("РОДИТЕЛЬСКИЙ КОНТРОЛЬ", 11, ACCENT, true));
        gap(access, 5);
        access.addView(text("Выбирайте, какие разделы будут доступны ребёнку в приложении «Знайка». Изменения синхронизируются с его телефоном.", 12, MUTED, false));
        gap(access, 10);
        Switch learning = new Switch(this);
        learning.setText("Учебные предметы и уроки");
        Switch games = new Switch(this);
        games.setText("Обучающие игры и 3D-миры");
        Switch olympiads = new Switch(this);
        olympiads.setText("Олимпиады");
        access.addView(learning);
        access.addView(games);
        access.addView(olympiads);
        learning.setEnabled(false);
        games.setEnabled(false);
        olympiads.setEnabled(false);
        TextView limitTitle = text("ДНЕВНОЙ ЛИМИТ ВРЕМЕНИ", 11, ACCENT, true);
        gap(access, 14);
        access.addView(limitTitle);
        gap(access, 5);
        LinearLayout limitInputs = new LinearLayout(this);
        limitInputs.setOrientation(LinearLayout.HORIZONTAL);
        EditText limitHoursInput = new EditText(this);
        limitHoursInput.setSingleLine(true);
        limitHoursInput.setInputType(2);
        limitHoursInput.setHint("Часы");
        limitHoursInput.setText("3");
        limitHoursInput.setTextColor(TEXT);
        limitHoursInput.setHintTextColor(MUTED);
        limitHoursInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        limitHoursInput.setBackground(shape(BG, 12));
        limitInputs.addView(limitHoursInput, new LinearLayout.LayoutParams(0, -2, 1));
        TextView hoursSuffix = text(" ч. ", 14, MUTED, true);
        limitInputs.addView(hoursSuffix, new LinearLayout.LayoutParams(-2, dp(48)));
        EditText limitMinutesInput = new EditText(this);
        limitMinutesInput.setSingleLine(true);
        limitMinutesInput.setInputType(2);
        limitMinutesInput.setHint("Минуты");
        limitMinutesInput.setText("30");
        limitMinutesInput.setTextColor(TEXT);
        limitMinutesInput.setHintTextColor(MUTED);
        limitMinutesInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        limitMinutesInput.setBackground(shape(BG, 12));
        limitInputs.addView(limitMinutesInput, new LinearLayout.LayoutParams(0, -2, 1));
        TextView minutesSuffix = text(" мин.", 14, MUTED, true);
        limitInputs.addView(minutesSuffix, new LinearLayout.LayoutParams(-2, dp(48)));
        access.addView(limitInputs);
        gap(access, 5);
        access.addView(text("От 0 до 24 часов. 0 ч. 0 мин. — без ограничения.", 11, MUTED, false));
        gap(access, 8);
        Button saveLimit = button("Сохранить дневной лимит");
        access.addView(saveLimit);
        saveLimit.setEnabled(false);
        TextView status = text("Загружаем настройки семейного доступа…", 12, MUTED, false);
        gap(access, 8);
        access.addView(status);
        CloudSyncClient.loadFamilySettings(this, (data, error) -> {
            if (isFinishing()) return;
            if (error != null) {
                status.setText(error.contains("device_not_paired")
                    ? "Сначала подключите телефон ребёнка. Затем настройки станут доступны."
                    : "Не удалось загрузить настройки: " + error);
                return;
            }
            JSONObject saved = data == null ? null : data.optJSONObject("settings");
            if (saved == null) {
                status.setText("Сервер вернул неполные настройки.");
                return;
            }
            boolean[] values = {
                saved.optBoolean("allowLearning", true),
                saved.optBoolean("allowGames", true),
                saved.optBoolean("allowOlympiads", true)
            };
            int[] dailyLimit = {Math.max(0, Math.min(1440, saved.optInt("dailyLimitMinutes", 0)))};
            limitHoursInput.setText(String.valueOf(dailyLimit[0] / 60));
            limitMinutesInput.setText(String.valueOf(dailyLimit[0] % 60));
            saveLimit.setEnabled(true);
            learning.setChecked(values[0]);
            games.setChecked(values[1]);
            olympiads.setChecked(values[2]);
            learning.setEnabled(true);
            games.setEnabled(true);
            olympiads.setEnabled(true);
            status.setText("Настройки сохранены в семейном профиле.");
            android.widget.CompoundButton.OnCheckedChangeListener[] listenerHolder = new android.widget.CompoundButton.OnCheckedChangeListener[1];
            listenerHolder[0] = (button, checked) -> {
                boolean previous = button == learning ? values[0] : button == games ? values[1] : values[2];
                boolean nextLearning = button == learning ? checked : values[0];
                boolean nextGames = button == games ? checked : values[1];
                boolean nextOlympiads = button == olympiads ? checked : values[2];
                learning.setEnabled(false);
                games.setEnabled(false);
                olympiads.setEnabled(false);
                try {
                    JSONObject update = new JSONObject()
                        .put("allowLearning", nextLearning)
                        .put("allowGames", nextGames)
                        .put("allowOlympiads", nextOlympiads)
                        .put("dailyLimitMinutes", dailyLimit[0]);
                    CloudSyncClient.saveFamilySettings(this, update, (result, saveError) -> {
                        learning.setEnabled(true);
                        games.setEnabled(true);
                        olympiads.setEnabled(true);
                        if (saveError != null) {
                            button.setOnCheckedChangeListener(null);
                            button.setChecked(previous);
                            button.setOnCheckedChangeListener(listenerHolder[0]);
                            status.setText("Не удалось сохранить. Проверьте подключение и повторите.");
                            return;
                        }
                        values[0] = nextLearning;
                        values[1] = nextGames;
                        values[2] = nextOlympiads;
                        status.setText("Изменения сохранены и синхронизированы.");
                    });
                } catch (Exception exception) {
                    learning.setEnabled(true);
                    games.setEnabled(true);
                    olympiads.setEnabled(true);
                    status.setText("Не удалось подготовить настройки.");
                }
            };
            saveLimit.setOnClickListener(v -> {
                String rawHours = limitHoursInput.getText().toString().trim();
                String rawMinutes = limitMinutesInput.getText().toString().trim();
                int hours;
                int minutes;
                try {
                    hours = rawHours.isEmpty() ? 0 : Integer.parseInt(rawHours);
                    minutes = rawMinutes.isEmpty() ? 0 : Integer.parseInt(rawMinutes);
                } catch (NumberFormatException ignored) {
                    limitHoursInput.setError("Введите целое число часов");
                    return;
                }
                if (hours < 0 || hours > 24) {
                    limitHoursInput.setError("Допустимо от 0 до 24 часов");
                    return;
                }
                if (minutes < 0 || minutes > 59) {
                    limitMinutesInput.setError("Минуты должны быть от 0 до 59");
                    return;
                }
                if (hours == 24 && minutes != 0) {
                    limitMinutesInput.setError("При 24 часах минуты должны быть равны 0");
                    return;
                }
                final int selectedLimit = hours * 60 + minutes;
                saveLimit.setEnabled(false);
                learning.setEnabled(false);
                games.setEnabled(false);
                olympiads.setEnabled(false);
                try {
                    JSONObject update = new JSONObject()
                        .put("allowLearning", values[0])
                        .put("allowGames", values[1])
                        .put("allowOlympiads", values[2])
                        .put("dailyLimitMinutes", selectedLimit);
                    CloudSyncClient.saveFamilySettings(this, update, (result, saveError) -> {
                        saveLimit.setEnabled(true);
                        learning.setEnabled(true);
                        games.setEnabled(true);
                        olympiads.setEnabled(true);
                        if (saveError != null) {
                            status.setText("Не удалось сохранить лимит: " + saveError);
                            return;
                        }
                        dailyLimit[0] = selectedLimit;
                        status.setText(selectedLimit == 0
                            ? "Дневной лимит отключён."
                            : "Дневной лимит сохранён: " + hours + " ч. " + minutes + " мин. (" + selectedLimit + " минут в Cloudflare).");
                    });
                } catch (Exception exception) {
                    saveLimit.setEnabled(true);
                    learning.setEnabled(true);
                    games.setEnabled(true);
                    olympiads.setEnabled(true);
                    status.setText("Не удалось подготовить дневной лимит.");
                }
            });
            learning.setOnCheckedChangeListener(listenerHolder[0]);
            games.setOnCheckedChangeListener(listenerHolder[0]);
            olympiads.setOnCheckedChangeListener(listenerHolder[0]);
        });
    }

    private void renderChat() {
        LinearLayout intro = card(content);
        intro.addView(text("СЕМЕЙНЫЙ ЧАТ", 11, ACCENT, true));
        gap(intro, 7);
        intro.addView(text("Сообщения передаются по HTTPS между устройствами, привязанными к одной семейной паре. Не отправляйте пароли и коды привязки.", 13, MUTED, false));

        chatHistory = column();
        content.addView(chatHistory, new LinearLayout.LayoutParams(-1, -2));
        loadChatMessages(chatHistory);

        LinearLayout composer = card(content);
        EditText message = new EditText(this);
        message.setTextColor(TEXT);
        message.setHintTextColor(MUTED);
        message.setHint("Напишите сообщение…");
        message.setMinLines(1);
        message.setMaxLines(4);
        message.setGravity(Gravity.TOP | Gravity.START);
        message.setPadding(dp(12), dp(10), dp(12), dp(10));
        message.setBackground(shape(BG, 12));
        composer.addView(message, new LinearLayout.LayoutParams(-1, -2));
        gap(composer, 9);
        Button send = button("Отправить");
        composer.addView(send);
        send.setOnClickListener(v -> {
            String value = message.getText().toString().trim();
            if (value.isEmpty()) {
                message.setError("Введите сообщение");
                return;
            }
            if (value.length() > 4000) {
                message.setError("Максимум 4000 символов");
                return;
            }
            send.setEnabled(false);
            CloudSyncClient.sendChatMessage(this, value, (data, error) -> {
                send.setEnabled(true);
                if (error != null) {
                    String hint = error.contains("device_not_paired")
                        ? "Сначала подключите детский телефон во вкладке «Ребёнок»."
                        : "Не удалось отправить сообщение: " + error;
                    Toast.makeText(this, hint, Toast.LENGTH_LONG).show();
                    return;
                }
                message.setText("");
                loadChatMessages(chatHistory);
            });
        });
    }

    private void loadChatMessages(LinearLayout target) {
        if (target == null || selectedTab != ParentTabState.CHAT) return;
        CloudSyncClient.loadChatMessages(this, 0, (data, error) -> {
            if (isFinishing() || target != chatHistory || selectedTab != ParentTabState.CHAT) return;
            target.removeAllViews();
            if (error != null) {
                String description = error.contains("device_not_paired")
                    ? "Сначала привяжите детский телефон во вкладке «Ребёнок». После привязки здесь появится переписка."
                    : "Не удалось загрузить сообщения: " + error;
                LinearLayout notice = card(target);
                notice.addView(text(description, 13, MUTED, false));
                return;
            }
            JSONArray messages = data == null ? null : data.optJSONArray("messages");
            if (messages == null || messages.length() == 0) {
                LinearLayout empty = card(target);
                empty.addView(text("Пока сообщений нет. Напишите ребёнку первое сообщение.", 13, MUTED, false));
                return;
            }
            for (int i = 0; i < messages.length(); i++) {
                JSONObject item = messages.optJSONObject(i);
                if (item == null) continue;
                boolean fromParent = "parent".equals(item.optString("senderRole"));
                LinearLayout bubble = card(target);
                bubble.setBackground(shape(fromParent ? ACCENT_SOFT : Color.WHITE, 16));
                bubble.addView(text(fromParent ? "Вы" : "Ребёнок", 11, ACCENT, true));
                gap(bubble, 5);
                bubble.addView(text(item.optString("body", ""), 14, TEXT, false));
                gap(bubble, 5);
                bubble.addView(text(item.optString("createdAt", ""), 10, MUTED, false));
            }
        });
    }

    private void renderReports() {
        LinearLayout report = card(content);
        report.addView(text("УЧЕБНАЯ АКТИВНОСТЬ", 11, ACCENT, true));
        gap(report, 8);
        report.addView(text("История занятий и учебных событий, полученных от детского приложения.", 13, MUTED, false));
        gap(report, 12);
        report.addView(text("Загружаем отчёт…", 12, MUTED, false));
        addRefreshButton(content);
        loadEvents(true);
    }

    private void renderSettings() {
        LinearLayout settings = card(content);
        settings.addView(text("НАСТРОЙКИ СЕМЬИ", 11, ACCENT, true));
        gap(settings, 9);
        settings.addView(text("Безопасность", 16, TEXT, true));
        gap(settings, 5);
        settings.addView(text("Текущая версия сохраняет токены синхронизации в зашифрованном хранилище Android.", 13, MUTED, false));
        gap(settings, 14);
        settings.addView(text("Синхронизация", 16, TEXT, true));
        gap(settings, 5);
        settings.addView(text(CloudSyncClient.configured()
            ? "Адрес Cloudflare Gateway задан. Состояние подключения проверяется при запросе данных."
            : "Cloudflare Gateway ещё не настроен в сборке. Подключение будет доступно после задания адреса сервера.",
            13, MUTED, false));
        gap(settings, 14);
        settings.addView(text("Дополнительные настройки расписания и лимитов занятий будут подключены после готовности серверного API.", 13, MUTED, false));
        gap(settings, 14);
        settings.addView(text("УВЕДОМЛЕНИЯ", 11, ACCENT, true));
        gap(settings, 5);
        settings.addView(text("Разрешение Android запрашивается только после вашего нажатия, а не при открытии приложения.", 13, MUTED, false));
        gap(settings, 8);
        Button notifications = button("Разрешить уведомления");
        settings.addView(notifications);
        notifications.setOnClickListener(v -> requestNotificationPermission());
    }

    private void renderUnavailable(String name, String description) {
        LinearLayout placeholder = card(content);
        placeholder.setBackground(shape(Color.WHITE, 22));
        placeholder.addView(text("✦  " + name, 18, TEXT, true));
        gap(placeholder, 8);
        placeholder.addView(text(description, 13, MUTED, false));
        gap(placeholder, 12);
        placeholder.addView(text("Раздел появится здесь после реализации и проверки серверной части. Никакие тестовые сообщения не выдаются за настоящие.", 12, ACCENT, false));
    }

    private void addRefreshButton(LinearLayout parent) {
        Button refresh = button("Обновить данные");
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        parent.addView(refresh, params);
        refresh.setOnClickListener(v -> loadEvents(selectedTab == ParentTabState.REPORTS));
    }

    private void refreshVisibleData() {
        if (isFinishing() || content == null) return;
        // Always inspect new learning events, even while the parent is on another tab.
        loadEvents(selectedTab == ParentTabState.REPORTS);
        if (selectedTab == ParentTabState.CHAT) {
            loadChatMessages(chatHistory);
        }
    }

    private void loadEvents(boolean fullReport) {
        if (!CloudSyncClient.configured()) {
            latestSummary = "Сервер синхронизации ещё не настроен.";
            renderEventData(fullReport, null, "Сервер ещё не настроен");
            return;
        }
        CloudSyncClient.loadEvents(this, (data, error) -> {
            if (isFinishing()) return;
            if (error != null) {
                renderEventData(fullReport, null, error);
                return;
            }
            JSONArray events = data == null ? null : data.optJSONArray("events");
            int count = events == null ? 0 : events.length();
            notifyNewLearningEvents(events);
            latestSummary = count == 0
                ? "Пока нет учебных событий. Они появятся после занятий ребёнка."
                : "Получено учебных событий: " + count;
            renderEventData(fullReport, events, null);
        });
    }

    private static final String PARENT_NOTIFICATION_CHANNEL = "znayka_learning_updates";
    private static final int PARENT_NOTIFICATION_ID = 4102;

    private void prepareNotifications() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                PARENT_NOTIFICATION_CHANNEL,
                "Учебные события ребёнка",
                NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Новые результаты, занятия и ошибки в Знайке");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 4103);
        } else {
            Toast.makeText(this, "Уведомления уже разрешены.", Toast.LENGTH_SHORT).show();
        }
    }

    private void notifyNewLearningEvents(JSONArray events) {
        if (events == null) return;
        android.content.SharedPreferences state = getSharedPreferences("parent_notification_state", MODE_PRIVATE);
        if (events.length() == 0) {
            if (!state.contains("last_event_id")) state.edit().putLong("last_event_id", 0L).apply();
            return;
        }
        long previous = state.getLong("last_event_id", -1L);
        long newest = previous;
        JSONObject newestEvent = null;
        for (int i = 0; i < events.length(); i++) {
            JSONObject event = events.optJSONObject(i);
            if (event == null) continue;
            long id = event.optLong("id", -1L);
            if (id > newest) {
                newest = id;
                newestEvent = event;
            }
        }
        if (newest < 0L) return;
        state.edit().putLong("last_event_id", newest).apply();
        // The first successful load establishes a baseline; old history is not announced as new.
        if (previous < 0L || newestEvent == null || newest <= previous) return;
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return;

        JSONObject payload = newestEvent.optJSONObject("payload");
        String type = newestEvent.optString("event_type", newestEvent.optString("type", "learning.event"));
        String message;
        if (payload == null) {
            message = "В Знайке появилось новое учебное событие.";
        } else if ("progress.snapshot".equals(type)) {
            message = payload.optString("student", "Ученик") + ": " +
                payload.optInt("points", 0) + " баллов, уроков: " + payload.optInt("lessons", 0);
        } else if ("learning.mistake".equals(type)) {
            message = "Нужно повторить предмет: " + payload.optString("subject", "школьная тема");
        } else {
            message = "Поступило новое учебное событие в Знайке.";
        }

        Intent openApp = new Intent(this, ParentActivity.class);
        PendingIntent pending = PendingIntent.getActivity(
            this, 0, openApp,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0)
        );
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, PARENT_NOTIFICATION_CHANNEL)
            : new Notification.Builder(this);
        Notification notification = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Новый учебный результат")
            .setContentText(message)
            .setStyle(new Notification.BigTextStyle().bigText(message))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build();
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(PARENT_NOTIFICATION_ID, notification);
    }

    private void renderEventData(boolean fullReport, JSONArray events, String error) {
        if (content == null || selectedTab != (fullReport ? ParentTabState.REPORTS : ParentTabState.HOME)) return;
        if (fullReport) {
            if (content.getChildCount() == 0) return;
            LinearLayout card = (LinearLayout) content.getChildAt(0);
            card.removeViews(3, Math.max(0, card.getChildCount() - 3));
            appendEvents(card, events, error, true);
        } else {
            if (content.getChildCount() < 4) return;
            LinearLayout hero = (LinearLayout) content.getChildAt(0);
            if (hero.getChildCount() > 3) {
                hero.removeViews(3, hero.getChildCount() - 3);
            }
            gap(hero, 8);
            hero.addView(text(latestSummary, 13, ACCENT, true));
            LinearLayout latest = (LinearLayout) content.getChildAt(3);
            latest.removeViews(2, Math.max(0, latest.getChildCount() - 2));
            appendEvents(latest, events, error, false);
        }
    }

    private void appendEvents(LinearLayout target, JSONArray events, String error, boolean fullReport) {
        if (error != null) {
            target.addView(text("Не удалось получить данные: " + error, 12, MUTED, false));
            return;
        }
        if (events == null || events.length() == 0) {
            target.addView(text("Пока нет результатов. Они появятся после занятий ребёнка.", 12, MUTED, false));
            return;
        }
        int shown = 0;
        for (int i = events.length() - 1; i >= 0; i--) {
            JSONObject event = events.optJSONObject(i);
            if (event == null) continue;
            JSONObject payload = event.optJSONObject("payload");
            if (payload == null) continue;
            String type = event.optString("event_type", event.optString("type", "learning.event"));
            if ("progress.snapshot".equals(type)) {
                target.addView(text(payload.optString("student", "Ученик") + " • " +
                    payload.optInt("points", 0) + " баллов • " +
                    payload.optInt("lessons", 0) + " уроков", 14, TEXT, true));
            } else if ("learning.mistake".equals(type)) {
                target.addView(text("Ошибка • " + payload.optString("subject", "Предмет"), 13, ACCENT, true));
                target.addView(text(payload.optString("question", "Вопрос"), 12, TEXT, false));
                target.addView(text("Правильный ответ: " + payload.optString("correctAnswer", "—"), 12, MUTED, false));
            } else {
                target.addView(text("Учебное событие: " + type, 12, MUTED, false));
            }
            gap(target, 8);
            shown++;
            if (!fullReport && shown >= 3) break;
        }
    }

    @Override public void onBackPressed() {
        int next = ParentTabState.nextBackTab(selectedTab);
        if (next >= 0) {
            selectTab(next);
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle("Закрыть родительское приложение?")
            .setNegativeButton("Остаться", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("Выйти", (dialog, which) -> finish())
            .show();
    }
}
