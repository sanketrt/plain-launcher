package com.sanketrt.plain;

import java.text.Normalizer;
import java.util.Locale;

final class Match {
    static final int STRONG = 300;

    static String norm(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    static int score(String label, String query) {
        String l = norm(label), q = norm(query);
        if (q.isEmpty()) return 1;
        String tight = l.replaceAll("[^\\p{L}\\p{N}]", ""), tq = q.replaceAll("[^\\p{L}\\p{N}]", "");
        if (l.equals(q)) return 1000;
        if (tq.isEmpty()) return l.contains(q) ? STRONG : 0;
        if (tight.equals(tq)) return 1000;
        if (tight.startsWith(tq)) return 800;
        StringBuilder initials = new StringBuilder();
        boolean word = false;
        for (String w : l.split("[^\\p{L}\\p{N}]+")) {
            if (w.isEmpty()) continue;
            if (w.startsWith(tq)) word = true;
            initials.append(w.charAt(0));
        }
        if (word) return 600;
        if (tq.length() > 1 && initials.toString().startsWith(tq)) return 500;
        if (tight.contains(tq)) return STRONG;
        if (tq.length() < 2 || tight.isEmpty() || tight.charAt(0) != tq.charAt(0)) return 0;
        int i = 0;
        for (int j = 0; j < tight.length() && i < tq.length(); j++) if (tight.charAt(j) == tq.charAt(i)) i++;
        return i == tq.length() ? 100 : 0;
    }
}
