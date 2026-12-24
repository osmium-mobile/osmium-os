package os.osmium.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import os.osmium.ui.Look;
import os.osmium.ui.Skin;

/** Finished icons and names, kept on storage. Asking Android for them opens every app's files inside our own memory, so it is done once per app version. */
final class Kept {
    private static final int VERSION = 1; // raise when Icons draws differently
    private final Context c;
    private final File dir;
    private final SharedPreferences names;
    private final Set<String> used = new HashSet<>(), usedNames = new HashSet<>();
    private final Set<ComponentName> calendars = new HashSet<>();
    private final int day;
    private final Typeface face;
    int drawn; // how many had to be made new

    Kept(Context c, int day, Typeface face) {
        this.c = c;
        this.day = day;
        this.face = face;
        Intent calendar = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR);
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(calendar, 0)) calendars.add(new ComponentName(r.activityInfo.packageName, r.activityInfo.name));
        dir = new File(c.getCacheDir(), "icons");
        dir.mkdirs();
        names = c.getSharedPreferences("names", Context.MODE_PRIVATE);
    }

    private String id(LauncherActivityInfo a) {
        long when = 0;
        try {
            when = c.getPackageManager().getPackageInfo(a.getComponentName().getPackageName(), 0).lastUpdateTime;
        } catch (PackageManager.NameNotFoundException gone) { /* it is about to leave the list */ }
        return a.getComponentName().flattenToString() + "@" + when;
    }

    String label(LauncherActivityInfo a) {
        String key = id(a) + "@" + Locale.getDefault();
        usedNames.add(key);
        String s = names.getString(key, null);
        if (s == null) {
            s = String.valueOf(a.getLabel());
            names.edit().putString(key, s).apply();
        }
        return s;
    }

    /** One broken icon must never take the home screen down. */
    Bitmap icon(LauncherActivityInfo a, int size, int shape, boolean themed, Skin s, Look l) {
        boolean dated = calendars.contains(a.getComponentName());
        String style = (dated ? "day " + day + "," : "") + VERSION + "," + size + "," + shape + "," + themed + "," + l.surface + "," + s.bg + "," + s.card + "," + s.fg + "," + s.accent + "," + s.second + "," + s.light;
        String name = Integer.toHexString(id(a).hashCode()) + "-" + a.getComponentName().getClassName().length() + "-" + Integer.toHexString(style.hashCode()) + ".png";
        used.add(name);
        File f = new File(dir, name);
        if (f.exists()) {
            Bitmap b = BitmapFactory.decodeFile(f.getPath());
            if (b != null) return b;
        }
        drawn++;
        try {
            Bitmap b = dated ? Icons.today(day, face, size, shape, themed, s, l) : Icons.render(a.getIcon(0), size, shape, themed, s, l);
            File part = new File(dir, name + ".part");
            try (FileOutputStream o = new FileOutputStream(part)) {
                b.compress(Bitmap.CompressFormat.PNG, 100, o);
            }
            part.renameTo(f);
            return b;
        } catch (IOException | RuntimeException e) {
            Log.w("OsmiumHome", "Icon failed: " + a.getComponentName(), e);
            return null;
        }
    }

    /** After a full list: forgets everything that was not needed. */
    void close() {
        if (used.isEmpty()) return;
        File[] all = dir.listFiles();
        if (all != null) for (File f : all) if (!used.contains(f.getName())) f.delete();
        SharedPreferences.Editor e = names.edit();
        for (String k : names.getAll().keySet()) if (!usedNames.contains(k)) e.remove(k);
        e.apply();
    }
}
