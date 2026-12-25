package os.osmium.themes;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;

import os.osmium.ui.Skin;

/** Lets other apps read the chosen colours. It holds nothing but colours and style, and only Osmium Home can ask for a repaint. */
public final class Current extends ContentProvider {
    static final Uri URI = Uri.parse("content://os.osmium.themes.current");

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        MatrixCursor c = new MatrixCursor(Skin.COLUMNS, 1);
        Skin k = Store.chosen(getContext());
        os.osmium.ui.Look l = Store.look(getContext());
        if (k != null) c.addRow(new Object[]{k.name, k.bg, k.card, k.fg, k.mute, k.dim, k.accent, k.second, k.light ? 1 : 0, l.surface, l.touch, l.buzz ? 1 : 0, Store.prefs(getContext()).getInt("paper", 0)});
        return c;
    }

    /** Answers with the wallpaper that goes with the colours now, also when no theme is chosen here. "repaint" first redraws ours. */
    @Override public Bundle call(String what, String arg, Bundle more) {
        if (what.equals("repaint") && "os.osmium.home".equals(getCallingPackage())) {
            Store.prefs(getContext()).edit().remove("paper").apply();
            long me = android.os.Binder.clearCallingIdentity(); // the wallpaper permission is ours, not Home's
            try { Phone.repaint(getContext()); } finally { android.os.Binder.restoreCallingIdentity(me); }
        }
        Bundle b = new Bundle();
        b.putInt("paper", Store.prefs(getContext()).getInt("paper", 0));
        return b;
    }

    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
