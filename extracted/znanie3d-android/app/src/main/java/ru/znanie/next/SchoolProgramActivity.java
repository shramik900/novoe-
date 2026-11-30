package ru.znanie.next;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Grade-aware school curriculum hub with structured lesson content. */
public final class SchoolProgramActivity extends Activity {
    private static final int BLUE=0xff5876df, INK=0xff263650, MUTED=0xff74829a, BG=0xfff5f8ff;
    private SharedPreferences prefs;
    private int grade;
    private String tatarVariant = TatarProgramProfile.NATIVE_RUSSIAN;
    private String focusSubject = "";
    private boolean fullyTatar;
    private LinearLayout page, gradeRow;
    private TextView header;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("znayka_profile",MODE_PRIVATE);
        grade=Math.max(1,Math.min(11,prefs.getInt("selected_grade",prefs.getInt("grade",1))));
        tatarVariant=prefs.getString(TatarProgramProfile.KEY,TatarProgramProfile.NATIVE_RUSSIAN);
        focusSubject=getIntent().getStringExtra("focus_subject");
        if(focusSubject==null)focusSubject="";
        fullyTatar=TatarProgramProfile.NATIVE_TATAR.equals(tatarVariant);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        render();
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;}
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(10),dp(16),dp(10));root.setBackgroundColor(BG);setContentView(root);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("‹");back.setTextSize(24);back.setBackground(shape(Color.WHITE,14));
        top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(44)));back.setOnClickListener(v->finish());
        TextView title=label(fullyTatar ? "Мәктәп программасы" : "Школьная программа",19,INK,true);title.setPadding(dp(12),0,0,0);
        top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button profile=new Button(this);profile.setText(fullyTatar ? "Профиль" : "Профиль");profile.setAllCaps(false);profile.setTextSize(11);profile.setBackground(shape(Color.WHITE,12));
        top.addView(profile,new LinearLayout.LayoutParams(dp(86),dp(42)));
        profile.setOnClickListener(v->{
            Intent intent=new Intent(this,MainActivity.class);
            intent.setData(android.net.Uri.parse("znayka://open/profile"));
            startActivity(intent);
        });
        root.addView(top);
        header=label("",12,MUTED,false);header.setPadding(dp(4),dp(8),dp(4),dp(10));root.addView(header);
        HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);
        gradeRow=new LinearLayout(this);gradeRow.setOrientation(LinearLayout.HORIZONTAL);hs.addView(gradeRow);root.addView(hs);
        renderGrades();
        ScrollView sc=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0,dp(12),0,dp(18));sc.addView(page);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        renderSubjects();
    }
    private void renderGrades(){
        gradeRow.removeAllViews();
        for(int g=1;g<=11;g++){
            final int value=g;Button b=new Button(this);b.setText(""+g);b.setAllCaps(false);b.setTextSize(13);
            b.setMinWidth(0);b.setMinHeight(0);b.setPadding(0,0,0,0);
            b.setTextColor(g==grade?Color.WHITE:INK);b.setBackground(shape(g==grade?BLUE:Color.WHITE,10));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(30),dp(42));p.rightMargin=dp(4);gradeRow.addView(b,p);
            b.setOnClickListener(v->{grade=value;prefs.edit().putInt("selected_grade",grade).putInt("grade",grade).apply();renderGrades();renderSubjects();});
        }
    }
    private void renderSubjects(){
        page.removeAllViews();header.setText(fullyTatar
                ? "Сыйныф "+grade+" • бу сыйныфның темалары һәм дәресләре"
                : "Класс "+grade+" • темы и уроки только этого класса");
        for(String subject:CurriculumCatalog.subjects(grade)){
            if (!focusSubject.isEmpty()) {
                boolean match = subject.equalsIgnoreCase(focusSubject)
                        || ("Математика".equals(focusSubject) && (subject.equals("Алгебра") || subject.equals("Геометрия")))
                        || (grade <= 4 && ("Химия".equals(focusSubject) || "Физика".equals(focusSubject)
                            || "Биология".equals(focusSubject) || "История".equals(focusSubject)
                            || "География".equals(focusSubject)) && subject.equals("Окружающий мир"))
                        || (grade >= 5 && grade <= 6 && ("Химия".equals(focusSubject) || "Физика".equals(focusSubject))
                            && subject.equals("Естествознание"))
                        || (grade >= 5 && grade <= 6 && "История".equals(focusSubject) && subject.equals("История"));
                if (!match) continue;
            }
            boolean isTatar = subject.toLowerCase(java.util.Locale.ROOT).contains("татар");
            String displaySubject = isTatar ? TatarProgramProfile.displaySubject(subject, tatarVariant) : subject;
            String[] topics = isTatar
                    ? TatarLessonCatalog.topicTitles(grade, subject, tatarVariant)
                    : CurriculumCatalog.topics(grade,subject);
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(15),dp(13),dp(15),dp(13));card.setBackground(shape(Color.WHITE,18));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);page.addView(card,cp);
            card.addView(label(fullyTatar ? "СЫЙНЫФ "+grade+"  •  УКУ ПӘНЕ" : "КЛАСС "+grade+"  •  УЧЕБНЫЙ ПРЕДМЕТ",10,BLUE,true));
            TextView h=label(displaySubject,16,INK,true);h.setPadding(0,dp(5),0,dp(3));card.addView(h);
            card.addView(label(fullyTatar
                    ? topics.length+" тематик бүлек • дәресләр • мисаллар • гамәли эш"
                    : topics.length+" тематических разделов • уроки • примеры • практика",12,MUTED,false));
            Button open=new Button(this);open.setText(fullyTatar ? "Темаларны ачарга  →" : "Открыть темы  →");open.setContentDescription(fullyTatar ? "Темаларны ачарга" : "Открыть темы");open.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES);open.setAllCaps(false);
            open.setTextColor(Color.WHITE);open.setBackground(shape(BLUE,13));
            if (fullyTatar) open.setContentDescription("Темаларны ачарга: " + displaySubject);
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(44));bp.topMargin=dp(10);card.addView(open,bp);
            open.setOnClickListener(v->showTopics(subject,displaySubject,topics));
        }
        TextView note=label(fullyTatar
          ? "Тематик карта әле предмет белгечләре тарафыннан тикшерелә; төбәк һәм профиль программалары уку планы буенча төгәлләштерелә."
          : CurriculumCatalog.sourceNote(grade)+" Тематическая карта ещё проходит предметную сверку; региональные и профильные варианты уточняются по учебному плану.",11,MUTED,false);
        note.setPadding(dp(5),dp(8),dp(5),dp(8));page.addView(note);
    }
    private void showTopics(String subject,String displaySubject,String[] topics){
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(6),dp(4),dp(6),dp(4));
        ScrollView scroll = new ScrollView(this);
        for (int i=0;i<topics.length;i++) {
            final String topic = topics[i];
            Button item = new Button(this);
            item.setAllCaps(false);
            item.setText(topic);
            item.setContentDescription(topic);
            item.setTextSize(13);
            item.setTextColor(INK);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setBackground(shape(Color.WHITE,14));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,dp(54));
            p.bottomMargin=dp(6);
            list.addView(item,p);
            item.setOnClickListener(v->lesson(subject,topic));
        }
        scroll.addView(list);
        new AlertDialog.Builder(this)
          .setTitle(displaySubject+" • "+grade+(fullyTatar ? " сыйныф" : " класс"))
          .setMessage(fullyTatar ? "Башта теманы сайла. Аннары дәрес, кагыйдә, мисаллар һәм күнегүләр ачыла." : "Сначала выбери тему. Затем откроется отдельный урок с объяснением, правилом, примерами и упражнениями.")
          .setView(scroll)
          .setNegativeButton(fullyTatar ? "Ябу" : "Назад",null)
          .show();
    }
    private void lesson(String subject,String topic){
        Intent i=new Intent(this,LessonActivity.class);
        i.putExtra("lesson_subject",subject);
        i.putExtra("lesson_topic",topic);
        i.putExtra("lesson_grade",grade);
        startActivity(i);
    }
}
