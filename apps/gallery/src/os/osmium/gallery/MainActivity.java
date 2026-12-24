package os.osmium.gallery;

import android.app.Activity;
import android.app.PendingIntent;
import android.app.RecoverableSecurityException;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.util.Log;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import os.osmium.ui.Ask;
import os.osmium.ui.Skin;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int PHOTOS = 0, ALBUMS = 1, BIN = 2, ASK = 10, CHANGE = 11;
    private static final int COLS = 4;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService lists = Executors.newSingleThreadExecutor(), thumbs = Executors.newFixedThreadPool(4),
        big = Executors.newSingleThreadExecutor();
    private final Set<Long> selected = new HashSet<Long>(), loading = new HashSet<Long>();
    private LruCache<Long, Bitmap> small, large;
    private Typeface dot, text, bold;
    private Skin skin;

    private List<Media.Item> all = new ArrayList<Media.Item>(), binned = new ArrayList<Media.Item>(), shown = new ArrayList<Media.Item>();
    private final List<Object> rows = new ArrayList<Object>(); // a String is a heading, an int[] is a line of pictures
    private List<List<Media.Item>> albums = new ArrayList<List<Media.Item>>();
    private int tab = PHOTOS, insetTop, insetBottom, listRun, sharing;
    private String album; // id of the open album
    private boolean ready, busy;
    private Uri outside; // a picture another app asked us to show
    private Runnable retry;

    private FrameLayout root;
    private LinearLayout page, bar, viewBar, viewTop;
    private TextView title, empty, viewName;
    private ListView list;
    private Rows adapter;
    private Viewer viewer;
    private FrameLayout viewPage;

    // ---------------------------------------------------------------- lifecycle

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        int mb = (int) (Runtime.getRuntime().maxMemory() / 1048576);
        small = new LruCache<Long, Bitmap>(mb / 5 * 1024) {
            @Override protected int sizeOf(Long k, Bitmap b) { return b.getByteCount() / 1024; }
        };
        large = new LruCache<Long, Bitmap>(5);
        dot = Typeface.createFromAsset(getAssets(), "doto.ttf");
        text = Typeface.createFromAsset(getAssets(), "geist-regular.ttf");
        bold = Typeface.createFromAsset(getAssets(), "geist-semibold.ttf");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getContentResolver().registerContentObserver(MediaStore.Files.getContentUri("external"), true, watch);
        takeIntent(getIntent());
        if (state != null) {
            tab = state.getInt("tab");
            album = state.getString("album");
        }
        lists.execute(new Runnable() { @Override public void run() { Copies.tidy(getApplicationContext()); } });
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("tab", tab);
        b.putString("album", album);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        takeIntent(i);
        if (outside != null && root != null) openOutside();
    }

    private void takeIntent(Intent i) {
        outside = i != null && Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null ? i.getData() : null;
    }

    @Override protected void onResume() {
        super.onResume();
        Skin now = Skin.shared(this);
        if (root == null || !now.same(skin)) {
            skin = now;
            build();
        }
        if (outside != null && viewer == null) openOutside();
        load();
    }

    @Override protected void onDestroy() {
        getContentResolver().unregisterContentObserver(watch);
        ui.removeCallbacksAndMessages(null);
        lists.shutdownNow();
        thumbs.shutdownNow();
        big.shutdownNow();
        super.onDestroy();
    }

    private final ContentObserver watch = new ContentObserver(ui) {
        @Override public void onChange(boolean self) {
            ui.removeCallbacks(reload);
            ui.postDelayed(reload, 600);
        }
    };
    private final Runnable reload = new Runnable() { @Override public void run() { load(); } };

    @Override public void onBackPressed() {
        if (viewer != null) {
            closeViewer();
        } else if (!selected.isEmpty()) {
            selected.clear();
            refresh();
        } else if (album != null) {
            album = null;
            refresh();
        } else if (tab != PHOTOS) {
            tab = PHOTOS;
            refresh();
        } else {
            super.onBackPressed();
        }
    }

    // ---------------------------------------------------------------- permission and loading

    private boolean may(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    private boolean allowed() {
        if (Build.VERSION.SDK_INT < 33) return may("android.permission.READ_EXTERNAL_STORAGE");
        return may("android.permission.READ_MEDIA_IMAGES") || may("android.permission.READ_MEDIA_VIDEO")
            || may("android.permission.READ_MEDIA_VISUAL_USER_SELECTED");
    }

    private void ask() {
        List<String> p = new ArrayList<String>();
        if (Build.VERSION.SDK_INT < 33) {
            p.add("android.permission.READ_EXTERNAL_STORAGE");
        } else {
            p.add("android.permission.READ_MEDIA_IMAGES");
            p.add("android.permission.READ_MEDIA_VIDEO");
            if (Build.VERSION.SDK_INT >= 34) p.add("android.permission.READ_MEDIA_VISUAL_USER_SELECTED");
        }
        p.add("android.permission.ACCESS_MEDIA_LOCATION");
        requestPermissions(p.toArray(new String[0]), ASK);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code != ASK || r.length == 0) return;
        if (!allowed() && !shouldShowRequestPermissionRationale(p[0])) {
            // Refused for good: Android no longer shows the question, so go to the settings page.
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        }
        load();
    }

    private void load() {
        if (!allowed()) {
            ready = true;
            all = new ArrayList<Media.Item>();
            binned = new ArrayList<Media.Item>();
            refresh();
            return;
        }
        final int run = ++listRun;
        lists.execute(new Runnable() {
            @Override public void run() {
                List<Media.Item> a = new ArrayList<Media.Item>(), b = new ArrayList<Media.Item>();
                try {
                    a = Media.all(getApplicationContext(), false);
                    b = Media.all(getApplicationContext(), true);
                } catch (RuntimeException e) {
                    Log.e("OsmiumGallery", "Could not read the photo list", e);
                }
                final List<Media.Item> photos = a, bin = b;
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed() || run != listRun) return;
                        ready = true;
                        all = photos;
                        binned = bin;
                        refresh();
                    }
                });
            }
        });
    }

    // ---------------------------------------------------------------- what the list shows

    private void refresh() {
        if (root == null) return;
        Map<String, List<Media.Item>> by = new LinkedHashMap<String, List<Media.Item>>();
        for (Media.Item i : all) {
            List<Media.Item> l = by.get(i.albumId);
            if (l == null) by.put(i.albumId, l = new ArrayList<Media.Item>());
            l.add(i);
        }
        albums = new ArrayList<List<Media.Item>>(by.values());
        if (album != null && !by.containsKey(album)) album = null;
        List<Media.Item> next = tab == BIN ? binned : tab == PHOTOS ? all : album != null ? by.get(album) : new ArrayList<Media.Item>();
        Set<Long> live = new HashSet<Long>();
        for (Media.Item i : next) live.add(i.id);
        selected.retainAll(live);

        long looking = viewer != null && outside == null && !shown.isEmpty() ? shown.get(viewer.index()).id : -1;
        int was = viewer != null ? viewer.index() : 0;
        shown = next;
        rows.clear();
        String month = null;
        for (int i = 0; i < shown.size(); ) {
            String m = month(shown.get(i).date);
            if (!m.equals(month)) rows.add(month = m);
            int from = i;
            while (i < shown.size() && i - from < COLS && month(shown.get(i).date).equals(m)) i++;
            rows.add(new int[]{from, i});
        }
        adapter.notifyDataSetChanged();

        title.setText(!selected.isEmpty() ? selected.size() + " selected" : tab == BIN ? "Bin"
            : tab == PHOTOS ? "Gallery" : album != null ? shown.get(0).album : "Albums");
        boolean none = tab == ALBUMS && album == null ? albums.isEmpty() : shown.isEmpty();
        empty.setVisibility(none && ready ? View.VISIBLE : View.GONE);
        if (!allowed()) {
            empty.setText("Osmium Gallery needs to see your photos to show them.\n\nIt has no internet permission, so they stay on this phone.\n\nTap here to allow");
        } else if (tab == BIN) {
            empty.setText(Build.VERSION.SDK_INT < 30 ? "The bin needs Android 11 or newer. On this phone, deleted photos are gone at once."
                : "The bin is empty.\n\nDeleted photos stay here for 30 days.");
        } else {
            empty.setText("No photos yet");
        }
        fillBar();

        if (viewer != null && outside == null) {
            if (shown.isEmpty()) {
                closeViewer();
            } else {
                int at = -1;
                for (int i = 0; i < shown.size(); i++) if (shown.get(i).id == looking) at = i;
                if (at != was || at < 0) viewer.reset(at < 0 ? was : at);
                else viewer.invalidate();
                viewerInfo();
            }
        }
    }

    private String month(long t) {
        Calendar a = Calendar.getInstance(), b = Calendar.getInstance();
        b.setTimeInMillis(t);
        return String.valueOf(DateFormat.format(a.get(Calendar.YEAR) == b.get(Calendar.YEAR) ? "MMMM" : "MMMM yyyy", b));
    }

    private final class Rows extends BaseAdapter {
        private boolean covers() { return tab == ALBUMS && album == null; }
        @Override public int getCount() { return covers() ? (albums.size() + 1) / 2 : rows.size(); }
        @Override public Object getItem(int i) { return i; }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 3; }
        @Override public int getItemViewType(int i) { return covers() ? 2 : rows.get(i) instanceof String ? 0 : 1; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int i) { return false; }

        @Override public View getView(int i, View old, ViewGroup parent) {
            int type = getItemViewType(i);
            if (type == 0) {
                TextView t = old != null ? (TextView) old : label("", bold, 15, skin.fg);
                t.setPadding(dp(4), dp(22), 0, dp(10));
                t.setText((String) rows.get(i));
                return t;
            }
            if (type == 1) {
                LinearLayout line = old != null ? (LinearLayout) old : pictures();
                int[] r = (int[]) rows.get(i);
                for (int c = 0; c < COLS; c++) ((Tile) line.getChildAt(c)).show(r[0] + c < r[1] ? r[0] + c : -1);
                return line;
            }
            LinearLayout line = old != null ? (LinearLayout) old : coverLine();
            for (int c = 0; c < 2; c++) cover((LinearLayout) line.getChildAt(c), i * 2 + c);
            return line;
        }

        private LinearLayout pictures() {
            LinearLayout l = row();
            for (int c = 0; c < COLS; c++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(c == 0 ? 0 : dp(3), 0, 0, dp(3));
                l.addView(new Tile(MainActivity.this), lp);
            }
            return l;
        }

        private LinearLayout coverLine() {
            LinearLayout l = row();
            for (int c = 0; c < 2; c++) {
                LinearLayout box = column();
                box.addView(new Tile(MainActivity.this), new LinearLayout.LayoutParams(-1, -2));
                TextView name = label("", bold, 15, skin.fg);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                box.addView(name, top(10));
                box.addView(label("", text, 13, skin.mute), top(3));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(c == 0 ? 0 : dp(12), 0, 0, dp(22));
                l.addView(box, lp);
            }
            return l;
        }

        private void cover(LinearLayout box, int n) {
            boolean on = n < albums.size();
            box.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
            if (!on) return;
            final List<Media.Item> a = albums.get(n);
            ((Tile) box.getChildAt(0)).picture(a.get(0), 20);
            box.getChildAt(0).setClickable(false);
            box.getChildAt(0).setLongClickable(false);
            ((TextView) box.getChildAt(1)).setText(a.get(0).album);
            ((TextView) box.getChildAt(2)).setText(String.format(Locale.getDefault(), "%,d", a.size()));
            box.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    album = a.get(0).albumId;
                    refresh();
                    list.setSelection(0);
                }
            });
        }
    }

    /** One square picture in the grid. */
    private final class Tile extends ImageView implements View.OnClickListener, View.OnLongClickListener {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Media.Item item;
        private int at = -1;
        private boolean marks;

        Tile(Context c) {
            super(c);
            setScaleType(ScaleType.CENTER_CROP);
            setClipToOutline(true);
            paint.setTypeface(bold);
            paint.setTextSize(dp(12));
        }

        @Override protected void onMeasure(int w, int h) { super.onMeasure(w, w); }

        void show(int i) {
            at = i;
            marks = true;
            setVisibility(i < 0 ? INVISIBLE : VISIBLE);
            if (i < 0) {
                item = null;
                setImageBitmap(null);
                return;
            }
            setOnClickListener(this);
            setOnLongClickListener(this);
            picture(shown.get(i), 8);
        }

        void picture(Media.Item i, int corner) {
            item = i;
            setBackground(round(skin.card, corner));
            setContentDescription(i.name + (selected.contains(i.id) ? ", selected" : ""));
            Bitmap b = small.get(i.id);
            setImageBitmap(b);
            if (b == null) loadThumb(i);
            boolean on = marks && selected.contains(i.id);
            setScaleX(on ? 0.88f : 1);
            setScaleY(on ? 0.88f : 1);
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (item == null) return;
            if (item.video) {
                String s = time(item.length);
                float w = paint.measureText(s);
                paint.setColor(0xB3000000);
                c.drawRoundRect(getWidth() - w - dp(14), getHeight() - dp(24), getWidth() - dp(4), getHeight() - dp(4), dp(10), dp(10), paint);
                paint.setColor(Color.WHITE);
                c.drawText(s, getWidth() - w - dp(9), getHeight() - dp(9.5f), paint);
            }
            if (marks && !selected.isEmpty()) {
                float x = dp(15), y = dp(15);
                boolean on = selected.contains(item.id);
                paint.setColor(on ? Color.WHITE : 0x66000000);
                c.drawCircle(x, y, dp(10), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));
                paint.setColor(on ? Color.BLACK : Color.WHITE);
                if (on) {
                    Path p = new Path();
                    p.moveTo(x - dp(4), y);
                    p.lineTo(x - dp(1), y + dp(3.5f));
                    p.lineTo(x + dp(4.5f), y - dp(3.5f));
                    c.drawPath(p, paint);
                } else {
                    c.drawCircle(x, y, dp(9), paint);
                }
                paint.setStyle(Paint.Style.FILL);
            }
        }

        @Override public void onClick(View v) {
            if (at < 0 || at >= shown.size()) return;
            if (selected.isEmpty()) openViewer(at);
            else toggle(shown.get(at));
        }

        @Override public boolean onLongClick(View v) {
            if (at >= 0 && at < shown.size()) toggle(shown.get(at));
            return true;
        }
    }

    private void toggle(Media.Item i) {
        if (!selected.remove(i.id)) selected.add(i.id);
        refresh();
    }

    private void loadThumb(final Media.Item i) {
        if (!loading.add(i.id)) return;
        thumbs.execute(new Runnable() {
            @Override public void run() {
                final Bitmap b = Media.thumb(getApplicationContext(), i, 320);
                ui.post(new Runnable() {
                    @Override public void run() {
                        loading.remove(i.id);
                        if (b == null || isDestroyed()) return;
                        small.put(i.id, b);
                        place(list, i.id, b);
                        if (viewer != null) viewer.invalidate();
                    }
                });
            }
        });
    }

    private void place(ViewGroup g, long id, Bitmap b) {
        for (int n = 0; n < g.getChildCount(); n++) {
            View v = g.getChildAt(n);
            if (v instanceof Tile) {
                Tile t = (Tile) v;
                if (t.item != null && t.item.id == id) {
                    t.setImageBitmap(b);
                    t.setAlpha(0.3f);
                    t.animate().alpha(1).setDuration(140).start();
                }
            } else if (v instanceof ViewGroup) {
                place((ViewGroup) v, id, b);
            }
        }
    }

    // ---------------------------------------------------------------- one picture, full screen

    private void openViewer(int at) {
        viewPage = new FrameLayout(this);
        viewer = new Viewer(this, new Viewer.Pages() {
            @Override public int count() { return outside != null ? 1 : shown.size(); }
            @Override public Bitmap at(int i) {
                long id = outside != null ? -1 : shown.get(i).id;
                Bitmap b = large.get(id);
                return b != null || id < 0 ? b : small.get(id);
            }
            @Override public void changed(int i) {
                viewerInfo();
                around(i);
            }
            @Override public void tapped() {
                boolean hide = viewBar.getVisibility() == View.VISIBLE;
                viewBar.setVisibility(hide ? View.GONE : View.VISIBLE);
                viewTop.setVisibility(hide ? View.GONE : View.VISIBLE);
            }
            @Override public void closed() { closeViewer(); }
        }, at);
        viewPage.addView(viewer, new FrameLayout.LayoutParams(-1, -1));
        viewTop = row();
        viewName = label("", text, 15, Color.WHITE);
        viewName.setLineSpacing(dp(3), 1);
        viewTop.addView(viewName);
        viewTop.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xB3000000, 0}));
        viewPage.addView(viewTop, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        viewBar = row();
        viewBar.setGravity(Gravity.CENTER);
        viewBar.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xB3000000, 0}));
        viewPage.addView(viewBar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.addView(viewPage, new FrameLayout.LayoutParams(-1, -1));
        page.setVisibility(View.INVISIBLE);
        viewPage.setAlpha(0);
        viewPage.animate().alpha(1).setDuration(140).start();
        bars();
        pad();
        viewerInfo();
        if (outside == null) around(at);
    }

    private void openOutside() {
        if (viewer != null) closeViewerOnly();
        large.remove(-1L);
        openViewer(0);
        final Uri u = outside;
        big.execute(new Runnable() {
            @Override public void run() {
                Bitmap b = null;
                try {
                    b = Copies.picture(getApplicationContext(), u, 3000, false);
                } catch (Exception e) {
                    Log.w("OsmiumGallery", "Could not open the picture", e);
                }
                final Bitmap got = b;
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed() || u != outside) return;
                        if (got == null) toast("This picture could not be opened");
                        else large.put(-1L, got);
                        if (viewer != null) viewer.invalidate();
                    }
                });
            }
        });
    }

    private void closeViewer() {
        boolean leave = outside != null;
        closeViewerOnly();
        outside = null;
        if (leave) finish();
    }

    private void closeViewerOnly() {
        root.removeView(viewPage);
        viewer = null;
        viewPage = null;
        large.evictAll();
        page.setVisibility(View.VISIBLE);
        bars();
    }

    private Media.Item current() {
        return viewer == null || outside != null || viewer.index() >= shown.size() ? null : shown.get(viewer.index());
    }

    private void around(int i) {
        for (int n : new int[]{i, i + 1, i - 1}) {
            if (n < 0 || n >= shown.size()) continue;
            final Media.Item it = shown.get(n);
            if (small.get(it.id) == null) loadThumb(it);
            if (it.video || large.get(it.id) != null) continue;
            big.execute(new Runnable() {
                @Override public void run() {
                    if (large.get(it.id) != null) return;
                    // Skip pictures that were swiped past before their turn came.
                    if (!near(it.id)) return;
                    try {
                        final Bitmap b = Copies.picture(getApplicationContext(), it.uri, 3000, false);
                        ui.post(new Runnable() {
                            @Override public void run() {
                                if (viewer == null || outside != null) return;
                                large.put(it.id, b);
                                viewer.invalidate();
                            }
                        });
                    } catch (Exception | OutOfMemoryError e) {
                        Log.w("OsmiumGallery", "Could not open " + it.uri, e);
                    }
                }
            });
        }
    }

    private boolean near(long id) {
        Viewer v = viewer;
        List<Media.Item> l = shown;
        if (v == null) return false;
        for (int n = v.index() - 2; n <= v.index() + 2; n++) if (n >= 0 && n < l.size() && l.get(n).id == id) return true;
        return false;
    }

    private void viewerInfo() {
        viewBar.removeAllViews();
        final Media.Item i = current();
        viewName.setText(i == null ? "" : DateFormat.format("d MMMM yyyy, " + (DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm a"), i.date));
        if (i == null) return;
        viewer.setContentDescription(i.name);
        final List<Media.Item> one = Collections.singletonList(i);
        if (tab == BIN) {
            action(viewBar, "Restore", true, new Runnable() { @Override public void run() { change(one, "restore"); } });
            action(viewBar, "Delete forever", true, new Runnable() { @Override public void run() { change(one, "delete"); } });
            return;
        }
        if (i.video) action(viewBar, "Play", true, new Runnable() { @Override public void run() { play(i); } });
        action(viewBar, "Share", true, new Runnable() { @Override public void run() { share(one); } });
        action(viewBar, "Details", true, new Runnable() { @Override public void run() { details(i); } });
        action(viewBar, "Delete", true, new Runnable() { @Override public void run() { change(one, "bin"); } });
    }

    private void play(Media.Item i) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(i.uri, i.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (RuntimeException e) {
            toast("No app on this phone can play this video");
        }
    }

    private void details(final Media.Item i) {
        lists.execute(new Runnable() {
            @Override public void run() {
                final Boolean place = Media.hasPlace(getApplicationContext(), i);
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed()) return;
                        String kind = i.video ? "video" : "photo";
                        String s = i.name + "\n" + i.album + "\n" + (i.w > 0 ? i.w + " × " + i.h + ", " : "") + Formatter.formatFileSize(MainActivity.this, i.size)
                            + "\n\n" + (place == null ? "Could not check whether a location is saved in this " + kind + ". It is removed when you share."
                            : place ? "This " + kind + " has the place it was taken saved inside. It is removed when you share."
                            : "No location is saved in this " + kind + ".");
                        Ask.show(MainActivity.this, "Details", s, new String[]{"Share original", "Close"}, new Ask.Pick() {
                            @Override public void pick(int which) {
                                if (which == 0) send(new ArrayList<Uri>(Collections.singletonList(i.uri)), i.mime);
                            }
                        });
                    }
                });
            }
        });
    }

    // ---------------------------------------------------------------- share and delete

    private void share(final List<Media.Item> items) {
        if (busy) return;
        busy = true;
        boolean slow = items.size() > 3;
        for (Media.Item i : items) slow |= i.video && i.size > 60 << 20;
        if (slow) toast("Removing location…");
        final int run = ++sharing;
        lists.execute(new Runnable() {
            @Override public void run() {
                Copies.tidy(getApplicationContext());
                final ArrayList<Uri> clean = new ArrayList<Uri>(), all = new ArrayList<Uri>(); // all: with the videos that could not be cleaned
                boolean photos = false, videos = false;
                int failed = 0, odd = 0;
                long stamp = System.currentTimeMillis();
                for (int n = 0; n < items.size(); n++) {
                    Media.Item i = items.get(n);
                    try {
                        File f = Copies.clean(getApplicationContext(), i.uri, i.mime, i.video, (i.video ? "video_" : "photo_") + Long.toString(stamp % 100000000L, 36) + "_" + (n + 1));
                        clean.add(ShareProvider.uri(getApplicationContext(), f));
                        all.add(ShareProvider.uri(getApplicationContext(), f));
                    } catch (Exception | OutOfMemoryError e) {
                        Log.w("OsmiumGallery", "Could not clean " + i.uri, e);
                        if (!i.video) {
                            failed++;
                            continue;
                        }
                        odd++;
                        all.add(i.uri);
                    }
                    if (i.video) videos = true;
                    else photos = true;
                }
                final String type = photos && videos ? "*/*" : videos ? "video/*" : "image/*";
                final int bad = failed, unsure = odd;
                ui.post(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        if (isFinishing() || isDestroyed() || run != sharing) return;
                        // A photo that could not be cleaned is left out, never sent with its location.
                        if (bad > 0) toast(bad == 1 ? "1 photo was left out: its location could not be removed" : bad + " photos were left out: their location could not be removed");
                        if (unsure == 0) {
                            if (!clean.isEmpty()) send(clean, type);
                            return;
                        }
                        Ask.show(MainActivity.this, unsure == 1 ? "Share this video as it is?" : "Share " + unsure + " videos as they are?",
                            "Hidden information could not be removed from " + (unsure == 1 ? "a video" : unsure + " videos") + ": the kind of file is unusual, or the phone has too little free space. "
                            + (unsure == 1 ? "It" : "They") + " may still show where " + (unsure == 1 ? "it was" : "they were") + " recorded.",
                            new String[]{"Cancel", "Share anyway"}, new Ask.Pick() {
                                @Override public void pick(int which) { if (which == 1) send(all, type); }
                            });
                    }
                });
            }
        });
    }

    private void send(ArrayList<Uri> uris, String type) {
        Intent i = new Intent(uris.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE).setType(type);
        if (uris.size() == 1) i.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        ClipData clip = ClipData.newRawUri("", uris.get(0));
        for (int n = 1; n < uris.size(); n++) clip.addItem(new ClipData.Item(uris.get(n)));
        i.setClipData(clip);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, null));
        selected.clear();
        refresh();
    }

    /** bin, restore or delete. Android itself asks the person to confirm each one. */
    private void change(final List<Media.Item> items, final String what) {
        ArrayList<Uri> uris = new ArrayList<Uri>();
        for (Media.Item i : items) uris.add(i.uri);
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                PendingIntent p = what.equals("delete")
                    ? (PendingIntent) MediaStore.class.getMethod("createDeleteRequest", ContentResolver.class, Collection.class).invoke(null, getContentResolver(), uris)
                    : (PendingIntent) MediaStore.class.getMethod("createTrashRequest", ContentResolver.class, Collection.class, boolean.class)
                        .invoke(null, getContentResolver(), uris, what.equals("bin"));
                startIntentSenderForResult(p.getIntentSender(), CHANGE, null, 0, 0, 0);
            } catch (Exception e) {
                Log.w("OsmiumGallery", "Change refused", e);
                toast("Your phone did not allow that");
            }
            return;
        }
        Ask.show(this, items.size() == 1 ? "Delete this for good?" : "Delete " + items.size() + " for good?", "This cannot be undone.",
            new String[]{"Cancel", "Delete"}, new Ask.Pick() {
                @Override public void pick(int which) { if (which == 1) deleteOld(items, 0); }
            });
    }

    /** Android 10 asks about each photo that another app saved, one at a time. */
    private void deleteOld(final List<Media.Item> items, int from) {
        for (int n = from; n < items.size(); n++) {
            try {
                getContentResolver().delete(items.get(n).uri, null, null);
            } catch (SecurityException e) {
                if (!(e instanceof RecoverableSecurityException)) {
                    toast("Your phone did not allow that");
                    return;
                }
                final int again = n;
                retry = new Runnable() { @Override public void run() { deleteOld(items, again); } };
                try {
                    startIntentSenderForResult(((RecoverableSecurityException) e).getUserAction().getActionIntent().getIntentSender(), CHANGE, null, 0, 0, 0);
                } catch (IntentSender.SendIntentException x) {
                    toast("Your phone did not allow that");
                }
                return;
            }
        }
        selected.clear();
        load();
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code != CHANGE) return;
        Runnable next = retry;
        retry = null;
        if (result != RESULT_OK) return;
        if (next != null) next.run();
        else selected.clear();
        load();
    }

    // ---------------------------------------------------------------- building the screen

    private void build() {
        boolean open = viewer != null;
        if (open) closeViewerOnly();
        root = new FrameLayout(this);
        root.setBackgroundColor(skin.bg);
        getWindow().setBackgroundDrawable(new ColorDrawable(skin.bg));
        page = column();
        title = label("Gallery", dot, 44, skin.fg);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        page.addView(title, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout middle = new FrameLayout(this);
        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(new ColorDrawable(0));
        list.setVerticalScrollBarEnabled(false);
        list.setClipToPadding(false);
        list.setPadding(0, dp(12), 0, dp(12));
        list.setRecyclerListener(new AbsListView.RecyclerListener() { @Override public void onMovedToScrapHeap(View v) { v.animate().cancel(); } });
        list.setAdapter(adapter = new Rows());
        middle.addView(list, new FrameLayout.LayoutParams(-1, -1));
        empty = label("", text, 16, skin.mute);
        empty.setGravity(Gravity.CENTER);
        empty.setLineSpacing(dp(4), 1);
        empty.setPadding(dp(28), 0, dp(28), 0);
        empty.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (!allowed()) ask(); } });
        middle.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        page.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));

        bar = row();
        page.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                insetTop = in.getSystemWindowInsetTop();
                insetBottom = in.getSystemWindowInsetBottom();
                pad();
                return in;
            }
        });
        setContentView(root);
        bars();
        pad();
        root.requestApplyInsets();
        refresh();
    }

    private void bars() {
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (skin.light && viewer == null) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10; // 0x10: light navigation bar
        getWindow().getDecorView().setSystemUiVisibility(flags);
        Skin.plainBars(getWindow());
    }

    private void pad() {
        page.setPadding(dp(14), insetTop + dp(16), dp(14), insetBottom + dp(10));
        if (viewPage == null) return;
        viewTop.setPadding(dp(20), insetTop + dp(14), dp(20), dp(28));
        viewBar.setPadding(dp(10), dp(28), dp(10), insetBottom + dp(14));
    }

    private void fillBar() {
        bar.removeAllViews();
        if (selected.isEmpty()) {
            String[] names = {"Photos", "Albums", "Bin"};
            for (int n = 0; n < names.length; n++) {
                final int to = n;
                TextView t = action(bar, names[n], false, new Runnable() {
                    @Override public void run() {
                        tab = to;
                        album = null;
                        refresh();
                        list.setSelection(0);
                    }
                });
                t.setSelected(tab == n);
                if (tab == n) {
                    t.setTextColor(skin.bg);
                    t.setBackground(ripple(round(skin.fg, 25)));
                }
            }
            return;
        }
        final List<Media.Item> picked = new ArrayList<Media.Item>();
        for (Media.Item i : shown) if (selected.contains(i.id)) picked.add(i);
        if (tab == BIN) {
            action(bar, "Restore", false, new Runnable() { @Override public void run() { change(picked, "restore"); } });
            action(bar, "Delete forever", false, new Runnable() { @Override public void run() { change(picked, "delete"); } });
        } else {
            action(bar, "Share", false, new Runnable() { @Override public void run() { share(picked); } });
            action(bar, "Delete", false, new Runnable() { @Override public void run() { change(picked, "bin"); } });
        }
        action(bar, "Cancel", false, new Runnable() { @Override public void run() { selected.clear(); refresh(); } });
    }

    private TextView action(LinearLayout into, String s, boolean dark, final Runnable run) {
        TextView t = label(s, bold, 15, dark ? Color.WHITE : skin.fg);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setBackground(ripple(round(dark ? 0xFF1F1F1F : skin.card, 25)));
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { run.run(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), s.length() > 10 ? 1.5f : 1);
        lp.setMargins(dp(3), dp(4), dp(3), dp(4)); // equal, or a centred row cuts the bottom off
        into.addView(t, lp);
        return t;
    }

    // ---------------------------------------------------------------- small helpers

    private static String time(long ms) {
        long s = Math.round(ms / 1000.0);
        return s >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBaselineAligned(false);
        return l;
    }

    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(margin);
        return lp;
    }

    private TextView label(String s, Typeface face, int size, int colour) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTypeface(face);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(colour);
        t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable round(int colour, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(colour);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private Drawable ripple(Drawable d) {
        return new RippleDrawable(ColorStateList.valueOf(skin.mute & 0x55FFFFFF), d, null);
    }
}
