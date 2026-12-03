package id.unesa.smartguardian;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Map;

/** Komponen tampilan supaya aplikasi tidak butuh file layout XML. */
public final class Ui {
    public static final int NAVY = Color.parseColor("#0B1F4D");
    public static final int BLUE = Color.parseColor("#2563EB");
    public static final int BLUE_D = Color.parseColor("#1E3A8A");
    public static final int SKY = Color.parseColor("#0EA5E9");
    public static final int BG = Color.parseColor("#F1F6FF");
    public static final int SOFT = Color.parseColor("#E6EFFF");
    public static final int MUTED = Color.parseColor("#55607A");
    public static final int OK = Color.parseColor("#16A34A");
    public static final int WARN = Color.parseColor("#DC2626");
    public static final int AMBER = Color.parseColor("#D97706");

    private Ui() {}

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.1f);
        if (bold) {
            if (sp >= 20) { t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); t.setLetterSpacing(-0.01f); }
            else t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return t;
    }

    /** Gambar ilustrasi (vector) dengan tinggi tetap. */
    public static android.widget.ImageView img(Context c, int res, int hDp) {
        android.widget.ImageView v = new android.widget.ImageView(c);
        v.setImageResource(res);
        v.setAdjustViewBounds(true);
        v.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, hDp));
        v.setLayoutParams(lp);
        return v;
    }

    /** Kepala halaman bergaya: latar gradasi lembut + ilustrasi. big=true untuk onboarding (gambar di atas). */
    public static LinearLayout hero(Context c, String title, String sub, int illus, boolean big) {
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.parseColor("#DCEBFF"), Color.parseColor("#F5F9FF")});
        bg.setCornerRadius(dp(c, 26));
        int p = dp(c, 18);
        if (big) {
            LinearLayout h = column(c);
            h.setBackground(bg);
            h.setPadding(p, p, p, p);
            h.setLayoutParams(fullW(c, 4));
            h.addView(img(c, illus, 170));
            TextView t = text(c, title, 25, NAVY, true);
            t.setPadding(0, dp(c, 10), 0, dp(c, 2));
            h.addView(t);
            if (sub != null) h.addView(text(c, sub, 14.5f, MUTED, false));
            return h;
        }
        LinearLayout h = row(c);
        h.setBackground(bg);
        h.setPadding(p, p, dp(c, 8), p);
        h.setLayoutParams(fullW(c, 4));
        LinearLayout col = column(c);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(text(c, title, 22, NAVY, true));
        if (sub != null) { TextView s = text(c, sub, 13.5f, MUTED, false); s.setPadding(0, dp(c, 4), 0, 0); col.addView(s); }
        h.addView(col);
        android.widget.ImageView iv = new android.widget.ImageView(c);
        iv.setImageResource(illus);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 128), dp(c, 88)));
        h.addView(iv);
        return h;
    }

    public static LinearLayout hero(Context c, String title, String sub, int illus) { return hero(c, title, sub, illus, false); }

    // ---------------- umpan balik sentuh ----------------
    /** Latar dengan keadaan: normal, ditekan (biru muda + garis biru), dan riak biru. */
    public static android.graphics.drawable.Drawable stateBg(Context c, int fill, int line, int radiusDp) {
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        GradientDrawable pr = new GradientDrawable(); pr.setCornerRadius(dp(c, radiusDp)); pr.setColor(Color.parseColor("#DBEAFE")); pr.setStroke(dp(c, 2), BLUE);
        GradientDrawable nm = new GradientDrawable(); nm.setCornerRadius(dp(c, radiusDp)); nm.setColor(fill); nm.setStroke(dp(c, 1.2f), line);
        sl.addState(new int[]{android.R.attr.state_pressed}, pr);
        sl.addState(new int[]{android.R.attr.state_selected}, pr);
        sl.addState(new int[]{}, nm);
        return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Color.argb(60, 37, 99, 235)), sl, null);
    }

    public static android.content.res.ColorStateList pressColors(int normal, int pressed) {
        return new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_pressed}, {android.R.attr.state_selected}, {}}, new int[]{pressed, pressed, normal});
    }

    /** Mengecil sedikit saat ditekan, kembali saat dilepas, plus getar halus. */
    public static void pressable(android.view.View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    break;
            }
            return false;
        });
    }

    /** Pasang umpan balik sentuh ke semua elemen yang bisa diketuk di dalam grup (kartu, baris, chip). */
    public static void polish(android.view.ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            android.view.View v = g.getChildAt(i);
            if (v.hasOnClickListeners() && !(v instanceof android.widget.EditText)) {
                pressable(v);
                android.graphics.drawable.Drawable b = v.getBackground();
                if (b instanceof GradientDrawable) {
                    v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Color.argb(60, 37, 99, 235)), b, null));
                } else if (b == null && v instanceof TextView) {
                    ((TextView) v).setTextColor(pressColors(((TextView) v).getCurrentTextColor(), BLUE));
                }
            }
            if (v instanceof android.view.ViewGroup) polish((android.view.ViewGroup) v);
        }
    }

    /** Teks dengan titik warna di depan (pengganti emoji bulat). */
    public static TextView dot(Context c, int color, String s, float sp, int textColor, boolean bold) {
        TextView t = text(c, s, sp, textColor, bold);
        GradientDrawable d = new GradientDrawable(); d.setShape(GradientDrawable.OVAL); d.setColor(color);
        int z = dp(c, 10); d.setSize(z, z);
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(d, null, null, null);
        t.setCompoundDrawablePadding(dp(c, 10));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(0, dp(c, 4), 0, dp(c, 4));
        return t;
    }

    /**
     * Kartu sinematik: foto adegan (zoom pelan ala film), gradasi gelap di bawah,
     * label kecil, kalimat utama bergaya serif, dan kalimat pendukung.
     */
    public static FrameLayout cinema(Context c, int img, String kicker, String quote, String sub, int hDp) {
        FrameLayout f = new FrameLayout(c);
        GradientDrawable clip = new GradientDrawable(); clip.setCornerRadius(dp(c, 22)); clip.setColor(NAVY);
        f.setBackground(clip);
        f.setClipToOutline(true);
        f.setElevation(dp(c, 3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, hDp));
        lp.setMargins(0, dp(c, 8), 0, dp(c, 4));
        f.setLayoutParams(lp);
        android.widget.ImageView iv = new android.widget.ImageView(c);
        iv.setImageResource(img);
        iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        android.animation.ValueAnimator kb = android.animation.ValueAnimator.ofFloat(1f, 1.12f);
        kb.setDuration(16000); kb.setRepeatMode(android.animation.ValueAnimator.REVERSE); kb.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        kb.addUpdateListener(a -> { float k = (float) a.getAnimatedValue(); iv.setScaleX(k); iv.setScaleY(k); });
        iv.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { kb.start(); }
            @Override public void onViewDetachedFromWindow(View v) { kb.cancel(); }
        });
        View shade = new View(c);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.argb(0, 0, 0, 0), Color.argb(40, 5, 10, 30), Color.argb(215, 5, 10, 30)}));
        f.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout col = column(c);
        int p = dp(c, 18);
        col.setPadding(p, p, p, p);
        if (kicker != null) {
            TextView k = text(c, kicker, 11, Color.parseColor("#BAE6FD"), true);
            k.setLetterSpacing(0.16f);
            col.addView(k);
        }
        TextView q = new TextView(c);
        q.setText("\u201C" + quote + "\u201D");
        q.setTextColor(Color.WHITE);
        q.setTextSize(TypedValue.COMPLEX_UNIT_SP, hDp >= 200 ? 22 : 18);
        q.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
        q.setLineSpacing(0, 1.12f);
        q.setShadowLayer(dp(c, 6), 0, dp(c, 1), Color.argb(160, 0, 0, 0));
        q.setPadding(0, dp(c, 4), 0, dp(c, 2));
        col.addView(q);
        if (sub != null) {
            TextView sv = text(c, sub, 13.5f, Color.argb(225, 255, 255, 255), false);
            sv.setShadowLayer(dp(c, 4), 0, 0, Color.argb(160, 0, 0, 0));
            col.addView(sv);
        }
        f.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        return f;
    }

    /** Animasi masuk bertahap untuk isi halaman (fade + geser naik). */
    public static void reveal(android.view.ViewGroup g) {
        polish(g);
        int n = Math.min(g.getChildCount(), 14);
        for (int i = 0; i < g.getChildCount(); i++) {
            android.view.View v = g.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(dp(c(v), 18));
            v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i, n) * 45L).setDuration(380)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
    }
    private static Context c(android.view.View v) { return v.getContext(); }

    public static TextView label(Context c, String s) {
        TextView t = text(c, s.toUpperCase(), 11, BLUE, true);
        t.setLetterSpacing(0.06f);
        t.setPadding(0, dp(c, 14), 0, dp(c, 4));
        return t;
    }

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static GradientDrawable stroke(Context c, int fill, int line) {
        GradientDrawable g = round(fill, dp(c, 16));
        g.setStroke(dp(c, 1.5f), line);
        return g;
    }

    public static GradientDrawable gradient(Context c, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{BLUE_D, BLUE, SKY});
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static LinearLayout.LayoutParams fullW(Context c, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, topDp);
        return lp;
    }

    public static Button button(Context c, String s, boolean primary) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(primary ? Color.WHITE : BLUE);
        android.graphics.drawable.Drawable base;
        if (primary) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Color.parseColor("#3B82F6"), BLUE, BLUE_D});
            g.setCornerRadius(dp(c, 16));
            base = g;
        } else {
            android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
            GradientDrawable pr = round(Color.parseColor("#CFE0FF"), dp(c, 16)); pr.setStroke(dp(c, 2), BLUE);
            sl.addState(new int[]{android.R.attr.state_pressed}, pr);
            sl.addState(new int[]{}, round(SOFT, dp(c, 16)));
            base = sl;
        }
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(primary ? Color.argb(70, 255, 255, 255) : Color.argb(40, 37, 99, 235)), base, null));
        b.setMinHeight(dp(c, 50));
        pressable(b);
        b.setStateListAnimator(null);
        b.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        b.setLayoutParams(fullW(c, 8));
        return b;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        GradientDrawable g = round(Color.WHITE, dp(c, 20));
        g.setStroke(dp(c, 1), Color.parseColor("#E6EDF8"));
        l.setBackground(g);
        l.setElevation(dp(c, 1.5f));
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        l.setLayoutParams(fullW(c, 12));
        return l;
    }

    public static LinearLayout blueCard(Context c) {
        LinearLayout l = column(c);
        l.setBackground(gradient(c, 20));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        l.setLayoutParams(fullW(c, 12));
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** Pilihan yang bisa dicentang, dengan judul dan keterangan. */
    public static LinearLayout option(Context c, String title, String sub, boolean on) {
        LinearLayout l = column(c);
        l.setBackground(stateBg(c, on ? Color.parseColor("#EFF5FF") : Color.WHITE, on ? BLUE : Color.parseColor("#DCE5F5"), 18));
        int p = dp(c, 14);
        l.setPadding(p, p, p, p);
        l.setLayoutParams(fullW(c, 8));
        TextView tt = text(c, (on ? "✓  " : "") + title, 15, on ? BLUE : NAVY, true);
        tt.setDuplicateParentStateEnabled(true);
        tt.setTextColor(pressColors(on ? BLUE : NAVY, BLUE));
        l.addView(tt);
        if (sub != null && !sub.isEmpty()) l.addView(text(c, sub, 13, MUTED, false));
        l.setClickable(true);
        pressable(l);
        return l;
    }

    /** Batang kemajuan sederhana. */
    public static FrameLayout bar(Context c, float frac, int color) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(round(Color.parseColor("#E3E9F7"), dp(c, 6)));
        View v = new View(c);
        v.setBackground(round(color, dp(c, 6)));
        f.addView(v);
        f.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 10)));
        final float fr = Math.max(0.02f, Math.min(1f, frac));
        f.post(() -> {
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int) (f.getWidth() * fr), FrameLayout.LayoutParams.MATCH_PARENT);
            v.setLayoutParams(lp);
        });
        return f;
    }

    public static String mins(long ms) {
        long m = ms / 60000;
        return m >= 60 ? (m / 60) + "j " + (m % 60) + "m" : m + " mnt";
    }

    /** Cincin persentase. */
    public static class Ring extends View {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), fg = new Paint(Paint.ANTI_ALIAS_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int value; private final String sub;
        public Ring(Context c, int value, String sub) {
            super(c);
            this.value = value; this.sub = sub;
            bg.setStyle(Paint.Style.STROKE); bg.setColor(Color.parseColor("#E3E9F7")); bg.setStrokeWidth(dp(c, 10));
            fg.setStyle(Paint.Style.STROKE); fg.setColor(BLUE); fg.setStrokeWidth(dp(c, 10)); fg.setStrokeCap(Paint.Cap.ROUND);
            tx.setColor(NAVY); tx.setTextAlign(Paint.Align.CENTER); tx.setFakeBoldText(true);
        }
        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight()), pad = dp(getContext(), 8);
            RectF r = new RectF(pad, pad, s - pad, s - pad);
            cv.drawArc(r, 0, 360, false, bg);
            cv.drawArc(r, -90, 3.6f * value, false, fg);
            tx.setTextSize(s * 0.24f); cv.drawText(value + "%", s / 2, s / 2 + s * 0.06f, tx);
            tx.setTextSize(s * 0.11f); tx.setFakeBoldText(false); tx.setColor(MUTED);
            cv.drawText(sub, s / 2, s / 2 + s * 0.22f, tx);
            tx.setFakeBoldText(true); tx.setColor(NAVY);
        }
    }

    /** Radar heksagon RIASEC. */
    public static class Radar extends View {
        private final Map<String, Integer> sc;
        private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG);
        public Radar(Context c, Map<String, Integer> sc) {
            super(c);
            this.sc = sc;
            grid.setStyle(Paint.Style.STROKE); grid.setColor(Color.parseColor("#DBE4F6")); grid.setStrokeWidth(dp(c, 1));
            fill.setColor(Color.argb(70, 37, 99, 235));
            line.setStyle(Paint.Style.STROKE); line.setColor(BLUE); line.setStrokeWidth(dp(c, 2));
            tx.setColor(BLUE); tx.setTextAlign(Paint.Align.CENTER); tx.setFakeBoldText(true); tx.setTextSize(dp(c, 13));
        }
        @Override protected void onDraw(Canvas cv) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, R = Math.min(cx, cy) - dp(getContext(), 22);
            String[] k = {"R", "I", "A", "S", "E", "C"};
            for (float f : new float[]{0.33f, 0.66f, 1f}) cv.drawPath(poly(cx, cy, R, null, f), grid);
            Path p = poly(cx, cy, R, k, 1f);
            cv.drawPath(p, fill); cv.drawPath(p, line);
            for (int i = 0; i < 6; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 3;
                cv.drawText(k[i], (float) (cx + Math.cos(a) * (R + dp(getContext(), 13))), (float) (cy + Math.sin(a) * (R + dp(getContext(), 13))) + dp(getContext(), 5), tx);
            }
        }
        private Path poly(float cx, float cy, float R, String[] k, float f) {
            Path p = new Path();
            for (int i = 0; i < 6; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 3;
                float v = k == null ? f : Math.max(0.08f, sc.get(k[i]) / 100f);
                float x = (float) (cx + Math.cos(a) * R * v), y = (float) (cy + Math.sin(a) * R * v);
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.close();
            return p;
        }
    }
}
