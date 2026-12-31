package com.sanketrt.plain;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.Process;
import java.time.LocalDate;
import java.time.ZoneId;

final class Usage {
    static boolean allowed(Context c) {
        return c.getSystemService(AppOpsManager.class).unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    static Tally today(Context c) {
        Tally t = new Tally();
        long now = System.currentTimeMillis();
        long start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        UsageEvents events = c.getSystemService(UsageStatsManager.class).queryEvents(start, now);
        if (events == null) return t;
        UsageEvents.Event e = new UsageEvents.Event();
        while (events.getNextEvent(e)) {
            switch (e.getEventType()) {
                case UsageEvents.Event.ACTIVITY_RESUMED: t.resumed(e.getPackageName(), e.getClassName(), e.getTimeStamp()); break;
                case UsageEvents.Event.ACTIVITY_PAUSED:
                case UsageEvents.Event.ACTIVITY_STOPPED: t.paused(e.getPackageName(), e.getClassName(), e.getTimeStamp()); break;
                case UsageEvents.Event.SCREEN_NON_INTERACTIVE:
                case UsageEvents.Event.DEVICE_SHUTDOWN: t.close(e.getTimeStamp()); break;
                default:
            }
        }
        t.close(now);
        return t;
    }
}
