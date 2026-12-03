"""Musik meditasi Smart Guardian, disintesis dari nol (tanpa sampel berhak cipta).
Menghasilkan 4 loop stereo yang bisa diputar berulang tanpa jeda."""
import numpy as np, sys, os, subprocess
from scipy.signal import butter, sosfilt, fftconvolve

SR = 32000
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(7)

def hz(n):  # nama nada → frekuensi
    names = {'C': -9, 'C#': -8, 'D': -7, 'D#': -6, 'E': -5, 'F': -4, 'F#': -3, 'G': -2, 'G#': -1, 'A': 0, 'A#': 1, 'B': 2}
    return 440 * 2 ** ((names[n[:-1]] + 12 * (int(n[-1]) - 4)) / 12)

def lp(x, f, order=2): return sosfilt(butter(order, f, 'low', fs=SR, output='sos'), x)
def hp(x, f, order=2): return sosfilt(butter(order, f, 'high', fs=SR, output='sos'), x)
def bp(x, lo, hi): return sosfilt(butter(2, [lo, hi], 'band', fs=SR, output='sos'), x)

def reverb(x, sec=3.2, wet=0.35, seed=1):
    r = np.random.default_rng(seed)
    n = int(sec * SR); t = np.arange(n) / SR
    ir = r.standard_normal(n) * np.exp(-t * 6.9 / sec)
    ir = lp(ir, 5000); ir /= np.sqrt((ir ** 2).sum())
    y = fftconvolve(x, ir)[:len(x)]
    return (1 - wet) * x + wet * y * 2.2

def loopify(x, xf):
    """Ambil len(x)-xf sampel; ekor xf di-crossfade ke awal supaya loop mulus."""
    n = len(x) - xf
    out = x[:n].copy()
    w = np.linspace(0, 1, xf)
    if x.ndim == 2: w = w[:, None]
    out[:xf] = x[:xf] * w + x[n:] * (1 - w)
    return out

def tone(f, dur, amps=(1, .25, .08), decay=None, det=0.0, attack=0.02):
    n = int(dur * SR); t = np.arange(n) / SR
    y = np.zeros(n)
    for k, a in enumerate(amps, 1):
        y += a * np.sin(2 * np.pi * f * k * (1 + det) * t + rng.random() * 6.28)
    env = np.minimum(1, t / attack)
    if decay: env *= np.exp(-t / decay)
    return y * env

def place(buf, sig, at):
    i = int(at * SR)
    if i < 0: sig = sig[-i:]; i = 0
    j = min(len(buf), i + len(sig))
    if j > i: buf[i:j] += sig[:j - i]

def stereo(m, seed):
    l = reverb(m, wet=0.38, seed=seed); r = reverb(m, wet=0.38, seed=seed + 11)
    return np.stack([l, r], 1)

def save(name, st, title):
    st = st / (np.abs(st).max() + 1e-9) * 0.7
    wav = f"/tmp/{name}.f32"
    st.astype(np.float32).tofile(wav)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", wav,
                    "-c:a", "libvorbis", "-q:a", "2", "-metadata", f"title={title}", "-metadata", "artist=Smart Guardian",
                    os.path.join(OUT, name + ".ogg")], check=True)
    print(name, round(len(st) / SR, 1), "s")

L = 80.0; XF = 6.0; N = int((L + XF) * SR)

# 1. Pad tenang: akor berganti tiap 10 detik (sesuai napas 4–6)
def pad():
    m = np.zeros(N); t = np.arange(N) / SR
    chords = [["C3", "E3", "G3", "B3", "D4"], ["A2", "C3", "E3", "G3", "B3"], ["F2", "A2", "C3", "E3", "G3"], ["G2", "B2", "D3", "E3", "A3"]]
    for i in range(int((L + XF) / 10) + 1):
        ch = chords[i % 4]
        seg = np.zeros(int(14 * SR)); ts = np.arange(len(seg)) / SR
        for nn in ch:
            for d in (-0.0018, 0.0, 0.0021):
                seg += tone(hz(nn), 14, amps=(1, .18, .05), det=d, attack=3.5) * 0.22
        seg *= np.minimum(1, (14 - ts) / 4)
        place(m, seg, i * 10 - 2)
    m = lp(m, 1800)
    m *= 0.82 + 0.18 * np.sin(2 * np.pi * t / 10 - np.pi / 2)   # mengembang seperti napas
    for k in range(int(L / 5)):                                 # lonceng lembut pentatonik
        nn = rng.choice(["C5", "D5", "E5", "G5", "A5", "C6"])
        place(m, tone(hz(nn), 6, amps=(1, .3, .1), decay=1.6, attack=0.005) * 0.18, k * 5 + rng.random() * 2)
    return loopify(stereo(m, 3), int(XF * SR))

# 2. Mangkuk bernyanyi
def bowl():
    m = np.zeros(N); t = np.arange(N) / SR
    m += 0.10 * np.sin(2 * np.pi * 98 * t) + 0.05 * np.sin(2 * np.pi * 147 * t)
    pitches = [196.0, 293.66, 261.63, 220.0]
    ratios = [1, 2.76, 5.40, 8.93]; amps = [1, .55, .26, .12]; taus = [9, 6, 3.5, 2]
    for i in range(int((L + XF) / 8) + 1):
        f0 = pitches[i % 4]; dur = 14
        n = int(dur * SR); ts = np.arange(n) / SR; s = np.zeros(n)
        for r, a, tau in zip(ratios, amps, taus):
            beat = 0.6 + rng.random() * 1.2
            s += a * (np.sin(2 * np.pi * f0 * r * ts) + np.sin(2 * np.pi * (f0 * r + beat) * ts)) * np.exp(-ts / tau)
        s *= np.minimum(1, ts / 0.004) * 0.35
        place(m, s, i * 8 + 0.5)
    return loopify(stereo(lp(m, 6000), 5), int(XF * SR))

# 3. Hujan lembut & piano
def rain():
    noise = rng.standard_normal(N)
    r = lp(hp(noise, 300), 2200, 4) * 0.12
    r *= 0.8 + 0.2 * lp(np.abs(rng.standard_normal(N)), 0.3, 1) / 0.8
    drops = np.zeros(N)
    for _ in range(int(L * 9)):
        place(drops, bp(rng.standard_normal(int(0.02 * SR)), 1500, 6000) * np.exp(-np.arange(int(0.02 * SR)) / (0.004 * SR)) * rng.uniform(.05, .2), rng.uniform(0, L + XF - .1))
    piano = np.zeros(N); tt = 1.0
    scale = ["C4", "D4", "E4", "G4", "A4", "C5", "E5", "G5"]
    while tt < L + XF - 6:
        nn = rng.choice(scale)
        piano += 0
        place(piano, tone(hz(nn), 6, amps=(1, .45, .2, .08), decay=1.3, attack=0.004) * 0.3, tt)
        if rng.random() < .35: place(piano, tone(hz(nn) / 2, 6, amps=(1, .4, .15), decay=1.6, attack=0.004) * 0.2, tt)
        tt += rng.uniform(1.8, 3.6)
    m = r + drops + lp(piano, 4000)
    return loopify(stereo(m, 7), int(XF * SR))

# 4. Alam pagi: aliran sungai, angin, kicau burung
def nature():
    t = np.arange(N) / SR
    wind = lp(rng.standard_normal(N), 500) * (0.6 + 0.4 * np.sin(2 * np.pi * t / 13)) * 0.5
    stream = bp(rng.standard_normal(N), 700, 4500) * (0.6 + 0.4 * lp(np.abs(rng.standard_normal(N)), 8, 1)) * 0.13
    birds = np.zeros(N)
    for _ in range(int(L / 3.5)):
        at = rng.uniform(0, L + XF - 2); f0 = rng.uniform(2400, 3800)
        for c in range(rng.integers(2, 5)):
            n = int(0.11 * SR); ts = np.arange(n) / SR
            f = f0 * (1 + 0.35 * np.sin(np.pi * ts / 0.11)) + 400 * np.sin(2 * np.pi * 28 * ts)
            ch = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * ts / 0.11) ** 2 * 0.2
            place(birds, ch, at + c * 0.16)
    m = wind + stream + birds
    m += 0.06 * np.sin(2 * np.pi * 130.81 * t) * (0.5 + 0.5 * np.sin(2 * np.pi * t / 20))
    return loopify(stereo(m, 9), int(XF * SR))

if not (len(sys.argv) > 2 and sys.argv[2] == "fx"):
    save("music_pad", pad(), "Napas Tenang")
    save("music_bowl", bowl(), "Mangkuk Bernyanyi")
    save("music_rain", rain(), "Hujan & Piano")
    save("music_nature", nature(), "Alam Pagi")

# ---- efek pendek: lonceng tarik/hembus, gong selesai ----
def chime(f0, dur=2.6, gain=0.5):
    n = int(dur * SR); t = np.arange(n) / SR; y = np.zeros(n)
    for r, a, tau in zip([1, 2.76, 5.4], [1, .4, .15], [1.4, .8, .4]):
        y += a * np.sin(2 * np.pi * f0 * r * t) * np.exp(-t / tau)
    y *= np.minimum(1, t / 0.003) * gain
    return stereo(y, 21)
def save_fx(name, st):
    st = st / (np.abs(st).max() + 1e-9) * 0.6
    st.astype(np.float32).tofile("/tmp/fx.f32")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "/tmp/fx.f32", "-c:a", "libvorbis", "-q:a", "3", os.path.join(OUT, name + ".ogg")], check=True)
if len(sys.argv) > 2 and sys.argv[2] == "fx":
    save_fx("fx_in", chime(hz("E5"))); save_fx("fx_out", chime(hz("A4"))); save_fx("fx_end", chime(hz("C4"), 5.0))
