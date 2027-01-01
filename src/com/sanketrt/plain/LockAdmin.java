package com.sanketrt.plain;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;

public class LockAdmin extends DeviceAdminReceiver {
    static ComponentName name(Context c) { return new ComponentName(c, LockAdmin.class); }
    static boolean on(Context c) { return c.getSystemService(DevicePolicyManager.class).isAdminActive(name(c)); }
    static void lock(Context c) { if (on(c)) c.getSystemService(DevicePolicyManager.class).lockNow(); }
    static void off(Context c) { c.getSystemService(DevicePolicyManager.class).removeActiveAdmin(name(c)); }
}
