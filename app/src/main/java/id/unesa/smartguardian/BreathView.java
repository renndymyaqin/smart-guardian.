package id.unesa.smartguardian;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Panggung napas: cahaya aura yang mengembang–mengempis mengikuti napas,
 * cincin gelombang, partikel cahaya yang mengorbit, dan busur kemajuan sesi.
 */
public class BreathView extends View {
    private float level = 0.3f;     // 0 = hembus penuh, 1 = tarik penuh
    private float progress = 0f;    // kemajuan sesi 0..1
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG),
            dot = new Paint(Paint.ANTI_ALIAS_FLAG), arcBg = new Paint(Paint.ANTI_ALIAS_FLAG), arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] parts = new float[22][3];
    private final long t0 = System.currentTimeMillis();

    public BreathView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(Color.WHITE);
        arcBg.setStyle(Paint.Style.STROKE); arcBg.setColor(Color.argb(40, 255, 255, 255)); arcBg.setStrokeWidth(Ui.dp(c, 4));
        arc.setStyle(Paint.Style.STROKE); arc.setColor(Color.parseColor("#7DD3FC")); arc.setStrokeWidth(Ui.dp(c, 4)); arc.setStrokeCap(Paint.Cap.ROUND);
        java.util.Random r = new java.util.Random(5);
        for (float[] p : parts) { p[0] = r.nextFloat() * 6.283f; p[1] = 0.55f + r.nextFloat() * 0.45f; p[2] = 0.4f + r.nextFloat(); }
    }

    public void setLevel(float l) { level = l; invalidate(); }
    public float getLevel() { return level; }
    public void setProgress(float p) { progress = p; invalidate(); }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h * 0.46f;
        float R = Math.min(w, h) * 0.46f;
        float t = (System.currentTimeMillis() - t0) / 1000f;

        // busur kemajuan sesi
        RectF box = new RectF(cx - R, cy - R, cx + R, cy + R);
        cv.drawArc(box, 0, 360, false, arcBg);
        cv.drawArc(box, -90, 360 * progress, false, arc);

        // aura bercahaya
        float gr = R * (0.55f + 0.38f * level);
        glow.setShader(new RadialGradient(cx, cy, gr, new int[]{Color.argb(235, 224, 242, 254), Color.argb(150, 125, 211, 252), Color.argb(0, 56, 189, 248)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, gr, glow);

        // cincin gelombang yang terus memancar
        for (int i = 0; i < 3; i++) {
            float ph = ((t * 0.18f) + i / 3f) % 1f;
            float rr = R * (0.5f + 0.5f * ph);
            ring.setStrokeWidth(Ui.dp(getContext(), 1.6f));
            ring.setAlpha((int) (120 * (1 - ph)));
            cv.drawCircle(cx, cy, rr, ring);
        }

        // partikel cahaya mengorbit
        for (float[] p : parts) {
            float a = p[0] + t * 0.12f * p[2];
            float rr = R * p[1] * (0.85f + 0.15f * level);
            float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr * 0.92f;
            dot.setColor(Color.WHITE);
            dot.setAlpha((int) (90 + 90 * Math.sin(t * p[2] + p[0])));
            cv.drawCircle(x, y, Ui.dp(getContext(), 1.4f + p[2]), dot);
        }
        postInvalidateOnAnimation();
    }
}
