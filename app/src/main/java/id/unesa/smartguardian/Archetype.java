package id.unesa.smartguardian;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Menentukan curiosity archetype dari skor RIASEC. */
public final class Archetype {
    private Archetype() {}

    static final Map<String, String[]> T = new java.util.HashMap<>();
    static {
        T.put("R", new String[]{"Builder", "Practical", "Builders & Makers", "Rakit sesuatu dari barang bekas selama 45 menit"});
        T.put("I", new String[]{"Investigator", "Analytical", "Thinkers & Explorers", "Cari jawaban satu pertanyaan sains dari buku, bukan video"});
        T.put("A", new String[]{"Creator", "Creative", "Creators & Designers", "Gambar atau tulis cerita pendek tanpa layar"});
        T.put("S", new String[]{"Helper", "Empathic", "Helpers & Teammates", "Bantu satu teman atau keluarga dengan tugasnya"});
        T.put("E", new String[]{"Leader", "Bold", "Leaders & Initiators", "Rencanakan kegiatan kecil bersama teman"});
        T.put("C", new String[]{"Organizer", "Structured", "Organizers & Planners", "Rapikan jadwal belajar seminggu di kertas"});
    }

    public static List<String> ranked(Map<String, Integer> sc) {
        List<String> k = new ArrayList<>(sc.keySet());
        k.sort((a, b) -> sc.get(b) - sc.get(a));
        return k;
    }

    /** [nama archetype, deskripsi] */
    public static String[] of(Map<String, Integer> sc) {
        List<String> r = ranked(sc);
        String a = r.get(0), b = r.get(1);
        String name = "The " + T.get(b)[1] + " " + T.get(a)[0];
        String desc = "Minat terkuatmu: " + T.get(a)[2] + " (" + sc.get(a) + "%) dan " + T.get(b)[2] + " (" + sc.get(b) + "%). "
                + "Waktu layarmu bisa dialihkan ke kegiatan yang benar-benar kamu sukai.";
        return new String[]{name, desc};
    }

    public static String offlineQuest(Map<String, Integer> sc) { return T.get(ranked(sc).get(0))[3]; }
}
