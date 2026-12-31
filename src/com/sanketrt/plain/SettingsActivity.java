package com.sanketrt.plain;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends Activity {
    private Prefs p;
    private Ui s;
    private LinearLayout col;
    private int scroll;
    private ScrollView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        String open = b == null ? getIntent().getStringExtra("open") : null;
        new Thread(() -> {
            if (Apps.all.isEmpty()) Apps.load(getApplicationContext());
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                draw();
                if ("distracting".equals(open)) choose("Distracting apps", "distracting");
            });
        }).start();
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        if (view != null) scroll = view.getScrollY();
        s = new Ui(this, p);
        s.bars(this);
        view = new ScrollView(this);
        view.setBackgroundColor(s.bg);
        view.setVerticalScrollBarEnabled(false);
        view.setClipToPadding(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(s.dp(28), s.dp(24), s.dp(28), s.dp(40));
        view.addView(col);
        view.setOnApplyWindowInsetsListener((v, w) -> {
            Insets i = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        rows();
        setContentView(view);
        ScrollView now = view;
        now.post(() -> now.scrollTo(0, scroll));
    }

    private void rows() {
        col.addView(s.text("Plain", 32, s.fg));
        RoleManager roles = getSystemService(RoleManager.class);
        if (!roles.isRoleHeld(RoleManager.ROLE_HOME)) row("Set as home app", "Off", () -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));

        head("Look");
        pick("Theme", "theme", 0, Ui.THEMES);
        pick("Font", "font", 0, Ui.FONTS);
        pick("Text size", "size", 1, Ui.SIZES);
        pick("Alignment", "align", 0, "Left", "Centre", "Right");
        pick("App position", "place", 1, "Top", "Middle", "Bottom");

        head("Home screen");
        flip("Clock", "clock", true);
        flip("Date", "date", true);
        flip("Today's one thing", "notes", true);
        flip("Battery", "battery", false);
        flip("Status bar", "status", true);

        head("Search");
        flip("Open keyboard straight away", "keyboard", true);
        flip("Open the app when one match is left", "auto", true);

        head("Gestures");
        gesture("Swipe left", "left", "Camera");
        gesture("Swipe right", "right", "Phone");
        row("Double tap to lock", state(LockService.live != null), () -> {
            if (LockService.live != null) { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return; }
            s.dialog("Double tap to lock").setMessage("Android only allows this through an accessibility service. Plain uses it to turn the screen off and open notifications. It cannot read your screen.\n\nSome banking apps refuse to run while a sideloaded app has this on. If that happens, turn it off.")
                .setPositiveButton("Continue", (d, w) -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel", null).show();
        });

        head("Focus");
        row("Distracting apps", count("distracting"), () -> choose("Distracting apps", "distracting"));
        pick("Pause before opening them", "wait", 1, "5 seconds", "10 seconds", "20 seconds", "30 seconds");
        boolean allowed = Usage.allowed(this);
        row("Screen time on home", state(allowed && p.on("usage", false)), () -> {
            if (!allowed) {
                p.put("usage", true);
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } else {
                p.put("usage", !p.on("usage", false));
                draw();
            }
        });

        head("Apps");
        row("Hidden apps", count("hidden"), () -> choose("Hidden apps", "hidden"));

        TextView version = s.text("Version " + version(), 14, s.dim);
        version.setPadding(0, s.dp(32), 0, 0);
        col.addView(version);
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "unknown";
        }
    }

    private String state(boolean on) { return on ? "On" : "Off"; }
    private String count(String set) {
        int n = p.sp.getStringSet(set, java.util.Set.of()).size();
        return n == 0 ? "None" : String.valueOf(n);
    }

    private void head(String t) {
        TextView v = s.text(t, 14, s.dim);
        v.setPadding(0, s.dp(32), 0, s.dp(6));
        v.setAccessibilityHeading(true);
        col.addView(v);
    }

    private void row(String title, String value, Runnable act) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(s.dp(52));
        r.addView(s.text(title, 18, s.fg), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView v = s.line(value, 16, s.dim);
        v.setPadding(s.dp(16), 0, 0, 0);
        v.setMaxWidth(s.dp(170));
        r.addView(v);
        r.setOnClickListener(x -> act.run());
        col.addView(r);
    }

    private void flip(String title, String key, boolean def) {
        row(title, state(p.on(key, def)), () -> { p.put(key, !p.on(key, def)); draw(); });
    }

    private void pick(String title, String key, int def, String... names) {
        row(title, names[p.num(key, def)], () -> s.dialog(title).setSingleChoiceItems(names, p.num(key, def), (d, i) -> { p.put(key, i); d.dismiss(); draw(); }).show());
    }

    private void gesture(String title, String key, String def) {
        String now = p.str(key);
        String label = now.isEmpty() ? def : now.equals("none") ? "Nothing" : Apps.label(p, now);
        row(title, label, () -> {
            List<String> names = new ArrayList<>(List.of(def, "Nothing"));
            List<Apps.App> apps = Apps.all;
            for (Apps.App a : apps) names.add(a.label);
            s.dialog(title).setItems(names.toArray(new String[0]), (d, i) -> {
                p.put(key, i == 0 ? "" : i == 1 ? "none" : apps.get(i - 2).key);
                draw();
            }).show();
        });
    }

    private void choose(String title, String set) {
        List<Apps.App> apps = Apps.all;
        String[] names = new String[apps.size()];
        boolean[] on = new boolean[apps.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = apps.get(i).label;
            on[i] = p.has(set, apps.get(i).key);
        }
        s.dialog(title).setMultiChoiceItems(names, on, (d, i, v) -> p.mark(set, apps.get(i).key, v)).setPositiveButton("Done", null).setOnDismissListener(d -> draw()).show();
    }
}
