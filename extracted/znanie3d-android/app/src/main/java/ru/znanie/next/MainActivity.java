package ru.znanie.next;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.pm.ConfigurationInfo;
import android.widget.PopupWindow;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(247, 249, 253);
    private static final int PANEL = Color.rgb(255, 255, 255);
    private static final int PANEL2 = Color.rgb(239, 243, 251);
    private static final int TEXT = Color.rgb(39, 53, 78);
    private static final int MUTED = Color.rgb(119, 133, 155);
    private static final int GOLD = Color.rgb(91, 116, 225);
    private static final int CYAN = Color.rgb(47, 159, 159);
    private LinearLayout root;
    private LinearLayout page;
    private String current = "home";
    private final java.util.ArrayDeque<String> navigationHistory = new java.util.ArrayDeque<>();
    private boolean restoringNavigation;
    private SharedPreferences prefs;
    private int points;
    private int completed;
    private int selectedGrade = 1;
    private String student = "Ученик";
    private String role = "student";
    private int taskCount;
    private boolean premiumEnabled;
    private String quizSubject = "Математика";
    private String selectedHomeSubject = "Математика";
    private int nativeCardIndex = 0;
    private String nativeCardOriginScreen = "fgos";
    private String selectedLearningGame = "math";
    private int learningGameStep = 0;
    private boolean parentAllowLearning = true;
    private boolean parentAllowGames = true;
    private boolean parentAllowOlympiads = true;
    private final Handler policyHandler = new Handler(Looper.getMainLooper());
    private boolean policyRefreshActive;
    private boolean policyRequestInFlight;
    private final Runnable policyRefreshTicker = new Runnable() {
        @Override public void run() {
            if (!policyRefreshActive) return;
            refreshParentAccessPolicy();
            policyHandler.postDelayed(this, 30000L);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("znayka_profile", MODE_PRIVATE);
        points = prefs.getInt("points", 0);
        completed = prefs.getInt("completed", 0);
        selectedGrade = Math.max(1, Math.min(11, prefs.getInt("selected_grade", 1)));
        student = prefs.getString("student", "Ученик");
        role = prefs.getString("role", "student");
        if ("parent".equals(role)) { role = "student"; prefs.edit().putString("role", role).apply(); }
        taskCount = prefs.getInt("task_count", 0);
        premiumEnabled = prefs.getBoolean("student_premium", true);
        parentAllowLearning = prefs.getBoolean("parent_allow_learning", true);
        parentAllowGames = prefs.getBoolean("parent_allow_games", true);
        parentAllowOlympiads = prefs.getBoolean("parent_allow_olympiads", true);
        CloudSyncClient.ensureRegistered(this, role);
        Window w = getWindow();
        w.setStatusBarColor(Color.rgb(247, 249, 253));
        w.setNavigationBarColor(Color.rgb(255, 255, 255));
        if (Build.VERSION.SDK_INT >= 23) w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        // Keep first launch unobstructed; the learner can choose this in Settings/Profile.
        if (!prefs.contains(TatarProgramProfile.KEY)) {
            prefs.edit().putString(TatarProgramProfile.KEY, TatarProgramProfile.NATIVE_RUSSIAN).apply();
        }
        String launchRoute = routeFromDeepLink(getIntent());
        render(launchRoute == null ? "home" : launchRoute);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String route = routeFromDeepLink(intent);
        if (route != null) render(route);
    }

    private boolean launchedFromWorld() {
        Uri data = getIntent() == null ? null : getIntent().getData();
        return data != null && "znayka".equals(data.getScheme()) && "open".equals(data.getHost());
    }

    private String routeFromDeepLink(Intent intent) {
        if (intent == null || intent.getData() == null) return null;
        Uri data = intent.getData();
        if (!"znayka".equals(data.getScheme()) || !"open".equals(data.getHost())) return null;
        String path = data.getLastPathSegment();
        if (path == null) return null;
        if (path.startsWith("subject-")) path = path.substring("subject-".length());
        switch (path) {
            case "home": return "world";
            case "school": return "programs";
            case "olympiads": return "olympiads";
            case "games": return "cards";
            case "tickets": return "quiz";
            case "progress": return "progress";
            case "profile": return "profile";
            case "settings": return "profile";
            case "botFarmer": return "botFarmer";
            case "physicsLab": return "physicsLab";
            case "chemistryLab": return "chemistryLab";
            case "homework": return "homework";
            case "notebook": return "notebook";
            case "tutor": return "tutor";
            case "premium": return "premium";
            case "teacherTasks": return "teacherTasks";
            case "familyChat": return "familyChat";
            case "learn": return "learn";
            case "subjects": return "learn";
            case "cards": return "cards";
            case "school": return "programs";
            case "math":
            case "science":
            case "language":
            case "history":
            case "biology":
            case "geography":
            case "informatics":
            case "physics":
            case "literature":
                selectedLearningGame = path;
                return "learn";
            default: return null;
        }
    }

    @Override protected void onResume() {
        super.onResume();
        policyRefreshActive = true;
        // Keep the dashboard grade in sync when returning from the separate curriculum screen.
        selectedGrade = Math.max(1, Math.min(11, prefs.getInt("selected_grade", prefs.getInt("grade", 1))));
        points = prefs.getInt("points", 0);
        completed = prefs.getInt("completed", 0);
        if ("home".equals(current) && page != null) render("home");
        refreshParentAccessPolicy();
        policyHandler.removeCallbacks(policyRefreshTicker);
        policyHandler.postDelayed(policyRefreshTicker, 30000L);
    }

    @Override protected void onPause() {
        policyRefreshActive = false;
        policyHandler.removeCallbacks(policyRefreshTicker);
        super.onPause();
    }

    private void refreshParentAccessPolicy() {
        if (!policyRefreshActive || policyRequestInFlight) return;
        policyRequestInFlight = true;
        CloudSyncClient.loadFamilySettings(this, (data, error) -> {
            policyRequestInFlight = false;
            if (!policyRefreshActive || isFinishing() || error != null || data == null) return;
            JSONObject settings = data.optJSONObject("settings");
            if (settings == null) return;
            parentAllowLearning = settings.optBoolean("allowLearning", true);
            parentAllowGames = settings.optBoolean("allowGames", true);
            parentAllowOlympiads = settings.optBoolean("allowOlympiads", true);
            FamilyUsageMonitor.setDailyLimit(this, settings.optInt("dailyLimitMinutes", 0));
            prefs.edit()
                .putBoolean("parent_allow_learning", parentAllowLearning)
                .putBoolean("parent_allow_games", parentAllowGames)
                .putBoolean("parent_allow_olympiads", parentAllowOlympiads)
                .apply();
            boolean currentBlocked =
                ("olympiads".equals(current) && !parentAllowOlympiads) ||
                (("cards".equals(current) || "botFarmer".equals(current)) && !parentAllowGames) ||
                (("fgos".equals(current) || "programs".equals(current) || "homework".equals(current) || "learn".equals(current)) && !parentAllowLearning);
            if (currentBlocked) render("home");
        });
    }

    private void chooseTatarProgram() {
        String currentValue = prefs.getString(TatarProgramProfile.KEY, TatarProgramProfile.NATIVE_RUSSIAN);
        new AlertDialog.Builder(this)
            .setTitle("Язык изучения татарского")
            .setSingleChoiceItems(TatarProgramProfile.labels(), TatarProgramProfile.indexOf(currentValue), (dialog, which) -> {
                String value = TatarProgramProfile.values()[which];
                prefs.edit().putString(TatarProgramProfile.KEY, value).apply();
                dialog.dismiss();
                Toast.makeText(this, "Выбор сохранён: " + TatarProgramProfile.label(value), Toast.LENGTH_LONG).show();
                render("profile");
            })
            .setNegativeButton("Отмена", null)
            .show();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private GradientDrawable gradient(int a, int b, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a,b});
        d.setCornerRadius(dp(radius)); return d;
    }
    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL); t.setIncludeFontPadding(false);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private void pad(View v, int all) { v.setPadding(dp(all),dp(all),dp(all),dp(all)); }
    private void space(LinearLayout l, int h) {
        View v = new View(this); l.addView(v, new LinearLayout.LayoutParams(1,dp(h)));
    }
    private void render(String screen) {
        // Home always returns to the 3D city, never the legacy flat dashboard.
        if ("world".equals(screen)) {
            Intent world = new Intent(this, World3DActivity.class);
            world.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(world);
            finish();
            return;
        }
        if (("olympiads".equals(screen) && !parentAllowOlympiads) ||
            (("cards".equals(screen) || "botFarmer".equals(screen)) && !parentAllowGames) ||
            (("fgos".equals(screen) || "programs".equals(screen) || "homework".equals(screen) || "learn".equals(screen)) && !parentAllowLearning)) {
            Toast.makeText(this, "Этот раздел временно ограничен родителем.", Toast.LENGTH_LONG).show();
            screen = "home";
        }
        // Launch the curriculum as a separate Activity without replacing the
        // underlying dashboard with an empty screen. Back returns to this exact screen.
        if ("botFarmer".equals(screen)) {
            startActivity(new Intent(this, BotFarmerActivity.class));
            if (launchedFromWorld()) finish();
            return;
        }
        if ("programs".equals(screen) || "fgos".equals(screen)) {
            startActivity(new Intent(this, SchoolProgramActivity.class));
            if (launchedFromWorld()) finish();
            return;
        }
        if ("physicsLab".equals(screen)) {
            startActivity(new Intent(this, PhysicsLabActivity.class));
            if (launchedFromWorld()) finish();
            return;
        }
        if ("familyChat".equals(screen)) {
            startActivity(new Intent(this, FamilyChatActivity.class));
            if (launchedFromWorld()) finish();
            return;
        }
        if (!restoringNavigation && !screen.equals(current)) {
            if ("home".equals(screen)) navigationHistory.clear();
            else navigationHistory.push(current);
        }
        current = screen;
        boolean wideLayout = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                || getResources().getConfiguration().screenWidthDp >= 720;
        LinearLayout shell = row();
        shell.setBackgroundColor(BG);
        if (wideLayout) {
            shell.addView(buildWideNavigationRail(), new LinearLayout.LayoutParams(dp(218), -1));
        }
        root = column(); root.setBackgroundColor(BG);
        root.setPadding(dp(18), dp(12), dp(18), dp(8));
        if (wideLayout) shell.addView(root, new LinearLayout.LayoutParams(0, -1, 1));
        else shell.addView(root, new LinearLayout.LayoutParams(-1, -1));
        setContentView(shell);
        LinearLayout header = row();
        TextView menu = label("☰", 25, GOLD, true);
        menu.setGravity(Gravity.CENTER);
        menu.setBackground(shape(Color.WHITE,14,Color.rgb(232,237,246)));
        if (!wideLayout) {
            header.addView(menu,new LinearLayout.LayoutParams(dp(46),dp(44)));
            menu.setOnClickListener(v -> openSideMenu(menu));
        }
        TextView brand = label("✦  ЗНАЙКА", 19, TEXT, true);
        brand.setPadding(dp(12),0,0,0);
        header.addView(brand, new LinearLayout.LayoutParams(0,dp(48),1));
        TextView net = label((isOnline() ? "● В СЕТИ" : "○ НЕТ СЕТИ"), 10, isOnline()?CYAN:MUTED, true);
        net.setPadding(dp(10),dp(8),dp(10),dp(8)); net.setBackground(shape(PANEL2,18,Color.rgb(232,237,246)));
        header.addView(net);
        root.addView(header);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(false);
        page = column(); page.setPadding(0,dp(10),0,dp(18));
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        if (!wideLayout) root.addView(bottomBar());
        if ("home".equals(screen)) { if ("teacher".equals(role)) teacherHome(); else home(); }
        else if ("learn".equals(screen)) learn();
        else if ("tutor".equals(screen)) tutor();
        else if ("progress".equals(screen)) progress();
        else if ("profile".equals(screen)) profile();
        else if ("quiz".equals(screen)) quiz();
        else if ("chemistryLab".equals(screen)) chemistryLab();
        else if ("teacherTasks".equals(screen)) teacherTasks();
        else if ("teacherClass".equals(screen)) teacherClass();
        else if ("premium".equals(screen)) premium();
        else if ("olympiads".equals(screen)) olympiads();
        else if ("fgos".equals(screen)) fgos();
        else if ("cards".equals(screen)) cards();
        else if ("notebook".equals(screen)) notebook();
        else if ("homework".equals(screen)) homework();
        else if ("learningGame".equals(screen)) learningGame();
        else {
            heading("Раздел пока недоступен", "Не удалось открыть выбранный экран. Вернись на главную — остальные разделы останутся доступны.");
            Button homeButton = action("На главную", GOLD);
            page.addView(homeButton);
            homeButton.setOnClickListener(v -> render("home"));
        }
    }
    private View buildWideNavigationRail() {
        // The landscape/tablet navigation must scroll independently from the page.
        // Without this ScrollView, lower destinations are clipped on short displays.
        ScrollView railScroll = new ScrollView(this);
        railScroll.setFillViewport(true);
        railScroll.setVerticalScrollBarEnabled(false);
        railScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout rail = column();
        rail.setPadding(dp(13), dp(18), dp(13), dp(14));
        rail.setBackground(gradient(Color.WHITE, Color.rgb(239,243,255), 0));
        TextView logo = label("🎓  Знайка", 21, Color.rgb(57,66,177), true);
        logo.setPadding(dp(7), dp(12), dp(7), dp(18));
        rail.addView(logo);
        TextView learner = label(student + "\n" + selectedGrade + " класс", 13, TEXT, true);
        learner.setPadding(dp(11), dp(12), dp(11), dp(12));
        learner.setBackground(shape(Color.rgb(231,235,255), 16, 0));
        rail.addView(learner, new LinearLayout.LayoutParams(-1, -2));
        space(rail, 15);
        String[][] links = {
            {"⌂", "Главная", "home"},
            {"▤", "Школа", "fgos"},
            {"▦", "Предметы", "learn"},
            {"🏆", "Олимпиады", "olympiads"},
            {"🎮", "Игры", "cards"},
            {"▥", "Прогресс", "progress"},
            {"⚙", "Настройки", "profile"}
        };
        for (String[] link : links) {
            LinearLayout item = row();
            item.setPadding(dp(9), dp(13), dp(8), dp(13));
            boolean selected = current.equals(link[2]) || ("home".equals(current) && "home".equals(link[2]));
            if (selected) item.setBackground(gradient(Color.rgb(36,143,246), Color.rgb(48,91,224), 15));
            item.addView(label(link[0], 19, selected ? Color.WHITE : Color.rgb(75,77,190), true),
                    new LinearLayout.LayoutParams(dp(34), -2));
            item.addView(label(link[1], 13, selected ? Color.WHITE : TEXT, true));
            item.setOnClickListener(v -> render(link[2]));
            rail.addView(item, new LinearLayout.LayoutParams(-1, -2));
        }
        space(rail, 18);
        railScroll.addView(rail, new ScrollView.LayoutParams(-1, -2));
        return railScroll;
    }

    private void openSideMenu(View anchor) {
        LinearLayout panel = column();
        panel.setBackground(shape(BG,0,Color.rgb(55,75,116)));
        panel.setPadding(dp(16),dp(18),dp(12),dp(16));
        panel.addView(label("✦  ЗНАЙКА",20,TEXT,true));
        space(panel,4);
        panel.addView(label(student+" • "+roleName(),11,MUTED,false));
        space(panel,16);
        ScrollView scroll = new ScrollView(this);
        LinearLayout entries = column();
        String[][] items = {
            {"⌂","Главная","home",""},
            {"▤","Школьные предметы","fgos","fgos"},
            {"🎮","Обучающие карточки 3D","cards",""},
            {"🤖","Бот-фармер","botFarmer",""},
            {"⚛","Физическая лаборатория","physicsLab",""},
            {"⚗","Химическая лаборатория","chemistryLab",""},
            {"▦","Предметы и тренажёры","learn",""},
            {"🏆","Олимпиады","olympiads","olymps"},
            {"📐","Школьная программа","programs",""},
            {"📝","Домашние задания","homework","tasks"},
            {"📒","Блокнот ошибок","notebook","notes"},
            {"✧","ИИ-помощник","tutor",""},
            {"◔","Мой прогресс","progress",""},
            {"👨‍🏫","Кабинет учителя","teacherTasks",""},
            {"⭐","Знайка Premium","premium",""},
            {"✉","Чат с родителем","familyChat",""},
            {"⚙","Профиль и настройки","profile",""}
        };
        PopupWindow[] holder = new PopupWindow[1];
        for(String[] item:items) {
            if (!parentAllowLearning && ("fgos".equals(item[2]) || "learn".equals(item[2]) || "programs".equals(item[2]) || "homework".equals(item[2]))) continue;
            if (!parentAllowGames && ("cards".equals(item[2]) || "botFarmer".equals(item[2]))) continue;
            if (!parentAllowLearning && ("physicsLab".equals(item[2]) || "chemistryLab".equals(item[2]))) continue;
            if (!parentAllowOlympiads && "olympiads".equals(item[2])) continue;
            if ("parent".equals(item[2]) && !"parent".equals(role) && !"student".equals(role)) continue;
            if ("teacherTasks".equals(item[2]) && !"teacher".equals(role)) continue;
            LinearLayout line=row();
            line.setPadding(dp(9),dp(12),dp(9),dp(12));
            TextView icon=label(item[0],19,GOLD,true);
            line.addView(icon,new LinearLayout.LayoutParams(dp(34),-2));
            line.addView(label(item[1],14,TEXT,true),new LinearLayout.LayoutParams(0,-2,1));
            String badgeText="";
            if("tasks".equals(item[3])) badgeText=String.valueOf(taskCount);
            if("notes".equals(item[3])) badgeText=String.valueOf(readNotes().length());
            if("fgos".equals(item[3])) badgeText=String.valueOf(NativeContent.FGOS.length);
            if("olymps".equals(item[3])) badgeText=String.valueOf(NativeContent.OLYMPIADS.length);
            if(!badgeText.isEmpty()) {
                TextView badge=label(badgeText,11,GOLD,true);
                badge.setGravity(Gravity.CENTER);
                badge.setPadding(dp(9),dp(5),dp(9),dp(5));
                badge.setBackground(shape(PANEL2,14,0));
                line.addView(badge);
            }
            line.setOnClickListener(v->{
                if(holder[0]!=null)holder[0].dismiss();
                if("familyChat".equals(item[2])) {
                    startActivity(new Intent(this, FamilyChatActivity.class));
                } else if("physicsLab".equals(item[2])) {
                    startActivity(new Intent(this, PhysicsLabActivity.class));
                } else {
                    render(item[2]);
                }
            });
            entries.addView(line);
            View divider=new View(this); divider.setBackgroundColor(Color.rgb(37,52,82));
            entries.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        }
        scroll.addView(entries);
        panel.addView(scroll,new LinearLayout.LayoutParams(dp(286),0,1));
        panel.addView(label("Учись • исследуй • достигай",10,MUTED,false));
        PopupWindow popup=new PopupWindow(panel,dp(310),-1,true);
        holder[0]=popup;
        popup.setBackgroundDrawable(shape(BG,0,0));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(18));
        popup.showAtLocation(root,Gravity.LEFT|Gravity.TOP,0,0);
    }
    private String roleName() {
        if("teacher".equals(role)) return "Учитель";
        return "Ученик";
    }
    private JSONArray readNotes() {
        try { return new JSONArray(prefs.getString("error_notes","[]")); }
        catch(Exception e) { return new JSONArray(); }
    }
    private void saveMistake(NativeContent.Question q) {
        JSONArray notes=readNotes();
        String entry=q.subject+": "+q.question+" Ответ: "+q.answer;
        boolean exists=false;
        for(int i=0;i<notes.length();i++) if(entry.equals(notes.optString(i))) { exists=true; break; }
        if(!exists) {
            notes.put(entry);
            prefs.edit().putString("error_notes",notes.toString()).apply();
            try {
                JSONObject payload=new JSONObject()
                    .put("student",student)
                    .put("subject",q.subject)
                    .put("question",q.question)
                    .put("correctAnswer",q.answer)
                    .put("recordedAt",System.currentTimeMillis());
                CloudSyncClient.sendLearningEvent(this,"learning.mistake",payload);
            } catch(Exception ignored) { }
        }
    }
    private void fgos() {
        // School subjects always open the grade-aware curriculum first.
        // Questions are reached only after the learner selects a topic and its lesson.
        startActivity(new Intent(this, SchoolProgramActivity.class));
    }

    private void openLearningGame(String game) {
        if (!parentAllowGames) {
            Toast.makeText(this, "Обучающие игры временно ограничены родителем.", Toast.LENGTH_LONG).show();
            return;
        }
        selectedLearningGame=game;
        learningGameStep=0;
        if ("math".equals(game)) {
            startActivity(new android.content.Intent(this, AlgebraBalanceActivity.class));
        } else if ("language".equals(game) || "science".equals(game) ||
                   "biology".equals(game) || "geography".equals(game) ||
                   "history".equals(game) || "informatics".equals(game) || "physics".equals(game)) {
            Intent intent=new Intent(this, GameWorldActivity.class);
            intent.putExtra("game","physics".equals(game)?"science":game);
            startActivity(intent);
        } else {
            render("learningGame");
        }
    }

    private boolean supportsOpenGles3() {
        try {
            ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ConfigurationInfo info = manager == null ? null : manager.getDeviceConfigurationInfo();
            return info != null && info.reqGlEsVersion >= 0x00030000;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void cards() {
        heading("Обучающие 3D-миры","Выбирай учебные игры и отправляй бота за ресурсами.");
        LinearLayout worldCard = card();
        worldCard.addView(label("БОЛЬШОЙ 3D-МИР", 11, CYAN, true));
        space(worldCard, 6);
        worldCard.addView(label("Центральный город, интерактивные планеты и два режима камеры. Это первый технический прототип.", 13, TEXT, false));
        Button worldOpen = action("Открыть большой 3D-мир  →", GOLD);
        worldCard.addView(worldOpen);
        worldOpen.setOnClickListener(v -> {
            if (!supportsOpenGles3()) {
                Toast.makeText(this, "Для большого 3D-мира требуется поддержка OpenGL ES 3.0. Остальные разделы приложения доступны.", Toast.LENGTH_LONG).show();
                return;
            }
            startActivity(new Intent(this, World3DActivity.class));
        });
        LinearLayout farmer = card();
        farmer.setOrientation(LinearLayout.HORIZONTAL);
        farmer.setGravity(Gravity.CENTER_VERTICAL);
        TextView farmerIcon = label("🤖", 32, GOLD, true);
        farmerIcon.setGravity(Gravity.CENTER);
        farmer.addView(farmerIcon, new LinearLayout.LayoutParams(dp(58), dp(64)));
        LinearLayout farmerInfo = column();
        farmerInfo.addView(label("Бот-фармер", 16, TEXT, true));
        space(farmerInfo, 4);
        farmerInfo.addView(label("Офлайн-добыча монет, XP и значков", 11, MUTED, false));
        farmer.addView(farmerInfo, new LinearLayout.LayoutParams(0, -2, 1));
        Button farmerOpen = action("Открыть  →", GOLD);
        farmer.addView(farmerOpen);
        farmerOpen.setOnClickListener(v -> startActivity(new Intent(this, BotFarmerActivity.class)));
        farmer.setOnClickListener(v -> startActivity(new Intent(this, BotFarmerActivity.class)));
        String[][] items={{"math","⚖","Весы и числа","Уравнения через равновесие"},{"language","🚂","Конструктор слов","Собирай слово из букв и частей"},{"science","⚗","Лаборатория открытий","Меняй состояние вещества"},{"biology","🧬","Древо жизни","Изучай уровни строения"},{"geography","🌍","Карта-пазл","Ищи объекты на карте"},{"history","⌛","Машина времени","Собирай события по порядку"},{"informatics","🤖","Робот-алгоритм","Прокладывай путь командами"}};
        for(String[] item:items) {
            LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
            TextView art=label(item[1],30,GOLD,true); art.setGravity(Gravity.CENTER);
            c.addView(art,new LinearLayout.LayoutParams(dp(58),dp(66)));
            LinearLayout info=column(); info.addView(label(item[2],15,TEXT,true)); space(info,4); info.addView(label(item[3],11,MUTED,false));
            c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            Button go=action("Играть: "+item[2],GOLD); c.addView(go);
            go.setOnClickListener(v->openLearningGame(item[0]));
        }
        LinearLayout note=card(); note.addView(label("КАК РАБОТАЕТ 3D",14,TEXT,true)); space(note,6);
        note.addView(label("В каждом мире работает OpenGL ES 3D-сцена с перспективой, освещением, анимацией и вращением пальцем. Игровые действия: сборка слова, физические опыты, перетаскивание органоидов, поиск на карте, хронология и программирование робота.",12,MUTED,false));
    }

    private void learningGame() {
        String title="Игровая лаборатория";
        String instruction="Нажимай на объекты сцены, чтобы выполнить шаг задания.";
        if("math".equals(selectedLearningGame)){title="Алгебраические весы";instruction="Уравновесь чаши: убирай одинаковые элементы с обеих сторон. Нажми на сцену, чтобы выполнить ход.";}
        else if("language".equals(selectedLearningGame)){title="Конструктор слов";instruction="Собери слово: нажимай на буквы-плитки в правильном порядке.";}
        else if("literature".equals(selectedLearningGame)){title="Книжный квест";instruction="Изучи сцену и выбери действие, опираясь на смысл истории.";}
        else if("science".equals(selectedLearningGame)){title="Лаборатория открытий";instruction="Выбери действие: нагрев, охлаждение или смешивание. Наблюдай за изменением модели.";}
        else if("biology".equals(selectedLearningGame)){title="Древо жизни";instruction="Нажимай на уровни модели, чтобы открыть клетку, ткань и орган.";}
        else if("geography".equals(selectedLearningGame)){title="Карта-пазл";instruction="Найди объект на объёмной карте. После двух ошибок появится подсказка.";}
        else if("history".equals(selectedLearningGame)){title="Машина времени";instruction="Расставляй события от более древнего к более современному.";}
        else if("informatics".equals(selectedLearningGame)){title="Робот-алгоритм";instruction="Добавляй команды и запускай робота по клеткам к цели.";}
        else if("physics".equals(selectedLearningGame)){title="Физическая модель";instruction="Меняй параметры модели и наблюдай, как меняется движение.";}
        heading(title,"Обучающая игра • интерактивная 3D-сцена");
        LinearLayout sceneCard=card();
        Learning3DView scene=new Learning3DView(this,selectedLearningGame);
        sceneCard.addView(scene,new LinearLayout.LayoutParams(-1,dp(250)));
        space(sceneCard,10);
        final String gameInstruction=instruction;
        TextView state=label("Шаг "+(learningGameStep+1)+" • "+instruction,12,CYAN,true);
        sceneCard.addView(state);
        space(sceneCard,10);
        LinearLayout controls=row();
        Button action=action("Выполнить действие",GOLD);
        Button reset=action("Сначала",PANEL2);reset.setTextColor(TEXT);
        controls.addView(action,new LinearLayout.LayoutParams(0,dp(48),1));
        View gap=new View(this);controls.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        controls.addView(reset,new LinearLayout.LayoutParams(0,dp(48),1));
        sceneCard.addView(controls);
        action.setOnClickListener(v->{learningGameStep++;scene.advance();state.setText("Шаг "+(learningGameStep+1)+" • "+gameInstruction);if(learningGameStep>=4){state.setText("Отлично! Модель изучена. Повтори или выбери другой игровой мир.");points+=5;prefs.edit().putInt("points",points).apply();}});
        reset.setOnClickListener(v->{learningGameStep=0;scene.reset();state.setText("Шаг 1 • "+gameInstruction);});
        LinearLayout tip=card();tip.addView(label("ПОДСКАЗКА",13,TEXT,true));space(tip,5);
        tip.addView(label("Это первая интерактивная версия игровых миров. Сложность и содержание пока не привязаны к полной базе тем 1–11 классов; следующий этап — отдельные уровни и проверенные задания для каждого класса.",12,MUTED,false));
        Button back=action("← Все обучающие игры",PANEL2);back.setTextColor(TEXT);page.addView(back);back.setOnClickListener(v->render("learn"));
    }

    /** Animated pseudo-3D learning scene with touch-driven state changes. */
    private static class Learning3DView extends View {
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final String mode; private float phase=0f; private int step=0;
        private android.animation.ValueAnimator animator;
        Learning3DView(Context context,String mode){super(context);this.mode=mode==null?"math":mode;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void advance(){step++;invalidate();}
        void reset(){step=0;invalidate();}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();animator=android.animation.ValueAnimator.ofFloat(0f,6.28318f);animator.setDuration(3200);animator.setRepeatCount(android.animation.ValueAnimator.INFINITE);animator.addUpdateListener(a->{phase=(Float)a.getAnimatedValue();invalidate();});animator.start();}
        @Override protected void onDetachedFromWindow(){if(animator!=null){animator.cancel();animator=null;}super.onDetachedFromWindow();}
        private void sphere(android.graphics.Canvas c,float x,float y,float r,int color){paint.setShader(new android.graphics.RadialGradient(x-r*.35f,y-r*.4f,r,new int[]{Color.WHITE,color,Color.rgb(35,55,90)},new float[]{0f,.65f,1f},android.graphics.Shader.TileMode.CLAMP));c.drawCircle(x,y,r,paint);paint.setShader(null);}
        private void cube(android.graphics.Canvas c,float x,float y,float size,int color){
            float d=size*.34f;paint.setColor(color);android.graphics.Path front=new android.graphics.Path();front.moveTo(x-size/2,y-size/2+d);front.lineTo(x+size/2,y-size/2+d);front.lineTo(x+size/2,y+size/2+d);front.lineTo(x-size/2,y+size/2+d);front.close();c.drawPath(front,paint);
            paint.setColor(Color.rgb(255,255,255));paint.setAlpha(90);android.graphics.Path top=new android.graphics.Path();top.moveTo(x-size/2,y-size/2+d);top.lineTo(x,y-size/2);top.lineTo(x+size/2,y-size/2+d);top.lineTo(x,y);top.close();c.drawPath(top,paint);paint.setAlpha(255);
            paint.setColor(Color.rgb(42,66,110));android.graphics.Path side=new android.graphics.Path();side.moveTo(x+size/2,y-size/2+d);side.lineTo(x,y-size/2);side.lineTo(x,y);side.lineTo(x+size/2,y+size/2+d);side.close();c.drawPath(side,paint);
        }
        @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();paint.setShader(new android.graphics.LinearGradient(0,0,w,h,Color.rgb(224,239,255),Color.rgb(246,233,255),android.graphics.Shader.TileMode.CLAMP));c.drawRoundRect(0,0,w,h,22,22,paint);paint.setShader(null);
            paint.setColor(Color.argb(35,45,65,100));c.drawOval(w*.18f,h*.70f,w*.82f,h*.91f,paint);
            float bob=(float)Math.sin(phase)*5f;String caption="3D • ИССЛЕДУЙ И МЕНЯЙ";
            paint.setColor(Color.rgb(65,91,143));paint.setTextSize(11);paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);c.drawText(caption,14,20,paint);
            if("math".equals(mode)){cube(c,w*.35f,h*.48f+bob,55,Color.rgb(83,139,220));cube(c,w*.68f,h*.48f-bob,55,Color.rgb(143,106,206));paint.setColor(Color.rgb(57,91,145));paint.setStrokeWidth(4);c.drawLine(w*.25f,h*.33f,w*.76f,h*.33f,paint);c.drawCircle(w*.5f,h*.33f,8,paint);}
            else if("language".equals(mode)){String[] a={"М","О","Л","О","К","О"};for(int i=0;i<a.length;i++){float x=w*(.16f+i*.135f);cube(c,x,h*.52f+(float)Math.sin(phase+i)*4,34,Color.rgb(135,112,210));paint.setColor(Color.WHITE);paint.setTextSize(19);c.drawText(a[i],x-7,h*.55f,paint);}}
            else if("science".equals(mode)){sphere(c,w*.5f,h*.5f,43,Color.rgb(80,177,210));for(int i=0;i<8;i++){float a=phase+i*.785f; sphere(c,w*.5f+(float)Math.cos(a)*62,h*.48f+(float)Math.sin(a)*35,6,Color.rgb(75,143,205));}}
            else if("biology".equals(mode)){sphere(c,w*.5f,h*.50f,50,Color.rgb(79,180,133));for(int i=0;i<6;i++){double a=i*Math.PI/3+phase*.15; sphere(c,w*.5f+(float)Math.cos(a)*82,h*.5f+(float)Math.sin(a)*48,13,Color.rgb(131,111,203));}}
            else if("geography".equals(mode)){sphere(c,w*.5f,h*.5f,72,Color.rgb(65,145,205));paint.setColor(Color.rgb(77,170,126));c.drawOval(w*.39f,h*.37f,w*.54f,h*.55f,paint);c.drawOval(w*.53f,h*.48f,w*.65f,h*.65f,paint);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setColor(Color.argb(130,255,255,255));c.drawOval(w*.42f,h*.28f,w*.58f,h*.72f,paint);paint.setStyle(android.graphics.Paint.Style.FILL);}
            else if("history".equals(mode)){for(int i=0;i<4;i++){float x=w*(.18f+i*.21f);cube(c,x,h*.5f+(i%2)*18,38,Color.rgb(180-i*20,125+i*12,95+i*15));}}
            else if("informatics".equals(mode)){for(int i=0;i<4;i++){cube(c,w*(.2f+i*.2f),h*.52f,36,Color.rgb(60,145,170));paint.setColor(Color.WHITE);paint.setTextSize(13);c.drawText(i<step%4?"✓":"→",w*(.2f+i*.2f)-5,h*.54f,paint);}}
            else if("physics".equals(mode)){paint.setColor(Color.rgb(85,130,205));paint.setStrokeWidth(5);android.graphics.Path path=new android.graphics.Path();for(int i=0;i<100;i++){float x=w*.12f+i*w*.76f/99;float y=h*.5f+(float)Math.sin(i*.15+phase)*35;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,paint);sphere(c,w*(.5f+(float)Math.sin(phase)*.25f),h*.5f,12,Color.rgb(230,150,80));}
            else {cube(c,w*.5f,h*.5f+bob,68,Color.rgb(125,115,205));}
            paint.setColor(Color.rgb(80,102,150));paint.setTextSize(12);c.drawText("Касание / действие: "+(step+1),14,h-14,paint);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_UP){advance();performClick();return true;}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }

    private String learningModeForSubject(String subject) {
        String s=subject==null?"":subject.toLowerCase(java.util.Locale.ROOT);
        if(s.contains("математ")||s.contains("алгеб")||s.contains("геометр"))return "math";
        if(s.contains("рус")||s.contains("татар")||s.contains("язык"))return "language";
        if(s.contains("литератур"))return "literature";
        if(s.contains("хими")||s.contains("окружа")||s.contains("естеств"))return "science";
        if(s.contains("биолог")||s.contains("эколог"))return "biology";
        if(s.contains("географ"))return "geography";
        if(s.contains("истор"))return "history";
        if(s.contains("информ"))return "informatics";
        if(s.contains("физ"))return "physics";
        return "science";
    }

    private void runNativeCards(String subject) {
        // Replace the previous screen contents: trainer cards must open as a
        // distinct screen, not be appended after the entire subject catalogue.
        page.removeAllViews();
        java.util.ArrayList<NativeContent.Question> deck=new java.util.ArrayList<>();
        for(NativeContent.Question q:NativeContent.FGOS) if(subject==null || q.subject.equals(subject)) deck.add(q);
        if(deck.isEmpty()) {
            heading("Материалы готовятся", subject + " • для этого предмета пока нет опубликованных карточек в локальной подборке.");
            LinearLayout empty = card();
            empty.addView(label("Материалы готовятся", 17, TEXT, true));
            space(empty, 5);
            empty.addView(label("Здесь пока нет заданий", 16, TEXT, true));
            space(empty, 7);
            empty.addView(label("Ты остаёшься в текущем разделе. Когда проверенные материалы будут добавлены, они появятся здесь.", 12, MUTED, false));
            Button back = action("Вернуться в раздел", PANEL2);
            back.setTextColor(TEXT);
            empty.addView(back);
            back.setOnClickListener(v -> render(nativeCardOriginScreen));
            // card() already attaches the card to page.
            return;
        }
        if(nativeCardIndex>=deck.size()) {
            heading("Тренировка завершена!", subject == null ? "Олимпиадная подборка пройдена." : subject + " • все карточки пройдены.");
            LinearLayout done = card();
            done.addView(label("Отличная работа!", 18, TEXT, true));
            space(done, 7);
            done.addView(label("Баллы и результаты сохранены. Ты можешь повторить тренировку или вернуться туда, откуда начал.", 12, MUTED, false));
            Button retry = action("Повторить тренировку", GOLD);
            done.addView(retry);
            retry.setOnClickListener(v -> { nativeCardIndex = 0; runNativeCards(subject); });
            Button back = action("Вернуться в раздел", PANEL2);
            back.setTextColor(TEXT);
            done.addView(back);
            back.setOnClickListener(v -> render(nativeCardOriginScreen));
            return;
        }
        NativeContent.Question q=deck.get(nativeCardIndex);
        heading("Билет "+(nativeCardIndex+1)+" из "+deck.size(),q.subject+" • "+points+" баллов");
        LinearLayout c=card(); animateTicket(c);
        if ("Химия".equals(q.subject)) {
            Button lab=action("⚗  Провести виртуальный эксперимент",Color.rgb(225,242,255));
            lab.setTextColor(Color.rgb(42,112,166)); c.addView(lab);
            lab.setOnClickListener(v->render("chemistryLab")); space(c,8);
        }
        c.addView(new Learning3DView(this,learningModeForSubject(q.subject)),new LinearLayout.LayoutParams(-1,dp(150)));
        space(c,10);
        c.addView(label("ВОПРОС",10,GOLD,true)); space(c,10);
        c.addView(label(q.question,19,TEXT,true)); space(c,12);
        TextView hint=label("💡 Подсказка: "+q.hint,12,CYAN,false);
        hint.setVisibility(View.GONE); c.addView(hint);
        Button showHint=action("Показать подсказку",PANEL2); showHint.setTextColor(TEXT); c.addView(showHint);
        showHint.setOnClickListener(v->hint.setVisibility(View.VISIBLE));
        space(c,10);
        for(String option:q.options) {
            Button answer=action(option,PANEL2); answer.setTextColor(TEXT); animateTicket(answer);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48)); p.bottomMargin=dp(7); c.addView(answer,p);
            answer.setOnClickListener(v->{
                boolean ok=q.answer.equals(option);
                if(ok) {
                    points+=10; completed++;
                    prefs.edit().putInt("points",points).putInt("completed",completed).apply();
                    CloudSyncClient.sendProgress(this,student,points,completed);
                } else saveMistake(q);
                new AlertDialog.Builder(this).setTitle(ok?"Верно! +10 баллов":"Добавлено в блокнот ошибок")
                    .setMessage(q.explanation+"\n\nПравильный ответ: "+q.answer)
                    .setPositiveButton(nativeCardIndex+1>=deck.size()?"Завершить":"Следующая карточка",(d,w)->{nativeCardIndex++;runNativeCards(subject);})
                    .setNegativeButton("В блокнот",(d,w)->render("notebook")).show();
            });
        }
    }
    private void notebook() {
        JSONArray notes=readNotes();
        heading("Блокнот ошибок","Сложные вопросы сохраняются здесь, чтобы к ним можно было вернуться.");
        LinearLayout add=card();
        EditText note=new EditText(this); note.setTextColor(TEXT); note.setHintTextColor(MUTED);
        note.setHint("Добавить личную заметку…"); note.setMinLines(2); note.setGravity(Gravity.TOP);
        note.setPadding(dp(12),dp(10),dp(12),dp(10)); note.setBackground(shape(BG,14,Color.rgb(67,88,133)));
        add.addView(note); space(add,8);
        Button save=action("Сохранить заметку",GOLD); add.addView(save);
        save.setOnClickListener(v->{String value=note.getText().toString().trim();if(value.isEmpty()){note.setError("Напиши заметку");return;}JSONArray a=readNotes();a.put(value);prefs.edit().putString("error_notes",a.toString()).apply();render("notebook");});
        LinearLayout list=card();
        list.addView(label("ЗАПИСИ • "+notes.length(),15,TEXT,true)); space(list,8);
        if(notes.length()==0) list.addView(label("Пока нет ошибок и заметок. Ошибочные ответы из карточек будут сохраняться автоматически.",12,MUTED,false));
        for(int i=notes.length()-1;i>=0;i--) list.addView(label("• "+notes.optString(i),13,TEXT,false));
        if(notes.length()>0) {space(page,2);Button clear=action("Очистить блокнот",PANEL2);clear.setTextColor(TEXT);page.addView(clear);clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Очистить блокнот?").setMessage("Все локальные записи будут удалены.").setNegativeButton("Отмена",null).setPositiveButton("Очистить",(d,w)->{prefs.edit().putString("error_notes","[]").apply();render("notebook");}).show());}
    }
    private void homework() {
        heading("Домашние задания","Список заданий, сохранённых в кабинете учителя на этом устройстве.");
        if(taskCount==0) {LinearLayout empty=card();empty.addView(label("Пока заданий нет",17,TEXT,true));space(empty,6);empty.addView(label("Учитель может создать задание в кабинете преподавателя. Назначение на другие устройства появится после серверной интеграции класса.",12,MUTED,false));}
        for(int i=taskCount;i>=1;i--) {
            LinearLayout c=card();c.addView(label("ЗАДАНИЕ №"+i,10,GOLD,true));space(c,5);
            c.addView(label(prefs.getString("task_"+i,"Задание"),16,TEXT,true));space(c,5);
            c.addView(label(prefs.getString("task_details_"+i,""),12,MUTED,false));
        }
    }
    private View bottomBar() {
        LinearLayout nav = row(); nav.setGravity(Gravity.CENTER);
        nav.setBackground(shape(PANEL,22,Color.rgb(232,237,246))); nav.setElevation(dp(5)); nav.setPadding(dp(4),dp(8),dp(4),dp(8));
        String[][] items = "teacher".equals(role)
                ? new String[][]{{"⌂","Обзор","home"},{"✎","Задания","teacherTasks"},{"♙","Класс","teacherClass"},{"◉","Профиль","profile"}}
                : new String[][]{{"⌂","Главная","home"},{"▦","Учёба","learn"},{"✧","ИИ","tutor"},{"◔","Прогресс","progress"},{"◉","Профиль","profile"}};
        for (String[] item : items) {
            final String target = item[2];
            LinearLayout cell = column(); cell.setGravity(Gravity.CENTER);
            int c = current.equals(target) ? GOLD : MUTED;
            TextView icon = label(item[0],21,c,true); icon.setGravity(Gravity.CENTER);
            TextView title = label(item[1],9,c,true); title.setGravity(Gravity.CENTER);
            cell.addView(icon); cell.addView(title);
            cell.setPadding(0,dp(3),0,dp(3));
            cell.setOnClickListener(v -> render(target));
            nav.addView(cell,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        return nav;
    }
    private void heading(String title, String sub) {
        page.addView(label(title,24,TEXT,true));
        if (sub != null) { space(page,5); page.addView(label(sub,13,MUTED,false)); }
        space(page,16);
    }
    private LinearLayout card() {
        LinearLayout c = column(); c.setPadding(dp(17),dp(16),dp(17),dp(16));
        c.setBackground(shape(PANEL,22,Color.rgb(231,236,246))); c.setElevation(dp(3));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12);
        page.addView(c,p); return c;
    }
    private Button action(String text, int color) {
        Button b = new Button(this); b.setText(text); b.setTextColor(Color.rgb(19,27,48));
        b.setTextSize(13); b.setAllCaps(false); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setBackground(shape(color,15,0)); b.setPadding(dp(14),dp(8),dp(14),dp(8));
        return b;
    }
    private void addBotFarmerWidget() {
        BotFarmerEconomy.State state = BotFarmerEconomy.state(this, System.currentTimeMillis());
        LinearLayout c = column();
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(gradient(Color.rgb(44, 104, 190), Color.rgb(91, 83, 190), 20));
        c.setElevation(dp(5));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = dp(12);
        page.addView(c, cp);
        c.addView(label("🤖  БОТ-ФАРМЕР", 11, Color.rgb(220, 236, 255), true));
        space(c, 5);
        c.addView(label("Бот накопил: " + state.coins + " монет, " + state.xp + " XP", 15, Color.WHITE, true));
        c.addView(label(state.badges + " значков • капа " + state.capHours + " ч", 11, Color.rgb(229, 237, 255), false));
        space(c, 8);
        LinearLayout actions = row();
        Button collect = action("Забрать", Color.rgb(255, 224, 135));
        Button open = action("Открыть ферму  →", Color.rgb(227, 235, 255));
        collect.setTextColor(Color.rgb(43, 55, 87));
        open.setTextColor(Color.rgb(43, 55, 87));
        actions.addView(collect, new LinearLayout.LayoutParams(0, dp(46), 1));
        View gap = new View(this); actions.addView(gap, new LinearLayout.LayoutParams(dp(8), 1));
        actions.addView(open, new LinearLayout.LayoutParams(0, dp(46), 1));
        c.addView(actions);
        collect.setOnClickListener(v -> {
            BotFarmerEconomy.State earned = BotFarmerEconomy.collect(this, System.currentTimeMillis());
            Toast.makeText(this, earned.coins + " монет • " + earned.xp + " XP • " + earned.badges + " значков", Toast.LENGTH_LONG).show();
            render("home");
        });
        open.setOnClickListener(v -> startActivity(new Intent(this, BotFarmerActivity.class)));
        c.setOnClickListener(v -> startActivity(new Intent(this, BotFarmerActivity.class)));
    }

    /**
     * Immersive 3D home: the rendered world is the primary surface, not a grid of subject tiles.
     * Native controls remain as lightweight floating navigation so existing learning flows work.
     */
    private void home() {
        boolean landscape = getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        FrameLayout world = new FrameLayout(this);
        world.setBackground(gradient(Color.rgb(38, 104, 173), Color.rgb(94, 89, 190), 24));
        // The native dashboard is only the entry point; the real 3D scene is hosted by Godot.

        LinearLayout topHud = column();
        topHud.setPadding(dp(15), dp(12), dp(15), dp(12));
        topHud.setBackground(shape(Color.argb(205, 18, 35, 69), 19, Color.argb(90, 220, 235, 255)));
        LinearLayout topRow = row();
        LinearLayout greeting = column();
        greeting.addView(label("ПРИВЕТ, " + student.toUpperCase(java.util.Locale.ROOT), 11,
                Color.rgb(191, 226, 255), true));
        space(greeting, 3);
        greeting.addView(label("Город знаний ждёт тебя", 20, Color.WHITE, true));
        topRow.addView(greeting, new LinearLayout.LayoutParams(0, -2, 1));
        Button grade = action(selectedGrade + " КЛАСС  ▾", Color.rgb(255, 218, 125));
        grade.setTextSize(11);
        topRow.addView(grade, new LinearLayout.LayoutParams(-2, dp(42)));
        grade.setOnClickListener(v -> chooseGrade());
        topHud.addView(topRow);
        space(topHud, 6);
        topHud.addView(label("★ " + points + " баллов     •     " + completed + " уроков пройдено",
                11, Color.rgb(232, 241, 255), true));
        FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(-1, -2,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        topParams.setMargins(dp(10), dp(10), dp(10), 0);
        world.addView(topHud, topParams);

        LinearLayout bottomHud = column();
        bottomHud.setPadding(dp(12), dp(10), dp(12), dp(10));
        bottomHud.setBackground(shape(Color.argb(215, 18, 35, 69), 22,
                Color.argb(100, 220, 235, 255)));
        TextView instruction = label("ВХОДИ В 3D-МИР  •  ВЫБИРАЙ ЗДАНИЯ И ПЛАНЕТЫ",
                9, Color.rgb(199, 222, 255), true);
        instruction.setGravity(Gravity.CENTER);
        bottomHud.addView(instruction);
        space(bottomHud, 8);
        Button exploreWorld = action("ОТКРЫТЬ ПОЛНЫЙ 3D-ГОРОД  →", Color.rgb(255, 190, 73));
        exploreWorld.setTextColor(Color.rgb(38, 48, 86));
        exploreWorld.setTextSize(13);
        exploreWorld.setAllCaps(false);
        exploreWorld.setOnClickListener(v -> {
            if (!supportsOpenGles3()) {
                Toast.makeText(this, "Для большого 3D-мира нужна поддержка OpenGL ES 3.0.", Toast.LENGTH_LONG).show();
            } else {
                startActivity(new Intent(this, World3DActivity.class));
            }
        });
        bottomHud.addView(exploreWorld, new LinearLayout.LayoutParams(-1, dp(48)));
        FrameLayout.LayoutParams bottomParams = new FrameLayout.LayoutParams(-1, -2,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bottomParams.setMargins(dp(10), 0, dp(10), dp(10));
        world.addView(bottomHud, bottomParams);

        int worldHeight = landscape ? 0 : 0;
        // The parent ScrollView owns vertical scrolling; use a broad world viewport in both orientations.
        worldHeight = landscape ? dp(292) : dp(510);
        page.addView(world, new LinearLayout.LayoutParams(-1, worldHeight));
    }

    private void addWorldPortal(LinearLayout row, String icon, String title, Runnable action) {
        LinearLayout portal = column();
        portal.setGravity(Gravity.CENTER);
        portal.setPadding(dp(4), dp(3), dp(4), dp(3));
        TextView symbol = label(icon, 22, Color.WHITE, true);
        symbol.setGravity(Gravity.CENTER);
        symbol.setBackground(gradient(Color.rgb(52, 141, 232), Color.rgb(103, 91, 220), 30));
        portal.addView(symbol, new LinearLayout.LayoutParams(dp(42), dp(42)));
        space(portal, 4);
        TextView caption = label(title, 9, Color.WHITE, true);
        caption.setGravity(Gravity.CENTER);
        portal.addView(caption);
        portal.setContentDescription(title);
        portal.setClickable(true);
        portal.setFocusable(true);
        portal.setOnClickListener(v -> action.run());
        row.addView(portal, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void homeLegacy() {
        // Home screen redesign based on the user's selected Знайка reference.
        LinearLayout welcome = column();
        welcome.setPadding(dp(18), dp(18), dp(18), dp(18));
        welcome.setBackground(gradient(Color.rgb(45, 145, 245), Color.rgb(113, 92, 224), 26));
        welcome.setElevation(dp(6));
        page.addView(welcome, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout welcomeTop = row();
        TextView wave = label("👋", 38, Color.WHITE, true);
        welcomeTop.addView(wave, new LinearLayout.LayoutParams(dp(54), dp(58)));
        LinearLayout welcomeText = column();
        welcomeText.addView(label("Привет, " + student + "!", 23, Color.WHITE, true));
        space(welcomeText, 4);
        welcomeText.addView(label("Учиться — это интересно!", 13, Color.rgb(235, 244, 255), false));
        welcomeTop.addView(welcomeText, new LinearLayout.LayoutParams(0, -2, 1));
        welcome.addView(welcomeTop);
        space(welcome, 13);

        LinearLayout welcomeStats = row();
        welcomeStats.addView(statBox("★ " + points, "баллов"), new LinearLayout.LayoutParams(0, dp(62), 1));
        View statGap = new View(this);
        welcomeStats.addView(statGap, new LinearLayout.LayoutParams(dp(8), 1));
        welcomeStats.addView(statBox("🏆 " + Math.max(0, completed / 2), "достижений"), new LinearLayout.LayoutParams(0, dp(62), 1));
        welcome.addView(welcomeStats);

        space(page, 12);
        addBotFarmerWidget();

        space(page, 12);
        Button openWorld = action("ОТКРЫТЬ 3D-МИР ЗНАЙКИ  →", Color.rgb(255, 190, 73));
        openWorld.setOnClickListener(v -> {
            if (supportsOpenGles3()) startActivity(new Intent(this, World3DActivity.class));
            else Toast.makeText(this, "Для большого 3D-мира нужна поддержка OpenGL ES 3.0.", Toast.LENGTH_LONG).show();
        });
        page.addView(openWorld, new LinearLayout.LayoutParams(-1, dp(54)));

        space(page, 13);
        renderGradePicker();

        space(page, 2);
        LinearLayout progressCard = card();
        LinearLayout progressHead = row();
        progressHead.addView(label("ТВОЙ ПРОГРЕСС", 13, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        progressHead.addView(label(Math.min(100, completed * 10) + "%", 17, Color.rgb(21, 174, 111), true));
        progressCard.addView(progressHead);
        space(progressCard, 9);
        android.widget.ProgressBar progressBar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(Math.min(100, completed * 10));
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(31, 190, 123)));
        progressBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(231, 238, 247)));
        progressCard.addView(progressBar, new LinearLayout.LayoutParams(-1, dp(9)));
        space(progressCard, 8);
        progressCard.addView(label("Пройдено уроков: " + completed + "   •   Продолжай учиться каждый день", 11, MUTED, false));

        space(page, 5);
        LinearLayout subjectsHeader = row();
        subjectsHeader.addView(label("ТВОИ ПРЕДМЕТЫ", 13, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView allSubjects = label("Все предметы  →", 11, Color.rgb(87, 100, 215), true);
        subjectsHeader.addView(allSubjects);
        allSubjects.setOnClickListener(v -> render("learn"));
        page.addView(subjectsHeader);
        space(page, 9);

        addPremiumSubjectRow("➕", "Математика", "Числа, логика и задачи", "Математика", Color.rgb(34, 133, 244),
                "Аа", "Русский язык", "Грамотность и тексты", "Русский язык", Color.rgb(139, 77, 220));
        addPremiumSubjectRow("❀", "Татарский язык", "Тел һәм сөйләм", "Татарский язык", Color.rgb(25, 177, 112),
                "📖", "Татарская литература", "Әкиятләр һәм шигырьләр", "Татарская литература", Color.rgb(20, 151, 145));
        addPremiumSubjectRow("⚗", "Химия", "Опыты и вещества", "Химия", Color.rgb(241, 139, 39),
                "⚛", "Физика", "Явления и эксперименты", "Физика", Color.rgb(48, 132, 224));
        addPremiumSubjectRow("⌘", "Информатика", "Алгоритмы и роботы", "Информатика", Color.rgb(93, 102, 222),
                "⌛", "История", "События и открытия", "История", Color.rgb(207, 111, 58));

        space(page, 7);
        page.addView(label("БЫСТРЫЙ ДОСТУП", 13, TEXT, true));
        space(page, 8);
        LinearLayout quick = row();
        quick.addView(quickHomeTile("☑", "Тесты", "cards", Color.rgb(24, 178, 139)), new LinearLayout.LayoutParams(0, dp(92), 1));
        View qg1 = new View(this); quick.addView(qg1, new LinearLayout.LayoutParams(dp(8), 1));
        quick.addView(quickHomeTile("🏆", "Билеты", "cards", Color.rgb(240, 161, 35)), new LinearLayout.LayoutParams(0, dp(92), 1));
        View qg2 = new View(this); quick.addView(qg2, new LinearLayout.LayoutParams(dp(8), 1));
        quick.addView(quickHomeTile("🎮", "Игры", "learn", Color.rgb(130, 79, 220)), new LinearLayout.LayoutParams(0, dp(92), 1));
        page.addView(quick);

        space(page, 13);
        LinearLayout favoriteHeader = row();
        favoriteHeader.addView(label("⭐ ИЗБРАННОЕ", 13, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView favoriteAll = label("Все  →", 11, Color.rgb(87, 100, 215), true);
        favoriteHeader.addView(favoriteAll);
        favoriteAll.setOnClickListener(v -> render("learn"));
        page.addView(favoriteHeader);
        space(page, 8);
        // This card is nested in the home content; do not use card(), which auto-attaches to page.
        LinearLayout favorite = column();
        favorite.setPadding(dp(17), dp(16), dp(17), dp(16));
        favorite.setBackground(shape(PANEL, 22, Color.rgb(231,236,246)));
        favorite.setElevation(dp(3));
        favorite.setOrientation(LinearLayout.HORIZONTAL);
        favorite.setGravity(Gravity.CENTER_VERTICAL);
        TextView planet = label("🌍", 34, Color.WHITE, true);
        planet.setGravity(Gravity.CENTER);
        planet.setBackground(gradient(Color.rgb(38, 158, 220), Color.rgb(64, 91, 211), 18));
        favorite.addView(planet, new LinearLayout.LayoutParams(dp(66), dp(66)));
        LinearLayout favoriteText = column();
        favoriteText.setPadding(dp(12), 0, 0, 0);
        favoriteText.addView(label("Путешествие по планете", 14, TEXT, true));
        space(favoriteText, 4);
        favoriteText.addView(label("География • исследуй мир", 10, MUTED, false));
        favorite.addView(favoriteText, new LinearLayout.LayoutParams(0, -2, 1));
        TextView playFavorite = label("▶", 18, Color.WHITE, true);
        playFavorite.setGravity(Gravity.CENTER);
        playFavorite.setBackground(shape(Color.rgb(125, 75, 220), 30, 0));
        favorite.addView(playFavorite, new LinearLayout.LayoutParams(dp(42), dp(42)));
        favorite.setOnClickListener(v -> { selectedHomeSubject = "География"; render("learn"); });
        page.addView(favorite);

        space(page, 12);
        LinearLayout olympiad = column();
        olympiad.setPadding(dp(16), dp(14), dp(16), dp(14));
        olympiad.setBackground(gradient(Color.rgb(27, 119, 213), Color.rgb(87, 80, 194), 22));
        olympiad.setElevation(dp(6));
        olympiad.setOnClickListener(v -> render("olympiads"));
        LinearLayout olympiadTop = row();
        TextView cup = label("🏆", 35, Color.WHITE, true);
        olympiadTop.addView(cup, new LinearLayout.LayoutParams(dp(52), dp(50)));
        LinearLayout olympiadCopy = column();
        olympiadCopy.addView(label("Олимпиада «Эверест»", 16, Color.WHITE, true));
        space(olympiadCopy, 3);
        olympiadCopy.addView(label("Проверь свои знания и собери награды!", 11, Color.rgb(232, 241, 255), false));
        olympiadTop.addView(olympiadCopy, new LinearLayout.LayoutParams(0, -2, 1));
        olympiadTop.addView(label("➜", 23, Color.WHITE, true));
        olympiad.addView(olympiadTop);
        space(olympiad, 9);
        TextView olympiadAction = label("УЧАСТВОВАТЬ  →", 11, Color.rgb(39, 48, 96), true);
        olympiadAction.setGravity(Gravity.CENTER);
        olympiadAction.setPadding(dp(15), dp(9), dp(15), dp(9));
        olympiadAction.setBackground(shape(Color.rgb(255, 202, 66), 18, 0));
        olympiad.addView(olympiadAction, new LinearLayout.LayoutParams(-2, -2));

    }

    private void renderGradePicker() {
        LinearLayout section = column();
        // Build this card inside the grade-picker section; card() auto-attaches
        // views to the global page and would give this view two parents.
        LinearLayout selected = column();
        selected.setPadding(dp(17), dp(16), dp(17), dp(16));
        selected.setBackground(shape(PANEL, 22, Color.rgb(231,236,246)));
        selected.setElevation(dp(3));
        selected.setOrientation(LinearLayout.HORIZONTAL);
        selected.setGravity(Gravity.CENTER_VERTICAL);
        TextView cap = label("🎓", 25, Color.rgb(92,72,205), true);
        selected.addView(cap, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout selectedCopy = column();
        selectedCopy.addView(label("ТВОЙ КЛАСС", 9, MUTED, true));
        space(selectedCopy, 2);
        selectedCopy.addView(label(selectedGrade + " класс", 16, TEXT, true));
        selected.addView(selectedCopy, new LinearLayout.LayoutParams(0, -2, 1));
        selected.addView(label("Выбран  ✓", 11, Color.rgb(36,155,105), true));
        section.addView(selected);
        space(section, 9);

        section.addView(label("НАЧАЛЬНАЯ ШКОЛА", 11, TEXT, true));
        space(section, 7);
        LinearLayout primary = row();
        for (int grade = 1; grade <= 3; grade++) {
            final int value = grade;
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(5), dp(10), dp(5), dp(10));
            int[] colors = {Color.rgb(164,75,225), Color.rgb(40,183,112), Color.rgb(245,157,31)};
            int accent = colors[grade - 1];
            tile.setBackground(gradient(accent, blendWithWhite(accent), 20));
            tile.setElevation(dp(selectedGrade == grade ? 7 : 3));
            TextView number = label(String.valueOf(grade), 34, Color.WHITE, true);
            number.setGravity(Gravity.CENTER);
            tile.addView(number, new LinearLayout.LayoutParams(-1, dp(43)));
            TextView name = label("класс", 12, Color.WHITE, true);
            name.setGravity(Gravity.CENTER);
            tile.addView(name);
            if (selectedGrade == grade) tile.addView(label("✓ выбран", 9, Color.WHITE, true));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1);
            if (grade > 1) lp.leftMargin = dp(8);
            primary.addView(tile, lp);
            tile.setOnClickListener(v -> selectGrade(value));
        }
        section.addView(primary);
        space(section, 12);

        section.addView(label("СРЕДНЯЯ ШКОЛА  •  4–8 КЛАССЫ", 11, TEXT, true));
        space(section, 7);
        LinearLayout middle = row();
        addGradeRangeTiles(middle, 4, 8, true);
        section.addView(middle);
        space(section, 12);

        section.addView(label("СТАРШАЯ ШКОЛА  •  9–11 КЛАССЫ", 11, TEXT, true));
        space(section, 7);
        LinearLayout senior = row();
        addGradeRangeTiles(senior, 9, 11, false);
        section.addView(senior);
        page.addView(section, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addGradeRangeTiles(LinearLayout target, int first, int last, boolean compact) {
        for (int grade = first; grade <= last; grade++) {
            final int value = grade;
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(3), dp(8), dp(3), dp(8));
            boolean active = selectedGrade == grade;
            int accent = compact ? Color.rgb(54,125,218) : Color.rgb(104,83,194);
            tile.setBackground(active
                ? gradient(accent, blendWithWhite(accent), 15)
                : shape(Color.WHITE, 15, Color.rgb(226,232,245)));
            tile.setElevation(dp(active ? 4 : 2));
            TextView number = label(String.valueOf(grade), compact ? 19 : 23,
                active ? Color.WHITE : accent, true);
            number.setGravity(Gravity.CENTER);
            tile.addView(number, new LinearLayout.LayoutParams(-1, dp(29)));
            TextView caption = label("класс", 9, active ? Color.WHITE : MUTED, true);
            caption.setGravity(Gravity.CENTER);
            tile.addView(caption);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(compact ? 59 : 65), 1);
            if (grade > first) lp.leftMargin = dp(5);
            target.addView(tile, lp);
            tile.setOnClickListener(v -> selectGrade(value));
        }
    }

    private void selectGrade(int grade) {
        selectedGrade = Math.max(1, Math.min(11, grade));
        prefs.edit().putInt("selected_grade", selectedGrade).putInt("grade", selectedGrade).apply();
        render("home");
    }

    private void chooseGrade() {
        String[] grades = new String[11];
        for (int i = 0; i < grades.length; i++) grades[i] = (i + 1) + " класс";
        new AlertDialog.Builder(this)
            .setTitle("Выбери свой класс")
            .setSingleChoiceItems(grades, selectedGrade - 1, (dialog, which) -> {
                selectedGrade = which + 1;
                prefs.edit().putInt("selected_grade", selectedGrade).putInt("grade", selectedGrade).apply();
                dialog.dismiss();
                render("home");
            })
            .setNegativeButton("Отмена", null)
            .show();
    }

    private void addPremiumSubjectRow(String icon1, String title1, String desc1, String subject1, int color1,
                                     String icon2, String title2, String desc2, String subject2, int color2) {
        LinearLayout r = row();
        r.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.bottomMargin = dp(10);
        r.addView(premiumSubjectTile(icon1, title1, desc1, subject1, color1),
            new LinearLayout.LayoutParams(0, -1, 1));
        View gap = new View(this);
        r.addView(gap, new LinearLayout.LayoutParams(dp(9), 1));
        r.addView(premiumSubjectTile(icon2, title2, desc2, subject2, color2),
            new LinearLayout.LayoutParams(0, -1, 1));
        page.addView(r, rp);
    }

    private View premiumSubjectTile(String icon, String title, String desc, String subject, int accent) {
        LinearLayout tile = column();
        tile.setPadding(dp(13), dp(13), dp(12), dp(13));
        tile.setBackground(gradient(Color.WHITE, Color.rgb(244, 247, 255), 21));
        tile.setElevation(dp(5));
        TextView art = label(icon, 29, Color.WHITE, true);
        art.setGravity(Gravity.CENTER);
        art.setBackground(gradient(accent, blendWithWhite(accent), 17));
        tile.addView(art, new LinearLayout.LayoutParams(dp(58), dp(58)));
        space(tile, 9);
        tile.addView(label(title, 14, TEXT, true));
        space(tile, 4);
        tile.addView(label(desc, 10, MUTED, false));
        space(tile, 8);
        tile.addView(label("Открыть  →", 10, accent, true));
        tile.setContentDescription(title + ". " + desc + ". Открыть задания по предмету.");
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setOnClickListener(v -> {
            Intent curriculum = new Intent(this, SchoolProgramActivity.class);
            curriculum.putExtra("focus_subject", subject);
            startActivity(curriculum);
        });
        tile.setOnTouchListener((view, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(.96f).scaleY(.96f).translationY(dp(3)).setDuration(90).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).translationY(0).setDuration(150).start();
            }
            return false;
        });
        tile.setElevation(dp(8));
        return tile;
    }

    private int blendWithWhite(int color) {
        int red = (Color.red(color) + 255) / 2;
        int green = (Color.green(color) + 255) / 2;
        int blue = (Color.blue(color) + 255) / 2;
        return Color.rgb(red, green, blue);
    }

    private View quickHomeTile(String icon, String title, String target, int accent) {
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(5), dp(9), dp(5), dp(9));
        tile.setBackground(shape(Color.WHITE, 17, Color.rgb(232, 237, 248)));
        tile.setElevation(dp(3));
        tile.addView(label(icon, 25, accent, true));
        space(tile, 5);
        tile.addView(label(title, 11, TEXT, true));
        tile.setOnClickListener(v -> render(target));
        return tile;
    }

    private View statBox(String value, String caption) {
        LinearLayout stat = column();
        stat.setGravity(Gravity.CENTER);
        stat.setPadding(dp(6), dp(7), dp(6), dp(7));
        stat.setBackground(shape(Color.rgb(255,255,255), 15, Color.rgb(224,232,248)));
        stat.setElevation(dp(2));
        stat.addView(label(value, 19, Color.rgb(31,54,112), true));
        space(stat, 2);
        stat.addView(label(caption, 10, Color.rgb(91,105,145), false));
        return stat;
    }

    private void feature(String icon, String title, String desc, String target) {
        LinearLayout item = card();
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        TextView glyph = label(icon, 27, Color.rgb(91,100,210), true);
        glyph.setGravity(Gravity.CENTER);
        item.addView(glyph, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout words = column();
        words.setPadding(dp(12), 0, 0, 0);
        words.addView(label(title, 16, TEXT, true));
        space(words, 4);
        words.addView(label(desc, 11, MUTED, false));
        item.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        item.addView(label("›", 27, MUTED, true));
        item.setOnClickListener(v -> render(target));
    }

    private void learn() {
        heading("Обучение · игровые миры","Выбирай предмет, открывай 3D-сцену и учись через действие. Материалы будут расширяться по классам.");
        String[][] games = {
            {"math","∑","Математика и логика","Алгебраические весы • математическая RPG"},
            {"language","АБ","Русский и татарский языки","Конструктор слов • ремонт орфограмм"},
            {"literature","📖","Литература","Истории с выбором и поиском подсказок"},
            {"science","⚗","Окружающий мир и химия","Виртуальная лаборатория • открытия"},
            {"biology","🧬","Биология","3D-строение организма • древо жизни"},
            {"geography","🌍","География","Интерактивная карта и поиск объектов"},
            {"history","⌛","История","Машина времени • лента событий"},
            {"informatics","⌘","Информатика","Программирование робота • алгоритмы"},
            {"physics","⚡","Физика","3D-модели явлений и эксперименты"}
        };
        for(String[] g:games) {
            LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
            TextView icon=label(g[1],28,GOLD,true); icon.setGravity(Gravity.CENTER);
            c.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(64)));
            LinearLayout info=column(); info.setPadding(dp(10),0,dp(8),0);
            info.addView(label(g[2],15,TEXT,true)); space(info,4);
            info.addView(label(g[3],11,MUTED,false));
            c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            Button open=action("Играть →",GOLD); c.addView(open);
            open.setOnClickListener(v->openLearningGame(g[0]));
            c.setOnClickListener(v->openLearningGame(g[0]));
        }
        LinearLayout modes=card();
        modes.addView(label("ДВА РЕЖИМА ОБУЧЕНИЯ",14,TEXT,true)); space(modes,7);
        modes.addView(label("Тренировка — без таймера, с подсказками и разбором ошибок. Олимпиада — ограниченное время, перемешанные вопросы и итоговая статистика. Режим олимпиады подключим к билетам отдельным этапом.",12,MUTED,false));
    }
    private void subject(String icon,String name,String desc,String target) {
        LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        TextView i=label(icon,24,GOLD,true); i.setGravity(Gravity.CENTER); c.addView(i,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout info=column(); info.setPadding(dp(12),0,0,0); info.addView(label(name,16,TEXT,true)); space(info,4); info.addView(label(desc,11,MUTED,false));
        c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button b=action("Начать",GOLD); b.setOnClickListener(v->{quizSubject=name;render(target);}); c.addView(b);
        c.setOnClickListener(v->{quizSubject=name;render(target);});
    }


    /**
     * Lightweight native Android visual that gives each subject a moving,
     * subject-specific illustration. It is decorative and never changes answers.
     */
    private static class SubjectAnimationView extends View {
        private final android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final String subject;
        private android.animation.ValueAnimator animator;
        private float phase=0f;
        SubjectAnimationView(Context context,String subject) {
            super(context);
            this.subject=subject==null?"":subject.toLowerCase(java.util.Locale.ROOT);
            setContentDescription("Анимированная иллюстрация: "+subject);
            setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(235,244,255),Color.rgb(246,239,255)}));
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            animator=android.animation.ValueAnimator.ofFloat(0f,(float)(Math.PI*2));
            animator.setDuration(2600); animator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(a->{phase=(Float)a.getAnimatedValue();invalidate();});
            animator.start();
        }
        @Override protected void onDetachedFromWindow() {
            if(animator!=null){animator.cancel();animator=null;}
            super.onDetachedFromWindow();
        }
        private void fill(android.graphics.Canvas c,int color){p.setColor(color);p.setStyle(android.graphics.Paint.Style.FILL);}
        private void text(android.graphics.Canvas c,String value,float x,float y,float size,int color){
            fill(c,color);p.setTextSize(size);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);c.drawText(value,x,y,p);
        }
        @Override protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            float w=getWidth(),h=getHeight(),cx=w*.5f,cy=h*.54f;
            float bob=(float)Math.sin(phase)*5f;
            int blue=Color.rgb(82,139,220),purple=Color.rgb(147,112,210),teal=Color.rgb(59,166,171);
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(2.5f);
            p.setColor(Color.argb(65,90,120,180));
            c.drawRoundRect(2,2,w-2,h-2,18,18,p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            if(subject.contains("математ")) {
                text(c,"МАТЕМАТИКА",16,23,10,blue);
                p.setColor(blue);p.setStrokeWidth(3);p.setStyle(android.graphics.Paint.Style.STROKE);
                c.drawCircle(cx,cy+bob,25,p);c.drawLine(cx-48,cy+22,cx+48,cy-22,p);
                text(c,"＋",cx-9,cy-30+bob,22,purple);text(c,"×",cx+42,cy+25,17,teal);
                for(int i=0;i<5;i++){float x=cx-64+i*32;c.drawCircle(x,cy+35+(float)Math.sin(phase+i)*4,3,paintColor(teal));}
            } else if(subject.contains("рус")||subject.contains("татар")||subject.contains("литератур")||subject.contains("язык")) {
                text(c,subject.contains("татар")?"ТАТАР ТЕЛЕ":"ЯЗЫК И ЛИТЕРАТУРА",16,23,10,purple);
                String[] letters=subject.contains("татар")?new String[]{"Ә","Ү","Җ","Ң"}:new String[]{"А","Б","В","Я"};
                for(int i=0;i<4;i++){float x=cx-54+i*36;float y=cy+10+(float)Math.sin(phase+i*.8f)*8;
                    p.setColor(Color.argb(35,147,112,210));c.drawRoundRect(x-14,y-25,x+14,y+13,8,8,p);
                    text(c,letters[i],x-9,y+5,19,purple);}
            } else if(subject.contains("физ")) {
                text(c,"ФИЗИКА",16,23,10,blue);
                p.setColor(blue);p.setStrokeWidth(3);p.setStyle(android.graphics.Paint.Style.STROKE);
                android.graphics.Path wave=new android.graphics.Path();
                for(int i=0;i<=100;i++){float x=16+i*(w-32)/100f;float y=cy+(float)Math.sin(i*.14+phase)*23;
                    if(i==0)wave.moveTo(x,y);else wave.lineTo(x,y);}
                c.drawPath(wave,p);p.setStyle(android.graphics.Paint.Style.FILL);
                c.drawCircle(cx+(float)Math.cos(phase)*48,cy+(float)Math.sin(phase)*22,7,paintColor(teal));
            } else if(subject.contains("хими")) {
                text(c,"ХИМИЯ • МОЛЕКУЛЫ",16,23,10,teal);
                float[][] pts={{cx-32,cy},{cx,cy-17},{cx+32,cy+3},{cx+8,cy+28}};
                p.setColor(teal);p.setStrokeWidth(4);p.setStyle(android.graphics.Paint.Style.STROKE);
                for(int i=0;i<pts.length-1;i++)c.drawLine(pts[i][0],pts[i][1],pts[i+1][0],pts[i+1][1],p);
                p.setStyle(android.graphics.Paint.Style.FILL);
                for(int i=0;i<pts.length;i++){float r=8+(float)Math.sin(phase+i)*2;c.drawCircle(pts[i][0],pts[i][1],r,paintColor(i%2==0?blue:purple));}
                for(int i=0;i<7;i++){float x=cx+70+(float)Math.sin(phase+i)*7;float y=cy-20+i*7;c.drawCircle(x,y,2.5f,paintColor(teal));}
            } else if(subject.contains("информ")) {
                text(c,"ИНФОРМАТИКА • 0 / 1",16,23,10,blue);
                for(int i=0;i<8;i++){float x=cx-76+i*22;float y=cy+(float)Math.sin(phase+i*.6f)*12;
                    p.setColor(Color.argb(35,82,139,220));c.drawRoundRect(x-8,y-18,x+8,y+18,5,5,p);
                    text(c,(i+(int)(phase*2))%2==0?"1":"0",x-4,y+5,12,blue);}
            } else if(subject.contains("истор")) {
                text(c,"ИСТОРИЯ • ЛЕНТА ВРЕМЕНИ",16,23,10,purple);
                p.setColor(purple);p.setStrokeWidth(3);c.drawLine(cx-75,cy,cx+75,cy,p);
                for(int i=0;i<4;i++){float x=cx-66+i*44;float y=cy+(float)Math.sin(phase+i)*5;
                    c.drawCircle(x,y,7,paintColor(i%2==0?purple:blue));text(c,String.valueOf(i+1),x-3,y-14,10,purple);}
            } else if(subject.contains("географ")||subject.contains("биолог")||subject.contains("эколог")||subject.contains("естеств")) {
                text(c,"МИР ВОКРУГ НАС",16,23,10,teal);
                p.setColor(Color.rgb(118,190,154));c.drawCircle(cx,cy+bob,27,p);
                p.setColor(Color.rgb(85,150,210));c.drawOval(cx-27,cy-10+bob,cx+27,cy+10+bob,p);
                p.setColor(Color.rgb(225,185,104));c.drawCircle(cx+55,cy-18,8,p);
                for(int i=0;i<5;i++)c.drawCircle(cx-70+i*28,cy+36+(float)Math.sin(phase+i)*4,3,paintColor(teal));
            } else if(subject.contains("музык")) {
                text(c,"МУЗЫКА",16,23,10,purple);
                text(c,"♪",cx-45,cy+17+bob,42,purple);text(c,"♫",cx+4,cy+7-bob,34,blue);
                p.setColor(teal);c.drawLine(cx-75,cy+26,cx+75,cy+26,p);
            } else {
                text(c,subject.isEmpty()?"ЗНАЙКА":subject.toUpperCase(java.util.Locale.ROOT),16,23,10,blue);
                p.setColor(blue);c.drawCircle(cx,cy+bob,22,p);
                text(c,"✦",cx-10,cy+9+bob,24,Color.WHITE);
                for(int i=0;i<6;i++)c.drawCircle(cx+(float)Math.cos(phase+i)*55,cy+(float)Math.sin(phase+i)*24,3,paintColor(purple));
            }
        }
        private android.graphics.Paint paintColor(int color){p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(color);return p;}
    }

    private void animateTicket(View view) {
        view.setAlpha(0f); view.setTranslationY(dp(18));
        view.animate().alpha(1f).translationY(0f).setDuration(420)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    private void chemistryLab() {
        heading("Виртуальная химическая лаборатория",
            "Безопасная цифровая модель реакции: наблюдай за процессом и узнавай, что происходит.");
        LinearLayout intro=card();
        intro.setBackground(gradient(Color.rgb(231,244,255),Color.rgb(244,239,255),24));
        intro.addView(label("⚗  ЛАБОРАТОРИЯ ЗНАЙКИ",11,Color.rgb(58,119,174),true));
        space(intro,7);
        intro.addView(label("Реакция с выделением газа",20,TEXT,true));
        space(intro,5);
        intro.addView(label("В модели показана реакция пищевой соды с уксусной кислотой. Пузырьки — это углекислый газ, а эффект вспышки является только анимацией.",12,MUTED,false));

        LinearLayout experiment=card();
        experiment.addView(label("ИНТЕРАКТИВНЫЙ ОПЫТ",10,GOLD,true)); space(experiment,8);
        ReactionView reaction=new ReactionView(this);
        reaction.setBackground(shape(Color.rgb(246,249,255),20,Color.rgb(226,233,246)));
        experiment.addView(reaction,new LinearLayout.LayoutParams(-1,dp(230)));
        space(experiment,10);
        TextView status=label("Готово к запуску • виртуальная модель",12,CYAN,true);
        experiment.addView(status); space(experiment,5);
        TextView stage=label("Реакция идёт: образуются пузырьки CO₂…",12,CYAN,true);
        stage.setVisibility(View.GONE);
        experiment.addView(stage); space(experiment,8);
        Button run=action("Запустить реакцию",GOLD);
        run.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        experiment.addView(run);
        run.setOnClickListener(v->{
            stage.setVisibility(View.VISIBLE);
            status.setText("Реакция началась • наблюдай за образованием газа.");
            run.setEnabled(false); run.setText("Реакция выполняется…");
            reaction.startReaction(()->{
                status.setText("Опыт завершён! Выделился углекислый газ CO₂.");
                run.setEnabled(true); run.setText("↻  Повторить опыт");
            });
        });

        LinearLayout explain=card();
        explain.addView(label("ЧТО ТЫ НАБЛЮДАЕШЬ?",15,TEXT,true)); space(explain,7);
        explain.addView(label("1. Кислота реагирует с гидрокарбонатом натрия.\n\n2. Образуется углекислый газ — поэтому видны пузырьки и пена.\n\n3. Это учебная модель безопасного опыта, а не инструкция для опасных реакций.",13,MUTED,false));
        Button back=action("← Вернуться к школьным предметам",PANEL2);
        back.setTextColor(TEXT); page.addView(back); back.setOnClickListener(v->render("fgos"));
    }

    private static class ReactionView extends View {
        private final android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private float progress=0f;
        private android.animation.ValueAnimator animator;
        ReactionView(Context context){super(context);}
        void startReaction(Runnable done) {
            if(animator!=null) animator.cancel();
            progress=0f;
            animator=android.animation.ValueAnimator.ofFloat(0f,1f);
            animator.setDuration(3000);
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(a->{progress=(Float)a.getAnimatedValue();invalidate();});
            animator.addListener(new android.animation.AnimatorListenerAdapter(){
                @Override public void onAnimationEnd(android.animation.Animator a){if(done!=null)done.run();}
            });
            animator.start();
        }
        @Override protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            float w=getWidth(),h=getHeight(),x=w/2f,base=h*.82f;
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(5);p.setColor(Color.rgb(111,153,190));
            android.graphics.Path glass=new android.graphics.Path();
            glass.moveTo(x-w*.20f,h*.12f);glass.lineTo(x-w*.16f,base);
            glass.quadTo(x,base+h*.04f,x+w*.16f,base);glass.lineTo(x+w*.20f,h*.12f);
            c.drawPath(glass,p);
            p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(Color.rgb(119,202,225));
            c.drawRoundRect(x-w*.155f,h*.48f,x+w*.155f,base-3,12,12,p);
            p.setColor(Color.rgb(76,132,174));p.setTextSize(13);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            c.drawText("NaHCO₃ + CH₃COOH",w*.06f,h*.08f,p);
            if(progress>0f) {
                for(int i=0;i<18;i++) {
                    float seed=i*37.7f;
                    float rise=(progress*210f+seed*2f)%180f;
                    float bx=x+(float)Math.sin(seed+progress*13f)*w*.12f;
                    float by=base-18-rise;
                    p.setColor(Color.argb(190,255,255,255));
                    c.drawCircle(bx,by,3f+(i%4)*1.3f,p);
                }
                if(progress>.72f) {
                    float burst=(progress-.72f)/.28f;
                    p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(3);
                    p.setColor(Color.argb((int)(180*(1f-burst)),255,177,73));
                    c.drawCircle(x,h*.28f,12+burst*45,p);
                    for(int ray=0;ray<12;ray++) {
                        double angle=ray*Math.PI/6;
                        float inner=18f+burst*12f, outer=34f+burst*62f;
                        float x1=x+(float)Math.cos(angle)*inner;
                        float y1=h*.28f+(float)Math.sin(angle)*inner;
                        float x2=x+(float)Math.cos(angle)*outer;
                        float y2=h*.28f+(float)Math.sin(angle)*outer;
                        c.drawLine(x1,y1,x2,y2,p);
                    }
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    for(int dot=0;dot<10;dot++) {
                        double angle=dot*Math.PI/5;
                        float px=x+(float)Math.cos(angle)*(24f+burst*70f);
                        float py=h*.28f+(float)Math.sin(angle)*(24f+burst*70f);
                        p.setColor(Color.argb((int)(210*(1f-burst)),255,194,105));
                        c.drawCircle(px,py,3.5f,p);
                    }
                }
            }
            p.setColor(Color.rgb(99,119,150));p.setTextSize(11);
            c.drawText(progress>=1f?"Модель завершена":"Нажми «Запустить реакцию»",w*.08f,h*.96f,p);
        }
    }

    private void quiz() {
        String question="Сколько будет 7 × 8?";
        String[] options={"54","56","64","48"}; String correct="56";
        if("Русский язык".equals(quizSubject)){question="В каком слове на конце пишется мягкий знак?";options=new String[]{"стол","ночь","дом","сад"};correct="ночь";}
        else if("Информатика".equals(quizSubject)){question="Сколько бит содержит один байт?";options=new String[]{"4","8","16","32"};correct="8";}
        else if("Химия".equals(quizSubject)){question="Какой газ выделяется при реакции пищевой соды с уксусной кислотой?";options=new String[]{"Кислород","Углекислый газ","Водород","Азот"};correct="Углекислый газ";}
        else if("Естествознание".equals(quizSubject)){question="При какой температуре вода замерзает при нормальном давлении?";options=new String[]{"0 °C","10 °C","50 °C","100 °C"};correct="0 °C";}
        else if("Логика и мышление".equals(quizSubject)){question="Продолжи последовательность: 2, 4, 8, 16, ...";options=new String[]{"18","24","32","64"};correct="32";}
        final String correctAnswer=correct;
        heading("Тренировочный раунд",quizSubject+" • за правильный ответ начисляется 10 баллов.");
        LinearLayout c=card(); animateTicket(c);
        TextView motion=label("✦  БИЛЕТ • "+quizSubject.toUpperCase()+"     ● ● ●",11,GOLD,true);
        motion.setPadding(dp(12),dp(10),dp(12),dp(10));
        motion.setBackground(gradient(Color.rgb(235,242,255),Color.rgb(246,239,255),16));
        c.addView(motion);
        motion.animate().alpha(0.55f).setDuration(650).withEndAction(()->motion.animate().alpha(1f).setDuration(650).start()).start();
        space(c,12);
        c.addView(label("ПОДГОТОВКА • "+quizSubject.toUpperCase(),10,GOLD,true));
        if ("Химия".equals(quizSubject)) {
            Button lab=action("⚗  Открыть виртуальный эксперимент",Color.rgb(225,242,255));
            lab.setTextColor(Color.rgb(42,112,166)); c.addView(lab);
            lab.setOnClickListener(v->render("chemistryLab"));
        }
        c.addView(new Learning3DView(this,learningModeForSubject(quizSubject)),new LinearLayout.LayoutParams(-1,dp(150)));
        space(c,12);
        c.addView(label(question,20,TEXT,true)); space(c,14);
        TextView answerFeedback = label("", 13, TEXT, false);
        answerFeedback.setGravity(Gravity.TOP);
        answerFeedback.setPadding(dp(12), dp(10), dp(12), dp(10));
        answerFeedback.setBackground(shape(PANEL2, 14, 0));
        answerFeedback.setVisibility(View.GONE);
        c.addView(answerFeedback);
        java.util.ArrayList<Button> answerButtons = new java.util.ArrayList<>();
        String explanation = "7 × 8 = 56: умножение означает сложение семи восьмёрок.";
        if ("Русский язык".equals(quizSubject)) explanation = "Слово «ночь» пишется с мягким знаком на конце после шипящей у существительного женского рода третьего склонения.";
        else if ("Информатика".equals(quizSubject)) explanation = "Один байт состоит из восьми битов.";
        else if ("Химия".equals(quizSubject)) explanation = "При реакции пищевой соды с уксусной кислотой выделяется углекислый газ CO₂.";
        else if ("Естествознание".equals(quizSubject)) explanation = "При нормальном атмосферном давлении вода замерзает при температуре 0 °C.";
        else if ("Логика и мышление".equals(quizSubject)) explanation = "Каждое следующее число в последовательности в два раза больше предыдущего: 16 × 2 = 32.";
        final String answerExplanation = explanation;
        for(String option:options) {
            Button b=action(option,Color.rgb(41,58,96)); b.setTextColor(TEXT); animateTicket(b);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48)); p.bottomMargin=dp(8); c.addView(b,p);
            answerButtons.add(b);
            b.setOnClickListener(v->{
                for (Button answerButton : answerButtons) answerButton.setEnabled(false);
                boolean isCorrect = correctAnswer.equals(option);
                if(isCorrect) {
                    points+=10;
                    prefs.edit().putInt("points",points).apply();
                    CloudSyncClient.sendProgress(this, student, points, completed);
                    answerFeedback.setText("✓ Верно! +10 баллов.\n\n" + answerExplanation);
                    answerFeedback.setTextColor(Color.rgb(22,134,92));
                } else {
                    answerFeedback.setText("Пока не так.\n\n" + answerExplanation + "\nПравильный ответ: " + correctAnswer);
                    answerFeedback.setTextColor(Color.rgb(179,90,69));
                }
                answerFeedback.setVisibility(View.VISIBLE);
                Button retry = action("Повторить вопрос", GOLD);
                c.addView(retry);
                retry.setOnClickListener(again -> render("quiz"));
            });
        }
        space(page,8); Button back=action("← К предметам",GOLD); back.setOnClickListener(v->render("learn")); page.addView(back);
    }
    private void tutor() {
        heading("Встроенный ИИ-помощник", "Задай учебный вопрос — помощник объяснит тему с учётом твоего класса и предмета.");
        LinearLayout c = card();
        c.addView(label("ЗНАЙКА AI • УЧЕБНЫЙ РЕПЕТИТОР", 10, CYAN, true)); space(c, 9);
        c.addView(label("Объясню шаг за шагом, приведу пример и дам вопрос для самопроверки.", 16, TEXT, true)); space(c, 10);
        EditText q = new EditText(this);
        q.setSingleLine(false); q.setMinLines(3); q.setTextColor(TEXT); q.setHintTextColor(MUTED);
        q.setHint("Например: объясни дроби простыми словами");
        q.setPadding(dp(13), dp(12), dp(13), dp(12)); q.setBackground(shape(BG, 14, Color.rgb(67,88,133)));
        c.addView(q); space(c, 10);
        TextView answer = label("", 14, TEXT, false);
        answer.setGravity(Gravity.TOP); answer.setPadding(dp(12),dp(12),dp(12),dp(12));
        answer.setBackground(shape(PANEL2,14,0)); answer.setVisibility(View.GONE);
        Button speakAnswer = action("🔊  Озвучить ответ", CYAN);
        speakAnswer.setVisibility(View.GONE);
        Button ask = action("Спросить Знайку AI  ✨", GOLD); c.addView(ask);
        ask.setOnClickListener(v -> {
            String question = q.getText().toString().trim();
            if (question.length() < 2) { q.setError("Напиши учебный вопрос"); return; }
            ask.setEnabled(false); ask.setText("Знайка думает…");
            answer.setVisibility(View.VISIBLE); answer.setText("Готовлю объяснение…");
            CloudSyncClient.askTutor(this, question, selectedGrade, quizSubject, "", (data, error) -> {
                ask.setEnabled(true); ask.setText("Спросить Знайку AI  ✨");
                if (error != null || data == null) {
                    String detail = error == null ? "Не удалось получить ответ." : error;
                    if (detail.contains("tutor_ai_not_configured")) {
                        answer.setText("ИИ-модель ещё не активирована на Cloudflare. Проверь Workers AI binding в настройках Worker и повтори запрос.");
                    } else {
                        answer.setText("Не удалось получить ответ: " + detail + "\n\nПроверь интернет и повтори попытку.");
                    }
                    return;
                }
                answer.setText(data.optString("answer", "Помощник не вернул ответ."));
                speakAnswer.setVisibility(View.VISIBLE);
            });
        });
        c.addView(answer);
        c.addView(speakAnswer);
        speakAnswer.setOnClickListener(v -> {
            String spokenAnswer = answer.getText().toString().trim();
            if (spokenAnswer.isEmpty()) return;
            speakAnswer.setEnabled(false);
            speakAnswer.setText("⏳  Готовим голос…");
            String voice = prefs.getString("voice_profile", "lesson_aoede");
            VoicePlayback.speak(this, spokenAnswer, voice, "ru", error -> {
                speakAnswer.setEnabled(true);
                speakAnswer.setText("🔊  Озвучить ответ");
                if (error != null) Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            });
        });
        LinearLayout info = card();
        info.addView(label("КАК РАБОТАЕТ ПОМОЩНИК", 13, TEXT, true)); space(info, 6);
        info.addView(label("Вопрос отправляется по защищённому HTTPS на Cloudflare Worker. Ключ модели не хранится в APK. Для ответа требуется включённая Workers AI модель; без неё приложение честно покажет, что сервис не настроен.", 12, MUTED, false));
    }

    private void progress() {
        heading("Твой прогресс","Результаты сохраняются на этом устройстве.");
        LinearLayout c=card(); c.addView(label("ТВОЯ СТАТИСТИКА",10,GOLD,true)); space(c,14);
        LinearLayout stats=row(); stats.addView(statBox(""+points,"баллов"),new LinearLayout.LayoutParams(0,dp(76),1));
        View gap=new View(this); stats.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        stats.addView(statBox(""+completed,"уроков"),new LinearLayout.LayoutParams(0,dp(76),1)); c.addView(stats);
        LinearLayout ach=card(); ach.addView(label("ДОСТИЖЕНИЯ",17,TEXT,true)); space(ach,8);
        ach.addView(label(completed>0?"🏅  Первый шаг — урок пройден":"🔒  Первый шаг — пройди свой первый урок",13,completed>0?GOLD:MUTED,true));
        space(ach,12); ach.addView(label(points>=50?"🏆  Знаток — 50 баллов набрано":"🔒  Знаток — набери 50 баллов",13,points>=50?GOLD:MUTED,true));
        space(page,4);
        Button reset=action("Сбросить локальный прогресс",Color.rgb(66,78,111)); reset.setTextColor(TEXT); page.addView(reset);
        reset.setOnClickListener(v->{points=0;completed=0;prefs.edit().putInt("points",0).putInt("completed",0).apply();render("progress");});
    }
    private void profile() {
        heading("Настройки и профиль","Здесь меняются класс, профиль и параметры обучения.");
        LinearLayout gradeCard=card();
        gradeCard.addView(label("МОЙ КЛАСС",10,GOLD,true)); space(gradeCard,7);
        gradeCard.addView(label("Сейчас выбран: "+selectedGrade+" класс",16,TEXT,true)); space(gradeCard,9);
        gradeCard.addView(label("Выбор класса должен определять программу, предметы, задания и доступные олимпиады во всех разделах.",12,MUTED,false)); space(gradeCard,10);
        Button changeGrade=action("Изменить класс",CYAN); gradeCard.addView(changeGrade);
        changeGrade.setOnClickListener(v -> chooseGrade());
        // card() already attaches the view to the page; do not add it twice.
        space(page,10);
        LinearLayout roleCard=card();
        roleCard.addView(label("ТИП ПРОФИЛЯ",10,GOLD,true)); space(roleCard,8);
        roleCard.addView(label("Выбери рабочее пространство",13,MUTED,false)); space(roleCard,12);
        LinearLayout roleRow=row();
        Button studentMode=action("🎓  Ученик", "student".equals(role)?GOLD:PANEL2);
        Button teacherMode=action("✎  Учитель", "teacher".equals(role)?GOLD:PANEL2);
        if (!"student".equals(role)) studentMode.setTextColor(TEXT);
        if (!"teacher".equals(role)) teacherMode.setTextColor(TEXT);
        roleRow.addView(studentMode,new LinearLayout.LayoutParams(0,dp(48),1));
        View roleGap=new View(this); roleRow.addView(roleGap,new LinearLayout.LayoutParams(dp(8),1));
        roleRow.addView(teacherMode,new LinearLayout.LayoutParams(0,dp(48),1));
        roleCard.addView(roleRow);
        studentMode.setOnClickListener(v->{role="student";prefs.edit().putString("role",role).apply();render("home");});
        teacherMode.setOnClickListener(v->{role="teacher";prefs.edit().putString("role",role).apply();CloudSyncClient.ensureRegistered(this, role);render("home");});
        space(page,10);
        LinearLayout c=card(); c.addView(label("ИМЯ",10,GOLD,true)); space(c,8);
        EditText name=new EditText(this); name.setSingleLine(true); name.setTextColor(TEXT); name.setHintTextColor(MUTED); name.setHint("Как тебя называть?");
        name.setText(student); name.setPadding(dp(13),dp(12),dp(13),dp(12)); name.setBackground(shape(BG,14,Color.rgb(67,88,133))); c.addView(name);
        space(c,10); Button save=action("Сохранить профиль",GOLD); c.addView(save);
        save.setOnClickListener(v->{String n=name.getText().toString().trim(); if(!n.isEmpty()){student=n;prefs.edit().putString("student",student).apply();Toast.makeText(this,"Профиль сохранён",Toast.LENGTH_SHORT).show();render("profile");}});
        space(page,10);
        addVoiceSettingsCard();
        space(page,10);
        LinearLayout tatarProgram = card();
        tatarProgram.addView(label("ЯЗЫК ИЗУЧЕНИЯ ТАТАРСКОГО",10,GOLD,true));
        space(tatarProgram,7);
        String selectedTatarProgram = prefs.getString(TatarProgramProfile.KEY, TatarProgramProfile.NATIVE_RUSSIAN);
        tatarProgram.addView(label(TatarProgramProfile.label(selectedTatarProgram),14,TEXT,true));
        space(tatarProgram,6);
        tatarProgram.addView(label("Выбери, на каком языке проходить занятия по татарскому. Настройку можно изменить в любой момент.",12,MUTED,false));
        space(tatarProgram,10);
        Button changeTatarProgram = action("Выбрать язык обучения",CYAN);
        tatarProgram.addView(changeTatarProgram);
        changeTatarProgram.setOnClickListener(v -> chooseTatarProgram());
        space(page,10);
        if ("student".equals(role)) {
            LinearLayout pair=card(); pair.addView(label("СВЯЗЬ С РОДИТЕЛЕМ",15,TEXT,true)); space(pair,6);
            pair.addView(label("Создай одноразовый код и введи его в родительском кабинете на другом телефоне.",12,MUTED,false)); space(pair,10);
            Button pairButton=action("Создать код привязки",CYAN); pair.addView(pairButton);
            pairButton.setOnClickListener(v->CloudSyncClient.createPairCode(this,(data,error)->{
                if(error!=null){Toast.makeText(this,error,Toast.LENGTH_LONG).show();return;}
                String code=data.optString("code",""); new android.app.AlertDialog.Builder(this).setTitle("Код для родителя").setMessage(code+"\\nДействует 10 минут. Передай его родителю.").setPositiveButton("Готово",null).show();
            }));
            space(page,10);
        }
        LinearLayout premiumCard=card(); premiumCard.addView(label("ЗНАЙКА PREMIUM ДЛЯ УЧЕНИКА",15,TEXT,true)); space(premiumCard,6);
        premiumCard.addView(label("Персональный план, ежедневные цели, серия занятий и расширенная статистика.",12,MUTED,false)); space(premiumCard,10);
        Button openPremium=action("Открыть Premium  ✦",GOLD); premiumCard.addView(openPremium); openPremium.setOnClickListener(v->render("premium"));
        space(page,10);
        LinearLayout about=card(); about.addView(label("ЗНАЙКА PREMIUM",17,TEXT,true)); space(about,6);
        about.addView(label("Нативное Android-приложение • Режим: "+("teacher".equals(role)?"Учитель":"Ученик")+" • Локальное сохранение • Интернет-поиск",12,MUTED,false));
        space(about,10); about.addView(label("Версия 2.0 • Предварительная сборка",11,CYAN,true));
        // about is already attached by card().
    }

    private void addVoiceSettingsCard() {
        LinearLayout voice = card();
        voice.addView(label("ГОЛОС ЗНАЙКИ", 15, TEXT, true));
        space(voice, 6);
        voice.addView(label("Два отдельных голоса Google Chirp 3 HD: Aoede для обучения и Kore для приключений. Кнопки «Прослушать» проверяют настоящую облачную озвучку.", 12, MUTED, false));
        space(voice, 10);

        LinearLayout lessonRow = row();
        LinearLayout lessonInfo = column();
        lessonInfo.addView(label("📘  Aoede — голос уроков", 14, TEXT, true));
        space(lessonInfo, 3);
        lessonInfo.addView(label("Объяснения, правила, примеры и ответы помощника", 10, MUTED, false));
        lessonRow.addView(lessonInfo, new LinearLayout.LayoutParams(0, -2, 1));
        Button lessonPreview = action("▶ Прослушать", GOLD);
        lessonRow.addView(lessonPreview);
        lessonPreview.setOnClickListener(v -> VoicePlayback.speak(this,
            "Привет! Сегодня мы изучим новую тему. Сначала разберём правило, затем посмотрим примеры и выполним интересные задания.",
            "lesson_aoede", "ru", error -> {
                if (error != null) Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }));
        voice.addView(lessonRow);

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(232, 237, 246));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.topMargin = dp(10);
        dividerParams.bottomMargin = dp(10);
        voice.addView(divider, dividerParams);

        LinearLayout adventureRow = row();
        LinearLayout adventureInfo = column();
        adventureInfo.addView(label("🚀  Kore — голос приключений", 14, TEXT, true));
        space(adventureInfo, 3);
        adventureInfo.addView(label("Игровые миры, открытия, победы и награды", 10, MUTED, false));
        adventureRow.addView(adventureInfo, new LinearLayout.LayoutParams(0, -2, 1));
        Button adventurePreview = action("▶ Прослушать", GOLD);
        adventureRow.addView(adventurePreview);
        adventurePreview.setOnClickListener(v -> VoicePlayback.speak(this,
            "Ура! Мы отправляемся в новое приключение! Впереди загадки, сокровища и удивительные открытия! Вперёд!",
            "adventure_kore", "ru", error -> {
                if (error != null) Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }));
        voice.addView(adventureRow);

        space(voice, 10);
        voice.addView(label("Татарская озвучка", 13, TEXT, true));
        space(voice, 4);
        voice.addView(label("Для татарского языка подключим отдельную озвучку с проверкой носителем языка. Русский голос вместо неё не включаем.", 11, MUTED, false));
        space(voice, 8);
        voice.addView(label("Google service-account хранится только в Cloudflare Worker и не попадает в APK.", 10, MUTED, false));
    }

    private void premium() {
        heading("Знайка Premium ✦","Расширенное пространство ученика — учись в своём темпе.");
        LinearLayout hero=column(); hero.setPadding(dp(20),dp(22),dp(20),dp(20));
        hero.setBackground(gradient(Color.rgb(106,73,153),Color.rgb(39,100,132),24));
        page.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        hero.addView(label("STUDENT • PREMIUM",10,Color.rgb(241,225,255),true)); space(hero,9);
        hero.addView(label("Твой путь к большим знаниям",22,Color.WHITE,true)); space(hero,6);
        hero.addView(label("Планируй занятия, выполняй цели и следи за ростом каждый день.",13,Color.rgb(238,237,255),false));
        LinearLayout stats=card(); stats.addView(label("ТВОИ РЕЗУЛЬТАТЫ",10,GOLD,true)); space(stats,12);
        LinearLayout statRow=row(); statRow.addView(statBox(""+points,"баллов"),new LinearLayout.LayoutParams(0,dp(72),1));
        View gap=new View(this); statRow.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        statRow.addView(statBox(""+completed,"уроков"),new LinearLayout.LayoutParams(0,dp(72),1)); stats.addView(statRow);
        LinearLayout plan=card(); plan.addView(label("ПЕРСОНАЛЬНЫЙ ПЛАН НА ДЕНЬ",16,TEXT,true)); space(plan,8);
        plan.addView(label("①  Пройди один короткий урок",13,MUTED,false)); space(plan,7);
        plan.addView(label("②  Реши 5 задач на повторение",13,MUTED,false)); space(plan,7);
        plan.addView(label("③  Повтори тему, которая далась сложнее",13,MUTED,false)); space(plan,12);
        Button start=action("Начать обучение  →",GOLD); plan.addView(start); start.setOnClickListener(v->render("learn"));
        LinearLayout goals=card(); goals.addView(label("ЕЖЕДНЕВНАЯ ЦЕЛЬ",16,TEXT,true)); space(goals,6);
        goals.addView(label(completed>0?"Отличное начало! Сегодня уже есть выполненный урок.":"Сделай первый шаг — пройди урок и получи 10 баллов.",12,MUTED,false));
        space(goals,10); Button challenge=action("Ежедневный вызов",CYAN); goals.addView(challenge); challenge.setOnClickListener(v->render("quiz"));
        LinearLayout badges=card(); badges.addView(label("ПРЕМИУМ-ДОСТИЖЕНИЯ",16,TEXT,true)); space(badges,8);
        badges.addView(label(completed>=1?"🏅 Первый урок — получено":"🔒 Первый урок — пройди занятие",13,completed>=1?GOLD:MUTED,true)); space(badges,7);
        badges.addView(label(points>=50?"🏆 50 баллов — получено":"🔒 50 баллов — набери 50 баллов",13,points>=50?GOLD:MUTED,true)); space(badges,7);
        badges.addView(label(completed>=5?"🔥 Упорство — 5 уроков пройдено":"🔒 Упорство — пройди 5 уроков",13,completed>=5?GOLD:MUTED,true));
        LinearLayout info=card(); info.addView(label("О СТАТУСЕ PREMIUM",14,TEXT,true)); space(info,6);
        info.addView(label("В этой сборке Premium-функции доступны в демонстрационном режиме. Оплата, подписка и серверная синхронизация пока не подключены.",12,MUTED,false));
    }
    private void olympiads() {
        heading("Олимпиады и конкурсы", "Сначала выбери соревнование. Затем увидишь только его предметы и сможешь перейти к тематической 3D-подготовке.");
        olympiadCard("🏔", "Эверест", "1–11 классы • школьные предметы • тренировочный маршрут",
                new String[]{"Математика","Русский язык","Литература","История","География","Биология","Физика","Химия","Информатика","Татарский язык","Татарская литература","Английский язык"}, 1, 11, true);
        for (String[] item : NativeContent.OLYMPIADS) {
            String name = item[0];
            if (name.toLowerCase(java.util.Locale.ROOT).contains("эверест")) continue;
            String[] subjects = olympiadSubjects(name);
            int min = olympiadMinGrade(name), max = olympiadMaxGrade(name);
            olympiadCard("🏆", name, item[1], subjects, min, max, false);
        }
        LinearLayout note = card();
        note.addView(label("ВАЖНО", 14, TEXT, true)); space(note, 6);
        note.addView(label("Это встроенная тренировочная подготовка. Официальные даты, перечень направлений и условия участия нужно сверять с сайтом организатора. Приложение не заявляет о партнёрстве и не регистрирует участника автоматически.", 12, MUTED, false));
    }

    private void olympiadCard(String icon, String name, String description, String[] subjects, int minGrade, int maxGrade, boolean featured) {
        LinearLayout c = card();
        if (featured) c.setBackground(gradient(Color.rgb(25, 100, 190), Color.rgb(91, 67, 176), 22));
        c.addView(label(icon + "  " + (featured ? "ГЛАВНАЯ ТРЕНИРОВОЧНАЯ ОЛИМПИАДА" : "ОЛИМПИАДА / КОНКУРС"),
                10, featured ? Color.rgb(255, 222, 125) : GOLD, true));
        space(c, 6);
        c.addView(label(name, 19, featured ? Color.WHITE : TEXT, true)); space(c, 4);
        c.addView(label(description, 12, featured ? Color.rgb(235,242,255) : MUTED, false));
        space(c, 8);
        c.addView(label("Доступные предметы: " + subjects.length, 11, featured ? Color.WHITE : CYAN, true));
        Button choose = action("Выбрать предмет  →", featured ? Color.rgb(255,195,55) : GOLD);
        c.addView(choose);
        choose.setOnClickListener(v -> {
            if (selectedGrade < minGrade || selectedGrade > maxGrade) {
                new AlertDialog.Builder(this).setTitle(name)
                    .setMessage("Для выбранного класса " + selectedGrade + " нет направления в указанном диапазоне " + minGrade + "–" + maxGrade + ". Измени класс в настройках.")
                    .setPositiveButton("Понятно", null).show();
                return;
            }
            showOlympiadSubjects(name, subjects);
        });
    }

    private String[] olympiadSubjects(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("всош")) return new String[]{"Математика","Русский язык","Физика","Химия","Информатика","История","География","Биология","Литература","Английский язык"};
        if (n.contains("кфу")) return new String[]{"Математика","Русский язык","Физика","Химия","Биология","История","География","Информатика","Татарский язык","Татарская литература"};
        if (n.contains("иннополис")) return new String[]{"Информатика","Математика","Робототехника"};
        if (n.contains("звезда")) return new String[]{"Физика","Математика","Информатика","Химия","Технология"};
        if (n.contains("эйлера")) return new String[]{"Математика"};
        if (n.contains("максвелла")) return new String[]{"Физика"};
        if (n.contains("будущее химии")) return new String[]{"Химия","Экология"};
        if (n.contains("татарский язык")) return new String[]{"Татарский язык","Татарская литература","История Татарстана"};
        if (n.contains("заинска")) return new String[]{"История родного края","География","Краеведение"};
        if (n.contains("региональные") || n.contains("роц")) return new String[]{"Татарский язык","История Татарстана","География","Биология","Химия"};
        return new String[]{"Математика","Русский язык","История","География"};
    }

    private int olympiadMinGrade(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("эйлера") || n.contains("максвелла")) return 7;
        if (n.contains("будущее химии")) return 8;
        if (n.contains("татарский язык") || n.contains("региональные") || n.contains("роц")) return 4;
        if (n.contains("заинска")) return 1;
        if (n.contains("всош")) return 4;
        if (n.contains("иннополис")) return 7;
        if (n.contains("звезда")) return 6;
        return 5;
    }

    private int olympiadMaxGrade(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("эйлера") || n.contains("максвелла")) return 8;
        if (n.contains("заинска")) return 8;
        return 11;
    }

    private void showOlympiadSubjects(String olympiad, String[] subjects) {
        new AlertDialog.Builder(this).setTitle(olympiad + " • предметы")
            .setItems(subjects, (dialog, which) -> openOlympiadTraining(subjects[which]))
            .setNegativeButton("Назад", null).show();
    }

    private void openOlympiadTraining(String subject) {
        quizSubject = subject;
        if ("Математика".equals(subject) || "Алгебра".equals(subject)) {
            startActivity(new Intent(this, AlgebraBalanceActivity.class));
            return;
        }
        if (subject.contains("Физика")) {
            startActivity(new Intent(this, PhysicsLabActivity.class));
            return;
        }
        String game = "language";
        if (subject.contains("Хим") || subject.contains("Биолог") || subject.contains("Эколог")) game = "science";
        else if (subject.contains("Истор") || subject.contains("Краевед")) game = "history";
        else if (subject.contains("Географ")) game = "geography";
        else if (subject.contains("Информ") || subject.contains("Робот") || subject.contains("Технолог")) game = "informatics";
        Intent world = new Intent(this, GameWorldActivity.class);
        world.putExtra("game", game);
        world.putExtra("lesson_subject", subject);
        world.putExtra("lesson_grade", selectedGrade);
        world.putExtra("training_origin", "olympiad");
        startActivity(world);
    }

    private void programs() {
        startActivity(new Intent(this, SchoolProgramActivity.class));
    }

    private void teacherHome() {
        heading("Кабинет учителя","Планируй занятия, выдавай задания и следи за результатами класса.");
        LinearLayout hero=column(); hero.setPadding(dp(20),dp(22),dp(20),dp(20));
        hero.setBackground(gradient(Color.rgb(33,91,120),Color.rgb(69,58,132),25));
        page.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        hero.addView(label("ЗНАЙКА • TEACHER STUDIO",10,Color.rgb(207,245,255),true)); space(hero,10);
        hero.addView(label("Добро пожаловать, "+student,23,Color.WHITE,true)); space(hero,6);
        hero.addView(label("Ваш класс начинается с хорошего урока.",13,Color.rgb(225,237,255),false)); space(hero,16);
        LinearLayout stats=row();
        stats.addView(statBox(""+taskCount,"заданий"),new LinearLayout.LayoutParams(0,dp(70),1));
        View gap=new View(this); stats.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        stats.addView(statBox("—","учеников"),new LinearLayout.LayoutParams(0,dp(70),1));
        hero.addView(stats);
        space(page,18);
        page.addView(label("ИНСТРУМЕНТЫ ПРЕПОДАВАТЕЛЯ",11,GOLD,true)); space(page,10);
        feature("✎","Конструктор заданий","Создавайте задания и сохраняйте их на устройстве","teacherTasks");
        feature("♙","Мой класс","Код приглашения и управление подключением учеников","teacherClass");
        feature("▤","Материалы урока","Открывайте учебные материалы и поиск по темам","tutor");
        feature("🏆","Олимпиады","Подборка направлений для подготовки учеников","olympiads");
        feature("▤","Школьная программа","Обзор тем по классам и предметам","programs");
        LinearLayout note=card(); note.addView(label("ПРОСТРАНСТВО УЧИТЕЛЯ",15,TEXT,true)); space(note,6);
        note.addView(label("Пока класс хранится локально. Для реального подключения учеников с разных устройств понадобится сервер и учётные записи.",12,MUTED,false));
    }
    private void teacherTasks() {
        heading("Задания класса","Создайте задание и сохраните его в кабинете на этом устройстве.");
        LinearLayout form=card();
        form.addView(label("НОВОЕ ЗАДАНИЕ",10,GOLD,true)); space(form,10);
        EditText title=new EditText(this); title.setSingleLine(true); title.setTextColor(TEXT); title.setHintTextColor(MUTED);
        title.setHint("Название, например: Дроби и проценты"); title.setPadding(dp(13),dp(12),dp(13),dp(12));
        title.setBackground(shape(BG,14,Color.rgb(67,88,133))); form.addView(title);
        space(form,10);
        EditText details=new EditText(this); details.setTextColor(TEXT); details.setHintTextColor(MUTED); details.setMinLines(3);
        details.setGravity(Gravity.TOP); details.setHint("Инструкция для учеников или текст задания");
        details.setPadding(dp(13),dp(12),dp(13),dp(12)); details.setBackground(shape(BG,14,Color.rgb(67,88,133))); form.addView(details);
        space(form,12); Button save=action("Сохранить задание  ✓",GOLD); form.addView(save);
        save.setOnClickListener(v->{
            String t=title.getText().toString().trim(), d=details.getText().toString().trim();
            if(t.isEmpty()){title.setError("Укажи название задания");return;}
            taskCount++; prefs.edit().putInt("task_count",taskCount).putString("task_"+taskCount,t).putString("task_details_"+taskCount,d).apply();
            Toast.makeText(this,"Задание сохранено в кабинете",Toast.LENGTH_SHORT).show(); render("teacherTasks");
        });
        LinearLayout list=card(); list.addView(label("СОХРАНЁННЫЕ ЗАДАНИЯ",15,TEXT,true)); space(list,8);
        if(taskCount==0) list.addView(label("Пока нет заданий. Создайте первое выше.",12,MUTED,false));
        for(int i=taskCount;i>=1;i--){
            String t=prefs.getString("task_"+i,"Задание");
            list.addView(label("•  "+t,14,TEXT,true)); space(list,8);
        }
    }
    private void teacherClass() {
        heading("Мой класс","Подготовьте приглашение для учеников.");
        String code=prefs.getString("class_code","");
        if(code.isEmpty()){
            code="ZN"+(1000+(int)(System.currentTimeMillis()%9000));
            prefs.edit().putString("class_code",code).apply();
        }
        LinearLayout invite=card(); invite.setBackground(gradient(Color.rgb(34,70,113),Color.rgb(48,54,103),22));
        invite.addView(label("КОД ПРИГЛАШЕНИЯ",10,Color.rgb(210,235,255),true)); space(invite,10);
        TextView codeView=label(code,34,Color.WHITE,true); codeView.setGravity(Gravity.CENTER); invite.addView(codeView);
        space(invite,8); invite.addView(label("Поделитесь кодом с учениками. Подключение через разные устройства появится после настройки облачного сервера.",12,Color.rgb(222,231,255),false));
        space(invite,12); Button share=action("Поделиться кодом",GOLD); invite.addView(share);
        final String inviteCode=code;
        share.setOnClickListener(v->{
            Intent send=new Intent(Intent.ACTION_SEND); send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT,"Присоединяйся к моему учебному классу в Знайке. Код класса: "+inviteCode);
            startActivity(Intent.createChooser(send,"Пригласить учеников"));
        });
        LinearLayout roster=card(); roster.addView(label("УЧЕНИКИ",15,TEXT,true)); space(roster,8);
        roster.addView(label("Список появится, когда ученики смогут присоединяться через общий сервер. Сейчас код можно отправлять, но он ещё не синхронизирует устройства.",12,MUTED,false));
    }

    private boolean isOnline() {
        try {
            ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
            if(cm==null)return false;
            if(Build.VERSION.SDK_INT>=23) {
                Network n=cm.getActiveNetwork(); if(n==null)return false;
                NetworkCapabilities c=cm.getNetworkCapabilities(n);
                return c!=null && (c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
            }
            return cm.getActiveNetworkInfo()!=null && cm.getActiveNetworkInfo().isConnected();
        } catch(Exception e){return false;}
    }
    @Override public void onBackPressed() {
        if (!navigationHistory.isEmpty()) {
            String previous = navigationHistory.pop();
            restoringNavigation = true;
            render(previous);
            restoringNavigation = false;
            return;
        }
        if(!"home".equals(current)) { render("home"); return; }
        new AlertDialog.Builder(this)
            .setTitle("Выйти из Знайки?")
            .setMessage("Твои открытия и достижения будут ждать тебя. Точно хочешь закрыть приложение?")
            .setNegativeButton("Остаться", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("Выйти", (dialog, which) -> finish())
            .show();
    }
}
