package com.sanketrt.plain;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Prefs {
    static final int MAX_HOME = Slots.MAX;
    static int rev;
    final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences("plain", Context.MODE_PRIVATE); }

    int num(String k, int d) { return sp.getInt(k, d); }
    boolean on(String k, boolean d) { return sp.getBoolean(k, d); }
    String str(String k) { return sp.getString(k, ""); }
    void put(String k, int v) { sp.edit().putInt(k, v).apply(); rev++; }
    void put(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); rev++; }
    void put(String k, String v) { sp.edit().putString(k, v).apply(); rev++; }

    private static String side(int side) { return side == 0 ? "home" : "home2"; }

    void reset(String... keys) {
        SharedPreferences.Editor e = sp.edit();
        for (String k : keys) e.remove(k);
        e.apply();
        rev++;
    }

    List<String> home(int side) {
        String s = str(side(side));
        return s.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(s.split("\n")));
    }
    void home(int side, List<String> keys) { put(side(side), String.join("\n", keys)); }

    boolean has(String set, String key) { return sp.getStringSet(set, Set.of()).contains(key); }
    void mark(String set, String key, boolean in) {
        Set<String> s = new HashSet<>(sp.getStringSet(set, Set.of()));
        if (in) s.add(key); else s.remove(key);
        sp.edit().putStringSet(set, s).apply();
        rev++;
    }

    static long day() { return LocalDate.now().toEpochDay(); }

    int opensToday(String key) {
        String[] p = str("d_" + key).split(":");
        return p.length == 2 && p[0].equals(String.valueOf(day())) ? Integer.parseInt(p[1]) : 0;
    }
    void opened(String key) {
        sp.edit().putInt("n_" + key, num("n_" + key, 0) + 1).putString("d_" + key, day() + ":" + (opensToday(key) + 1)).apply();
    }

    String note() { return sp.getLong("noteDay", 0) == day() ? str("note") : ""; }
    void note(String s) { sp.edit().putString("note", s).putLong("noteDay", day()).apply(); }

    long focusLeft() { return Math.max(0, sp.getLong("focus", 0) - System.currentTimeMillis()); }
    void focus(int minutes) { sp.edit().putLong("focus", minutes == 0 ? 0 : System.currentTimeMillis() + minutes * 60000L).apply(); }
}
