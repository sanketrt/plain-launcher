package com.sanketrt.plain;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.function.Consumer;

final class ClockStyles {
    static final String[] NAMES = {"Digital", "Bold", "Stacked", "Words", "Analogue", "Dots", "Day progress"};

    static final class Spec {
        int style;
        float textSp = 60;
        boolean seconds;
        int hours;
        int fg, accent, dim;
        Typeface face;
        float spacing;
        int gravity = Gravity.CENTER;
        Consumer<TextView> effect;
    }

    static View create(Context c, Spec s) { return new ClockView(c, s); }

    private static final class ClockView extends LinearLayout {
        final Spec s;
        final int style;
        final TextView text, minutes;
        final Drawing drawing;
        final Runnable tick = this::refresh;
        final BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent intent) { refresh(); }
        };
        boolean attached, visible;

        ClockView(Context c, Spec s) {
            super(c);
            this.s = s;
            style = s.style >= 0 && s.style < NAMES.length ? s.style : 0;
            setOrientation(VERTICAL);
            setGravity(s.gravity);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            float px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, s.textSp, getResources().getDisplayMetrics());
            if (style == 4 || style == 5) {
                text = null;
                minutes = null;
                drawing = new Drawing(c, s, style, px);
                addView(drawing, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            } else {
                text = text(style == 3 ? .55f : 1, s.fg, style == 1 ? Typeface.create(s.face, 800, false) : s.face);
                if (style == 3) {
                    text.setMaxLines(3);
                    text.setMaxWidth(Math.round(px * 4.2f));
                } else {
                    text.setSingleLine(true);
                }
                addView(text, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
                minutes = style == 2 ? text(1, s.accent, s.face) : null;
                if (minutes != null) {
                    minutes.setSingleLine(true);
                    addView(minutes, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
                }
                drawing = style == 6 ? new Drawing(c, s, style, px) : null;
                if (drawing != null) {
                    LayoutParams p = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                    p.topMargin = Math.round(px * .12f);
                    addView(drawing, p);
                }
            }
            update();
        }

        private TextView text(float scale, int color, Typeface face) {
            TextView v = new TextView(getContext());
            v.setTextSize(TypedValue.COMPLEX_UNIT_SP, s.textSp * scale);
            v.setTextColor(color);
            v.setTypeface(face);
            v.setIncludeFontPadding(false);
            v.setLetterSpacing(s.spacing);
            v.setFontFeatureSettings("tnum");
            v.setGravity(s.gravity);
            if (s.effect != null) s.effect.accept(v);
            v.setClickable(false);
            v.setLongClickable(false);
            v.setFocusable(false);
            v.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            return v;
        }

        private boolean seconds() { return s.seconds && (style == 0 || style == 1 || style == 4 || style == 6); }
        private boolean active() { return attached && visible && getWindowVisibility() == VISIBLE && isShown(); }

        private void update() {
            ZonedDateTime now = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault());
            int h = now.getHour(), m = now.getMinute(), sec = now.getSecond();
            boolean use24 = s.hours == 2 || s.hours == 0 && DateFormat.is24HourFormat(getContext());
            String plain = ClockText.time(h, m, sec, use24, seconds());
            setContentDescription(ClockText.time(h, m, sec, use24, false));
            if (style == 2) {
                String[] parts = ClockText.stacked(h, m, use24);
                text.setText(parts[0]);
                minutes.setText(parts[1]);
            } else if (text != null) {
                text.setText(style == 3 ? ClockText.words(h, m) : plain);
            }
            if (drawing != null) drawing.update(h, m, sec, use24, seconds());
        }

        private void refresh() {
            removeCallbacks(tick);
            if (!active()) return;
            update();
            long interval = seconds() ? 1000 : 60000;
            postDelayed(tick, interval - Math.floorMod(System.currentTimeMillis(), interval));
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            attached = true;
            visible = getWindowVisibility() == VISIBLE && isShown();
            IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_CHANGED);
            filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            getContext().registerReceiver(receiver, filter);
            refresh();
        }

        @Override protected void onDetachedFromWindow() {
            attached = false;
            removeCallbacks(tick);
            getContext().unregisterReceiver(receiver);
            super.onDetachedFromWindow();
        }

        @Override protected void onWindowVisibilityChanged(int visibility) {
            super.onWindowVisibilityChanged(visibility);
            if (attached) refresh();
        }

        @Override public void onVisibilityAggregated(boolean visible) {
            super.onVisibilityAggregated(visible);
            this.visible = visible;
            if (attached) refresh();
        }
    }

    private static final class Drawing extends View {
        private static final int[][] DIGITS = {
            {14, 17, 19, 21, 25, 17, 14},
            {4, 12, 4, 4, 4, 4, 14},
            {14, 17, 1, 2, 4, 8, 31},
            {30, 1, 1, 14, 1, 1, 30},
            {2, 6, 10, 18, 31, 2, 2},
            {31, 16, 16, 30, 1, 1, 30},
            {14, 16, 16, 30, 17, 17, 14},
            {31, 1, 2, 4, 8, 8, 8},
            {14, 17, 17, 14, 17, 17, 14},
            {14, 17, 17, 15, 1, 1, 14}
        };
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final int style, fg, accent, unlit, track;
        final float px;
        final int[] digits = new int[4];
        int hour, minute, second;
        boolean seconds;
        double progress;

        Drawing(Context c, Spec s, int style, float px) {
            super(c);
            this.style = style;
            this.px = px;
            fg = s.fg;
            accent = s.accent;
            unlit = fade(s.fg, .12f);
            track = fade(s.dim, .25f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void update(int h, int m, int sec, boolean use24, boolean seconds) {
            hour = h;
            minute = m;
            second = sec;
            this.seconds = seconds;
            progress = ClockText.dayProgress(h, m, sec);
            int display = use24 ? h : (h + 11) % 12 + 1;
            digits[0] = display / 10;
            digits[1] = display % 10;
            digits[2] = m / 10;
            digits[3] = m % 10;
            invalidate();
        }

        @Override protected void onMeasure(int width, int height) {
            float w = style == 4 ? px * 2.6f : style == 5 ? px * 24 / 7 : 0;
            float h = style == 4 ? px * 2.6f : style == 5 ? px : Math.max(1, px * .025f);
            setMeasuredDimension(resolveSizeAndState(Math.max(getSuggestedMinimumWidth(), Math.round(w) + getPaddingLeft() + getPaddingRight()), width, 0),
                    resolveSizeAndState(Math.max(getSuggestedMinimumHeight(), Math.round(h) + getPaddingTop() + getPaddingBottom()), height, 0));
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float left = getPaddingLeft(), top = getPaddingTop();
            float w = getWidth() - left - getPaddingRight(), h = getHeight() - top - getPaddingBottom();
            if (w <= 0 || h <= 0) return;
            if (style == 4) {
                dial(canvas, left + w / 2, top + h / 2, Math.min(w, h) * .47f);
            } else if (style == 5) {
                float cell = Math.min(w / 24, h / 7);
                left += (w - cell * 24) / 2;
                top += (h - cell * 7) / 2;
                for (int d = 0; d < 4; d++) {
                    int offset = d * 6 + (d >= 2 ? 1 : 0);
                    for (int row = 0; row < 7; row++) {
                        for (int col = 0; col < 5; col++) {
                            paint.setColor((DIGITS[digits[d]][row] & 1 << (4 - col)) != 0 ? fg : unlit);
                            canvas.drawCircle(left + (offset + col + .5f) * cell, top + (row + .5f) * cell, cell * .32f, paint);
                        }
                    }
                }
            } else {
                float r = h / 2;
                paint.setColor(track);
                canvas.drawRoundRect(left, top, left + w, top + h, r, r, paint);
                if (progress <= 0) return;
                paint.setColor(accent);
                canvas.drawRoundRect(left, top, left + (float) progress * w, top + h, r, r, paint);
            }
        }

        private void dial(Canvas canvas, float x, float y, float r) {
            paint.setColor(fg);
            paint.setStrokeWidth(r * .014f);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                float dx = (float) Math.sin(a), dy = (float) -Math.cos(a);
                canvas.drawLine(x + dx * r * .91f, y + dy * r * .91f, x + dx * r, y + dy * r, paint);
            }
            double m = minute + (seconds ? second / 60.0 : 0);
            hand(canvas, x, y, r * .52f, (hour % 12 + m / 60) * Math.PI / 6, r * .026f, fg);
            hand(canvas, x, y, r * .77f, m * Math.PI / 30, r * .018f, fg);
            if (seconds) hand(canvas, x, y, r * .84f, second * Math.PI / 30, r * .01f, accent);
            paint.setColor(accent);
            canvas.drawCircle(x, y, r * .035f, paint);
        }

        private void hand(Canvas canvas, float x, float y, float length, double angle, float width, int color) {
            paint.setColor(color);
            paint.setStrokeWidth(width);
            canvas.drawLine(x, y, x + (float) Math.sin(angle) * length, y - (float) Math.cos(angle) * length, paint);
        }

        private static int fade(int color, float alpha) { return color & 0xFFFFFF | Math.round((color >>> 24) * alpha) << 24; }
    }
}
