package os.osmium.themes;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewOutlineProvider;

import os.osmium.ui.Look;
import os.osmium.ui.Skin;

/** A small phone screen in a theme's colours. */
final class Preview extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface dots, bold;
    private Skin s;
    private int pattern;
    private Look look = new Look(0, 0, false);

    Preview(Context c, Typeface dots, Typeface bold, final float corner) {
        super(c);
        this.dots = dots;
        this.bold = bold;
        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), corner); }
        });
    }

    void set(Skin s, int pattern) {
        this.s = s;
        this.pattern = pattern;
        invalidate();
    }

    Preview look(Look l) {
        look = l;
        invalidate();
        return this;
    }

    private void panel(Canvas c, float x, float y, float w, float h, float r, int ink, double need) {
        android.graphics.RectF at = new android.graphics.RectF(x, y, x + w, y + h);
        Look.body(c, at, r, s, look.surface, Look.fill(s, look.surface, ink, need));
        Look.shine(c, at, r, s, look.surface, getWidth() / 170f);
    }

    @Override protected void onDraw(Canvas c) {
        if (s == null) return;
        float w = getWidth(), h = getHeight(), u = w / 100;
        Patterns.draw(c, s, pattern == 0 ? 1 : pattern, 0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(dots);
        p.setTextSize(27 * u);
        p.setColor(s.fg);
        float y = 31 * u;
        float one = p.measureText("1");
        c.drawText("12", 7 * u, y, p);
        c.drawText(":", 7 * u + 2 * one, y - Look.COLON * p.getTextSize(), p);
        c.drawText("45", 7 * u + 3 * one, y, p);
        p.setTypeface(bold);
        p.setTextSize(5.2f * u);
        p.setColor(s.mute);
        c.drawText("Wed 23 December", 8 * u, y + 9 * u, p);

        float top = h * .36f, side = 41.5f * u, tall = Math.min(side, h * .24f);
        panel(c, 7 * u, top, side, tall, 7 * u, s.fg, 4.5);
        panel(c, 51.5f * u, top, side, tall, 7 * u, s.fg, 4.5);
        float step = side / 7.2f;
        for (int r = 0; r < (int) (tall / step) - 1; r++) for (int k = 0; k < 6; k++) {
            p.setColor(r * 6 + k < 16 ? s.accent : s.dim);
            c.drawCircle(7 * u + step * (k + 1.1f), top + step * (r + 1.05f), step * .32f, p);
        }
        for (int i = 0; i < 2; i++) { // switches
            float yy = top + tall * (.30f + i * .40f), x = 78 * u;
            p.setColor(s.fg);
            c.drawRoundRect(57 * u, yy - 1.2f * u, (i == 0 ? 71 : 67) * u, yy + 1.2f * u, u, u, p);
            box(c, x - 1 * u, yy - 3.4f * u, 11 * u, 6.8f * u, 3.4f * u, i == 0 ? s.accent : s.dim);
            p.setColor(i == 0 ? Skin.on(s.accent) : s.mute);
            c.drawCircle(i == 0 ? x + 6.6f * u : x + 2.4f * u, yy, 2.3f * u, p);
        }

        float iy = h * .74f;
        for (int i = 0; i < 4; i++) {
            float x = (17 + i * 22) * u;
            panel(c, x - 8.6f * u, iy - 8.6f * u, 17.2f * u, 17.2f * u, 8.6f * u, s.fg, 3);
            p.setColor(i == 1 ? s.accent : i == 2 ? s.second : s.fg);
            if (i % 2 == 0) c.drawCircle(x, iy, 3.8f * u, p);
            else c.drawRoundRect(x - 3.6f * u, iy - 3.6f * u, x + 3.6f * u, iy + 3.6f * u, 1.6f * u, 1.6f * u, p);
        }
        float bh = 13 * u, by = h - bh - 7 * u;
        box(c, 7 * u, by, 86 * u, bh, bh / 2, s.accent);
        p.setColor(Skin.on(s.accent));
        p.setTextSize(5.6f * u);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("Search apps", 50 * u, by + bh / 2 + 2 * u, p);
        p.setTextAlign(Paint.Align.LEFT);
    }

    private void box(Canvas c, float x, float y, float w, float h, float r, int color) {
        p.setColor(color);
        c.drawRoundRect(x, y, x + w, y + h, r, r, p);
    }
}
