package os.osmium.camera;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CaptureRequest;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Size;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.OrientationEventListener;
import android.view.ScaleGestureDetector;
import android.view.TextureView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import os.osmium.ui.Skin;

/** Opens as a plain camera. The Pro button adds the controls; nothing else moves. */
public class MainActivity extends Activity implements Cam.Listener {
    private static final int WHITE = 0xFFF5F5F5, MUTE = 0xFFB0B0B0, CARD = 0xFF1C1C1C;
    private static final int ISO = 0, TIME = 1, EV = 2, WB = 3, FOCUS = 4;
    private static final String[] NAMES = {"ISO", "Shutter", "EV", "White", "Focus"};

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService disk = Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;
    private float dp;
    private Typeface plain, bold, dots;

    Cam cam;
    Cam.Lens lens;
    boolean video, pro, recording, busy, shown;
    private boolean ultra, secure, asked, forOther;
    private int timer, tilt, picked = -1;
    private long since;
    private Cam.Now now = new Cam.Now();
    private Uri target, last;
    private ParcelFileDescriptor file;

    private FrameLayout root, stage;
    TextureView view;
    private Over over;
    private LinearLayout top, chips, panel, cells;
    private View dialRow;
    Dial dial;
    private TextView flashText, timerText, clock, count, note, proButton, photoMode, videoMode, quality, auto;
    private final TextView[] values = new TextView[5];
    private ImageView thumb, flip, gridButton;
    Shutter shutter;
    private OrientationEventListener held;

    // ---------------------------------------------------------------- life

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("camera", MODE_PRIVATE);
        dp = getResources().getDisplayMetrics().density;
        plain = Typeface.createFromAsset(getAssets(), "geist-regular.ttf");
        bold = Typeface.createFromAsset(getAssets(), "geist-semibold.ttf");
        dots = Typeface.createFromAsset(getAssets(), "doto.ttf");
        String a = String.valueOf(getIntent().getAction());
        secure = a.endsWith("_SECURE");
        forOther = MediaStore.ACTION_IMAGE_CAPTURE.equals(a);
        video = MediaStore.INTENT_ACTION_VIDEO_CAMERA.equals(a);
        pro = prefs.getBoolean("pro", false) && !forOther;
        if (secure) try {
            Activity.class.getMethod("setShowWhenLocked", boolean.class).invoke(this, true);
        } catch (ReflectiveOperationException e) { /* opens after unlocking instead */ }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        build();
        cam = new Cam(this, this);
        lens = cam.first(false);
        cam.wish.flash = prefs.getInt("flash", 0);
        over.grid = prefs.getBoolean("grid", false);
        held = new OrientationEventListener(this) {
            @Override public void onOrientationChanged(int o) {
                if (o == ORIENTATION_UNKNOWN) return;
                int t = (o + 45) / 90 * 90 % 360;
                if (t == tilt || Math.abs((o - tilt + 540) % 360 - 180) < 55) return;
                tilt = t;
                turnIcons();
            }
        };
        refresh();
    }

    @Override protected void onResume() {
        super.onResume();
        shown = true;
        held.enable();
        if (allowed(Manifest.permission.CAMERA)) start();
        else if (!asked) {
            asked = true;
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 1);
        } else say("Allow the camera in Settings to use this app", true);
        ui.post(graph);
    }

    @Override protected void onPause() {
        shown = false;
        ui.removeCallbacks(graph);
        ui.removeCallbacks(tick);
        ui.removeCallbacks(countdown);
        count.setVisibility(View.GONE);
        held.disable();
        if (recording) stopVideo();
        cam.close();
        busy = false;
        super.onPause();
    }

    @Override protected void onDestroy() {
        cam.quit();
        disk.shutdown();
        super.onDestroy();
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (allowed(Manifest.permission.CAMERA)) { if (shown) start(); }
        else say("Allow the camera in Settings to use this app", true);
    }

    private boolean allowed(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    /** Shows the chosen lens in the chosen mode. */
    void start() {
        if (!shown || !allowed(Manifest.permission.CAMERA)) return;
        if (lens == null) { say("This phone has no camera this app can use", true); return; }
        if (video && lens.video == null) video = false;
        fit();
        refresh();
        if (view.isAvailable()) cam.open(lens, view.getSurfaceTexture(), video);
    }

    // ---------------------------------------------------------------- answers from the camera

    @Override public void ready() {
        ui.post(new Runnable() { @Override public void run() { say(null, false); } });
    }

    @Override public void live(final Cam.Now n) {
        ui.post(new Runnable() { @Override public void run() { now = n; if (pro) values(); } });
    }

    @Override public void failed(final String why) {
        ui.post(new Runnable() { @Override public void run() { busy = false; say(why, false); } });
    }

    @Override public void photo(final byte[] jpeg) {
        ui.post(new Runnable() { @Override public void run() { busy = false; } });
        if (disk.isShutdown()) return;
        disk.execute(new Runnable() {
            @Override public void run() {
                try {
                    if (forOther) { giveBack(jpeg); return; }
                    final Uri u = Save.photo(MainActivity.this, jpeg);
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 16;
                    final Bitmap small = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
                    final int turn = turned(jpeg);
                    ui.post(new Runnable() { @Override public void run() { last(u, small, turn); } });
                } catch (IOException e) {
                    failed("The photo could not be saved. Is the storage full?");
                }
            }
        });
    }

    private static int turned(byte[] jpeg) {
        try {
            Object e = android.media.ExifInterface.class.getConstructor(java.io.InputStream.class).newInstance(new java.io.ByteArrayInputStream(jpeg));
            int o = ((android.media.ExifInterface) e).getAttributeInt("Orientation", 1);
            return o == 6 ? 90 : o == 3 ? 180 : o == 8 ? 270 : 0;
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /** Another app asked for one photo: it gets it, and this phone's gallery does not. */
    private void giveBack(byte[] jpeg) throws IOException {
        Uri to = getIntent().getParcelableExtra(MediaStore.EXTRA_OUTPUT);
        final Intent i = new Intent();
        if (to != null) {
            try (OutputStream o = getContentResolver().openOutputStream(to)) {
                if (o == null) throw new IOException();
                o.write(jpeg);
            } catch (SecurityException e) {
                throw new IOException(e);
            }
        } else {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 16;
            Bitmap b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
            Matrix m = new Matrix();
            m.setRotate(turned(jpeg));
            i.putExtra("data", Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true));
        }
        ui.post(new Runnable() { @Override public void run() { setResult(RESULT_OK, i); finish(); } });
    }

    private void last(Uri u, Bitmap b, int turn) {
        last = u;
        thumb.setVisibility(secure ? View.INVISIBLE : View.VISIBLE);
        if (b == null) { thumb.setImageBitmap(null); return; }
        int s = Math.min(b.getWidth(), b.getHeight());
        Matrix m = new Matrix();
        m.setRotate(turn);
        thumb.setImageBitmap(Bitmap.createBitmap(b, (b.getWidth() - s) / 2, (b.getHeight() - s) / 2, s, s, m, true));
    }

    // ---------------------------------------------------------------- taking pictures

    void press() {
        if (lens == null || !allowed(Manifest.permission.CAMERA)) return;
        if (recording) { stopVideo(); return; }
        if (count.getVisibility() == View.VISIBLE) { // a second press stops the timer
            ui.removeCallbacks(countdown);
            count.setVisibility(View.GONE);
            return;
        }
        if (busy) return;
        if (timer == 0) { go(); return; }
        left = timer;
        ui.post(countdown);
    }

    private int left;
    private final Runnable countdown = new Runnable() {
        @Override public void run() {
            if (left == 0) {
                count.setVisibility(View.GONE);
                go();
                return;
            }
            count.setText(String.valueOf(left--));
            count.setVisibility(View.VISIBLE);
            ui.postDelayed(this, 1000);
        }
    };

    private void go() {
        if (busy) return;
        busy = true;
        if (video) { startVideo(); return; }
        over.blink();
        cam.shoot(tilt);
        ui.postDelayed(new Runnable() { @Override public void run() { busy = false; } }, Math.max(4000, cam.wish.time / 1000000 + 4000));
    }

    private void startVideo() {
        try {
            target = Save.begin(this, true);
            file = target == null ? null : getContentResolver().openFileDescriptor(target, "rw");
        } catch (IOException | RuntimeException e) {
            file = null;
        }
        if (file == null) {
            Save.drop(this, target);
            failed("The video could not be saved. Is the storage full?");
            return;
        }
        final boolean sound = allowed(Manifest.permission.RECORD_AUDIO);
        cam.record(file.getFileDescriptor(), sound, ultra, tilt, new Cam.Started() {
            @Override public void started(final boolean ok) {
                ui.post(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        if (!ok) {
                            closeFile();
                            Save.drop(MainActivity.this, target);
                            say("This phone cannot record with these settings", false);
                            return;
                        }
                        recording = true;
                        since = SystemClock.elapsedRealtime();
                        if (!sound) say("Recording without sound", false);
                        refresh();
                        ui.post(tick);
                        if (!shown) stopVideo();
                    }
                });
            }
        });
    }

    private void stopVideo() {
        if (!recording) return;
        recording = false;
        busy = true;
        ui.removeCallbacks(tick);
        final Uri u = target;
        final ParcelFileDescriptor f = file;
        cam.stop(new Cam.Started() {
            @Override public void started(final boolean ok) {
                try { f.close(); } catch (IOException e) { /* already closed */ }
                if (ok) Save.done(MainActivity.this, u);
                else Save.drop(MainActivity.this, u);
                final Bitmap b = ok ? frame(u) : null;
                ui.post(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        if (ok) last(u, b, 0);
                        else say("That was too short to save", false);
                        refresh();
                    }
                });
            }
        });
    }

    private Bitmap frame(Uri u) {
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            r.setDataSource(this, u);
            Bitmap b = r.getFrameAtTime(0);
            return b == null ? null : Bitmap.createScaledBitmap(b, b.getWidth() / 8, b.getHeight() / 8, true);
        } catch (RuntimeException e) {
            return null;
        } finally {
            try { r.release(); } catch (Exception e) { /* nothing left to do */ }
        }
    }

    private void closeFile() {
        try { if (file != null) file.close(); } catch (IOException e) { /* already closed */ }
        file = null;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long s = (SystemClock.elapsedRealtime() - since) / 1000;
            clock.setText(String.format(Locale.US, "%02d:%02d", s / 60, s % 60));
            ui.postDelayed(this, 250);
        }
    };

    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_CAMERA) {
            if (e.getRepeatCount() == 0) press();
            return true;
        }
        return super.onKeyDown(k, e);
    }

    @Override public boolean onKeyUp(int k, KeyEvent e) {
        return k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_UP || super.onKeyUp(k, e);
    }

    // ---------------------------------------------------------------- the screen

    private int px(float d) { return Math.round(d * dp); }

    private TextView label(String s, Typeface f, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTypeface(f);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable pill(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(px(24));
        return g;
    }

    private interface Tap { void tap(); }

    private <T extends View> T onTap(T v, final String says, final Tap t) {
        v.setContentDescription(says);
        v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { t.tap(); } });
        return v;
    }

    private ImageView icon(int res) {
        ImageView i = new ImageView(this);
        i.setImageResource(res);
        i.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        i.setPadding(px(12), px(12), px(12), px(12));
        return i;
    }

    private LinearLayout withText(int res, TextView t) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        ImageView i = new ImageView(this);
        i.setImageResource(res);
        l.addView(i, new LinearLayout.LayoutParams(px(22), px(22)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = px(6);
        l.addView(t, p);
        l.setPadding(px(10), 0, px(10), 0);
        return l;
    }

    private void build() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        Skin.plainBars(getWindow());
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        flashText = label("Off", bold, 14, WHITE);
        timerText = label("Off", bold, 14, WHITE);
        top.addView(onTap(withText(R.drawable.ic_flash, flashText), "Flash", new Tap() { @Override public void tap() { flash(); } }), new LinearLayout.LayoutParams(-2, px(48)));
        top.addView(onTap(withText(R.drawable.ic_timer, timerText), "Timer", new Tap() { @Override public void tap() { timer = timer == 0 ? 3 : timer == 3 ? 10 : 0; refresh(); } }), new LinearLayout.LayoutParams(-2, px(48)));
        gridButton = onTap(icon(R.drawable.ic_grid), "Grid", new Tap() { @Override public void tap() {
            over.grid = !over.grid;
            prefs.edit().putBoolean("grid", over.grid).apply();
            over.invalidate();
            refresh();
        } });
        top.addView(gridButton, new LinearLayout.LayoutParams(px(48), px(48)));
        clock = label("00:00", dots, 24, WHITE);
        top.addView(clock, new LinearLayout.LayoutParams(0, px(48), 1));
        quality = onTap(label("1080p", bold, 14, WHITE), "Video size", new Tap() { @Override public void tap() { if (!recording) { ultra = !ultra; refresh(); } } });
        quality.setPadding(px(10), 0, px(10), 0);
        top.addView(quality, new LinearLayout.LayoutParams(-2, px(48)));
        proButton = onTap(label("Pro", bold, 15, WHITE), "Pro controls", new Tap() { @Override public void tap() { pro(!pro); } });
        proButton.setPadding(px(18), 0, px(18), 0);
        top.addView(proButton, new LinearLayout.LayoutParams(-2, px(40)));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, px(52));
        tp.leftMargin = tp.rightMargin = px(8);
        col.addView(top, tp);

        stage = new FrameLayout(this);
        view = new TextureView(this);
        view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) { start(); }
            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) { turnPicture(); }
            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { cam.close(); return true; }
            @Override public void onSurfaceTextureUpdated(SurfaceTexture t) { }
        });
        stage.addView(view, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        over = new Over(this);
        stage.addView(over, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        note = label("", bold, 15, WHITE);
        note.setBackground(pill(0xE61C1C1C));
        note.setPadding(px(18), px(12), px(18), px(12));
        note.setVisibility(View.GONE);
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        np.setMargins(px(24), px(84), px(24), 0);
        stage.addView(note, np);
        count = label("3", dots, 120, WHITE);
        count.setShadowLayer(px(12), 0, 0, 0x99000000);
        count.setVisibility(View.GONE);
        stage.addView(count, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        chips = new LinearLayout(this);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2, px(48), Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        cp.bottomMargin = px(12);
        stage.addView(chips, cp);
        stage.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (r - l != or - ol || b - t != ob - ot) v.post(new Runnable() { @Override public void run() { fit(); } });
            }
        });
        touch();
        col.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        LinearLayout dr = new LinearLayout(this);
        dr.setGravity(Gravity.CENTER_VERTICAL);
        dial = new Dial(this);
        dr.addView(dial, new LinearLayout.LayoutParams(0, px(48), 1));
        auto = onTap(label("Auto", bold, 14, WHITE), "Automatic", new Tap() { @Override public void tap() { automatic(); } });
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(px(68), px(48));
        ap.leftMargin = px(8);
        dr.addView(auto, ap);
        dialRow = dr;
        panel.addView(dr, new LinearLayout.LayoutParams(-1, px(52)));
        cells = new LinearLayout(this);
        for (int i = 0; i < 5; i++) {
            final int which = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.addView(label(NAMES[i], plain, 12, MUTE));
            values[i] = label("Auto", bold, 15, WHITE);
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-2, -2);
            vp.topMargin = px(5);
            cell.addView(values[i], vp);
            onTap(cell, NAMES[i], new Tap() { @Override public void tap() { pick(picked == which ? -1 : which); } });
            cells.addView(cell, new LinearLayout.LayoutParams(0, px(56), 1));
        }
        panel.addView(cells, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
        pp.setMargins(px(12), px(6), px(12), 0);
        col.addView(panel, pp);

        LinearLayout modes = new LinearLayout(this);
        modes.setGravity(Gravity.CENTER);
        photoMode = onTap(label("Photo", bold, 15, WHITE), "Photo", new Tap() { @Override public void tap() { mode(false); } });
        videoMode = onTap(label("Video", bold, 15, WHITE), "Video", new Tap() { @Override public void tap() { mode(true); } });
        modes.addView(photoMode, new LinearLayout.LayoutParams(px(88), px(40)));
        modes.addView(videoMode, new LinearLayout.LayoutParams(px(88), px(40)));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, px(48));
        mp.topMargin = px(4);
        col.addView(modes, mp);

        FrameLayout bar = new FrameLayout(this);
        thumb = new ImageView(this);
        thumb.setBackground(pill(CARD));
        thumb.setClipToOutline(true);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setVisibility(View.INVISIBLE);
        onTap(thumb, "Open the last picture", new Tap() { @Override public void tap() { show(); } });
        FrameLayout.LayoutParams a = new FrameLayout.LayoutParams(px(56), px(56), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        a.leftMargin = px(36);
        bar.addView(thumb, a);
        shutter = onTap(new Shutter(this), "Take", new Tap() { @Override public void tap() { press(); } });
        bar.addView(shutter, new FrameLayout.LayoutParams(px(80), px(80), Gravity.CENTER));
        flip = onTap(icon(R.drawable.ic_flip), "Front or back camera", new Tap() { @Override public void tap() { flip(); } });
        flip.setPadding(px(14), px(14), px(14), px(14));
        flip.setBackground(pill(CARD));
        FrameLayout.LayoutParams z = new FrameLayout.LayoutParams(px(56), px(56), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        z.rightMargin = px(36);
        bar.addView(flip, z);
        col.addView(bar, new LinearLayout.LayoutParams(-1, px(96)));

        final LinearLayout inner = col;
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                inner.setPadding(0, i.getSystemWindowInsetTop(), 0, i.getSystemWindowInsetBottom() + px(8));
                return i;
            }
        });
        setContentView(root);
    }

    /** The round button. It turns square while recording, so it never depends on colour. */
    static final class Shutter extends View {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        boolean video, on;
        Shutter(android.content.Context c) { super(c); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), m = w / 2, k = isPressed() ? .92f : 1;
            p.setColor(WHITE);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(w * .05f);
            c.drawCircle(m, m, w * .46f, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            if (on) c.drawRoundRect(m - w * .16f, m - w * .16f, m + w * .16f, m + w * .16f, w * .05f, w * .05f, p);
            else if (video) c.drawCircle(m, m, w * .2f * k, p);
            else c.drawCircle(m, m, w * .38f * k, p);
        }
        @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }
    }

    private void turnIcons() {
        int to = tilt == 0 ? 0 : tilt == 90 ? -90 : tilt == 270 ? 90 : 180;
        for (View v : new View[]{thumb, flip, count}) v.animate().rotation(to).setDuration(180).start();
    }

    /** Keeps the shape of the picture, whatever the screen's shape is. */
    private void fit() {
        if (lens == null || stage.getWidth() == 0) return;
        Size s = video ? lens.videoPreview : lens.photoPreview;
        float shape = s.getHeight() / (float) s.getWidth();
        int w = stage.getWidth(), h = Math.round(w / shape);
        if (h > stage.getHeight()) {
            h = stage.getHeight();
            w = Math.round(h * shape);
        }
        for (View v : new View[]{view, over}) {
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
            if (p.width != w || p.height != h) {
                p.width = w;
                p.height = h;
                v.setLayoutParams(p);
            }
        }
        turnPicture();
    }

    /** Only matters on devices whose own upright is sideways, such as some tablets. */
    @SuppressWarnings("deprecation")
    private void turnPicture() {
        int r = getWindowManager().getDefaultDisplay().getRotation();
        Matrix m = new Matrix();
        float w = view.getWidth(), h = view.getHeight();
        if (w > 0 && r != 0) {
            m.setRotate(-90 * r, w / 2, h / 2);
            if (r % 2 == 1) m.postScale(w / h, h / w, w / 2, h / 2);
        }
        view.setTransform(m);
    }

    private void touch() {
        final ScaleGestureDetector pinch = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoom(cam.wish.zoom * d.getScaleFactor());
                return true;
            }
        });
        view.setOnTouchListener(new View.OnTouchListener() {
            private boolean two;
            private float x, y;
            @Override public boolean onTouch(View v, MotionEvent e) {
                pinch.onTouchEvent(e);
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { two = false; x = e.getX(); y = e.getY(); }
                if (e.getPointerCount() > 1) two = true;
                if (e.getActionMasked() == MotionEvent.ACTION_UP && !two && Math.hypot(e.getX() - x, e.getY() - y) < px(16)) aim(e.getX(), e.getY());
                return true;
            }
        });
    }

    void aim(float x, float y) {
        if (lens == null) return;
        over.focus(x, y);
        cam.aim(x / view.getWidth(), y / view.getHeight());
        ui.removeCallbacks(forget);
        ui.postDelayed(forget, 5000);
    }

    private final Runnable forget = new Runnable() { @Override public void run() { cam.wish.spot = null; cam.update(); } };

    void zoom(float z) {
        if (lens == null) return;
        cam.wish.zoom = Math.max(lens.minZoom, Math.min(lens.maxZoom, z));
        cam.update();
        chips();
    }

    private void flash() {
        cam.wish.flash = video ? cam.wish.flash == 2 ? 0 : 2 : (cam.wish.flash + 1) % 3;
        prefs.edit().putInt("flash", video ? 0 : cam.wish.flash).apply();
        cam.update();
        refresh();
    }

    void mode(boolean v) {
        if (recording || busy || v == video || forOther) return;
        video = v;
        if (v && cam.wish.flash == 1) cam.wish.flash = 0;
        cam.wish.spot = null;
        start();
    }

    void flip() {
        if (recording || busy || lens == null) return;
        use(cam.first(!lens.front));
    }

    private void use(Cam.Lens l) {
        if (l == null || l == lens) return;
        lens = l;
        int flash = cam.wish.flash;
        cam.wish = new Cam.Wish(); // other lens, other limits: start again from automatic
        cam.wish.flash = flash;
        pick(-1);
        start();
    }

    private void show() {
        if (last == null) return;
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(last, getContentResolver().getType(last)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (android.content.ActivityNotFoundException e) {
            say("No app here can open it", false);
        }
    }

    private void say(String s, boolean stay) {
        ui.removeCallbacks(hush);
        note.setVisibility(s == null ? View.GONE : View.VISIBLE);
        note.setText(s);
        if (s != null && !stay) ui.postDelayed(hush, 3500);
    }

    private final Runnable hush = new Runnable() { @Override public void run() { note.setVisibility(View.GONE); } };

    private void refresh() {
        boolean flash = lens != null && lens.flash;
        ((View) flashText.getParent()).setVisibility(flash && !recording ? View.VISIBLE : View.GONE);
        int f = cam == null ? 0 : cam.wish.flash;
        flashText.setText(f == 0 ? "Off" : f == 1 ? "Auto" : "On");
        ((View) timerText.getParent()).setVisibility(recording ? View.GONE : View.VISIBLE);
        timerText.setText(timer == 0 ? "Off" : timer + "s");
        gridButton.setAlpha(over.grid ? 1 : .55f);
        clock.setVisibility(recording ? View.VISIBLE : View.INVISIBLE);
        quality.setVisibility(video && lens != null && lens.ultra && !recording ? View.VISIBLE : View.GONE);
        quality.setText(ultra ? "4K" : "1080p");
        proButton.setVisibility(forOther ? View.GONE : View.VISIBLE);
        proButton.setTextColor(pro ? Color.BLACK : WHITE);
        proButton.setBackground(pill(pro ? WHITE : CARD));
        panel.setVisibility(pro ? View.VISIBLE : View.GONE);
        over.graph = pro;
        for (TextView t : new TextView[]{photoMode, videoMode}) {
            boolean on = (t == videoMode) == video;
            t.setTextColor(on ? Color.BLACK : WHITE);
            t.setBackground(on ? pill(WHITE) : null);
            t.setVisibility(recording || forOther ? View.INVISIBLE : View.VISIBLE);
        }
        flip.setVisibility(recording || cam != null && cam.first(true) == cam.first(false) ? View.INVISIBLE : View.VISIBLE);
        shutter.video = video;
        shutter.on = recording;
        shutter.setContentDescription(!video ? "Take a photo" : recording ? "Stop recording" : "Record");
        shutter.invalidate();
        chips();
        values();
    }

    private void chips() {
        chips.removeAllViews();
        if (lens == null || lens.front) return;
        List<Cam.Lens> backs = cam.backs();
        boolean built = lens.zoomKey != null && lens.minZoom < .95f; // the phone changes lens by itself
        List<Float> stops = new ArrayList<>();
        if (built) stops.add(lens.minZoom);
        else for (Cam.Lens l : backs) if (l.field < .95f) stops.add(l.field);
        stops.add(1f);
        stops.add(2f);
        float at = lens.field * cam.wish.zoom;
        int on = 0;
        for (int i = 0; i < stops.size(); i++) if (at >= stops.get(i) - .02f) on = i;
        for (int i = 0; i < stops.size(); i++) {
            final float s = stops.get(i);
            TextView t = label(i == on ? String.format(Locale.US, at >= 9.95f ? "%.0fx" : "%.1fx", at) : String.format(Locale.US, s == Math.round(s) ? "%.0f" : "%.1f", s), bold, 14, i == on ? Color.BLACK : WHITE);
            t.setBackground(pill(i == on ? WHITE : 0xA6000000));
            onTap(t, "Zoom " + s, new Tap() { @Override public void tap() { stop(s); } });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(px(i == on ? 60 : 48), px(48));
            p.leftMargin = p.rightMargin = px(4);
            chips.addView(t, p);
        }
    }

    private void stop(float s) {
        Cam.Lens want = lens;
        if (lens.zoomKey == null || lens.minZoom > .95f) {
            want = cam.first(false);
            for (Cam.Lens l : cam.backs()) if (s < .95f && Math.abs(l.field - s) < .02f) want = l;
        }
        if (want != lens) {
            if (recording || busy) return; // changing lens would cut the video
            use(want);
        }
        zoom(s / want.field);
    }

    // ---------------------------------------------------------------- Pro

    void pro(boolean on) {
        pro = on;
        prefs.edit().putBoolean("pro", on).apply();
        if (!on) { // leaving Pro gives everything back to the phone
            Cam.Wish w = cam.wish;
            w.iso = w.ev = 0;
            w.time = 0;
            w.white = CaptureRequest.CONTROL_AWB_MODE_AUTO;
            w.focus = -1;
            cam.update();
        }
        pick(-1);
        refresh();
    }

    static final int[] WHITES = {1, 2, 3, 5, 6, 8};
    static final String[] WHITE_NAMES = {"Auto", "Bulb", "Tube", "Sun", "Cloud", "Shade"};
    private static final double THIRD = Math.pow(2, 1 / 3.0);

    static int thirds(double low, double high) { return (int) Math.floor(Math.log(high / low) / Math.log(THIRD) + .001) + 1; }

    static double third(double low, int i) { return low * Math.pow(THIRD, i); }

    static int nearest(double low, double v, int most) { return Math.max(0, Math.min(most - 1, (int) Math.round(Math.log(v / low) / Math.log(THIRD)))); }

    /** Shutter times people know: 1/50, 1/125, 2s. */
    static String time(long ns) {
        if (ns <= 0) return "-";
        double s = ns / 1e9;
        if (s >= .3) return s >= 9.95 ? Math.round(s) + "s" : String.format(Locale.US, "%.1fs", s).replace(".0s", "s");
        long x = Math.round(1 / s);
        long unit = x >= 1000 ? 100 : x >= 200 ? 10 : x >= 50 ? 5 : 1;
        return "1/" + Math.round(x / (double) unit) * unit;
    }

    private long slowest() { return Math.min(lens.time.getUpper(), video ? 33333333L : 8000000000L); }

    private boolean can(int i) {
        if (lens == null) return false;
        switch (i) {
            case ISO:
            case TIME: return lens.manual;
            case EV: return lens.ev != null && lens.ev.getUpper() > lens.ev.getLower();
            case WB: return lens.whites != null && lens.whites.length > 1;
            default: return lens.focus;
        }
    }

    private void values() {
        if (cam == null || lens == null) return;
        Cam.Wish w = cam.wish;
        boolean hand = w.iso > 0 || w.time > 0;
        String[] s = new String[5];
        s[ISO] = String.valueOf(w.iso > 0 ? w.iso : now.iso);
        s[TIME] = time(w.time > 0 ? w.time : now.time);
        s[EV] = hand ? "-" : String.format(Locale.US, w.ev == 0 ? "0" : "%+.1f", w.ev * lens.evStep);
        s[WB] = WHITE_NAMES[0];
        for (int i = 0; i < WHITES.length; i++) if (WHITES[i] == w.white) s[WB] = WHITE_NAMES[i];
        s[FOCUS] = w.focus < 0 ? "Auto" : w.focus < .05f ? "Far" : w.focus > 1 ? Math.round(100 / w.focus) + " cm" : String.format(Locale.US, "%.1f m", 1 / w.focus);
        boolean[] mine = {w.iso > 0, w.time > 0, w.ev != 0 && !hand, w.white != 1, w.focus >= 0};
        for (int i = 0; i < 5; i++) {
            View cell = (View) values[i].getParent();
            cell.setVisibility(can(i) ? View.VISIBLE : View.GONE);
            cell.setAlpha(i == EV && hand ? .4f : 1);
            cell.setBackground(i == picked ? pill(0xFF333333) : null);
            values[i].setText(s[i]);
            values[i].setTextColor(mine[i] || i == picked ? Color.WHITE : MUTE);
        }
        if (picked >= 0) {
            boolean a = !mine[picked];
            auto.setBackground(pill(a ? WHITE : CARD));
            auto.setTextColor(a ? Color.BLACK : WHITE);
        }
    }

    void pick(int i) {
        picked = i >= 0 && can(i) && !(i == EV && (cam.wish.iso > 0 || cam.wish.time > 0)) ? i : -1;
        dialRow.setVisibility(picked < 0 ? View.GONE : View.VISIBLE);
        if (picked >= 0) dial();
        values();
    }

    private void dial() {
        final Cam.Wish w = cam.wish;
        switch (picked) {
            case ISO: {
                final int low = lens.iso.getLower(), n = thirds(low, lens.iso.getUpper());
                dial.set(n, 3, nearest(low, Math.max(low, w.iso > 0 ? w.iso : now.iso), n), new Dial.Moved() {
                    @Override public void to(int s) { w.iso = (int) Math.round(third(low, s)); held(); }
                });
                break;
            }
            case TIME: {
                final long low = Math.max(lens.time.getLower(), 100000L);
                final int n = thirds(low, slowest());
                dial.set(n, 3, nearest(low, Math.max(low, w.time > 0 ? w.time : now.time), n), new Dial.Moved() {
                    @Override public void to(int s) { w.time = Math.round(third(low, s)); held(); }
                });
                break;
            }
            case EV: {
                final int low = lens.ev.getLower();
                dial.set(lens.ev.getUpper() - low + 1, Math.max(1, Math.round(1 / lens.evStep)), w.ev - low, new Dial.Moved() {
                    @Override public void to(int s) { w.ev = low + s; changed(); }
                });
                break;
            }
            case WB: {
                final List<Integer> modes = new ArrayList<>();
                for (int m : WHITES) for (int x : lens.whites) if (m == x) modes.add(m);
                dial.set(modes.size(), 1, Math.max(0, modes.indexOf(w.white)), new Dial.Moved() {
                    @Override public void to(int s) { w.white = modes.get(s); changed(); }
                });
                break;
            }
            default: {
                final int n = 41;
                float f = w.focus >= 0 ? w.focus : Math.max(0, now.focus);
                dial.set(n, 10, Math.round((float) Math.sqrt(f / lens.near) * (n - 1)), new Dial.Moved() {
                    @Override public void to(int s) { float k = s / (n - 1f); w.focus = lens.near * k * k; changed(); }
                });
            }
        }
    }

    /** ISO and shutter work as a pair: setting one keeps the other where the phone had it. */
    private void held() {
        Cam.Wish w = cam.wish;
        if (w.iso == 0) w.iso = Math.max(lens.iso.getLower(), now.iso);
        if (w.time == 0) w.time = Math.min(slowest(), Math.max(lens.time.getLower(), now.time));
        changed();
    }

    private void changed() {
        cam.update();
        values();
    }

    private void automatic() {
        Cam.Wish w = cam.wish;
        if (picked == ISO || picked == TIME) { w.iso = 0; w.time = 0; }
        else if (picked == EV) w.ev = 0;
        else if (picked == WB) w.white = CaptureRequest.CONTROL_AWB_MODE_AUTO;
        else w.focus = -1;
        cam.update();
        if (picked >= 0) dial();
        values();
    }

    private final int[] pixels = new int[48 * 64];
    private Bitmap tiny;
    private final Runnable graph = new Runnable() {
        @Override public void run() {
            if (pro && view.isAvailable()) {
                if (tiny == null) tiny = Bitmap.createBitmap(48, 64, Bitmap.Config.ARGB_8888);
                view.getBitmap(tiny);
                tiny.getPixels(pixels, 0, 48, 0, 0, 48, 64);
                over.light(Over.count(pixels, 36));
            }
            ui.postDelayed(this, 200);
        }
    };
}
