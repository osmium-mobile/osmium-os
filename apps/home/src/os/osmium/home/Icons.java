package os.osmium.home;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import java.text.NumberFormat;

import os.osmium.ui.Look;
import os.osmium.ui.Skin;

/** Redraws any app icon in one shape and, if asked, in the theme's own colours. */
final class Icons {
    static final String[] SHAPES = {"Circle", "Soft", "Square"};
    private static final float[] RADIUS = {0.5f, 0.3f, 0.06f};

    static Bitmap render(Drawable d, int size, int shape, boolean themed, Skin s, Look l) {
        if (l.surface != Look.SOLID) return clear(d, size, shape, themed, s, l.surface);
        Drawable mono = themed ? part(d, "getMonochrome") : null;
        if (mono != null) return single(mono, size, shape, s);
        Bitmap layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(layer);
        c.drawColor(themed ? (s.light ? Color.WHITE : Color.BLACK) : s.card);

        Drawable back = part(d, "getBackground"), front = part(d, "getForeground");
        if (back != null || front != null) {
            // Adaptive icon layers are 1.5x the visible area.
            int o = size / 4;
            draw(back, c, -o, size + o);
            draw(front, c, -o, size + o);
        } else {
            int in = Math.round(size * 0.16f);
            draw(d, c, in, size - in);
        }

        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new BitmapShader(layer, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        if (themed) {
            p.setColorFilter(new ColorMatrixColorFilter(s.light ? duotone(s.fg, s.card) : duotone(s.card, s.fg)));
        }
        float r = size * RADIUS[shape];
        new Canvas(out).drawRoundRect(new RectF(0, 0, size, size), r, r, p);
        return out;
    }

    /** A see-through plate with the icon's own drawing on it: whatever differs from the icon's background colour. */
    private static Bitmap clear(Drawable d, int size, int shape, boolean themed, Skin s, int kind) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        RectF all = new RectF(0, 0, size, size);
        float r = size * RADIUS[shape], px = size / 56f;
        Look.body(c, all, r, s, kind, Look.fill(s, kind, s.fg, 3));
        Drawable mono = themed ? part(d, "getMonochrome") : null, back = part(d, "getBackground"), front = part(d, "getForeground");
        if (mono != null) {
            mono = mono.mutate();
            mono.setColorFilter(s.fg, android.graphics.PorterDuff.Mode.SRC_IN);
            draw(mono, c, -size / 4, size + size / 4);
        } else {
            Bitmap layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas on = new Canvas(layer);
            boolean layers = back != null || front != null;
            int in = Math.round(size * .16f), o = size / 4;
            if (layers) {
                draw(back, on, -o, size + o);
                draw(front, on, -o, size + o);
            } else draw(d, on, in, size - in);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            if (themed) {
                int[] dots = new int[size * size];
                layer.getPixels(dots, 0, size, 0, 0, size, size);
                glyph(dots, size, layers ? .42f : .29f, layers ? 1 : .30f, s.fg);
                layer.setPixels(dots, 0, size, 0, 0, size, size);
            }
            p.setShader(new BitmapShader(layer, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            c.drawRoundRect(all, r, r, p);
        }
        Look.shine(c, all, r, s, kind, px);
        return out;
    }

    /** A calendar page with today's number cut out of it. The picture inside a calendar app always shows the same day. */
    static Bitmap today(int day, Typeface face, int size, int shape, boolean themed, Skin s, Look l) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        RectF all = new RectF(0, 0, size, size);
        float r = size * RADIUS[shape], px = size / 56f, left = 14 * px, right = 42 * px;
        Look.body(c, all, r, s, l.surface, Look.fill(s, l.surface, s.fg, 3));

        Bitmap page = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas on = new Canvas(page);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(themed ? s.fg : s.accent);
        on.drawRoundRect(new RectF(left, 15 * px, right, 43 * px), 6 * px, 6 * px, p);
        for (float x : new float[]{21 * px, 35 * px}) on.drawRoundRect(new RectF(x - 1.5f * px, 12 * px, x + 1.5f * px, 18 * px), 1.5f * px, 1.5f * px, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        on.drawRect(left, 20.5f * px, right, 22 * px, p);
        p.setTypeface(face);
        p.setTextSize(17 * px);
        p.setTextAlign(Paint.Align.CENTER);
        String number = NumberFormat.getIntegerInstance().format(day);
        Rect ink = new Rect();
        p.getTextBounds(number, 0, number.length(), ink);
        on.drawText(number, size / 2f, 32.5f * px - ink.exactCenterY(), p);
        c.drawBitmap(page, 0, 0, null);

        Look.shine(c, all, r, s, l.surface, px);
        return out;
    }

    /** Keeps what stands out from the colour around the edge, in one ink. Without a clear edge colour the icon's own light and shade are kept. */
    static void glyph(int[] dots, int size, float ring, float within, int ink) {
        int n = 24, found = 0, red = 0, green = 0, blue = 0;
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            int v = dots[(int) (size * (.5 + ring * Math.sin(a))) * size + (int) (size * (.5 + ring * Math.cos(a)))];
            if (v >>> 24 < 200) continue;
            found++;
            red += v >> 16 & 255;
            green += v >> 8 & 255;
            blue += v & 255;
        }
        boolean plate = found >= n * 3 / 4;
        if (plate) { red /= found; green /= found; blue /= found; }
        float most = plate ? spread(dots, red, green, blue) : 0;
        if (plate && most < 30) plate = false; // all one shade
        most = 0;
        float[] far = new float[dots.length];
        for (int i = 0; i < dots.length; i++) {
            int v = dots[i], a = v >>> 24;
            if (a == 0) continue;
            float x = (v >> 16 & 255) - red, y = (v >> 8 & 255) - green, z = (v & 255) - blue;
            far[i] = plate ? (float) Math.sqrt(x * x * .30f + y * y * .55f + z * z * .15f) : 90 + .65f * (.299f * (v >> 16 & 255) + .587f * (v >> 8 & 255) + .114f * (v & 255));
            if (a > 200) most = Math.max(most, far[i]);
        }
        float full = Math.max(24, most * .72f);
        if (plate) for (int i = 0; i < dots.length; i++) // the plate's own rim and shadow
            if (Math.hypot(i % size - size / 2f, i / size - size / 2f) > size * within) dots[i] = 0;
        for (int i = 0; i < dots.length; i++) dots[i] = Math.round((dots[i] >>> 24) * Math.min(1, far[i] / full)) << 24 | ink & 0xFFFFFF;
    }

    private static float spread(int[] dots, int red, int green, int blue) {
        float most = 0;
        for (int v : dots) if (v >>> 24 > 200) most = Math.max(most, Math.max(Math.abs((v >> 16 & 255) - red), Math.max(Math.abs((v >> 8 & 255) - green), Math.abs((v & 255) - blue))));
        return most;
    }

    /** Apps that ship a one-colour icon (Android 13 and newer) get it drawn directly, which stays sharpest. */
    private static Bitmap single(Drawable mono, int size, int shape, Skin s) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(s.card);
        float r = size * RADIUS[shape];
        c.drawRoundRect(new RectF(0, 0, size, size), r, r, p);
        Drawable m = mono.mutate();
        m.setColorFilter(s.fg, android.graphics.PorterDuff.Mode.SRC_IN);
        draw(m, c, -size / 4, size + size / 4);
        return out;
    }

    /** Maps black to lo, white to hi, and every shade in between. */
    static float[] duotone(int lo, int hi) {
        float[] m = new float[20];
        int[] a = {lo >> 16 & 255, lo >> 8 & 255, lo & 255};
        int[] b = {hi >> 16 & 255, hi >> 8 & 255, hi & 255};
        for (int row = 0; row < 3; row++) {
            float k = (b[row] - a[row]) / 255f;
            m[row * 5] = 0.299f * k;
            m[row * 5 + 1] = 0.587f * k;
            m[row * 5 + 2] = 0.114f * k;
            m[row * 5 + 4] = a[row];
        }
        m[18] = 1;
        return m;
    }

    private static void draw(Drawable d, Canvas c, int from, int to) {
        if (d == null) return;
        d.setBounds(from, from, to, to);
        d.draw(c);
    }

    /** AdaptiveIconDrawable is newer than the SDK we compile with, so its public getters are looked up by name. */
    private static Drawable part(Drawable d, String getter) {
        if (d == null || !d.getClass().getName().equals("android.graphics.drawable.AdaptiveIconDrawable")) return null;
        try {
            return (Drawable) d.getClass().getMethod(getter).invoke(d);
        } catch (Exception e) {
            return null;
        }
    }
}
