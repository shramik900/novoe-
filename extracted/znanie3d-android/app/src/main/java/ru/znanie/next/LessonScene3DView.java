package ru.znanie.next;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.view.MotionEvent;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Lightweight interactive OpenGL ES 2.0 lesson scene.
 * A shaded 3D core and orbiting satellites respond to finger rotation.
 */
public final class LessonScene3DView extends GLSurfaceView {
    private final SceneRenderer renderer;
    private float lastX, lastY, downX, downY;
    private boolean horizontalGesture, gestureClaimed;

    public LessonScene3DView(Context context, String subject, String topic) {
        super(context);
        setEGLContextClientVersion(2);
        renderer = new SceneRenderer(subject == null ? "" : subject, topic == null ? "" : topic);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        setFocusable(true);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        int action = event.getAction();
        if (action == MotionEvent.ACTION_DOWN) {
            // Let the parent ScrollView keep ownership of vertical swipes.
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            lastX = x;
            lastY = y;
            downX = x;
            downY = y;
            horizontalGesture = false;
            gestureClaimed = false;
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float totalX = x - downX;
            float totalY = y - downY;
            float slop = 12f * getResources().getDisplayMetrics().density;
            if (!gestureClaimed && (Math.abs(totalX) > slop || Math.abs(totalY) > slop)) {
                gestureClaimed = true;
                horizontalGesture = Math.abs(totalX) > Math.abs(totalY) * 1.15f;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(horizontalGesture);
                }
            }
            if (horizontalGesture) {
                renderer.drag(x - lastX, y - lastY);
            }
            lastX = x;
            lastY = y;
            // A vertical gesture belongs to the enclosing lesson ScrollView.
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            if (horizontalGesture) renderer.nextStep();
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return true;
    }

    @Override public void onPause() { super.onPause(); }
    @Override public void onResume() { super.onResume(); }

    private static final class SceneRenderer implements GLSurfaceView.Renderer {
        private static final String VERTEX =
            "attribute vec3 aPosition; attribute vec3 aNormal; uniform mat4 uMvp; uniform mat4 uModel; " +
            "varying float vLight; void main(){ vec3 n=normalize(mat3(uModel)*aNormal); " +
            "vLight=0.28+0.72*max(dot(n,normalize(vec3(-0.35,0.65,1.0))),0.0); gl_Position=uMvp*vec4(aPosition,1.0); }";
        private static final String FRAGMENT =
            "precision mediump float; uniform vec4 uColor; varying float vLight; " +
            "void main(){ gl_FragColor=vec4(uColor.rgb*vLight,uColor.a); }";
        private final String subject, topic;
        private final float[] projection = new float[16], view = new float[16];
        private final float[] model = new float[16], mvp = new float[16], temp = new float[16];
        private FloatBuffer vertices;
        private ShortBuffer indices;
        private int indexCount, program, positionHandle, normalHandle, mvpHandle, modelHandle, colorHandle;
        private volatile float dragX, dragY;
        private volatile int practiceStep;
        void nextStep() { practiceStep = (practiceStep + 1) % 4; }
        private float rotationX = -12f, rotationY = 0f;
        private long started;

        SceneRenderer(String subject, String topic) { this.subject = subject.toLowerCase(java.util.Locale.ROOT); this.topic = topic.toLowerCase(java.util.Locale.ROOT); }
        void drag(float dx, float dy) { dragX += dx * 0.55f; dragY += dy * 0.45f; }

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            GLES20.glClearColor(0.91f, 0.95f, 1f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            program = GLES20.glCreateProgram();
            int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX), fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
            GLES20.glAttachShader(program, vs); GLES20.glAttachShader(program, fs); GLES20.glLinkProgram(program);
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
            normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
            mvpHandle = GLES20.glGetUniformLocation(program, "uMvp");
            modelHandle = GLES20.glGetUniformLocation(program, "uModel");
            colorHandle = GLES20.glGetUniformLocation(program, "uColor");
            buildSphere(); started = System.currentTimeMillis();
        }
        private int compile(int type, String source) {
            int shader = GLES20.glCreateShader(type); GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader); return shader;
        }
        private void buildSphere() {
            int stacks=28, slices=36;
            float[] data=new float[(stacks+1)*(slices+1)*6]; int p=0;
            for(int i=0;i<=stacks;i++){
                double phi=Math.PI*i/stacks;
                for(int j=0;j<=slices;j++){
                    double theta=2*Math.PI*j/slices;
                    float x=(float)(Math.sin(phi)*Math.cos(theta)), y=(float)Math.cos(phi), z=(float)(Math.sin(phi)*Math.sin(theta));
                    data[p++]=x;data[p++]=y;data[p++]=z;data[p++]=x;data[p++]=y;data[p++]=z;
                }
            }
            short[] ix=new short[stacks*slices*6];p=0;
            for(int i=0;i<stacks;i++)for(int j=0;j<slices;j++){
                short a=(short)(i*(slices+1)+j), b=(short)(a+slices+1);
                ix[p++]=a;ix[p++]=b;ix[p++]=(short)(a+1);ix[p++]=(short)(a+1);ix[p++]=b;ix[p++]=(short)(b+1);
            }
            ByteBuffer vb=ByteBuffer.allocateDirect(data.length*4).order(ByteOrder.nativeOrder());vertices=vb.asFloatBuffer();vertices.put(data).position(0);
            ByteBuffer ib=ByteBuffer.allocateDirect(ix.length*2).order(ByteOrder.nativeOrder());indices=ib.asShortBuffer();indices.put(ix).position(0);indexCount=ix.length;
        }
        @Override public void onSurfaceChanged(GL10 gl,int width,int height){
            GLES20.glViewport(0,0,width,height);
            Matrix.perspectiveM(projection,0,38f,(float)width/Math.max(1,height),0.1f,30f);
            Matrix.setLookAtM(view,0,0f,0f,5.2f,0f,0f,0f,0f,1f,0f);
        }
        @Override public void onDrawFrame(GL10 gl){
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            rotationX += (dragY); rotationY += 0.22f + dragX;
            dragX=0;dragY=0;
            long elapsed=System.currentTimeMillis()-started;
            float bob=(float)Math.sin(elapsed/850.0)*0.07f;
            float phase=(float)(elapsed/950.0);
            if(subject.contains("хими")){ drawSphere(0f,bob,0f,0.42f,rotationX,rotationY,new float[]{0.95f,0.43f,0.28f,1f}); for(int i=0;i<3;i++){float q=phase*(0.8f+i*0.25f)+i*2.1f;drawSphere((float)Math.cos(q)*(0.88f+i*0.13f),(float)Math.sin(q)*(0.50f+i*0.10f),(float)Math.sin(q*0.7f)*0.28f,0.105f,rotationX,rotationY,new float[]{0.22f,0.55f,0.98f,1f});}}
            else if(subject.contains("биолог")){drawSphere(0f,bob,0f,1.05f,rotationX,rotationY,new float[]{0.34f,0.72f,0.58f,0.22f});drawSphere(0f,0.05f,0.08f,0.36f,rotationX,rotationY,new float[]{0.63f,0.43f,0.88f,1f});for(int i=0;i<4;i++){float q=phase+i*1.57f;drawEllipsoid((float)Math.cos(q)*0.62f,(float)Math.sin(q*1.2f)*0.48f,(float)Math.sin(q)*0.48f,0.30f,0.12f,0.15f,rotationX,rotationY,new float[]{0.98f,0.62f,0.28f,1f});}}
            else if(subject.contains("физик")){float swing=(float)Math.sin(phase*0.8f+practiceStep*0.28f)*0.52f;drawEllipsoid(0f,0.52f,-0.05f,0.045f,0.95f,0.045f,rotationX,rotationY,new float[]{0.38f,0.43f,0.54f,1f});drawSphere(swing,-0.50f,-0.05f,0.27f,rotationX,rotationY,new float[]{0.95f,0.47f,0.25f,1f});drawSphere(0f,1.42f,-0.05f,0.18f,rotationX,rotationY,new float[]{0.28f,0.55f,0.88f,1f});}
            else if(subject.contains("географ")){drawSphere(0f,bob,0f,1.08f,rotationX,rotationY,new float[]{0.20f,0.48f,0.82f,1f});drawEllipsoid(-0.34f,0.42f,0.72f,0.28f,0.18f,0.08f,rotationX,rotationY,new float[]{0.30f,0.72f,0.43f,1f});drawEllipsoid(0.42f,-0.20f,0.70f,0.20f,0.34f,0.08f,rotationX,rotationY,new float[]{0.30f,0.72f,0.43f,1f});drawEllipsoid(-0.58f,-0.42f,0.36f,0.15f,0.24f,0.07f,rotationX,rotationY,new float[]{0.30f,0.72f,0.43f,1f});}
            else if(subject.contains("литератур")){drawEllipsoid(-0.43f,0f,0f,0.52f,0.72f,0.10f,rotationX,rotationY,new float[]{0.92f,0.82f,0.62f,1f});drawEllipsoid(0.43f,0f,0f,0.52f,0.72f,0.10f,rotationX,rotationY,new float[]{0.98f,0.91f,0.76f,1f});drawEllipsoid(0f,0f,0.02f,0.08f,0.75f,0.13f,rotationX,rotationY,new float[]{0.55f,0.25f,0.18f,1f});for(int i=0;i<5;i++){float y=0.42f-i*0.19f;drawEllipsoid(-0.40f,y,0.12f,0.30f,0.012f,0.012f,rotationX,rotationY,new float[]{0.48f,0.40f,0.31f,1f});drawEllipsoid(0.40f,y,0.12f,0.30f,0.012f,0.012f,rotationX,rotationY,new float[]{0.48f,0.40f,0.31f,1f});}}
            else if((subject.contains("алгеб")||subject.contains("математ"))&&(topic.contains("уравнен")||topic.contains("равенств"))){drawEllipsoid(0f,0.12f,0f,1.12f,0.055f,0.07f,rotationX,rotationY,new float[]{0.35f,0.43f,0.58f,1f});drawEllipsoid(0f,-0.48f,0f,0.10f,0.62f,0.10f,rotationX,rotationY,new float[]{0.38f,0.47f,0.64f,1f});drawEllipsoid(0f,-1.05f,0f,0.72f,0.10f,0.42f,rotationX,rotationY,new float[]{0.48f,0.57f,0.72f,1f});drawEllipsoid(-0.78f,-0.15f,0f,0.56f,0.045f,0.34f,rotationX,rotationY,new float[]{0.95f,0.68f,0.28f,1f});drawEllipsoid(0.78f,-0.15f,0f,0.56f,0.045f,0.34f,rotationX,rotationY,new float[]{0.95f,0.68f,0.28f,1f});drawSphere(-0.78f,0.05f,0f,0.22f,rotationX,rotationY,new float[]{0.36f,0.62f,0.91f,1f});drawSphere(0.78f,0.05f,0f,0.22f,rotationX,rotationY,new float[]{0.36f,0.62f,0.91f,1f});}
            else if(subject.contains("алгеб")||subject.contains("математ")){drawEllipsoid(0f,0f,0f,1.15f,0.025f,0.025f,rotationX,rotationY,new float[]{0.25f,0.34f,0.52f,1f});drawEllipsoid(0f,0f,0f,0.025f,1.12f,0.025f,rotationX,rotationY,new float[]{0.25f,0.34f,0.52f,1f});for(int i=0;i<9;i++){float x=(i-4)*0.22f,y=0.42f*x*x-0.65f;drawSphere(x,y,0.08f,0.075f,rotationX,rotationY,new float[]{0.52f,0.38f,0.91f,1f});}}
            else {drawSphere(0f,bob,0f,1.12f,rotationX,rotationY,mainColor());for(int i=0;i<3;i++){float q=phase+i*2.1f;drawSphere((float)Math.cos(q)*1.42f,(float)Math.sin(q)*0.45f,(float)Math.sin(q)*0.5f,0.18f,rotationX,rotationY,new float[]{1f,0.66f,0.28f,1f});}}
        }
        private void drawEllipsoid(float x,float y,float z,float sx,float sy,float sz,float rx,float ry,float[] color){
            Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.rotateM(model,0,rx,1f,0f,0f);Matrix.rotateM(model,0,ry,0f,1f,0f);Matrix.scaleM(model,0,sx,sy,sz);Matrix.multiplyMM(temp,0,view,0,model,0);Matrix.multiplyMM(mvp,0,projection,0,temp,0);
            GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0);GLES20.glUniformMatrix4fv(modelHandle,1,false,model,0);GLES20.glUniform4fv(colorHandle,1,color,0);
            vertices.position(0);GLES20.glVertexAttribPointer(positionHandle,3,GLES20.GL_FLOAT,false,24,vertices);GLES20.glEnableVertexAttribArray(positionHandle);vertices.position(3);GLES20.glVertexAttribPointer(normalHandle,3,GLES20.GL_FLOAT,false,24,vertices);GLES20.glEnableVertexAttribArray(normalHandle);indices.position(0);GLES20.glDrawElements(GLES20.GL_TRIANGLES,indexCount,GLES20.GL_UNSIGNED_SHORT,indices);
        }
        private float[] mainColor(){
            if(subject.contains("биолог")) return new float[]{0.32f,0.72f,0.58f,1f};
            if(subject.contains("физик")||subject.contains("хими")) return new float[]{0.31f,0.57f,0.91f,1f};
            if(subject.contains("географ")) return new float[]{0.25f,0.63f,0.78f,1f};
            if(subject.contains("истор")) return new float[]{0.75f,0.52f,0.32f,1f};
            if(subject.contains("математ")||subject.contains("алгеб")) return new float[]{0.46f,0.48f,0.88f,1f};
            if(subject.contains("татар")) return new float[]{0.22f,0.62f,0.50f,1f};
            if(subject.contains("литератур")) return new float[]{0.72f,0.36f,0.55f,1f};
            if(subject.contains("информ")) return new float[]{0.22f,0.68f,0.70f,1f};
            return new float[]{0.48f,0.56f,0.86f,1f};
        }
        private void drawSphere(float x,float y,float z,float scale,float rx,float ry,float[] color){
            Matrix.setIdentityM(model,0);
            Matrix.translateM(model,0,x,y,z);
            Matrix.rotateM(model,0,rx,1f,0f,0f);
            Matrix.rotateM(model,0,ry,0f,1f,0f);
            Matrix.scaleM(model,0,scale,scale,scale);
            Matrix.multiplyMM(temp,0,view,0,model,0);
            Matrix.multiplyMM(mvp,0,projection,0,temp,0);
            GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0);
            GLES20.glUniformMatrix4fv(modelHandle,1,false,model,0);
            GLES20.glUniform4fv(colorHandle,1,color,0);
            vertices.position(0); GLES20.glVertexAttribPointer(positionHandle,3,GLES20.GL_FLOAT,false,24,vertices); GLES20.glEnableVertexAttribArray(positionHandle);
            vertices.position(3); GLES20.glVertexAttribPointer(normalHandle,3,GLES20.GL_FLOAT,false,24,vertices); GLES20.glEnableVertexAttribArray(normalHandle);
            indices.position(0); GLES20.glDrawElements(GLES20.GL_TRIANGLES,indexCount,GLES20.GL_UNSIGNED_SHORT,indices);
        }
    }
}
