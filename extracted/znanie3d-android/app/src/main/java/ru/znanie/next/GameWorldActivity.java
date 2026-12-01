package ru.znanie.next;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Six subject-specific learning worlds: real OpenGL ES geometry plus answer-checked gameplay. */
public final class GameWorldActivity extends Activity {
    private static final int INK=0xff24334f, MUTED=0xff71809a, BLUE=0xff5876df, BG=0xfff5f8ff;
    private String mode, lessonSubject, lessonTopic;
    private int round=0, correct=0, grade=1;
    private GLSurfaceView gl;
    private WorldRenderer worldRenderer;
    private float lastTouchX;
    private LinearLayout root, choices;
    private TextView prompt, feedback, score;
    private SharedPreferences prefs;
    private boolean wordMode;
    private boolean mechanicCompleted=false;
    private boolean topicMechanic=false;
    private int mechanicRound=0;
    private String mechanicTitle, mechanicInstruction;
    private StringBuilder builtWord=new StringBuilder();

    private static final class Task {
        final String prompt, answer, explanation;
        final String[] choices;
        Task(String p,String a,String e,String... c){prompt=p;answer=a;explanation=e;choices=c;}
    }
    private static final Task[][] TASKS={
        {new Task("Собери слово из частей: СНЕ + ГО","СНЕГО","СНЕГО — правильный порядок частей слова.","СНЕ","ГО","ГИ","СО"),
         new Task("Собери слово с приставкой ПРИ-","ПРИБЕЖАТЬ","ПРИ + БЕЖАТЬ = ПРИБЕЖАТЬ. При- здесь обозначает приближение.","ПРИ","БЕЖАТЬ","ПРЕ","РАЗ"),
         new Task("Собери корень слова «лесной»","ЛЕС","Корень слова «лесной» — ЛЕС.","Л","Е","С","И")},
        {new Task("Что произойдёт со льдом при нагревании?","РАСТАЕТ","При нагревании лёд плавится и превращается в воду.","РАСТАЕТ","ЗАМЁРЗНЕТ","ИСПАРИТСЯ СРАЗУ","НЕ ИЗМЕНИТСЯ"),
         new Task("Как разделить смесь песка и воды?","ФИЛЬТРОВАНИЕ","Песок задерживается фильтром, вода проходит через него.","ФИЛЬТРОВАНИЕ","ЗАМЕРЗАНИЕ","МАГНИТ","ГОРЕНИЕ"),
         new Task("Какой газ выделяется при реакции соды с уксусом?","УГЛЕКИСЛЫЙ ГАЗ","При реакции выделяется углекислый газ CO₂.","КИСЛОРОД","ВОДОРОД","УГЛЕКИСЛЫЙ ГАЗ","АЗОТ")},
        {new Task("Какая часть клетки управляет её работой?","ЯДРО","Ядро хранит наследственную информацию и управляет процессами клетки.","ЯДРО","МЕМБРАНА","ВАКУОЛЬ","ЦИТОПЛАЗМА"),
         new Task("Что поглощает воду из почвы?","КОРЕНЬ","Корень всасывает воду и минеральные вещества.","ЛИСТ","ЦВЕТОК","КОРЕНЬ","ПЛОД"),
         new Task("Где происходит фотосинтез?","ХЛОРОПЛАСТЫ","В хлоропластах содержится хлорофилл и идёт фотосинтез.","МИТОХОНДРИИ","ХЛОРОПЛАСТЫ","ЯДРО","РИБОСОМЫ")},
        {new Task("Какая линия делит Землю на Северное и Южное полушария?","ЭКВАТОР","Экватор имеет географическую широту 0 градусов.","МЕРИДИАН","ЭКВАТОР","ТРОПИК","ПОЛЯРНЫЙ КРУГ"),
         new Task("Какой океан самый большой?","ТИХИЙ","Тихий океан — крупнейший по площади.","АТЛАНТИЧЕСКИЙ","ИНДИЙСКИЙ","ТИХИЙ","СЕВЕРНЫЙ ЛЕДОВИТЫЙ"),
         new Task("Как называется угол между направлением на север и направлением на объект?","АЗИМУТ","Азимут отсчитывают по часовой стрелке от направления на север.","МАСШТАБ","ШИРОТА","АЗИМУТ","ДОЛГОТА")},
        {new Task("Расположи события: что было раньше?","ДРЕВНИЙ ЕГИПЕТ","Цивилизация Древнего Египта возникла задолго до Средневековья.","ДРЕВНИЙ ЕГИПЕТ","СРЕДНЕВЕКОВЫЕ ЗАМКИ","ПРОМЫШЛЕННАЯ РЕВОЛЮЦИЯ","ПОЛЁТ В КОСМОС"),
         new Task("В каком веке началось правление Петра I?","XVII ВЕК","Пётр I родился в 1672 году и начал самостоятельное правление в конце XVII века.","XV ВЕК","XVI ВЕК","XVII ВЕК","XIX ВЕК"),
         new Task("Что является историческим источником?","ЛЕТОПИСЬ","Летопись — письменный источник о событиях прошлого.","КОМПАС","ТЕРМОМЕТР","ЛЕТОПИСЬ","КАЛЬКУЛЯТОР")},
        {new Task("Какой алгоритм приведёт робота на 2 клетки вперёд?","ВПЕРЁД, ВПЕРЁД","Команда движения повторяется два раза.","НАЛЕВО, ВПРАВО","ВПЕРЁД, ВПЕРЁД","НАЗАД, НАЗАД","СТОП, СТОП"),
         new Task("Сколько комбинаций дают 3 двоичных бита?","8","Количество комбинаций равно 2 в степени числа бит: 2³ = 8.","3","6","8","16"),
         new Task("Что такое цикл в программе?","ПОВТОРЕНИЕ КОМАНД","Цикл повторяет блок команд заданное число раз или пока условие истинно.","ОШИБКА","ПОВТОРЕНИЕ КОМАНД","ПЕРЕМЕННАЯ","КОММЕНТАРИЙ")}
    };
    private static final String[] MODES={"language","science","biology","geography","history","informatics"};
    private static final String[] TITLES={"Конструктор слов","Лаборатория открытий","Древо жизни","Глобус-экспедиция","Машина времени","Робот-алгоритм"};
    private static final String[] SUBS={"Собери слово, проверяй орфограммы и открывай новые уровни","Проводите безопасные виртуальные опыты и объясняйте результат","Исследуй клетку, органы и системы живых организмов","Вращай планету и находи географические объекты","Собирай временную шкалу и устанавливай причины событий","Составляй команды, запускай робота и отлаживай алгоритмы"};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        mode=getIntent().getStringExtra("game"); if(mode==null)mode="science";
        lessonSubject=getIntent().getStringExtra("lesson_subject");
        lessonTopic=getIntent().getStringExtra("lesson_topic");
        topicMechanic=getIntent().getBooleanExtra("topic_mechanic",false);
        mechanicRound=Math.max(0,Math.min(2,getIntent().getIntExtra("mechanic_round",0)));
        mechanicTitle=getIntent().getStringExtra("mechanic_title");
        mechanicInstruction=getIntent().getStringExtra("mechanic_instruction");
        int requestedGrade=getIntent().getIntExtra("lesson_grade",0);
        int idx=indexOf(mode); if(idx<0)idx=1;
        prefs=getSharedPreferences("znayka_profile",MODE_PRIVATE);
        grade=requestedGrade>0?requestedGrade:prefs.getInt("grade",prefs.getInt("selected_grade",1));
        grade=Math.max(1,Math.min(11,grade));
        wordMode="language".equals(mode);
        buildScreen(idx);
    }
    private int indexOf(String s){if("chemistry".equals(s))return 1;for(int i=0;i<MODES.length;i++)if(MODES[i].equals(s))return i;return -1;}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void gap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private void buildScreen(int idx){
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(Color.WHITE);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(10),dp(16),dp(10));root.setBackgroundColor(BG);setContentView(root);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("‹");back.setTextSize(25);back.setBackground(bg(Color.WHITE,14));top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(44)));back.setOnClickListener(v->finish());
        TextView title=text(TITLES[idx],19,INK,true);title.setPadding(dp(12),0,0,0);top.addView(title,new LinearLayout.LayoutParams(0,dp(46),1));
        top.addView(text("КЛАСС "+grade,10,BLUE,true));root.addView(top);
        TextView subtitle=text(SUBS[idx]+(lessonTopic==null?"":"\\nТЕМА УРОКА: "+lessonTopic),12,MUTED,false);subtitle.setPadding(dp(3),dp(6),dp(3),dp(6));root.addView(subtitle);
        Button adventureVoice = new Button(this);
        adventureVoice.setText("🔊  Голос приключений — Kore");
        adventureVoice.setAllCaps(false);
        adventureVoice.setTextColor(Color.WHITE);
        adventureVoice.setBackground(bg(BLUE, 13));
        root.addView(adventureVoice, new LinearLayout.LayoutParams(-1, dp(44)));
        adventureVoice.setOnClickListener(v -> VoicePlayback.speak(this,
            "Добро пожаловать в мир приключений! Исследуй локацию, выполняй задания и открывай новые знания!",
            "adventure_kore", "ru", error -> {
                if (error != null) Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }));
        gl=new GLSurfaceView(this);gl.setEGLContextClientVersion(2);worldRenderer=new WorldRenderer(idx);gl.setRenderer(worldRenderer);gl.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        gl.setOnTouchListener((view,event)->{
            if(event.getAction()==MotionEvent.ACTION_DOWN){lastTouchX=event.getX();return true;}
            if(event.getAction()==MotionEvent.ACTION_MOVE){float x=event.getX();worldRenderer.userRotation+=(x-lastTouchX)*0.55f;lastTouchX=x;return true;}
            return true;
        });
        gl.setBackground(bg(0xffe9f1ff,22));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,dp(205));gp.topMargin=dp(8);root.addView(gl,gp);
        gap(root,8);
        score=text("⭐ "+correct+"  •  Уровень "+(round+1)+"/3",12,BLUE,true);root.addView(score);
        prompt=text("",16,INK,true);prompt.setPadding(dp(4),dp(9),dp(4),dp(10));root.addView(prompt);
        choices=new LinearLayout(this);choices.setOrientation(LinearLayout.VERTICAL);ScrollView gameScroll=new ScrollView(this);gameScroll.setFillViewport(false);gameScroll.addView(choices);root.addView(gameScroll,new LinearLayout.LayoutParams(-1,0,1));
        feedback=text("Выбери действие — модель отреагирует на твой ответ.",12,MUTED,false);feedback.setPadding(dp(4),dp(8),dp(4),dp(8));root.addView(feedback);
        showTask();
    }
    private Task task(){return TASKS[indexOf(mode)][(topicMechanic?mechanicRound:round)%3];}
    private void showTask(){
        if(round>=3){finishLevel();return;}
        Task t=task();
        score.setText("⭐ "+correct+"  •  Прогресс "+round+"/3");
        choices.removeAllViews();
        if(topicMechanic && !wordMode){
            mechanicCompleted=false;
            prompt.setText(mechanicTitle==null?GameMechanicsPanel.prompt(mode,mechanicRound):mechanicTitle);
            if(mechanicInstruction!=null){
                TextView instruction=text(mechanicInstruction,13,INK,false);
                instruction.setPadding(dp(6),dp(4),dp(6),dp(8));
                choices.addView(instruction);
            }
            View mechanic=GameMechanicsPanel.create(this,mode,mechanicRound,grade,()->mechanicDone());
            choices.addView(mechanic,new LinearLayout.LayoutParams(-1,-2));
            feedback.setText("Практика привязана к теме: "+(lessonTopic==null?"":lessonTopic));
            return;
        }
        if(!topicMechanic && ("science".equals(mode)||"biology".equals(mode)||"geography".equals(mode)||"history".equals(mode)||"informatics".equals(mode))){
            mechanicCompleted=false;
            prompt.setText(GameMechanicsPanel.prompt(mode,round));
            View mechanic=GameMechanicsPanel.create(this,mode,round,grade,()->mechanicDone());
            choices.addView(mechanic,new LinearLayout.LayoutParams(-1,-2));
            feedback.setText("Выполни опыт или практическое действие. Модель показывает результат.");
            return;
        }
        prompt.setText(topicMechanic && mechanicTitle!=null
                ? mechanicTitle+"  •  "+t.prompt
                : "ЗАДАНИЕ "+(round+1)+"  •  "+t.prompt);
        if(topicMechanic && mechanicInstruction!=null){
            TextView instruction=text(mechanicInstruction,13,INK,false);
            instruction.setPadding(dp(6),dp(4),dp(6),dp(8));
            choices.addView(instruction);
        }
        if(wordMode){
            builtWord.setLength(0);
            TextView assembled=text("Собрано: —  •  нажимай части по порядку",14,BLUE,true);assembled.setPadding(dp(8),dp(10),dp(8),dp(10));choices.addView(assembled);
            LinearLayout tiles=new LinearLayout(this);tiles.setOrientation(LinearLayout.HORIZONTAL);choices.addView(tiles);
            for(String part:t.choices){
                Button tile=new Button(this);tile.setText(part);tile.setAllCaps(false);tile.setTextSize(13);tile.setTextColor(INK);tile.setBackground(bg(Color.WHITE,14));
                LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(50),1);tp.setMargins(dp(2),dp(5),dp(2),dp(5));tiles.addView(tile,tp);
                tile.setOnClickListener(v->{builtWord.append(part);assembled.setText("Собрано: "+builtWord);tile.setEnabled(false);});
            }
            Button verify=new Button(this);verify.setText("Проверить слово");verify.setAllCaps(false);verify.setTextColor(Color.WHITE);verify.setBackground(bg(BLUE,14));
            choices.addView(verify,new LinearLayout.LayoutParams(-1,dp(46)));verify.setOnClickListener(v->check(builtWord.toString()));
            Button clear=new Button(this);clear.setText("Собрать заново");clear.setAllCaps(false);choices.addView(clear,new LinearLayout.LayoutParams(-1,dp(40)));
            clear.setOnClickListener(v->showTask());
        }else{
            for(String option:t.choices){
                Button b=new Button(this);b.setText(option);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(INK);b.setBackground(bg(Color.WHITE,15));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(46));p.bottomMargin=dp(7);choices.addView(b,p);
                b.setOnClickListener(v->check(option));
            }
        }
        feedback.setText("Выполни действие и проверь результат. После каждого шага будет объяснение.");
    }
    private void mechanicDone(){
        if(mechanicCompleted)return;
        mechanicCompleted=true;
        correct++;
        prefs.edit().putInt("points",prefs.getInt("points",0)+10).apply();
        if(topicMechanic){
            score.setText("⭐ +10 баллов  •  Тема пройдена");
            feedback.setText("✓ Практика по теме «"+lessonTopic+"» выполнена.");
            feedback.setTextColor(0xff16865c);
            choices.removeAllViews();
            TextView done=text("Отличная работа! Ты выполнил именно ту практику, которая назначена этой теме.",15,INK,true);
            choices.addView(done);
            Button back=new Button(this);back.setText("Вернуться к уроку");back.setAllCaps(false);back.setTextColor(Color.WHITE);back.setBackground(bg(BLUE,15));
            choices.addView(back,new LinearLayout.LayoutParams(-1,dp(48)));
            back.setOnClickListener(v->finish());
            return;
        }
        score.setText("⭐ "+correct+"  •  Прогресс "+(round+1)+"/3");
        feedback.setText("✓ Отлично! Практическое задание выполнено. +10 баллов.");
        feedback.setTextColor(0xff16865c);
        Button next=new Button(this);next.setText(round==2?"Завершить мир":"Следующий этап →");next.setAllCaps(false);next.setTextColor(Color.WHITE);next.setBackground(bg(BLUE,15));
        choices.addView(next,new LinearLayout.LayoutParams(-1,dp(48)));
        next.setOnClickListener(v->{round++;showTask();});
    }
    private void check(String choice){
        Task t=task();boolean ok=t.answer.equalsIgnoreCase(choice.trim());
        if(ok){correct++;prefs.edit().putInt("points",prefs.getInt("points",0)+10).apply();feedback.setText("✓ Верно! "+t.explanation);feedback.setTextColor(0xff16865c);}
        else{feedback.setText("Пока не так. "+t.explanation);feedback.setTextColor(0xffb35a45);}
        for(int i=0;i<choices.getChildCount();i++)choices.getChildAt(i).setEnabled(false);
        if(topicMechanic){
            Button action=new Button(this);
            action.setText(ok?"Вернуться к уроку":"Попробовать ещё раз");
            action.setAllCaps(false);action.setTextColor(Color.WHITE);action.setBackground(bg(BLUE,15));
            choices.addView(action,new LinearLayout.LayoutParams(-1,dp(48)));
            action.setOnClickListener(v->{if(ok)finish();else showTask();});
            return;
        }
        Button next=new Button(this);next.setText(round==2?"Завершить уровень":"Следующее задание →");next.setAllCaps(false);next.setTextColor(Color.WHITE);next.setBackground(bg(BLUE,15));
        choices.addView(next,new LinearLayout.LayoutParams(-1,dp(48)));next.setOnClickListener(v->{round++;showTask();});
    }
    private void finishLevel(){
        prompt.setText("Уровень пройден!");
        choices.removeAllViews();
        TextView result=text("Ты решил "+correct+" из 3 заданий. "+(correct==3?"Идеально!":"Хорошая тренировка — повтори объяснения и попробуй снова."),15,INK,true);
        choices.addView(result);
        Button again=new Button(this);again.setText("Повторить уровень");again.setAllCaps(false);again.setTextColor(Color.WHITE);again.setBackground(bg(BLUE,16));choices.addView(again,new LinearLayout.LayoutParams(-1,dp(50)));
        again.setOnClickListener(v->{round=0;correct=0;showTask();});
        feedback.setText("Награда: "+(correct*10)+" баллов • Класс "+grade);
    }
    @Override protected void onPause(){super.onPause();if(gl!=null)gl.onPause();}
    @Override protected void onResume(){super.onResume();if(gl!=null)gl.onResume();}

    private static final class WorldRenderer implements GLSurfaceView.Renderer{
        private static final String VS="attribute vec3 p; attribute vec3 n; uniform mat4 mvp; uniform mat4 model; varying vec3 normal; void main(){normal=mat3(model)*n;gl_Position=mvp*vec4(p,1.0);}";
        private static final String FS="precision mediump float; uniform vec4 color; varying vec3 normal; void main(){float l=.38+.62*max(dot(normalize(normal),normalize(vec3(-.4,.8,.7))),0.0);gl_FragColor=vec4(color.rgb*l,1.0);}";
        final int world;volatile float userRotation=0f;int program,ap,an,um,umm,uc;float[] proj=new float[16],view=new float[16],model=new float[16],mvp=new float[16];Mesh cube,sphere;long start;
        WorldRenderer(int w){world=w;}
        @Override public void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 g,javax.microedition.khronos.egl.EGLConfig c){
            GLES20.glClearColor(.91f,.95f,1f,1f);GLES20.glEnable(GLES20.GL_DEPTH_TEST);GLES20.glDisable(GLES20.GL_CULL_FACE);
            program=link(VS,FS);ap=GLES20.glGetAttribLocation(program,"p");an=GLES20.glGetAttribLocation(program,"n");um=GLES20.glGetUniformLocation(program,"mvp");umm=GLES20.glGetUniformLocation(program,"model");uc=GLES20.glGetUniformLocation(program,"color");
            cube=cube();sphere=sphere(20,14);start=System.currentTimeMillis();
        }
        @Override public void onSurfaceChanged(javax.microedition.khronos.opengles.GL10 g,int w,int h){GLES20.glViewport(0,0,w,h);float r=(float)w/Math.max(1,h);Matrix.frustumM(proj,0,-r,r,-1,1,2,18);Matrix.setLookAtM(view,0,0,1.1f,6.8f,0,0,0,0,1,0);}
        @Override public void onDrawFrame(javax.microedition.khronos.opengles.GL10 g){
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);GLES20.glUseProgram(program);float t=(System.currentTimeMillis()-start)/1000f;
            // A softly animated, subject-specific 3D diorama. Each item is real shaded geometry.
            if(world==0){ // Word workshop: floating letter blocks
                for(int i=0;i<5;i++){float a=t*24+i*72;draw(cube,(i-2)*.9f,(float)Math.sin(t+i)*.12f,0,.68f,.68f,.68f,0,1,0,a+userRotation,.20f+.12f*i,.48f,.88f);}
                draw(cube,0,-1.05f,0,4.7f,.18f,1.2f,0,0,0,0,.16f,.24f,.39f);
            }else if(world==1){ // Physics laboratory: a real 3D pendulum and measurement stand
                float angle=(float)Math.sin(t*2.2f)*22f+userRotation;
                draw(cube,0,1.55f,0,1.65f,.16f,.72f,0,0,0,0,.24f,.32f,.48f);
                draw(cube,0,.78f,0,.075f,1.55f,.075f,0,0,1,angle,.55f,.65f,.78f);
                float rad=(float)Math.toRadians(angle);
                draw(sphere,(float)Math.sin(rad)*1.42f,-.68f+(1.42f-(float)Math.cos(rad)*1.42f),0,.34f,.34f,.34f,0,1,0,t*45,.98f,.58f,.22f);
                draw(cube,0,-1.18f,0,3.6f,.16f,1.0f,0,0,0,0,.17f,.25f,.39f);
                draw(sphere,0,1.58f,0,.16f,.16f,.16f,0,0,0,0,.42f,.57f,.76f);
            }else if(world==2){ // Biology: cell membrane and organelles
                draw(sphere,0,0,0,1.65f,1.3f,1.05f,0,1,0,t*8+userRotation,.32f,.76f,.62f);
                draw(sphere,-.28f,.12f,.62f,.52f,.52f,.42f,0,1,0,t*16,.48f,.35f,.82f);
                for(int i=0;i<5;i++){double a=i*6.283/5;draw(sphere,(float)Math.cos(a)*.85f,(float)Math.sin(a)*.55f,.15f,.20f,.30f,.20f,0,1,0,t*30,.98f,.65f,.30f);}
            }else if(world==3){ // Geography: globe with raised continent-like forms
                draw(sphere,0,0,0,1.55f,1.55f,1.55f,0,1,0,t*13+userRotation,.16f,.48f,.85f);
                for(int i=0;i<8;i++){double a=i*6.283/8;draw(sphere,(float)Math.cos(a)*.95f,(float)Math.sin(a)*.62f,.95f,.35f,.24f,.13f,0,1,0,t*13,.23f,.65f,.40f);}
                draw(cube,0,-1.4f,0,2.4f,.18f,.8f,0,0,0,0,.22f,.30f,.43f);
            }else if(world==4){ // History: hourglass and a rotating timeline
                draw(cube,0,0,0,.16f,2.4f,.16f,0,0,0,0,.48f,.34f,.19f);
                draw(sphere,0,.55f,0,.75f,.65f,.62f,0,0,0,0,.88f,.69f,.35f);
                draw(sphere,0,-.55f,0,.75f,.65f,.62f,0,0,0,0,.76f,.48f,.22f);
                for(int i=0;i<5;i++)draw(cube,(i-2)*.85f,-1.25f,0,.45f,.22f,.35f,0,1,0,t*15+i*12,.25f+.1f*i,.48f,.8f);
            }else{ // Informatics: animated robot with cube limbs
                draw(cube,0,-.05f,0,.9f,1.05f,.65f,0,1,0,t*20,.22f,.55f,.86f);
                draw(cube,0,.85f,0,.82f,.7f,.7f,0,1,0,t*20,.38f,.68f,.94f);
                draw(sphere,-.2f,.9f,.38f,.10f,.10f,.08f,0,0,0,0,1,.9f,.35f);draw(sphere,.2f,.9f,.38f,.10f,.10f,.08f,0,0,0,0,1,.9f,.35f);
                draw(cube,-.68f,-.05f,0,.3f,.95f,.32f,0,0,1,(float)Math.sin(t*3)*18,.28f,.43f,.75f);
                draw(cube,.68f,-.05f,0,.3f,.95f,.32f,0,0,1,-(float)Math.sin(t*3)*18,.28f,.43f,.75f);
                draw(cube,-.25f,-.9f,0,.32f,.8f,.35f,0,0,0,0,.17f,.28f,.5f);draw(cube,.25f,-.9f,0,.32f,.8f,.35f,0,0,0,0,.17f,.28f,.5f);
            }
        }
        void draw(Mesh m,float x,float y,float z,float sx,float sy,float sz,float rx,float ry,float rz,float a,float cr,float cg,float cb){
            Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);if(a!=0)Matrix.rotateM(model,0,a,rx,ry,rz);Matrix.scaleM(model,0,sx,sy,sz);
            Matrix.multiplyMM(mvp,0,view,0,model,0);Matrix.multiplyMM(mvp,0,proj,0,mvp,0);GLES20.glUniformMatrix4fv(um,1,false,mvp,0);GLES20.glUniformMatrix4fv(umm,1,false,model,0);GLES20.glUniform4f(uc,cr,cg,cb,1);
            m.b.position(0);GLES20.glEnableVertexAttribArray(ap);GLES20.glEnableVertexAttribArray(an);GLES20.glVertexAttribPointer(ap,3,GLES20.GL_FLOAT,false,24,m.b);m.b.position(3);GLES20.glVertexAttribPointer(an,3,GLES20.GL_FLOAT,false,24,m.b);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,m.count);GLES20.glDisableVertexAttribArray(ap);GLES20.glDisableVertexAttribArray(an);
        }
        static final class Mesh{FloatBuffer b;int count;Mesh(float[] a){count=a.length/6;b=ByteBuffer.allocateDirect(a.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();b.put(a).position(0);}}
        static Mesh cube(){float[] a={
        -.5f,-.5f,.5f,0,0,1,.5f,-.5f,.5f,0,0,1,.5f,.5f,.5f,0,0,1,-.5f,-.5f,.5f,0,0,1,.5f,.5f,.5f,0,0,1,-.5f,.5f,.5f,0,0,1,
        .5f,-.5f,-.5f,0,0,-1,-.5f,-.5f,-.5f,0,0,-1,-.5f,.5f,-.5f,0,0,-1,.5f,-.5f,-.5f,0,0,-1,-.5f,.5f,-.5f,0,0,-1,.5f,.5f,-.5f,0,0,-1,
        -.5f,-.5f,-.5f,-1,0,0,-.5f,-.5f,.5f,-1,0,0,-.5f,.5f,.5f,-1,0,0,-.5f,-.5f,-.5f,-1,0,0,-.5f,.5f,.5f,-1,0,0,-.5f,.5f,-.5f,-1,0,0,
        .5f,-.5f,.5f,1,0,0,.5f,-.5f,-.5f,1,0,0,.5f,.5f,-.5f,1,0,0,.5f,-.5f,.5f,1,0,0,.5f,.5f,-.5f,1,0,0,.5f,.5f,.5f,1,0,0,
        -.5f,.5f,.5f,0,1,0,.5f,.5f,.5f,0,1,0,.5f,.5f,-.5f,0,1,0,-.5f,.5f,.5f,0,1,0,.5f,.5f,-.5f,0,1,0,-.5f,.5f,-.5f,0,1,0,
        -.5f,-.5f,-.5f,0,-1,0,.5f,-.5f,-.5f,0,-1,0,.5f,-.5f,.5f,0,-1,0,-.5f,-.5f,-.5f,0,-1,0,.5f,-.5f,.5f,0,-1,0,-.5f,-.5f,.5f,0,-1,0};return new Mesh(a);}
        static Mesh sphere(int s,int k){java.util.ArrayList<Float> o=new java.util.ArrayList<>();for(int i=0;i<k;i++){double p0=-Math.PI/2+Math.PI*i/k,p1=-Math.PI/2+Math.PI*(i+1)/k;for(int j=0;j<s;j++){double t0=2*Math.PI*j/s,t1=2*Math.PI*(j+1)/s;vertex(o,p0,t0);vertex(o,p1,t0);vertex(o,p1,t1);vertex(o,p0,t0);vertex(o,p1,t1);vertex(o,p0,t1);}}float[] a=new float[o.size()];for(int i=0;i<a.length;i++)a[i]=o.get(i);return new Mesh(a);}
        static void vertex(java.util.ArrayList<Float> o,double p,double t){float x=(float)(Math.cos(p)*Math.cos(t)),y=(float)Math.sin(p),z=(float)(Math.cos(p)*Math.sin(t));o.add(x);o.add(y);o.add(z);o.add(x);o.add(y);o.add(z);}
        static int shader(int type,String src){
            int s=GLES20.glCreateShader(type);
            if(s==0 || !GLES20.glIsShader(s)) throw new RuntimeException("OpenGL could not create shader (type="+type+")");
            GLES20.glShaderSource(s,src);
            GLES20.glCompileShader(s);
            int[] ok=new int[1];
            GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);
            if(ok[0]==0){
                String info=GLES20.glGetShaderInfoLog(s);
                GLES20.glDeleteShader(s);
                throw new RuntimeException("3D shader compile failed: "+info);
            }
            return s;
        }
        static int link(String vertexSource,String fragmentSource){
            int vertex=shader(GLES20.GL_VERTEX_SHADER,vertexSource);
            int fragment=shader(GLES20.GL_FRAGMENT_SHADER,fragmentSource);
            int p=GLES20.glCreateProgram();
            if(p==0 || !GLES20.glIsProgram(p)){
                GLES20.glDeleteShader(vertex);
                GLES20.glDeleteShader(fragment);
                throw new RuntimeException("OpenGL could not create a valid 3D program");
            }
            GLES20.glAttachShader(p,vertex);
            GLES20.glAttachShader(p,fragment);
            GLES20.glLinkProgram(p);
            if(!GLES20.glIsProgram(p)){
                GLES20.glDeleteProgram(p);
                throw new RuntimeException("OpenGL 3D program became invalid before link status check");
            }
            int[] ok=new int[1];
            GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);
            String info=GLES20.glGetProgramInfoLog(p);
            GLES20.glDetachShader(p,vertex);
            GLES20.glDetachShader(p,fragment);
            GLES20.glDeleteShader(vertex);
            GLES20.glDeleteShader(fragment);
            if(ok[0]==0){
                GLES20.glDeleteProgram(p);
                throw new RuntimeException("3D shader link failed: "+info);
            }
            return p;
        }
    }
}
