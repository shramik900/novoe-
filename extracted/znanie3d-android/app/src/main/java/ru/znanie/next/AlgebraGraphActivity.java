package ru.znanie.next;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Interactive coordinate plane: tune y=kx+b and drag a point onto the graph. */
public final class AlgebraGraphActivity extends Activity {
    private int k=1,b=1;
    private float pointX=1f,pointY=0f;
    private TextView status,formula;
    private GraphView graph;
    private LessonScene3DView scene3d;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(246,249,255));
        getWindow().setNavigationBarColor(Color.rgb(246,249,255));
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(14),dp(16),dp(12));root.setBackgroundColor(0xfff6f9ff);
        TextView title=new TextView(this);title.setText("График функции");title.setTextSize(24);title.setTextColor(0xff24334f);title.setTypeface(null,Typeface.BOLD);root.addView(title);
        TextView intro=new TextView(this);intro.setText("Измени коэффициенты k и b в формуле y = kx + b. Перетащи точку на прямую и проверь координаты.");intro.setTextSize(14);intro.setTextColor(0xff5b6c89);root.addView(intro);
        formula=new TextView(this);formula.setTextSize(19);formula.setTextColor(0xff315a9a);formula.setGravity(Gravity.CENTER);root.addView(formula,new LinearLayout.LayoutParams(-1,dp(42)));
        TextView sceneLabel=new TextView(this);sceneLabel.setText("ОБЪЁМНАЯ 3D-МОДЕЛЬ ГРАФИКА");sceneLabel.setTextSize(10);sceneLabel.setTextColor(0xff5876df);sceneLabel.setTypeface(null,Typeface.BOLD);root.addView(sceneLabel);
        scene3d=new LessonScene3DView(this,"Алгебра","График функции");root.addView(scene3d,new LinearLayout.LayoutParams(-1,dp(142)));
        graph=new GraphView();root.addView(graph,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this);status.setTextSize(14);status.setTextColor(0xff315a9a);status.setPadding(0,dp(8),0,dp(8));root.addView(status);
        addSlider(root,"Наклон k",0,6,4,true);
        addSlider(root,"Сдвиг b",0,6,4,false);
        Button verify=new Button(this);verify.setText("Проверить точку на графике");verify.setAllCaps(false);root.addView(verify);
        verify.setOnClickListener(v->{if(AlgebraGraphMath.isOnGraph(pointX,pointY,k,b)){status.setText("Верно! Точка лежит на графике функции.");verify.setText("Задание выполнено ✓");}else status.setText("Пока неверно. При x="+fmt(pointX)+" значение функции y="+fmt(k*pointX+b)+".");});
        refresh();setContentView(root);
    }
    @Override protected void onPause(){if(scene3d!=null)scene3d.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(scene3d!=null)scene3d.onResume();}
    private void addSlider(LinearLayout root,String label,int min,int max,int progress,boolean slope){
        TextView t=new TextView(this);t.setText(label);t.setTextColor(0xff24334f);root.addView(t);
        SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(progress-min);root.addView(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean user){if(slope)k=p+min-3;else b=p+min-3;refresh();}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        });
    }
    private void refresh(){formula.setText("y = "+k+"x "+(b<0?"− "+(-b):"+ "+b));status.setText("Точка: ("+fmt(pointX)+"; "+fmt(pointY)+")");if(graph!=null)graph.invalidate();}
    private String fmt(float n){return String.format(java.util.Locale.US,"%.1f",n).replace(".0","");}
    private final class GraphView extends View{
        final Paint p=new Paint(3);float left,top,scale,cx,cy;boolean dragging=false;
        GraphView(){super(AlgebraGraphActivity.this);setBackgroundColor(Color.WHITE);setContentDescription("Координатная плоскость с графиком линейной функции и перетаскиваемой точкой");}
        float sx(float x){return cx+x*scale;}float sy(float y){return cy-y*scale;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();cx=w*.5f;cy=h*.5f;scale=Math.min(w,h)/9f;
            p.setColor(0xffe6edf7);p.setStrokeWidth(1);
            for(int i=-4;i<=4;i++){c.drawLine(sx(i),0,sx(i),h,p);c.drawLine(0,sy(i),w,sy(i),p);}
            p.setColor(0xff536987);p.setStrokeWidth(dp(2));c.drawLine(0,cy,w,cy,p);c.drawLine(cx,0,cx,h,p);
            p.setTextSize(dp(10));for(int i=-4;i<=4;i++){if(i!=0){c.drawText(""+i,sx(i)+2,cy+dp(13),p);c.drawText(""+i,cx+dp(5),sy(i)-2,p);}}
            p.setColor(0xff5876df);p.setStrokeWidth(dp(3));float prevX=-4,prevY=k*prevX+b;
            for(float x=-3.99f;x<=4;x+=.05f){float y=k*x+b;c.drawLine(sx(prevX),sy(prevY),sx(x),sy(y),p);prevX=x;prevY=y;}
            p.setColor(0xffe66d58);c.drawCircle(sx(pointX),sy(pointY),dp(10),p);
            p.setColor(Color.WHITE);p.setTextSize(dp(10));c.drawText("P",sx(pointX)-dp(3),sy(pointY)+dp(4),p);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){float px=sx(pointX),py=sy(pointY);if(Math.hypot(e.getX()-px,e.getY()-py)<dp(35)){dragging=true;return true;}return false;}
            if(e.getAction()==MotionEvent.ACTION_MOVE&&dragging){pointX=Math.max(-4,Math.min(4,(e.getX()-cx)/scale));pointY=Math.max(-4,Math.min(4,(cy-e.getY())/scale));invalidate();status.setText("Точка: ("+fmt(pointX)+"; "+fmt(pointY)+")");return true;}
            if(e.getAction()==MotionEvent.ACTION_UP&&dragging){dragging=false;return true;}return dragging;
        }
    }
}
