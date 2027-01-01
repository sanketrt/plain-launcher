package com.sanketrt.plain;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.app.role.RoleManager;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends Activity {
    private Prefs p;
    private Ui s;
    private LinearLayout col;
    private int scroll;
    private ScrollView view;
    private int page;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        page = b != null ? b.getInt("page") : Math.max(0, List.of("", "look", "apps").indexOf(String.valueOf(getIntent().getStringExtra("open"))));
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
        view.setVerticalScrollBarEnabled(false);
        view.setClipToPadding(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(s.dp(28), s.dp(24), s.dp(28), s.dp(40));
        view.addView(col);
        LinearLayout frame = new LinearLayout(this);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setBackgroundColor(s.bg);
        frame.setOnApplyWindowInsetsListener((v, w) -> {
            Insets i = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left, i.top, i.right, 0);
            col.setPadding(s.dp(28), s.dp(24), s.dp(28), i.bottom + s.dp(40));
            return WindowInsets.CONSUMED;
        });
        if (page == 1) {
            frame.addView(sample());
            View rule = new View(this);
            rule.setBackgroundColor(s.fg & 0xFFFFFF | 0x33000000);
            frame.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dp(1)));
            lookRows();
        } else if (page == 2) slotRows();
        else rows();
        frame.addView(view, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(frame);
        ScrollView now = view;
        now.post(() -> now.scrollTo(0, scroll));
    }

    private void rows() {
        col.addView(s.text("Plain", 32, s.fg));
        RoleManager roles = getSystemService(RoleManager.class);
        if (!roles.isRoleHeld(RoleManager.ROLE_HOME)) row("Set as home app", "Off", () -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));

        head("Look");
        row("Appearance", Palette.NAMES[p.num("palette", 0)], () -> turn(1));
        row("Wallpaper", "Choose", () -> startActivity(new Intent(this, WallpaperActivity.class)));

        head("Home screen");
        row("Home apps", p.home(0).size() + p.home(1).size() + " of " + 2 * Slots.MAX, () -> turn(2));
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
        boolean locks = LockAdmin.on(this);
        row("Double tap to lock", state(locks), () -> {
            if (locks) {
                LockAdmin.off(this);
                col.postDelayed(this::draw, 400);
                return;
            }
            s.dialog("Double tap to lock").setMessage("Android will ask you to make Plain a device admin. Plain only uses it to lock the screen.\n\nAfter locking this way, Android asks for your PIN, pattern or password instead of your fingerprint or face.\n\nTurn this off before uninstalling Plain.")
                .setPositiveButton("Continue", (d, w) -> {
                    try {
                        startActivityForResult(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, LockAdmin.name(this)).putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(getResources().getIdentifier("lock_about", "string", getPackageName()))), 2);
                    } catch (RuntimeException e) {
                        toast("This phone doesn't allow it");
                    }
                }).setNegativeButton("Cancel", null).show();
        });
        row("Unlock methods", "Phone settings", () -> startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)));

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

    private void lookRows() {
        head("Colour");
        pick("Theme", "theme", 0, Ui.THEMES);
        pick("Palette", "palette", 0, Palette.NAMES);
        colour("Text colour", "cText");
        colour("Accent colour", "cAccent");
        if (!s.wallpaper) colour("Background colour", "cBg");
        if (s.wallpaper) pick("Darken wallpaper", "scrim", 1, "Off", "Light", "Medium", "Strong");

        head("Clock and date");
        pick("Clock style", "clockStyle", 0, ClockStyles.NAMES);
        pick("Clock size", "clockSize", 1, Ui.CLOCK_SIZES);
        font("Clock font", "clockFont", -1);
        flip("Seconds", "seconds", false);
        pick("Hours", "hours", 0, "Follow system", "12-hour", "24-hour");
        pick("Date", "dateFormat", 0, ClockText.DATES);

        head("Text");
        font("Font", "font", 0);
        row("Your own font", Ui.ownFont(this).exists() ? "Replace" : "Add", () -> {
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1);
            } catch (RuntimeException e) {
                toast("No app can pick files");
            }
        });
        pick("Weight", "weight", 0, Ui.WEIGHTS);
        pick("Text size", "size", 1, Ui.SIZES);
        pick("Letter spacing", "spacing", 1, Ui.SPACINGS);
        pick("Letter case", "case", 0, Ui.CASES);

        head("Effects");
        pick("Text effect", "effect", 0, Effects.TEXT);
        pick("App list opens with", "motion", 0, Effects.MOTION);

        head("Layout");
        pick("Alignment", "align", 0, "Left", "Centre", "Right");
        pick("App position", "place", 1, "Top", "Middle", "Bottom");

        head("Start over");
        row("Reset appearance", "", () -> s.dialog("Reset appearance?").setMessage("Colours, fonts, clock and effects go back to how they started. Your apps stay as they are.")
            .setPositiveButton("Reset", (d, w) -> { p.reset(Ui.LOOK); draw(); }).setNegativeButton("Cancel", null).show());
    }

    private void slotRows() {
        col.addView(s.text("Home apps", 32, s.fg));
        TextView about = s.text("Tap a slot to choose its app. Picking an app that is already on home swaps the two.", 14, s.dim);
        about.setPadding(0, s.dp(8), 0, 0);
        col.addView(about);
        for (int side = 0; side < 2; side++) {
            head(side == 0 ? "Left side" : "Right side");
            List<String> keys = p.home(side);
            for (int i = 0; i < Slots.MAX; i++) {
                int where = side, at = i;
                String label = i < keys.size() ? Apps.label(p, keys.get(i)) : "Choose";
                row(String.valueOf(i + 1), label.isEmpty() ? "Not installed" : label, () -> slot(where, at));
            }
        }
    }

    private void slot(int side, int at) {
        List<String> left = p.home(0), right = p.home(1), keys = side == 0 ? left : right;
        List<Apps.App> apps = new ArrayList<>();
        for (Apps.App a : Apps.all) if (!p.has("hidden", a.key)) apps.add(a);
        String[] names = new String[apps.size()];
        int now = -1;
        for (int i = 0; i < names.length; i++) {
            String key = apps.get(i).key;
            names[i] = apps.get(i).label + (left.contains(key) || right.contains(key) ? "  (on home)" : "");
            if (at < keys.size() && key.equals(keys.get(at))) now = i;
        }
        AlertDialog.Builder b = s.dialog((side == 0 ? "Left " : "Right ") + (at + 1)).setSingleChoiceItems(names, now, (d, i) -> {
            Slots.put(left, right, side, at, apps.get(i).key);
            keep(left, right);
            d.dismiss();
        }).setNegativeButton("Cancel", null);
        if (at < keys.size()) b.setNeutralButton("Remove", (d, w) -> {
            keys.remove(at);
            keep(left, right);
        });
        b.show();
    }

    private void keep(List<String> left, List<String> right) {
        for (List<String> l : List.of(left, right)) for (String key : l) p.put("lbl_" + key, Apps.label(p, key));
        p.home(0, left);
        p.home(1, right);
        draw();
    }

    private View sample() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(s.align());
        box.setPadding(s.dp(28), s.dp(20), s.dp(28), s.dp(16));
        box.setBackgroundColor(s.wallpaper ? 0xFF2B3440 : s.bg);
        if (p.on("clock", true)) box.addView(s.clock(), wrap());
        if (p.on("date", true)) box.addView(s.decorate(s.line(s.date(), 18, s.fg)), wrap());
        TextView app = s.decorate(s.line(s.cased("Messages"), 26, s.fg));
        app.setPadding(0, s.dp(10), 0, 0);
        box.addView(app, wrap());
        return box;
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void turn(int to) {
        page = to;
        scroll = 0;
        view = null;
        draw();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("page", page);
    }

    @Override public void onBackPressed() {
        if (page != 0) turn(0); else super.onBackPressed();
    }

    private void font(String title, String key, int def) {
        List<String> names = new ArrayList<>(List.of(Ui.FONTS));
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < Ui.FONTS.length; i++) ids.add(i);
        if (def < 0) {
            names.add(0, "Same as text");
            ids.add(0, -1);
        }
        if (Ui.ownFont(this).exists()) {
            names.add("Your own");
            ids.add(Ui.OWN);
        }
        int at = Math.max(0, ids.indexOf(p.num(key, def)));
        row(title, names.get(at), () -> s.dialog(title).setSingleChoiceItems(names.toArray(new String[0]), at, (d, i) -> { p.put(key, ids.get(i)); d.dismiss(); draw(); }).show());
    }

    private void colour(String title, String key) {
        int now = p.num(key, 0);
        row(title, now == 0 ? "From palette" : Palette.hex(now), () -> {
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(6);
            grid.setPadding(s.dp(16), s.dp(12), s.dp(16), 0);
            AlertDialog d = s.dialog(title).setView(grid)
                .setPositiveButton("From palette", (x, w) -> { p.put(key, 0); draw(); })
                .setNeutralButton("Enter code", (x, w) -> s.ask(title, now == 0 ? "" : Palette.hex(now), "#FFB000", t -> {
                    int c = Palette.parse(t);
                    if (c == 0) toast("Use a code like #FFB000");
                    else { p.put(key, c); draw(); }
                })).setNegativeButton("Cancel", null).create();
            for (int c : Palette.SWATCHES) {
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(c);
                dot.setStroke(s.dp(c == now ? 3 : 1), c == now ? s.accent : 0xFF808080);
                View v = new View(this);
                v.setBackground(new InsetDrawable(dot, s.dp(5)));
                v.setContentDescription(Palette.hex(c));
                v.setOnClickListener(x -> { p.put(key, c); d.dismiss(); draw(); });
                GridLayout.LayoutParams at = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
                at.width = 0;
                at.height = s.dp(48);
                grid.addView(v, at);
            }
            d.show();
        });
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != 1 || result != RESULT_OK || data == null || data.getData() == null) return;
        File tmp = new File(getFilesDir(), "font.new");
        new Thread(() -> {
            boolean ok = false;
            try (InputStream in = getContentResolver().openInputStream(data.getData()); OutputStream out = new FileOutputStream(tmp)) {
                byte[] buf = new byte[65536];
                int n, total = 0;
                while ((n = in.read(buf)) > 0 && (total += n) <= 20 << 20) out.write(buf, 0, n);
                ok = n <= 0;
            } catch (IOException | RuntimeException e) {
                ok = false;
            }
            try {
                ok = ok && new Typeface.Builder(tmp).build() != null && tmp.renameTo(Ui.ownFont(this));
            } catch (RuntimeException e) {
                ok = false;
            }
            tmp.delete();
            boolean done = ok;
            if (done) p.put("font", Ui.OWN);
            runOnUiThread(() -> {
                toast(done ? "Font added" : "That isn't a font Plain can use. Pick a .ttf or .otf file.");
                if (!isDestroyed()) draw();
            });
        }).start();
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }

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
        TextView v = s.text(t, 14, s.accent);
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
