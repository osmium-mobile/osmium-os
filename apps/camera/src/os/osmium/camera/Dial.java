package os.osmium.camera;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** A ruler that slides under a fixed mark. It works in whole steps; the screen decides what each step means. */
final class Dial extends View {
    interface Moved { void to(int step); }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float gap, d;
    private int steps, major;
    private float at, lastX;
    private Moved moved;

    Dial(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        gap = 11 * d;
    }

    void set(int steps, int major, int at, Moved m) {
        this.steps = steps;
        this.major = major;
        this.at = at;
        moved = m;
        invalidate();
    }

    void show(int step) {
        at = Math.max(0, Math.min(steps - 1, step));
        invalidate();
    }

    void move(int step) {
        show(step);
        if (moved != null) moved.to(Math.round(at));
    }

    @Override protected void onDraw(Canvas c) {
        float mid = getWidth() / 2f, h = getHeight();
        int first = Math.max(0, (int) (at - mid / gap) - 1), last = Math.min(steps - 1, (int) (at + mid / gap) + 1);
        for (int i = first; i <= last; i++) {
            float x = mid + (i - at) * gap, fade = 1 - Math.abs(x - mid) / mid;
            p.setColor(0xFFFFFFFF);
            p.setAlpha(Math.round(255 * Math.max(0, Math.min(1, fade * 1.6f)) * (i % major == 0 ? .95f : .45f)));
            p.setStrokeWidth(1.5f * d);
            float tall = i % major == 0 ? .5f : .28f;
            c.drawLine(x, h * (1 - tall) / 2, x, h * (1 + tall) / 2, p);
        }
        p.setColor(0xFFFFFFFF);
        p.setStrokeWidth(3 * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(mid, h * .12f, mid, h * .88f, p);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = e.getX();
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                int was = Math.round(at);
                at = Math.max(0, Math.min(steps - 1, at - (e.getX() - lastX) / gap));
                lastX = e.getX();
                if (Math.round(at) != was) {
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    if (moved != null) moved.to(Math.round(at));
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                at = Math.round(at);
                invalidate();
                return true;
            default:
                return true;
        }
    }
}
