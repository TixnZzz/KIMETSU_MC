# สเปกสกิล: ปราณวารี (น้ำ), ปราณเพลิง (เพลิง), วิชาอสูรด้าย (ใยอสูร)

สร้างจากโค้ดจริงใน `D:\Project\KIMETSU` (mod kimetsu-eternal-night). ทุกตัวเลขมาจากโค้ดหรือไฟล์ JSON ที่ระบุ. ค่า "ดาเมจ" ในเอกสารนี้คำนวณจากสูตรที่โค้ดใช้ ที่ค่า STR/TEC เริ่มต้น (10/10) และผู้เล่นเลเวลเท่ากัน. **ยังไม่ได้วัดในเกม**.

หน่วยดาเมจ = HP ของ Minecraft (2 HP = 1 หัวใจ). ระยะ = บล็อก. เวลา: 20 ticks = 1 วินาที.

---

## บันทึกการปรับน้ำ (ปรับแล้วในโค้ด ยังไม่ build)

| ท่า | ก่อน (รวม/hit) | หลัง |
|---|---|---|
| 2 Water Wheel | 11 + 6 = 17 | 9 + 5 = 14 |
| 3 Flowing Dance | 6 × 3 = 18 | 5 × 3 = 15 |
| 4 Striking Tide | 6, 8.5, 11 = 25.5 | 5, 7, 9 = 21 |
| 5 Blessed Rain | 18 | 12 |
| 6 Whirlpool | 18 | 12 |
| 7 Drop Ripple Thrust | 13 | 11 |
| 8 Waterfall Basin | 16 | 12 |
| 9 Splashing Water Flow | 9 | 7 |
| 10 Constant Flux | ≈69 | ≈34 |

ทุกท่าน้ำ 2-10 ผ่าน `DamagePipeline.breathing` แล้ว ทั้ง PvP 0.85 และ cap ต่อ hit. เลขพวกนี้เป็นค่า START (power 16.5). ค่า min/max ของเพลิงและใยไม่ได้เปลี่ยน.

## 0. สรุปที่ต้องรู้ก่อนบาลานซ์

1. **น้ำท่า 2-10 ดาเมจเป็นตัวเลขตายตัว** (`WaterForms.java`) ไม่ผ่านสูตร `StatBalance` เลย. ไม่ขึ้นกับ STR/TEC, ไม่มีคูณ PvP 0.85, ไม่มี level adjust, ไม่มี cap 30%. มีแค่ท่า 1 และ 11 ที่ใช้สูตร.
2. **เพลิงและใยอสูรใช้ pipeline** แต่ cap ต่อ hit ต่างกัน:
   - เพลิง: cap ใช้เฉพาะ**ผู้เล่น** (`pveCap=false` ใน `FlameForms.hit`). Mob ไม่ถูก cap.
   - ใยอสูร: cap ใช้**ทุก target** รวม mob (`bloodArt` ไม่มี flag นี้).
3. **ผลของ cap**: ผู้เล่นเลือด 20 HP (เต็ม) โดนดาเมจสูงสุด 6 HP ต่อ hit จากท่าปกติ และ 7.6 HP จากท่า ultimate. ท่าเพลิงแรงๆ บนผู้เล่นจึงโดนตัดหนักมาก. ท่าน้ำ flat ไม่โดนตัด.
4. **Constant Flux (น้ำ 10)** ไม่มี limit ต่อ target: ตอนนี้รวมสูงสุดประมาณ **34 HP** หลังปรับตัวเลข. Whirlpool (น้ำ 6) รวมได้ 12 HP.
5. **ไม่พบตัวคูณ "x2.2 ของเพลิง"** ในโค้ดนี้. ที่เจอคือ `counter.coefficient` 2.2 ของ Searing Parry (ท่า 311) และ 3.3 ตอน perfect. ถ้ากฎ x2.2 อยู่ใน design doc อื่น ที่นี่ไม่มี.
6. **ยังไม่มีในระบบ**: stamina cost (ค่า `cost` ทั้งหมด = 0 หรือไม่มี), mastery unlock, armor (ตั้งเป็น 0 ใน `DamageMath`), ตัวคูณ guard ของเพลิง.

---

## 1. ระบบพื้นฐาน (ใช้ทั้ง 3 สาย)

### 1.1 Power (`progression/StatBalance.java`)

- ค่าเริ่ม: STAT 10, Level 1. Soft cap 100 (ค่าเกินคูณ 0.35), hard cap 150.
- `eff(x)` = x ถ้า x ≤ 100, ไม่งั้น `100 + (min(x,150) - 100) × 0.35`.

| ท่า | สูตร Power | ใช้กับ |
|---|---|---|
| Breathing | `10 + eff(STR)×0.20 + eff(TEC)×0.45` | น้ำ 1, 11; เพลิงทุกท่า |
| Blood Demon Art | `10 + eff(STR)×0.10 + eff(TEC)×0.55` | ใยอสูรทุกท่า (รวมกรงสังหาร) |

### 1.2 ลำดับคำนวณดาเมจ (`DamageMath` + `DamagePipeline`)

```
raw      = Power × coefficient
MC       = raw × 0.25                          (MC_DAMAGE_SCALE)
ถ้า target เป็นผู้เล่น: MC × 0.85                (PvP)
MC × levelAdj                                  levelAdj = clamp(1 + (lvlAtk - lvlTgt) × 0.01, 0.85, 1.15)
MC = min(MC, maxHP × cap)                      cap = 0.30 (ท่าปกติ) / 0.38 (ultimate)
```

- Armor reduction = 0 (ยังไม่ทำ).
- `coefficient` คือค่าต่อ hit ใน JSON หรือใน Java (ดูตารางด้านล่าง).

### 1.3 ค่าอ้างอิง Power → ดาเมจ ต่อ 1.0 coefficient

| สถานะ (STR/TEC) | Power (Breathing / Blood) | MC ต่อ 1.0 coef |
|---|---|---|
| 10 / 10 (เริ่มต้น) | 16.5 / 16.5 | 4.13 |
| 100 / 100 | 75 / 75 | 18.75 |
| 150 / 150 (eff 117.5) | 86.4 / 86.4 | 21.6 |

ตัวอย่าง: เพลิง Unknowing Fire (coef 3.19) ที่เริ่มต้น = 16.5 × 3.19 × 0.25 = **13.2 HP** กับ mob. กับผู้เล่น = 13.2 × 0.85 = 11.2 แล้วโดน cap 6 HP.

### 1.4 Action rules (`ability/common/action_rules.json`)

- Global cooldown ระหว่างท่า: **2 ticks**. Buffer กดล่วงหน้า: 6 ticks.
- Lock ต่อท่า (ticks ที่กดท่าอื่นไม่ได้หลังใช้ท่านี้): ระบุในตารางแต่ละสาย.
- Melee charge: min 0.45, ต่อ interval 3 ticks. Input สูงสุด 8 ครั้ง/วินาที.
- **Stagger**: ล็อก 6 ticks และ**ตัดท่า**. ขั้นต่อไปของท่าหลายขั้น (`later()`) จะถูกตัดถ้าผู้ร่ายโดน stagger.

### 1.5 Guard และ Flame counter (ผลต่อการโดนตี)

- Guard ทำงานทุก hit บนผู้เล่น (`docs/combat/DAMAGE_PIPELINE.md` step 7b):
  - Block ดาบ: ลด 70%. Block มือเปล่า: ลด 40%.
  - Perfect guard (ดาบ 6 ticks, มือ 4 ticks หลังยกการ์ด): ยกเลิกดาเมจทั้งหมด และ stagger ผู้โจมตี 20 ticks (Slowness IV + Weakness II).
  - ผู้ที่กำลังการ์ดไม่ทำดาเมจ และเดินช้าลง 35%.
- Flame counter (ท่า 304, 311): ช่วงเวลาหนึ่งจะกันการโจมตีจากด้านหน้า 180°-220° และตอบโต้ได้ครั้งเดียวต่อหน้าต่าง.
- Eligible: ต้องมี attacker หรือ projectile และไม่ใช่ไฟ/ระเบิด/bypass invulnerability.

### 1.6 Hitbox shape (`combat/HitShape.java`, `ability/flame/FlameForms.java`)

| ชื่อ | ความหมาย | พารามิเตอร์ |
|---|---|---|
| sector / arc | ครึ่งวงกลมหน้าผู้เล่น | radius, half-angle, vertical |
| ray | เส้นตรงหน้า ความกว้าง radius + ครึ่งความกว้าง target | range, radius |
| sphere | ทรงกลมรอบจุด (จุดกลางคือผู้เล่นหรือจุดอื่น) | radius (+0.5 ผ่อนผัน) |
| capsule (เพลิง) | ระยะ a→b ระยะห่างจากจุดกลาง target ≤ radius + ครึ่งความกว้าง | a, b, radius |
| cylinder (กรงใยอสูร) | วงกลมแนวนอน + ความสูง | radius, height |

ระยะ "ผู้เล่นเข้าถึง" ของใยอสูรเส้นตรง (claw) = `entityInteractionRange` + 1.5 ≈ 4.5 บล็อก.

---

## 2. ปราณวารี (Water Breathing, 11 ท่า)

ตารางดาเมจ: "START" = ค่าที่ 16.5 power, PvE, เลเวลเท่ากัน. "สูตร" = `Pipeline` (ใช้ `DamagePipeline`) หรือ `Flat` (ค่าตายตัว).

| # | ชื่อ | ดาเมจต่อ hit (START) | สูตร | Hitbox (หลังคูณ SIZE) | CD (ticks / วินาที) และ lock | ค่าอื่น/สถานะ | ข้อจำกัด PvP |
|---|---|---|---|---|---|---|---|
| 1 | Surface Slash | แฉก 8.0 (coef 1.94) + คลื่น 6.0 × 7 (coef 1.455, โดนครั้งเดียว/target) | Pipeline | แฉก: arc รัศมี 3.69, 170°, สูง ±2. คลื่น: sphere รัศมี 1.72 ตามจุด 2.68→9.38 บล็อก | 15 / 0.75 s, lock 8 | lunge 0.3 หน้า; kb 0.5 | PvP ×0.85, cap 6 HP |
| 2 | Water Wheel | ตกลงมา 9 + ล้อกลิ้ง 5 (โดนครั้งเดียว) | Flat | sector รัศมี 4.14, 50°, สูง 2.76; ล้อ sphere 1.93 × 5 ครั้ง | 45 / 2.25 s, lock 10 | lunge 0.6 + up 0.5 | ไม่มีตัวคูณ/cap |
| 3 | Flowing Dance | 5 × 3 (ทุกขั้นโดนซ้ำได้) | Flat | ray ยาว 5.6 / 7.7 / 9.8, รัศมี 1.4 | 60 / 3 s, lock 10 | lunge 0.6 ×3 | ไม่มีตัวคูณ/cap |
| 4 | Striking Tide | 5, 7, 9 (รวม 21) | Flat | sector รัศมี 3.4 / 4.1 / 4.8, 55°, สูง ±2.6 / 3.3 / 3.9 | 50 / 2.5 s, lock 10 | lunge 0.35 | ไม่มีตัวคูณ/cap |
| 5 | Blessed Rain | 12 (เป้าเดียวที่ใกล้สุด) | Flat | ray ยาว 6.48, รัศมี 1.5 หาเป้า | 80 / 4 s, lock 11 | Slowness II 2 วิ | cap 6 บนผู้เล่น |
| 6 | Whirlpool | 2 × 3 + 6 (ขั้นสุดท้าย) = 12 | Flat | sphere รัศมี 5.2, ดูดเข้า 6 ขั้น (ทุก 4 ticks) | 100 / 5 s, lock 14 | ดูด 0.32 ต่อขั้น | ไม่มีตัวคูณ/cap |
| 7 | Drop Ripple Thrust | 11 | Flat | ray ยาว 8.04, รัศมี 0.87 | 55 / 2.75 s, lock 8 | lunge 0.8 | ไม่มีตัวคูณ/cap |
| 8 | Waterfall Basin | 12 | Flat | กระโดด แล้ว sphere รัศมี 3.85 ที่จุด 2.1 หน้า | 90 / 4.5 s, lock 11 | Slowness II 3 วิ, ตกลงกระแทก | ไม่มีตัวคูณ/cap |
| 9 | Splashing Water Flow | 7 (ครั้งเดียว/target) | Flat | sphere รัศมี 2.3 × 6 ขั้น (ทุก 3 ticks) | 70 / 3.5 s, lock 11 | Resistance III 1.5 วิ (ตัวเอง), lunge 0.55 | ไม่มีตัวคูณ/cap |
| 10 | Constant Flux | ขั้น 2 → 6 (6 ขั้น, รวม 24) + ray 6 + sphere 4 = **สูงสุด 34** | Flat | sphere 2.9 → 4.1 × 6 ขั้น; ray 7.48 รัศมี 1.36; sphere ท้าย 2.38 | 120 / 6 s, lock 18 | lunge 0.25 ต่อขั้น | ไม่มีตัวคูณ/cap |
| 11 | Dead Calm | 4.5 (แตะ) → 10.7 (ชาร์จเต็ม) | Pipeline | วงแหวน sphere รัศมี 2.6 → 6.4 รอบตัว | 120 / 6 s, lock 6 | ชาร์จ 4-40 ticks; ตัวเองช้า 70%; เสียชาร์จ 12 ticks เมื่อโดนตี; ดีดโปรเจกไทล์; ปล่อยแล้ว Slowness II 1.5 วิ; kb 0.45→1.05 + up 0.35 | PvP ×0.85, cap 6 HP |

หมายเหตุน้ำ:
- ท่า 2-10 ไม่มี `limit` ต่อ target เว้นแต่ที่เขียนไว้ (ท่า 1, 9, 2 ใช้ `struck` set).
- Dead Calm เป็นท่าชาร์จ: ชาร์จ 4-40 ticks, ค้างได้สูงสุด 80 ticks (`charge.hold_limit_ticks`) แล้วปล่อยเองถ้าค้างนานเกิน.

---

## 3. ปราณเพลิง (Flame Breathing, 11 ท่า, id 301-311)

ทุกท่าใช้ `FlameForms.hit()`: pipeline breathing, `pveCap=false`, **ติดไฟ 4 วินาที** (ultimate 7 วินาที), knockback. โซนไฟ (`FlameZone`) ทำ hit ทุก 10 ticks ที่ค่า coef ของโซน.

| id | ชื่อ | ดาเมจต่อ hit (START) | Hitbox | CD (ticks / วินาที) และ lock | ค่าอื่น/สถานะ | ข้อจำกัด PvP |
|---|---|---|---|---|---|---|
| 301 | Unknowing Fire | 13.2 (coef 3.19), ≤5 เป้า | capsule รัศมี 2.52 จากจุดเริ่มถึง +3.5 บล็อก | 30 / 1.5 s, lock 8 | dash 1.35; โซนไฟ 1.8 บล็อก coef 0.35 ทุก 10t × 50t | PvP cap 6 HP |
| 302 | Rising Scorching Sun | 14.1 (coef 3.41) + ระเบิด 5.8 (coef 1.4, หลัง 3t) | sector รัศมี 5.6, 55°, สูง 3.5; ระเบิด sphere รัศมี 3.0 | 40 / 2 s, lock 8 | lunge 0.35; ยก 0.45 | cap 6 HP |
| 303 | Blazing Universe | 15.0 (coef 3.63) | sector รัศมี 5.88, 40°, สูง 3; กระแทกพื้น sphere 3.08 ที่ระยะ 3.92 | 50 / 2.5 s, lock 10 | leap 0.3 + up 0.45; โซน 3.2 coef 0.4 × 70t | cap 6 HP |
| 304 | Blooming Flame Undulation | (ตอบโต้) 13.6 (coef 3.3) ใส่ผู้โจมตีในระยะ 7 บล็อก | หน้าต่างกัน 14 ticks, 220° | 70 / 3.5 s, lock 10 | ตอบโต้ได้ครั้งเดียวต่อหน้าต่าง; คลื่น 3 ลูก (VFX) | cap 6 HP (ผู้เล่น) |
| 305 | Flame Tiger | 5.0 + 5.9 + 10.4 (รวม 21.3) + ระเบิด 7.4 | capsule รัศมี 2.52 ตามเส้นเสือ ≤6 เป้า | 90 / 4.5 s, lock 12 | windup 4t, บิน 8t, lunge 0.6; โซน 2.6 coef 0.4 × 60t | cap 6 HP |
| 306 | Cinder Crescent | 13.6 (coef 3.3) | sphere รัศมี 2.38 (2.8 × 0.85) × 6 ขั้น 2.1 → 9.1 บล็อก, ≤6 เป้า โดนครั้งเดียว | 60 / 3 s, lock 8 | โซน 2.6 coef 0.35 × 60t | cap 6 HP |
| 307 | Scorching Cross | 8.6 × 2 (ตัดสองครั้ง, โดนซ้ำได้) + ระเบิด 6.6 (coef 1.6) | sector รัศมี 5.6, 45°, สูง 3 | 70 / 3.5 s, lock 10 | lunge 0.25; ระเบิดที่จุดกากบาท | cap 6 HP |
| 308 | Blazing Cyclone | 5.9 + 6.4 + 7.3 (3 รอบ, sphere 4.9) + ระเบิด 8.3 (coef 2.0) | sphere รัศมี 4.9, ≤7 เป้า | 100 / 5 s, lock 14 | drift 0.2 ต่อรอบ; โซน 4.5 coef 0.4 × 100t | cap 6 HP |
| 309 | Rengoku (ULT, ชาร์จ) | 23.6 (coef 5.72) → 34.5 (coef 8.36); ระเบิด 12.4 → 20.6 | capsule รัศมี 3.08 + 0.84×power, ยาว 4.2, ≤8 เป้า | 300 / 15 s, lock 14 | ชาร์จ 6-30t, ค้างได้ 60t, ตัวเองช้า 70%, เสีย 8t เมื่อโดนตี; dash 2.0 + 1.2; Resistance II 0.5 วิ; โซน 3.0→4.5 coef 0.5 × 100t | **cap 38% = 7.6 HP** (ผู้เล่น); mob ไม่โดน cap |
| 310 | Blazing Step | 3.2 (coef 0.77) ครั้งเดียวตอนแตะ 3t | capsule รัศมี 1.68 ระยะ dash, ≤5 เป้า | 40 / 2 s, lock 6 | dash 1.1 + up 0.05; โซน 1.4 coef 0.25 × 40t | cap 6 HP |
| 311 | Searing Parry | ตอบโต้ 9.1 (coef 2.2) / perfect 13.6 (coef 3.3) | หน้าต่าง 12t (perfect 4t), arc 180°, ระยะตอบ 7 บล็อก | 80 / 4 s, lock 8 | กันการโจมตีที่มี attacker (ไม่ใช่ไฟ/ระเบิด); ตอบได้ครั้งเดียวต่อหน้าต่าง | ผู้เล่น cap 6 HP |

หมายเหตุเพลิง:
- Rengoku ระเบิดก็ใช้ ultimate cap ด้วย (`explode(..., true)`).
- โซนไฟ (`FlameZone`) จำกัดสูงสุด 4 โซนต่อผู้ร่าย. โซนใช้ `FlameForms.hit` เหมือนกัน.
- ตัวคูณ coefficient ของโซนต่อ pulse เช่น coef 0.4 = 1.65 HP ต่อ pulse (ทุก 0.5 วินาที) ถ้าอยู่ในโซนครบ 60 ticks = 6 pulse ≈ 9.9 HP ที่ mob.

---

## 4. วิชาอสูรด้าย (Blood Demon Art: Thread, id 100-111)

ทุกท่าใช้ `ThreadArts.hit()`: pipeline **bloodArt**, cap ทุก target (30%, ultimate 38%), คูณ `BloodThread` ×1.25 เมื่อเปิด. ท่า 100 (ชก) เป็นการตีมือเปล่า เป็น combo 4 ขั้น ไม่ใช่สกิลเต็มรูปแบบ.

| id | ชื่อ | ดาเมจต่อ hit (START) | Hitbox | CD (ticks / วินาที) และ lock | ค่าอื่น/สถานะ | ข้อจำกัด PvP |
|---|---|---|---|---|---|---|
| 100 | Thread Claw (combo ชก) | 3.1, 3.1, 3.5, 5.4 (coef 0.75/0.75/0.85/1.3) | ray ระยะ ≈4.5 บล็อก, เป้าแรกที่โดน | 0 (min interval 9t, window combo 24t, 4 ขั้น) | kb 0.15 (ขั้น 4: 0.55) | cap 6 HP บน 20 HP |
| 101 | Thread Cut | 4.95 ต่อเส้น (รวมต่อ target สูงสุด 4.95 เพราะ struck set) | 7 เส้น กระจาย 35°, ยาว 11, รัศมี 0.6 | 20 / 1 s, lock 8 | kb 0.25 | cap 6 HP |
| 102 | Spider Web | 1.65 (ลูกใยโดนเป้าเดียว) | ลูกใย 1.2 บล็อก/ticks ระยะ 16 | 80 / 4 s, lock 10 | โซนใย 3.5 รัศมี ตก 4 บล็อก 60t, Slowness III 20t (โซนไม่ทำดาเมจ จากโค้ดที่อ่าน) | cap 6 HP |
| 103 | Cutting Thread Wheel | 2.9 ต่อครั้ง, ทุก 4t, สูงสุด 3 ครั้งต่อ target (รวม 8.7) | ล้อรัศมี 0.6 → 2.6 บิน 16 บล็อก, หยุดที่กำแพง | 90 / 4.5 s, lock 12 | kb 0.15; 12 ซี่ 24 ขอบ | cap 6 HP |
| 104 | Thread Cage (ท่า 4) | 9.1 (coef 2.2) ครั้งเดียว; เป้า 20 HP โดน cap เหลือ 6 | ทรงกระบอกรัศมี 4.5, สูง 5 จากจุดเล็ง, หลังเตือน 8t | 140 / 7 s, lock 14 | ยก 0.35; สั่น 1.8 | cap 6 HP |
| 105 | Thread Pull | 2.5 (coef 0.6) + ดึงเป้า 1.4 (ตัวเองดึงเข้า 1.6) | เส้นรัศมี 1.0 ระยะ 14, หยุดห่าง 2 บล็อก | 100 / 5 s, lock 8 | ดึงเป้า/ดึงตัวเอง | cap 6 HP |
| 106 | Web Wall | 1.24 (coef 0.3) ครั้งเดียวต่อ target | กำแพง 7 × 4 × 0.6 ห่าง 2.5 บล็อก, อยู่ 80t | 160 / 8 s, lock 8 | Slowness IV 30t; ทุก 2t | cap 6 HP |
| 107 | Thread Snare | 3.3 (coef 0.8) ต่อการกระตุ้น | เส้นยาว 8 เริ่ม 1 บล็อก, กระตุ้นรัศมี 1.0, สูงสุด 2 กับดัก | 120 / 6 s, lock 8 | อยู่ 200t; Slowness VII 20t | cap 6 HP |
| 108 | Blood Thread (ท่าเสริม) | 0 (ไม่ทำดาเมจ) | ตัวเอง | 600 / 30 s, lock 10 | **เสีย 10% max HP** (ไม่ต่ำกว่า 1 HP); buff 200t ×1.25 ดาเมจใยทุกท่า | — |
| 109 | Thread Whip | 2.9 × 2 + 3.75 (ขั้นสุดท้าย coef 0.91 ×2 kb) | arc รัศมี 6.5, 180°, 3 รอบ ทุก 4t | 70 / 3.5 s, lock 14 | kb 0.35 (ขั้นสุดท้าย ×2) | cap 6 HP |
| 110 | Falling Sky Threads | 3.5 ต่อหยดน้ำ, สูงสุด 2 ครั้งต่อ target, 9 หยด | sphere รัศมี 1.8 รอบจุดตก; ระยะเล็ง 14 ตกจากสูง 10 | 110 / 5.5 s, lock 14 | หยดละ 1t; kb up 0.2 | cap 6 HP |
| 111 | Cage of Death (ULT, ชาร์จ) | 7.4 (coef 1.8) → 14.9 (coef 3.6) ตามการชาร์จ | กรงรัศมี 8 → 3.5 (ชาร์จยิ่งแคบ), สูง 7, 1 รอบ | 300 / 15 s, lock 18 | ชาร์จ 4-40t, ค้างได้ 80t, ตัวเองช้า 75%, เสีย 12t เมื่อโดนตี; กรงช้า Slowness III; ระหว่างกรงอยู่กระแทก 1.03 (coef 0.25) ทุก 10t (ดู `AyameKago.java` 61-90) | **cap 38% = 7.6 HP** ทุก target |

หมายเหตุใยอสูร:
- Blood Thread ×1.25 คูณ coef ของทุกท่าใยที่ร่ายใน 200 ticks. ท่า 108 ไม่ทำดาเมจเอง.
- ผู้เล่นที่เป็นปีศาจ (demon) เท่านั้นที่ใช้ได้. ต้องมือเปล่า (`requires_empty_hand`).

---

## 5. ตัวเลขอ้างอิง min / กลาง / max (ต่อประเภท)

ใช้ค่า START (power 16.5) เพื่อเทียบได้. ค่าเฉลี่ยกลางเป็นค่ามัธยฐานของรายการในสาย.

| ประเภท | ดาเมจต่อ hit (HP) min / กลาง / max | CD วินาที min / กลาง / max | ระยะหลัก (บล็อก) | หมายเหตุ |
|---|---|---|---|---|
| น้ำ flat (2-10) | 2 / 7 / 12 | 2.25 / 3.5 / 6 | 3.7 - 9.4 | cap และ PvP เหมือนสายอื่น |
| น้ำ pipeline (1, 11) | 4.5 / 8 / 10.7 | 0.75 (ท่า 1) / 6 (ท่า 11) | 3.7 - 9.4 | ใช้ cap และ PvP |
| เพลิง ปกติ (301-308, 310-311) | 3.2 / 8.6 / 15 | 1.5 / 3.25 / 5 | 2.4 - 8 | cap 6 บนผู้เล่น |
| เพลิง ตอบโต้ (304, 311) | 9.1 / 11.3 / 13.6 | 3.5 / 4 (311) | 7 | ตอบโต้หนึ่งครั้งต่อหน้าต่าง |
| เพลิง ult (309 Rengoku) | 23.6 / 29 / 34.5 | 15 | 4.2 + โซน | cap 7.6 บนผู้เล่น |
| ใยอสูร ปกติ (101-107, 109-110) | 1.65 / 3.5 / 9.1 (cage) | 1 / 5 / 8 | 2 - 16 | cap 6 ทุกเป้า |
| ใยอสูร ชก (100) | 3.1 / 4.1 / 5.4 | 0 | 4.5 | combo |
| ใยอสูร ult (111 Cage of Death) | 7.4 / 11 / 14.9 | 15 | 3.5 - 8 | cap 7.6 ทุกเป้า |
| ใยอสูร ท่าเสริม (108) | 0 | 30 | — | เสีย 10% HP |

CD median: น้ำ 3.5 วิ, เพลิง 3.5 วิ (ไม่รวม 309), ใยอสูร 5.5 วิ (รวม 108 และ 111, ไม่รวม claw 100).

---

## 6. ข้อสังเกตเพื่อบาลานซ์ (จากโค้ด ไม่ได้วัดในเกม)

1. **น้ำ flat ไม่มี cap และไม่มี PvP ลด** ตอนนี้ท่าน้ำ 2-10 ใช้ pipeline แล้ว ทั้ง PvP 0.85 และ cap ต่อ hit ตามสายอื่น
2. **Constant Flux ไม่มี limit ต่อเป้า** แต่ปรับตัวเลขให้รวมสูงสุด 34 (ต่ำกว่า Rengoku 34.5 ที่ชาร์จเต็ม).
3. **เพลิง cap เฉพาะผู้เล่น** ทำให้ Rengoku บน mob ได้ถึง 34.5 แต่บนผู้เล่นโดนตัดเหลือ 7.6. ใช้ตัวเลขประกอบ.
4. **ใยอสูร Cage (104) ตัดเหลือ 6 บนผู้เล่นและ mob ที่มี HP 20** ทำให้ค่า coef 2.2 เสียความหมาย. ควรตรวจว่าตั้งใจหรือไม่.
5. **Guard ลดดาเมจ 70% (ดาบ block) และ perfect ยกเลิกทั้งหมด** ทำให้ท่าเพลิงที่ hit ใกล้ (302, 303) ถูกกันได้ง่ายตอน PvP.
6. **ระยะ hitbox ของน้ำถูกคูณ SIZE_*** ถ้าปรับขนาดต้องปรับทั้งภาพและ hitbox พร้อมกัน.

---

## 7. ไฟล์อ้างอิง

- `src/main/java/com/kimetsu/eternalnight/progression/StatBalance.java`
- `src/main/java/com/kimetsu/eternalnight/combat/DamageMath.java`, `DamagePipeline.java`, `HitShape.java`, `BreathDamage.java`
- `src/main/java/com/kimetsu/eternalnight/ability/water/WaterForms.java`, `SurfaceSlash.java`, `DeadCalm.java`
- `src/main/java/com/kimetsu/eternalnight/ability/flame/FlameForms.java`, `FlameZone.java`, `FlameCounter.java`, `FlameData.java`
- `src/main/java/com/kimetsu/eternalnight/ability/thread/ThreadArts.java` และไฟล์ท่าใยอสูรทั้ง 11 ไฟล์
- `src/main/resources/kimetsu-eternal-night/ability/common/action_rules.json`
- `src/main/resources/kimetsu-eternal-night/ability/{water,flame,thread}/*.json`
- `docs/combat/DAMAGE_PIPELINE.md`
