package ru.znanie.next;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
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
    private String tatarVariant = TatarProgramProfile.NATIVE_RUSSIAN;
    private boolean tatarSubject;
    private boolean fullyTatarLearning;
    private boolean tatarLiterature;
    private LessonMechanicsCatalog.Profile mechanic;
    private boolean algebraPractice;
    private LessonScene3DView sceneView;
    private TextToSpeech textToSpeech;
    private boolean speechReady;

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
        tatarSubject = subject.toLowerCase(java.util.Locale.ROOT).contains("татар");
        tatarLiterature = subject.toLowerCase(java.util.Locale.ROOT).contains("литератур") || subject.toLowerCase(java.util.Locale.ROOT).contains("чтение");
        tatarVariant = getSharedPreferences("znayka_profile", MODE_PRIVATE)
                .getString(TatarProgramProfile.KEY, TatarProgramProfile.NATIVE_RUSSIAN);
        fullyTatarLearning = tatarSubject && TatarProgramProfile.NATIVE_TATAR.equals(tatarVariant);
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS && textToSpeech != null) {
                java.util.Locale preferred = fullyTatarLearning ? java.util.Locale.forLanguageTag("tt-RU") : new java.util.Locale("ru", "RU");
                int result = textToSpeech.setLanguage(preferred);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    result = textToSpeech.setLanguage(new java.util.Locale("ru", "RU"));
                }
                speechReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        mechanic = LessonMechanicsCatalog.resolve(grade, subject, topic);
        String s = subject.toLowerCase(java.util.Locale.ROOT);
        String t = topic.toLowerCase(java.util.Locale.ROOT);
        algebraPractice = ((s.contains("алгеб") || s.contains("математ")) && (t.contains("линейные уравнения") || t.contains("функц") || t.contains("график") || t.contains("координат")));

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
        TextView crumb = text(fullyTatarLearning ? "МӘКТӘП ПРОГРАММАСЫ  •  ДӘРЕС" : "ШКОЛЬНАЯ ПРОГРАММА  •  УРОК", 10, MUTED, true);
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

        String subjectTitle = fullyTatarLearning
                ? (tatarLiterature ? "ТАТАР ӘДӘБИЯТЫ" : "ТАТАР ТЕЛЕ")
                : subject.toUpperCase(java.util.Locale.ROOT);
        TextView gradeLine = text((fullyTatarLearning ? "СЫЙНЫФ " : "КЛАСС ") + grade + "  •  " + subjectTitle,
                11, BLUE, true);
        content.addView(gradeLine);
        TextView heading = text(topic, 25, INK, true);
        heading.setGravity(Gravity.TOP);
        heading.setPadding(0, dp(8), 0, dp(8));
        content.addView(heading);

        TextView sceneCaption = text(fullyTatarLearning ? "ДӘРЕСНЕҢ 3D-МОДЕЛЕ" : "ЖИВАЯ 3D-МОДЕЛЬ УРОКА", 11, BLUE, true);
        sceneCaption.setPadding(0, dp(8), 0, dp(5));
        content.addView(sceneCaption);
        sceneView = new LessonScene3DView(this, subject, topic);
        LinearLayout.LayoutParams sceneParams = new LinearLayout.LayoutParams(-1, dp(232));
        sceneParams.bottomMargin = dp(4);
        content.addView(sceneView, sceneParams);
        TextView sceneHint = text(fullyTatarLearning ? "Модельне бармак белән борып, төрле яктан кара." : "Поверни модель пальцем и рассмотри её с разных сторон", 12, MUTED, false);
        sceneHint.setPadding(dp(2), dp(3), 0, dp(7));
        content.addView(sceneHint);

        LessonContentCatalog.Lesson lesson;
        if (tatarSubject) {
            lesson = TatarLessonCatalog.get(grade, subject, topic, tatarVariant);
            addSection(content,
                    fullyTatarLearning ? "УКЫТУ ПРОГРАММАСЫ" : "ВЫБРАННАЯ ПРОГРАММА",
                    fullyTatarLearning ? "Татар телендә тулы укыту" : TatarProgramProfile.label(tatarVariant));
        } else {
            lesson = LessonContentCatalog.get(grade, subject, topic);
        }
        Button speak = new Button(this);
        speak.setAllCaps(false);
        speak.setText("🔊  Прослушать объяснение");
        speak.setTextColor(Color.WHITE);
        speak.setBackground(rounded(BLUE, 14));
        LinearLayout.LayoutParams speakParams = new LinearLayout.LayoutParams(-1, dp(46));
        speakParams.topMargin = dp(8);
        content.addView(speak, speakParams);
        speak.setOnClickListener(v -> {
            if (textToSpeech == null || !speechReady) {
                android.widget.Toast.makeText(this, "Голосовой движок не готов. Проверь, установлен ли голосовой пакет в настройках Android.", android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            String spoken = topic + ". " + (lesson == null
                    ? "Материал для этой темы ещё готовится."
                    : lesson.objective + ". " + lesson.explanation + ". " + lesson.keyIdea + ". " + lesson.workedExample + ". " + lesson.practice + ". " + lesson.answer + ". " + lesson.check);
            textToSpeech.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "znayka-lesson");
        });
        if (lesson != null) {
            addSection(content, fullyTatarLearning ? "ДӘРЕСНЕҢ МАКСАТЫ" : "ЦЕЛЬ УРОКА", lesson.objective);
            addSection(content, fullyTatarLearning ? "АҢЛАТМА" : "ОБЪЯСНЕНИЕ", lesson.explanation);
            addSection(content, fullyTatarLearning ? "ТӨП ФИКЕР / КАГЫЙДӘ" : "ГЛАВНАЯ МЫСЛЬ / ПРАВИЛО", lesson.keyIdea);
            addSection(content, fullyTatarLearning ? "ЧИШЕЛГӘН МИСАЛ" : "РАЗОБРАННЫЙ ПРИМЕР", lesson.workedExample);
            addSection(content, fullyTatarLearning ? "ҮЗЕҢНЕ СЫНАП КАРА" : "ПОПРОБУЙ САМ", lesson.practice);
            addSection(content, fullyTatarLearning ? "ҖАВАП ҺӘМ АҢЛАТМА" : "ОТВЕТ И РАЗБОР", lesson.answer);
            addSection(content, fullyTatarLearning ? "АҢЛАУНЫ ТИКШЕР" : "ПРОВЕРЬ ПОНИМАНИЕ", lesson.check);
        } else {
            addSection(content,
                    fullyTatarLearning ? "ДӘРЕС ӘЛЕ БАСЫЛМАГАН" : "УРОК ЕЩЁ НЕ ОПУБЛИКОВАН",
                    fullyTatarLearning
                        ? "Бу тема һәм сайланган программа өчен әлегә аерым әзерләнгән материал юк. Гомуми текстны дәрес урынына куймыйбыз. Бүлек укытучы-предмет белгече тикшергәннән соң ачылачак."
                        : "Для этой темы и выбранной программы пока нет индивидуально написанного материала. Мы не подставляем общий текст вместо урока. Раздел будет открыт после подготовки и проверки учителем-предметником.");
        }

        LinearLayout notice = new LinearLayout(this);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setPadding(dp(14), dp(12), dp(14), dp(12));
        notice.setBackground(rounded(0xfffff7e8, 14));
        TextView noticeTitle = text(fullyTatarLearning ? "МАТЕРИАЛ ТИКШЕРҮДӘ" : "МАТЕРИАЛ ПРОХОДИТ ПРОВЕРКУ", 11, 0xff95621c, true);
        notice.addView(noticeTitle);
        TextView noticeBody = text(fullyTatarLearning
                ? "Уку материалы — редакция проекты. Басмага чыгарганчы эш программасы белән чагыштыру һәм укытучы-предмет белгече тарафыннан тикшерү кирәк."
                : "Учебный редакционный черновик. Перед публикацией нужна сверка с рабочей программой и проверка учителем-предметником.",
                12, INK, false);
        noticeBody.setGravity(Gravity.TOP);
        noticeBody.setPadding(0, dp(5), 0, 0);
        notice.addView(noticeBody);
        content.addView(notice);

        boolean available = mechanic != null || algebraPractice;
        // Never render a disabled action that looks tappable. Only show the footer
        // when this exact lesson has a real, topic-matched interactive practice.
        if (available) {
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
            practice.setText(fullyTatarLearning ? "3D-ГАМӘЛИ ЭШНЕ АЧАРГА" : "Открыть 3D-практику");
            practice.setContentDescription(fullyTatarLearning ? "3D-гамәли эшне ачарга" : "Открыть 3D-практику");
            footer.addView(practice, new LinearLayout.LayoutParams(-1, dp(52)));
            practice.setOnClickListener(v -> openPractice());
        }
    }

    @Override protected void onPause() {
        if (sceneView != null) sceneView.onPause();
        if (textToSpeech != null) textToSpeech.stop();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }
        super.onDestroy();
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
