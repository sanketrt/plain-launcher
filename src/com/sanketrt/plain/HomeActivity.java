package com.sanketrt.plain;

import android.app.Activity;
import android.app.SearchManager;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.LauncherApps;
import android.graphics.Insets;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends Activity implements SwipeLayout.Listener {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Prefs p;
    private Ui s;
    private int rev = -1;
    private FrameLayout root;
    private SwipeLayout home;
    private LinearLayout homeApps, drawer, pause;
    private TextView date, info, note, hint;
    private EditText search;
    private ListView list;
    private List<Apps.App> shown = List.of();
    private Tally usage;
    private Runnable tick;
    private boolean leaving;

    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refresh(); }
    };

    private final LauncherApps.Callback changes = new LauncherApps.Callback() {
        @Override public void onPackageRemoved(String pkg, UserHandle u) { reload(); }
        @Override public void onPackageAdded(String pkg, UserHandle u) { reload(); }
        @Override public void onPackageChanged(String pkg, UserHandle u) { reload(); }
        @Override public void onPackagesAvailable(String[] pkgs, UserHandle u, boolean r) { reload(); }
        @Override public void onPackagesUnavailable(String[] pkgs, UserHandle u, boolean r) { reload(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        getSystemService(LauncherApps.class).registerCallback(changes, ui);
        build();
        reload();
        RoleManager roles = getSystemService(RoleManager.class);
        if (!p.on("asked", false) && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
            p.put("asked", true);
            rev = Prefs.rev;
            startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), 1);
        }
    }

    @Override protected void onDestroy() {
        getSystemService(LauncherApps.class).unregisterCallback(changes);
        ui.removeCallbacksAndMessages(null);
        worker.shutdown();
        super.onDestroy();
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(clock, f);
    }

    @Override protected void onStop() {
        unregisterReceiver(clock);
        closeAll();
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        if (rev != Prefs.rev) {
            build();
            reload();
        }
        refresh();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        closeAll();
    }

    @Override public void onBackPressed() { closeAll(); }

    private void reload() {
        if (worker.isShutdown()) return;
        worker.execute(() -> {
            Apps.load(getApplicationContext());
            ui.post(() -> {
                if (!p.sp.contains("home") && !Apps.all.isEmpty()) {
                    p.home(0, Apps.defaults(this));
                    rev = Prefs.rev;
                }
                fillHome();
                filter(false);
            });
        });
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void build() {
        rev = Prefs.rev;
        if (s != null) s.dismiss();
        stopPause();
        s = new Ui(this, p);
        s.bars(this);
        if (p.on("status", true)) getWindow().getInsetsController().show(WindowInsets.Type.statusBars());
        else getWindow().getInsetsController().hide(WindowInsets.Type.statusBars());
        root = new FrameLayout(this);
        root.setBackgroundColor(s.wallpaper ? new int[]{0, 0x33000000, 0x66000000, 0x99000000}[p.num("scrim", 1)] : s.bg);
        home = new SwipeLayout(this, this);
        home.addView(buildHome());
        drawer = buildDrawer();
        pause = column();
        pause.setGravity(Gravity.CENTER);
        pause.setBackgroundColor(s.bg);
        pause.setClickable(true);
        drawer.setVisibility(View.GONE);
        pause.setVisibility(View.GONE);
        root.addView(home);
        root.addView(drawer);
        root.addView(pause);
        root.setOnApplyWindowInsetsListener((v, w) -> {
            Insets bars = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets all = Insets.max(bars, w.getInsets(WindowInsets.Type.ime()));
            home.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            pause.setPadding(s.dp(32), bars.top, s.dp(32), bars.bottom);
            drawer.setPadding(all.left, all.top, all.right, all.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(root);
        fillHome();
        refresh();
    }

    private View buildHome() {
        LinearLayout col = column();
        col.setPadding(s.dp(28), s.dp(40), s.dp(28), s.dp(28));
        col.setGravity(s.align());
        if (p.on("clock", true)) {
            View t = s.clock();
            t.setOnClickListener(v -> open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
            t.setOnLongClickListener(v -> { focusMenu(); return true; });
            col.addView(t, wrap());
        }
        date = null;
        if (p.on("date", true)) {
            TextView d = date = s.decorate(s.text(s.date(), 18, s.fg));
            d.setGravity(s.align());
            d.setPadding(0, s.dp(6), 0, s.dp(6));
            d.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(String.valueOf(System.currentTimeMillis())).build())));
            col.addView(d, wrap());
        }
        info = s.line("", 14, s.dim);
        info.setPadding(0, s.dp(2), 0, s.dp(6));
        info.setOnClickListener(v -> { if (p.focusLeft() > 0) focusMenu(); });
        col.addView(info, wrap());
        note = s.text("", 16, s.dim);
        note.setMaxLines(2);
        note.setGravity(s.align());
        note.setPadding(0, s.dp(10), 0, s.dp(10));
        note.setVisibility(p.on("notes", true) ? View.VISIBLE : View.GONE);
        note.setOnClickListener(v -> s.ask("What matters today?", p.note(), "One thing", x -> { p.note(x); refresh(); }));
        col.addView(note, wrap());
        homeApps = new LinearLayout(this);
        homeApps.setBaselineAligned(false);
        col.addView(homeApps, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        hint = s.text("Swipe up for apps. Hold for options.", 14, s.dim);
        hint.setVisibility(p.on("learned", false) ? View.GONE : View.VISIBLE);
        col.addView(hint, wrap());
        return col;
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void fillHome() {
        homeApps.removeAllViews();
        int vertical = new int[]{Gravity.TOP, Gravity.CENTER_VERTICAL, Gravity.BOTTOM}[p.num("place", 1)];
        boolean two = !p.home(1).isEmpty();
        for (int side = 0; side < (two ? 2 : 1); side++) {
            LinearLayout col = column();
            col.setGravity(vertical | (!two ? s.align() : side == 0 ? Gravity.START : Gravity.END));
            if (two) col.setPadding(side == 0 ? 0 : s.dp(8), 0, side == 0 ? s.dp(8) : 0, 0);
            for (String key : p.home(side)) {
                String label = Apps.label(p, key);
                if (label.isEmpty() || !Apps.all.isEmpty() && Apps.find(key) == null) continue;
                TextView t = s.decorate(s.line(s.cased(label), two ? 22 : 26, s.fg));
                t.setPadding(0, s.dp(9), 0, s.dp(9));
                t.setOnClickListener(v -> launch(key));
                t.setOnLongClickListener(v -> { appMenu(key, true); return true; });
                col.addView(t, wrap());
            }
            homeApps.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
    }

    private void refresh() {
        showInfo();
        if (date != null && !s.date().contentEquals(date.getText())) date.setText(s.date());
        String n = p.note();
        note.setText(n.isEmpty() ? "What matters today?" : n);
        note.setTextColor(n.isEmpty() ? s.dim : s.fg);
        if (!worker.isShutdown() && Usage.allowed(this)) worker.execute(() -> {
            Tally t = Usage.today(getApplicationContext());
            ui.post(() -> { usage = t; showInfo(); });
        });
    }

    private void showInfo() {
        List<String> bits = new ArrayList<>();
        long left = p.focusLeft();
        if (left > 0) bits.add("Focus: " + (left + 59999) / 60000 + "m left");
        if (p.on("usage", false) && usage != null) bits.add(Tally.text(usage.total(getPackageName())) + " on phone");
        if (p.on("battery", false)) bits.add(getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%");
        info.setText(String.join("  ·  ", bits));
        info.setVisibility(bits.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private LinearLayout buildDrawer() {
        LinearLayout col = column();
        col.setBackgroundColor(s.wallpaper ? s.bg & 0xFFFFFF | 0xE6000000 : s.bg);
        col.setClickable(true);
        search = s.style(new EditText(this), 26, s.fg);
        search.setBackground(null);
        search.setHint("Search");
        search.setHintTextColor(s.dim);
        search.setSingleLine();
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        search.setPadding(s.dp(28), s.dp(24), s.dp(28), s.dp(16));
        search.setOnEditorActionListener((v, id, e) -> { pick(0); return true; });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int at, int before, int count) { filter(count > before); }
            @Override public void afterTextChanged(Editable e) {}
        });
        col.addView(search);
        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(rows);
        list.setOnItemClickListener((l, v, i, id) -> pick(i));
        list.setOnItemLongClickListener((l, v, i, id) -> {
            if (i < shown.size()) appMenu(shown.get(i).key, false);
            return true;
        });
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int state) { if (state == SCROLL_STATE_TOUCH_SCROLL) keyboard(false); }
            @Override public void onScroll(AbsListView v, int a, int b, int c) {}
        });
        float[] from = {-1};
        list.setOnTouchListener((v, e) -> {
            boolean top = !list.canScrollVertically(-1);
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) from[0] = top ? e.getY() : -1;
            if (e.getActionMasked() == MotionEvent.ACTION_UP && from[0] >= 0 && top && e.getY() - from[0] > s.dp(90)) {
                from[0] = -1;
                closeAll();
            }
            return false;
        });
        col.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        return col;
    }

    private final BaseAdapter rows = new BaseAdapter() {
        @Override public int getCount() { return shown.isEmpty() && !query().isEmpty() ? 1 : shown.size(); }
        @Override public Object getItem(int i) { return i; }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View old, ViewGroup parent) {
            TextView t = s.line("", 22, s.fg);
            t.setPadding(s.dp(28), s.dp(11), s.dp(28), s.dp(11));
            t.setGravity(s.align());
            if (i >= shown.size()) t.setText("Search the web for “" + query() + "”");
            else {
                Apps.App a = shown.get(i);
                t.setText(s.cased(a.label));
                if (p.focusLeft() > 0 && p.has("distracting", a.key)) t.setTextColor(s.dim);
            }
            return t;
        }
    };

    private String query() { return search == null ? "" : search.getText().toString().trim(); }

    private void filter(boolean typed) {
        if (search == null || list == null) return;
        String q = query();
        shown = Apps.search(p, q);
        rows.notifyDataSetChanged();
        list.setSelection(0);
        if (!typed || leaving || q.isEmpty() || !p.on("auto", true) || drawer.getVisibility() != View.VISIBLE) return;
        int strong = 0;
        for (Apps.App a : shown) if (Match.score(a.label, q) >= Match.STRONG) strong++;
        if (strong == 1) pick(0);
    }

    private void pick(int i) {
        String q = query();
        if (i < shown.size()) launch(shown.get(i).key);
        else if (!q.isEmpty()) open(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q));
    }

    private void keyboard(boolean show) {
        if (show) {
            search.requestFocus();
            getWindow().getInsetsController().show(WindowInsets.Type.ime());
        } else getWindow().getInsetsController().hide(WindowInsets.Type.ime());
    }

    private void closeAll() {
        s.dismiss();
        stopPause();
        if (drawer.getVisibility() != View.VISIBLE) return;
        keyboard(false);
        drawer.setVisibility(View.GONE);
        search.setText("");
    }

    @Override public void up() {
        leaving = false;
        if (!p.on("learned", false)) {
            p.put("learned", true);
            rev = Prefs.rev;
            hint.setVisibility(View.GONE);
        }
        filter(false);
        drawer.setVisibility(View.VISIBLE);
        Effects.open(drawer, p.num("motion", 0));
        if (p.on("keyboard", true)) keyboard(true);
    }

    @SuppressWarnings({"WrongConstant", "PrivateApi"})
    @Override public void down() {
        try {
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(getSystemService("statusbar"));
        } catch (ReflectiveOperationException e) {
            toast("Swipe from the top edge for notifications");
        }
    }

    @Override public void left() { swipe("left", new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); }
    @Override public void right() { swipe("right", new Intent(Intent.ACTION_DIAL)); }

    private void swipe(String side, Intent fallback) {
        String key = p.str(side);
        if (key.isEmpty()) open(fallback);
        else if (!key.equals("none")) launch(key);
    }

    @Override public void hold() {
        home.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        String focus = p.focusLeft() > 0 ? "Focus session" : "Start focus session";
        s.dialog("Plain").setItems(new String[]{"Add app to home", "Add app to right side", "Wallpaper", "Appearance", focus, "Settings"}, (d, i) -> {
            if (i < 2) addToHome(i);
            else if (i == 2) startActivity(new Intent(this, WallpaperActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            else if (i == 4) focusMenu();
            else settings(i == 3 ? "look" : null);
        }).show();
    }

    private void settings(String page) {
        startActivity(new Intent(this, SettingsActivity.class).putExtra("open", page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private void addToHome(int side) {
        List<String> on = p.home(0);
        on.addAll(p.home(1));
        List<Apps.App> free = new ArrayList<>();
        for (Apps.App a : Apps.all) if (!on.contains(a.key) && !p.has("hidden", a.key)) free.add(a);
        s.dialog(side == 0 ? "Add app to home" : "Add app to right side").setItems(free.stream().map(a -> a.label).toArray(String[]::new), (d, i) -> addHome(side, free.get(i).key)).show();
    }

    private void addHome(int side, String key) {
        List<String> keys = p.home(side);
        if (keys.size() >= Prefs.MAX_HOME) {
            toast("Each side holds " + Prefs.MAX_HOME + " apps. Remove one first.");
            return;
        }
        List<String> other = p.home(1 - side);
        if (other.remove(key)) p.home(1 - side, other);
        keys.add(key);
        saveHome(side, keys);
    }

    private void saveHome(int side, List<String> keys) {
        p.home(side, keys);
        rev = Prefs.rev;
        reload();
    }

    private void focusMenu() {
        if (p.focusLeft() > 0) {
            s.dialog("Focus session").setMessage((p.focusLeft() + 59999) / 60000 + " minutes left. Distracting apps are closed until then.")
                .setPositiveButton("Keep going", null).setNegativeButton("End now", (d, w) -> { p.focus(0); refresh(); }).show();
            return;
        }
        if (p.sp.getStringSet("distracting", java.util.Set.of()).isEmpty()) {
            s.dialog("No distracting apps yet").setMessage("Choose which apps a focus session should block.")
                .setPositiveButton("Choose", (d, w) -> settings("distracting")).setNegativeButton("Cancel", null).show();
            return;
        }
        int[] mins = {25, 50, 90};
        s.dialog("Focus for").setItems(new String[]{"25 minutes", "50 minutes", "90 minutes"}, (d, i) -> { p.focus(mins[i]); refresh(); }).show();
    }

    private void appMenu(String key, boolean onHome) {
        List<String> names = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        int side = p.home(1).contains(key) ? 1 : 0;
        List<String> keys = p.home(side);
        int at = keys.indexOf(key);
        if (onHome && at > 0) { names.add("Move up"); acts.add(() -> { java.util.Collections.swap(keys, at, at - 1); saveHome(side, keys); }); }
        if (onHome && at >= 0 && at < keys.size() - 1) { names.add("Move down"); acts.add(() -> { java.util.Collections.swap(keys, at, at + 1); saveHome(side, keys); }); }
        if (at >= 0) {
            names.add(side == 0 ? "Move to right side" : "Move to left side");
            acts.add(() -> addHome(1 - side, key));
            names.add("Remove from home");
            acts.add(() -> { keys.remove(key); saveHome(side, keys); });
        } else {
            names.add("Add to home");
            acts.add(() -> addHome(0, key));
            names.add("Add to right side");
            acts.add(() -> addHome(1, key));
        }
        boolean bad = p.has("distracting", key);
        names.add(bad ? "Not distracting" : "Mark as distracting");
        acts.add(() -> { p.mark("distracting", key, !bad); rev = Prefs.rev; filter(false); });
        names.add("Rename");
        acts.add(() -> s.ask("Rename", Apps.label(p, key), "Leave empty for the original name", x -> { p.put("name_" + key, x); rev = Prefs.rev; reload(); }));
        names.add("Hide");
        acts.add(() -> { p.mark("hidden", key, true); keys.remove(key); saveHome(side, keys); toast("Hidden. Bring it back in Settings."); });
        names.add("App info");
        acts.add(() -> getSystemService(LauncherApps.class).startAppDetailsActivity(Apps.component(key), Apps.user(this, key), null, null));
        names.add("Uninstall");
        acts.add(() -> open(new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", Apps.pkg(key), null)).putExtra(Intent.EXTRA_USER, Apps.user(this, key))));
        s.dialog(Apps.label(p, key)).setItems(names.toArray(new String[0]), (d, i) -> acts.get(i).run()).show();
    }

    private void launch(String key) {
        if (p.has("distracting", key)) showPause(key);
        else start(key);
    }

    private void start(String key) {
        try {
            getSystemService(LauncherApps.class).startMainActivity(Apps.component(key), Apps.user(this, key), null, null);
            leaving = true;
            p.opened(key);
        } catch (RuntimeException e) {
            toast("Couldn't open " + Apps.label(p, key));
            reload();
        }
    }

    private void showPause(String key) {
        stopPause();
        keyboard(false);
        boolean focus = p.focusLeft() > 0;
        pause.removeAllViews();
        TextView name = s.line(Apps.label(p, key), 32, s.fg);
        TextView why = s.text("", 16, s.dim);
        why.setGravity(Gravity.CENTER);
        why.setPadding(0, s.dp(12), 0, s.dp(48));
        TextView go = s.text("", 22, s.dim), back = s.text("Not now", 22, s.fg);
        for (TextView t : new TextView[]{go, back}) t.setPadding(s.dp(24), s.dp(14), s.dp(24), s.dp(14));
        back.setOnClickListener(v -> closeAll());
        for (TextView t : new TextView[]{name, why, back, go}) pause.addView(t, wrap());
        pause.setVisibility(View.VISIBLE);
        if (focus) {
            String n = p.note();
            why.setText("Closed for " + (p.focusLeft() + 59999) / 60000 + " more minutes." + (n.isEmpty() ? "" : "\nToday: " + n));
            go.setVisibility(View.GONE);
            return;
        }
        int opens = p.opensToday(key);
        String text = opens == 0 ? "First time today" : "Opened " + opens + (opens == 1 ? " time" : " times") + " today";
        Long ms = usage == null ? null : usage.ms.get(Apps.pkg(key));
        why.setText(ms == null ? text : text + "  ·  " + Tally.text(ms));
        int[] left = {new int[]{5, 10, 20, 30}[p.num("wait", 1)]};
        tick = () -> {
            if (left[0] > 0) {
                go.setText("Open in " + left[0]--);
                ui.postDelayed(tick, 1000);
            } else {
                go.setText("Open");
                go.setTextColor(s.fg);
                go.setOnClickListener(v -> start(key));
            }
        };
        tick.run();
    }

    private void stopPause() {
        if (tick != null) ui.removeCallbacks(tick);
        tick = null;
        if (pause != null) pause.setVisibility(View.GONE);
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (RuntimeException e) {
            toast("No app can do that");
        }
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
