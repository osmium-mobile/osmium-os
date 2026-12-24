package os.osmium.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A small question or note in the theme's own colours and surface. A touch outside or the back key closes it. */
public final class Ask {
    public interface Pick { void pick(int which); }

    /** @param buttons the last one is the main one and gets the accent colour */
    public static Dialog show(Activity a, String title, String message, String[] buttons, final Pick pick) {
        final Skin s = Skin.shared(a);
        final Look look = Look.chosen(a);
        final Typeface text = Typeface.createFromAsset(a.getAssets(), "geist-regular.ttf"), bold = Typeface.createFromAsset(a.getAssets(), "geist-semibold.ttf");
        final float px = a.getResources().getDisplayMetrics().density;
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCanceledOnTouchOutside(true);

        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(at(24, px), at(24, px), at(24, px), at(20, px));
        panel.setBackground(look.sheet(s, 28 * px, px));
        TextView head = label(a, title, bold, 20, s.fg);
        panel.addView(head, new LinearLayout.LayoutParams(-1, -2));
        TextView body = label(a, message, text, 15, s.mute);
        body.setLineSpacing(3 * px, 1);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(body);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2, 1);
        lp.topMargin = at(12, px);
        panel.addView(scroll, lp);

        LinearLayout row = new LinearLayout(a);
        for (int i = 0; i < buttons.length; i++) {
            final int n = i;
            boolean main = i == buttons.length - 1;
            TextView t = label(a, buttons[i], bold, 15, main ? Skin.on(s.accent) : s.fg);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            look.feel(t, pill(main ? s.accent : Look.mix(s.card, s.fg, .10f), 24 * px), main ? Skin.on(s.accent) : s.fg, s.accent, 24 * px, px);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    look.tick(v);
                    d.dismiss();
                    if (pick != null) pick.pick(n);
                }
            });
            LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, at(48, px), buttons[i].length() > 10 ? 1.5f : 1);
            if (i > 0) b.setMarginStart(at(8, px));
            row.addView(t, b);
        }
        lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = at(22, px);
        panel.addView(row, lp);
        row.setClipChildren(false); // a pressed button may grow a little
        panel.setClipChildren(false);
        panel.setClipToPadding(false);

        d.setContentView(panel, new ViewGroup.LayoutParams(-1, -2));
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setLayout(Math.min(at(360, px), a.getResources().getDisplayMetrics().widthPixels - at(40, px)), WindowManager.LayoutParams.WRAP_CONTENT);
        w.setDimAmount(.6f);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        d.show();
        return d;
    }

    private static int at(float v, float px) { return Math.round(v * px); }

    private static Drawable pill(int colour, float round) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(colour);
        g.setCornerRadius(round);
        return g;
    }

    private static TextView label(Activity a, String s, Typeface face, int size, int colour) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTypeface(face);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(colour);
        return t;
    }

    private Ask() { }
}
