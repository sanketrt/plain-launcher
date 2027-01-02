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
        eq(0, Match.only(new int[]{800, 100}, 1), "one strong match opens");
        eq(0, Match.only(new int[]{800, 300, 300}, 2), "one word match opens");
        eq(-1, Match.only(new int[]{800, 300}, 1), "one letter waits");
        eq(-1, Match.only(new int[]{800, 600}, 3), "two word matches wait");
        eq(-1, Match.only(new int[]{300, 300}, 3), "two weak matches wait");
        eq(-1, Match.only(new int[]{100}, 3), "fuzzy waits");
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
        eq(Palette.NAMES.length - 1, Palette.LIGHT.length, "light palettes");
        eq(Palette.NAMES.length - 1, Palette.DARK.length, "dark palettes");
        for (int[][] set : new int[][][]{Palette.LIGHT, Palette.DARK}) for (int i = 0; i < set.length; i++) {
            int[] c = set[i];
            if (Palette.contrast(c[1], c[0]) < 7 || Palette.contrast(c[2], c[0]) < 4.5 || Palette.contrast(Palette.dim(c[1], c[0]), c[0]) < 4.5) { bad++; System.out.println("FAIL contrast in " + Palette.NAMES[i]); }
            eq(set == Palette.LIGHT, Palette.light(c[0]), "lightness of " + Palette.NAMES[i]);
        }
        eq(0xFF111111, Palette.readable(0xFFFFFFFF, 0xFFFAFAFA, 2.5), "white text on white");
        eq(0xFFFFB000, Palette.parse("#ffb000"), "hex");
        eq(0xFFAABBCC, Palette.parse("abc"), "short hex");
        eq(0, Palette.parse("orange"), "not a colour");
        java.util.List<String> l = new java.util.ArrayList<>(java.util.List.of("a", "b")), r = new java.util.ArrayList<>(java.util.List.of("c"));
        Slots.put(l, r, 0, 0, "x");
        eq("[x, b][c]", "" + l + r, "replace slot");
        Slots.put(l, r, 0, 1, "c");
        eq("[x, c][b]", "" + l + r, "swap sides");
        Slots.put(l, r, 0, 0, "c");
        eq("[c, x][b]", "" + l + r, "swap in one side");
        Slots.put(l, r, 0, 0, "c");
        eq("[c, x][b]", "" + l + r, "same slot");
        Slots.put(l, r, 1, 6, "c");
        eq("[x][b, c]", "" + l + r, "move to empty slot");
        Slots.put(l, r, 1, 7, "b");
        eq("[x][c, b]", "" + l + r, "move within side");
        Slots.put(l, r, 0, 5, "new");
        eq("[x, new][c, b]", "" + l + r, "fill empty slot");
        System.out.println(bad == 0 ? "all tests passed" : bad + " failed");
        System.exit(bad == 0 ? 0 : 1);
    }
}
