package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Jurnal + Teman Cerita: pengguna menulis bebas, lalu ditanggapi sesuai kondisinya
 * (sedih, cemas, lelah, kesal, kesepian, kecewa, senang, atau butuh bantuan segera).
 * Analisis pola pikir hanya ditampilkan bila suasananya tidak sedang berat.
 */
public class JournalActivity extends Activity {

    static final String[] PROMPTS = {
            "Apa yang sedang kamu rasakan sekarang? Tulis apa saja, tidak ada yang salah.",
            "Ceritakan harimu. Hal baik, hal buruk, semuanya boleh.",
            "Apa yang sedang paling banyak ada di pikiranmu?",
            "Kalau hari ini bisa diceritakan dalam beberapa kalimat, seperti apa?"
    };
    static final String[] MOODS = {"Senang", "Tenang", "Netral", "Lelah", "Khawatir", "Sedih", "Frustrasi"};
    private static final int ROSE = Color.parseColor("#BE123C");

    private String mood;
    private ScrollView sv;
    private LinearLayout chatList, quick;
    private EditText input;
    private Button send;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<String> userTurns = new ArrayList<>();
    private TemanCerita.Reading state;
    private int turn = 0;
    private boolean safetyShown = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        mood = getIntent().getStringExtra("mood");
        String seed = getIntent().getStringExtra("seed");
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
        if (seed != null && !seed.trim().isEmpty()) { chat(); userSays(seed.trim()); }
        else write("");
    }

    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }

    // ------------------------------------------------------------------ layar 1: tulis

    private void write(String draft) {
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.addView(Ui.hero(this, "Jurnal & Teman Cerita",
                "Tulis apa adanya, termasuk hal yang menyedihkan. Teman Cerita akan menanggapi sesuai keadaanmu. Tersimpan hanya di HP ini.", R.drawable.il_journal, true));
        c.addView(Ui.label(this, "Perasaanmu sekarang"));
        LinearLayout mr = Ui.row(this), mr2 = Ui.row(this), mr3 = Ui.row(this);
        mr.setGravity(Gravity.START);
        for (int i = 0; i < MOODS.length; i++) {
            String m = MOODS[i];
            TextView chip = Ui.text(this, m, 13, m.equals(mood) ? Color.WHITE : Ui.BLUE, true);
            chip.setBackground(Ui.round(m.equals(mood) ? Ui.BLUE : Ui.SOFT, Ui.dp(this, 16)));
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 4), Ui.dp(this, 6), 0);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> { mood = m; write(currentText()); });
            (i < 3 ? mr : i < 6 ? mr2 : mr3).addView(chip);
        }
        c.addView(mr);
        c.addView(mr2);
        c.addView(mr3);
        c.addView(Ui.label(this, "Pertanyaan pemantik"));
        c.addView(Ui.text(this, PROMPTS[new Random().nextInt(PROMPTS.length)], 15.5f, Ui.NAVY, true));
        EditText e = new EditText(this);
        e.setTag("jt");
        e.setMinLines(5);
        e.setGravity(Gravity.TOP);
        e.setHint("Tulis bebas… misalnya: hari ini aku sedih karena nilaiku jelek dan aku malu sama teman-teman.");
        e.setBackground(Ui.stroke(this, Color.WHITE, Color.parseColor("#DCE5F5")));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        e.setText(draft);
        e.setLayoutParams(Ui.fullW(this, 8));
        c.addView(e);
        Button go = Ui.button(this, "Ceritakan ke Teman Cerita", true);
        go.setOnClickListener(v -> {
            String t = e.getText().toString().trim();
            if (t.length() < 3) { e.setError("Tulis sedikit saja dulu"); return; }
            chat();
            userSays(t);
        });
        c.addView(go);
        TextView note = Ui.text(this, "Teman Cerita berjalan di HP ini tanpa internet. Orang tua dan guru tidak bisa membaca tulisanmu. Teman Cerita bukan psikolog, tapi akan menunjukkan ke mana minta bantuan bila kamu membutuhkannya.", 12, Ui.MUTED, false);
        note.setPadding(0, Ui.dp(this, 12), 0, 0);
        c.addView(note);
        sv.removeAllViews();
        sv.addView(c);
    }

    private String currentText() {
        EditText e = sv.findViewWithTag("jt");
        return e == null ? "" : e.getText().toString();
    }

    // ------------------------------------------------------------------ layar 2: percakapan

    private void chat() {
        LinearLayout root = Ui.column(this);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 20), p, Ui.dp(this, 24));
        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView av = Ui.text(this, "♡", 22, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.round(Ui.BLUE, Ui.dp(this, 22)));
        head.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        LinearLayout hc = Ui.column(this);
        hc.setPadding(Ui.dp(this, 12), 0, 0, 0);
        hc.addView(Ui.text(this, "Teman Cerita", 18, Ui.NAVY, true));
        hc.addView(Ui.text(this, "mendengarkan · privat di HP ini", 12, Ui.MUTED, false));
        head.addView(hc);
        root.addView(head);

        chatList = Ui.column(this);
        chatList.setPadding(0, Ui.dp(this, 12), 0, 0);
        root.addView(chatList);

        HorizontalScrollView qs = new HorizontalScrollView(this);
        qs.setHorizontalScrollBarEnabled(false);
        quick = Ui.row(this);
        qs.addView(quick);
        root.addView(qs);

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        input = new EditText(this);
        input.setHint("Tulis balasanmu…");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMaxLines(4);
        input.setBackground(Ui.stroke(this, Color.WHITE, Color.parseColor("#DCE5F5")));
        input.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        bar.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        send = Ui.button(this, "Kirim", true);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sl.leftMargin = Ui.dp(this, 8);
        send.setLayoutParams(sl);
        send.setOnClickListener(v -> {
            String t = input.getText().toString().trim();
            if (t.isEmpty()) return;
            input.setText("");
            userSays(t);
        });
        bar.addView(send);
        LinearLayout.LayoutParams bl = Ui.fullW(this, 10);
        root.addView(bar, bl);

        Button done = Ui.button(this, "Selesai bercerita", false);
        done.setOnClickListener(v -> finishStory());
        root.addView(done);

        sv.removeAllViews();
        sv.addView(root);
    }

    private void userSays(String t) {
        userTurns.add(t);
        bubble(t, true);
        quick.removeAllViews();
        hideKeyboard();
        TemanCerita.Reading r = TemanCerita.read(t, turn == 0 ? mood : null);
        // kondisi berat/keselamatan tetap dipegang; balasan singkat netral tidak menghapusnya
        if (state == null || r.cond.safety() || state.cond == TemanCerita.Cond.NETRAL) state = r;
        else if (state.cond.safety()) { /* tetap di jalur keselamatan */ }
        else if (r.cond.heavy()) state = r;
        else {
            state.plan = r.plan;
            state.need = r.need;
            state.act = r.act;
            state.raw = r.raw;
            state.moodOnly = state.moodOnly && r.moodOnly;
            if (!r.echo.isEmpty()) state.echo = r.echo;
        }
        final TemanCerita.Reading cur = state;
        final int myTurn = turn;
        TextView typing = Ui.text(this, "Teman Cerita sedang menulis…", 12.5f, Ui.MUTED, false);
        typing.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), 0, Ui.dp(this, 6));
        chatList.addView(typing);
        scrollDown();
        send.setEnabled(false);
        h.postDelayed(() -> {
            chatList.removeView(typing);
            String msg = TemanCerita.reply(cur, myTurn, Store.name(this), TemanCerita.heavyThisWeek(this));
            bubble(msg, false);
            actions(cur, myTurn);
            for (String q : TemanCerita.quickReplies(cur, myTurn)) quickChip(q);
            send.setEnabled(true);
            scrollDown();
        }, 900 + Math.min(1600, t.length() * 8L));
        turn++;
    }

    private void bubble(String s, boolean me) {
        TextView tv = Ui.text(this, s, 15, me ? Color.WHITE : Ui.NAVY, false);
        tv.setLineSpacing(0, 1.15f);
        int ph = Ui.dp(this, 14), pv = Ui.dp(this, 10);
        tv.setPadding(ph, pv, ph, pv);
        tv.setBackground(Ui.round(me ? Ui.BLUE : Color.WHITE, Ui.dp(this, 18)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = me ? Gravity.END : Gravity.START;
        lp.topMargin = Ui.dp(this, 8);
        if (me) lp.leftMargin = Ui.dp(this, 48); else lp.rightMargin = Ui.dp(this, 32);
        tv.setLayoutParams(lp);
        tv.setAlpha(0f);
        chatList.addView(tv);
        tv.animate().alpha(1f).setDuration(260).start();
    }

    private void quickChip(String q) {
        TextView chip = Ui.text(this, q, 13, Ui.BLUE, true);
        chip.setBackground(Ui.stroke(this, Color.WHITE, Ui.BLUE));
        chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 10), Ui.dp(this, 8), 0);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            if (q.startsWith("Sudah")) { finishStory(); return; }
            userSays(q);
        });
        Ui.pressable(chip);
        quick.addView(chip);
    }

    /** Kartu tindakan sesuai kondisi. */
    private void actions(TemanCerita.Reading r, int myTurn) {
        if (r.cond.safety() || r.cond == TemanCerita.Cond.PERUNDUNGAN) {
            if (safetyShown && r.cond != TemanCerita.Cond.PERUNDUNGAN) return;
            safetyShown = true;
            LinearLayout k = Ui.card(this);
            k.setBackground(Ui.stroke(this, Color.parseColor("#FFF1F2"), Color.parseColor("#FECDD3")));
            k.addView(Ui.text(this, r.cond == TemanCerita.Cond.KRISIS ? "Kamu tidak sendirian" : "Kamu berhak merasa aman", 16, ROSE, true));
            for (String s : TemanCerita.resources(r.cond)) k.addView(Ui.dot(this, ROSE, s, 13, Ui.NAVY, false));
            Button call = Ui.button(this, "Telepon 119, lalu tekan 8", true);
            call.setOnClickListener(v -> dial("119"));
            k.addView(call);
            Button web = Ui.button(this, "Buka healing119.id (chat/telepon)", false);
            web.setOnClickListener(v -> open("https://healing119.id"));
            k.addView(web);
            if (r.cond == TemanCerita.Cond.KEKERASAN || r.cond == TemanCerita.Cond.PERUNDUNGAN) {
                Button sapa = Ui.button(this, "Telepon SAPA 129", false);
                sapa.setOnClickListener(v -> dial("129"));
                k.addView(sapa);
            }
            Button msg = Ui.button(this, "Kirim pesan ke orang yang kupercaya", false);
            msg.setOnClickListener(v -> share(r.cond == TemanCerita.Cond.KRISIS
                    ? "Aku lagi nggak baik-baik saja. Bisa temani aku atau telepon aku sekarang?"
                    : "Aku butuh bantuan dan ingin cerita sesuatu yang penting. Bisa kita bicara sekarang?"));
            k.addView(msg);
            if (r.cond == TemanCerita.Cond.KRISIS) {
                Button sos = Ui.button(this, "Darurat 112", false);
                sos.setOnClickListener(v -> dial("112"));
                k.addView(sos);
            }
            addCard(k);
            Store.log(this, "Teman Cerita menampilkan kontak bantuan");
            return;
        }
        if (myTurn != 1 || "DENGAR".equals(r.need)) return;
        LinearLayout k = Ui.card(this);
        switch (r.cond) {
            case SEDIH: case CEMAS: case MARAH: case LELAH:
                Button b = Ui.button(this, "Tarik napas bersama 1 menit", true);
                b.setOnClickListener(v -> MeditationActivity.open(this, false));
                k.addView(b);
                break;
            case SEPI:
                Button s = Ui.button(this, "Kirim sapaan ke seseorang", true);
                s.setOnClickListener(v -> share("Hai, lagi apa? Kangen ngobrol nih."));
                k.addView(s);
                break;
            case GAGAL:
                Button g = Ui.button(this, "Pecah jadi satu langkah kecil", true);
                g.setOnClickListener(v -> { Planner.addTask(this, "Satu langkah kecil: tanya/perbaiki satu bagian", true, false); g.setText("✓ Ditambahkan ke daftar tugas"); g.setEnabled(false); });
                k.addView(g);
                break;
            default:
                return;
        }
        addCard(k);
    }

    private void addCard(View k) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        lp.rightMargin = Ui.dp(this, 32);
        k.setLayoutParams(lp);
        chatList.addView(k);
    }

    private void dial(String n) {
        try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + n))); } catch (Exception ignored) {}
    }

    private void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }

    private void share(String text) {
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        try { startActivity(Intent.createChooser(i, "Kirim ke…")); } catch (Exception ignored) {}
    }

    private void scrollDown() { sv.post(() -> sv.fullScroll(View.FOCUS_DOWN)); }

    private void hideKeyboard() {
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (im != null && input != null) im.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }

    // ------------------------------------------------------------------ penutup

    private void finishStory() {
        if (userTurns.isEmpty()) { finish(); return; }
        String text = String.join("\n", userTurns);
        TemanCerita.Reading r = state == null ? TemanCerita.read(text, mood) : state;
        boolean heavy = r.cond.heavy();
        GrowthMindset.Result g = GrowthMindset.analyze(text);
        Store.addJournal(this, mood == null ? r.cond.label : mood, text, g, r.cond.name(), heavy);
        Store.inc(this, "journal");
        if (!heavy) {
            if (g.label.equals("Bertumbuh")) Store.mindsetAnswer(this, true);
            else if (g.label.equals("Cenderung tetap")) Store.mindsetAnswer(this, false);
        }
        Store.log(this, "Jurnal disimpan");

        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
        c.addView(Ui.text(this, "Terima kasih sudah bercerita", 24, Ui.NAVY, true));
        LinearLayout head = Ui.blueCard(this);
        head.addView(Ui.text(this, "YANG KAMU RASAKAN HARI INI", 11, Color.parseColor("#BAE6FD"), true));
        head.addView(Ui.text(this, r.cond.label, 28, Color.WHITE, true));
        head.addView(Ui.text(this, heavy
                ? "Perasaan ini valid. Menuliskannya adalah cara merawat diri. Tulisanmu tersimpan hanya di HP ini."
                : "Tulisanmu tersimpan hanya di HP ini. Terus jaga kebiasaan menulis ini.", 14, Color.parseColor("#DBEAFE"), false));
        c.addView(head);
        c.addView(Ui.cinema(this, heavy ? R.drawable.cine_fajar : R.drawable.cine_tunas,
                heavy ? "PELAN-PELAN SAJA" : "TERUS TUMBUH",
                heavy ? "Hari yang berat tidak membuatmu kurang berharga." : "Kata-katamu hari ini adalah benih untuk dirimu besok.",
                heavy ? "Besok adalah halaman baru." : "Simpan kebiasaan menulis ini.", 180));
        if (heavy) {
            LinearLayout k = Ui.card(this);
            k.addView(Ui.text(this, "Kalau rasa berat ini terus ada", 15, Ui.NAVY, true));
            k.addView(Ui.text(this, "Ceritakan ke orang yang kamu percaya: orang tua, guru BK, atau teman dekat. Kamu juga bisa menghubungi Healing119 (119 ekstensi 8) yang gratis dan buka 24 jam.", 13.5f, Ui.MUTED, false));
            c.addView(k);
        } else if (!g.growth.isEmpty() || !g.fixed.isEmpty()) {
            LinearLayout sc = Ui.card(this);
            sc.addView(Ui.text(this, "Sisi bertumbuh dari tulisanmu: " + g.label, 15, Ui.NAVY, true));
            sc.addView(Ui.bar(this, (g.score + 100) / 200f, g.score >= 40 ? Ui.OK : g.score > -40 ? Ui.AMBER : Ui.WARN));
            if (!g.growth.isEmpty()) sc.addView(Ui.text(this, "Kata bertumbuh: “" + String.join("”, “", g.growth) + "”", 13.5f, Ui.OK, false));
            for (String s : g.reframes) sc.addView(Ui.text(this, "→ " + s, 13.5f, Ui.BLUE, true));
            c.addView(sc);
        }
        Button home = Ui.button(this, "Selesai", true);
        home.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        c.addView(home);
        if (heavy) {
            Button med = Ui.button(this, "Tenangkan diri di ruang meditasi", false);
            med.setOnClickListener(v -> { MeditationActivity.open(this, false); finish(); });
            c.addView(med);
        }
        sv.removeAllViews();
        sv.addView(c);
        sv.scrollTo(0, 0);
    }
}
