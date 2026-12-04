package id.unesa.smartguardian;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Locale;

/**
 * Pendeteksi jenis konten dan doomscrolling.
 *
 * Membaca TEKS yang tampil di layar aplikasi sosial (caption, tagar, judul, nama akun, komentar)
 * lalu menggolongkannya: POSITIF (edukasi, ibadah, olahraga, keterampilan…), NEGATIF
 * (kekerasan, drama, ujaran kasar, hoaks…) atau NETRAL. Konten DEWASA (18+) dan JUDI ONLINE
 * langsung diblokir. Teks hanya diolah di memori, tidak disimpan dan tidak dikirim.
 *
 * Doomscrolling = banyak geseran (swipe) dalam waktu singkat dengan konten yang mayoritas
 * tidak positif. Jika kontennya mayoritas positif, pemakaian dibiarkan.
 */
public final class ContentMonitor {
    private ContentMonitor() {}

    public static final int NEUTRAL = 0, POSITIVE = 1, NEGATIVE = 2, ADULT = 3, GAMBLING = 4;

    // ---------------- aplikasi yang dipantau ----------------
    private static final String[] FEED_APPS = {
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.ss.android.ugc.aweme", "com.ss.android.ugc.tiktok.lite",
            "com.instagram.android", "com.instagram.barcelona", "com.facebook.katana", "com.facebook.lite",
            "com.twitter.android", "com.google.android.youtube", "com.snapchat.android", "video.like",
            "com.reddit.frontpage", "com.kwai.video", "com.smile.gifmaker", "sg.bigo.live", "com.lemon.lvoverseas"
    };
    private static final String[] FILTER_ONLY = {
            "telegram", "org.thunderdog.challegram", "com.discord", "com.michatapp", "com.whatsapp", "jp.naver.line",
            "com.android.chrome", "org.mozilla", "com.sec.android.app.sbrowser", "com.opera", "com.ucmobile", "com.uc.browser",
            "com.brave.browser", "com.microsoft.emmx", "com.mi.globalbrowser", "com.vivo.browser", "com.heytap.browser",
            "com.duckduckgo", "com.kiwibrowser", "com.yandex.browser", "com.pinterest", "com.tumblr", "com.vk"
    };

    public static boolean isFeed(String pkg) {
        for (String p : FEED_APPS) if (pkg.startsWith(p)) return true;
        return false;
    }

    private static final String[] STRICT = {"com.twitter.android", "telegram", "org.thunderdog.challegram", "com.reddit.frontpage", "com.tumblr", "com.michatapp"};

    /** Aplikasi yang diblokir penuh saat Mode ketat aktif. */
    public static boolean isStrictApp(String pkg) {
        for (String p : STRICT) if (pkg.contains(p)) return true;
        return false;
    }

    // ---------------- browser: baca alamat situs ----------------
    public static final String[] URL_BAR_IDS = {
            "com.android.chrome:id/url_bar", "com.chrome.beta:id/url_bar", "com.brave.browser:id/url_bar",
            "com.microsoft.emmx:id/url_bar", "com.kiwibrowser.browser:id/url_bar", "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view", "org.mozilla.firefox:id/url_bar_title", "com.opera.browser:id/url_field",
            "com.opera.mini.native:id/url_field", "com.mi.globalbrowser:id/url", "com.UCMobile.intl:id/url", "com.duckduckgo.mobile.android:id/omnibarTextInput",
            "com.vivo.browser:id/search_text", "com.heytap.browser:id/url_bar"
    };
    private static final String[] BROWSERS = {"com.android.chrome", "com.chrome", "org.mozilla", "com.sec.android.app.sbrowser", "com.opera", "com.ucmobile",
            "com.uc.browser", "com.brave.browser", "com.microsoft.emmx", "com.mi.globalbrowser", "com.vivo.browser", "com.heytap.browser", "com.duckduckgo", "com.kiwibrowser"};
    public static boolean isBrowser(String pkg) { for (String b : BROWSERS) if (pkg.startsWith(b)) return true; return false; }

    private static final String[] ADULT_DOMAINS = {
            "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn", "spankbang", "eporner", "tube8", "porntrex", "txxx",
            "onlyfans", "fansly", "chaturbate", "stripchat", "bongacams", "cam4", "livejasmin", "myfreecams", "javhd", "javlibrary",
            "missav", "jable", "hanime", "nhentai", "rule34", "e-hentai", "hentaihaven", "bokep", "nonton-bokep", "simontok",
            "avtub", "indoxxi", "pemersatubangsa", "xxx", "porn", "nsfw", "erome", "motherless", "camwhores", "thisvid",
            "fapello", "coomer", "kemono", "f95zone", "18plus", "javhd", "javmost", "javguru"
    };
    private static final String[] STRICT_DOMAINS = {"x.com", "twitter.com", "t.co", "t.me", "telegram.org", "telegram.me", "reddit.com", "redd.it",
            "tumblr.com", "michat"};

    /** Ambil nama domain dari teks bilah alamat (dengan atau tanpa https://). */
    public static String host(String url) {
        String u = url.trim().toLowerCase(Locale.ROOT);
        int i = u.indexOf("://"); if (i >= 0) u = u.substring(i + 3);
        int j = u.indexOf('/'); if (j >= 0) u = u.substring(0, j);
        if (u.startsWith("www.")) u = u.substring(4);
        if (u.startsWith("m.")) u = u.substring(2);
        if (u.startsWith("mobile.")) u = u.substring(7);
        return u;
    }

    public static final int STRICT_SITE = 5, WEB_MEDIA = 6;

    /**
     * Versi web X/Telegram dan situs "penonton/pengunduh" media X. Di browser, video dewasa tidak bisa
     * dibedakan dari teksnya, jadi saat Kunci media aktif situs-situs ini diblokir (aplikasi X tetap
     * bisa dipakai karena di sana video layar penuh dikunci satu per satu).
     */
    private static final String[] WEB_MEDIA_HOSTS = {"x.com", "twitter.com", "t.co", "pic.twitter.com", "video.twimg.com", "pbs.twimg.com",
            "web.telegram.org", "t.me", "telegram.me", "nitter.net", "nitter.poast.org", "nitter.privacydev.net", "xcancel.com",
            "sotwe.com", "twstalker.com", "twitervid.com", "twittervid.com", "ssstwitter.com", "twdown.net", "savetwitter.net",
            "twittervideodownloader.com", "twsaver.com", "x-downloader.com", "snaptwitter.com", "twitsave.com", "tweeload.com",
            "redgifs.com", "imgchest.com"};

    /** Penilaian alamat situs: ADULT, STRICT_SITE (bila mode ketat), atau NEUTRAL. */
    public static int urlVerdict(String url, boolean strict) { return urlVerdict(url, strict, false); }

    public static int urlVerdict(String url, boolean strict, boolean mediaLock) {
        if (url == null || url.trim().isEmpty()) return NEUTRAL;
        String h = host(url);
        String full = url.toLowerCase(Locale.ROOT);
        for (String d : ADULT_DOMAINS) if (h.contains(d)) return ADULT;
        // kata kunci dewasa di alamat atau kolom pencarian (mis. google.com/search?q=bokep)
        String norm = normalize(full.replace('+', ' ').replace("%20", " ").replace('=', ' ').replace('&', ' ').replace('?', ' '), false);
        String leet = normalize(full.replace('+', ' ').replace('=', ' ').replace('&', ' ').replace('?', ' '), true);
        for (String w : ADULT_W) if (norm.contains(" " + w + " ") || leet.contains(" " + w + " ")) return ADULT;
        if (strict) for (String d : STRICT_DOMAINS) if (h.equals(d) || h.endsWith("." + d) || h.startsWith(d)) return STRICT_SITE;
        if (mediaLock) for (String d : WEB_MEDIA_HOSTS) if (h.equals(d) || h.endsWith("." + d) || h.startsWith(d + "/")) return WEB_MEDIA;
        if (mediaLock && (h.contains("nitter") || h.contains("twitter") && (h.contains("video") || h.contains("download") || h.contains("save")))) return WEB_MEDIA;
        return NEUTRAL;
    }

    public static boolean isFiltered(String pkg) {
        if (isFeed(pkg)) return true;
        for (String p : FILTER_ONLY) if (pkg.contains(p)) return true;
        return false;
    }

    // ---------------- kamus kata ----------------
    private static final String[] ADULT_W = {
            "bokep", "porn", "porno", "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn", "brazzers",
            "nsfw", "onlyfans", "fansly", "hentai", "rule34", "r18", "xxx", "jav", "sange", "colmek", "coli", "ngewe",
            "memek", "kontol", "toket", "ngentot", "entot", "bugil", "telanjang", "mesum", "bispak", "lendir", "vcs",
            "openbo", "nude", "nudes", "naked", "boobs", "pussy", "dick", "horny", "milf", "camgirl", "sexcam", "sextape",
            "pemersatubangsa", "pemersatu", "indo18", "viral18", "simontok", "avtub",
            "blowjob", "handjob", "cumshot", "creampie", "deepthroat", "squirt", "fingering", "masturbasi", "masturbate",
            "jilmek", "sepong", "ngocok", "crot", "ewean", "pentil", "desahan", "sex", "seks", "sexy", "fuck", "fucking",
            "hardcore", "threesome", "hotwife", "bdsm", "fetish", "lingerie", "topless", "bokepindo",
            "bokepviral", "indoviral", "viralindo", "skandal18", "vcsindo", "colmeks", "sangean", "horni", "angetin",
            "omek", "jav18", "xnxxx", "porno18", "pornoindo", "vcsan", "ewe", "ngocoks", "bokepin", "sangek", "binor", "pap18",
            "papnude", "nudeindo", "spillbokep", "videobokep", "linkbokep", "avbokep", "javindo", "nsfwindo", "colmekk"
    };
    private static final String[] ADULT_P = {
            "open bo", "video syur", "konten dewasa", "adult content", "link bokep", "link viral 18",
            "full video tanpa sensor", "tanpa sensor", "video panas", "vcs berbayar", "jual konten", "real sex", "porn video",
            "only fans", "sex video", "video sex", "video seks",
            // label konten sensitif bawaan X/Twitter, Reddit, Telegram, dll.
            "potentially sensitive", "sensitive content", "sensitive material", "sensitive media", "konten sensitif",
            "berpotensi sensitif", "media sensitif", "materi sensitif", "konten yang berpotensi", "content warning: adult",
            "nudity", "ketelanjangan", "graphic sexual", "konten seksual",
            "sexual content", "nsfw content", "mature content", "konten dewasa", "this profile may include",
            "profil ini mungkin", "link di bio", "link in bio 18", "full vid", "full video di", "cek bio", "dm for content",
            "jasa vcs", "open vcs", "pemersatu bangsa"
    };
    /** Sinyal kuat promosi konten dewasa (dicek juga versi leet: r1buan → ribuan). */
    private static final String[] PROMO_A = {
            "full durasi", "durasi full", "durasi penuh", "video lokal", "vip lokal", "konten lokal", "lokal viral", "viral lokal", "indo viral",
            "koleksi video", "video koleksi", "group collection", "grup koleksi", "akses ribuan", "ribuan video", "ratusan video", "video full",
            "full video", "no sensor", "tanpa sensor", "full no sensor", "link di bio", "cek bio", "video viral full", "uncensored", "leaked", "bocor"
    };
    /** Sinyal pendukung (cara jualan / tautan grup). */
    private static final String[] PROMO_B = {
            "t.me/", "telegram", "tele id", "bayar sekali", "sekali bayar", "permanen", "bergaransi", "garansi", "join", "vip", "dm aja",
            "dm for", "order", "harga", "100rb", "50rb", "25rb", "murah", "akses", "grup", "group", "channel"
    };

    private static final String[] GAMBLE_W = {
            "judol", "togel", "sbobet", "maxwin", "gacor", "slot88", "slot777", "pragmatic", "olympus", "mahjong ways",
            "toto4d", "4d", "bandarq", "dominoqq", "pkv", "jackpot"
    };
    private static final String[] GAMBLE_P = {
            "slot gacor", "situs slot", "link slot", "judi online", "judi bola", "rtp slot", "rtp live", "scatter hitam",
            "depo 5k", "depo 10k", "depo 20k", "depo 25k", "depo 50k", "wd lancar", "casino online", "kasino online",
            "bonus new member", "pola gacor", "jam gacor", "bandar togel", "situs judi", "taruhan bola"
    };
    private static final String[] NEG_W = {
            "gore", "mutilasi", "pembunuhan", "dibunuh", "sadis", "tawuran", "bacok", "begal", "berdarah", "bully",
            "perundungan", "hoaks", "hoax", "fitnah", "julid", "gosip", "ghibah", "drama", "prank", "flexing", "toxic",
            "cringe", "anjing", "bangsat", "goblok", "tolol", "bajingan", "kampret", "brengsek", "jancok", "asu", "babi",
            "sialan", "mampus", "rasis", "hina", "menghina", "nyinyir", "labrak", "ribut", "hujat", "cancel", "skandal",
            "selingkuh", "pelakor", "ngamuk", "kerusuhan", "bunuh", "kekerasan", "pamer", "haters", "spill", "aib", "war"
    };
    private static final String[] NEG_P = {
            "kecelakaan maut", "video viral kekerasan", "detik detik", "bikin emosi", "auto emosi", "adu jotos",
            "rich kid", "spill aib", "tanpa sensor"
    };
    private static final String[] POS_W = {
            "edukasi", "edukatif", "belajar", "pelajaran", "tutorial", "tips", "sains", "science", "matematika", "fisika",
            "kimia", "biologi", "sejarah", "geografi", "ekonomi", "english", "grammar", "vocabulary", "coding",
            "programming", "python", "javascript", "kajian", "ngaji", "dakwah", "tausiyah", "ceramah", "quran", "alquran",
            "hadis", "hadits", "sholawat", "doa", "motivasi", "inspirasi", "produktif", "produktivitas", "olahraga",
            "workout", "senam", "lari", "resep", "masak", "memasak", "fakta", "pengetahuan", "ilmu", "beasiswa", "karier",
            "karir", "literasi", "buku", "membaca", "teknologi", "robotik", "matkul", "kuliah", "sekolah", "ujian",
            "utbk", "snbt", "rumus", "latihan", "penjelasan", "explained", "learn", "learning", "study", "studytok",
            "booktok", "edutok", "diy", "kerajinan", "menggambar", "melukis", "gitar", "piano", "musik", "bahasa",
            "mindfulness", "meditasi", "bersyukur", "sedekah", "kebaikan", "relawan", "lingkungan", "sains", "riset",
            "penelitian", "museum", "budaya", "tradisi", "wisata", "alam", "hewan", "tanaman", "bercocok", "bisnis",
            "wirausaha", "umkm", "kesehatan", "gizi", "parenting", "skill", "keterampilan"
    };
    private static final String[] POS_P = {
            "growth mindset", "study with me", "how to", "cara membuat", "cara belajar", "life hack", "self improvement",
            "pengembangan diri", "kesehatan mental", "public speaking", "bahasa inggris", "bahasa arab", "tips belajar",
            "fun fact", "tahukah kamu", "did you know"
    };

    /** Hasil penggolongan satu tampilan layar. */
    public static final class Verdict {
        public int kind = NEUTRAL;
        public int pos, neg;
        public String reason = "";
    }

    /** Huruf kecil, tanda baca jadi spasi. leet=true juga mengubah angka penyamar (b0kep → bokep). */
    public static String normalize(String raw, boolean leet) {
        String s = raw.toLowerCase(Locale.ROOT);
        if (leet) s = s.replace('0', 'o').replace('3', 'e').replace('1', 'i').replace('4', 'a').replace('5', 's').replace('7', 't').replace('@', 'a').replace('$', 's');
        StringBuilder b = new StringBuilder(" ");
        for (char ch : s.toCharArray()) b.append(Character.isLetterOrDigit(ch) || ch == '+' ? ch : ' ');
        return b.append(' ').toString().replaceAll(" +", " ");
    }

    private static int count(String norm, String raw, String[] words, String[] phrases) {
        int n = 0;
        for (String w : words) if (norm.contains(" " + w + " ")) n++;
        for (String p : phrases) if (raw.contains(p) || norm.contains(" " + p + " ")) n++;
        return n;
    }

    /** Emoji yang hampir selalu dipakai akun/konten dewasa. */
    private static final String[] ADULT_EMOJI = {"\uD83D\uDD1E" /* 🔞 */, "\uD83C\uDF46\uD83D\uDCA6" /* 🍆💦 */, "\uD83C\uDF51\uD83D\uDCA6" /* 🍑💦 */, "\uD83D\uDC45\uD83D\uDCA6" /* 👅💦 */};

    /** Halaman pengaturan X yang membuka media sensitif tanpa peringatan. */
    public static boolean sensitiveSettings(String text) {
        return text.contains("media yang mungkin berisi konten sensitif") || text.contains("display media that may contain sensitive content")
                || text.contains("may contain sensitive content") || text.contains("tandai media yang anda posting sebagai")
                || (text.contains("konten yang anda lihat") && text.contains("sensitif")) || (text.contains("content you see") && text.contains("sensitive"));
    }

    private static final java.util.regex.Pattern VIEWER_CLASS = java.util.regex.Pattern.compile(
            "(?i).*(gallery|immersive|mediaviewer|imageviewer|photoviewer|videoplayer|videoviewer|fullscreen|fullscreenvideo|mediaactivity|lightbox|photoactivity|videoactivity|storyviewer).*");

    /** Layar video/foto layar penuh: dari nama kelas jendela, atau layar berteks sedikit yang berisi kontrol pemutar. */
    public static boolean isMediaViewer(String winClass, String text) {
        if (winClass != null && VIEWER_CLASS.matcher(winClass).matches()) return true;
        if (text == null || text.length() > 260) return false;
        boolean player = text.contains("jeda") || text.contains("putar") || text.contains("pause") || text.contains("play") || text.contains("bisukan") || text.contains("mute");
        boolean close = text.contains("tutup") || text.contains("close") || text.contains("kembali") || text.contains("navigate up");
        return player && close;
    }

    public static Verdict classify(String screenText) {
        Verdict v = new Verdict();
        if (screenText == null || screenText.trim().isEmpty()) return v;
        String raw = screenText.toLowerCase(Locale.ROOT);
        for (String em : ADULT_EMOJI) if (screenText.contains(em)) { v.kind = ADULT; v.reason = "Konten dewasa / 18+"; return v; }
        String norm = normalize(screenText, false);
        String leet = normalize(screenText, true);
        int adult = Math.max(count(norm, raw, ADULT_W, ADULT_P), count(leet, raw, ADULT_W, ADULT_P));
        int gamble = count(norm, raw, GAMBLE_W, GAMBLE_P);
        v.pos = count(norm, raw, POS_W, POS_P);
        v.neg = count(norm, raw, NEG_W, NEG_P);
        // "18+" / "21+" saja belum tentu dewasa (bisa soal umur); dihitung bila disertai kata pemicu
        if (adult == 0 && (raw.contains("18+") || raw.contains("21+") || raw.contains("18 +"))) {
            for (String w : new String[]{"video", "link", "konten", "full", "viral", "foto", "film dewasa", "khusus dewasa", "nsfw", "join", "grup", "channel"})
                if (norm.contains(" " + w + " ") || raw.contains(w)) { adult = 1; break; }
        }
        if (adult >= 1) { v.kind = ADULT; v.reason = "Konten dewasa / 18+"; return v; }
        // Pola promosi jualan video dewasa (sering tanpa kata vulgar): "akses ribuan video lokal full durasi, bayar sekali, t.me/…"
        int pa = 0, pb = 0;
        for (String k : PROMO_A) if (raw.contains(k) || leet.contains(" " + k + " ") || norm.contains(" " + k + " ")) pa++;
        for (String k : PROMO_B) if (raw.contains(k) || leet.contains(" " + k + " ")) pb++;
        if ((pa >= 2 && pb >= 1) || (pa >= 1 && pb >= 3)) { v.kind = ADULT; v.reason = "Promosi jualan konten dewasa"; return v; }
        if (gamble >= 2 || (gamble >= 1 && (raw.contains("slot") || raw.contains("depo") || raw.contains("judi")))) {
            v.kind = GAMBLING; v.reason = "Judi online"; return v;
        }
        if (v.pos >= 1 && v.pos > v.neg) v.kind = POSITIVE;
        else if (v.neg >= 1 && v.neg >= v.pos) v.kind = NEGATIVE;
        return v;
    }

    // ---------------- doomscrolling ----------------
    private static final class Swipe { long t; int kind; String pkg; Swipe(long t, int k, String p) { this.t = t; kind = k; pkg = p; } }
    private static final ArrayDeque<Swipe> swipes = new ArrayDeque<>();
    private static long lastSwipe = 0;
    private static int lastKind = NEUTRAL;
    private static String lastPkg = "";
    private static long lastKindAt = 0;

    /** Catat penggolongan terbaru (dipanggil saat layar berubah). */
    public static synchronized void seen(String pkg, int kind, long now) {
        lastPkg = pkg; lastKind = kind; lastKindAt = now;
    }

    /** Catat satu geseran feed. Geseran berdekatan (< 700 ms) dihitung satu. */
    public static synchronized boolean swipe(String pkg, int kind, long now) {
        if (now - lastSwipe < 700) return false;
        lastSwipe = now;
        swipes.add(new Swipe(now, kind, pkg));
        while (swipes.size() > 600) swipes.poll();
        return true;
    }

    /** {jumlah geseran, positif, negatif, netral} dalam jendela waktu terakhir. */
    public static synchronized int[] window(long now, long ms) {
        int n = 0, p = 0, ng = 0, ne = 0;
        Iterator<Swipe> it = swipes.descendingIterator();
        while (it.hasNext()) {
            Swipe s = it.next();
            if (now - s.t > ms) break;
            n++;
            if (s.kind == POSITIVE) p++; else if (s.kind == NEGATIVE) ng++; else ne++;
        }
        return new int[]{n, p, ng, ne};
    }

    public static synchronized void resetWindow() { swipes.clear(); }

    /**
     * Apakah aplikasi ini sedang dipakai untuk konten positif?
     * Dipakai penjaga: waktu menonton konten positif tidak memakan kuota dan tidak memicu pengingat.
     */
    public static synchronized boolean positiveNow(String pkg, long now) {
        if (!pkg.equals(lastPkg) || now - lastKindAt > 45_000L) return false;
        int[] w = window(now, 3 * 60_000L);
        if (w[0] >= 4) return w[1] * 2 >= w[0];     // mayoritas geseran terakhir positif
        return lastKind == POSITIVE;                 // menonton satu video/artikel positif
    }

    // ambang doomscrolling mengikuti jarak pengingat (step menit): step 1 → 15 geseran dalam 2 menit
    public static long windowMs(int step) { return 2L * step * 60_000L; }
    public static int minSwipes(int step) { return 15 * step; }
    public static long cooldownMs(int step) { return 90_000L * step; }
}
