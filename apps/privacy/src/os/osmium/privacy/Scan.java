package os.osmium.privacy;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads which installed apps hold which access. Nothing leaves the phone: the app has no internet permission. */
final class Scan {
    static final class App {
        String pkg, label, note = "";
        boolean system;
    }

    static final class Group {
        final String title;
        final String why;
        final String[] perms;
        final List<App> apps = new ArrayList<>();
        int yours;

        Group(String title, String why, String... perms) {
            this.title = title;
            this.why = why;
            this.perms = perms;
        }
    }

    private static final String BG = "android.permission.ACCESS_BACKGROUND_LOCATION";
    /** Preinstalled analytics, ad and hidden helper services. */
    private static final Set<String> TRACKERS = new HashSet<>(Arrays.asList(
            "com.miui.analytics", "com.miui.msa.global", "com.miui.daemon", "com.xiaomi.joyose",
            "com.facebook.services", "com.facebook.system", "com.facebook.appmanager",
            "com.facemoji.lite.xiaomi"));

    static List<Group> run(Context c) {
        List<Group> groups = new ArrayList<>();
        groups.add(new Group("Camera", "Can take photos and video", Manifest.permission.CAMERA));
        groups.add(new Group("Microphone", "Can record sound", Manifest.permission.RECORD_AUDIO));
        groups.add(new Group("Location", "Can see where you are",
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION));
        groups.add(new Group("SMS", "Can read messages, OTPs included",
                Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS));
        groups.add(new Group("Contacts", "Can read your contact list", Manifest.permission.READ_CONTACTS));
        groups.add(new Group("Call history", "Can see who you called", Manifest.permission.READ_CALL_LOG));
        Group screen = new Group("Screen reading", "Accessibility access: can read and press anything on screen");
        Group notes = new Group("Notification reading", "Can read every notification");
        Group track = new Group("Known trackers", "Analytics, ad and hidden helper apps found on this phone");

        Set<String> readers = packages(c, "enabled_accessibility_services");
        Set<String> listeners = packages(c, "enabled_notification_listeners");
        PackageManager pm = c.getPackageManager();
        for (PackageInfo p : pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)) {
            if (p.applicationInfo == null || p.packageName.equals(c.getPackageName())) continue;
            boolean always = holds(p, BG);
            for (Group g : groups) {
                for (String perm : g.perms) {
                    if (holds(p, perm)) {
                        String note = g.title.equals("Location") && always ? "Allowed all the time" : "";
                        add(g, p, pm, note);
                        break;
                    }
                }
            }
            if (readers.contains(p.packageName)) add(screen, p, pm, "");
            if (listeners.contains(p.packageName)) add(notes, p, pm, "");
            if (TRACKERS.contains(p.packageName)) {
                add(track, p, pm, "Allowed to run");
            }
        }
        groups.add(screen);
        groups.add(notes);
        groups.add(track);
        for (Group g : groups) {
            Collections.sort(g.apps, new Comparator<App>() {
                @Override public int compare(App a, App b) {
                    if (a.system != b.system) return a.system ? 1 : -1;
                    return a.label.compareToIgnoreCase(b.label);
                }
            });
        }
        return groups;
    }

    private static boolean holds(PackageInfo p, String perm) {
        if (p.requestedPermissions == null || p.requestedPermissionsFlags == null) return false;
        for (int i = 0; i < p.requestedPermissions.length; i++) {
            if (perm.equals(p.requestedPermissions[i])) {
                return (p.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
            }
        }
        return false;
    }

    private static void add(Group g, PackageInfo p, PackageManager pm, String note) {
        App a = new App();
        a.pkg = p.packageName;
        a.label = String.valueOf(p.applicationInfo.loadLabel(pm));
        a.system = (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        // A turned off app keeps its permissions but cannot run.
        a.note = p.applicationInfo.enabled ? note : "Turned off";
        g.apps.add(a);
        if (!a.system) g.yours++;
    }

    private static Set<String> packages(Context c, String key) {
        Set<String> out = new HashSet<>();
        String v = null;
        try {
            v = Settings.Secure.getString(c.getContentResolver(), key);
        } catch (SecurityException ignored) {
        }
        if (v == null) return out;
        for (String s : v.split(":")) {
            ComponentName n = ComponentName.unflattenFromString(s);
            if (n != null) out.add(n.getPackageName());
        }
        return out;
    }
}
