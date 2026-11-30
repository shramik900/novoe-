package ru.znanie.next;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;

/**
 * First playable algebra-balance prototype.
 * The learner must apply the same inverse operation to both pans.
 */
public class AlgebraBalanceActivity extends Activity {
    private BalanceView board;
    private TextView status;
    private Button next;
    private int level=0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(246,249,255));
        getWindow().setNavigationBarColor(Color.rgb(246,249,255));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(14),dp(16),dp(12));
        root.setBackgroundColor(Color.rgb(246,249,255));
        String lessonTopic=getIntent().getStringExtra("lesson_topic");
        TextView title=new TextView(this);
        title.setText("⚖  Алгебраические весы");
        title.setTextColor(Color.rgb(31,48,78)); title.setTextSize(23); title.setGravity(Gravity.CENTER_VERTICAL);
        title.setTypeface(null,android.graphics.Typeface.BOLD); root.addView(title);
        if (lessonTopic != null && !lessonTopic.trim().isEmpty()) {
            TextView topicLabel = new TextView(this);
            topicLabel.setText(lessonTopic);
            topicLabel.setTextColor(Color.rgb(91,108,137));
            topicLabel.setTextSize(14);
            topicLabel.setPadding(0, dp(2), 0, dp(8));
            root.addView(topicLabel);
        }
        Button graphButton=new Button(this);graphButton.setText("Открыть интерактивный график функции");graphButton.setAllCaps(false);root.addView(graphButton,new LinearLayout.LayoutParams(-1,dp(46)));graphButton.setOnClickListener(v->startActivity(new Intent(this,AlgebraGraphActivity.class)));
        Button geometryButton=new Button(this);geometryButton.setText("Открыть 3D-лабораторию геометрии");geometryButton.setAllCaps(false);root.addView(geometryButton,new LinearLayout.LayoutParams(-1,dp(46)));geometryButton.setOnClickListener(v->startActivity(new Intent(this,GeometryLabActivity.class)));
        TextView intro=new TextView(this);
        intro.setText("Реши уравнение: перетащи −"+amount()+" сначала на одну чашу, затем на другую. Действие должно быть одинаковым!");
        intro.setTextColor(Color.rgb(91,108,137)); intro.setTextSize(14); intro.setPadding(0,dp(6),0,dp(8)); root.addView(intro);
        Algebra3DModelView model3d=new Algebra3DModelView(this);
        model3d.setContentDescription("Вращающаяся трёхмерная модель рычажных весов с чашами, шаром X и кубиками-грузами");
        root.addView(model3d,new LinearLayout.LayoutParams(-1,dp(158)));
        board=new BalanceView();
        root.addView(board,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this); status.setText("Перетащи карточку −"+amount()+" на левую или правую чашу."); status.setTextColor(Color.rgb(45,91,150)); status.setTextSize(14); status.setPadding(dp(4),dp(10),dp(4),dp(8)); root.addView(status);
        next=new Button(this); next.setText("Следующий уровень"); next.setEnabled(false); root.addView(next,new LinearLayout.LayoutParams(-1,dp(52)));
        next.setOnClickListener(v->{level=(level+1)%3;board.resetLevel();intro.setText("Реши уравнение: перетащи −"+amount()+" сначала на одну чашу, затем на другую. Действие должно быть одинаковым!");status.setText("Перетащи карточку −"+amount()+" на любую чашу.");next.setEnabled(false);});
        setContentView(root);
    }

    private int amount(){return level+2;}
    private int result(){return new int[]{3,5,5}[level];}
    private int rightStart(){return new int[]{5,8,9}[level];}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}

    private class BalanceView extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase=0,dragX,dragY;
        private boolean dragging=false,leftDone=false,rightDone=false,solved=false,animating=false;
        private float progress=0;
        private ValueAnimator idle,burst;
        private String message="";
        BalanceView(){super(AlgebraBalanceActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void resetLevel(){leftDone=false;rightDone=false;solved=false;animating=false;progress=0;message="";invalidate();}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();idle=ValueAnimator.ofFloat(0,6.28318f);idle.setDuration(3000);idle.setRepeatCount(ValueAnimator.INFINITE);idle.addUpdateListener(a->{phase=(Float)a.getAnimatedValue();invalidate();});idle.start();}
        @Override protected void onDetachedFromWindow(){if(idle!=null)idle.cancel();if(burst!=null)burst.cancel();super.onDetachedFromWindow();}
        private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){p.setShader(null);p.setColor(color);p.setTextSize(size);p.setTypeface(bold?android.graphics.Typeface.DEFAULT_BOLD:android.graphics.Typeface.DEFAULT);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);p.setTextAlign(Paint.Align.LEFT);}
        private void rounded(Canvas c,float l,float t,float r,float b,float rad,int color){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(l,t,r,b,rad,rad,p);}
        private void sphere(Canvas c,float x,float y,float r,int color){p.setShader(new RadialGradient(x-r*.32f,y-r*.38f,r,new int[]{Color.WHITE,color,Color.rgb(37,60,98)},new float[]{0f,.62f,1f},Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);}
        private void cube(Canvas c,float x,float y,float size,int color){float d=size*.30f;p.setColor(color);Path front=new Path();front.moveTo(x-size/2,y-size/2+d);front.lineTo(x+size/2,y-size/2+d);front.lineTo(x+size/2,y+size/2+d);front.lineTo(x-size/2,y+size/2+d);front.close();c.drawPath(front,p);p.setColor(Color.WHITE);p.setAlpha(110);Path top=new Path();top.moveTo(x-size/2,y-size/2+d);top.lineTo(x,y-size/2);top.lineTo(x+size/2,y-size/2+d);top.lineTo(x,y);top.close();c.drawPath(top,p);p.setAlpha(255);}
        private void drawPan(Canvas c,float cx,float cy,boolean left){
            float sway=(float)Math.sin(phase)*2.2f;
            float y=cy+(left?0:sway);
            p.setColor(Color.rgb(70,92,130));p.setStrokeWidth(5);p.setStyle(Paint.Style.STROKE);c.drawLine(cx,cy-78,cx,y+8,p);p.setStyle(Paint.Style.FILL);
            p.setShader(null);p.setColor(Color.rgb(80,105,145));p.setStrokeWidth(3);p.setStyle(Paint.Style.STROKE);c.drawLine(cx-76,y+8,cx+76,y+8,p);p.setStyle(Paint.Style.FILL);
            p.setColor(Color.rgb(119,145,185));c.drawOval(cx-82,y+6,cx+82,y+31,p);
            p.setColor(Color.rgb(205,220,243));c.drawOval(cx-72,y+4,cx+72,y+23,p);
            if(left){
                sphere(c,cx-30,y-24,20,Color.rgb(89,145,224));text(c,"X",cx-30,y-18,18,Color.WHITE,true);
                if(!leftDone){cube(c,cx+28,y-20,34,Color.rgb(236,166,71));text(c,"+"+amount(),cx+28,y-14,13,Color.WHITE,true);}
                else if(animating){text(c,"0",cx+28,y-14,20,Color.rgb(40,150,100),true);}
            } else {
                int count=rightDone?rightStart()-amount():rightStart();
                if(animating)count=rightStart()-amount();
                for(int i=0;i<Math.min(count,7);i++){float x=cx+(i%4-1.5f)*29;float yy=y-20-(i/4)*30;cube(c,x,yy,24,Color.rgb(117,111,205));}
            }
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();
            p.setShader(new android.graphics.LinearGradient(0,0,w,h,Color.rgb(225,239,255),Color.rgb(249,239,255),Shader.TileMode.CLAMP));c.drawRoundRect(0,0,w,h,24,24,p);p.setShader(null);
            text(c,"УРАВНЕНИЕ  •  УРОВЕНЬ "+(level+1),w/2,30,12,Color.rgb(76,99,145),true);
            text(c,"X + "+amount()+" = "+rightStart(),w/2,61,23,Color.rgb(43,65,104),true);
            float cy=h*.46f;
            p.setColor(Color.rgb(76,98,137));p.setStrokeWidth(8);c.drawLine(w/2,cy-100,w/2,cy+55,p);cube(c,w/2,cy-100,34,Color.rgb(73,116,187));
            drawPan(c,w*.27f,cy,true);drawPan(c,w*.73f,cy,false);
            text(c,"ЛЕВАЯ ЧАША",w*.27f,cy+60,11,Color.rgb(73,91,128),true);
            text(c,"ПРАВАЯ ЧАША",w*.73f,cy+60,11,Color.rgb(73,91,128),true);
            float dockY=h-72;
            rounded(c,w/2-68,dockY-28,w/2+68,dockY+28,16,Color.rgb(52,113,190));
            text(c,dragging?"ПЕРЕТАЩИ":"−"+amount(),w/2,dockY+7,20,Color.WHITE,true);
            text(c,leftDone&&!rightDone?"Теперь повтори то же действие справа":rightDone&&!leftDone?"Теперь повтори то же действие слева":"Перетащи карточку на чашу весов",w/2,h-12,11,Color.rgb(77,95,132),false);
            if(dragging){rounded(c,dragX-43,dragY-25,dragX+43,dragY+25,12,Color.rgb(39,102,181));text(c,"−"+amount(),dragX,dragY+7,18,Color.WHITE,true);}
            if(animating){for(int i=0;i<12;i++){double a=i*Math.PI/6;float r=18+progress*58;float x=w*.27f+(float)Math.cos(a)*r;float y=cy-20+(float)Math.sin(a)*r;p.setColor(Color.argb((int)(220*(1-progress)),255,190,75));c.drawCircle(x,y,5*(1-progress),p);}}
            if(solved){rounded(c,w*.18f,h*.70f,w*.82f,h*.83f,18,Color.rgb(226,248,237));text(c,"X = "+result()+"   ✓",w/2,h*.775f,24,Color.rgb(36,133,91),true);}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            float x=e.getX(),y=e.getY(),w=getWidth(),h=getHeight(),dockY=h-72;
            if(e.getAction()==MotionEvent.ACTION_DOWN){if(!solved&&y>dockY-40){dragging=true;dragX=x;dragY=y;invalidate();return true;}return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE&&dragging){dragX=x;dragY=y;invalidate();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP&&dragging){
                dragging=false;
                boolean left=x<w*.48f&&y>h*.25f&&y<h*.68f;
                boolean right=x>=w*.52f&&y>h*.25f&&y<h*.68f;
                if(left&&!leftDone){leftDone=true;message="Левая сторона готова";}
                else if(right&&!rightDone){rightDone=true;message="Правая сторона готова";}
                if(leftDone&&rightDone&&!solved)resolve();
                invalidate();performClick();return true;
            }
            return true;
        }
        private void resolve(){
            animating=true;progress=0;
            burst=ValueAnimator.ofFloat(0,1);burst.setDuration(850);burst.setInterpolator(new DecelerateInterpolator());
            burst.addUpdateListener(a->{progress=(Float)a.getAnimatedValue();invalidate();});
            burst.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){animating=false;solved=true;status.setText("Отлично! +"+amount()+" и −"+amount()+" превратились в 0. Теперь X = "+result()+".");next.setEnabled(true);invalidate();}});
            burst.start();
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}