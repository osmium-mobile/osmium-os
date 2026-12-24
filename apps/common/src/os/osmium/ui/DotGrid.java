package os.osmium.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Shows progress as dots: the first {@code filled} of {@code total} are bright. */
public final class DotGrid extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int on, off;
    private int total = 1, filled = 0;

    public DotGrid(Context c, int on, int off) {
        super(c);
        this.on = on;
        this.off = off;
    }

    public void set(int filled, int total) {
        this.filled = filled;
        this.total = Math.max(1, total);
        invalidate();
    }

    /** The column count giving the largest dots, preferring full rows when that costs little size. */
    static int bestColumns(int n, float w, float h) {
        int best = 1, even = 1;
        float bestPitch = 0, evenPitch = 0;
        for (int cols = 1; cols <= n; cols++) {
            int rows = (n + cols - 1) / cols;
            float pitch = Math.min(w / cols, h / rows);
            if (pitch > bestPitch) {
                bestPitch = pitch;
                best = cols;
            }
            if (n % cols == 0 && pitch > evenPitch) {
                evenPitch = pitch;
                even = cols;
            }
        }
        return evenPitch >= bestPitch * 0.85f ? even : best;
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        int cols = bestColumns(total, w, h);
        int rows = (total + cols - 1) / cols;
        float pitch = Math.min(w / cols, h / rows);
        float r = pitch * 0.36f;
        float top = h - rows * pitch;
        float wide = Math.min(w / cols, pitch * 1.25f), left = (w - cols * wide) / 2; // edge to edge, or centred
        for (int i = 0; i < total; i++) {
            paint.setColor(i < filled ? on : off);
            canvas.drawCircle(left + (i % cols + 0.5f) * wide, top + (i / cols + 0.5f) * pitch, r, paint);
        }
    }
}
