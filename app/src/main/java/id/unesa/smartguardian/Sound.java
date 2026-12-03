package id.unesa.smartguardian;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;

/** Musik latar meditasi (loop, fade in/out) dan lonceng penanda napas. Semua suara disintesis sendiri. */
public final class Sound {
    /** {id, judul, keterangan} */
    public static final String[][] TRACKS = {
            {"pad", "Napas Tenang", "Pad lembut yang mengembang tiap 10 detik"},
            {"bowl", "Mangkuk Bernyanyi", "Dengung mangkuk tibet yang menenangkan"},
            {"rain", "Hujan & Piano", "Rintik hujan dengan denting piano pelan"},
            {"nature", "Alam Pagi", "Angin, aliran sungai, dan kicau burung"},
            {"none", "Senyap", "Tanpa musik, hanya lonceng napas"}
    };

    public static int res(String id) {
        switch (id) {
            case "bowl": return R.raw.music_bowl;
            case "rain": return R.raw.music_rain;
            case "nature": return R.raw.music_nature;
            case "none": return 0;
            default: return R.raw.music_pad;
        }
    }

    public static String title(String id) { for (String[] t : TRACKS) if (t[0].equals(id)) return t[1]; return TRACKS[0][1]; }

    private final Context c;
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaPlayer mp;
    private SoundPool sp;
    private int fxIn, fxOut, fxEnd;
    private float vol = 0f;
    private String playing = "";

    public Sound(Context c) {
        this.c = c.getApplicationContext();
        AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        sp = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(aa).build();
        fxIn = sp.load(this.c, R.raw.fx_in, 1);
        fxOut = sp.load(this.c, R.raw.fx_out, 1);
        fxEnd = sp.load(this.c, R.raw.fx_end, 1);
    }

    public boolean isPlaying() { return mp != null && mp.isPlaying(); }
    public String current() { return playing; }

    /** Putar trek (loop) dengan fade-in 2 detik. */
    public void play(String id) {
        stopNow();
        int r = res(id);
        playing = id;
        if (r == 0) return;
        try {
            mp = MediaPlayer.create(c, r);
            if (mp == null) return;
            mp.setLooping(true);
            vol = 0f;
            mp.setVolume(0f, 0f);
            mp.start();
            fadeTo(0.85f, 2000);
        } catch (Exception ignored) { }
    }

    private void fadeTo(float target, long ms) {
        h.removeCallbacksAndMessages(null);
        final float start = vol;
        final long t0 = System.currentTimeMillis();
        Runnable r = new Runnable() {
            @Override public void run() {
                float k = Math.min(1f, (System.currentTimeMillis() - t0) / (float) ms);
                vol = start + (target - start) * k;
                if (mp != null) try { mp.setVolume(vol, vol); } catch (Exception ignored) { }
                if (k < 1f) h.postDelayed(this, 50);
                else if (target == 0f) stopNow();
            }
        };
        h.post(r);
    }

    /** Hentikan dengan fade-out. */
    public void stop() { if (mp != null) fadeTo(0f, 1500); }

    private void stopNow() {
        h.removeCallbacksAndMessages(null);
        if (mp != null) { try { mp.stop(); mp.release(); } catch (Exception ignored) { } }
        mp = null;
        playing = "";
    }

    public void inhale() { if (sp != null) sp.play(fxIn, 0.45f, 0.45f, 1, 0, 1f); }
    public void exhale() { if (sp != null) sp.play(fxOut, 0.4f, 0.4f, 1, 0, 1f); }
    public void end() { if (sp != null) sp.play(fxEnd, 0.6f, 0.6f, 1, 0, 1f); }

    public void release() {
        stopNow();
        if (sp != null) { sp.release(); sp = null; }
    }
}
