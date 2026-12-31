package com.sanketrt.plain;

final class Palette {
    static final String[] NAMES = {"Classic", "Paper", "Slate", "Forest", "Ocean", "Rose", "Amber", "Violet", "Terminal", "Match wallpaper"};
    static final int MATCH = NAMES.length - 1;
    static final int[][] LIGHT = {
        {0xFFFAFAFA, 0xFF111111, 0xFF6B6B6B}, {0xFFF4EFE6, 0xFF2B2620, 0xFF85552A}, {0xFFECEFF3, 0xFF1F2933, 0xFF33659A},
        {0xFFEDF2EC, 0xFF1C2A20, 0xFF28714A}, {0xFFE9F3F5, 0xFF10282E, 0xFF0B6A7C}, {0xFFFAEFF1, 0xFF33191F, 0xFFB03556},
        {0xFFFBF3E0, 0xFF2E2208, 0xFF8A5C00}, {0xFFF2EFFA, 0xFF211A33, 0xFF6B4FC4}, {0xFFEEF5EE, 0xFF0C2B12, 0xFF1E7034}};
    static final int[][] DARK = {
        {0xFF000000, 0xFFF2F2F2, 0xFF8F8F8F}, {0xFF1B1814, 0xFFEDE4D3, 0xFFD9A566}, {0xFF12171E, 0xFFDCE3EC, 0xFF7FB2E5},
        {0xFF0C1410, 0xFFD8E6DB, 0xFF7CC79A}, {0xFF061419, 0xFFD3E8EC, 0xFF5CC8DC}, {0xFF180C10, 0xFFF3DDE2, 0xFFF28BA8},
        {0xFF120D02, 0xFFFFE2A8, 0xFFFFB000}, {0xFF110D1C, 0xFFE4DDF5, 0xFFB39DF5}, {0xFF000000, 0xFF8CFFA6, 0xFF2ED158}};
    static final int[] SWATCHES = {
        0xFFFFFFFF, 0xFFD0D0D0, 0xFF8F8F8F, 0xFF4A4A4A, 0xFF1A1A1A, 0xFF000000,
        0xFFFF8A80, 0xFFE53935, 0xFFFFB74D, 0xFFF57C00, 0xFFFFE082, 0xFFFFB000,
        0xFFA5D6A7, 0xFF2E7D32, 0xFF80CBC4, 0xFF00796B, 0xFF90CAF9, 0xFF1976D2,
        0xFFB39DDB, 0xFF5E35B1, 0xFFF48FB1, 0xFFC2185B, 0xFFEDE4D3, 0xFF12171E};

    static double luminance(int c) {
        double[] v = new double[3];
        for (int k = 0; k < 3; k++) {
            double x = (c >> 16 - 8 * k & 255) / 255.0;
            v[k] = x <= .04045 ? x / 12.92 : Math.pow((x + .055) / 1.055, 2.4);
        }
        return .2126 * v[0] + .7152 * v[1] + .0722 * v[2];
    }

    static double contrast(int a, int b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    static boolean light(int bg) { return contrast(bg, 0xFF000000) > contrast(bg, 0xFFFFFFFF); }

    static int readable(int c, int bg, double least) {
        if (contrast(c, bg) >= least) return c;
        return light(bg) ? 0xFF111111 : 0xFFF2F2F2;
    }

    static int mix(int a, int b, double t) {
        int out = 0xFF;
        for (int k = 0; k < 3; k++) {
            int x = a >> 16 - 8 * k & 255, y = b >> 16 - 8 * k & 255;
            out = out << 8 | (int) Math.round(x + (y - x) * t);
        }
        return out;
    }

    static int dim(int fg, int bg) {
        for (double t = .42; t > 0; t -= .04) if (contrast(mix(fg, bg, t), bg) >= 4.5) return mix(fg, bg, t);
        return fg;
    }

    static int parse(String s) {
        String h = s.trim().replaceFirst("^#", "");
        if (h.matches("[0-9a-fA-F]{3}")) h = h.replaceAll("(.)", "$1$1");
        return h.matches("[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(h, 16) : 0;
    }

    static String hex(int c) { return String.format(java.util.Locale.ROOT, "#%06X", c & 0xFFFFFF); }
}
