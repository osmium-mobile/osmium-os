package os.osmium.themes;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import os.osmium.ui.Look;
import os.osmium.ui.Skin;

/** Pick a theme, see it on a small phone, put it on the real one. Or make your own. */
public class MainActivity extends Activity {
    static final int LIST = 0, ONE = 1, MAKE = 2;

    int screen;
    Skin shown;          // the theme being looked at
    int pattern;
    Look look;           // what things are made of and how they answer a touch
    private Skin skin;   // the colours this app itself wears: always the theme being looked at, so nothing is a surprise
    private Typeface plain, bold, dots;
    private float dp;
    private FrameLayout root;
    private int top, bottom, listAt;
    private boolean light;
    private float hue = 265, tint = .8f, accentHue = 328, strength = .8f;
    private Preview big;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        plain = Typeface.createFromAsset(getAssets(), "geist-regular.ttf");
        bold = Typeface.createFromAsset(getAssets(), "geist-semibold.ttf");
        dots = Typeface.createFromAsset(getAssets(), "doto.ttf");
        look = Store.look(this);
        root = new FrameLayout(this);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                if (top != i.getSystemWindowInsetTop() || bottom != i.getSystemWindowInsetBottom()) {
                    top = i.getSystemWindowInsetTop();
                    bottom = i.getSystemWindowInsetBottom();
                    draw();
                }
                return i;
            }
        });
        setContentView(root);
        draw();
    }

    @Override public void onBackPressed() {
        if (screen == LIST) super.onBackPressed();
        else go(LIST, null);
    }

    void go(int to, Skin s) {
        if (screen == LIST && root.getChildCount() > 0) listAt = root.getChildAt(0).getScrollY();
        screen = to;
        shown = s;
        pattern = to == ONE ? Phone.ours(this) : 0; // our wallpaper takes the new colours too, unless you say otherwise
        look = Store.look(this);
        draw();
    }

    Skin current() { return Skin.shared(this); }

    private void draw() {
        skin = screen == LIST ? current() : shown;
        dress();
        root.removeAllViews();
        final View page = screen == LIST ? list() : screen == ONE ? one() : make();
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        if (screen == LIST) page.post(new Runnable() { @Override public void run() { page.scrollTo(0, listAt); } });
    }

    private void dress() {
        int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (skin.light) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10; // 0x10: light navigation bar
        getWindow().getDecorView().setSystemUiVisibility(f);
        getWindow().setBackgroundDrawable(new ColorDrawable(skin.bg));
        Skin.plainBars(getWindow());
        root.setBackgroundColor(skin.bg);
    }

    // ---------------------------------------------------------------- pieces

    private int px(float d) { return Math.round(d * dp); }

    private TextView label(String s, Typeface f, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTypeface(f);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    private static GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    private interface Tap { void tap(); }

    private <T extends View> T onTap(T v, final Tap t) {
        v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { look.tick(x); t.tap(); } });
        return v;
    }

    private TextView button(String s, boolean strong, Tap t) {
        int back = strong ? skin.accent : skin.card, ink = strong ? Skin.on(skin.accent) : skin.fg;
        TextView b = label(s, bold, 16, ink);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(px(52));
        b.setPadding(px(20), 0, px(20), 0);
        look.feel(b, round(back, px(26)), ink, strong ? skin.second : skin.accent, px(26), dp);
        return onTap(b, t);
    }

    private LinearLayout column(ViewGroup in) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(px(20), top + px(16), px(20), bottom + px(20));
        in.addView(l, new FrameLayout.LayoutParams(-1, -2));
        return l;
    }

    private ScrollView scroller() {
        ScrollView v = new ScrollView(this);
        v.setVerticalScrollBarEnabled(false);
        return v;
    }

    private static LinearLayout.LayoutParams at(int w, int h, int above) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = above;
        return p;
    }

    // ---------------------------------------------------------------- all themes

    private View list() {
        ScrollView v = scroller();
        LinearLayout c = column(v);
        c.addView(label("Themes", dots, 44, skin.fg));
        c.addView(label(Phone.canTheme(this) ? "Changes the whole phone" : "Changes Osmium apps and the wallpaper. On Osmium OS it changes the whole phone.", plain, 15, skin.mute), at(-1, -2, px(8)));
        c.addView(button("Make your own", true, new Tap() { @Override public void tap() { go(MAKE, make("Mine")); } }), at(-1, -2, px(20)));
        List<Skin> mine = Store.mine(this);
        if (!mine.isEmpty()) group(c, "Yours", mine);
        List<Skin> colour = new ArrayList<>(), mono = new ArrayList<>();
        for (Skin s : Skin.ALL) (s.accent == s.fg ? mono : colour).add(s);
        group(c, "Colour", colour);
        group(c, "One colour", mono);
        if (Store.chosen(this) != null) c.addView(button("Undo all themes", false, new Tap() {
            @Override public void tap() {
                Phone.undo(MainActivity.this);
                draw();
                new Thread(new Runnable() { @Override public void run() { Phone.repaint(getApplicationContext()); } }).start();
            }
        }), at(-1, -2, px(28)));
        return v;
    }

    private void group(LinearLayout c, String name, List<Skin> all) {
        c.addView(label(name, bold, 17, skin.fg), at(-1, -2, px(28)));
        int across = Math.max(2, Math.round(getResources().getDisplayMetrics().widthPixels / dp / 190));
        LinearLayout line = null;
        for (int i = 0; i < all.size(); i++) {
            if (i % across == 0) {
                line = new LinearLayout(this);
                c.addView(line, at(-1, -2, px(12)));
            }
            final Skin s = all.get(i);
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            Preview p = new Preview(this, dots, bold, px(20));
            p.look(look).set(s, s.accent == s.fg ? 1 : 2);
            FrameLayout frame = new FrameLayout(this);
            boolean on = s.same(current());
            GradientDrawable edge = round(0, px(24));
            edge.setStroke(px(on ? 3 : 1), on ? skin.fg : skin.dim);
            frame.setBackground(edge);
            frame.setPadding(px(4), px(4), px(4), px(4));
            frame.addView(p, new FrameLayout.LayoutParams(-1, px(210)));
            tile.addView(frame);
            tile.addView(label(on ? s.name + ", in use" : s.name, bold, 15, skin.fg), at(-1, -2, px(8)));
            tile.setContentDescription(s.name + (on ? ", in use" : ""));
            onTap(tile, new Tap() { @Override public void tap() { go(ONE, s); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i % across != 0) lp.leftMargin = px(12);
            line.addView(tile, lp);
        }
        for (int i = all.size(); i % across != 0; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
            lp.leftMargin = px(12);
            line.addView(new View(this), lp);
        }
    }

    // ---------------------------------------------------------------- one theme

    private void preview(LinearLayout c, int tall) {
        big = new Preview(this, dots, bold, px(28));
        big.look(look).set(shown, pattern);
        LinearLayout.LayoutParams p = at(px(tall * .56f), px(tall), px(20));
        p.gravity = Gravity.CENTER_HORIZONTAL;
        FrameLayout frame = new FrameLayout(this);
        GradientDrawable edge = round(0, px(32));
        edge.setStroke(px(1.5f), skin.dim);
        frame.setBackground(edge);
        frame.setPadding(px(4), px(4), px(4), px(4));
        frame.addView(big, new FrameLayout.LayoutParams(-1, -1));
        c.addView(frame, p);
    }

    private View one() {
        ScrollView v = scroller();
        LinearLayout c = column(v);
        c.addView(label(shown.name, dots, 44, skin.fg));
        preview(c, 380);
        choose(c, "Wallpaper", Patterns.NAMES, pattern, new Pick() { @Override public void pick(int i) { pattern = i; big.set(shown, i); } });
        choose(c, "Icons and cards", Look.SURFACES, look.surface, new Pick() { @Override public void pick(int i) { look(new Look(i, look.touch, look.buzz)); } });
        choose(c, "Touch", Look.TOUCHES, look.touch, new Pick() { @Override public void pick(int i) { look(new Look(look.surface, i, look.buzz)); } });
        choose(c, "Vibrate on tap", new String[]{"Off", "On"}, look.buzz ? 1 : 0, new Pick() { @Override public void pick(int i) { look(new Look(look.surface, look.touch, i == 1)); } });
        c.addView(button("Apply", true, new Tap() { @Override public void tap() { apply(); } }), at(-1, -2, px(20)));
        status = label("", plain, 14, skin.mute);
        status.setGravity(Gravity.CENTER);
        c.addView(status, at(-1, -2, px(12)));
        boolean own = false;
        for (Skin s : Store.mine(this)) own |= s.same(shown) && s.name.equals(shown.name);
        if (own) c.addView(button("Delete this theme", false, new Tap() {
            @Override public void tap() {
                List<Skin> l = Store.mine(MainActivity.this);
                for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).same(shown) && l.get(i).name.equals(shown.name)) l.remove(i);
                Store.mine(MainActivity.this, l);
                go(LIST, null);
            }
        }), at(-1, -2, px(16)));
        return v;
    }

    private interface Pick { void pick(int i); }

    private void look(Look l) {
        look = l;
        big.look(l);
    }

    private void choose(LinearLayout c, String title, String[] names, int on, Pick to) {
        c.addView(label(title, bold, 15, skin.fg), at(-1, -2, px(20)));
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        LinearLayout in = new LinearLayout(this);
        in.setPadding(0, px(6), 0, px(6)); // room for a touch that grows
        in.setClipToPadding(false);
        hs.addView(in);
        c.addView(hs, at(-1, -2, px(4)));
        chips(in, names, on, to);
    }

    private void chips(final LinearLayout in, final String[] names, int on, final Pick to) {
        in.removeAllViews();
        for (int i = 0; i < names.length; i++) {
            final int pick = i;
            TextView t = button(names[i], i == on, new Tap() {
                @Override public void tap() { to.pick(pick); chips(in, names, pick, to); }
            });
            t.setMinHeight(px(48));
            t.setSelected(i == on);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = px(8);
            in.addView(t, p);
        }
    }

    void apply() {
        Skin before = Store.chosen(this);
        Store.prefs(this).edit().putString("chosen", Store.write(shown)).apply();
        Store.look(this, look);
        if (pattern == 0 && !shown.same(before)) Store.prefs(this).edit().remove("paper").apply(); // the old drawing does not go with new colours
        getContentResolver().notifyChange(Current.URI, null);
        final boolean all = Phone.apply(this, shown);
        final Skin s = shown;
        final int p = pattern;
        done(all, p == 0 ? 0 : 1);
        if (p > 0) new Thread(new Runnable() {
            @Override public void run() {
                final boolean ok = Phone.wallpaper(getApplicationContext(), s, p);
                runOnUiThread(new Runnable() { @Override public void run() { done(all, ok ? 2 : 3); } });
            }
        }).start();
    }

    private void done(boolean all, int paper) {
        String t = all ? "Applied to the whole phone." : "Applied to Osmium apps. System colours need Osmium OS.";
        status.setText(paper == 1 ? t + " Setting the wallpaper…" : paper == 2 ? t + " Wallpaper set." : paper == 3 ? t + " The wallpaper could not be set." : t);
    }

    // ---------------------------------------------------------------- make your own

    private Skin make(String name) { return Store.make(name, light, hue, tint, accentHue, strength); }

    private interface Slid { void to(float v); }

    private View make() {
        ScrollView v = scroller();
        LinearLayout c = column(v);
        c.addView(label("Your own", dots, 44, skin.fg));
        preview(c, 300);
        LinearLayout base = new LinearLayout(this);
        for (int i = 0; i < 2; i++) {
            final boolean l = i == 1;
            TextView t = button(l ? "Light" : "Dark", l == light, new Tap() { @Override public void tap() { light = l; shown = make("Mine"); draw(); } });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (l) p.leftMargin = px(8);
            base.addView(t, p);
        }
        c.addView(base, at(-1, -2, px(20)));
        slider(c, "Main colour", accentHue / 360, true, new Slid() { @Override public void to(float x) { accentHue = x * 360; } });
        slider(c, "How strong", strength, false, new Slid() { @Override public void to(float x) { strength = x; } });
        slider(c, "Background colour", hue / 360, true, new Slid() { @Override public void to(float x) { hue = x * 360; } });
        slider(c, "How much colour in the background", tint, false, new Slid() { @Override public void to(float x) { tint = x; } });
        c.addView(button("Save", true, new Tap() { @Override public void tap() { save(); } }), at(-1, -2, px(24)));
        return v;
    }

    void save() {
        List<Skin> l = Store.mine(this);
        int n = 1;
        for (Skin s : l) if (s.name.startsWith("Mine ")) try { n = Math.max(n, Integer.parseInt(s.name.substring(5)) + 1); } catch (NumberFormatException e) { /* another name */ }
        Skin s = make("Mine " + n);
        l.add(0, s);
        Store.mine(this, l);
        go(ONE, s);
    }

    private void slider(LinearLayout c, String name, float v, final boolean rainbow, final Slid to) {
        c.addView(label(name, bold, 15, skin.fg), at(-1, -2, px(20)));
        SeekBar b = new SeekBar(this);
        b.setMax(1000);
        b.setProgress(Math.round(v * 1000));
        b.setContentDescription(name);
        GradientDrawable track;
        if (rainbow) {
            int[] all = new int[13];
            for (int i = 0; i < 13; i++) all[i] = Color.HSVToColor(new float[]{i * 30 % 360, .75f, .95f});
            track = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, all);
        } else track = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{skin.dim, skin.accent});
        track.setCornerRadius(px(6));
        track.setSize(-1, px(12));
        b.setProgressDrawable(new android.graphics.drawable.InsetDrawable(track, 0, px(18), 0, px(18)));
        GradientDrawable thumb = round(skin.fg, px(14));
        thumb.setSize(px(28), px(28));
        thumb.setStroke(px(3), skin.bg);
        b.setThumb(thumb);
        b.setSplitTrack(false);
        b.setPadding(px(14), 0, px(14), 0);
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean hand) {
                if (!hand) return;
                to.to(p / 1000f);
                shown = make("Mine");
                big.set(shown, pattern);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { // now the page itself changes colour too
                final int y = root.getChildAt(0).getScrollY();
                draw();
                root.getChildAt(0).post(new Runnable() { @Override public void run() { root.getChildAt(0).scrollTo(0, y); } });
            }
        });
        c.addView(b, at(-1, px(48), 0));
    }
}
