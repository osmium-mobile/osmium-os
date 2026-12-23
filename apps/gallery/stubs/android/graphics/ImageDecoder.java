package android.graphics;
/** Compile-time stand-in (Android 9 and newer has the real one). Never packed into the APK. */
public final class ImageDecoder {
    public static abstract class Source { }
    public static class ImageInfo { public android.util.Size getSize() { return null; } }
    public interface OnHeaderDecodedListener { void onHeaderDecoded(ImageDecoder d, ImageInfo i, Source s); }
    public static Source createSource(android.content.ContentResolver r, android.net.Uri u) { return null; }
    public static Bitmap decodeBitmap(Source s, OnHeaderDecodedListener l) throws java.io.IOException { return null; }
    public void setTargetSize(int w, int h) { }
    public void setAllocator(int a) { }
}
