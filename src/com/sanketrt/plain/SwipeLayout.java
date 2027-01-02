package com.sanketrt.plain;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.widget.FrameLayout;

final class SwipeLayout extends FrameLayout {
    interface Listener {
        void up();
        void down();
        void left();
        void right();
        void doubleTap();
        void hold();
    }

    private final GestureDetector detector;
    private final int slop;
    private float x, y;
    private boolean empty, early, opened;
    private final Listener listener;

    SwipeLayout(Context c, Listener l) {
        super(c);
        listener = l;
        slop = ViewConfiguration.get(c).getScaledTouchSlop() * 2;
        int min = ViewConfiguration.get(c).getScaledMinimumFlingVelocity() * 3;
        detector = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (a == null || opened) return false;
                float dx = b.getX() - a.getX(), dy = b.getY() - a.getY();
                if (Math.abs(dy) > Math.abs(dx)) {
                    if (Math.abs(vy) < min || Math.abs(dy) < slop) return false;
                    if (dy < 0) l.up(); else l.down();
                } else {
                    if (Math.abs(vx) < min || Math.abs(dx) < slop) return false;
                    if (dx < 0) l.left(); else l.right();
                }
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (empty) l.doubleTap();
                return true;
            }
            @Override public void onLongPress(MotionEvent e) { if (empty) l.hold(); }
        });
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            empty = false;
            x = e.getX();
            y = e.getY();
            opened = false;
            WindowInsets w = getRootWindowInsets();
            early = w == null || y < getHeight() - w.getInsets(WindowInsets.Type.mandatorySystemGestures()).bottom;
        }
        boolean handled = super.dispatchTouchEvent(e);
        detector.onTouchEvent(e);
        float up = y - e.getY();
        if (early && !opened && e.getActionMasked() == MotionEvent.ACTION_MOVE && e.getPointerCount() == 1 && up > slop * 1.5f && up > 2 * Math.abs(e.getX() - x)) {
            opened = true;
            listener.up();
        }
        return handled;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        return e.getActionMasked() == MotionEvent.ACTION_MOVE && Math.hypot(e.getX() - x, e.getY() - y) > slop;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) empty = true;
        return true;
    }
}
