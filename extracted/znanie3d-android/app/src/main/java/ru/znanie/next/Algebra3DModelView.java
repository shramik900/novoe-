package ru.znanie.next;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Real OpenGL ES 2.0 model of a balance scale with shaded 3D weights. */
public final class Algebra3DModelView extends GLSurfaceView {
    private final SceneRenderer renderer;

    public Algebra3DModelView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        renderer = new SceneRenderer();
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        setBackgroundColor(0xffeaf2ff);
    }

    private static final class Mesh {
        final FloatBuffer data;
        final int count;
        Mesh(float[] vertices) {
            count = vertices.length / 6;
            data = ByteBuffer.allocateDirect(vertices.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            data.put(vertices).position(0);
        }
    }

    private static final class SceneRenderer implements Renderer {
        private static final String VERTEX =
                "attribute vec3 aPosition; attribute vec3 aNormal;" +
                "uniform mat4 uMvp; uniform mat4 uModel;" +
                "varying vec3 vNormal; varying vec3 vPosition;" +
                "void main(){ vec4 p=uModel*vec4(aPosition,1.0);" +
                "vPosition=p.xyz; vNormal=mat3(uModel)*aNormal;" +
                "gl_Position=uMvp*vec4(aPosition,1.0); }";
        private static final String FRAGMENT =
                "precision mediump float; uniform vec4 uColor;" +
                "varying vec3 vNormal; varying vec3 vPosition;" +
                "void main(){ vec3 n=normalize(vNormal);" +
                "vec3 l=normalize(vec3(-0.4,0.8,0.7));" +
                "float d=max(dot(n,l),0.0);" +
                "float light=0.38+0.62*d;" +
                "gl_FragColor=vec4(uColor.rgb*light,uColor.a); }";
        private int program, aPosition, aNormal, uMvp, uModel, uColor;
        private final float[] projection=new float[16], view=new float[16];
        private final float[] model=new float[16], mvp=new float[16];
        private Mesh cube, sphere;
        private long started;

        @Override public void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 gl,
                                                javax.microedition.khronos.egl.EGLConfig config) {
            GLES20.glClearColor(0.91f,0.95f,1f,1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            // Keep both triangle windings visible for the generated sphere mesh.
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            program=link(VERTEX,FRAGMENT);
            aPosition=GLES20.glGetAttribLocation(program,"aPosition");
            aNormal=GLES20.glGetAttribLocation(program,"aNormal");
            uMvp=GLES20.glGetUniformLocation(program,"uMvp");
            uModel=GLES20.glGetUniformLocation(program,"uModel");
            uColor=GLES20.glGetUniformLocation(program,"uColor");
            cube=makeCube();
            sphere=makeSphere(24,16);
            started=System.currentTimeMillis();
        }

        @Override public void onSurfaceChanged(javax.microedition.khronos.opengles.GL10 gl,int width,int height) {
            GLES20.glViewport(0,0,width,height);
            float ratio=(float)width/Math.max(1,height);
            Matrix.frustumM(projection,0,-ratio,ratio,-1,1,2.4f,18f);
            Matrix.setLookAtM(view,0,0f,2.6f,7.2f,0f,0.2f,0f,0f,1f,0f);
        }

        @Override public void onDrawFrame(javax.microedition.khronos.opengles.GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            float t=(System.currentTimeMillis()-started)/1000f;
            float sway=(float)Math.sin(t*1.1f)*2.5f;
            // Stone-like pedestal and upright support.
            draw(cube,0f,-1.05f,0f,2.9f,0.18f,1.05f,0,0,0,0.12f,0.19f,0.31f);
            draw(cube,0f,-0.35f,0f,0.22f,1.35f,0.24f,0,0,0,0.22f,0.37f,0.58f);
            draw(sphere,0f,0.38f,0f,0.27f,0.27f,0.27f,0,0,0,0.95f,0.69f,0.28f);
            // Long beam, slowly moving as a physical object.
            draw(cube,0f,0.42f,0f,3.8f,0.16f,0.22f,0,0,1,sway,0.25f,0.43f,0.70f);
            // Chains and shallow bowl-shaped pans.
            draw(cube,-1.48f,0.05f,0f,0.055f,0.72f,0.055f,0,0,0,0.52f,0.62f,0.78f);
            draw(cube, 1.48f,0.05f,0f,0.055f,0.72f,0.055f,0,0,0,0.52f,0.62f,0.78f);
            draw(sphere,-1.48f,-0.48f,0f,0.86f,0.16f,0.62f,0,0,0,0.30f,0.56f,0.83f);
            draw(sphere, 1.48f,-0.48f,0f,0.86f,0.16f,0.62f,0,0,0,0.53f,0.42f,0.78f);
            // The unknown X is a luminous sphere; numbered units are separate cubes.
            draw(sphere,-1.48f,-0.18f,0.05f,0.34f,0.34f,0.34f,0,0,0,0.24f,0.62f,0.98f);
            draw(cube,1.18f,-0.18f,0.05f,0.34f,0.34f,0.34f,0,0,0,0.98f,0.62f,0.22f);
            draw(cube,1.58f,-0.18f,0.05f,0.34f,0.34f,0.34f,0,1,0,t*35f,0.58f,0.48f,0.91f);
        }

        private void draw(Mesh mesh,float x,float y,float z,float sx,float sy,float sz,
                          float rx,float ry,float rz,float cr,float cg,float cb) {
            draw(mesh,x,y,z,sx,sy,sz,rx,ry,rz,0f,cr,cg,cb);
        }

        private void draw(Mesh mesh,float x,float y,float z,float sx,float sy,float sz,
                          float rx,float ry,float rz,float angle,float cr,float cg,float cb) {
            Matrix.setIdentityM(model,0);
            Matrix.translateM(model,0,x,y,z);
            if(angle!=0) Matrix.rotateM(model,0,angle,rx,ry,rz);
            Matrix.scaleM(model,0,sx,sy,sz);
            Matrix.multiplyMM(mvp,0,view,0,model,0);
            Matrix.multiplyMM(mvp,0,projection,0,mvp,0);
            GLES20.glUniformMatrix4fv(uMvp,1,false,mvp,0);
            GLES20.glUniformMatrix4fv(uModel,1,false,model,0);
            GLES20.glUniform4f(uColor,cr,cg,cb,1f);
            mesh.data.position(0);
            GLES20.glEnableVertexAttribArray(aPosition);
            GLES20.glEnableVertexAttribArray(aNormal);
            mesh.data.position(0);
            GLES20.glVertexAttribPointer(aPosition,3,GLES20.GL_FLOAT,false,24,mesh.data);
            mesh.data.position(3);
            GLES20.glVertexAttribPointer(aNormal,3,GLES20.GL_FLOAT,false,24,mesh.data);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.count);
            GLES20.glDisableVertexAttribArray(aPosition);
            GLES20.glDisableVertexAttribArray(aNormal);
        }

        private static Mesh makeCube() {
            float[] v=new float[]{
                // front
                -0.5f,-0.5f,0.5f,0,0,1, 0.5f,-0.5f,0.5f,0,0,1, 0.5f,0.5f,0.5f,0,0,1,
                -0.5f,-0.5f,0.5f,0,0,1, 0.5f,0.5f,0.5f,0,0,1, -0.5f,0.5f,0.5f,0,0,1,
                // back
                0.5f,-0.5f,-0.5f,0,0,-1, -0.5f,-0.5f,-0.5f,0,0,-1, -0.5f,0.5f,-0.5f,0,0,-1,
                0.5f,-0.5f,-0.5f,0,0,-1, -0.5f,0.5f,-0.5f,0,0,-1, 0.5f,0.5f,-0.5f,0,0,-1,
                // left
                -0.5f,-0.5f,-0.5f,-1,0,0, -0.5f,-0.5f,0.5f,-1,0,0, -0.5f,0.5f,0.5f,-1,0,0,
                -0.5f,-0.5f,-0.5f,-1,0,0, -0.5f,0.5f,0.5f,-1,0,0, -0.5f,0.5f,-0.5f,-1,0,0,
                // right
                0.5f,-0.5f,0.5f,1,0,0, 0.5f,-0.5f,-0.5f,1,0,0, 0.5f,0.5f,-0.5f,1,0,0,
                0.5f,-0.5f,0.5f,1,0,0, 0.5f,0.5f,-0.5f,1,0,0, 0.5f,0.5f,0.5f,1,0,0,
                // top
                -0.5f,0.5f,0.5f,0,1,0, 0.5f,0.5f,0.5f,0,1,0, 0.5f,0.5f,-0.5f,0,1,0,
                -0.5f,0.5f,0.5f,0,1,0, 0.5f,0.5f,-0.5f,0,1,0, -0.5f,0.5f,-0.5f,0,1,0,
                // bottom
                -0.5f,-0.5f,-0.5f,0,-1,0, 0.5f,-0.5f,-0.5f,0,-1,0, 0.5f,-0.5f,0.5f,0,-1,0,
                -0.5f,-0.5f,-0.5f,0,-1,0, 0.5f,-0.5f,0.5f,0,-1,0, -0.5f,-0.5f,0.5f,0,-1,0
            };
            return new Mesh(v);
        }

        private static Mesh makeSphere(int slices,int stacks) {
            java.util.ArrayList<Float> out=new java.util.ArrayList<>();
            for(int i=0;i<stacks;i++){
                double p0=Math.PI*(-0.5+i/(double)stacks),p1=Math.PI*(-0.5+(i+1)/(double)stacks);
                for(int j=0;j<slices;j++){
                    double t0=2*Math.PI*j/slices,t1=2*Math.PI*(j+1)/slices;
                    addTri(out,p0,t0,p1,t0,p1,t1);
                    addTri(out,p0,t0,p1,t1,p0,t1);
                }
            }
            float[] a=new float[out.size()];for(int i=0;i<a.length;i++)a[i]=out.get(i);
            return new Mesh(a);
        }
        private static void addTri(java.util.ArrayList<Float> out,double p0,double t0,double p1,double t1,double p2,double t2) {
            addVertex(out,p0,t0);addVertex(out,p1,t1);addVertex(out,p2,t2);
        }
        private static void addVertex(java.util.ArrayList<Float> out,double lat,double lon) {
            float x=(float)(Math.cos(lat)*Math.cos(lon));
            float y=(float)Math.sin(lat);
            float z=(float)(Math.cos(lat)*Math.sin(lon));
            out.add(x);out.add(y);out.add(z);out.add(x);out.add(y);out.add(z);
        }
        private static int compile(int type,String source) {
            int shader=GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader,source);GLES20.glCompileShader(shader);
            int[] ok=new int[1];GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,ok,0);
            if(ok[0]==0) throw new RuntimeException("3D shader compile: "+GLES20.glGetShaderInfoLog(shader));
            return shader;
        }
        private static int link(String vertex,String fragment) {
            int p=GLES20.glCreateProgram();
            GLES20.glAttachShader(p,compile(GLES20.GL_VERTEX_SHADER,vertex));
            GLES20.glAttachShader(p,compile(GLES20.GL_FRAGMENT_SHADER,fragment));
            GLES20.glLinkProgram(p);
            int[] ok=new int[1];GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);
            if(ok[0]==0) throw new RuntimeException("3D shader link: "+GLES20.glGetProgramInfoLog(p));
            return p;
        }
    }
}