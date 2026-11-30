package ru.znanie.next;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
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

/**
 * Grade-aware Tatar language/literature trainer. It exposes only lesson entries
 * that have authored content for the selected grade and language pathway.
 * Tatar content remains marked as editorial draft until teacher review.
 */
public final class TatarTrainerActivity extends Activity {
    private static final int INK=0xff263650, MUTED=0xff74829a, BLUE=0xff5876df, BG=0xfff5f8ff;
    private int grade;
    private String subject;
    private String variant;
    private LinearLayout list;

    private int dp(float v) { return (int)(v*getResources().getDisplayMetrics().density+.5f); }

    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView label(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences prefs=getSharedPreferences("znayka_profile",MODE_PRIVATE);
        grade=Math.max(1,Math.min(11,prefs.getInt("selected_grade",prefs.getInt("grade",1))));
        variant=prefs.getString(TatarProgramProfile.KEY,TatarProgramProfile.NATIVE_RUSSIAN);
        subject=getIntent().getStringExtra("subject");
        if(subject==null || !subject.toLowerCase(java.util.Locale.ROOT).contains("татар")) {
            subject="Татарский язык";
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16),dp(10),dp(16),dp(12));
        setContentView(root);

        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);
        back.setText("‹");
        back.setTextSize(24);
        back.setAllCaps(false);
        back.setTextColor(INK);
        back.setBackground(shape(Color.WHITE,13));
        top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(44)));
        back.setOnClickListener(v->finish());
        TextView title=label("Тренажёр татарского языка",18,INK,true);
        title.setPadding(dp(12),0,0,0);
        top.addView(title,new LinearLayout.LayoutParams(0,dp(44),1));
        root.addView(top);

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(false);
        list=new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0,dp(12),0,dp(18));
        scroll.addView(list);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        String display=TatarProgramProfile.NATIVE_TATAR.equals(variant)
                ? (subject.toLowerCase(java.util.Locale.ROOT).contains("литератур") ? "ТАТАР ӘДӘБИЯТЫ" : "ТАТАР ТЕЛЕ")
                : TatarProgramProfile.displaySubject(subject,variant).toUpperCase(java.util.Locale.ROOT);
        list.addView(label("КЛАСС "+grade+"  •  "+display,11,BLUE,true));
        TextView intro=label("Выбирай тему: откроется отдельный урок с объяснением, правилом, примером и упражнениями.",13,MUTED,false);
        intro.setGravity(Gravity.TOP);
        intro.setPadding(0,dp(7),0,dp(12));
        list.addView(intro);

        int added=0;
        String[] topics=TatarLessonCatalog.topicTitles(grade,subject,variant);
        for(String topic:topics) {
            LessonContentCatalog.Lesson lesson=TatarLessonCatalog.get(grade,subject,topic,variant);
            if(lesson==null) continue;
            LinearLayout card=new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(15),dp(14),dp(15),dp(14));
            card.setBackground(shape(Color.WHITE,17));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
            cp.bottomMargin=dp(10);
            list.addView(card,cp);
            card.addView(label("ТЕМА УРОКА",10,BLUE,true));
            TextView heading=label(topic,16,INK,true);
            heading.setPadding(0,dp(6),0,dp(5));
            card.addView(heading);
            TextView objective=label(lesson.objective,12,MUTED,false);
            objective.setGravity(Gravity.TOP);
            card.addView(objective);
            Button open=new Button(this);
            open.setText("Открыть урок  →");
            open.setAllCaps(false);
            open.setTextSize(13);
            open.setTextColor(Color.WHITE);
            open.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            open.setBackground(shape(BLUE,13));
            open.setContentDescription("Открыть урок: "+topic);
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(46));
            bp.topMargin=dp(10);
            card.addView(open,bp);
            open.setOnClickListener(v->{
                Intent i=new Intent(this,LessonActivity.class);
                i.putExtra("lesson_subject",subject);
                i.putExtra("lesson_topic",topic);
                i.putExtra("lesson_grade",grade);
                startActivity(i);
            });
            added++;
        }

        if(added==0) {
            LinearLayout empty=new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setPadding(dp(16),dp(16),dp(16),dp(16));
            empty.setBackground(shape(Color.WHITE,17));
            list.addView(empty);
            empty.addView(label("Материалы готовятся",17,INK,true));
            TextView body=label("Для "+grade+" класса и выбранного варианта пока нет подготовленных уроков по этому предмету. Общие шаблоны вместо учебного материала не показываем.",13,MUTED,false);
            body.setGravity(Gravity.TOP);
            body.setPadding(0,dp(8),0,0);
            empty.addView(body);
        }

        LinearLayout notice=new LinearLayout(this);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setPadding(dp(13),dp(12),dp(13),dp(12));
        notice.setBackground(shape(0xfffff5e5,14));
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);
        np.topMargin=dp(5);
        list.addView(notice,np);
        notice.addView(label("РЕДАКЦИОННАЯ ПРОВЕРКА",10,0xff95621c,true));
        TextView note=label("Материалы татарского языка и литературы должны пройти проверку учителем-предметником перед публикацией.",12,INK,false);
        note.setGravity(Gravity.TOP);
        note.setPadding(0,dp(5),0,0);
        notice.addView(note);
    }
}
