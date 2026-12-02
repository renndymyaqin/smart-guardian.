package id.unesa.smartguardian;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Active Calm: latihan napas 4-6 selama 60 detik. */
public class BreathActivity extends Activity {

    private final Handler h = new Handler(Looper.getMainLooper());
    private int left = 60;
    private TextView circle, info;
    private boolean inhale = true;
    private boolean done = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setBackgroundColor(Ui.BG);
        int p = Ui.dp(this, 24);
        col.setPadding(p, Ui.dp(this, 48), p, p);

        col.addView(Ui.text(this, "Active Calm", 24, Ui.NAVY, true));
        info = Ui.text(this, "Ikuti lingkaran: tarik napas 4 detik, hembuskan 6 detik.", 14, Ui.MUTED, false);
        info.setGravity(Gravity.CENTER);
        col.addView(info);

        FrameLayout box = new FrameLayout(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 280), Ui.dp(this, 300));
        blp.topMargin = Ui.dp(this, 24);
        box.setLayoutParams(blp);
        circle = Ui.text(this, "Tarik napas", 22, Color.WHITE, true);
        circle.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.parseColor("#3B82F6"), Color.parseColor("#1E3A8A")});
        g.setShape(GradientDrawable.OVAL);
        circle.setBackground(g);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(this, 210), Ui.dp(this, 210), Gravity.CENTER);
        box.addView(circle, clp);
        col.addView(box);

        Button stop = Ui.button(this, "Selesai lebih awal", false);
        stop.setOnClickListener(v -> finish());
        col.addView(stop);
        setContentView(col);
        tick();
    }

    private void tick() {
        if (left <= 0) {
            done = true;
            Store.inc(this, "breath");
            Store.log(this, "Latihan napas 1 menit selesai");
            circle.setText("Selesai");
            info.setText("Bagus. Usahamu berhenti sejenak adalah bukti kendali diri.");
            h.postDelayed(this::finish, 2500);
            return;
        }
        int phase = (60 - left) % 10;
        boolean nowIn = phase < 4;
        if (nowIn != inhale || left == 60) {
            inhale = nowIn;
            circle.animate().scaleX(inhale ? 1.25f : 0.85f).scaleY(inhale ? 1.25f : 0.85f).setDuration(inhale ? 4000 : 6000).start();
        }
        circle.setText((inhale ? "Tarik napas" : "Hembuskan") + "\n" + left + " dtk");
        left--;
        h.postDelayed(this::tick, 1000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
        if (!done) Store.log(this, "Latihan napas dihentikan lebih awal");
    }
}
