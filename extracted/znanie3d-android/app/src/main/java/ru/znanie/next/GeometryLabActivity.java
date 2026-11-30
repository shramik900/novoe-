package ru.znanie.next;

import android.app.Activity;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Locale;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Interactive solid-geometry lab: rotate a solid and identify its properties. */
public final class GeometryLabActivity extends Activity {
    private ShapeView scene;
    private TextView title, question, feedback, scoreView;
    private int shape = 0; // cube, tetrahedron, triangular prism, square pyramid
    private int fact = 0;  // faces, edges, vertices
    private int score = 0, answered = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(246,249,255));
        getWindow().setNavigationBarColor(Color.rgb(246,249,255));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(10));
        root.setBackgroundColor(Color.rgb(246,249,255));

        TextView heading = new TextView(this);
        heading.setText("3D-лаборатория геометрии");
        heading.setContentDescription("3D-лаборатория геометрии");
        heading.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        heading.setTextColor(Color.rgb(31,48,78));
        heading.setTextSize(22);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(heading);

        TextView hint = new TextView(this);
        hint.setText("Вращай модель пальцем. Рассмотри фигуру со всех сторон и найди её свойства.");
        hint.setTextColor(Color.rgb(91,108,137));
        hint.setTextSize(14);
        hint.setPadding(0, dp(5), 0, dp(8));
        root.addView(hint);

        LinearLayout shapes = new LinearLayout(this);
        shapes.setOrientation(LinearLayout.HORIZONTAL);
        Button cube = button("Куб"), tetra = button("Тетраэдр");
        Button prism = button("Призма"), pyramid = button("Пирамида");
        shapes.addView(cube, new LinearLayout.LayoutParams(0, dp(44), 1));
        shapes.addView(tetra, new LinearLayout.LayoutParams(0, dp(44), 1));
        root.addView(shapes);
        LinearLayout moreShapes = new LinearLayout(this);
        moreShapes.setOrientation(LinearLayout.HORIZONTAL);
        moreShapes.addView(prism, new LinearLayout.LayoutParams(0, dp(44), 1));
        moreShapes.addView(pyramid, new LinearLayout.LayoutParams(0, dp(44), 1));
        root.addView(moreShapes);

        scene = new ShapeView();
        scene.setContentDescription("Вращаемая трёхмерная геометрическая фигура");
        root.addView(scene, new LinearLayout.LayoutParams(-1, 0, 1));

        title = new TextView(this);
        title.setTextColor(Color.rgb(38,63,105));
        title.setTextSize(17);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        question = new TextView(this);
        question.setTextColor(Color.rgb(71,88,121));
        question.setTextSize(15);
        question.setGravity(Gravity.CENTER);
        question.setPadding(0, dp(5), 0, dp(5));
        root.addView(question);

        LinearLayout answers = new LinearLayout(this);
        answers.setOrientation(LinearLayout.VERTICAL);
        int[] values = {4,5,6,8,9,12};
        for (int row=0;row<2;row++) {
            LinearLayout answerRow = new LinearLayout(this);
            answerRow.setOrientation(LinearLayout.HORIZONTAL);
            for (int col=0;col<3;col++) {
                final int value=values[row*3+col];
                Button choice=button(String.valueOf(value));
                answerRow.addView(choice,new LinearLayout.LayoutParams(0,dp(42),1));
                choice.setOnClickListener(v -> check(value));
            }
            answers.addView(answerRow);
        }
        root.addView(answers);

        feedback = new TextView(this);
        feedback.setTextColor(Color.rgb(45,91,150));
        feedback.setTextSize(14);
        feedback.setGravity(Gravity.CENTER);
        feedback.setPadding(0, dp(5), 0, dp(2));
        root.addView(feedback);
        scoreView = new TextView(this);
        scoreView.setTextColor(Color.rgb(91,108,137));
        scoreView.setTextSize(12);
        scoreView.setGravity(Gravity.CENTER);
        root.addView(scoreView);

        Button next = button("Следующий вопрос");
        root.addView(next, new LinearLayout.LayoutParams(-1, dp(48)));
        cube.setOnClickListener(v -> selectShape(0));
        tetra.setOnClickListener(v -> selectShape(1));
        prism.setOnClickListener(v -> selectShape(2));
        pyramid.setOnClickListener(v -> selectShape(3));
        next.setOnClickListener(v -> {
            fact=(fact+1)%3;
            feedback.setText("");
            updateQuestion();
        });
        setContentView(root);
        updateQuestion();
    }

    private Button button(String text) {
        Button b=new Button(this); b.setText(text); b.setAllCaps(false);
        b.setTextSize(14); return b;
    }
    private int dp(float v) { return (int)(v*getResources().getDisplayMetrics().density+.5f); }
    private void selectShape(int value) {
        shape=value; fact=0; feedback.setText(""); scene.setShape(value); updateQuestion();
    }
    private int correct() {
        int[][] properties={{6,12,8},{4,6,4},{5,9,6},{5,8,5}};
        return properties[shape][fact];
    }
    private String factName() { return new String[]{"граней","рёбер","вершин"}[fact]; }
    private void updateQuestion() {
        String[] names={"КУБ  •  6 квадратных граней","ТЕТРАЭДР  •  4 треугольные грани",
                "ТРИУГОЛЬНАЯ ПРИЗМА  •  5 граней","ЧЕТЫРЁХУГОЛЬНАЯ ПИРАМИДА  •  5 граней"};
        title.setText(names[shape]);
        title.setContentDescription(names[shape].split("  •")[0]);
        title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        question.setText(String.format(Locale.getDefault(),
                "Сколько у этой фигуры %s?", factName()));
        scoreView.setText("Верно: "+score+" из "+answered);
    }
    private void check(int value) {
        answered++;
        if(value==correct()) {
            score++;
            String result = "✓ Верно! У фигуры "+correct()+" "+factName()+".";
            feedback.setText(result);
            feedback.setContentDescription(result);
            feedback.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            feedback.setTextColor(Color.rgb(35,137,91));
        } else {
            String result = "Пока нет. Посчитай "+factName()+" на вращающейся модели ещё раз.";
            feedback.setText(result);
            feedback.setContentDescription(result);
            feedback.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            feedback.setTextColor(Color.rgb(190,93,65));
        }
        scoreView.setText("Верно: "+score+" из "+answered);
    }

    @Override protected void onResume() { super.onResume(); if(scene!=null) scene.onResume(); }
    @Override protected void onPause() { if(scene!=null) scene.onPause(); super.onPause(); }

    private final class ShapeView extends GLSurfaceView {
        private final ShapeRenderer renderer;
        private float lastX,lastY,lastSpan;
        private float span(MotionEvent e) {
            if(e.getPointerCount()<2) return 0f;
            float dx=e.getX(0)-e.getX(1),dy=e.getY(0)-e.getY(1);
            return (float)Math.sqrt(dx*dx+dy*dy);
        }
        ShapeView() {
            super(GeometryLabActivity.this);
            setEGLContextClientVersion(2);
            renderer=new ShapeRenderer();
            setRenderer(renderer);
            setRenderMode(RENDERMODE_CONTINUOUSLY);
            setBackgroundColor(Color.rgb(231,240,255));
        }
        void setShape(int value) { renderer.shape=value; }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();lastSpan=0f;return true;}
            if(action==MotionEvent.ACTION_POINTER_DOWN){lastSpan=span(e);return true;}
            if(action==MotionEvent.ACTION_MOVE){
                if(e.getPointerCount()>=2){
                    float currentSpan=span(e);
                    if(lastSpan>0f&&currentSpan>0f) renderer.zoom(lastSpan/currentSpan);
                    lastSpan=currentSpan;
                } else {
                    float dx=e.getX()-lastX,dy=e.getY()-lastY;
                    renderer.rotate(dx,dy);lastX=e.getX();lastY=e.getY();
                }
                return true;
            }
            if(action==MotionEvent.ACTION_POINTER_UP){lastSpan=0f;return true;}
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){lastSpan=0f;return true;}
            return true;
        }
    }

    private static final class ShapeRenderer implements GLSurfaceView.Renderer {
        volatile int shape=0;
        volatile float yaw=24f,pitch=-18f,cameraDistance=5.6f;
        private FloatBuffer vertices;
        private int count,program,position,color,mvpLocation;
        private final float[] projection=new float[16],view=new float[16],model=new float[16],mvp=new float[16];
        private static final String VERTEX="attribute vec3 aPosition; uniform mat4 uMvp; void main(){gl_Position=uMvp*vec4(aPosition,1.0);}";
        private static final String FRAGMENT="precision mediump float; uniform vec4 uColor; void main(){gl_FragColor=uColor;}";
        void rotate(float dx,float dy){yaw+=dx*.65f;pitch=Math.max(-80f,Math.min(80f,pitch+dy*.65f));}
        void zoom(float factor){cameraDistance=Math.max(3.8f,Math.min(9.0f,cameraDistance*factor));}
        @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){
            GLES20.glClearColor(.91f,.94f,1f,1f); GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            program=link(VERTEX,FRAGMENT);position=GLES20.glGetAttribLocation(program,"aPosition");
            color=GLES20.glGetUniformLocation(program,"uColor");mvpLocation=GLES20.glGetUniformLocation(program,"uMvp");
        }
        @Override public void onSurfaceChanged(GL10 gl,int w,int h){
            GLES20.glViewport(0,0,w,h);float ratio=(float)w/Math.max(1,h);
            Matrix.frustumM(projection,0,-ratio,ratio,-1,1,2,20);
            Matrix.setLookAtM(view,0,0,0,cameraDistance,0,0,0,0,1,0);
        }
        @Override public void onDrawFrame(GL10 gl){
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            float[] data=shape==0?cube():shape==1?tetra():shape==2?triangularPrism():squarePyramid();count=data.length/3;
            if(vertices==null||vertices.capacity()!=data.length){
                vertices=ByteBuffer.allocateDirect(data.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            }
            vertices.clear();vertices.put(data).position(0);
            Matrix.setLookAtM(view,0,0,0,cameraDistance,0,0,0,0,1,0);
            Matrix.setIdentityM(model,0);Matrix.rotateM(model,0,yaw,0,1,0);Matrix.rotateM(model,0,pitch,1,0,0);
            Matrix.multiplyMM(mvp,0,view,0,model,0);Matrix.multiplyMM(mvp,0,projection,0,mvp,0);
            GLES20.glUseProgram(program);GLES20.glUniformMatrix4fv(mvpLocation,1,false,mvp,0);
            float[][] colors={{.18f,.48f,.88f},{.52f,.32f,.76f},{.12f,.62f,.55f},{.88f,.48f,.20f}};
            GLES20.glUniform4f(color,colors[shape][0],colors[shape][1],colors[shape][2],1f);
            GLES20.glEnableVertexAttribArray(position);GLES20.glVertexAttribPointer(position,3,GLES20.GL_FLOAT,false,12,vertices);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,count);GLES20.glDisableVertexAttribArray(position);
        }
        private static float[] cube(){
            float[] p={-1,-1,1, 1,-1,1, 1,1,1, -1,-1,1, 1,1,1, -1,1,1,
                1,-1,-1, -1,-1,-1, -1,1,-1, 1,-1,-1, -1,1,-1, 1,1,-1,
                -1,-1,-1, -1,-1,1, -1,1,1, -1,-1,-1, -1,1,1, -1,1,-1,
                1,-1,1, 1,-1,-1, 1,1,-1, 1,-1,1, 1,1,-1, 1,1,1,
                -1,1,1, 1,1,1, 1,1,-1, -1,1,1, 1,1,-1, -1,1,-1,
                -1,-1,-1, 1,-1,-1, 1,-1,1, -1,-1,-1, 1,-1,1, -1,-1,1};
            return p;
        }
        private static float[] tetra(){
            float[] a={0,1.25f,0,-1,-.8f,1,1,-.8f,1};
            float[] b={0,1.25f,0,1,-.8f,1,0,-.8f,-1};
            float[] c={0,1.25f,0,0,-.8f,-1,-1,-.8f,1};
            float[] d={-1,-.8f,1,0,-.8f,-1,1,-.8f,1};
            float[] out=new float[36];System.arraycopy(a,0,out,0,9);System.arraycopy(b,0,out,9,9);
            System.arraycopy(c,0,out,18,9);System.arraycopy(d,0,out,27,9);return out;
        }
        private static float[] triangularPrism(){
            return new float[]{
                -1,-.8f,-.7f, 1,-.8f,-.7f, 0,-.8f,1,
                -1,.8f,-.7f, 0,.8f,1, 1,.8f,-.7f,
                -1,-.8f,-.7f, -1,.8f,-.7f, 1,.8f,-.7f,
                -1,-.8f,-.7f, 1,.8f,-.7f, 1,-.8f,-.7f,
                1,-.8f,-.7f, 1,.8f,-.7f, 0,.8f,1,
                1,-.8f,-.7f, 0,.8f,1, 0,-.8f,1,
                0,-.8f,1, 0,.8f,1, -1,.8f,-.7f,
                0,-.8f,1, -1,.8f,-.7f, -1,-.8f,-.7f
            };
        }
        private static float[] squarePyramid(){
            return new float[]{
                -.9f,-.8f,-.9f, .9f,-.8f,-.9f, .9f,-.8f,.9f,
                -.9f,-.8f,-.9f, .9f,-.8f,.9f, -.9f,-.8f,.9f,
                -.9f,-.8f,-.9f, .9f,-.8f,-.9f, 0,1,0,
                .9f,-.8f,-.9f, .9f,-.8f,.9f, 0,1,0,
                .9f,-.8f,.9f, -.9f,-.8f,.9f, 0,1,0,
                -.9f,-.8f,.9f, -.9f,-.8f,-.9f, 0,1,0
            };
        }
        private static int compile(int type,String source){
            int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,source);GLES20.glCompileShader(s);
            int[] ok=new int[1];GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);
            if(ok[0]==0)throw new RuntimeException("Geometry shader: "+GLES20.glGetShaderInfoLog(s));return s;
        }
        private static int link(String v,String f){
            int p=GLES20.glCreateProgram();GLES20.glAttachShader(p,compile(GLES20.GL_VERTEX_SHADER,v));
            GLES20.glAttachShader(p,compile(GLES20.GL_FRAGMENT_SHADER,f));GLES20.glLinkProgram(p);
            int[] ok=new int[1];GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);
            if(ok[0]==0)throw new RuntimeException("Geometry program: "+GLES20.glGetProgramInfoLog(p));return p;
        }
    }
}