package os.osmium.gallery;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/**
 * Takes the hidden information out of an MP4, MOV or 3GP: place, camera, titles, dates and any track that is
 * neither picture nor sound (action cameras and drones keep a GPS track there; subtitles go too, because drones
 * write the place into them). Hidden parts are overwritten with zeros where they stand, so picture and sound
 * are never touched or moved. Plain Java, so it can be tested on a computer.
 */
final class CleanVideo {
    /** Whether a file that starts with these bytes is of the kind this class understands. */
    static boolean knows(byte[] start, int n) {
        if (n < 8) return false;
        String t = type(start, 4);
        return t.equals("ftyp") || t.equals("moov") || t.equals("mdat") || t.equals("wide") || t.equals("free") || t.equals("skip");
    }

    /** Cleans a private copy in place. When this throws, the copy is not clean and must not be shared. */
    static void file(File f) throws IOException {
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            new CleanVideo(r).run();
        }
    }

    private final RandomAccessFile f;
    private final List<long[]> media = new ArrayList<long[]>(); // where picture and sound data may be
    private final List<long[]> secret = new ArrayList<long[]>(); // samples of dropped tracks
    private byte[] m; // the moov box, which describes everything else
    private boolean dropped;

    private CleanVideo(RandomAccessFile f) { this.f = f; }

    private void run() throws IOException {
        long end = f.length(), at = 0, moov = -1;
        boolean pieces = false;
        byte[] h = new byte[16];
        List<long[]> hide = new ArrayList<long[]>();
        List<long[]> parts = new ArrayList<long[]>();
        while (at < end) {
            if (end - at < 8) break;
            f.seek(at);
            f.readFully(h, 0, 8);
            String t = type(h, 4);
            long size = n(h, 0, 4);
            int head = 8;
            if (size == 1) {
                if (end - at < 16) break;
                f.readFully(h, 8, 8);
                size = n(h, 8, 8);
                head = 16;
            } else if (size == 0) size = end - at; // the last box may simply run to the end
            boolean needed = t.equals("ftyp") || t.equals("styp") || t.equals("sidx") || t.equals("mfra") || t.equals("wide");
            boolean big = t.equals("moov") || t.equals("mdat") || t.equals("moof");
            if (size < head || size > end - at) {
                if (needed || big) throw new IOException("Broken video");
                break; // something stuck on behind the video
            }
            if (t.equals("moov")) {
                if (moov >= 0 || size > 256 << 20) throw new IOException("Unusual video");
                moov = at;
                m = new byte[(int) size];
                f.seek(at);
                f.readFully(m);
                if (head != 8) throw new IOException("Unusual video");
            } else if (t.equals("mdat")) media.add(new long[]{at + head, at + size});
            else if (t.equals("moof")) {
                pieces = true;
                parts.add(new long[]{at, size});
            } else if (!needed) hide.add(new long[]{at, at + size, head});
            at += size;
        }
        if (m == null || media.isEmpty()) throw new IOException("Not a complete video");
        movie();
        if (dropped && pieces) throw new IOException("Unusual video"); // the hidden track is spread over all the pieces
        // Everything was understood: only now is the copy changed.
        for (long[] p : parts) piece(p[0], p[1]);
        for (long[] x : secret) zero(x[0], x[1]);
        for (long[] x : hide) {
            f.seek(x[0] + 4);
            f.write(FREE);
            zero(x[0] + x[2], x[1]);
        }
        f.seek(moov);
        f.write(m);
        if (at < end) f.setLength(at);
    }

    private static final byte[] FREE = {'f', 'r', 'e', 'e'};

    private interface Box { void at(String type, int from, int body, int to) throws IOException; }

    /** Visits the boxes inside a part of b. */
    private static void each(byte[] b, int from, int to, Box what) throws IOException {
        int p = from;
        while (to - p >= 8) {
            long size = n(b, p, 4);
            int head = 8;
            if (size == 1 && to - p >= 16) {
                size = n(b, p + 8, 8);
                head = 16;
            } else if (size == 0) {
                if (n(b, p + 4, 4) == 0) break; // QuickTime ends some lists with zeros
                size = to - p;
            }
            if (size < head || size > to - p) throw new IOException("Broken video");
            what.at(type(b, p + 4), p, p + head, p + (int) size);
            p += (int) size;
        }
        for (; p < to; p++) b[p] = 0;
    }

    private static void free(byte[] b, int from, int to) {
        System.arraycopy(FREE, 0, b, from + 4, 4);
        for (int i = from + (n(b, from, 4) == 1 ? 16 : 8); i < to; i++) b[i] = 0;
    }

    private void movie() throws IOException {
        final List<int[]> kept = new ArrayList<int[]>();
        final boolean[] head = {false};
        each(m, 8, m.length, new Box() {
            @Override public void at(String t, int from, int body, int to) throws IOException {
                if (t.equals("cmov")) throw new IOException("Unusual video"); // a packed description
                if (t.equals("mvhd")) {
                    times(m, body, to);
                    head[0] = true;
                } else if (t.equals("trak")) {
                    if (seenOrHeard(body, to)) kept.add(new int[]{body, to});
                    else {
                        samples(body, to);
                        free(m, from, to);
                        dropped = true;
                    }
                } else if (!t.equals("mvex") && !t.equals("iods")) free(m, from, to);
            }
        });
        if (!head[0] || kept.isEmpty()) throw new IOException("Nothing to see in this video");
        for (int[] k : kept) track(k[0], k[1]);
    }

    /** The first box of this path, as {body, end}, or null. */
    private int[] find(int from, int to, String... path) throws IOException {
        int[] in = {from, to};
        for (final String want : path) {
            final int[][] hit = {null};
            // A copy of the bounds only: each() may tidy zeros at the end, which is harmless here.
            each(m, in[0], in[1], new Box() {
                @Override public void at(String t, int f, int body, int e) {
                    if (hit[0] == null && t.equals(want)) hit[0] = new int[]{body, e};
                }
            });
            if (hit[0] == null) return null;
            in = hit[0];
        }
        return in;
    }

    private boolean seenOrHeard(int from, int to) throws IOException {
        int[] h = find(from, to, "mdia", "hdlr");
        if (h == null || h[1] - h[0] < 12) throw new IOException("Broken video");
        String kind = type(m, h[0] + 8);
        return kind.equals("vide") || kind.equals("soun");
    }

    private void track(int from, int to) throws IOException {
        each(m, from, to, new Box() {
            @Override public void at(String t, int a, int body, int e) throws IOException {
                if (t.equals("tkhd")) times(m, body, e);
                else if (t.equals("mdia")) each(m, body, e, new Box() {
                    @Override public void at(String t, int a, int body, int e) throws IOException {
                        if (t.equals("mdhd")) times(m, body, e);
                        else if (t.equals("minf")) each(m, body, e, new Box() {
                            @Override public void at(String t, int a, int body, int e) {
                                if (t.equals("udta") || t.equals("meta") || t.equals("uuid")) free(m, a, e);
                            }
                        });
                        else if (!t.equals("hdlr") && !t.equals("elng")) free(m, a, e);
                    }
                });
                else if (t.equals("tref") ? dropped : !t.equals("edts") && !t.equals("tapt")) free(m, a, e);
            }
        });
    }

    /** Remembers where the data of a track lies that will not be shared. */
    private void samples(int from, int to) throws IOException {
        int[] table = find(from, to, "mdia", "minf", "stbl");
        if (table == null) throw new IOException("Broken video");
        int[] sizes = find(table[0], table[1], "stsz"), small = find(table[0], table[1], "stz2"), runs = find(table[0], table[1], "stsc"),
            near = find(table[0], table[1], "stco"), far = find(table[0], table[1], "co64");
        int[] chunks = near != null ? near : far;
        if (sizes == null && small == null || runs == null || chunks == null) throw new IOException("Broken video");
        int wide = near != null ? 4 : 8;
        long count = num(chunks, 4), steps = num(runs, 4);
        int[] sz = sizes != null ? sizes : small;
        long same = sizes != null ? num(sz, 4) : 0, all = num(sz, 8);
        int bits = sizes != null ? 32 : (int) (num(sz, 4) & 255);
        if (bits != 32 && bits != 16 && bits != 8 && bits != 4) throw new IOException("Broken video");
        long sample = 0, step = 0, per = 0;
        for (long c = 0; c < count && sample < all; c++) {
            while (step < steps && num(runs, 8 + step * 12) <= c + 1) {
                per = num(runs, 12 + step * 12);
                step++;
            }
            int o = spot(chunks, 8 + c * wide, wide);
            long a = n(m, o, wide), b = a;
            for (long i = 0; i < per && sample < all; i++, sample++) {
                if (same != 0) b += same;
                else if (bits == 4) b += m[spot(sz, 12 + sample / 2, 1)] >> (sample % 2 == 0 ? 4 : 0) & 15;
                else b += n(m, spot(sz, 12 + sample * (bits / 8), bits / 8), bits / 8);
            }
            if (a == b) continue;
            boolean inside = false;
            for (long[] d : media) inside |= a >= d[0] && b <= d[1];
            if (!inside) throw new IOException("Unusual video");
            secret.add(new long[]{a, b});
        }
        if (sample < all) throw new IOException("Broken video");
    }

    private long num(int[] box, long at) throws IOException { return n(m, spot(box, at, 4), 4); }

    private static int spot(int[] box, long at, int len) throws IOException {
        if (at < 0 || box[0] + at + len > box[1]) throw new IOException("Broken video");
        return (int) (box[0] + at);
    }

    /** Clears when it was made and changed. */
    private static void times(byte[] b, int body, int to) throws IOException {
        int len = b[body] == 1 ? 16 : 8;
        if (body + 4 + len > to) throw new IOException("Broken video");
        for (int i = body + 4; i < body + 4 + len; i++) b[i] = 0;
    }

    /** One piece of a video that is stored in pieces. */
    private void piece(long at, long size) throws IOException {
        if (size > 64 << 20) throw new IOException("Unusual video");
        final byte[] b = new byte[(int) size];
        f.seek(at);
        f.readFully(b);
        final boolean[] changed = {false};
        each(b, 8, b.length, new Box() {
            @Override public void at(String t, int from, int body, int to) throws IOException {
                if (t.equals("traf")) each(b, body, to, this);
                else if (t.equals("udta") || t.equals("meta") || t.equals("uuid")) {
                    free(b, from, to);
                    changed[0] = true;
                }
            }
        });
        if (!changed[0]) return;
        f.seek(at);
        f.write(b);
    }

    private void zero(long from, long to) throws IOException {
        byte[] none = new byte[(int) Math.min(1 << 16, Math.max(0, to - from))];
        f.seek(from);
        for (long left = to - from; left > 0; left -= none.length) f.write(none, 0, (int) Math.min(none.length, left));
    }

    private static String type(byte[] b, int p) {
        char[] c = new char[4];
        for (int i = 0; i < 4; i++) c[i] = (char) (b[p + i] & 255);
        return new String(c);
    }

    private static long n(byte[] b, int p, int size) {
        long v = 0;
        for (int i = 0; i < size; i++) v = v << 8 | (b[p + i] & 255);
        return v;
    }
}
