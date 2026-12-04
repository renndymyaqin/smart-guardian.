package id.unesa.smartguardian;

import android.app.Activity;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Menampilkan "Kenali monstermu" bila izin Akses Penggunaan baru diberikan setelah onboarding. */
public class MonsterActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
        c.addView(Ui.text(this, "Kenali monstermu", 26, Ui.NAVY, true));
        Monster.build(this, c, this::finish);
        sv.addView(c);
        setContentView(sv);
    }

    @Override public void onBackPressed() { finish(); }
}
