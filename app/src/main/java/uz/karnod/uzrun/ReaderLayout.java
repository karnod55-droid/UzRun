package uz.karnod.uzrun;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen reader gestures for menus: swipe right or down for the next item,
 * left or up for the previous one, tap to read, double tap anywhere to open.
 */
public class ReaderLayout extends FrameLayout {
    private static final int DOUBLE_TAP = 400;
    public interface Focus { void focused(int index, View view); void open(View view); }

    private final List<View> items = new ArrayList<>();
    private final Focus focus;
    private final boolean active;
    private final ScrollView scroll;
    private final float slop;
    private float x0, y0;
    private long lastTap;
    private Runnable pendingRead;
    public int index = -1;

    public ReaderLayout(Context c, ScrollView scroll, boolean active, Focus focus) {
        super(c);
        this.scroll = scroll; this.active = active; this.focus = focus;
        slop = 30 * c.getResources().getDisplayMetrics().density;
        addView(scroll);
    }

    public void register(View v) { items.add(v); }

    public void select(int i) {
        if (i < 0 || i >= items.size()) return;
        index = i;
        View v = items.get(i);
        scroll.smoothScrollTo(0, Math.max(0, v.getTop() - scroll.getHeight() / 3));
        focus.focused(i, v);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return active; }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!active) return false;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); return true; }
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
        float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
        if (Math.max(Math.abs(dx), Math.abs(dy)) > slop) {
            boolean next = Math.abs(dx) > Math.abs(dy) ? dx > 0 : dy > 0;
            cancelRead();
            lastTap = 0;
            select(index < 0 ? 0 : Math.max(0, Math.min(items.size() - 1, index + (next ? 1 : -1))));
            return true;
        }
        long now = e.getEventTime();
        if (now - lastTap < DOUBLE_TAP && index >= 0) {
            cancelRead();           // the first tap must not move the selection
            lastTap = 0;
            focus.open(items.get(index));
            return true;
        }
        lastTap = now;
        final float y = y0;
        cancelRead();
        // Wait to see whether this is the first half of a double tap.
        pendingRead = () -> readAt(y);
        postDelayed(pendingRead, DOUBLE_TAP);
        return true;
    }

    private void cancelRead() {
        if (pendingRead != null) removeCallbacks(pendingRead);
        pendingRead = null;
    }

    private void readAt(float y) {
        pendingRead = null;
        int[] at = new int[2];
        for (int i = 0; i < items.size(); i++) {
            View v = items.get(i);
            v.getLocationOnScreen(at);
            if (y >= at[1] && y <= at[1] + v.getHeight()) { select(i); break; }
        }
    }

    @Override protected void onDetachedFromWindow() { cancelRead(); super.onDetachedFromWindow(); }
}
