package os.osmium.gallery;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.MediaStore;
import android.util.Size;

import java.io.InputStream;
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

    /** True, false, or null when this phone will not say. */
    static Boolean hasPlace(Context c, Item i) {
        try {
            Uri full = (Uri) MediaStore.class.getMethod("setRequireOriginal", Uri.class).invoke(null, i.uri);
            if (i.video) {
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try {
                    r.setDataSource(c, full);
                    return r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION) != null;
                } finally {
                    r.release();
                }
            }
            try (InputStream in = c.getContentResolver().openInputStream(full)) {
                ExifInterface e = ExifInterface.class.getConstructor(InputStream.class).newInstance(in);
                return e.getAttribute(ExifInterface.TAG_GPS_LATITUDE) != null;
            }
        } catch (Exception e) {
            return null;
        }
    }
}
