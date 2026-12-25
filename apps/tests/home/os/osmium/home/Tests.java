package os.osmium.home;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.EditText;
import android.widget.GridView;

import os.osmium.test.Base;
import os.osmium.ui.Look;
import os.osmium.ui.Skin;

public final class Tests extends Base {
    private EditText search() { return (EditText) kind(root(), "EditText", new int[]{0}); }
    private GridView grid() { return (GridView) kind(root(), "GridView", new int[]{0}); }
    private int theme() {
        try (Cursor q = getTargetContext().getContentResolver().query(ThemeProvider.URI, null, null, null, null)) {
            q.moveToFirst();
            return q.getInt(0);
        }
    }

    private MainActivity home() { return (MainActivity) app; }
    private int today() { return java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH); }

    /** What the phone calls its calendar app, or null when there is none. */
    private String calendar() {
        android.content.pm.PackageManager m = getTargetContext().getPackageManager();
        java.util.List<android.content.pm.ResolveInfo> all = m.queryIntentActivities(new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_APP_CALENDAR), 0);
        return all.isEmpty() ? null : all.get(0).loadLabel(m).toString();
    }

    /** Whether the icon above this name is the calendar page of that day. */
    private boolean dated(String name, int day) {
        Context c = getTargetContext();
        android.content.SharedPreferences p = c.getSharedPreferences("home", Context.MODE_PRIVATE);
        Skin s = Skin.chosen(c);
        Bitmap shown = ((android.graphics.drawable.BitmapDrawable) ((android.widget.ImageView) ((android.view.ViewGroup) text(name).getParent()).getChildAt(0)).getDrawable()).getBitmap();
        Bitmap want = Icons.today(day, android.graphics.Typeface.createFromAsset(c.getAssets(), "geist-semibold.ttf"), shown.getWidth(), p.getInt("shape", 0), p.getBoolean("themed", true),
            s != null ? s : Skin.at(p.getInt("theme", 0)), Look.chosen(c));
        int[] a = flat(shown), b = flat(want);
        int far = 0;
        for (int i = 0; i < a.length; i++) if (Math.abs((a[i] >> 8 & 255) - (b[i] >> 8 & 255)) > 8) far++;
        return far < shown.getWidth() / 4; // a stored picture may differ by a rounding, never by a number
    }

    private static int[] flat(Bitmap b) {
        Bitmap on = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(on);
        c.drawColor(0xFF808080);
        c.drawBitmap(b, 0, 0, null);
        int[] all = new int[b.getWidth() * b.getHeight()];
        on.getPixels(all, 0, b.getWidth(), 0, 0, b.getWidth(), b.getHeight());
        return all;
    }

    private void frames(String of) throws Exception {
        for (String line : shell("dumpsys gfxinfo os.osmium.home").split("\n")) if (line.matches("(Total frames|Janky frames:|50th percentile|90th percentile|99th percentile).*")) note(of + " " + line.trim());
    }

    @Override protected void tests() throws Exception {
        open(MainActivity.class);
        final int before = theme();
        check("clock, date and buttons show", new Check() { @Override public boolean ok() { return text("Search apps") != null && text("Customise") != null
            && (text("Battery") != null) == getTargetContext().getSharedPreferences("home", Context.MODE_PRIVATE).getBoolean("battery", true); } });
        check("buttons are on the screen", new Check() { @Override public boolean ok() {
            int[] at = new int[2]; View v = text("Customise"); v.getLocationOnScreen(at);
            return at[1] + v.getHeight() <= root().getHeight() && v.getHeight() > 60; } });
        check("home apps are filled", new Check() { @Override public boolean ok() { return text("Gallery") != null && text("Privacy") != null; } });
        final long midnight = new java.util.GregorianCalendar(2026, 11, 25, 0, 0).getTimeInMillis();
        check("only a clock app's alarm shows", new Check() { @Override public boolean ok() {
            return AlarmLine.text(true, "Fri 12:00 am", midnight, null).equals("Alarm Fri 12:00 am")
                && AlarmLine.text(false, "Fri 12:00 am", midnight, "Fri, 6:00 am").equals("Alarm Fri 6:00 am")
                && AlarmLine.text(false, "Fri 12:00 am", midnight, "Fri, 12:00 am").isEmpty()
                && AlarmLine.text(false, "Fri 12:00 am", midnight, null).isEmpty(); } });
        note("shown now: \"" + home().alarm.getText() + "\", the phone says " + shell("settings get system next_alarm_formatted").trim());
        final int w = root().getWidth(), h = root().getHeight();
        swipe(w * .5f, h * .7f, w * .5f, h * .3f);
        check("swipe up opens the drawer", new Check() { @Override public boolean ok() { return grid() != null && grid().getCount() > 10; } });
        note(grid() == null ? "no drawer" : grid().getCount() + " apps");
        shot("drawer");
        final String calendar = calendar();
        if (calendar == null) note("no calendar app here, so no date to look at");
        else {
            check("the calendar icon shows today, " + today(), new Check() { @Override public boolean ok() { return dated(calendar, today()) && !dated(calendar, today() % 28 + 1); } });
            ui(new Act() { @Override public void run() { home().triedDay = today() % 28 + 1; home().refresh(); } });
            check("and the next day after midnight", new Check() { @Override public boolean ok() { return dated(calendar, today() % 28 + 1); } });
            ui(new Act() { @Override public void run() { home().triedDay = 0; home().refresh(); } });
            check("and today again", new Check() { @Override public boolean ok() { return dated(calendar, today()); } });
        }
        ui(new Act() { @Override public void run() { search().setText("osm"); } });
        check("search narrows the list", new Check() { @Override public boolean ok() { return grid().getCount() >= 2 && grid().getCount() < 12 && text("Contacts") == null; } });
        ui(new Act() { @Override public void run() { search().setText("zzzz"); } });
        check("no match says so", new Check() { @Override public boolean ok() { return text("No app matches that") != null; } });
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        // Hold the drawer half way with a finger, then let it fall back.
        long now0 = android.os.SystemClock.uptimeMillis();
        android.os.SystemClock.sleep(600);
        now0 = android.os.SystemClock.uptimeMillis();
        sendPointerSync(android.view.MotionEvent.obtain(now0, now0, android.view.MotionEvent.ACTION_DOWN, w * .5f, h * .66f, 0));
        for (int i = 1; i <= 10; i++) {
            android.os.SystemClock.sleep(20);
            sendPointerSync(android.view.MotionEvent.obtain(now0, android.os.SystemClock.uptimeMillis(), android.view.MotionEvent.ACTION_MOVE, w * .5f, h * (.66f - .02f * i), 0));
        }
        screen("halfway", 300);
        check("the drawer follows the finger", new Check() { @Override public boolean ok() { return grid() != null && text("Customise") != null; } });
        sendPointerSync(android.view.MotionEvent.obtain(now0, android.os.SystemClock.uptimeMillis(), android.view.MotionEvent.ACTION_CANCEL, w * .5f, h * .46f, 0));
        check("back returns home", new Check() { @Override public boolean ok() { return text("Customise") != null && grid() == null; } });
        final Skin chosen = Skin.chosen(getTargetContext());
        if (chosen != null) { // Osmium Themes decides the colours
            final boolean paper = getTargetContext().getSharedPreferences("home", Context.MODE_PRIVATE).getBoolean("wallpaper", true);
            check("the wallpaper is " + (paper ? "behind home" : "hidden"), new Check() { @Override public boolean ok() {
                return ((app.getWindow().getAttributes().flags & android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER) != 0) == paper; } });
            screen("home");
            swipe(w * .5f, h * .7f, w * .5f, h * .3f);
            screen("drawer-wallpaper");
            ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        }
        final MainActivity me = (MainActivity) app;
        shell("dumpsys gfxinfo os.osmium.home reset");
        for (int i = 0; i < 4; i++) {
            swipe(w * .5f, h * .7f, w * .5f, h * .3f);
            android.os.SystemClock.sleep(400);
            swipe(w * .5f, h * .35f, w * .5f, h * .75f);
            android.os.SystemClock.sleep(400);
        }
        frames("drawer");
        check("the drawer is closed again", new Check() { @Override public boolean ok() { return grid() == null && text("Customise") != null; } });
        swipe(w * .5f, h * .7f, w * .5f, h * .3f);
        if (grid() != null && grid().canScrollList(1)) { // enough apps to scroll
            shell("dumpsys gfxinfo os.osmium.home reset");
            for (int i = 0; i < 3; i++) {
                swipe(w * .5f, h * .7f, w * .5f, h * .4f);
                android.os.SystemClock.sleep(400);
                swipe(w * .5f, h * .4f, w * .5f, h * .8f);
                android.os.SystemClock.sleep(400);
            }
            frames("list");
            check("pulling a scrolled list down does not close it", new Check() { @Override public boolean ok() { return grid() != null; } });
        }
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        check("back closes the drawer", new Check() { @Override public boolean ok() { return grid() == null && text("Customise") != null; } });
        check("the clock knows its app" + (me.clockApp() == null ? "" : ", " + me.clockApp().cn.getPackageName()), new Check() { @Override public boolean ok() {
            View clock = (View) ((android.view.ViewGroup) ((View) text("Search apps").getParent()).getParent()).getChildAt(0);
            return me.clockApp() != null && clock.isClickable(); } });
        for (int k = 1; k < 3; k++) {
            final Look l = new Look(k, k == 1 ? Look.BOUNCE : Look.GLOW, false);
            ui(new Act() { @Override public void run() { me.wear(l); } });
            android.os.SystemClock.sleep(1500);
            final String name = Look.SURFACES[k].toLowerCase();
            screen("home-" + name);
            final View cell = (View) text("Gallery").getParent();
            ui(new Act() { @Override public void run() { cell.setLongClickable(false); } }); // taking the picture can last longer than a long press
            int[] at = new int[2];
            cell.getLocationOnScreen(at);
            long t = android.os.SystemClock.uptimeMillis();
            float x = at[0] + cell.getWidth() / 2f, y = at[1] + cell.getHeight() / 3f;
            sendPointerSync(android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, x, y, 0));
            android.os.SystemClock.sleep(260);
            final View icon = ((android.view.ViewGroup) cell).getChildAt(0);
            final float small = icon.getScaleX();
            if (k == 2) screen("touch-" + name, 0);
            sendPointerSync(android.view.MotionEvent.obtain(t, android.os.SystemClock.uptimeMillis(), android.view.MotionEvent.ACTION_CANCEL, x, y, 0));
            final boolean smaller = k == 1;
            check(name + ": an app answers the finger", new Check() { @Override public boolean ok() { return smaller ? small < .9f : small > 1.02f; } });
            check(name + ": and comes back", new Check() { @Override public boolean ok() { return Math.abs(icon.getScaleX() - 1) < .001f; } });
            ui(new Act() { @Override public void run() { cell.setLongClickable(true); cell.performLongClick(); } });
            check(name + ": holding an app opens its menu", new Check() { @Override public boolean ok() { return text("App info") != null; } });
            screen("menu-" + name);
            touch(w * .5f, h * .1f); // on the clock, which must not open
            check(name + ": a touch anywhere else closes it", new Check() { @Override public boolean ok() { return text("App info") == null && app.hasWindowFocus(); } });
            ui(new Act() { @Override public void run() { cell.performLongClick(); app.onBackPressed(); } });
            check(name + ": so does back", new Check() { @Override public boolean ok() { return text("App info") == null && text("Customise") != null; } });
            swipe(w * .5f, h * .7f, w * .5f, h * .3f);
            screen("drawer-" + name);
            ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        }
        ui(new Act() { @Override public void run() { me.wear(null); } });
        android.os.SystemClock.sleep(1200);
        touch(text("Customise"));
        check("customise opens", new Check() { @Override public boolean ok() { return text(chosen == null ? "Paper" : "Open Osmium Themes") != null; } });
        final android.graphics.Bitmap now = shot("customise");
        final View[] face = new View[1];
        if (chosen != null) check("it wears the chosen theme, " + chosen.name, new Check() { @Override public boolean ok() {
            return now.getPixel(4, now.getHeight() / 2) == chosen.bg && now.getPixel(4, now.getHeight() - 4) == chosen.bg; } });
        if (chosen != null) {
            ui(new Act() { @Override public void run() { app.onBackPressed(); } });
            ui(new Act() { @Override public void run() { face[0] = ((android.view.ViewGroup) ((View) text("Search apps").getParent()).getParent()).getChildAt(0); } });
            screen("clock");
            touch(face[0]);
            check("a tap on the time opens the clock app", new Check() { @Override public boolean ok() { return !app.hasWindowFocus(); } });
            getUiAutomation().executeShellCommand("am start -a android.intent.action.MAIN -c android.intent.category.HOME").close();
            return;
        }
        ui(new Act() { @Override public void run() { ((View) text("Paper").getParent()).performClick(); } });
        check("a theme change reaches other apps", new Check() { @Override public boolean ok() { return theme() == 1; } });
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        final android.graphics.Bitmap paper = shot("paper");
        check("one colour from top to bottom", new Check() { @Override public boolean ok() {
            return paper.getPixel(4, paper.getHeight() - 4) == paper.getPixel(4, paper.getHeight() / 2); } });
        ui(new Act() { @Override public void run() {
            getTargetContext().getSharedPreferences("home", Context.MODE_PRIVATE).edit().putInt("theme", before).commit();
            app.recreate();
        } });
        Look.repaint(getTargetContext()); // our wallpaper followed Paper, so it goes back too
        check("the old theme is put back", new Check() { @Override public boolean ok() { return theme() == before; } });
    }
}
