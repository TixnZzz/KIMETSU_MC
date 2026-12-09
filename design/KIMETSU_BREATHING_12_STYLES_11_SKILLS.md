# KIMETSU: ETERNAL NIGHT — BREATHING SKILL SPECIFICATION (12 STYLES × 11 SKILLS)

> **สถานะเอกสาร:** Design Proposal v1.0 — ใช้เป็นฐานให้ AI Agent วางระบบและทำ prototype; ยังไม่ใช่ค่าที่ผ่าน playtest หรืออนุมัติเป็น final balance.
> **วันที่จัดทำ:** 2026-12-03

## 0. ขอบเขตและข้อห้ามตีความผิด

- เอกสารนี้ครอบคลุม **12 สายที่ยังต้องออกแบบเพิ่ม**: Thunder, Wind, Stone, Mist, Serpent, Sound, Insect, Flower, Love, Beast, Sun, Moon.
- Water Breathing และ Flame Breathing มีสเปก/โค้ดเดิมอยู่แล้วใน `skill-spec-water-flame-thread.md` และ **ไม่ถูกเขียนทับ** โดยเอกสารนี้. เมื่อรวม 12 สายใหม่กับ Water + Flame จะเป็น 14 Breathing Styles.
- ทุกสายมี **11 Active Techniques + 1 Passive แยกต่างหาก**. Passive ไม่นับเป็นหนึ่งใน 11 ท่า.
- จำนวน 11 ท่าเป็นจำนวนช่องสกิลที่ KIMETSU ออกแบบให้มี ไม่ได้หมายความว่าอนิเมะ/มังงะทุกสายมี canon forms 11 ท่า. รายการที่ไม่ได้มีต้นฉบับระบุชัดจะติดป้าย `KIMETSU ORIGINAL` หรือ `GAME-INSPIRED`.
- ห้าม AI Agent ตั้งชื่อท่า Original ให้ดูเหมือนเป็นชื่อท่า Canon. ห้ามอ้างว่า KIMETSU Original ปรากฏในอนิเมะ/เกม.
- ใช้ภาพ/วิดีโอจากอนิเมะและเกมเป็น **movement / composition reference เท่านั้น**. ห้าม rip model, texture, audio, animation frame หรือ asset จากเกม/อนิเมะมาใส่ Mod. ต้องสร้าง Voxel model, animation และ VFX ใหม่.
- Balance ต้องเทียบกับระบบ Water/Flame/Thread ที่มีอยู่จริงจากไฟล์ที่ผู้ใช้แนบ ไม่ใช่ตัวเลขออกแบบเดิมที่ยังไม่เคยลงโค้ด.

## 1. Reference และวิธีอ่านป้ายที่มา

| Tag | ความหมาย |
|---|---|
| `CANON` | รูปแบบท่าหรือชื่อท่าที่มีแหล่งอ้างอิงจากอนิเมะ/มังงะ/รายการเทคนิคของเรื่อง |
| `GAME REFERENCE` | ใช้ภาพการนำเสนอ จังหวะ หรือชื่อท่าที่ปรากฏใน Hinokami Chronicles; ต้องระบุว่าเป็นเกม ไม่ใช่เพิ่ม canon form ใหม่ |
| `KIMETSU ORIGINAL` | ท่าใหม่ที่ออกแบบสำหรับเซิร์ฟเวอร์ KIMETSU เพื่อเติม 11 ช่องและบทบาท gameplay |

**แหล่งอ้างอิงหลัก**
- [SEGA / Aniplex — The Hinokami Chronicles 2 Official Game Modes](https://asia.sega.com/kimetsu_hinokami2/en/mode/) — ภาพรวมโหมดต่อสู้ ตัวละครและ Dual Ultimates; ใช้ดูการจัดจังหวะและการนำเสนอเกมอย่างเป็นทางการ.
- [Hinokami Chronicles 2 Moveset Gallery](https://kimetsu-no-yaiba.fandom.com/wiki/Demon_Slayer:_Kimetsu_no_Yaiba_-_The_Hinokami_Chronicles_2/Moveset_Gallery) — fan-maintained catalogue ของชื่อท่า/รูปแบบการใช้ในเกม; ใช้เป็น secondary game reference ไม่ใช่เอกสาร API หรือแหล่ง official.
- [Breathing Style overview](https://kimetsu-no-yaiba.fandom.com/wiki/Breathing_Style) — รายชื่อสายและผู้ใช้.
- [Thunder Breathing reference](https://daddyjim.com/demon-slayer/ability/Thunder-Breathing), [Wind Breathing reference](https://daddyjim.com/demon-slayer/ability/Wind-Breathing), [Stone Breathing reference](https://daddyjim.com/demon-slayer/ability/Stone-Breathing).
- [Mist Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Mist_Breathing), [Serpent Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Serpent_Breathing), [Insect Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Insect_Breathing), [Flower Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Flower_Breathing), [Love Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Love_Breathing).
- [Sound Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Sound_Breathing), [Beast Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Beast_Breathing), [Sun/Hinokami Kagura reference list](https://jpn.fan/w/demon-slayer/breathing/), [Moon Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Moon_Breathing).

## 2. Shared combat baseline — อิงจากสเปกโค้ดเดิม

ค่าต่อไปนี้อ่านจากไฟล์ `skill-spec-water-flame-thread.md` ที่ผู้ใช้อัปโหลด. เอกสารนั้นระบุชัดว่าค่าความเสียหายคำนวณที่ STR/TEC 10/10 และ **ยังไม่ได้วัดในเกมจริง**.

```text
BreathingPower = 10 + eff(STR)*0.20 + eff(TEC)*0.45
eff(x) = x                         if x <= 100
eff(x) = 100 + (min(x,150)-100)*0.35 if x > 100
rawDamagePerHit = BreathingPower * coefficient
mcDamage = rawDamagePerHit * 0.25
if target is player: mcDamage *= 0.85
levelAdj = clamp(1 + (attackerLevel-targetLevel)*0.01, 0.85, 1.15)
perHitCap = targetMaxHP * 0.30 (normal) / 0.38 (ultimate)

At start stats STR=10, TEC=10: Power=16.5; 1.0 coefficient = 4.125 HP PvE before PvP/caps.
20 ticks = 1 second. Damage is Minecraft HP (2 HP = 1 heart).
```

### 2.1 กฎ Balance ที่ต้องใช้ร่วมกัน

- ทุก hit ต้องผ่าน `DamagePipeline.breathing`; ห้ามทำ flat damage แบบ Water รุ่นก่อนที่ไม่ผ่าน pipeline.
- ใช้ coefficient ต่อ hit และกำหนด `maxHitsPerTargetPerCast` ทุกสกิลหลายฮิต. VFX หลายชิ้นไม่เท่ากับหลาย hitbox.
- Existing pipeline ที่ระบุในไฟล์มี cap **ต่อ hit** ไม่ใช่ aggregate ต่อ cast. เพื่อป้องกัน multi-hit burst เกินควร ให้ Agent สร้าง proposal สำหรับ `perCastDamageBudget` ที่ใช้กับ Water, Flame, Thread และ 12 สายใหม่นี้ร่วมกัน; ห้ามเปิดใช้ budget ใหม่กับบางสายฝ่ายเดียวโดยไม่ regression-test ทั้งชุด.
- เป้าหมายทดลองที่เสนอ: normal cast ไม่เกิน 45% target Max HP ใน PvP; Ultimate ไม่เกิน 60% target Max HP ต่อ cast; boss target ใช้ boss-specific budget แยก. ตัวเลขนี้เป็น **balance proposal** ไม่ใช่ค่าปัจจุบันในโค้ด.
- Burning/Poison/Bleed/zone tick ต้องถูกรวมใน total coefficient budget ของสกิล ไม่ให้เป็น damage แถมไม่จำกัด.
- `PvE start damage` ในแต่ละท่าเป็น raw estimate `total coefficient × 4.125 HP` ก่อน cap, armor และ resistance; ไม่ใช่ค่ารับประกันหลังเล่นจริง.
- Current code ระบุ Stamina cost และ Mastery unlock ยังไม่มี/เป็น 0. ค่า Stamina ในเอกสารนี้จึงเป็น **ค่าที่เสนอสำหรับ Resource Framework ใหม่** ไม่ใช่ค่าปัจจุบัน.
- ตั้งต้นเพื่อออกแบบ: Human Stamina pool 100; cost ตามท่าด้านล่าง. Resource regen / exact Stat scaling ต้องทำใน Resource Framework กลางและทดสอบร่วมกับ Water/Flame.
- Global action rules เดิม: global action cooldown 2 ticks, input buffer 6 ticks; stagger 6 ticks ตัด multi-stage action. ต้องรักษากฎนี้เว้นแต่มีการอนุมัติแก้.

### 2.2 นิยามขนาด Hitbox

- `RAY`: เส้นโจมตีไปข้างหน้า; ระบุ Length × Full Width × Full Height.
- `CAPSULE`: แนว sweep/dash ของดาบ; ระบุ Path Length × Diameter/Width × Height.
- `ARC/SECTOR`: วงโจมตีรอบ/ด้านหน้า; ระบุ Radius × Total Angle × Height. Width คือความกว้างโดยประมาณที่ขอบนอก.
- `SPHERE`: ระบุ Radius (ดังนั้น diameter/full width = 2R) และ center offset.
- `CYLINDER`: ระบุ Radius (diameter = 2R) × Height.
- ทุกระยะวัดจาก root position ของผู้โจมตี ณ tick ที่เริ่ม action; hitbox ต้องตาม animation/sword path ไม่ใช่ใช้ box คงที่ลอยห่างจากดาบ.
- `Startup` คือช่วงตั้งท่าก่อน hitbox เปิด; `Active` คือช่วง hitbox เปิด; `Cooldown` นับจากเวลา server ยอมรับการใช้สกิล.

### 2.3 Mastery unlock — ค่าเสนอร่วมทุกสาย

| Skill Slot | Required Style Mastery |
|---:|---:|
| 1 | 0 |
| 2 | 5 |
| 3 | 10 |
| 4 | 15 |
| 5 | 20 |
| 6 | 30 |
| 7 | 40 |
| 8 | 50 |
| 9 | 60 |
| 10 | 75 |
| 11 | 90 |

Passive ปลดล็อกตั้งแต่ Style Mastery 0. Mastery สูงสุด 100; Mastery 100 ให้ cosmetic/title/stance reward ไม่บวก raw Damage โดยตรง. ต้องแยก Style Mastery จาก Character EXP/Level.

## 3. Thunder Breathing — ปราณอัสนี (THUNDER)

**Combat identity:** Explosive quick-draw, extreme linear mobility, short burst windows. Strong at choosing the first engagement; weaker when forced to hold ground or when dash is baited.
**Passive (not counted in 11):** Lightning Footwork — เมื่อ Perfect Dodge หรือ Dash ผ่านเป้าหมายสำเร็จ จะได้รับ **Charged Step** 1 stack นาน 4 วินาที (สูงสุด 2). แต่ละ stack เพิ่มระยะ Dash ของสกิลปราณอัสนีถัดไป 6% เท่านั้น ไม่เพิ่ม Damage; ใช้แล้วหาย 1 stack; internal cooldown 2 วินาที.
**Weapon compatibility:** Standard Katana เป็นค่าเริ่มต้น; Stinger Katana ใช้ได้แต่ลดระยะคอมโบและเพิ่มความแม่นยำ ไม่เพิ่ม Damage.
**VFX palette:** ทองเหลือง / เหลืองฟ้า / ขาวไฟฟ้า; เส้นสายเป็นเหลี่ยมและแตกแขนง ไม่ใช้สายฟ้าทึบเต็มจอ.
**Anime/Game reference:** Thunderclap and Flash, Sixfold/Eightfold/Godlike Speed, Rice Spirit, Thunder Swarm, Distant Thunder, Heat Lightning, Rumble and Flash และ Seventh Form Honoikazuchi no Kami. อ้างอิงหลักจากข้อมูลรูปแบบท่าและการเคลื่อนที่แบบ quick-draw; ท่าที่สร้างเพิ่มจะติดป้าย KIMETSU Original.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Thunderclap and Flash**<br>CANON — First Form | Quick-draw dash slash; ท่าพุ่งตัดเปิดคอมโบ | CAPSULE: path 7.0 blocks × diameter 1.35 × height 2.2; dash สูงสุด 6.5 blocks | 1 hit × 1.50 (Σ1.50) | 6.19 | 1.5s / 30t | 22 |
| 2 | **Thunderclap and Flash: Sixfold**<br>CANON VARIANT | Repeated dash chain; ไล่กดดันเป้าหมายเดี่ยว | CAPSULE: each path 6.2 × 1.25 × 2.2; 6 dash segments แต่ server อนุญาตให้เป้าหมายเดิมโดนสูงสุด 3 ครั้ง | 3 hits × 0.55 (Σ1.65) | 6.81 | 4.5s / 90t | 38 |
| 3 | **Thunderclap and Flash: Eightfold**<br>CANON VARIANT | Longer multi-dash; เสี่ยงสูงและใช้ทรัพยากรมากกว่า Sixfold | CAPSULE: each path 6.0 × 1.35 × 2.2; 8 segments, same target สูงสุด 4 hits | 4 hits × 0.55 (Σ2.20) | 9.08 | 7.5s / 150t | 48 |
| 4 | **Rice Spirit**<br>CANON — Second Form | Fan of fast cuts; กวาดเป้าหมายหลายตัวด้านหน้า | ARC: radius 4.5 × total angle 75° × height 2.5; outer width 5.5 | 3 hits × 0.55 (Σ1.65) | 6.81 | 3.5s / 70t | 30 |
| 5 | **Thunder Swarm**<br>CANON — Third Form | Circular pursuit slashes; โจมตีรอบตัวแต่ไม่ใช่ invulnerability | ARC: radius 3.4 × 360° × height 2.4 | 4 hits × 0.45 (Σ1.80) | 7.42 | 5.5s / 110t | 36 |
| 6 | **Distant Thunder**<br>CANON — Fourth Form | Ranged linear lightning cut; เปิดระยะ | PROJECTILE/RAY: range 14 × width 0.95 × height 1.6; projectile speed 1.2 blocks/tick | 1 hit × 1.40 (Σ1.40) | 5.77 | 4.0s / 80t | 28 |
| 7 | **Heat Lightning**<br>CANON — Fifth Form | Diagonal burst cut; โจมตีเฉียงและตัดทางวิ่ง | CAPSULE: diagonal path 7.5 × diameter 1.55 × height 2.6 | 2 hits × 0.90 (Σ1.80) | 7.42 | 5.5s / 110t | 34 |
| 8 | **Rumble and Flash**<br>CANON — Sixth Form | Crossing combo; กดพื้นที่เป็นสองแนว | CAPSULE: two paths each 6.5 × 1.5 × 2.4; crossing center area 2.0 × 2.0 | 2 hits × 0.90 (Σ1.80) | 7.42 | 6.5s / 130t | 42 |
| 9 | **Godlike Speed**<br>CANON VARIANT | High-risk mobility burst; เร็วมากแต่มี recovery | CAPSULE: path 9.0 × diameter 1.2 × height 2.2 | 1 hit × 1.20 (Σ1.20) | 4.95 | 11.0s / 220t | 50 |
| 10 | **Scourge Biting Thunder**<br>GAME-INSPIRED / KIMETSU ADAPTATION | Orbiting lightning chase; สร้างแรงกดดันแบบหลายมุม | ARC PATH: radius 5.0 × sweep width 1.3 × height 2.5; max 3 targets | 3 hits × 0.65 (Σ1.95) | 8.04 | 8.0s / 160t | 44 |
| 11 | **Honoikazuchi no Kami**<br>CANON — Seventh Form / ULTIMATE | Signature lightning-dragon dash; single-target finisher with readable telegraph | CAPSULE: path 10.0 × diameter 2.1 × height 3.0; final impact sphere radius 2.0 (diameter 4) | 2 hits × (1.40 + 2.30) (Σ3.70) | 15.26 | 15.0s / 300t | 70 |

### 01. Thunderclap and Flash
- **Source tag:** CANON — First Form.
- **Gameplay role:** Quick-draw dash slash; ท่าพุ่งตัดเปิดคอมโบ.
- **Hitbox:** CAPSULE: path 7.0 blocks × diameter 1.35 × height 2.2; dash สูงสุด 6.5 blocks. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.50; total coefficient **1.50**; start-stat PvE raw estimate **6.19 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 22/100; cooldown 1.5s (30 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ไม่มี hard stun; hit แรกทำให้เป้าหมายสะดุด 4 ticks เท่านั้น.
- **Animation / VFX:** ย่อตัว–ชักดาบ–พุ่งเส้นตรง–ฟันแนวนอน–เก็บดาบ; VFX เป็นสายฟ้าเส้นเดียวตามแนวคมดาบ.
- **Counterplay:** หลบด้านข้างใน startup 3 ticks; บล็อกได้ถ้าหันถูกทิศ; ชนกำแพงแล้วหยุด.

### 02. Thunderclap and Flash: Sixfold
- **Source tag:** CANON VARIANT.
- **Gameplay role:** Repeated dash chain; ไล่กดดันเป้าหมายเดี่ยว.
- **Hitbox:** CAPSULE: each path 6.2 × 1.25 × 2.2; 6 dash segments แต่ server อนุญาตให้เป้าหมายเดิมโดนสูงสุด 3 ครั้ง. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 4.5s (90 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** แต่ละโดนเว้น 3 ticks; hit 3 ทำ knockback เบา 0.25.
- **Animation / VFX:** dash สลับซ้าย/ขวาเป็นจังหวะ; หลังภาพตัวละครเป็นเหลี่ยมโปร่ง ไม่สร้าง clone entity.
- **Counterplay:** ถ้าหลบ dash แรกได้ ผู้ใช้ต้องปรับทิศเอง; ไม่ auto-track เป้าหมาย.

### 03. Thunderclap and Flash: Eightfold
- **Source tag:** CANON VARIANT.
- **Gameplay role:** Longer multi-dash; เสี่ยงสูงและใช้ทรัพยากรมากกว่า Sixfold.
- **Hitbox:** CAPSULE: each path 6.0 × 1.35 × 2.2; 8 segments, same target สูงสุด 4 hits. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 14 ticks.
- **Damage:** 4 hits × 0.55; total coefficient **2.20**; start-stat PvE raw estimate **9.08 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** หลัง hit ที่ 2 ผู้ใช้ไม่เปลี่ยนทิศอัตโนมัติ; hit สูงสุด 4 ต่อ target.
- **Animation / VFX:** พุ่งเป็นซิกแซกกว้าง 2.5 blocks; สายฟ้าตาม path ที่เกิดจริง.
- **Counterplay:** มี startup 5 ticks; ยกโล่/หลบตั้งฉากกับเส้นทางได้.

### 04. Rice Spirit
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Fan of fast cuts; กวาดเป้าหมายหลายตัวด้านหน้า.
- **Hitbox:** ARC: radius 4.5 × total angle 75° × height 2.5; outer width 5.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 7 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 3.5s (70 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit แต่ละครั้งห่าง 2 ticks; ไม่มี stun.
- **Animation / VFX:** ฟันสั้น 3 ทิศทางเป็นพัด; เส้นแสงเหลืองสามเส้นเรียงชั้น.
- **Counterplay:** ระยะประชิดและมุมด้านหลังปลอดภัย; Block ลด damage ตามระบบ Guard.

### 05. Thunder Swarm
- **Source tag:** CANON — Third Form.
- **Gameplay role:** Circular pursuit slashes; โจมตีรอบตัวแต่ไม่ใช่ invulnerability.
- **Hitbox:** ARC: radius 3.4 × 360° × height 2.4. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 10 ticks.
- **Damage:** 4 hits × 0.45; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit สูงสุด 2 ครั้งต่อเป้าหมายใน 1 cast; ไม่ดึงเป้าหมายเข้าหาตัว.
- **Animation / VFX:** วนรอบตัว 2 รอบเล็ก; VFX วงสายฟ้าแยกเป็น segment.
- **Counterplay:** มี startup 5 ticks; ผู้เล่นกระโดดออกจากวงหรือใช้ ranged attack ได้.

### 06. Distant Thunder
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Ranged linear lightning cut; เปิดระยะ.
- **Hitbox:** PROJECTILE/RAY: range 14 × width 0.95 × height 1.6; projectile speed 1.2 blocks/tick. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.40; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 4.0s (80 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ไม่มี stun; projectile หายเมื่อชน block.
- **Animation / VFX:** ปล่อยเส้นสายฟ้าตรงแคบ สีเหลืองขาว; ไม่แตกเป็น AoE.
- **Counterplay:** มองเห็นแนวเล็ง 4 ticks; หลบออกจากเส้นหรือใช้ cover.

### 07. Heat Lightning
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Diagonal burst cut; โจมตีเฉียงและตัดทางวิ่ง.
- **Hitbox:** CAPSULE: diagonal path 7.5 × diameter 1.55 × height 2.6. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 5 ticks.
- **Damage:** 2 hits × 0.90; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit แรกทำ slow 8% นาน 0.5s; hit สองไม่มี CC.
- **Animation / VFX:** ยกดาบเฉียงแล้วพุ่งตัด; รอยไฟฟ้าเป็นแนวเฉียง 2 ระดับ.
- **Counterplay:** หลบออกจากแนวเฉียง; ไม่เปลี่ยนเป้าหลังเริ่มพุ่ง.

### 08. Rumble and Flash
- **Source tag:** CANON — Sixth Form.
- **Gameplay role:** Crossing combo; กดพื้นที่เป็นสองแนว.
- **Hitbox:** CAPSULE: two paths each 6.5 × 1.5 × 2.4; crossing center area 2.0 × 2.0. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.90; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** หนึ่ง target โดนสูงสุด 2 hits; ไม่ทำ root.
- **Animation / VFX:** dash แนวทแยงสองครั้งเป็น X; VFX มีจุดตัดสว่างชั่วครู่.
- **Counterplay:** อ่าน telegraph X ได้; ถ้าโดนเส้นแรกยังหลบเส้นที่สองได้.

### 09. Godlike Speed
- **Source tag:** CANON VARIANT.
- **Gameplay role:** High-risk mobility burst; เร็วมากแต่มี recovery.
- **Hitbox:** CAPSULE: path 9.0 × diameter 1.2 × height 2.2. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.20; total coefficient **1.20**; start-stat PvE raw estimate **4.95 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 50/100; cooldown 11.0s (220 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** หลังใช้ติด **Leg Strain** 2.0s: Dash ปกติช้าลง 15%; ไม่ซ้อนกับตัวเอง.
- **Animation / VFX:** พุ่งเร็วหนึ่งจังหวะ มี afterimage 2 จุด; หลังจบมีท่าลงน้ำหนักขา.
- **Counterplay:** อ่านทิศทางก่อนพุ่ง; ถ้าพลาด ผู้ใช้มี recovery 8 ticks.

### 10. Scourge Biting Thunder
- **Source tag:** GAME-INSPIRED / KIMETSU ADAPTATION.
- **Gameplay role:** Orbiting lightning chase; สร้างแรงกดดันแบบหลายมุม.
- **Hitbox:** ARC PATH: radius 5.0 × sweep width 1.3 × height 2.5; max 3 targets. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.65; total coefficient **1.95**; start-stat PvE raw estimate **8.04 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** เป้าหมายถูกตีได้สูงสุด 2 ครั้ง; ใช้ภาพวงกลมรอบเป้าหมาย ไม่ล็อกทิศหลังเริ่ม.
- **Animation / VFX:** อ้างอิงภาพการเคลื่อนที่วนและ afterimage ของ Kaigaku ในเกม; สร้างลายสายฟ้าของ KIMETSU เอง.
- **Counterplay:** มีวงเตือน radius 5; dodge ออกนอกวงก่อน hit 2.

### 11. Honoikazuchi no Kami
- **Source tag:** CANON — Seventh Form / ULTIMATE.
- **Gameplay role:** Signature lightning-dragon dash; single-target finisher with readable telegraph.
- **Hitbox:** CAPSULE: path 10.0 × diameter 2.1 × height 3.0; final impact sphere radius 2.0 (diameter 4). จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 10 ticks และ active 12 ticks.
- **Damage:** 2 hits × (1.40 + 2.30); total coefficient **3.70**; start-stat PvE raw estimate **15.26 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 70/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit สองเป็น impact; ultimate cap ใช้กับทั้ง cast; ไม่ execute เป้าหมายที่ HP ต่ำ.
- **Animation / VFX:** ย่อตัวชาร์จ 10 ticks; dragon-shaped lightning trail ตาม path; hit impact เป็นเส้นสายฟ้ารูปมังกร ไม่สร้าง entity.
- **Counterplay:** ชาร์จถูก interrupt ได้; หลบด้านข้างเมื่อเห็นแนวเล็ง; parry ได้เฉพาะ hit แรก.

## 3. Wind Breathing — ปราณวายุ (WIND)

**Combat identity:** Aggressive multi-angle cutting, broad arcs, pressure and air-blade zoning. Powerful at close-to-mid range; predictable when committing to long sweeps.
**Passive (not counted in 11):** Gale Pressure — ทุกครั้งที่โจมตีโดนเป้าหมายต่างกันภายใน 3 วินาที ได้ 1 **Gale stack** สูงสุด 3; เพิ่มระยะของสกิล Wind ถัดไป 0.25 blocks ต่อ stack (ไม่เพิ่ม Damage); stack หมดเมื่อใช้สกิลที่ได้รับผลหรือไม่โจมตี 4 วินาที.
**Weapon compatibility:** Standard Katana เป็นฐาน; Dual Serrated Swords ใช้ได้กับท่าฟันวงกว้างโดยลดความแรงต่อ hit ลง 8% แต่เพิ่ม width 0.2 block.
**VFX palette:** เขียวหยก / เขียวอ่อน / เทาเงิน; gust เป็นเสี้ยวเหลี่ยมและฝุ่น ไม่ใช้ลมเป็นหมอกทึบ.
**Anime/Game reference:** 9 forms ที่บันทึกไว้: Dust Whirlwind Cutter, Claws-Purifying Wind, Clear Storm Wind Tree, Rising Dust Storm, Cold Mountain Wind, Black Wind Mountain Mist, Gale Sudden Gusts, Primary Gale Slash, Idaten Typhoon; game reference สำหรับท่าที่ใช้ใน moveset.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Dust Whirlwind Cutter**<br>CANON — First Form | Forward spinning cyclone; close-range multi-hit rush | CAPSULE PATH: 6.5 × width 2.7 × height 2.6 | 3 hits × 0.55 (Σ1.65) | 6.81 | 5.0s / 100t | 38 |
| 2 | **Claws-Purifying Wind**<br>CANON — Second Form | Four claw-like vertical cuts; punish front cone | ARC: radius 5.0 × 80° × height 3.0; outer width 6.4 | 4 hits × 0.42 (Σ1.68) | 6.93 | 5.0s / 100t | 36 |
| 3 | **Clear Storm Wind Tree**<br>CANON — Third Form | 360-degree defensive spin; projectile and melee response | ARC: radius 3.6 × 360° × height 2.5 | 2 hits × 0.60 (Σ1.20) | 4.95 | 7.0s / 140t | 38 |
| 4 | **Rising Dust Storm**<br>CANON / GAME REFERENCE — Fourth Form | Upward rising slashes; anti-air and pop-up | ARC: radius 5.0 × 100° × height 4.0; outer width 7.7 | 2 hits × 0.80 (Σ1.60) | 6.60 | 6.0s / 120t | 34 |
| 5 | **Cold Mountain Wind**<br>CANON / GAME REFERENCE — Fifth Form | Descending layered gale; punish enemies below/forward | ARC: radius 5.5 × 75° × height 3.2 | 3 hits × 0.62 (Σ1.86) | 7.67 | 7.0s / 140t | 42 |
| 6 | **Black Wind Mountain Mist**<br>CANON — Sixth Form | Rising torso-twist slash; anti-guard angle | CAPSULE: curved path 5.0 × diameter 1.8 × height 3.0 | 2 hits × 0.78 (Σ1.56) | 6.44 | 5.5s / 110t | 32 |
| 7 | **Gale, Sudden Gusts**<br>CANON — Seventh Form | Aerial downward gale; punish clustered targets | ARC: radius 5.5 × 110° × height 4.5; max 4 targets | 3 hits × 0.60 (Σ1.80) | 7.42 | 8.0s / 160t | 46 |
| 8 | **Primary Gale Slash**<br>CANON — Eighth Form | Ranged circular wind torrent; medium-range space control | PROJECTILE FAN: range 12 × width 3.2 × height 2.4; 3 curved blades | 3 hits × 0.55 (Σ1.65) | 6.81 | 6.5s / 130t | 40 |
| 9 | **Idaten Typhoon**<br>CANON — Ninth Form | Aerial 360 downward cyclone; strongest area finisher | CYLINDER/ARC: radius 4.8 (diameter 9.6) × height 4.5; 360° | 4 hits × 0.62 (Σ2.48) | 10.23 | 13.0s / 260t | 64 |
| 10 | **Crosswind Reversal**<br>KIMETSU ORIGINAL | Side-step counter; reposition and answer a frontal attack | ARC: radius 3.8 × 140° × height 2.4 | 1 hit × 1.45 (Σ1.45) | 5.98 | 8.0s / 160t | 30 |
| 11 | **Idaten: Tempest Breaker**<br>KIMETSU ORIGINAL — ULTIMATE | Long aerial dive with converging wind blades | CAPSULE PATH: 8.0 × width 3.0 × height 4.0 + impact ARC radius 4.5 × 100° | 3 hits × (0.80 + 0.80 + 1.90) (Σ3.50) | 14.44 | 15.0s / 300t | 70 |

### 01. Dust Whirlwind Cutter
- **Source tag:** CANON — First Form.
- **Gameplay role:** Forward spinning cyclone; close-range multi-hit rush.
- **Hitbox:** CAPSULE PATH: 6.5 × width 2.7 × height 2.6. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 5.0s (100 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** เป้าหมายเดิมโดนสูงสุด 2 ครั้ง; knockback 0.15.
- **Animation / VFX:** วิ่งหมุนตัวต่ำพร้อมฟันแนวนอนต่อเนื่อง; VFX เป็นเกลียวลมเตี้ย ไม่เป็นพายุ entity.
- **Counterplay:** เดินเฉียงออกจาก path; มี startup 5 ticks และไม่ homing.

### 02. Claws-Purifying Wind
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Four claw-like vertical cuts; punish front cone.
- **Hitbox:** ARC: radius 5.0 × 80° × height 3.0; outer width 6.4. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 8 ticks.
- **Damage:** 4 hits × 0.42; total coefficient **1.68**; start-stat PvE raw estimate **6.93 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 5.0s (100 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit สูงสุด 2 ครั้งต่อ target; ไม่ติดเลือดออก.
- **Animation / VFX:** ยกดาบเฉียงขวาแล้วฟันลง 4 แนว; VFX เป็นรอยกรงเล็บสีเขียว.
- **Counterplay:** หลบแนวด้านข้าง; Guard ลด damage ได้.

### 03. Clear Storm Wind Tree
- **Source tag:** CANON — Third Form.
- **Gameplay role:** 360-degree defensive spin; projectile and melee response.
- **Hitbox:** ARC: radius 3.6 × 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.60; total coefficient **1.20**; start-stat PvE raw estimate **4.95 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลบ projectile เบาได้ 1 ชุด; counter เฉพาะ melee frontal; ไม่ปัด ultimate.
- **Animation / VFX:** หมุนรอบตัวด้วยดาบแนวนอน; VFX เป็นวงลมแตก segment.
- **Counterplay:** อย่าเข้าระยะประชิดในช่วงวงลม; projectile หนักทะลุได้.

### 04. Rising Dust Storm
- **Source tag:** CANON / GAME REFERENCE — Fourth Form.
- **Gameplay role:** Upward rising slashes; anti-air and pop-up.
- **Hitbox:** ARC: radius 5.0 × 100° × height 4.0; outer width 7.7. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.80; total coefficient **1.60**; start-stat PvE raw estimate **6.60 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ยกเป้าหมายสูงสุด 0.45 block; ไม่ juggle ต่อเนื่อง.
- **Animation / VFX:** ฟันจากพื้นขึ้นบนเป็นพัดฝุ่น; แรงยกเกิดตอน hit แรก.
- **Counterplay:** เป้าหมายที่อยู่นอกมุมหรือสูงเกิน 4 blocks หลบได้.

### 05. Cold Mountain Wind
- **Source tag:** CANON / GAME REFERENCE — Fifth Form.
- **Gameplay role:** Descending layered gale; punish enemies below/forward.
- **Hitbox:** ARC: radius 5.5 × 75° × height 3.2. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 7 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.62; total coefficient **1.86**; start-stat PvE raw estimate **7.67 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit 3 มี stagger 4 ticks ไม่ใช่ stun.
- **Animation / VFX:** กระโดดสั้นแล้วฟันลงเป็นชั้นซ้อน 3 เส้น.
- **Counterplay:** มี telegraph เงาลม 7 ticks; หลบถอยหรือด้านข้าง.

### 06. Black Wind Mountain Mist
- **Source tag:** CANON — Sixth Form.
- **Gameplay role:** Rising torso-twist slash; anti-guard angle.
- **Hitbox:** CAPSULE: curved path 5.0 × diameter 1.8 × height 3.0. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 6 ticks.
- **Damage:** 2 hits × 0.78; total coefficient **1.56**; start-stat PvE raw estimate **6.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 32/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลด guard stability 10% นาน 1.2s (ไม่ลด damage block โดยตรง).
- **Animation / VFX:** หมุนไหล่แล้วฟันยกจากซ้ายล่างไปขวาบน; VFX เป็นใบลมดำเขียว.
- **Counterplay:** หลบหลังผู้ใช้หรือ perfect guard.

### 07. Gale, Sudden Gusts
- **Source tag:** CANON — Seventh Form.
- **Gameplay role:** Aerial downward gale; punish clustered targets.
- **Hitbox:** ARC: radius 5.5 × 110° × height 4.5; max 4 targets. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 8 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.60; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 46/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** เป้าหมายรองรับ damage 70%; knockback เล็กน้อย.
- **Animation / VFX:** กระโดดกลับหัว/หมุนตัวแล้วฟันลง; gust ตัดลงจากอากาศ.
- **Counterplay:** สกิลมี windup 8 ticks; ยิงหรือ dash ออกจากวงเป้าหมายได้.

### 08. Primary Gale Slash
- **Source tag:** CANON — Eighth Form.
- **Gameplay role:** Ranged circular wind torrent; medium-range space control.
- **Hitbox:** PROJECTILE FAN: range 12 × width 3.2 × height 2.4; 3 curved blades. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 8 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** projectile ไม่ทะลุกำแพง; target เดิมโดนสูงสุด 2 blades.
- **Animation / VFX:** ปล่อยคมลมโค้งสามเสี้ยวกระจายพัด.
- **Counterplay:** หลบช่องระหว่างใบลม; cover block ได้.

### 09. Idaten Typhoon
- **Source tag:** CANON — Ninth Form.
- **Gameplay role:** Aerial 360 downward cyclone; strongest area finisher.
- **Hitbox:** CYLINDER/ARC: radius 4.8 (diameter 9.6) × height 4.5; 360°. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 10 ticks และ active 14 ticks.
- **Damage:** 4 hits × 0.62; total coefficient **2.48**; start-stat PvE raw estimate **10.23 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 64/100; cooldown 13.0s (260 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** หนึ่ง target สูงสุด 3 hits; final knockback; ultimate-like skill ไม่ใช่ ULT slot.
- **Animation / VFX:** backflip ขึ้นแล้วฟันลมลงเป็นวง; VFX พายุหมุนจากบนลงล่าง.
- **Counterplay:** telegraph 10 ticks; ออกนอก radius ได้; ผู้ใช้มี recovery 10 ticks.

### 10. Crosswind Reversal
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Side-step counter; reposition and answer a frontal attack.
- **Hitbox:** ARC: radius 3.8 × 140° × height 2.4. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.45; total coefficient **1.45**; start-stat PvE raw estimate **5.98 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ถ้ากดใน 4-tick perfect window จะ knockback เพิ่ม ไม่เพิ่ม damage.
- **Animation / VFX:** step ออกนอกแนวโจมตีแล้วตวัดสวน; VFX ลมย้อนทิศ.
- **Counterplay:** ไม่ทำงานกับ AoE จากด้านหลังหรือ environmental damage.

### 11. Idaten: Tempest Breaker
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Long aerial dive with converging wind blades.
- **Hitbox:** CAPSULE PATH: 8.0 × width 3.0 × height 4.0 + impact ARC radius 4.5 × 100°. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 12 ticks และ active 14 ticks.
- **Damage:** 3 hits × (0.80 + 0.80 + 1.90); total coefficient **3.50**; start-stat PvE raw estimate **14.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 70/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; target เดิมโดนครบ 3 hits ได้; ไม่ knock-up lock.
- **Animation / VFX:** กระโดดสูง เตรียมท่ากลางอากาศ ปล่อยเสี้ยวลมบรรจบแล้วฟันลง.
- **Counterplay:** มี telegraph 12 ticks; interrupt ได้; หลบออกจากแนวลง.

## 3. Stone Breathing — ปราณศิลา (STONE)

**Combat identity:** Heavy weapon control, armor pressure, grounded defense and punish. Slow commitment, high poise, wide but telegraphed attacks.
**Passive (not counted in 11):** Rooted Stance — ยืนไม่เคลื่อนที่อย่างน้อย 1.0s จะได้รับ **Grounded**: ลด knockback 8% และเพิ่ม guard stability 5%; หายทันทีเมื่อ Dash/กระโดด. ไม่เพิ่ม Damage.
**Weapon compatibility:** IMPORTANT: Canon Stone style ใช้อาวุธหนักคล้ายขวาน+ลูกตุ้มเชื่อมโซ่. ในชุดอาวุธ KIMETSU ที่อนุมัติ 4 แบบ ให้ใช้ Dual Cleavers + Chain เป็น **temporary gameplay proxy**; ยังไม่ใช่โมเดลตรงต้นฉบับ. ทำ Dedicated axe/flail ได้เมื่อเจ้าของอนุมัติเพิ่มอาวุธ.
**VFX palette:** เทาหิน / เทาเหล็ก / น้ำตาลฝุ่น / ทองหม่น; VFX เน้นแรงกระแทก เศษหิน และฝุ่น ไม่ทำหินลอยถาวร.
**Anime/Game reference:** Serpentinite Bipolar, Upper Smash, Stone Skin, Volcanic Rock Rapid Conquest, Arcs of Justice; game moveset adds Earth-Shattering Morningstar, Raging Boulder, Dance of Divine Protection and Deva variant.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Serpentinite Bipolar**<br>CANON — First Form | Twin-ended chain throw; pincer drilling approach | TWO CAPSULE PATHS: each 10.0 × diameter 1.0 × height 2.0; combined outer width 4.0 | 2 hits × 0.85 (Σ1.70) | 7.01 | 6.5s / 130t | 38 |
| 2 | **Upper Smash**<br>CANON — Second Form | Pincer toss then overhead rebound; vertical punish | CAPSULE: path 8.0 × width 3.5 × height 4.5; ground impact sphere radius 2.2 | 2 hits × 0.90 (Σ1.80) | 7.42 | 7.0s / 140t | 42 |
| 3 | **Stone Skin**<br>CANON — Third Form | 360 chain guard and counter; defense-first | ARC: radius 3.4 × 360° × height 2.5 | 1 counter hit × 1.35 (Σ1.35) | 5.57 | 7.5s / 150t | 38 |
| 4 | **Volcanic Rock, Rapid Conquest**<br>CANON — Fourth Form | Two-pronged wide chain assault | TWO ARC PATHS: radius 6.0 × 55° each × height 3.0; combined width 8.5 | 2 hits × 0.95 (Σ1.90) | 7.84 | 8.0s / 160t | 48 |
| 5 | **Arcs of Justice**<br>CANON — Fifth Form | Heavy barrage with opposite-side follow-up | CAPSULE: first path 5.0 × width 2.4 × height 2.8; second path 6.0 × width 2.8 × height 2.8 | 3 hits × 0.72 (Σ2.16) | 8.91 | 9.0s / 180t | 52 |
| 6 | **Earth-Shattering Morningstar**<br>GAME REFERENCE | Ground slam shockwave; short-range AoE punish | SPHERE/SHOCKWAVE: radius 4.5 (diameter 9) × height 1.3 | 1 hit × 1.55 (Σ1.55) | 6.39 | 6.5s / 130t | 38 |
| 7 | **Raging Boulder**<br>GAME REFERENCE | Rolling heavy chain attack; forward lane pressure | CAPSULE PATH: 8.5 × width 3.0 × height 2.5 | 2 hits × 0.90 (Σ1.80) | 7.42 | 7.0s / 140t | 42 |
| 8 | **Dance of Divine Protection**<br>GAME REFERENCE | Defensive chain orbit; protect user during approach | ARC: radius 3.2 × 360° × height 2.6 | 1 counter hit × 1.25 (Σ1.25) | 5.16 | 9.0s / 180t | 40 |
| 9 | **Demolishing Blow**<br>GAME REFERENCE / ADAPTATION | Single heavy downward crush; anti-guard | SECTOR: radius 4.2 × angle 65° × height 3.8; outer width 4.6 | 1 hit × 2.15 (Σ2.15) | 8.87 | 9.0s / 180t | 54 |
| 10 | **Faultline Advance**<br>KIMETSU ORIGINAL | Grounded forward step and line fracture | BOX/LINE: length 7.0 × width 2.2 × height 1.1 | 2 hits × 0.68 (Σ1.36) | 5.61 | 6.0s / 120t | 34 |
| 11 | **Mountain’s Wrath**<br>KIMETSU ORIGINAL — ULTIMATE | Large ground-shattering chain finisher | CYLINDER: radius 5.0 (diameter 10) × height 4.0; inner impact radius 2.5 | 3 hits × (0.75 + 0.75 + 2.00) (Σ3.50) | 14.44 | 15.0s / 300t | 72 |

### 01. Serpentinite Bipolar
- **Source tag:** CANON — First Form.
- **Gameplay role:** Twin-ended chain throw; pincer drilling approach.
- **Hitbox:** TWO CAPSULE PATHS: each 10.0 × diameter 1.0 × height 2.0; combined outer width 4.0. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.85; total coefficient **1.70**; start-stat PvE raw estimate **7.01 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ถ้าโดนทั้งสองปลาย target เดิมรับ 2 hits; chain returns หลัง 8 ticks.
- **Animation / VFX:** เหวี่ยง axe/flail สองฝั่งแล้วหมุนโซ่; ใช้ Dual Cleavers+Chain เป็น proxy.
- **Counterplay:** หยุดด้วยกำแพง; หลบด้านข้าง; ผู้ใช้ถูก interrupt ได้ตอน throw startup.

### 02. Upper Smash
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Pincer toss then overhead rebound; vertical punish.
- **Hitbox:** CAPSULE: path 8.0 × width 3.5 × height 4.5; ground impact sphere radius 2.2. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 7 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.90; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ยกเป้าหมาย 0.35 block; knockback 0.35.
- **Animation / VFX:** ปล่อยอาวุธสองปลายไขว้แล้วเหยียบโซ่ให้ปลายหนึ่งเด้งกลับ.
- **Counterplay:** หลบหลัง startup 7 ticks; บล็อก frontal first hit.

### 03. Stone Skin
- **Source tag:** CANON — Third Form.
- **Gameplay role:** 360 chain guard and counter; defense-first.
- **Hitbox:** ARC: radius 3.4 × 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 6 ticks.
- **Damage:** 1 counter hit × 1.35; total coefficient **1.35**; start-stat PvE raw estimate **5.57 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ปัด melee รอบตัวได้ 1 ครั้ง; projectile หนักไม่ถูกลบ; perfect timing คืน Stamina 8.
- **Animation / VFX:** หมุน chain รอบลำตัวเป็นวงแหวนต่ำ; VFX เศษหินหมุน.
- **Counterplay:** ไม่กัน damage จากพื้น/ไฟ/ระเบิด; ใช้ bait แล้วโจมตีหลังจบได้.

### 04. Volcanic Rock, Rapid Conquest
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Two-pronged wide chain assault.
- **Hitbox:** TWO ARC PATHS: radius 6.0 × 55° each × height 3.0; combined width 8.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 7 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.95; total coefficient **1.90**; start-stat PvE raw estimate **7.84 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** แต่ละปลายตีคนละ target ได้; same target โดนสูงสุด 2 ครั้ง.
- **Animation / VFX:** เหวี่ยงอาวุธสองด้านพร้อมกัน; ฝุ่นหินตามแนวโซ่.
- **Counterplay:** มี startup 7 ticks; เข้าใกล้ตัวผู้ใช้มาก ๆ จะหลบเส้นโซ่ได้.

### 05. Arcs of Justice
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Heavy barrage with opposite-side follow-up.
- **Hitbox:** CAPSULE: first path 5.0 × width 2.4 × height 2.8; second path 6.0 × width 2.8 × height 2.8. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 8 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.72; total coefficient **2.16**; start-stat PvE raw estimate **8.91 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 52/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hit 3 stagger 5 ticks; no stun chain.
- **Animation / VFX:** ขวานฟันก่อน ลูกตุ้มอ้อมกลับอีกด้าน แล้วโซ่ดึงเข้าหากัน.
- **Counterplay:** หลัง hit แรกให้ dash through user; ไม่ติดตามเป้าหลังจังหวะ 2.

### 06. Earth-Shattering Morningstar
- **Source tag:** GAME REFERENCE.
- **Gameplay role:** Ground slam shockwave; short-range AoE punish.
- **Hitbox:** SPHERE/SHOCKWAVE: radius 4.5 (diameter 9) × height 1.3. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 8 ticks และ active 5 ticks.
- **Damage:** 1 hit × 1.55; total coefficient **1.55**; start-stat PvE raw estimate **6.39 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ทำให้เป้าหมายเสียจังหวะ 4 ticks; กระโดดลดความเสียหาย 30%.
- **Animation / VFX:** ยกอาวุธสูงแล้วทุบพื้น; shockwave เป็นวงเหลี่ยมหินแตก.
- **Counterplay:** telegraph วงบนพื้น 8 ticks; กระโดดหรือออกนอก radius.

### 07. Raging Boulder
- **Source tag:** GAME REFERENCE.
- **Gameplay role:** Rolling heavy chain attack; forward lane pressure.
- **Hitbox:** CAPSULE PATH: 8.5 × width 3.0 × height 2.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.90; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ผลักเป้าหมาย 0.4; ไม่ลากผ่านกำแพง.
- **Animation / VFX:** เหวี่ยงลูกตุ้ม/ใบมีดต่ำแล้วหมุนตามไปข้างหน้า.
- **Counterplay:** หยุดด้วย block; หลบด้านข้างของ lane.

### 08. Dance of Divine Protection
- **Source tag:** GAME REFERENCE.
- **Gameplay role:** Defensive chain orbit; protect user during approach.
- **Hitbox:** ARC: radius 3.2 × 360° × height 2.6. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 8 ticks.
- **Damage:** 1 counter hit × 1.25; total coefficient **1.25**; start-stat PvE raw estimate **5.16 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลด incoming melee damage 35% ระหว่าง active 8 ticks; counter 1 ครั้ง.
- **Animation / VFX:** ตั้งอาวุธสองปลายหมุนป้องกันตัว; ไม่ใช่ perfect guard.
- **Counterplay:** ยิง projectile หรือรอหมด 8 ticks; ไม่กัน AoE.

### 09. Demolishing Blow
- **Source tag:** GAME REFERENCE / ADAPTATION.
- **Gameplay role:** Single heavy downward crush; anti-guard.
- **Hitbox:** SECTOR: radius 4.2 × angle 65° × height 3.8; outer width 4.6. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 9 ticks และ active 5 ticks.
- **Damage:** 1 hit × 2.15; total coefficient **2.15**; start-stat PvE raw estimate **8.87 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 54/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** Guard damage ×1.5; no hard stun.
- **Animation / VFX:** ยกอาวุธเหนือหัวแล้วทุบลง มี impact dust cone.
- **Counterplay:** หลบหลังผู้ใช้หรือ interrupt ใน startup 9 ticks.

### 10. Faultline Advance
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Grounded forward step and line fracture.
- **Hitbox:** BOX/LINE: length 7.0 × width 2.2 × height 1.1. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.68; total coefficient **1.36**; start-stat PvE raw estimate **5.61 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลด movement 10% 0.6s; ไม่ root.
- **Animation / VFX:** ลากอาวุธ/โซ่ไปตามพื้นแล้วเกิดแนวรอยแตกเป็น blocks.
- **Counterplay:** กระโดดข้ามรอยแตกหรือหลบแนวเส้น.

### 11. Mountain’s Wrath
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Large ground-shattering chain finisher.
- **Hitbox:** CYLINDER: radius 5.0 (diameter 10) × height 4.0; inner impact radius 2.5. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 12 ticks และ active 14 ticks.
- **Damage:** 3 hits × (0.75 + 0.75 + 2.00); total coefficient **3.50**; start-stat PvE raw estimate **14.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 72/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; hit 3 ทำ knockback ไม่ stun; boss damage cap แยก.
- **Animation / VFX:** ปักอาวุธลงพื้น สร้างเสารอยแตก 3 แนวแล้วเหวี่ยง chain ปิดวง.
- **Counterplay:** วงเตือน 12 ticks; ออกขอบวงได้; interrupt ก่อน hit 1 ได้.

## 3. Mist Breathing — ปราณหมอก (MIST)

**Combat identity:** Tempo deception, short thrusts, fast reposition and sightline disruption. Moderate damage; wins through spacing and timing, not hard invisibility.
**Passive (not counted in 11):** Mist Tempo — หลัง Dash สำเร็จ ท่าถัดไปภายใน 2.5s จะมี startup ลด 2 ticks (ไม่ต่ำกว่า 2 ticks). ใช้ได้ 1 ครั้งทุก 6s; ไม่มี invisibility หรือ damage bonus.
**Weapon compatibility:** Standard Katana; Stinger Katana ใช้ได้กับ Low Clouds และ Shifting Flow โดยเพิ่มความยาว ray 0.5 block แต่ลด arc width 10%.
**VFX palette:** ขาวหมอก / ฟ้าเทา / เงินเย็น; หมอกเป็น layer ต่ำและ silhouette ไม่ปิด HUD หรือผู้เล่นทั้งตัว.
**Anime/Game reference:** Low Clouds, Distant Haze; Eight-Layered Mist; Scattering Mist Splash; Shifting Flow Slash; Sea of Clouds and Haze; Lunar Dispersing Mist; Obscuring Clouds.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Low Clouds, Distant Haze**<br>CANON — First Form | Fast straight thrust; precision opener | RAY: length 7.5 × width 0.85 × height 2.0 | 1 hit × 1.40 (Σ1.40) | 5.77 | 2.5s / 50t | 20 |
| 2 | **Eight-Layered Mist**<br>CANON — Second Form | Eight-layer rapid slash stack | ARC: radius 4.5 × angle 60° × height 2.5; width 4.5 | 4 hits × 0.42 (Σ1.68) | 6.93 | 5.0s / 100t | 34 |
| 3 | **Scattering Mist Splash**<br>CANON — Third Form | Circular slash that clears light projectiles | ARC: radius 3.8 × 360° × height 2.5 | 1 hit × 1.45 (Σ1.45) | 5.98 | 7.0s / 140t | 36 |
| 4 | **Shifting Flow Slash**<br>CANON — Fourth Form | Quick unsheathe dash slash | CAPSULE: path 7.2 × diameter 1.2 × height 2.2 | 1 hit × 1.50 (Σ1.50) | 6.19 | 4.0s / 80t | 28 |
| 5 | **Sea of Clouds and Haze**<br>CANON — Fifth Form | Wide-area rushing flurry obscured by mist | CAPSULE PATH: length 7.0 × width 3.2 × height 2.5 | 4 hits × 0.48 (Σ1.92) | 7.92 | 8.0s / 160t | 44 |
| 6 | **Lunar Dispersing Mist**<br>CANON — Sixth Form | Aerial descending ranged slash fan | PROJECTILE FAN: range 8.0 × total width 6.0 × height 4.0; 5 slash lanes | 5 hits × 0.34 (Σ1.70) | 7.01 | 9.0s / 180t | 48 |
| 7 | **Obscuring Clouds**<br>CANON — Seventh Form | Tempo deception field; confuse targeting without blind-lock | CYLINDER: radius 4.5 (diameter 9) × height 3.0; duration 3.0s | 1 hit × 0.75 (Σ0.75) | 3.09 | 12.0s / 240t | 45 |
| 8 | **Veil Step**<br>KIMETSU ORIGINAL | Side-step evasion and low-damage pass-through | CAPSULE: path 4.5 × width 1.0 × height 2.0 | 1 hit × 0.65 (Σ0.65) | 2.68 | 6.0s / 120t | 26 |
| 9 | **Mist Mirror**<br>KIMETSU ORIGINAL | Timed counter that leaves a false afterimage | ARC: radius 3.5 × angle 150° × height 2.5 | 1 counter hit × 1.55 (Σ1.55) | 6.39 | 10.0s / 200t | 38 |
| 10 | **Silent Haze Thrust**<br>KIMETSU ORIGINAL | Long thrust after a brief low stance | RAY: length 10.0 × width 1.0 × height 2.0 | 1 hit × 1.85 (Σ1.85) | 7.63 | 8.0s / 160t | 44 |
| 11 | **Oboro: Vanishing Curtain**<br>KIMETSU ORIGINAL — ULTIMATE | Multi-angle mist sequence; one decisive finishing slash | CYLINDER: radius 5.0 (diameter 10) × height 3.0; 3 marked arcs | 3 hits × (0.70 + 0.70 + 2.10) (Σ3.50) | 14.44 | 15.0s / 300t | 68 |

### 01. Low Clouds, Distant Haze
- **Source tag:** CANON — First Form.
- **Gameplay role:** Fast straight thrust; precision opener.
- **Hitbox:** RAY: length 7.5 × width 0.85 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.40; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 20/100; cooldown 2.5s (50 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ไม่มี knockback; on hit cancels sprint for 4 ticks.
- **Animation / VFX:** ก้าวสั้นต่ำแล้วแทงตรง; VFX หมอกแคบตามปลายดาบ.
- **Counterplay:** หลบด้านข้าง; ระยะสูง/ต่ำเกิน 2 blocks หลบได้.

### 02. Eight-Layered Mist
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Eight-layer rapid slash stack.
- **Hitbox:** ARC: radius 4.5 × angle 60° × height 2.5; width 4.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 9 ticks.
- **Damage:** 4 hits × 0.42; total coefficient **1.68**; start-stat PvE raw estimate **6.93 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 5.0s (100 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max 4 hits; no stun.
- **Animation / VFX:** ฟัน 8 visual trails แต่รวม damage 4 hit windows; trail จางเร็ว.
- **Counterplay:** หลบออกจาก cone; block ลดแต่ละ hit.

### 03. Scattering Mist Splash
- **Source tag:** CANON — Third Form.
- **Gameplay role:** Circular slash that clears light projectiles.
- **Hitbox:** ARC: radius 3.8 × 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.45; total coefficient **1.45**; start-stat PvE raw estimate **5.98 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลบ projectile เบาได้ไม่เกิน 3 ชิ้น; ไม่ลบ ultimate/projectile หนัก.
- **Animation / VFX:** ฟันวงกลมรอบตัว หมอกกระจายออกเป็น ring.
- **Counterplay:** ใช้ heavy projectile หรือโจมตีหลังวงจบ.

### 04. Shifting Flow Slash
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Quick unsheathe dash slash.
- **Hitbox:** CAPSULE: path 7.2 × diameter 1.2 × height 2.2. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.50; total coefficient **1.50**; start-stat PvE raw estimate **6.19 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 4.0s (80 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** dash stops at solid block; no auto tracking.
- **Animation / VFX:** ชักดาบจากฝักแล้วพุ่งต่ำ ฟันจากล่างขึ้น.
- **Counterplay:** บล็อกแนวหน้าได้; หลบด้านข้างช่วง 3-tick startup.

### 05. Sea of Clouds and Haze
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Wide-area rushing flurry obscured by mist.
- **Hitbox:** CAPSULE PATH: length 7.0 × width 3.2 × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 10 ticks.
- **Damage:** 4 hits × 0.48; total coefficient **1.92**; start-stat PvE raw estimate **7.92 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** secondary target damage 70%; no hard root.
- **Animation / VFX:** พุ่งเป็น S-path พร้อมฟันรอบตัว; หมอกตามพื้น ไม่บังศัตรูทั้งหมด.
- **Counterplay:** มี startup 6 ticks; ออกข้าง path; hit สูงสุด 2 ครั้งต่อ target.

### 06. Lunar Dispersing Mist
- **Source tag:** CANON — Sixth Form.
- **Gameplay role:** Aerial descending ranged slash fan.
- **Hitbox:** PROJECTILE FAN: range 8.0 × total width 6.0 × height 4.0; 5 slash lanes. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 9 ticks และ active 10 ticks.
- **Damage:** 5 hits × 0.34; total coefficient **1.70**; start-stat PvE raw estimate **7.01 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max 3 blades; fall damage ไม่ซ้ำ.
- **Animation / VFX:** ตีลังกาขึ้นแล้วปล่อยคมดาบลงเป็นพัด; VFX หมอกขาวเสี้ยว.
- **Counterplay:** หลบใต้/พ้น fan; มีเงาแนวตก 9 ticks.

### 07. Obscuring Clouds
- **Source tag:** CANON — Seventh Form.
- **Gameplay role:** Tempo deception field; confuse targeting without blind-lock.
- **Hitbox:** CYLINDER: radius 4.5 (diameter 9) × height 3.0; duration 3.0s. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 3 ticks.
- **Damage:** 1 hit × 0.75; total coefficient **0.75**; start-stat PvE raw estimate **3.09 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 45/100; cooldown 12.0s (240 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลด target assist/aim tracking 20% ใน field; ไม่ทำให้ผู้เล่นมองไม่เห็นหรือหยุด Input.
- **Animation / VFX:** สร้างหมอกเป็นวง low-lying; ผู้ใช้สลับจังหวะเดินเร็ว/ช้า.
- **Counterplay:** ออกจาก field; ใช้เสียง/target marker; field ไม่บัง HUD.

### 08. Veil Step
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Side-step evasion and low-damage pass-through.
- **Hitbox:** CAPSULE: path 4.5 × width 1.0 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 1 ticks และ active 2 ticks.
- **Damage:** 1 hit × 0.65; total coefficient **0.65**; start-stat PvE raw estimate **2.68 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 26/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ช่วง dodge 2 ticks ตามมาตรฐาน ไม่ใช่ immunity ยาว.
- **Animation / VFX:** ก้าวเฉียงพร้อม afterimage หมอก 2 จุด.
- **Counterplay:** อ่านทิศทาง; ใช้ AoE ที่ไม่พึ่ง target lock.

### 09. Mist Mirror
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Timed counter that leaves a false afterimage.
- **Hitbox:** ARC: radius 3.5 × angle 150° × height 2.5. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 counter hit × 1.55; total coefficient **1.55**; start-stat PvE raw estimate **6.39 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** counter window 5 ticks; สำเร็จแล้ว knockback 0.25.
- **Animation / VFX:** ทิ้งร่างหมอกแล้วฟันจากด้านข้าง; ไม่มี clone entity.
- **Counterplay:** bait window แล้วหยุดโจมตี; projectile/AoE ไม่ถูก counter.

### 10. Silent Haze Thrust
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Long thrust after a brief low stance.
- **Hitbox:** RAY: length 10.0 × width 1.0 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.85; total coefficient **1.85**; start-stat PvE raw estimate **7.63 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ไม่มี stun; on hit reduces sprint 0.5s.
- **Animation / VFX:** หมอบเตรียม 6 ticks แล้วแทงตรง; VFX เป็นเส้นหมอกแคบ.
- **Counterplay:** เห็นแนวเล็งได้; หลบตั้งฉากหรือใช้ cover.

### 11. Oboro: Vanishing Curtain
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Multi-angle mist sequence; one decisive finishing slash.
- **Hitbox:** CYLINDER: radius 5.0 (diameter 10) × height 3.0; 3 marked arcs. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 10 ticks และ active 12 ticks.
- **Damage:** 3 hits × (0.70 + 0.70 + 2.10); total coefficient **3.50**; start-stat PvE raw estimate **14.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 68/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; marks visible to target; no true invisibility.
- **Animation / VFX:** หมอกปิดพื้น 2s แล้วผู้ใช้โจมตีจาก 3 มุม; slash สุดท้ายชัดเจน.
- **Counterplay:** วงเตือน 10 ticks; target เห็นเส้นบอกทิศ hit สุดท้าย; interrupt ได้ก่อนเริ่ม.

## 3. Serpent Breathing — ปราณอสรพิษ (SERPENT)

**Combat identity:** Curved attack paths, angle changes, feints and pursuit. High precision and multi-angle pressure; weaker against stationary wide-area denial.
**Passive (not counted in 11):** Coiling Footwork — Dash ที่เปลี่ยนทิศมากกว่า 35° ระหว่างทาง จะได้ **Coil Mark** 1 stack; สกิล Serpent ถัดไปเพิ่ม width 0.15 blocks ต่อ stack (สูงสุด 2) ไม่เพิ่ม Damage; หมดใน 4s.
**Weapon compatibility:** Standard Katana เป็น gameplay baseline. Blade model แบบโค้งเฉพาะทางยังไม่อยู่ใน 4 weapon models; ใช้โมเดล Standard + serpent trail เป็น visual proxy จนกว่าจะอนุมัติ curved blade.
**VFX palette:** ม่วงอ่อน / เขียวหยก / เงิน; slash trail เป็นเส้นโค้งแบบ S และมีจุดหัวงู ไม่ใช้ poison เป็นธีมหลัก.
**Anime/Game reference:** Winding Serpent Slash, Venom Fangs of the Narrow Head, Coil Choke, Twin-Headed Reptile, Slithering Serpent. มีอย่างน้อย 5 รูปแบบที่บันทึกไว้; 6 ท่าที่เหลือเป็น KIMETSU Original.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Winding Serpent Slash**<br>CANON — First Form | Single horizontal winding slash | CAPSULE CURVE: path 5.5 × width 2.0 × height 2.3; curve offset 1.2 | 1 hit × 1.40 (Σ1.40) | 5.77 | 4.0s / 80t | 28 |
| 2 | **Venom Fangs of the Narrow Head**<br>CANON — Second Form | Fast reposition behind target and cut | CAPSULE: dash path 7.0 × width 1.15 × height 2.2; end arc 120° | 1 hit × 1.55 (Σ1.55) | 6.39 | 5.5s / 110t | 36 |
| 3 | **Coil Choke**<br>CANON — Third Form | Circle around a target with repeated cuts | ARC PATH: orbit radius 3.0 × width 1.5 × height 2.3; total circumference ≈18.8 | 3 hits × 0.50 (Σ1.50) | 6.19 | 8.0s / 160t | 42 |
| 4 | **Twin-Headed Reptile**<br>CANON — Fourth Form | Forward leap with two-direction cut | CAPSULE: path 6.0 × width 2.2 × height 2.8; split arc 2 heads | 2 hits × 0.82 (Σ1.64) | 6.76 | 6.0s / 120t | 38 |
| 5 | **Slithering Serpent**<br>CANON — Fifth Form | Curving multi-target rush with several angle changes | SPLINE CAPSULE: path 9.0 × width 2.0 × height 2.4; max 4 targets | 4 hits × 0.45 (Σ1.80) | 7.42 | 8.0s / 160t | 46 |
| 6 | **Coiled Feint**<br>KIMETSU ORIGINAL | Fake first angle then reverse cut | CAPSULE: first feint no hit, second path 4.5 × width 1.6 × height 2.2 | 1 hit × 1.30 (Σ1.30) | 5.36 | 6.5s / 130t | 30 |
| 7 | **Fang Reversal**<br>KIMETSU ORIGINAL | Short parry and piercing counter | ARC: radius 3.0 × angle 120° × height 2.3 | 1 counter hit × 1.55 (Σ1.55) | 6.39 | 10.0s / 200t | 38 |
| 8 | **Crossing Serpent**<br>KIMETSU ORIGINAL | Two crossing curved cuts to catch side-step | 2 CAPSULE paths: length 5.0 × width 1.0 × height 2.2; crossing width 3.5 | 2 hits × 0.72 (Σ1.44) | 5.94 | 6.5s / 130t | 36 |
| 9 | **Sidewinder Chase**<br>KIMETSU ORIGINAL | Curved pursuit dash that follows initial aim, not full lock-on | CAPSULE: path 8.0 × width 1.35 × height 2.2; curve max 30° | 1 hit × 1.80 (Σ1.80) | 7.42 | 8.5s / 170t | 44 |
| 10 | **Molting Step**<br>KIMETSU ORIGINAL | Escape / evade move; low contact damage | CAPSULE: path 5.0 × width 1.0 × height 2.0 | 1 graze hit × 0.55 (Σ0.55) | 2.27 | 7.0s / 140t | 28 |
| 11 | **Eightfold Serpent Coil**<br>KIMETSU ORIGINAL — ULTIMATE | Multi-curve encirclement with converging final cut | SPLINE AREA: outer radius 5.0 (diameter 10) × height 2.8; 4 paths converge | 4 hits × (0.55 + 0.55 + 0.55 + 1.75) (Σ3.40) | 14.03 | 15.0s / 300t | 70 |

### 01. Winding Serpent Slash
- **Source tag:** CANON — First Form.
- **Gameplay role:** Single horizontal winding slash.
- **Hitbox:** CAPSULE CURVE: path 5.5 × width 2.0 × height 2.3; curve offset 1.2. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.40; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 4.0s (80 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ไม่ทะลุกำแพง; hitbox ตาม curve ที่แสดงจริง.
- **Animation / VFX:** ฟันแนวนอนเป็นเส้น S สั้น; VFX เส้นม่วงเงิน.
- **Counterplay:** หลบออกจากปลายโค้ง; block ได้.

### 02. Venom Fangs of the Narrow Head
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Fast reposition behind target and cut.
- **Hitbox:** CAPSULE: dash path 7.0 × width 1.15 × height 2.2; end arc 120°. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.55; total coefficient **1.55**; start-stat PvE raw estimate **6.39 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ถ้าไม่มีทางเดินด้านหลัง จะยกเลิก dash ไม่ teleport ผ่าน block.
- **Animation / VFX:** dash โค้งอ้อมเป้าหมายแล้วฟันแนวนอน; no teleport.
- **Counterplay:** หันตามเงาทิศทาง; ward/block ด้านหลังได้ถ้าทัน.

### 03. Coil Choke
- **Source tag:** CANON — Third Form.
- **Gameplay role:** Circle around a target with repeated cuts.
- **Hitbox:** ARC PATH: orbit radius 3.0 × width 1.5 × height 2.3; total circumference ≈18.8. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.50; total coefficient **1.50**; start-stat PvE raw estimate **6.19 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** target เดิมโดน 3 ครั้ง; root สูงสุด 0.25s หลัง hit 3.
- **Animation / VFX:** วิ่งวนรอบเป้าหมายครึ่งวงแล้วกลับ; trail รูปเกลียว.
- **Counterplay:** ยืนกลางพื้นที่แล้วใช้ AoE; hitboxes ไม่หมุนตาม target ถ้าเคลื่อนหนี.

### 04. Twin-Headed Reptile
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Forward leap with two-direction cut.
- **Hitbox:** CAPSULE: path 6.0 × width 2.2 × height 2.8; split arc 2 heads. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 6 ticks.
- **Damage:** 2 hits × 0.82; total coefficient **1.64**; start-stat PvE raw estimate **6.76 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** สอง arc มี overlap; same target max 2 hits.
- **Animation / VFX:** พุ่งกระโดดแล้วฟันสองเส้นมุมซ้าย/ขวาคล้ายหัวงูคู่.
- **Counterplay:** หลบออกข้าง path หรือ guard ก่อนจังหวะสอง.

### 05. Slithering Serpent
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Curving multi-target rush with several angle changes.
- **Hitbox:** SPLINE CAPSULE: path 9.0 × width 2.0 × height 2.4; max 4 targets. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 7 ticks และ active 10 ticks.
- **Damage:** 4 hits × 0.45; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 46/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** แต่ละ target โดนสูงสุด 1 ครั้ง; ไม่ homing หลังเริ่ม.
- **Animation / VFX:** พุ่งเป็นเส้นคด 2–3 โค้ง; VFX วาดหัว/ลำตัวเส้นงู.
- **Counterplay:** เห็น path preview 7 ticks; หลบออกจากโค้งถัดไป.

### 06. Coiled Feint
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Fake first angle then reverse cut.
- **Hitbox:** CAPSULE: first feint no hit, second path 4.5 × width 1.6 × height 2.2. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.30; total coefficient **1.30**; start-stat PvE raw estimate **5.36 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** afterimage เป็น cosmetic; ไม่มี hitbox หลอก.
- **Animation / VFX:** เริ่มฟันซ้ายแต่หยุด แล้วหมุนกลับฟันขวา.
- **Counterplay:** อย่ากด parry ตอน feint; รอ hit จริง.

### 07. Fang Reversal
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Short parry and piercing counter.
- **Hitbox:** ARC: radius 3.0 × angle 120° × height 2.3. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 counter hit × 1.55; total coefficient **1.55**; start-stat PvE raw estimate **6.39 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** counter window 5 ticks; ใช้ได้กับ melee ด้านหน้าเท่านั้น.
- **Animation / VFX:** เอียงลำตัวหลบแล้วแทงสวนจุดเปิด.
- **Counterplay:** projectile/AoE ไม่ถูก counter; bait window ได้.

### 08. Crossing Serpent
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Two crossing curved cuts to catch side-step.
- **Hitbox:** 2 CAPSULE paths: length 5.0 × width 1.0 × height 2.2; crossing width 3.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.72; total coefficient **1.44**; start-stat PvE raw estimate **5.94 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max2; ไม่มี root.
- **Animation / VFX:** ฟันเส้นโค้งตัดเป็น X แต่เส้นไม่ตรงแบบ Scorching Cross.
- **Counterplay:** หลบถอยหลัง; มี startup 5 ticks.

### 09. Sidewinder Chase
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Curved pursuit dash that follows initial aim, not full lock-on.
- **Hitbox:** CAPSULE: path 8.0 × width 1.35 × height 2.2; curve max 30°. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 5 ticks.
- **Damage:** 1 hit × 1.80; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 8.5s (170 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ทิศถูกล็อกตอน startup; target เปลี่ยนตำแหน่งแล้วหลบได้.
- **Animation / VFX:** เลี้ยวครั้งเดียวระหว่าง dash; no homing after release.
- **Counterplay:** ตัดทางด้วย block หรือเปลี่ยนทิศหลัง startup.

### 10. Molting Step
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Escape / evade move; low contact damage.
- **Hitbox:** CAPSULE: path 5.0 × width 1.0 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 1 ticks และ active 2 ticks.
- **Damage:** 1 graze hit × 0.55; total coefficient **0.55**; start-stat PvE raw estimate **2.27 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ได้ dodge window 2 ticks; no invisibility.
- **Animation / VFX:** ทิ้ง afterimage แบบลอกคราบแล้วถอยเฉียง.
- **Counterplay:** ใช้ AoE หรือโจมตีจังหวะ recovery.

### 11. Eightfold Serpent Coil
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Multi-curve encirclement with converging final cut.
- **Hitbox:** SPLINE AREA: outer radius 5.0 (diameter 10) × height 2.8; 4 paths converge. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 11 ticks และ active 14 ticks.
- **Damage:** 4 hits × (0.55 + 0.55 + 0.55 + 1.75); total coefficient **3.40**; start-stat PvE raw estimate **14.03 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 70/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; no hard lock; hit 4 knockback.
- **Animation / VFX:** ผู้ใช้เคลื่อนตาม 3 เส้นโค้งแล้วปิดด้วยแทงเส้นตรงกลาง.
- **Counterplay:** เตือน path 11 ticks; dash ข้ามวงนอกได้; block hit สุดท้ายได้.

## 3. Sound Breathing — ปราณเสียง (SOUND)

**Combat identity:** Rhythm, explosive timing, chain-weapon arcs and area denial. Strong combo/defense; slower start-up and predictable beat windows.
**Passive (not counted in 11):** Musical Score — ทุก hit ที่โดนภายใน 2.5s เพิ่ม **Rhythm** 1 stack (สูงสุด 3). ที่ 3 stacks สกิล Sound ถัดไปคืน Stamina 8 และลด cooldown ที่เหลือ 10% (สูงสุด 2s); stacks หมดเมื่อใช้หรือไม่โจมตี 5s. ไม่เพิ่ม Damage.
**Weapon compatibility:** ใช้ Dual Cleavers + Chain เป็นอาวุธหลักตามแนว Tengen. Standard Katana ใช้ไม่ได้กับ Skill 2/3/8/9 ที่ต้องใช้สองใบและโซ่.
**VFX palette:** ทอง / ขาว / แดงส้ม; วงเสียงเป็น ring แบบ blocky และคลื่น shockwave; ระเบิดต้องมี telegraph.
**Anime/Game reference:** Roar, Constant Resounding Slashes และ String Performance / Musical Score เป็นภาพอ้างอิงจาก anime/game adaptations. มี 5 forms อย่างน้อยแต่บางท่าไม่ได้แสดงครบ; ท่าเสริมระบุ KIMETSU Original.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Roar**<br>CANON — First Form | Heavy overhead dual-blade slam | SECTOR: radius 4.5 × angle 70° × height 3.2; impact cylinder radius 2.0 | 1 hit × 1.60 (Σ1.60) | 6.60 | 5.5s / 110t | 36 |
| 2 | **Constant Resounding Slashes**<br>CANON — Fourth Form | Rapid 360° spinning dual-blade defense | ARC: radius 3.6 × 360° × height 2.5 | 4 hits × 0.42 (Σ1.68) | 6.93 | 6.5s / 130t | 42 |
| 3 | **String Performance**<br>GAME / STYLE REFERENCE | Chain-driven spinning advance | CAPSULE/ARC: path 6.0 × width 3.0 × height 2.4; chain swing radius 3.0 | 3 hits × 0.50 (Σ1.50) | 6.19 | 6.5s / 130t | 40 |
| 4 | **Musical Score**<br>CANON CONCEPT / KIMETSU GAMEPLAY | Rhythm-reading assault; builds a measured combo | CAPSULE: path 5.5 × width 2.4 × height 2.4; 3 directional hits | 3 hits × 0.48 (Σ1.44) | 5.94 | 7.0s / 140t | 40 |
| 5 | **Echoing Detonation**<br>KIMETSU ORIGINAL | Forward sonic burst; mid-range interrupt | CONE: length 9.0 × end width 5.0 × height 3.0 | 1 hit × 1.35 (Σ1.35) | 5.57 | 6.0s / 120t | 34 |
| 6 | **Resonance Mine**<br>KIMETSU ORIGINAL | Delayed sound charge zone | SPHERE: radius 3.0 (diameter 6) × height 2.0; placed range 8 | 1 hit × 1.45 (Σ1.45) | 5.98 | 10.0s / 200t | 42 |
| 7 | **Beat Parry**<br>KIMETSU ORIGINAL | Timed chain parry and sonic riposte | ARC: radius 3.2 × angle 150° × height 2.5 | 1 counter hit × 1.35 (Σ1.35) | 5.57 | 9.0s / 180t | 32 |
| 8 | **Chain Orbit Sweep**<br>KIMETSU ORIGINAL | Longer rotating chain sweep; space control | ARC: radius 5.0 × 240° × height 2.4 | 2 hits × 0.80 (Σ1.60) | 6.60 | 7.5s / 150t | 44 |
| 9 | **Explosive Beat**<br>KIMETSU ORIGINAL | Three beat sequence ending in controlled blast | SECTOR: radius 5.0 × angle 85° × height 3.0; impact sphere radius 2.0 | 3 hits × (0.45 + 0.45 + 0.70) (Σ1.60) | 6.60 | 9.0s / 180t | 50 |
| 10 | **Rhythm Breaker**<br>KIMETSU ORIGINAL | Tempo disruption utility; lowers enemy action rhythm | CONE: length 6.0 × width 4.0 × height 2.4 | 1 hit × 1.00 (Σ1.00) | 4.12 | 8.0s / 160t | 30 |
| 11 | **Finale: Musical Score**<br>KIMETSU ORIGINAL — ULTIMATE | Full synchronized dual-blade and chain performance | ARC: radius 5.0 × 360° × height 3.0; 4 beat windows | 4 hits × (0.70 + 0.70 + 0.70 + 1.40) (Σ3.50) | 14.44 | 15.0s / 300t | 72 |

### 01. Roar
- **Source tag:** CANON — First Form.
- **Gameplay role:** Heavy overhead dual-blade slam.
- **Hitbox:** SECTOR: radius 4.5 × angle 70° × height 3.2; impact cylinder radius 2.0. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.60; total coefficient **1.60**; start-stat PvE raw estimate **6.60 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** shockwave radius 2.0; knockback 0.3; no stun.
- **Animation / VFX:** ยกดาบคู่เหนือหัวแล้วทุบลง; VFX ring สีทองและฝุ่น.
- **Counterplay:** หลบด้านข้างใน startup 6 ticks; guard frontal ลด damage.

### 02. Constant Resounding Slashes
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Rapid 360° spinning dual-blade defense.
- **Hitbox:** ARC: radius 3.6 × 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 10 ticks.
- **Damage:** 4 hits × 0.42; total coefficient **1.68**; start-stat PvE raw estimate **6.93 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลบ projectile เบา 2 ชิ้น; same target max2 hits.
- **Animation / VFX:** แยกดาบสองข้างแล้วหมุนรอบตัว; trail เป็นวงสองชั้น.
- **Counterplay:** หลบออกนอก radius; ไม่กัน AoE/ground damage.

### 03. String Performance
- **Source tag:** GAME / STYLE REFERENCE.
- **Gameplay role:** Chain-driven spinning advance.
- **Hitbox:** CAPSULE/ARC: path 6.0 × width 3.0 × height 2.4; chain swing radius 3.0. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 8 ticks.
- **Damage:** 3 hits × 0.50; total coefficient **1.50**; start-stat PvE raw estimate **6.19 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ดึงตัวเองไปหน้า 1.5 blocks; ไม่ดึงศัตรู.
- **Animation / VFX:** จับโซ่หมุนอาวุธก่อนพุ่ง; VFX เสียง ring ตามรอบโซ่.
- **Counterplay:** หยุดด้วย block/ผนัง; หลบวงโซ่ด้านนอก.

### 04. Musical Score
- **Source tag:** CANON CONCEPT / KIMETSU GAMEPLAY.
- **Gameplay role:** Rhythm-reading assault; builds a measured combo.
- **Hitbox:** CAPSULE: path 5.5 × width 2.4 × height 2.4; 3 directional hits. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.48; total coefficient **1.44**; start-stat PvE raw estimate **5.94 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ทุก hit สร้าง Rhythm stack; ไม่เพิ่ม stun.
- **Animation / VFX:** วิ่งกวาดดาบตาม beat 1-2-3; เสียง percussion sync กับ VFX.
- **Counterplay:** หาก dodge beat แรก ผู้เล่น Sound ต้องหันแก้ทิศ ไม่ auto-track.

### 05. Echoing Detonation
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Forward sonic burst; mid-range interrupt.
- **Hitbox:** CONE: length 9.0 × end width 5.0 × height 3.0. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.35; total coefficient **1.35**; start-stat PvE raw estimate **5.57 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** interrupt channeling 4 ticks; no silence.
- **Animation / VFX:** กระแทกดาบเข้าหากันเกิดคลื่นเสียงเป็นกรวย.
- **Counterplay:** หลบด้านข้าง; cover ลดแรง; telegraph 6 ticks.

### 06. Resonance Mine
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Delayed sound charge zone.
- **Hitbox:** SPHERE: radius 3.0 (diameter 6) × height 2.0; placed range 8. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 8 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.45; total coefficient **1.45**; start-stat PvE raw estimate **5.98 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ระเบิดหลัง 20 ticks หรือเมื่อศัตรูเข้า; max1 mine.
- **Animation / VFX:** ปักดาบลงพื้น/กระแทกโซ่ สร้างจุดวงเสียงเตือน.
- **Counterplay:** มองเห็นจุดเตือนและทำลายด้วย hit; วางได้ 1 จุดต่อผู้ใช้.

### 07. Beat Parry
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Timed chain parry and sonic riposte.
- **Hitbox:** ARC: radius 3.2 × angle 150° × height 2.5. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 counter hit × 1.35; total coefficient **1.35**; start-stat PvE raw estimate **5.57 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 32/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** counter window 5 ticks; perfect parry stagger 4 ticks.
- **Animation / VFX:** ใช้ดาบคู่ไขว้แล้วสะบัดโซ่สวน.
- **Counterplay:** ไม่ป้องกัน projectile AoE; อย่าโจมตีเข้า timing window.

### 08. Chain Orbit Sweep
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Longer rotating chain sweep; space control.
- **Hitbox:** ARC: radius 5.0 × 240° × height 2.4. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.80; total coefficient **1.60**; start-stat PvE raw estimate **6.60 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** เป้าหมายรองรับ 70%; knockback 0.2.
- **Animation / VFX:** หมุนโซ่เป็นวงรีแนวหน้า-ข้าง; trail ตามโซ่จริง.
- **Counterplay:** ถอยออกจาก radius; startup 6 ticks.

### 09. Explosive Beat
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Three beat sequence ending in controlled blast.
- **Hitbox:** SECTOR: radius 5.0 × angle 85° × height 3.0; impact sphere radius 2.0. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 10 ticks.
- **Damage:** 3 hits × (0.45 + 0.45 + 0.70); total coefficient **1.60**; start-stat PvE raw estimate **6.60 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 50/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ระเบิดสุดท้ายไม่มี fire DoT; max 3 targets.
- **Animation / VFX:** ฟันสองจังหวะแล้วกระแทกดาบให้เกิด shock ring.
- **Counterplay:** หลบหลังจังหวะสอง; explosion มีวงเตือน 3 ticks.

### 10. Rhythm Breaker
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Tempo disruption utility; lowers enemy action rhythm.
- **Hitbox:** CONE: length 6.0 × width 4.0 × height 2.4. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.00; total coefficient **1.00**; start-stat PvE raw estimate **4.12 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลด attack speed 8% และเพิ่ม cooldown recovery penalty 5% นาน 1.5s; ไม่ stack.
- **Animation / VFX:** เคาะด้ามดาบ/โซ่เกิดคลื่นเสียงสั้น.
- **Counterplay:** ออกจาก cone ก่อนจังหวะ; status มี icon ชัด.

### 11. Finale: Musical Score
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Full synchronized dual-blade and chain performance.
- **Hitbox:** ARC: radius 5.0 × 360° × height 3.0; 4 beat windows. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 12 ticks และ active 16 ticks.
- **Damage:** 4 hits × (0.70 + 0.70 + 0.70 + 1.40); total coefficient **3.50**; start-stat PvE raw estimate **14.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 72/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; 4 beat windows with 3-tick gaps; no stun-lock.
- **Animation / VFX:** ดาบคู่หมุนเป็นวงแล้วส่ง shockwave ปิดท้าย; เสียงและ flash synchronize.
- **Counterplay:** แต่ละ beat มี flash cue; dodge ระหว่างช่อง; interrupt startup 12 ticks.

## 3. Insect Breathing — ปราณแมลง (INSECT)

**Combat identity:** Precision thrusts, mobility and controlled poison. Low raw hit damage; value comes from poison uptime, weak-point hits and safe disengage.
**Passive (not counted in 11):** Venom Preparation — การแทงที่โดนสร้าง **Venom Mark** 1 stack (สูงสุด 3, duration 6s). สกิลที่ใช้ mark ระเบิดเป็น poison damage รวมไม่เกิน 0.45 coefficient ต่อ cast; ไม่เพิ่ม direct hit. Poison ต่อผู้เล่นมี cap 2.5% max HP ต่อวินาทีและไม่ stack duration.
**Weapon compatibility:** Stinger Katana เป็นอาวุธหลัก. Standard Katana ใช้ได้แต่ระยะแทงลด 10% และ poison potency ไม่เปลี่ยน.
**VFX palette:** ลาเวนเดอร์ / ม่วง / น้ำเงินผีเสื้อ / ขาว; particle ผีเสื้อเป็นชิ้นเล็ก ไม่บัง hitbox.
**Anime/Game reference:** Butterfly Dance: Caprice; Dance of the Bee Sting: True Flutter; Dance of the Dragonfly: Compound Eye Hexagon; Dance of the Centipede: Hundred-Legged Zigzag. Known techniques มี 4 ท่าที่ระบุชัด; 7 ท่าที่เหลือเป็น KIMETSU Original.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Butterfly Dance: Caprice**<br>CANON | Leaping multi-sting that appears as one rapid thrust | CAPSULE: path 5.0 × width 0.75 × height 2.0; 4 micro-hit windows | 4 hits × 0.32 (Σ1.28) | 5.28 | 5.0s / 100t | 30 |
| 2 | **Dance of the Bee Sting: True Flutter**<br>CANON | Single accelerated thrust; highest precision single-hit | RAY: length 8.5 × width 0.65 × height 1.8 | 1 hit × 1.65 (Σ1.65) | 6.81 | 6.0s / 120t | 36 |
| 3 | **Dance of the Dragonfly: Compound Eye Hexagon**<br>CANON | Six-point precision thrust pattern | RAY FAN: range 4.5 × total width 3.2 × height 2.2; 6 points | 6 hits × 0.25 (Σ1.50) | 6.19 | 7.0s / 140t | 42 |
| 4 | **Dance of the Centipede: Hundred-Legged Zigzag**<br>CANON | Zigzag charge with momentum | SPLINE CAPSULE: path 8.0 × width 1.0 × height 2.0 | 3 hits × 0.50 (Σ1.50) | 6.19 | 7.5s / 150t | 44 |
| 5 | **Butterfly Veil**<br>KIMETSU ORIGINAL | Evasive side-step with one quick needle cut | CAPSULE: path 3.5 × width 0.9 × height 2.0 | 1 hit × 0.65 (Σ0.65) | 2.68 | 6.0s / 120t | 24 |
| 6 | **Wisteria Needle**<br>KIMETSU ORIGINAL | Long-range poison needle projectile | PROJECTILE: range 12 × width 0.45 × height 0.45 | 1 hit × 1.10 (Σ1.10) | 4.54 | 6.5s / 130t | 30 |
| 7 | **Pollen Screen**<br>KIMETSU ORIGINAL | Short-lived control cloud to create disengage | CYLINDER: radius 3.0 (diameter 6) × height 2.5; duration 2.5s | 1 tick × 0.30 (Σ0.30) | 1.24 | 12.0s / 240t | 38 |
| 8 | **Dragonfly Cross Stabs**<br>KIMETSU ORIGINAL | Four crossing thrusts that punish frontal guard | RAY/ARC: length 5.0 × width 2.5 × height 2.1 | 4 hits × 0.35 (Σ1.40) | 5.77 | 7.0s / 140t | 40 |
| 9 | **Venom Reversal**<br>KIMETSU ORIGINAL | Precision parry and poison puncture | ARC: radius 2.8 × angle 110° × height 2.2 | 1 counter hit × 1.20 (Σ1.20) | 4.95 | 10.0s / 200t | 34 |
| 10 | **Thousand Wing Assault**<br>KIMETSU ORIGINAL | High-speed many-sting sequence with strict hit cap | CAPSULE: path 5.5 × width 1.2 × height 2.2 | 6 hits × 0.28 (Σ1.68) | 6.93 | 10.0s / 200t | 52 |
| 11 | **Butterfly Funeral**<br>KIMETSU ORIGINAL — ULTIMATE | Aerial multi-sting finisher and controlled toxin burst | CAPSULE: path 7.0 × width 1.3 × height 2.4 + final sphere radius 2.0 | 5 hits × (0.45 + 0.45 + 0.45 + 0.45 + 1.20) (Σ3.00) | 12.38 | 15.0s / 300t | 68 |

### 01. Butterfly Dance: Caprice
- **Source tag:** CANON.
- **Gameplay role:** Leaping multi-sting that appears as one rapid thrust.
- **Hitbox:** CAPSULE: path 5.0 × width 0.75 × height 2.0; 4 micro-hit windows. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 8 ticks.
- **Damage:** 4 hits × 0.32; total coefficient **1.28**; start-stat PvE raw estimate **5.28 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 5.0s (100 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** consume up to 1 Venom Mark; poison contribution included in cast budget.
- **Animation / VFX:** กระโดดโค้งแล้วแทงเร็ว 4 จุด; butterfly particles เฉพาะปลายดาบ.
- **Counterplay:** ถอยหลัง/ใช้ shield; micro-hits มี interval 2 ticks.

### 02. Dance of the Bee Sting: True Flutter
- **Source tag:** CANON.
- **Gameplay role:** Single accelerated thrust; highest precision single-hit.
- **Hitbox:** RAY: length 8.5 × width 0.65 × height 1.8. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.65; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ใช้ Venom Mark 1 stack เพิ่ม poison component 0.35 coef (รวมไม่เกิน cast budget).
- **Animation / VFX:** ย่อตัวแล้วพุ่งแทงตรง; trail เป็นเส้นผึ้งแคบ.
- **Counterplay:** หลบด้านข้าง; telegraph 5 ticks.

### 03. Dance of the Dragonfly: Compound Eye Hexagon
- **Source tag:** CANON.
- **Gameplay role:** Six-point precision thrust pattern.
- **Hitbox:** RAY FAN: range 4.5 × total width 3.2 × height 2.2; 6 points. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 9 ticks.
- **Damage:** 6 hits × 0.25; total coefficient **1.50**; start-stat PvE raw estimate **6.19 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** แต่ละ target โดนสูงสุด 4 hits; poison stacks max3.
- **Animation / VFX:** แทง 6 จุดเป็น hexagon รอบ weak points; VFX จุดผีเสื้อหกตำแหน่ง.
- **Counterplay:** ออกจากระยะ 4.5; block ลดแต่ละ hit.

### 04. Dance of the Centipede: Hundred-Legged Zigzag
- **Source tag:** CANON.
- **Gameplay role:** Zigzag charge with momentum.
- **Hitbox:** SPLINE CAPSULE: path 8.0 × width 1.0 × height 2.0. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 7 ticks.
- **Damage:** 3 hits × 0.50; total coefficient **1.50**; start-stat PvE raw estimate **6.19 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ถ้าชนกำแพงก่อนสุดทาง skill cancel; no auto track.
- **Animation / VFX:** วิ่งซิกแซกเป็น 3 segment แล้วแทงปลายทาง.
- **Counterplay:** อ่าน path และตั้ง block ที่ปลาย; terrain ปิดทางได้.

### 05. Butterfly Veil
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Evasive side-step with one quick needle cut.
- **Hitbox:** CAPSULE: path 3.5 × width 0.9 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 1 ticks และ active 2 ticks.
- **Damage:** 1 hit × 0.65; total coefficient **0.65**; start-stat PvE raw estimate **2.68 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 24/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** dodge window 2 ticks; does not grant invisibility.
- **Animation / VFX:** สไลด์ออกด้านข้างพร้อมผีเสื้อแตกกระจาย.
- **Counterplay:** AoE และ ground attacks ยังโดนได้.

### 06. Wisteria Needle
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Long-range poison needle projectile.
- **Hitbox:** PROJECTILE: range 12 × width 0.45 × height 0.45. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 1 ticks.
- **Damage:** 1 hit × 1.10; total coefficient **1.10**; start-stat PvE raw estimate **4.54 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** apply Venom Mark 1 stack; projectile stops at block.
- **Animation / VFX:** ยิงเข็มสีม่วงบางมาก; no large explosion.
- **Counterplay:** หลบง่ายหากมองเห็นเส้น; cover blocks.

### 07. Pollen Screen
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Short-lived control cloud to create disengage.
- **Hitbox:** CYLINDER: radius 3.0 (diameter 6) × height 2.5; duration 2.5s. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 50 ticks.
- **Damage:** 1 tick × 0.30; total coefficient **0.30**; start-stat PvE raw estimate **1.24 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 12.0s (240 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ลด movement 8% และเพิ่ม Venom Mark ได้ 1 ครั้ง; no blind.
- **Animation / VFX:** กระจายเกสรม่วงเป็นวงโปร่ง; ไม่บัง vision เต็มจอ.
- **Counterplay:** ออกจากวง; wind/cleanse may remove; damage tiny.

### 08. Dragonfly Cross Stabs
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Four crossing thrusts that punish frontal guard.
- **Hitbox:** RAY/ARC: length 5.0 × width 2.5 × height 2.1. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 8 ticks.
- **Damage:** 4 hits × 0.35; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** consume 1 Venom Mark for poison component 0.35 coef.
- **Animation / VFX:** แทงไขว้สี่ทิศเป็น X; particle six-wing accents.
- **Counterplay:** หลบหลังผู้ใช้; block ลด damage 70%.

### 09. Venom Reversal
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Precision parry and poison puncture.
- **Hitbox:** ARC: radius 2.8 × angle 110° × height 2.2. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 counter hit × 1.20; total coefficient **1.20**; start-stat PvE raw estimate **4.95 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** counter window 4 ticks; apply 1 Venom Mark; no stun.
- **Animation / VFX:** หลบข้อมือแล้วแทงกลับจุดเดิม.
- **Counterplay:** ใช้ projectile/AoE; bait 4-tick window.

### 10. Thousand Wing Assault
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** High-speed many-sting sequence with strict hit cap.
- **Hitbox:** CAPSULE: path 5.5 × width 1.2 × height 2.2. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 12 ticks.
- **Damage:** 6 hits × 0.28; total coefficient **1.68**; start-stat PvE raw estimate **6.93 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 52/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max 4 hits; poison included in total coefficient budget.
- **Animation / VFX:** วนรอบเป้าหมายเล็กน้อยและแทง 6 ครั้ง; wing trails 6 เส้น.
- **Counterplay:** interrupt startup; dodge backward after first sting.

### 11. Butterfly Funeral
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Aerial multi-sting finisher and controlled toxin burst.
- **Hitbox:** CAPSULE: path 7.0 × width 1.3 × height 2.4 + final sphere radius 2.0. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 10 ticks และ active 14 ticks.
- **Damage:** 5 hits × (0.45 + 0.45 + 0.45 + 0.45 + 1.20); total coefficient **3.00**; start-stat PvE raw estimate **12.38 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 68/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; poison included within 3.00 coefficient; no instant-kill poison.
- **Animation / VFX:** พุ่งวนเป็นรูปปีกผีเสื้อแล้วลงแทง; final bloom of violet particles.
- **Counterplay:** startup 10 ticks; interrupt or dodge out of path; poison has antidote.

## 3. Flower Breathing — ปราณบุปผา (FLOWER)

**Combat identity:** Elegant precision, defensive parry, graceful curved slashes and perception-based timing. Strong when timing is excellent; low raw burst and vulnerable after focus.
**Passive (not counted in 11):** Focused Vision — Perfect Dodge เปิด **Petal Focus** 2.5s: เพิ่ม window ของ parry 1 tick สำหรับครั้งถัดไป (ใช้ได้ครั้งเดียว, ICD 8s); ไม่เพิ่ม damage หรือ slow โลกจริง.
**Weapon compatibility:** Standard Katana; visuals use petal trails. Equinoctial Vermilion Eye is a perception ability, not a damage buff.
**VFX palette:** ชมพูอ่อน / ขาวกลีบดอก / แดงชาด; particles เป็นกลีบดอกแบบ voxel, ปริมาณต่ำ.
**Anime/Game reference:** Honorable Shadow Plum, Crimson Hanagoromo, Peonies of Futility, Whirling Peach, Equinoctial Vermilion Eye. Other 6/7 slots include KIMETSU Original variations.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Honorable Shadow Plum**<br>CANON — Second Form | Rotating defensive cuts that turn aside attacks | ARC: radius 3.5 × 180° × height 2.4 | 2 hits × 0.62 (Σ1.24) | 5.12 | 6.0s / 120t | 32 |
| 2 | **Crimson Hanagoromo**<br>CANON — Fourth Form | Single curved graceful slash | CAPSULE CURVE: path 5.5 × width 1.6 × height 2.4; curve offset 1.5 | 1 hit × 1.40 (Σ1.40) | 5.77 | 4.5s / 90t | 28 |
| 3 | **Peonies of Futility**<br>CANON — Fifth Form | Nine flowing strikes; high multi-hit but per-cast limit | ARC: radius 4.5 × angle 70° × height 2.4 | 6 hits × 0.28 (Σ1.68) | 6.93 | 7.5s / 150t | 42 |
| 4 | **Whirling Peach**<br>CANON — Sixth Form | Evasive spin attack using body momentum | ARC: radius 3.8 × 250° × height 2.3 | 1 hit × 1.35 (Σ1.35) | 5.57 | 6.5s / 130t | 30 |
| 5 | **Equinoctial Vermilion Eye**<br>CANON — Final Form | Perception focus; precision utility at serious cost | SELF BUFF: radius N/A; target acquisition cone 35° up to 16 blocks | 0 damage (Σ0.00) | 0.00 | 45.0s / 900t | 45 |
| 6 | **Petal Guard**<br>KIMETSU ORIGINAL | Petal-shaped rotating guard and light counter | ARC: radius 3.0 × 200° × height 2.4 | 1 counter hit × 1.25 (Σ1.25) | 5.16 | 8.0s / 160t | 34 |
| 7 | **Bloom Step**<br>KIMETSU ORIGINAL | Short evasive dash through a narrow gap | CAPSULE: path 4.0 × width 0.9 × height 2.0 | 1 graze hit × 0.50 (Σ0.50) | 2.06 | 5.5s / 110t | 24 |
| 8 | **Falling Blossom Arc**<br>KIMETSU ORIGINAL | Descending diagonal cut with two angles | ARC: radius 4.5 × angle 85° × height 3.5 | 2 hits × 0.78 (Σ1.56) | 6.44 | 6.5s / 130t | 36 |
| 9 | **Petal Mirror Counter**<br>KIMETSU ORIGINAL | Precise counter after drawing an attack into range | ARC: radius 3.2 × angle 120° × height 2.3 | 1 counter hit × 1.55 (Σ1.55) | 6.39 | 10.0s / 200t | 38 |
| 10 | **Pollen Veil**<br>KIMETSU ORIGINAL | Soft area control without hard blindness | CYLINDER: radius 3.5 (diameter 7) × height 2.3; duration 2s | 2 ticks × 0.30 (Σ0.60) | 2.48 | 12.0s / 240t | 38 |
| 11 | **Vermilion Petal Requiem**<br>KIMETSU ORIGINAL — ULTIMATE | Focused perception into a precise multi-angle finisher | ARC/CAPSULE: range 7.0 × width 2.2 × height 2.8; 3 strike lanes | 3 hits × (0.80 + 0.80 + 1.80) (Σ3.40) | 14.03 | 15.0s / 300t | 68 |

### 01. Honorable Shadow Plum
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Rotating defensive cuts that turn aside attacks.
- **Hitbox:** ARC: radius 3.5 × 180° × height 2.4. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 6 ticks.
- **Damage:** 2 hits × 0.62; total coefficient **1.24**; start-stat PvE raw estimate **5.12 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 32/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** deflects up to 1 light projectile or melee hit during first 4 ticks.
- **Animation / VFX:** หมุนข้อมือทำวงกลมเล็กพร้อมกลีบพลัม; no invulnerability full duration.
- **Counterplay:** heavy/ultimate bypass; wait until active window ends.

### 02. Crimson Hanagoromo
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Single curved graceful slash.
- **Hitbox:** CAPSULE CURVE: path 5.5 × width 1.6 × height 2.4; curve offset 1.5. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.40; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 4.5s (90 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** no hard CC; slight hit-stop visual only.
- **Animation / VFX:** ก้าวเบาแล้วฟันโค้งหนึ่งเส้น; red-pink petal trail.
- **Counterplay:** หลบออกนอก curve; guard works.

### 03. Peonies of Futility
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Nine flowing strikes; high multi-hit but per-cast limit.
- **Hitbox:** ARC: radius 4.5 × angle 70° × height 2.4. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 12 ticks.
- **Damage:** 6 hits × 0.28; total coefficient **1.68**; start-stat PvE raw estimate **6.93 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** visual 9 slashes but 6 damage windows; same target max4 hits.
- **Animation / VFX:** ฟันเก้าจังหวะต่อเนื่องแบบคลื่นกลีบ; VFX ไม่สร้าง hit ทุกภาพ.
- **Counterplay:** หลบออกด้านข้างหลัง hit 2; stagger interrupts remaining chain.

### 04. Whirling Peach
- **Source tag:** CANON — Sixth Form.
- **Gameplay role:** Evasive spin attack using body momentum.
- **Hitbox:** ARC: radius 3.8 × 250° × height 2.3. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.35; total coefficient **1.35**; start-stat PvE raw estimate **5.57 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** after successful dodge, can cast within 1.5s for +0.25 coefficient (once; total cap applies).
- **Animation / VFX:** หมุนตัวหลัง dodge แล้วฟันย้อนกลับ; no teleport.
- **Counterplay:** รอ dodge แล้ว punish recovery.

### 05. Equinoctial Vermilion Eye
- **Source tag:** CANON — Final Form.
- **Gameplay role:** Perception focus; precision utility at serious cost.
- **Hitbox:** SELF BUFF: radius N/A; target acquisition cone 35° up to 16 blocks. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 60 ticks.
- **Damage:** 0 damage; total coefficient **0.00**; start-stat PvE raw estimate **0.00 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 45/100; cooldown 45.0s (900 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** focus 3s: parry window +1 tick and reveal target movement trail; after ends apply Eye Strain 4s (screen vignette, no blind); cannot stack.
- **Animation / VFX:** กล้องเข้าใกล้ดวงตาแล้วโลกไม่หยุดจริง; UI cue ชัดเจน.
- **Counterplay:** interrupt startup 6 ticks; wait out 3s; do not make PvP time-slow.

### 06. Petal Guard
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Petal-shaped rotating guard and light counter.
- **Hitbox:** ARC: radius 3.0 × 200° × height 2.4. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 4 ticks.
- **Damage:** 1 counter hit × 1.25; total coefficient **1.25**; start-stat PvE raw estimate **5.16 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** reduces frontal melee 45% for 4 ticks; one counter.
- **Animation / VFX:** หมุนดาบสร้างกลีบป้องกันเป็น fan.
- **Counterplay:** attack from rear or use ranged pressure.

### 07. Bloom Step
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Short evasive dash through a narrow gap.
- **Hitbox:** CAPSULE: path 4.0 × width 0.9 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 1 ticks และ active 2 ticks.
- **Damage:** 1 graze hit × 0.50; total coefficient **0.50**; start-stat PvE raw estimate **2.06 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 24/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** dodge window 2 ticks; next Flower skill gets +0.15 range only.
- **Animation / VFX:** step สั้นราวกลีบร่วง; no invisibility.
- **Counterplay:** AoE unaffected.

### 08. Falling Blossom Arc
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Descending diagonal cut with two angles.
- **Hitbox:** ARC: radius 4.5 × angle 85° × height 3.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.78; total coefficient **1.56**; start-stat PvE raw estimate **6.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** second hit knockback 0.2.
- **Animation / VFX:** กระโดดสั้นแล้วตวัดลงเป็นแนวโค้ง.
- **Counterplay:** หลบถอยหลัง; visible arc cue.

### 09. Petal Mirror Counter
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Precise counter after drawing an attack into range.
- **Hitbox:** ARC: radius 3.2 × angle 120° × height 2.3. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 counter hit × 1.55; total coefficient **1.55**; start-stat PvE raw estimate **6.39 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** counter window 4 ticks; success restores 6 Stamina.
- **Animation / VFX:** ยืนนิ่งปล่อยกลีบหมุนแล้วสวนหนึ่งจังหวะ.
- **Counterplay:** avoid attacking into the window; projectiles do not trigger it.

### 10. Pollen Veil
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Soft area control without hard blindness.
- **Hitbox:** CYLINDER: radius 3.5 (diameter 7) × height 2.3; duration 2s. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 40 ticks.
- **Damage:** 2 ticks × 0.30; total coefficient **0.60**; start-stat PvE raw estimate **2.48 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 12.0s (240 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** target accuracy indicator only; no camera blur; slows 5% max.
- **Animation / VFX:** โปรยกลีบดอกและเกสรสีชมพูต่ำ ๆ.
- **Counterplay:** walk out; no root; wind can disperse.

### 11. Vermilion Petal Requiem
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Focused perception into a precise multi-angle finisher.
- **Hitbox:** ARC/CAPSULE: range 7.0 × width 2.2 × height 2.8; 3 strike lanes. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 10 ticks และ active 12 ticks.
- **Damage:** 3 hits × (0.80 + 0.80 + 1.80); total coefficient **3.40**; start-stat PvE raw estimate **14.03 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 68/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; focus cue not time-stop; recovery 8 ticks.
- **Animation / VFX:** focus 10 ticks then three cuts in petal arc; final red-petal burst.
- **Counterplay:** telegraph 10 ticks; interrupt; evade lane changes; ultimate not auto-aim.

## 3. Love Breathing — ปราณความรัก (LOVE)

**Combat identity:** Flexible long-arc attacks, wide changing angles, mobility and multi-target pressure. Strong reach; weak if opponent closes inside the weapon arc or interrupts wind-up.
**Passive (not counted in 11):** Flexible Motion — การโจมตีแบบ whip-arc ของ Love ได้ range bonus +0.5 blocks แต่ Hitbox width ไม่เพิ่ม; หลังใช้ท่า wide-arc มี recovery เพิ่ม 2 ticks เพื่อไม่ให้เป็นพื้นที่ครอบจักรวาล.
**Weapon compatibility:** Canon ใช้ flexible whip-like Nichirin blade ซึ่งยังไม่อยู่ใน approved 4 weapon models. V1 ใช้ Standard Katana เป็น proxy พร้อม curved ribbon VFX; ต้องมี approval หากจะทำ flexible weapon model จริง.
**VFX palette:** ชมพู / magenta / ขาว / lavender; ใช้เส้นโค้งนุ่มและหัวใจ abstract เล็กน้อย ห้ามทำ UI/FX เป็นการ์ตูนหวานเกิน.
**Anime/Game reference:** Shivers of First Love, Love Pangs, Catlove Shower, Swaying Love Wildclaw, Cat-Legged Winds of Love; additional techniques are KIMETSU Original.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Shivers of First Love**<br>CANON — First Form | Forward winding multi-angle slash | CAPSULE CURVE: path 6.0 × width 2.0 × height 2.4; curve offset 1.5 | 2 hits × 0.70 (Σ1.40) | 5.77 | 4.5s / 90t | 30 |
| 2 | **Love Pangs**<br>CANON — Second Form | Long whipping swing with multiple angle cuts | ARC PATH: radius 7.0 × total sweep 120° × height 2.5; width 6.1 | 2 hits × 0.82 (Σ1.64) | 6.76 | 6.0s / 120t | 36 |
| 3 | **Catlove Shower**<br>CANON — Third Form | Overhead flexible multi-cut | ARC: radius 5.0 × angle 100° × height 4.0 | 3 hits × 0.58 (Σ1.74) | 7.18 | 7.0s / 140t | 42 |
| 4 | **Swaying Love, Wildclaw**<br>CANON — Fifth Form | Zigzag whipping cuts across a broad lane | SPLINE CAPSULE: path 7.5 × width 3.0 × height 2.5 | 3 hits × 0.62 (Σ1.86) | 7.67 | 8.0s / 160t | 46 |
| 5 | **Cat-Legged Winds of Love**<br>CANON — Sixth Form | Agile footwork and sweeping attack | ARC: radius 4.5 × angle 135° × height 2.3 | 1 hit × 1.45 (Σ1.45) | 5.98 | 6.5s / 130t | 32 |
| 6 | **Ribbon Arc Reversal**<br>KIMETSU ORIGINAL | Backstep and long counter lash | ARC PATH: radius 6.0 × angle 100° × height 2.3 | 1 counter hit × 1.40 (Σ1.40) | 5.77 | 9.0s / 180t | 36 |
| 7 | **Spiral Embrace**<br>KIMETSU ORIGINAL | 360-degree spiral to clear surrounding enemies | ARC: radius 4.2 × 360° × height 2.5 | 2 hits × 0.78 (Σ1.56) | 6.44 | 7.5s / 150t | 40 |
| 8 | **Heartline Chase**<br>KIMETSU ORIGINAL | Curved dash to catch an escaping enemy | CAPSULE: path 7.0 × width 1.4 × height 2.2; one bend max 25° | 1 hit × 1.65 (Σ1.65) | 6.81 | 7.0s / 140t | 38 |
| 9 | **Whipblade Fan**<br>KIMETSU ORIGINAL | Wide fan of flexible blade arcs | ARC: radius 6.0 × angle 110° × height 2.6 | 3 hits × 0.55 (Σ1.65) | 6.81 | 8.5s / 170t | 48 |
| 10 | **Love’s Pulse**<br>KIMETSU ORIGINAL | Short team-support rhythm; no direct burst | SELF/ALLY BUFF: radius 5.0 × height 3.0; affects up to 3 allies | 0 damage (Σ0.00) | 0.00 | 18.0s / 360t | 42 |
| 11 | **Endless Heart Dragon**<br>KIMETSU ORIGINAL — ULTIMATE | Long-range serpentine whip path then converging finisher | SPLINE CAPSULE: path 9.0 × width 3.2 × height 3.0; final arc radius 4 | 4 hits × (0.55 + 0.55 + 0.55 + 1.65) (Σ3.30) | 13.61 | 15.0s / 300t | 72 |

### 01. Shivers of First Love
- **Source tag:** CANON — First Form.
- **Gameplay role:** Forward winding multi-angle slash.
- **Hitbox:** CAPSULE CURVE: path 6.0 × width 2.0 × height 2.4; curve offset 1.5. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 6 ticks.
- **Damage:** 2 hits × 0.70; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 4.5s (90 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** two contact points; no tracking after launch.
- **Animation / VFX:** พุ่งแล้วฟันเส้นโค้งรอบลำตัวเป้าหมาย; ribbon trail ชัด.
- **Counterplay:** หลบตั้งฉากกับ curve; block if facing.

### 02. Love Pangs
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Long whipping swing with multiple angle cuts.
- **Hitbox:** ARC PATH: radius 7.0 × total sweep 120° × height 2.5; width 6.1. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.82; total coefficient **1.64**; start-stat PvE raw estimate **6.76 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max2 hits; pulls no target.
- **Animation / VFX:** เหวี่ยงดาบเป็นคลื่น whip 2 จังหวะ; use Standard Katana proxy with ribbon-like trail.
- **Counterplay:** เข้าใกล้ด้านในของวง; interrupt windup.

### 03. Catlove Shower
- **Source tag:** CANON — Third Form.
- **Gameplay role:** Overhead flexible multi-cut.
- **Hitbox:** ARC: radius 5.0 × angle 100° × height 4.0. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.58; total coefficient **1.74**; start-stat PvE raw estimate **7.18 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** air targets can be hit once per phase; no launch-lock.
- **Animation / VFX:** กระโดดแล้วเหวี่ยงดาบลงเป็นเส้นโค้งคล้ายกรงเล็บแมว.
- **Counterplay:** หลบออกด้านข้าง; anti-air if timed.

### 04. Swaying Love, Wildclaw
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Zigzag whipping cuts across a broad lane.
- **Hitbox:** SPLINE CAPSULE: path 7.5 × width 3.0 × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 10 ticks.
- **Damage:** 3 hits × 0.62; total coefficient **1.86**; start-stat PvE raw estimate **7.67 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 46/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** secondary targets 70%; same target max2.
- **Animation / VFX:** ฟาดดาบเป็น zigzag 3 แนว; trails pink-white.
- **Counterplay:** หลบจาก lane; path previsualization 6 ticks.

### 05. Cat-Legged Winds of Love
- **Source tag:** CANON — Sixth Form.
- **Gameplay role:** Agile footwork and sweeping attack.
- **Hitbox:** ARC: radius 4.5 × angle 135° × height 2.3. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.45; total coefficient **1.45**; start-stat PvE raw estimate **5.98 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 32/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** after dodge can cast within 1.5s; no extra damage.
- **Animation / VFX:** ก้าวขาเบาสลับทิศแล้วตวัดดาบเป็นวงต่ำ.
- **Counterplay:** bait dodge; attack recovery.

### 06. Ribbon Arc Reversal
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Backstep and long counter lash.
- **Hitbox:** ARC PATH: radius 6.0 × angle 100° × height 2.3. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 4 ticks.
- **Damage:** 1 counter hit × 1.40; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** counter window 4 ticks; only frontal melee trigger.
- **Animation / VFX:** ถอยหลังครึ่งก้าวแล้วฟาดเส้นโค้งกลับ.
- **Counterplay:** projectiles/AoE not counterable.

### 07. Spiral Embrace
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** 360-degree spiral to clear surrounding enemies.
- **Hitbox:** ARC: radius 4.2 × 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.78; total coefficient **1.56**; start-stat PvE raw estimate **6.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** max 2 hits per target; no pull.
- **Animation / VFX:** หมุนตัวแล้ววาดเกลียวรอบตัว; VFX double helix.
- **Counterplay:** step outside radius; punish recovery 2 ticks.

### 08. Heartline Chase
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Curved dash to catch an escaping enemy.
- **Hitbox:** CAPSULE: path 7.0 × width 1.4 × height 2.2; one bend max 25°. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.65; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** aim locked at cast start; no homing beyond 25°.
- **Animation / VFX:** พุ่งโค้งเพียงครั้งเดียวแล้วฟัน; no hard lock.
- **Counterplay:** move after startup; cover block.

### 09. Whipblade Fan
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Wide fan of flexible blade arcs.
- **Hitbox:** ARC: radius 6.0 × angle 110° × height 2.6. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 7 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 8.5s (170 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max2; outer edge 70% damage.
- **Animation / VFX:** เหวี่ยงดาบกางออกเป็นพัด 3 แนว.
- **Counterplay:** close distance to inside arc; interrupt startup.

### 10. Love’s Pulse
- **Source tag:** KIMETSU ORIGINAL.
- **Gameplay role:** Short team-support rhythm; no direct burst.
- **Hitbox:** SELF/ALLY BUFF: radius 5.0 × height 3.0; affects up to 3 allies. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 1 ticks.
- **Damage:** 0 damage; total coefficient **0.00**; start-stat PvE raw estimate **0.00 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 18.0s (360 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** allies gain movement control resistance 8% for 2.5s; not damage.
- **Animation / VFX:** ยืนหมุนดาบให้เกิดวงกลีบสีชมพูอ่อน.
- **Counterplay:** buff icon shows duration; cannot stack.

### 11. Endless Heart Dragon
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Long-range serpentine whip path then converging finisher.
- **Hitbox:** SPLINE CAPSULE: path 9.0 × width 3.2 × height 3.0; final arc radius 4. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 12 ticks และ active 15 ticks.
- **Damage:** 4 hits × (0.55 + 0.55 + 0.55 + 1.65); total coefficient **3.30**; start-stat PvE raw estimate **13.61 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 72/100; cooldown 15.0s (300 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; maximum 3 hits per target; no pull-lock.
- **Animation / VFX:** วาดเส้นโค้ง 3 ชั้นเป็นมังกรริบบิ้นแล้วฟันจบ.
- **Counterplay:** path previews 12 ticks; dodge out of central convergence; interrupt startup.

## 3. Beast Breathing — ปราณสัตว์ป่า (BEAST)

**Combat identity:** Unpredictable twin-blade aggression, sensory tracking, lunges and rough multi-angle cuts. Strong at close pursuit; poor against disciplined guard and long-range control.
**Passive (not counted in 11):** Spatial Awareness — ตรวจจับการเคลื่อนไหวใน radius 8 blocks ผ่านเสียง/outline สั้น ๆ (ไม่เห็นทะลุกำแพงหนาเกิน 1 block และไม่เผย HP/สถานะ); ping สูงสุดทุก 6s.
**Weapon compatibility:** Dual Serrated Swords เป็นอาวุธประจำสาย; Standard Katana ใช้ไม่ได้กับท่าที่ต้องถือสองมือ.
**VFX palette:** เทาเหล็ก / น้ำเงินคราม / ขาวฝุ่น; VFX เป็นรอยกรงเล็บและเส้นคมไม่เป็นธาตุสัตว์จริง.
**Anime/Game reference:** Fangs: Pierce, Slice, Devour, Slice ’em to Pieces, Crazy Cutting, Palisade Bite, Spatial Awareness, Explosive Rush, Extending Bendy Slash, Whirling Fangs; use 10 canon named techniques and one KIMETSU original improvisation to create 11 active slots.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **First Fang: Pierce**<br>CANON — First Fang | Twin-blade forward thrust | RAY: length 4.8 × width 1.3 × height 2.0 | 1 hit × 1.35 (Σ1.35) | 5.57 | 3.0s / 60t | 22 |
| 2 | **Second Fang: Slice**<br>CANON — Second Fang | Cross X slash | 2 CAPSULE paths: length 4.5 × width 1.2 × height 2.2; combined width 3.0 | 2 hits × 0.70 (Σ1.40) | 5.77 | 4.0s / 80t | 28 |
| 3 | **Third Fang: Devour**<br>CANON — Third Fang | Twin horizontal throat-level cuts | ARC: radius 4.0 × angle 90° × height 2.0 | 2 hits × 0.78 (Σ1.56) | 6.44 | 4.5s / 90t | 30 |
| 4 | **Fourth Fang: Slice ’em to Pieces**<br>CANON — Fourth Fang | Rapid alternating dual slashes | ARC: radius 4.5 × angle 75° × height 2.3 | 3 hits × 0.55 (Σ1.65) | 6.81 | 5.5s / 110t | 34 |
| 5 | **Fifth Fang: Crazy Cutting**<br>CANON — Fifth Fang | Erratic wide slashes around user | ARC: radius 4.0 × angle 300° × height 2.5 | 4 hits × 0.42 (Σ1.68) | 6.93 | 6.5s / 130t | 40 |
| 6 | **Sixth Fang: Palisade Bite**<br>CANON — Sixth Fang | Crossing blades that pin an approach lane | CAPSULE: path 5.5 × width 2.1 × height 2.3 | 2 hits × 0.82 (Σ1.64) | 6.76 | 6.0s / 120t | 36 |
| 7 | **Seventh Fang: Spatial Awareness**<br>CANON — Seventh Fang / UTILITY | Sensory scan; reveals movement positions | SCAN: radius 12 blocks × 360°; line of sight through foliage only, not solid walls | 0 damage (Σ0.00) | 0.00 | 18.0s / 360t | 24 |
| 8 | **Eighth Fang: Explosive Rush**<br>CANON — Eighth Fang | Forward aggressive rush with repeated cuts | CAPSULE: path 7.0 × width 2.0 × height 2.4 | 3 hits × 0.55 (Σ1.65) | 6.81 | 6.5s / 130t | 40 |
| 9 | **Ninth Fang: Extending Bendy Slash**<br>CANON — Ninth Fang | Long-range flexible arm slash; extended reach concept | ARC: radius 6.5 × angle 90° × height 2.6 | 1 hit × 1.70 (Σ1.70) | 7.01 | 7.5s / 150t | 42 |
| 10 | **Tenth Fang: Whirling Fangs**<br>CANON — Tenth Fang | Rapid rotating twin-blade assault | ARC: radius 4.8 × angle 360° × height 2.5 | 3 hits × 0.62 (Σ1.86) | 7.67 | 8.0s / 160t | 46 |
| 11 | **Wild Instinct: Unbound Fang**<br>KIMETSU ORIGINAL — ULTIMATE | Improvised unpredictable pounce and cross-finisher | CAPSULE: path 8.0 × width 2.5 × height 2.8 + end ARC radius 3.0 | 3 hits × (0.75 + 0.75 + 1.80) (Σ3.30) | 13.61 | 14.0s / 280t | 68 |

### 01. First Fang: Pierce
- **Source tag:** CANON — First Fang.
- **Gameplay role:** Twin-blade forward thrust.
- **Hitbox:** RAY: length 4.8 × width 1.3 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.35; total coefficient **1.35**; start-stat PvE raw estimate **5.57 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 22/100; cooldown 3.0s (60 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** single target; no bleed.
- **Animation / VFX:** ก้มตัวแล้วแทงดาบคู่พร้อมกัน.
- **Counterplay:** หลบข้าง; narrow ray.

### 02. Second Fang: Slice
- **Source tag:** CANON — Second Fang.
- **Gameplay role:** Cross X slash.
- **Hitbox:** 2 CAPSULE paths: length 4.5 × width 1.2 × height 2.2; combined width 3.0. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 3 ticks และ active 4 ticks.
- **Damage:** 2 hits × 0.70; total coefficient **1.40**; start-stat PvE raw estimate **5.77 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 4.0s (80 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** two hits max; no root.
- **Animation / VFX:** ไขว้ดาบเป็น X; jagged trail.
- **Counterplay:** block one angle then sidestep second.

### 03. Third Fang: Devour
- **Source tag:** CANON — Third Fang.
- **Gameplay role:** Twin horizontal throat-level cuts.
- **Hitbox:** ARC: radius 4.0 × angle 90° × height 2.0. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 5 ticks.
- **Damage:** 2 hits × 0.78; total coefficient **1.56**; start-stat PvE raw estimate **6.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 4.5s (90 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** push 0.2 on second hit; no execute.
- **Animation / VFX:** ฟันแนวนอนสองทิศพร้อมกัน.
- **Counterplay:** stay outside 4 blocks or block.

### 04. Fourth Fang: Slice ’em to Pieces
- **Source tag:** CANON — Fourth Fang.
- **Gameplay role:** Rapid alternating dual slashes.
- **Hitbox:** ARC: radius 4.5 × angle 75° × height 2.3. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 7 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 5.5s (110 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max3; stagger 3 ticks on final.
- **Animation / VFX:** สลับมือซ้าย/ขวา 3 จังหวะ.
- **Counterplay:** interrupt after first hit; retreat.

### 05. Fifth Fang: Crazy Cutting
- **Source tag:** CANON — Fifth Fang.
- **Gameplay role:** Erratic wide slashes around user.
- **Hitbox:** ARC: radius 4.0 × angle 300° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 9 ticks.
- **Damage:** 4 hits × 0.42; total coefficient **1.68**; start-stat PvE raw estimate **6.93 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max2; no block bypass.
- **Animation / VFX:** ยกดาบสองเล่มแล้วฟันสะเปะสะปะเป็นวง.
- **Counterplay:** exit radius; no invulnerability.

### 06. Sixth Fang: Palisade Bite
- **Source tag:** CANON — Sixth Fang.
- **Gameplay role:** Crossing blades that pin an approach lane.
- **Hitbox:** CAPSULE: path 5.5 × width 2.1 × height 2.3. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 6 ticks.
- **Damage:** 2 hits × 0.82; total coefficient **1.64**; start-stat PvE raw estimate **6.76 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** brief slow 8% for 0.5s.
- **Animation / VFX:** ไขว้ดาบกดลงเหมือนกัดพื้นที่.
- **Counterplay:** dodge sideways; block frontal.

### 07. Seventh Fang: Spatial Awareness
- **Source tag:** CANON — Seventh Fang / UTILITY.
- **Gameplay role:** Sensory scan; reveals movement positions.
- **Hitbox:** SCAN: radius 12 blocks × 360°; line of sight through foliage only, not solid walls. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 1 ticks.
- **Damage:** 0 damage; total coefficient **0.00**; start-stat PvE raw estimate **0.00 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 24/100; cooldown 18.0s (360 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** mark moving targets 2s; does not reveal exact health or through walls.
- **Animation / VFX:** หมอบแตะพื้นแล้วคลื่น perception ring.
- **Counterplay:** remain still behind solid cover; ping is visible to nearby opponents.

### 08. Eighth Fang: Explosive Rush
- **Source tag:** CANON — Eighth Fang.
- **Gameplay role:** Forward aggressive rush with repeated cuts.
- **Hitbox:** CAPSULE: path 7.0 × width 2.0 × height 2.4. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 8 ticks.
- **Damage:** 3 hits × 0.55; total coefficient **1.65**; start-stat PvE raw estimate **6.81 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 6.5s (130 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** stop at first block; no auto-target switching.
- **Animation / VFX:** พุ่งด้วยไหล่ต่ำแล้วฟันดาบสองเล่มสลับ.
- **Counterplay:** interrupt startup or sidestep path.

### 09. Ninth Fang: Extending Bendy Slash
- **Source tag:** CANON — Ninth Fang.
- **Gameplay role:** Long-range flexible arm slash; extended reach concept.
- **Hitbox:** ARC: radius 6.5 × angle 90° × height 2.6. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.70; total coefficient **1.70**; start-stat PvE raw estimate **7.01 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** weapon reach extension is animation/VFX only; hitbox remains fixed.
- **Animation / VFX:** ยืดแขน/บิดตัวให้ดาบพุ่งโค้ง; no stretchy limb rig needed.
- **Counterplay:** stay close to user inside arc or dodge out.

### 10. Tenth Fang: Whirling Fangs
- **Source tag:** CANON — Tenth Fang.
- **Gameplay role:** Rapid rotating twin-blade assault.
- **Hitbox:** ARC: radius 4.8 × angle 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.62; total coefficient **1.86**; start-stat PvE raw estimate **7.67 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 46/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** max2 hits per target; knockback 0.15.
- **Animation / VFX:** หมุนตัวพร้อมดาบคู่สร้างรอยเขี้ยวเป็นวง.
- **Counterplay:** leave circle before hit 2; block reduces each hit.

### 11. Wild Instinct: Unbound Fang
- **Source tag:** KIMETSU ORIGINAL — ULTIMATE.
- **Gameplay role:** Improvised unpredictable pounce and cross-finisher.
- **Hitbox:** CAPSULE: path 8.0 × width 2.5 × height 2.8 + end ARC radius 3.0. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 9 ticks และ active 12 ticks.
- **Damage:** 3 hits × (0.75 + 0.75 + 1.80); total coefficient **3.30**; start-stat PvE raw estimate **13.61 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 68/100; cooldown 14.0s (280 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; no decapitation/instant kill; max3 hit windows.
- **Animation / VFX:** พุ่งต่ำแบบสี่ขาแล้วสลับทิศโจมตี; final X slash.
- **Counterplay:** path preview 9 ticks; dodge to side; interruption stops later hits.

## 3. Sun Breathing / Hinokami Kagura — ปราณตะวัน / ฮิโนคามิคางุระ (SUN)

**Combat identity:** Continuous flowing sword forms, high execution demand, balanced offense, rotation and sustained pressure. Strong overall toolkit but high stamina and Mastery requirements.
**Passive (not counted in 11):** Solar Rhythm — หากใช้สกิลคนละท่าต่อเนื่องโดยไม่ whiff 3 ครั้ง จะได้ **Sun Rhythm** 1 stack สูงสุด 3; ลด Stamina cost ของสกิลถัดไป 5 ต่อ stack (สูงสุด 15) ไม่เพิ่ม Damage; หมดใน 6s.
**Weapon compatibility:** Standard Katana; all Sun techniques use one blade and smooth continuous transitions.
**VFX palette:** แดงชาด / ส้มอาทิตย์ / ทอง / ขาวสว่าง; VFX เป็นเปลวสุริยะและเส้นวงแหวน แต่ต้องไม่ทำให้ผู้เล่นเข้าใจว่าไฟจริงสร้าง terrain fire.
**Anime/Game reference:** Hinokami Kagura/Sun forms include Dance, Clear Blue Sky, Raging Sun, Burning Bones Summer Sun, Sunflower Thrust, Fire Wheel, Fake Rainbow, Flame Dance, Dragon Sun Halo Head Dance and Thirteenth Form sequence. Select 11 skill slots; naming/order in KIMETSU is not a claim that canon has exactly 11 forms.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Dance**<br>CANON — Sun Form | Long vertical curved slash | CAPSULE CURVE: path 5.5 × width 1.8 × height 3.2 | 1 hit × 1.45 (Σ1.45) | 5.98 | 4.0s / 80t | 28 |
| 2 | **Dancing Flash**<br>CANON VARIANT / GAME REFERENCE | Fast dash follow-up derived from Dance | CAPSULE: path 7.0 × width 1.3 × height 2.3 | 1 hit × 1.55 (Σ1.55) | 6.39 | 5.0s / 100t | 32 |
| 3 | **Clear Blue Sky**<br>CANON — Second Form | Two circular slashes around the body | ARC: radius 4.0 × 360° × height 2.5 | 2 hits × 0.78 (Σ1.56) | 6.44 | 6.0s / 120t | 36 |
| 4 | **Raging Sun**<br>CANON — Third Form | Two crescent arcs in front | ARC: radius 5.0 × angle 100° × height 2.5 | 2 hits × 0.82 (Σ1.64) | 6.76 | 6.0s / 120t | 38 |
| 5 | **Burning Bones, Summer Sun**<br>CANON — Fourth Form | Multiple spinning rings to punish surround | ARC: radius 4.0 × 320° × height 2.6 | 3 hits × 0.58 (Σ1.74) | 7.18 | 7.0s / 140t | 42 |
| 6 | **Sunflower Thrust**<br>CANON — Eighth Form | Spiral thrust; single-target precision | RAY: length 8.0 × width 0.85 × height 2.0 | 1 hit × 1.70 (Σ1.70) | 7.01 | 6.0s / 120t | 34 |
| 7 | **Fire Wheel**<br>CANON — Tenth Form | Vertical rolling wheel slash | CAPSULE ARC: radius 4.5 × diameter 2.0 × height 4.5 | 2 hits × 0.85 (Σ1.70) | 7.01 | 7.0s / 140t | 42 |
| 8 | **Fake Rainbow**<br>CANON — Eleventh Form | Afterimage evasion and reposition | MOVEMENT: dash 5.5 blocks; hitbox none during afterimage; end strike optional | 1 graze hit × 0.55 (Σ0.55) | 2.27 | 8.0s / 160t | 30 |
| 9 | **Flame Dance**<br>CANON — Twelfth Form | Crossing two-swing combo | 2 CAPSULE paths: 5.5 × width 1.7 × height 2.4 | 2 hits × 0.88 (Σ1.76) | 7.26 | 7.0s / 140t | 40 |
| 10 | **Sun Halo Dragon Head Dance**<br>CANON — Ninth Form | Continuous dragon-shaped multi-target sequence | SPLINE CAPSULE: path 8.5 × width 2.2 × height 3.0; max 4 targets | 4 hits × 0.55 (Σ2.20) | 9.08 | 10.0s / 200t | 54 |
| 11 | **Thirteenth Form: Continuous Cycle**<br>CANON CONCEPT — ULTIMATE | Chain of Sun forms; sustained sequence, not one unavoidable hit | SEQUENCE: 3 arcs each radius 4.5 × angle 90° × height 3.0; final ray range 7 | 4 hits × (0.65 + 0.65 + 0.65 + 1.55) (Σ3.50) | 14.44 | 16.0s / 320t | 76 |

### 01. Dance
- **Source tag:** CANON — Sun Form.
- **Gameplay role:** Long vertical curved slash.
- **Hitbox:** CAPSULE CURVE: path 5.5 × width 1.8 × height 3.2. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 4 ticks.
- **Damage:** 1 hit × 1.45; total coefficient **1.45**; start-stat PvE raw estimate **5.98 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 28/100; cooldown 4.0s (80 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** slight upward knockback 0.2.
- **Animation / VFX:** ฟันโค้งขึ้นลงเป็นวงไฟแดงส้ม; sword path clear.
- **Counterplay:** หลบด้านข้าง; block front.

### 02. Dancing Flash
- **Source tag:** CANON VARIANT / GAME REFERENCE.
- **Gameplay role:** Fast dash follow-up derived from Dance.
- **Hitbox:** CAPSULE: path 7.0 × width 1.3 × height 2.3. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.55; total coefficient **1.55**; start-stat PvE raw estimate **6.39 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 32/100; cooldown 5.0s (100 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** dash cannot change direction after launch.
- **Animation / VFX:** ต่อจาก Dance ด้วย dash สั้นและฟันแนวนอน.
- **Counterplay:** หลบออกจาก path; block.

### 03. Clear Blue Sky
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Two circular slashes around the body.
- **Hitbox:** ARC: radius 4.0 × 360° × height 2.5. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.78; total coefficient **1.56**; start-stat PvE raw estimate **6.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 36/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** projectile deflect: 1 light projectile; no full guard.
- **Animation / VFX:** หมุนดาบสร้างวงแหวนสุริยะสองวง.
- **Counterplay:** ออกนอก radius; heavy projectile passes.

### 04. Raging Sun
- **Source tag:** CANON — Third Form.
- **Gameplay role:** Two crescent arcs in front.
- **Hitbox:** ARC: radius 5.0 × angle 100° × height 2.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 6 ticks.
- **Damage:** 2 hits × 0.82; total coefficient **1.64**; start-stat PvE raw estimate **6.76 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** outer ring damage 70%.
- **Animation / VFX:** ฟันเสี้ยวโค้งสองเส้นตัดกันเล็กน้อย.
- **Counterplay:** หลบด้านข้าง; hit 2 has 3-tick gap.

### 05. Burning Bones, Summer Sun
- **Source tag:** CANON — Fourth Form.
- **Gameplay role:** Multiple spinning rings to punish surround.
- **Hitbox:** ARC: radius 4.0 × 320° × height 2.6. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.58; total coefficient **1.74**; start-stat PvE raw estimate **7.18 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max2; no fire DoT.
- **Animation / VFX:** หมุนดาบ 3 วงเป็นแสงส้ม-ทอง ไม่ใช้ flame-zone.
- **Counterplay:** ออกนอกวง; wait for recovery.

### 06. Sunflower Thrust
- **Source tag:** CANON — Eighth Form.
- **Gameplay role:** Spiral thrust; single-target precision.
- **Hitbox:** RAY: length 8.0 × width 0.85 × height 2.0. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 2 ticks.
- **Damage:** 1 hit × 1.70; total coefficient **1.70**; start-stat PvE raw estimate **7.01 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 34/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** pierce guard stability only 10%; does not bypass block.
- **Animation / VFX:** แทงตรงพร้อมวงสุริยะ spiral around blade.
- **Counterplay:** หลบข้าง; line narrow.

### 07. Fire Wheel
- **Source tag:** CANON — Tenth Form.
- **Gameplay role:** Vertical rolling wheel slash.
- **Hitbox:** CAPSULE ARC: radius 4.5 × diameter 2.0 × height 4.5. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.85; total coefficient **1.70**; start-stat PvE raw estimate **7.01 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 42/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** can hit airborne target; no launch-lock.
- **Animation / VFX:** หมุนตัวเป็นวงล้อแนวดิ่ง; VFX ring vertical.
- **Counterplay:** อย่าอยู่ในแนววง; dodge sideways.

### 08. Fake Rainbow
- **Source tag:** CANON — Eleventh Form.
- **Gameplay role:** Afterimage evasion and reposition.
- **Hitbox:** MOVEMENT: dash 5.5 blocks; hitbox none during afterimage; end strike optional. จำนวนเป้าหมายสูงสุด: 1; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 2 ticks และ active 3 ticks.
- **Damage:** 1 graze hit × 0.55; total coefficient **0.55**; start-stat PvE raw estimate **2.27 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 30/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** dodge window 2 ticks; creates 1 false afterimage not entity.
- **Animation / VFX:** เหลือภาพเงา rainbow shimmer สั้น ๆ แล้วผู้ใช้ย้ายตำแหน่ง.
- **Counterplay:** AoE/ground attack still hits; follow true player.

### 09. Flame Dance
- **Source tag:** CANON — Twelfth Form.
- **Gameplay role:** Crossing two-swing combo.
- **Hitbox:** 2 CAPSULE paths: 5.5 × width 1.7 × height 2.4. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 5 ticks และ active 7 ticks.
- **Damage:** 2 hits × 0.88; total coefficient **1.76**; start-stat PvE raw estimate **7.26 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 40/100; cooldown 7.0s (140 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** cross hit applies minor stagger 3 ticks.
- **Animation / VFX:** ฟันแนวโค้งสองเส้นไขว้เป็น X; fire-colored trail but no burn status.
- **Counterplay:** step out of both lines; perfect guard first slash.

### 10. Sun Halo Dragon Head Dance
- **Source tag:** CANON — Ninth Form.
- **Gameplay role:** Continuous dragon-shaped multi-target sequence.
- **Hitbox:** SPLINE CAPSULE: path 8.5 × width 2.2 × height 3.0; max 4 targets. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 8 ticks และ active 12 ticks.
- **Damage:** 4 hits × 0.55; total coefficient **2.20**; start-stat PvE raw estimate **9.08 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 54/100; cooldown 10.0s (200 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max3; continuous movement but each segment cancellable by stagger.
- **Animation / VFX:** ฟันวนต่อเนื่องเกิดมังกรแสงสุริยะตาม path; dragon is VFX only.
- **Counterplay:** telegraph 8 ticks; leave path or stagger user.

### 11. Thirteenth Form: Continuous Cycle
- **Source tag:** CANON CONCEPT — ULTIMATE.
- **Gameplay role:** Chain of Sun forms; sustained sequence, not one unavoidable hit.
- **Hitbox:** SEQUENCE: 3 arcs each radius 4.5 × angle 90° × height 3.0; final ray range 7. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 12 ticks และ active 18 ticks.
- **Damage:** 4 hits × (0.65 + 0.65 + 0.65 + 1.55); total coefficient **3.50**; start-stat PvE raw estimate **14.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 76/100; cooldown 16.0s (320 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; must maintain timing; stagger interrupts later rotations.
- **Animation / VFX:** ต่อท่าหมุน 3 ชุดอย่างไหลลื่นแล้วแทงจบ; no world-scale sun beam.
- **Counterplay:** read 12-tick prep; interrupt or dodge between arcs; high stamina cost.

## 3. Moon Breathing — ปราณจันทรา (MOON)

**Combat identity:** Crescent-shaped ranged melee, layered blade arcs and unpredictable trajectories. High area coverage with visible projectile paths and strict limits on blade count.
**Passive (not counted in 11):** Crescent Edge — ท่าโจมตีที่สร้าง crescent projectile ได้รับ +0.5 blocks range เมื่อใช้จากระยะ stationary; ไม่เพิ่มจำนวนใบจันทร์หรือ Damage.
**Weapon compatibility:** Standard Katana as KIMETSU base. Canon Moon techniques are shown with Kokushibo’s altered flesh katana/BDA-enhanced blades; human use is an adaptation and faction eligibility remains OWNER DECISION.
**VFX palette:** ม่วงจันทรา / น้ำเงินคราม / เงิน / ดำ; crescent blades ต้องมีจำนวนจำกัดและมี trajectory อ่านได้.
**Anime/Game reference:** Select 11 known forms: Dark Moon Evening Palace, Pearl Flower Moongazing, Loathsome Moon Chains, Moon Spirit Calamitous Eddy, Perpetual Night Lonely Moon, Mirror of Misfortune Moonlit, Moon-Dragon Ringtail, Waning Moonswaths, Drilling Slashes Moon Through Bamboo Leaves, Catastrophe Tenman Crescent Moon, Moonbow Half Moon. Canon Moon forms are performed in conjunction with Kokushibo’s BDA; human implementation is not canon-confirmed.

| Slot | Skill / Source | Role | Hitbox dimensions | Hit pattern / total coef | Start PvE raw HP | CD | Stamina |
|---:|---|---|---|---|---:|---:|---:|
| 1 | **Dark Moon, Evening Palace**<br>CANON — First Form | Quick-draw horizontal crescent slash | CAPSULE: path 7.0 × width 1.2 × height 2.2 + crescent projectiles range 8 × width 0.45 | 1 hit × 1.45 (Σ1.45) | 5.98 | 5.0s / 100t | 32 |
| 2 | **Pearl Flower Moongazing**<br>CANON — Second Form | Three defensive crescent cuts | ARC: radius 4.5 × angle 100° × height 2.6 | 3 hits × 0.52 (Σ1.56) | 6.44 | 6.0s / 120t | 38 |
| 3 | **Loathsome Moon, Chains**<br>CANON — Third Form | Two broad crescents with smaller trailing blades | PROJECTILE FAN: range 10 × total width 5.0 × height 2.2 | 2 hits × 0.90 (Σ1.80) | 7.42 | 7.5s / 150t | 44 |
| 4 | **Moon Spirit Calamitous Eddy**<br>CANON — Fifth Form | Layered crescent vortex around user | ARC: radius 4.2 × 300° × height 2.8 | 3 hits × 0.60 (Σ1.80) | 7.42 | 8.0s / 160t | 46 |
| 5 | **Perpetual Night, Lonely Moon**<br>CANON — Sixth Form | Rapid forward slash chain with multiple crescents | CAPSULE PATH: length 7.0 × width 2.2 × height 2.6 | 3 hits × 0.62 (Σ1.86) | 7.67 | 8.0s / 160t | 46 |
| 6 | **Mirror of Misfortune, Moonlit**<br>CANON — Seventh Form | Layered mirrored arcs covering high and low lanes | ARC: radius 5.0 × angle 120° × height 4.0 | 2 hits × 0.90 (Σ1.80) | 7.42 | 8.0s / 160t | 48 |
| 7 | **Moon-Dragon Ringtail**<br>CANON — Eighth Form | Long sweeping dragon-tail crescent | CAPSULE CURVE: path 9.0 × width 2.0 × height 2.8 | 1 hit × 1.90 (Σ1.90) | 7.84 | 8.5s / 170t | 48 |
| 8 | **Waning Moonswaths**<br>CANON — Ninth Form | Descending crescent barrage | PROJECTILE FAN: range 12 × width 6.0 × height 5.0; 5 lanes | 5 hits × 0.35 (Σ1.75) | 7.22 | 9.0s / 180t | 52 |
| 9 | **Drilling Slashes, Moon Through Bamboo Leaves**<br>CANON — Tenth Form | Drilling layered slashes through one lane | RAY/CAPSULE: length 8.0 × width 2.4 × height 2.8 | 3 hits × 0.65 (Σ1.95) | 8.04 | 8.5s / 170t | 48 |
| 10 | **Catastrophe, Tenman Crescent Moon**<br>CANON — Fourteenth Form | Large multi-direction crescent field | ARC: radius 5.5 × angle 220° × height 3.5 | 3 hits × 0.75 (Σ2.25) | 9.28 | 11.0s / 220t | 60 |
| 11 | **Moonbow, Half Moon**<br>CANON — Sixteenth Form / ULTIMATE | Six heavy curved slashes crash into forward area | PROJECTILE FAN: range 10 × total width 7.0 × height 4.5; 4 damage lanes from six visuals | 4 hits × (0.65 + 0.65 + 0.65 + 1.45) (Σ3.40) | 14.03 | 16.0s / 320t | 76 |

### 01. Dark Moon, Evening Palace
- **Source tag:** CANON — First Form.
- **Gameplay role:** Quick-draw horizontal crescent slash.
- **Hitbox:** CAPSULE: path 7.0 × width 1.2 × height 2.2 + crescent projectiles range 8 × width 0.45. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 3 ticks.
- **Damage:** 1 hit × 1.45; total coefficient **1.45**; start-stat PvE raw estimate **5.98 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 32/100; cooldown 5.0s (100 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** max 3 small crescents; projectiles no homing.
- **Animation / VFX:** ชักดาบฟันหนึ่งครั้งแล้วปล่อยเสี้ยวจันทร์เล็กตามแนว.
- **Counterplay:** หลบ line; cover blocks crescents.

### 02. Pearl Flower Moongazing
- **Source tag:** CANON — Second Form.
- **Gameplay role:** Three defensive crescent cuts.
- **Hitbox:** ARC: radius 4.5 × angle 100° × height 2.6. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 4 ticks และ active 8 ticks.
- **Damage:** 3 hits × 0.52; total coefficient **1.56**; start-stat PvE raw estimate **6.44 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 38/100; cooldown 6.0s (120 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** first hit can deflect 1 light projectile.
- **Animation / VFX:** ฟันสามเส้นโค้งเป็นดอกจันทร์; blade arcs clearly countable.
- **Counterplay:** guard or leave cone.

### 03. Loathsome Moon, Chains
- **Source tag:** CANON — Third Form.
- **Gameplay role:** Two broad crescents with smaller trailing blades.
- **Hitbox:** PROJECTILE FAN: range 10 × total width 5.0 × height 2.2. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.90; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 44/100; cooldown 7.5s (150 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** max 2 hits per target; 4 small blades cosmetic/no extra damage.
- **Animation / VFX:** ปล่อยเสี้ยวจันทร์ใหญ่สองเส้นและ shards ประดับที่ไม่มี hitbox.
- **Counterplay:** dodge through gaps; no tracking.

### 04. Moon Spirit Calamitous Eddy
- **Source tag:** CANON — Fifth Form.
- **Gameplay role:** Layered crescent vortex around user.
- **Hitbox:** ARC: radius 4.2 × 300° × height 2.8. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.60; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 46/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max2; no suction.
- **Animation / VFX:** หมุนดาบสร้าง vortex ของเสี้ยวจันทร์ซ้อนชั้น.
- **Counterplay:** leave radius; projectiles can interrupt.

### 05. Perpetual Night, Lonely Moon
- **Source tag:** CANON — Sixth Form.
- **Gameplay role:** Rapid forward slash chain with multiple crescents.
- **Hitbox:** CAPSULE PATH: length 7.0 × width 2.2 × height 2.6. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.62; total coefficient **1.86**; start-stat PvE raw estimate **7.67 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 46/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** max 2 hits; crescents follow sword path only.
- **Animation / VFX:** ฟันต่อเนื่องขณะเคลื่อนหน้า; crescents staggered.
- **Counterplay:** sidestep path; interrupt startup.

### 06. Mirror of Misfortune, Moonlit
- **Source tag:** CANON — Seventh Form.
- **Gameplay role:** Layered mirrored arcs covering high and low lanes.
- **Hitbox:** ARC: radius 5.0 × angle 120° × height 4.0. จำนวนเป้าหมายสูงสุด: 4; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 7 ticks และ active 8 ticks.
- **Damage:** 2 hits × 0.90; total coefficient **1.80**; start-stat PvE raw estimate **7.42 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 8.0s (160 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** one high and one low hit lane; no unavoidable dual hit.
- **Animation / VFX:** ฟันเสี้ยวจันทร์คนละระดับสูง/ต่ำ.
- **Counterplay:** jump/crouch or exit arc.

### 07. Moon-Dragon Ringtail
- **Source tag:** CANON — Eighth Form.
- **Gameplay role:** Long sweeping dragon-tail crescent.
- **Hitbox:** CAPSULE CURVE: path 9.0 × width 2.0 × height 2.8. จำนวนเป้าหมายสูงสุด: 3; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 5 ticks.
- **Damage:** 1 hit × 1.90; total coefficient **1.90**; start-stat PvE raw estimate **7.84 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 8.5s (170 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** long reach; no tracking; wall stops hitbox.
- **Animation / VFX:** หมุนดาบเป็นเส้นโค้งยาวเหมือนหางมังกรจันทร์.
- **Counterplay:** dodge inside curve or use cover.

### 08. Waning Moonswaths
- **Source tag:** CANON — Ninth Form.
- **Gameplay role:** Descending crescent barrage.
- **Hitbox:** PROJECTILE FAN: range 12 × width 6.0 × height 5.0; 5 lanes. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 8 ticks และ active 12 ticks.
- **Damage:** 5 hits × 0.35; total coefficient **1.75**; start-stat PvE raw estimate **7.22 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 52/100; cooldown 9.0s (180 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** same target max3; vertical spread.
- **Animation / VFX:** ปล่อยคมจันทร์หลายเส้นตกลงเป็นพัด.
- **Counterplay:** telegraph ground lanes; move between lanes.

### 09. Drilling Slashes, Moon Through Bamboo Leaves
- **Source tag:** CANON — Tenth Form.
- **Gameplay role:** Drilling layered slashes through one lane.
- **Hitbox:** RAY/CAPSULE: length 8.0 × width 2.4 × height 2.8. จำนวนเป้าหมายสูงสุด: 2; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 6 ticks และ active 9 ticks.
- **Damage:** 3 hits × 0.65; total coefficient **1.95**; start-stat PvE raw estimate **8.04 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 48/100; cooldown 8.5s (170 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** hits only along narrow corridor; no armor bypass.
- **Animation / VFX:** หมุนดาบสร้างคมจันทร์เจาะเป็นเกลียว.
- **Counterplay:** step sideways; guard reduces each hit.

### 10. Catastrophe, Tenman Crescent Moon
- **Source tag:** CANON — Fourteenth Form.
- **Gameplay role:** Large multi-direction crescent field.
- **Hitbox:** ARC: radius 5.5 × angle 220° × height 3.5. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 9 ticks และ active 12 ticks.
- **Damage:** 3 hits × 0.75; total coefficient **2.25**; start-stat PvE raw estimate **9.28 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 60/100; cooldown 11.0s (220 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** outer zone damage 60%; target max2 hits.
- **Animation / VFX:** หมุนดาบแล้วปล่อยคมจันทร์รอบหน้าเป็นชั้น.
- **Counterplay:** large telegraph 9 ticks; leave outer arc.

### 11. Moonbow, Half Moon
- **Source tag:** CANON — Sixteenth Form / ULTIMATE.
- **Gameplay role:** Six heavy curved slashes crash into forward area.
- **Hitbox:** PROJECTILE FAN: range 10 × total width 7.0 × height 4.5; 4 damage lanes from six visuals. จำนวนเป้าหมายสูงสุด: 5; target เดิมต้อง obey `maxHitsPerTargetPerCast` ตาม hit pattern; hitbox เปิดหลัง startup 12 ticks และ active 15 ticks.
- **Damage:** 4 hits × (0.65 + 0.65 + 0.65 + 1.45); total coefficient **3.40**; start-stat PvE raw estimate **14.03 HP** ก่อน cap/resistance. ทุก hit ผ่าน `DamagePipeline.breathing`; PvP ×0.85 และ per-hit cap ตาม shared rules.
- **Resource / Cooldown:** Stamina 76/100; cooldown 16.0s (320 ticks); global action rules ยังคง 2 ticks / input buffer 6 ticks.
- **Status / behavior:** ultimate cap; visual six crescents but max4 damage windows.
- **Animation / VFX:** ปล่อยคมจันทร์หกเส้น แต่รวม damage windows 4 ช่วง; impact crater cosmetic only.
- **Counterplay:** telegraph 12 ticks; cover/dodge gaps; human faction access needs approval.

## 4. Cross-style weapon & production constraints

- Thunder, Wind, Mist, Serpent, Flower, Sun, Moon ใช้ Standard Katana เป็น base. Insect ใช้ Stinger Katana. Beast ใช้ Dual Serrated Swords. Sound ใช้ Dual Cleavers + Chain. Stone ใช้ Dual Cleavers + Chain เป็น proxy เท่านั้น.
- Love Breathing ต้องการ flexible whip katana ในต้นฉบับ แต่ approved weapon scope ปัจจุบันมีเพียง 4 โมเดล. ห้าม AI สร้าง weapon archetype ที่ห้าเอง; ใช้ Standard Katana proxy + ribbon trail และบันทึกข้อจำกัดไว้ หรือขอ owner approval สำหรับ flexible weapon ในอนาคต.
- Moon Breathing ถูกแสดงร่วมกับ Kokushibo’s Blood Demon Art. การเปิดให้ Human/Demon ใช้ใน KIMETSU เป็น **unresolved owner decision**; อย่ากำหนด faction eligibility เอง.
- Stone canonical weapon คือ heavy axe/flail + chain; current Dual Cleavers + Chain เป็นเพียง gameplay proxy. อย่าอ้างว่าโมเดลนี้ faithful ต่อของ Gyomei.
- Sun skill slot 11 เป็น Thirteenth Form sequence; ในต้นฉบับคือการเชื่อมต่อท่าต่าง ๆ เป็นวงจร ไม่ใช่ท่าโจมตีเดี่ยว. Implement เป็น chained sequence ที่ stamina สูงและ interrupt ได้.

## 5. Testing acceptance criteria

1. ทดสอบทุก hitbox ที่ขอบระยะ, ความกว้าง, ความสูง และมุม; เทียบภาพ VFX กับ hitbox จริง.
2. ทดสอบ target เดิมและหลาย target เพื่อยืนยัน `maxHitsPerTargetPerCast` และ `maxTargets`.
3. ทดสอบ Damage ที่ STR/TEC 10, 100 และ 150; Level gap −15, 0, +15; PvP และ PvE.
4. ทดสอบ guard, perfect guard, dodge, stagger interruption, wall collision, vertical difference และ knockback.
5. DoT / zones / repeated hits ต้องถูกนับใน per-cast damage budget ที่อนุมัติ; ห้าม infinite hit loop.
6. VFX ต้องไม่สร้าง gameplay hit เอง; server hitbox เป็น authoritative.
7. ทดสอบกับ Dedicated Server; client-only renderer ห้ามถูก load ฝั่ง server.
8. ทำ prototype ทีละสาย; เริ่ม Thunder และ Wind (หรือสายที่เจ้าของเลือก) แล้วเทียบกับ Water/Flame ก่อนผลิตที่เหลือ.

## 6. Sources / Further reference

- [SEGA Official — Hinokami Chronicles 2 game modes](https://asia.sega.com/kimetsu_hinokami2/en/mode/)
- [Hinokami Chronicles 2 moveset gallery (secondary reference)](https://kimetsu-no-yaiba.fandom.com/wiki/Demon_Slayer:_Kimetsu_no_Yaiba_-_The_Hinokami_Chronicles_2/Moveset_Gallery)
- [Breathing style overview](https://kimetsu-no-yaiba.fandom.com/wiki/Breathing_Style)
- [Thunder forms and variants](https://daddyjim.com/demon-slayer/ability/Thunder-Breathing)
- [Wind forms](https://daddyjim.com/demon-slayer/ability/Wind-Breathing)
- [Stone forms and weapon profile](https://daddyjim.com/demon-slayer/ability/Stone-Breathing)
- [Mist Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Mist_Breathing)
- [Serpent Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Serpent_Breathing)
- [Insect Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Insect_Breathing)
- [Flower Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Flower_Breathing)
- [Love Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Love_Breathing)
- [Sound Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Sound_Breathing)
- [Beast Breathing](https://kimetsu-no-yaiba.fandom.com/wiki/Beast_Breathing)
- [Sun/Hinokami Kagura form list](https://jpn.fan/w/demon-slayer/breathing/)
- [Moon Breathing forms and special BDA interaction](https://kimetsu-no-yaiba.fandom.com/wiki/Moon_Breathing)

---
**Owner decisions required before implementation:** (1) whether Moon Breathing is Human-only, Demon-only, or special restricted; (2) whether to approve future flexible Love blade and dedicated Stone axe/flail; (3) approve proposed Stamina=100 and new shared aggregate damage budget; (4) approve Mastery thresholds. Do not guess these decisions.