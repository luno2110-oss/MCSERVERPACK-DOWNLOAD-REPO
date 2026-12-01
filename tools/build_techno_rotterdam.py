#!/usr/bin/env python3
"""Zweiter Technobunker-Track „Rotterdam Rave“ (v2.07, Wunsch des Besitzers: Hardtech wie seine Playlist „Hard Techno -
Rotterdam Rave“, „tiefe Beats, die richtig scheppern“). Eigene Komposition, kein Sample, keine fremde Musik.

150 BPM (2 Takte = 3,2 s = genau 64 Ticks), f-Moll. Herzstück ist die Kick: Sinus-Sweep von 230 auf 42 Hz mit langem
Sub-Ausklang, hart übersteuert und wieder gefiltert (scheppert, ohne zu kratzen), dazu der Rumble: die verzerrte Kick als
dumpfes Echo auf den 16tel-Offbeats, unter 140 Hz gefiltert und vor jedem Schlag weggeduckt.

Muster (wie tools/build_techno.py: mono, vier Dämpfungsstufen, Quellen-Gruppen im Plugin):
  r_kick (Kick + Rumble), r_kick_dry (Kick ohne Rumble), r_bass (verzerrter Offbeat-Bass)      Mitte
  r_hats (Offbeat-Hats, 16tel, Clap mit Hall), r_perc (Ride, Metall-Schläge)                   Ecken
  r_stab (Rave-Akkord f-Moll, 3-3-2-Rhythmus), r_lead (Screech-Lead mit Gleiten)               Bühne
  r_pad (dunkle Fläche), r_riser (Rauschen-Aufbau)                                               hinten

Aufruf: python3 tools/build_techno_rotterdam.py [--wav ordner]
"""
import json
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import build_techno as bt  # noqa: E402

# Tempo setzen, bevor Hilfsfunktionen aus build_techno benutzt werden (sie lesen die Modulwerte beim Aufruf)
bt.BPM = 150
bt.BEAT = 60.0 / bt.BPM
bt.STEP = bt.BEAT / 4
bt.CHUNK = 8 * bt.BEAT
bt.N = int(round(bt.CHUNK * bt.SR))
bt.NT = int(round((bt.CHUNK + bt.TAIL) * bt.SR))
SR, BEAT, STEP, N, NT = bt.SR, bt.BEAT, bt.STEP, bt.N, bt.NT
t_of, place, onepole_lp, saw, note, env_exp = bt.t_of, bt.place, bt.onepole_lp, bt.saw, bt.note, bt.env_exp
rng = np.random.default_rng(150)
RES = os.path.join(HERE, "..", "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "resources", "casino", "techno-rotterdam.txt")

F1 = 29   # f, 43,7 Hz


def hard_kick():
    n = int(0.55 * SR)
    t = t_of(n)
    f = 42 + 190 * np.exp(-t * 26) + 40 * np.exp(-t * 120)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR)
    amp = np.exp(-t * 3.2) * (1 - np.exp(-t * 900))
    x = body * amp
    click = rng.standard_normal(n) * np.exp(-t * 700) * 0.6
    x = np.tanh((x + click) * 5.0)                       # hart übersteuert: scheppert
    x = onepole_lp(x, 3400)                              # Kratzen weg, Druck bleibt
    sub = np.sin(2 * np.pi * np.cumsum(np.full(n, 43.7)) / SR) * np.exp(-t * 4.0) * (t > 0.03) * 0.55
    return np.tanh((x + sub) * 1.3)


def rumble_from(kick):
    """Rumble: verzerrte Kick als dumpfes Echo auf den 16tel nach jedem Schlag, unter 140 Hz, vor dem Schlag weg."""
    b = np.zeros(NT)
    for i in range(8):
        for k, g in ((1, 0.55), (2, 0.42), (3, 0.3)):
            place(b, kick * g, i * BEAT + k * STEP)
    b = np.tanh(b * 2.2)
    b = onepole_lp(onepole_lp(b, 140), 160)
    duck = np.ones(NT)
    for i in range(9):
        a = int(i * BEAT * SR)
        m = min(NT - a, int(0.09 * SR))
        if m > 0 and a < NT:
            duck[a:a + m] *= np.linspace(0, 1, m) ** 2
    return b * duck * 1.6


def p_kick(rumble=True):
    b = np.zeros(NT)
    k = hard_kick()
    for i in range(8):
        place(b, k, i * BEAT)
    if rumble:
        b = b + rumble_from(k)
    return np.tanh(b * 1.1)


def p_bass():
    b = np.zeros(NT)
    for i in range(8):
        n = int(BEAT * 0.45 * SR)
        x = saw(note(F1 + 12), n) + 0.7 * np.sin(2 * np.pi * note(F1) * t_of(n))
        x = np.tanh(onepole_lp(x, 300) * 3) * np.exp(-t_of(n) * 6)
        place(b, x, i * BEAT + BEAT / 2)
    return b


def noise_hat(open_=False):
    n = int((0.16 if open_ else 0.045) * SR)
    w = rng.standard_normal(n)
    w = w - onepole_lp(w, 7000)
    return w * env_exp(n, 18 if open_ else 80)


def big_clap():
    n = int(0.45 * SR)
    w = rng.standard_normal(n)
    w = onepole_lp(w - onepole_lp(w, 1100), 5000)
    e = np.zeros(n)
    for d in (0.0, 0.009, 0.019, 0.03):
        i = int(d * SR)
        e[i:] += env_exp(n - i, 45 if d < 0.03 else 7)
    return np.tanh(w * e * 1.8)


def p_hats():
    b = np.zeros(NT)
    oh, ch, cl = noise_hat(True), noise_hat(False), big_clap()
    for i in range(8):
        place(b, oh, i * BEAT + BEAT / 2)
    for i in range(32):
        place(b, ch * (0.9 if i % 4 == 2 else 0.45), i * STEP)
    for beat in (1, 3, 5, 7):
        place(b, cl * 0.8, beat * BEAT)
    return b


def p_perc():
    b = np.zeros(NT)
    n = int(0.35 * SR)
    t = t_of(n)
    metal = sum(np.sin(2 * np.pi * f * t) for f in (310, 497, 802, 1290)) / 4 * np.exp(-t * 14)
    metal = np.tanh(metal * 3)
    ride = (rng.standard_normal(int(0.4 * SR)) * env_exp(int(0.4 * SR), 8))
    ride = ride - onepole_lp(ride, 6000)
    for i in range(16):
        place(b, ride * 0.6, i * BEAT / 2)
    for at in (0.75, 2.5, 3.75, 5.25, 6.5, 7.75):
        place(b, metal, at * BEAT)
    return b


def rave_chord(ms, dur):
    n = int(dur * SR)
    t = t_of(n)
    glide = 1 - 0.06 * np.exp(-t * 30)                    # kurzer Pitch-Einbruch wie ein Rave-Stab
    x = np.zeros(n)
    for m in ms:
        for d in (-0.012, -0.004, 0.004, 0.012):
            ph = np.cumsum(note(m) * (1 + d) * glide / SR) % 1.0
            x += 2 * ph - 1
    x /= 4 * len(ms)
    x = onepole_lp(x, 1800 + 3000 * np.exp(-t * 8))
    return np.tanh(x * 2.5) * np.exp(-t * 4) * np.minimum(1, t / 0.004)


def p_stab():
    b = np.zeros(NT)
    c = rave_chord([53, 56, 60, 65], STEP * 2.6)
    for at in (0, 3, 6, 8, 11, 14, 16, 19, 22, 24, 27, 30):       # 3-3-2-Rhythmus
        place(b, c * (1.0 if at % 8 == 0 else 0.8), at * STEP)
    return b


def p_lead():
    """Screech: zwei verstimmte Sägezähne mit Tonhöhen-Gleiten zwischen den Noten, 8tel-Muster in f-Moll."""
    seq = [77, 77, 80, 77, 84, 82, 80, 75, 77, 77, 80, 77, 85, 84, 80, 82]
    x = np.zeros(NT)
    freq = np.zeros(N)
    step = int(BEAT / 2 * SR)
    prev = note(seq[0])
    for i, m in enumerate(seq):
        f = note(m)
        seg = np.full(step, f)
        g = min(step, int(0.03 * SR))
        seg[:g] = np.linspace(prev, f, g)
        freq[i * step:(i + 1) * step] = seg[:len(freq[i * step:(i + 1) * step])]
        prev = f
    vib = 1 + 0.006 * np.sin(2 * np.pi * 6 * t_of(N))
    y = np.zeros(N)
    for d in (-0.008, 0.008):
        ph = np.cumsum(freq * vib * (1 + d) / SR) % 1.0
        y += 2 * ph - 1
    y = np.tanh(onepole_lp(y, 4200) * 2.2) * 0.6
    gate = np.ones(N)
    for i in range(16):
        a = i * step
        gate[a + int(step * 0.8):a + step] = 0.25
    x[:N] = y * onepole_lp(gate, 200)
    return x


def p_pad():
    n = NT
    t = t_of(n)
    x = sum(saw(note(m), n, d) for m in (41, 44, 48) for d in (-0.007, 0.0, 0.006)) / 9
    x = onepole_lp(onepole_lp(x, 700 + 250 * np.sin(2 * np.pi * t / 6)), 900)
    w = onepole_lp(rng.standard_normal(n), 2500) * 0.15
    return (x + w) * np.minimum(1, t / 0.03)


def p_riser():
    t = t_of(NT)
    w = rng.standard_normal(NT)
    y = onepole_lp(w, np.minimum(300 + 9000 * (t / bt.CHUNK) ** 2, 10000))
    return y * np.minimum(1, (t / bt.CHUNK) ** 1.5)


PATTERNS = {
    "r_kick": (lambda: p_kick(True), "kick", 0.98),
    "r_kick_dry": (lambda: p_kick(False), "kick", 0.95),
    "r_bass": (p_bass, "bass", 0.5),
    "r_hats": (p_hats, "hat", 0.42),
    "r_perc": (p_perc, "hat", 0.35),
    "r_stab": (p_stab, "stab", 0.5),
    "r_lead": (p_lead, "acid", 0.42),
    "r_pad": (p_pad, "pad", 0.33),
    "r_riser": (p_riser, "riser", 0.3),
}

ARR = []
NAMES = iter(["Intro", "Aufbau", "Drop", "Break", "Aufbau", "Drop 2", "Outro"])


def sec(n, kick=None, bass=None, hats=None, lead=None, back=None):
    name = next(NAMES)
    for i in range(n):
        f = lambda v: v(i) if callable(v) else v  # noqa: E731
        ARR.append({"mitte": [x for x in (f(kick), f(bass)) if x], "ecken": f(hats), "buehne": f(lead), "hinten": f(back),
                    "name": name})


# 64 Teile à 3,2 s ≈ 3:25
sec(8, kick="r_kick_dry", hats=lambda i: "r_hats" if i >= 4 else None, back="r_pad")
sec(4, kick="r_kick_dry", hats="r_hats", lead="r_stab", back=lambda i: "r_riser" if i == 3 else "r_pad")
sec(16, kick="r_kick", hats=lambda i: "r_perc" if i % 4 == 3 else "r_hats", lead="r_stab", back="r_pad")
sec(8, hats=lambda i: "r_perc" if i >= 2 else None, lead="r_lead", back="r_pad")
sec(4, kick=lambda i: "r_kick_dry" if i >= 2 else None, hats="r_hats", lead="r_lead",
    back=lambda i: "r_riser" if i == 3 else "r_pad")
sec(16, kick="r_kick", bass=lambda i: "r_bass" if i % 8 >= 4 else None, hats=lambda i: "r_perc" if i % 4 == 3 else "r_hats",
    lead=lambda i: "r_stab" if i % 8 < 4 else "r_lead", back="r_pad")
sec(8, kick=lambda i: "r_kick" if i < 6 else None, hats=lambda i: "r_hats" if i < 6 else None, back="r_pad")


def main():
    stems = {}
    for name, (fn, _, gain) in PATTERNS.items():
        x = fn().astype(np.float64)
        x[N:] *= np.linspace(1, 0, NT - N) ** 2
        x[:64] *= np.linspace(0, 1, 64)
        stems[name] = x / (np.max(np.abs(x)) or 1) * gain
    out = os.path.join(bt.PACK, "sounds", "techno")
    os.makedirs(out, exist_ok=True)
    sj = os.path.join(bt.PACK, "sounds.json")
    data = json.load(open(sj, encoding="utf-8"))
    for k in [k for k in data if k.startswith("techno.r_")]:
        del data[k]
    total = 0
    for name, x in stems.items():
        for lv in range(len(bt.LEVELS)):
            key = "%s_%d" % (name, lv)
            dest = os.path.join(out, key + ".ogg")
            bt.encode(x, dest, lv)
            total += os.path.getsize(dest)
            data["techno." + key] = {"sounds": [{"name": "kuby:techno/" + key, "attenuation_distance": bt.RANGE[PATTERNS[name][1]]}]}
    with open(sj, "w", encoding="utf-8") as fh:
        json.dump(data, fh, indent=1)
    with open(RES, "w", encoding="utf-8") as fh:
        fh.write("# Rotterdam Rave: 150 BPM, Teil = 2 Takte = 64 Ticks; mitte|ecken|buehne|hinten|Abschnitt "
                 "(aus tools/build_techno_rotterdam.py)\n")
        for a in ARR:
            fh.write("%s|%s|%s|%s|%s\n" % ("+".join(a["mitte"]), a["ecken"] or "", a["buehne"] or "", a["hinten"] or "", a["name"]))
    print("Muster:", len(stems), "Größe: %d KB" % (total // 1024), "Teile:", len(ARR),
          "Länge: %d:%02d" % divmod(int(len(ARR) * bt.CHUNK), 60))
    args = sys.argv[1:]
    if "--wav" in args:
        d = args[args.index("--wav") + 1]
        os.makedirs(d, exist_ok=True)
        mix = np.zeros(len(ARR) * N + NT)
        for i, a in enumerate(ARR):
            for name in a["mitte"] + [a["ecken"], a["buehne"], a["hinten"]]:
                if name:
                    mix[i * N:i * N + NT] += stems[name] * (1.6 if name in ("r_hats", "r_perc") else 1)
        mix /= np.max(np.abs(mix))
        import wave
        with wave.open(os.path.join(d, "rotterdam_mix.wav"), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes((mix * 30000).astype("<i2").tobytes())


if __name__ == "__main__":
    main()
