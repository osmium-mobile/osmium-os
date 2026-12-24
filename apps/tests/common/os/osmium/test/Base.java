package os.osmium.test;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;

/** A small test runner that lives inside the app being tested, so it only ever touches that app. */
public abstract class Base extends Instrumentation {
    protected Activity app;
    private final StringBuilder log = new StringBuilder();
    private int bad;

    protected interface Check { boolean ok() throws Exception; }
    protected interface Act { void run() throws Exception; }

    protected abstract void tests() throws Exception;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        start();
    }

    @Override public void onStart() {
        try {
            tests();
        } catch (Throwable t) {
            bad++;
            log.append("\nSTOPPED ").append(android.util.Log.getStackTraceString(t));
        }
        Bundle r = new Bundle();
        r.putString("stream", log + "\n" + (bad == 0 ? "ALL PASSED" : bad + " FAILED") + "\n");
        finish(bad == 0 ? Activity.RESULT_OK : Activity.RESULT_CANCELED, r);
    }

    private volatile Activity front;

    @Override public void callActivityOnResume(Activity a) {
        super.callActivityOnResume(a);
        front = a;
    }

    @Override public void callActivityOnPause(Activity a) {
        super.callActivityOnPause(a);
        if (front == a) front = null;
    }

    /** Also works for the default home app, which Android may open by itself before the test does. Never waits forever. */
    protected void open(Class<?> c) {
        // Started the way adb does it: some phones (MIUI) refuse an app that opens its own screen from the background.
        try {
            getUiAutomation().executeShellCommand("am start -n " + getTargetContext().getPackageName() + "/" + c.getName()).close();
        } catch (java.io.IOException e) { /* the wait below will tell */ }
        SystemClock.sleep(1500);
        long end = SystemClock.uptimeMillis() + 15000;
        while (!(c.isInstance(front) && front.hasWindowFocus()) && SystemClock.uptimeMillis() < end) SystemClock.sleep(100);
        app = front;
        if (!c.isInstance(app)) throw new IllegalStateException("The app could not come to the front. Is another app open on the phone?");
        waitForIdleSync();
    }

    /** Waits up to five seconds for something to become true. */
    protected void check(String name, final Check c) {
        String why = "";
        long end = SystemClock.uptimeMillis() + 5000;
        do {
            final boolean[] ok = new boolean[1];
            final Throwable[] t = new Throwable[1];
            runOnMainSync(new Runnable() {
                @Override public void run() {
                    try { ok[0] = c.ok(); } catch (Throwable x) { t[0] = x; }
                }
            });
            if (ok[0]) {
                log.append("\npass  ").append(name);
                return;
            }
            why = t[0] == null ? "" : " (" + t[0] + ")";
            SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() < end);
        bad++;
        log.append("\nFAIL  ").append(name).append(why);
    }

    protected void note(String s) { log.append("\n      ").append(s); }

    protected void ui(final Act a) {
        runOnMainSync(new Runnable() {
            @Override public void run() {
                try { a.run(); } catch (Exception e) { throw new RuntimeException(e); }
            }
        });
        waitForIdleSync();
    }

    protected View root() { return app.getWindow().getDecorView(); }

    /** Something fully faded out is as good as not there. */
    private static boolean seen(View v) { return v.getVisibility() == View.VISIBLE && v.getAlpha() > 0; }

    protected TextView text(String s) { return text(root(), s); }

    private static TextView text(View v, String s) {
        if (!seen(v)) return null;
        if (v instanceof TextView && s.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            TextView t = text(((ViewGroup) v).getChildAt(i), s);
            if (t != null) return t;
        }
        return null;
    }

    protected View kind(View v, String name, int[] skip) {
        if (!seen(v)) return null;
        if (v.getClass().getSimpleName().equals(name) && skip[0]-- == 0) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View t = kind(((ViewGroup) v).getChildAt(i), name, skip);
            if (t != null) return t;
        }
        return null;
    }

    protected void touch(float x, float y) {
        long t = SystemClock.uptimeMillis();
        sendPointerSync(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0));
        sendPointerSync(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0));
    }

    protected void touch(final View v) {
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        touch(at[0] + v.getWidth() / 2f, at[1] + v.getHeight() / 2f);
        waitForIdleSync();
    }

    protected void swipe(float x0, float y0, float x1, float y1) {
        long t = SystemClock.uptimeMillis();
        sendPointerSync(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x0, y0, 0));
        for (int i = 1; i <= 12; i++) {
            SystemClock.sleep(12);
            sendPointerSync(MotionEvent.obtain(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, x0 + (x1 - x0) * i / 12, y0 + (y1 - y0) * i / 12, 0));
        }
        sendPointerSync(MotionEvent.obtain(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x1, y1, 0));
        SystemClock.sleep(450);
        waitForIdleSync();
    }

    /** Copies what the app's own window really shows; nothing outside the app can get into it. */
    protected Bitmap shot(final String name) throws Exception {
        SystemClock.sleep(500);
        waitForIdleSync();
        final Bitmap b = Bitmap.createBitmap(root().getWidth(), root().getHeight(), Bitmap.Config.ARGB_8888);
        final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        final int[] result = {-1};
        Class<?> copy = Class.forName("android.view.PixelCopy"), heard = Class.forName("android.view.PixelCopy$OnPixelCopyFinishedListener");
        Object l = java.lang.reflect.Proxy.newProxyInstance(heard.getClassLoader(), new Class<?>[]{heard}, new java.lang.reflect.InvocationHandler() {
            @Override public Object invoke(Object p, java.lang.reflect.Method m, Object[] a) {
                if (m.getName().equals("onPixelCopyFinished")) { result[0] = (Integer) a[0]; done.countDown(); }
                return null;
            }
        });
        copy.getMethod("request", android.view.Window.class, Bitmap.class, heard, android.os.Handler.class)
            .invoke(null, app.getWindow(), b, l, new android.os.Handler(android.os.Looper.getMainLooper()));
        done.await(5, java.util.concurrent.TimeUnit.SECONDS);
        if (result[0] != 0) note("no picture of " + name + ": " + result[0]);
        File f = new File(getTargetContext().getExternalFilesDir(null), name + ".png");
        try (FileOutputStream o = new FileOutputStream(f)) {
            Bitmap.createScaledBitmap(b, b.getWidth() / 2, b.getHeight() / 2, true).compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        return b;
    }

    protected String shell(String command) throws Exception {
        try (java.io.InputStream in = new android.os.ParcelFileDescriptor.AutoCloseInputStream(getUiAutomation().executeShellCommand(command));
             java.util.Scanner s = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A")) {
            return s.hasNext() ? s.next() : "";
        }
    }

    /** The whole screen as a person sees it, with what is behind our window. */
    protected void screen(String name) throws Exception { screen(name, 900); }

    protected void screen(String name, int after) throws Exception {
        SystemClock.sleep(after);
        Bitmap b = getUiAutomation().takeScreenshot();
        if (b == null) { note("no picture of " + name); return; }
        try (FileOutputStream o = new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null), name + ".png"))) {
            Bitmap.createScaledBitmap(b, b.getWidth() / 2, b.getHeight() / 2, true).compress(Bitmap.CompressFormat.PNG, 100, o);
        }
    }
}
