package os.osmium.camera;

import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.MeteringRectangle;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Range;
import android.util.Size;
import android.view.Surface;

import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Talks to the camera. Everything here runs on its own thread; the listener is called on that thread too. */
final class Cam {
    interface Listener {
        void ready();                  // preview is running
        void live(Now n);              // what the camera is doing at the moment
        void photo(byte[] jpeg);
        void failed(String why);
    }

    /** One lens of the phone, and what it can do. Nothing here assumes a certain phone. */
    static final class Lens {
        String id;
        boolean front, flash, manual, focus;
        int turn;                      // sensor orientation
        float field = 1;               // zoom compared with the main lens, such as 0.6
        float maxZoom = 1, minZoom = 1, near;
        Rect array;
        Range<Integer> iso, ev;
        Range<Long> time;
        float evStep;
        int[] whites, focusModes;
        Size photo, photoPreview, video, videoPreview;
        boolean ultra;                 // can record 4K
        CameraCharacteristics all;
        CaptureRequest.Key<Float> zoomKey; // newer phones; null means cropping by hand
    }

    static final class Now {
        int iso;
        long time;
        float focus;
    }

    /** What the person asked for. Zero or null means automatic. */
    static final class Wish {
        int iso, ev, flash;            // flash: 0 off, 1 auto, 2 on
        long time;
        int white = CaptureRequest.CONTROL_AWB_MODE_AUTO;
        float focus = -1, zoom = 1;
        MeteringRectangle spot;
    }

    private final CameraManager manager;
    private final Listener out;
    private final HandlerThread thread = new HandlerThread("camera");
    private final Handler h;
    final List<Lens> lenses = new ArrayList<>();
    volatile Wish wish = new Wish();

    private Lens lens;
    private CameraDevice device;
    private CameraCaptureSession session;
    private ImageReader reader;
    private Surface preview;
    private MediaRecorder recorder;
    private int round;                 // grows with every open or close, so late answers are ignored
    private long lastTold;
    private Runnable whenMetered;
    private boolean sawWork;
    private int lastIso = 100;
    private long lastTime = 10000000L;

    Cam(Context c, Listener l) {
        manager = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        out = l;
        thread.start();
        h = new Handler(thread.getLooper());
        try {
            for (String id : manager.getCameraIdList()) {
                try {
                    Lens x = read(id);
                    if (x != null) lenses.add(x);
                } catch (RuntimeException odd) { /* a lens this phone lists but does not describe */ }
            }
        } catch (CameraAccessException e) {
            out.failed("The camera is not available");
        }
        fields();
    }

    // ---------------------------------------------------------------- lenses

    private Lens read(String id) throws CameraAccessException {
        CameraCharacteristics c = manager.getCameraCharacteristics(id);
        int[] can = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
        StreamConfigurationMap map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        Integer facing = c.get(CameraCharacteristics.LENS_FACING);
        if (map == null || facing == null || !has(can, CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE)) return null;
        Size[] jpeg = map.getOutputSizes(ImageFormat.JPEG), tex = map.getOutputSizes(SurfaceTexture.class), rec = map.getOutputSizes(MediaRecorder.class);
        if (jpeg == null || tex == null) return null;
        jpeg = withSlow(map, jpeg);
        Lens l = new Lens();
        l.id = id;
        l.all = c;
        l.front = facing == CameraCharacteristics.LENS_FACING_FRONT;
        l.flash = Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));
        Integer t = c.get(CameraCharacteristics.SENSOR_ORIENTATION);
        l.turn = t == null ? 90 : t;
        l.array = c.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
        l.iso = c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
        l.time = c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
        l.manual = has(can, CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) && l.iso != null && l.time != null;
        l.ev = c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);
        if (l.ev != null) l.evStep = c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP).floatValue();
        l.whites = c.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES);
        l.focusModes = c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
        Float near = c.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
        l.near = near == null ? 0 : near;
        l.focus = l.near > 0 && has(l.focusModes, CaptureRequest.CONTROL_AF_MODE_OFF) && l.manual;
        Float z = c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
        l.maxZoom = Math.min(z == null ? 1 : z, 10);
        newerZoom(l);
        l.photo = biggest(jpeg, 4, 3, Integer.MAX_VALUE);
        if (l.photo == null) l.photo = biggest(jpeg, 0, 0, Integer.MAX_VALUE);
        l.photoPreview = biggest(tex, l.photo.getWidth(), l.photo.getHeight(), 1440 * 1920);
        if (l.photoPreview == null) l.photoPreview = biggest(tex, 0, 0, 1920 * 1440);
        if (rec != null) {
            l.video = biggest(rec, 16, 9, 1920 * 1080);
            for (Size s : rec) if (s.getWidth() == 3840 && s.getHeight() == 2160) l.ultra = true;
        }
        l.videoPreview = biggest(tex, 16, 9, 1920 * 1080);
        if (l.videoPreview == null) l.video = null;
        return l;
    }

    /** Android 11 and later can zoom across lenses by itself. */
    @SuppressWarnings("unchecked")
    private static void newerZoom(Lens l) {
        try {
            CameraCharacteristics.Key<Range<Float>> k = (CameraCharacteristics.Key<Range<Float>>) CameraCharacteristics.class.getField("CONTROL_ZOOM_RATIO_RANGE").get(null);
            Range<Float> r = l.all.get(k);
            if (r == null) return;
            l.zoomKey = (CaptureRequest.Key<Float>) CaptureRequest.class.getField("CONTROL_ZOOM_RATIO").get(null);
            l.minZoom = r.getLower();
            l.maxZoom = Math.min(r.getUpper(), 10);
        } catch (ReflectiveOperationException olderPhone) { /* crop instead */ }
    }

    /** Many phones list their largest photo size apart, because it cannot be taken many times a second. */
    private static Size[] withSlow(StreamConfigurationMap map, Size[] fast) {
        Size[] slow = map.getHighResolutionOutputSizes(ImageFormat.JPEG);
        if (slow == null || slow.length == 0) return fast;
        Size[] all = Arrays.copyOf(fast, fast.length + slow.length);
        System.arraycopy(slow, 0, all, fast.length, slow.length);
        return all;
    }

    private static boolean has(int[] list, int what) {
        if (list != null) for (int i : list) if (i == what) return true;
        return false;
    }

    private static Size biggest(Size[] list, int w, int h, int most) {
        Size best = null;
        for (Size s : list) {
            long area = (long) s.getWidth() * s.getHeight();
            if (area > most || w > 0 && Math.abs(s.getWidth() / (float) s.getHeight() - w / (float) h) > .02f) continue;
            if (best == null || area > (long) best.getWidth() * best.getHeight()) best = s;
        }
        return best;
    }

    private static double wide(Lens l) {
        float[] f = l.all.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
        android.util.SizeF s = l.all.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
        return f == null || f.length == 0 || s == null || s.getWidth() <= 0 ? 0 : f[0] / Math.hypot(s.getWidth(), s.getHeight());
    }

    private void fields() {
        Lens main = first(false);
        if (main == null) return;
        double w = wide(main);
        for (Lens l : lenses) if (!l.front && w > 0 && wide(l) > 0) l.field = (float) (wide(l) / w);
    }

    Lens first(boolean front) {
        for (Lens l : lenses) if (l.front == front) return l;
        return lenses.isEmpty() ? null : lenses.get(0);
    }

    /** Back lenses that really see a different width, widest first. */
    List<Lens> backs() {
        List<Lens> r = new ArrayList<>();
        for (Lens l : lenses) {
            // Tiny helper lenses (depth, macro) are not a zoom step.
            boolean same = l.front || l != first(false) && (long) l.photo.getWidth() * l.photo.getHeight() < 6000000;
            for (Lens x : r) same |= Math.abs(x.field - l.field) < .15f;
            if (!same) r.add(l);
        }
        java.util.Collections.sort(r, new java.util.Comparator<Lens>() {
            @Override public int compare(Lens a, Lens b) { return Float.compare(a.field, b.field); }
        });
        return r;
    }

    // ---------------------------------------------------------------- opening and closing

    /** Opens a lens and shows it. With a recorder the picture is recorded as well. */
    void open(final Lens l, final SurfaceTexture t, final boolean video) {
        h.post(new Runnable() { @Override public void run() { start(l, t, video); } });
    }

    private void start(final Lens l, SurfaceTexture t, final boolean video) {
        shut();
        lens = l;
        final int mine = ++round;
        Size s = video ? l.videoPreview : l.photoPreview;
        t.setDefaultBufferSize(s.getWidth(), s.getHeight());
        preview = new Surface(t);
        if (!video) {
            reader = ImageReader.newInstance(l.photo.getWidth(), l.photo.getHeight(), ImageFormat.JPEG, 2);
            reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                @Override public void onImageAvailable(ImageReader r) {
                    byte[] b;
                    try (Image i = r.acquireNextImage()) {
                        if (i == null) return;
                        ByteBuffer d = i.getPlanes()[0].getBuffer();
                        b = new byte[d.remaining()];
                        d.get(b);
                    }
                    out.photo(b);
                }
            }, h);
        }
        try {
            manager.openCamera(l.id, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice d) {
                    if (mine != round) { d.close(); return; }
                    device = d;
                    join(null);
                }
                @Override public void onDisconnected(CameraDevice d) {
                    d.close();
                    if (mine == round) { shut(); out.failed("Another app is using the camera"); }
                }
                @Override public void onError(CameraDevice d, int error) {
                    d.close();
                    if (mine == round) { shut(); out.failed("The camera stopped (" + error + ")"); }
                }
            }, h);
        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
            shut();
            out.failed("The camera could not open");
        }
    }

    private void join(final Runnable then) {
        final int mine = round;
        final List<Surface> to = new ArrayList<>();
        to.add(preview);
        if (recorder != null) to.add(recorder.getSurface());
        else if (reader != null) to.add(reader.getSurface());
        try {
            device.createCaptureSession(to, new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession s) {
                    if (mine != round || device == null) return;
                    session = s;
                    repeat();
                    out.ready();
                    if (then != null) then.run();
                }
                @Override public void onConfigureFailed(CameraCaptureSession s) {
                    if (mine == round) out.failed("This camera setting does not work on this phone");
                }
            }, h);
        } catch (CameraAccessException | IllegalStateException | IllegalArgumentException e) {
            out.failed("The camera could not start");
        }
    }

    void close() {
        h.post(new Runnable() { @Override public void run() { shut(); } });
    }

    void quit() {
        close();
        thread.quitSafely();
    }

    private void shut() {
        round++;
        whenMetered = null;
        h.removeCallbacks(late);
        session = null;
        if (device != null) device.close();
        device = null;
        if (recorder != null) recorder.release();
        recorder = null;
        if (reader != null) reader.close();
        reader = null;
        if (preview != null) preview.release();
        preview = null;
    }

    // ---------------------------------------------------------------- settings

    /** Applies the wish to the running preview. */
    void update() {
        h.post(new Runnable() { @Override public void run() { repeat(); } });
    }

    private void repeat() {
        if (session == null) return;
        try {
            CaptureRequest.Builder b = device.createCaptureRequest(recorder != null ? CameraDevice.TEMPLATE_RECORD : CameraDevice.TEMPLATE_PREVIEW);
            b.addTarget(preview);
            if (recorder != null) b.addTarget(recorder.getSurface());
            fill(b, true);
            session.setRepeatingRequest(b.build(), watch, h);
        } catch (CameraAccessException | IllegalStateException e) { /* closing */ }
    }

    private void fill(CaptureRequest.Builder b, boolean live) {
        Wish w = wish;
        b.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO);
        if (lens.manual && (w.iso > 0 || w.time > 0)) {
            int iso = w.iso > 0 ? w.iso : lastIso;
            long time = w.time > 0 ? w.time : lastTime;
            long slowest = recorder != null ? 33333333L : 66666666L;
            if (live && time > slowest) { // keep the picture moving; brighten it instead so it still looks right
                iso = (int) Math.min(lens.iso.getUpper(), iso * (double) time / slowest);
                time = slowest;
            }
            b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
            b.set(CaptureRequest.SENSOR_SENSITIVITY, lens.iso.clamp(iso));
            b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, lens.time.clamp(time));
            b.set(CaptureRequest.SENSOR_FRAME_DURATION, Math.max(33333333L, time));
            b.set(CaptureRequest.FLASH_MODE, w.flash == 2 && lens.flash ? live ? recorder != null ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF
                : CaptureRequest.FLASH_MODE_SINGLE : CaptureRequest.FLASH_MODE_OFF);
        } else {
            boolean torch = w.flash == 2 && lens.flash && reader == null;
            b.set(CaptureRequest.CONTROL_AE_MODE, lens.flash && reader != null && w.flash == 1 ? CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
                : lens.flash && reader != null && w.flash == 2 ? CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH : CaptureRequest.CONTROL_AE_MODE_ON);
            b.set(CaptureRequest.FLASH_MODE, torch ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
            if (lens.ev != null) b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, lens.ev.clamp(w.ev));
            if (w.spot != null && count(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) > 0) b.set(CaptureRequest.CONTROL_AE_REGIONS, new MeteringRectangle[]{w.spot});
        }
        if (has(lens.whites, w.white)) b.set(CaptureRequest.CONTROL_AWB_MODE, w.white);
        if (w.focus >= 0 && lens.focus) {
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
            b.set(CaptureRequest.LENS_FOCUS_DISTANCE, Math.min(w.focus, lens.near));
        } else if (w.spot != null && has(lens.focusModes, CaptureRequest.CONTROL_AF_MODE_AUTO)) {
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO);
            if (count(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) > 0) b.set(CaptureRequest.CONTROL_AF_REGIONS, new MeteringRectangle[]{w.spot});
        } else {
            int m = reader == null ? CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO : CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE;
            if (has(lens.focusModes, m)) b.set(CaptureRequest.CONTROL_AF_MODE, m);
        }
        if (lens.zoomKey != null) b.set(lens.zoomKey, Math.max(lens.minZoom, Math.min(lens.maxZoom, w.zoom)));
        else b.set(CaptureRequest.SCALER_CROP_REGION, crop(w.zoom));
    }

    private int count(CameraCharacteristics.Key<Integer> k) {
        Integer i = lens.all.get(k);
        return i == null ? 0 : i;
    }

    private Rect crop(float zoom) {
        Rect a = lens.array;
        float z = Math.max(1, Math.min(lens.maxZoom, zoom));
        int w = Math.round(a.width() / z), hh = Math.round(a.height() / z), x = (a.width() - w) / 2, y = (a.height() - hh) / 2;
        return new Rect(x, y, x + w, y + hh);
    }

    /** Focus and light for one place. x and y go from 0 to 1 across the picture on the screen. */
    void aim(final float x, final float y) {
        h.post(new Runnable() {
            @Override public void run() {
                if (session == null) return;
                Rect in = lens.zoomKey != null ? new Rect(0, 0, lens.array.width(), lens.array.height()) : crop(wish.zoom);
                float[] p = onSensor(x, y, lens.turn, lens.front);
                int side = Math.min(in.width(), in.height()) / 7;
                int cx = in.left + Math.round(p[0] * in.width()), cy = in.top + Math.round(p[1] * in.height());
                int l = Math.max(in.left, Math.min(in.right - side - 1, cx - side / 2)), t = Math.max(in.top, Math.min(in.bottom - side - 1, cy - side / 2));
                wish.spot = new MeteringRectangle(l, t, side, side, MeteringRectangle.METERING_WEIGHT_MAX - 1);
                repeat();
                if (wish.focus >= 0 || !has(lens.focusModes, CaptureRequest.CONTROL_AF_MODE_AUTO)) return;
                try {
                    CaptureRequest.Builder b = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                    b.addTarget(preview);
                    if (recorder != null) b.addTarget(recorder.getSurface());
                    fill(b, true);
                    b.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START);
                    session.capture(b.build(), null, h);
                } catch (CameraAccessException | IllegalStateException e) { /* closing */ }
            }
        });
    }

    /** Where a point on an upright screen lies on the sensor. Front pictures are shown mirrored. */
    static float[] onSensor(float x, float y, int turn, boolean front) {
        if (front) x = 1 - x;
        switch (turn) {
            case 90: return new float[]{y, 1 - x};
            case 180: return new float[]{1 - x, 1 - y};
            case 270: return new float[]{1 - y, x};
            default: return new float[]{x, y};
        }
    }

    // ---------------------------------------------------------------- photos

    private final CameraCaptureSession.CaptureCallback watch = new CameraCaptureSession.CaptureCallback() {
        @Override public void onCaptureCompleted(CameraCaptureSession s, CaptureRequest q, TotalCaptureResult r) {
            Integer iso = r.get(CaptureResult.SENSOR_SENSITIVITY), ae = r.get(CaptureResult.CONTROL_AE_STATE);
            Long time = r.get(CaptureResult.SENSOR_EXPOSURE_TIME);
            Float f = r.get(CaptureResult.LENS_FOCUS_DISTANCE);
            Integer mode = q.get(CaptureRequest.CONTROL_AE_MODE);
            if (iso != null && time != null && mode != null && mode != CaptureRequest.CONTROL_AE_MODE_OFF) {
                lastIso = iso;
                lastTime = time;
            }
            if (whenMetered != null) {
                if (ae == null) metered();
                else if (ae == CaptureResult.CONTROL_AE_STATE_PRECAPTURE) sawWork = true;
                else if (sawWork) metered();
            }
            if (SystemClock.uptimeMillis() - lastTold < 120) return;
            lastTold = SystemClock.uptimeMillis();
            Now n = new Now();
            n.iso = iso == null ? 0 : iso;
            n.time = time == null ? 0 : time;
            n.focus = f == null ? -1 : f;
            out.live(n);
        }
    };

    private final Runnable late = new Runnable() { @Override public void run() { metered(); } };

    private void metered() {
        h.removeCallbacks(late);
        Runnable r = whenMetered;
        whenMetered = null;
        if (r != null) r.run();
    }

    /** Takes one photo. tilt is how the phone is held: 0, 90, 180 or 270 degrees. */
    void shoot(final int tilt) {
        h.post(new Runnable() {
            @Override public void run() {
                if (session == null || reader == null || whenMetered != null) return;
                Runnable take = new Runnable() { @Override public void run() { take(tilt); } };
                Wish w = wish;
                if (w.flash == 0 || !lens.flash || w.iso > 0 || w.time > 0) {
                    take.run();
                    return;
                }
                // With flash the phone first fires a short test light and measures it.
                try {
                    CaptureRequest.Builder b = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                    b.addTarget(preview);
                    fill(b, true);
                    b.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_START);
                    sawWork = false;
                    whenMetered = take;
                    session.capture(b.build(), watch, h);
                    h.postDelayed(late, 1500);
                } catch (CameraAccessException | IllegalStateException e) {
                    whenMetered = null;
                    out.failed("The photo was not taken");
                }
            }
        });
    }

    private void take(int tilt) {
        if (session == null || reader == null) return;
        try {
            CaptureRequest.Builder b = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            b.addTarget(reader.getSurface());
            fill(b, false);
            b.set(CaptureRequest.JPEG_QUALITY, (byte) 95);
            b.set(CaptureRequest.JPEG_ORIENTATION, upright(lens, tilt));
            session.capture(b.build(), new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureFailed(CameraCaptureSession s, CaptureRequest r, android.hardware.camera2.CaptureFailure f) {
                    out.failed("The photo was not taken");
                }
            }, h);
        } catch (CameraAccessException | IllegalStateException e) {
            out.failed("The photo was not taken");
        }
    }

    static int upright(Lens l, int tilt) { return (l.turn + (l.front ? 360 - tilt : tilt)) % 360; }

    // ---------------------------------------------------------------- video

    interface Started { void started(boolean ok); }

    void record(final FileDescriptor to, final boolean sound, final boolean ultra, final int tilt, final Started done) {
        h.post(new Runnable() {
            @Override public void run() {
                if (session == null || lens.video == null) { done.started(false); return; }
                Size s = ultra && lens.ultra ? new Size(3840, 2160) : lens.video;
                final MediaRecorder r = new MediaRecorder();
                try {
                    if (sound) r.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
                    r.setVideoSource(MediaRecorder.VideoSource.SURFACE);
                    r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                    r.setOutputFile(to);
                    r.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
                    r.setVideoSize(s.getWidth(), s.getHeight());
                    r.setVideoFrameRate(30);
                    r.setVideoEncodingBitRate(s.getWidth() > 2000 ? 50000000 : s.getWidth() > 1300 ? 20000000 : 10000000);
                    if (sound) {
                        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                        r.setAudioSamplingRate(48000);
                        r.setAudioChannels(2);
                        r.setAudioEncodingBitRate(192000);
                    }
                    r.setOrientationHint(upright(lens, tilt));
                    r.prepare();
                } catch (java.io.IOException | RuntimeException e) {
                    r.release();
                    done.started(false);
                    return;
                }
                recorder = r;
                join(new Runnable() {
                    @Override public void run() {
                        try {
                            r.start();
                            done.started(true);
                        } catch (RuntimeException e) {
                            recorder = null;
                            r.release();
                            done.started(false);
                            join(null);
                        }
                    }
                });
            }
        });
    }

    void stop(final Started done) {
        h.post(new Runnable() {
            @Override public void run() {
                MediaRecorder r = recorder;
                if (r == null) { done.started(false); return; }
                boolean ok = true;
                try {
                    if (session != null) session.stopRepeating();
                } catch (CameraAccessException | IllegalStateException e) { /* going away anyway */ }
                try {
                    r.stop();
                } catch (RuntimeException nothingRecorded) {
                    ok = false;
                }
                recorder = null;
                session = null;
                if (device != null) join(null);
                r.release();
                done.started(ok);
            }
        });
    }
}
