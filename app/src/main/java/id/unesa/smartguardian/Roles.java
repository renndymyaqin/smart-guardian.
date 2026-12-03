package id.unesa.smartguardian;

import android.content.Context;

import java.util.Calendar;

/**
 * Akun per peran di perangkat ini: Pengguna (anak/murid), Orang tua, dan Guru.
 * Sesuai artikel: anak melihat seluruh datanya sendiri, sedangkan orang tua dan guru hanya
 * melihat tren teragregasi (tanpa isi jurnal, riwayat situs, atau isi chat).
 * PIN orang tua = PIN pendamping yang dipakai di Aturan pemakaian.
 */
public final class Roles {
    private Roles() {}
    public static final String USER = "user", PARENT = "parent", TEACHER = "teacher";

    public static String current(Context c) { return Store.p(c).getString("role", ""); }
    public static void login(Context c, String r) { Store.p(c).edit().putString("role", r).putLong("roleAt", System.currentTimeMillis()).apply(); Store.log(c, "Masuk sebagai " + label(r)); }
    public static void logout(Context c) { Store.log(c, "Keluar dari akun " + label(current(c))); Store.p(c).edit().putString("role", "").apply(); }

    public static String label(String r) { return PARENT.equals(r) ? "Orang tua" : TEACHER.equals(r) ? "Guru" : "Pengguna"; }

    public static String pin(Context c, String r) {
        if (PARENT.equals(r)) return Store.pin(c);
        if (TEACHER.equals(r)) return Store.p(c).getString("tPin", "");
        return Store.p(c).getString("uPin", "");
    }
    public static void setPin(Context c, String r, String v) {
        if (PARENT.equals(r)) Store.setPin(c, v);
        else Store.p(c).edit().putString(TEACHER.equals(r) ? "tPin" : "uPin", v).apply();
    }
    public static String name(Context c, String r) {
        if (USER.equals(r)) return Store.name(c);
        return Store.p(c).getString(PARENT.equals(r) ? "pName" : "tName", "");
    }
    public static void setName(Context c, String r, String v) {
        if (USER.equals(r)) Store.setName(c, v);
        else Store.p(c).edit().putString(PARENT.equals(r) ? "pName" : "tName", v).apply();
    }
    public static boolean registered(Context c, String r) { return USER.equals(r) ? Store.onboarded(c) : !pin(c, r).isEmpty() && !name(c, r).isEmpty(); }

    // ---------- pesan & tantangan untuk anak ----------
    public static String message(Context c, String r) { return Store.p(c).getString("msg_" + r, ""); }
    public static void setMessage(Context c, String r, String v) { Store.p(c).edit().putString("msg_" + r, v).putLong("msgAt_" + r, System.currentTimeMillis()).apply(); }
    public static String classChallenge(Context c) { return Store.p(c).getString("classCh", ""); }
    public static void setClassChallenge(Context c, String v) { Store.p(c).edit().putString("classCh", v).apply(); }

    // ---------- jam belajar yang ditetapkan guru ----------
    public static boolean studyOn(Context c) { return Store.p(c).getBoolean("studyOn", false); }
    public static int studyFrom(Context c) { return Store.p(c).getInt("studyFrom", 7); }
    public static int studyTo(Context c) { return Store.p(c).getInt("studyTo", 14); }
    public static boolean studyDays(int dow) { return dow >= Calendar.MONDAY && dow <= Calendar.FRIDAY; }
    public static void setStudy(Context c, boolean on, int from, int to) { Store.p(c).edit().putBoolean("studyOn", on).putInt("studyFrom", from).putInt("studyTo", to).apply(); }
    public static boolean studyNow(Context c) {
        if (!studyOn(c)) return false;
        Calendar k = Calendar.getInstance(); int h = k.get(Calendar.HOUR_OF_DAY);
        return studyDays(k.get(Calendar.DAY_OF_WEEK)) && h >= studyFrom(c) && h < studyTo(c);
    }
    public static String studyText(Context c) { return String.format(java.util.Locale.US, "%02d.00–%02d.00, Senin–Jumat", studyFrom(c), studyTo(c)); }
}
