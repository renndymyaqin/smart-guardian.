package id.unesa.smartguardian;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Platformer sederhana: lari, lompat, kumpulkan bintang, hadapi monster pikiran tetap & lingkaran setan. */
public class GameView extends View {

    public interface Host {
        void onMonster(int kind, int idx);     // 0 golem, 1 vortex, 2 boss
        void onLevelDone(int stars, int monsters, int mistakes);
        void onGameOver();
        void onPauseTapped();
        void onNpc(String role, int idx);
    }

    // ------------------------------------------------------------------ aset
    private final Bitmap[] frames = new Bitmap[4];
    private Bitmap bg, golemB, vortexB, shieldB, starB, springB, platB;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Paint khusus gambar: selalu opak, tidak ikut transparansi HUD/overlay. */
    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();

    // ------------------------------------------------------------------ dunia
    private final Host host;
    private GameData.Level lv;
    private float T;                           // ukuran petak (px)
    private float px, py, vx, vy;              // posisi kaki pemain (petak)
    private boolean onGround, facingLeft;
    private float checkpoint = 2;
    private int hearts = 3, stars = 0, monsters = 0, mistakes = 0;
    private boolean hasShield, paused, finished;
    private float invuln, animT, time;
    private long last;

    private static final float G = 45f, JUMP = 17f, SPRING = 25f, RUN = 7f;
    private static final float PW = 0.75f, PH = 1.7f;

    static final class Thing { float x, y, a, b, phase; boolean alive = true; int hp = 1; float squish; }
    private final List<Thing> starL = new ArrayList<>(), springL = new ArrayList<>(), shieldL = new ArrayList<>(),
            golemL = new ArrayList<>(), vortexL = new ArrayList<>();
    private Thing boss;
    private final List<Thing> npcL = new ArrayList<>();
    private final java.util.Map<String, Bitmap> npcB = new java.util.HashMap<>();
    private Bitmap bangB, doneB;
    private int npcIdx = -1;
    private final List<float[]> particles = new ArrayList<>();   // x,y,vx,vy,life,color
    private Thing engaged;
    private int engagedKind;

    // kontrol
    private boolean left, right, jumpQ;
    private final int[] ptrZone = new int[10];

    public GameView(Context c, boolean girl, Host host) {
        super(c);
        this.host = host;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        int[] ids = girl ? new int[]{R.drawable.g_girl0, R.drawable.g_girl1, R.drawable.g_girl2, R.drawable.g_girl3}
                : new int[]{R.drawable.g_boy0, R.drawable.g_boy1, R.drawable.g_boy2, R.drawable.g_boy3};
        for (int i = 0; i < 4; i++) frames[i] = BitmapFactory.decodeResource(getResources(), ids[i], o);
        bg = BitmapFactory.decodeResource(getResources(), R.drawable.g_bg, o);
        golemB = BitmapFactory.decodeResource(getResources(), R.drawable.g_golem, o);
        vortexB = BitmapFactory.decodeResource(getResources(), R.drawable.g_vortex, o);
        shieldB = BitmapFactory.decodeResource(getResources(), R.drawable.g_shield, o);
        starB = BitmapFactory.decodeResource(getResources(), R.drawable.g_star, o);
        springB = BitmapFactory.decodeResource(getResources(), R.drawable.g_spring, o);
        platB = BitmapFactory.decodeResource(getResources(), R.drawable.g_platform, o);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        bangB = BitmapFactory.decodeResource(getResources(), R.drawable.j_bang, o);
        doneB = BitmapFactory.decodeResource(getResources(), R.drawable.j_bstar, o);
        setKeepScreenOn(true);
    }

    public void load(int index) {
        lv = GameData.level(index);
        starL.clear(); springL.clear(); shieldL.clear(); golemL.clear(); vortexL.clear(); particles.clear();
        for (float[] s : lv.star) starL.add(thing(s[0], s[1]));
        for (float[] s : lv.spring) springL.add(thing(s[0], s[1]));
        for (float[] s : lv.shield) shieldL.add(thing(s[0], s[1]));
        for (float[] g : lv.golem) { Thing t = thing(g[0], 9); t.a = g[1]; t.b = g[2]; t.phase = 1; golemL.add(t); }
        for (float[] v : lv.vortex) { Thing t = thing(v[0], v[1]); t.a = v[0]; t.phase = (float) (Math.random() * 6); vortexL.add(t); }
        boss = null;
        if (lv.boss > 0) { boss = thing(lv.boss, 9); boss.hp = 2; }
        npcL.clear();
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false;
        for (int i = 0; i < lv.npcX.length; i++) {
            Thing t = thing(lv.npcX[i], 9); npcL.add(t);
            String r = lv.npcRole[i];
            Integer res = JelajahActivity.SPRITE.get(r);
            if (!npcB.containsKey(r) && res != null) npcB.put(r, BitmapFactory.decodeResource(getResources(), res, o));
        }
        hearts = 3; stars = 0; monsters = 0; mistakes = 0; hasShield = false; finished = false; paused = false;
        checkpoint = 2; respawn();
        last = 0;
        invalidate();
    }

    private static Thing thing(float x, float y) { Thing t = new Thing(); t.x = x; t.y = y; return t; }

    public String levelName() { return lv == null ? "" : lv.name; }
    public String levelIntro() { return lv == null ? "" : lv.intro; }
    public int hearts() { return hearts; }

    private void respawn() { px = checkpoint; py = 9; vx = 0; vy = 0; invuln = 1.5f; }

    // ------------------------------------------------------------------ hasil tantangan

    public void resolve(boolean win) {
        if (engaged == null) { paused = false; last = 0; invalidate(); return; }
        if (win) {
            engaged.hp--;
            burst(engaged.x, engaged.y - 1, engagedKind == 1 ? Color.parseColor("#C084FC") : Color.parseColor("#FCD34D"), 26);
            if (engaged.hp <= 0) { engaged.alive = false; monsters++; }
            else invuln = 1.2f;
            GameSound.play(getContext(), "rescue");
            px += facingLeft ? 1.2f : -1.2f;
        } else {
            mistakes++;
            hit();
            px += facingLeft ? 2.2f : -2.2f;
            vy = -8;
        }
        engaged = null;
        paused = false;
        last = 0;
        invalidate();
        if (hearts <= 0) host.onGameOver();
    }

    private void hit() {
        hearts--;
        invuln = 2f;
        GameSound.play(getContext(), "hit");
        burst(px, py - 1, Color.parseColor("#F87171"), 12);
    }

    public void setPaused(boolean v) { paused = v; last = 0; invalidate(); }

    /** Hasil kasus dari tokoh: berhasil → perisai + 1 nyawa. Tidak ada hukuman bila belum berhasil. */
    public void npcResolve(boolean ok) {
        if (ok) {
            hasShield = true;
            hearts = Math.min(3, hearts + 1);
            burst(px, py - 1, Color.parseColor("#7DD3FC"), 20);
            GameSound.play(getContext(), "shield");
        }
        px += 1.2f;
        invuln = 1.5f;
        paused = false; last = 0; invalidate();
    }

    // ------------------------------------------------------------------ fisika

    private boolean solidAt(float x, float y) {
        // apakah titik (x, y) berada di atas tanah / platform (y = garis kaki)
        for (float[] g : lv.ground) if (x >= g[0] && x <= g[1] && y >= 9 && y <= 9.6f) return true;
        for (float[] pl : lv.plat) if (x >= pl[0] && x <= pl[0] + pl[2] && y >= pl[1] && y <= pl[1] + 0.5f) return true;
        return false;
    }

    private float surfaceBelow(float x, float yPrev, float yNow) {
        float best = Float.NaN;
        for (float[] g : lv.ground) if (x + PW / 2 > g[0] && x - PW / 2 < g[1] && yPrev <= 9.01f && yNow >= 9) best = 9;
        for (float[] pl : lv.plat) {
            if (x + PW / 2 > pl[0] && x - PW / 2 < pl[0] + pl[2] && yPrev <= pl[1] + 0.01f && yNow >= pl[1])
                if (Float.isNaN(best) || pl[1] < best) best = pl[1];
        }
        return best;
    }

    private void step(float dt) {
        time += dt;
        animT += dt * (Math.abs(vx) > 0.1f ? 1 : 0);
        if (invuln > 0) invuln -= dt;
        // input
        float target = (right ? RUN : 0) - (left ? RUN : 0);
        vx += (target - vx) * Math.min(1, dt * 12);
        if (left && !right) facingLeft = true; else if (right && !left) facingLeft = false;
        if (jumpQ && onGround) { vy = -JUMP; onGround = false; GameSound.play(getContext(), "jump"); }
        jumpQ = false;
        vy += G * dt;
        if (vy > 30) vy = 30;
        float ny = py + vy * dt;
        float nx = px + vx * dt;
        if (nx < 0.5f) nx = 0.5f;
        if (vy >= 0) {
            float s = surfaceBelow(nx, py, ny);
            if (!Float.isNaN(s)) { ny = s; vy = 0; onGround = true; }
            else onGround = false;
        } else onGround = false;
        px = nx; py = ny;
        // jatuh ke jurang
        if (py > 12.5f) { hit(); if (hearts <= 0) { host.onGameOver(); paused = true; return; } respawn(); }
        // checkpoint
        if (lv.sign != null) for (float s : lv.sign) if (px > s && checkpoint < s) checkpoint = s + 0.5f;

        // bintang
        for (Thing t : starL) if (t.alive && Math.abs(t.x - px) < 0.8f && Math.abs(t.y - (py - PH / 2)) < 1.2f) {
            t.alive = false; stars++; burst(t.x, t.y, Color.parseColor("#FDE047"), 8);
            GameSound.play(getContext(), "star");
        }
        // perisai
        for (Thing t : shieldL) if (t.alive && Math.abs(t.x - px) < 0.9f && Math.abs(t.y - (py - PH / 2)) < 1.3f) {
            t.alive = false; hasShield = true; burst(t.x, t.y, Color.parseColor("#7DD3FC"), 16);
            GameSound.play(getContext(), "shield");
        }
        // pegas
        for (Thing t : springL) {
            if (t.squish > 0) t.squish -= dt * 4;
            if (Math.abs(t.x - px) < 0.8f && py >= t.y - 1.1f && py <= t.y - 0.4f && vy >= 0) {
                vy = -SPRING; onGround = false; t.squish = 1;
                GameSound.play(getContext(), "spring");
            }
        }
        // monster
        for (Thing g : golemL) {
            if (!g.alive) continue;
            g.x += g.phase * 1.6f * dt;
            if (g.x > g.b) { g.x = g.b; g.phase = -1; } else if (g.x < g.a) { g.x = g.a; g.phase = 1; }
            if (touch(g, 1.0f, 2.2f)) { engage(g, 0); return; }
        }
        for (Thing v : vortexL) {
            if (!v.alive) continue;
            v.phase += dt;
            v.x = v.a + (float) Math.sin(v.phase * 0.9f) * 1.6f;
            float vy0 = v.y + (float) Math.sin(v.phase * 2.1f) * 0.4f;
            if (Math.abs(v.x - px) < 1.1f && Math.abs(vy0 - (py - PH / 2)) < 1.5f && invuln <= 0) { engage(v, 1); return; }
        }
        if (boss != null && boss.alive && touch(boss, 1.6f, 3.4f)) { engage(boss, 2); return; }
        // tokoh: ketika didekati, mereka menyapa dan memberi kasus (sekali per tokoh)
        for (int i = 0; i < npcL.size(); i++) {
            Thing t = npcL.get(i);
            if (t.alive && onGround && Math.abs(t.x - px) < 0.9f && Math.abs(t.y - py) < 0.6f) {
                t.alive = false; npcIdx = i; paused = true; vx = 0;
                GameSound.play(getContext(), "talk");
                host.onNpc(lv.npcRole[i], i);
                return;
            }
        }

        // partikel
        for (int i = particles.size() - 1; i >= 0; i--) {
            float[] q = particles.get(i);
            q[0] += q[2] * dt; q[1] += q[3] * dt; q[3] += 12 * dt; q[4] -= dt;
            if (q[4] <= 0) particles.remove(i);
        }
        // finis
        if (!finished && px >= lv.goal && (boss == null || !boss.alive)) {
            finished = true; paused = true;
            host.onLevelDone(stars, monsters, mistakes);
        } else if (px >= lv.goal - 0.5f && boss != null && boss.alive) {
            px = lv.goal - 0.5f;
        }
    }

    private boolean touch(Thing m, float halfW, float h) {
        return invuln <= 0 && Math.abs(m.x - px) < halfW + PW / 2 && py > m.y - h && py - PH < m.y;
    }

    private void engage(Thing m, int kind) {
        if (hasShield && kind != 2) {
            hasShield = false;
            m.alive = false; monsters++;
            burst(m.x, m.y - 1, Color.parseColor("#7DD3FC"), 24);
            GameSound.play(getContext(), "rescue");
            invuln = 0.8f;
            return;
        }
        engaged = m; engagedKind = kind; paused = true;
        GameSound.play(getContext(), "monster");
        vx = 0;
        host.onMonster(kind, kind == 0 ? golemL.indexOf(m) : kind == 1 ? vortexL.indexOf(m) : 2 - m.hp);
    }

    private void burst(float x, float y, int color, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.random() * Math.PI * 2; float s = 2 + (float) Math.random() * 5;
            particles.add(new float[]{x, y, (float) Math.cos(a) * s, (float) Math.sin(a) * s - 3, 0.6f + (float) Math.random() * 0.5f, color});
        }
    }

    // ------------------------------------------------------------------ gambar

    @Override protected void onDraw(Canvas c) {
        if (lv == null) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.033f, (now - last) / 1e9f);
        last = now;
        int W = getWidth(), H = getHeight();
        T = H / 11f;
        if (!paused) step(dt);
        float cam = Math.max(0, px * T - W * 0.38f);

        // latar parallax + lapisan gelap
        float bh = H, bw = bg.getWidth() * bh / bg.getHeight();
        float off = -(cam * 0.25f) % bw;
        for (float x = off; x < W; x += bw) { dst.set(x, 0, x + bw, bh); c.drawBitmap(bg, null, dst, bp); }
        p.setColor(Color.argb(105, 10, 8, 40)); c.drawRect(0, 0, W, H, p);

        // tanah
        for (float[] g : lv.ground) drawGround(c, g[0] * T - cam, g[1] * T - cam, 9 * T, H);
        for (float[] pl : lv.plat) drawPlat(c, pl[0] * T - cam, pl[1] * T, pl[2] * T, 1.3f * T);

        // papan checkpoint & gerbang
        if (lv.sign != null) for (float s : lv.sign) drawSign(c, s * T - cam, 9 * T, checkpoint > s);
        drawGate(c, lv.goal * T - cam, 9 * T, boss == null || !boss.alive);

        // benda
        float bob = (float) Math.sin(time * 3) * 0.12f * T;
        for (Thing t : starL) if (t.alive) drawB(c, starB, t.x * T - cam, t.y * T + bob, 0.85f * T, false);
        for (Thing t : shieldL) if (t.alive) drawB(c, shieldB, t.x * T - cam, t.y * T + bob, 1.3f * T, false);
        for (Thing t : springL) {
            float sq = Math.max(0, t.squish) * 0.25f;
            drawBottom(c, springB, t.x * T - cam, t.y * T, 1.1f * T * (1 - sq), false);
        }
        for (int i = 0; i < npcL.size(); i++) {
            Thing t = npcL.get(i);
            Bitmap nb = npcB.get(lv.npcRole[i]);
            if (nb == null) continue;
            float nx = t.x * T - cam;
            if (nx < -3 * T || nx > getWidth() + 3 * T) continue;
            drawBottom(c, nb, nx, t.y * T, 2.1f * T, t.x > px);
            drawB(c, t.alive ? bangB : doneB, nx, (t.y - 2.6f) * T + (float) Math.sin(time * 4 + i) * 0.12f * T, 0.8f * T, false);
            txt.setColor(Color.WHITE); txt.setTextSize(0.3f * T); txt.setTextAlign(Paint.Align.CENTER);
            c.drawText(JelajahActivity.NAME.getOrDefault(lv.npcRole[i], ""), nx, (t.y + 0.45f) * T, txt);
        }
        for (Thing g : golemL) if (g.alive) drawBottom(c, golemB, g.x * T - cam, g.y * T, 2.3f * T, g.phase < 0);
        if (boss != null && boss.alive) {
            float pul = 1 + (float) Math.sin(time * 2) * 0.03f;
            drawBottom(c, golemB, boss.x * T - cam, boss.y * T, 3.6f * T * pul, true);
            txt.setColor(Color.WHITE); txt.setTextSize(0.42f * T); txt.setTextAlign(Paint.Align.CENTER);
            c.drawText("Raja Pikiran Tetap  " + (boss.hp >= 2 ? "♥♥" : "♥"), boss.x * T - cam, (boss.y - 3.9f) * T, txt);
        }
        for (Thing v : vortexL) if (v.alive) {
            float vy0 = v.y + (float) Math.sin(v.phase * 2.1f) * 0.4f;
            c.save();
            c.rotate((time * 90) % 360, v.x * T - cam, vy0 * T);
            drawB(c, vortexB, v.x * T - cam, vy0 * T, 2.2f * T, false);
            c.restore();
        }

        // pemain
        boolean blink = invuln > 0 && ((int) (time * 10)) % 2 == 0;
        if (!blink) {
            int f = !onGround ? 3 : Math.abs(vx) > 0.4f ? 1 + ((int) (animT * 9)) % 2 : 0;
            if (hasShield) {
                p.setColor(Color.argb(70, 125, 211, 252));
                c.drawCircle(px * T - cam, (py - PH / 2) * T, 1.3f * T, p);
            }
            Bitmap fb = frames[f];
            float h = 2.0f * T * (f == 3 ? 1.25f : f == 2 ? 0.85f : 1f);
            float footAdj = f == 3 ? 0.22f * h : 0;
            drawBottom(c, fb, px * T - cam, py * T + footAdj, h, facingLeft);
        }

        // partikel
        for (float[] q : particles) {
            p.setColor((int) q[5]); p.setAlpha((int) (255 * Math.min(1, q[4] * 2)));
            c.drawCircle(q[0] * T - cam, q[1] * T, 0.09f * T, p);
        }
        p.setAlpha(255);

        drawHud(c, W, H);
        drawControls(c, W, H);
        if (!paused) postInvalidateOnAnimation();
    }

    private void drawB(Canvas c, Bitmap b, float cx, float cy, float h, boolean flip) {
        float w = b.getWidth() * h / b.getHeight();
        dst.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        draw(c, b, flip);
    }

    private void drawBottom(Canvas c, Bitmap b, float cx, float bottom, float h, boolean flip) {
        float w = b.getWidth() * h / b.getHeight();
        dst.set(cx - w / 2, bottom - h, cx + w / 2, bottom);
        draw(c, b, flip);
    }

    private void draw(Canvas c, Bitmap b, boolean flip) {
        if (flip) { c.save(); c.scale(-1, 1, dst.centerX(), dst.centerY()); c.drawBitmap(b, null, dst, bp); c.restore(); }
        else c.drawBitmap(b, null, dst, bp);
    }

    /** Platform dari 3 potongan sprite pulau (kiri, tengah berulang, kanan). */
    private void drawPlat(Canvas c, float x, float y, float w, float h) {
        if (x > getWidth() || x + w < 0) return;
        int bw = platB.getWidth(), bh = platB.getHeight();
        float sh = h, sw = bw * sh / bh;            // ukuran sprite utuh pada tinggi h
        float cap = sw * 0.28f;
        int capSrc = (int) (bw * 0.28f);
        float top = y - 0.18f * h;                  // rumput sedikit di atas garis pijak
        src.set(0, 0, capSrc, bh); dst.set(x, top, x + cap, top + sh); c.drawBitmap(platB, src, dst, bp);
        src.set(bw - capSrc, 0, bw, bh); dst.set(x + w - cap, top, x + w, top + sh); c.drawBitmap(platB, src, dst, bp);
        float mid = sw * 0.44f;
        src.set(capSrc, 0, bw - capSrc, bh);
        for (float xx = x + cap; xx < x + w - cap; xx += mid) {
            float e = Math.min(xx + mid, x + w - cap);
            int srcR = capSrc + (int) ((bw - 2 * capSrc) * (e - xx) / mid);
            src.set(capSrc, 0, srcR, bh);
            dst.set(xx, top, e, top + sh); c.drawBitmap(platB, src, dst, bp);
        }
    }

    private void drawGround(Canvas c, float x0, float x1, float top, float H) {
        if (x0 > getWidth() || x1 < 0) return;
        p.setShader(new LinearGradient(0, top, 0, H, Color.parseColor("#3B3470"), Color.parseColor("#1E1B3A"), Shader.TileMode.CLAMP));
        c.drawRect(x0, top + 0.3f * T, x1, H, p);
        p.setShader(null);
        p.setColor(Color.argb(60, 255, 255, 255));
        for (float x = x0 + 0.6f * T; x < x1 - 0.3f * T; x += 1.7f * T) c.drawRect(x, top + 1.0f * T, x + 0.7f * T, top + 1.08f * T, p);
        drawPlat(c, x0, top, x1 - x0, 1.0f * T);
    }

    private void drawSign(Canvas c, float x, float ground, boolean passed) {
        p.setColor(Color.parseColor("#7C5A3A"));
        c.drawRect(x - 0.06f * T, ground - 1.4f * T, x + 0.06f * T, ground, p);
        p.setColor(passed ? Color.parseColor("#22C55E") : Color.parseColor("#A16207"));
        c.drawRoundRect(x - 0.55f * T, ground - 1.6f * T, x + 0.55f * T, ground - 1.0f * T, 0.1f * T, 0.1f * T, p);
        txt.setColor(Color.WHITE); txt.setTextSize(0.32f * T); txt.setTextAlign(Paint.Align.CENTER);
        c.drawText(passed ? "✓" : "➜", x, ground - 1.17f * T, txt);
    }

    private void drawGate(Canvas c, float x, float ground, boolean open) {
        p.setColor(Color.parseColor("#4B5563"));
        c.drawRect(x - 1.2f * T, ground - 3.2f * T, x - 0.8f * T, ground, p);
        c.drawRect(x + 0.8f * T, ground - 3.2f * T, x + 1.2f * T, ground, p);
        c.drawRect(x - 1.3f * T, ground - 3.5f * T, x + 1.3f * T, ground - 3.1f * T, p);
        if (open) {
            float a = 0.5f + 0.5f * (float) Math.sin(time * 3);
            p.setColor(Color.argb((int) (120 + 80 * a), 74, 222, 128));
            c.drawRect(x - 0.8f * T, ground - 3.1f * T, x + 0.8f * T, ground, p);
        } else {
            p.setColor(Color.argb(160, 30, 27, 58));
            c.drawRect(x - 0.8f * T, ground - 3.1f * T, x + 0.8f * T, ground, p);
        }
        txt.setColor(Color.WHITE); txt.setTextSize(0.3f * T); txt.setTextAlign(Paint.Align.CENTER);
        c.drawText(open ? "GERBANG BERTUMBUH" : "TERKUNCI", x, ground - 3.65f * T, txt);
    }

    private final RectF pauseR = new RectF();

    private void drawHud(Canvas c, int W, int H) {
        float s = T * 0.5f;
        p.setColor(Color.argb(140, 10, 12, 40));
        c.drawRoundRect(0.3f * T, 0.3f * T, 6.2f * T, 1.2f * T, 0.45f * T, 0.45f * T, p);
        txt.setTextAlign(Paint.Align.LEFT); txt.setTextSize(s); txt.setColor(Color.parseColor("#F87171"));
        StringBuilder hs = new StringBuilder();
        for (int i = 0; i < 3; i++) hs.append(i < hearts ? "♥" : "♡");
        c.drawText(hs.toString(), 0.6f * T, 0.98f * T, txt);
        drawB(c, starB, 2.75f * T, 0.75f * T, 0.65f * T, false);
        txt.setColor(Color.WHITE);
        c.drawText("" + stars, 3.15f * T, 0.95f * T, txt);
        if (hasShield) drawB(c, shieldB, 4.8f * T, 0.75f * T, 0.7f * T, false);
        txt.setTextAlign(Paint.Align.CENTER); txt.setTextSize(0.38f * T);
        c.drawText(lv.name.toUpperCase(), W / 2f, 0.85f * T, txt);
        pauseR.set(W - 1.4f * T, 0.3f * T, W - 0.3f * T, 1.2f * T);
        p.setColor(Color.argb(140, 10, 12, 40));
        c.drawRoundRect(pauseR, 0.45f * T, 0.45f * T, p);
        p.setColor(Color.WHITE);
        c.drawRect(pauseR.centerX() - 0.2f * T, pauseR.centerY() - 0.22f * T, pauseR.centerX() - 0.08f * T, pauseR.centerY() + 0.22f * T, p);
        c.drawRect(pauseR.centerX() + 0.08f * T, pauseR.centerY() - 0.22f * T, pauseR.centerX() + 0.2f * T, pauseR.centerY() + 0.22f * T, p);
    }

    private float bL, bR, bJ, bY, bRad;

    private void drawControls(Canvas c, int W, int H) {
        bRad = 0.85f * T; bY = H - 1.25f * T;
        bL = 1.3f * T; bR = 3.4f * T; bJ = W - 1.6f * T;
        drawBtn(c, bL, bY, left, "◀");
        drawBtn(c, bR, bY, right, "▶");
        drawBtn(c, bJ, bY, false, "▲");
    }

    private void drawBtn(Canvas c, float x, float y, boolean on, String s) {
        p.setColor(on ? Color.argb(200, 37, 99, 235) : Color.argb(110, 255, 255, 255));
        c.drawCircle(x, y, bRad, p);
        txt.setColor(Color.WHITE); txt.setTextSize(0.7f * T); txt.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, x, y + 0.25f * T, txt);
    }

    // ------------------------------------------------------------------ sentuhan (multi-jari)

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        int idx = e.getActionIndex();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            float x = e.getX(idx), y = e.getY(idx);
            if (pauseR.contains(x, y)) { host.onPauseTapped(); return true; }
            int z = zone(x, y);
            int id = e.getPointerId(idx);
            if (id < ptrZone.length) ptrZone[id] = z;
            if (z == 3) jumpQ = true;
        } else if (a == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                int id = e.getPointerId(i);
                if (id < ptrZone.length && ptrZone[id] != 3) ptrZone[id] = zone(e.getX(i), e.getY(i));
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP || a == MotionEvent.ACTION_CANCEL) {
            int id = e.getPointerId(idx);
            if (id < ptrZone.length) ptrZone[id] = 0;
            if (a != MotionEvent.ACTION_POINTER_UP) java.util.Arrays.fill(ptrZone, 0);
        }
        left = right = false;
        for (int z : ptrZone) { if (z == 1) left = true; if (z == 2) right = true; }
        if (paused) invalidate();
        return true;
    }

    private int zone(float x, float y) {
        int W = getWidth();
        if (x > W * 0.6f) return 3;
        if (x < W * 0.5f && y > getHeight() * 0.45f) return x < (bL + bR) / 2 ? 1 : 2;
        return 0;
    }
}
