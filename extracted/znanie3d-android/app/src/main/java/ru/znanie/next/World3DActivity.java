package ru.znanie.next;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import org.godotengine.godot.GodotActivity;

/**
 * Primary launcher for Znayka. The Godot scene remains the home screen.
 * Native controls provide accessible world navigation and open existing sections.
 */
public final class World3DActivity extends GodotActivity {
    private FrameLayout navigationOverlay;
    private PopupWindow menuPopup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installWorldNavigation();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (menuPopup != null && menuPopup.isShowing()) {
                    menuPopup.dismiss();
                    return;
                }
                finish();
            }
        });
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        installWorldNavigation();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable panel(int color, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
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
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        view.setContentDescription(value);
        return view;
    }

    private void installWorldNavigation() {
        FrameLayout content = findViewById(android.R.id.content);
        if (content == null) return;
        if (navigationOverlay != null) content.removeView(navigationOverlay);
        navigationOverlay = new FrameLayout(this);
        navigationOverlay.setClipChildren(false);
        navigationOverlay.setClipToPadding(false);
        content.addView(navigationOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(7), dp(6), dp(14), dp(6));
        header.setBackground(panel(0xE8173558, 0xAA70C8FF, 18));
        FrameLayout.LayoutParams headerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(54), Gravity.TOP | Gravity.START);
        headerParams.setMargins(dp(12), dp(12), dp(12), 0);
        navigationOverlay.addView(header, headerParams);

        Button menu = new Button(this);
        menu.setText("☰");
        menu.setTextSize(21);
        menu.setAllCaps(false);
        menu.setTextColor(Color.WHITE);
        menu.setContentDescription("☰");
        menu.setMinWidth(dp(44));
        menu.setMinimumWidth(dp(44));
        menu.setMinHeight(dp(42));
        menu.setMinimumHeight(dp(42));
        menu.setPadding(0, 0, 0, 0);
        menu.setBackground(panel(0xFF24527A, 0xFF8DD9FF, 12));
        header.addView(menu, new LinearLayout.LayoutParams(dp(44), dp(42)));
        menu.setOnClickListener(v -> showWorldMenu());

        LinearLayout brandBlock = new LinearLayout(this);
        brandBlock.setOrientation(LinearLayout.VERTICAL);
        brandBlock.setPadding(dp(10), 0, 0, 0);
        TextView brand = text("✦  ЗНАЙКА", 16, Color.WHITE, true);
        brandBlock.addView(brand);
        TextView subtitle = text("ГОРОД ЗНАНИЙ", 9, 0xFFB8E5FF, true);
        subtitle.setPadding(0, dp(3), 0, 0);
        brandBlock.addView(subtitle);
        header.addView(brandBlock, new LinearLayout.LayoutParams(dp(166), -2));

        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            addLandscapeRail();
        }
    }

    private void addLandscapeRail() {
        ScrollView railScroll = new ScrollView(this);
        railScroll.setFillViewport(false);
        railScroll.setVerticalScrollBarEnabled(false);
        railScroll.setBackground(panel(0xD9163154, 0x9970C8FF, 18));
        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setPadding(dp(8), dp(8), dp(8), dp(8));
        String[][] items = {
                {"Главная", "home"},
                {"Школа", "school"},
                {"Предметы", "learn"},
                {"Олимпиады", "olympiads"},
                {"Игры", "games"},
                {"Настройки", "profile"}
        };
        for (String[] item : items) {
            TextView entry = text(item[0], 13, Color.WHITE, true);
            entry.setPadding(dp(12), dp(13), dp(12), dp(13));
            entry.setBackground(panel(0xAA285783, 0x664DA9E8, 13));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
            params.bottomMargin = dp(6);
            rail.addView(entry, params);
            entry.setOnClickListener(v -> openRoute(item[1]));
        }
        railScroll.addView(rail);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(174),
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP | Gravity.START);
        params.setMargins(dp(12), dp(76), 0, dp(10));
        navigationOverlay.addView(railScroll, params);
    }

    private void showWorldMenu() {
        if (menuPopup != null && menuPopup.isShowing()) {
            menuPopup.dismiss();
            return;
        }
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(18), dp(12), dp(14));
        panel.setBackground(panel(0xF0183154, 0xFF6CC8FF, 0));
        panel.addView(text("✦  ЗНАЙКА", 20, Color.WHITE, true));
        TextView caption = text("Разделы города знаний", 11, 0xFFB8DDF8, false);
        caption.setPadding(0, dp(5), 0, dp(14));
        panel.addView(caption);

        ScrollView scroll = new ScrollView(this);
        LinearLayout entries = new LinearLayout(this);
        entries.setOrientation(LinearLayout.VERTICAL);
        String[][] items = {
                {"Школьные предметы", "school"},
                {"Обучающие карточки 3D", "games"},
                {"Бот-фармер", "botFarmer"},
                {"Физическая лаборатория", "physicsLab"},
                {"Химическая лаборатория", "chemistryLab"},
                {"Предметы и тренажёры", "learn"},
                {"Олимпиады", "olympiads"},
                {"Школьная программа", "school"},
                {"Домашние задания", "homework"},
                {"Блокнот ошибок", "notebook"},
                {"ИИ-помощник", "tutor"},
                {"Мой прогресс", "progress"},
                {"Знайка Premium", "premium"},
                {"Чат с родителем", "familyChat"},
                {"Профиль и настройки", "profile"}
        };
        for (String[] item : items) {
            TextView entry = text(item[0], 14, Color.WHITE, true);
            entry.setPadding(dp(10), dp(13), dp(8), dp(13));
            entry.setBackground(panel(0xAA244C72, 0x554DA9E8, 12));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(6);
            entries.addView(entry, params);
            entry.setOnClickListener(v -> {
                if (menuPopup != null) menuPopup.dismiss();
                openRoute(item[1]);
            });
        }
        scroll.addView(entries);
        panel.addView(scroll, new LinearLayout.LayoutParams(dp(286), 0, 1));
        panel.addView(text("Учись • исследуй • достигай", 10, 0xFFB8DDF8, false));

        menuPopup = new PopupWindow(panel, dp(310), ViewGroup.LayoutParams.MATCH_PARENT, true);
        menuPopup.setBackgroundDrawable(panel(Color.TRANSPARENT, 0, 0));
        menuPopup.setOutsideTouchable(true);
        menuPopup.setElevation(dp(20));
        menuPopup.showAtLocation(navigationOverlay, Gravity.START | Gravity.TOP, 0, 0);
    }

    private void openRoute(String route) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("znayka://open/" + route));
            intent.setPackage(getPackageName());
            startActivity(intent);
        } catch (Exception ignored) {
            // Keep the 3D city open if a destination is unavailable on this build.
        }
    }
}
