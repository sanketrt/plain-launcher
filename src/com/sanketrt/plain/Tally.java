package com.sanketrt.plain;

import java.util.HashMap;
import java.util.Map;

final class Tally {
    final Map<String, Long> ms = new HashMap<>();
    private String pkg, cls;
    private long since;

    void resumed(String p, String c, long t) {
        close(t);
        pkg = p;
        cls = c;
        since = t;
    }

    void paused(String p, String c, long t) {
        if (p.equals(pkg) && String.valueOf(c).equals(String.valueOf(cls))) close(t);
    }

    void close(long t) {
        if (pkg != null && t > since) ms.merge(pkg, t - since, Long::sum);
        pkg = null;
    }

    long total(String except) {
        long sum = 0;
        for (Map.Entry<String, Long> e : ms.entrySet()) if (!e.getKey().equals(except)) sum += e.getValue();
        return sum;
    }

    static String text(long ms) {
        long m = ms / 60000;
        return m < 60 ? m + "m" : m / 60 + "h " + m % 60 + "m";
    }
}
