package ru.znanie.next;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Guided physics experiments with adjustable parameters and immediate visual feedback. */
public final class PhysicsLabActivity extends Activity {
    private static final int INK=0xff263650, MUTED=0xff71819a, BLUE=0xff5275df, GREEN=0xff168b65;
    private int mode=0;
    private int value=70;
    private boolean running=false, circuitClosed=false;
    private final boolean[] completed=new boolean[3];
    private TextView heading, instruction, reading, formula, feedback, score;
    private ExperimentView experiment;
    private SeekBar slider;
    private Button actionButton;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xfff6f8fd);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout shell=column();
        shell.setBackgroundColor(0xfff6f8fd);
        shell.setPadding(dp(16),dp(12),dp(16),dp(12));
        TextView title=label("⚛  ФИЗИЧЕСКАЯ ЛАБОРАТОРИЯ",21,INK,true);
        shell.addView(title);
        shell.addView(label("Проводи опыты: меняй параметры, наблюдай результат и делай выводы.",13,MUTED,false));
        LinearLayout tabs=row();
        String[] tabNames={"Маятник","Электрическая цепь","Наклонная плоскость"};
        for(int i=0;i<3;i++){
            final int selected=i;
            Button b=button(tabNames[i]);
            b.setTextSize(11);
            tabs.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
            b.setOnClickListener(v->selectMode(selected));
        }
        shell.addView(tabs);
        heading=label("",17,INK,true); heading.setPadding(0,dp(10),0,dp(3)); shell.addView(heading);
        instruction=label("",13,MUTED,false); shell.addView(instruction);
        experiment=new ExperimentView();
        shell.addView(experiment,new LinearLayout.LayoutParams(-1,dp(230)));
        reading=label("",14,BLUE,true); reading.setPadding(dp(4),dp(8),dp(4),dp(4)); shell.addView(reading);
        formula=label("",13,INK,false); formula.setPadding(dp(4),dp(3),dp(4),dp(8)); shell.addView(formula);
        slider=new SeekBar(this); shell.addView(slider);
        actionButton=button("Запустить опыт"); shell.addView(actionButton,new LinearLayout.LayoutParams(-1,dp(46)));
        Button verify=button("Проверить вывод"); shell.addView(verify,new LinearLayout.LayoutParams(-1,dp(46)));
        feedback=label("Изучи опыт и выполни задание.",14,MUTED,false); feedback.setGravity(Gravity.CENTER); feedback.setPadding(dp(4),dp(8),dp(4),dp(5)); shell.addView(feedback);
        score=label("",12,MUTED,false); score.setGravity(Gravity.CENTER); shell.addView(score);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(shell);
        setContentView(scroll);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar s,int progress,boolean fromUser){
                value=minimum()+progress; updateReadout();
            }
            @Override public void onStartTrackingTouch(SeekBar s){}
            @Override public void onStopTrackingTouch(SeekBar s){}
        });
        actionButton.setOnClickListener(v->{
            if(mode==1){circuitClosed=!circuitClosed; actionButton.setText(circuitClosed?"Разомкнуть цепь":"Замкнуть цепь");}
            else {running=!running;actionButton.setText(running?"Остановить опыт":"Запустить опыт");}
            experiment.invalidate();updateReadout();
        });
        verify.setOnClickListener(v->verifyExperiment());
        selectMode(0);
    }

    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        return t;
    }
    private Button button(String s){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setTextSize(13);
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setColor(BLUE);d.setCornerRadius(dp(13));b.setBackground(d);return b;
    }
    private int minimum(){return mode==0?20:mode==1?1:10;}
    private int maximum(){return mode==0?100:mode==1?12:60;}
    private void selectMode(int next){
        mode=next;running=false;circuitClosed=false;
        value=mode==0?70:mode==1?3:25;
        String[] titles={"Опыт 1. Маятник — период колебаний","Опыт 2. Электрическая цепь — закон Ома","Опыт 3. Наклонная плоскость — сила тяжести"};
        String[] instructions={
            "Меняй длину нити и наблюдай, как меняется период колебаний. Запусти маятник.",
            "Измени напряжение источника. Замкни цепь и проследи, загорится ли лампа.",
            "Измени угол наклона. Наблюдай, как меняется движение бруска по плоскости."
        };
        String[] formulas={"T = 2π √(L / g)    •    g ≈ 9,81 м/с²","I = U / R, R = 10 Ом    •    ток появляется только в замкнутой цепи","F вдоль плоскости = m g sin(α)"};
        heading.setText(titles[mode]);instruction.setText(instructions[mode]);formula.setText(formulas[mode]);
        slider.setMax(maximum()-minimum());slider.setProgress(value-minimum());
        actionButton.setText(mode==1?"Замкнуть цепь":"Запустить опыт");
        feedback.setText("Изучи опыт и выполни задание.");updateReadout();experiment.invalidate();updateScore();
    }
    private void updateReadout(){
        if(mode==0){
            double period=PhysicsLabMath.pendulumPeriodSeconds(value);
            reading.setText(String.format(Locale.getDefault(),"Длина нити: %d см   •   период: %.2f с",value,period));
        }else if(mode==1){
            double current=PhysicsLabMath.circuitCurrentAmps(value,circuitClosed,10.0);
            reading.setText(String.format(Locale.getDefault(),"Напряжение: %d В   •   ток: %.2f А   •   %s",value,current,circuitClosed?"цепь замкнута":"цепь разомкнута"));
        }else{
            double force=PhysicsLabMath.inclineForceNewtons(2.0,value);
            reading.setText(String.format(Locale.getDefault(),"Угол: %d°   •   сила вдоль плоскости: %.1f Н",value,force));
        }
        experiment.invalidate();
    }
    private void verifyExperiment(){
        boolean ok=PhysicsLabMath.experimentPassed(mode,value,circuitClosed);
        if(!ok){
            feedback.setText(mode==0?"Увеличь длину нити как минимум до 75 см и сравни период.":mode==1?"Замкни цепь и установи напряжение не менее 5 В.":"Выбери угол от 35° до 50° и сравни движение.");
            feedback.setTextColor(0xffb65d48);return;
        }
        if(!completed[mode]){
            completed[mode]=true;
            int points=getSharedPreferences("znayka_profile",MODE_PRIVATE).getInt("points",0)+10;
            getSharedPreferences("znayka_profile",MODE_PRIVATE).edit().putInt("points",points).apply();
        }
        feedback.setText("✓ Опыт выполнен! Ты изменил параметр, наблюдал результат и сделал вывод. +10 баллов.");
        feedback.setTextColor(GREEN);updateScore();
    }
    private void updateScore(){int n=0;for(boolean b:completed)if(b)n++;score.setText("Опыты выполнены: "+n+" из 3");}

    private final class ExperimentView extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect=new RectF();
        ExperimentView(){super(PhysicsLabActivity.this);setBackgroundColor(0xffeaf1ff);}
        private void line(Canvas c,float x1,float y1,float x2,float y2,int color,float width){
            p.setColor(color);p.setStrokeWidth(width);p.setStyle(Paint.Style.STROKE);c.drawLine(x1,y1,x2,y2,p);p.setStyle(Paint.Style.FILL);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();
            if(mode==0)drawPendulum(c,w,h);else if(mode==1)drawCircuit(c,w,h);else drawRamp(c,w,h);
        }
        private void drawPendulum(Canvas c,float w,float h){
            float pivot=w*.5f,top=h*.13f,len=h*.59f;
            p.setColor(0xff637795);p.setStrokeWidth(dp(4));c.drawLine(pivot,top-12,pivot,top,p);
            p.setColor(0xffd0d9e8);c.drawCircle(pivot,top,dp(9),p);
            double angle=running?Math.sin((System.currentTimeMillis()%1800)/1800.0*Math.PI*2)*.42:.12;
            float x=pivot+(float)Math.sin(angle)*len,y=top+(float)Math.cos(angle)*len;
            line(c,pivot,top,x,y,0xff566d91,dp(3));
            p.setColor(0xffffb44d);c.drawCircle(x,y,dp(21),p);
            p.setColor(0xff8c5c22);c.drawCircle(x-dp(6),y-dp(5),dp(3),p);
            c.drawCircle(x+dp(6),y-dp(5),dp(3),p);
            p.setColor(0xff536783);p.setTextSize(dp(12));c.drawText(value+" см",dp(14),h-dp(14),p);
            if(running)postInvalidateDelayed(16);
        }
        private void drawCircuit(Canvas c,float w,float h){
            float left=w*.16f,right=w*.84f,top=h*.28f,bottom=h*.72f;
            line(c,left,top,right,top,0xff5d7698,dp(4));line(c,right,top,right,bottom,0xff5d7698,dp(4));
            line(c,right,bottom,left,bottom,0xff5d7698,dp(4));line(c,left,bottom,left,top,0xff5d7698,dp(4));
            p.setColor(0xff5876df);c.drawRoundRect(left-dp(17),top+dp(32),left+dp(17),bottom-dp(32),dp(7),dp(7),p);
            p.setColor(Color.WHITE);p.setTextSize(dp(12));c.drawText("U",left-dp(4),h*.53f,p);
            float cx=w*.5f,cy=bottom;
            p.setColor(circuitClosed?0xffffc84a:0xff9aa9bd);c.drawCircle(cx,cy,dp(23),p);
            p.setColor(circuitClosed?0xffffe7a1:0xffd6dce6);c.drawCircle(cx,cy,dp(13),p);
            if(circuitClosed){p.setColor(0x55ffb52e);c.drawCircle(cx,cy,dp(37),p);}
            p.setColor(0xff536783);p.setTextSize(dp(12));c.drawText(circuitClosed?"Лампа горит":"Лампа не горит",w*.38f,h*.91f,p);
            p.setTextSize(dp(11));c.drawText(value+" В",left-dp(10),top-dp(12),p);
        }
        private void drawRamp(Canvas c,float w,float h){
            float base=h*.78f,left=w*.16f,run=w*.65f,rise=(float)(run*Math.tan(Math.toRadians(value)));
            rise=Math.min(rise,h*.52f);float right=left+run,top=base-rise;
            p.setColor(0xffd4deed);Path ramp=new Path();ramp.moveTo(left,base);ramp.lineTo(right,base);ramp.lineTo(right,top);ramp.close();c.drawPath(ramp,p);
            line(c,left,base,right,top,0xff5476bd,dp(5));
            float progress=running?(System.currentTimeMillis()%2400)/2400f:.38f;
            float bx=left+(right-left)*progress,by=base-rise*progress;
            p.setColor(0xffffb44d);c.save();c.rotate(-value,bx,by-dp(12));c.drawRoundRect(bx-dp(17),by-dp(28),bx+dp(17),by+dp(4),dp(5),dp(5),p);c.restore();
            p.setColor(0xff536783);p.setTextSize(dp(13));c.drawText("α = "+value+"°",dp(14),h-dp(14),p);
            if(running)postInvalidateDelayed(16);
        }
    }
}