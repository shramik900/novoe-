package ru.znanie.next;

import android.app.Activity;
import android.app.AlertDialog;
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
    private SharedPreferences prefs;
    private int points;
    private int completed;
    private String student = "Ученик";
    private String role = "student";
    private int taskCount;
    private boolean premiumEnabled;
    private String quizSubject = "Математика";
    private String selectedHomeSubject = "Математика";
    private int nativeCardIndex = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("znayka_profile", MODE_PRIVATE);
        points = prefs.getInt("points", 0);
        completed = prefs.getInt("completed", 0);
        student = prefs.getString("student", "Ученик");
        role = prefs.getString("role", "student");
        CloudSyncClient.setRealtimeListener(() -> { if ("parent".equals(role) && "parent".equals(current) && !isFinishing()) render("parent"); });
        taskCount = prefs.getInt("task_count", 0);
        premiumEnabled = prefs.getBoolean("student_premium", true);
        CloudSyncClient.ensureRegistered(this, role);
        Window w = getWindow();
        w.setStatusBarColor(Color.rgb(247, 249, 253));
        w.setNavigationBarColor(Color.rgb(255, 255, 255));
        if (Build.VERSION.SDK_INT >= 23) w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        render("home");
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
        current = screen;
        root = column(); root.setBackgroundColor(BG);
        root.setPadding(dp(18), dp(12), dp(18), dp(8));
        setContentView(root);
        LinearLayout header = row();
        TextView menu = label("☰", 25, GOLD, true);
        menu.setGravity(Gravity.CENTER);
        menu.setBackground(shape(Color.WHITE,14,Color.rgb(232,237,246)));
        header.addView(menu,new LinearLayout.LayoutParams(dp(46),dp(44)));
        menu.setOnClickListener(v -> openSideMenu(menu));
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
        root.addView(bottomBar());
        if ("home".equals(screen)) { if ("teacher".equals(role)) teacherHome(); else home(); }
        else if ("learn".equals(screen)) learn();
        else if ("tutor".equals(screen)) tutor();
        else if ("progress".equals(screen)) progress();
        else if ("profile".equals(screen)) profile();
        else if ("quiz".equals(screen)) quiz();
        else if ("teacherTasks".equals(screen)) teacherTasks();
        else if ("teacherClass".equals(screen)) teacherClass();
        else if ("premium".equals(screen)) premium();
        else if ("olympiads".equals(screen)) olympiads();
        else if ("programs".equals(screen)) programs();
        else if ("parent".equals(screen)) parentCabinet();
        else if ("fgos".equals(screen)) fgos();
        else if ("cards".equals(screen)) cards();
        else if ("notebook".equals(screen)) notebook();
        else if ("homework".equals(screen)) homework();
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
            {"▦","Предметы и тренажёры","learn",""},
            {"🏆","Олимпиады","olympiads","olymps"},
            {"📐","Школьная программа","programs",""},
            {"📝","Домашние задания","homework","tasks"},
            {"📒","Блокнот ошибок","notebook","notes"},
            {"✧","ИИ-помощник","tutor",""},
            {"◔","Мой прогресс","progress",""},
            {"👨‍👩‍👧","Родительский кабинет","parent",""},
            {"👨‍🏫","Кабинет учителя","teacherTasks",""},
            {"⭐","Знайка Premium","premium",""},
            {"⚙","Профиль и настройки","profile",""}
        };
        PopupWindow[] holder = new PopupWindow[1];
        for(String[] item:items) {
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
            line.setOnClickListener(v->{if(holder[0]!=null)holder[0].dismiss();render(item[2]);});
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
        if("parent".equals(role)) return "Родитель";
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
        heading("Школьные предметы · подборка","Небольшая локальная подборка заданий по разным предметам. Возраст и класс уточняются для каждого курса отдельно.");
        String[] subjects={"ОБЗР","ИЗО","Музыка","Технология","Экология","Математика","Химия","Информатика","Физика","Русский язык","География","Биология"};
        for(String subject:subjects) {
            int count=0;
            for(NativeContent.Question q:NativeContent.FGOS) if(q.subject.equals(subject)) count++;
            LinearLayout c=card();
            c.addView(label("ФГОС • ПРЕДМЕТ",10,CYAN,true)); space(c,5);
            c.addView(label(subject,16,TEXT,true)); space(c,4);
            c.addView(label(count+" подготовленных заданий в локальной подборке",11,MUTED,false));
            Button open=action("Открыть тренажёр  →",GOLD); c.addView(open);
            open.setOnClickListener(v->{nativeCardIndex=0;runNativeCards(subject);});
        }
        LinearLayout info=card();
        info.addView(label("О содержании",14,TEXT,true)); space(info,5);
        info.addView(label("Это начальная нативная подборка из проверяемых уникальных вопросов, а не обещание 1000 уникальных билетов. Содержание можно расширять по классам и темам.",12,MUTED,false));
    }
    private void cards() {
        heading("Обучающие 3D-карточки · демо",selectedHomeSubject+" • демонстрационный экран");
        LinearLayout subjectCard=card();
        TextView art=label("🧊",36,GOLD,true); art.setGravity(Gravity.CENTER);
        subjectCard.addView(art,new LinearLayout.LayoutParams(-1,dp(66)));
        space(subjectCard,6);
        subjectCard.addView(label(selectedHomeSubject,19,TEXT,true));
        space(subjectCard,5);
        subjectCard.addView(label("Здесь будет каталог карточек с вопросами, подсказками и объяснениями. Полный каталог по классам появится после наполнения банка заданий.",12,MUTED,false));
        space(subjectCard,12);
        Button back=action("← Все предметы",PANEL2); back.setTextColor(TEXT); subjectCard.addView(back);
        back.setOnClickListener(v->render("home"));
        LinearLayout info=card();
        info.addView(label("ПОДГОТОВКА БАНКА ЗАДАНИЙ",12,GOLD,true)); space(info,6);
        info.addView(label("Пока в приложении нет достаточного проверенного набора заданий именно для 1 класса по этому предмету. Я не показываю вопросы старших классов вместо детской программы. Плитки появятся после наполнения и проверки.",12,MUTED,false));
    }
    private void runNativeCards(String subject) {
        java.util.ArrayList<NativeContent.Question> deck=new java.util.ArrayList<>();
        for(NativeContent.Question q:NativeContent.FGOS) if(subject==null || q.subject.equals(subject)) deck.add(q);
        if(deck.isEmpty()){Toast.makeText(this,"Для этого предмета материалы добавляются",Toast.LENGTH_SHORT).show();render("fgos");return;}
        if(nativeCardIndex>=deck.size()) {Toast.makeText(this,"Тренировка завершена!",Toast.LENGTH_LONG).show();render("progress");return;}
        NativeContent.Question q=deck.get(nativeCardIndex);
        heading("Карточка "+(nativeCardIndex+1)+" из "+deck.size(),q.subject+" • "+points+" баллов");
        LinearLayout c=card();
        c.addView(label("ВОПРОС",10,GOLD,true)); space(c,10);
        c.addView(label(q.question,19,TEXT,true)); space(c,12);
        TextView hint=label("💡 Подсказка: "+q.hint,12,CYAN,false);
        hint.setVisibility(View.GONE); c.addView(hint);
        Button showHint=action("Показать подсказку",PANEL2); showHint.setTextColor(TEXT); c.addView(showHint);
        showHint.setOnClickListener(v->hint.setVisibility(View.VISIBLE));
        space(c,10);
        for(String option:q.options) {
            Button answer=action(option,PANEL2); answer.setTextColor(TEXT);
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
    private void home() {
        LinearLayout hero = column(); hero.setPadding(dp(20),dp(20),dp(20),dp(18));
        hero.setBackground(gradient(Color.rgb(235,242,255),Color.rgb(250,244,255),25));
        hero.setElevation(dp(5));
        page.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        hero.addView(label("✦  ТВОЯ ВСЕЛЕННАЯ ЗНАНИЙ",10,Color.rgb(99,119,173),true));
        space(hero,10);
        hero.addView(label("Привет, "+student+"!",25,Color.rgb(39,53,78),true));
        space(hero,5);
        hero.addView(label("Открывай предметы, учись играя и собирай достижения.",13,Color.rgb(105,120,146),false));
        space(hero,15);
        LinearLayout stats=row();
        stats.addView(statBox("★ "+points,"баллов"),new LinearLayout.LayoutParams(0,dp(64),1));
        View gap=new View(this); stats.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        stats.addView(statBox(""+completed,"уроков"),new LinearLayout.LayoutParams(0,dp(64),1));
        hero.addView(stats);
        space(page,18);
        LinearLayout gradeCard=card();
        gradeCard.setOrientation(LinearLayout.HORIZONTAL); gradeCard.setGravity(Gravity.CENTER_VERTICAL);
        TextView gradeIcon=label("🎓",26,GOLD,true); gradeCard.addView(gradeIcon,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout gradeText=column(); gradeText.setPadding(dp(10),0,0,0);
        gradeText.addView(label("ТВОЙ КЛАСС",10,MUTED,true)); space(gradeText,3);
        gradeText.addView(label("1 класс",17,TEXT,true));
        gradeCard.addView(gradeText,new LinearLayout.LayoutParams(0,-2,1));
        gradeCard.addView(label("Начальная школа",10,MUTED,false));
        page.addView(label("МОИ ПРЕДМЕТЫ",11,GOLD,true)); space(page,9);
        addHomeSubjectRow("🔢","Математика","Числа, формы и первые задачи","Математика","🔤","Русский язык","Буквы, слова и грамотность","Русский язык");
        addHomeSubjectRow("📚","Литературное чтение","Сказки, рассказы и стихи","Литературное чтение","🌍","Окружающий мир","Природа, человек и планета","Окружающий мир");
        addHomeSubjectRow("Ә","Татарский язык","Сүзләр, авазлар һәм сөйләм","Татарский язык","🌷","Татарская литература","Әкиятләр, шигырьләр һәм хикәяләр","Татарская литература");
        space(page,7);
        page.addView(label("УЧИСЬ И ПОБЕЖДАЙ",11,GOLD,true)); space(page,9);
        feature("🧊","Обучающие 3D-карточки","Предметы и задания для 1 класса","cards");
        feature("🏆","Олимпиады","Подготовка по предметам и классам","olympiads");
        feature("✧","ИИ-помощник","Разбор вопросов и помощь в учёбе","tutor");
        feature("◔","Твой прогресс","Баллы, достижения и история занятий","progress");
    }
    private void addHomeSubjectRow(String icon1,String title1,String desc1,String subject1,String icon2,String title2,String desc2,String subject2) {
        LinearLayout r=row(); r.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=dp(10);
        r.addView(homeSubjectTile(icon1,title1,desc1,subject1),new LinearLayout.LayoutParams(0,-2,1));
        View gap=new View(this); r.addView(gap,new LinearLayout.LayoutParams(dp(10),1));
        r.addView(homeSubjectTile(icon2,title2,desc2,subject2),new LinearLayout.LayoutParams(0,-2,1));
        page.addView(r,rp);
    }
    private View homeSubjectTile(String icon,String title,String desc,String subject) {
        LinearLayout tile=column(); tile.setPadding(dp(14),dp(14),dp(12),dp(14));
        tile.setBackground(gradient(Color.rgb(255,255,255),Color.rgb(247,249,255),21));
        tile.setElevation(dp(4));
        TextView art=label(icon,30,GOLD,true); art.setGravity(Gravity.CENTER);
        art.setBackground(shape(Color.rgb(239,243,255),16,Color.rgb(232,237,249)));
        tile.addView(art,new LinearLayout.LayoutParams(dp(54),dp(54)));
        space(tile,9); tile.addView(label(title,14,TEXT,true)); space(tile,4);
        tile.addView(label(desc,10,MUTED,false)); space(tile,8);
        tile.addView(label("Открыть карточки  →",10,Color.rgb(91,116,225),true));
        tile.setOnClickListener(v->{quizSubject=subject;render("cards");});
        return tile;
    }
    private View statBox(String value,String caption) {
        LinearLayout s=column(); s.setGravity(Gravity.CENTER); s.setBackground(shape(Color.rgb(255,255,255),15,Color.rgb(231,236,246))); s.setElevation(dp(2));
        s.addView(label(value,19,Color.WHITE,true)); s.addView(label(caption,10,Color.rgb(230,235,255),false)); return s;
    }
    private void feature(String icon,String title,String desc,String target) {
        LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        TextView i=label(icon,27,GOLD,true); i.setGravity(Gravity.CENTER);
        c.addView(i,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout words=column(); words.setPadding(dp(12),0,0,0);
        words.addView(label(title,16,TEXT,true)); space(words,4); words.addView(label(desc,11,MUTED,false));
        c.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=label("›",27,MUTED,true); c.addView(arrow);
        c.setOnClickListener(v->render(target));
    }
    private void learn() {
        heading("Каталог знаний","Выбирай предмет и проходи короткие интерактивные уроки.");
        subject("∑","Математика","Числа, дроби и логика","quiz");
        subject("АБ","Русский язык","Грамматика и грамотность","quiz");
        subject("⚛","Естествознание","Окружающий мир и открытия","quiz");
        subject("◇","Логика","Задачи на мышление","quiz");
        subject("⌘","Информатика","Алгоритмы и цифровой мир","quiz");
    }
    private void subject(String icon,String name,String desc,String target) {
        LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        TextView i=label(icon,24,GOLD,true); i.setGravity(Gravity.CENTER); c.addView(i,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout info=column(); info.setPadding(dp(12),0,0,0); info.addView(label(name,16,TEXT,true)); space(info,4); info.addView(label(desc,11,MUTED,false));
        c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button b=action("Начать",GOLD); b.setOnClickListener(v->render(target)); c.addView(b);
        c.setOnClickListener(v->render(target));
    }
    private void quiz() {
        String question="Сколько будет 7 × 8?";
        String[] options={"54","56","64","48"}; String correct="56";
        if("Русский язык".equals(quizSubject)){question="В каком слове на конце пишется мягкий знак?";options=new String[]{"стол","ночь","дом","сад"};correct="ночь";}
        else if("Информатика".equals(quizSubject)){question="Сколько бит содержит один байт?";options=new String[]{"4","8","16","32"};correct="8";}
        else if("Естествознание".equals(quizSubject)){question="При какой температуре вода замерзает при нормальном давлении?";options=new String[]{"0 °C","10 °C","50 °C","100 °C"};correct="0 °C";}
        else if("Логика и мышление".equals(quizSubject)){question="Продолжи последовательность: 2, 4, 8, 16, ...";options=new String[]{"18","24","32","64"};correct="32";}
        final String correctAnswer=correct;
        heading("Тренировочный раунд",quizSubject+" • за правильный ответ начисляется 10 баллов.");
        LinearLayout c=card(); c.addView(label("ПОДГОТОВКА • "+quizSubject.toUpperCase(),10,GOLD,true)); space(c,12);
        c.addView(label(question,20,TEXT,true)); space(c,14);
        for(String option:options) {
            Button b=action(option,Color.rgb(41,58,96)); b.setTextColor(TEXT);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48)); p.bottomMargin=dp(8); c.addView(b,p);
            b.setOnClickListener(v->{
                if(correctAnswer.equals(option)) {points+=10;completed++;prefs.edit().putInt("points",points).putInt("completed",completed).apply();CloudSyncClient.sendProgress(this, student, points, completed);Toast.makeText(this,"Верно! +10 баллов",Toast.LENGTH_SHORT).show();}
                else Toast.makeText(this,"Попробуй ещё раз. Правильный ответ: "+correctAnswer,Toast.LENGTH_SHORT).show();
                render("progress");
            });
        }
        space(page,8); Button back=action("← К предметам",GOLD); back.setOnClickListener(v->render("learn")); page.addView(back);
    }
    private void tutor() {
        heading("ИИ-помощник","Задай вопрос или найди учебные материалы в интернете.");
        LinearLayout c=card();
        c.addView(label("ТВОЙ УЧЕБНЫЙ НАВИГАТОР",10,CYAN,true)); space(c,9);
        c.addView(label("Не просто ответ — понимание темы шаг за шагом.",18,TEXT,true)); space(c,8);
        c.addView(label("Для настоящего диалога с ИИ нужен защищённый серверный адрес и API-ключ провайдера. Ключ нельзя безопасно хранить в APK. Пока можно искать учебные материалы онлайн.",12,MUTED,false));
        space(c,14);
        EditText q=new EditText(this); q.setSingleLine(false); q.setMinLines(2); q.setTextColor(TEXT); q.setHintTextColor(MUTED);
        q.setHint("Например: объясни дроби простыми словами"); q.setPadding(dp(13),dp(12),dp(13),dp(12)); q.setBackground(shape(BG,14,Color.rgb(67,88,133))); c.addView(q);
        space(c,10);
        Button search=action("Найти объяснение в интернете  ↗",GOLD); c.addView(search);
        search.setOnClickListener(v->{
            String query=q.getText().toString().trim();
            if(query.isEmpty()){q.setError("Напиши вопрос");return;}
            if(!isOnline()){Toast.makeText(this,"Нет подключения к интернету",Toast.LENGTH_LONG).show();return;}
            try { Intent i=new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q="+Uri.encode(query+" объяснение для школьников"))); startActivity(i); }
            catch(Exception e){Toast.makeText(this,"Не удалось открыть поиск",Toast.LENGTH_SHORT).show();}
        });
        LinearLayout safe=card(); safe.addView(label("ПРИВАТНОСТЬ И БЕЗОПАСНОСТЬ",13,TEXT,true)); space(safe,6);
        safe.addView(label("В этой версии нет встроенного платного ИИ и скрытых платежей. Подключение ИИ будет выполнено через сервер, когда будет настроен API.",12,MUTED,false));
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
        heading("Профиль","Настрой своё пространство для обучения.");
        LinearLayout roleCard=card();
        roleCard.addView(label("ТИП ПРОФИЛЯ",10,GOLD,true)); space(roleCard,8);
        roleCard.addView(label("Выбери рабочее пространство",13,MUTED,false)); space(roleCard,12);
        LinearLayout roleRow=row();
        Button studentMode=action("🎓  Ученик", "student".equals(role)?GOLD:PANEL2);
        Button teacherMode=action("✎  Учитель", "teacher".equals(role)?GOLD:PANEL2);
        Button parentMode=action("♙  Родитель", "parent".equals(role)?GOLD:PANEL2);
        if (!"student".equals(role)) studentMode.setTextColor(TEXT);
        if (!"teacher".equals(role)) teacherMode.setTextColor(TEXT);
        roleRow.addView(studentMode,new LinearLayout.LayoutParams(0,dp(48),1));
        View roleGap=new View(this); roleRow.addView(roleGap,new LinearLayout.LayoutParams(dp(8),1));
        roleRow.addView(teacherMode,new LinearLayout.LayoutParams(0,dp(48),1));
        roleCard.addView(roleRow);
        studentMode.setOnClickListener(v->{role="student";prefs.edit().putString("role",role).apply();render("home");});
        teacherMode.setOnClickListener(v->{role="teacher";prefs.edit().putString("role",role).apply();CloudSyncClient.ensureRegistered(this, role);render("home");});
        parentMode.setOnClickListener(v->{role="parent";prefs.edit().putString("role",role).apply();CloudSyncClient.ensureRegistered(this, role);render("parent");});
        LinearLayout c=card(); c.addView(label("ИМЯ",10,GOLD,true)); space(c,8);
        EditText name=new EditText(this); name.setSingleLine(true); name.setTextColor(TEXT); name.setHintTextColor(MUTED); name.setHint("Как тебя называть?");
        name.setText(student); name.setPadding(dp(13),dp(12),dp(13),dp(12)); name.setBackground(shape(BG,14,Color.rgb(67,88,133))); c.addView(name);
        space(c,10); Button save=action("Сохранить профиль",GOLD); c.addView(save);
        save.setOnClickListener(v->{String n=name.getText().toString().trim(); if(!n.isEmpty()){student=n;prefs.edit().putString("student",student).apply();Toast.makeText(this,"Профиль сохранён",Toast.LENGTH_SHORT).show();render("profile");}});
        if ("student".equals(role)) {
            LinearLayout pair=card(); pair.addView(label("СВЯЗЬ С РОДИТЕЛЕМ",15,TEXT,true)); space(pair,6);
            pair.addView(label("Создай одноразовый код и введи его в родительском кабинете на другом телефоне.",12,MUTED,false)); space(pair,10);
            Button pairButton=action("Создать код привязки",CYAN); pair.addView(pairButton);
            pairButton.setOnClickListener(v->CloudSyncClient.createPairCode(this,(data,error)->{
                if(error!=null){Toast.makeText(this,error,Toast.LENGTH_LONG).show();return;}
                String code=data.optString("code",""); new android.app.AlertDialog.Builder(this).setTitle("Код для родителя").setMessage(code+"\\nДействует 10 минут. Передай его родителю.").setPositiveButton("Готово",null).show();
            }));
        }
        LinearLayout premiumCard=card(); premiumCard.addView(label("ЗНАЙКА PREMIUM ДЛЯ УЧЕНИКА",15,TEXT,true)); space(premiumCard,6);
        premiumCard.addView(label("Персональный план, ежедневные цели, серия занятий и расширенная статистика.",12,MUTED,false)); space(premiumCard,10);
        Button openPremium=action("Открыть Premium  ✦",GOLD); premiumCard.addView(openPremium); openPremium.setOnClickListener(v->render("premium"));
        LinearLayout about=card(); about.addView(label("ЗНАЙКА PREMIUM",17,TEXT,true)); space(about,6);
        about.addView(label("Нативное Android-приложение • Режим: "+("teacher".equals(role)?"Учитель":"Ученик")+" • Локальное сохранение • Интернет-поиск",12,MUTED,false));
        space(about,10); about.addView(label("Версия 2.0 • Предварительная сборка",11,CYAN,true));
    }

    private void parentCabinet() {
        heading("Кабинет родителя","Подключи телефон ребёнка и следи за его результатами.");
        LinearLayout link=card(); link.addView(label("ПРИВЯЗАТЬ РЕБЁНКА",15,TEXT,true)); space(link,7);
        link.addView(label("На телефоне ребёнка открой Профиль → Связь с родителем и создай код.",12,MUTED,false)); space(link,10);
        EditText code=new EditText(this); code.setSingleLine(true); code.setTextColor(TEXT); code.setHintTextColor(MUTED);
        code.setHint("8-значный код привязки"); code.setInputType(0x00000002 | 0x00001000);
        code.setPadding(dp(13),dp(12),dp(13),dp(12)); code.setBackground(shape(BG,14,Color.rgb(67,88,133))); link.addView(code);
        space(link,9); Button join=action("Подключить ребёнка",GOLD); link.addView(join);
        join.setOnClickListener(v->CloudSyncClient.joinPair(this,code.getText().toString().trim(),(data,error)->{
            if(error!=null){Toast.makeText(this,"Не удалось подключить: "+error,Toast.LENGTH_LONG).show();return;}
            Toast.makeText(this,"Телефон ребёнка подключён",Toast.LENGTH_LONG).show(); render("parent");
        }));
        LinearLayout report=card(); report.addView(label("ПОСЛЕДНИЕ РЕЗУЛЬТАТЫ",15,TEXT,true)); space(report,8);
        TextView status=label("Загружаем данные…",12,MUTED,false); report.addView(status);
        CloudSyncClient.loadEvents(this,(data,error)->{
            report.removeView(status);
            if(error!=null){report.addView(label("Пока нет связи с облаком или ребёнок ещё не привязан. "+error,12,MUTED,false));return;}
            JSONArray events=data.optJSONArray("events");
            if(events==null||events.length()==0){report.addView(label("Пока нет результатов. После первого выполненного урока они появятся здесь.",12,MUTED,false));return;}
            for(int i=events.length()-1;i>=0;i--){
                JSONObject event=events.optJSONObject(i); if(event==null)continue;
                JSONObject payload=event.optJSONObject("payload"); if(payload==null)continue;
                String eventType=event.optString("event_type",event.optString("type","progress.snapshot"));
                if("progress.snapshot".equals(eventType)) {
                    report.addView(label(payload.optString("student","Ученик")+" • "+payload.optInt("points",0)+" баллов • "+payload.optInt("lessons",0)+" уроков",14,TEXT,true));
                } else if("learning.mistake".equals(eventType)) {
                    report.addView(label("Ошибка • "+payload.optString("subject","Предмет"),13,GOLD,true));
                    report.addView(label(payload.optString("question","Вопрос"),12,TEXT,false));
                    report.addView(label("Верный ответ: "+payload.optString("correctAnswer","—"),12,MUTED,false));
                } else {
                    report.addView(label("Событие обучения: "+eventType,12,MUTED,false));
                }
                space(report,7);
            }
        });
        Button refresh=action("Обновить результаты",CYAN); page.addView(refresh);
        refresh.setOnClickListener(v->render("parent"));
        LinearLayout privacy=card(); privacy.addView(label("БЕЗОПАСНОСТЬ",14,TEXT,true)); space(privacy,6);
        privacy.addView(label("Доступ к семейным результатам выдаётся только после одноразовой привязки. Не передавай код посторонним.",12,MUTED,false));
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
        heading("Олимпиады и конкурсы","Каталог направлений из znanie-3d-modules. Названия и возрастные диапазоны — справочная подборка; сроки и официальный статус проверяй у организатора.");
        for(String[] item:NativeContent.OLYMPIADS) {
            LinearLayout c=card();
            c.addView(label("ОЛИМПИАДНЫЙ КАТАЛОГ",10,GOLD,true)); space(c,6);
            c.addView(label(item[0],17,TEXT,true)); space(c,4);
            c.addView(label(item[1],12,MUTED,false)); space(c,10);
            Button train=action("Тренироваться  →",GOLD); c.addView(train);
            train.setOnClickListener(v->{nativeCardIndex=0;runNativeCards(null);});
        }
        LinearLayout prep=card();
        prep.addView(label("ПОДГОТОВКА ПО ПРЕДМЕТАМ",15,TEXT,true)); space(prep,7);
        prep.addView(label("Математика • русский язык • физика • химия • биология • информатика • история • география • английский • татарский язык",12,MUTED,false));
        space(prep,10);
        Button subjects=action("Открыть тренажёры",CYAN); prep.addView(subjects); subjects.setOnClickListener(v->render("cards"));
        LinearLayout note=card(); note.addView(label("ВАЖНО",14,TEXT,true)); space(note,6);
        note.addView(label("Встроенные вопросы — тренировочные материалы, а не официальные варианты и не подтверждение регистрации. Не называем организации партнёрами и не обещаем участие без проверки правил и сроков.",12,MUTED,false));
    }

    private void programs() {
        heading("Школьная программа","Обзор основных учебных направлений. Содержание можно расширять под учебный план школы.");
        String[] grades={"1–4 классы","5–6 классы","7–9 классы","10–11 классы"};
        String[] subjects={"Русский язык • математика • литературное чтение • окружающий мир","Русский язык • литература • математика • история • география • биология • иностранный язык","Алгебра • геометрия • физика • химия • биология • история • обществознание • информатика","Профильная математика • русский язык • физика • химия • биология • история • обществознание • информатика"};
        for(int i=0;i<grades.length;i++){
            LinearLayout c=card(); c.addView(label("ШКОЛЬНЫЙ ЭТАП",10,CYAN,true)); space(c,7);
            c.addView(label(grades[i],18,TEXT,true)); space(c,6); c.addView(label(subjects[i],12,MUTED,false));
        }
        LinearLayout extra=card(); extra.addView(label("ВАЖНО О ПРОГРАММАХ",14,TEXT,true)); space(extra,6);
        extra.addView(label("Это общий ориентир, а не утверждённая программа конкретной страны, школы или класса. Темы, часы и требования нужно сверять с действующим учебным планом.",12,MUTED,false));
        space(extra,10); Button materials=action("Найти материалы по предметам  ↗",GOLD); extra.addView(materials);
        materials.setOnClickListener(v->render("tutor"));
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
        if(!"home".equals(current)) { render("home"); return; }
        new AlertDialog.Builder(this)
            .setTitle("Выйти из Знайки?")
            .setMessage("Твои открытия и достижения будут ждать тебя. Точно хочешь закрыть приложение?")
            .setNegativeButton("Остаться", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("Выйти", (dialog, which) -> finish())
            .show();
    }
}
