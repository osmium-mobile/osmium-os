package os.osmium.themes;

import android.app.UiModeManager;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.provider.Settings;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

import os.osmium.ui.Skin;

/** Puts a theme on the phone itself: Android's own colours, dark mode and wallpaper. */
final class Phone {
    private static final String KEY = "theme_customization_overlay_packages", OURS = "android.theme.customization.";

    static boolean canTheme(Context c) { return c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED; }

    /** Android builds all its colours from one colour and a style. */
    static String system(String old, Skin s, long now) {
        JSONObject o;
        try {
            o = new JSONObject(old == null ? "{}" : old);
        } catch (JSONException e) {
            o = new JSONObject();
        }
        float[] hsv = new float[3];
        Color.colorToHSV(s.accent, hsv);
        boolean grey = hsv[1] < .08f;
        float[] base = new float[3];
        Color.colorToHSV(s.bg, base);
        // Tinted one-colour themes such as Blueprint take their colour from the page.
        int seed = grey && base[1] > .3f ? Color.HSVToColor(new float[]{base[0], .7f, .9f}) : s.accent;
        String hex = String.format(Locale.US, "%06X", seed & 0xFFFFFF);
        try {
            o.put(OURS + "system_palette", hex).put(OURS + "accent_color", hex).put(OURS + "color_source", "preset")
                .put(OURS + "theme_style", grey && base[1] <= .3f ? "MONOCHROMATIC" : hsv[1] > .6f ? "VIBRANT" : "TONAL_SPOT").put("_applied_timestamp", now);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return o.toString();
    }

    static boolean apply(Context c, Skin s) {
        if (!canTheme(c)) return false;
        String old = Settings.Secure.getString(c.getContentResolver(), KEY);
        if (!Store.prefs(c).contains("before")) Store.prefs(c).edit().putString("before", old == null ? "" : old).apply();
        try {
            Settings.Secure.putString(c.getContentResolver(), KEY, system(old, s, System.currentTimeMillis()));
        } catch (SecurityException e) {
            return false;
        }
        night(c, s.light ? UiModeManager.MODE_NIGHT_NO : UiModeManager.MODE_NIGHT_YES);
        return true;
    }

    /** Back to the colours the phone had before the first theme. A wallpaper drawn here still needs repaint() after this. */
    static void undo(Context c) {
        String before = Store.prefs(c).getString("before", null);
        if (before != null && canTheme(c)) Settings.Secure.putString(c.getContentResolver(), KEY, before.isEmpty() ? null : before);
        Store.prefs(c).edit().remove("before").remove("paper").remove("chosen").remove("surface").remove("touch").remove("buzz").apply();
        c.getContentResolver().notifyChange(Current.URI, null);
    }

    private static void night(Context c, int mode) {
        try {
            ((UiModeManager) c.getSystemService(Context.UI_MODE_SERVICE)).setNightMode(mode);
        } catch (RuntimeException notAllowed) { /* the person can still switch it in Settings */ }
    }

    static Bitmap wallpaper(Skin s, int pattern, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Patterns.draw(new Canvas(b), s, pattern, 0, 0, w, h);
        return b;
    }

    /** The wallpaper now on the home screen (1) or lock screen (2). Below 1 when there is none of its own. */
    static int paperNow(Context c, int which) {
        try {
            return (Integer) WallpaperManager.class.getMethod("getWallpaperId", int.class).invoke(WallpaperManager.getInstance(c), which);
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    /** The pattern on the home screen now, or 0 when the wallpaper there is not one of ours. */
    static int ours(Context c) {
        int pattern = Store.prefs(c).getInt("pattern", 0), drawn = Store.prefs(c).getInt("drawn", 0);
        return pattern > 0 && pattern < Patterns.NAMES.length && drawn > 0 && drawn == paperNow(c, 1) ? pattern : 0;
    }

    /** Draws our wallpaper again in the colours Osmium apps wear now. Anything the person has put there since is left alone. */
    static synchronized boolean repaint(Context c) {
        int pattern = ours(c);
        if (pattern == 0) return false;
        int lock = paperNow(c, 2);
        return wallpaper(c, Skin.shared(c), pattern, lock > 0 && lock != Store.prefs(c).getInt("drawnLock", 0) ? 1 : 3);
    }

    static boolean wallpaper(Context c, Skin s, int pattern) { return wallpaper(c, s, pattern, 3); }

    /** {@code where}: 1 for the home screen, 3 for the lock screen too. */
    private static synchronized boolean wallpaper(Context c, Skin s, int pattern, int where) {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        ((android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(m);
        Bitmap b = wallpaper(s, pattern, Math.min(m.widthPixels, m.heightPixels), Math.max(m.widthPixels, m.heightPixels));
        try {
            WallpaperManager w = WallpaperManager.getInstance(c);
            Object id = WallpaperManager.class.getMethod("setBitmap", Bitmap.class, Rect.class, boolean.class, int.class).invoke(w, b, null, true, where);
            // "paper" tells Home that it goes with the theme. The rest is for drawing it again in other colours.
            Store.prefs(c).edit().putInt("paper", (Integer) id).putInt("drawn", (Integer) id).putInt("pattern", pattern).apply();
            if (where == 3) Store.prefs(c).edit().putInt("drawnLock", paperNow(c, 2)).apply(); // else the lock screen holds the person's own
            c.getContentResolver().notifyChange(Current.URI, null);
            return (Integer) id > 0;
        } catch (ReflectiveOperationException e) {
            return false;
        } finally {
            b.recycle();
        }
    }
}
