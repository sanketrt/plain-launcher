package com.sanketrt.plain;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;

public class ClockTextTest {
    static int bad;
    static void eq(Object want, Object got, String what) { if (!want.equals(got)) { bad++; System.out.println("FAIL " + what + ": want " + want + ", got " + got); } }
    static void near(double want, double got, String what) { if (!Double.isFinite(got) || Math.abs(want - got) > 1e-12) { bad++; System.out.println("FAIL " + what + ": want " + want + ", got " + got); } }

    public static void main(String[] x) {
        LocalDate sample = LocalDate.of(2026, 12, 31);
        eq(5, ClockText.DATES.length, "date choices");
        String[] dates = {"Thursday, 31 December", "Thu 31 Dec", "31/12/2026", "2026-12-31", "Thursday, week 53"};
        for (int i = 0; i < dates.length; i++) {
            eq(dates[i], ClockText.DATES[i], "date label " + i);
            eq(dates[i], ClockText.date(i, sample, Locale.UK), "date " + i);
        }
        eq("jeudi, 31 décembre", ClockText.date(0, sample, Locale.FRANCE), "localized date");
        eq("2021-01-01", ClockText.date(3, LocalDate.of(2021, 1, 1), Locale.US), "calendar year in ISO date");
        eq("Thursday, week 53", ClockText.date(4, LocalDate.of(2020, 12, 31), Locale.US), "last week of old year");
        eq("Friday, week 53", ClockText.date(4, LocalDate.of(2021, 1, 1), Locale.US), "new year in old ISO week");
        eq("Sunday, week 53", ClockText.date(4, LocalDate.of(2021, 1, 3), Locale.UK), "last day of ISO week");
        eq("Monday, week 1", ClockText.date(4, LocalDate.of(2021, 1, 4), Locale.US), "first ISO week");
        eq("Monday, week 1", ClockText.date(4, LocalDate.of(2018, 12, 31), Locale.UK), "old year in new ISO week");
        eq("09:05", ClockText.time(9, 5, 7, true, false), "24h");
        eq("09:05:07", ClockText.time(9, 5, 7, true, true), "24h seconds");
        eq("9:05", ClockText.time(9, 5, 7, false, false), "12h");
        eq("9:05:07", ClockText.time(21, 5, 7, false, true), "12h seconds");
        eq("12:05", ClockText.time(0, 5, 7, false, false), "12h midnight");
        eq("12:05", ClockText.time(12, 5, 7, false, false), "12h noon");
        eq("00:05", ClockText.time(0, 5, 7, true, false), "24h midnight");
        eq("23:59:59", ClockText.time(23, 59, 59, true, true), "last second");
        eq("[09, 05]", Arrays.toString(ClockText.stacked(9, 5, true)), "stacked 24h");
        eq("[09, 05]", Arrays.toString(ClockText.stacked(21, 5, false)), "stacked padded 12h");
        eq("[12, 05]", Arrays.toString(ClockText.stacked(0, 5, false)), "stacked midnight");
        eq("[12, 05]", Arrays.toString(ClockText.stacked(12, 5, false)), "stacked noon");
        String[] words = {"four o'clock", "five past four", "ten past four", "quarter past four", "twenty past four", "twenty-five past four", "half past four", "twenty-five to five", "twenty to five", "quarter to five", "ten to five", "five to five"};
        for (int i = 0; i < words.length; i++) {
            eq(words[i], ClockText.words(4, i * 5), "words step " + i);
            eq(words[i], ClockText.words(16, i * 5), "words afternoon step " + i);
        }
        eq("four o'clock", ClockText.words(4, 2), "round down");
        eq("five past four", ClockText.words(4, 3), "round up");
        eq("five to five", ClockText.words(4, 57), "before rounding hour");
        eq("five o'clock", ClockText.words(4, 58), "round to next hour");
        eq("midnight", ClockText.words(0, 0), "midnight");
        eq("midnight", ClockText.words(0, 2), "round back to midnight");
        eq("midnight", ClockText.words(23, 58), "round forward to midnight");
        eq("midnight", ClockText.words(23, 59), "end of day rounding");
        eq("five past twelve", ClockText.words(0, 3), "after midnight rounding");
        eq("noon", ClockText.words(12, 0), "noon");
        eq("noon", ClockText.words(11, 58), "round forward to noon");
        eq("noon", ClockText.words(12, 2), "round back to noon");
        eq("five past twelve", ClockText.words(12, 3), "after noon rounding");
        eq("twenty-five to one", ClockText.words(12, 35), "after noon");
        eq("half past nine", ClockText.words(9, 30), "half past");
        near(0, ClockText.dayProgress(0, 0, 0), "start of day");
        near(.5, ClockText.dayProgress(12, 0, 0), "half day");
        near(1.0 / 86400, ClockText.dayProgress(0, 0, 1), "first second");
        near(86399.0 / 86400, ClockText.dayProgress(23, 59, 59), "last second progress");
        near(0, ClockText.dayProgress(-1, 0, 0), "lower bound");
        near(1, ClockText.dayProgress(24, 0, 0), "upper bound");
        double previous = -1;
        for (int i = 0; i < 86400; i++) {
            double progress = ClockText.dayProgress(i / 3600, i / 60 % 60, i % 60);
            if (!Double.isFinite(progress) || progress < 0 || progress >= 1 || progress <= previous) {
                bad++;
                System.out.println("FAIL day progress bounds or order at second " + i);
                break;
            }
            previous = progress;
        }
        System.out.println(bad == 0 ? "all tests passed" : bad + " failed");
        System.exit(bad == 0 ? 0 : 1);
    }
}
