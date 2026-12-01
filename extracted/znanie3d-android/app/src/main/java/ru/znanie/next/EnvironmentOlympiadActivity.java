package ru.znanie.next;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class EnvironmentOlympiadActivity extends Activity {
 private static final int INK=Color.rgb(35,49,72), MUTED=Color.rgb(112,126,148), BLUE=Color.rgb(53,105,220), GREEN=Color.rgb(36,151,105);
 private LinearLayout root; private SharedPreferences prefs;
 private final List<Question> bank=new ArrayList<>(), session=new ArrayList<>();
 private final List<String> mistakes=new ArrayList<>(); private int index,score; private boolean answered;
 private static final class Question {
  final String topic,prompt,answer,explanation; final String[] wrong;
  Question(String t,String p,String a,String e,String...w){topic=t;prompt=p;answer=a;explanation=e;wrong=w;}
 }
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("everest_environment",MODE_PRIVATE);
  getWindow().setStatusBarColor(Color.rgb(247,249,253));getWindow().setNavigationBarColor(Color.WHITE);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  buildBank();showStart();}
 private void buildBank(){
        add("Природа", "Что относится к неживой природе?", "Гранит", "Гранит — горная порода, он не растёт и не размножается.", "Берёза", "Гриб", "Бабочка");
        add("Природа", "Какой признак характерен для живых организмов?", "Они растут и развиваются", "Живые организмы растут, питаются, дышат и размножаются.", "Они всегда неподвижны", "Они сделаны из камня", "Они не меняются");
        add("Растения", "Какое растение относится к хвойным?", "Ель", "У ели вместо широких листьев — хвоинки, а семена развиваются в шишках.", "Берёза", "Клён", "Одуванчик");
        add("Растения", "Какая часть растения поглощает воду из почвы?", "Корень", "Корни удерживают растение в почве и всасывают воду с растворёнными веществами.", "Цветок", "Плод", "Лист");
        add("Растения", "Для чего большинству растений нужен свет?", "Для образования питательных веществ", "На свету в зелёных частях растения происходит фотосинтез.", "Чтобы корни двигались", "Чтобы почва твердела", "Чтобы семена стали камнями");
        add("Растения", "Какое растение обычно опыляется ветром?", "Берёза", "У берёзы мелкие цветки в серёжках; пыльцу переносит ветер.", "Яблоня", "Шиповник", "Клевер");
        add("Грибы", "Почему нельзя пробовать незнакомые грибы?", "Среди них могут быть ядовитые", "Ядовитые грибы иногда похожи на съедобные и вызывают тяжёлое отравление.", "Все грибы горькие", "Грибы не живые", "Ядовитые грибы светятся");
        add("Животные", "К какой группе относится лягушка?", "Земноводные", "Земноводные связаны и с водой, и с сушей; их кожа обычно влажная.", "Пресмыкающиеся", "Птицы", "Насекомые");
        add("Животные", "Чем дышат взрослые рыбы?", "Жабрами", "Жабры извлекают растворённый в воде кислород.", "Лёгкими", "Перьями", "Только кожей");
        add("Животные", "Какой признак характерен для птиц?", "Тело покрыто перьями", "Перья — главный внешний признак птиц; передние конечности обычно превращены в крылья.", "Шесть ног", "Жабры", "Усы вместо конечностей");
        add("Животные", "Кто из перечисленных — млекопитающее?", "Дельфин", "Дельфин дышит лёгкими, рождает детёнышей и выкармливает их молоком.", "Акула", "Осьминог", "Карась");
        add("Животные", "Какое животное может впадать в зимнюю спячку?", "Ёж", "В холодный период ёж может впадать в зимнюю спячку, экономя энергию.", "Ласточка", "Лось", "Сова");
        add("Питание", "Кто является растительноядным животным?", "Заяц", "Заяц питается травой, побегами, корой и другими частями растений.", "Волк", "Ястреб", "Лиса");
        add("Питание", "Как называется связь, показывающая, кто кем питается?", "Пищевая цепь", "Пищевая цепь показывает передачу вещества и энергии между организмами.", "Круговорот воды", "План местности", "Смена сезонов");
        add("Человек", "Какой орган перекачивает кровь по сосудам?", "Сердце", "Сердце работает как насос и обеспечивает движение крови по организму.", "Лёгкие", "Желудок", "Печень");
        add("Человек", "Для чего человеку нужны лёгкие?", "Для газообмена", "В лёгких кислород поступает в кровь, а углекислый газ удаляется при выдохе.", "Для переваривания пищи", "Для движения костей", "Для образования костей");
        add("Вода", "Как называется переход воды из жидкого состояния в газообразное?", "Испарение", "При испарении молекулы воды переходят с поверхности жидкости в воздух.", "Замерзание", "Плавление", "Конденсация");
        add("Вода", "Как называется превращение водяного пара в капли воды?", "Конденсация", "При охлаждении пар конденсируется; так появляются капли на холодном стекле.", "Испарение", "Горение", "Растворение");
        add("Погода", "Какой прибор измеряет температуру воздуха?", "Термометр", "Термометр показывает, насколько нагрет или охлаждён воздух.", "Барометр", "Флюгер", "Компас");
        add("Погода", "Что показывает флюгер?", "Направление ветра", "Флюгер поворачивается под действием ветра и указывает, откуда он дует.", "Температуру", "Количество осадков", "Давление");
        add("Космос", "Почему происходит смена дня и ночи?", "Земля вращается вокруг своей оси", "Освещённая Солнцем сторона Земли переживает день, противоположная — ночь.", "Луна закрывает Солнце ежедневно", "Солнце вращается вокруг Земли за сутки", "Земля останавливается ночью");
        add("Космос", "Какая звезда помогает найти направление на север?", "Полярная звезда", "Полярная звезда находится почти над Северным полюсом мира.", "Сириус", "Вега", "Бетельгейзе");
        add("Космос", "Как называется естественный спутник Земли?", "Луна", "Луна — естественный спутник Земли; она обращается вокруг нашей планеты.", "Марс", "Солнце", "Венера");
        add("Земля", "Как называется воображаемая линия вокруг середины Земли?", "Экватор", "Экватор делит Землю на Северное и Южное полушария.", "Меридиан", "Полярный круг", "Горизонт");
        add("Земля", "Как называется уменьшенное изображение поверхности Земли на плоскости?", "Карта", "На карте условными знаками изображают местность или всю поверхность Земли.", "Глобус", "Компас", "Термометр");
        add("Океаны", "Какой океан самый большой по площади?", "Тихий океан", "Тихий океан занимает наибольшую площадь среди океанов Земли.", "Атлантический", "Индийский", "Северный Ледовитый");
        add("Материки", "На каком материке находится пустыня Сахара?", "Африка", "Сахара расположена в северной части Африки.", "Австралия", "Южная Америка", "Антарктида");
        add("Природные зоны", "Какие растения широко распространены в тундре?", "Мхи и лишайники", "В суровых условиях тундры широко распространены мхи и лишайники, например ягель.", "Пальмы", "Баобабы", "Лианы");
        add("Природные зоны", "Какое дерево характерно для тайги?", "Ель", "Тайга — обширная зона хвойных лесов; в ней растут ель, сосна, пихта и лиственница.", "Пальма", "Саксаул", "Олива");
        add("Почва", "Как называется плодородный верхний слой земли?", "Почва", "В почве находятся перегной, минеральные частицы, вода и воздух.", "Гранит", "Лёд", "Стекло");
        add("Полезные ископаемые", "Какое полезное ископаемое образовалось из древних остатков растений?", "Каменный уголь", "Каменный уголь образовался из древней растительности за очень долгое время.", "Глина", "Гранит", "Песок");
        add("Экология", "Что помогает уменьшить количество мусора?", "Сортировка и переработка отходов", "Раздельный сбор позволяет повторно использовать часть материалов.", "Сжигание пластика во дворе", "Сброс мусора в реку", "Закапывание батареек в огороде");
        add("Экология", "Почему нельзя разорять птичьи гнёзда?", "Это вредит птицам и их потомству", "В гнезде могут быть яйца или птенцы; вмешательство снижает их шансы выжить.", "Птицы перестанут летать", "Гнёзда станут камнями", "Это ускорит рост деревьев");
        add("Безопасность", "Что сделать, если увидел незнакомый гриб?", "Не трогать и не пробовать его", "Даже похожие грибы могут быть опасными; собирать следует только знакомые виды со взрослым.", "Съесть маленький кусочек", "Дать попробовать животному", "Растереть и вдохнуть споры");
        add("Времена года", "Почему весной на деревьях распускаются почки?", "Становится теплее и начинается рост", "С увеличением тепла и света растения выходят из периода покоя.", "Почва исчезает", "Деревья перестают получать воду", "Зима становится длиннее");
        add("Ориентирование", "Какой прибор помогает определить стороны горизонта?", "Компас", "Магнитная стрелка компаса ориентируется примерно вдоль направления север—юг.", "Барометр", "Линейка", "Лупа");
        add("Материалы", "Из чего в основном делают бумагу?", "Из целлюлозных волокон", "Основу бумаги составляют растительные волокна, главным образом целлюлоза.", "Из гранита", "Из чистого стекла", "Из поваренной соли");
        add("Природные явления", "Как называется электрический разряд в атмосфере во время грозы?", "Молния", "Молния — мощный электрический разряд между облаками или облаком и землёй.", "Радуга", "Роса", "Туман");
        add("Природные явления", "Почему после дождя иногда появляется радуга?", "Свет преломляется и отражается в каплях воды", "Капли воды разделяют белый солнечный свет на цвета спектра.", "Облака окрашивают воздух", "Ветер смешивает цвета листьев", "Земля испускает цветные лучи");
 }
 private void add(String t,String p,String a,String e,String...w){bank.add(new Question(t,p,a,e,w));}
 private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
 private GradientDrawable shape(int c,int r,int s){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));if(s!=0)d.setStroke(dp(1),s);return d;}
 private TextView text(String v,int z,int c,boolean b){TextView t=new TextView(this);t.setText(v);t.setTextSize(z);t.setTextColor(c);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);if(b)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private Button button(String v){Button b=new Button(this);b.setText(v);b.setTextSize(16);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setPadding(dp(14),dp(10),dp(14),dp(10));b.setBackground(shape(BLUE,16,0));return b;}
 private void base(String title){root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(22),dp(20),dp(18));root.setBackgroundColor(Color.rgb(247,249,253));setContentView(root);
  root.addView(text("ЗНАЙКА • ЭВЕРЕСТ",12,BLUE,true));TextView h=text(title,25,INK,true);h.setPadding(0,dp(14),0,dp(10));root.addView(h);}
 private void showStart(){base("Окружающий мир");
  TextView intro=text("Подготовка к олимпиаде «Эверест»\n3–4 классы вместе",18,INK,true);intro.setPadding(0,dp(12),0,dp(18));root.addView(intro);
  root.addView(text("Тренировочные задания с объяснениями. После каждого ответа сразу разбираем правильное решение.",16,MUTED,false));
  TextView count=text("Заданий в первой версии: "+bank.size(),14,MUTED,false);count.setPadding(0,dp(18),0,dp(8));root.addView(count);
  root.addView(text("Пройдено тестов: "+prefs.getInt("tests",0)+"\nЛучший результат: "+prefs.getInt("best",0)+" из 10",15,INK,false));
  View gap=new View(this);root.addView(gap,new LinearLayout.LayoutParams(1,0,1));Button start=button("Начать тест");root.addView(start,new LinearLayout.LayoutParams(-1,dp(56)));start.setOnClickListener(v->startTest());}
 private void startTest(){session.clear();mistakes.clear();score=0;index=0;answered=false;List<Question> all=new ArrayList<>(bank);Collections.shuffle(all);session.addAll(all.subList(0,Math.min(10,all.size())));showQuestion();}
 private void showQuestion(){answered=false;Question q=session.get(index);base("Вопрос "+(index+1)+" из "+session.size());
  root.addView(text(q.topic.toUpperCase(),12,BLUE,true));TextView prompt=text(q.prompt,21,INK,true);prompt.setPadding(0,dp(16),0,dp(20));root.addView(prompt);
  List<String> options=new ArrayList<>();options.add(q.answer);Collections.addAll(options,q.wrong);Collections.shuffle(options);
  for(String option:options){Button choice=button(option);choice.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);root.addView(choice,lp);choice.setOnClickListener(v->answer(q,option));}
  TextView progress=text("Правильных ответов: "+score,13,MUTED,false);progress.setPadding(0,dp(12),0,0);root.addView(progress);}
 private void answer(Question q,String selected){if(answered)return;answered=true;boolean right=q.answer.equals(selected);if(right)score++;else mistakes.add(q.prompt+"\nВаш ответ: "+selected+"\nПравильно: "+q.answer);
  base(right?"Верно!":"Неверно");TextView a=text("Правильный ответ: "+q.answer,19,right?GREEN:BLUE,true);a.setPadding(0,dp(10),0,dp(16));root.addView(a);
  TextView e=text(q.explanation,17,INK,false);e.setPadding(dp(14),dp(14),dp(14),dp(14));e.setBackground(shape(Color.WHITE,16,0));root.addView(e);
  TextView s=text("Счёт: "+score+" из "+session.size(),14,MUTED,false);s.setPadding(0,dp(18),0,dp(12));root.addView(s);
  View gap=new View(this);root.addView(gap,new LinearLayout.LayoutParams(1,0,1));Button next=button(index+1<session.size()?"Следующий вопрос":"Результат");root.addView(next,new LinearLayout.LayoutParams(-1,dp(56)));next.setOnClickListener(v->{index++;if(index<session.size())showQuestion();else showResult();});}
 private void showResult(){int best=Math.max(score,prefs.getInt("best",0));prefs.edit().putInt("tests",prefs.getInt("tests",0)+1).putInt("best",best).apply();base("Тест завершён");
  TextView r=text(score+" из "+session.size(),34,BLUE,true);r.setGravity(Gravity.CENTER);root.addView(r,new LinearLayout.LayoutParams(-1,dp(90)));
  root.addView(text(score>=8?"Отличный результат!":score>=5?"Хорошая работа! Повтори сложные вопросы.":"Не сдавайся — попробуй ещё раз.",17,INK,false));
  TextView w=text("Ошибок: "+mistakes.size(),15,MUTED,false);w.setPadding(0,dp(14),0,dp(8));root.addView(w);
  for(String m:mistakes){TextView item=text(m,14,INK,false);item.setPadding(dp(12),dp(10),dp(12),dp(10));item.setBackground(shape(Color.WHITE,12,0));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(7);root.addView(item,lp);}
  View gap=new View(this);root.addView(gap,new LinearLayout.LayoutParams(1,0,1));Button again=button("Ещё один тест");root.addView(again,new LinearLayout.LayoutParams(-1,dp(54)));again.setOnClickListener(v->startTest());
  Button home=button("На главный экран");home.setBackground(shape(GREEN,16,0));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(50));hp.topMargin=dp(8);root.addView(home,hp);home.setOnClickListener(v->showStart());}
 @Override public void onBackPressed(){if(session.isEmpty())super.onBackPressed();else showStart();}
}