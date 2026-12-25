package os.osmium.home;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import os.osmium.ui.DotGrid;
import os.osmium.ui.Look;
import os.osmium.ui.Skin;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int HOME = 0, DRAWER = 1, CUSTOMISE = 2;
    private static final int MAX_FAVOURITES = 8;

    static final class App {
        ComponentName cn;
        String label;
        Bitmap icon;
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;
    private LauncherApps launcherApps;
    private Typeface dot, text, bold;
    private Skin skin;
    private Look look = new Look(0, 0, false);
    private boolean fromThemes;

    private List<App> apps = new ArrayList<App>();
    private final List<App> shown = new ArrayList<App>();
    private int styleRun = 0;
    private int iconDay; // the date on the calendar icon, 0 until icons are first asked for
    private int screen = HOME;
    private int insetTop, insetBottom;
    private int battery = -1;
    private boolean charging;

    private Root root;
    private View home, customise;
    private ViewGroup drawer;
    private LinearLayout favourites;
    private TextView clock, date, batteryText, yearText, empty;
    TextView alarm;
    private DotGrid batteryDots, yearDots;
    private EditText search;
    private GridView grid;
    private AppAdapter adapter;

    // ---------------------------------------------------------------- lifecycle

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("home", MODE_PRIVATE);
        installCrashRecorder();
        launcherApps = (LauncherApps) getSystemService(LAUNCHER_APPS_SERVICE);
        dot = Typeface.createFromAsset(getAssets(), "doto.ttf");
        text = Typeface.createFromAsset(getAssets(), "geist-regular.ttf");
        bold = Typeface.createFromAsset(getAssets(), "geist-semibold.ttf");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        build();
        launcherApps.registerCallback(packages, ui);
        loadApps();
        showLastCrash();
    }

    @Override protected void onStart() {
        super.onStart();
        Skin now = Skin.chosen(this);
        boolean restyled = !wanted().same(look);
        if (restyled || (now != null ? !now.same(skin) : fromThemes)) { // the theme changed while we were away
            build();
            restyleIcons();
        }
        else backdrop(); // the wallpaper may have changed too
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(ticks, f);
        watchWallpaper(true);
        refresh();
        warmLater();
    }

    @Override protected void onStop() {
        closeMenu();
        unregisterReceiver(ticks);
        watchWallpaper(false);
        ui.removeCallbacks(warm);
        if (open == 0) drawer.setVisibility(View.INVISIBLE); // coming back should only have to draw home
        super.onStop();
    }

    @Override protected void onDestroy() {
        launcherApps.unregisterCallback(packages);
        worker.shutdownNow();
        super.onDestroy();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        closeMenu();
        show(HOME, false);
    }

    @Override public void onBackPressed() {
        if (menu != null) {
            closeMenu();
            return;
        }
        if (screen != HOME) show(HOME, false);
    }

    private final BroadcastReceiver ticks = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) {
                int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int scale = Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
                battery = level * 100 / scale;
                charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            }
            refresh();
        }
    };

    private final LauncherApps.Callback packages = new LauncherApps.Callback() {
        @Override public void onPackageRemoved(String p, UserHandle u) { loadApps(); }
        @Override public void onPackageAdded(String p, UserHandle u) { loadApps(); }
        @Override public void onPackageChanged(String p, UserHandle u) { loadApps(); }
        @Override public void onPackagesAvailable(String[] p, UserHandle u, boolean r) { loadApps(); }
        @Override public void onPackagesUnavailable(String[] p, UserHandle u, boolean r) { loadApps(); }
    };

    // ---------------------------------------------------------------- crash report

    private void installCrashRecorder() {
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                StringWriter w = new StringWriter();
                e.printStackTrace(new PrintWriter(w));
                prefs.edit().putString("crash", w.toString()).commit();
                if (old != null) old.uncaughtException(t, e);
            }
        });
    }

    private void showLastCrash() {
        final String crash = prefs.getString("crash", null);
        if (crash == null) return;
        prefs.edit().remove("crash").apply();
        new AlertDialog.Builder(this)
            .setTitle("Osmium Home crashed last time")
            .setMessage(crash)
            .setPositiveButton("Copy report", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cb.setPrimaryClip(ClipData.newPlainText("Osmium Home crash", crash));
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    // ---------------------------------------------------------------- apps

    private void loadApps() {
        final Skin s = skin;
        final Look l = look;
        final int run = ++styleRun, shape = shape(), size = dp(56), day = iconDay = today();
        final boolean themed = themedIcons();
        worker.execute(new Runnable() {
            @Override public void run() {
                final List<App> found = new ArrayList<App>();
                Kept kept = new Kept(MainActivity.this, day, bold);
                try {
                    for (LauncherActivityInfo info : launcherApps.getActivityList(null, Process.myUserHandle())) {
                        if (info.getComponentName().getPackageName().equals(getPackageName())) continue;
                        App a = new App();
                        a.cn = info.getComponentName();
                        a.label = kept.label(info);
                        a.icon = kept.icon(info, size, shape, themed, s, l);
                        found.add(a);
                    }
                } catch (RuntimeException e) {
                    Log.e("OsmiumHome", "Could not list apps", e);
                }
                final Collator order = Collator.getInstance();
                Collections.sort(found, new Comparator<App>() {
                    @Override public int compare(App a, App b) { return order.compare(a.label, b.label); }
                });
                kept.close();
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed()) return;
                        apps = found;
                        if (run != styleRun) restyleIcons();
                        chooseFirstFavourites();
                        fillFavourites();
                        filter();
                    }
                });
            }
        });
    }

    private void restyleIcons() {
        final Skin s = skin;
        final Look l = look;
        final int run = ++styleRun, shape = shape(), size = dp(56), day = iconDay = today();
        final boolean themed = themedIcons();
        final List<App> list = apps;
        worker.execute(new Runnable() {
            @Override public void run() {
                final Bitmap[] fresh = new Bitmap[list.size()];
                Kept kept = new Kept(MainActivity.this, day, bold);
                try {
                    List<LauncherActivityInfo> all = launcherApps.getActivityList(null, Process.myUserHandle());
                    for (int i = 0; i < fresh.length; i++) for (LauncherActivityInfo info : all)
                        if (info.getComponentName().equals(list.get(i).cn)) fresh[i] = kept.icon(info, size, shape, themed, s, l);
                } catch (RuntimeException e) {
                    Log.e("OsmiumHome", "Could not redraw icons", e);
                    return;
                }
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed() || run != styleRun) return;
                        for (int i = 0; i < fresh.length; i++) list.get(i).icon = fresh[i];
                        fillFavourites();
                        adapter.notifyDataSetChanged();
                    }
                });
            }
        });
    }

    /** Whichever clock app this phone uses for alarms. */
    App clockApp() {
        ResolveInfo r = getPackageManager().resolveActivity(new Intent("android.intent.action.SHOW_ALARMS"), 0);
        String p = r == null || r.activityInfo == null ? "" : r.activityInfo.packageName;
        for (App a : apps) if (a.cn.getPackageName().equals(p)) return a;
        for (App a : apps) if (a.cn.getPackageName().contains("deskclock")) return a;
        return null;
    }

    /** Whether a clock app made this, and not a calendar or some other app. */
    private boolean isClock(PendingIntent by) {
        String p = by == null ? null : by.getCreatorPackage();
        if (p == null) return false;
        if (p.contains("deskclock")) return true;
        return !getPackageManager().queryIntentActivities(new Intent("android.intent.action.SHOW_ALARMS").setPackage(p), 0).isEmpty();
    }

    private void openClock() {
        App a = clockApp();
        if (a != null) open(a);
        else Toast.makeText(this, "No clock app found", Toast.LENGTH_SHORT).show();
    }

    private void open(App a) {
        look.tick(root);
        try {
            launcherApps.startMainActivity(a.cn, Process.myUserHandle(), null, null);
        } catch (RuntimeException e) {
            Toast.makeText(this, "Could not open " + a.label, Toast.LENGTH_SHORT).show();
        }
    }

    private App find(String flat) {
        for (App a : apps) if (a.cn.flattenToString().equals(flat)) return a;
        return null;
    }

    private List<String> favouriteIds() {
        String saved = prefs.getString("favourites", "");
        return saved.isEmpty() ? new ArrayList<String>() : new ArrayList<String>(Arrays.asList(saved.split("\n")));
    }

    private void saveFavourites(List<String> ids) {
        prefs.edit().putString("favourites", TextUtils.join("\n", ids)).apply();
        fillFavourites();
    }

    private void chooseFirstFavourites() {
        if (prefs.contains("favourites") || apps.isEmpty()) return;
        Intent[] wanted = {
            new Intent(Intent.ACTION_DIAL),
            new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            new Intent(Intent.ACTION_MAIN).setPackage("os.osmium.gallery"),
            new Intent(Intent.ACTION_MAIN).setPackage("os.osmium.privacy"),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
            new Intent(Settings.ACTION_SETTINGS),
        };
        List<String> ids = new ArrayList<String>();
        for (Intent i : wanted) {
            ResolveInfo r = getPackageManager().resolveActivity(i, 0);
            if (ids.size() >= MAX_FAVOURITES) break;
            if (r == null || r.activityInfo == null) continue;
            for (App a : apps) {
                String id = a.cn.flattenToString();
                if (a.cn.getPackageName().equals(r.activityInfo.packageName) && !ids.contains(id)) {
                    ids.add(id);
                    break;
                }
            }
        }
        for (App a : apps) {
            if (ids.size() >= MAX_FAVOURITES) break;
            String id = a.cn.flattenToString();
            if (!ids.contains(id)) ids.add(id);
        }
        prefs.edit().putString("favourites", TextUtils.join("\n", ids)).apply();
    }

    private void appMenu(final App a) {
        final String id = a.cn.flattenToString();
        final boolean pinned = favouriteIds().contains(id);
        openMenu(a.label, new String[]{pinned ? "Remove from home" : "Add to home", "App info", "Uninstall"}, new Pick() {
            @Override public void pick(int which) {
                try {
                    if (which == 0) {
                        List<String> ids = favouriteIds();
                        if (pinned) {
                            ids.remove(id);
                        } else {
                            // Forget apps that are no longer installed before counting the free places.
                            for (int i = ids.size() - 1; i >= 0; i--) if (find(ids.get(i)) == null) ids.remove(i);
                            if (ids.size() >= MAX_FAVOURITES) {
                                Toast.makeText(MainActivity.this, "Home is full. Remove an app first.", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            ids.add(id);
                        }
                        saveFavourites(ids);
                    } else if (which == 1) {
                        launcherApps.startAppDetailsActivity(a.cn, Process.myUserHandle(), null, null);
                    } else {
                        startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.cn.getPackageName())));
                    }
                } catch (RuntimeException e) {
                    Toast.makeText(MainActivity.this, "Your phone did not allow that", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private View menu; // the open menu with the veil around it, or null

    /** A menu in the theme's own colours and surface. A touch anywhere else closes it. */
    private void openMenu(String title, String[] options, final Pick pick) {
        closeMenu();
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(), 0);
        float px = getResources().getDisplayMetrics().density;
        FrameLayout veil = new FrameLayout(this);
        veil.setBackgroundColor(veiled(.6f));
        veil.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) { // only touches the options did not take arrive here
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) closeMenu();
                return true;
            }
        });
        LinearLayout panel = column();
        panel.setPadding(dp(10), dp(20), dp(10), dp(10));
        panel.setBackground(look.sheet(skin, dp(28), px));
        TextView head = label(title, bold, 19, skin.fg);
        head.setShadowLayer(0, 0, 0, 0);
        head.setSingleLine(true);
        head.setEllipsize(TextUtils.TruncateAt.END);
        head.setPadding(dp(14), 0, dp(14), dp(10));
        panel.addView(head, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < options.length; i++) {
            final int n = i;
            TextView t = label(options[i], text, 16, skin.fg);
            t.setShadowLayer(0, 0, 0, 0);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding(dp(14), 0, dp(14), 0);
            look.feel(t, new ColorDrawable(0), skin.fg, skin.accent, dp(18), px);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    look.tick(root);
                    closeMenu();
                    pick.pick(n);
                }
            });
            panel.addView(t, new LinearLayout.LayoutParams(-1, dp(52)));
        }
        int wide = Math.min(dp(340), getResources().getDisplayMetrics().widthPixels - dp(40));
        veil.addView(panel, new FrameLayout.LayoutParams(wide, -2, Gravity.CENTER));
        root.addView(veil, new FrameLayout.LayoutParams(-1, -1));
        menu = veil;
        heard();
        veil.setAlpha(0);
        veil.animate().alpha(1).setDuration(120);
        panel.setScaleX(.95f);
        panel.setScaleY(.95f);
        panel.animate().scaleX(1).scaleY(1).setDuration(160).setInterpolator(new android.view.animation.DecelerateInterpolator());
    }

    private void closeMenu() {
        if (menu == null) return;
        final View old = menu;
        final ViewGroup in = root;
        menu = null;
        heard();
        in.getOverlay().add(old); // still seen while it fades, but no longer in the way of a finger
        old.animate().alpha(0).setDuration(110).withEndAction(new Runnable() {
            @Override public void run() { in.getOverlay().remove(old); }
        });
    }

    // ---------------------------------------------------------------- settings

    private int shape() { return Math.max(0, Math.min(Icons.SHAPES.length - 1, prefs.getInt("shape", 0))); }
    private boolean themedIcons() { return prefs.getBoolean("themed", true); }

    private void changed() {
        int keep = screen;
        int scroll = customise instanceof ScrollView ? customise.getScrollY() : 0;
        build();
        show(keep, false);
        final int y = scroll;
        customise.post(new Runnable() { @Override public void run() { customise.scrollTo(0, y); } });
        restyleIcons();
    }

    // ---------------------------------------------------------------- building the screens

    Look tried; // tests put a look on without choosing it

    private Look wanted() { return tried != null ? tried : Look.chosen(this); }

    void wear(Look l) {
        tried = l;
        build();
        restyleIcons();
    }

    private void build() {
        skin = Skin.chosen(this);
        look = wanted();
        fromThemes = skin != null; // Osmium Themes decides when it is there
        if (!fromThemes) skin = Skin.at(prefs.getInt("theme", 0));
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (skin.light) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10; // 0x10: light navigation bar
        getWindow().getDecorView().setSystemUiVisibility(flags);
        Skin.plainBars(getWindow());

        closeMenu();
        root = new Root(this);
        home = buildHome();
        drawer = buildDrawer();
        customise = buildCustomise();
        backdrop();
        root.addView(home, new FrameLayout.LayoutParams(-1, -1));
        root.addView(drawer, new FrameLayout.LayoutParams(-1, -1));
        root.addView(customise, new FrameLayout.LayoutParams(-1, -1));
        customise.setVisibility(View.GONE);
        drawer.setVisibility(View.INVISIBLE);
        drawer.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        screen = HOME;
        scrolling = false;
        if (sliding != null) sliding.cancel();
        slide(0);
        warmLater();
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                insetTop = in.getSystemWindowInsetTop();
                insetBottom = in.getSystemWindowInsetBottom();
                pad();
                return in;
            }
        });
        setContentView(root);
        pad();
        root.requestApplyInsets();
        fillFavourites();
        filter();
        refresh();
    }

    /** Quiet text, but not on something see-through, where it would be hard to read. */
    private int soft() { return look.surface == Look.SOLID ? skin.mute : skin.fg; }

    private boolean wallpaper() { return prefs.getBoolean("wallpaper", true); }

    /** Android draws the wallpaper behind this window, so showing it takes no memory here. A veil of the theme's colour keeps text readable. */
    private void backdrop() {
        if (wallpaper()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
        getWindow().setBackgroundDrawable(new ColorDrawable(wallpaper() ? 0 : skin.bg));
        homeVeil = wallpaper() ? veil() : 1;
        drawerVeil = wallpaper() ? Math.max(.72f, homeVeil) : 1;
        root.setBackgroundColor(veiled(homeVeil + (drawerVeil - homeVeil) * open));
    }

    private float homeVeil = 1, drawerVeil = 1;
    private Object wallpaperWatch;

    /** A new wallpaper can arrive a moment after its theme, and needs its own veil. */
    private void watchWallpaper(boolean on) {
        try { // newer than the Android version this is compiled against
            Class<?> heard = Class.forName("android.app.WallpaperManager$OnColorsChangedListener");
            android.app.WallpaperManager m = android.app.WallpaperManager.getInstance(this);
            if (wallpaperWatch == null) wallpaperWatch = java.lang.reflect.Proxy.newProxyInstance(heard.getClassLoader(), new Class<?>[]{heard}, new java.lang.reflect.InvocationHandler() {
                @Override public Object invoke(Object p, java.lang.reflect.Method c, Object[] a) {
                    if (c.getName().equals("onColorsChanged") && !isDestroyed()) backdrop();
                    if (c.getName().equals("hashCode")) return System.identityHashCode(p);
                    if (c.getName().equals("equals")) return p == a[0];
                    return c.getName().equals("toString") ? "wallpaper watch" : null;
                }
            });
            if (on) m.getClass().getMethod("addOnColorsChangedListener", heard, Handler.class).invoke(m, wallpaperWatch, ui);
            else m.getClass().getMethod("removeOnColorsChangedListener", heard).invoke(m, wallpaperWatch);
        } catch (Exception notThere) { /* the veil is set again at the next visit */ }
    }

    private int veiled(float much) { return skin.bg & 0xFFFFFF | Math.round(255 * much) << 24; }

    /** As thin as the wallpaper's main colour allows. */
    private float veil() {
        if (Look.ownPaper(this)) return .2f; // drawn from these very colours
        int main;
        try { // newer than the Android version this is compiled against
            Object colours = android.app.WallpaperManager.class.getMethod("getWallpaperColors", int.class).invoke(android.app.WallpaperManager.getInstance(this), 1);
            Object c = colours.getClass().getMethod("getPrimaryColor").invoke(colours);
            main = (Integer) c.getClass().getMethod("toArgb").invoke(c);
        } catch (Exception unknown) {
            return .5f;
        }
        for (float v = .2f; v < .9f; v += .1f) {
            int seen = 0xFF;
            for (int sh = 16; sh >= 0; sh -= 8) seen = seen << 8 | Math.round((main >> sh & 255) * (1 - v) + (skin.bg >> sh & 255) * v);
            if (Skin.contrast(skin.mute, seen) >= 4.5) return v;
        }
        return .9f;
    }

    private void pad() {
        int side = dp(20);
        home.setPadding(side, insetTop + dp(16), side, insetBottom + dp(16));
        drawer.setPadding(side, insetTop + dp(16), side, insetBottom);
        customise.setPadding(side, insetTop + dp(16), side, insetBottom + dp(16));
    }

    private View buildHome() {
        LinearLayout v = column();
        clock = label("", dot, 104, skin.fg);
        clock.setLetterSpacing(-0.03f);
        clock.setMaxLines(1);
        View.OnClickListener toClock = new View.OnClickListener() {
            @Override public void onClick(View x) { openClock(); }
        };
        clock.setOnClickListener(toClock);
        look.feel(clock, new ColorDrawable(0), skin.fg, skin.accent, dp(20), getResources().getDisplayMetrics().density);
        v.addView(clock, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout line = row();
        date = label("", text, 15, skin.mute);
        alarm = label("", text, 15, skin.mute);
        alarm.setGravity(Gravity.END);
        alarm.setOnClickListener(toClock);
        line.addView(date, new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(alarm, new LinearLayout.LayoutParams(-2, -2));
        v.addView(line, top(4));

        boolean showBattery = prefs.getBoolean("battery", true), showYear = prefs.getBoolean("year", true);
        batteryText = yearText = null;
        batteryDots = yearDots = null;
        v.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        if (showBattery || showYear) {
            LinearLayout cards = row();
            if (showBattery) {
                batteryText = label("", dot, 26, skin.fg);
                batteryDots = new DotGrid(this, skin.accent, skin.dim);
                cards.addView(card("Battery", batteryText, batteryDots), new LinearLayout.LayoutParams(0, dp(168), 1));
            }
            if (showYear) {
                yearText = label("", dot, 26, skin.fg);
                yearDots = new DotGrid(this, skin.accent, skin.dim);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(168), 1);
                if (showBattery) lp.leftMargin = dp(12);
                cards.addView(card("Year", yearText, yearDots), lp);
            }
            v.addView(cards, new LinearLayout.LayoutParams(-1, -2));
            v.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        }

        favourites = column();
        favourites.setClipChildren(false); // a touch lights up more than the icon
        v.setClipChildren(false);
        v.setClipToPadding(false);
        v.addView(favourites, new LinearLayout.LayoutParams(-1, -2));
        v.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout bottom = row();
        TextView find = pill("Search apps", false);
        find.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) { show(DRAWER, true); }
        });
        TextView edit = pill("Customise", false);
        edit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) { show(CUSTOMISE, false); }
        });
        bottom.addView(find, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(52));
        lp.leftMargin = dp(8);
        bottom.addView(edit, lp);
        v.addView(bottom, new LinearLayout.LayoutParams(-1, -2));
        v.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View x) { show(CUSTOMISE, false); return true; }
        });
        return v;
    }

    private View card(String title, TextView value, DotGrid dots) {
        LinearLayout c = column();
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        c.setBackground(look.panel(skin, dp(28), skin.fg, getResources().getDisplayMetrics().density));
        LinearLayout head = row();
        head.addView(label(title, text, 14, soft()), new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(value);
        c.addView(head, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1);
        lp.topMargin = dp(10);
        c.addView(dots, lp);
        return c;
    }

    private void fillFavourites() {
        if (favourites == null) return;
        favourites.removeAllViews();
        List<App> pinned = new ArrayList<App>();
        for (String id : favouriteIds()) {
            App a = find(id);
            if (a != null && pinned.size() < MAX_FAVOURITES) pinned.add(a);
        }
        LinearLayout line = null;
        int cells = pinned.isEmpty() ? 0 : (pinned.size() + 3) / 4 * 4;
        for (int i = 0; i < cells; i++) {
            if (i % 4 == 0) {
                line = row();
                line.setClipChildren(false);
                favourites.addView(line, i == 0 ? new LinearLayout.LayoutParams(-1, -2) : top(14));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i >= pinned.size()) {
                line.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1)); // a plain View would otherwise fill the screen
                continue;
            }
            final App a = pinned.get(i);
            View cell = cell();
            bind(cell, a);
            cell.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) { open(a); }
            });
            cell.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View x) { appMenu(a); return true; }
            });
            line.addView(cell, lp);
        }
    }

    private View cell() {
        LinearLayout c = column();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(new ImageView(this), new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView t = label("", text, 13, skin.fg);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(2), 0, dp(2), 0);
        c.addView(t, top(6));
        look.feel(c, c.getChildAt(0), skin.fg, skin.accent, dp(50));
        return c;
    }

    private void bind(View cell, App a) {
        LinearLayout c = (LinearLayout) cell;
        ((ImageView) c.getChildAt(0)).setImageBitmap(a.icon);
        // Our own apps read better here without the family name.
        ((TextView) c.getChildAt(1)).setText(a.label.startsWith("Osmium ") ? a.label.substring(7) : a.label);
    }

    private ViewGroup buildDrawer() {
        LinearLayout v = column();
        v.setClickable(true);
        search = new EditText(this);
        search.setTypeface(text);
        search.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        search.setTextColor(skin.fg);
        search.setHintTextColor(soft());
        search.setHint("Search apps");
        search.setBackground(look.panel(skin, dp(26), skin.fg, getResources().getDisplayMetrics().density));
        search.setPadding(dp(20), 0, dp(20), 0);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        // The no-learning flag asks the keyboard not to remember what is typed here.
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI | 0x1000000);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { filter(); }
        });
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView t, int action, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                if (!shown.isEmpty() && t.length() > 0) open(shown.get(0));
                return true;
            }
        });
        v.addView(search, new LinearLayout.LayoutParams(-1, dp(52)));

        empty = label("No app matches that", text, 15, skin.mute);
        empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);
        v.addView(empty, top(32));

        grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(dp(18));
        grid.setPadding(0, dp(20), 0, dp(20));
        grid.setClipToPadding(false);
        grid.setClipChildren(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setSelector(new ColorDrawable(0));
        adapter = new AppAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View x, int i, long id) { open(shown.get(i)); }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View x, int i, long id) { appMenu(shown.get(i)); return true; }
        });
        grid.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScroll(AbsListView g, int first, int seen, int all) { }
            @Override public void onScrollStateChanged(AbsListView g, int state) {
                scrolling = state != SCROLL_STATE_IDLE;
                layers();
            }
        });
        v.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        return v;
    }

    private final class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View old, ViewGroup parent) {
            View c = old == null ? cell() : old;
            bind(c, shown.get(i));
            return c;
        }
    }

    private void filter() {
        if (adapter == null) return;
        String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        shown.clear();
        List<App> later = new ArrayList<App>();
        for (App a : apps) {
            String l = a.label.toLowerCase(Locale.getDefault());
            if (l.startsWith(q)) shown.add(a);
            else if (l.contains(q)) later.add(a);
        }
        shown.addAll(later);
        empty.setVisibility(shown.isEmpty() && !q.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private View buildCustomise() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(skin.bg);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        LinearLayout v = column();
        sv.addView(v, new FrameLayout.LayoutParams(-1, -2));
        v.addView(label("Customise", dot, 44, skin.fg));

        v.addView(label("Theme", text, 14, skin.mute), top(24));
        int current = Arrays.asList(Skin.ALL).indexOf(skin);
        LinearLayout line = null;
        if (fromThemes) {
            TextView open = pill("Open Osmium Themes", true);
            open.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    Intent i = getPackageManager().getLaunchIntentForPackage("os.osmium.themes");
                    if (i != null) startActivity(i);
                }
            });
            LinearLayout.LayoutParams tall = top(8);
            tall.height = dp(56);
            v.addView(open, tall);
        }
        for (int i = 0; i < Skin.ALL.length && !fromThemes; i++) {
            if (i % 3 == 0) {
                line = row();
                v.addView(line, top(8));
            }
            final int pick = i;
            Skin s = Skin.ALL[i];
            LinearLayout tile = column();
            tile.setPadding(dp(14), dp(12), dp(14), dp(12));
            tile.setGravity(Gravity.BOTTOM);
            GradientDrawable box = round(s.bg, 20);
            box.setStroke(dp(i == current ? 3 : 1), i == current ? skin.fg : skin.dim);
            tile.setBackground(ripple(box));
            TextView twelve = label("12", dot, 36, s.fg), name = label(s.name, bold, 14, s.fg);
            twelve.setShadowLayer(0, 0, 0, 0); // these sit on their own theme's colour, not on the wallpaper
            name.setShadowLayer(0, 0, 0, 0);
            tile.addView(twelve);
            tile.addView(name, top(4));
            tile.setSelected(i == current);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    prefs.edit().putInt("theme", pick).apply();
                    getContentResolver().notifyChange(ThemeProvider.URI, null);
                    changed();
                    new Thread(new Runnable() { @Override public void run() { Look.repaint(getApplicationContext()); } }).start();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1);
            if (i % 3 != 0) lp.leftMargin = dp(8);
            line.addView(tile, lp);
        }

        choices(v, "Icon shape", Icons.SHAPES, shape(), new Pick() {
            @Override public void pick(int i) { prefs.edit().putInt("shape", i).apply(); }
        });
        choices(v, "Icon colours", new String[]{"Match theme", "Original"}, themedIcons() ? 0 : 1, new Pick() {
            @Override public void pick(int i) { prefs.edit().putBoolean("themed", i == 0).apply(); }
        });
        choices(v, "Wallpaper", new String[]{"Show", "Hide"}, wallpaper() ? 0 : 1, new Pick() {
            @Override public void pick(int i) { prefs.edit().putBoolean("wallpaper", i == 0).apply(); }
        });
        choices(v, "Battery widget", new String[]{"Show", "Hide"}, prefs.getBoolean("battery", true) ? 0 : 1, new Pick() {
            @Override public void pick(int i) { prefs.edit().putBoolean("battery", i == 0).apply(); }
        });
        choices(v, "Year widget", new String[]{"Show", "Hide"}, prefs.getBoolean("year", true) ? 0 : 1, new Pick() {
            @Override public void pick(int i) { prefs.edit().putBoolean("year", i == 0).apply(); }
        });

        TextView def = pill("Choose default home app", true);
        def.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                try {
                    startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                } catch (RuntimeException e) {
                    Toast.makeText(MainActivity.this, "Open Settings and search for Default launcher", Toast.LENGTH_LONG).show();
                }
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
        lp.topMargin = dp(28);
        v.addView(def, lp);
        return sv;
    }

    private interface Pick { void pick(int i); }

    private void choices(LinearLayout into, String title, String[] names, int current, final Pick pick) {
        into.addView(label(title, text, 14, skin.mute), top(24));
        LinearLayout line = row();
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            TextView t = pill(names[i], i == current);
            t.setSelected(i == current);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) { pick.pick(n); changed(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
            if (i > 0) lp.leftMargin = dp(8);
            line.addView(t, lp);
        }
        into.addView(line, top(8));
    }

    // ---------------------------------------------------------------- moving between screens

    private static final float AWAY = 100000; // further down than any screen is tall

    private float open; // 0 is home, 1 is the drawer, and a finger can hold it anywhere between
    private android.animation.ValueAnimator sliding;
    private boolean scrolling;

    /** Home sinks away while the drawer rises. The veil behind them changes in place, so no edge is ever seen moving.
     *  Both keep a finished picture of themselves (a layer), also while they cannot be seen, so moving never has to wait for drawing.
     *  Android gives the pictures' memory back as soon as another app covers home. */
    private void slide(float to) {
        open = Math.max(0, Math.min(1, to));
        home.setVisibility(View.VISIBLE);
        if (open > 0) drawer.setVisibility(View.VISIBLE);
        home.setAlpha(Math.max(0, 1 - open / .42f)); // gone before the drawer is easy to see, so the two never mix
        home.setScaleX(1 - .05f * open);
        home.setScaleY(1 - .05f * open);
        drawer.setAlpha(Math.max(0, Math.min(1, (open - .30f) / .45f)));
        drawer.setTranslationY(open > 0 ? (1 - open) * dp(110) : AWAY); // closed, it must not catch touches meant for home
        root.setBackgroundColor(veiled(homeVeil + (drawerVeil - homeVeil) * open));
        layers();
        heard();
    }

    /** A list that scrolls is drawn again in every frame, and a picture of it would only be extra work. */
    private void layers() {
        int kind = scrolling && open == 1 ? View.LAYER_TYPE_NONE : View.LAYER_TYPE_HARDWARE;
        if (drawer.getLayerType() != kind) drawer.setLayerType(kind, null);
        if (home.getLayerType() != View.LAYER_TYPE_HARDWARE) home.setLayerType(View.LAYER_TYPE_HARDWARE, null);
    }

    /** A screen reader should only find what can be seen, and not what a menu covers. */
    private void heard() {
        int yes = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO, no = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS;
        home.setImportantForAccessibility(menu == null && open < 1 ? yes : no);
        drawer.setImportantForAccessibility(menu == null && open > 0 ? yes : no);
    }

    /** Draws the closed drawer ahead of its first use, but only after home itself is on the screen. */
    private final Runnable warm = new Runnable() {
        @Override public void run() {
            drawer.setVisibility(View.VISIBLE);
            root.invalidate(); // Android skips a frame in which nothing visible changed
        }
    };

    private void warmLater() {
        ui.removeCallbacks(warm);
        ui.postDelayed(warm, 600);
    }

    private void slideTo(final int target) {
        if (sliding != null) sliding.cancel();
        sliding = android.animation.ValueAnimator.ofFloat(open, target);
        sliding.setDuration(Math.round(140 + 220 * Math.abs(target - open)));
        sliding.setInterpolator(new android.view.animation.PathInterpolator(.15f, .75f, .2f, 1));
        sliding.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(android.animation.ValueAnimator a) {
                slide((Float) a.getAnimatedValue());
                if (open == 0 && target == 0) {
                    ui.removeCallbacks(tidy);
                    ui.postDelayed(tidy, 60);
                }
            }
        });
        sliding.start();
    }

    /** The next visit starts at the top of the full list. That draws the whole drawer again, so it waits until nothing moves. */
    private final Runnable tidy = new Runnable() {
        @Override public void run() {
            if (open > 0 || search.length() == 0 && !grid.canScrollList(-1)) return;
            if (search.length() > 0) search.setText("");
            grid.setSelection(0);
            root.invalidate(); // as in warm
        }
    };

    private void show(int next, boolean keyboard) {
        int before = screen;
        screen = next;
        customise.setVisibility(next == CUSTOMISE ? View.VISIBLE : View.GONE);
        if (next == CUSTOMISE || before == CUSTOMISE) {
            if (sliding != null) sliding.cancel();
            slide(next == DRAWER ? 1 : 0);
            if (next == CUSTOMISE) home.setVisibility(View.INVISIBLE);
        } else slideTo(next == DRAWER ? 1 : 0);
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (next == DRAWER) {
            drawer.setVisibility(View.VISIBLE);
            drawer.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
            if (keyboard) {
                search.requestFocus();
                imm.showSoftInput(search, 0);
            }
        } else if (search.hasFocus()) { // without it there is no keyboard to hide
            imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
            search.clearFocus();
        }
        if (next != DRAWER) drawer.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); // it is still there, only out of sight
    }

    /** On home, a swipe up pulls the drawer open under the finger and a swipe down opens notifications. In the drawer, a pull down closes it. */
    private final class Root extends FrameLayout {
        private float x0, y0, from;
        private boolean done, atTop, pulling;
        private android.view.VelocityTracker speed;

        Root(Context c) {
            super(c);
            setFocusableInTouchMode(true);
        }

        @Override public void requestDisallowInterceptTouchEvent(boolean no) {
            // Lists ask for this as soon as they scroll, which would hide the closing swipe from us.
        }

        private boolean swipe(MotionEvent e) {
            int what = e.getActionMasked();
            if (what == MotionEvent.ACTION_DOWN) {
                x0 = e.getX();
                y0 = e.getY();
                done = pulling = false;
                atTop = !grid.canScrollVertically(-1);
                if (speed != null) speed.recycle();
                speed = android.view.VelocityTracker.obtain();
            }
            if (speed != null) speed.addMovement(e);
            if (pulling) {
                if (what == MotionEvent.ACTION_MOVE) slide(from + (y0 - e.getY()) / (getHeight() * .5f));
                if (what == MotionEvent.ACTION_UP || what == MotionEvent.ACTION_CANCEL) {
                    pulling = false;
                    speed.computeCurrentVelocity(1000);
                    float up = -speed.getYVelocity();
                    boolean opens = Math.abs(up) > dp(450) ? up > 0 : open > (screen == DRAWER ? .7f : .3f);
                    show(what == MotionEvent.ACTION_CANCEL ? screen : opens ? DRAWER : HOME, false);
                }
                return true;
            }
            if (what != MotionEvent.ACTION_MOVE || done) return false;
            float dx = Math.abs(e.getX() - x0), dy = e.getY() - y0;
            if (Math.abs(dy) < dp(12) || Math.abs(dy) < dx * 1.5f) return false;
            if (screen == HOME && dy < 0 || screen == DRAWER && dy > 0 && atTop) {
                done = pulling = true;
                if (sliding != null) sliding.cancel();
                from = open;
                y0 = e.getY();
                return true;
            }
            if (screen == HOME && dy > dp(40)) {
                done = true;
                openNotifications();
                return true;
            }
            return false;
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) { return menu == null && swipe(e); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            swipe(e);
            return true;
        }
    }

    private void openNotifications() {
        try {
            Object bar = getSystemService("statusbar");
            bar.getClass().getMethod("expandNotificationsPanel").invoke(bar);
        } catch (Exception e) {
            Log.w("OsmiumHome", "This phone does not let apps open notifications", e);
        }
    }

    // ---------------------------------------------------------------- live values

    static CharSequence time(CharSequence t) {
        android.text.SpannableString s = new android.text.SpannableString(t);
        int at = TextUtils.indexOf(t, ':');
        if (at >= 0) s.setSpan(new android.text.style.MetricAffectingSpan() {
            @Override public void updateMeasureState(android.text.TextPaint p) { }
            @Override public void updateDrawState(android.text.TextPaint p) { p.baselineShift -= Math.round(p.getTextSize() * Look.COLON); }
        }, at, at + 1, 0);
        return s;
    }

    int triedDay; // tests see another day without touching the phone's date

    private int today() { return triedDay != 0 ? triedDay : Calendar.getInstance().get(Calendar.DAY_OF_MONTH); }

    void refresh() {
        if (clock == null) return;
        if (iconDay != 0 && iconDay != today()) restyleIcons();
        Date now = new Date();
        boolean h24 = DateFormat.is24HourFormat(this);
        clock.setText(time(DateFormat.format(h24 ? "HH:mm" : "h:mm", now)));
        date.setText(DateFormat.format("EEEE d MMMM", now));

        AlarmManager.AlarmClockInfo next = ((AlarmManager) getSystemService(ALARM_SERVICE)).getNextAlarmClock();
        alarm.setText(next == null ? "" : AlarmLine.text(isClock(next.getShowIntent()), DateFormat.format(h24 ? "EEE HH:mm" : "EEE h:mm a", next.getTriggerTime()).toString(),
            next.getTriggerTime(), Settings.System.getString(getContentResolver(), Settings.System.NEXT_ALARM_FORMATTED)));

        if (batteryDots != null && battery >= 0) {
            batteryText.setText(battery + "%" + (charging ? "+" : ""));
            batteryDots.set((battery + 1) / 2, 50);
            batteryDots.setContentDescription(charging ? "Charging" : "Not charging");
        }
        if (yearDots != null) {
            Calendar c = Calendar.getInstance();
            int day = c.get(Calendar.DAY_OF_YEAR), days = c.getActualMaximum(Calendar.DAY_OF_YEAR);
            yearText.setText(day * 100 / days + "%");
            yearDots.set(day, days);
            yearDots.setContentDescription("Day " + day + " of " + days);
        }
    }

    // ---------------------------------------------------------------- small view helpers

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
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        t.setTextColor(colour);
        t.setIncludeFontPadding(false);
        if (colour != skin.bg && wallpaper()) t.setShadowLayer(dp(4), 0, 0, skin.bg); // stands out on any wallpaper
        return t;
    }

    private TextView pill(String s, boolean solid) {
        TextView t = label(s, bold, 15, solid ? skin.bg : skin.fg);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(18), 0, dp(18), 0);
        float px = getResources().getDisplayMetrics().density;
        look.feel(t, solid ? round(skin.fg, 26) : look.panel(skin, dp(26), skin.fg, px), solid ? skin.bg : skin.fg, skin.accent, dp(26), px);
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
