package os.osmium.themes;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import os.osmium.ui.Skin;

/** Backgrounds drawn from a theme's own colours. No picture files, so they fit any screen. */
final class Patterns {
    static final String[] NAMES = {"Keep mine", "Plain", "Dots", "Horizon", "Lines"};

    static void draw(Canvas c, Skin s, int pattern, float x, float y, float w, float h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(s.bg);
        c.drawRect(x, y, x + w, y + h, p);
        if (pattern == 2) {
            int n = 15;
            float step = w / n;
            for (int r = 0; r * step < h; r++) for (int k = 0; k < n; k++) {
                float far = (float) Math.hypot((k + .5f) / n - .5f, (r + .5f) * step / h - .62f);
                float size = Math.max(0, 1 - far * 1.7f);
                p.setColor(mix(s.dim, s.accent, size * size));
                c.drawCircle(x + (k + .5f) * step, y + (r + .5f) * step, step * (.06f + .16f * size), p);
            }
        } else if (pattern == 3) { // a sun on a floor of lines
            float line = y + h * .64f, r = w * .27f;
            p.setShader(new LinearGradient(0, line - r * 1.9f, 0, line, s.second, s.accent, Shader.TileMode.CLAMP));
            c.save();
            c.clipRect(x, y, x + w, line);
            c.drawCircle(x + w / 2, line - r * .72f, r, p);
            p.setShader(null);
            p.setColor(s.bg);
            for (int i = 0; i < 6; i++) c.drawRect(x, line - r * .13f - i * r * .19f, x + w, line - r * .13f - i * r * .19f + r * (.075f - i * .010f), p);
            c.restore();
            c.save();
            c.clipRect(x, line, x + w, y + h);
            p.setStrokeWidth(w * .0035f);
            p.setColor(mix(s.bg, s.accent, .62f));
            for (int i = -14; i <= 14; i++) c.drawLine(x + w / 2 + i * w * .055f, line, x + w / 2 + i * w * .34f, y + h, p);
            for (int i = 0; i < 9; i++) {
                float t = i / 8f, yy = line + (h - (line - y)) * t * t;
                c.drawLine(x, yy, x + w, yy, p);
            }
            c.restore();
        } else if (pattern == 4) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w * .006f);
            for (int i = 0; i < 16; i++) {
                p.setColor(mix(s.dim, i % 5 == 2 ? s.accent : s.dim, .9f));
                c.drawCircle(x + w * .86f, y + h * .80f, w * (.10f + i * .095f), p);
            }
        }
    }

    static int mix(int a, int b, float t) {
        int r = 0xFF;
        for (int sh = 16; sh >= 0; sh -= 8) r = r << 8 | Math.round((a >> sh & 255) + ((b >> sh & 255) - (a >> sh & 255)) * t);
        return r;
    }
}
