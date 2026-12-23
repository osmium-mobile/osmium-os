package os.osmium.home;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** Lets other Osmium apps read which theme is chosen. Read only, and it holds nothing but that number. */
public final class ThemeProvider extends ContentProvider {
    static final Uri URI = Uri.parse("content://os.osmium.home.theme");

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        MatrixCursor c = new MatrixCursor(new String[]{"theme"}, 1);
        c.addRow(new Object[]{getContext().getSharedPreferences("home", Context.MODE_PRIVATE).getInt("theme", 0)});
        return c;
    }

    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
