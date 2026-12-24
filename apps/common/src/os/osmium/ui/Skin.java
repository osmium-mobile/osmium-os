package os.osmium.ui;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

/** A colour theme. Add a line to ALL to add a new theme. */
public final class Skin {
    /** The columns one Osmium app uses to hand its theme to another. */
    public static final String[] COLUMNS = {"name", "bg", "card", "fg", "mute", "dim", "accent", "second", "light", "surface", "touch", "buzz", "paper"};
    static final Uri THEMES = Uri.parse("content://os.osmium.themes.current");
    private static final Uri HOME = Uri.parse("content://os.osmium.home.theme");

    public final String name;
    public final int bg, card, fg, mute, dim, accent, second;
    public final boolean light;

    public Skin(String name, int bg, int card, int fg, int mute, int dim, int accent, int second, boolean light) {
        this.name = name;
        this.bg = bg;
        this.card = card;
        this.fg = fg;
        this.mute = mute;
        this.dim = dim;
        this.accent = accent;
        this.second = second;
        this.light = light;
    }

    private static Skin mono(String name, int bg, int card, int fg, int mute, int dim, boolean light) {
        return new Skin(name, bg, card, fg, mute, dim, fg, mute, light);
    }

    /** The order is saved on phones: new themes go at the end. */
    public static final Skin[] ALL = {
        mono("Ink",       0xFF000000, 0xFF171717, 0xFFF5F5F5, 0xFFA3A3A3, 0xFF3D3D3D, false),
        mono("Paper",     0xFFE8E8E6, 0xFFFFFFFF, 0xFF111111, 0xFF575757, 0xFFC4C4C1, true),
        mono("Graphite",  0xFF2A2C2E, 0xFF393C3F, 0xFFF1F2F3, 0xFFBDC1C5, 0xFF5B6064, false),
        mono("Blueprint", 0xFF0B1B3A, 0xFF14294F, 0xFFE6EEFF, 0xFFA3B6DC, 0xFF36507F, false),
        mono("Phosphor",  0xFF07120B, 0xFF102216, 0xFFB8F5C8, 0xFF7DB58D, 0xFF28492F, false),
        mono("Amber",     0xFF140D02, 0xFF261B08, 0xFFFFC66B, 0xFFC7964A, 0xFF4D3916, false),
        new Skin("Cyberpunk", 0xFF0A0714, 0xFF1B1130, 0xFFF4F0FF, 0xFFB3A6D6, 0xFF43326B, 0xFFFF3DA5, 0xFF19E3FF, false),
        new Skin("Synthwave", 0xFF1D0B26, 0xFF321541, 0xFFFFEFE3, 0xFFD3A9C4, 0xFF5C2F70, 0xFFFF8A4C, 0xFFFFD15C, false),
        new Skin("Acid",      0xFF0C0D0A, 0xFF1C1E17, 0xFFF3F6E8, 0xFFA9AE98, 0xFF42463A, 0xFFC8FF2E, 0xFF7DF9C0, false),
        new Skin("Crimson",   0xFF120507, 0xFF260D11, 0xFFFFECEC, 0xFFD09CA0, 0xFF572229, 0xFFFF5A63, 0xFFFFB38A, false),
        new Skin("Ocean",     0xFF031A20, 0xFF0A2C35, 0xFFE4FAFB, 0xFF93BCC2, 0xFF1F505B, 0xFF3FE0D0, 0xFF7CB8FF, false),
        new Skin("Forest",    0xFF0D1A13, 0xFF182B20, 0xFFEDF7EE, 0xFFA1BDA8, 0xFF34523F, 0xFF93DC8B, 0xFFE8D27A, false),
        new Skin("Arctic",    0xFF1B2330, 0xFF283344, 0xFFEFF5FC, 0xFFAEBDD0, 0xFF46566D, 0xFF8FD3FF, 0xFFC9B8FF, false),
        new Skin("Sakura",    0xFFFDF0F3, 0xFFFFFFFF, 0xFF2D1219, 0xFF7A505C, 0xFFEBC9D1, 0xFFB3164F, 0xFF7A4BB0, true),
        new Skin("Sand",      0xFFF3E9DA, 0xFFFFFBF4, 0xFF2A1D0D, 0xFF6B573D, 0xFFD9C7AB, 0xFF8F4A0B, 0xFF3F6B4A, true),
        new Skin("Lavender",  0xFFF1EDFB, 0xFFFFFFFF, 0xFF1C1430, 0xFF5D5279, 0xFFD2C8EC, 0xFF5B32B8, 0xFF0E6C7C, true),
    };

    /** With three buttons Android paints a pale strip behind them; ours should be the page's own colour. */
    public static void plainBars(android.view.Window w) {
        try {
            android.view.Window.class.getMethod("setNavigationBarContrastEnforced", boolean.class).invoke(w, false);
            android.view.Window.class.getMethod("setStatusBarContrastEnforced", boolean.class).invoke(w, false);
        } catch (Exception olderPhone) { /* keeps the strip */ }
    }

    public static Skin at(int i) { return ALL[Math.max(0, Math.min(ALL.length - 1, i))]; }

    public boolean same(Skin o) {
        return o != null && bg == o.bg && card == o.card && fg == o.fg && mute == o.mute && dim == o.dim && accent == o.accent && second == o.second && light == o.light;
    }

    /** Black or white, whichever reads better on this colour. */
    public static int on(int color) { return contrast(color, 0xFF000000) >= contrast(color, 0xFFFFFFFF) ? 0xFF000000 : 0xFFFFFFFF; }

    /** How well two colours can be told apart, from 1 to 21. Text needs 4.5. */
    public static double contrast(int a, int b) {
        double x = bright(a), y = bright(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    private static double bright(int c) { return .2126 * part(c >> 16 & 255) + .7152 * part(c >> 8 & 255) + .0722 * part(c & 255); }

    private static double part(int v) {
        double s = v / 255.0;
        return s <= .04045 ? s / 12.92 : Math.pow((s + .055) / 1.055, 2.4);
    }

    /** The theme chosen in Osmium Themes, or null when that app is missing or nothing was chosen there. */
    public static Skin chosen(Context c) {
        try (Cursor q = c.getContentResolver().query(THEMES, null, null, null, null)) {
            if (q != null && q.moveToFirst())
                return new Skin(q.getString(0), q.getInt(1), q.getInt(2), q.getInt(3), q.getInt(4), q.getInt(5), q.getInt(6), q.getInt(7), q.getInt(8) == 1);
        } catch (RuntimeException notThere) { /* fall through */ }
        return null;
    }

    /** The theme every Osmium app should use: from Osmium Themes, else from Osmium Home, else Ink. */
    public static Skin shared(Context c) {
        Skin s = chosen(c);
        if (s != null) return s;
        try (Cursor q = c.getContentResolver().query(HOME, null, null, null, null)) {
            if (q != null && q.moveToFirst()) return at(q.getInt(0));
        } catch (RuntimeException notThere) { /* fall through */ }
        return ALL[0];
    }
}
