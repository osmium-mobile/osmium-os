package os.osmium.themes;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import os.osmium.ui.Look;
import os.osmium.ui.Skin;

/** The chosen theme and the ones you made. */
final class Store {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("themes", Context.MODE_PRIVATE); }

    static String write(Skin s) {
        try {
            return new JSONObject().put("name", s.name).put("bg", s.bg).put("card", s.card).put("fg", s.fg).put("mute", s.mute).put("dim", s.dim)
                .put("accent", s.accent).put("second", s.second).put("light", s.light).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static Skin read(String t) {
        if (t == null) return null;
        try {
            JSONObject o = new JSONObject(t);
            return new Skin(o.getString("name"), o.getInt("bg"), o.getInt("card"), o.getInt("fg"), o.getInt("mute"), o.getInt("dim"), o.getInt("accent"), o.getInt("second"), o.getBoolean("light"));
        } catch (JSONException e) {
            return null;
        }
    }

    static Skin chosen(Context c) { return read(prefs(c).getString("chosen", null)); }

    static Look look(Context c) { return new Look(prefs(c).getInt("surface", 0), prefs(c).getInt("touch", 0), prefs(c).getBoolean("buzz", false)); }

    static void look(Context c, Look l) { prefs(c).edit().putInt("surface", l.surface).putInt("touch", l.touch).putBoolean("buzz", l.buzz).apply(); }

    static List<Skin> mine(Context c) {
        List<Skin> r = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("mine", "[]"));
            for (int i = 0; i < a.length(); i++) {
                Skin s = read(a.getString(i));
                if (s != null) r.add(s);
            }
        } catch (JSONException e) { /* start again */ }
        return r;
    }

    static void mine(Context c, List<Skin> l) {
        JSONArray a = new JSONArray();
        for (Skin s : l) a.put(write(s));
        prefs(c).edit().putString("mine", a.toString()).apply();
    }

    /** Builds a whole theme from two colours. Text is moved towards white or black until it can be read. */
    static Skin make(String name, boolean light, float hue, float tint, float accentHue, float strength) {
        int bg = Color.HSVToColor(light ? new float[]{hue, tint * .16f, .96f} : new float[]{hue, tint * .75f, .03f + .10f * tint});
        int card = Color.HSVToColor(light ? new float[]{hue, tint * .04f, 1f} : new float[]{hue, tint * .65f, .10f + .11f * tint});
        int fg = readable(Color.HSVToColor(light ? new float[]{hue, .5f * tint, .12f} : new float[]{hue, .06f * tint, .97f}), bg, card, 10, light);
        int mute = readable(Color.HSVToColor(light ? new float[]{hue, .35f * tint, .40f} : new float[]{hue, .22f * tint, .70f}), bg, card, 5, light);
        int dim = Color.HSVToColor(light ? new float[]{hue, tint * .22f, .82f} : new float[]{hue, tint * .55f, .30f});
        int accent = readable(Color.HSVToColor(new float[]{accentHue, strength, light ? .60f : 1f}), bg, card, 4.6, light);
        int second = readable(Color.HSVToColor(new float[]{(accentHue + 150) % 360, strength * .8f, light ? .50f : 1f}), bg, card, 4.6, light);
        return new Skin(name, bg, card, fg, mute, dim, accent, second, light);
    }

    static int readable(int c, int a, int b, double need, boolean light) {
        for (int i = 0; i < 40 && Math.min(Skin.contrast(c, a), Skin.contrast(c, b)) < need; i++) {
            int to = light ? 0 : 255;
            c = rgb(Color.red(c) + (to - Color.red(c)) * 8 / 100 + (light ? 0 : 1), Color.green(c) + (to - Color.green(c)) * 8 / 100 + (light ? 0 : 1),
                Color.blue(c) + (to - Color.blue(c)) * 8 / 100 + (light ? 0 : 1));
        }
        return c;
    }

    private static int rgb(int r, int g, int b) { return Color.rgb(Math.min(255, r), Math.min(255, g), Math.min(255, b)); }
}
