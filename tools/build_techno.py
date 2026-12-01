#!/usr/bin/env python3
"""Technobunker-Musik (v2.07, Wunsch des Besitzers: „ein Technobunker mit eigenem Soundsystem, hinter Wänden und Türen
immer dumpfer, je näher am Dancefloor desto lauter, der Sound soll von der Tanzfläche kommen – oder 8 bis 10 Quellen aus
verschiedenen Richtungen wie Dolby Atmos“).

Eigener Track, 128 BPM, a-Moll, synthetisiert mit numpy (kein Sample, keine fremde Musik). Der Track ist in Spuren und
Muster zerlegt, jedes Muster 2 Takte lang (8 Schläge = 3,75 s = genau 75 Minecraft-Ticks), damit das Plugin die Teile
taktgenau aneinander reihen und für jeden Spieler je Teil die passende Dämpfung wählen kann:

  kick                       Bassdrum (Mitte der Tanzfläche)
  bass_a, bass_f, bass_sub   rollender Bass a / f, langer Sub (Mitte)
  hat_off, hat_16, hat_ride  offene Offbeat-Hats, 16tel mit Clap, Ride mit Shaker (vier Ecken)
  stab, acid, arp            Dub-Akkorde mit Echo, Acid-Linie mit Filterfahrt, Arpeggio (Bühne links und rechts)
  pad_am, pad_f, riser       Flächen a-Moll / F-Dur, Rauschen-Aufbau (hinten links und rechts)

Jedes Muster in vier Stufen (Dämpfung durch Wände, im Plugin je Spieler und Quelle per Strahl gezählt):
  0 frei · 1 eine Wand (Tiefpass 1,8 kHz) · 2 zwei Wände / dicke Wand (700 Hz) · 3 weit weg hinter Wänden (240 Hz, nur Bass)

Ausgabe: assets/kuby/sounds/techno/<muster>_<stufe>.ogg (mono, damit Minecraft sie räumlich abspielt), Einträge
„techno.<muster>_<stufe>“ in sounds.json (Reichweite je Spur) und KubyCore …/resources/casino/techno.txt mit dem Ablauf.
Aufruf: python3 tools/build_techno.py [--wav ordner]   (--wav schreibt zusätzlich eine Mischung zum Anhören)
"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "..", "resourcepack", "KubyUI", "assets", "kuby")
RES = os.path.join(HERE, "..", "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "resources", "casino", "techno.txt")

SR = 44100
BPM = 128
BEAT = 60.0 / BPM                  # 0,46875 s
STEP = BEAT / 4                    # 16tel
CHUNK = 8 * BEAT                   # 2 Takte = 3,75 s = 75 Ticks
TAIL = 0.25                        # Ausklingen über das Ende hinaus (überlappt den nächsten Teil, deckt Ruckler ab)
N = int(round(CHUNK * SR))
NT = int(round((CHUNK + TAIL) * SR))
rng = np.random.default_rng(128)

# Stufen: Tiefpass (Hz, None = frei), Lautstärke (dB)
LEVELS = [(None, 0), (1800, -3), (700, -6), (240, -9)]
# Reichweite (Blöcke) je Spur in sounds.json: Bass trägt weit, Hats nur in der Nähe
RANGE = {"kick": 56, "bass": 56, "hat": 28, "stab": 36, "acid": 36, "arp": 36, "pad": 40, "riser": 40}


def t_of(n):
    return np.arange(n) / SR


def env_exp(n, k):
    return np.exp(-t_of(n) * k)


def onepole_lp(x, fc):
    """Einpoliger Tiefpass (fc fest oder Hüllkurve je Sample)."""
    fc = np.broadcast_to(np.asarray(fc, dtype=float), x.shape)
    a = 1 - np.exp(-2 * np.pi * fc / SR)
    y = np.empty_like(x)
    s = 0.0
    for i in range(len(x)):
        s += a[i] * (x[i] - s)
        y[i] = s
    return y


def svf_lp(x, fc, q):
    """Resonanter Zustandsvariablen-Tiefpass (Acid), fc je Sample."""
    y = np.empty_like(x)
    low = band = 0.0
    f = 2 * np.sin(np.pi * np.minimum(fc, SR / 6) / SR)
    damp = 1.0 / q
    for i in range(len(x)):
        high = x[i] - low - damp * band
        band += f[i] * high
        low += f[i] * band
        y[i] = low
    return y


def saw(freq, n, detune=0.0):
    ph = np.cumsum(np.full(n, freq * (1 + detune) / SR)) % 1.0
    return 2 * ph - 1


def note(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def place(buf, sig, at):
    i = int(round(at * SR))
    j = min(len(buf), i + len(sig))
    if i < len(buf):
        buf[i:j] += sig[:j - i]


def sidechain(n):
    """Pumpen zur Bassdrum: auf jedem Schlag kurz leiser."""
    g = np.ones(n)
    for b in range(9):
        i = int(b * BEAT * SR)
        k = min(n - i, int(0.22 * SR))
        if k > 0:
            g[i:i + k] *= 1 - 0.75 * np.exp(-t_of(k) * 14)
    return g


# ---------------------------------------------------------------------------------------------------------------------
# Instrumente
# ---------------------------------------------------------------------------------------------------------------------

def kick_hit():
    n = int(0.42 * SR)
    t = t_of(n)
    f = 46 + 110 * np.exp(-t * 32)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 5.5)
    click = rng.standard_normal(n) * np.exp(-t * 900) * 0.4
    return np.tanh((body + click) * 1.6)


def hat(open_=False):
    n = int((0.22 if open_ else 0.06) * SR)
    w = rng.standard_normal(n)
    w = w - onepole_lp(w, 6000)                         # Hochpass: nur das Zischen
    return w * env_exp(n, 14 if open_ else 70)


def clap():
    n = int(0.25 * SR)
    w = rng.standard_normal(n)
    w = onepole_lp(w - onepole_lp(w, 900), 4500)
    e = np.zeros(n)
    for d in (0.0, 0.011, 0.023):
        i = int(d * SR)
        e[i:] += env_exp(n - i, 40 if d < 0.02 else 13)
    return w * e


def ride():
    n = int(0.5 * SR)
    t = t_of(n)
    s = sum(np.sin(2 * np.pi * f * t) for f in (3100, 4870, 6230, 7710)) / 4
    w = rng.standard_normal(n) * 0.5
    return (s + w - onepole_lp(w, 5000)) * np.exp(-t * 6)


def bass_note(m, dur, cutoff=420):
    n = int(dur * SR)
    x = saw(note(m), n) + 0.5 * np.sin(2 * np.pi * note(m - 12) * t_of(n))
    x = onepole_lp(onepole_lp(x, cutoff), cutoff * 1.3)
    e = np.minimum(1, t_of(n) / 0.004) * np.exp(-t_of(n) * 7)
    return x * e


def chord_stab(ms, dur=0.32):
    n = int(dur * SR)
    x = sum(saw(note(m), n, d) for m in ms for d in (-0.004, 0.004)) / (2 * len(ms))
    x = onepole_lp(x, 2200 * np.exp(-t_of(n) * 6) + 300)
    return x * np.minimum(1, t_of(n) / 0.003) * np.exp(-t_of(n) * 9)


def pad(ms, length):
    n = int(length * SR)
    x = sum(saw(note(m), n, d) for m in ms for d in (-0.006, 0.0, 0.007)) / (3 * len(ms))
    lfo = 900 + 500 * np.sin(2 * np.pi * t_of(n) / (CHUNK * 2))
    x = onepole_lp(onepole_lp(x, lfo), 1600)
    return x


# ---------------------------------------------------------------------------------------------------------------------
# Muster (2 Takte, mit Ausklingen)
# ---------------------------------------------------------------------------------------------------------------------

A1, F1 = 33, 29          # a, f (MIDI)


def p_kick():
    b = np.zeros(NT)
    k = kick_hit()
    for i in range(8):
        place(b, k, i * BEAT)
    return b


def p_bass(root, rolling=True):
    b = np.zeros(NT)
    if rolling:
        # rollender Bass: 16tel ohne die Eins, Oktavsprung auf der letzten
        for i in range(32):
            if i % 4 == 0:
                continue
            m = root + (12 if i % 4 == 3 and i % 8 == 7 else 0)
            place(b, bass_note(m, STEP * 0.9, 380 + 260 * ((i % 4) / 3)), i * STEP)
    else:
        for i, m in enumerate((root, root, root - 2, root + 3)):
            place(b, bass_note(m, BEAT * 1.9, 220), i * 2 * BEAT)
    return b * np.pad(sidechain(N), (0, NT - N), constant_values=1)


def p_hat_off():
    b = np.zeros(NT)
    oh = hat(True)
    for i in range(8):
        place(b, oh, i * BEAT + BEAT / 2)
    return b


def p_hat_16():
    b = np.zeros(NT)
    ch = hat(False)
    cl = clap()
    for i in range(32):
        acc = 1.0 if i % 4 == 2 else 0.55
        place(b, ch * acc, i * STEP + (0.012 if i % 2 else 0))       # leichter Swing
    for beat in (1, 3, 5, 7):
        place(b, cl * 0.9, beat * BEAT)
    return b


def p_hat_ride():
    b = np.zeros(NT)
    r = ride()
    sh = hat(False) * 0.5
    for i in range(16):
        place(b, r * (0.7 if i % 2 else 1.0), i * BEAT / 2)
    for i in range(32):
        place(b, sh * (0.6 + 0.4 * (i % 2)), i * STEP)
    return b


def p_stab():
    """Dub-Techno: Am7-Akkord auf den Offbeats, punktiertes Achtel-Echo."""
    b = np.zeros(NT)
    s = chord_stab([57, 60, 64, 67])
    for at in (0.5, 2.75, 4.5, 6.25):
        place(b, s, at * BEAT)
    echo = np.zeros(NT)
    d = int(0.75 * BEAT * SR)
    fb = b.copy()
    for k in range(1, 5):
        fb = np.concatenate([np.zeros(d), fb[:-d]]) * 0.5
        echo += onepole_lp(fb, 1800 / k)
    return b + echo


def p_acid():
    """303-Linie: Sägezahn durch resonanten Tiefpass, Filter fährt über die zwei Takte auf."""
    seq = [45, 45, 57, 45, 48, 45, 52, 45, 45, 57, 45, 55, 45, 48, 57, 50] * 2
    acc = [1, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 1, 1, 0] * 2
    x = np.zeros(NT)
    fc = np.full(NT, 300.0)
    for i, m in enumerate(seq):
        n = int(STEP * SR)
        at = int(i * STEP * SR)
        x[at:at + n] = saw(note(m), n)
        sweep = 400 + 2600 * (i / 32)
        fc[at:at + n] = 200 + sweep * (1.6 if acc[i] else 1.0) * np.exp(-t_of(n) * (9 if acc[i] else 16))
    x[N:] = 0
    y = svf_lp(x, fc, 5.5)
    return np.tanh(y * 1.6) * 0.8


def p_arp():
    b = np.zeros(NT)
    ms = [69, 72, 76, 79, 76, 72]
    for i in range(32):
        n = int(STEP * 0.8 * SR)
        m = ms[i % len(ms)] + (12 if i % 16 >= 12 else 0)
        sig = (np.sign(np.sin(2 * np.pi * note(m) * t_of(n))) * 0.6 + saw(note(m), n) * 0.4)
        sig = onepole_lp(sig, 2600) * np.exp(-t_of(n) * 18)
        place(b, sig, i * STEP)
    return b


def p_pad(ms):
    x = pad(ms, CHUNK + TAIL)
    fade = int(0.02 * SR)
    x[:fade] *= np.linspace(0, 1, fade)
    return x


def p_riser():
    n = NT
    w = rng.standard_normal(n)
    t = t_of(n)
    fc = 300 + 7000 * (t / CHUNK) ** 2
    y = onepole_lp(w, np.minimum(fc, 9000))
    return y * np.minimum(1, (t / CHUNK) ** 1.5)


PATTERNS = {
    # Muster: (Funktion, Spur für Reichweite, Pegel)
    "kick": (p_kick, "kick", 0.95),
    "bass_a": (lambda: p_bass(A1), "bass", 0.55),
    "bass_f": (lambda: p_bass(F1), "bass", 0.55),
    "bass_sub": (lambda: p_bass(A1, rolling=False), "bass", 0.6),
    "hat_off": (p_hat_off, "hat", 0.35),
    "hat_16": (p_hat_16, "hat", 0.4),
    "hat_ride": (p_hat_ride, "hat", 0.3),
    "stab": (p_stab, "stab", 0.45),
    "acid": (p_acid, "acid", 0.42),
    "arp": (p_arp, "arp", 0.3),
    "pad_am": (lambda: p_pad([57, 60, 64]), "pad", 0.32),
    "pad_f": (lambda: p_pad([53, 57, 60, 64]), "pad", 0.32),
    "riser": (p_riser, "riser", 0.3),
}

# Ablauf: je Teil (2 Takte) die Muster je Quelle: Mitte (Kick, Bass), Ecken (Hats), Bühne (Lead), hinten (Pad)
#   Intro 8 · Aufbau 8 · Drop 16 · Break 8 · Aufbau 4 · Drop 2 mit Acid 16 · Outro 8  = 68 Teile ≈ 4:15
ARR = []


NAMES = iter(["Intro", "Aufbau", "Drop", "Break", "Aufbau", "Acid", "Outro"])


def sec(n, kick=None, bass=None, hats=None, lead=None, back=None):
    name = next(NAMES)
    for i in range(n):
        f = lambda v: v(i) if callable(v) else v  # noqa: E731
        ARR.append({"mitte": [x for x in (f(kick), f(bass)) if x], "ecken": f(hats), "buehne": f(lead), "hinten": f(back),
                    "name": name})


sec(8, kick="kick", hats=lambda i: "hat_off" if i >= 4 else None, back="pad_am")
sec(8, kick="kick", bass="bass_sub", hats="hat_off", lead=lambda i: "stab" if i >= 2 else None,
    back=lambda i: "riser" if i == 7 else "pad_am")
sec(16, kick="kick", bass=lambda i: "bass_f" if i % 8 >= 6 else "bass_a", hats=lambda i: "hat_16" if i % 2 else "hat_off",
    lead="stab", back=lambda i: "pad_f" if i % 8 >= 6 else "pad_am")
sec(8, hats=lambda i: "hat_ride" if i >= 2 else None, lead="arp", back=lambda i: "pad_f" if i % 4 >= 2 else "pad_am")
sec(4, kick=lambda i: "kick" if i >= 2 else None, hats="hat_ride", lead="arp", back=lambda i: "riser" if i == 3 else "pad_am")
sec(16, kick="kick", bass=lambda i: "bass_f" if i % 8 >= 6 else "bass_a", hats=lambda i: "hat_16" if i % 2 else "hat_off",
    lead="acid", back=lambda i: "pad_f" if i % 8 >= 6 else "pad_am")
sec(8, kick=lambda i: "kick" if i < 6 else None, bass=lambda i: "bass_sub" if i < 4 else None,
    hats=lambda i: "hat_off" if i < 6 else None, lead=lambda i: "stab" if i < 4 else None, back="pad_am")


def render_all():
    out = {}
    for name, (fn, _, gain) in PATTERNS.items():
        x = fn().astype(np.float64)
        # Ausklingen weich auslaufen lassen
        tail = NT - N
        x[N:] *= np.linspace(1, 0, tail) ** 2
        x[:64] *= np.linspace(0, 1, 64)
        peak = np.max(np.abs(x)) or 1
        out[name] = x / peak * gain
    return out


def encode(x, dest, level):
    lp, db = LEVELS[level]
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        tmp = fh.name
    pcm = (np.clip(x, -1, 1) * 32767).astype("<i2")
    import wave
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    af = "volume=%ddB" % db if lp is None else "lowpass=f=%d,lowpass=f=%d,volume=%ddB" % (lp, lp, db)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", tmp, "-af", af, "-ac", "1", "-c:a", "libvorbis", "-q:a", "2",
                    dest], check=True)
    os.unlink(tmp)


def main():
    args = sys.argv[1:]
    stems = render_all()
    out = os.path.join(PACK, "sounds", "techno")
    os.makedirs(out, exist_ok=True)
    sj = os.path.join(PACK, "sounds.json")
    data = json.load(open(sj, encoding="utf-8"))
    # nur die eigenen Muster ersetzen (weitere Songs, z. B. tools/build_techno_rotterdam.py, bleiben stehen)
    for k in [k for k in data if k.startswith("techno.") and k[len("techno."):].rsplit("_", 1)[0] in stems]:
        del data[k]
    total = 0
    for name, x in stems.items():
        rng_ = RANGE[PATTERNS[name][1]]
        for lv in range(len(LEVELS)):
            key = "%s_%d" % (name, lv)
            dest = os.path.join(out, key + ".ogg")
            encode(x, dest, lv)
            total += os.path.getsize(dest)
            data["techno." + key] = {"sounds": [{"name": "kuby:techno/" + key, "attenuation_distance": rng_}]}
    with open(sj, "w", encoding="utf-8") as fh:
        json.dump(data, fh, indent=1)
    # Ablauf fürs Plugin: Zeile je Teil „mitte|ecken|buehne|hinten“ (mehrere Muster mit +, leer = Stille)
    os.makedirs(os.path.dirname(RES), exist_ok=True)
    with open(RES, "w", encoding="utf-8") as fh:
        fh.write("# Technobunker: %d BPM, Teil = 2 Takte = 75 Ticks; je Zeile mitte|ecken|buehne|hinten|Abschnitt (aus tools/build_techno.py)\n"
                 % BPM)
        for a in ARR:
            fh.write("%s|%s|%s|%s|%s\n" % ("+".join(a["mitte"]), a["ecken"] or "", a["buehne"] or "", a["hinten"] or "", a["name"]))
    print("Muster:", len(stems), "Dateien:", len(stems) * len(LEVELS), "Größe: %d KB" % (total // 1024), "Teile:", len(ARR),
          "Länge: %d:%02d" % divmod(int(len(ARR) * CHUNK), 60))
    if "--wav" in args:
        d = args[args.index("--wav") + 1]
        os.makedirs(d, exist_ok=True)
        mix = np.zeros(int(len(ARR) * N + NT))
        for i, a in enumerate(ARR):
            for name in a["mitte"] + [a["ecken"], a["buehne"], a["hinten"]]:
                if name:
                    mix[i * N:i * N + NT] += stems[name] * (2 if name.startswith("hat") else 1)
        mix /= np.max(np.abs(mix))
        import wave
        with wave.open(os.path.join(d, "techno_mix.wav"), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes((mix * 30000).astype("<i2").tobytes())


if __name__ == "__main__":
    main()
