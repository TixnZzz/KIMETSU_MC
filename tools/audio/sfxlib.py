"""Shared DSP for the KIMETSU SFX builder (tools/audio/build_sfx.py).

Source material = CC0 recordings in design/audio/raw (see design/audio/SOURCES.md).
Everything here only edits them: trim, pitch, EQ, layer, sweeten, level.
"""
import os
import subprocess
import shutil

import numpy as np
import scipy.signal as ss

SR = 44100
FFMPEG = shutil.which('ffmpeg') or 'ffmpeg'


# ----------------------------------------------------------------------------- io

def load(path):
    out = subprocess.run([FFMPEG, '-v', 'error', '-i', path, '-f', 'f32le', '-ac', '1', '-ar', str(SR), '-'],
                         check=True, capture_output=True).stdout
    x = np.frombuffer(out, dtype='<f4').astype(np.float64)
    return x - np.mean(x) if len(x) else x


def save_ogg(path, x, quality=6):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    pcm = np.clip(x, -1, 1).astype('<f4').tobytes()
    subprocess.run([FFMPEG, '-y', '-v', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', str(quality), '-map_metadata', '-1', path], input=pcm, check=True)


def save_wav(path, x):
    import wave
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())


# ----------------------------------------------------------------------------- basics

def N(d):
    return max(1, int(round(d * SR)))


def dur(x):
    return len(x) / SR


def tt(d):
    return np.arange(N(d)) / SR


def pad(x, d):
    n = N(d)
    return x[:n] if len(x) >= n else np.concatenate([x, np.zeros(n - len(x))])


def canvas(d):
    return np.zeros(N(d))


def place(out, x, at=0.0, gain=1.0):
    i = max(0, N(at) if at > 0 else 0)
    if i >= len(out):
        return out
    m = min(len(x), len(out) - i)
    seg = x[:m] * gain
    k = min(m, N(0.006))
    if m < len(x) and k > 1:
        seg[-k:] *= np.linspace(1, 0, k)
    out[i:i + m] += seg
    return out


def db(v):
    return 10 ** (v / 20)


def fade(x, inn=0.002, out=0.03):
    x = x.copy()
    a, b = min(len(x), N(inn)), min(len(x), N(out))
    if a > 1:
        x[:a] *= np.linspace(0, 1, a) ** 2
    if b > 1:
        x[-b:] *= np.linspace(1, 0, b) ** 2
    return x


def norm_peak(x, p=1.0):
    m = np.max(np.abs(x)) if len(x) else 0
    return x * (p / m) if m > 0 else x


# ----------------------------------------------------------------------------- filters

def _sos(kind, f, order=2):
    if isinstance(f, (list, tuple)):
        f = [min(v, SR * 0.45) for v in f]
    else:
        f = min(f, SR * 0.45)
    return ss.butter(order, f, kind, fs=SR, output='sos')


def lp(x, f, order=2):
    return ss.sosfilt(_sos('low', f, order), x)


def hp(x, f, order=2):
    return ss.sosfilt(_sos('high', f, order), x)


def bp(x, lo, hi, order=2):
    return ss.sosfilt(_sos('band', [lo, hi], order), x)


def _biquad(kind, f, gain_db, q):
    a_ = 10 ** (gain_db / 40)
    w = 2 * np.pi * min(f, SR * 0.45) / SR
    cw, sw = np.cos(w), np.sin(w)
    al = sw / (2 * q)
    if kind == 'peak':
        b = [1 + al * a_, -2 * cw, 1 - al * a_]
        a = [1 + al / a_, -2 * cw, 1 - al / a_]
    elif kind == 'low':
        sa = 2 * np.sqrt(a_) * al
        b = [a_ * ((a_ + 1) - (a_ - 1) * cw + sa), 2 * a_ * ((a_ - 1) - (a_ + 1) * cw), a_ * ((a_ + 1) - (a_ - 1) * cw - sa)]
        a = [(a_ + 1) + (a_ - 1) * cw + sa, -2 * ((a_ - 1) + (a_ + 1) * cw), (a_ + 1) + (a_ - 1) * cw - sa]
    else:  # high shelf
        sa = 2 * np.sqrt(a_) * al
        b = [a_ * ((a_ + 1) + (a_ - 1) * cw + sa), -2 * a_ * ((a_ - 1) + (a_ + 1) * cw), a_ * ((a_ + 1) + (a_ - 1) * cw - sa)]
        a = [(a_ + 1) - (a_ - 1) * cw + sa, 2 * ((a_ - 1) - (a_ + 1) * cw), (a_ + 1) - (a_ - 1) * cw - sa]
    b, a = np.array(b) / a[0], np.array(a) / a[0]
    return b, a


def eq(x, *bands):
    """bands: ('peak'|'low'|'high', freq, gain_db, q)."""
    for kind, f, g, q in bands:
        b, a = _biquad(kind, f, g, q)
        x = ss.lfilter(b, a, x)
    return x


# ----------------------------------------------------------------------------- time / pitch

def resample_rate(x, ratio):
    """Pitch AND speed by ratio (>1 = higher, shorter). Tape-style, keeps it natural."""
    if abs(ratio - 1) < 1e-4:
        return x.copy()
    n = int(round(len(x) / ratio))
    return ss.resample_poly(x, 1000, int(round(1000 * ratio))) if n > 0 else x[:0]


def semis(x, st):
    return resample_rate(x, 2 ** (st / 12))


def reverse(x):
    return x[::-1].copy()


def onset(x, thr_db=-30):
    """Index of the first sample within thr_db of the peak (start of the sound)."""
    env = np.abs(x)
    p = np.max(env) if len(env) else 0
    if p == 0:
        return 0
    idx = np.nonzero(env > p * db(thr_db))[0]
    return int(idx[0]) if len(idx) else 0


def trim(x, start_db=-30, end_db=-50, pre=0.004):
    """Cut leading/trailing silence, keep a few ms before the onset."""
    s = max(0, onset(x, start_db) - N(pre))
    env = np.abs(x)
    p = np.max(env) if len(env) else 0
    idx = np.nonzero(env > p * db(end_db))[0]
    e = int(idx[-1]) + N(0.02) if len(idx) else len(x)
    return x[s:min(len(x), e)]


def peak_time(x, win=0.01):
    e = np.convolve(x ** 2, np.ones(N(win)), 'same')
    return int(np.argmax(e)) / SR


def segment(x, start, length, fin=0.003, fout=0.04):
    s = N(start)
    return fade(x[s:s + N(length)], fin, fout)


def envelope(x, d, pts):
    """Multiply by a piecewise-linear gain curve [(t_frac, gain)]."""
    g = np.interp(np.linspace(0, 1, len(x)), *zip(*pts))
    return x * g


def decay_tail(x, start, tau):
    """Force an exponential decay after `start` seconds (shortens long tails)."""
    t = np.arange(len(x)) / SR
    g = np.where(t < start, 1.0, np.exp(-(t - start) / tau))
    return x * g


# ----------------------------------------------------------------------------- dynamics / colour

def transient(x, amount=1.5, fast=0.0015, slow=0.02):
    """Transient shaper: boost the attack part by `amount` (dB-ish factor)."""
    ax = np.abs(x)
    a1, a2 = np.exp(-1 / (fast * SR)), np.exp(-1 / (slow * SR))
    e1 = ss.lfilter([1 - a1], [1, -a1], ax)
    e2 = ss.lfilter([1 - a2], [1, -a2], ax)
    diff = np.clip(e1 - e2, 0, None) / (e2 + 1e-6)
    g = 1 + (amount - 1) * np.clip(diff, 0, 1)
    return x * g


def saturate(x, drive=1.5):
    p = np.max(np.abs(x)) + 1e-9
    y = np.tanh(x / p * drive) / np.tanh(drive)
    return y * p


def comp(x, thr_db=-18, ratio=3.0, attack=0.005, release=0.08):
    a = np.exp(-1 / (attack * SR))
    r = np.exp(-1 / (release * SR))
    env = np.abs(x)
    out = np.empty_like(env)
    level = 0.0
    # block-wise envelope (fast enough in numpy via lfilter approximations)
    att = ss.lfilter([1 - a], [1, -a], env)
    rel = ss.lfilter([1 - r], [1, -r], env)
    level = np.maximum(att, rel)
    ldb = 20 * np.log10(level + 1e-9)
    over = np.clip(ldb - thr_db, 0, None)
    gain = db(-over * (1 - 1 / ratio))
    return x * gain


def sub_drop(d=0.6, f0=70, f1=32, decay=0.25):
    """Sine sub sweetener under heavy hits (felt more than heard)."""
    t = tt(d)
    f = f0 * (f1 / f0) ** (t / d)
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / decay)
    return fade(s * np.minimum(1, t / 0.004), 0.0, 0.05)


def room(x, size=0.9, wet=0.12, damp=4500, seed=7, predelay=0.012):
    """Dark, short space so layers sit together (wooden dojo feel). Kept low."""
    r = np.random.default_rng(seed)
    n = N(size)
    ir = r.standard_normal(n) * np.exp(-np.arange(n) / SR / (size / 6.0))
    ir = lp(ir, damp)
    ir = np.concatenate([np.zeros(N(predelay)), ir])
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
    y = ss.fftconvolve(x, ir)
    xx = np.concatenate([x, np.zeros(len(y) - len(x))])
    return xx + wet * y


# ----------------------------------------------------------------------------- loudness

def kweight(x):
    """ITU-R BS.1770 K-weighting (shelf + RLB high-pass), SR 44.1k approx."""
    x = eq(x, ('high', 1500, 4.0, 0.707))
    return hp(x, 60, 2)


def loud_max(x, win=0.4):
    """Max momentary loudness (dB, 400 ms window) - what the ear calls 'how loud'."""
    k = kweight(x)
    w = N(min(win, max(0.05, dur(x))))
    ms = np.convolve(k ** 2, np.ones(w) / w, 'valid' if len(k) >= w else 'full')
    return 10 * np.log10(np.max(ms) + 1e-12) - 0.691


def master(x, target, ceiling_db=-1.0, tail_db=-60):
    """Level to `target` momentary loudness, soft-limit to the ceiling, trim the tail."""
    x = hp(x, 28, 2)
    x = x * db(target - loud_max(x))
    c = db(ceiling_db)
    p = np.max(np.abs(x))
    if p > c:
        # gentle knee limiter instead of hard clip
        x = np.sign(x) * np.where(np.abs(x) < c * 0.8, np.abs(x),
                                  c * 0.8 + (c * 0.2) * np.tanh((np.abs(x) - c * 0.8) / (c * 0.2)))
    idx = np.nonzero(np.abs(x) > db(tail_db))[0]
    if len(idx):
        x = x[:min(len(x), idx[-1] + N(0.03))]
    return fade(x, 0.0008, 0.04)
