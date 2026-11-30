package ru.znanie.next;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Subject-specific hands-on mechanics for the five 3D learning worlds. */
public final class GameMechanicsPanel {
    private static final int BLUE=0xff5876df, INK=0xff24334f, MUTED=0xff71809a, GREEN=0xff15966b;
    private GameMechanicsPanel(){}
    private static int dp(Context a,float v){return (int)(v*a.getResources().getDisplayMetrics().density+.5f);}
    private static TextView label(Activity a,String s,int size,int color,boolean bold){
        TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        t.setPadding(dp(a,5),dp(a,5),dp(a,5),dp(a,5));return t;
    }
    private static Button button(Activity a,String s){
        Button b=new Button(a);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(BLUE);d.setCornerRadius(dp(a,13));b.setBackground(d);return b;
    }
    private static LinearLayout column(Activity a){
        LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    public static String prompt(String mode,int round){
        if("chemistry".equals(mode))return new String[]{"Атом водорода • собери нейтральный атом","Атом гелия • проверь число частиц","Атом углерода • собери электронную оболочку"}[round%3];
        if("science".equals(mode))return new String[]{"Физический опыт 1/3 • маятник","Физический опыт 2/3 • электрическая цепь","Физический опыт 3/3 • наклонная плоскость"}[round%3];
        if("biology".equals(mode))return new String[]{"Собери клетку • перетащи органоиды на места","Растительная клетка • найди её структуры","Клеточная станция • размести органоиды по функциям"}[round%3];
        if("geography".equals(mode))return new String[]{"Экспедиция • найди экватор на карте","Экспедиция • найди Африку","Экспедиция • найди Тихий океан"}[round%3];
        if("history".equals(mode))return new String[]{"Историческая шкала • расставь события","История России • восстанови хронологию","XX век • собери ленту времени"}[round%3];
        if("literature".equals(mode))return "Книжная лаборатория • восстанови композицию произведения";
        return new String[]{"Робот • запрограммируй маршрут к цели","Алгоритм • обойди препятствия","Цикл • составь короткую программу"}[round%3];
    }
    public static View create(Activity a,String mode,int round,int grade,Runnable completed){
        if("chemistry".equals(mode))return chemistry(a,round,completed);
        if("science".equals(mode))return science(a,round,completed);
        if("biology".equals(mode))return biology(a,round,completed);
        if("geography".equals(mode))return geography(a,round,completed);
        if("history".equals(mode))return history(a,round,completed);
        if("literature".equals(mode))return literature(a,round,completed);
        return robot(a,round,completed);
    }
    private static View science(Activity a,int round,Runnable done){
        LinearLayout root=column(a);
        String intro=round==0?"Измени длину нити и запусти маятник. Сравни период колебаний.":round==1?"Собери замкнутую цепь и настрой напряжение источника.":"Меняй угол наклона и наблюдай, как меняется движение тела.";
        root.addView(label(a,intro,13,INK,true));
        final TextView readout=label(a,"",13,BLUE,true);root.addView(readout);
        final int[] value={round==0?40:round==1?3:20};
        final boolean[] closed={false};
        ExperimentCanvas canvas=new ExperimentCanvas(a,round,value,closed);root.addView(canvas,new LinearLayout.LayoutParams(-1,dp(a,170)));
        SeekBar slider=new SeekBar(a);slider.setMax(80);slider.setProgress(value[0]-(round==0?20:round==1?1:10));root.addView(slider);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){value[0]=p+(round==0?20:round==1?1:10);update();}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            void update(){if(round==0){double t=2*Math.PI*Math.sqrt(value[0]/100.0/9.81);readout.setText("Длина нити: "+value[0]+" см • период ≈ "+String.format(java.util.Locale.US,"%.2f",t)+" с");}
              else if(round==1)readout.setText("Напряжение источника: "+value[0]+" В • "+(closed[0]?"цепь замкнута":"цепь разомкнута"));
              else readout.setText("Угол наклона: "+value[0]+"° • составляющая силы тяжести вдоль плоскости меняется вместе с углом");canvas.invalidate();}
        });
        Button toggle=button(a,round==1?"Замкнуть / разомкнуть цепь":"Запустить опыт");root.addView(toggle);
        Button verify=button(a,"Сделать вывод и проверить");root.addView(verify);
        Runnable update=()->{if(round==0){double t=2*Math.PI*Math.sqrt(value[0]/100.0/9.81);readout.setText("Длина нити: "+value[0]+" см • период ≈ "+String.format(java.util.Locale.US,"%.2f",t)+" с");}
            else if(round==1)readout.setText("Напряжение: "+value[0]+" В • "+(closed[0]?"лампа горит":"цепь разомкнута"));
            else readout.setText("Угол: "+value[0]+"° • сила вдоль плоскости зависит от sin(угла)");canvas.invalidate();};
        toggle.setOnClickListener(v->{if(round==1)closed[0]=!closed[0];else canvas.running=!canvas.running;update.run();});
        verify.setOnClickListener(v->{boolean ok=round==0?value[0]>=75:round==1?closed[0]&&value[0]>=5:value[0]>=35&&value[0]<=50;
            if(ok)done.run();else readout.setText("Попробуй ещё: "+(round==0?"увеличь длину нити до 75 см или больше":round==1?"замкни цепь и установи не менее 5 В":"установи угол от 35° до 50°"));});
        update.run();return root;
    }
    private static final class ExperimentCanvas extends View{
        final Paint p=new Paint(3);final int type;final int[] value;final boolean[] closed;boolean running=false;long started=System.currentTimeMillis();
        ExperimentCanvas(Activity a,int t,int[] v,boolean[] c){super(a);type=t;value=v;closed=c;setBackgroundColor(0xffedf4ff);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();p.setStrokeWidth(5);p.setColor(0xff536b91);
          if(type==0){float x=w*.5f,y=h*.15f,len=h*(.25f+value[0]/100f*.48f);p.setStrokeWidth(4);c.drawLine(x,y,x+(float)Math.sin(running?Math.sin((System.currentTimeMillis()-started)/400.0)*.45:.12)*len,y+(float)Math.cos(.12)*len,p);p.setColor(0xffffb54a);c.drawCircle(x+(float)Math.sin(running?Math.sin((System.currentTimeMillis()-started)/400.0)*.45:.12)*len,y+(float)Math.cos(.12)*len,dp(getContext(),18),p);c.drawCircle(x,y,dp(getContext(),5),p);if(running)postInvalidateDelayed(16);}
          else if(type==1){float y=h*.5f;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(7);p.setColor(0xff607999);c.drawRect(w*.18f,y-h*.25f,w*.82f,y+h*.25f,p);p.setStyle(Paint.Style.FILL);p.setColor(0xffffb64b);c.drawRoundRect(new RectF(w*.42f,y-h*.2f,w*.58f,y+h*.2f),12,12,p);p.setColor(closed[0]?0xff22b77b:0xff9aa9bd);c.drawCircle(w*.5f,y,dp(getContext(),15),p);p.setColor(0xffe6a52e);c.drawLine(w*.18f,y,w*.82f,y,p);if(closed[0]){p.setColor(0xffffd34f);c.drawCircle(w*.5f,y,dp(getContext(),8),p);}}
          else{float base=h*.78f,left=w*.18f;float angle=(float)Math.toRadians(value[0]);float rise=h*.42f;float run=rise/(float)Math.tan(angle);float right=left+Math.min(w*.64f,run);float top=base-rise;p.setColor(0xff9aabc2);Path path=new Path();path.moveTo(left,base);path.lineTo(right,base);path.lineTo(right,top);path.close();c.drawPath(path,p);p.setColor(0xff5b83d8);c.drawLine(left,base,right,top,p);p.setColor(0xffffb54a);float progress=running?((System.currentTimeMillis()-started)%2200)/2200f:.45f;float bx=left+(right-left)*progress,by=base-(base-top)*progress;c.drawCircle(bx,by,dp(getContext(),14),p);p.setColor(0xff526783);c.drawText(value[0]+"°",left,base+dp(getContext(),22),p);if(running)postInvalidateDelayed(16);}
        }
    }
    private static View biology(Activity a,int round,Runnable done){
        String[] names=round==0?new String[]{"ЯДРО","МИТОХОНДРИЯ","РИБОСОМА"}:round==1?new String[]{"КЛЕТОЧНАЯ СТЕНКА","ВАКУОЛЬ","ХЛОРОПЛАСТ"}:new String[]{"ЯДРО","МИТОХОНДРИЯ","ХЛОРОПЛАСТ"};
        String[] hints=round==0?new String[]{"центр","энергия","синтез белка"}:round==1?new String[]{"защита и форма","запас воды","фотосинтез"}:new String[]{"наследственная информация","энергия клетки","фотосинтез"};
        return new CellBoard(a,names,hints,done);
    }
    private static final class CellBoard extends View{
        final Paint p=new Paint(3);final String[] names,hints;final boolean[] placed;final Runnable done;int selected=-1;float[] tx,ty;int count=0;
        CellBoard(Activity a,String[] n,String[] h,Runnable d){super(a);names=n;hints=h;done=d;placed=new boolean[n.length];tx=new float[]{.50f,.30f,.72f};ty=new float[]{.46f,.34f,.65f};setMinimumHeight(dp(a,340));setBackgroundColor(Color.WHITE);}
        @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setStyle(Paint.Style.FILL);p.setColor(0xffd9f3e7);c.drawOval(new RectF(w*.12f,h*.05f,w*.88f,h*.67f),p);p.setColor(0xff5e9d82);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),5));c.drawOval(new RectF(w*.12f,h*.05f,w*.88f,h*.67f),p);p.setStyle(Paint.Style.FILL);
          for(int i=0;i<names.length;i++){float x=w*tx[i],y=h*ty[i];p.setColor(placed[i]?0xff9d82d8:0xffa8b7c9);c.drawCircle(x,y,dp(getContext(),22),p);p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(getContext(),10));c.drawText(placed[i]?"✓":hints[i],x,y+dp(getContext(),4),p);}
          for(int i=0;i<names.length;i++){float x=w*(.2f+i*.3f),y=h*.84f;p.setColor(placed[i]?0xffb5c3d3:0xff5876df);c.drawRoundRect(new RectF(x-dp(getContext(),47),y-dp(getContext(),20),x+dp(getContext(),47),y+dp(getContext(),20)),12,12,p);p.setColor(Color.WHITE);p.setTextSize(dp(getContext(),9));c.drawText(placed[i]?"ГОТОВО":names[i],x,y+dp(getContext(),4),p);}
          p.setColor(INK);p.setTextSize(dp(getContext(),12));c.drawText("Перетащи органоид к подходящей зоне",w/2,h*.97f,p);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
          float x=e.getX(),y=e.getY(),w=getWidth(),h=getHeight();
          if(e.getAction()==MotionEvent.ACTION_DOWN){
            if(y>h*.73f){int i=Math.round((x/w*3)-.5f);if(i>=0&&i<names.length&&!placed[i])selected=i;}
            return true;
          }
          if(e.getAction()==MotionEvent.ACTION_UP&&selected>=0){
            float dx=x/w-tx[selected],dy=y/h-ty[selected];
            if(Math.sqrt(dx*dx+dy*dy)<.23){placed[selected]=true;count++;selected=-1;invalidate();if(count==names.length)done.run();}
            else{selected=-1;invalidate();}
          }
          return true;
        }
    }
    private static View geography(Activity a,int round,Runnable done){return new GeoBoard(a,round,done);}
    private static final class GeoBoard extends View{
        final Paint p=new Paint(3);final int round;final Runnable done;boolean solved=false;
        GeoBoard(Activity a,int r,Runnable d){super(a);round=r;done=d;setMinimumHeight(dp(a,310));setBackgroundColor(0xffeaf4ff);}
        @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setColor(0xffa8c9eb);c.drawRect(0,0,w,h,p);p.setColor(0xffc0dcae);
          // Simplified schematic world map with recognisable continent silhouettes, not a navigational chart.
          Path land=new Path();land.moveTo(w*.08f,h*.28f);land.lineTo(w*.17f,h*.18f);land.lineTo(w*.28f,h*.2f);land.lineTo(w*.31f,h*.34f);land.lineTo(w*.24f,h*.43f);land.lineTo(w*.18f,h*.39f);land.close();c.drawPath(land,p);
          land.reset();land.moveTo(w*.30f,h*.45f);land.lineTo(w*.38f,h*.49f);land.lineTo(w*.40f,h*.68f);land.lineTo(w*.35f,h*.87f);land.lineTo(w*.29f,h*.65f);land.close();c.drawPath(land,p);
          land.reset();land.moveTo(w*.44f,h*.22f);land.lineTo(w*.56f,h*.15f);land.lineTo(w*.70f,h*.20f);land.lineTo(w*.79f,h*.31f);land.lineTo(w*.68f,h*.42f);land.lineTo(w*.52f,h*.38f);land.close();c.drawPath(land,p);
          land.reset();land.moveTo(w*.49f,h*.45f);land.lineTo(w*.60f,h*.43f);land.lineTo(w*.63f,h*.67f);land.lineTo(w*.56f,h*.84f);land.lineTo(w*.48f,h*.65f);land.close();c.drawPath(land,p);
          land.reset();land.moveTo(w*.78f,h*.64f);land.lineTo(w*.87f,h*.62f);land.lineTo(w*.91f,h*.72f);land.lineTo(w*.84f,h*.78f);land.close();c.drawPath(land,p);
          p.setColor(0x88708eaa);p.setStrokeWidth(1);for(int i=1;i<4;i++)c.drawLine(0,h*i/4,w,h*i/4,p);for(int i=1;i<6;i++)c.drawLine(w*i/6,0,w*i/6,h,p);
          if(round==0){p.setColor(0xffe4a52f);p.setStrokeWidth(dp(getContext(),4));c.drawLine(0,h*.5f,w,h*.5f,p);p.setColor(INK);p.setTextSize(dp(getContext(),12));c.drawText("Экватор",w*.42f,h*.47f,p);}
          else{p.setColor(INK);p.setTextSize(dp(getContext(),12));c.drawText(round==1?"Нажми на Африку":"Нажми на Тихий океан",w*.03f,h*.95f,p);}
          if(solved){p.setColor(GREEN);p.setTextSize(dp(getContext(),18));c.drawText("✓ Найдено!",w*.4f,h*.12f,p);}
        }
        @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP||solved)return true;float x=e.getX()/getWidth(),y=e.getY()/getHeight();boolean ok=round==0?Math.abs(y-.5f)<.12f:round==1?x>.40f&&x<.68f&&y>.40f&&y<.85f:x<.08f||x>.92f;
          if(ok){solved=true;invalidate();postDelayed(done,500);}else{p.setColor(0xffbd5a4a);invalidate();}return true;}
    }
    private static View history(Activity a,int round,Runnable done){
        LinearLayout root=column(a);root.addView(label(a,"Перемещай события стрелками, пока они не станут от самого раннего к самому позднему.",12,INK,true));
        String[][] data={
          {"Полёт Юрия Гагарина — 1961","Промышленная революция — XVIII век","Падение Западной Римской империи — 476","Древний Египет — около 3000 до н. э."},
          {"Отмена крепостного права — 1861","Крещение Руси — 988","Отечественная война — 1812","Начало правления Романовых — 1613"},
          {"Распад СССР — 1991","Победа в Великой Отечественной войне — 1945","Революции в России — 1917","Полёт Гагарина — 1961"}
        };
        String[][] correct={
          {"Древний Египет — около 3000 до н. э.","Падение Западной Римской империи — 476","Промышленная революция — XVIII век","Полёт Юрия Гагарина — 1961"},
          {"Крещение Руси — 988","Начало правления Романовых — 1613","Отечественная война — 1812","Отмена крепостного права — 1861"},
          {"Революции в России — 1917","Победа в Великой Отечественной войне — 1945","Полёт Гагарина — 1961","Распад СССР — 1991"}
        };
        final String[] items=data[round%3].clone();LinearLayout list=column(a);root.addView(list);
        final Runnable[] refresh=new Runnable[1];refresh[0]=()->{list.removeAllViews();for(int i=0;i<items.length;i++){final int ix=i;LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(a,5),dp(a,3),dp(a,5),dp(a,3));row.setBackgroundColor(0xfff1f5ff);TextView t=label(a,(i+1)+". "+items[i],12,INK,true);row.addView(t,new LinearLayout.LayoutParams(0,dp(a,48),1));Button up=button(a,"↑");up.setTextSize(12);row.addView(up,new LinearLayout.LayoutParams(dp(a,48),dp(a,42)));Button dn=button(a,"↓");dn.setTextSize(12);row.addView(dn,new LinearLayout.LayoutParams(dp(a,48),dp(a,42)));up.setEnabled(ix>0);dn.setEnabled(ix<items.length-1);up.setOnClickListener(v->{swap(items,ix,ix-1);refresh[0].run();});dn.setOnClickListener(v->{swap(items,ix,ix+1);refresh[0].run();});list.addView(row);}};
        refresh[0].run();Button verify=button(a,"Проверить хронологию");root.addView(verify);verify.setOnClickListener(v->{boolean ok=true;for(int i=0;i<items.length;i++)if(!items[i].equals(correct[round%3][i]))ok=false;if(ok)done.run();else android.widget.Toast.makeText(a,"Сравни даты и переставь события ещё раз",android.widget.Toast.LENGTH_SHORT).show();});
        return root;
    }
    /** A text-independent literature mechanic: learners reconstruct the five plot stages. */
    private static View literature(Activity a,int round,Runnable done){
        LinearLayout root=column(a);
        root.addView(label(a,"Расположи элементы композиции от знакомства с героями до завершения истории. Механика подходит к разбору разных произведений и не подменяет текст произведения.",12,INK,true));
        final String[] items={"Кульминация","Развитие действия","Развязка","Экспозиция","Завязка"};
        final String[] correct={"Экспозиция","Завязка","Развитие действия","Кульминация","Развязка"};
        LinearLayout list=column(a);root.addView(list);
        final Runnable[] refresh=new Runnable[1];
        refresh[0]=()->{
            list.removeAllViews();
            for(int i=0;i<items.length;i++){
                final int ix=i;
                LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(a,6),dp(a,3),dp(a,6),dp(a,3));row.setBackgroundColor(0xfff1f5ff);
                TextView name=label(a,(i+1)+". "+items[i],13,INK,true);
                row.addView(name,new LinearLayout.LayoutParams(0,dp(a,48),1));
                Button up=button(a,"↑");up.setTextSize(12);row.addView(up,new LinearLayout.LayoutParams(dp(a,48),dp(a,42)));
                Button down=button(a,"↓");down.setTextSize(12);row.addView(down,new LinearLayout.LayoutParams(dp(a,48),dp(a,42)));
                up.setEnabled(ix>0);down.setEnabled(ix<items.length-1);
                up.setOnClickListener(v->{swap(items,ix,ix-1);refresh[0].run();});
                down.setOnClickListener(v->{swap(items,ix,ix+1);refresh[0].run();});
                list.addView(row);
            }
        };
        refresh[0].run();
        TextView feedback=label(a,"Подсказка: экспозиция знакомит с героями и обстоятельствами.",12,MUTED,false);
        root.addView(feedback);
        Button verify=button(a,"Проверить композицию");root.addView(verify);
        verify.setOnClickListener(v->{
            boolean ok=true;for(int i=0;i<correct.length;i++)if(!correct[i].equals(items[i]))ok=false;
            if(ok){feedback.setText("Верно! Ты восстановил(а) последовательность композиции.");verify.setEnabled(false);done.run();}
            else feedback.setText("Пока не так. Вспомни: сначала знакомство, затем событие, развитие, кульминация и завершение.");
        });
        return root;
    }

    private static void swap(String[] a,int i,int j){String t=a[i];a[i]=a[j];a[j]=t;}
    private static View robot(Activity a,int round,Runnable done){
        LinearLayout root=column(a);root.addView(label(a,round==0?"Составь команды, чтобы довести робота до зелёной клетки.":round==1?"Обойди препятствие и доберись до финиша.":"Построй программу из повторяющихся шагов и доберись до цели.",12,INK,true));
        final int[] commands=new int[24];final int[] count={0};final int[][] pos={{0,4},{0,4},{0,4}};final int[][] target={{4,0},{4,1},{4,2}};
        RobotBoard board=new RobotBoard(a,commands,count,pos[round%3],target[round%3],round);root.addView(board,new LinearLayout.LayoutParams(-1,dp(a,220)));
        TextView sequence=label(a,"Команды: пока пусто",12,BLUE,true);root.addView(sequence);
        LinearLayout controls=new LinearLayout(a);root.addView(controls);
        String[] arrows={"↑","→","↓","←"};for(int i=0;i<4;i++){final int d=i;Button b=button(a,arrows[i]);controls.addView(b,new LinearLayout.LayoutParams(0,dp(a,48),1));b.setOnClickListener(v->{if(count[0]<commands.length){commands[count[0]++]=d;sequence.setText("Команды: "+board.sequence(commands,count[0]));board.invalidate();}});}
        LinearLayout actions=new LinearLayout(a);root.addView(actions);Button undo=button(a,"⌫");actions.addView(undo,new LinearLayout.LayoutParams(0,dp(a,46),1));Button clear=button(a,"Очистить");actions.addView(clear,new LinearLayout.LayoutParams(0,dp(a,46),1));Button run=button(a,"Запустить ▶");actions.addView(run,new LinearLayout.LayoutParams(0,dp(a,46),1));
        undo.setOnClickListener(v->{if(count[0]>0)count[0]--;sequence.setText("Команды: "+board.sequence(commands,count[0]));board.invalidate();});
        clear.setOnClickListener(v->{count[0]=0;sequence.setText("Команды: пока пусто");board.reset();});
        run.setOnClickListener(v->{int x=0,y=4;boolean hit=false;for(int i=0;i<count[0];i++){int d=commands[i];if(d==0)y--;if(d==1)x++;if(d==2)y++;if(d==3)x--;if(x<0||x>4||y<0||y>4)break;if(round==1&&x==2&&y>=1&&y<=3)break;}hit=x==target[round%3][0]&&y==target[round%3][1];board.setRobot(x,y,hit);if(hit)done.run();else android.widget.Toast.makeText(a,"Робот не дошёл до цели. Измени команды и попробуй снова.",android.widget.Toast.LENGTH_SHORT).show();});
        return root;
    }
    private static final class RobotBoard extends View{
        final Paint p=new Paint(3);final int[] commands,count,start,target;final int round;int rx=0,ry=4;boolean success=false;
        RobotBoard(Activity a,int[] c,int[] n,int[] s,int[] t,int r){super(a);commands=c;count=n;start=s;target=t;round=r;setBackgroundColor(0xffedf4ff);}
        String sequence(int[] c,int n){String[] a={"↑","→","↓","←"};StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(a[c[i]]).append(" ");return b.toString();}
        void reset(){rx=0;ry=4;success=false;invalidate();}
        void setRobot(int x,int y,boolean ok){rx=x;ry=y;success=ok;invalidate();}
        @Override protected void onDraw(Canvas c){float cw=getWidth()/5f,ch=getHeight()/5f;p.setStrokeWidth(2);for(int y=0;y<5;y++)for(int x=0;x<5;x++){p.setColor(0xffd5e0ef);c.drawRect(x*cw+2,y*ch+2,(x+1)*cw-2,(y+1)*ch-2,p);if(round==1&&x==2&&y>=1&&y<=3){p.setColor(0xff8292a8);c.drawRoundRect(new RectF(x*cw+5,y*ch+5,(x+1)*cw-5,(y+1)*ch-5),8,8,p);}}
          p.setColor(0xff42b883);c.drawCircle((target[0]+.5f)*cw,(target[1]+.5f)*ch,Math.min(cw,ch)*.3f,p);p.setColor(0xff5876df);c.drawRoundRect(new RectF(rx*cw+cw*.2f,ry*ch+ch*.2f,(rx+1)*cw-cw*.2f,(ry+1)*ch-ch*.2f),8,8,p);p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(ch*.5f);c.drawText("🤖",(rx+.5f)*cw,(ry+.68f)*ch,p);}
    }


    /** Drag particles from the trays into the nucleus and electron shell. */
    private static View chemistry(Activity a,int round,Runnable done){
        LinearLayout root=column(a);
        final int target=round==0?1:round==1?2:6;
        final String element=round==0?"водорода":round==1?"гелия":"углерода";
        root.addView(label(a,"Перетащи красный протон в ядро, а синий электрон — на оболочку атома "+element+".",13,INK,true));
        final int[] protons={Math.max(0,target-1)};
        final int[] electrons={Math.max(0,target-1)};
        final TextView readout=label(a,"",14,BLUE,true);root.addView(readout);
        final AtomBoard board=new AtomBoard(a,protons,electrons,target,()->{
            readout.setText("Протонов: "+protons[0]+"  •  электронов: "+electrons[0]+"  •  заряд: "+(protons[0]-electrons[0]));
        });
        root.addView(board,new LinearLayout.LayoutParams(-1,dp(a,220)));
        Button verify=button(a,"Проверить строение атома");root.addView(verify);
        verify.setOnClickListener(v->{
            if(protons[0]==target&&electrons[0]==target){
                readout.setText("Верно! В ядре "+target+" протон(ов), электронов столько же — атом нейтрален.");
                verify.setText("Задание выполнено ✓");verify.setEnabled(false);done.run();
            }else if(protons[0]!=target){
                readout.setText("Нужно "+target+" протон(ов): число протонов задаёт порядковый номер элемента.");
            }else{
                readout.setText("Добавь электрон: у нейтрального атома число электронов равно числу протонов.");
            }
        });
        board.setInitialMessage(readout);
        readout.setText("Перетащи частицы из лотков по краям модели.");
        return root;
    }
    private static final class AtomBoard extends View{
        final Paint p=new Paint(3);final int[] protons,electrons;final int target;final Runnable changed;
        TextView message;int dragging=0;float dragX,dragY;boolean isDragging=false;
        AtomBoard(Activity a,int[] pr,int[] el,int t,Runnable onChanged){super(a);protons=pr;electrons=el;target=t;changed=onChanged;setBackgroundColor(0xffedf4ff);}
        void setInitialMessage(TextView t){message=t;}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),cx=w*.5f,cy=h*.48f,unit=Math.min(w,h);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),2));p.setColor(0xff91a8ca);
            c.drawCircle(cx,cy,unit*.25f,p);c.drawCircle(cx,cy,unit*.36f,p);
            p.setStyle(Paint.Style.FILL);
            for(int i=0;i<protons[0];i++){float angle=(float)(i*2.399);float r=dp(getContext(),3)*(i%3);p.setColor(0xffe66d58);c.drawCircle(cx+(float)Math.cos(angle)*r,cy+(float)Math.sin(angle)*r,dp(getContext(),7),p);}
            for(int i=0;i<electrons[0];i++){double angle=2*Math.PI*i/Math.max(1,electrons[0]);float radius=unit*.36f;float ex=cx+(float)Math.cos(angle)*radius,ey=cy+(float)Math.sin(angle)*radius;p.setColor(0xff397bd5);c.drawCircle(ex,ey,dp(getContext(),6),p);}
            p.setColor(INK);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(getContext(),11));c.drawText("ЯДРО",cx,cy+dp(getContext(),4),p);
            p.setTextAlign(Paint.Align.LEFT);p.setTextSize(dp(getContext(),11));
            p.setColor(0xffe66d58);c.drawCircle(dp(getContext(),24),h-dp(getContext(),25),dp(getContext(),10),p);c.drawText("Протон",dp(getContext(),40),h-dp(getContext(),20),p);
            p.setColor(0xff397bd5);c.drawCircle(w-dp(getContext(),100),h-dp(getContext(),25),dp(getContext(),8),p);c.drawText("Электрон",w-dp(getContext(),86),h-dp(getContext(),20),p);
            if(isDragging){p.setColor(dragging==1?0xffe66d58:0xff397bd5);c.drawCircle(dragX,dragY,dp(getContext(),11),p);}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            float x=e.getX(),y=e.getY(),w=getWidth(),h=getHeight(),cx=w*.5f,cy=h*.48f,unit=Math.min(w,h);
            if(e.getAction()==MotionEvent.ACTION_DOWN){
                if(y>h-dp(getContext(),55)&&x< w*.42f){dragging=1;isDragging=true;dragX=x;dragY=y;invalidate();return true;}
                if(y>h-dp(getContext(),55)&&x>w*.55f){dragging=2;isDragging=true;dragX=x;dragY=y;invalidate();return true;}
                return false;
            }
            if(e.getAction()==MotionEvent.ACTION_MOVE&&isDragging){dragX=x;dragY=y;invalidate();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP&&isDragging){
                boolean dropped=false;
                if(dragging==1&&Math.hypot(x-cx,y-cy)<unit*.27f&&protons[0]<10){protons[0]++;dropped=true;}
                if(dragging==2&&Math.abs(Math.hypot(x-cx,y-cy)-unit*.36f)<unit*.13f&&electrons[0]<10){electrons[0]++;dropped=true;}
                isDragging=false;dragging=0;invalidate();
                if(dropped){changed.run();}
                else if(message!=null)message.setText("Не попал в нужную область. Протон — в ядро, электрон — на синюю оболочку.");
                return true;
            }
            return true;
        }
    }

}
