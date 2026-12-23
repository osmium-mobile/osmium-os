package os.osmium.gallery;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.VelocityTracker;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** One picture at a time: swipe sideways to move, pinch or double tap to zoom, drag down to close. */
final class Viewer extends View {
    interface Pages {
        int count();
        Bitmap at(int i); // null while it loads
        void changed(int i);
        void tapped();
        void closed();
    }

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Pages pages;
    private final ScaleGestureDetector pinch;
    private final GestureDetector taps;
    private final float gap, slop;
    private VelocityTracker speed;
    private ValueAnimator anim;
    private int index;
    private float zoom = 1, panX, panY; // of the current picture
    private float slide, drop;          // of the whole page
    private float lastX, lastY;
    private int turning;                // which way the page is settling: -1, 0 or 1
    private int mode;                   // 0 undecided, 1 sideways, 2 closing, 3 moving a zoomed picture

    Viewer(Context c, final Pages pages, int start) {
        super(c);
        this.pages = pages;
        index = start;
        float d = c.getResources().getDisplayMetrics().density;
        gap = 24 * d;
        slop = 8 * d;
        pinch = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector s) {
                if (mode == 1 || mode == 2) return false;
                zoomAt(zoom * s.getScaleFactor(), s.getFocusX(), s.getFocusY());
                mode = 3;
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
        taps = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                pages.tapped();
                return true;
            }
            @Override public boolean onDoubleTap(final MotionEvent e) {
                if (slide != 0) return true; // still turning the page
                final float x = e.getX(), y = e.getY(), from = zoom, to = zoom > 1.05f ? 1 : 2.5f;
                run(from, to, 220, new Step() {
                    @Override public void at(float v) { zoomAt(v, x, y); }
                }, null);
                return true;
            }
        });
    }

    int index() { return index; }

    /** After a delete: stay on the same place, or move to the new last picture. */
    void reset(int i) {
        stop();
        index = Math.max(0, Math.min(pages.count() - 1, i));
        turning = 0;
        zoom = 1;
        panX = panY = slide = drop = 0;
        invalidate();
    }

    private interface Step { void at(float v); }

    private void run(float a, float b, int ms, final Step step, final Runnable end) {
        stop();
        anim = ValueAnimator.ofFloat(a, b);
        anim.setDuration(ms);
        anim.setInterpolator(new DecelerateInterpolator(1.8f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator v) {
                step.at((Float) v.getAnimatedValue());
                invalidate();
            }
        });
        if (end != null) anim.addListener(new AnimatorListenerAdapter() {
            boolean cancelled;
            @Override public void onAnimationCancel(Animator x) { cancelled = true; }
            @Override public void onAnimationEnd(Animator x) { if (!cancelled) end.run(); }
        });
        anim.start();
    }

    private void stop() {
        if (anim != null) anim.cancel();
        anim = null;
    }

    private float fit(Bitmap b) { return Math.min(getWidth() / (float) b.getWidth(), getHeight() / (float) b.getHeight()); }

    private void zoomAt(float z, float x, float y) {
        z = Math.max(1, Math.min(8, z));
        float k = z / zoom, cx = getWidth() / 2f, cy = getHeight() / 2f;
        panX = (x - cx) - (x - cx - panX) * k;
        panY = (y - cy) - (y - cy - panY) * k;
        zoom = z;
        limit();
        invalidate();
    }

    private void limit() {
        Bitmap b = pages.at(index);
        if (b == null) {
            panX = panY = 0;
            return;
        }
        float s = fit(b) * zoom;
        float mx = Math.max(0, (b.getWidth() * s - getWidth()) / 2), my = Math.max(0, (b.getHeight() * s - getHeight()) / 2);
        panX = Math.max(-mx, Math.min(mx, panX));
        panY = Math.max(-my, Math.min(my, panY));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth();
        c.drawARGB(Math.round(255 * Math.max(0.35f, 1 - Math.abs(drop) / Math.max(1, getHeight()))), 0, 0, 0);
        draw(c, index, slide, true);
        if (slide > 0) draw(c, index - 1, slide - w - gap, false);
        if (slide < 0) draw(c, index + 1, slide + w + gap, false);
    }

    private void draw(Canvas c, int i, float dx, boolean current) {
        if (i < 0 || i >= pages.count()) return;
        Bitmap b = pages.at(i);
        if (b == null) return;
        float s = fit(b) * (current ? zoom : 1);
        m.setScale(s, s);
        m.postTranslate((getWidth() - b.getWidth() * s) / 2 + dx + (current ? panX : 0),
            (getHeight() - b.getHeight() * s) / 2 + (current ? panY + drop : 0));
        c.drawBitmap(b, m, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (pages.count() == 0) return false;
        // Before the detectors: a double tap starts its zoom inside this very event.
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) stop();
        pinch.onTouchEvent(e);
        taps.onTouchEvent(e);
        if (speed == null) speed = VelocityTracker.obtain();
        speed.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mode = 0;
                drop = 0;
                if (slide != 0) { // caught while turning the page: finish that turn, then follow the finger
                    turn(turning);
                    mode = 1;
                }
                lastX = e.getX();
                lastY = e.getY();
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
                int skip = e.getActionMasked() == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1;
                int p = skip == 0 ? 1 : 0;
                lastX = e.getX(p);
                lastY = e.getY(p);
                break;
            case MotionEvent.ACTION_MOVE:
                if (e.getPointerCount() > 1) break;
                float dx = e.getX() - lastX, dy = e.getY() - lastY;
                if (mode == 0) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) < slop) break;
                    stop();
                    mode = zoom > 1.02f ? 3 : Math.abs(dx) > Math.abs(dy) ? 1 : 2;
                }
                lastX = e.getX();
                lastY = e.getY();
                if (mode == 1) {
                    boolean edge = slide + dx > 0 && index == 0 || slide + dx < 0 && index == pages.count() - 1;
                    slide += edge ? dx * 0.3f : dx;
                } else if (mode == 2) {
                    drop += dy;
                } else if (zoom > 1.02f) {
                    panX += dx;
                    panY += dy;
                    limit();
                }
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                speed.computeCurrentVelocity(1000);
                float vx = speed.getXVelocity(), vy = speed.getYVelocity();
                speed.recycle();
                speed = null;
                boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
                if (mode == 1) settle(up ? vx : 0);
                else if (mode == 2) {
                    if (up && drop > 0 && (drop > getHeight() / 6f || vy > 1500)) pages.closed();
                    else back();
                }
                break;
            default:
        }
        return true;
    }

    private void back() {
        run(drop, 0, 200, new Step() {
            @Override public void at(float v) { drop = v; }
        }, null);
    }

    /** Makes the neighbour the current picture without moving anything on screen. */
    private void turn(int to) {
        turning = 0;
        if (to == 0) return;
        index += to;
        slide += to * (getWidth() + gap);
        zoom = 1;
        panX = panY = 0;
        pages.changed(index);
    }

    private void settle(float vx) {
        final int to = (slide < -getWidth() / 3f || slide < 0 && vx < -600) && index < pages.count() - 1 ? 1
            : (slide > getWidth() / 3f || slide > 0 && vx > 600) && index > 0 ? -1 : 0;
        turning = to;
        drop = 0;
        run(slide, -to * (getWidth() + gap), 240, new Step() {
            @Override public void at(float v) { slide = v; }
        }, new Runnable() {
            @Override public void run() {
                turn(to);
                slide = 0;
                invalidate();
            }
        });
    }
}
