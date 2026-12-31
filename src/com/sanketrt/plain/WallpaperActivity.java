package com.sanketrt.plain;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WallpaperActivity extends Activity {
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Prefs p;
    private Ui s;
    private FrameLayout preview;
    private ImageView image;
    private TextView title;
    private LinearLayout actions;
    private Bitmap chosen;
    private int request, width, height;
    private boolean saving;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        s = new Ui(this, p);
        s.bars(this);
        Rect screen = getWindowManager().getMaximumWindowMetrics().getBounds();
        width = Math.min(screen.width(), screen.height());
        height = Math.max(screen.width(), screen.height());

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(s.dp(20), s.dp(24), s.dp(20), s.dp(40));
        TextView head = s.text("Wallpaper", 32, s.fg);
        head.setPadding(s.dp(8), 0, 0, s.dp(12));
        col.addView(head);
        TextView own = s.text("Use your own photo", 18, s.fg);
        own.setPadding(s.dp(8), s.dp(14), s.dp(8), s.dp(14));
        own.setOnClickListener(v -> {
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 1);
            } catch (RuntimeException e) {
                toast("No app can pick photos");
            }
        });
        col.addView(own);
        LinearLayout row = null;
        for (int i = 0; i < Art.NAMES.length; i++) {
            if (i % 3 == 0) col.addView(row = new LinearLayout(this));
            row.addView(tile(i), new LinearLayout.LayoutParams(0, WRAP, 1));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(col);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(s.bg);
        root.addView(scroll);
        root.addView(buildPreview(), new FrameLayout.LayoutParams(MATCH, MATCH));
        root.setOnApplyWindowInsetsListener((v, w) -> {
            Insets i = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            scroll.setPadding(i.left, i.top, i.right, i.bottom);
            actions.setPadding(s.dp(20), s.dp(12), s.dp(20), i.bottom + s.dp(12));
            return WindowInsets.CONSUMED;
        });
        setContentView(root);
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    private View tile(int id) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(s.dp(6), s.dp(6), s.dp(6), s.dp(10));
        ImageView v = new ImageView(this);
        v.setBackgroundColor(0xFF1A1A1A);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        t.addView(v, new LinearLayout.LayoutParams(MATCH, s.dp(200)));
        TextView name = s.line(Art.NAMES[id], 14, s.dim);
        name.setPadding(0, s.dp(6), 0, 0);
        t.addView(name);
        t.setOnClickListener(x -> show(Art.NAMES[id], () -> draw(id, width, height)));
        worker.execute(() -> {
            Bitmap b = draw(id, 270, 270 * height / width);
            runOnUiThread(() -> v.setImageBitmap(b));
        });
        return t;
    }

    private static Bitmap draw(int id, int w, int h) {
        return Bitmap.createBitmap(Art.render(id, w, h), w, h, Bitmap.Config.ARGB_8888);
    }

    private View buildPreview() {
        preview = new FrameLayout(this);
        preview.setBackgroundColor(0xFF000000);
        preview.setClickable(true);
        preview.setVisibility(View.GONE);
        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.addView(image, new FrameLayout.LayoutParams(MATCH, MATCH));
        actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setBackgroundColor(0xB3000000);
        title = s.line("", 14, 0xFFD0D0D0);
        title.setGravity(Gravity.CENTER);
        actions.addView(title);
        LinearLayout row = new LinearLayout(this);
        int home = WallpaperManager.FLAG_SYSTEM, lock = WallpaperManager.FLAG_LOCK;
        String[] names = {"Home", "Lock", "Both"};
        int[] where = {home, lock, home | lock};
        for (int i = 0; i < 3; i++) {
            int flags = where[i];
            TextView t = s.line(names[i], 20, 0xFFFFFFFF);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, s.dp(14), 0, s.dp(14));
            t.setOnClickListener(v -> save(flags));
            row.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1));
        }
        actions.addView(row);
        preview.addView(actions, new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM));
        return preview;
    }

    private void show(String name, Callable<Bitmap> make) {
        int mine = ++request;
        chosen = null;
        image.setImageBitmap(null);
        title.setText("Loading");
        preview.setVisibility(View.VISIBLE);
        worker.execute(() -> {
            Bitmap b;
            try {
                b = make.call();
            } catch (Exception e) {
                b = null;
            }
            Bitmap done = b;
            runOnUiThread(() -> {
                if (mine != request || isDestroyed()) return;
                if (done == null) {
                    hide();
                    toast("Couldn't open that picture");
                    return;
                }
                chosen = done;
                image.setImageBitmap(done);
                title.setText("Set " + name + " on");
            });
        });
    }

    private void hide() {
        request++;
        chosen = null;
        image.setImageBitmap(null);
        preview.setVisibility(View.GONE);
    }

    private void save(int flags) {
        if (chosen == null || saving) return;
        saving = true;
        title.setText("Setting");
        Bitmap b = chosen;
        worker.execute(() -> {
            boolean ok;
            try {
                ok = getSystemService(WallpaperManager.class).setBitmap(b, null, true, flags) != 0;
            } catch (IOException | RuntimeException e) {
                ok = false;
            }
            boolean done = ok;
            if (done && (flags & WallpaperManager.FLAG_SYSTEM) != 0) p.put("theme", 3);
            runOnUiThread(() -> {
                saving = false;
                toast(done ? "Wallpaper set" : "Couldn't set the wallpaper");
                if (done) finish(); else title.setText("Try again");
            });
        });
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result == RESULT_OK && data != null && data.getData() != null) show("photo", () -> photo(data.getData()));
    }

    private Bitmap photo(Uri uri) throws IOException {
        Bitmap in = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), uri), (d, info, src) -> {
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            float k = cover(info.getSize().getWidth(), info.getSize().getHeight());
            if (k < 1) d.setTargetSize((int) Math.ceil(info.getSize().getWidth() * k), (int) Math.ceil(info.getSize().getHeight() * k));
        });
        float k = cover(in.getWidth(), in.getHeight());
        Matrix m = new Matrix();
        m.setScale(k, k);
        m.postTranslate((width - in.getWidth() * k) / 2, (height - in.getHeight() * k) / 2);
        Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(in, m, new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    private float cover(int w, int h) { return Math.max((float) width / w, (float) height / h); }

    @Override public void onBackPressed() {
        if (saving) return;
        if (preview.getVisibility() == View.VISIBLE) hide(); else super.onBackPressed();
    }

    private void toast(String m) { Toast.makeText(getApplicationContext(), m, Toast.LENGTH_SHORT).show(); }
}
