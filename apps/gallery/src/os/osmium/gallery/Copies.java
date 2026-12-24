package os.osmium.gallery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Makes the copies that leave the phone. The original is only ever read. Also used by the stock gallery. */
public final class Copies {
    /** Writes a copy with no hidden information. Never falls back to the original. */
    public static File clean(Context c, Uri uri, String mime, boolean video, String name) throws IOException {
        File dir = ShareProvider.dir(c);
        dir.mkdirs();
        if (video) return video(c, uri, new File(dir, name + ("video/quicktime".equals(mime) ? ".mov" : "video/3gpp".equals(mime) ? ".3gp" : ".mp4")));
        if ("image/gif".equals(mime)) { // GIF has no place for GPS; keep it moving
            File f = new File(dir, name + ".gif");
            write(f, read(c, uri));
            return f;
        }
        if ("image/jpeg".equals(mime)) {
            try {
                byte[] out = Clean.jpeg(read(c, uri), 0);
                File f = new File(dir, name + ".jpg");
                write(f, out);
                return f;
            } catch (IOException unusual) {
                // An odd file: draw it and save it fresh below, which also leaves everything hidden behind.
            }
        }
        boolean png = "image/png".equals(mime);
        Bitmap b = picture(c, uri, 8000, true);
        File f = new File(dir, name + (png ? ".png" : ".jpg"));
        try (OutputStream o = new FileOutputStream(f)) {
            if (!b.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, o)) throw new IOException("Could not save");
        } finally {
            b.recycle();
        }
        return f;
    }

    /** Copied piece by piece, so a long video needs no memory. */
    private static File video(Context c, Uri uri, File f) throws IOException {
        boolean done = false;
        try {
            try (InputStream in = c.getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(f)) {
                if (in == null) throw new IOException("Could not open");
                byte[] buf = new byte[1 << 18];
                int have = 0;
                for (int n; have < 12 && (n = in.read(buf, have, buf.length - have)) > 0; ) have += n;
                if (!CleanVideo.knows(buf, have)) throw new IOException("Not an MP4"); // before copying all of it
                out.write(buf, 0, have);
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            }
            CleanVideo.file(f);
            done = true;
            return f;
        } finally {
            if (!done) f.delete();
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

    /** Removes yesterday's shared photos, and videos after three hours: those are large. */
    public static void tidy(Context c) {
        File[] old = ShareProvider.dir(c).listFiles();
        if (old == null) return;
        for (File f : old) {
            boolean photo = f.getName().matches(".*\\.(jpg|png|gif)");
            if (System.currentTimeMillis() - f.lastModified() > (photo ? 24 : 3) * 3600000L) f.delete();
        }
    }

    private Copies() { }
}
