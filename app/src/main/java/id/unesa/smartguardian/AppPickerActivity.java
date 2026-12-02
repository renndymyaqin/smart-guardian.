package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppPickerActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = new ArrayList<>(pm.queryIntentActivities(main, 0));
        list.sort((a, c) -> String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(c.loadLabel(pm))));

        Set<String> chosen = Store.blocked(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout col = Ui.column(this);
        int p = Ui.dp(this, 18);
        col.setPadding(p, p, p, p);
        sv.addView(col);
        col.addView(Ui.text(this, "Pilih aplikasi pengganggu", 22, Ui.NAVY, true));
        col.addView(Ui.text(this, "Kamu sendiri yang menentukan. Telepon, pesan, dan aplikasi belajar sebaiknya tidak dipilih.", 13, Ui.MUTED, false));

        LinearLayout card = Ui.card(this);
        Set<String> seen = new HashSet<>();
        List<CheckBox> boxes = new ArrayList<>();
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            CheckBox cb = new CheckBox(this);
            cb.setText(ri.loadLabel(pm));
            cb.setTag(pkg);
            cb.setTextColor(Ui.NAVY);
            cb.setTextSize(15);
            cb.setChecked(chosen.contains(pkg));
            cb.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            boxes.add(cb);
            card.addView(cb);
        }
        col.addView(card);

        Button save = Ui.button(this, "Simpan pilihan", true);
        save.setOnClickListener(v -> {
            Set<String> s = new HashSet<>();
            for (CheckBox cb : boxes) if (cb.isChecked()) s.add((String) cb.getTag());
            Store.setBlocked(this, s);
            Store.log(this, s.size() + " aplikasi dipilih untuk dikendalikan");
            finish();
        });
        col.addView(save);
        setContentView(sv);
    }
}
