package com.sanketrt.plain;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.io.File;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Consumer;

final class Ui {
    static final String[] THEMES = {"Follow system", "Light", "Black", "Wallpaper"};
    static final String[] FONTS = {"Light", "Regular", "Condensed", "Serif", "Mono", "Typewriter", "Casual", "Cursive", "Small caps"};
    static final String[] FAMILIES = {"sans-serif-light", "sans-serif", "sans-serif-condensed", "serif", "monospace", "serif-monospace", "casual", "cursive", "sans-serif-smallcaps"};
    static final int OWN = 100;
    static final String[] WEIGHTS = {"Automatic", "Thin", "Light", "Regular", "Medium", "Bold", "Black"};
    static final int[] HEAVY = {0, 100, 300, 400, 500, 700, 900};
    static final String[] SPACINGS = {"Tight", "Normal", "Wide", "Wider"};
    static final float[] GAPS = {-.03f, 0, .05f, .12f};
    static final String[] CASES = {"As written", "lowercase", "CAPITALS"};
    static final String[] CLOCK_SIZES = {"Small", "Normal", "Large", "Huge"};
    static final int[] CLOCK_SP = {44, 60, 76, 96};
    static final String[] LOOK = {"theme", "palette", "cText", "cAccent", "cBg", "scrim", "font", "weight", "spacing", "case", "size", "align", "place", "clockStyle", "clockSize", "clockFont", "seconds", "hours", "dateFormat", "effect", "motion"};
    static final String[] SIZES = {"Small", "Normal", "Large", "Larger", "Largest"};
    static final float[] SCALES = {.85f, 1f, 1.15f, 1.3f, 1.5f};
    static final int[] ALIGN = {Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END};

    final Context c;
    final Prefs p;
    final boolean light, wallpaper;
    final int bg, fg, dim, accent, effect;
    final float scale, gap;
    final Typeface face, clockFace;
    private AlertDialog open;

    Ui(Context c, Prefs p) {
        this.c = c;
        this.p = p;
        int t = p.num("theme", 0);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        boolean day = t == 1 || t == 0 && !night;
        wallpaper = t == 3;
        int pal = p.num("palette", 0);
        int[] base = pal == Palette.MATCH ? system(day) : (day ? Palette.LIGHT : Palette.DARK)[pal];
        int text = p.num("cText", 0), tint = p.num("cAccent", 0), back = p.num("cBg", 0);
        bg = back != 0 ? back : base[0];
        int behind = wallpaper ? 0xFF000000 : bg;
        fg = Palette.readable(text != 0 ? text : base[1], behind, 2.5);
        accent = Palette.readable(tint != 0 ? tint : base[2], behind, 2.5);
        boolean plain = pal == 0 && text == 0 && back == 0;
        dim = wallpaper ? plain ? 0xFFD0D0D0 : Palette.mix(fg, 0xFF000000, .14) : plain ? day ? 0xFF6B6B6B : 0xFF8F8F8F : Palette.dim(fg, bg);
        light = !wallpaper && Palette.light(bg);
        scale = SCALES[p.num("size", 1)];
        gap = GAPS[p.num("spacing", 1)];
        effect = p.num("effect", 0);
        face = face(p.num("font", 0));
        int own = p.num("clockFont", -1);
        clockFace = own < 0 ? face : face(own);
    }

    static File ownFont(Context c) { return new File(c.getFilesDir(), "font"); }

    private Typeface face(int font) {
        Typeface f = font == OWN && ownFont(c).exists() ? new Typeface.Builder(ownFont(c)).build() : Typeface.create(FAMILIES[font < FAMILIES.length ? font : 0], Typeface.NORMAL);
        if (f == null) f = Typeface.DEFAULT;
        int w = HEAVY[p.num("weight", 0)];
        return w == 0 ? f : Typeface.create(f, w, false);
    }

    private int[] system(boolean day) {
        return day ? new int[]{c.getColor(android.R.color.system_neutral1_50), c.getColor(android.R.color.system_neutral1_900), c.getColor(android.R.color.system_accent1_600)}
            : new int[]{c.getColor(android.R.color.system_neutral1_900), c.getColor(android.R.color.system_neutral1_100), c.getColor(android.R.color.system_accent1_200)};
    }

    String cased(String s) {
        int k = p.num("case", 0);
        return k == 1 ? s.toLowerCase() : k == 2 ? s.toUpperCase() : s;
    }

    <T extends TextView> T decorate(T v) {
        if (wallpaper) v.setShadowLayer(dp(4), 0, dp(1), 0x99000000);
        if (effect != 0) Effects.text(v, effect, v.getCurrentTextColor(), accent);
        return v;
    }

    View clock() {
        ClockStyles.Spec k = new ClockStyles.Spec();
        k.style = p.num("clockStyle", 0);
        k.seconds = p.on("seconds", false);
        Configuration g = c.getResources().getConfiguration();
        float digits = (k.seconds ? 8 : 5) * (.62f + gap);
        float[] wide = {digits, digits, 2 * (.62f + gap), .55f * 11 * (.62f + gap), 2.6f, 3.5f, digits};
        k.textSp = Math.min(CLOCK_SP[p.num("clockSize", 1)] * scale, (g.screenWidthDp - 56) / g.fontScale / wide[k.style]);
        k.gravity = align();
        k.hours = p.num("hours", 0);
        k.fg = fg;
        k.accent = accent;
        k.dim = dim;
        k.face = clockFace;
        k.spacing = gap;
        k.effect = this::decorate;
        return ClockStyles.create(c, k);
    }

    String date() { return cased(ClockText.date(p.num("dateFormat", 0), LocalDate.now(), Locale.getDefault())); }

    int dp(float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    int align() { return ALIGN[p.num("align", 0)]; }

    <T extends TextView> T style(T v, float sp, int color) {
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
        v.setTextColor(color);
        v.setTypeface(face);
        v.setLetterSpacing(gap);
        if (wallpaper) v.setShadowLayer(dp(4), 0, dp(1), 0x99000000);
        return v;
    }

    TextView text(String s, float sp, int color) {
        TextView v = style(new TextView(c), sp, color);
        v.setText(s);
        return v;
    }

    TextView line(String s, float sp, int color) {
        TextView v = text(s, sp, color);
        v.setMaxLines(1);
        v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }

    void bars(Activity a) {
        a.getWindow().setDecorFitsSystemWindows(false);
        int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        a.getWindow().getDecorView().getWindowInsetsController().setSystemBarsAppearance(light ? mask : 0, mask);
    }

    AlertDialog.Builder dialog(String title) {
        return new AlertDialog.Builder(c, light ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert : android.R.style.Theme_DeviceDefault_Dialog_Alert) {
            @Override public AlertDialog show() { return open = super.show(); }
        }.setTitle(title);
    }

    void ask(String title, String value, String hint, Consumer<String> done) {
        AlertDialog.Builder b = dialog(title);
        EditText e = new EditText(b.getContext());
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setText(value);
        e.setHint(hint);
        e.setSelection(value.length());
        FrameLayout box = new FrameLayout(b.getContext());
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(e);
        AlertDialog d = b.setView(box).setPositiveButton("Save", (x, w) -> done.accept(e.getText().toString().trim())).setNegativeButton("Cancel", null).create();
        d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        e.requestFocus();
        d.show();
        open = d;
    }

    void dismiss() {
        if (open != null) open.dismiss();
        open = null;
    }
}
