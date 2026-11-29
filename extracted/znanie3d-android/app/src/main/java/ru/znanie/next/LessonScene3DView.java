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
    private float lastX, lastY;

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
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            lastX = x; lastY = y; return true;
        }
        if (event.getAction() == MotionEvent.ACTION_MOVE) {
            renderer.drag(x - lastX, y - lastY);
            lastX = x; lastY = y; return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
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
            float[] color=mainColor();
            drawSphere(0f,bob,0f,1.12f,rotationX,rotationY,color);
            float phase=(float)(elapsed/950.0);
            if(subject.contains("биолог")) {
                // Cell-like composition: nucleus and organelles move within the cell volume.
                drawSphere((float)Math.cos(phase)*0.48f,0.22f+(float)Math.sin(phase*1.3f)*0.22f,0.45f,0.23f,rotationX,rotationY,new float[]{1f,0.66f,0.28f,1f});
                drawSphere((float)Math.cos(phase+2.1f)*0.62f,-0.30f,0.18f,0.18f,rotationX,rotationY,new float[]{0.36f,0.82f,0.72f,1f});
                drawSphere((float)Math.cos(phase+4.2f)*0.40f,0.48f,-0.30f,0.14f,rotationX,rotationY,new float[]{0.96f,0.48f,0.62f,1f});
            } else {
                // Floating 3D markers orbit the main object at different depths.
                drawSphere((float)Math.cos(phase)*1.48f,0.36f,(float)Math.sin(phase)*0.58f,0.22f,rotationX*0.4f,rotationY*1.4f,new float[]{1f,0.66f,0.28f,1f});
                drawSphere((float)Math.cos(phase+2.1f)*1.40f,-0.36f,(float)Math.sin(phase+2.1f)*0.62f,0.19f,rotationX,rotationY*1.2f,new float[]{0.36f,0.82f,0.72f,1f});
                drawSphere((float)Math.cos(phase+4.2f)*1.52f,0.08f,(float)Math.sin(phase+4.2f)*0.48f,0.14f,rotationX,rotationY,new float[]{0.96f,0.48f,0.62f,1f});
            }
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
