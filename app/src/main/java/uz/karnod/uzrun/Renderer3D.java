package uz.karnod.uzrun;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** 3D street built from lit boxes, spheres, cylinders and cones. */
public class Renderer3D implements GLSurfaceView.Renderer {
    volatile Scene scene;

    private static final String VERTEX =
            "uniform mat4 uMVP; uniform mat4 uModel; attribute vec3 aPos; attribute vec3 aNormal;"
            + "varying float vLight; varying float vFog;"
            + "void main(){ vec3 n = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);"
            + "vLight = 0.55 + 0.55 * max(dot(n, normalize(vec3(-0.4, 0.8, 0.5))), 0.0);"
            + "gl_Position = uMVP * vec4(aPos, 1.0); vFog = clamp((gl_Position.w - 22.0) / 35.0, 0.0, 1.0); }";
    private static final String FRAGMENT =
            "precision mediump float; uniform vec4 uColor; uniform vec3 uSky; varying float vLight; varying float vFog;"
            + "void main(){ gl_FragColor = vec4(mix(uColor.rgb * vLight, uSky, vFog), uColor.a); }";

    // Characters are pictures standing in the 3D street.
    private static final String SPRITE_VERTEX =
            "uniform mat4 uMVP; attribute vec2 aPos; attribute vec2 aUv; varying vec2 vUv;"
            + "void main(){ vUv = aUv; gl_Position = uMVP * vec4(aPos, 0.0, 1.0); }";
    private static final String SPRITE_FRAGMENT =
            "precision mediump float; uniform sampler2D uTex; varying vec2 vUv;"
            + "void main(){ vec4 c = texture2D(uTex, vUv); if (c.a < 0.05) discard; gl_FragColor = c; }";
    // x, y, u, v: a quad one unit wide and high with its bottom edge at zero.
    private final FloatBuffer quad = buffer(new float[]{-0.5f, 0, 0, 1, 0.5f, 0, 1, 1, -0.5f, 1, 0, 0, 0.5f, 1, 1, 0});
    private final Context context;
    private int spriteProgram, sPos, sUv, sMVP;
    private final int[] textures = new int[6];
    private final float[] aspect = new float[6];

    // The first ten streets have a painted view: its top colour and the colour where the road meets it.
    private static final int[] SKY = {0x49a1e9,0x2d80dd,0x46a2e8,0x4598e7,0x85b2d4,0x3e8fd9,0xceac87,0x499be2,0x4696de,0x061029};
    private static final int[] HAZE = {0xdcc3a5,0x949241,0xeccc9e,0xdac8af,0x648379,0xdfbc93,0xd19f6e,0xbba682,0xd0b195,0x5e5544};
    private int loadedBg = -1;

    Renderer3D(Context context) { this.context = context; }

    private final float[] projection = new float[16], camera = new float[16], vp = new float[16];
    private final float[] model = new float[16], mvp = new float[16];
    private final float[] sky = new float[3];
    private FloatBuffer cube, sphere, cylinder, cone;
    private int program, aPos, aNormal, uMVP, uModel, uColor, uSky;

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, shader(GLES20.GL_VERTEX_SHADER, VERTEX));
        GLES20.glAttachShader(program, shader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT));
        GLES20.glLinkProgram(program);
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aNormal = GLES20.glGetAttribLocation(program, "aNormal");
        uMVP = GLES20.glGetUniformLocation(program, "uMVP");
        uModel = GLES20.glGetUniformLocation(program, "uModel");
        uColor = GLES20.glGetUniformLocation(program, "uColor");
        uSky = GLES20.glGetUniformLocation(program, "uSky");
        spriteProgram = GLES20.glCreateProgram();
        GLES20.glAttachShader(spriteProgram, shader(GLES20.GL_VERTEX_SHADER, SPRITE_VERTEX));
        GLES20.glAttachShader(spriteProgram, shader(GLES20.GL_FRAGMENT_SHADER, SPRITE_FRAGMENT));
        GLES20.glLinkProgram(spriteProgram);
        sPos = GLES20.glGetAttribLocation(spriteProgram, "aPos");
        sUv = GLES20.glGetAttribLocation(spriteProgram, "aUv");
        sMVP = GLES20.glGetUniformLocation(spriteProgram, "uMVP");
        GLES20.glGenTextures(6, textures, 0);
        String[] names = {"hero0", "hero1", "hero2", "hero3", "guard"};
        for (int i = 0; i < names.length; i++) load(i, "img/" + names[i] + ".png");
        loadedBg = -1;
        cube = buffer(Meshes.cube());
        sphere = buffer(Meshes.sphere(10, 14));
        cylinder = buffer(Meshes.cylinder(16, 1f));
        cone = buffer(Meshes.cylinder(16, 0f));
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void load(int i, String path) {
        try (InputStream in = context.getAssets().open(path)) {
            Bitmap b = BitmapFactory.decodeStream(in);
            aspect[i] = (float) b.getWidth() / b.getHeight();
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[i]);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0);
            b.recycle();
        } catch (IOException e) {
            throw new IllegalStateException("Missing picture " + path, e);
        }
    }

    /** Mirroring the picture on every step swaps the raised leg, which reads as running. */
    private void sprite(int i, float x, float y, float z, float height, float squash, float run) {
        GLES20.glUseProgram(spriteProgram);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        boolean mirrored = ((int) Math.floor(run * 0.7f) & 1) == 1;
        float bob = (float) Math.abs(Math.sin(run * 0.7f * Math.PI)) * 0.12f;
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y + bob, z);
        Matrix.scaleM(model, 0, height * aspect[i] * (mirrored ? -1 : 1), height * squash, 1);
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0);
        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvp, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[i]);
        GLES20.glEnableVertexAttribArray(sPos);
        GLES20.glEnableVertexAttribArray(sUv);
        quad.position(0);
        GLES20.glVertexAttribPointer(sPos, 2, GLES20.GL_FLOAT, false, 16, quad);
        quad.position(2);
        GLES20.glVertexAttribPointer(sUv, 2, GLES20.GL_FLOAT, false, 16, quad);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aNormal);
    }

    private static int shader(int type, String source) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, source);
        GLES20.glCompileShader(s);
        return s;
    }

    private static FloatBuffer buffer(float[] data) {
        FloatBuffer b = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(data).position(0);
        return b;
    }

    @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
        GLES20.glViewport(0, 0, w, h);
        Matrix.perspectiveM(projection, 0, 68, (float) w / Math.max(1, h), 0.5f, 90f);
    }

    private void draw(FloatBuffer mesh, int color, float alpha, float x, float y, float z,
                      float sx, float sy, float sz, float rx, float ry) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        if (ry != 0) Matrix.rotateM(model, 0, ry, 0, 1, 0);
        if (rx != 0) Matrix.rotateM(model, 0, rx, 1, 0, 0);
        Matrix.scaleM(model, 0, sx, sy, sz);
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0);
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniform4f(uColor, (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
        mesh.position(0);
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, mesh);
        mesh.position(3);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, mesh);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.capacity() / 6);
    }

    // Sizes are full width, height and depth; positions are centres.
    private void box(int c, float x, float y, float z, float w, float h, float d) { draw(cube, c, 1, x, y, z, w, h, d, 0, 0); }
    private void ball(int c, float x, float y, float z, float w, float h, float d) { draw(sphere, c, 1, x, y, z, w, h, d, 0, 0); }
    private void pole(int c, float x, float y, float z, float w, float h) { draw(cylinder, c, 1, x, y, z, w, h, w, 0, 0); }
    private void spike(int c, float x, float y, float z, float w, float h) { draw(cone, c, 1, x, y, z, w, h, w, 0, 0); }

    @Override public void onDrawFrame(GL10 gl) {
        Scene s = scene;
        boolean night = s != null && night(s);
        boolean painted = s != null && painted(s);
        int skyColor = s != null && s.contrast ? 0x000000 : painted ? SKY[s.level] : night ? 0x1b1446 : 0x8fd0ff;
        sky[0] = (skyColor >> 16 & 255) / 255f; sky[1] = (skyColor >> 8 & 255) / 255f; sky[2] = (skyColor & 255) / 255f;
        GLES20.glClearColor(sky[0], sky[1], sky[2], 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        if (s == null) return;
        GLES20.glUseProgram(program);
        int fog = painted ? HAZE[s.level] : skyColor;          // the far road fades into this
        GLES20.glUniform3f(uSky, (fog >> 16 & 255) / 255f, (fog >> 8 & 255) / 255f, (fog & 255) / 255f);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aNormal);
        Matrix.setLookAtM(camera, 0, s.x * 0.45f, 4.6f + s.lift * 0.5f, 7.2f, s.x * 0.6f, 1.4f + s.lift * 0.5f, -6f, 0, 1, 0);
        Matrix.multiplyMM(vp, 0, projection, 0, camera, 0);

        street(s);
        if (painted) backdrop(s.level);
        for (int i = 0; i < s.count; i++)
            item((int) s.items[i * 3], (s.items[i * 3 + 1] - 1) * 2.1f, -s.items[i * 3 + 2], s);
        if (s.roof) box(0x2e9e5b, s.x, s.lift - 0.2f, -0.5f, 1.8f, 0.4f, 5f);
        draw(cylinder, 0x000000, 1, s.x, 0.02f, 0, 0.9f, 0.01f, 0.9f, 0, 0);
        sprite(s.skin, s.x, s.lift, 0, 3.0f, s.squash, s.distance);
        if (s.guard > 0) sprite(4, s.x + (s.x > 0.5f ? -1.5f : 1.5f), 0, 0.9f, 2.8f, 1, s.distance + 1);
        if (s.shield) {
            GLES20.glEnable(GLES20.GL_BLEND);
            draw(sphere, 0x00e5ff, 0.3f, s.x, s.lift + 1.2f * s.squash, 0, 2f, 2.8f * s.squash, 2f, 0, 0);
            GLES20.glDisable(GLES20.GL_BLEND);
        }
    }

    private static boolean painted(Scene s) { return s.level < Texts.UZ_LEVELS && !s.contrast; }

    /** The picture stands far away; the ground hides its lower edge. */
    private void backdrop(int level) {
        if (loadedBg != level) { load(5, "img/bg/bg" + (level + 1) + ".jpg"); loadedBg = level; }
        float height = 34f;
        sprite(5, 0, -6.5f, -55f, height, 1, 0);
    }

    private void street(Scene s) {
        if (painted(s)) { promenade(s); return; }
        boolean world = s.level >= Texts.UZ_LEVELS, high = s.contrast;
        box(high ? 0x000000 : 0x6aa84f, 0, -0.3f, -35, 60, 0.4f, 100);
        box(high ? 0x202020 : 0x55525e, 0, -0.1f, -35, 6.6f, 0.2f, 100);
        box(high ? 0xffff00 : 0xd9c7a7, -4.1f, -0.02f, -35, 1.6f, 0.2f, 100);
        box(high ? 0xffff00 : 0xd9c7a7, 4.1f, -0.02f, -35, 1.6f, 0.2f, 100);
        for (int k = -1; k <= 1; k += 2)
            for (float z = 6 - (s.distance % 4); z > -60; z -= 4)
                box(high ? 0xffff00 : 0xfff5e0, k * 1.05f, 0.02f, z, 0.12f, 0.02f, 1.8f);

        int[] walls = {0xe8c39e, 0xd98b6a, 0xf2e2c4, 0xc9785d, 0x9fc3d9, 0xf4d06f};
        int first = (int) Math.floor(s.distance / 6f);
        for (int n = first - 1; n < first + 11; n++) {
            float z = -(n * 6 - s.distance);
            for (int side = -1; side <= 1; side += 2) {
                int h = Math.abs(n * 31 + side * 17 + s.level * 7);
                float x = side * 7.2f, tall = (world ? 5f : 2.6f) + h % 4 * (world ? 1.6f : 0.8f);
                if (!world && h % 5 == 0) {
                    box(0xd9a066, x, 1.4f, z, 3.4f, 2.8f, 4.2f);
                    ball(0x1fb5c9, x, 3f, z, 2.8f, 2.8f, 2.8f);
                    spike(0xffc400, x, 4.8f, z, 0.25f, 1f);
                    pole(0xe0b080, side * 5.6f, 2.6f, z + 2.4f, 0.55f, 5.2f);
                    ball(0x1fb5c9, side * 5.6f, 5.3f, z + 2.4f, 0.8f, 0.8f, 0.8f);
                } else {
                    box(walls[h % walls.length], x, tall / 2, z, 3.4f, tall, 4.6f);
                    box(0x6d4c41, x, tall + 0.15f, z, 3.7f, 0.3f, 4.9f);
                    for (float y = 1.1f; y < tall - 0.4f; y += 1.3f)
                        for (int w = -1; w <= 1; w++)
                            box(night(s) ? 0xffe082 : 0x3d5a80, side * 5.45f, y, z + w * 1.4f, 0.12f, 0.75f, 0.7f);
                }
                if (Math.floorMod(n, 2) == 0) {
                    pole(0x7b4a2a, side * 4.3f, 0.7f, z + 3, 0.28f, 1.4f);
                    ball(0x2e7d32, side * 4.3f, 1.9f, z + 3, 1.5f, 1.7f, 1.5f);
                } else {
                    pole(0x37474f, side * 3.6f, 1.6f, z + 3, 0.12f, 3.2f);
                    ball(0xfff59d, side * 3.6f, 3.3f, z + 3, 0.4f, 0.4f, 0.4f);
                }
            }
        }
        if (s.level == 15) spike(0x8d6e63, -6, 9, -48, 9, 18);           // Paris tower
        if (s.level == 12) box(0xb0bec5, 7, 11, -50, 2.2f, 22, 2.2f);    // Dubai skyscraper
        ball(night(s) ? 0xeeeeee : 0xfff176, -12, 17, -48, 3, 3, 3);    // sun or moon
    }

    /** Open paved street with trees and lamps, so the painted view stays visible. */
    private void promenade(Scene s) {
        boolean dark = night(s);
        box(dark ? 0x243b2a : 0x79b356, 0, -0.3f, -28, 60, 0.4f, 70);
        box(dark ? 0x4a4658 : 0xb7a48c, 0, -0.1f, -28, 6.6f, 0.2f, 70);
        box(dark ? 0x6a6478 : 0xe3cfae, -4.1f, -0.02f, -28, 1.6f, 0.2f, 70);
        box(dark ? 0x6a6478 : 0xe3cfae, 4.1f, -0.02f, -28, 1.6f, 0.2f, 70);
        for (int k = -1; k <= 1; k += 2)
            for (float z = 6 - (s.distance % 4); z > -50; z -= 4)
                box(0xfff5e0, k * 1.05f, 0.02f, z, 0.12f, 0.02f, 1.8f);
        int first = (int) Math.floor(s.distance / 8f);
        for (int n = first - 1; n < first + 6; n++) {
            float z = -(n * 8 - s.distance);
            for (int side = -1; side <= 1; side += 2) {
                if (Math.floorMod(n, 2) == 0) {
                    pole(0x7b4a2a, side * 5.6f, 0.7f, z, 0.28f, 1.4f);
                    ball(0x3f8f3a, side * 5.6f, 1.9f, z, 1.6f, 1.8f, 1.6f);
                } else {
                    pole(0x37474f, side * 5f, 1.4f, z, 0.12f, 2.8f);
                    ball(0xfff59d, side * 5f, 2.9f, z, 0.4f, 0.4f, 0.4f);
                }
            }
        }
    }

    private static boolean night(Scene s) { return s.level == 9 || s.level >= 17; }

    private void item(int type, float x, float z, Scene s) {
        float spin = s.time * 160;
        switch (type) {
            case Game.LOW:
                box(0xff5533, x, 0.7f, z, 1.8f, 0.4f, 0.25f);
                box(0xffffff, x, 0.7f, z + 0.14f, 0.45f, 0.4f, 0.02f);
                box(0xeeeeee, x - 0.7f, 0.3f, z, 0.15f, 0.6f, 0.2f);
                box(0xeeeeee, x + 0.7f, 0.3f, z, 0.15f, 0.6f, 0.2f); break;
            case Game.HIGH:
                pole(0x8d5524, x - 0.9f, 1.3f, z, 0.18f, 2.6f);
                pole(0x8d5524, x + 0.9f, 1.3f, z, 0.18f, 2.6f);
                box(0xffcc00, x, 2.1f, z, 1.9f, 1f, 0.3f);
                box(0x212121, x, 2.1f, z + 0.16f, 1.5f, 0.18f, 0.02f); break;
            case Game.TRAM: case Game.BUS: {
                int body = type == Game.TRAM ? 0xd62f2f : 0x2e9e5b;
                box(body, x, 1.35f, z - 2, 1.8f, 2.1f, 4f);
                box(0xf5f5f5, x, 2.5f, z - 2, 1.7f, 0.2f, 3.8f);
                box(0xbfe8ff, x, 1.8f, z + 0.02f, 1.4f, 0.75f, 0.05f);
                for (int k = -1; k <= 1; k += 2) {
                    ball(0xfff3a0, x + k * 0.55f, 0.75f, z + 0.02f, 0.3f, 0.3f, 0.15f);
                    for (float d = 0.7f; d < 4; d += 1.2f) box(0xbfe8ff, x + k * 0.91f, 1.8f, z - d, 0.04f, 0.7f, 0.8f);
                    ball(0x151515, x + k * 0.8f, 0.3f, z - 0.7f, 0.3f, 0.65f, 0.65f);
                    ball(0x151515, x + k * 0.8f, 0.3f, z - 3.3f, 0.3f, 0.65f, 0.65f);
                }
                if (type == Game.TRAM) pole(0x37474f, x, 3f, z - 2, 0.08f, 0.9f);
                break;
            }
            case Game.COIN:
                draw(cylinder, 0xffc400, 1, x, 1f, z, 0.75f, 0.14f, 0.75f, 90, spin);
                draw(cylinder, 0xfff176, 1, x, 1f, z, 0.4f, 0.18f, 0.4f, 90, spin); break;
            case Game.NON:
                draw(cylinder, 0xd8913c, 1, x, 1f, z, 0.95f, 0.28f, 0.95f, 65, spin);
                draw(cylinder, 0xf2c879, 1, x, 1f, z, 0.5f, 0.32f, 0.5f, 65, spin); break;
            case Game.MELON:
                draw(sphere, 0xf6d743, 1, x, 1f, z, 1.2f, 0.75f, 0.75f, 0, spin); break;
            case Game.SOMSA:
                draw(cone, 0xc97b2a, 1, x, 1f, z, 0.95f, 0.85f, 0.95f, 0, spin); break;
            default:
                draw(cube, 0xc247ff, 1, x, 1.3f, z, 0.6f, 0.6f, 0.6f, 45, spin);
                draw(cube, 0xffe0ff, 1, x, 1.3f, z, 0.32f, 0.85f, 0.32f, 0, spin);
        }
    }
}
