package os.osmium.privacy;

import android.app.Activity;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

public class MainActivity extends Activity {
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF9E9E9E, CARD = 0xFF141414;
    private static final String DNS = "dns.adguard-dns.com";
    /** Private DNS servers known to block trackers. Any other server only hides the lookups. */
    private static final String[] BLOCKERS = {"adguard-dns.com", "adguard.com", "nextdns.io", "adblock.dns.mullvad.net",
            "base.dns.mullvad.net", "extended.dns.mullvad.net", "family.dns.mullvad.net", "all.dns.mullvad.net"};

    private List<Scan.Group> groups;
    private String open; // title of the open group, or null on the first page
    private int scanId;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) open = b.getString("open");
        show();
    }

    /** From the quick settings tile: the Lockdown button is at the top of the first page. */
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (!i.getBooleanExtra("lockdown", false)) return;
        open = null;
        scroll = null;
        homeY = 0;
        show();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString("open", open);
    }

    /** Scans again on every return, so a permission removed in Settings disappears here at once. */
    @Override protected void onResume() {
        super.onResume();
        final int id = ++scanId;
        final Context app = getApplicationContext();
        new Thread() {
            @Override public void run() {
                final List<Scan.Group> found = Scan.run(app);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (id != scanId || isDestroyed()) return;
                        groups = found;
                        show();
                    }
                });
            }
        }.start();
    }

    @Override public void onBackPressed() {
        if (open == null) {
            super.onBackPressed();
        } else {
            open = null;
            show();
        }
    }

    private ScrollView scroll;
    private String shown = "";
    private int homeY; // where the first page was left, so Back returns to the same row

    void show() {
        String page = open == null ? "" : open;
        if (scroll != null && shown.isEmpty()) homeY = scroll.getScrollY();
        final int y = page.isEmpty() ? homeY : scroll != null && page.equals(shown) ? scroll.getScrollY() : 0;
        shown = page;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(32));
        if (open == null) home(root); else group(root);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root);
        setContentView(scroll);
        if (y > 0) {
            final ScrollView s = scroll;
            s.post(new Runnable() {
                @Override public void run() { s.scrollTo(0, y); }
            });
        }
    }

    private void home(LinearLayout root) {
        root.addView(new Dots(this, "PRIVACY", dp(6)));

        final boolean can = checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
        section(root, "Protection");
        final String server = "hostname".equals(global("private_dns_mode")) ? global("private_dns_specifier") : null;
        final boolean dns = blocks(server);
        row(root, "Block trackers and ads", dns ? "Through " + server : server != null ? "Your Private DNS, " + server + ", may not block them"
                        : "Apps can reach known trackers", dns ? "On" : "Off",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (!can) {
                            toast("Set Private DNS to " + DNS);
                            go(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
                            return;
                        }
                        if (!dns) Settings.Global.putString(getContentResolver(), "private_dns_specifier", DNS);
                        Settings.Global.putString(getContentResolver(), "private_dns_mode", dns ? "opportunistic" : "hostname");
                        show();
                    }
                });
        final boolean hidden = "0".equals(secure("lock_screen_allow_private_notifications"));
        row(root, "Hide lock screen messages", hidden ? "Message text stays hidden until you unlock" : "Message text can show on the lock screen",
                hidden ? "On" : "Off", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (!can) {
                            toast("Look for the lock screen here and hide sensitive content");
                            go(new Intent("android.settings.NOTIFICATION_SETTINGS"));
                            return;
                        }
                        Settings.Secure.putInt(getContentResolver(), "lock_screen_allow_private_notifications", hidden ? 1 : 0);
                        show();
                    }
                });
        final boolean admin = Admin.on(this);
        final boolean pin = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isDeviceSecure();
        row(root, "Lockdown", !admin ? "Tap to allow this, then use it here or from quick settings"
                        : pin ? "Locks now. Only your PIN, pattern or password opens it" : "Set a screen lock first. Without one, anyone can open the phone",
                admin && pin ? "Lock" : "Set up", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (!Admin.on(MainActivity.this)) go(Admin.ask(MainActivity.this));
                        else if (!pin) go(new Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD));
                        else Admin.lock(MainActivity.this);
                    }
                });
        if (admin) {
            row(root, "Turn off Lockdown", "Needed before this app can be removed", "", new View.OnClickListener() {
                @Override public void onClick(final View v) {
                    Admin.dpm(MainActivity.this).removeActiveAdmin(Admin.name(MainActivity.this));
                    // Android takes it away a moment later, on a slow phone after seconds.
                    v.postDelayed(new Runnable() {
                        int left = 50;
                        @Override public void run() {
                            if (isDestroyed() || !v.isAttachedToWindow()) return;
                            if (Admin.on(MainActivity.this) && left-- > 0) v.postDelayed(this, 200); else show();
                        }
                    }, 200);
                }
            });
        }

        section(root, "Who has access");
        if (groups == null) {
            root.addView(text("Checking your apps…", 15, GREY));
            return;
        }
        for (final Scan.Group g : groups) {
            int sys = g.apps.size() - g.yours;
            String sub = g.apps.isEmpty() ? "None" : g.yours + " of your apps, " + sys + " system";
            row(root, g.title, sub, String.valueOf(g.apps.size()), g.apps.isEmpty() ? null : new View.OnClickListener() {
                @Override public void onClick(View v) {
                    open = g.title;
                    show();
                }
            });
        }
        TextView foot = text("This app has no internet permission. What it finds stays on this phone.", 13, GREY);
        foot.setPadding(dp(4), dp(20), dp(4), 0);
        root.addView(foot);
    }

    private void group(LinearLayout root) {
        TextView back = text("‹  Privacy", 15, GREY);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(dp(48));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onBackPressed(); }
        });
        root.addView(back);
        TextView title = text(open, 30, WHITE);
        root.addView(title);
        if (groups == null) return;
        for (Scan.Group g : groups) {
            if (!g.title.equals(open)) continue;
            TextView why = text(g.why, 15, GREY);
            why.setPadding(0, dp(4), 0, 0);
            root.addView(why);
            Boolean last = null;
            for (final Scan.App a : g.apps) {
                if (last == null || last != a.system) section(root, a.system ? "System apps" : "Your apps");
                last = a.system;
                LinearLayout r = row(root, a.label, a.note, "", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg)));
                    }
                });
                ImageView icon = new ImageView(this);
                try {
                    Drawable d = getPackageManager().getApplicationIcon(a.pkg);
                    icon.setImageDrawable(d);
                } catch (PackageManager.NameNotFoundException ignored) {
                }
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(36), dp(36));
                p.rightMargin = dp(14);
                r.addView(icon, 0, p);
            }
            if (g.apps.isEmpty()) {
                TextView none = text("No app has this now.", 16, WHITE);
                none.setPadding(0, dp(24), 0, 0);
                root.addView(none);
            }
        }
    }

    // ---- building blocks ----

    private void section(LinearLayout root, String s) {
        TextView t = text(s, 14, GREY);
        t.setPadding(dp(4), dp(28), 0, dp(10));
        root.addView(t);
    }

    private LinearLayout row(LinearLayout root, String title, String sub, String end, View.OnClickListener click) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(18), dp(14), dp(18), dp(14));
        r.setMinimumHeight(dp(64));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(18));
        r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, null));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(text(title, 17, WHITE));
        if (!sub.isEmpty()) words.addView(text(sub, 13, GREY));
        r.addView(words, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        if (!end.isEmpty()) {
            TextView e = text(end, 16, end.equals("Off") || end.equals("0") ? GREY : WHITE);
            e.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            e.setPadding(dp(14), 0, 0, 0);
            r.addView(e);
        }
        if (click != null) r.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        p.bottomMargin = dp(6);
        root.addView(r, p);
        return r;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static boolean blocks(String server) {
        if (server == null || server.contains("unfiltered")) return false;
        for (String b : BLOCKERS) if (server.equals(b) || server.endsWith("." + b)) return true;
        return false;
    }

    private String global(String key) {
        try { return Settings.Global.getString(getContentResolver(), key); } catch (SecurityException e) { return null; }
    }

    private String secure(String key) {
        try { return Settings.Secure.getString(getContentResolver(), key); } catch (SecurityException e) { return null; }
    }

    private void go(Intent i) {
        try {
            startActivity(i);
        } catch (ActivityNotFoundException | SecurityException e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
