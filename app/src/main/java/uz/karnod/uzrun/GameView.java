package uz.karnod.uzrun;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/** Draws the street and turns finger gestures into moves. */
public class GameView extends View {
    public interface Controls {
        void left(); void right(); void up(); void down();
        void tap(); void repeat(); void pause(); void frame(float dt);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Game game;
    private final Controls controls;
    private final boolean contrast;
    private final int skin;
    private final float swipe;
    private float x0, y0, drawLane = 1;
    private long t0, last;
    private boolean two, used;
    public boolean running = true;

    public GameView(Context c, Game game, Controls controls, boolean contrast, int skin, int sensitivity) {
        super(c);
        this.game = game; this.controls = controls; this.contrast = contrast; this.skin = skin;
        float dp = c.getResources().getDisplayMetrics().density;
        swipe = dp * (sensitivity == 0 ? 70 : sensitivity == 1 ? 45 : 25);
        setContentDescription("UzRun");
    }

    public void resume() { running = true; last = 0; invalidate(); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                x0 = e.getX(); y0 = e.getY(); t0 = e.getEventTime(); two = false; used = false; break;
            case MotionEvent.ACTION_POINTER_DOWN:
                two = true; break;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - x0, dy = e.getY() - y0;
                if (used || two || Math.max(Math.abs(dx), Math.abs(dy)) < swipe) break;
                used = true;
                if (Math.abs(dx) > Math.abs(dy)) { if (dx < 0) controls.left(); else controls.right(); }
                else if (dy < 0) controls.up(); else controls.down();
                break;
            }
            case MotionEvent.ACTION_UP:
                if (two) controls.pause();
                else if (!used) { if (e.getEventTime() - t0 > 500) controls.repeat(); else controls.tap(); }
                break;
        }
        return true;
    }

    private float scale(float z) { return 6f / (6f + Math.max(z, -3f)); }

    private void box(Canvas c, int color, float l, float t, float r, float b, float round) {
        p.setColor(color); rect.set(l, t, r, b); c.drawRoundRect(rect, round, round, p);
    }

    @Override protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min((now - last) / 1e9f, 0.05f);
        last = now;
        if (running) controls.frame(dt);

        float w = getWidth(), h = getHeight(), horizon = h * 0.3f, ground = h * 0.82f;
        boolean night = game.level == 14;
        p.setShader(new LinearGradient(0, 0, 0, horizon,
                contrast || night ? 0xff000020 : 0xff2a9df4, contrast ? 0xff000000 : night ? 0xff302060 : 0xffffd9a0,
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, horizon, p);
        p.setShader(null);

        // Skyline: minarets with blue domes and city blocks.
        for (int i = 0; i < 9; i++) {
            float x = i * w / 8f, tall = h * (0.06f + ((i * 7 + game.level * 3) % 5) * 0.025f);
            if ((i + game.level) % 3 == 0) {
                box(c, 0xffd9a066, x - w * 0.02f, horizon - tall * 1.4f, x + w * 0.02f, horizon, 6);
                p.setColor(0xff1fb5c9); c.drawCircle(x, horizon - tall * 1.4f, w * 0.028f, p);
            } else box(c, i % 2 == 0 ? 0xffc9785d : 0xffe8c39e, x - w * 0.06f, horizon - tall, x + w * 0.06f, horizon, 8);
        }

        box(c, contrast ? 0xff000000 : 0xff6aa84f, 0, horizon, w, h, 0);
        path.reset();
        path.moveTo(w * 0.44f, horizon); path.lineTo(w * 0.56f, horizon);
        path.lineTo(w * 1.12f, h); path.lineTo(-w * 0.12f, h); path.close();
        p.setColor(contrast ? 0xff303030 : 0xff6d6a75); c.drawPath(path, p);
        p.setColor(contrast ? 0xffffff00 : 0xfff5f0dc); p.setStrokeWidth(contrast ? 9 : 5);
        for (int k = -1; k <= 1; k += 2) {
            for (float z = 2 - (game.distance % 4); z < 45; z += 4) {
                float a = scale(z), b = scale(z + 2);
                c.drawLine(w / 2 + k * w * 0.17f * a, horizon + (ground - horizon) * a,
                        w / 2 + k * w * 0.17f * b, horizon + (ground - horizon) * b, p);
            }
        }

        for (int i = game.items.size() - 1; i >= 0; i--) {
            Game.Item it = game.items.get(i);
            if (it.z > 45 || (it.done && it.type >= Game.COIN)) continue;
            float s = scale(it.z), x = w / 2 + (it.lane - 1) * w * 0.34f * s;
            float y = horizon + (ground - horizon) * s, u = w * 0.14f * s;
            switch (it.type) {
                case Game.LOW:
                    box(c, 0xffff5533, x - u, y - u * 0.8f, x + u, y - u * 0.3f, 8);
                    box(c, 0xffffffff, x - u * 0.8f, y - u * 0.3f, x - u * 0.6f, y, 2);
                    box(c, 0xffffffff, x + u * 0.6f, y - u * 0.3f, x + u * 0.8f, y, 2); break;
                case Game.HIGH:
                    box(c, 0xff8d5524, x - u, y - u * 2.4f, x - u * 0.8f, y, 2);
                    box(c, 0xff8d5524, x + u * 0.8f, y - u * 2.4f, x + u, y, 2);
                    box(c, 0xffffcc00, x - u, y - u * 2.4f, x + u, y - u * 1.4f, 8); break;
                case Game.TRAM: case Game.BUS:
                    box(c, it.type == Game.TRAM ? 0xffd62f2f : 0xff2e9e5b, x - u, y - u * 2.6f, x + u, y, u * 0.3f);
                    box(c, 0xffbfe8ff, x - u * 0.75f, y - u * 2.2f, x + u * 0.75f, y - u * 1.3f, u * 0.15f);
                    p.setColor(0xfffff3a0);
                    c.drawCircle(x - u * 0.6f, y - u * 0.5f, u * 0.17f, p);
                    c.drawCircle(x + u * 0.6f, y - u * 0.5f, u * 0.17f, p); break;
                case Game.COIN:
                    p.setColor(0xffffc400); c.drawCircle(x, y - u, u * 0.45f, p);
                    p.setColor(0xfffff176); c.drawCircle(x, y - u, u * 0.25f, p); break;
                case Game.NON:
                    p.setColor(0xffd8913c); c.drawCircle(x, y - u, u * 0.55f, p);
                    p.setColor(0xfff2c879); c.drawCircle(x, y - u, u * 0.3f, p); break;
                case Game.MELON:
                    box(c, 0xfff6d743, x - u * 0.7f, y - u * 1.4f, x + u * 0.7f, y - u * 0.6f, u * 0.5f); break;
                case Game.SOMSA:
                    path.reset(); path.moveTo(x, y - u * 1.6f); path.lineTo(x + u * 0.6f, y - u * 0.6f);
                    path.lineTo(x - u * 0.6f, y - u * 0.6f); path.close();
                    p.setColor(0xffc97b2a); c.drawPath(path, p); break;
                default:
                    p.setColor(0xffc247ff); c.drawCircle(x, y - u, u * 0.6f, p);
                    p.setColor(0xffffffff); p.setTextSize(u * 0.8f); p.setTextAlign(Paint.Align.CENTER);
                    c.drawText("★", x, y - u * 0.75f, p);
            }
        }

        // The runner: a boy in a doppi.
        drawLane += (game.lane - drawLane) * Math.min(1f, dt * 14);
        float u = w * 0.075f, x = w / 2 + (drawLane - 1) * w * 0.34f;
        float lift = game.power[Game.FLY] > 0 ? u * 4 : game.roofT > 0 ? u * 2.5f
                : game.jumpT > 0 ? (float) Math.sin(Math.PI * game.jumpT / 0.9f) * u * 3 : 0;
        float y = ground - lift, squash = game.duckT > 0 ? 0.55f : 1f;
        float leg = (float) Math.sin(game.distance * 3) * u * 0.3f;
        int[] shirts = {0xff1565c0, 0xffc62828, 0xff6a1b9a, 0xffef6c00};
        box(c, 0x55000000, x - u, ground - u * 0.15f, x + u, ground + u * 0.15f, u);
        box(c, 0xff263238, x - u * 0.55f, y - u * squash, x - u * 0.1f, y + leg * 0.5f, u * 0.2f);
        box(c, 0xff263238, x + u * 0.1f, y - u * squash, x + u * 0.55f, y - leg * 0.5f, u * 0.2f);
        box(c, shirts[skin], x - u * 0.75f, y - u * 2.6f * squash, x + u * 0.75f, y - u * 0.9f * squash, u * 0.35f);
        p.setColor(0xfff1c27d); c.drawCircle(x, y - u * 3.1f * squash, u * 0.55f, p);
        box(c, 0xff101010, x - u * 0.55f, y - u * 3.8f * squash, x + u * 0.55f, y - u * 3.35f * squash, u * 0.2f);
        box(c, 0xffffffff, x - u * 0.3f, y - u * 3.66f * squash, x + u * 0.3f, y - u * 3.52f * squash, u * 0.1f);
        if (game.power[Game.SHIELD] > 0 || game.power[Game.IMMORTAL] > 0) {
            p.setColor(0x5500e5ff); c.drawCircle(x, y - u * 2 * squash, u * 2.3f, p);
        }

        p.setColor(0xaa000000); c.drawRect(0, 0, w, h * 0.09f, p);
        p.setColor(0xffffffff); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(w * 0.042f);
        c.drawText("♥ " + game.lives + "    ● " + game.coins + "    " + (int) game.distance + " m", w / 2, h * 0.038f, p);
        c.drawText(Texts.street(game.level), w / 2, h * 0.072f, p);

        if (running) postInvalidateOnAnimation();
    }
}
