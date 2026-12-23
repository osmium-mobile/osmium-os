package os.osmium.camera;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Drawn on top of the picture: thirds, the focus mark, the blink when a photo is taken, and the light graph. */
final class Over extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    boolean grid, graph;
    private float fx = -1, fy;
    private int[] light;
    private boolean blink;
    private final Runnable clear = new Runnable() { @Override public void run() { fx = -1; invalidate(); } };
    private final Runnable open = new Runnable() { @Override public void run() { blink = false; invalidate(); } };

    Over(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    void focus(float x, float y) {
        fx = x;
        fy = y;
        removeCallbacks(clear);
        postDelayed(clear, 1400);
        invalidate();
    }

    void blink() {
        blink = true;
        removeCallbacks(open);
        postDelayed(open, 70);
        invalidate();
    }

    void light(int[] l) {
        light = l;
        invalidate();
    }

    /** How many pixels of each brightness, in as many bars as asked. */
    static int[] count(int[] pixels, int bars) {
        int[] r = new int[bars];
        for (int c : pixels) {
            int y = ((c >> 16 & 255) * 54 + (c >> 8 & 255) * 183 + (c & 255) * 19) >> 8;
            r[Math.min(bars - 1, y * bars / 256)]++;
        }
        return r;
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (blink) c.drawColor(0xFF000000);
        p.setStyle(Paint.Style.STROKE);
        if (grid) {
            p.setColor(0x73FFFFFF);
            p.setStrokeWidth(d);
            for (int i = 1; i < 3; i++) {
                c.drawLine(w * i / 3, 0, w * i / 3, h, p);
                c.drawLine(0, h * i / 3, w, h * i / 3, p);
            }
        }
        if (fx >= 0) {
            p.setStrokeWidth(4 * d);
            p.setColor(0x59000000);
            c.drawCircle(fx, fy, 32 * d, p);
            p.setStrokeWidth(2 * d);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(fx, fy, 32 * d, p);
        }
        p.setStyle(Paint.Style.FILL);
        if (graph && light != null) {
            float bw = 108 * d, bh = 48 * d, x0 = w - bw - 12 * d, y0 = 12 * d;
            p.setColor(0x99000000);
            c.drawRoundRect(x0 - 6 * d, y0 - 6 * d, x0 + bw + 6 * d, y0 + bh + 6 * d, 8 * d, 8 * d, p);
            int most = 1;
            for (int i = 1; i < light.length - 1; i++) most = Math.max(most, light[i]);
            p.setColor(0xFFF5F5F5);
            float step = bw / light.length;
            for (int i = 0; i < light.length; i++) {
                float t = Math.min(1, light[i] / (float) most) * bh;
                c.drawRect(x0 + i * step, y0 + bh - t, x0 + (i + .75f) * step, y0 + bh, p);
            }
        }
    }
}
