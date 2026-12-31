package com.sanketrt.plain;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

public class LockService extends AccessibilityService {
    static LockService live;

    @Override protected void onServiceConnected() { live = this; }
    @Override public boolean onUnbind(Intent i) { live = null; return super.onUnbind(i); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    static boolean lock() { return live != null && live.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN); }
    static boolean shade() { return live != null && live.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS); }
}
