package os.osmium.camera;

import android.content.Context;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.KeyEvent;
import android.view.View;

import java.io.InputStream;

/** Takes real photos and a real video, checks them, and deletes them again. Its screen pictures never show what the camera sees. */
public class Tests extends os.osmium.test.Base {
    private MainActivity a() { return (MainActivity) app; }

    private long newest(Uri where) {
        try (Cursor q = getTargetContext().getContentResolver().query(where, new String[]{"_id"}, "relative_path=? AND is_pending=0", new String[]{"DCIM/Osmium/"}, "_id DESC")) {
            return q != null && q.moveToFirst() ? q.getLong(0) : -1;
        }
    }

    private Uri next(final Uri where, final long before, String name, int seconds) {
        long end = SystemClock.uptimeMillis() + seconds * 1000;
        while (newest(where) <= before && SystemClock.uptimeMillis() < end) SystemClock.sleep(100);
        final long id = newest(where);
        check(name, new Check() { @Override public boolean ok() { return id > before; } });
        return id > before ? android.content.ContentUris.withAppendedId(where, id) : null;
    }

    private void key() {
        ui(new Act() { @Override public void run() { a().onKeyDown(KeyEvent.KEYCODE_VOLUME_DOWN, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN)); } });
    }

    private Object field(Object o, String n) throws Exception {
        java.lang.reflect.Field f = o.getClass().getDeclaredField(n);
        f.setAccessible(true);
        return f.get(o);
    }

    private Cam.Now now() throws Exception { return (Cam.Now) field(a(), "now"); }

    private void safeShot(String n) throws Exception {
        ui(new Act() { @Override public void run() throws Exception { a().view.setAlpha(0); ((View) fieldView("thumb")).setAlpha(0); } });
        shot(n);
        ui(new Act() { @Override public void run() throws Exception { a().view.setAlpha(1); ((View) fieldView("thumb")).setAlpha(1); } });
    }

    private Object fieldView(String n) throws Exception { return field(a(), n); }

    private void live(String name) throws Exception {
        final Cam.Now was = now();
        check(name, new Check() { @Override public boolean ok() throws Exception { return now() != was && now().time > 0; } });
    }

    @Override protected void tests() throws Exception {
        final Context c = getTargetContext();
        final Uri photos = MediaStore.Images.Media.EXTERNAL_CONTENT_URI, videos = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        check("shutter times read well", new Check() { @Override public boolean ok() {
            return MainActivity.time(20000000L).equals("1/50") && MainActivity.time(8000000L).equals("1/125") && MainActivity.time(2000000000L).equals("2s") && MainActivity.time(1000000L).equals("1/1000"); } });
        check("a tap lands on the right place of the sensor", new Check() { @Override public boolean ok() {
            float[] b = Cam.onSensor(.25f, .1f, 90, false), f = Cam.onSensor(.25f, .1f, 270, true);
            return b[0] == .1f && b[1] == .75f && f[0] == .9f && f[1] == .75f; } });

        open(MainActivity.class);
        long end = SystemClock.uptimeMillis() + 40000; // time to answer the permission question
        while (c.checkSelfPermission("android.permission.CAMERA") != 0 && SystemClock.uptimeMillis() < end) SystemClock.sleep(300);
        SystemClock.sleep(800);
        for (Cam.Lens l : a().cam.lenses) note("lens " + l.id + (l.front ? " front" : " back") + " x" + Math.round(l.field * 100) / 100f + " photo " + l.photo + " video " + l.video + (l.ultra ? " 4K" : "")
            + " zoom " + l.minZoom + "-" + l.maxZoom + (l.manual ? " manual iso " + l.iso + " time " + l.time : " no manual") + " near " + l.near + (l.flash ? " flash" : ""));
        android.hardware.camera2.CameraManager m = (android.hardware.camera2.CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        note("listed " + java.util.Arrays.toString(m.getCameraIdList()));
        for (String id : new String[]{"0", "20", "21", "22", "61", "100"}) try {
            note("camera " + id + " " + m.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE));
        } catch (Exception e) { note("camera " + id + " not given to this app"); }
        ui(new Act() { @Override public void run() { if (a().pro) a().pro(false); a().cam.wish.flash = 0; } });
        live("the picture is live");
        safeShot("simple");

        long before = newest(photos);
        long t = SystemClock.uptimeMillis();
        key();
        Uri p = next(photos, before, "the volume key takes a photo", 10);
        if (p != null) try {
            note(a().lens.photo + " saved in " + (SystemClock.uptimeMillis() - t) + " ms");
            final BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream i = c.getContentResolver().openInputStream(p)) { BitmapFactory.decodeStream(i, null, o); }
            check("it is full size", new Check() { @Override public boolean ok() { return o.outWidth == a().lens.photo.getWidth() && o.outHeight == a().lens.photo.getHeight() || o.outWidth == a().lens.photo.getHeight(); } });
            final ExifInterface e = exif(p);
            check("it carries no place", new Check() { @Override public boolean ok() { return e.getAttribute(ExifInterface.TAG_GPS_LATITUDE) == null; } });
        } finally { c.getContentResolver().delete(p, null, null); }

        ui(new Act() { @Override public void run() { a().pro(true); } });
        safeShot("pro");
        if (a().lens.manual) {
            ui(new Act() { @Override public void run() { a().pick(0); a().dial.move(MainActivity.nearest(a().lens.iso.getLower(), 400, 99)); a().pick(1);
                a().dial.move(MainActivity.nearest(Math.max(a().lens.time.getLower(), 100000L), 10000000, 99)); } });
            final int iso = a().cam.wish.iso;
            final long time = a().cam.wish.time;
            check("ISO and shutter reach the camera", new Check() { @Override public boolean ok() throws Exception {
                return Math.abs(now().iso - iso) <= iso * .06 && Math.abs(now().time - time) <= time * .06; } });
            note("asked ISO " + iso + " " + MainActivity.time(time) + ", got ISO " + now().iso + " " + MainActivity.time(now().time));
            safeShot("manual");
            before = newest(photos);
            key();
            p = next(photos, before, "a photo by hand", 10);
            if (p != null) try {
                final ExifInterface e = exif(p);
                note("photo says ISO " + e.getAttribute("ISOSpeedRatings") + ", " + e.getAttribute("ExposureTime") + " s");
                check("the photo used those settings", new Check() { @Override public boolean ok() {
                    return Math.abs(e.getAttributeDouble("ExposureTime", 0) - time / 1e9) < time / 1e9 * .08; } });
            } finally { c.getContentResolver().delete(p, null, null); }
        }
        if (a().lens.focus) {
            ui(new Act() { @Override public void run() { a().pick(4); a().dial.move(20); } });
            final float f = a().cam.wish.focus;
            check("focus by hand reaches the camera", new Check() { @Override public boolean ok() throws Exception { return Math.abs(now().focus - f) < f * .15f; } });
        }
        ui(new Act() { @Override public void run() { a().pro(false); } });
        check("leaving Pro goes back to automatic", new Check() { @Override public boolean ok() { return a().cam.wish.iso == 0 && a().cam.wish.focus < 0; } });

        touch(root().getWidth() * .5f, root().getHeight() * .4f);
        check("a tap sets the focus place", new Check() { @Override public boolean ok() { return a().cam.wish.spot != null; } });
        ui(new Act() { @Override public void run() { a().zoom(2); } });
        live("zoom keeps the picture live");
        ui(new Act() { @Override public void run() { a().zoom(1); } });

        ui(new Act() { @Override public void run() { a().mode(true); } });
        live("video mode is live");
        before = newest(videos);
        ui(new Act() { @Override public void run() { a().press(); } });
        check("recording starts", new Check() { @Override public boolean ok() { return a().recording; } });
        safeShot("recording");
        SystemClock.sleep(1500);
        ui(new Act() { @Override public void run() { a().press(); } });
        Uri v = next(videos, before, "the video is saved", 10);
        if (v != null) try {
            final android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
            r.setDataSource(c, v);
            final long ms = Long.parseLong(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION));
            note("video " + r.extractMetadata(18) + "x" + r.extractMetadata(19) + ", " + ms + " ms, sound " + r.extractMetadata(16));
            final String place = r.extractMetadata(23);
            check("it plays and carries no place", new Check() { @Override public boolean ok() { return ms > 1000 && place == null; } });
            r.release();
        } finally { c.getContentResolver().delete(v, null, null); }
        live("the picture is back after recording");
        ui(new Act() { @Override public void run() { a().mode(false); } });
        live("photo mode is live again");
        for (final Cam.Lens l : a().cam.backs()) if (l != a().lens) {
            final java.lang.reflect.Method use = MainActivity.class.getDeclaredMethod("use", Cam.Lens.class);
            use.setAccessible(true);
            ui(new Act() { @Override public void run() throws Exception { use.invoke(a(), l); } });
            live("lens " + l.id + " is live");
        }
        ui(new Act() { @Override public void run() { if (!a().lens.front) a().flip(); } });
        check("front camera", new Check() { @Override public boolean ok() { return a().lens.front; } });
        live("front camera is live");
        ui(new Act() { @Override public void run() { a().finish(); } });
    }

    private ExifInterface exif(Uri u) throws Exception {
        try (InputStream i = getTargetContext().getContentResolver().openInputStream(u)) {
            return ExifInterface.class.getConstructor(InputStream.class).newInstance(i);
        }
    }
}
