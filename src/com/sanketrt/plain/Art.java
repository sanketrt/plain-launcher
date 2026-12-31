package com.sanketrt.plain;

import java.util.stream.IntStream;

final class Art {
    static final String[] NAMES = {"Graphite", "Midnight", "Dusk", "Ember", "Moss", "Moon", "Eclipse", "Stars", "Ridges", "Dunes", "Contours", "Waves"};

    static int[] render(int id, int w, int h) {
        int[] out = new int[w * h];
        IntStream.range(0, h).parallel().forEach(y -> {
            double[] c = new double[3];
            for (int x = 0; x < w; x++) {
                paint(id, (x + .5) / w, (y + .5) / h, (double) h / w, 1.0 / w, c);
                double grain = hash(x, y) - .5;
                out[y * w + x] = 0xFF000000 | byt(c[0] + grain) << 16 | byt(c[1] + grain) << 8 | byt(c[2] + grain);
            }
        });
        return out;
    }

    private static void paint(int id, double x, double v, double tall, double px, double[] c) {
        double y = v * tall;
        switch (id) {
            case 0: set(c, 0x26282C); mix(c, 0x0E0F11, v); break;
            case 1: set(c, 0x050914); mix(c, 0x1B2F57, smooth(.2, 1.1, v)); break;
            case 2: set(c, 0x14142E); mix(c, 0x4A2B55, smooth(.2, .7, v)); mix(c, 0xB5604F, smooth(.62, 1.1, v)); break;
            case 3: set(c, 0x080606); mix(c, 0xC4552A, .8 * glow(x - .5, y - tall - .1, .75)); break;
            case 4: set(c, 0x0A100D); mix(c, 0x47694F, .85 * glow(x - .95, y - tall * .3, .8)); break;
            case 5: {
                double d = Math.hypot(x - .7, y - tall * .3);
                set(c, 0x07090E);
                mix(c, 0x3A4252, .6 * glow(x - .7, y - tall * .3, .38));
                double lit = smooth(.17, .02, Math.hypot(x - .66, y - tall * .3 + .04) * .6);
                double disc = smooth(.13 + px, .13 - px, d);
                mix(c, 0xA9A79F, disc);
                mix(c, 0xE9E5DA, disc * lit);
                break;
            }
            case 6: {
                double d = Math.hypot(x - .5, y - tall * .42);
                set(c, 0x060607);
                if (d > .27) mix(c, 0xD9A066, .55 * Math.exp(-(d - .27) / .07));
                mix(c, 0xFFE9CC, smooth(.005, .001, Math.abs(d - .272)) * (.55 + .45 * (x - y + tall * .42)));
                break;
            }
            case 7: {
                set(c, 0x04060C);
                mix(c, 0x141C33, smooth(.3, 1, v));
                int gx = (int) Math.floor(x * 14), gy = (int) Math.floor(y * 14);
                double r = hash(gx + 91, gy + 17);
                if (r > .62) {
                    double sx = (gx + .2 + .6 * hash(gx, gy + 300)) / 14, sy = (gy + .2 + .6 * hash(gx + 500, gy)) / 14;
                    double size = .0012 + .0022 * Math.pow(hash(gx + 7, gy + 9), 4);
                    mix(c, 0xE8ECFF, (.3 + .7 * (r - .62) / .38) * smooth(size + px, size - px, Math.hypot(x - sx, y - sy)));
                }
                break;
            }
            case 8: {
                set(c, 0x33475C);
                mix(c, 0x8C98A3, smooth(.1, .62, v));
                int[] tone = {0x6A7B8B, 0x4C5F71, 0x334657, 0x1F2E3C, 0x101A24};
                for (int i = 0; i < 5; i++) {
                    double e = tall * (.5 + .1 * i) - ridge(x, i) * (.5 + .1 * i);
                    double in = smooth(e - px, e + px, y);
                    int far = i == 0 ? 0x8C98A3 : tone[i - 1];
                    double[] layer = new double[3];
                    set(layer, tone[i]);
                    mix(layer, far, .45 * smooth(.05, .3, y - e));
                    for (int k = 0; k < 3; k++) c[k] += (layer[k] - c[k]) * in;
                }
                break;
            }
            case 9: {
                set(c, 0x2B2430);
                mix(c, 0xB0714E, smooth(.15, .68, v));
                int[] tone = {0x8F5540, 0x6B3D34, 0x48292B, 0x281A20};
                for (int i = 0; i < 4; i++) {
                    double e = tall * (.6 + .1 * i) + .07 * Math.sin(x * (3.1 + i * .7) + i * 2.3) + .025 * Math.sin(x * 6.7 + i * 4);
                    double in = smooth(e - px, e + px, y);
                    double[] layer = new double[3];
                    set(layer, tone[i]);
                    mix(layer, 0x120C10, .5 * smooth(0, .45, y - e));
                    for (int k = 0; k < 3; k++) c[k] += (layer[k] - c[k]) * in;
                }
                break;
            }
            case 10: {
                set(c, 0x15181A);
                double f = field(x, y), gx = (field(x + .001, y) - f) / .001, gy = (field(x, y + .001) - f) / .001;
                double near = Math.abs(f * 7 - Math.rint(f * 7)) / (7 * Math.max(.05, Math.hypot(gx, gy)));
                mix(c, 0x5E7A78, .7 * smooth(.0012 + px, .0012 - px * .5, near));
                break;
            }
            default: {
                set(c, 0x0B0B0D);
                for (int i = 0; i < 26; i++) {
                    if (Math.abs(y - tall * .5 - i * .03) > .2) continue;
                    double e = tall * .5 + i * .03 - wave(x, i);
                    if (y > e) set(c, 0x0B0B0D);
                    double side = smooth(.08, .16, x) * smooth(.92, .84, x);
                    if (Math.abs(y - e) > .03) continue;
                    double slope = (wave(x + .001, i) - wave(x, i)) / .001;
                    mix(c, 0xD8D8DC, .75 * side * smooth(.0011 + px * .7, .0011 - px * .3, Math.abs(y - e) / Math.hypot(1, slope)));
                }
            }
        }
    }

    private static double wave(double x, int i) {
        return Math.exp(-Math.pow((x - .5) / .2, 2)) * (.05 + .09 * Math.pow(Math.sin(x * (17 + i % 5) + i * 1.9), 2) * hash(i, 5) + .03 * Math.sin(x * 41 + i * 3));
    }

    private static double field(double x, double y) {
        return Math.sin(x * 3.1 + 1.2 * Math.sin(y * 1.9)) + Math.sin(y * 2.7 + 1.1 * Math.sin(x * 2.3 + 1)) + .4 * Math.sin((x + y) * 4.3 + 2);
    }

    private static double ridge(double x, int i) {
        double sum = 0, amp = .11, f = 2.3 + i * .6;
        for (int o = 0; o < 5; o++) {
            double t = x * f + i * 7.3 + o * 3.1, n = Math.floor(t), r = t - n;
            sum += amp * (hash((int) n, i * 31 + o) * (1 - r) + hash((int) n + 1, i * 31 + o) * r);
            amp *= .48;
            f *= 2.1;
        }
        return sum;
    }

    private static double glow(double dx, double dy, double r) { return Math.exp(-(dx * dx + dy * dy) / (r * r)); }

    private static double smooth(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static double hash(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 0xFFFFFF) / (double) 0x1000000;
    }

    private static int byt(double v) { return (int) Math.max(0, Math.min(255, Math.rint(v))); }
    private static void set(double[] c, int rgb) { for (int k = 0; k < 3; k++) c[k] = rgb >> 16 - 8 * k & 255; }
    private static void mix(double[] c, int rgb, double t) { for (int k = 0; k < 3; k++) c[k] += ((rgb >> 16 - 8 * k & 255) - c[k]) * t; }
}
