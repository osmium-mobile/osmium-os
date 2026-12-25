package os.osmium.gallery;

import android.content.Context;
import android.media.ExifInterface;
import android.net.Uri;
import android.view.View;

import os.osmium.test.Base;

import java.io.File;
import java.io.InputStream;
import java.util.List;

/** Uses the made-up pictures and the video called osmtest_* (osmtest_v1.mp4 lies beside these tests); never opens anyone's own photos. */
public final class Tests extends Base {
    private View tile(int n) { return kind(root(), "Tile", new int[]{n}); }
    private Viewer viewer() { return (Viewer) kind(root(), "Viewer", new int[]{0}); }

    @Override protected void tests() throws Exception {
        final Context c = getTargetContext();
        long t = System.currentTimeMillis();
        List<Media.Item> all = Media.all(c, false);
        note(all.size() + " items listed in " + (System.currentTimeMillis() - t) + " ms");
        Media.Item found = null;
        int first = -1;
        for (int i = 0; i < all.size(); i++) if (all.get(i).name.startsWith("osmtest_") && !all.get(i).video) {
            if (first < 0) first = i;
            found = all.get(i);
        }
        final Media.Item it = found;
        check("test photos are listed", new Check() { @Override public boolean ok() { return it != null; } });
        final Boolean place = Media.hasPlace(c, it);
        check("a saved location is noticed", new Check() { @Override public boolean ok() { return Boolean.TRUE.equals(place); } });
        final File clean = Copies.clean(c, it.uri, it.mime, false, "test_1");
        final Uri shared = ShareProvider.uri(c, clean);
        final ExifInterface e;
        try (InputStream in = c.getContentResolver().openInputStream(shared)) {
            e = ExifInterface.class.getConstructor(InputStream.class).newInstance(in);
        }
        check("the shared copy has no location", new Check() { @Override public boolean ok() {
            return e.getAttribute(ExifInterface.TAG_GPS_LATITUDE) == null && e.getAttribute(ExifInterface.TAG_MAKE) == null; } });
        check("the shared copy is still the same picture", new Check() { @Override public boolean ok() throws Exception {
            android.graphics.Bitmap a = Copies.picture(c, it.uri, 400, true), b = Copies.picture(c, shared, 400, true);
            return a.sameAs(b); } });
        Media.Item film = null;
        for (Media.Item i : all) if (i.name.startsWith("osmtest_") && i.name.endsWith(".mp4")) film = i;
        final Media.Item v1 = film;
        check("a test video is listed", new Check() { @Override public boolean ok() { return v1 != null; } });
        check("a location in a video is noticed", new Check() { @Override public boolean ok() { return Boolean.TRUE.equals(Media.hasPlace(c, v1)); } });
        final File film2 = Copies.clean(c, v1.uri, v1.mime, true, "test_2");
        final android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        r.setDataSource(film2.getPath());
        check("the shared video has no location", new Check() { @Override public boolean ok() {
            return r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_LOCATION) == null; } });
        check("the shared video still shows a picture and is as long", new Check() { @Override public boolean ok() {
            return r.getFrameAtTime(0) != null && Math.abs(Long.parseLong(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)) - v1.length) < 50; } });
        check("other apps cannot reach other files", new Check() { @Override public boolean ok() {
            try { c.getContentResolver().openInputStream(Uri.parse("content://os.osmium.gallery.share/..%2F..%2Fshared_prefs%2Fx.jpg")); return false; }
            catch (Exception x) { return true; } } });
        // A picture this test makes itself goes to the bin and comes back, so no real photo is touched.
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("_display_name", "osmbin_test.jpg");
        v.put("mime_type", "image/jpeg");
        v.put("relative_path", "Pictures/OsmiumTest");
        final Uri own = c.getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        try {
            try (java.io.OutputStream o = c.getContentResolver().openOutputStream(own)) {
                android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888).compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, o);
            }
            final long id = android.content.ContentUris.parseId(own);
            trash(c, own, 1);
            check("a binned photo is in the bin only", new Check() { @Override public boolean ok() { return has(Media.all(c, true), id) && !has(Media.all(c, false), id); } });
            trash(c, own, 0);
            check("a restored photo is back", new Check() { @Override public boolean ok() { return !has(Media.all(c, true), id) && has(Media.all(c, false), id); } });
        } finally {
            c.getContentResolver().delete(own, null, null);
        }
        final int bin = Media.all(c, true).size();
        note(bin + " items in the bin");

        final int start = first;
        open(MainActivity.class);
        check("the grid fills", new Check() { @Override public boolean ok() { return tile(start) != null; } });
        touch(tile(start));
        check("a photo opens", new Check() { @Override public boolean ok() { return viewer() != null && text("Share") != null && text("Delete") != null; } });
        final int w = root().getWidth(), h = root().getHeight();
        final android.graphics.Bitmap seen = shot("view");
        check("the photo is really on the screen", new Check() { @Override public boolean ok() {
            int lit = 0;
            for (int i = 1; i < 20; i++) if ((seen.getPixel(w * i / 20, h / 2) & 0xFF) > 24) lit++;
            return lit > 12; } });
        swipe(w * .85f, h * .5f, w * .15f, h * .5f);
        check("swipe goes to the next photo", new Check() { @Override public boolean ok() { return viewer().index() == start + 1; } });
        for (int i = 0; i < 3; i++) swipe(w * .85f, h * .5f, w * .15f, h * .5f);
        check("three more swipes, none lost", new Check() { @Override public boolean ok() { return viewer().index() == start + 4; } });
        swipe(w * .15f, h * .5f, w * .85f, h * .5f);
        check("swipe back", new Check() { @Override public boolean ok() { return viewer().index() == start + 3; } });
        touch(w * .5f, h * .5f);
        android.os.SystemClock.sleep(130); // Android ignores a second tap that comes sooner than 40 ms
        touch(w * .5f, h * .5f);
        android.os.SystemClock.sleep(500);
        check("double tap zooms in", new Check() { @Override public boolean ok() throws Exception {
            java.lang.reflect.Field z = Viewer.class.getDeclaredField("zoom"); z.setAccessible(true); return z.getFloat(viewer()) > 2.4f; } });
        swipe(w * .8f, h * .5f, w * .3f, h * .5f);
        check("a zoomed photo moves instead of turning", new Check() { @Override public boolean ok() throws Exception {
            java.lang.reflect.Field x = Viewer.class.getDeclaredField("panX"); x.setAccessible(true);
            return viewer().index() == start + 3 && x.getFloat(viewer()) < -1; } });
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        check("back closes the photo", new Check() { @Override public boolean ok() { return viewer() == null; } });
        touch(tile(start));
        android.os.SystemClock.sleep(500);
        swipe(w * .5f, h * .4f, w * .5f, h * .8f);
        check("dragging down closes the photo", new Check() { @Override public boolean ok() { return viewer() == null; } });

        ui(new Act() { @Override public void run() { tile(start).performLongClick(); } });
        check("long press selects", new Check() { @Override public boolean ok() { return text("1 selected") != null && text("Cancel") != null; } });
        touch(tile(start + 1));
        check("a tap adds another", new Check() { @Override public boolean ok() { return text("2 selected") != null; } });
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        check("back clears the selection", new Check() { @Override public boolean ok() { return text("Gallery") != null; } });
        touch(text("Albums"));
        check("albums list", new Check() { @Override public boolean ok() { return text("OsmiumTest") != null; } });
        touch(text("OsmiumTest"));
        check("an album opens", new Check() { @Override public boolean ok() { return text("OsmiumTest") != null && tile(8) != null && kind(root(), "Tile", new int[]{0}) != null && text("28") == null; } });
        touch(text("Bin"));
        check("the bin opens", new Check() { @Override public boolean ok() { return bin > 0 ? tile(0) != null : text("Gallery") == null; } });
    }

    private static void trash(Context c, Uri u, int on) {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("is_trashed", on);
        c.getContentResolver().update(u, v, null, null);
    }

    private static boolean has(List<Media.Item> l, long id) {
        for (Media.Item i : l) if (i.id == id) return true;
        return false;
    }

}
