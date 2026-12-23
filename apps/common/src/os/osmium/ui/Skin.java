package os.osmium.ui;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

/** A colour theme. Add a line to ALL to add a new theme. */
public final class Skin {
    public final String name;
    public final int bg, card, fg, mute, dim;
    public final boolean light;

    private Skin(String name, int bg, int card, int fg, int mute, int dim, boolean light) {
        this.name = name;
        this.bg = bg;
        this.card = card;
        this.fg = fg;
        this.mute = mute;
        this.dim = dim;
        this.light = light;
    }

    public static final Skin[] ALL = {
        new Skin("Ink",       0xFF000000, 0xFF171717, 0xFFF5F5F5, 0xFFA3A3A3, 0xFF3D3D3D, false),
        new Skin("Paper",     0xFFE8E8E6, 0xFFFFFFFF, 0xFF111111, 0xFF575757, 0xFFC4C4C1, true),
        new Skin("Graphite",  0xFF2A2C2E, 0xFF393C3F, 0xFFF1F2F3, 0xFFBDC1C5, 0xFF5B6064, false),
        new Skin("Blueprint", 0xFF0B1B3A, 0xFF14294F, 0xFFE6EEFF, 0xFFA3B6DC, 0xFF36507F, false),
        new Skin("Phosphor",  0xFF07120B, 0xFF102216, 0xFFB8F5C8, 0xFF7DB58D, 0xFF28492F, false),
        new Skin("Amber",     0xFF140D02, 0xFF261B08, 0xFFFFC66B, 0xFFC7964A, 0xFF4D3916, false),
    };

    /** With three buttons Android paints a pale strip behind them; ours should be the page's own colour. */
    public static void plainBars(android.view.Window w) {
        try {
            android.view.Window.class.getMethod("setNavigationBarContrastEnforced", boolean.class).invoke(w, false);
            android.view.Window.class.getMethod("setStatusBarContrastEnforced", boolean.class).invoke(w, false);
        } catch (Exception olderPhone) { /* keeps the strip */ }
    }

    public static Skin at(int i) { return ALL[Math.max(0, Math.min(ALL.length - 1, i))]; }

    /** The theme chosen in Osmium Home, so every Osmium app matches. Ink when Home is not installed. */
    public static Skin shared(Context c) {
        try (Cursor q = c.getContentResolver().query(Uri.parse("content://os.osmium.home.theme"), null, null, null, null)) {
            if (q != null && q.moveToFirst()) return at(q.getInt(0));
        } catch (RuntimeException ignored) {
        }
        return ALL[0];
    }
}
