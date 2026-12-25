package os.osmium.privacy;

import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads every page and presses the switches, and puts the phone's settings back at the end.
 * The switches are pressed only where the app may change settings:
 *   adb shell pm grant os.osmium.privacy android.permission.WRITE_SECURE_SETTINGS
 * Lockdown is never pressed, because the screen would lock.
 */
public class Tests extends os.osmium.test.Base {
    private static final String MODE = "private_dns_mode", SERVER = "private_dns_specifier", LOCK = "lock_screen_allow_private_notifications";

    private ScrollView scroller() { return (ScrollView) kind(root(), "ScrollView", new int[]{0}); }

    /** The whole row that has this title. */
    private View row(String title) { return (View) text(title).getParent().getParent(); }

    private boolean says(String title, String part) {
        ViewGroup words = (ViewGroup) text(title).getParent();
        return words.getChildCount() > 1 && ((TextView) words.getChildAt(1)).getText().toString().contains(part);
    }

    private String end(String title) {
        ViewGroup r = (ViewGroup) row(title);
        return ((TextView) r.getChildAt(r.getChildCount() - 1)).getText().toString();
    }

    private void press(final String title) {
        ui(new Act() { @Override public void run() { row(title).performClick(); } });
    }

    private String global(String key) { return Settings.Global.getString(getTargetContext().getContentResolver(), key); }

    private void set(boolean secure, String key, String value) throws Exception {
        String where = secure ? "secure " : "global ";
        shell(value == null ? "settings delete " + where + key : "settings put " + where + key + " " + value);
    }

    @Override protected void tests() throws Exception {
        check("only servers that block trackers count as blocking", new Check() { @Override public boolean ok() {
            return MainActivity.blocks("dns.adguard-dns.com") && MainActivity.blocks("abc123.dns.nextdns.io") && !MainActivity.blocks("dns.google")
                && !MainActivity.blocks("one.one.one.one") && !MainActivity.blocks("unfiltered.adguard-dns.com") && !MainActivity.blocks(null) && !MainActivity.blocks("notadguard.com"); } });
        final List<Scan.Group> groups = Scan.run(getTargetContext());
        check("nine kinds of access are looked for", new Check() { @Override public boolean ok() { return groups.size() == 9; } });
        check("the camera list agrees with Android", new Check() { @Override public boolean ok() {
            for (Scan.App a : groups.get(0).apps)
                if (getTargetContext().getPackageManager().checkPermission("android.permission.CAMERA", a.pkg) != 0) throw new IllegalStateException(a.pkg);
            return true;
        } });

        open(MainActivity.class);
        check("the first page shows", new Check() { @Override public boolean ok() { return text("Protection") != null && text("Who has access") != null && text("Known trackers") != null; } });
        shot("home");
        final List<String> wrong = new ArrayList<>();
        for (final Scan.Group g : groups) {
            check(g.title + ": the number matches, " + g.apps.size(), new Check() { @Override public boolean ok() { return end(g.title).equals(String.valueOf(g.apps.size())); } });
            if (g.apps.isEmpty()) continue;
            press(g.title);
            check(g.title + " opens and names every app", new Check() { @Override public boolean ok() {
                wrong.clear();
                for (Scan.App a : g.apps) if (text(a.label) == null) wrong.add(a.label);
                if (!wrong.isEmpty()) throw new IllegalStateException(wrong.toString());
                return text(g.why) != null && text("Who has access") == null;
            } });
            shot(g.title.toLowerCase().replace(' ', '-'));
            ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        }
        check("Back leads to the first page", new Check() { @Override public boolean ok() { return text("Who has access") != null; } });

        final int[] y = new int[1];
        ui(new Act() { @Override public void run() { scroller().scrollTo(0, 300); y[0] = scroller().getScrollY(); } });
        press("Location");
        check("a page starts at its top", new Check() { @Override public boolean ok() { return scroller().getScrollY() == 0; } });
        ui(new Act() { @Override public void run() { text("‹  Privacy").performClick(); } });
        check("going back returns to the same place", new Check() { @Override public boolean ok() { return text("Who has access") != null && scroller().getScrollY() == y[0]; } });

        press("Location");
        ui(new Act() { @Override public void run() { ((MainActivity) app).onNewIntent(new android.content.Intent().putExtra("lockdown", true)); } });
        check("the quick settings button leads to the Lockdown row", new Check() { @Override public boolean ok() { return text("Lockdown") != null && scroller().getScrollY() == 0; } });

        if (getTargetContext().checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") != 0) {
            note("switches not pressed: the app may not change settings here, as expected on a normal phone");
            return;
        }
        final String mode = global(MODE), server = global(SERVER);
        final String lock = Settings.Secure.getString(getTargetContext().getContentResolver(), LOCK);
        try {
            set(false, MODE, "off");
            set(true, LOCK, "1");
            again();
            check("both switches start off", new Check() { @Override public boolean ok() { return end("Block trackers and ads").equals("Off") && end("Hide lock screen messages").equals("Off"); } });
            press("Block trackers and ads");
            check("tracker blocking turns on", new Check() { @Override public boolean ok() {
                return end("Block trackers and ads").equals("On") && "hostname".equals(global(MODE)) && "dns.adguard-dns.com".equals(global(SERVER)); } });
            press("Hide lock screen messages");
            check("lock screen messages are hidden", new Check() { @Override public boolean ok() {
                return end("Hide lock screen messages").equals("On") && "0".equals(Settings.Secure.getString(app.getContentResolver(), LOCK)); } });
            shot("switches-on");
            press("Block trackers and ads");
            press("Hide lock screen messages");
            check("both turn off again", new Check() { @Override public boolean ok() {
                return end("Block trackers and ads").equals("Off") && !"hostname".equals(global(MODE)) && end("Hide lock screen messages").equals("Off"); } });
            set(false, SERVER, "dns.google");
            set(false, MODE, "hostname");
            again();
            check("a server that does not block is not shown as blocking", new Check() { @Override public boolean ok() {
                return end("Block trackers and ads").equals("Off") && says("Block trackers and ads", "dns.google"); } });
            shot("other-server");
        } finally {
            set(false, SERVER, server);
            set(false, MODE, mode);
            set(true, LOCK, lock);
        }
    }

    /** Draws the page again after a setting changed behind its back. */
    private void again() {
        ui(new Act() { @Override public void run() { ((MainActivity) app).show(); } });
    }
}
