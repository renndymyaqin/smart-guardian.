package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

/** Layar pembuka: logo, sapaan, lalu ke pendaftaran / beranda (+ pop-up jurnal pagi). */
public class SplashActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        LinearLayout root = Ui.column(this);
        root.setGravity(Gravity.CENTER);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#0B1F4D"), Color.parseColor("#1E3A8A"), Color.parseColor("#2563EB")}));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        int s = Ui.dp(this, 112);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        logo.setLayoutParams(lp);
        root.addView(logo);

        TextView name = Ui.text(this, "Smart Guardian", 30, Color.WHITE, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dp(this, 18), 0, 0);
        root.addView(name);
        TextView tag = Ui.text(this, "Teman fokus & kesadaran digitalmu", 15, Color.parseColor("#BAE6FD"), false);
        tag.setGravity(Gravity.CENTER);
        root.addView(tag);

        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String sapa = h < 11 ? "Selamat pagi" : h < 15 ? "Selamat siang" : h < 18 ? "Selamat sore" : "Selamat malam";
        TextView hi = Ui.text(this, Store.onboarded(this) ? sapa + ", " + Store.name(this) + " 👋" : "Mari mengenal dirimu dulu", 16, Color.WHITE, true);
        hi.setGravity(Gravity.CENTER);
        hi.setPadding(0, Ui.dp(this, 36), 0, 0);
        root.addView(hi);
        TextView q = Ui.text(this, "“" + GrowthMindset.MINDSET_CARDS[(int) (Math.random() * GrowthMindset.MINDSET_CARDS.length)] + "”", 13.5f, Color.parseColor("#DBEAFE"), false);
        q.setGravity(Gravity.CENTER);
        int pd = Ui.dp(this, 40);
        q.setPadding(pd, Ui.dp(this, 10), pd, 0);
        root.addView(q);
        setContentView(root);

        logo.setScaleX(0.6f); logo.setScaleY(0.6f); logo.setAlpha(0f);
        logo.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(700).start();
        for (TextView t : new TextView[]{name, tag, hi, q}) { t.setAlpha(0f); t.setTranslationY(Ui.dp(this, 14)); }
        long d = 350;
        for (TextView t : new TextView[]{name, tag, hi, q}) { t.animate().alpha(1f).translationY(0).setStartDelay(d).setDuration(450).start(); d += 180; }

        new Handler(Looper.getMainLooper()).postDelayed(this::go, 2200);
    }

    private void go() {
        if (isFinishing()) return;
        if (!Store.onboarded(this)) {
            startActivity(new Intent(this, OnboardingActivity.class));
        } else {
            startActivity(new Intent(this, MainActivity.class));
            if (Store.shouldAskMorning(this)) startActivity(new Intent(this, MorningActivity.class));
        }
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
