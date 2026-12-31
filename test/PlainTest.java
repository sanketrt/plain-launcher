package com.sanketrt.plain;

public class PlainTest {
    static int bad;
    static void eq(Object want, Object got, String what) { if (!want.equals(got)) { bad++; System.out.println("FAIL " + what + ": want " + want + ", got " + got); } }
    static void beats(String a, String b, String q) { if (Match.score(a, q) <= Match.score(b, q)) { bad++; System.out.println("FAIL " + q + ": " + a + " should beat " + b); } }
    public static void main(String[] x) {
        eq(1000, Match.score("Maps", "maps"), "exact");
        eq(1000, Match.score("F-Droid", "fdroid"), "punctuation");
        eq(800, Match.score("WhatsApp", "wh"), "prefix");
        eq(600, Match.score("Google Maps", "maps"), "word");
        eq(500, Match.score("Google Play Store", "gps"), "initials");
        eq(300, Match.score("YouTube", "tube"), "contains");
        eq(100, Match.score("WhatsApp", "wtsp"), "fuzzy");
        eq(800, Match.score("Pokémon GO", "pokem"), "accents");
        eq(0, Match.score("Chrome", "z"), "none");
        eq(1, Match.score("Chrome", " "), "blank lists all");
        eq(0, Match.score("•", "ab"), "symbol-only label");
        beats("Camera", "Calculator", "cam");
        beats("Clock", "Flipkart Clock", "clock");
        Tally t = new Tally();
        t.resumed("a", "A1", 0);
        t.resumed("a", "A2", 1000);
        t.paused("a", "A1", 1100);
        t.paused("a", "A2", 5000);
        t.resumed("b", "B", 6000);
        t.close(9000);
        t.paused("b", "B", 9500);
        t.resumed("home", "H", 9500);
        t.close(20000);
        eq(5000L, t.ms.get("a"), "tally a");
        eq(3000L, t.ms.get("b"), "tally b");
        eq(8000L, t.total("home"), "total");
        eq("1h 5m", Tally.text(65 * 60000L), "time text");
        for (int i = 0; i < Art.NAMES.length; i++) {
            double sum = 0;
            int[] px = Art.render(i, 90, 200);
            for (int c : px) {
                if (c >>> 24 != 255) { bad++; System.out.println("FAIL see-through pixel in " + Art.NAMES[i]); break; }
                sum += .299 * (c >> 16 & 255) + .587 * (c >> 8 & 255) + .114 * (c & 255);
            }
            if (sum / px.length > 120) { bad++; System.out.println("FAIL too bright for white text: " + Art.NAMES[i]); }
        }
        System.out.println(bad == 0 ? "all tests passed" : bad + " failed");
        System.exit(bad == 0 ? 0 : 1);
    }
}
