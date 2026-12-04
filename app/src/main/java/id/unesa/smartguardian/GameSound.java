package id.unesa.smartguardian;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

import java.util.HashMap;
import java.util.Map;

/** Musik latar chiptune dan efek suara game (disintesis sendiri, bebas hak cipta). */
public final class GameSound {
    private GameSound() {}

    private static SoundPool sp;
    private static final Map<String, Integer> ids = new HashMap<>();
    private static MediaPlayer bgm;
    private static int bgmRes;

    public static boolean on(Context c) { return Store.p(c).getBoolean("gSound", true); }

    public static void setOn(Context c, boolean v) {
        Store.p(c).edit().putBoolean("gSound", v).apply();
        if (!v) pauseBgm(); else if (bgmRes != 0) music(c, bgmRes);
    }

    public static void init(Context c) {
        if (sp != null) return;
        AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        sp = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(aa).build();
        Object[][] fx = {{"jump", R.raw.sfx_jump}, {"star", R.raw.sfx_star}, {"spring", R.raw.sfx_spring}, {"shield", R.raw.sfx_shield},
                {"hit", R.raw.sfx_hit}, {"monster", R.raw.sfx_monster}, {"correct", R.raw.sfx_correct}, {"wrong", R.raw.sfx_wrong},
                {"win", R.raw.sfx_win}, {"talk", R.raw.sfx_talk}, {"rescue", R.raw.sfx_rescue}, {"gameover", R.raw.sfx_gameover}};
        for (Object[] f : fx) ids.put((String) f[0], sp.load(c.getApplicationContext(), (Integer) f[1], 1));
    }

    public static void play(Context c, String name) {
        if (sp == null || !on(c)) return;
        Integer id = ids.get(name);
        if (id != null) sp.play(id, 0.9f, 0.9f, 1, 0, 1f);
    }

    /** Putar musik latar berulang (R.raw.game_bgm_adventure / game_bgm_town). */
    public static void music(Context c, int res) {
        bgmRes = res;
        if (!on(c)) return;
        try {
            if (bgm != null && bgmRes == res && bgm.isPlaying()) return;
            stopBgm();
            bgm = MediaPlayer.create(c.getApplicationContext(), res);
            if (bgm == null) return;
            bgm.setLooping(true);
            bgm.setVolume(0.45f, 0.45f);
            bgm.start();
        } catch (Exception ignored) {}
    }

    public static void pauseBgm() { try { if (bgm != null && bgm.isPlaying()) bgm.pause(); } catch (Exception ignored) {} }
    public static void resumeBgm(Context c) { try { if (bgm != null && on(c)) bgm.start(); else if (bgmRes != 0) music(c, bgmRes); } catch (Exception ignored) {} }
    public static void stopBgm() { try { if (bgm != null) { bgm.stop(); bgm.release(); } } catch (Exception ignored) {} bgm = null; }
}
