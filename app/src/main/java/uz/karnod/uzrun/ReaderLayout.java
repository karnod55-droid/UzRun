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
    public interface Focus { void focused(int index, View view); void open(View view); }

    private final List<View> items = new ArrayList<>();
    private final Focus focus;
    private final boolean active;
    private final ScrollView scroll;
    private final float slop;
    private float x0, y0;
    private long lastTap;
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
            lastTap = 0;
            select(index < 0 ? 0 : Math.max(0, Math.min(items.size() - 1, index + (next ? 1 : -1))));
            return true;
        }
        long now = e.getEventTime();
        if (now - lastTap < 500 && index >= 0) { lastTap = 0; focus.open(items.get(index)); return true; }
        lastTap = now;
        int[] at = new int[2];
        for (int i = 0; i < items.size(); i++) {
            View v = items.get(i);
            v.getLocationOnScreen(at);
            if (y0 >= at[1] && y0 <= at[1] + v.getHeight()) { select(i); break; }
        }
        return true;
    }
}
