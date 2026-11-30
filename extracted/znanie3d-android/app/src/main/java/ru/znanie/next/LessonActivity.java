package ru.znanie.next;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Full-screen white lesson page with a fixed action footer. */
public final class LessonActivity extends Activity {
    private static final int INK=0xff24334f, MUTED=0xff71809a, BLUE=0xff5876df, BG=0xfff6f8fc;
    private int grade;
    private String subject, topic;
    private LessonMechanicsCatalog.Profile mechanic;
    private boolean algebraPractice;
    private boolean geometryPractice;
    private LessonScene3DView sceneView;

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + .5f);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        grade = Math.max(1, Math.min(11, getIntent().getIntExtra("lesson_grade", 1)));
        subject = getIntent().getStringExtra("lesson_subject");
        topic = getIntent().getStringExtra("lesson_topic");
        if (subject == null) subject = "Предмет";
        if (topic == null) topic = "Тема урока";
        mechanic = LessonMechanicsCatalog.resolve(grade, subject, topic);
        String s = subject.toLowerCase(java.util.Locale.ROOT);
        String t = topic.toLowerCase(java.util.Locale.ROOT);
        algebraPractice = ((s.contains("алгеб") || s.contains("математ")) && (t.contains("линейные уравнения") || t.contains("функц") || t.contains("график") || t.contains("координат")));
        geometryPractice = (s.contains("геометр") || s.contains("математ")) &&
                (t.contains("многогран") || t.contains("параллелепипед") || t.contains("призм") ||
                 t.contains("пирамид") || t.contains("объём тел") || t.contains("объем тел") ||
                 t.contains("сфер") || t.contains("цилиндр") || t.contains("конус"));

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        render();
    }

    private void render() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(8), dp(16), dp(8));
        Button back = new Button(this);
        back.setText("‹");
        back.setTextSize(25);
        back.setTextColor(INK);
        back.setAllCaps(false);
        back.setBackground(rounded(BG, 14));
        top.addView(back, new LinearLayout.LayoutParams(dp(48), dp(46)));
        back.setOnClickListener(v -> finish());
        TextView crumb = text("ШКОЛЬНАЯ ПРОГРАММА  •  УРОК", 10, MUTED, true);
        crumb.setPadding(dp(12), 0, 0, 0);
        top.addView(crumb, new LinearLayout.LayoutParams(0, dp(46), 1));
        root.addView(top);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView gradeLine = text("КЛАСС " + grade + "  •  " + subject.toUpperCase(java.util.Locale.ROOT),
                11, BLUE, true);
        content.addView(gradeLine);
        TextView heading = text(topic, 25, INK, true);
        heading.setGravity(Gravity.TOP);
        heading.setPadding(0, dp(8), 0, dp(8));
        content.addView(heading);

        TextView sceneCaption = text("ЖИВАЯ 3D-МОДЕЛЬ УРОКА", 11, BLUE, true);
        sceneCaption.setPadding(0, dp(8), 0, dp(5));
        content.addView(sceneCaption);
        sceneView = new LessonScene3DView(this, subject, topic);
        LinearLayout.LayoutParams sceneParams = new LinearLayout.LayoutParams(-1, dp(232));
        sceneParams.bottomMargin = dp(4);
        content.addView(sceneView, sceneParams);
        TextView sceneHint = text("Поверни модель пальцем и рассмотри её с разных сторон", 12, MUTED, false);
        sceneHint.setPadding(dp(2), dp(3), 0, dp(7));
        content.addView(sceneHint);

        LessonContentCatalog.Lesson lesson;
        if (subject.toLowerCase(java.util.Locale.ROOT).contains("татар")) {
            String variant = getSharedPreferences("znayka_profile", MODE_PRIVATE)
                    .getString(TatarProgramProfile.KEY, TatarProgramProfile.NATIVE_RUSSIAN);
            lesson = TatarLessonCatalog.get(grade, subject, topic, variant);
            addSection(content, "ВЫБРАННАЯ ПРОГРАММА", TatarProgramProfile.label(variant));
        } else {
            lesson = LessonContentCatalog.get(grade, subject, topic);
        }
        if (lesson != null) {
            addSection(content, "ЦЕЛЬ УРОКА", lesson.objective);
            addSection(content, "ОБЪЯСНЕНИЕ", lesson.explanation);
            addSection(content, "ГЛАВНАЯ МЫСЛЬ / ПРАВИЛО", lesson.keyIdea);
            addSection(content, "РАЗОБРАННЫЙ ПРИМЕР", lesson.workedExample);
            addSection(content, "ПОПРОБУЙ САМ", lesson.practice);
            addSection(content, "ОТВЕТ И РАЗБОР", lesson.answer);
            addSection(content, "ПРОВЕРЬ ПОНИМАНИЕ", lesson.check);
        } else {
            addSection(content, "УРОК ЕЩЁ НЕ ОПУБЛИКОВАН",
                    "Для этой темы и выбранной программы пока нет индивидуально написанного материала. Мы не подставляем общий текст вместо урока. Раздел будет открыт после подготовки и проверки учителем-предметником.");
        }

        LinearLayout notice = new LinearLayout(this);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setPadding(dp(14), dp(12), dp(14), dp(12));
        notice.setBackground(rounded(0xfffff7e8, 14));
        TextView noticeTitle = text("МАТЕРИАЛ ПРОХОДИТ ПРОВЕРКУ", 11, 0xff95621c, true);
        notice.addView(noticeTitle);
        TextView noticeBody = text("Учебный редакционный черновик. Перед публикацией нужна сверка с рабочей программой и проверка учителем-предметником.",
                12, INK, false);
        noticeBody.setGravity(Gravity.TOP);
        noticeBody.setPadding(0, dp(5), 0, 0);
        notice.addView(noticeBody);
        content.addView(notice);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setPadding(dp(16), dp(10), dp(16), dp(12));
        footer.setBackgroundColor(Color.WHITE);
        root.addView(footer);
        Button practice = new Button(this);
        practice.setAllCaps(false);
        practice.setTextColor(Color.WHITE);
        practice.setTextSize(15);
        practice.setBackground(rounded(BLUE, 16));
        boolean available = mechanic != null || algebraPractice || geometryPractice;
        practice.setEnabled(available);
        practice.setAlpha(available ? 1f : .55f);
        practice.setText(available ? "Открыть 3D-практику" : "3D-практика для этой темы готовится");
        practice.setContentDescription(available ? "Открыть 3D-практику" : "3D-практика для этой темы готовится");
        footer.addView(practice, new LinearLayout.LayoutParams(-1, dp(52)));
        practice.setOnClickListener(v -> openPractice());
    }

    @Override protected void onPause() {
        if (sceneView != null) sceneView.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (sceneView != null) sceneView.onResume();
    }

    private void addSection(LinearLayout parent, String heading, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(15), dp(14));
        card.setBackground(rounded(BG, 15));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(8);
        parent.addView(card, cp);
        TextView h = text(heading, 11, BLUE, true);
        h.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        card.addView(h);
        TextView b = text(body, 15, INK, false);
        b.setContentDescription(body);
        b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        b.setGravity(Gravity.TOP);
        b.setLineSpacing(dp(2), 1.05f);
        b.setPadding(0, dp(7), 0, 0);
        card.addView(b);
    }

    private void openPractice() {
        if (geometryPractice) {
            Intent i = new Intent(this, GeometryLabActivity.class);
            i.putExtra("lesson_subject", subject);
            i.putExtra("lesson_topic", topic);
            i.putExtra("lesson_grade", grade);
            startActivity(i);
            return;
        }
        if (algebraPractice) {
            boolean graphTopic = topic.toLowerCase(java.util.Locale.ROOT).matches(".*(функц|график|координат).*");
            Intent i = new Intent(this, graphTopic ? AlgebraGraphActivity.class : AlgebraBalanceActivity.class);
            i.putExtra("lesson_subject", subject);
            i.putExtra("lesson_topic", topic);
            i.putExtra("lesson_grade", grade);
            startActivity(i);
            return;
        }
        if (mechanic == null) return;
        Intent i = new Intent(this, GameWorldActivity.class);
        i.putExtra("game", mechanic.mode);
        i.putExtra("lesson_subject", subject);
        i.putExtra("lesson_topic", topic);
        i.putExtra("lesson_grade", grade);
        i.putExtra("topic_mechanic", true);
        i.putExtra("mechanic_round", mechanic.mechanicRound);
        i.putExtra("mechanic_title", mechanic.title);
        i.putExtra("mechanic_instruction", mechanic.instruction);
        startActivity(i);
    }
}
