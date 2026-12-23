package os.osmium.gallery;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Copies a JPEG without its hidden information: place, camera, time, captions, previews and any extra
 * picture or video stuck on the end. The picture itself is copied bit for bit, so no quality is lost.
 * Plain Java, so it can be tested on a computer.
 */
final class Clean {
    /** @param turn the EXIF orientation to keep (1 to 8), or 0 to read it from the file */
    static byte[] jpeg(byte[] in, int turn) throws IOException {
        if (in.length < 4 || u(in, 0) != 0xFFD8) throw new IOException("Not a JPEG");
        ByteArrayOutputStream body = new ByteArrayOutputStream(in.length);
        int p = 2;
        while (true) {
            if (p + 2 > in.length || (in[p] & 255) != 0xFF) throw new IOException("Broken JPEG");
            while (p + 1 < in.length && (in[p + 1] & 255) == 0xFF) p++; // padding
            if (p + 2 > in.length) throw new IOException("Broken JPEG");
            int m = in[p + 1] & 255;
            if (m == 0xD9) { // end of the picture: anything after it is dropped
                body.write(in, p, 2);
                break;
            }
            if (m == 0x01 || (m >= 0xD0 && m <= 0xD8)) throw new IOException("Broken JPEG");
            if (p + 4 > in.length) throw new IOException("Broken JPEG");
            int len = u(in, p + 2);
            if (len < 2 || p + 2 + len > in.length) throw new IOException("Broken JPEG");
            if (m == 0xE1 && turn == 0) turn = orientation(in, p + 4, len - 2);
            if (keep(in, p, m, len)) body.write(in, p, 2 + len);
            p += 2 + len;
            if (m == 0xDA) { // picture data runs until the next real marker
                int from = p;
                while (true) {
                    if (p + 1 >= in.length) throw new IOException("Broken JPEG");
                    if ((in[p] & 255) == 0xFF) {
                        int n = in[p + 1] & 255;
                        if (n != 0 && n != 0xFF && !(n >= 0xD0 && n <= 0xD7)) break;
                    }
                    p++;
                }
                body.write(in, from, p - from);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(body.size() + 64);
        out.write(0xFF);
        out.write(0xD8);
        byte[] rest = body.toByteArray();
        int at = 0;
        if (rest.length > 4 && u(rest, 0) == 0xFFE0) { // JFIF must stay first
            at = 2 + u(rest, 2);
            out.write(rest, 0, at);
        }
        if (turn > 1 && turn <= 8) out.write(turnOnly(turn));
        out.write(rest, at, rest.length - at);
        return out.toByteArray();
    }

    /** Keeps what is needed to draw the picture: tables, frame, JFIF, colour profile and Adobe colour flag. */
    private static boolean keep(byte[] b, int p, int m, int len) {
        if (m == 0xFE) return false; // comment
        if (m < 0xE0 || m > 0xEF) return true;
        if (m == 0xE0) return starts(b, p + 4, len, "JFIF\0");
        if (m == 0xE2) return starts(b, p + 4, len, "ICC_PROFILE\0");
        if (m == 0xEE) return starts(b, p + 4, len, "Adobe");
        return false;
    }

    private static boolean starts(byte[] b, int at, int len, String s) {
        if (len - 2 < s.length()) return false;
        for (int i = 0; i < s.length(); i++) if ((b[at + i] & 255) != s.charAt(i)) return false;
        return true;
    }

    private static int orientation(byte[] b, int at, int len) {
        if (!starts(b, at, len + 2, "Exif\0\0") || len < 14) return 0;
        int t = at + 6, end = at + len;
        boolean le = b[t] == 'I';
        long ifd = n(b, t + 4, 4, le);
        if (ifd < 8 || t + ifd + 2 > end) return 0;
        int q = (int) (t + ifd), count = (int) n(b, q, 2, le);
        for (int i = 0, e = q + 2; i < count && e + 12 <= end; i++, e += 12) {
            if (n(b, e, 2, le) == 0x0112) return (int) n(b, e + 8, 2, le);
        }
        return 0;
    }

    private static byte[] turnOnly(int turn) {
        return new byte[]{(byte) 0xFF, (byte) 0xE1, 0, 34, 'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8,
            0, 1, 0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, (byte) turn, 0, 0, 0, 0, 0, 0};
    }

    private static int u(byte[] b, int p) { return (b[p] & 255) << 8 | (b[p + 1] & 255); }

    private static long n(byte[] b, int p, int size, boolean le) {
        long v = 0;
        for (int i = 0; i < size; i++) v = v << 8 | (b[le ? p + size - 1 - i : p + i] & 255);
        return v;
    }
}
