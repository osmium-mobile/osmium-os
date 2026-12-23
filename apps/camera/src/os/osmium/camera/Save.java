package os.osmium.camera;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Puts pictures and videos in DCIM/Osmium. They stay hidden from other apps until they are complete. */
final class Save {
    static Uri begin(Context c, boolean video) {
        ContentValues v = new ContentValues();
        String n = (video ? "VID_" : "IMG_") + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        v.put("_display_name", n + (video ? ".mp4" : ".jpg"));
        v.put("mime_type", video ? "video/mp4" : "image/jpeg");
        v.put("relative_path", "DCIM/Osmium");
        v.put("datetaken", System.currentTimeMillis());
        v.put("is_pending", 1);
        return c.getContentResolver().insert(video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
    }

    static void done(Context c, Uri u) {
        ContentValues v = new ContentValues();
        v.put("is_pending", 0);
        c.getContentResolver().update(u, v, null, null);
    }

    static void drop(Context c, Uri u) {
        if (u != null) c.getContentResolver().delete(u, null, null);
    }

    static Uri photo(Context c, byte[] jpeg) throws IOException {
        ContentResolver r = c.getContentResolver();
        Uri u = begin(c, false);
        if (u == null) throw new IOException("no place to save");
        try (OutputStream o = r.openOutputStream(u)) {
            if (o == null) throw new IOException("no place to save");
            o.write(jpeg);
        } catch (IOException | RuntimeException e) {
            drop(c, u);
            throw new IOException(e);
        }
        done(c, u);
        return u;
    }
}
