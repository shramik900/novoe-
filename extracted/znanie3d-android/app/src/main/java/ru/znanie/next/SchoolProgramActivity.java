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
    private LinearLayout page, gradeRow;
    private TextView header;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("znayka_profile",MODE_PRIVATE);
        grade=Math.max(1,Math.min(11,prefs.getInt("grade",prefs.getInt("selected_grade",1))));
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
        TextView title=label("Школьная программа",19,INK,true);title.setPadding(dp(12),0,0,0);top.addView(title);root.addView(top);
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
            final int value=g;Button b=new Button(this);b.setText(""+g);b.setAllCaps(false);b.setTextSize(14);
            b.setTextColor(g==grade?Color.WHITE:INK);b.setBackground(shape(g==grade?BLUE:Color.WHITE,13));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(44));p.rightMargin=dp(7);gradeRow.addView(b,p);
            b.setOnClickListener(v->{grade=value;prefs.edit().putInt("grade",grade).apply();renderGrades();renderSubjects();});
        }
    }
    private void renderSubjects(){
        page.removeAllViews();header.setText("Класс "+grade+" • темы и уроки только этого класса");
        for(String subject:CurriculumCatalog.subjects(grade)){
            String[] topics=CurriculumCatalog.topics(grade,subject);
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(15),dp(13),dp(15),dp(13));card.setBackground(shape(Color.WHITE,18));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);page.addView(card,cp);
            card.addView(label("КЛАСС "+grade+"  •  УЧЕБНЫЙ ПРЕДМЕТ",10,BLUE,true));
            TextView h=label(subject,16,INK,true);h.setPadding(0,dp(5),0,dp(3));card.addView(h);
            card.addView(label(topics.length+" тематических разделов • уроки • примеры • практика",12,MUTED,false));
            Button open=new Button(this);open.setText("Открыть темы  →");open.setAllCaps(false);
            open.setTextColor(Color.WHITE);open.setBackground(shape(BLUE,13));
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(44));bp.topMargin=dp(10);card.addView(open,bp);
            open.setOnClickListener(v->showTopics(subject,topics));
        }
        TextView note=label(CurriculumCatalog.sourceNote(grade)+
          " Тематическая карта ещё проходит предметную сверку; региональные и профильные варианты уточняются по учебному плану.",11,MUTED,false);
        note.setPadding(dp(5),dp(8),dp(5),dp(8));page.addView(note);
    }
    private void showTopics(String subject,String[] topics){
        new AlertDialog.Builder(this).setTitle(subject+" • "+grade+" класс")
          .setItems(topics,(d,which)->lesson(subject,topics[which])).setNegativeButton("Закрыть",null).show();
    }
    private void lesson(String subject,String topic){
        LessonContentCatalog.Lesson lesson=LessonContentCatalog.get(grade,subject,topic);
        new AlertDialog.Builder(this).setTitle(subject+" • "+grade+" класс")
          .setMessage(lesson.render(subject,topic,grade))
          .setPositiveButton("Открыть 3D-практику",(d,w)->launchGame(subject,topic))
          .setNegativeButton("Закрыть",null).show();
    }
    private void launchGame(String s,String topic){
        String game=null;
        if(s.contains("Алгебра")&&topic.toLowerCase(java.util.Locale.ROOT).contains("линейные уравнения")){Intent i=new Intent(this,AlgebraBalanceActivity.class);i.putExtra("lesson_subject",s);i.putExtra("lesson_topic",topic);i.putExtra("lesson_grade",grade);startActivity(i);return;}
        if(s.contains("Математика")||s.contains("Алгебра")){new AlertDialog.Builder(this).setMessage("Для этой темы ещё не готов отдельный 3D-тренажёр. Не подменяем его несоответствующей игрой.") .setPositiveButton("Понятно",null).show();return;}
        if(s.contains("Рус")||s.contains("Татар"))game="language";
        else if(s.contains("Биолог"))game="biology";
        else if(s.contains("Географ"))game="geography";
        else if(s.contains("Истор"))game="history";
        else if(s.contains("Информ"))game="informatics";
        else if(s.contains("Физ")||s.contains("Хим")||s.contains("Окружа")||s.contains("Естеств"))game="science";
        else if(s.contains("Литератур")||s.contains("Чтение"))game="language";
        else if(s.contains("Технолог"))game="informatics";
        if(game!=null){Intent i=new Intent(this,GameWorldActivity.class);i.putExtra("game",game);i.putExtra("lesson_subject",s);i.putExtra("lesson_topic",topic);i.putExtra("lesson_grade",grade);startActivity(i);}
        else new AlertDialog.Builder(this).setMessage("Интерактивный тренажёр для этого предмета будет добавлен отдельно.")
          .setPositiveButton("Хорошо",null).show();
    }
}
