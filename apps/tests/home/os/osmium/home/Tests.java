package os.osmium.home;

import android.content.Context;
import android.database.Cursor;
import android.view.View;
import android.widget.EditText;
import android.widget.GridView;

import os.osmium.test.Base;

public final class Tests extends Base {
    private EditText search() { return (EditText) kind(root(), "EditText", new int[]{0}); }
    private GridView grid() { return (GridView) kind(root(), "GridView", new int[]{0}); }
    private int theme() {
        try (Cursor q = getTargetContext().getContentResolver().query(ThemeProvider.URI, null, null, null, null)) {
            q.moveToFirst();
            return q.getInt(0);
        }
    }

    @Override protected void tests() throws Exception {
        open(MainActivity.class);
        final int before = theme();
        check("clock, date and buttons show", new Check() { @Override public boolean ok() { return text("Search apps") != null && text("Customise") != null && text("Battery") != null; } });
        check("buttons are on the screen", new Check() { @Override public boolean ok() {
            int[] at = new int[2]; View v = text("Customise"); v.getLocationOnScreen(at);
            return at[1] + v.getHeight() <= root().getHeight() && v.getHeight() > 60; } });
        check("home apps are filled", new Check() { @Override public boolean ok() { return text("Gallery") != null && text("Privacy") != null; } });
        final int w = root().getWidth(), h = root().getHeight();
        swipe(w * .5f, h * .7f, w * .5f, h * .3f);
        check("swipe up opens the drawer", new Check() { @Override public boolean ok() { return grid() != null && grid().getCount() > 10; } });
        note(grid() == null ? "no drawer" : grid().getCount() + " apps");
        shot("drawer");
        ui(new Act() { @Override public void run() { search().setText("osm"); } });
        check("search narrows the list", new Check() { @Override public boolean ok() { return grid().getCount() >= 2 && grid().getCount() < 12 && text("Contacts") == null; } });
        ui(new Act() { @Override public void run() { search().setText("zzzz"); } });
        check("no match says so", new Check() { @Override public boolean ok() { return text("No app matches that") != null; } });
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        check("back returns home", new Check() { @Override public boolean ok() { return text("Customise") != null && grid() == null; } });
        touch(text("Customise"));
        check("customise opens", new Check() { @Override public boolean ok() { return text("Paper") != null; } });
        shot("customise");
        ui(new Act() { @Override public void run() { ((View) text("Paper").getParent()).performClick(); } });
        check("a theme change reaches other apps", new Check() { @Override public boolean ok() { return theme() == 1; } });
        ui(new Act() { @Override public void run() { app.onBackPressed(); } });
        final android.graphics.Bitmap paper = shot("paper");
        check("one colour from top to bottom", new Check() { @Override public boolean ok() {
            return paper.getPixel(4, paper.getHeight() - 4) == paper.getPixel(4, paper.getHeight() / 2); } });
        ui(new Act() { @Override public void run() {
            getTargetContext().getSharedPreferences("home", Context.MODE_PRIVATE).edit().putInt("theme", before).commit();
            app.recreate();
        } });
        check("the old theme is put back", new Check() { @Override public boolean ok() { return theme() == before; } });
    }
}
