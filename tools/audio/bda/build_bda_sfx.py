"""Blood Demon Art SFX project (sound-effects skill, schema sound-effects/1).

Three events per art, matching BreathElement's sound slots:
  cast   - the form's cast tick (richest, heard once per form)
  slash  - each travelling stroke / step (frequent: short and understated)
  impact - where a hit lands (material + weight)

Each art sounds like its material: Akaza air pressure and fists, Doma ice, Gyutaro blood and
spinning steel, Daki cloth, Hantengu wood/drum/thunder, Nakime biwa and shoji, Nezuko fire,
Yahaba/Susamaru vector whoosh and temari bounce, Enmu dream chimes.

Recorded layers come from the project's CC0 recordings (design/audio/raw, listed in
design/audio/SOURCES.md), imported into the skill's library as pack "kimetsu"; the rest is synthesis.

Run (from the repo root):
  python tools/audio/bda/build_bda_sfx.py <sound-effects skill scripts dir>
  python <skill>/scripts/sfx.py render design/audio/bda/project.json --output design/audio/bda/render_1 --ffmpeg <ffmpeg>
Then tools/audio/bda/install_bda_sfx.py encodes the kept render to mono Ogg for the mod.
"""
import os
import sys

sys.path.insert(0, sys.argv[1])
from sfxkit import *  # noqa: F401,F403,E402

K = 'kimetsu'
OUT = os.path.join('design', 'audio', 'bda', 'project.json')


def glass(start, hz, gain=0.0, td=126.0, hard=0.9):
    """One hard glassy tink (ice)."""
    return modal(start, 0.35, hz, td, modes=6, hardness=hard, gain=gain, detune=25.0)


def lightning(start, gain=0.0):
    """A thunder crack: a bright tearing burst over a falling roar."""
    return [
        crack(start, gain=gain, cutoff=5000.0, length=0.012),
        noise(start, 0.18, 'white', env=decay(0.18, 0.001), filt=hp(1800.0), gain=gain + 2.0),
        noise(start + 0.01, 0.55, 'pink', env=decay(0.55, 0.004), filt=bp(900.0, 0.7), gain=gain + 8.0),
        rumble(start + 0.02, 160.0, 1.3, gain=gain - 2.0),
    ]


def pluck(start, hz, gain=0.0, td=35.0):
    """A biwa note: a plectrum strike and a buzzy, slightly stretched string."""
    ratios = [1.0, 2.003, 3.01, 4.02, 5.04, 6.07, 7.1, 8.14]
    return [
        crack(start, gain=gain - 8.0, cutoff=3200.0, length=0.006),
        modal(start, 1.1, hz, td, modes=8, hardness=0.95, gain=gain, detune=6.0, ratios=ratios),
    ]


def bounce(start, hz, gain=0.0):
    """A rubber ball hitting the floor: a dull membrane mode and a low thump."""
    return [
        modal(start, 0.18, hz, 3.0, modes=5, hardness=0.45, gain=gain, ratios=[1.0, 1.59, 2.14, 2.3, 2.65]),
        thump(start, hz * 0.9, hz * 0.45, 0.12, gain=gain - 4.0),
    ]


ROOM = {'room': {'size': 0.9, 'decay': 0.7, 'mix': 0.12}}

sounds = [
    # ------------------------------------------------------------------ Akaza (compass): air pressure, fists
    sound('compass_cast', 'impact',
          'Akaza draws in power: a reversed air rush that lands on a deep pressure boom.', [
              rec(K, 'reverse__23127', 0.0, 0.42, gain=-4.0, filt=hp(120.0), env=swell(0.42)),
              crack(0.40, gain=-4.0, cutoff=2200.0),
              thump(0.40, 120.0, 42.0, 0.5, gain=0.0),
              rumble(0.40, 140.0, 0.8, gain=-6.0),
              rec(K, 'boom__201571', 0.40, 0.9, gain=-10.0),
          ], chain={'eq': {'low_cut_hz': 30}, **ROOM}, peak_at=0.41),
    sound('compass_slash', 'impact',
          'A fist cutting the air: a short heavy whoosh with a pressure pop.', [
              rec(K, 'whoosh_heavy__485279', 0.0, 0.16, offset=0.02, gain=0.0),
              whoosh(0.0, 0.2, 400.0, 1600.0, gain=4.0, q=1.2),
              thump(0.08, 90.0, 55.0, 0.12, gain=-12.0),
          ], vary={'pitch_cents': 120, 'time_pct': 8}),
    sound('compass_impact', 'impact',
          'A demon punch landing: body slap, a falling thump and the shockwave boom behind it.', [
              crack(0.0, gain=-3.0, cutoff=3000.0),
              rec(K, 'body_fall__321810', 0.0, 0.32, offset=0.05, gain=-2.0),
              thump(0.0, 115.0, 40.0, 0.4, gain=0.0),
              rec(K, 'boom__201571', 0.03, 0.8, gain=-9.0),
              rumble(0.02, 120.0, 0.7, gain=-8.0),
          ], chain={'eq': {'peak': {'hz': 1200, 'gain_db': 4, 'q': 0.9}}, 'saturation': {'drive': 0.3, 'mix': 0.5}, **ROOM},
          peak_at=0.0),

    # ------------------------------------------------------------------ Doma (cryo): ice
    sound('cryo_cast', 'magic',
          'Cold gathers: a frost hiss rising and ice crystals ticking into place, over a low cold bowl.', [
              noise(0.0, 0.7, 'white', env=[[0, 0.0], [0.5, 1.0], [0.7, 0.0]], filt=hp(4500.0), gain=-6.0),
              rec(K, 'bowl__271370', 0.0, 1.2, cents=-500, gain=-14.0),
              glass(0.10, 3100.0, gain=-10.0), glass(0.21, 4200.0, gain=-12.0), glass(0.30, 2600.0, gain=-9.0),
              glass(0.38, 3700.0, gain=-11.0), glass(0.45, 5200.0, gain=-13.0), glass(0.52, 2900.0, gain=-6.0),
          ], chain={'eq': {'low_cut_hz': 90}, 'room': {'size': 1.3, 'decay': 1.1, 'mix': 0.18}}),
    sound('cryo_slash', 'magic',
          'Ice growing along the stroke: a run of tiny crystal ticks over a thin cold hiss.', [
              noise(0.0, 0.26, 'white', env=decay(0.26, 0.01), filt=hp(5000.0), gain=-8.0),
              glass(0.00, 3400.0, gain=-8.0, hard=0.95), glass(0.035, 4100.0, gain=-10.0),
              glass(0.07, 2900.0, gain=-9.0), glass(0.11, 4700.0, gain=-11.0), glass(0.15, 3600.0, gain=-10.0),
          ], vary={'pitch_cents': 150, 'time_pct': 10}),
    sound('cryo_impact', 'impact',
          'Ice shatters: a sharp crack, glass shards scattering, a short icy hiss.', [
              crack(0.0, gain=-2.0, cutoff=5000.0, length=0.006),
              rec(K, 'clash__326868', 0.0, 0.16, cents=700, gain=-10.0),
              glass(0.00, 2300.0, gain=-3.0, hard=1.0), glass(0.02, 3900.0, gain=-6.0),
              glass(0.045, 2950.0, gain=-7.0), glass(0.07, 5100.0, gain=-9.0), glass(0.1, 3300.0, gain=-9.0),
              glass(0.14, 4500.0, gain=-11.0), glass(0.19, 2700.0, gain=-12.0),
              noise(0.0, 0.4, 'white', env=decay(0.4, 0.002), filt=hp(3500.0), gain=-6.0),
              thump(0.0, 140.0, 70.0, 0.12, gain=-12.0),
          ], peak_at=0.0, crackle=True),

    # ------------------------------------------------------------------ Gyutaro (sickle): blood + spinning steel
    sound('sickle_cast', 'impact',
          'Blood pulled from a wound: a wet squelch, then the sickles ring as they harden.', [
              rec(K, 'squish__495118', 0.0, 0.35, offset=0.06, gain=0.0),
              rec(K, 'clash__334169', 0.16, 0.45, cents=-300, gain=-8.0),
              modal(0.16, 0.8, 620.0, 200.0, modes=6, hardness=0.8, gain=-16.0),
          ], chain=ROOM),
    sound('sickle_slash', 'impact',
          'A spinning blood sickle: a whirring blade whoosh with a thin metallic edge.', [
              {**whoosh(0.0, 0.28, 600.0, 2600.0, gain=4.0, q=2.5), 'tremolo': {'rate_hz': 24, 'depth': 0.65}},
              rec(K, 'swing__60024', 0.0, 0.3, offset=0.02, cents=300, gain=-6.0),
              modal(0.05, 0.25, 2100.0, 90.0, modes=4, hardness=0.6, gain=-22.0),
          ], vary={'pitch_cents': 120, 'time_pct': 8}),
    sound('sickle_impact', 'impact',
          'The sickle bites: a blade cut, a wet splatter and a dull hit under it.', [
              rec(K, 'stab__649982', 0.0, 0.2, offset=0.18, gain=-2.0),
              rec(K, 'squish__495118', 0.02, 0.25, offset=0.07, gain=-4.0),
              crack(0.0, gain=-6.0, cutoff=3500.0),
              thump(0.0, 110.0, 55.0, 0.18, gain=-8.0),
          ], peak_at=0.0),

    # ------------------------------------------------------------------ Daki (obi): cloth
    sound('obi_cast', 'foley',
          'Obi sashes unfurl: a flutter of silk and a soft rush of air.', [
              rec(K, 'cloth__496188', 0.0, 0.5, gain=0.0),
              rec(K, 'cloth__494797', 0.12, 0.3, offset=0.03, cents=200, gain=-4.0),
              whoosh(0.05, 0.45, 300.0, 1100.0, gain=-2.0, q=0.9),
          ], chain=ROOM),
    sound('obi_slash', 'foley',
          'A sash whips out: a cloth swish ending in a snap.', [
              rec(K, 'cloth__494797', 0.0, 0.26, offset=0.03, gain=0.0),
              whoosh(0.0, 0.18, 500.0, 2000.0, gain=0.0, q=1.4),
              crack(0.16, gain=-8.0, cutoff=4000.0, length=0.005),
          ], vary={'pitch_cents': 120, 'time_pct': 8}),
    sound('obi_impact', 'impact',
          'The obi lashes a body: a sharp cloth crack and a dull thwack.', [
              crack(0.0, gain=-3.0, cutoff=4500.0, length=0.005),
              rec(K, 'body_fall__447922', 0.0, 0.3, gain=-4.0),
              rec(K, 'cloth__494797', 0.0, 0.2, offset=0.06, cents=-200, gain=-6.0),
              thump(0.0, 100.0, 60.0, 0.15, gain=-10.0),
          ], peak_at=0.0),

    # ------------------------------------------------------------------ Hantengu (emotion): drum, wood, thunder
    sound('emotion_cast', 'impact',
          'A khakkhara rattle and a taiko boom: the emotions split off.', [
              rec(K, 'taiko__486140', 0.12, 1.0, gain=-2.0),
              modal(0.0, 0.5, 1850.0, 160.0, modes=5, hardness=0.9, gain=-14.0),
              modal(0.04, 0.5, 2370.0, 160.0, modes=5, hardness=0.9, gain=-16.0),
              modal(0.08, 0.5, 1610.0, 160.0, modes=5, hardness=0.9, gain=-16.0),
              thump(0.12, 90.0, 45.0, 0.5, gain=-6.0),
          ], chain={'room': {'size': 1.4, 'decay': 1.0, 'mix': 0.16}}, peak_at=0.12),
    sound('emotion_slash', 'impact',
          'Wood dragons and gusts: a heavy rush with a creaking wooden crack.', [
              rec(K, 'whoosh_heavy__475135', 0.0, 0.45, offset=0.08, cents=-300, gain=0.0, filt=hp(150.0)),
              rec(K, 'stick__72189', 0.12, 0.3, offset=0.05, cents=-500, gain=-6.0),
              rumble(0.05, 180.0, 0.3, gain=-12.0),
          ], vary={'pitch_cents': 100, 'time_pct': 8}),
    sound('emotion_impact', 'impact',
          'Thunder and splintering wood: a lightning crack over a split beam.',
          lightning(0.0, gain=-4.0) + [
              rec(K, 'stick__352719', 0.01, 0.35, offset=0.06, cents=-400, gain=-4.0),
          ], chain=ROOM, peak_at=0.0, crackle=True),

    # ------------------------------------------------------------------ Nakime (spatial): biwa, shoji, wood
    sound('spatial_cast', 'magic',
          'Nakime strikes her biwa: two buzzing plucks, a fourth apart, in a big hall.',
          pluck(0.0, 147.0, gain=0.0) + pluck(0.14, 196.0, gain=-3.0),
          chain={'saturation': {'drive': 0.35, 'mix': 0.5}, 'room': {'size': 1.8, 'decay': 1.4, 'mix': 0.2}},
          peak_at=0.0, crackle=True),
    sound('spatial_slash', 'foley',
          'A shoji door slides open fast and knocks into its frame.', [
              noise(0.0, 0.26, 'pink', env=[[0, 0.0], [0.04, 1.0], [0.22, 0.7], [0.26, 0.0]],
                    filt=bp(1300.0, 1.2), gain=10.0),
              rec(K, 'stick__59988', 0.24, 0.2, offset=0.02, gain=-6.0),
          ], vary={'pitch_cents': 100, 'time_pct': 10}),
    sound('spatial_impact', 'impact',
          'A wooden pillar slams in: a heavy hollow knock and a low thud.', [
              rec(K, 'body_fall__447922', 0.0, 0.3, cents=-300, gain=-2.0),
              modal(0.0, 0.3, 180.0, 3.0, modes=6, hardness=0.75, gain=-2.0),
              modal(0.0, 0.4, 95.0, 4.0, modes=4, hardness=0.6, gain=-6.0),
              thump(0.0, 100.0, 45.0, 0.3, gain=-4.0),
          ], chain=ROOM, peak_at=0.0),

    # ------------------------------------------------------------------ Nezuko (bloodfire): fire
    sound('bloodfire_cast', 'impact',
          'Exploding Blood ignites: a whoomp of flame rising into a roar.', [
              rec(K, 'fire_whoosh__171255', 0.0, 1.0, offset=0.05, gain=0.0),
              thump(0.0, 110.0, 50.0, 0.35, gain=-6.0),
              rec(K, 'fire_crackle__462111', 0.25, 0.7, offset=0.3, gain=-14.0),
          ], chain=ROOM),
    sound('bloodfire_slash', 'impact',
          'A sweep of pink fire: a short flame whoosh.', [
              rec(K, 'fire_whoosh__260554', 0.0, 0.5, offset=0.05, gain=0.0, env=decay(0.5, 0.02), filt=hp(220.0)),
              whoosh(0.0, 0.32, 600.0, 2200.0, gain=-4.0, q=1.0),
              rec(K, 'fire_crackle__462111', 0.05, 0.3, offset=0.4, gain=-12.0),
          ], chain={'eq': {'peak': {'hz': 1500, 'gain_db': 4, 'q': 0.8}}}, vary={'pitch_cents': 150, 'time_pct': 8}),
    sound('bloodfire_impact', 'impact',
          'The blood detonates: a fireball burst with a punch of low end and crackling embers.', [
              rec(K, 'fireball__431174', 0.0, 0.55, gain=0.0),
              rec(K, 'explosion__47252', 0.0, 0.9, gain=-6.0),
              crack(0.0, gain=-6.0, cutoff=2500.0),
              thump(0.0, 100.0, 38.0, 0.45, gain=-4.0),
              rec(K, 'fire_crackle__462111', 0.15, 0.6, offset=1.0, gain=-16.0),
          ], chain=ROOM, peak_at=0.0, crackle=True),

    # ------------------------------------------------------------------ Yahaba / Susamaru (vector): arrows + temari
    sound('vector_cast', 'magic',
          'Vector arrows lock on: a rising tonal swoosh, then a temari thrown up with a bounce.', [
              whoosh(0.0, 0.35, 500.0, 2400.0, gain=0.0, q=2.0),
              fm(0.0, 0.32, [[0, 420.0], [0.3, 1250.0]], ratio=2.0, index=[[0, 1.5], [0.3, 0.3]],
                 env=decay(0.32, 0.02), gain=-14.0),
          ] + bounce(0.34, 230.0, gain=-4.0) + bounce(0.52, 250.0, gain=-10.0), chain=ROOM),
    sound('vector_slash', 'impact',
          'A temari flies past: a round whoosh that drops in pitch as it passes.', [
              {**whoosh(0.0, 0.3, 300.0, 1400.0, gain=2.0, q=1.6), 'filter': {'type': 'bandpass', 'cutoff': [[0, 1600.0], [0.3, 500.0]], 'q': 1.6}},
          ], vary={'pitch_cents': 120, 'time_pct': 8}),
    sound('vector_impact', 'impact',
          'A temari smashes in and bounces away: a hard rubber thump, two smaller bounces.',
          [crack(0.0, gain=-8.0, cutoff=2000.0)] + bounce(0.0, 180.0, gain=0.0) + bounce(0.16, 205.0, gain=-8.0)
          + bounce(0.27, 220.0, gain=-14.0) + [thump(0.0, 110.0, 45.0, 0.3, gain=-4.0)],
          peak_at=0.0),

    # ------------------------------------------------------------------ Enmu (dream): chimes, whispers
    sound('dream_cast', 'magic',
          'Sleep falls: a high temple bell, a slow shimmering bowl and a soft breath, slightly detuned and uneasy.', [
              rec(K, 'bell__148849', 0.0, 1.4, cents=700, gain=-6.0),
              rec(K, 'bowl__82901', 0.0, 1.4, offset=0.25, cents=400, gain=-10.0),
              tone(0.05, 1.2, 523.0, env=[[0, 0.0], [0.3, 1.0], [1.2, 0.0]], gain=-24.0, tremolo={'rate_hz': 5.5, 'depth': 0.5}),
              tone(0.05, 1.2, 529.0, env=[[0, 0.0], [0.3, 1.0], [1.2, 0.0]], gain=-24.0),
              rec(K, 'breath__65621', 0.1, 0.9, offset=0.12, cents=-300, gain=-14.0, filt=lp(2500.0)),
          ], chain={'room': {'size': 2.0, 'decay': 1.8, 'mix': 0.25}}),
    sound('dream_slash', 'magic',
          'A dream cut: a whispered breath whoosh with a faint chime.', [
              rec(K, 'breath__65620', 0.0, 0.4, offset=0.4, cents=200, gain=-2.0, filt=hp(400.0)),
              whoosh(0.0, 0.3, 700.0, 2600.0, gain=-4.0, q=1.2),
              modal(0.05, 0.4, 1760.0, 300.0, modes=3, hardness=0.4, gain=-20.0),
          ], vary={'pitch_cents': 120, 'time_pct': 8}, chain=ROOM),
    sound('dream_impact', 'impact',
          'A nightmare lands: a soft dark thud with a glassy chime ringing over it.', [
              thump(0.0, 95.0, 42.0, 0.4, gain=0.0),
              rec(K, 'body_fall__321810', 0.0, 0.3, offset=0.05, cents=-500, gain=-8.0),
              modal(0.0, 0.8, 1320.0, 260.0, modes=4, hardness=0.6, gain=-12.0, detune=30.0),
              modal(0.0, 0.8, 1330.0, 260.0, modes=4, hardness=0.6, gain=-14.0, detune=30.0),
          ], chain={'room': {'size': 1.6, 'decay': 1.3, 'mix': 0.2}}, peak_at=0.0),
]

# ---------------------------------------------------------------------- finishers (ultimates)
BIG = {'room': {'size': 2.0, 'decay': 1.6, 'mix': 0.2}}
sounds += [
    sound('compass_finisher', 'impact',
          'Akaza ultimate: a long pressure draw, a huge boom and a rolling shockwave.', [
              rec(K, 'reverse__23127', 0.0, 0.6, gain=-2.0, filt=hp(90.0), env=swell(0.6)),
              crack(0.58, gain=-2.0, cutoff=2400.0),
              thump(0.58, 110.0, 34.0, 0.9, gain=0.0),
              rec(K, 'boom__201571', 0.58, 1.6, gain=-4.0),
              rumble(0.6, 110.0, 1.4, gain=-4.0),
              rec(K, 'body_fall__321810', 0.58, 0.3, offset=0.05, gain=-6.0),
          ], chain={'saturation': {'drive': 0.35, 'mix': 0.5}, **BIG}, peak_at=0.59, crackle=True, variants=2),
    sound('cryo_finisher', 'impact',
          'Doma ultimate: ice groans and grows, then a whole field of crystals shatters.', [
              rec(K, 'bowl__271370', 0.0, 1.6, cents=-900, gain=-8.0),
              noise(0.0, 0.6, 'white', env=[[0, 0.0], [0.55, 1.0], [0.6, 0.0]], filt=hp(4000.0), gain=-6.0),
              crack(0.6, gain=0.0, cutoff=5000.0, length=0.008),
              rumble(0.6, 150.0, 1.0, gain=-6.0),
              noise(0.6, 0.8, 'white', env=decay(0.8, 0.002), filt=hp(3000.0), gain=-4.0),
          ] + [glass(0.6 + 0.03 * k, [2300, 3900, 2950, 5100, 3300, 4500, 2700, 3600, 4800, 2500][k % 10],
                     gain=-3.0 - k * 0.9, hard=1.0) for k in range(14)],
          chain=BIG, peak_at=0.64, crackle=True, variants=2),
    sound('sickle_finisher', 'impact',
          'Gyutaro ultimate: blades whir faster and faster, then cut together with a wet splash.', [
              {**whoosh(0.0, 0.7, 500.0, 3200.0, gain=4.0, q=2.5), 'tremolo': {'rate_hz': 30, 'depth': 0.7}},
              {**whoosh(0.2, 0.5, 700.0, 3600.0, gain=2.0, q=2.5), 'tremolo': {'rate_hz': 42, 'depth': 0.7}},
              rec(K, 'clash__334169', 0.68, 0.45, gain=-4.0),
              rec(K, 'stab__649982', 0.68, 0.2, offset=0.18, gain=-4.0),
              rec(K, 'squish__495118', 0.7, 0.3, offset=0.07, gain=-6.0),
              thump(0.68, 110.0, 45.0, 0.4, gain=-6.0),
          ], chain=BIG, peak_at=0.68, variants=2),
    sound('obi_finisher', 'foley',
          'Daki ultimate: a storm of sashes, whip after whip, ending in a heavy lash.', [
              rec(K, 'cloth__496188', 0.0, 0.5, gain=-4.0),
              whoosh(0.0, 0.8, 300.0, 1800.0, gain=0.0, q=1.0),
              crack(0.18, gain=-10.0, cutoff=4000.0, length=0.005),
              crack(0.33, gain=-8.0, cutoff=4200.0, length=0.005),
              crack(0.46, gain=-7.0, cutoff=4500.0, length=0.005),
              crack(0.62, gain=-2.0, cutoff=4500.0, length=0.006),
              rec(K, 'body_fall__447922', 0.62, 0.3, gain=-4.0),
              thump(0.62, 100.0, 50.0, 0.3, gain=-8.0),
          ], chain=BIG, peak_at=0.62, crackle=True, variants=2),
    sound('emotion_finisher', 'impact',
          'Hantengu ultimate: drum beats rolling into a double thunderclap and crashing wood.',
          [rec(K, 'taiko__486140', 0.0, 0.5, gain=-4.0), rec(K, 'taiko__486140', 0.25, 0.5, gain=-3.0)]
          + lightning(0.5, gain=-2.0) + lightning(0.72, gain=-6.0)
          + [rec(K, 'stick__352719', 0.52, 0.4, offset=0.06, cents=-700, gain=-4.0),
             thump(0.5, 90.0, 35.0, 0.8, gain=-4.0)],
          chain=BIG, peak_at=0.5, crackle=True, variants=2),
    sound('spatial_finisher', 'magic',
          'Nakime ultimate: a fast biwa strum, then the castle shifts with doors slamming everywhere.',
          pluck(0.0, 147.0, gain=-2.0) + pluck(0.07, 196.0, gain=-3.0) + pluck(0.14, 220.0, gain=-3.0)
          + pluck(0.21, 294.0, gain=-2.0)
          + [rec(K, 'body_fall__447922', 0.55, 0.3, cents=-300, gain=-4.0),
             modal(0.55, 0.3, 160.0, 3.0, modes=6, hardness=0.75, gain=-4.0),
             rec(K, 'body_fall__447922', 0.72, 0.3, cents=-500, gain=-6.0),
             modal(0.72, 0.3, 130.0, 3.0, modes=6, hardness=0.75, gain=-6.0),
             thump(0.55, 90.0, 38.0, 0.6, gain=-4.0),
             rumble(0.55, 120.0, 1.0, gain=-8.0)],
          chain={'saturation': {'drive': 0.3, 'mix': 0.4}, **BIG}, peak_at=0.55, crackle=True, variants=2),
    sound('bloodfire_finisher', 'impact',
          'Nezuko ultimate: a column of fire roars up and explodes.', [
              rec(K, 'fire_whoosh__260555', 0.0, 1.2, offset=0.05, gain=-2.0),
              rec(K, 'fireball__267887', 0.35, 0.9, gain=0.0),
              rec(K, 'explosion__47252', 0.4, 1.2, gain=-2.0),
              thump(0.55, 100.0, 32.0, 0.8, gain=-2.0),
              rec(K, 'fire_crackle__462111', 0.6, 1.0, offset=1.0, gain=-12.0),
          ], chain=BIG, peak_at=0.55, crackle=True, variants=2),
    sound('vector_finisher', 'impact',
          'Yahaba and Susamaru ultimate: a barrage of temari whooshing in and pounding down.',
          [whoosh(0.0, 0.5, 400.0, 2600.0, gain=0.0, q=2.0)]
          + [layer for k in range(5) for layer in bounce(0.35 + 0.11 * k, 170.0 + 12 * k, gain=-1.0 - 2 * k)]
          + [thump(0.35, 110.0, 40.0, 0.6, gain=-2.0), rumble(0.35, 130.0, 0.8, gain=-8.0)],
          chain=BIG, peak_at=0.35, variants=2),
    sound('dream_finisher', 'magic',
          'Enmu ultimate: a deep bell, a sinking detuned drone and a heavy dark pulse.', [
              rec(K, 'bell__131348', 0.0, 2.0, cents=-300, gain=-4.0),
              tone(0.0, 1.8, [[0, 220.0], [1.8, 196.0]], env=[[0, 0.0], [0.4, 1.0], [1.8, 0.0]], gain=-18.0,
                   tremolo={'rate_hz': 7.0, 'depth': 0.6}),
              tone(0.0, 1.8, [[0, 223.0], [1.8, 198.0]], env=[[0, 0.0], [0.4, 1.0], [1.8, 0.0]], gain=-18.0),
              thump(0.0, 80.0, 32.0, 0.9, gain=-2.0),
              rec(K, 'breath__146769', 0.2, 1.4, offset=1.2, cents=-500, gain=-14.0, filt=lp(1800.0)),
          ], chain={'room': {'size': 2.4, 'decay': 2.2, 'mix': 0.28}}, peak_at=0.0, variants=2),
]

flows = []
for art in ('compass', 'cryo', 'sickle', 'obi', 'emotion', 'spatial', 'bloodfire', 'vector', 'dream'):
    flows.append({'name': art + ': cast, stroke, hit', 'sounds': [art + '_cast', art + '_slash', art + '_impact'], 'gap': -0.05})

os.makedirs(os.path.dirname(OUT), exist_ok=True)
save(OUT, 'KIMETSU Blood Demon Arts', sounds, variants=3, flows=flows, seed=1601,
     level={'mode': 'match', 'ceiling_dbtp': -1, 'limit_db': 6},
     notes='Mono, positioned by Minecraft. Recordings: CC0 pack "kimetsu" (design/audio/SOURCES.md).')
print('wrote', OUT)
