package com.sanketrt.plain;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.text.Layout;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

final class Effects {
    static final String[] TEXT = {"None", "Soft shadow", "Glow", "Outline", "Gradient"};
    static final String[] MOTION = {"Slide", "Fade", "Zoom", "None"};
    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator();

    static void text(TextView v, int effect, int fg, int accent) {
        Paint p = v.getPaint();
        v.setShadowLayer(0, 0, 0, 0);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        float d = v.getResources().getDisplayMetrics().density;
        float size = v.getTextSize();
        switch (effect) {
            case 1:
                v.setShadowLayer(Math.min(25f, 4 * d), 0, d, Color.luminance(fg) < .4f ? 0x99FFFFFF : 0xB3000000);
                break;
            case 2:
                v.setShadowLayer(Math.min(25f, size * .2f), 0, 0, accent);
                break;
            case 3:
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(d, size * .04f));
                p.setStrokeJoin(Paint.Join.ROUND);
                break;
            case 4:
                float[] last = {Float.NaN, Float.NaN};
                gradient(v, fg, accent, last);
                v.addOnLayoutChangeListener((x, l, t, r, b, ol, ot, or, ob) -> gradient(v, fg, accent, last));
                break;
            default:
                break;
        }
    }

    private static void gradient(TextView v, int fg, int accent, float[] last) {
        int w = v.getWidth() - v.getCompoundPaddingLeft() - v.getCompoundPaddingRight();
        if (w <= 0) return;
        float x0 = 0, x1 = w;
        Layout l = v.getLayout();
        if (l != null && l.getLineCount() > 0) {
            x0 = Float.MAX_VALUE;
            x1 = -Float.MAX_VALUE;
            for (int i = 0; i < l.getLineCount(); i++) {
                x0 = Math.min(x0, l.getLineLeft(i));
                x1 = Math.max(x1, l.getLineRight(i));
            }
            if (x1 <= x0) return;
        }
        if (x0 == last[0] && x1 == last[1]) return;
        last[0] = x0;
        last[1] = x1;
        v.getPaint().setShader(new LinearGradient(x0, 0, x1, 0, fg, accent, Shader.TileMode.CLAMP));
        v.invalidate();
    }

    static void open(View v, int motion) {
        v.animate().cancel();
        v.setAlpha(1);
        v.setTranslationX(0);
        v.setTranslationY(0);
        v.setScaleX(1);
        v.setScaleY(1);
        if (motion == 3 || !ValueAnimator.areAnimatorsEnabled()) return;
        switch (motion) {
            case 0:
                v.setAlpha(0);
                v.setTranslationY(40 * v.getResources().getDisplayMetrics().density);
                v.animate().alpha(1).translationY(0).setDuration(120).setInterpolator(DECEL).start();
                break;
            case 1:
                v.setAlpha(0);
                v.animate().alpha(1).setDuration(120).setInterpolator(null).start();
                break;
            case 2:
                v.resetPivot();
                v.setAlpha(0);
                v.setScaleX(.94f);
                v.setScaleY(.94f);
                v.animate().alpha(1).scaleX(1).scaleY(1).setDuration(140).setInterpolator(DECEL).start();
                break;
            default:
                break;
        }
    }
}
