package ru.znanie.next;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;

/**
 * Animated OpenGL ES scene for the Znayka student dashboard.
 * The boy, friendly robot and fantasy school are actual lit 3D meshes,
 * rendered locally on the device (not a static screenshot).
 */
public final class ZnaykaHero3DView extends GLSurfaceView {
    private final HeroRenderer heroRenderer;
    private float lastTouchX;
    private float lastPinchSpan;
    private float cameraYaw;
    private float cameraDistance = 8.5f;

    public ZnaykaHero3DView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        heroRenderer = new HeroRenderer();
        setRenderer(heroRenderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        setPreserveEGLContextOnPause(true);
        setFocusable(true);
        setClickable(true);
    }

    /** One finger rotates the courtyard; two fingers zoom the camera. */
    @Override public boolean onTouchEvent(android.view.MotionEvent event) {
        switch (event.getActionMasked()) {
            case android.view.MotionEvent.ACTION_DOWN:
                lastTouchX = event.getX();
                lastPinchSpan = 0f;
                return true;
            case android.view.MotionEvent.ACTION_POINTER_DOWN:
                lastPinchSpan = pointerSpan(event);
                return true;
            case android.view.MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() >= 2) {
                    float span = pointerSpan(event);
                    if (lastPinchSpan > 0f && span > 0f) {
                        float ratio = lastPinchSpan / span;
                        cameraDistance = Math.max(5.2f, Math.min(13.5f, cameraDistance * ratio));
                        final float distance = cameraDistance;
                        queueEvent(() -> heroRenderer.setCameraDistance(distance));
                    }
                    lastPinchSpan = span;
                } else {
                    float x = event.getX();
                    float delta = x - lastTouchX;
                    lastTouchX = x;
                    cameraYaw = Math.max(-0.75f, Math.min(0.75f,
                            cameraYaw + delta / Math.max(1f, getWidth()) * 2.4f));
                    final float yaw = cameraYaw;
                    queueEvent(() -> heroRenderer.setCameraYaw(yaw));
                }
                return true;
            case android.view.MotionEvent.ACTION_POINTER_UP:
                lastPinchSpan = 0f;
                int remaining = event.getActionIndex() == 0 ? 1 : 0;
                if (remaining < event.getPointerCount()) lastTouchX = event.getX(remaining);
                return true;
            case android.view.MotionEvent.ACTION_UP:
                performClick();
                lastPinchSpan = 0f;
                return true;
            case android.view.MotionEvent.ACTION_CANCEL:
                lastPinchSpan = 0f;
                return true;
            default:
                return true;
        }
    }

    private float pointerSpan(android.view.MotionEvent event) {
        if (event.getPointerCount() < 2) return 0f;
        float dx = event.getX(0) - event.getX(1);
        float dy = event.getY(0) - event.getY(1);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private static final class Mesh {
        final FloatBuffer vertices;
        final int count;
        Mesh(float[] data) {
            count = data.length / 6;
            vertices = ByteBuffer.allocateDirect(data.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            vertices.put(data).position(0);
        }
    }

    private static final class HeroRenderer implements Renderer {
        private static final String VERTEX =
                "attribute vec3 aPosition; attribute vec3 aNormal;" +
                "uniform mat4 uMvp; uniform mat4 uModel;" +
                "varying vec3 vNormal;" +
                "void main(){ vNormal=mat3(uModel)*aNormal; gl_Position=uMvp*vec4(aPosition,1.0); }";
        private static final String FRAGMENT =
                "precision mediump float; uniform vec4 uColor; varying vec3 vNormal;" +
                "void main(){ vec3 n=normalize(vNormal); vec3 l=normalize(vec3(-0.45,0.8,0.7));" +
                "float d=max(dot(n,l),0.0); float light=0.48+0.52*d;" +
                "gl_FragColor=vec4(uColor.rgb*light,uColor.a); }";

        private int program, position, normal, mvpLocation, modelLocation, colorLocation;
        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] model = new float[16];
        private final float[] mvp = new float[16];
        private Mesh cube, sphere, cone, planetRing;
        private long started;
        private volatile float cameraYaw;
        private volatile float cameraDistance = 8.5f;

        void setCameraYaw(float yaw) {
            cameraYaw = yaw;
        }

        void setCameraDistance(float distance) {
            cameraDistance = distance;
        }

        @Override public void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 gl,
                                                javax.microedition.khronos.egl.EGLConfig config) {
            GLES20.glClearColor(0.39f, 0.68f, 0.98f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            program = link(VERTEX, FRAGMENT);
            position = GLES20.glGetAttribLocation(program, "aPosition");
            normal = GLES20.glGetAttribLocation(program, "aNormal");
            mvpLocation = GLES20.glGetUniformLocation(program, "uMvp");
            modelLocation = GLES20.glGetUniformLocation(program, "uModel");
            colorLocation = GLES20.glGetUniformLocation(program, "uColor");
            cube = makeCube();
            sphere = makeSphere(24, 16);
            cone = makeCone(24);\n            planetRing = makeTorus(32, 8, 1.0f, 0.055f);
            started = System.currentTimeMillis();
        }

        @Override public void onSurfaceChanged(javax.microedition.khronos.opengles.GL10 gl, int w, int h) {
            GLES20.glViewport(0, 0, w, h);
            float aspect = (float) w / Math.max(1, h);
            // Keep the full world composition visible on narrow portrait and wide landscape screens.
            float halfWidth = 1.05f;
            float halfHeight = 1.05f;
            if (aspect < 1f) halfHeight = 1.05f / Math.max(0.45f, aspect);
            else halfWidth = 1.05f * Math.min(2.2f, aspect);
            Matrix.frustumM(projection, 0, -halfWidth, halfWidth, -halfHeight, halfHeight, 2.5f, 30f);
            updateCamera();
        }

        private void updateCamera() {
            float distance = cameraDistance;
            float eyeX = (float) Math.sin(cameraYaw) * distance;
            float eyeZ = (float) Math.cos(cameraYaw) * distance;
            Matrix.setLookAtM(view, 0, eyeX, distance * 0.26f, eyeZ, 0f, 0.55f, 0f, 0f, 1f, 0f);
        }

        @Override public void onDrawFrame(javax.microedition.khronos.opengles.GL10 gl) {
            updateCamera();
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            float t = (System.currentTimeMillis() - started) / 1000f;
            float bob = (float) Math.sin(t * 2.0f) * 0.055f;

            // Floating clouds and distant landscape.
            draw(sphere, -3.1f, 1.8f, -2.7f, 1.0f, .34f, .25f, 0, 0, 0, .92f, .97f, 1f);
            draw(sphere, 2.9f, 2.0f, -2.5f, .9f, .3f, .24f, 0, 0, 0, .92f, .97f, 1f);
            draw(cube, 0f, -.55f, -1.0f, 7.4f, .22f, 4.0f, 0, 0, 0, .20f, .73f, .65f);
            // Rounded trees, flower beds and stepping stones frame the school courtyard.
            for (int i = 0; i < 4; i++) {
                float tx = -3.1f + i * 1.05f;
                draw(cube, tx, -.03f, -2.1f, .12f, .58f, .13f, 0, 0, 0, .43f, .25f, .16f);
                draw(sphere, tx, .66f, -2.1f, .48f, .57f, .45f, 0, 0, 0,
                        i % 2 == 0 ? .19f : .23f, .66f, .43f);
            }
            for (int i = 0; i < 5; i++) {
                draw(sphere, -2.7f + i * 1.2f, -.37f, .20f, .20f, .055f, .15f, 0, 0, 0,
                        .94f, .82f, .48f);
            }

            // Fantasy school: central hall, side towers, roofs and glowing windows.
            draw(cube, 1.72f, .48f, -1.85f, 2.55f, 1.48f, .78f, 0, 0, 0, .94f, .73f, .43f);
            draw(cube, 1.72f, -.10f, -1.39f, 2.2f, .30f, .08f, 0, 0, 0, .34f, .70f, .96f);
            castleTower(0.72f, .55f, -1.8f);
            castleTower(2.72f, .55f, -1.8f);
            draw(cube, 1.72f, 1.18f, -1.82f, .78f, .86f, .78f, 0, 0, 0, .98f, .83f, .59f);
            draw(cone, 1.72f, 1.92f, -1.82f, .62f, .82f, .62f, 0, 0, 0, .31f, .39f, .91f);
            draw(cone, .72f, 1.26f, -1.8f, .48f, .72f, .48f, 0, 0, 0, .31f, .42f, .94f);
            draw(cone, 2.72f, 1.26f, -1.8f, .48f, .72f, .48f, 0, 0, 0, .31f, .42f, .94f);
            draw(cube, 1.72f, .35f, -1.31f, .44f, .78f, .10f, 0, 0, 0, .25f, .31f, .58f);
            for (int i = 0; i < 3; i++) {
                draw(cube, .95f + i * .72f, .73f, -1.30f, .19f, .27f, .07f, 0, 0, 0, .20f, .83f, 1f);
            }

            // Four floating subject planets make the dashboard a navigable 3D world.
            float orbit = t * 13f;
            draw(sphere, -3.25f, 2.35f + (float)Math.sin(t * 1.1f) * .10f, -3.35f,
                    .43f, .43f, .43f, 0, orbit, 0, .98f, .66f, .27f);
            draw(planetRing, -3.25f, 2.35f, -3.35f, .62f, .62f, .62f, 66, orbit, 18, 1f, .84f, .48f);
            draw(sphere, -1.85f, 2.72f + (float)Math.sin(t * 1.3f + 1f) * .09f, -3.65f,
                    .48f, .48f, .48f, 0, -orbit * .7f, 0, .25f, .78f, .72f);
            draw(planetRing, -1.85f, 2.72f, -3.65f, .67f, .67f, .67f, 72, -orbit * .7f, 24, .58f, .94f, .88f);
            draw(sphere, 2.55f, 2.48f + (float)Math.sin(t * .9f + 2f) * .11f, -3.55f,
                    .52f, .52f, .52f, 0, orbit * .55f, 0, .68f, .49f, .96f);
            draw(planetRing, 2.55f, 2.48f, -3.55f, .72f, .72f, .72f, 62, orbit * .55f, 14, .84f, .72f, 1f);
            draw(sphere, 3.75f, 1.95f + (float)Math.sin(t * 1.4f + 3f) * .08f, -2.6f,
                    .34f, .34f, .34f, 0, -orbit, 0, .94f, .43f, .38f);
            draw(planetRing, 3.75f, 1.95f, -2.6f, .49f, .49f, .49f, 68, -orbit, 20, 1f, .67f, .58f);

            // Friendly robot on the left.
            float robotBob = bob * .75f;
            draw(sphere, -1.48f, -.02f + robotBob, .10f, .49f, .58f, .39f, 0, 0, 0, .78f, .88f, .98f);
            draw(sphere, -1.48f, .82f + robotBob, .10f, .68f, .55f, .53f, 0, 0, 0, .86f, .94f, 1f);
            draw(sphere, -1.48f, .82f + robotBob, .56f, .53f, .34f, .10f, 0, 0, 0, .035f, .09f, .20f);
            draw(sphere, -1.68f, .86f + robotBob, .66f, .075f, .09f, .045f, 0, 0, 0, .08f, .88f, 1f);
            draw(sphere, -1.28f, .86f + robotBob, .66f, .075f, .09f, .045f, 0, 0, 0, .08f, .88f, 1f);
            draw(sphere, -1.48f, 1.42f + robotBob, .08f, .075f, .25f, .075f, 0, 0, 0, .29f, .58f, .98f);
            draw(sphere, -1.48f, 1.68f + robotBob, .08f, .12f, .12f, .12f, 0, 0, 0, .95f, .62f, .20f);
            draw(sphere, -2.12f, .18f + robotBob, .10f, .18f, .18f, .18f, 0, 0, 0, .28f, .51f, .91f);
            draw(sphere, -.84f, .18f + robotBob, .10f, .18f, .18f, .18f, 0, 0, 0, .28f, .51f, .91f);
            draw(sphere, -1.48f, -.55f, .10f, .30f, .14f, .28f, 0, 0, 0, .20f, .40f, .72f);
            // Robot chest panel, smile and articulated arms.
            draw(cube, -1.48f, .05f + robotBob, .505f, .22f, .20f, .045f, 0, 0, 0, .12f, .72f, .94f);
            draw(sphere, -1.48f, .79f + robotBob, .674f, .16f, .035f, .025f, 0, 0, 0, .10f, .92f, 1f);
            draw(sphere, -2.22f, -.12f + robotBob, .12f, .13f, .37f, .14f, 0, 0, 0, .77f, .88f, .98f);
            draw(sphere, -.74f, -.12f + robotBob, .12f, .13f, .37f, .14f, 0, 0, 0, .77f, .88f, .98f);
            draw(sphere, -2.26f, -.40f + robotBob, .17f, .16f, .14f, .17f, 0, 0, 0, .25f, .53f, .94f);
            draw(sphere, -.70f, -.40f + robotBob, .17f, .16f, .14f, .17f, 0, 0, 0, .25f, .53f, .94f);

            // Student: blue hoodie, face, hair, eyes and waving arm.
            draw(sphere, -.05f, -.10f + bob, .35f, .64f, .75f, .43f, 0, 0, 0, .12f, .47f, .91f);
            draw(sphere, -.05f, .83f + bob, .40f, .55f, .62f, .48f, 0, 0, 0, .96f, .67f, .48f);
            draw(sphere, -.05f, 1.28f + bob, .35f, .57f, .28f, .48f, 0, 0, 0, .20f, .095f, .055f);
            // Layered hair tufts, ears and hoodie details add a more character-like silhouette.
            draw(sphere, -.43f, 1.39f + bob, .47f, .23f, .22f, .20f, 0, 0, 0, .22f, .105f, .055f);
            draw(sphere, -.19f, 1.52f + bob, .39f, .24f, .22f, .22f, 0, 0, 0, .24f, .11f, .06f);
            draw(sphere, .08f, 1.53f + bob, .39f, .24f, .23f, .22f, 0, 0, 0, .22f, .095f, .05f);
            draw(sphere, .33f, 1.42f + bob, .43f, .22f, .19f, .19f, 0, 0, 0, .18f, .075f, .04f);
            draw(sphere, -.58f, .83f + bob, .39f, .10f, .15f, .10f, 0, 0, 0, .94f, .58f, .42f);
            draw(sphere, .49f, .83f + bob, .39f, .10f, .15f, .10f, 0, 0, 0, .94f, .58f, .42f);
            draw(sphere, -.42f, 1.11f + bob, .52f, .17f, .22f, .08f, 0, 0, 0, .18f, .08f, .04f);
            draw(sphere, .31f, 1.13f + bob, .52f, .16f, .20f, .08f, 0, 0, 0, .18f, .08f, .04f);
            draw(sphere, -.23f, .89f + bob, .82f, .11f, .14f, .055f, 0, 0, 0, 1f, 1f, 1f);
            draw(sphere, .14f, .89f + bob, .82f, .11f, .14f, .055f, 0, 0, 0, 1f, 1f, 1f);
            draw(sphere, -.22f, .89f + bob, .87f, .045f, .075f, .025f, 0, 0, 0, .10f, .08f, .07f);
            draw(sphere, .15f, .89f + bob, .87f, .045f, .075f, .025f, 0, 0, 0, .10f, .08f, .07f);
            draw(sphere, -.04f, .59f + bob, .84f, .16f, .07f, .04f, 0, 0, 0, .65f, .16f, .17f);
            draw(sphere, -.62f, -.22f + bob, .35f, .22f, .53f, .22f, 0, 0, 0, .13f, .43f, .88f);
            draw(sphere, .55f, -.15f + bob, .34f, .22f, .51f, .22f, 0, 0, 0, .13f, .43f, .88f);
            // Raised hand and small school badge.
            float wave = (float)Math.sin(t * 3.0f) * 9f;
            draw(sphere, .70f, .12f + bob, .35f, .19f, .43f, .19f, 0, 0, wave, .13f, .43f, .88f);
            draw(sphere, .83f, .40f + bob, .40f, .19f, .20f, .18f, 0, 0, 0, .96f, .67f, .48f);
            draw(sphere, .77f, .59f + bob, .42f, .075f, .19f, .07f, 0, 0, wave, .96f, .67f, .48f);
            draw(sphere, .88f, .58f + bob, .42f, .065f, .16f, .06f, 0, 0, wave, .96f, .67f, .48f);
            draw(sphere, .98f, .53f + bob, .42f, .06f, .13f, .055f, 0, 0, wave, .96f, .67f, .48f);
            draw(sphere, -.05f, -.20f + bob, .80f, .15f, .16f, .06f, 0, 0, 0, .98f, .86f, .34f);
            draw(cube, -.05f, .04f + bob, .77f, .18f, .22f, .055f, 0, 0, 0, .95f, .85f, .30f);
            draw(sphere, -.05f, -.44f + bob, .38f, .31f, .12f, .29f, 0, 0, 0, .10f, .34f, .76f);

            // Soft, moving light orb gives the scene a lively focal point.
            float pulse = 1f + .08f * (float)Math.sin(t * 2.5f);
            draw(sphere, .88f, 1.78f + (float)Math.sin(t) * .10f, -.15f,
                    .12f * pulse, .12f * pulse, .12f * pulse, 0, 0, 0, .98f, .80f, .25f);
        }

        private void castleTower(float x, float y, float z) {
            draw(cube, x, y, z, .68f, 1.65f, .72f, 0, 0, 0, .96f, .79f, .52f);
            draw(cube, x, y - .12f, z + .39f, .24f, .43f, .08f, 0, 0, 0, .20f, .82f, 1f);
        }

        private void draw(Mesh mesh, float x, float y, float z, float sx, float sy, float sz,
                          float rx, float ry, float rz, float cr, float cg, float cb) {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, x, y, z);
            if (rx != 0) Matrix.rotateM(model, 0, rx, 1, 0, 0);
            if (ry != 0) Matrix.rotateM(model, 0, ry, 0, 1, 0);
            if (rz != 0) Matrix.rotateM(model, 0, rz, 0, 0, 1);
            Matrix.scaleM(model, 0, sx, sy, sz);
            Matrix.multiplyMM(mvp, 0, view, 0, model, 0);
            Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0);
            GLES20.glUniformMatrix4fv(mvpLocation, 1, false, mvp, 0);
            GLES20.glUniformMatrix4fv(modelLocation, 1, false, model, 0);
            GLES20.glUniform4f(colorLocation, cr, cg, cb, 1f);
            mesh.vertices.position(0);
            GLES20.glEnableVertexAttribArray(position);
            GLES20.glEnableVertexAttribArray(normal);
            mesh.vertices.position(0);
            GLES20.glVertexAttribPointer(position, 3, GLES20.GL_FLOAT, false, 24, mesh.vertices);
            mesh.vertices.position(3);
            GLES20.glVertexAttribPointer(normal, 3, GLES20.GL_FLOAT, false, 24, mesh.vertices);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.count);
            GLES20.glDisableVertexAttribArray(position);
            GLES20.glDisableVertexAttribArray(normal);
        }

        private static Mesh makeTorus(int segments, int sides, float majorRadius, float minorRadius) {
            ArrayList<Float> out = new ArrayList<>();
            for (int i = 0; i < segments; i++) {
                double a0 = 2.0 * Math.PI * i / segments;
                double a1 = 2.0 * Math.PI * (i + 1) / segments;
                for (int j = 0; j < sides; j++) {
                    double b0 = 2.0 * Math.PI * j / sides;
                    double b1 = 2.0 * Math.PI * (j + 1) / sides;
                    torusVertex(out, a0, b0, majorRadius, minorRadius);
                    torusVertex(out, a1, b0, majorRadius, minorRadius);
                    torusVertex(out, a1, b1, majorRadius, minorRadius);
                    torusVertex(out, a0, b0, majorRadius, minorRadius);
                    torusVertex(out, a1, b1, majorRadius, minorRadius);
                    torusVertex(out, a0, b1, majorRadius, minorRadius);
                }
            }
            return new Mesh(toArray(out));
        }

        private static void torusVertex(ArrayList<Float> out, double a, double b,
                                        float majorRadius, float minorRadius) {
            float radial = majorRadius + minorRadius * (float)Math.cos(b);
            float x = radial * (float)Math.cos(a);
            float y = minorRadius * (float)Math.sin(b);
            float z = radial * (float)Math.sin(a);
            float nx = (float)Math.cos(b) * (float)Math.cos(a);
            float ny = (float)Math.sin(b);
            float nz = (float)Math.cos(b) * (float)Math.sin(a);
            add(out, x, y, z, nx, ny, nz);
        }

        private static Mesh makeCube() {
            float[] p = {
                -1,-1,1,0,0,1, 1,-1,1,0,0,1, 1,1,1,0,0,1, -1,-1,1,0,0,1, 1,1,1,0,0,1, -1,1,1,0,0,1,
                1,-1,-1,0,0,-1, -1,-1,-1,0,0,-1, -1,1,-1,0,0,-1, 1,-1,-1,0,0,-1, -1,1,-1,0,0,-1, 1,1,-1,0,0,-1,
                -1,-1,-1,-1,0,0, -1,-1,1,-1,0,0, -1,1,1,-1,0,0, -1,-1,-1,-1,0,0, -1,1,1,-1,0,0, -1,1,-1,-1,0,0,
                1,-1,1,1,0,0, 1,-1,-1,1,0,0, 1,1,-1,1,0,0, 1,-1,1,1,0,0, 1,1,-1,1,0,0, 1,1,1,1,0,0,
                -1,1,1,0,1,0, 1,1,1,0,1,0, 1,1,-1,0,1,0, -1,1,1,0,1,0, 1,1,-1,0,1,0, -1,1,-1,0,1,0,
                -1,-1,-1,0,-1,0, 1,-1,-1,0,-1,0, 1,-1,1,0,-1,0, -1,-1,-1,0,-1,0, 1,-1,1,0,-1,0, -1,-1,1,0,-1,0
            };
            return new Mesh(p);
        }

        private static Mesh makeSphere(int slices, int stacks) {
            ArrayList<Float> out = new ArrayList<>();
            for (int i = 0; i < stacks; i++) {
                double p0 = -Math.PI / 2 + Math.PI * i / stacks;
                double p1 = -Math.PI / 2 + Math.PI * (i + 1) / stacks;
                for (int j = 0; j < slices; j++) {
                    double t0 = 2 * Math.PI * j / slices, t1 = 2 * Math.PI * (j + 1) / slices;
                    vertex(out, p0, t0); vertex(out, p1, t0); vertex(out, p1, t1);
                    vertex(out, p0, t0); vertex(out, p1, t1); vertex(out, p0, t1);
                }
            }
            return new Mesh(toArray(out));
        }

        private static Mesh makeCone(int slices) {
            ArrayList<Float> out = new ArrayList<>();
            for (int i = 0; i < slices; i++) {
                double a = 2 * Math.PI * i / slices, b = 2 * Math.PI * (i + 1) / slices;
                add(out, 0, 1, 0, 0, 1, 0);
                add(out, (float)Math.cos(a), -1, (float)Math.sin(a), (float)Math.cos(a), .5f, (float)Math.sin(a));
                add(out, (float)Math.cos(b), -1, (float)Math.sin(b), (float)Math.cos(b), .5f, (float)Math.sin(b));
            }
            return new Mesh(toArray(out));
        }

        private static void vertex(ArrayList<Float> out, double lat, double lon) {
            float x = (float)(Math.cos(lat) * Math.cos(lon));
            float y = (float)Math.sin(lat);
            float z = (float)(Math.cos(lat) * Math.sin(lon));
            add(out, x, y, z, x, y, z);
        }
        private static void add(ArrayList<Float> out, float x, float y, float z, float nx, float ny, float nz) {
            out.add(x); out.add(y); out.add(z); out.add(nx); out.add(ny); out.add(nz);
        }
        private static float[] toArray(ArrayList<Float> list) {
            float[] result = new float[list.size()];
            for (int i = 0; i < result.length; i++) result[i] = list.get(i);
            return result;
        }
        private static int compile(int type, String src) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, src);
            GLES20.glCompileShader(shader);
            int[] ok = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, ok, 0);
            if (ok[0] == 0) throw new RuntimeException("Znayka 3D shader: " + GLES20.glGetShaderInfoLog(shader));
            return shader;
        }
        private static int link(String vertex, String fragment) {
            int p = GLES20.glCreateProgram();
            GLES20.glAttachShader(p, compile(GLES20.GL_VERTEX_SHADER, vertex));
            GLES20.glAttachShader(p, compile(GLES20.GL_FRAGMENT_SHADER, fragment));
            GLES20.glLinkProgram(p);
            int[] ok = new int[1];
            GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
            if (ok[0] == 0) throw new RuntimeException("Znayka 3D program: " + GLES20.glGetProgramInfoLog(p));
            return p;
        }
    }
}
