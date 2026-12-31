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
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.function.Consumer;

final class Ui {
    static final String[] THEMES = {"Follow system", "Light", "Black", "Wallpaper"};
    static final String[] FONTS = {"Light", "Regular", "Condensed", "Serif", "Mono"};
    static final String[] FAMILIES = {"sans-serif-light", "sans-serif", "sans-serif-condensed", "serif", "monospace"};
    static final String[] SIZES = {"Small", "Normal", "Large", "Larger", "Largest"};
    static final float[] SCALES = {.85f, 1f, 1.15f, 1.3f, 1.5f};
    static final int[] ALIGN = {Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END};

    final Context c;
    final Prefs p;
    final boolean light, wallpaper;
    final int bg, fg, dim;
    final float scale;
    final Typeface face;
    private AlertDialog open;

    Ui(Context c, Prefs p) {
        this.c = c;
        this.p = p;
        int t = p.num("theme", 0);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        light = t == 1 || t == 0 && !night;
        wallpaper = t == 3;
        bg = light ? 0xFFFAFAFA : 0xFF000000;
        fg = light ? 0xFF111111 : 0xFFF2F2F2;
        dim = light ? 0xFF6B6B6B : wallpaper ? 0xFFD0D0D0 : 0xFF8F8F8F;
        scale = SCALES[p.num("size", 1)];
        face = Typeface.create(FAMILIES[p.num("font", 0)], Typeface.NORMAL);
    }

    int dp(float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    int align() { return ALIGN[p.num("align", 0)]; }

    <T extends TextView> T style(T v, float sp, int color) {
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
        v.setTextColor(color);
        v.setTypeface(face);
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
