"""Original looping soundtrack, synthesised with numpy and encoded to Ogg Vorbis with ffmpeg."""
import json, os, subprocess
import numpy as np

SR = 32000
OUT = 'src/main/resources/assets/eightfold/sounds'
rng = np.random.default_rng(8)

SCALES = {'minor': [0, 2, 3, 5, 7, 8, 10], 'dorian': [0, 2, 3, 5, 7, 9, 10], 'major': [0, 2, 4, 5, 7, 9, 11],
          'phrygian': [0, 1, 3, 5, 7, 8, 10], 'harmonic': [0, 2, 3, 5, 7, 8, 11]}

# The "Eightfold motif": eight scale degrees that every track quotes in its own key and rhythm.
MOTIF = [0, 4, 3, 2, 4, 7, 6, 4]


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def degree(root, scale, d):
    s = SCALES[scale]
    return root + 12 * (d // 7) + s[d % 7]


def env(n, a, d, s, r):
    a, d, r = int(a * SR), int(d * SR), int(r * SR)
    e = np.full(n + r, s, dtype=np.float64)
    a = min(a, n)
    e[:a] = np.linspace(0, 1, a, endpoint=False)
    d = min(d, n - a)
    e[a:a + d] = np.linspace(1, s, d, endpoint=False)
    start = e[n - 1] if n > 0 else 0
    e[n:] = np.linspace(start, 0, r)
    return e


def voice(kind, m, dur):
    n = int(dur * SR)
    f = hz(m)
    if kind == 'pad':
        e = env(n, 0.5, 0.3, 0.8, 0.8)
        t = np.arange(len(e)) / SR
        w = sum(np.sin(2 * np.pi * f * det * t * h) / h ** 1.7 for det in (0.996, 1.0, 1.004) for h in (1, 2, 3)) / 3
    elif kind == 'bell':
        e = env(n, 0.005, 0.1, 0.6, 1.2)
        t = np.arange(len(e)) / SR
        w = np.sin(2 * np.pi * f * t + 2.2 * np.exp(-3 * t) * np.sin(2 * np.pi * f * 3.01 * t))
        e = e * np.exp(-1.8 * t)
    elif kind == 'pluck':
        e = env(n, 0.003, 0.08, 0.5, 0.3)
        t = np.arange(len(e)) / SR
        w = sum(np.sin(2 * np.pi * f * h * t) * np.exp(-t * (2 + h * 2.5)) / h for h in range(1, 7)) * 1.3
    elif kind == 'flute':
        e = env(n, 0.07, 0.1, 0.85, 0.2)
        t = np.arange(len(e)) / SR
        ph = 2 * np.pi * f * t + 0.012 * f / 5 * np.sin(2 * np.pi * 5 * t)
        w = np.sin(ph) + 0.18 * np.sin(2 * ph) + 0.06 * np.sin(3 * ph)
    elif kind == 'brass':
        e = env(n, 0.04, 0.15, 0.7, 0.15)
        t = np.arange(len(e)) / SR
        w = sum(np.sin(2 * np.pi * f * h * t) / h for h in range(1, 9) if f * h < SR / 2.2) * 0.7
    elif kind == 'bass':
        e = env(n, 0.008, 0.12, 0.7, 0.08)
        t = np.arange(len(e)) / SR
        w = np.tanh(1.8 * (np.sin(2 * np.pi * f * t) + 0.5 * np.sin(4 * np.pi * f * t)))
    else:  # choir
        e = env(n, 0.35, 0.2, 0.9, 0.6)
        t = np.arange(len(e)) / SR
        vib = 0.004 * np.sin(2 * np.pi * 4.6 * t)
        w = sum(np.sin(2 * np.pi * f * h * (t + vib / (2 * np.pi * 4.6))) * g
                for h, g in ((1, 1), (2, .55), (3, .4), (4, .12), (5, .08))) * 0.6
    return w * e


def drum(kind):
    if kind == 'kick':
        t = np.arange(int(.32 * SR)) / SR
        return np.sin(2 * np.pi * (45 * t + 110 * (1 - np.exp(-28 * t)) / 28)) * np.exp(-11 * t)
    if kind == 'taiko':
        t = np.arange(int(.7 * SR)) / SR
        body = np.sin(2 * np.pi * (62 * t + 50 * (1 - np.exp(-14 * t)) / 14)) * np.exp(-5.5 * t)
        return body + rng.standard_normal(len(t)) * np.exp(-60 * t) * 0.25
    if kind == 'snare':
        t = np.arange(int(.22 * SR)) / SR
        return (np.diff(rng.standard_normal(len(t) + 1)) * 0.5 + 0.5 * np.sin(2 * np.pi * 185 * t)) * np.exp(-20 * t)
    t = np.arange(int(.07 * SR)) / SR  # hat
    return np.diff(rng.standard_normal(len(t) + 1)) * np.exp(-70 * t) * 0.6


class Song:
    def __init__(self, bpm, bars):
        self.beat = 60 / bpm
        self.n = int(bars * 4 * self.beat * SR)
        self.buf = np.zeros((self.n, 2))
        self.send = np.zeros((self.n, 2))

    def put(self, w, at, gain, pan=0.0, wet=0.25):
        start = int(at * self.beat * SR) % self.n
        idx = (start + np.arange(len(w))) % self.n  # tails wrap around so the loop is seamless
        st = np.stack([w * gain * (1 - max(0, pan)), w * gain * (1 + min(0, pan))], axis=1)
        np.add.at(self.buf, idx, st)
        np.add.at(self.send, idx, st * wet)

    def note(self, kind, m, at, beats, gain, pan=0.0, wet=0.25):
        self.put(voice(kind, m, beats * self.beat), at, gain, pan, wet)

    def hit(self, kind, at, gain, pan=0.0):
        self.put(drum(kind), at, gain, pan, 0.12)

    def render(self, name):
        wet = np.zeros_like(self.send)
        for delay, g, swap in ((.031, .5, 0), (.047, .45, 1), (.089, .4, 0), (.137, .33, 1),
                               (.211, .26, 0), (.317, .2, 1), (.463, .14, 0), (.679, .09, 1)):
            r = np.roll(self.send, int(delay * SR), axis=0)
            wet += g * (r[:, ::-1] if swap else r)
        mix = self.buf + wet * 0.6
        mix = np.tanh(mix / (np.percentile(np.abs(mix), 99.5) + 1e-9) * 0.9) * 0.8
        os.makedirs(f'{OUT}/music', exist_ok=True)
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-',
                        '-c:a', 'libvorbis', '-q:a', '3', f'{OUT}/music/{name}.ogg'],
                       input=mix.astype('<f4').tobytes(), check=True)
        print(name, round(self.n / SR, 1), 's')


def compose(name, bpm, root, scale, chords, bars, lead, *, pad='pad', arp=None, bass=None, drums=None,
            motif_at=(0,), harmony=False):
    s = Song(bpm, bars)
    for bar in range(bars):
        at = bar * 4
        c = chords[bar % len(chords)]
        triad = [degree(root, scale, c + i) for i in (0, 2, 4)]
        for i, m in enumerate(triad):
            s.note(pad, m, at, 3.8, 0.11, (i - 1) * 0.5, 0.5)
        if bass == 'long':
            s.note('bass', triad[0] - 24, at, 3.6, 0.2, 0, 0.05)
        elif bass == 'drive':
            for i in range(8):
                s.note('bass', triad[0] - 24 + (12 if i in (3, 6) else 0), at + i * .5, .4, 0.22, 0, 0.03)
        elif bass == 'walk':
            for i, m in enumerate((triad[0], triad[2] - 12, triad[0], triad[1] - 12)):
                s.note('bass', m - 12, at + i, .8, 0.17, 0, 0.05)
        if arp:
            kind, step, gain = arp
            order = [0, 1, 2, 3, 2, 1, 2, 3]
            notes = triad + [triad[0] + 12]
            for i in range(int(4 / step)):
                s.note(kind, notes[order[i % 8]] + 12, at + i * step, step * .9, gain, 0.6 if i % 2 else -0.6, 0.35)
        if drums == 'soft':
            s.hit('kick', at, 0.25)
            for i in range(4):
                s.hit('hat', at + i + .5, 0.06, 0.4)
        elif drums == 'battle':
            for i in (0, 1.5, 2, 3.5):
                s.hit('kick', at + i, 0.5)
            for i in (1, 3):
                s.hit('snare', at + i, 0.28)
            for i in range(8):
                s.hit('hat', at + i * .5, 0.09, 0.35)
            if bar % 4 == 3:
                for i in range(8):
                    s.hit('taiko', at + 2 + i * .25, 0.18 + i * .03, -0.3 + i * .08)
        elif drums == 'taiko':
            for i, g in ((0, .55), (.75, .3), (1.5, .4), (2, .5), (3, .35), (3.5, .3)):
                s.hit('taiko', at + i, g, -0.25 if i % 1 else 0.25)
    # melody: the motif in phrases of two bars, answered by a variation
    rhythm = [1, .5, .5, 1, 1, 1.5, .5, 2]
    for phrase in range(0, bars, 4):
        for half, shift in ((0, 0), (2, -1)):
            if phrase % 8 not in motif_at and phrase % 8 == 0 and half == 0:
                continue
            at = (phrase + half) * 4
            c = chords[(phrase + half) % len(chords)]
            line = MOTIF if (phrase // 4) % 2 == 0 else [c, c + 2, c + 4, c + 3, c + 2, c + 1, c + 2, c]
            for d, length in zip(line, rhythm):
                m = degree(root, scale, d + shift) + 12
                s.note(lead, m, at, length * .95, 0.17, 0.1, 0.4)
                if harmony:
                    s.note(lead, degree(root, scale, d + shift - 2) + 12, at, length * .95, 0.08, -0.35, 0.4)
                at += length
    s.render(name)


compose('title', 76, 57, 'dorian', [0, 5, 3, 4], 16, 'flute', arp=('pluck', .5, .09), bass='long', harmony=True)
compose('haven', 92, 60, 'major', [0, 4, 5, 3], 16, 'bell', arp=('pluck', .5, .1), bass='walk', drums='soft')
compose('halls', 64, 50, 'phrygian', [0, 1, 0, 6], 12, 'bell', pad='choir', arp=('bell', 1, .05), bass='long')
compose('spire', 100, 52, 'harmonic', [0, 0, 5, 4], 16, 'flute', arp=('pluck', .25, .07), bass='walk', drums='soft')
compose('boss1', 138, 52, 'minor', [0, 5, 6, 4], 16, 'brass', arp=('pluck', .25, .06), bass='drive', drums='battle')
compose('boss2', 146, 50, 'dorian', [0, 3, 6, 4], 16, 'flute', arp=('pluck', .25, .08), bass='drive', drums='battle', harmony=True)
compose('boss3', 126, 48, 'phrygian', [0, 1, 6, 1], 16, 'brass', pad='choir', bass='drive', drums='taiko', harmony=True)
compose('boss4', 154, 54, 'harmonic', [0, 5, 3, 4], 16, 'brass', arp=('bell', .5, .05), bass='drive', drums='battle')
compose('empress', 132, 49, 'harmonic', [0, 5, 1, 4, 3, 6, 4, 4], 24, 'brass', pad='choir', arp=('pluck', .25, .06),
        bass='drive', drums='battle', harmony=True)

# one-shot victory fanfare
v = Song(120, 3)
for i, d in enumerate((0, 2, 4, 7)):
    v.note('brass', degree(60, 'major', d), i * .5, .45, .2)
for i, d in enumerate((0, 2, 4, 7, 9)):
    v.note('brass' if i < 4 else 'bell', degree(60, 'major', d), 2, 3.2, .13, (i - 2) * .3, .5)
v.hit('taiko', 0, .5)
v.hit('taiko', 2, .7)
v.render('victory')

names = ['title', 'haven', 'halls', 'spire', 'boss1', 'boss2', 'boss3', 'boss4', 'empress', 'victory']
sounds = {f'music.{x}': {'sounds': [{'name': f'eightfold:music/{x}', 'stream': True}]} for x in names}
json.dump(sounds, open('src/main/resources/assets/eightfold/sounds.json', 'w'), indent=2)
