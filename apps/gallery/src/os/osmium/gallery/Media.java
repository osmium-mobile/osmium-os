package os.osmium.gallery;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.MediaStore;
import android.util.Size;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Reads the phone's photo list and pictures. */
final class Media {
    static final class Item {
        long id, date, size, length;
        int w, h;
        boolean video;
        String name, mime, album, albumId;
        Uri uri;
    }

    static List<Item> all(Context c, boolean bin) {
        List<Item> out = new ArrayList<Item>();
        String[] cols = {"_id", "media_type", "datetaken", "date_modified", "_size", "duration", "width", "height",
            "_display_name", "mime_type", "bucket_display_name", "bucket_id"};
        String where = "media_type=1 OR media_type=3";
        Uri files = MediaStore.Files.getContentUri("external");
        try (Cursor q = bin ? binned(c, files, cols, where) : c.getContentResolver().query(files, cols, where, null, null)) {
            while (q != null && q.moveToNext()) {
                Item i = new Item();
                i.id = q.getLong(0);
                i.video = q.getInt(1) == 3;
                i.date = q.getLong(2);
                if (i.date <= 0) i.date = q.getLong(3) * 1000;
                i.size = q.getLong(4);
                i.length = q.getLong(5);
                i.w = q.getInt(6);
                i.h = q.getInt(7);
                i.name = text(q.getString(8), "Photo");
                i.mime = text(q.getString(9), i.video ? "video/*" : "image/*");
                i.album = text(q.getString(10), "Phone");
                i.albumId = text(q.getString(11), "0");
                i.uri = ContentUris.withAppendedId(i.video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    : MediaStore.Images.Media.EXTERNAL_CONTENT_URI, i.id);
                out.add(i);
            }
        }
        java.util.Collections.sort(out, new java.util.Comparator<Item>() {
            @Override public int compare(Item a, Item b) {
                int d = Long.compare(b.date, a.date);
                return d != 0 ? d : Long.compare(b.id, a.id);
            }
        });
        return out;
    }

    private static String text(String s, String other) { return s == null || s.isEmpty() ? other : s; }

    /** Android 11 and newer keep deleted photos for 30 days; this asks for only those. */
    private static Cursor binned(Context c, Uri files, String[] cols, String where) {
        if (Build.VERSION.SDK_INT < 30) return null;
        Bundle b = new Bundle();
        b.putString("android:query-arg-sql-selection", where);
        b.putInt("android:query-arg-match-trashed", 3);
        try {
            return (Cursor) ContentResolver.class.getMethod("query", Uri.class, String[].class, Bundle.class, CancellationSignal.class)
                .invoke(c.getContentResolver(), files, cols, b, null);
        } catch (Exception e) {
            return null;
        }
    }

    static Bitmap thumb(Context c, Item i, int px) {
        try {
            return (Bitmap) ContentResolver.class.getMethod("loadThumbnail", Uri.class, Size.class, CancellationSignal.class)
                .invoke(c.getContentResolver(), i.uri, new Size(px, px), null);
        } catch (Exception e) {
            return null;
        }
    }

    /** The whole picture, turned the right way up and no larger than max on its long side. */
    static Bitmap picture(Context c, Uri u, final int max, final boolean editable) throws IOException {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(), u), new ImageDecoder.OnHeaderDecodedListener() {
            @Override public void onHeaderDecoded(ImageDecoder d, ImageDecoder.ImageInfo info, ImageDecoder.Source s) {
                int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                float k = Math.min(1f, max / (float) Math.max(w, h));
                if (k < 1) d.setTargetSize(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)));
                if (editable) d.setAllocator(1); // ordinary memory, so it can be saved again
            }
        });
    }

    /** True, false, or null when this phone will not say. */
    static Boolean hasPlace(Context c, Item i) {
        if (i.video) return null;
        try {
            Uri full = (Uri) MediaStore.class.getMethod("setRequireOriginal", Uri.class).invoke(null, i.uri);
            try (InputStream in = c.getContentResolver().openInputStream(full)) {
                ExifInterface e = ExifInterface.class.getConstructor(InputStream.class).newInstance(in);
                return e.getAttribute(ExifInterface.TAG_GPS_LATITUDE) != null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** Writes a copy with no hidden information. Never falls back to the original. */
    static File clean(Context c, Item i, String name) throws IOException {
        File dir = ShareProvider.dir(c);
        dir.mkdirs();
        if ("image/gif".equals(i.mime)) { // GIF has no place for GPS; keep it moving
            File f = new File(dir, name + ".gif");
            write(f, read(c, i.uri));
            return f;
        }
        if ("image/jpeg".equals(i.mime)) {
            try {
                byte[] out = Clean.jpeg(read(c, i.uri), 0);
                File f = new File(dir, name + ".jpg");
                write(f, out);
                return f;
            } catch (IOException unusual) {
                // An odd file: draw it and save it fresh below, which also leaves everything hidden behind.
            }
        }
        boolean png = "image/png".equals(i.mime);
        Bitmap b = picture(c, i.uri, 8000, true);
        File f = new File(dir, name + (png ? ".png" : ".jpg"));
        try (OutputStream o = new FileOutputStream(f)) {
            if (!b.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, o)) throw new IOException("Could not save");
        } finally {
            b.recycle();
        }
        return f;
    }

    private static byte[] read(Context c, Uri u) throws IOException {
        try (InputStream in = c.getContentResolver().openInputStream(u)) {
            if (in == null) throw new IOException("Could not open");
            ByteArrayOutputStream out = new ByteArrayOutputStream(1 << 20);
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    private static void write(File f, byte[] b) throws IOException {
        try (OutputStream o = new FileOutputStream(f)) { o.write(b); }
    }

    /** Removes yesterday's shared copies. */
    static void tidy(Context c) {
        File[] old = ShareProvider.dir(c).listFiles();
        if (old == null) return;
        for (File f : old) if (System.currentTimeMillis() - f.lastModified() > 86400000L) f.delete();
    }
}
