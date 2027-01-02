package com.sanketrt.plain;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class Match {
    static final int STRONG = 300, WORD = 600;
    private static final Pattern MARKS = Pattern.compile("\\p{M}"), SYMBOLS = Pattern.compile("[^\\p{L}\\p{N}]+");

    static final class Name {
        final String full, tight, initials;
        final String[] words;

        Name(String s) {
            full = norm(s);
            tight = SYMBOLS.matcher(full).replaceAll("");
            List<String> w = new ArrayList<>();
            StringBuilder b = new StringBuilder();
            for (String x : SYMBOLS.split(full)) if (!x.isEmpty()) {
                w.add(x);
                b.append(x.charAt(0));
            }
            words = w.toArray(new String[0]);
            initials = b.toString();
        }
    }

    static String norm(String s) {
        return MARKS.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT).trim();
    }

    static int score(String label, String query) { return score(new Name(label), new Name(query)); }

    static int score(Name n, Name query) {
        String l = n.full, q = query.full, tight = n.tight, tq = query.tight;
        if (q.isEmpty()) return 1;
        if (l.equals(q)) return 1000;
        if (tq.isEmpty()) return l.contains(q) ? STRONG : 0;
        if (tight.equals(tq)) return 1000;
        if (tight.startsWith(tq)) return 800;
        for (String w : n.words) if (w.startsWith(tq)) return WORD;
        if (tq.length() > 1 && n.initials.startsWith(tq)) return 500;
        if (tight.contains(tq)) return STRONG;
        if (tq.length() < 2 || tight.isEmpty() || tight.charAt(0) != tq.charAt(0)) return 0;
        int i = 0;
        for (int j = 0; j < tight.length() && i < tq.length(); j++) if (tight.charAt(j) == tq.charAt(i)) i++;
        return i == tq.length() ? 100 : 0;
    }

    static int only(int[] scores, int letters) {
        int strong = 0, word = 0, s = -1, w = -1;
        for (int i = 0; i < scores.length; i++) {
            if (scores[i] >= STRONG) { strong++; s = i; }
            if (scores[i] >= WORD) { word++; w = i; }
        }
        return strong == 1 ? s : word == 1 && letters > 1 ? w : -1;
    }
}
