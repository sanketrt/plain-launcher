package com.sanketrt.plain;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.MediaStore;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class Apps {
    static final class App {
        String key, label, pkg;
        Match.Name name;
        int score, opens;

        App(String key, String label) {
            this.key = key;
            this.label = label;
            pkg = pkg(key);
            name = new Match.Name(label);
        }
    }

    static volatile List<App> all = List.of();

    static void remembered(Prefs p) {
        if (!all.isEmpty()) return;
        List<App> out = new ArrayList<>();
        for (String s : p.str("apps").split("\n")) {
            int at = s.indexOf('\t');
            if (at > 0) out.add(new App(s.substring(0, at), s.substring(at + 1)));
        }
        all = out;
    }

    static List<App> load(Context c) {
        LauncherApps la = c.getSystemService(LauncherApps.class);
        UserManager um = c.getSystemService(UserManager.class);
        Prefs p = new Prefs(c);
        List<App> out = new ArrayList<>();
        for (UserHandle u : la.getProfiles()) {
            long serial = um.getSerialNumberForUser(u);
            for (LauncherActivityInfo i : la.getActivityList(null, u)) {
                String key = i.getComponentName().flattenToString() + "|" + serial;
                String custom = p.str("name_" + key);
                out.add(new App(key, custom.isEmpty() ? c.getPackageManager().getUserBadgedLabel(i.getLabel(), u).toString() : custom));
            }
        }
        Collator col = Collator.getInstance();
        out.sort((x, y) -> col.compare(x.label, y.label));
        List<String> home = p.home(0);
        home.addAll(p.home(1));
        for (App a : out) if (home.contains(a.key)) p.sp.edit().putString("lbl_" + a.key, a.label).apply();
        StringBuilder b = new StringBuilder();
        for (App a : out) b.append(a.key).append('\t').append(a.label.replace('\n', ' ')).append('\n');
        if (!b.toString().equals(p.str("apps"))) p.sp.edit().putString("apps", b.toString()).apply();
        return all = out;
    }

    static App find(String key) {
        for (App a : all) if (a.key.equals(key)) return a;
        return null;
    }

    static String label(Prefs p, String key) {
        App a = find(key);
        return a != null ? a.label : p.str("lbl_" + key);
    }

    static String pkg(String key) { return key.substring(0, key.indexOf('/')); }
    static ComponentName component(String key) { return ComponentName.unflattenFromString(key.substring(0, key.lastIndexOf('|'))); }
    static UserHandle user(Context c, String key) {
        return c.getSystemService(UserManager.class).getUserForSerialNumber(Long.parseLong(key.substring(key.lastIndexOf('|') + 1)));
    }

    static List<App> search(Prefs p, String q) {
        List<App> out = new ArrayList<>();
        Match.Name n = new Match.Name(q);
        Set<String> hidden = p.sp.getStringSet("hidden", Set.of());
        for (App a : all) {
            if (hidden.contains(a.key) || (a.score = Match.score(a.name, n)) == 0) continue;
            a.opens = p.num("n_" + a.key, 0);
            out.add(a);
        }
        if (!n.full.isEmpty()) out.sort((x, y) -> x.score != y.score ? y.score - x.score : y.opens - x.opens);
        return out;
    }

    static List<String> defaults(Context c) {
        Intent[] wanted = {new Intent(Intent.ACTION_DIAL), new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)};
        List<String> keys = new ArrayList<>();
        for (Intent i : wanted) {
            ResolveInfo r = c.getPackageManager().resolveActivity(i, 0);
            if (r == null) continue;
            for (App a : all) if (a.pkg.equals(r.activityInfo.packageName)) {
                if (!keys.contains(a.key)) keys.add(a.key);
                break;
            }
        }
        return keys;
    }
}
