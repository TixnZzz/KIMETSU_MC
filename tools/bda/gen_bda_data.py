"""Builds the JSON of the nine data-driven Blood Demon Arts (11 forms each) and
their design doc, from ONE table (this file). Same step engine as the twelve
breathings (ability/breath/BreathEngine); hits go through DamagePipeline.bloodArt
because BreathElement.demon() is true for these arts.

Run: python tools/bda/gen_bda_data.py
Writes:
  src/main/resources/kimetsu-eternal-night/ability/<art>/form_<n>.json
  design/bda/BDA_9_ARTS_SPEC.md          (doc: ref, per-form motion/pattern/hitbox/damage/cooldown)
  tools/bda/out/lang_bda.json           (merged into en_us.json by merge_lang.py)
  tools/bda/out/report.txt

Step helpers come from tools/breath/gen_breath_data.py (shared kit). Sizes here
are FINAL sizes (no amplify): what the hitbox is, the client draws.

Extra keys the demon side reads (BloodArtHits / BdaFx / build_bda_anims):
  fx      signature drawing of the step (FX below; client BdaFx keeps the numbers)
  tp      MOVE: instant door step (spatial)
  vp vy vup   vector throw of the hit target (power, yaw from facing, vertical)
  tpup    target dropped out of a door this many blocks up
  swap    caster and target trade places
  eff2 eff2_ticks eff2_amp   second status effect
Effect codes: 1 slow 2 poison 3 weak 4 glow 5 fatigue 6 speed 7 resist 8 regen 9 jump
              10 blind 11 nausea 12 invisible 13 strength
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'breath'))
import gen_breath_data as G  # noqa: E402  (shared step kit only; nothing runs on import)

DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'kimetsu-eternal-night', 'ability')
OUT = os.path.join(HERE, 'out')
DOC = os.path.join(ROOT, 'design', 'bda', 'BDA_9_ARTS_SPEC.md')

MOVE, CAP, SEC, SPH, PROJ, ZONE, COUNTER, GUARD, BUFF = range(9)
V = G.VIS
cap, sec, sph, proj, zone = G.cap, G.sec, G.sph, G.proj, G.zone
counter, guard, buff, home, rise, catch, pin, spiked = (G.counter, G.guard, G.buff, G.home, G.rise, G.catch,
                                                         G.pin, G.spiked)
around, march, whirl, rain, wave, lasso, shower, on = (G.around, G.march, G.whirl, G.rain, G.wave, G.lasso,
                                                       G.shower, G.on)
move = G.move

SLOW, POISON, WEAK, GLOW, FATIGUE, SPEED, RESIST, REGEN, JUMP, BLIND, NAUSEA, INVIS, STRENGTH = range(1, 14)

# Signature drawings (client/vfx/BdaFx.FX_*). Keep in sync.
FX = dict(PUNCH=1, RING=2, NEEDLE=3, LOTUS=4, ICICLE=5, FAN=6, SICKLE=7, DOME=8, OBI=9, WEB=10, BOLT=11, GUST=12,
          SPEAR=13, SCREAM=14, DRAGON=15, DOOR=16, PILLAR=17, LATTICE=18, KICK=19, CLAW=20, BLAZE=21, TEMARI=22,
          ARROW=23, EYE=24, TENDRIL=25, STATUE=26, MINE=27, SLEEP=28, BLADEFLY=29, CAGE=30, FEATHER=31,
          BLOOM=32, COMET=33, THUNDERBEAST=34, ROOTS=35, XREAP=36, VENOM=37, FLURRY=38,
          FROSTBEAM=39, SHATTER=40, RUPTURE=41, HELLPILLAR=42, AMBUSH=43, WALLS=44, PHANTOM=45, DEVOUR=46)
globals().update({'F_' + k: v for k, v in FX.items()})

# art, base id, english title, kanji
ARTS = [('compass', 1600, 'Destructive Death'), ('cryo', 1700, 'Cryokinesis'), ('sickle', 1800, 'Blood Sickles'),
        ('obi', 1900, 'Obi Manipulation'), ('emotion', 2000, 'Emotion Manifestation'),
        ('spatial', 2100, 'Spatial Manipulation'), ('bloodfire', 2200, 'Exploding Blood'),
        ('vector', 2300, 'Vector Arrows'), ('dream', 2400, 'Dream Manipulation')]


def X(step, **kw):
    """Adds keys to one step (fx, tier, vector, ...)."""
    step.update(kw)
    return step


def XS(steps, **kw):
    for st in steps:
        st.update(kw)
    return steps


def F(slot, name, cd, mt, startup, desc, steps, short=None, max_hits=None, ult=False):
    return dict(slot=slot, name=name, short=short or name.split(': ')[-1], cd=cd, mt=mt, startup=startup,
                desc=desc, steps=steps, max_hits=max_hits, ult=ult)


# ============================================================================ 1. Destructive Death (compass)
# Ref: Upper Moon Three (Mugen Train / Infinity Castle). Bare fists; every punch throws a straight
# shockwave; a light-blue 12-point snowflake compass (Compass Needle) under the feet reads the foe.
def compass():
    return [
        F(1, 'Destructive Death: Air Type', 40, 3, 3,
          'ตั้งท่าแล้วต่อยอากาศ 1 หมัด คลื่นกระแทกพุ่งเป็นเส้นตรง (เหมือนปืนลม) วงเข็มทิศขึ้นใต้เท้าตอนต่อย',
          [X(sph(0, 0.0, 0.0, 1.2, vis=V['NONE']), fx=F_NEEDLE, tier=1),
           X(proj(3, 1.4, 1, 12.0, 0.0, 2.4, 0.9, h=1.3, vis=V['THRUST'], f=0.8, knock=0.45), fx=F_PUNCH)]),
        F(2, 'Destructive Death: Disorder', 90, 3, 2,
          'ยืนหยัดแล้วรัวหมัดใส่ด้านหน้า 8 หมัด ทุกหมัดเป็นคลื่นสั้น ล็อกเป้าไว้กับที่ หมัดสุดท้ายผลักกระเด็น',
          [pin(1, 14, r=5.0, ang=120)] +
          [X(cap(2 + i, c, (0.5, ((i % 3) - 1) * 0.5, 1.2 + (i % 2) * 0.3), (4.6, ((i % 3) - 1) * 0.3, 1.2), 0.85,
                 vis=V['THRUST'], side=1 if i % 2 == 0 else -1, knock=0.05 if i < 7 else 0.9), fx=F_PUNCH)
           for i, c in enumerate(on(8, [0.4, 0.4, 0.45, 0.5]))], max_hits=4),
        F(3, 'Leg Type: Explosive Flurry', 110, 3, 2,
          'พุ่งประชิดเป้า ตรึงไว้แล้วเตะรัว 6 ครั้งสลับสูงต่ำ ทุกก้าวเท้าระเบิดอากาศใต้ฝ่าเท้า '
          'ปิดด้วยเตะหมุนระเบิดลูกใหญ่ เป้ากระเด็น',
          [home(1, -1.4, 0, ticks=2, dist=4.0, vis=V['NONE']),
           pin(2, 12, r=4.5, ang=120)] +
          [X(cap(3 + i, 0.22, (0.3, 0.5 * (1 if i % 2 == 0 else -1), 0.5 + (i % 3) * 0.5),
                 (2.4, -0.3 * (1 if i % 2 == 0 else -1), 1.6 - (i % 3) * 0.4), 0.8, vis=V['NONE'],
                 side=1 if i % 2 == 0 else -1, knock=0.02), fx=F_FLURRY, tier=1) for i in range(6)] +
          [X(sph(10, 0.9, 2.0, 2.6, ht=2.5, vis=V['NONE'], knock=1.2), fx=F_FLURRY, tier=2)], max_hits=7),
        F(4, 'Destructive Kill: Compass Needle', 140, 2, 1,
          'กางวงเข็มทิศหิมะ 12 แฉกใต้เท้า 0.9 วินาที ใครตีเข้ามาจากทุกทิศ สวนหมัดเดียวทันที (ตอบโต้ 1 ครั้ง)',
          [X(guard(0, 18, 0.35, vis=V['NONE'], r=2.0), fx=F_NEEDLE, tier=1),
           X(counter(0, 1.7, 18, 360, 4.5, vis=V['THRUST']), fx=F_PUNCH)]),
        F(5, 'Leg Type: Crown-Splitting', 110, 3, 3,
          'ล็อกเป้าข้างหน้าไว้ ก้าวพุ่งประชิดแล้วเตะเสยคาง ตามด้วยส้นเท้าจามลงกลางหัวทันที (ไม่ลอยหนี) พื้นแตกแรงกระแทกรอบเป้า',
          [pin(1, 12, r=4.5, ang=120),
           home(1, -1.4, 0, ticks=2, dist=3.0, up=0.25, flip=2),
           X(cap(3, 0.5, (0.4, 0, 0.5), (2.2, 0, 2.4), 1.0, vis=V['RISE'], lift=0.15), fx=F_KICK),
           X(sph(6, 1.6, 1.5, 3.2, ht=3.0, vis=V['SLAM'], up=-0.6, knock=0.5), fx=F_RING)]),
        F(6, 'Crushing Type: Ten Thousand Leaves Flashing Willow', 120, 4, 4,
          'ทุบกำปั้นลงพื้น คลื่นกระแทกวิ่งตรงไปข้างหน้า 4 ระลอก พื้นปริตามเส้น',
          [X(sph(3, 0.0, 1.0, 1.4, vis=V['SLAM']), fx=F_RING)] +
          XS(march(4, [0.45, 0.45, 0.45, 0.55], 2.4, 2.2, 1.6, ht=1.6, per=2, vis=V['CRACK']), fx=F_RING),
          max_hits=3),
        F(7, 'Destructive Death: Annihilation Type', 160, 2, 6,
          'ย่อตัวรวมพลัง แล้วพุ่งต่อยตรงผ่านเป้า 1 หมัดหนัก คลื่นทะลุออกด้านหลังอีก 6 บล็อก',
          [X(buff(0, 0, 0, vis=V['NONE']), fx=F_NEEDLE, tier=1),
           home(5, 1.2, 0, ticks=2, dist=5.0, vis=V['LINE']),
           X(cap(7, 2.1, (0, 0, 1.2), (6.5, 0, 1.2), 1.2, vis=V['THRUST'], knock=1.4), fx=F_PUNCH)]),
        F(8, 'Destructive Death: Demon Core Eight-Layered Pistils', 130, 5, 3,
          'ปล่อยหมัด 8 หมัดในจังหวะเดียวเป็นรูปดอกไม้ 8 กลีบ คลื่นกระแทก 8 เส้นพุ่งออกเป็นพัด 3 ระลอก ระยะ 11',
          [X(proj(3 + w * 4, 0.6, 8, 11.0, 9.0, 2.2, 0.75, h=1.2 + 0.3 * w, vis=V['THRUST'], f=0.8, knock=0.25),
             fx=F_PUNCH, tier=2 if w == 2 else 1) for w in range(3)], max_hits=3),
        F(9, 'Compass Needle: Flash Step', 160, 1, 2,
          'อ่านจิตสังหารแล้วหายไปโผล่หลังเป้า (อมตะสั้นๆ) ต่อยหลังศีรษะ 1 หมัดกระเด็นไปหน้า',
          [X(sph(0, 0.0, 0.0, 1.0, vis=V['NONE']), fx=F_NEEDLE, tier=1),
           home(1, 2.2, 0, ticks=2, dist=4.0, iframe=6, vis=V['LINE']),
           X(cap(4, 1.6, (0, 0, 1.3), (-2.6, 0, 1.3), 1.0, vis=V['THRUST'], knock=-1.1), fx=F_PUNCH)]),
        F(10, 'Leg Type: Flying Meteor Thousand Rings', 170, 2, 3,
          'เตะเสยยกเป้าลอย ตีลังกาตามขึ้นไปรัวหมัด/เตะกลางอากาศ 3 ครั้ง แล้วส้นเท้าทุบลงพื้นเป็นวงเกล็ดหิมะ',
          [home(1, -2.0, 0, ticks=2, dist=2.0),
           X(catch(3, 0.5, 20, gh=0.6, vis=V['RISE']), fx=F_PUNCH),
           rise(4, up=0.95, hang=12)] +
          [X(cap(8 + i * 2, c, (0.4, 0, 1.0), (3.0, (i - 1) * 0.4, 1.2), 0.9, vis=V['THRUST'],
                 side=1 if i % 2 == 0 else -1), fx=F_PUNCH) for i, c in enumerate([0.35, 0.35, 0.0])] +
          [X(spiked(sph(15, 0.9, 1.8, 2.6, vis=V['SLAM'], up=-0.6), 1.7), fx=F_RING)], max_hits=4),
        F(11, 'Final Type: Blue Silver Chaotic Afterglow', 300, 6, 6,
          'ท่าไม้ตาย: วงเข็มทิศยักษ์ใต้เท้า ล็อกทุกเป้ารอบตัว ร่างแยกเงาต่อยเข้ามาจาก 12 ทิศ แล้ววงคลื่นฟ้าเงินระเบิดรัศมี 7',
          [X(guard(0, 6, 0.5, vis=V['NONE']), fx=F_NEEDLE, tier=3),
           pin(2, 22, r=8.0, ang=360)] +
          XS(around(5, on(12, [0.35, 0.35, 0.4, 0.4]), 0.0, 4.5, [i * 30 for i in range(12)], per=1, r=0.9,
                    vis=V['THRUST']), fx=F_PUNCH) +
          [X(sph(19, 2.1, 0.0, 7.0, ht=3.0, vis=V['SLAM'], knock=1.1, lift=0.3), fx=F_RING)],
          max_hits=5, ult=True),
    ]


# ============================================================================ 2. Cryokinesis (cryo)
# Ref: Upper Moon Two (Infinity Castle). Golden war fans, powdered ice, ice lotus flowers,
# icicles, ice vines, two ice princess statues, a giant ice Bodhisattva.
def cryo():
    return [
        F(1, 'Scattering Lotus', 50, 4, 3,
          'สะบัดพัดคู่ ใบมีดน้ำแข็งรูปกลีบบัว 5 ใบพุ่งเป็นพัดกว้าง ระยะ 10',
          [X(proj(3, 1.3, 5, 10.0, 6.0, 1.4, 0.6, h=1.3, vis=V['FAN'], f=0.8, eff=SLOW, eff_ticks=20), fx=F_LOTUS)],
          max_hits=1),
        F(2, 'Barren Hanging Garden', 90, 4, 3,
          'ฟาดพัดลงสองจังหวะ ซ้ายแล้วขวา น้ำแข็งย้อยเป็นม่านโค้งกว้าง 160 องศา',
          [X(sec(3, 0.85, 4.8, 160, 3.0, vis=V['VCUT'], yaw=-15), fx=F_FAN),
           X(sec(7, 0.85, 4.8, 160, 3.0, vis=V['VCUT'], yaw=15, side=-1, eff=SLOW, eff_ticks=30), fx=F_ICICLE)],
          max_hits=2),
        F(3, 'Winter Icicles', 110, 4, 5,
          'ชี้พัดขึ้นฟ้า แท่งน้ำแข็ง 7 แท่งตกใส่บริเวณหน้าเป้า ตรึงช้า',
          XS(rain(5, 1.5, 7, 4.5, 5.0, h=6.0, speed=0.2, drop=0.7, r=0.8, vis=V['VCUT'], eff=SLOW, eff_ticks=30,
                  eff_amp=1), fx=F_ICICLE), max_hits=1),
        F(4, 'Lotus Leaf Ice', 80, 4, 3,
          'กวาดพัดต่ำเลียดพื้น ใบบัวน้ำแข็งแผ่เป็นวงหน้า 140 องศา ระยะ 6 เท้าเป้าถูกแช่ช้า',
          [X(sec(3, 1.3, 6.0, 140, 1.6, vis=V['WAVE'], up=0.4, eff=SLOW, eff_ticks=40, eff_amp=1), fx=F_LOTUS)]),
        F(5, 'Winter Shatter', 140, 5, 4,
          'ฟาดพัดลงพื้น แนวหนามน้ำแข็งผุดเรียงจากเท้าพุ่งไปข้างหน้า 5 จุด ยกเป้าลอยและช้า '
          'ปลายแนวผลึกยักษ์ผุดแล้วแตกกระจาย',
          [X(sec(2, 0.0, 3.0, 60, 1.6, vis=V['NONE']), fx=F_FAN)] +
          XS(march(4, [0.3, 0.3, 0.3, 0.3, 0.3], 2.0, 1.9, 1.5, ht=3.0, per=1, vis=V['NONE'], lift=0.35,
                   eff=SLOW, eff_ticks=30, eff_amp=1), fx=F_SHATTER, tier=1) +
          [X(sph(10, 0.9, 11.5, 2.6, ht=4.0, vis=V['NONE'], lift=0.6, eff=SLOW, eff_ticks=40, eff_amp=2),
             fx=F_SHATTER, tier=2)], max_hits=3),
        F(6, 'Freezing Clouds', 120, 5, 4,
          'โบกพัดใหญ่ ไอเย็นพุ่งเป็นกรวย 70 องศา ระยะ 9 แช่แข็ง (ช้ามาก 1.5 วิ)',
          [X(sec(4, 1.2, 9.0, 70, 2.6, vis=V['CONE'], knock=0.3, eff=SLOW, eff_ticks=30, eff_amp=2), fx=F_FAN)]),
        F(7, 'Lotus Vines', 130, 3, 4,
          'ดีดพัด เถาบัวน้ำแข็ง 3 เส้นแทงพุ่งไปหาเป้า พันตัวดึงไว้ 1 วินาที แล้วเถาบีบ',
          [X(cap(4, 0.0, (0.6, -1.0, 0.4), (7.5, 0.0, 1.0), 0.7, vis=V['CURVE'], bend=1.2), fx=F_TENDRIL),
           X(cap(4, 0.8, (0.6, 0.0, 0.4), (8.0, 0.0, 1.0), 0.8, vis=V['CURVE'], grab=20, gf=4.0, eff=SLOW,
                 eff_ticks=30, eff_amp=2), fx=F_TENDRIL),
           X(cap(4, 0.0, (0.6, 1.0, 0.4), (7.5, 0.0, 1.0), 0.7, vis=V['CURVE'], bend=-1.2, side=-1), fx=F_TENDRIL),
           X(sph(16, 0.7, 4.0, 1.8, ht=2.0, vis=V['SLAM']), fx=F_LOTUS)], max_hits=2),
        F(8, 'Cold White Princesses', 160, 5, 5,
          'ปั้นหญิงน้ำแข็ง 2 ร่างซ้ายขวา ทั้งคู่เป่าลำลมเยือกแข็ง 2 สายมาบรรจบที่เป้า 2 ระลอก '
          'จุดบรรจบระเบิดเป็นดอกน้ำแข็ง แช่ช้ามาก',
          [X(sph(3, 0.0, 3.0, 0.8, s=-2.2, vis=V['NONE']), fx=F_STATUE, tier=1),
           X(sph(3, 0.0, 3.0, 0.8, s=2.2, vis=V['NONE']), fx=F_STATUE, tier=1)] +
          [X(cap(t, 0.3, (3.0, sd * 2.2, 1.9), (9.0, 0.0, 1.0), 0.9, vis=V['NONE'], side=sd,
                 eff=SLOW, eff_ticks=30, eff_amp=1), fx=F_FROSTBEAM, tier=1)
           for t in (6, 10) for sd in (-1, 1)] +
          [X(sph(14, 0.9, 9.0, 3.0, ht=3.0, vis=V['NONE'], eff=SLOW, eff_ticks=50, eff_amp=3), fx=F_FROSTBEAM,
             tier=2)], max_hits=5),
        F(9, 'Crystalline Divine Child', 200, 4, 4,
          'ปั้นเด็กน้ำแข็ง 2 ตัว (กับระเบิดอัตโนมัติ) ซ้ายหน้าและขวาหน้า ใครเข้าใกล้ 2.5 บล็อก หรือครบ 2 วิ ระเบิดดอกบัว',
          [X(zone(3, 0.9, 3.0, 2.5, 2.5, 1, 0, vis=V['WAVE'], trigger=1, delay=40), fx=F_STATUE, s_off=-2.0),
           X(zone(5, 0.9, 5.0, 2.5, 2.5, 1, 0, vis=V['WAVE'], trigger=1, delay=40), fx=F_STATUE, s_off=2.0)],
          max_hits=2),
        F(10, 'Icicle Lotus Bloom', 150, 3, 4,
          'ล็อกเป้า ดอกบัวน้ำแข็งยักษ์ผลิบานจากใต้เท้าเป้า กลีบแหลมยกเป้าลอยแล้วแตก',
          [pin(2, 10, r=7.0, ang=100),
           X(sph(5, 1.1, 2.4, 2.4, ht=3.0, vis=V['RISE'], lift=0.7, eff=SLOW, eff_ticks=40, eff_amp=1), fx=F_LOTUS),
           X(sph(13, 0.8, 2.4, 3.2, vis=V['SLAM']), fx=F_ICICLE)], max_hits=2),
        F(11, 'Rime Bodhisattva of the Water Lily', 300, 6, 8,
          'ท่าไม้ตาย: รูปปั้นพระโพธิสัตว์น้ำแข็งยักษ์ผุดหลังตัว ลมหายใจเยือกแข็งคลุมรัศมี 6 สามระลอก แล้วฝ่ามือยักษ์ตบลงรัศมี 5',
          [X(guard(0, 10, 0.5, vis=V['NONE']), fx=F_STATUE, tier=3),
           X(zone(8, 0.45, 3.0, 6.0, 3.0, 30, 3, eff=SLOW, eff_ticks=40, eff_amp=2, vis=V['WAVE']), fx=F_FAN),
           X(sph(36, 2.3, 4.0, 5.0, ht=3.0, vis=V['SLAM'], knock=0.8), fx=F_STATUE)], max_hits=4, ult=True),
    ]


# ============================================================================ 3. Blood Sickles (sickle)
# Ref: Upper Moon Six brother (Entertainment District). Two blood sickles, poison, Flying Blood
# Sickles that curve and come back, Rotating Circular Slashes (a dome of spinning sickles), slow X shots.
def poison_last(steps, dot=0.3):
    hitting = [st for st in steps if st.get('coef', 0) > 0]
    hitting[-1]['dot'] = dot
    return steps


def sickle():
    pz = dict(dot=0.3)
    return [
        F(1, 'Flying Blood Sickles: Twin Buzzsaw', 50, 3, 3,
          'ขว้างเคียวเลือดยักษ์ 2 เล่มหมุนแบนเหมือนใบเลื่อย บินโค้งออกซ้ายขวาแล้วหนีบเข้าหาเป้าที่ 9 บล็อก '
          'ก่อนบินวนกลับมือ ทิ้งเส้นเลือดตามทาง (ไปโดน 1 กลับโดน 1, พิษตอนกลับ)',
          [X(cap(3, 0.65, (1.0, 0.8, 1.3), (9.0, 0.0, 1.3), 0.9, vis=V['NONE'], bend=3.2), fx=F_BLADEFLY),
           X(cap(3, 0.0, (1.0, -0.8, 1.3), (9.0, 0.0, 1.3), 0.9, vis=V['NONE'], bend=3.2, side=-1), fx=F_BLADEFLY),
           X(cap(11, 0.65, (9.0, 0.0, 1.3), (1.0, -0.8, 1.3), 0.9, vis=V['NONE'], bend=3.2, dot=0.3),
             fx=F_BLADEFLY),
           X(cap(11, 0.0, (9.0, 0.0, 1.3), (1.0, 0.8, 1.3), 0.9, vis=V['NONE'], bend=3.2, side=-1), fx=F_BLADEFLY)],
          max_hits=2),
        F(2, 'Twin Sickle Rend', 70, 2, 2,
          'ก้าวเข้าฟันกากบาทด้วยเคียวสองมือ 2 จังหวะ ระยะ 3.5 ทิ้งพิษ',
          [home(0, -2.4, 0, ticks=2, dist=1.5),
           X(cap(2, 0.7, (0.8, -1.4, 2.4), (3.6, 1.4, 0.3), 0.9, vis=V['DIAG']), fx=F_SICKLE),
           X(cap(4, 0.8, (0.8, 1.4, 2.4), (3.6, -1.4, 0.3), 0.9, vis=V['XCUT'], side=-1, **pz), fx=F_SICKLE)],
          max_hits=2),
        F(3, 'Rotating Circular Slashes', 120, 5, 3,
          'หมุนแขนทั้งสอง เคียวเลือดหมุนเป็นโดมรอบตัวรัศมี 4.5 สามรอบ',
          poison_last(XS(whirl(3, [0.55, 0.55, 0.6], 4.5, 0.0, per=4, h=3.6, vis=V['ORBIT']), fx=F_DOME)), max_hits=3),
        F(4, 'Blood Sickle Cage', 110, 4, 2,
          'ล็อกเป้าข้างหน้า แอ่งเลือดแผ่ใต้เท้าเป้า เคียวเลือด 8 เล่มงอกขึ้นจากพื้นล้อมเป็นกรง '
          'แล้วหุบปิดฟันผ่ากลางพร้อมกัน (พิษ)',
          [pin(2, 14, r=6.0, ang=100, gf=4.5),
           X(sph(3, 0.0, 4.5, 3.0, vis=V['NONE']), fx=F_CAGE, tier=1),
           X(sph(6, 0.7, 4.5, 3.0, ht=3.2, vis=V['NONE'], lift=0.3), fx=F_CAGE),
           X(sph(12, 1.3, 4.5, 2.4, ht=3.0, vis=V['NONE'], knock=0.5, dot=0.3), fx=F_CAGE, tier=2)],
          max_hits=2),
        F(5, 'Hooking Sickle', 90, 1, 3,
          'ขว้างเคียวเกี่ยวเป้าไกล 10 บล็อก แล้วกระชากเข้ามาหาตัว',
          [X(cap(3, 1.2, (0.8, 0, 1.2), (10.0, 0, 1.2), 0.8, vis=V['THRUST'], knock=-1.3, **pz), fx=F_SICKLE)]),
        F(6, 'Poisoned Blood Mark', 110, 4, 3,
          'สะบัดเคียว ยิงลำแสงเลือดพิษตรงไป 12 บล็อก ฝังรอยเลือดตลอดแนว '
          'แล้วรอยเลือดระเบิดไล่จากใกล้ไปไกลทีละจุด พิษกัดกิน',
          [X(cap(3, 0.5, (0.6, 0, 1.2), (12.0, 0, 1.0), 0.6, vis=V['NONE'], **pz), fx=F_VENOM, tier=1)] +
          XS(march(7, [0.25, 0.25, 0.25, 0.25, 0.3], 2.5, 2.2, 1.6, ht=2.0, per=1, vis=V['NONE'], **pz),
             fx=F_VENOM, tier=2), max_hits=3),
        F(7, 'Sickle Whirl Charge', 130, 4, 2,
          'หมุนตัวพุ่งไปข้างหน้า 6 บล็อก เคียวคู่หมุนตัดรอบตัว 3 รอบ',
          poison_last(XS(whirl(2, [0.5, 0.5, 0.6], 3.2, 6.0, per=3, h=2.6, vis=V['SPIN']), fx=F_DOME)), max_hits=3),
        F(8, 'Blood Sickle Onslaught', 140, 3, 3,
          'ตรึงเป้าไว้ ขว้างเคียวเลือดหมุนรัว 6 เล่มสลับซ้ายขวาเข้าเป้า '
          'แล้วเคียวยักษ์คู่ฟันไขว้กากบาทปิดจบ เลือดพิษสาด',
          [pin(2, 14, r=8.0, ang=90, gf=5.0)] +
          [X(cap(3 + i, 0.25, (0.6, 1.4 * (1 if i % 2 == 0 else -1), 1.2 + (i % 3) * 0.4),
                 (5.2, -0.5 * (1 if i % 2 == 0 else -1), 1.0), 0.8, vis=V['NONE'], bend=1.8,
                 side=1 if i % 2 == 0 else -1), fx=F_XREAP, tier=1) for i in range(6)] +
          [X(sph(12, 1.0, 5.0, 2.6, ht=3.0, vis=V['NONE'], knock=0.8, **pz), fx=F_XREAP, tier=2)], max_hits=7),
        F(9, 'Shadow Ambush', 160, 1, 2,
          'มุดหายไปโผล่ด้านหลังเป้า (อมตะสั้นๆ) ฟันเคียวสองครั้งที่หลัง',
          [home(1, 2.0, 0.8, ticks=2, dist=4.0, iframe=6, vis=V['LINE']),
           X(cap(4, 0.7, (0, 0, 1.8), (-2.6, 0, 0.6), 0.9, vis=V['DIAG'], **pz), fx=F_SICKLE),
           X(cap(6, 0.8, (0, 0, 0.6), (-2.6, 0, 1.8), 0.9, vis=V['RISE'], side=-1), fx=F_SICKLE)], max_hits=2),
        F(10, 'Blood Sickle Ascension', 170, 2, 3,
          'เกี่ยวเป้าขึ้นฟ้า กระโดดตามฟันกลางอากาศ แล้วกดลงพื้นด้วยเคียวคู่',
          [home(1, -2.0, 0, ticks=2, dist=2.0),
           X(catch(3, 0.5, 18, vis=V['RISE'], **pz), fx=F_SICKLE),
           rise(4, up=1.0, hang=10, flip=1)] +
          XS(shower(9, [0.4, 0.0, 0.4], F=1.6, h=-0.6, top=2.4, per=2, vis=V['CRESCENT']), fx=F_SICKLE) +
          [X(spiked(sph(15, 0.7, 1.6, 2.4, vis=V['SLAM'], up=-0.6), 1.8), fx=F_CLAW)], max_hits=4),
        F(11, 'Rotating Circular Slashes: Flying Blood Sickles', 300, 6, 6,
          'ท่าไม้ตาย: โดมเคียวเลือดหมุนรอบตัวรัศมี 5 สี่รอบ ดูดเป้าเข้ากลาง แล้วเคียวทั้งหมดแตกกระจายออกรัศมี 10 ทุกทิศ',
          [X(guard(0, 6, 0.4, vis=V['NONE']), fx=F_DOME, tier=3)] +
          XS(whirl(4, [0.4, 0.4, 0.4, 0.4], 5.0, 0.0, per=4, h=4.0, vis=V['ORBIT'], knock=-0.4), fx=F_DOME) +
          [X(sec(22, 1.6, 10.0, 360, 3.0, vis=V['SPIN'], knock=0.9, dot=0.4), fx=F_SICKLE)], max_hits=5, ult=True),
    ]


# ============================================================================ 4. Obi Manipulation (obi)
# Ref: Upper Moon Six sister. Pink-purple obi sashes with gold trim, razor edges, many strands
# woven with no blind spot (Eight-Layered Obi Slash), the obi stretches out and reels back.
def obi():
    return [
        F(1, 'Obi Lash', 40, 2, 2,
          'แขนชี้ ผ้าโอบิเส้นเดียวพุ่งตรงคมเหมือนดาบ ยาว 10 บล็อก แล้วม้วนกลับ',
          [X(cap(2, 1.3, (0.6, 0.3, 1.3), (10.0, 0.0, 1.2), 0.8, vis=V['THRUST'], knock=0.3), fx=F_OBI)]),
        F(2, 'Twin Obi Scissors', 70, 3, 3,
          'โอบิ 2 เส้นโค้งออกซ้าย-ขวาแล้วไขว้ตัดกันที่เป้า (ระยะ 8) เหมือนกรรไกร',
          [X(cap(3, 0.8, (0.5, -1.0, 1.2), (8.0, 1.0, 1.2), 0.8, vis=V['CURVE'], bend=-3.0), fx=F_OBI),
           X(cap(4, 0.8, (0.5, 1.0, 1.2), (8.0, -1.0, 1.2), 0.8, vis=V['CURVE'], bend=3.0, side=-1), fx=F_OBI)],
          max_hits=2),
        F(3, 'Eight-Layered Obi Slash', 130, 5, 3,
          'โอบิ 8 เส้นแผ่ออกจากตัวเป็นใยไม่มีมุมอับ ฟันพัด 150 องศา ระยะ 8',
          [X(cap(3 + (i % 2), c, (0.5, 0, 1.2 + (i % 3 - 1) * 0.4),
                 (8.0 * math.cos(math.radians(-75 + i * 150 / 7)), 8.0 * math.sin(math.radians(-75 + i * 150 / 7)),
                  1.0 + (i % 3) * 0.5), 0.7, vis=V['CURVE'], bend=(1.2 if i % 2 else -1.2), side=1 if i % 2 else -1),
             fx=F_OBI) for i, c in enumerate(on(8, [0.5, 0.6, 0.7]))], max_hits=3),
        F(4, 'Obi Coil Bind', 120, 1, 3,
          'โอบิวนพันรอบเป้าข้างหน้า 3 รอบ รัดแน่น 1.2 วิ ช้ามาก',
          [X(cap(2, 0.0, (0.5, 0, 1.2), (5.5, 0, 1.2), 0.7, vis=V['THRUST'], grab=24, gf=5.0), fx=F_OBI)] +
          XS(lasso(4, on(6, [0.5, 0.6]), 5.0, 1.3, per=2, vis=V['CURVE'], r=0.8), fx=F_OBI,
             eff=SLOW, eff_ticks=30, eff_amp=3), max_hits=2),
        F(5, 'Obi Whirlwind', 110, 5, 3,
          'โอบิ 6 เส้นหมุนรอบตัวรัศมี 6 สามรอบ',
          XS(whirl(3, [0.55, 0.55, 0.6], 6.0, 0.0, per=4, h=2.8, vis=V['ORBIT']), fx=F_WEB), max_hits=3),
        F(6, 'Obi Floor Sweep', 90, 5, 3,
          'โอบิกว้างกวาดเลียดพื้นครึ่งวง 180 องศา ระยะ 7 ปัดล้มเป้ากระเด็น',
          [X(sec(3, 1.4, 7.0, 180, 1.4, vis=V['WAVE'], up=0.4, knock=1.0, lift=0.3), fx=F_OBI)]),
        F(7, 'Obi Piercing Rain', 140, 4, 4,
          'โอบิพุ่งขึ้นฟ้าแล้วแทงลงเป็นฝน 6 เส้นใส่หน้าเป้า',
          XS(shower(4, on(6, [0.5, 0.5, 0.6]), F=4.0, h=1.0, top=5.0, per=1, r=0.8, vis=V['VCUT'], spread_s=2.2),
             fx=F_OBI), max_hits=3),
        F(8, 'Obi Reel', 130, 1, 3,
          'โอบิพุ่งเกี่ยวเป้า 11 บล็อก กระชากเข้ามา แล้วฟาดลงพื้นตรงหน้า',
          [X(cap(3, 0.6, (0.6, 0, 1.2), (11.0, 0, 1.2), 0.8, vis=V['THRUST'], knock=-1.6), fx=F_OBI),
           X(cap(11, 1.1, (1.0, 0, 4.0), (2.4, 0, 0.0), 1.1, vis=V['SLAM'], knock=0.2), fx=F_OBI)], max_hits=2),
        F(9, 'Obi Ascension', 150, 4, 3,
          'โอบิพยุงตัวลอยขึ้น แล้วกระหน่ำแทงลง 3 ระลอกเป็นพัด',
          [rise(1, up=1.0, hang=14)] +
          XS(rain(6, 0.6, 5, 4.0, 5.0, h=6.0, speed=0.25, drop=0.7, r=0.7, waves=3, vis=V['VCUT']), fx=F_OBI),
          max_hits=3),
        F(10, 'Obi Lattice Cage', 180, 4, 4,
          'โอบิ 8 เส้นสานเป็นกรงครอบเป้าข้างหน้า (รัศมี 3) บีบลงทุก 0.5 วิ 4 ครั้ง ช้า',
          [pin(2, 10, r=7.0, ang=100),
           X(zone(4, 0.45, 4.0, 3.0, 3.0, 40, 4, eff=SLOW, eff_ticks=20, eff_amp=2, vis=V['ORBIT']), fx=F_WEB)],
          max_hits=4),
        F(11, 'Eight-Layered Obi: Blossom Prison', 300, 6, 6,
          'ท่าไม้ตาย: โอบิ 16 เส้นสานเป็นโดมดอกไม้รอบตัวรัศมี 8 ตรึงทุกเป้า ฟันเข้าหาจุดกลาง 10 เส้น แล้วกลีบปิดบีบระเบิด',
          [X(guard(0, 6, 0.4, vis=V['NONE']), fx=F_WEB, tier=3),
           pin(2, 22, r=8.0, ang=360)] +
          XS(around(5, on(10, [0.35, 0.35, 0.4, 0.4]), 0.0, 6.0, [i * 36 for i in range(10)], per=1, r=0.9,
                    vis=V['CURVE'], bend=1.5), fx=F_OBI) +
          [X(sph(18, 2.1, 0.0, 6.5, ht=3.5, vis=V['SLAM'], knock=-0.6), fx=F_WEB)], max_hits=5, ult=True),
    ]


# ============================================================================ 5. Emotion Manifestation (emotion)
# Ref: Upper Moon Four (Swordsmith Village). Splits by emotion: Anger (staff, lightning), Joy (fan,
# gusts that leave leaf-shaped craters), Sorrow (cross spear), Pleasure (wings, sonic scream),
# Resentment (drums that call wood dragons). Each form shows its emotion mask above the head.
def emotion():
    return [
        F(1, 'Anger: Thunder Staff', 50, 3, 3,
          '[หน้าโกรธ] ทุบไม้เท้าลงพื้นข้างหน้า สายฟ้าผ่ารัศมี 3',
          [X(sph(3, 1.4, 2.5, 3.0, ht=2.0, vis=V['SLAM'], knock=0.3), fx=F_BOLT, mask=0)]),
        F(2, 'Anger: Rolling Thunder', 110, 4, 4,
          '[หน้าโกรธ] ชี้ไม้เท้า สายฟ้า 4 สายผ่าเดินหน้าไปทีละจังหวะ ระยะ 10',
          XS(march(4, [0.45, 0.45, 0.45, 0.5], 2.5, 2.4, 1.6, ht=2.4, per=2, vis=V['BOLT']), fx=F_BOLT, mask=0),
          max_hits=3),
        F(3, 'Joy: Fan Gust', 70, 5, 3,
          '[หน้าสุข] โบกพัดใบไม้ ลมพัดเป็นกรวย 70 องศา ระยะ 10 ผลักกระเด็นไกล',
          [X(sec(3, 1.0, 10.0, 70, 2.8, vis=V['CONE'], knock=1.8, lift=0.35), fx=F_GUST, mask=1)]),
        F(4, 'Joy: Leaf Craters', 110, 4, 4,
          '[หน้าสุข] ตบพัดลงพื้น 3 ครั้ง ลมกดพื้นเป็นหลุมรูปใบไม้เรียงไปข้างหน้า',
          XS(march(4, [0.5, 0.5, 0.6], 2.6, 2.4, 1.9, per=3, vis=V['CRACK'], knock=0.4), fx=F_GUST, mask=1),
          max_hits=3),
        F(5, 'Sorrow: Cross Spear', 60, 2, 2,
          '[หน้าเศร้า] แทงหอกไม้กางเขนพุ่งตรงยาว 8 สองครั้ง',
          [home(0, -3.2, 0, ticks=2, dist=1.2),
           X(cap(2, 0.75, (0.4, 0.2, 1.4), (8.0, 0.0, 1.3), 0.8, vis=V['THRUST']), fx=F_SPEAR, mask=2),
           X(cap(5, 0.85, (0.4, -0.2, 1.1), (8.0, 0.0, 1.2), 0.8, vis=V['THRUST'], knock=0.6), fx=F_SPEAR,
             mask=2)], max_hits=2),
        F(6, 'Sorrow: Hundred Spears', 120, 4, 3,
          '[หน้าเศร้า] แทงหอกรัว 6 ครั้งเป็นพัดหน้า 40 องศา ระยะ 7',
          [X(cap(3 + i, c, (0.4, 0, 1.3), (7.0 * math.cos(math.radians(a)), 7.0 * math.sin(math.radians(a)),
                                         1.0 + (i % 2) * 0.5), 0.7, vis=V['THRUST']), fx=F_SPEAR, mask=2)
           for i, (c, a) in enumerate(zip(on(6, [0.5, 0.55, 0.65]), [-15, 10, -5, 15, -10, 0]))], max_hits=3),
        F(7, 'Anger: Crazed Cry of Thunderdeath', 130, 5, 4,
          '[หน้าโกรธ] คำรามบ้าคลั่ง ตรึงเป้า สัตว์สายฟ้า 3 ตัวกระโจนเข้าขย้ำจากซ้าย ขวา และบน '
          'แล้วเสียงคำรามสายฟ้าระเบิดใส่เป้า มึนงง',
          [pin(2, 14, r=10.0, ang=80, gf=6.0)] +
          [X(cap(t, 0.4, (0.6, sd, ht), (6.3, 0.0, 1.0), 0.9, vis=V['NONE'], bend=2.4 if sd else 0.0,
                 side=1 if sd >= 0 else -1), fx=F_THUNDERBEAST, tier=1, mask=0)
           for t, sd, ht in ((4, -1.6, 1.2), (6, 1.6, 1.2), (8, 0.0, 3.4))] +
          [X(sph(11, 0.9, 6.0, 3.0, ht=3.0, vis=V['NONE'], knock=0.6, eff=NAUSEA, eff_ticks=60), fx=F_THUNDERBEAST,
             tier=2, mask=0)], max_hits=4),
        F(8, 'Urogi: Feather Storm', 140, 5, 2,
          '[หน้าเริงร่า] อุโรกิกางปีกใหญ่หลังไหล่ ตีปีก 2 ครั้ง ขนนกคมเป็นใบมีด 5 เล่มต่อครั้งพุ่งเป็นพัด 40° ระยะ 11 '
          'แล้วกรีดร้องคลื่นเสียงตามใส่ 80° ระยะ 8 มึนงง',
          [X(buff(0, 0, 0, vis=V['NONE']), fx=F_FEATHER, mask=3, tier=1),
           X(proj(3, 0.5, 5, 11.0, 40.0, 1.6, 0.8, h=1.7, vis=V['NONE'], f=0.5), fx=F_FEATHER, mask=3),
           X(proj(7, 0.5, 5, 11.0, 40.0, 1.6, 0.8, h=1.1, vis=V['NONE'], f=0.5), fx=F_FEATHER, mask=3),
           X(sec(11, 0.8, 8.0, 80, 2.6, vis=V['NONE'], knock=0.9, eff=NAUSEA, eff_ticks=50), fx=F_SCREAM, mask=3)],
          max_hits=3),
        F(9, 'Resentment: Countless Striking Trees', 150, 4, 5,
          '[หน้าเคียดแค้น] ตีกลอง รากไม้นับไม่ถ้วนผุดจากพื้นรอบเป้า โค้งขึ้นแล้วแทงลงใส่ทีละราก 5 ครั้ง '
          'ปิดด้วยรากทั้งป่าแทงขึ้นพร้อมกัน ยกเป้าลอย',
          [X(buff(0, 0, 0, vis=V['NONE']), fx=F_DRAGON, mask=4, tier=1),
           pin(2, 16, r=9.0, ang=90, gf=6.0)] +
          [X(sph(4 + i * 2, 0.3, 6.0 + df, 1.6, s=ds, ht=2.0, vis=V['NONE']), fx=F_ROOTS, tier=1, mask=4)
           for i, (df, ds) in enumerate(((0.4, -0.5), (-0.3, 0.5), (0.5, 0.3), (-0.4, -0.3), (0.0, 0.0)))] +
          [X(sph(15, 1.0, 6.0, 3.2, ht=3.5, vis=V['NONE'], lift=0.6), fx=F_ROOTS, tier=2, mask=4)], max_hits=6),
        F(10, 'Resentment: Dragon Bind', 180, 3, 5,
          '[หน้าเคียดแค้น] มังกรไม้ผุดจากพื้นใต้เป้า คาบยกขึ้นแล้วฟาดลง',
          [pin(2, 8, r=8.0, ang=90),
           X(sph(5, 0.8, 3.0, 2.2, ht=3.0, vis=V['RISE'], lift=0.8, grab=12, gf=3.0, gh=2.5), fx=F_DRAGON, mask=4),
           X(spiked(sph(16, 1.1, 3.0, 2.6, vis=V['SLAM']), 1.6), fx=F_DRAGON, mask=4)], max_hits=2),
        F(11, 'Zohakuten: Five Dragons of Hatred', 300, 6, 6,
          'ท่าไม้ตาย: [หน้าเคียดแค้น] ร่างรวมโซฮาคุเท็นตีกลอง 5 ใบ: คลื่นเสียงกลองระเบิดรอบตัวรัศมี 7 ดูดเป้าค้างไว้ '
          'สายฟ้าผ่าลงรอบเป้า 6 สาย มังกรไม้ 5 หัวพุ่งเป็นพัด 2 ระลอก ระยะ 14 แล้วมังกรหัวยักษ์ผุดจากพื้นคาบขึ้นฟ้า '
          'และงับฟาดลงรัศมี 6',
          [X(guard(0, 8, 0.5, vis=V['NONE']), fx=F_DRAGON, mask=4, tier=3),
           X(sec(3, 0.5, 7.0, 360, 3.0, vis=V['WAVE'], knock=-0.6, eff=NAUSEA, eff_ticks=40), fx=F_SCREAM, mask=3),
           pin(4, 16, r=9.0, ang=360, gf=5.0)] +
          [X(sph(7 + i, 0.3, 5.0, 2.0, ht=3.0, s=((i % 3) - 1) * 2.2, vis=V['BOLT']), fx=F_BOLT, mask=0)
           for i in range(6)] +
          [X(proj(10 + w * 5, 0.7, 5, 14.0, 9.0 + w * 4.0, 1.1, 1.3, h=1.4 + w * 0.6, vis=V['THRUST'], f=1.0,
                  knock=0.3), fx=F_DRAGON, mask=4) for w in range(2)] +
          [X(sph(21, 1.0, 5.0, 3.0, ht=4.0, vis=V['RISE'], lift=0.9, grab=10, gf=5.0, gh=4.0), fx=F_DRAGON, mask=4),
           X(spiked(sph(32, 2.6, 5.0, 6.0, ht=3.5, vis=V['SLAM'], knock=0.9, lift=0.3), 2.0), fx=F_DRAGON, mask=4)],
          max_hits=6, ult=True),
    ]


# ============================================================================ 6. Spatial Manipulation (spatial)
# Ref: the biwa demon of the Infinity Castle. Each pluck opens shoji doors: under a foe (drop),
# beside the caster (step through), rooms turn into ramming pillars, walls shoot sharp slats.
def spatial():
    return [
        F(1, 'Biwa Pluck: Trapdoor', 60, 2, 4,
          'ดีดบิวะ ประตูเปิดใต้เท้าเป้าข้างหน้า 6 บล็อก เป้าหล่นจากประตูบนฟ้า 5 บล็อก',
          [X(sph(4, 0.9, 6.0, 1.8, ht=2.0, vis=V['NONE'], tpup=5.0, eff=SLOW, eff_ticks=20), fx=F_DOOR)]),
        F(2, 'Ramming Pillar', 80, 4, 4,
          'ดีดบิวะ ประตูข้างตัวเปิด เสาไม้ใหญ่พุ่งออกตรงยาว 11 กระแทกกระเด็น',
          [X(cap(4, 1.5, (-0.5, 0.8, 1.0), (11.0, 0.3, 1.0), 1.3, vis=V['THRUST'], knock=1.6), fx=F_PILLAR)]),
        F(3, 'Room Shift', 90, 2, 3,
          'ดีดบิวะ ก้าวผ่านประตูไปโผล่หลังเป้าทันที (อมตะสั้นๆ) ประตูปิดกระแทกเป้า',
          [X(home(2, 2.5, 0, ticks=1, dist=7.0, iframe=6), tp=1, fx=F_DOOR, tier=1),
           X(sph(4, 1.2, -2.0, 2.0, ht=2.0, vis=V['SLAM'], knock=0.6), fx=F_DOOR)]),
        F(4, 'Shoji Crush', 110, 3, 4,
          'บานประตูโชจิ 2 บานโผล่ซ้ายขวาเป้า ปิดกระแทกเข้าหากัน',
          [X(cap(4, 0.8, (5.0, -3.5, 1.2), (5.0, -0.2, 1.2), 1.2, vis=V['HCUT']), fx=F_DOOR),
           X(cap(4, 0.8, (5.0, 3.5, 1.2), (5.0, 0.2, 1.2), 1.2, vis=V['HCUT'], side=-1), fx=F_DOOR),
           X(sph(6, 0.0, 5.0, 1.6, vis=V['NONE']), fx=F_LATTICE, tier=1)], max_hits=2),
        F(5, 'Ceiling Press', 120, 3, 5,
          'ประตูบนเพดานเปิด แท่งไม้หนักทุบลงหน้าเป้ากว้าง 3 ช้าลง',
          XS(rain(5, 1.7, 3, 4.5, 3.0, h=6.0, speed=0.15, drop=0.9, r=1.3, vis=V['VCUT'], knock=0.2, eff=SLOW,
                  eff_ticks=30, eff_amp=1), fx=F_PILLAR), max_hits=1),
        F(6, 'Multi-Door Ambush', 120, 3, 3,
          'ดีดบิวะ ตรึงเป้า ประตูโชจิ 3 บานเปิดรอบเป้าทีละจังหวะ ซ้าย ขวา หลังบน '
          'แต่ละบานมีคมดาบฟันทะลุออกมา บานสุดท้ายฟันแรงกระเด็น',
          [pin(2, 16, r=10.0, ang=90, gf=6.0)] +
          [X(cap(t, c, a, b, 0.9, vis=V['NONE'], knock=k), fx=F_AMBUSH, tier=1 if t < 13 else 2)
           for t, c, a, b, k in ((5, 0.5, (4.2, -2.6, 1.6), (7.4, 1.6, 0.8), 0.05),
                                 (9, 0.5, (4.2, 2.6, 1.6), (7.4, -1.6, 0.8), 0.05),
                                 (13, 0.8, (8.8, 0.0, 3.4), (4.6, 0.0, 0.4), 1.0))], max_hits=3),
        F(7, 'Chamber Crush', 130, 4, 4,
          'ดีดบิวะ ตรึงเป้า ผนังห้องไม้ 2 บานผุดซ้ายขวาเป้า เลื่อนบีบเข้าหากัน แล้วปิดกระแทกบดเป้า ช้าลง',
          [pin(2, 14, r=10.0, ang=90, gf=6.0),
           X(sph(4, 0.0, 6.0, 3.0, vis=V['NONE']), fx=F_WALLS, tier=1),
           X(sph(12, 1.6, 6.0, 2.4, ht=3.0, vis=V['NONE'], eff=SLOW, eff_ticks=40, eff_amp=2), fx=F_WALLS, tier=2)],
          max_hits=1),
        F(8, 'Swap Rooms', 160, 1, 4,
          'ดีดบิวะสองที ประตูครอบเป้า (ระยะ 10) สลับที่กับตัวเองทันที แล้วบานปิดฟาด',
          [X(cap(4, 0.8, (0.6, 0, 1.2), (10.0, 0, 1.2), 0.9, vis=V['NONE'], swap=1), fx=F_DOOR)]),
        F(9, 'Pillar Forest', 150, 4, 4,
          'เสาไม้ผุดจากพื้นทีละต้นเดินหน้า 5 ต้น ระยะ 11 ยกเป้าลอย',
          XS(march(4, on(5, [0.45, 0.45, 0.45, 0.5]), 2.0, 2.2, 1.4, ht=3.0, per=2, vis=V['RISE'], lift=0.4),
             fx=F_PILLAR), max_hits=4),
        F(10, 'Infinite Fall', 180, 2, 4,
          'ล็อกเป้า ประตูใต้เท้าเปิด ร่วงจากเพดาน 9 บล็อก แล้วเสาพุ่งลงกระแทกซ้ำ',
          [pin(2, 6, r=8.0, ang=100),
           X(sph(4, 0.7, 3.0, 2.0, ht=2.0, vis=V['NONE'], tpup=9.0), fx=F_DOOR),
           X(cap(12, 1.3, (3.0, 0, 9.0), (3.0, 0, -0.5), 1.4, vis=V['SLAM']), fx=F_PILLAR)], max_hits=2),
        F(11, 'Infinity Castle', 300, 6, 8,
          'ท่าไม้ตาย: ดีดบิวะรัว ห้องรอบตัวรัศมี 8 กลายเป็นปราสาท ประตูเปิดทุกด้าน เสายักษ์พุ่งเข้าหากลาง 8 ทิศ แล้วพื้นยุบทุบรวม',
          [X(guard(0, 8, 0.5, vis=V['NONE']), fx=F_DOOR, tier=3),
           pin(3, 24, r=8.0, ang=360)] +
          XS(around(8, on(8, [0.45, 0.45, 0.5]), 0.0, 7.0, [i * 45 for i in range(8)], per=2, r=1.2,
                    vis=V['THRUST']), fx=F_PILLAR) +
          [X(sph(26, 2.2, 0.0, 7.0, ht=3.0, vis=V['SLAM'], tpup=4.0), fx=F_LATTICE)], max_hits=4, ult=True),
    ]


# ============================================================================ 7. Exploding Blood (bloodfire)
# Ref: the demon sister (Natagumo onward). Blood splashes red first, then ignites as bright pink
# fire with a white core; scratches end in an X; heel kicks; the flame burns (shown as a burn tick).
def bloodfire():
    bn = dict(dot=0.3)
    return [
        F(1, 'Exploding Blood: Crimson Bloom', 40, 2, 2,
          'สะบัดเลือดตัวเองเป็นพัดหยดใส่หน้า 70° แล้วพุ่งเตะตรง เลือดที่เกาะเป้าติดไฟบานเป็นดอกไฟชมพู 2 ชั้น '
          'มีเปลวพุ่งขึ้นกลางดอก',
          [X(sec(1, 0.3, 4.5, 70, 1.4, vis=V['NONE']), fx=F_BLOOM, tier=1),
           home(3, -2.0, 0, ticks=2, dist=1.6),
           X(cap(5, 0.6, (0.4, 0, 1.0), (3.2, 0, 1.2), 1.0, vis=V['NONE'], knock=0.1), fx=F_KICK),
           X(sph(8, 0.9, 2.4, 2.4, ht=2.4, vis=V['NONE'], knock=0.6, **bn), fx=F_BLOOM, tier=2)], max_hits=3),
        F(2, 'Scratch Flurry', 70, 2, 2,
          'ข่วนรัว 3 ครั้งจบด้วยกากบาท X เลือดติดไฟตามรอยเล็บ',
          [home(0, -2.4, 0, ticks=2, dist=1.4)] +
          [X(cap(2 + i * 2, c, (0.6, -1.0 * sd, 2.2), (3.0, 1.0 * sd, 0.4), 0.9, vis=V['CLAW'], side=sd),
             fx=F_CLAW) for i, (c, sd) in enumerate([(0.3, 1), (0.3, -1), (0.3, 1)])] +
          [X(cap(9, 0.6, (0.6, -1.2, 2.2), (3.2, 1.2, 0.3), 1.0, vis=V['XCUT'], **bn), fx=F_CLAW)], max_hits=3),
        F(3, 'Exploding Blood: Geyser Stomp', 100, 3, 3,
          'กระทืบเท้าลงพื้น เลือดซึมไปตามพื้นข้างหน้า แล้วเสาไฟชมพูพุ่งขึ้นเรียงทีละต้น 3 ต้น '
          'ต้นสุดท้ายใหญ่สุดยกเป้าลอย (ไม่ต้องกระโดด)',
          [X(sph(2, 0.0, 0.0, 1.6, vis=V['SLAM']), fx=F_MINE, tier=1)] +
          XS(march(4, [0.45, 0.45], 2.0, 1.9, 1.7, ht=4.0, per=2, vis=V['RISE'], lift=0.3), fx=F_BLAZE) +
          [X(sph(8, 1.0, 5.8, 2.4, ht=5.0, vis=V['RISE'], lift=0.5, **bn), fx=F_BLAZE)], max_hits=3),
        F(4, 'Exploding Blood: Rupture Detonation', 110, 4, 3,
          'สะบัดเลือด 2 หยดฝังเป็นรอยเลือดหน้าเป้าซ้ายขวา รอยติดไฟระเบิดต่อกันเป็นลูกโซ่ '
          'แล้วไฟรวมกลางระเบิดลูกใหญ่',
          [X(sph(3, 0.2, 3.5, 1.2, s=-1.5, vis=V['NONE']), fx=F_RUPTURE, tier=1),
           X(sph(4, 0.2, 5.5, 1.2, s=1.5, vis=V['NONE']), fx=F_RUPTURE, tier=1),
           X(sph(9, 0.4, 3.5, 2.4, s=-1.5, ht=2.5, vis=V['NONE'], **bn), fx=F_RUPTURE, tier=2),
           X(sph(11, 0.4, 5.5, 2.4, s=1.5, ht=2.5, vis=V['NONE'], **bn), fx=F_RUPTURE, tier=2),
           X(sph(14, 0.9, 4.5, 3.6, ht=3.5, vis=V['NONE'], knock=0.8, **bn), fx=F_RUPTURE, tier=2)],
          max_hits=4),
        F(5, 'Exploding Blood: Crimson Comet', 120, 2, 2,
          'พุ่งเท้าลงนำเข้าหาเป้าไกล 7 บล็อกเหมือนดาวหางไฟชมพู (อมตะสั้นๆ) หางไฟยาวลากตามหลัง '
          'เตะคู่กระแทกเป้ากระเด็น แล้วไฟระเบิดตรงจุดชน',
          [home(1, -1.6, 0, ticks=3, dist=7.0, iframe=3, vis=V['NONE']),
           X(cap(4, 1.4, (0.2, 0, 1.0), (3.0, 0, 1.0), 1.1, vis=V['NONE'], knock=1.4), fx=F_COMET),
           X(sph(6, 0.7, 3.2, 2.8, ht=2.5, vis=V['SLAM'], **bn), fx=F_BLAZE)], max_hits=2),
        F(6, 'Blood Trail', 110, 4, 2,
          'พุ่งผ่านเป้า 7 บล็อก ทิ้งหยดเลือดตามทาง หยดติดไฟระเบิดเรียงกันกลับมาหาตัว',
          [home(1, 2.5, 0, ticks=3, dist=7.0, iframe=3, vis=V['LINE']),
           X(cap(4, 0.6, (0, 0, 1.0), (0.4, 0, 1.0), 1.0, mark=1, vis=V['LINE']), fx=F_MINE, tier=1)] +
          XS(march(6, [0.35, 0.35, 0.4], -1.2, -2.2, 1.6, ht=2.0, per=2, vis=V['SLAM']), fx=F_BLAZE, dot=0.0) + [],
          max_hits=3),
        F(7, 'Exploding Blood Pool', 150, 5, 3,
          'กระทืบพื้นวางแอ่งเลือด (กับระเบิด) ข้างหน้า ใครเหยียบหรือครบ 3 วิ ระเบิดไฟรัศมี 3.5',
          [X(zone(3, 1.8, 2.5, 3.5, 2.5, 1, 0, vis=V['WAVE'], trigger=1, delay=60), fx=F_MINE, dot=0.3)]),
        F(8, 'Fire Wheel Kick', 100, 5, 2,
          'หมุนเตะเป็นวงล้อไฟ 2 รอบ รัศมี 4.5',
          poison_last(XS(whirl(2, [0.7, 0.8], 4.5, 2.0, per=4, h=2.4, vis=V['SPIN']), fx=F_KICK)), max_hits=2),
        F(9, 'Awakened Blood', 200, 6, 3,
          'ปลุกเลือด: เร็วขึ้นและแรงขึ้น 8 วินาที แรงระเบิดรอบตัวรัศมี 3.5 ตอนปลุก',
          [X(buff(2, SPEED, 160, 1), fx=F_BLAZE, tier=1, eff2=STRENGTH, eff2_ticks=160, eff2_amp=0),
           X(sph(3, 1.0, 0.0, 3.5, ht=2.0, vis=V['SLAM'], knock=0.8, **bn), fx=F_BLAZE)]),
        F(10, 'Exploding Blood: Hellfire Column', 150, 4, 4,
          'ตรึงเป้า วงเลือดเดือดใต้เป้า แล้วเสาไฟชมพูสูง 9 บล็อกพุ่งขึ้นเผา 3 ระลอก ยกเป้าลอย',
          [pin(2, 14, r=7.0, ang=90, gf=5.0),
           X(sph(3, 0.0, 5.0, 2.2, vis=V['NONE']), fx=F_HELLPILLAR, tier=1),
           X(sph(7, 0.4, 5.0, 2.4, ht=7.0, vis=V['NONE'], lift=0.4), fx=F_HELLPILLAR, tier=2),
           X(sph(10, 0.4, 5.0, 2.4, ht=7.0, vis=V['NONE'], lift=0.4), fx=F_HELLPILLAR, tier=2),
           X(sph(13, 0.8, 5.0, 3.0, ht=8.0, vis=V['NONE'], lift=0.9, **bn), fx=F_HELLPILLAR, tier=2)],
          max_hits=3),
        F(11, 'Exploding Blood: Crimson Pyre', 300, 6, 6,
          'ท่าไม้ตาย: ล็อกเป้า เตะรัว 5 ครั้งจากหลายมุม เลือดเกาะเต็มตัว แล้วจุดระเบิดไฟชมพูยักษ์รัศมี 6',
          [X(guard(0, 6, 0.4, vis=V['NONE']), fx=F_BLAZE, tier=3),
           home(2, -2.2, 0, ticks=2, dist=2.0),
           pin(3, 18, r=6.0, ang=200)] +
          XS(around(5, on(5, [0.35, 0.35, 0.35]), 2.0, 2.6, [0, 140, 280, 60, 200], per=2, r=0.9,
                    vis=V['CLAW']), fx=F_KICK) +
          [X(sph(18, 2.2, 2.0, 6.0, ht=3.5, vis=V['SLAM'], knock=1.0, lift=0.4, dot=0.4), fx=F_BLAZE)],
          max_hits=5, ult=True),
    ]


# ============================================================================ 8. Vector Arrows (vector)
# Ref: the arrow demon (eyes on the palms, red arrows that force a direction) with the temari demon
# (dense balls that bounce and smash). Arrows redirect anything they touch; temari carry arrows.
def vector():
    # Redesign (owner 2026-12-04: "make the whole art better"). Yahaba's palm arrows grab, yank, launch
    # and slam; Susamaru's six arms keep temari in the air at once. Every form reads as a combo of
    # the two: arrows set the target up, temari land on it.
    return [
        F(1, 'Temari: Six-Arm Fastball', 40, 2, 2,
          'ซูซามารุปาเตมาริ 3 ลูกติดกันจากสามคู่แขน ตรงไปไกล 13 ลูกสุดท้ายหนักสุดกระเด็น',
          [X(proj(2 + i * 2, c, 1, 13.0, 0.0, 2.0, 0.85, h=1.0 + 0.35 * i, vis=V['THRUST'], f=0.8,
                  knock=0.15 if i < 2 else 1.1), fx=F_TEMARI) for i, c in enumerate([0.45, 0.45, 0.8])],
          max_hits=3),
        F(2, 'Arrow: Yank and Smash', 70, 2, 2,
          'ยาฮาบะชี้ฝ่ามือ ลูกศรแดงกระชากเป้าข้างหน้า (กรวย 50° ไกล 9) เข้ามาหาตัว '
          'แล้วเตมาริทุบใส่ตอนเป้าลอยมาถึง',
          [X(sec(2, 0.35, 9.0, 50, 2.4, vis=V['WAVE'], vp=1.6, vy=180, vup=0.25), fx=F_ARROW),
           X(sph(8, 1.0, 2.0, 2.2, ht=2.0, vis=V['SLAM'], knock=0.9), fx=F_TEMARI, tier=2)], max_hits=2),
        F(3, 'Temari: Crossfire', 80, 3, 2,
          'เตมาริ 6 ลูก 2 ชุดแผ่เป็นพัดคลุมหน้า ชุดแรกต่ำ ชุดสองสูงกว่า ระยะ 12',
          [X(proj(2, 0.55, 3, 12.0, 8.0, 1.7, 0.8, h=1.2, vis=V['THRUST'], f=0.8, knock=0.3),
             fx=F_TEMARI),
           X(proj(6, 0.65, 3, 12.0, 8.0, 1.7, 0.8, h=1.6, vis=V['THRUST'], f=0.8, knock=0.6),
             fx=F_TEMARI)], max_hits=3),
        F(4, 'Arrow: Vector Slam', 110, 2, 3,
          'ลูกศรจับเป้าข้างหน้า ลากขึ้นฟ้า 2.5 บล็อก ค้างไว้ แล้วกดลูกศรชี้ลงทุ่มพื้นแตก',
          [X(catch(3, 0.5, 10, gf=3.0, gh=2.5, vis=V['RISE'], r=5.5, ang=90), fx=F_ARROW),
           X(spiked(sph(12, 1.3, 3.0, 2.6, vis=V['SLAM'], vup=-1.6), 2.0), fx=F_ARROW)], max_hits=2),
        F(5, 'Temari: Ricochet Rally', 110, 3, 3,
          'ล็อกเป้า เตมาริเด้งทะลุเป้า 6 ครั้งจากทุกทิศ (ลูกศรเปลี่ยนทิศทุกเด้ง) แล้วระเบิดตรงกลาง',
          [pin(2, 16, r=7.0, ang=100, gf=3.2)] +
          XS(around(4, on(6, [0.35, 0.35, 0.4, 0.45]), 3.2, 3.2, [0, 120, 240, 60, 180, 300], per=2, r=0.85,
                    vis=V['THRUST']), fx=F_TEMARI) +
          [X(sph(17, 0.8, 3.2, 2.4, ht=2.0, vis=V['SLAM'], knock=0.8), fx=F_TEMARI, tier=2)], max_hits=4),
        F(6, 'Arrow: Sky Launch', 120, 2, 3,
          'ลูกศรชี้ฟ้าดีดเป้าข้างหน้าขึ้นไปค้างกลางอากาศ แล้วเตมาริ 3 ลูกตามขึ้นไปตีกลางอากาศ',
          [X(catch(3, 0.5, 14, gf=3.0, gh=3.0, vis=V['RISE'], r=5.5, ang=80), fx=F_ARROW)] +
          [X(proj(7 + i * 2, 0.5 if i < 2 else 0.8, 1, 8.0, 0.0, 1.8, 1.0, h=1.6 + i * 0.7, vis=V['RISE'], f=0.8,
                  knock=0.2 if i < 2 else 1.0), fx=F_TEMARI) for i in range(3)], max_hits=3),
        F(7, 'Temari: Meteor Juggle', 130, 4, 4,
          'โยนเตมาริขึ้นฟ้า 7 ลูก ลูกศรชี้ลงลากลงมาทุ่มเป็นพรมหน้าตัว 2 ระลอก',
          XS(rain(4, 0.75, 7, 4.5, 6.0, h=7.0, speed=0.35, drop=0.8, r=1.0, waves=2, vis=V['SLAM']),
             fx=F_TEMARI), max_hits=2),
        F(8, 'Arrow: Redirect Field', 140, 2, 1,
          'กางตาฝ่ามือ ลูกศรรอบตัว 0.9 วิ ใครตีเข้ามาจากทุกทิศ ลูกศรหักทิศตีกลับ และดีดผู้โจมตีลอยไปข้างหลัง',
          [X(guard(0, 18, 0.5, vis=V['NONE'], r=2.2), fx=F_ARROW, tier=1),
           X(counter(0, 1.6, 18, 360, 4.5, vis=V['THRUST']), fx=F_ARROW)]),
        F(9, 'Arrow: Self-Vector Dash', 120, 3, 2,
          'ปักลูกศรที่ตัวเอง พุ่งเร็ว 10 บล็อก (อมตะสั้นๆ) ชนทุกอย่างกระเด็นข้าง แล้วเตมาริทุบตามหลังใส่จุดที่ชน',
          [move(1, 10.0, 3, iframe=4, vis=V['LINE']),
           X(cap(4, 0.9, (0, 0, 1.0), (0.4, 0, 1.0), 1.1, mark=1, vis=V['LINE'], vp=1.2, vy=90, vup=0.4),
             fx=F_ARROW),
           X(sph(8, 0.8, -3.0, 2.6, ht=2.0, vis=V['SLAM'], knock=0.7), fx=F_TEMARI, tier=2)],
          max_hits=3),
        F(10, 'Arrow: Vector Vortex', 170, 4, 4,
          'ลูกศรวนเป็นน้ำวนรัศมี 4 ข้างหน้า ดูดเป้าเข้ากลาง ตีทุก 0.5 วิ 4 ครั้ง '
          'แล้วเตมาริ 6 ลูกพุ่งเข้าใจกลางพร้อมกันระเบิด',
          [X(zone(4, 0.4, 4.0, 4.0, 2.5, 40, 4, vis=V['ORBIT']), fx=F_ARROW, knock=-0.8)] +
          XS(around(44, on(6, [0.3, 0.3, 0.35]), 4.0, 3.5, [0, 60, 120, 180, 240, 300], per=1, r=0.9,
                    vis=V['THRUST']), fx=F_TEMARI) +
          [X(sph(51, 1.0, 4.0, 3.0, ht=2.5, vis=V['SLAM'], knock=0.9), fx=F_TEMARI, tier=2)], max_hits=5),
        F(11, 'Arrow Rain: Hundred Temari', 300, 6, 6,
          'ท่าไม้ตาย: ตาฝ่ามือเบิกทั้งสองข้าง ลูกศรนับร้อยดูดทุกเป้ารอบตัวรัศมี 9 มาค้างกลางหน้า '
          'หกแขนปาเตมาริรัว 12 ลูกจากทุกทิศ ลูกศรยกเป้าลอย แล้วฝนเตมาริ 3 ระลอก ปิดด้วยลูกศรยักษ์ทุ่มลงพื้นรัศมี 6',
          [X(guard(0, 6, 0.4, vis=V['NONE']), fx=F_ARROW, tier=3),
           X(sec(2, 0.3, 9.0, 360, 3.0, vis=V['ORBIT'], vp=1.2, vy=180), fx=F_ARROW),
           pin(4, 18, r=9.0, ang=360, gf=4.5)] +
          XS(around(6, on(12, [0.3, 0.3, 0.3, 0.35, 0.35, 0.4]), 4.5, 3.6, [i * 30 for i in range(12)], per=1,
                    r=0.9, vis=V['THRUST']), fx=F_TEMARI) +
          [X(catch(19, 0.4, 14, gf=4.5, gh=3.5, vis=V['RISE'], r=8.0, ang=360), fx=F_ARROW)] +
          XS(rain(22, 0.5, 7, 4.5, 6.0, h=8.0, speed=0.4, drop=0.85, r=1.0, waves=3, vis=V['SLAM']),
             fx=F_TEMARI) +
          [X(spiked(sph(36, 2.0, 4.5, 6.0, ht=4.0, vis=V['SLAM'], vup=-1.8, knock=0.6), 2.2), fx=F_ARROW)],
          max_hits=6, ult=True),
    ]


# ============================================================================ 9. Dream Manipulation (dream)
# Ref: Lower Moon One (Mugen Train). A mouth/eye on the back of the hand orders "sleep", many eyes,
# flesh tendrils from the ground, the train-body. Sleep = blind + heavy slow (short in PvP).
def dream():
    return [
        F(1, 'Lullaby Eye', 60, 4, 3,
          'ยกหลังมือ ตาลืมแล้วคลื่นกล่อมนอนเป็นกรวย 50 องศา ระยะ 9 ง่วง (ช้า+มืด 1 วิ)',
          [X(sec(3, 0.9, 9.0, 50, 2.6, vis=V['WAVE'], eff=SLOW, eff_ticks=40, eff_amp=1, eff2=BLIND,
                 eff2_ticks=20), fx=F_EYE)]),
        F(2, 'Hallucinated Slash', 80, 3, 3,
          'ฟันหลอกด้วยภาพฝัน (ภาพลวงจางหายไม่โดน) แล้วคมจริงฟันสวนจากอีกฝั่ง มืดชั่วครู่',
          [X(cap(3, 0.0, (0.6, -1.6, 2.2), (5.0, 1.6, 0.4), 0.9, vis=V['NONE']), fx=F_PHANTOM, tier=1),
           X(cap(8, 1.4, (0.6, 1.6, 2.2), (5.2, -1.6, 0.4), 1.0, vis=V['NONE'], knock=0.5, eff=BLIND,
                 eff_ticks=15, side=-1), fx=F_PHANTOM, tier=2)]),
        F(3, 'Dream Devourer', 120, 4, 4,
          'ดวงตาบนหลังมือลืมกว้าง ยิงลำแสงฝันหนา 14 บล็อกกลืนกินเป้า 3 จังหวะ แล้วปากฝันงับปิดปลายลำ มืด',
          [X(cap(t, 0.35, (0.8, 0, 1.4), (14.0, 0, 1.2), 0.9, vis=V['NONE']), fx=F_DEVOUR, tier=1)
           for t in (4, 6, 8)] +
          [X(cap(10, 0.8, (0.8, 0, 1.4), (14.0, 0, 1.2), 1.3, vis=V['NONE'], knock=1.0, eff=BLIND, eff_ticks=30),
             fx=F_DEVOUR, tier=2)], max_hits=4),
        F(4, 'Forced Slumber', 180, 1, 4,
          'สะกดหลับ: แสงจากดวงตาเส้นตรง 12 บล็อก เป้าแรก มืด 2 วิ ช้ามาก มึน (PvP: หลับสั้น)',
          [X(cap(4, 0.8, (0.5, 0, 1.5), (12.0, 0, 1.5), 0.8, vis=V['THRUST'], eff=SLOW, eff_ticks=40, eff_amp=3,
                 eff2=BLIND, eff2_ticks=40), fx=F_SLEEP)]),
        F(5, 'Eye Swarm', 120, 3, 3,
          'ตานับสิบลืมรอบเป้า ยิงแสง 6 เส้นตัดผ่านเป้าจากหลายมุม',
          [pin(2, 10, r=7.0, ang=100)] +
          XS(around(4, on(6, [0.5, 0.5, 0.6]), 4.0, 3.0, [0, 60, 120, 180, 240, 300], per=1, r=0.6, tilt=0.8,
                    vis=V['THRUST']), fx=F_EYE), max_hits=3),
        F(6, 'Nightmare Grasp', 130, 2, 3,
          'หนวดเนื้อรัดเป้าข้างหน้า 1.5 วิ บีบซ้ำ 3 ครั้ง',
          [X(sph(3, 0.0, 4.0, 2.0, ht=2.5, vis=V['NONE'], grab=30, gf=4.0), fx=F_TENDRIL)] +
          XS(lasso(6, on(6, [0.5, 0.5, 0.6]), 4.0, 1.0, per=3, vis=V['CURVE'], r=0.9), fx=F_TENDRIL),
          max_hits=3),
        F(7, 'Tendril Wall', 120, 5, 3,
          'กำแพงหนวดเนื้องอกขวางหน้ากว้าง 8 อยู่ 3 วิ ใครอยู่ในแนวโดนตีทุก 1 วิและช้า',
          [X(zone(3, 0.45, 3.0, 4.0, 3.0, 60, 3, eff=SLOW, eff_ticks=30, eff_amp=1, vis=V['WAVE']), fx=F_TENDRIL)],
          max_hits=3),
        F(8, 'Tendril Uppercut', 130, 2, 3,
          'หนวดเนื้อพันเป้า ดีดขึ้นฟ้าแล้วกระแทกลงพื้น',
          [X(catch(3, 0.7, 14, gh=2.2, r=5.0, ang=100, vis=V['RISE']), fx=F_TENDRIL),
           X(spiked(sph(13, 1.0, 2.0, 2.4, vis=V['SLAM']), 1.8), fx=F_TENDRIL)], max_hits=2),
        F(9, 'Hypnotic Mirage', 200, 4, 2,
          'ภาพลวง: ตัวจริงล่องหน 4 วิ ทิ้งร่างฝันไว้ที่เดิม ร่างฝันระเบิดตาเมื่อมีคนเข้าใกล้หรือครบ 2 วิ',
          [X(buff(1, INVIS, 80, 0), fx=F_EYE, tier=1, eff2=SPEED, eff2_ticks=60, eff2_amp=0),
           X(zone(2, 1.2, 0.0, 3.0, 2.5, 1, 0, vis=V['WAVE'], trigger=1, delay=40), fx=F_SLEEP, eff=BLIND,
             eff_ticks=20)]),
        F(10, 'Flesh Carriage', 160, 4, 4,
          'หนวดเนื้อผุดจากพื้นทีละจุดเดินหน้า 5 จุด ระยะ 12',
          XS(march(4, on(5, [0.45, 0.45, 0.45, 0.55]), 2.4, 2.3, 1.6, ht=2.6, per=2, vis=V['RISE'], lift=0.3),
             fx=F_TENDRIL), max_hits=4),
        F(11, 'Endless Nightmare', 300, 6, 8,
          'ท่าไม้ตาย: ตานับร้อยลืมรอบตัวรัศมี 8 กล่อมหลับ (ช้า+มืด) 3 ระลอก ป่าหนวดเนื้อ แล้วตายักษ์ระเบิดแสงรัศมี 7',
          [X(guard(0, 8, 0.5, vis=V['NONE']), fx=F_EYE, tier=3),
           X(zone(6, 0.5, 0.0, 8.0, 3.0, 30, 3, eff=SLOW, eff_ticks=30, eff_amp=2, vis=V['WAVE']), fx=F_TENDRIL,
             eff2=BLIND, eff2_ticks=20),
           X(sph(34, 2.2, 0.0, 7.0, ht=3.5, vis=V['SLAM'], knock=0.8), fx=F_EYE)], max_hits=4, ult=True),
    ]


DESIGNS = dict(compass=compass, cryo=cryo, sickle=sickle, obi=obi, emotion=emotion, spatial=spatial,
               bloodfire=bloodfire, vector=vector, dream=dream)

REF = {
    'compass': ('Upper Moon Three: ต่อยมือเปล่า ทุกหมัดปล่อยคลื่นกระแทกตรง; Compass Needle = เกล็ดหิมะ 12 แฉกสีฟ้าใต้เท้า '
                'อ่านจิตสังหาร; ท่า Air Type / Disorder / Leg Type / Crushing Type / Annihilation Type / Final Type',
                'ฟ้า + แฟลชแดง, วงเข็มทิศใต้เท้า, เส้นคลื่นหมัดตรง, วงคลื่นกระแทก'),
    'cryo': ('Upper Moon Two: พัดทองคู่, ผงน้ำแข็ง, ดอกบัวน้ำแข็ง, น้ำแข็งย้อย, เถาบัว, รูปปั้นหญิงน้ำแข็ง, '
             'เด็กน้ำแข็ง (ร่างโคลน), พระโพธิสัตว์น้ำแข็งยักษ์',
             'ดอกบัวกลีบแหลมหลายชั้น, แท่งน้ำแข็ง, พัดโค้งคู่, ผงน้ำแข็งเป็นเกล็ด cube (ไม่ใช่หมอก)'),
    'sickle': ('Upper Moon Six (พี่ชาย): เคียวเลือดคู่, พิษ, Flying Blood Sickles บินโค้งควบคุมได้, '
               'Rotating Circular Slashes (โดมเคียวหมุน), กระสุนกากบาทช้า',
               'เคียวแดงลายร้าว, หยดเลือด, โดมวงเคียว'),
    'obi': ('Upper Moon Six (น้องสาว): ผ้าโอบิยืดได้ คมเหมือนดาบ หลายเส้นสานกันไม่มีมุมอับ (Eight-Layered Obi Slash)',
            'แถบผ้าแบนกว้าง ชมพูม่วง ขอบทอง พลิ้วเป็น sine, ม้วนกลับ'),
    'emotion': ('Upper Moon Four: แยกร่างตามอารมณ์ โกรธ (ไม้เท้าสายฟ้า), สุข (พัดลม หลุมรูปใบไม้), เศร้า (หอก), '
                'เริงร่า (ปีก คลื่นเสียง), เคียดแค้น (กลอง มังกรไม้)',
                'หน้ากากอารมณ์ลอยเหนือหัว, palette ไม้/ทอง, ทรงยืมของแต่ละอารมณ์ + มังกรไม้'),
    'spatial': ('ปีศาจบิวะแห่งปราสาทไร้ขอบเขต: ดีดบิวะ ประตูโชจิเปิดใต้เท้า/ข้างตัว, ห้องกลายเป็นเสาพุ่ง, '
                'ผนังยิงซี่คม, ย้ายคน/สลับห้อง',
                'บานประตูโชจิ (กรอบ+ตาราง lattice), เสาไม้, palette กระดาษ-ไม้'),
    'bloodfire': ('น้องสาวอสูร: เลือดสาดแดงก่อนแล้วติดไฟชมพูแกนขาว, เตะ, ข่วนจบด้วย X, ส้นเท้าลงพื้นไฟพุ่ง',
                  'หยดเลือด → ระเบิดไฟชมพู, เสาไฟ, รอยเล็บ'),
    'vector': ('อสูรลูกศร (ตาบนฝ่ามือ ลูกศรแดงบังคับทิศ) + อสูรเตมาริ (ลูกบอลหนักเด้ง)',
               'ลูกศร chevron หักมุม, ลูกเตมาริส้มแดง, ลูกศรบอกทิศบนเป้า'),
    'dream': ('Lower Moon One: ปาก/ตาหลังมือสั่ง "หลับ", ตาจำนวนมาก, หนวดเนื้อจากพื้น',
              'ตาเรืองฟ้าอมเขียว, คลื่นฝันช้า, หนวดเนื้อชมพูม่วง, zzz pixel'),
}


# ----------------------------------------------------------------------------- finish + report

# Round 2 (2026-12-04, user: "โหดกว่านี้ โอเวอร์กว่านี้"): demon arts hit harder and wider than the
# breaths. Damage stays under DamagePipeline's per-hit cap (30 % / ult 38 % max HP).
# Round 3 (same day, user: ใหญ่กว่านี้ ตีกว้างกว่านี้): sizes up again, damage a little.
# Round 4 (2026-12-04, user: บัฟให้โหดกว่านี้ + สมเหตุสมผลกับอนิเมะ): damage up again, then each art is
# shaped by what it does in the anime (PROFILE). Per-hit cap in DamagePipeline still holds.
OVER_COEF, OVER_COEF_ULT, OVER_SIZE, OVER_RANGE, OVER_CD = 1.78, 1.68, 1.55, 1.4, 0.8

# Per-art profile (anime refs, see docs spec): coef = damage, area = sector/sphere/zone radius,
# reach = capsule length, range = projectile range, dot = bleed/poison/burn, cd = cooldown, mt = extra targets.
P = dict
PROFILE = {
    # Akaza, Upper 3: pure martial artist, fastest hands; Air Type fires the punch as a shockwave.
    'compass': P(coef=1.25, area=1.0, reach=1.25, range=1.3, dot=1.0, cd=0.85, mt=0),
    # Doma, Upper 2: freezing mist and ice over huge areas, lungs freeze on a breath.
    'cryo': P(coef=1.2, area=1.3, reach=1.0, range=1.1, dot=1.5, cd=1.0, mt=2),
    # Gyutaro, Upper 6: poisoned blood sickles that home in; Rotating Circular Slashes cover a wide ring.
    'sickle': P(coef=1.25, area=1.2, reach=1.1, range=1.25, dot=1.7, cd=0.9, mt=1),
    # Daki, Upper 6: many sword-sharp sashes at once, her reach is the longest of the close arts.
    'obi': P(coef=1.1, area=1.15, reach=1.45, range=1.2, dot=1.0, cd=0.9, mt=3),
    # Hantengu, Upper 4: clones with lightning, wind, sonic scream, wood dragons (Zohakuten).
    'emotion': P(coef=1.15, area=1.3, reach=1.15, range=1.2, dot=1.0, cd=0.95, mt=2),
    # Nakime, Upper 4 (new): bends space, pillars and rooms; control more than raw damage.
    'spatial': P(coef=1.0, area=1.25, reach=1.3, range=1.2, dot=1.0, cd=0.8, mt=2),
    # Nezuko: Exploding Blood burns demons only and heals allies; burn is the damage.
    'bloodfire': P(coef=1.25, area=1.15, reach=1.0, range=1.0, dot=1.6, cd=0.9, mt=1),
    # Yahaba / Susamaru: arrows that redirect everything, temari thrown with demon strength (ranged).
    'vector': P(coef=1.1, area=1.0, reach=1.0, range=1.4, dot=1.0, cd=0.9, mt=1),
    # Enmu, Lower 1: sleep and dream control over a whole train, low raw damage.
    'dream': P(coef=1.05, area=1.35, reach=1.15, range=1.2, dot=1.2, cd=0.9, mt=3),
}


def over(steps, ult, art):
    pf = PROFILE[art]
    for st in steps:
        if st.get('coef', 0) > 0:
            st['coef'] = round(st['coef'] * (OVER_COEF_ULT if ult else OVER_COEF) * pf['coef'], 3)
        if st.get('dot', 0) > 0:
            st['dot'] = round(st['dot'] * OVER_COEF * pf['dot'], 3)
        k = st['kind']
        if k in (SEC, SPH, ZONE, COUNTER, GUARD) and st.get('r', 0) > 0:
            st['r'] = round(st['r'] * OVER_SIZE * (pf['area'] if k in (SEC, SPH, ZONE) else 1.0), 2)
        elif k == CAP:
            st['r'] = round(st['r'] * 1.9, 2)
            if st.get('f1', 0) > 2.0:
                st['f1'] = round(st['f1'] * 1.3 * pf['reach'], 2)
        elif k == PROJ:
            st['range'] = round(st['range'] * OVER_RANGE * pf['range'], 2)
            st['r'] = round(st['r'] * 1.8, 2)
        if st.get('knock', 0) > 0:
            st['knock'] = round(st['knock'] * 1.25, 2)


# ============================================================================ basic combos
# Right click, bare hands, 4 steps (DemonBasic). Pre-OVER numbers; coef 0.5/0.5/0.55/0.85 lands near Thread's
# claws (0.75/0.75/0.85/1.3) after the OVER pass. 'iv' = ticks before the next step may start.
def B(name, steps, iv=9, mt=3, desc=''):
    return dict(name=name, steps=steps, iv=iv, mt=mt, desc=desc)


BASICS = {
    'compass': [
        B('Jab: Air Shot', [X(cap(1, 0.5, (0.5, 0.3, 1.35), (3.4, 0.3, 1.35), 0.8, vis=V['THRUST'], knock=0.15), fx=F_PUNCH)],
          desc='หมัดตรงซ้าย แรงลมพุ่งสั้นๆ ตามหมัด'),
        B('Cross: Air Shot', [X(cap(1, 0.5, (0.5, -0.3, 1.3), (3.4, -0.3, 1.3), 0.8, vis=V['THRUST'], side=-1, knock=0.15),
                                fx=F_PUNCH)], desc='หมัดตรงขวา คลื่นกระแทกเส้นที่สอง'),
        B('Leg Type: Rising Kick', [X(cap(1, 0.55, (0.4, 0, 0.6), (3.0, 0, 2.2), 1.0, vis=V['RISE'], knock=0.2, lift=0.25),
                                      fx=F_KICK)], desc='เตะเสยขึ้น เป้าลอยนิดหน่อย'),
        B('Destructive Death: Air Type', [X(proj(2, 0.85, 1, 5.0, 0.0, 2.6, 1.0, h=1.3, vis=V['THRUST'], f=0.8, knock=0.9),
                                            fx=F_PUNCH, tier=2)], iv=12, desc='ปิดคอมโบด้วยหมัดอากาศ แรงกระแทกยิงไปข้างหน้า กระเด็น'),
    ],
    'cryo': [
        B('Golden Fan: Cut', [X(sec(1, 0.5, 4.0, 110, 1.2, vis=V['HCUT'], side=1, eff=SLOW, eff_ticks=20), fx=F_FAN)],
          desc='พัดทองตวัดซ้ายเป็นแผ่นน้ำแข็ง 110° ช้าลง'),
        B('Golden Fan: Return Cut', [X(sec(1, 0.5, 4.0, 110, 1.2, vis=V['HCUT'], side=-1, eff=SLOW, eff_ticks=20), fx=F_FAN)],
          desc='พัดตวัดกลับ'),
        B('Wintry Icicles', [X(proj(1, 0.55, 3, 9.0, 20.0, 2.4, 0.5, h=1.4, vis=V['THRUST'], f=0.6), fx=F_ICICLE)],
          desc='สะบัดพัดยิงน้ำแข็งย้อย 3 แท่งเป็นพัด 9 บล็อก'),
        B('Freezing Lotus', [X(sph(2, 0.85, 3.0, 2.2, vis=V['SLAM'], eff=SLOW, eff_ticks=40, eff_amp=1, knock=0.4), fx=F_LOTUS,
                               tier=2)], iv=12, desc='ดอกบัวน้ำแข็งบานตรงหน้า 3 บล็อก แช่แข็งช้าลงมาก'),
    ],
    'sickle': [
        B('Thrown Sickle', [X(proj(1, 0.5, 1, 9.0, 0.0, 2.2, 0.8, h=1.2, vis=V['CRESCENT']), fx=F_SICKLE)],
          desc='ขว้างเคียวเลือดหมุนตรงไป 9 บล็อก'),
        B('Thrown Sickle: Other Hand', [X(proj(1, 0.5, 1, 9.0, 0.0, 2.2, 0.8, h=1.0, vis=V['CRESCENT'], side=-1), fx=F_SICKLE)],
          desc='ขว้างเคียวมืออีกข้าง'),
        B('Spinning Sickle Cut', [X(sec(1, 0.55, 3.6, 220, 1.2, vis=V['SPIN']), fx=F_SICKLE)],
          desc='หมุนตัวฟันเคียวรอบด้านหน้า 220°'),
        B('Flying Blood Sickles: Cross', [X(proj(2, 0.85, 2, 10.0, 18.0, 2.4, 1.0, h=1.2, vis=V['CRESCENT'], dot=0.2),
                                            fx=F_SICKLE, tier=2)], iv=12, desc='เคียวเลือด 2 เล่มบินไขว้ 10 บล็อก โดนพิษ'),
    ],
    'obi': [
        B('Obi Lash', [X(cap(1, 0.5, (0.5, 0, 1.3), (9.0, 0.6, 1.2), 0.7, vis=V['CURVE'], bend=0.8), fx=F_OBI)],
          desc='ปล่อยผ้าโอบิพุ่งฟาดตรงไป 9 บล็อก'),
        B('Obi Lash: Return', [X(cap(1, 0.5, (0.5, 0, 1.1), (9.0, -0.6, 1.1), 0.7, vis=V['CURVE'], bend=0.8, side=-1),
                                 fx=F_OBI)], desc='ผ้าอีกเส้นฟาดสวน'),
        B('Obi Sweep', [X(sec(1, 0.55, 6.0, 140, 1.0, vis=V['HCUT']), fx=F_OBI)], desc='ผ้ากวาดกว้าง 140° รัศมี 6'),
        B('Eight-Layered Obi: Triple Lash', [X(cap(2, 0.3, (0.5, 0, 1.2), (10.0, s * 3.0, 1.2), 0.7, vis=V['CURVE'],
                                                   bend=0.5 * s, knock=0.5), fx=F_OBI, tier=2 if s == 0 else 1)
                                             for s in (-1, 0, 1)], iv=12, desc='ผ้า 3 เส้นแผ่เป็นพัดพุ่ง 10 บล็อก'),
    ],
    'emotion': [
        B('Karaku: Fan Gust', [X(sec(1, 0.5, 5.0, 90, 1.2, vis=V['FAN'], knock=0.5), fx=F_GUST, mask=1)],
          desc='คาราคุ (สุข) โบกพัดลมกระแทก 90° กระเด็น'),
        B('Sekido: Lightning Staff', [X(sph(2, 0.5, 5.0, 1.8, vis=V['BOLT']), fx=F_BOLT, mask=0)],
          desc='เซคิโด (โกรธ) ฟาดคทาสายฟ้าลงจุดหน้า 5 บล็อก'),
        B('Aizetsu: Cross Spear', [X(cap(1, 0.55, (0.5, 0, 1.2), (7.0, 0, 1.2), 0.7, vis=V['THRUST']), fx=F_SPEAR, mask=2)],
          desc='ไอเซทสึ (เศร้า) แทงหอกยาว 7 บล็อก'),
        B('Urogi: Sonic Screech', [X(sec(2, 0.85, 7.0, 60, 1.4, vis=V['CONE'], knock=0.6), fx=F_SCREAM, mask=3, tier=2)],
          iv=12, desc='อุโรกิ (สนุก) กรีดร้องคลื่นเสียงกรวย 60° ยาว 7'),
    ],
    'spatial': [
        B('Biwa: Door Slam', [X(sph(2, 0.5, 6.0, 1.5, vis=V['SLAM']), fx=F_DOOR)], desc='ดีดบิวะ ประตูโชจิกระแทกที่จุดหน้า 6 บล็อก'),
        B('Biwa: Far Door', [X(sph(2, 0.5, 8.5, 1.5, vis=V['SLAM']), fx=F_DOOR)], desc='ประตูบานถัดไปไกล 8.5 บล็อก'),
        B('Biwa: Pillar Line', [X(cap(2, 0.55, (1.0, 0, 0.2), (7.0, 0, 0.2), 0.9, vis=V['WAVE'], lift=0.3), fx=F_PILLAR)],
          desc='เสาไม้พุ่งจากพื้นเป็นแนว 7 บล็อก ดีดเป้าขึ้น'),
        B('Biwa: Drop Door', [X(sph(2, 0.85, 6.0, 2.2, vis=V['SLAM'], tpup=4), fx=F_LATTICE, tier=2)], iv=12,
          desc='เปิดประตูใต้เป้า ร่วงลงมาจากฟ้า 4 บล็อก'),
    ],
    'bloodfire': [
        B('Kick', [X(cap(1, 0.5, (0.4, 0.2, 0.8), (3.4, 0.2, 1.1), 1.1, vis=V['LINE'], dot=0.1), fx=F_KICK)],
          desc='เตะตรง เลือดติดไฟชมพู'),
        B('Spinning Kick', [X(sec(1, 0.5, 3.2, 200, 0.8, vis=V['SPIN'], dot=0.1), fx=F_KICK)], desc='เตะหมุนกวาด 200°'),
        B('Blood Claw', [X(cap(1, 0.55, (0.4, 0, 1.3), (3.6, 0, 1.1), 1.1, vis=V['CLAW']), fx=F_CLAW)], desc='ข่วนเลือด 3 เส้น'),
        B('Exploding Blood', [X(sph(2, 0.85, 2.2, 2.6, vis=V['SLAM'], dot=0.25, knock=0.6), fx=F_BLAZE, tier=2)], iv=12,
          desc='สะบัดเลือดแล้วจุดระเบิดไฟชมพูตรงหน้า'),
    ],
    'vector': [
        B('Arrow Push', [X(proj(1, 0.5, 1, 10.0, 0.0, 2.6, 0.6, h=1.2, vis=V['THRUST'], vp=0.7), fx=F_ARROW)],
          desc='ยาฮาบะชี้ฝ่ามือ ลูกศรผลักเป้าไปตามทิศ'),
        B('Temari Throw', [X(proj(1, 0.5, 1, 9.0, 0.0, 2.2, 0.8, h=1.2, vis=V['LINE']), fx=F_TEMARI)],
          desc='ซูซามารุปาลูกเทมาริ'),
        B('Arrow Yank', [X(proj(1, 0.55, 1, 10.0, 0.0, 2.6, 0.6, h=1.2, vis=V['THRUST'], vp=0.6, vy=180), fx=F_ARROW)],
          desc='ลูกศรกลับทิศ ดึงเป้าเข้าหาตัว'),
        B('Arrow Volley', [X(proj(2, 0.85, 3, 10.0, 24.0, 2.6, 0.7, h=1.2, vis=V['THRUST'], vp=1.0, vup=0.4), fx=F_ARROW,
                             tier=2)], iv=12, desc='ลูกศร 3 ดอกแผ่เป็นพัด ดีดเป้าลอยกระเด็น'),
    ],
    'dream': [
        B('Flesh Tendril', [X(cap(1, 0.5, (0.5, 0.4, 0.6), (6.0, 0.4, 1.2), 0.8, vis=V['CURVE'], bend=0.6), fx=F_TENDRIL)],
          desc='หนวดเนื้อฟาดจากพื้น 6 บล็อก'),
        B('Flesh Tendril: Other', [X(cap(1, 0.5, (0.5, -0.4, 0.6), (6.0, -0.4, 1.2), 0.8, vis=V['CURVE'], bend=0.6, side=-1),
                                     fx=F_TENDRIL)], desc='หนวดเส้นที่สอง'),
        B('Hand Eye Gaze', [X(proj(1, 0.55, 1, 9.0, 0.0, 2.6, 0.7, h=1.4, vis=V['THRUST']), fx=F_EYE)],
          desc='ดวงตาบนหลังมือยิงสายตา 9 บล็อก'),
        B('Forced Sleep: Whisper', [X(sec(2, 0.85, 6.0, 70, 1.4, vis=V['CONE'], eff=BLIND, eff_ticks=24), fx=F_SLEEP,
                                      tier=2)], iv=12, desc='กระซิบ "หลับซะ" กรวย 70° มองไม่เห็นสั้นๆ'),
    ],
}


def finish(steps, ult, art):
    """Ticks to int, OVER buff (round 2: user asked for harder, bigger demon arts), tier and shake."""
    over(steps, ult, art)
    hitting = [st for st in steps if st.get('coef', 0) > 0]
    heaviest = max(hitting, key=lambda st: (st['coef'], st['tick'])) if hitting else None
    last = max(hitting, key=lambda st: st['tick']) if hitting else None
    for st in steps:
        st['tick'] = max(0, int(st['tick']))
        if st.get('coef', 0) > 0 or st.get('spike') or st['kind'] in (ZONE, BUFF, COUNTER):
            tier = max(1, int(st.get('tier', 1)))
            if st is heaviest:
                tier = max(tier, 2)
            if ult and st is last:
                tier = 3
            st['tier'] = tier
            if tier >= 2:
                st['shake'] = max(st.get('shake', 0.0), 1.6 if tier == 2 else 2.6)
    return steps


def cd_of(f, art):
    return int(round(f['cd'] * OVER_CD * PROFILE[art]['cd'] / 5.0) * 5) if not f['ult'] else f['cd']


def total_coef(steps):
    tot = 0.0
    for st in steps:
        n = (st.get('pulses', 1) if not st.get('delay') else 1) if st['kind'] == ZONE else 1
        tot += st.get('coef', 0.0) * n + st.get('dot', 0.0)
    return tot


def reach(st):
    k = st['kind']
    if k == MOVE:
        return st.get('dist', 0)
    if k == CAP:
        return max(math.hypot(st['f0'], st['s0']), math.hypot(st['f1'], st['s1'])) + st['r']
    if k == SEC:
        return st['r']
    if k == SPH:
        return abs(st['f']) + st['r']
    if k == PROJ:
        return st['f'] + st['range']
    if k == ZONE:
        return abs(st['f']) + st['r']
    if k in (COUNTER, GUARD):
        return st.get('r', 0)
    return st.get('r', 0)


def shape(st):
    k = st['kind']
    if k == CAP:
        ln = math.dist((st['f0'], st['s0'], st['h0']), (st['f1'], st['s1'], st['h1']))
        return 'แคปซูล ยาว %.1f กว้าง %.1f' % (ln, st['r'] * 2)
    if k == SEC:
        return 'ส่วนวง %d° r%.1f' % (st['ang'], st['r'])
    if k == SPH:
        return ('ทรงกระบอก r%.1f สูง %.1f' % (st['r'], st['ht'])) if st.get('ht') else 'ทรงกลม r%.1f' % st['r']
    if k == PROJ:
        return 'กระสุน %d เส้น ระยะ %.0f r%.1f' % (st['lanes'], st['range'], st['r'])
    if k == ZONE:
        return 'โซน r%.1f %s' % (st['r'], 'กับระเบิด' if st.get('delay') else '%d จังหวะ' % st['pulses'])
    if k == COUNTER:
        return 'สวนกลับ %d°' % st['arc']
    return None


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.dirname(DOC), exist_ok=True)
    lang = {}
    report = []
    doc = [HEADER]
    for art, base, title in ARTS:
        forms = DESIGNS[art]()
        assert [f['slot'] for f in forms] == list(range(1, 12)), art
        folder = os.path.join(DATA, art)
        os.makedirs(folder, exist_ok=True)
        lang['kimetsu.art.' + art] = 'Blood Demon Art: ' + title
        lang['kimetsu.style.' + art] = 'Blood Demon Art: ' + title
        lang['item.kimetsu-eternal-night.art_scroll_' + art] = 'Demon Scroll: ' + title
        ref, look = REF[art]
        doc.append('\n## %d. %s — `%s` (id %d-%d)\n' % (len(doc), title, art, base + 1, base + 11))
        doc.append('- **Ref อนิเมะ:** ' + ref)
        doc.append('- **ภาพจำ VFX:** ' + look + ' (สเปก/texture: `design/vfx-concepts/bda/%s/`)' % art)
        doc.append('')
        doc.append('| # | ท่า | การเคลื่อนที่ / แพทเทิร์น | ระยะ | hitbox หลัก | hit | coef รวม | ดาเมจ START* | CD | เป้าสูงสุด |')
        doc.append('|---|---|---|---|---|---|---|---|---|---|')
        for f in forms:
            steps = finish([dict(st) for st in f['steps']], f['ult'], art)
            hits = [st for st in steps if st.get('coef', 0) > 0]
            values = {'ult': 1 if f['ult'] else 0, 'max_targets': f['mt'] + 2 + PROFILE[art]['mt'],
                      'max_hits': f['max_hits'] or max(1, len(hits)), 'startup': f['startup'],
                      'active': max(1, max((st['tick'] for st in steps), default=1) - f['startup']),
                      'stamina': 30 if not f['ult'] else 60, 'steps': len(steps)}
            end = G.last_tick(steps)
            values['end_tick'] = end
            values['lock_ticks'] = max(6, min(26, end + 2 if not any(s['kind'] == ZONE for s in steps)
                                          else f['startup'] + 6))
            for i, st in enumerate(steps):
                for k, v in st.items():
                    values['s%d.%s' % (i, k)] = round(float(v), 4)
            form_id = base + f['slot']
            data = {'schema_version': 1, 'id': 'kimetsu-eternal-night:ability/%s/form_%d' % (art, f['slot']),
                    'faction': 'demon', 'style': art, 'form': form_id, 'cooldown_ticks': cd_of(f, art),
                    'values': values}
            with open(os.path.join(folder, 'form_%d.json' % f['slot']), 'w', encoding='utf-8', newline='\n') as fh:
                json.dump(data, fh, indent=2)
                fh.write('\n')
            name = f['name'] + (' (Ultimate)' if f['ult'] else '')
            lang['kimetsu.form.%s.%d' % (art, f['slot'])] = name
            lang['kimetsu.form.%s.%d.short' % (art, f['slot'])] = f['short']
            tot = total_coef(steps)
            rng = max((reach(st) for st in steps), default=0)
            shapes = []
            for st in steps:
                s = shape(st)
                if s and st.get('coef', 0) > 0 and s not in shapes:
                    shapes.append(s)
            doc.append('| %d | **%s**%s | %s | %.1f | %s | %d | %.2f | %.1f | %d t / %.1f s | %d |' % (
                f['slot'], f['name'], ' (ULT)' if f['ult'] else '', f['desc'], rng, '; '.join(shapes[:2]) or '-',
                len(hits), tot, tot * 16.5 * 0.25, cd_of(f, art), cd_of(f, art) / 20.0, f['mt'] + 2 + PROFILE[art]['mt']))
            report.append('%-9s %2d %-46s cd%4d hits %2d coef %.2f end %d' % (
                art, f['slot'], f['name'][:46], cd_of(f, art), len(hits), tot, end))
        write_basics(art, base, folder, lang, doc, report)
    doc.append(FOOTER)
    with open(os.path.join(OUT, 'lang_bda.json'), 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(lang, fh, indent=2, ensure_ascii=False)
    with open(os.path.join(OUT, 'report.txt'), 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('\n'.join(report) + '\n')
    with open(DOC, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('\n'.join(doc) + '\n')
    print('\n'.join(report))


def write_basics(art, base, folder, lang, doc, report):
    doc.append('')
    doc.append('**โจมตีปกติ (คลิกขวามือเปล่า คอมโบ 4 จังหวะ):**')
    doc.append('')
    doc.append('| # | ท่า | รูปแบบ | ระยะ | coef | หน่วงก่อนจังหวะถัดไป |')
    doc.append('|---|---|---|---|---|---|')
    for n, b in enumerate(BASICS[art], 1):
        steps = finish([dict(st) for st in b['steps']], False, art)
        hits = [st for st in steps if st.get('coef', 0) > 0]
        values = {'ult': 0, 'max_targets': b['mt'] + 2, 'max_hits': 1, 'startup': 1, 'active': 2, 'stamina': 0,
                  'steps': len(steps), 'interval': b['iv']}
        end = G.last_tick(steps)
        values['end_tick'] = end
        values['lock_ticks'] = 0
        for i, st in enumerate(steps):
            for k, v in st.items():
                values['s%d.%s' % (i, k)] = round(float(v), 4)
        data = {'schema_version': 1, 'id': 'kimetsu-eternal-night:ability/%s/basic_%d' % (art, n), 'faction': 'demon',
                'style': art, 'form': base + 95 + n, 'cooldown_ticks': 0, 'values': values}
        with open(os.path.join(folder, 'basic_%d.json' % n), 'w', encoding='utf-8', newline='\n') as fh:
            json.dump(data, fh, indent=2)
            fh.write('\n')
        lang['kimetsu.basic.%s.%d' % (art, n)] = b['name']
        tot = total_coef(steps)
        doc.append('| %d | **%s** | %s | %.1f | %.2f | %d t |' % (n, b['name'], b['desc'],
                                                                 max((reach(st) for st in steps), default=0), tot, b['iv']))
        report.append('%-9s b%d %-46s coef %.2f' % (art, n, b['name'][:46], tot))


HEADER = """# Blood Demon Art 9 สาย × 11 ท่า — สเปกท่า (สร้างจาก `tools/bda/gen_bda_data.py`)

> ไฟล์นี้ถูกเขียนทับทุกครั้งที่รัน generator ให้แก้ที่ตาราง `DESIGNS` ในสคริปต์ ไม่ใช่ที่นี่

## หลักการ
- ใช้ได้เฉพาะ **อสูร** มือเปล่า (ไม่ต้องถือดาบ) วิชาเดียวต่อตัวละคร ได้จาก **คัมภีร์อสูร** (`art_scroll_<art>`) หรือ `/kimetsu art grant <player> <art>`; เรียนเองด้วย `learn` ไม่ได้
- id = 1600 + 100 × ลำดับสาย + ท่า (compass 1601-1611 … dream 2401-2411) ต่อจากปราณ Moon
- เครื่องยนต์เดียวกับปราณ 12 สาย (`ability/breath/BreathEngine`): ล็อกเป้ากลางจอตอนร่าย, ท่าลอยจับเป้าลอยตามไปด้วย (catch/rise/spike), ไม่โดน fall damage จากท่าตัวเอง, stagger ตัดท่า
- ทุก hit ผ่าน `DamagePipeline.bloodArt` (Power = 10 + STR×0.10 + TEC×0.55, ×0.25, PvP ×0.85, cap 30% max HP ต่อ hit / ult 38% **ทุกเป้า**)
- **บัฟ OVER (รอบ 3):** อสูรแรงและตีกว้างกว่าปราณโดยตั้งใจ: coef ×1.6 (ไม้ตาย ×1.5), รัศมีวง ×1.55, ความหนาเส้น ×1.9 (กระสุน ×1.8), ความยาวเส้น ×1.3, ระยะยิง ×1.4, CD ×0.8, เป้า +2 (ค่าในตารางคือค่าหลังบัฟ) ยังติด cap ต่อ hit ของ pipeline;
- **โจมตีปกติ (คลิกขวามือเปล่า):** คอมโบ 4 จังหวะเฉพาะสาย (`basic_1..4.json`, id ฐาน+96..99) เช่น Akaza ต่อยคลื่นกระแทก, Daki ปล่อยผ้าโอบิ, Gyutaro ขว้างเคียว ดูตาราง "โจมตีปกติ" ท้ายแต่ละสาย; จำกัด hit ต่อเป้าต่อการร่าย (`max_hits`) เหมือนปราณ (VFX ไม่เท่ากับจำนวน hit)
- กลไกใหม่ที่อสูรใช้ (key ใน JSON): `tp` วาร์ปผ่านประตู, `tpup` เป้าหล่นจากประตูบนฟ้า, `swap` สลับที่, `vp/vy/vup` ลูกศรบังคับทิศ, `eff2` สถานะที่สอง, effect ใหม่ มืด/มึน/ล่องหน/แรงขึ้น, `dot` = พิษ/ไฟไหม้ (2 tick ผ่าน pipeline)
- ภาพ: client วาดเองทั้งหมดใน `client/vfx/BdaFx` ตาม `fx` ต่อ step (ไม่มีรอยดาบ) ใช้ palette/texture จาก `design/vfx-concepts/bda/<art>`
- animation: `skill.<art>_<n>` ใน `rigs/player/bda.bbmodel` จาก `tools/anim/build_bda_anims.py` (ท่ามือเปล่า: หมัด/พัด/เหวี่ยงเคียว/ชี้ผ้า/ดีดบิวะ/เตะ/ฝ่ามือ)

*ดาเมจ START = coef รวม × 16.5 × 0.25 (STR/TEC 10, กับ mob ก่อน cap). ระยะ = จุดไกลสุดของ hitbox/การเคลื่อนที่ (บล็อก).
"""

FOOTER = """
## ตรวจ / ข้อจำกัด
- ตัวเลขเป็นค่าเริ่มต้นที่ออกแบบให้อยู่ในช่วงเดียวกับปราณ (`design/skill-spec-water-flame-thread.md` ข้อ 5) ยังไม่ได้วัดในเกมจริงหรือ PvP
- สถานะหลับ (Dream) = มืด + ช้ามาก แบบสั้น เพื่อไม่ให้ PvP เสียการควบคุมทั้งหมด
- Exploding Blood ในอนิเมะเผาเฉพาะอสูร: ในเกมไฟ (dot) โดนทุกเป้าเพื่อให้สายใช้ได้
- Emotion = 1 สาย 5 อารมณ์ (หน้ากากบอกอารมณ์ต่อท่า) ไม่ใช่สลับโหมด
"""

if __name__ == '__main__':
    main()
