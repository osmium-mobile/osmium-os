package os.osmium.home;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import os.osmium.ui.Skin;

/** Redraws any app icon in one shape and, if asked, in the theme's own colours. */
final class Icons {
    static final String[] SHAPES = {"Circle", "Soft", "Square"};
    private static final float[] RADIUS = {0.5f, 0.3f, 0.06f};

    static Bitmap render(Drawable d, int size, int shape, boolean themed, Skin s) {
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
