package os.osmium.privacy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** A heading drawn in dots, 5 wide and 7 high per letter. */
final class Dots extends View {
    private static final String KEYS = " ACDEHIKMNOPRSTUVY";
    private static final String[] G = {
        "00000000000000000000000000000000000", "01110100011000111111100011000110001",
        "01110100011000010000100001000101110", "11110100011000110001100011000111110",
        "11111100001000011110100001000011111", "10001100011000111111100011000110001",
        "11111001000010000100001000010011111", "10001100101010011000101001001010001",
        "10001110111010110101100011000110001", "10001110011010110011100011000110001",
        "01110100011000110001100011000101110", "11110100011000111110100001000010000",
        "11110100011000111110101001001010001", "01111100001000001110000010000111110",
        "11111001000010000100001000010000100", "10001100011000110001100011000101110",
        "10001100011000110001100010101000100", "10001100010101000100001000010000100"};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String text;
    private final float maxPitch;

    Dots(Context c, String text, float maxPitch) {
        super(c);
        this.text = text;
        this.maxPitch = maxPitch;
        setContentDescription(text);
    }

    private float pitch(float w) { return Math.min(maxPitch, w / (text.length() * 6 - 1)); }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, (int) Math.ceil(pitch(width) * 7));
    }

    @Override protected void onDraw(Canvas canvas) {
        float p = pitch(getWidth());
        for (int n = 0; n < text.length(); n++) {
            String g = G[Math.max(0, KEYS.indexOf(text.charAt(n)))];
            for (int i = 0; i < 35; i++) {
                paint.setColor(g.charAt(i) == '1' ? 0xFFFFFFFF : 0xFF1C1C1C);
                canvas.drawCircle((n * 6 + i % 5 + .5f) * p, (i / 5 + .5f) * p, p * .4f, paint);
            }
        }
    }
}
