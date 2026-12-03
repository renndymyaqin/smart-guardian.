package id.unesa.smartguardian;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rencana harian, matriks Eisenhower, dan pembentukan habit baru.
 *
 * - Niat pagi: "Kamu mau apa hari ini?" + alasan + energi.
 * - Tugas digolongkan Penting/Mendesak (Eisenhower): Q1 kerjakan sekarang, Q2 jadwalkan,
 *   Q3 singkat/delegasikan, Q4 kurangi.
 * - Habit: rumus "Setelah [pemicu], aku akan [kebiasaan kecil]" (implementation intention),
 *   dilacak runtutan harinya menuju 66 hari (rata-rata pembentukan kebiasaan, Lally dkk., 2010).
 * - Saran habit dan teknik fokus disesuaikan dengan tipe minat RIASEC.
 */
public final class Planner {
    private Planner() {}

    public static final int HABIT_DAYS = 66;
    public static final int MAX_HABITS = 3;

    // ---------------- RIASEC → produktivitas harian ----------------
    /** {gaya produktif, teknik fokus, habit1|pemicu, habit2|pemicu, habit3|pemicu, habit4|pemicu} */
    static final Map<String, String[]> PROD = new java.util.HashMap<>();
    static {
        PROD.put("R", new String[]{"Belajar lewat praktik dan gerak",
                "Pomodoro 25 menit + 5 menit bergerak. Mulai dari tugas yang bisa langsung dikerjakan tangan.",
                "Rapikan meja 2 menit|sebelum mulai belajar", "Kerjakan 1 soal latihan atau praktik kecil|setelah pulang sekolah",
                "Olahraga ringan 10 menit|setelah bangun tidur", "Merakit atau memperbaiki sesuatu 15 menit|setelah tugas utama selesai"});
        PROD.put("I", new String[]{"Pemikir yang penasaran",
                "Deep work 45 menit tanpa notifikasi untuk satu topik. Tulis pertanyaan dulu sebelum mencari jawaban.",
                "Tulis 1 pertanyaan lalu cari jawabannya di buku|setelah makan siang", "Baca 10 halaman|sebelum tidur",
                "Rangkum materi jadi peta konsep|setelah pelajaran selesai", "Latihan soal 20 menit|setelah salat Asar atau istirahat sore"});
        PROD.put("A", new String[]{"Kreator yang butuh ruang berekspresi",
                "Time-boxing kreatif: 30 menit membuat, 5 menit menilai. Pakai musik instrumental tanpa lirik.",
                "Sketsa atau menulis bebas 10 menit|setelah bangun tidur", "Buat catatan visual dari pelajaran hari ini|setelah belajar",
                "Selesaikan satu karya kecil|sebelum membuka media sosial", "Dengarkan musik instrumental sambil belajar|saat mulai mengerjakan PR"});
        PROD.put("S", new String[]{"Penolong yang semangat bersama orang lain",
                "Belajar berpasangan atau minta teman jadi partner akuntabilitas. Jelaskan materi ke orang lain.",
                "Belajar bareng teman 20 menit|setelah pulang sekolah", "Jelaskan satu materi ke adik/teman|setelah belajar",
                "Bantu orang tua 10 menit|setelah makan malam", "Kirim satu pesan apresiasi|sebelum tidur"});
        PROD.put("E", new String[]{"Pemimpin yang suka target",
                "Tetapkan 3 target harian dengan tenggat jam, cek progres sore hari. Beri hadiah kecil saat tercapai.",
                "Tulis 3 target hari ini|setelah bangun tidur", "Cek progres target|setelah salat Magrib atau pukul 18.00",
                "Latihan bicara/presentasi 5 menit|setelah mandi sore", "Rencanakan satu kegiatan kelompok|setiap Jumat sore"});
        PROD.put("C", new String[]{"Perencana yang rapi dan teratur",
                "Blok jadwal: setiap tugas punya jam mulai dan selesai. Gunakan checklist dan centang yang selesai.",
                "Susun jadwal besok|setelah makan malam", "Centang checklist tugas|setiap selesai satu tugas",
                "Rapikan catatan pelajaran 10 menit|sebelum tidur", "Cek daftar tenggat tugas|setelah bangun tidur"});
    }

    public static String[] style(Context c) {
        List<String> r = Archetype.ranked(Store.riasec(c));
        return PROD.get(r.get(0));
    }

    /** Saran habit dari dua tipe minat tertinggi: {nama, pemicu, tipe}. */
    public static List<String[]> suggestions(Context c) {
        List<String> r = Archetype.ranked(Store.riasec(c));
        List<String[]> out = new ArrayList<>();
        for (int k = 0; k < 2; k++) {
            String[] p = PROD.get(r.get(k));
            for (int i = 2; i < p.length; i++) {
                String[] h = p[i].split("\\|");
                out.add(new String[]{h[0], h[1], r.get(k)});
            }
        }
        return out;
    }

    // ---------------- niat pagi ----------------
    public static JSONObject intention(Context c) {
        try { return new JSONObject(Store.p(c).getString("plan" + Store.today(), "{}")); } catch (Exception e) { return new JSONObject(); }
    }
    public static boolean hasIntention(Context c) { return intention(c).optString("goal").length() > 0; }
    public static void setIntention(Context c, String goal, String why, String energy) {
        try {
            JSONObject o = new JSONObject().put("goal", goal).put("why", why).put("energy", energy);
            Store.p(c).edit().putString("plan" + Store.today(), o.toString()).apply();
        } catch (Exception ignored) { }
    }

    // ---------------- tugas (Eisenhower) ----------------
    public static JSONArray tasks(Context c) {
        try { return new JSONArray(Store.p(c).getString("tasks", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    private static void saveTasks(Context c, JSONArray a) { Store.p(c).edit().putString("tasks", a.toString()).apply(); }

    public static int quadrant(JSONObject t) {
        boolean imp = t.optBoolean("imp"), urg = t.optBoolean("urg");
        return imp && urg ? 1 : imp ? 2 : urg ? 3 : 4;
    }
    public static final String[][] QUAD = {
            {}, {"Kerjakan sekarang", "Penting & mendesak"}, {"Jadwalkan", "Penting, tidak mendesak"},
            {"Singkat / minta bantuan", "Mendesak, kurang penting"}, {"Kurangi / hapus", "Tidak penting, tidak mendesak"}
    };

    public static void addTask(Context c, String title, boolean imp, boolean urg) {
        try {
            JSONArray a = tasks(c);
            a.put(new JSONObject().put("id", System.currentTimeMillis()).put("t", title).put("imp", imp).put("urg", urg).put("done", false).put("day", Store.today()));
            saveTasks(c, a);
        } catch (Exception ignored) { }
    }

    public static void toggleTask(Context c, long id) {
        JSONArray a = tasks(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t != null && t.optLong("id") == id) {
                try {
                    boolean d = !t.optBoolean("done");
                    t.put("done", d).put("doneDay", d ? Store.today() : "");
                    if (d) { Store.inc(c, "taskDone"); Store.addXp(c, quadrant(t) <= 2 ? 10 : 5); Store.log(c, "Tugas selesai: " + t.optString("t")); }
                } catch (Exception ignored) { }
            }
        }
        saveTasks(c, a);
    }

    public static void removeTask(Context c, long id) {
        JSONArray a = tasks(c), b = new JSONArray();
        for (int i = 0; i < a.length(); i++) { JSONObject t = a.optJSONObject(i); if (t != null && t.optLong("id") != id) b.put(t); }
        saveTasks(c, b);
    }

    /** Tugas yang belum selesai (plus yang selesai hari ini), urut Q1 → Q4. Yang selesai di hari lalu dibuang. */
    public static List<JSONObject> list(Context c, boolean openOnly) {
        JSONArray a = tasks(c);
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t == null) continue;
            boolean done = t.optBoolean("done");
            if (done && (openOnly || !Store.today().equals(t.optString("doneDay")))) continue;
            out.add(t);
        }
        out.sort((x, y) -> quadrant(x) - quadrant(y));
        return out;
    }

    // ---------------- habit ----------------
    public static JSONArray habits(Context c) {
        try { return new JSONArray(Store.p(c).getString("habits", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    public static boolean addHabit(Context c, String name, String cue) {
        JSONArray a = habits(c);
        if (a.length() >= MAX_HABITS) return false;
        try {
            a.put(new JSONObject().put("id", System.currentTimeMillis()).put("name", name).put("cue", cue).put("start", Store.today()));
            Store.p(c).edit().putString("habits", a.toString()).apply();
            Store.log(c, "Habit baru: setelah " + cue + ", aku akan " + name);
        } catch (Exception ignored) { }
        return true;
    }
    public static void removeHabit(Context c, long id) {
        JSONArray a = habits(c), b = new JSONArray();
        for (int i = 0; i < a.length(); i++) { JSONObject h = a.optJSONObject(i); if (h != null && h.optLong("id") != id) b.put(h); }
        Store.p(c).edit().putString("habits", b.toString()).apply();
    }

    private static String key(long id, String day) { return "hb" + day + "_" + id; }
    public static boolean doneOn(Context c, long id, String day) { return Store.p(c).getBoolean(key(id, day), false); }
    public static void toggleHabit(Context c, long id) {
        boolean d = !doneOn(c, id, Store.today());
        Store.p(c).edit().putBoolean(key(id, Store.today()), d).apply();
        if (d) { Store.inc(c, "habit"); Store.addXp(c, 8); }
    }

    /** Runtutan hari berturut-turut sampai hari ini (atau kemarin bila hari ini belum). */
    public static int streak(Context c, long id) {
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.US);
        if (!doneOn(c, id, f.format(cal.getTime()))) cal.add(Calendar.DAY_OF_YEAR, -1);
        int n = 0;
        while (n < 400 && doneOn(c, id, f.format(cal.getTime()))) { n++; cal.add(Calendar.DAY_OF_YEAR, -1); }
        return n;
    }

    /** Total hari habit dijalankan sejak dibuat. */
    public static int total(Context c, long id, String start) {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.US);
        Calendar cal = Calendar.getInstance();
        int n = 0;
        for (int i = 0; i < 400; i++) {
            String d = f.format(cal.getTime());
            if (doneOn(c, id, d)) n++;
            if (d.equals(start)) break;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return n;
    }

    public static boolean allHabitsToday(Context c) {
        JSONArray a = habits(c);
        if (a.length() == 0) return false;
        for (int i = 0; i < a.length(); i++) if (!doneOn(c, a.optJSONObject(i).optLong("id"), Store.today())) return false;
        return true;
    }

    @SuppressWarnings("unused") private static String now() { return new SimpleDateFormat("HH:mm", Locale.US).format(new Date()); }
}
