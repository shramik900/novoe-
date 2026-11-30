package ru.znanie.next;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Small, genuine OpenGL ES torus used for the learner's 3D progress indicator. */
public final class ProgressRing3DView extends GLSurfaceView {
    private final RingRenderer ringRenderer;

    public ProgressRing3DView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        ringRenderer = new RingRenderer();
        setRenderer(ringRenderer);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        setFocusable(false);
        setClickable(false);
        setContentDescription("Объёмное кольцо учебного прогресса");
    }

    public void setProgress(int value) {
        ringRenderer.setProgress(Math.max(0, Math.min(100, value)));
        requestRender();
    }

    private static final class RingRenderer implements Renderer {
        private static final String VERTEX =
            "attribute vec3 aPosition; attribute vec3 aNormal;" +
            "uniform mat4 uMvp; uniform mat4 uModel; varying vec3 vNormal;" +
            "void main(){vNormal=mat3(uModel)*aNormal;gl_Position=uMvp*vec4(aPosition,1.0);}";
        private static final String FRAGMENT =
            "precision mediump float; uniform vec4 uColor; varying vec3 vNormal;" +
            "void main(){vec3 n=normalize(vNormal);vec3 l=normalize(vec3(-0.4,0.8,1.0));" +
            "float d=max(dot(n,l),0.0);float light=0.42+0.58*d;" +
            "gl_FragColor=vec4(uColor.rgb*light,1.0);}";
        private int program, position, normal, mvpLocation, modelLocation, colorLocation;
        private final float[] projection=new float[16], view=new float[16], model=new float[16], mvp=new float[16];
        private FloatBuffer baseVertices, fillVertices;
        private int baseCount, fillCount;
        private volatile int progress=0, builtProgress=-1;

        void setProgress(int value) { progress=value; }

        @Override public void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 gl,
                                                javax.microedition.khronos.egl.EGLConfig config) {
            GLES20.glClearColor(1f,1f,1f,1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,GLES20.GL_ONE_MINUS_SRC_ALPHA);
            program=link(VERTEX,FRAGMENT);
            position=GLES20.glGetAttribLocation(program,"aPosition");
            normal=GLES20.glGetAttribLocation(program,"aNormal");
            mvpLocation=GLES20.glGetUniformLocation(program,"uMvp");
            modelLocation=GLES20.glGetUniformLocation(program,"uModel");
            colorLocation=GLES20.glGetUniformLocation(program,"uColor");
            Matrix.setLookAtM(view,0,0f,0.45f,3.8f,0f,0f,0f,0f,1f,0f);
            rebuild();
        }

        @Override public void onSurfaceChanged(javax.microedition.khronos.opengles.GL10 gl,int w,int h) {
            GLES20.glViewport(0,0,w,h);
            float aspect=(float)w/Math.max(1,h);
            Matrix.frustumM(projection,0,-aspect,aspect,-1f,1f,2f,10f);
        }

        @Override public void onDrawFrame(javax.microedition.khronos.opengles.GL10 gl) {
            if (builtProgress!=progress) rebuild();
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            Matrix.setIdentityM(model,0);
            Matrix.rotateM(model,0,52f,1f,0f,0f);
            Matrix.rotateM(model,0,-18f,0f,0f,1f);
            Matrix.scaleM(model,0,0.92f,0.92f,0.92f);
            Matrix.multiplyMM(mvp,0,view,0,model,0);
            Matrix.multiplyMM(mvp,0,projection,0,mvp,0);
            draw(baseVertices,baseCount,0.76f,0.83f,0.92f);
            if(fillCount>0) draw(fillVertices,fillCount,0.12f,0.72f,0.96f);
        }

        private void rebuild() {
            baseVertices=torus(1f,1f); baseCount=baseVertices.limit()/6;
            fillVertices=torus(progress/100f,1.025f); fillCount=fillVertices.limit()/6;
            builtProgress=progress;
        }

        private FloatBuffer torus(float fraction,float radiusScale) {
            final int around=120, tube=14;
            int steps=Math.max(1,(int)Math.ceil(around*fraction));
            float[] data=new float[steps*tube*6*6];
            int k=0;
            for(int i=0;i<steps;i++) {
                float a0=(float)(-Math.PI/2+2*Math.PI*i/around);
                float a1=(float)(-Math.PI/2+2*Math.PI*Math.min(around*fraction,i+1)/around);
                for(int j=0;j<tube;j++) {
                    float b0=(float)(2*Math.PI*j/tube), b1=(float)(2*Math.PI*(j+1)/tube);
                    k=vertex(data,k,a0,b0,radiusScale); k=vertex(data,k,a1,b0,radiusScale); k=vertex(data,k,a1,b1,radiusScale);
                    k=vertex(data,k,a0,b0,radiusScale); k=vertex(data,k,a1,b1,radiusScale); k=vertex(data,k,a0,b1,radiusScale);
                }
            }
            FloatBuffer out=ByteBuffer.allocateDirect(k*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            out.put(data,0,k).position(0);
            return out;
        }

        private int vertex(float[] out,int k,float a,float b,float radiusScale) {
            float ca=(float)Math.cos(a), sa=(float)Math.sin(a);
            float cb=(float)Math.cos(b), sb=(float)Math.sin(b);
            float nx=ca*cb, ny=sa*cb, nz=sb;
            out[k++]=ca*(0.68f+0.18f*cb)*radiusScale;
            out[k++]=sa*(0.68f+0.18f*cb)*radiusScale;
            out[k++]=0.18f*sb*radiusScale;
            out[k++]=nx; out[k++]=ny; out[k++]=nz;
            return k;
        }

        private void draw(FloatBuffer vertices,int count,float r,float g,float b) {
            GLES20.glUniformMatrix4fv(mvpLocation,1,false,mvp,0);
            GLES20.glUniformMatrix4fv(modelLocation,1,false,model,0);
            GLES20.glUniform4f(colorLocation,r,g,b,1f);
            vertices.position(0);
            GLES20.glEnableVertexAttribArray(position);
            GLES20.glEnableVertexAttribArray(normal);
            GLES20.glVertexAttribPointer(position,3,GLES20.GL_FLOAT,false,24,vertices);
            vertices.position(3);
            GLES20.glVertexAttribPointer(normal,3,GLES20.GL_FLOAT,false,24,vertices);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,count);
            GLES20.glDisableVertexAttribArray(position);
            GLES20.glDisableVertexAttribArray(normal);
        }

        private static int compile(int type,String source) {
            int shader=GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader,source); GLES20.glCompileShader(shader);
            int[] ok=new int[1]; GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,ok,0);
            if(ok[0]==0) throw new IllegalStateException("Progress ring shader: "+GLES20.glGetShaderInfoLog(shader));
            return shader;
        }
        private static int link(String vertex,String fragment) {
            int p=GLES20.glCreateProgram();
            GLES20.glAttachShader(p,compile(GLES20.GL_VERTEX_SHADER,vertex));
            GLES20.glAttachShader(p,compile(GLES20.GL_FRAGMENT_SHADER,fragment));
            GLES20.glLinkProgram(p);
            int[] ok=new int[1]; GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);
            if(ok[0]==0) throw new IllegalStateException("Progress ring program: "+GLES20.glGetProgramInfoLog(p));
            return p;
        }
    }
}
