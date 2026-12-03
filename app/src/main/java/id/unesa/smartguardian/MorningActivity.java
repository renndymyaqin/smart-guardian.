package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Pop-up jurnal pagi di tengah layar, muncul sekali sehari saat aplikasi/HP dipakai pertama kali di pagi hari. */
public class MorningActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#D90B1F4D"));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        FrameLayout center = new FrameLayout(this);
        int m = Ui.dp(this, 18);
        center.setPadding(m, Ui.dp(this, 36), m, Ui.dp(this, 36));
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 26)));
        int p = Ui.dp(this, 20);
        card.setPadding(p, p, p, p);
        int w = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * m, Ui.dp(this, 440));
        center.addView(card, new FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        sv.addView(center);
        root.addView(sv);
        setContentView(root);

        card.addView(Ui.cinema(this, R.drawable.cine_fajar, "HARI BARU, LEMBAR BARU", "Hari ini belum tertulis. Kamu yang memegang penanya.", null, 190));
        MorningJournal.form(this, card, this::finish);
        TextView later = Ui.text(this, "Nanti saja (ingatkan 1 jam lagi)", 13.5f, Ui.MUTED, true);
        later.setGravity(Gravity.CENTER);
        later.setPadding(0, Ui.dp(this, 14), 0, 0);
        later.setOnClickListener(v -> { Store.snoozeMorning(this, 60 * 60_000L); finish(); });
        card.addView(later);
        card.setScaleX(0.92f); card.setScaleY(0.92f); card.setAlpha(0f);
        card.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260).start();
    }

    @Override
    public void onBackPressed() { Store.snoozeMorning(this, 60 * 60_000L); super.onBackPressed(); }

    static void open(Context c) {
        c.startActivity(new Intent(c, MorningActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
