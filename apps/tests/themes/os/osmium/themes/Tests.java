package os.osmium.themes;

import android.content.SharedPreferences;

import java.util.List;
import java.util.Random;

import os.osmium.ui.Look;
import os.osmium.ui.Skin;

/** Never touches the wallpaper, and puts the chosen theme back at the end. */
public class Tests extends os.osmium.test.Base {
    private MainActivity a() { return (MainActivity) app; }

    private static double worst(Skin s) {
        double w = 21;
        for (int ink : new int[]{s.fg, s.mute, s.accent, s.second}) w = Math.min(w, Math.min(Skin.contrast(ink, s.bg), Skin.contrast(ink, s.card)));
        return Math.min(w, Skin.contrast(Skin.on(s.accent), s.accent));
    }

    private static Skin named(String n) {
        for (Skin s : Skin.ALL) if (s.name.equals(n)) return s;
        return null;
    }

    @Override protected void tests() throws Exception {
        check("every theme can be read", new Check() { @Override public boolean ok() { for (Skin s : Skin.ALL) if (worst(s) < 4.5) return false; return true; } });
        check("any theme you make can be read", new Check() { @Override public boolean ok() {
            Random r = new Random(7);
            for (int i = 0; i < 400; i++) if (worst(Store.make("x", i % 2 == 0, r.nextFloat() * 360, r.nextFloat(), r.nextFloat() * 360, r.nextFloat())) < 4.5) return false;
            return true;
        } });
        check("text on glass can be read in every theme", new Check() { @Override public boolean ok() {
            for (Skin s : Skin.ALL) for (int k = 1; k < 3; k++) for (int ink : new int[]{s.fg}) {
                float f = Look.fill(s, k, ink, 4.5);
                for (int behind : new int[]{s.accent, s.second, s.bg}) {
                    int seen = Look.mix(behind, k == 1 ? s.card : s.bg, f);
                    if (k == 1) seen = Look.mix(seen, 0xFFFFFFFF, s.light ? .2f : .10f);
                    if (Skin.contrast(ink, seen) < 4.49) throw new IllegalStateException(s.name + " " + Look.SURFACES[k] + " " + Skin.contrast(ink, seen) + " at " + f);
                }
            }
            return true;
        } });
        final Skin cyber = named("Cyberpunk");
        check("saving and reading keeps every colour", new Check() { @Override public boolean ok() { return cyber.same(Store.read(Store.write(cyber))); } });
        check("Android gets the right colours and keeps its other settings", new Check() { @Override public boolean ok() throws Exception {
            org.json.JSONObject o = new org.json.JSONObject(Phone.system("{\"android.theme.customization.font\":\"x\"}", cyber, 5));
            org.json.JSONObject ink = new org.json.JSONObject(Phone.system(null, Skin.ALL[0], 5));
            return o.getString("android.theme.customization.system_palette").equals("FF3DA5") && o.getString("android.theme.customization.theme_style").equals("VIBRANT")
                && o.getString("android.theme.customization.font").equals("x") && ink.getString("android.theme.customization.theme_style").equals("MONOCHROMATIC"); } });
        check("wallpapers are drawn", new Check() { @Override public boolean ok() {
            for (int p = 1; p < Patterns.NAMES.length; p++) {
                android.graphics.Bitmap b = Phone.wallpaper(cyber, p, 90, 200);
                java.util.Set<Integer> seen = new java.util.HashSet<>();
                for (int y = 0; y < 200; y += 3) for (int x = 0; x < 90; x += 3) seen.add(b.getPixel(x, y));
                if (p == 1 ? seen.size() != 1 : seen.size() < 4) return false;
            }
            return true;
        } });

        final SharedPreferences prefs = Store.prefs(getTargetContext());
        final String chosen = prefs.getString("chosen", null), mine = prefs.getString("mine", null);
        final Look was = Store.look(getTargetContext());
        final int drawn = prefs.getInt("drawn", 0), pattern = prefs.getInt("pattern", 0);
        prefs.edit().putInt("drawn", Phone.paperNow(getTargetContext(), 1) + 1).putInt("pattern", 3).commit();
        check("a wallpaper that is not ours is left alone", new Check() { @Override public boolean ok() { return !Phone.repaint(getTargetContext()); } });
        prefs.edit().putInt("drawn", drawn).putInt("pattern", pattern).commit();
        try {
            open(MainActivity.class);
            check("the list shows", new Check() { @Override public boolean ok() { return text("Themes") != null && text("Cyberpunk") != null && text("Make your own") != null; } });
            shot("list");
            ui(new Act() { @Override public void run() { ((android.view.View) text("Cyberpunk").getParent()).performClick(); } });
            check("a theme opens", new Check() { @Override public boolean ok() { return a().screen == MainActivity.ONE && text("Apply") != null; } });
            ui(new Act() { @Override public void run() { text("Horizon").performClick(); } });
            shot("cyberpunk");
            ui(new Act() { @Override public void run() { text("Glass").performClick(); text("Bounce").performClick(); } });
            shot("glass");
            ui(new Act() { @Override public void run() { text("Keep mine").performClick(); text("Apply").performClick(); } });
            check("other Osmium apps get it", new Check() { @Override public boolean ok() { return cyber.same(Skin.shared(getTargetContext())); } });
            check("they get the glass and the touch too", new Check() { @Override public boolean ok() { return Look.chosen(getTargetContext()).same(new Look(Look.GLASS, Look.BOUNCE, was.buzz)); } });
            note(Phone.canTheme(getTargetContext()) ? "system colours allowed" : "system colours not allowed here, as expected on a normal phone");
            ui(new Act() { @Override public void run() { a().onBackPressed(); } });
            check("the list marks it", new Check() { @Override public boolean ok() { return text("Cyberpunk, in use") != null && text("Undo all themes") != null; } });
            final int before = Store.mine(getTargetContext()).size();
            ui(new Act() { @Override public void run() { text("Make your own").performClick(); } });
            shot("make");
            ui(new Act() { @Override public void run() { a().save(); } });
            check("your own is saved", new Check() { @Override public boolean ok() { return Store.mine(getTargetContext()).size() == before + 1 && text("Delete this theme") != null; } });
            ui(new Act() { @Override public void run() { text("Delete this theme").performClick(); } });
            check("and can be deleted", new Check() { @Override public boolean ok() { return Store.mine(getTargetContext()).size() == before && a().screen == MainActivity.LIST; } });
            Skin sakura = named("Sakura");
            ui(new Act() { @Override public void run() { a().go(MainActivity.ONE, named("Sakura")); } });
            shot("sakura");
        } finally {
            SharedPreferences.Editor e = prefs.edit();
            if (chosen == null) e.remove("chosen"); else e.putString("chosen", chosen);
            if (mine == null) e.remove("mine"); else e.putString("mine", mine);
            e.commit();
            Store.look(getTargetContext(), was);
        }
        ui(new Act() { @Override public void run() { a().finish(); } });
    }
}
