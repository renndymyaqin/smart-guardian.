package id.unesa.smartguardian;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Tutorial terpandu (coach mark): layar digelapkan, satu elemen diberi sorotan berdenyut,
 * lalu kartu penjelasan muncul di dekatnya. Pengguna menekan Lanjut / Lewati.
 */
public class CoachMark extends FrameLayout {

    /** Satu langkah tutorial. */
    public static final class Step {
        final View target; final String title, desc;
        public Step(View target, String title, String desc) { this.target = target; this.title = title; this.desc = desc; }
    }

    private final Activity a;
    private final List<Step> steps;
    private final ScrollView scroller;
    private final Runnable onDone;
    private int idx = -1;
    private final RectF hole = new RectF();
    private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG), clear = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinearLayout tip;
    private final TextView tTitle, tDesc, tCount;
    private final Button next;
    private float pulse = 0f;

    public CoachMark(Activity a, List<Step> steps, ScrollView scroller, Runnable onDone) {
        super(a);
        this.a = a; this.steps = steps; this.scroller = scroller; this.onDone = onDone;
        setWillNotDraw(false);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        dim.setColor(Color.parseColor("#D90B1F4D"));
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(Color.parseColor("#7DD3FC"));
        setClickable(true);

        tip = Ui.column(a);
        tip.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 22)));
        tip.setElevation(Ui.dp(a, 10));
        int p = Ui.dp(a, 18);
        tip.setPadding(p, p, p, Ui.dp(a, 12));
        tCount = Ui.text(a, "", 11, Ui.BLUE, true);
        tCount.setLetterSpacing(0.12f);
        tTitle = Ui.text(a, "", 19, Ui.NAVY, true);
        tTitle.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        tDesc = Ui.text(a, "", 14, Ui.MUTED, false);
        tip.addView(tCount); tip.addView(tTitle); tip.addView(tDesc);
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 12), 0, 0);
        TextView skip = Ui.text(a, "Lewati", 14, Ui.MUTED, true);
        skip.setPadding(0, Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
        skip.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        skip.setOnClickListener(v -> finish());
        row.addView(skip);
        next = Ui.button(a, "Lanjut", true);
        next.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 130), Ui.dp(a, 46)));
        next.setOnClickListener(v -> step(idx + 1));
        row.addView(next);
        tip.addView(row);
        addView(tip, new FrameLayout.LayoutParams(Math.min(a.getResources().getDisplayMetrics().widthPixels - Ui.dp(a, 40), Ui.dp(a, 380)),
                LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    }

    public void start() { step(0); }

    private void step(int i) {
        if (i >= steps.size()) { finish(); return; }
        idx = i;
        Step s = steps.get(i);
        // gulir supaya sasaran terlihat
        if (scroller != null && isInside(s.target, scroller)) {
            int[] tl = new int[2]; s.target.getLocationInWindow(tl);
            int[] sl = new int[2]; scroller.getLocationInWindow(sl);
            int y = scroller.getScrollY() + (tl[1] - sl[1]) - Ui.dp(a, 120);
            scroller.smoothScrollTo(0, Math.max(0, y));
            postDelayed(() -> place(s), 380);
        } else place(s);
    }

    private static boolean isInside(View v, View parent) {
        android.view.ViewParent p = v.getParent();
        while (p != null) { if (p == parent) return true; p = p.getParent(); }
        return false;
    }

    private void place(Step s) {
        int[] t = new int[2]; s.target.getLocationInWindow(t);
        int[] me = new int[2]; getLocationInWindow(me);
        float pad = Ui.dp(a, 8);
        hole.set(t[0] - me[0] - pad, t[1] - me[1] - pad, t[0] - me[0] + s.target.getWidth() + pad, t[1] - me[1] + s.target.getHeight() + pad);
        tCount.setText("TUTORIAL " + (idx + 1) + " DARI " + steps.size());
        tTitle.setText(s.title);
        tDesc.setText(s.desc);
        next.setText(idx == steps.size() - 1 ? "Mulai pakai" : "Lanjut");
        tip.measure(MeasureSpec.makeMeasureSpec(tip.getLayoutParams().width, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED);
        int th = tip.getMeasuredHeight();
        float below = hole.bottom + Ui.dp(a, 16);
        float y = below + th < getHeight() - Ui.dp(a, 16) ? below : hole.top - th - Ui.dp(a, 16);
        y = Math.max(Ui.dp(a, 16), y);
        tip.setAlpha(0f);
        tip.setTranslationY(y + Ui.dp(a, 12));
        tip.animate().alpha(1f).translationY(y).setDuration(260).start();
        invalidate();
    }

    private void finish() {
        animate().alpha(0f).setDuration(220).withEndAction(() -> {
            ViewGroup p = (ViewGroup) getParent();
            if (p != null) p.removeView(this);
            if (onDone != null) onDone.run();
        }).start();
    }

    @Override
    protected void dispatchDraw(Canvas cv) {
        cv.drawRect(0, 0, getWidth(), getHeight(), dim);
        if (idx >= 0) {
            float r = Ui.dp(a, 18);
            cv.drawRoundRect(hole, r, r, clear);
            pulse = (pulse + 0.02f) % 1f;
            float g = Ui.dp(a, 10) * pulse;
            ring.setStrokeWidth(Ui.dp(a, 3));
            ring.setAlpha((int) (255 * (1 - pulse)));
            cv.drawRoundRect(new RectF(hole.left - g, hole.top - g, hole.right + g, hole.bottom + g), r + g, r + g, ring);
            ring.setAlpha(255);
            cv.drawRoundRect(hole, r, r, ring);
            postInvalidateOnAnimation();
        }
        super.dispatchDraw(cv);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        // ketuk di area sorotan = lanjut; di luar = diam (tidak menembus)
        if (e.getAction() == MotionEvent.ACTION_UP && hole.contains(e.getX(), e.getY())) step(idx + 1);
        return true;
    }

    @SuppressWarnings("unused") private Path unused() { return null; }
}
