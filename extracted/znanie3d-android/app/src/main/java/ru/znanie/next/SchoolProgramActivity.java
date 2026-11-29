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
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Grade-aware school curriculum hub with lesson explanations, examples and mastery checks. */
public final class SchoolProgramActivity extends Activity {
    private static final int BLUE=0xff5876df, INK=0xff263650, MUTED=0xff74829a, BG=0xfff5f8ff;
    private static final String[] SUBJECTS={
      "Математика","Русский язык","Литературное чтение","Окружающий мир","Татарский язык","Татарская литература",
      "Литература","История","География","Биология","Информатика","Алгебра","Геометрия","Физика","Химия","Обществознание"
    };
    private static final String[][] TOPICS={
      {"Числа до 20 • сложение и вычитание","Звуки и буквы • слоги и ударение","Сказка и рассказ • герои и события","Времена года • растения и животные","Приветствие • семья • цвета","Татарские сказки • герои"},
      {"Числа до 100 • таблица умножения","Состав слова • корень и однокоренные слова","Главная мысль текста • план рассказа","Вода, воздух и почва • свойства","Семья • школа • простые диалоги","Стихи и небольшие рассказы на татарском"},
      {"Трёхзначные числа • умножение и деление","Части речи • имя существительное и глагол","Басня • мораль и выразительное чтение","Органы растений • круговорот воды","Время и даты • описание предметов","Татарские писатели • тема и идея"},
      {"Доли и дроби • площадь и периметр","Падежи • части речи • орфограммы","Сравнение героев • характеристика","Природные зоны • организм человека","Текст • диалог • грамматические формы","Татарская литература • жанры"},
      {"Натуральные числа • делимость","Морфемика • орфография • имя существительное","Мифы и фольклор • жанры","Древний мир • первые цивилизации","План местности • масштаб • стороны горизонта","Клетка • царства живой природы","Алгоритмы и исполнители"},
      {"Обыкновенные дроби • отношения","Имя прилагательное • местоимение • глагол","Литературные жанры • сюжет и композиция","Средние века • история родного края","Материки и океаны • географические координаты","Растения • фотосинтез • экосистемы","Информация • кодирование • циклы"},
      {"Рациональные числа • пропорции","Причастие • деепричастие • сложное предложение","Лирика • средства выразительности","История Нового времени","Атмосфера • климат • природные зоны","Клетка • ткани • систематика","Линейные уравнения • алгоритмы","Алгебра • уравнения и функции","Геометрия • треугольники","Физика • движение и силы","Химия • атомы и формулы"},
      {"Линейные функции • системы уравнений","Сложные предложения • пунктуация","Литературные направления • анализ текста","История России XVIII–XIX веков","Население • хозяйство • регионы","Анатомия • органы и системы","Программирование • массивы","Алгебра • квадратные уравнения","Геометрия • окружность и площади","Физика • давление и энергия","Химия • атомы и формулы"},
      {"Квадратные функции • неравенства","Сложноподчинённые предложения • нормы речи","Проза XIX–XX веков • авторская позиция","История России XX века","Экономическая география • ресурсы","Генетика • наследственность • эволюция","Алгоритмы • структуры данных","Алгебра • прогрессии и функции","Геометрия • векторы и окружность","Физика • электричество и оптика","Химия • реакции и растворы","Обществознание • право и экономика"},
      {"Тригонометрия • производная","Нормы русского литературного языка • сочинение","Литература XIX века • анализ произведения","История России и мира • реформы и революции","Глобальные процессы • мировое хозяйство","Генетика • клеточный метаболизм","Программирование • функции и рекурсия","Алгебра • тригонометрические уравнения","Геометрия • стереометрия","Физика • механика и молекулярная физика","Химия • строение вещества"},
      {"Производная • интеграл • вероятность","Сочинение • аргументация • сложные нормы","Литература XX века • интерпретация текста","История современного мира • исторический анализ","Геополитика • устойчивое развитие","Экология • эволюция • биотехнологии","Алгоритмы • базы данных • информационная безопасность","Алгебра • параметры и вероятность","Геометрия • объёмы и координаты","Физика • электродинамика и квантовые явления","Химия • органические вещества","Обществознание • политика и право"}
    };
    private SharedPreferences prefs;
    private int grade;
    private LinearLayout page, gradeRow;
    private TextView header;
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("znayka_profile",MODE_PRIVATE);grade=Math.max(1,Math.min(11,prefs.getInt("grade",prefs.getInt("selected_grade",1))));getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(Color.WHITE);render();}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void render(){
      LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(10),dp(16),dp(10));root.setBackgroundColor(BG);setContentView(root);
      LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);Button back=new Button(this);back.setText("‹");back.setTextSize(24);back.setBackground(shape(Color.WHITE,14));top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(44)));back.setOnClickListener(v->finish());
      TextView title=label("Школьная программа",19,INK,true);title.setPadding(dp(12),0,0,0);top.addView(title);root.addView(top);
      header=label("Учебный маршрут от 1-го до 11-го класса",12,MUTED,false);header.setPadding(dp(4),dp(8),dp(4),dp(10));root.addView(header);
      HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);gradeRow=new LinearLayout(this);gradeRow.setOrientation(LinearLayout.HORIZONTAL);hs.addView(gradeRow);root.addView(hs);renderGrades();
      ScrollView sc=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(0,dp(12),0,dp(18));sc.addView(page);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));renderSubjects();
    }
    private void renderGrades(){
      gradeRow.removeAllViews();
      for(int g=1;g<=11;g++){final int value=g;Button b=new Button(this);b.setText(""+g);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(g==grade?Color.WHITE:INK);b.setBackground(shape(g==grade?BLUE:Color.WHITE,13));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(44));p.rightMargin=dp(7);gradeRow.addView(b,p);b.setOnClickListener(v->{grade=value;prefs.edit().putInt("grade",grade).apply();renderGrades();renderSubjects();});}
    }
    private void renderSubjects(){
      page.removeAllViews();header.setText("Класс "+grade+" • темы и уроки только этого класса");
      int band=grade<=4?0:grade<=6?1:grade<=9?2:3;
      String[] names=band==0?new String[]{"Математика","Русский язык","Литературное чтение","Окружающий мир","Татарский язык","Татарская литература"}:
        band==1?new String[]{"Математика","Русский язык","Литература","История","География","Биология","Татарский язык","Татарская литература","Информатика"}:
        band==2?new String[]{"Алгебра","Геометрия","Русский язык","Литература","История","География","Биология","Физика","Химия","Информатика","Татарский язык","Татарская литература"}:
        new String[]{"Алгебра","Геометрия","Русский язык","Литература","История","География","Биология","Физика","Химия","Информатика","Обществознание","Татарский язык","Татарская литература"};
      for(String subject:names){
        String topic=findTopic(subject,band);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(15),dp(13),dp(15),dp(13));card.setBackground(shape(Color.WHITE,18));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);page.addView(card,cp);
        card.addView(label("КЛАСС "+grade+"  •  ПРЕДМЕТ",10,BLUE,true));TextView h=label(subject,16,INK,true);h.setPadding(0,dp(5),0,dp(3));card.addView(h);card.addView(label(topic,12,MUTED,false));
        Button open=new Button(this);open.setText("Открыть урок  →");open.setAllCaps(false);open.setTextColor(Color.WHITE);open.setBackground(shape(BLUE,13));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(44));bp.topMargin=dp(10);card.addView(open,bp);open.setOnClickListener(v->lesson(subject,topic));
      }
      TextView note=label("Программа — учебный маршрут-основа. Конкретный календарный план и глубину тем нужно сверять с действующей программой школы и региона.",11,MUTED,false);note.setPadding(dp(5),dp(8),dp(5),dp(8));page.addView(note);
    }
    private String findTopic(String subject,int band){
      for(int i=0;i<TOPICS[band].length;i++){String t=TOPICS[band][i];if(t.startsWith(subject+" ")||t.startsWith(subject+" •")||t.startsWith(subject+" —"))return t;}
      // Select a topic from the relevant grade band by subject name, with safe fallback.
      if(subject.equals("Математика"))return TOPICS[band][0];
      if(subject.equals("Русский язык"))return TOPICS[band][1];
      if(subject.equals("Литература")||subject.equals("Литературное чтение"))return TOPICS[band][2];
      if(subject.equals("История"))return TOPICS[band][3];
      if(subject.equals("География"))return TOPICS[band][4];
      if(subject.equals("Биология"))return TOPICS[band][5];
      if(subject.equals("Информатика"))return TOPICS[band][6];
      if(subject.equals("Алгебра"))return TOPICS[band][7];
      if(subject.equals("Геометрия"))return TOPICS[band][8];
      if(subject.equals("Физика"))return TOPICS[band][9];
      if(subject.equals("Химия"))return TOPICS[band][10];
      if(subject.contains("Татар"))return "Татарский язык и литература • грамматика, чтение и культура";
      if(subject.equals("Окружающий мир"))return "Природа, человек и окружающий мир • наблюдения и опыты";
      return "Основные темы и практические задания по предмету";
    }
    private void lesson(String subject,String topic){
      String explanation="Сегодня изучаем тему: "+topic+". Сначала прочитай правило, затем разберись с примером и выполни проверочное задание. Материал относится к "+grade+" классу.";
      String example=subject.contains("Матем")||subject.contains("Алгебра")?"Пример: выпиши условие, выбери действие, реши по шагам и проверь обратным действием.":subject.contains("Рус")?"Пример: найди орфограмму, подбери проверочное слово и объясни написание.":"Пример: определи ключевое понятие, объясни его своими словами и приведи пример.";
      String check="Проверка усвоения: объясни основное правило и реши одно новое задание без подсказки.";
      new AlertDialog.Builder(this).setTitle(subject+" • "+grade+" класс").setMessage(explanation+"\n\nПРИМЕР\n"+example+"\n\nПРОВЕРКА\n"+check)
       .setPositiveButton("К игровому тренажёру",(d,w)->launchGame(subject))
       .setNegativeButton("Понятно",null).show();
    }
    private void launchGame(String s){
      String game=null;
      if(s.contains("Алгебра")||s.contains("Матем")){startActivity(new Intent(this,AlgebraBalanceActivity.class));return;}
      if(s.contains("Рус")||s.contains("Татар"))game="language";
      else if(s.contains("Биолог"))game="biology";
      else if(s.contains("Географ"))game="geography";
      else if(s.contains("Истор"))game="history";
      else if(s.contains("Информ"))game="informatics";
      else if(s.contains("Физ")||s.contains("Хим")||s.contains("Окружа"))game="science";
      if(game!=null){Intent i=new Intent(this,GameWorldActivity.class);i.putExtra("game",game);startActivity(i);}
      else new AlertDialog.Builder(this).setMessage("Для этого предмета следующий интерактивный тренажёр будет добавлен в отдельном обновлении.").setPositiveButton("Хорошо",null).show();
    }
}
