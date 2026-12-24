package os.osmium.stock.camera;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Debug;
import android.os.Process;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.InputStream;

/**
 * Presses the Pro controls of the real camera. Works on the release build, so it only uses views and their ids.
 * It deletes the photos and the video it takes. What the camera sees is compared in memory and never saved or printed.
 */
public class Tests extends os.osmium.test.Base {
    private static final Uri PHOTOS = MediaStore.Images.Media.EXTERNAL_CONTENT_URI, VIDEOS = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;

    private View v(String id) {
        return app.findViewById(app.getResources().getIdentifier(id, "id", app.getPackageName()));
    }

    private String value(String cell) { return ((TextView) ((ViewGroup) v(cell)).getChildAt(1)).getText().toString(); }

    private String words(String id) { return ((TextView) v(id)).getText().toString(); }

    private void press(final String id) { ui(new Act() { @Override public void run() { v(id).performClick(); } }); }

    private void chip(final String id, final boolean on) {
        ui(new Act() { @Override public void run() { if (v(id).isSelected() != on) v(id).performClick(); } });
    }

    private void mode(final int index) {
        ui(new Act() { @Override public void run() { ((ViewGroup) v("cameraModeButtonsLinearLayout")).getChildAt(index).performClick(); } });
        SystemClock.sleep(2500);
    }

    /** Seconds, ISO or degrees, whatever the cell shows; 0 when it shows no number. */
    private static double number(String s) {
        s = s.replace("s", "").replace("\u00B0", "").trim();
        try { return s.startsWith("1/") ? 1 / Double.parseDouble(s.substring(2)) : Double.parseDouble(s); } catch (NumberFormatException e) { return 0; }
    }

    private void slide(final int steps) {
        ui(new Act() { @Override public void run() {
            View d = v("proDial");
            float gap = 11 * d.getResources().getDisplayMetrics().density, x = d.getWidth() / 2f, y = d.getHeight() / 2f;
            long t = SystemClock.uptimeMillis();
            send(d, t, MotionEvent.ACTION_DOWN, x, y);
            for (int i = 1; i <= Math.abs(steps); i++) send(d, t, MotionEvent.ACTION_MOVE, x - Integer.signum(steps) * i * gap, y);
            send(d, t, MotionEvent.ACTION_UP, x - steps * gap, y);
        } });
    }

    private static void send(View d, long t, int what, float x, float y) {
        MotionEvent e = MotionEvent.obtain(t, SystemClock.uptimeMillis(), what, x, y, 0);
        d.dispatchTouchEvent(e);
        e.recycle();
    }

    private void set(String cell, double want) {
        if (v("proDialRow").getVisibility() != View.VISIBLE || !v(cell).isSelected()) press(cell);
        slide(1);
        slide(-1);
        for (int i = 0; i < 70; i++) {
            double is = number(value(cell));
            if (is > 0 && Math.abs(is - want) < want * .12) return;
            slide(is < want ? 1 : -1);
        }
    }

    private long newest(Uri where) {
        try (Cursor q = getTargetContext().getContentResolver().query(where, new String[]{"_id"}, "owner_package_name=? AND is_pending=0", new String[]{getTargetContext().getPackageName()}, "_id DESC")) {
            return q != null && q.moveToFirst() ? q.getLong(0) : -1;
        }
    }

    private Uri next(Uri where, final long before, String name) {
        long end = SystemClock.uptimeMillis() + 12000;
        while (newest(where) <= before && SystemClock.uptimeMillis() < end) SystemClock.sleep(100);
        final long id = newest(where);
        check(name, new Check() { @Override public boolean ok() { return id > before; } });
        return id > before ? ContentUris.withAppendedId(where, id) : null;
    }

    private void photo(String name, final double iso, final double time) throws Exception {
        long before = newest(PHOTOS), t = SystemClock.uptimeMillis();
        press("shutterButton");
        Uri p = next(PHOTOS, before, name);
        if (p == null) return;
        try (InputStream i = getTargetContext().getContentResolver().openInputStream(p)) {
            final ExifInterface e = new ExifInterface(i);
            final double gotTime = e.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0);
            final int gotIso = e.getAttributeInt(ExifInterface.TAG_ISO_SPEED_RATINGS, 0);
            note("saved in " + (SystemClock.uptimeMillis() - t) + " ms, photo says ISO " + gotIso + ", " + gotTime + " s, " + e.getAttribute(ExifInterface.TAG_IMAGE_WIDTH) + "x" + e.getAttribute(ExifInterface.TAG_IMAGE_LENGTH));
            if (iso > 0) check(name + ": it used these settings", new Check() { @Override public boolean ok() { return Math.abs(gotIso - iso) <= iso * .1 && Math.abs(gotTime - time) <= time * .1; } });
            check(name + ": it carries no place", new Check() { @Override public boolean ok() { return e.getAttribute(ExifInterface.TAG_GPS_LATITUDE) == null; } });
        } finally { getTargetContext().getContentResolver().delete(p, null, null); }
    }

    private Bitmap draw(final String id) {
        final Bitmap[] r = new Bitmap[1];
        ui(new Act() { @Override public void run() {
            r[0] = Bitmap.createBitmap(v(id).getWidth(), v(id).getHeight(), Bitmap.Config.ARGB_8888);
            v(id).draw(new Canvas(r[0]));
        } });
        return r[0];
    }

    /** Where the middle of the light graph is, 0 dark to 1 bright; -1 when it is empty. */
    private double graph() {
        Bitmap b = draw("proGraph");
        double sum = 0, n = 0;
        for (int x = 0; x < b.getWidth(); x++) for (int y = 0; y < b.getHeight(); y += 2) if ((b.getPixel(x, y) & 0xFFFFFF) == 0xF5F5F5) { sum += x; n++; }
        return n == 0 ? -1 : sum / n / b.getWidth();
    }

    private void live(String name) {
        final long end = SystemClock.uptimeMillis() + 6000;
        double g = graph();
        while (g < 0 && SystemClock.uptimeMillis() < end) { SystemClock.sleep(200); g = graph(); }
        final boolean ok = g >= 0;
        check(name + ": the light graph is live", new Check() { @Override public boolean ok() { return ok; } });
    }

    private Bitmap see() { SystemClock.sleep(900); return getUiAutomation().takeScreenshot().copy(Bitmap.Config.ARGB_8888, false); }

    private static int grey(int c) { return ((c >> 16 & 255) * 54 + (c >> 8 & 255) * 183 + (c & 255) * 19) >> 8; }

    /** The part of the picture that no button covers. */
    private Rect clear() {
        int[] at = new int[2], graph = new int[2], panel = new int[2];
        v("viewFinder").getLocationOnScreen(at);
        v("proGraph").getLocationOnScreen(graph);
        v("proPanel").getLocationOnScreen(panel);
        int bottom = Math.min(at[1] + v("viewFinder").getHeight(), panel[1]) - 260, top = graph[1] + v("proGraph").getHeight() + 90;
        return new Rect(at[0] + 30, top, at[0] + v("viewFinder").getWidth() - 30, bottom);
    }

    /** Peaking must lie on the edges of the picture itself. Looks for the shift at which it fits best. */
    private void fits(String where) {
        chip("proPeaking", false);
        chip("proZebra", false);
        Bitmap a = see();
        chip("proPeaking", true);
        Bitmap b = see();
        chip("proPeaking", false);
        Rect r = clear();
        int w = a.getWidth(), h = a.getHeight();
        int[] pa = new int[w * h], pb = new int[w * h];
        a.getPixels(pa, 0, w, 0, 0, w, h);
        b.getPixels(pb, 0, w, 0, 0, w, h);
        java.util.ArrayList<Integer> red = new java.util.ArrayList<>();
        for (int y = r.top; y < r.bottom; y += 2) for (int x = r.left; x < r.right; x += 2) {
            int c = pb[y * w + x], was = pa[y * w + x];
            if ((c >> 16 & 255) > 190 && (c >> 8 & 255) < 110 && (c & 255) < 110 && (was >> 8 & 255) > (was >> 16 & 255) / 2) red.add(y * w + x);
        }
        if (red.size() < 150) { note(where + ": only " + red.size() + " marked points, nothing sharp enough in view to compare"); return; }
        double best = -1, here = 0;
        int bx = 0, by = 0;
        for (int dy = -24; dy <= 24; dy += 3) for (int dx = -24; dx <= 24; dx += 3) {
            long sum = 0;
            for (int p : red) {
                int q = p + dy * w + dx;
                if (q < 3 * w + 3 || q >= (h - 3) * w - 3) continue;
                sum += Math.abs(grey(pa[q - 3]) - grey(pa[q + 3])) + Math.abs(grey(pa[q - 3 * w]) - grey(pa[q + 3 * w]));
            }
            double s = sum / (double) red.size();
            if (s > best) { best = s; bx = dx; by = dy; }
            if (dx == 0 && dy == 0) here = s;
        }
        final int x = bx, y = by;
        note(where + ": " + red.size() + " marked points, best fit at " + x + "," + y + " px, edge " + Math.round(best) + " (as drawn " + Math.round(here) + ")");
        check(where + ": peaking lies on the edges", new Check() { @Override public boolean ok() { return Math.abs(x) <= 6 && Math.abs(y) <= 6; } });
    }

    /** Share of the picture that zebra darkened, in percent. */
    private double stripes() {
        chip("proZebra", false);
        Bitmap a = see();
        chip("proZebra", true);
        Bitmap b = see();
        chip("proZebra", false);
        Rect r = clear();
        int n = 0, all = 0;
        for (int y = r.top; y < r.bottom; y += 3) for (int x = r.left; x < r.right; x += 3) {
            all++;
            if (grey(a.getPixel(x, y)) >= 225 && grey(b.getPixel(x, y)) < 130) n++;
        }
        return 100.0 * n / Math.max(1, all);
    }

    private void cost(String name) {
        long cpu = Process.getElapsedCpuTime(), t = SystemClock.uptimeMillis();
        SystemClock.sleep(5000);
        note(name + ": " + Math.round(100.0 * (Process.getElapsedCpuTime() - cpu) / (SystemClock.uptimeMillis() - t)) + " % of one core, " + Debug.getPss() / 1024 + " MB");
    }

    private void ready() throws Exception {
        Class<?> c = Class.forName("org.lineageos.aperture.CameraActivity", false, getTargetContext().getClassLoader());
        for (int i = 0; ; i++) try { open(c); break; } catch (IllegalStateException e) { if (i == 5) throw e; } // time for the permission questions
        Context x = getTargetContext();
        long end = SystemClock.uptimeMillis() + 60000;
        while ((x.checkSelfPermission("android.permission.CAMERA") != 0 || !app.hasWindowFocus()) && SystemClock.uptimeMillis() < end) SystemClock.sleep(300);
        SystemClock.sleep(3000);
    }

    @Override protected void tests() throws Exception {
        ready();
        check("the Pro button is there", new Check() { @Override public boolean ok() { return v("proToggle").getVisibility() == View.VISIBLE; } });
        if (v("proPanel").getVisibility() == View.VISIBLE) press("proToggle");
        photo("a plain photo", 0, 0);
        cost("Pro off");

        press("proToggle");
        check("Pro opens", new Check() { @Override public boolean ok() { return v("proPanel").getVisibility() == View.VISIBLE; } });
        live("photo");
        check("live ISO and shutter are shown", new Check() { @Override public boolean ok() { return number(value("proIso")) > 0 && number(value("proTime")) > 0; } });
        note("automatic: ISO " + value("proIso") + ", " + value("proTime"));
        cost("Pro on");
        chip("proPeaking", true);
        chip("proZebra", true);
        cost("Pro with peaking and zebra");
        fits("back camera, photo");

        set("proIso", 400);
        set("proTime", .01);
        note("asked ISO " + value("proIso") + ", " + value("proTime"));
        check("the flash rests", new Check() { @Override public boolean ok() { return !v("flashButton").isEnabled(); } });
        photo("a photo by hand", number(value("proIso")), number(value("proTime")));
        set("proIso", 100);
        set("proTime", .5);
        note("asked ISO " + value("proIso") + ", " + value("proTime"));
        photo("a slow photo", number(value("proIso")), .516);
        live("after the slow photo");

        set("proTime", .0002);
        // The camera may still be showing slow pictures it had queued for the photo, so this follows the graph for a while.
        StringBuilder fall = new StringBuilder();
        double low = 1;
        for (int i = 0; i < 12; i++) {
            SystemClock.sleep(500);
            low = graph();
            fall.append(' ').append(Math.round(low * 100));
        }
        note("light graph every half second after going dark:" + fall);
        final double dark = low, few = stripes();
        set("proTime", .06);
        set("proIso", 6400);
        SystemClock.sleep(1200);
        final double bright = graph(), many = stripes();
        note("light graph " + Math.round(dark * 100) + " dark, " + Math.round(bright * 100) + " bright; zebra " + Math.round(few * 10) / 10.0 + " % dark, " + Math.round(many * 10) / 10.0 + " % bright");
        check("the light graph moves right when it gets brighter", new Check() { @Override public boolean ok() { return bright > dark + .1; } });
        check("zebra marks only what is too bright", new Check() { @Override public boolean ok() { return few < 1 && many > 3; } });
        press("proAuto");
        check("Auto gives ISO and shutter back", new Check() { @Override public boolean ok() { return v("flashButton").isEnabled(); } });

        mode(1);
        live("video");
        StringBuilder rates = new StringBuilder(words("proFps"));
        for (int i = 0; i < 4 && v("proFps").isEnabled(); i++) {
            press("proFps");
            SystemClock.sleep(2500);
            rates.append(", ").append(words("proFps"));
            live("video at " + words("proFps"));
        }
        note("frame rates: " + rates);
        fits("back camera, video");
        set("proTime", 1 / 60.0);
        chip("proAngle", true);
        check("the shutter is shown as an angle", new Check() { @Override public boolean ok() { return value("proTime").endsWith("\u00B0"); } });
        note("angle " + value("proTime") + " at " + words("proFps"));

        long before = newest(VIDEOS);
        press("shutterButton");
        check("the sound meter shows while recording", new Check() { @Override public boolean ok() { return v("proMeter").getVisibility() == View.VISIBLE; } });
        SystemClock.sleep(4000);
        Bitmap m = v("proMeter").getVisibility() == View.VISIBLE ? draw("proMeter") : null;
        int lit = 0;
        if (m != null) for (int i = 0; i < m.getWidth(); i++) if ((m.getPixel(i, m.getHeight() / 2) & 0xFFFFFF) == 0xF5F5F5) lit++;
        note("sound meter lit " + (m == null ? 0 : 100 * lit / m.getWidth()) + " % of its width");
        press("shutterButton");
        Uri u = next(VIDEOS, before, "the video is saved");
        if (u != null) try {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(getTargetContext(), u);
            final long ms = Long.parseLong(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            String frames = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT);
            note("video " + r.extractMetadata(18) + "x" + r.extractMetadata(19) + ", " + ms + " ms, sound " + r.extractMetadata(16) + ", " + (frames == null ? "?" : Math.round(Long.parseLong(frames) * 10000.0 / ms) / 10.0) + " fps");
            check("it plays", new Check() { @Override public boolean ok() { return ms > 2000; } });
            r.release();
        } finally { getTargetContext().getContentResolver().delete(u, null, null); }
        check("the sound meter goes away", new Check() { @Override public boolean ok() { return v("proMeter").getVisibility() != View.VISIBLE; } });
        chip("proAngle", false);
        mode(0);
        live("photo again");

        press("flipCameraButton");
        SystemClock.sleep(2500);
        note("front camera: Pro " + (v("proPanel").getVisibility() == View.VISIBLE ? "open" : "not offered"));
        if (v("proPanel").getVisibility() == View.VISIBLE) { live("front camera"); fits("front camera"); }
        press("flipCameraButton");
        SystemClock.sleep(2500);

        chip("proPeaking", false);
        chip("proZebra", false);
        press("proToggle");
        check("Pro closes", new Check() { @Override public boolean ok() { return v("proPanel").getVisibility() != View.VISIBLE && v("proGraph").getVisibility() != View.VISIBLE; } });
        ui(new Act() { @Override public void run() { app.finish(); } });
    }
}
