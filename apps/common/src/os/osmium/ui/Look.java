package os.osmium.ui;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.animation.TimeInterpolator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/** What things are made of and how they answer a touch. It goes with any theme's colours. */
public final class Look {
    public static final String[] SURFACES = {"Solid", "Glass", "Outline"}, TOUCHES = {"Ripple", "Bounce", "Glow", "None"};
    public static final int SOLID = 0, GLASS = 1, OUTLINE = 2, RIPPLE = 0, BOUNCE = 1, GLOW = 2, NONE = 3;

    /** The dot font draws its colon one dot too low beside numbers. This much of the text size lifts it to the middle. */
    public static final float COLON = .1f;

    public final int surface, touch;
    public final boolean buzz;

    public Look(int surface, int touch, boolean buzz) {
        this.surface = surface >= 0 && surface < SURFACES.length ? surface : SOLID;
        this.touch = touch >= 0 && touch < TOUCHES.length ? touch : RIPPLE;
        this.buzz = buzz;
    }

    public boolean same(Look o) { return o != null && surface == o.surface && touch == o.touch && buzz == o.buzz; }

    /** From Osmium Themes. Solid with a ripple when that app is missing or older. */
    public static Look chosen(Context c) {
        try (Cursor q = c.getContentResolver().query(Skin.THEMES, null, null, null, null)) {
            if (q != null && q.moveToFirst() && q.getColumnIndex("surface") >= 0)
                return new Look(q.getInt(q.getColumnIndex("surface")), q.getInt(q.getColumnIndex("touch")), q.getInt(q.getColumnIndex("buzz")) == 1);
        } catch (RuntimeException notThere) { /* fall through */ }
        return new Look(SOLID, RIPPLE, false);
    }

    /** Whether the wallpaper on the phone right now is the one Osmium Themes drew for its theme. */
    public static boolean ownPaper(Context c) {
        try {
            android.os.Bundle b = c.getContentResolver().call(Skin.THEMES, "paper", null, null);
            int drawn = b == null ? 0 : b.getInt("paper");
            Object now = android.app.WallpaperManager.class.getMethod("getWallpaperId", int.class).invoke(android.app.WallpaperManager.getInstance(c), 1);
            return drawn > 0 && now.equals(drawn);
        } catch (Exception notThere) {
            return false;
        }
    }

    /** Asks Osmium Themes to redraw its wallpaper in the colours just chosen. Slow, so never on the main thread. */
    public static void repaint(Context c) {
        try {
            c.getContentResolver().call(Skin.THEMES, "repaint", null, null);
        } catch (RuntimeException notThere) { /* then there is no drawing of ours either */ }
    }

    // ---------------------------------------------------------------- surfaces

    /** How solid glass must be for this ink to stay readable over the theme's brightest colours. */
    public static float fill(Skin s, int kind, int ink, double need) {
        if (kind == SOLID) return 1;
        int own = kind == GLASS ? s.card : s.bg;
        for (float f = .30f; f < .92f; f += .04f) {
            boolean ok = true;
            for (int behind : new int[]{s.accent, s.second, s.bg}) {
                int seen = mix(behind, own, f);
                if (kind == GLASS) seen = mix(seen, 0xFFFFFFFF, s.light ? .2f : .10f);
                ok &= Skin.contrast(ink, seen) >= need;
            }
            if (ok) return f;
        }
        return .92f;
    }

    public static int mix(int a, int b, float t) {
        int r = 0xFF;
        for (int sh = 16; sh >= 0; sh -= 8) r = r << 8 | Math.round((a >> sh & 255) + ((b >> sh & 255) - (a >> sh & 255)) * t);
        return r;
    }

    private static int clear(int colour, float much) { return colour & 0xFFFFFF | Math.round(255 * much) << 24; }

    /** The body of a panel or an icon plate. */
    public static void body(Canvas c, RectF r, float round, Skin s, int kind, float fill) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(clear(kind == OUTLINE ? s.bg : s.card, fill));
        c.drawRoundRect(r, round, round, p);
    }

    /** Light on the glass, or the line around an outline. Drawn over the body. */
    public static void shine(Canvas c, RectF r, float round, Skin s, int kind, float px) {
        if (kind == SOLID) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float w = kind == GLASS ? px : 1.5f * px;
        RectF in = new RectF(r.left + w / 2, r.top + w / 2, r.right - w / 2, r.bottom - w / 2);
        if (kind == GLASS) {
            float a = s.light ? .55f : .20f;
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{clear(0xFFFFFF, a), clear(0xFFFFFF, a * .15f), clear(0xFFFFFF, a * .4f)}, new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, round, round, p);
            int edge = s.light ? s.fg : 0xFFFFFF;
            p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, new int[]{clear(edge, s.light ? .30f : .70f), clear(edge, .10f), clear(edge, s.light ? .18f : .38f)}, new float[]{0, .55f, 1}, Shader.TileMode.CLAMP));
        } else p.setColor(clear(s.accent, .85f));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        c.drawRoundRect(in, round - w / 2, round - w / 2, p);
    }

    /** A panel for text, made of the chosen surface. */
    public Drawable panel(Skin s, float round, int ink, float px) { return panel(s, round, px, fill(s, surface, ink, 4.5)); }

    /** A panel that lies over other text and icons, so only a hint of them may come through. */
    public Drawable sheet(Skin s, float round, float px) { return panel(s, round, px, .94f); }

    private Drawable panel(final Skin s, final float round, final float px, final float fill) {
        if (surface == SOLID) {
            GradientDrawable d = new GradientDrawable();
            d.setColor(s.card);
            d.setCornerRadius(round);
            return d;
        }
        return new Drawable() {
            private RectF at() { return new RectF(getBounds()); }
            private float corner() { return Math.min(round, Math.min(getBounds().width(), getBounds().height()) / 2f); }
            @Override public void draw(Canvas c) {
                body(c, at(), corner(), s, surface, fill);
                shine(c, at(), corner(), s, surface, px);
            }
            @Override public void getOutline(Outline o) { o.setRoundRect(getBounds(), corner()); o.setAlpha(0); }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(ColorFilter f) { }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    // ---------------------------------------------------------------- touch

    /** Touch for a button or panel, drawn on its own body. Everything here only runs while a finger is down or just after. */
    public void feel(View v, Drawable back, int ink, int glow, float round, float px) {
        if (touch == RIPPLE) {
            GradientDrawable shape = new GradientDrawable(); // keeps the ripple inside, even when the body is see-through
            shape.setColor(0xFFFFFFFF);
            shape.setCornerRadius(round);
            v.setBackground(new RippleDrawable(ColorStateList.valueOf(clear(ink, .25f)), back, shape));
        }
        else if (touch == GLOW) {
            GradientDrawable light = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{clear(glow, .60f), clear(glow, .25f)});
            light.setCornerRadius(round);
            StateListDrawable when = new StateListDrawable();
            when.setEnterFadeDuration(60);
            when.setExitFadeDuration(420);
            when.addState(new int[]{android.R.attr.state_pressed}, light);
            when.addState(new int[0], new ColorDrawable(0));
            v.setBackground(new LayerDrawable(new Drawable[]{back, when}));
        } else v.setBackground(back);
        spring(v, .94f);
    }

    /** Touch for something without a body, such as an app: the light sits exactly behind {@code icon}, and only the icon moves.
     *  The light is larger than the icon, so the parents of {@code v} must not clip their children. */
    public void feel(View v, View icon, int ink, int glow, float radius) {
        v.setBackground(touch == RIPPLE || touch == GLOW ? new Light(icon, touch == GLOW ? glow : ink, radius, touch == GLOW) : null);
        spring(icon, .84f);
    }

    private void spring(View v, float small) {
        if (touch != BOUNCE && touch != GLOW) {
            v.setStateListAnimator(null);
            return;
        }
        boolean glow = touch == GLOW;
        StateListAnimator a = new StateListAnimator();
        a.addState(new int[]{android.R.attr.state_pressed}, size(v, glow ? 1.04f : small, 90, new DecelerateInterpolator()));
        a.addState(new int[0], size(v, 1, glow ? 200 : 380, glow ? new DecelerateInterpolator() : new OvershootInterpolator(3.2f)));
        v.setStateListAnimator(a);
    }

    /** A round light centred on a view, coming up while pressed and fading after. */
    private static final class Light extends Drawable implements android.animation.ValueAnimator.AnimatorUpdateListener {
        private final View icon;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radius;
        private final boolean glow;
        private float on;
        private boolean down;
        private android.animation.ValueAnimator run;

        Light(View icon, int colour, float radius, boolean glow) {
            this.icon = icon;
            this.radius = radius;
            this.glow = glow;
            if (glow) p.setShader(new android.graphics.RadialGradient(0, 0, radius, new int[]{clear(colour, .80f), clear(colour, .55f), clear(colour, .16f), clear(colour, 0)}, new float[]{0, .45f, .78f, 1}, Shader.TileMode.CLAMP));
            else p.setColor(clear(colour, .22f));
        }

        @Override public void draw(Canvas c) {
            if (on <= 0) return;
            int a = p.getAlpha();
            c.save();
            c.translate((icon.getLeft() + icon.getRight()) / 2f, (icon.getTop() + icon.getBottom()) / 2f);
            if (glow) p.setAlpha(Math.round(255 * on));
            else p.setAlpha(Math.round(a * Math.min(1, on * 1.6f)));
            c.drawCircle(0, 0, glow || !down ? radius : radius * (.45f + .55f * on), p);
            c.restore();
            p.setAlpha(a);
        }

        @Override public boolean isStateful() { return true; }

        @Override protected boolean onStateChange(int[] state) {
            boolean now = false;
            for (int s : state) now |= s == android.R.attr.state_pressed;
            if (now == down) return false;
            down = now;
            if (run != null) run.cancel();
            run = android.animation.ValueAnimator.ofFloat(on, now ? 1 : 0);
            run.setDuration(now ? glow ? 90 : 160 : 380);
            run.setInterpolator(new DecelerateInterpolator());
            run.addUpdateListener(this);
            run.start();
            return true;
        }

        @Override public void onAnimationUpdate(android.animation.ValueAnimator a) {
            on = (Float) a.getAnimatedValue();
            invalidateSelf();
            icon.invalidate();
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static AnimatorSet size(View v, float to, int ms, TimeInterpolator how) {
        AnimatorSet s = new AnimatorSet();
        s.playTogether(ObjectAnimator.ofFloat(v, "scaleX", to), ObjectAnimator.ofFloat(v, "scaleY", to));
        s.setDuration(ms);
        s.setInterpolator(how);
        return s;
    }

    /** A small tick, if chosen. The phone's own vibration setting still decides. */
    public void tick(View v) { if (buzz) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY); }
}
