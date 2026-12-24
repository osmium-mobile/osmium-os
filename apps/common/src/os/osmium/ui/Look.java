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
        try (Cursor q = c.getContentResolver().query(Skin.THEMES, null, null, null, null)) {
            if (q == null || !q.moveToFirst() || q.getColumnIndex("paper") < 0) return false;
            int drawn = q.getInt(q.getColumnIndex("paper"));
            Object now = android.app.WallpaperManager.class.getMethod("getWallpaperId", int.class).invoke(android.app.WallpaperManager.getInstance(c), 1);
            return drawn > 0 && now.equals(drawn);
        } catch (Exception notThere) {
            return false;
        }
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
    public Drawable panel(final Skin s, final float round, int ink, final float px) {
        if (surface == SOLID) {
            GradientDrawable d = new GradientDrawable();
            d.setColor(s.card);
            d.setCornerRadius(round);
            return d;
        }
        final float fill = fill(s, surface, ink, 4.5);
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

    /** Gives a view its touch effect. Everything here only runs while a finger is down or just after. */
    public void feel(View v, Drawable back, int ink, int glow, float round, float px) {
        boolean icon = back == null;
        if (touch == RIPPLE) {
            RippleDrawable d = new RippleDrawable(ColorStateList.valueOf(clear(ink, .25f)), back, null);
            if (icon) d.setRadius(Math.round(44 * px));
            v.setBackground(d);
        } else if (touch == GLOW) {
            GradientDrawable light = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{clear(glow, icon ? .85f : .60f), clear(glow, icon ? 0 : .25f)});
            if (icon) {
                light.setGradientType(GradientDrawable.RADIAL_GRADIENT);
                light.setGradientRadius(42 * px);
            } else light.setCornerRadius(round);
            StateListDrawable when = new StateListDrawable();
            when.setEnterFadeDuration(60);
            when.setExitFadeDuration(420);
            when.addState(new int[]{android.R.attr.state_pressed}, light);
            when.addState(new int[0], new ColorDrawable(0));
            v.setBackground(icon ? when : new LayerDrawable(new Drawable[]{back, when}));
        } else v.setBackground(back);

        if (touch != BOUNCE && touch != GLOW) {
            v.setStateListAnimator(null);
            return;
        }
        StateListAnimator a = new StateListAnimator();
        a.addState(new int[]{android.R.attr.state_pressed}, size(v, touch == GLOW ? 1.04f : icon ? .84f : .94f, 90, new DecelerateInterpolator()));
        a.addState(new int[0], size(v, 1, touch == GLOW ? 200 : 380, touch == GLOW ? new DecelerateInterpolator() : new OvershootInterpolator(3.2f)));
        v.setStateListAnimator(a);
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
