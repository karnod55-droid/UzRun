package uz.karnod.uzrun;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Shows the 3D street, runs the game clock and turns finger gestures into moves. */
public class GameView extends FrameLayout implements Choreographer.FrameCallback {
    public interface Controls {
        void left(); void right(); void up(); void down();
        void tap(); void repeat(); void pause(); void frame(float dt);
    }

    private final Renderer3D renderer;
    private final GLSurfaceView surface;
    private final TextView hud;
    private final Game game;
    private final Controls controls;
    private final boolean contrast, pauseButton;
    private final int skin;
    private final float swipe;
    private float x0, y0, drawLane = 1, time;
    private long t0, last;
    private boolean two, used, scheduled;
    public boolean running = true;

    public GameView(Context c, Game game, Controls controls, boolean contrast, int skin, int sensitivity, boolean pauseButton) {
        super(c);
        this.game = game; this.controls = controls; this.contrast = contrast; this.skin = skin;
        this.pauseButton = pauseButton;
        float dp = c.getResources().getDisplayMetrics().density;
        swipe = dp * (sensitivity == 0 ? 70 : sensitivity == 1 ? 45 : 25);
        renderer = new Renderer3D(c);
        surface = new GLSurfaceView(c);
        surface.setEGLContextClientVersion(2);
        surface.setRenderer(renderer);
        addView(surface);
        hud = new TextView(c);
        hud.setTextColor(0xffffffff); hud.setTextSize(18); hud.setBackgroundColor(0xaa000000);
        hud.setPadding(24, 24, 24, 16);
        addView(hud, new FrameLayout.LayoutParams(-1, -2));
        setContentDescription("UzRun");
    }

    public void resume() { running = true; last = 0; schedule(); }

    private void schedule() {
        if (!scheduled) { scheduled = true; Choreographer.getInstance().postFrameCallback(this); }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); last = 0; schedule(); }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return true; }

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
                else if (!used && pauseButton && y0 < hud.getHeight()) controls.pause();
                else if (!used) { if (e.getEventTime() - t0 > 500) controls.repeat(); else controls.tap(); }
                break;
        }
        return true;
    }

    @Override public void doFrame(long now) {
        scheduled = false;
        if (!isAttachedToWindow()) return;
        float dt = last == 0 ? 0 : Math.min((now - last) / 1e9f, 0.05f);
        last = now;
        if (running) controls.frame(dt);
        time += dt;
        drawLane += (game.lane - drawLane) * Math.min(1f, dt * 14);

        Scene s = new Scene();
        s.level = game.level; s.skin = skin; s.contrast = contrast; s.time = time;
        s.distance = game.distance; s.x = (drawLane - 1) * 2.1f;
        s.roof = game.roofT > 0;
        s.lift = game.power[Game.FLY] > 0 ? 3f : s.roof ? 2.6f
                : game.jumpT > 0 ? (float) Math.sin(Math.PI * game.jumpT / 0.9f) * 1.9f : 0;
        s.squash = game.duckT > 0 ? 0.55f : 1f;
        s.guard = game.guardT;
        s.shield = game.power[Game.SHIELD] > 0 || game.power[Game.IMMORTAL] > 0;
        s.items = new float[game.items.size() * 3];
        for (Game.Item it : game.items) {
            if (it.z > 60 || (it.done && it.type >= Game.COIN)) continue;
            s.items[s.count * 3] = it.type;
            s.items[s.count * 3 + 1] = it.lane;
            s.items[s.count * 3 + 2] = it.z;
            s.count++;
        }
        renderer.scene = s;
        hud.setText((pauseButton ? "❚❚    " : "") + "♥ " + game.lives + "    ● " + game.coins + "    " + (int) game.distance + " m\n" + Texts.street(game.level));
        if (running) schedule();
    }
}
