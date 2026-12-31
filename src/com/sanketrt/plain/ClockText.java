package com.sanketrt.plain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.util.Locale;

final class ClockText {
    static final String[] DATES = {"Thursday, 31 December", "Thu 31 Dec", "31/12/2026", "2026-12-31", "Thursday, week 53"};
    private static final String[] HOURS = {"twelve", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven"};
    private static final String[] MINUTES = {"", "five", "ten", "quarter", "twenty", "twenty-five", "half"};

    static String date(int format, LocalDate d, Locale l) {
        if (format == 4) return d.format(DateTimeFormatter.ofPattern("EEEE", l)) + ", week " + d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        String pattern = switch (format) {
            case 1 -> "EEE d MMM";
            case 2 -> "dd/MM/uuuu";
            case 3 -> "uuuu-MM-dd";
            default -> "EEEE, d MMMM";
        };
        return d.format(DateTimeFormatter.ofPattern(pattern, l));
    }

    static String time(int hour24, int minute, int second, boolean use24, boolean seconds) {
        int hour = use24 ? hour24 : (hour24 + 11) % 12 + 1;
        return (use24 ? two(hour) : Integer.toString(hour)) + ":" + two(minute) + (seconds ? ":" + two(second) : "");
    }

    static String[] stacked(int hour24, int minute, boolean use24) {
        return new String[] {two(use24 ? hour24 : (hour24 + 11) % 12 + 1), two(minute)};
    }

    static String words(int hour24, int minute) {
        int rounded = Math.floorMod((hour24 * 60 + minute + 2) / 5 * 5, 1440);
        int hour = rounded / 60, part = rounded % 60;
        if (part == 0) {
            if (hour == 0) return "midnight";
            if (hour == 12) return "noon";
            return HOURS[hour % 12] + " o'clock";
        }
        if (part <= 30) return MINUTES[part / 5] + " past " + HOURS[hour % 12];
        return MINUTES[(60 - part) / 5] + " to " + HOURS[(hour + 1) % 12];
    }

    static double dayProgress(int hour24, int minute, int second) {
        return Math.max(0, Math.min(1, (hour24 * 3600.0 + minute * 60.0 + second) / 86400));
    }

    private static String two(int n) { return n < 10 ? "0" + n : Integer.toString(n); }
}
