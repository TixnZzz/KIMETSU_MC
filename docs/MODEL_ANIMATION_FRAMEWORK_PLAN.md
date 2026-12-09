# KIMETSU Model & Animation Framework — แผน

สถานะ: **แผน (ยังไม่ implement)** · วันที่: 2026-12-01 · เป้าหมาย: NPC และอาวุธทุกชิ้นใช้มาตรฐานเดียว
ข้อความในเกม (ชื่อ, tooltip, lang) เป็น **English only** เอกสารนี้เป็นไทยผสมศัพท์เทคนิคอังกฤษ
ค่าที่ระบุว่า **[default]** คือค่าที่ฉันเลือกเองระหว่างรอคำตอบ เปลี่ยนได้ที่หัวข้อ 11

---

## 0. สรุป (อัปเดต 2026-12-01 หลัง Tin ตอบคำถาม)

1. ใช้ **vanilla Minecraft px grid**: 1 px = 1/16 block, humanoid สูง 32 px แล้ว render scale 0.9375 → **1.8 block** (เท่า player)
2. Humanoid ทุกตัว (human + demon ขนาดคน) ใช้ **rig เดียวกับ player model** (UV 64×64, แขนกว้าง 4 px) → ใช้สกิน/เกราะ/ท่าร่วมกันได้
3. ปีศาจใช้ **size class** (S/M/L/XL) คูณจาก base ไม่สร้าง proportion ใหม่ทุกตัว
4. กระดูก (bone) ใช้ชื่อ vanilla + เพิ่ม anchor สำหรับอาวุธ (`hold_r`, `hold_l`, `sheath_l`, `back`)
5. Texture: 1 texel = 1 px, nearest filter, palette จำกัด, ขอบมืดสีเดียวกับ VFX guide (indigo/navy)
6. Animation เป็นหน่วย **วินาที** author ที่ 20 fps (1 tick = 0.05 s) ชื่อแบบ `category.name`
7. NPC/ปีศาจ: **loader ของเราเอง** อ่าน Blockbench `.bbmodel` ตรง ๆ → vanilla `LayerDefinition` + `AnimationDefinition` (ไม่ใช้ GeckoLib, Tin เลือก 2026-12-01 หลัง P0 พบว่า GeckoLib สำหรับ 1.21.10 มีแค่ alpha) · prop (dummy): vanilla `EntityModel` ต่อ
8. ผู้เล่น: ทำ **Kimetsu Pose Layer** ของเราเอง ใช้ loader ตัวเดียวกับ NPC แล้วใช้กับ part ของ `PlayerModel` ดู 6.7
   - ผล P0 (spike ผ่านแล้ว) ดู 10.1
9. อาวุธ: ข้อมูลต่ออาวุธอยู่ใน **WeaponProfile** (grip, sheath, hand mode) ไม่ฝังในโค้ด renderer
10. มือซ้าย/ขวา: อ้าง **logical hand (MAIN/OFF)** แล้ว map เป็นแขนผ่าน main arm เสมอ author ฝั่งขวา ฝั่งซ้าย mirror อัตโนมัติ
11. ดาบคู่: **ไอเท็มเดียวแสดงสองเล่ม** (WeaponProfile `dual_single_item`) ดู 8.3
12. **ระบบแขนขาด (Limb Severing)**: **คน = ขาดได้แค่แขน (ไม่มีคอขาด)** แขนไม่งอกจนกว่าตาย/เกิดใหม่; **อสูร = ขาดได้แขนและคอ** แขนงอกตามแรงค์ คอขาด = ตาย และอสูรตายทุกครั้งคอขาด 100%; ขา/ลำตัวตัดไม่ได้ ดู 8A และ Phase P6
13. **Sever Event (QTE ตอนคริ)**: เมื่อตีติดคริ เข้า "อีเวนต์ฉากอนิเมชันสวย ๆ" ให้ทั้งสองฝั่งกดปุ่มแข่งกัน ผลแพ้ชนะตัดสินว่าแขนขาดหรือไม่ ดู 8B (ผู้เล่นปิดไว้ก่อน)

---

## 1. สิ่งที่มีอยู่ตอนนี้ (สำรวจ 2026-12-01 จากไฟล์จริง)

| ส่วน | ของจริงใน repo | ผลต่อแผน |
|---|---|---|
| Stack | Minecraft 1.21.10, Fabric Loader 0.20.1, Fabric API 0.138.4, **mojmap**, Loom 1.19-SNAPSHOT, Java 21 (`gradle.properties`, `build.gradle`) | ใช้ API render-state แบบ 1.21.2+ (`LivingEntityRenderState`) ไม่มี GeckoLib ใน `build.gradle` ตอนนี้ |
| Entity เดียวที่มี | `TrainingDummy` (`LivingEntity`, hitbox 0.6×2.0) + `DummyModel` (vanilla `EntityModel`, 64×64, ขยับ `sway` ตอนโดนตี) | เป็นตัวอย่าง vanilla path ที่ทำงานแล้ว (render state + `hurtTime`) |
| ขนาด dummy | โมเดลสูง 32 px แต่ **ไม่มี scale 0.9375** → สูง 2.0 block ต่างจาก player 1.8 | เป็นข้อยกเว้น (prop) ต้องบันทึกในมาตรฐาน |
| ตัวละครบนจอ | `FactionSelectionScreen.PreviewPlayer` = `RemotePlayer` + `PlayerSkin` **WIDE** + สกิน 64×64 (Rengoku, Akaza) | ยืนยันว่าตัวละครเป็น player rig แขนกว้าง |
| จอตัวละคร | `CharacterBookScreen` (key I) มีช่อง **Main** (สะท้อนไอเท็มบน hotbar) และ **Off** (`InventoryMenu.SHIELD_SLOT`) ข้างตัวละครที่วาดด้วย `renderEntityInInventoryFollowsMouse` | ระบบมือซ้าย/ขวาต้องผูกกับสองช่องนี้ (อีก thread กำลังแก้จอนี้ ห้ามแตะ) |
| อาวุธ | `nichirin_sword` เป็น item model JSON (`models/item/nichirin_sword.json`, 40 elements, layer0 texture 16 px grid) + ต้นฉบับ `.bbmodel` (`assets/.../blockbench/`) มี `display` ครบทั้ง `thirdperson/firstperson_righthand/lefthand` (ซ้ายคือขวาที่ mirror: rotY +90→-90, X กลับด้าน) | มี pattern hand mirror อยู่แล้ว ทำเป็นมาตรฐานได้เลย |
| ดาบคู่ | `D:\Project\Model\Dual Cleavers.bbmodel` (72 elements, texture 32×32, ยังไม่อยู่ใน repo) | ใช้เป็นกรณีทดสอบ dual wield |
| ไอเท็ม | `KIMETSUItems` ลงทะเบียนด้วย `.sword(ToolMaterial.IRON, ...)`, `setId(...)` | ไม่ต้องเปลี่ยน registration พื้นฐาน |
| Animation เดิม | ไม่มี animation ไฟล์ใด ๆ; `AbilityScheduler` + `WaterForms` ทำ VFX/ดาเมจฝั่ง server, `WaterRibbonRenderer` วาดฝั่ง client | skill animation ต้องผูกกับ `UseFormPayload`/`AbilityHandler` ไม่ซ้ำ logic |
| VFX style | `docs/VFX_STYLE_GUIDE.md`: blocky, glowing, outlined (navy `#0C1640`), palette 5 สี/ธาตุ, pixel art เท่านั้น | texture ตัวละครและอาวุธต้องไม่ขัด: ขอบมืด, ไม่ gradient, ไม่ high-res |
| สกิล Blockbench | `D:\Project\blockbench-skill-review` | ใช้เป็นแนว modeling/animation ผ่าน MCP: Minecraft รองรับเฉพาะ rigid bone → แยกชิ้นตรงข้อต่อ |

**สิ่งที่ยังไม่ได้ยืนยัน (ต้องเช็กใน spike):** ดาบ element ยาวราว 35 หน่วย (-5.9..29) และ `display` ฝั่ง third person ไม่ได้ใส่ scale → ขนาดจริงในมือ/เทียบ player 1.8 block ยังไม่ได้วัดในเกม

---

## 2. สัดส่วนและหน่วย (Grid / Scale)

### 2.1 กฎหน่วย
- 1 px = 1/16 block. **ทุกขนาดในเอกสารนี้เป็น px ของ model space** ยกเว้นระบุ block
- Humanoid base ("Humanoid Standard") = โครง player: head 8×8×8, torso 8×12×4, arm 4×12×4 (wide), leg 4×12×4 → สูงรวม **32 px**
- Render scale ของ humanoid = **0.9375** (เท่า vanilla player) → สูง **1.8 block**, hitbox **0.6 × 1.8**, eye height 1.62
- cube ทุกชิ้นใช้ขอบเป็นจำนวนเต็ม px; ครึ่ง px (0.5) ใช้ได้เฉพาะรายละเอียดเล็ก (ด้าม, ปลอกดาบ) ห้ามใช้เศษอื่น ยกเว้นอาวุธที่ต้อง rotate (ดู 7.5)
- ตัวละครไม่ใช้ rotation เอียงเป็นมุมแปลกที่ cube ระดับ body; หมุนเฉพาะ bone ผ่าน pivot

### 2.2 อัตราส่วนหัว/ตัว [default: vanilla]
| ส่วน | px | หมายเหตุ |
|---|---|---|
| หัว | 8 | 1/4 ของความสูง → "4 หัว" chunky แบบ Minecraft |
| ลำตัว | 12 | |
| ขา | 12 | |
| แขน | 12 (ยาวจากไหล่) | ไหล่ที่ y=2 จากบนลำตัว |

ทางเลือก (ถามใน 11): ตัวสูงเพรียว ≈5 หัว ทำได้โดยเพิ่มขา/ลำตัวแต่ **จะเสียการใช้ร่วมกับสกิน/เกราะ vanilla** จึงไม่ใช้เป็น default

### 2.3 Size class
ใช้ `Attributes.SCALE` (หรือ scale ใน renderer) คูณจาก base ไม่สร้างโมเดลใหม่ถ้า proportion เดิมพอ

| Class | ใช้กับ | scale | ความสูง | hitbox (กว้าง×สูง) |
|---|---|---|---|---|
| S | เด็ก, ปีศาจเล็ก | 0.75 | 1.35 | 0.5 × 1.35 |
| **M** (base) | Slayer, คนทั่วไป, ปีศาจทั่วไป | 1.0 | 1.8 | 0.6 × 1.8 |
| L | ปีศาจแข็ง (Lower/Upper Moon ทั่วไป) | 1.15 | ≈2.07 | 0.7 × 2.07 |
| XL | ปีศาจตัวใหญ่/บอส (ต้องมีโมเดลเฉพาะเมื่อ silhouette ต่าง) | 1.6–2.5 หรือโมเดลเฉพาะ | 2.9–4.5 | กำหนดต่อ entity |
| Prop | dummy, หุ่น | 1.0 (ไม่คูณ 0.9375) | 2.0 | ตามกรณี |

ขนาด human vs demon: **ความต่างหลักมาจาก silhouette (เขา, กรงเล็บ, ผิว) และ class** ไม่ใช่การบีบ proportion ของ rig กฎเหล็ก: hitbox ต้องตาม class ไม่ปล่อยให้ตามภาพ (กันตีไม่โดน)

### 2.4 ข้อจำกัดความซับซ้อน (budget)
| รายการ | เพดาน |
|---|---|
| cube ต่อ humanoid NPC (ไม่รวมอาวุธ) | ≤ 64 |
| cube ต่อ demon XL | ≤ 160 |
| cube ต่ออาวุธ | ≤ 64 (nichirin ปัจจุบัน 40 ผ่าน, Dual Cleavers 72 ต้องลด/แยกเป็นสองเล่ม) |
| bone ต่อ rig | ≤ 24 |

---

## 3. Pivot

| กฎ | ค่า |
|---|---|
| Origin ของโมเดล | กึ่งกลางเท้า (x=0, z=0) ที่ y=0 (พื้น) ใน Blockbench; ใน code ของ vanilla model เป็น y=24 px |
| Pivot ต่อ bone | วางที่ **ข้อต่อ** เสมอ: ไหล่ (head of arm), สะโพก, คอ, เอว |
| ตำแหน่งมาตรฐาน (x,y,z ใน Blockbench, y จากพื้น) | `waist` (0,12,0) → `body` (0,12,0) → `head` (0,24,0) · `right_arm` (5,22,0) · `left_arm` (-5,22,0) · `right_leg` (1.9,12,0) · `left_leg` (-1.9,12,0) · anchor `hold_r` (6,12,-2) · `hold_l` (-6,12,-2) · `sheath_l` (-4.5,13,0) · `back` (0,20,2.5) (วัดจริงใน P0) |
| ฝั่งซ้าย/ขวา | ตัวละครหันหน้าไป **-Z** ใน Blockbench → **ขวาของตัวละคร = ฝั่ง +X = `right_*`** (P0 ยืนยันในเกม: loader กลับ x เป็น -x ตอนแปลงเป็น vanilla) ห้ามสลับตามมุมกล้อง |
| UV | ใช้ **box UV** เท่านั้น (per-face UV ยังไม่รองรับใน loader) |
| อาวุธ pivot | ที่ **grip point** (กลางด้ามจุดที่ฝ่ามือกำ) ไม่ใช่ที่โคนด้าม |
| รอยต่อ | ชิ้นที่หมุนทับกันต้อง **overlap 0.5–1 px** กันช่องว่าง |
| ห้าม | pivot กลางลอย/อยู่ที่ 0,0,0 โดยไม่ตั้งใจ, ย้าย pivot ระหว่างทำ animation |

---

## 4. Skeleton และการตั้งชื่อ

ชื่อเป็น `snake_case` ภาษาอังกฤษ ไม่มีช่องว่าง ใช้ชื่อ vanilla เมื่อมีเพื่อให้ `HumanoidModel`, เกราะ, `ItemInHandLayer` ใช้ร่วมได้

```
root                      (ไม่ขยับ ใช้ offset ทั้งตัว)
└─ waist                  (หมุนตัวช่วงโจมตี / สะโพก)
   ├─ body                (vanilla)
   │  ├─ head             (vanilla)
   │  │  └─ hat           (ชั้นนอก / เขา / หมวก)  ← ชิ้นเสริมของปีศาจ: horn_l, horn_r
   │  ├─ right_arm        (vanilla)
   │  │  └─ hold_r        (anchor: ตำแหน่งกำของมือขวา)
   │  ├─ left_arm         (vanilla)
   │  │  └─ hold_l        (anchor: มือซ้าย)
   │  ├─ sheath_l         (anchor: เอวซ้าย ที่เก็บดาบ)
   │  └─ back             (anchor: บนหลัง เช่น ดาบสะพาย)
   ├─ right_leg           (vanilla)
   └─ left_leg            (vanilla)
```

กฎ:
- **anchor** (`hold_r`, `hold_l`, `sheath_l`, `back`) = bone ว่าง (ไม่มี cube) ตำแหน่ง+ทิศทางคือคำจำกัดความ ไม่ทำ animation ให้ anchor โดยตรง (มันตามกระดูกแม่)
- ส่วนเสริมที่ไม่ใช่ humanoid (หาง, ปีก, แขนเพิ่ม): ชื่อ `<ส่วน>_<ลำดับ>_<ข้าง>` เช่น `tail_1`, `tail_2`, `extra_arm_r`, `wing_l`; ต้อง parent ที่ `body` หรือ `waist`
- ห้ามใช้ชื่อ `cube`, `group`, `bone1`; ห้ามใส่ข้างท้ายด้วย `.001` ของ Blockbench
- ปีศาจที่ไม่ใช่ humanoid (เช่น งู/แมงมุม) ใช้ `root` + ชื่อเฉพาะแต่ต้องมี anchor ที่เกี่ยวข้อง และขึ้นไฟล์ spec ใน `docs/models/<id>.md`
- **ไม่แยก elbow/knee** ใน rig มาตรฐาน (Voxel style = แขนท่อนเดียว) ถ้าจำเป็น ค่อยเพิ่ม `right_forearm` เป็นกรณีพิเศษใน Phase หลัง

---

## 5. Texture

| หัวข้อ | มาตรฐาน |
|---|---|
| ความละเอียด | 1 texel = 1 px ของโมเดล; Humanoid = **64×64** (layout เดียวกับสกิน Minecraft); ผู้ถือของเล็ก 16×16/32×32 |
| Layout (humanoid) | UV แบบ vanilla ห้ามย้ายช่อง; ชั้นนอก (jacket/sleeve/hat) ใช้ช่อง overlay เดิม |
| UV (อื่น ๆ) | per-face UV (Java Block) หรือ box UV ตามฟอร์แมต แต่ **texel density คงที่ ห้าม stretch** (VFX guide ข้อ "Never stretch") |
| Filter | nearest (ค่าเริ่มต้น Minecraft) ห้าม mipmap blur |
| Palette ต่อ asset | ≤ 16 สี แบ่งตาม ramp: Core/Light/Mid/Dark + Outline ตาม VFX guide (5 ช่อง/วัสดุ) |
| ขอบมืด | outline `#0C1640` (navy) หรือเข้มกว่า ramp ของวัสดุนั้น ห้ามดำสนิท `#000000` |
| สีธาตุ | ไม่ปน palette ธาตุของ VFX (น้ำ cyan/royal ฯลฯ) ลงในสกินตัวละคร ยกเว้นลายเสื้อ/ดาบที่ตั้งใจ (เช่น เนื้อดาบ Nichirin เปลี่ยนสีตามลมหายใจ) |
| ไม่ใช้ | gradient นุ่ม, noise photo, สีกึ่งโปร่งใสบนตัว (ยกเว้น glow ที่เป็น layer แยก) |
| Emissive | ถ้าต้องมี (ตา, รอยแผล): ทำเป็น texture แยก `<id>_glow.png` + render layer emissive ไม่ปนใน texture หลัก |
| ที่เก็บ | `assets/kimetsu-eternal-night/textures/entity/<id>.png`, `textures/item/<id>.png` |
| ต้นฉบับ | `.bbmodel` และ PSD/aseprite อยู่ `design/models/<id>/` (ไม่ใส่ใน `assets/` ยกเว้นที่ระบบเดิมวาง `.bbmodel` ไว้แล้ว) |

---

## 6. Animation

### 6.1 เทคโนโลยี [default]
| ชนิด | เลือก | เหตุผล |
|---|---|---|
| **NPC / ปีศาจ** | **Kimetsu BbModel loader** (ของเราเอง) + Blockbench | อ่าน `.bbmodel` (Modded Entity, box UV) ไฟล์เดียวมีทั้ง geometry และ animation → bake เป็น vanilla `LayerDefinition`/`AnimationDefinition` แล้วเล่นด้วย `KeyframeAnimation` ของเกม ไม่มี dependency เพิ่ม |
| **Prop เช่น dummy** | vanilla `EntityModel` + code (ทำอยู่แล้ว) | ขยับน้อย ไม่คุ้ม dependency |
| **ผู้เล่น** | pose layer ของเราเอง บน `PlayerModel` (mixin/`RenderLayer`) | ใช้ animation ที่ loader เดียวกัน bake ไว้ ไม่มี lib ภายนอก |
| **อาวุธ static** | item model JSON (ทำอยู่) | ไม่เปลี่ยน |

ผลเช็กจริง (P0, 2026-12-01):
- GeckoLib สำหรับ 1.21.10 มีแค่ `5.3-alpha-3`; ตัว stable 5.4.x รองรับเฉพาะ 1.21.11 → Tin เลือก loader ของเราเอง
- กติกาแปลงพิกัด (bb → vanilla model): x→-x; y→24-y (root) หรือ -(y-parentY); z→z; rotation (rx,ry,rz)→(-rx,-ry,rz) เรเดียน; anim position (-x,-y,z); anim scale ส่ง (s-1) เพราะ vanilla บวก 1 ให้เอง
- cube ที่หมุนถูกห่อเป็น child part; interpolation อ่านจาก keyframe ก่อนหน้า; bezier → linear; ค่า Molang อ่านเป็น 0 พร้อม warning (ห้ามใช้ Molang ในไฟล์ของเรา)
- event ใน animation (hit/step/vfx/sound) ต้องทำเองใน P3 (loader ยังไม่อ่าน)

### 6.2 มาตรฐานเวลา
- เวลาเป็น **วินาที**; author ที่ **20 fps** (snap 0.05 s = 1 tick) ไม่ใช้ fps อื่น
- playback = ตาม game tick + partial tick; ฝั่ง server ไม่รู้จัก animation (server ใช้เวลา tick ของตัวเองเท่านั้น)
- ทุก animation เก็บ pose ที่ t=0 และปลายเป็น **neutral** ที่ผู้เล่นรู้จัก ยกเว้น loop ที่ต่อกันเนียนเอง
- ชิ้นที่หมุนด้วย "radians ใน code" vs "degrees ใน Blockbench" ต้องแปลงจุดเดียวใน loader ห้ามกระจาย

### 6.3 ชุด animation ขั้นต่ำต่อ NPC
ชื่อ `category.name` (ตัวเล็ก, จุดคั่น, `_` ในชื่อ)

| ชื่อ | Loop | ความยาว | Priority | หมายเหตุ |
|---|---|---|---|---|
| `idle` | loop | 2.0 s (40 tick) | ต่ำสุด | หายใจ/ไหล่ขยับเล็กน้อย ห้ามขยับขา |
| `walk` | loop | 1.0 s | ล่างสุดรอง | ขับด้วย `limbSwing` ตามความเร็ว ตรงกับเท้าแตะพื้น 2 ครั้ง/รอบ |
| `run` | loop | 0.6 s | | เมื่อ speed > ~0.2 b/t หรือ sprint |
| `attack.slash_1..3` | one-shot | 0.4–0.6 s | สูง | เฟส: windup 25% / **hit frame** 45% / recovery 30% |
| `skill.<style>_<n>` | one-shot | 0.5–1.5 s | สูงสุด | เช่น `skill.water_1`; ผูกกับ `BreathForm` id |
| `hurt` | one-shot | 0.3–0.5 s (≥ 10 tick ตรง `hurtTime`) | กลาง | ทับ idle/walk ได้ ห้ามทับ skill ที่ commit แล้ว (ยกเว้น stagger) |
| `death` | one-shot, hold last | 1.2 s (human) · 2.0 s (demon สลาย) | สูงสุด | demon: จบด้วยการสลายเป็นอนุภาค ผูก VFX ตาม style guide |
| `draw` / `sheathe` | one-shot | 0.3 s / 0.4 s | สูง | ดู 7.3 |
| `block` (ถ้ามี) | hold | — | | ภายหลัง |

State machine (client): `death > skill > attack > draw/sheathe > hurt > run > walk > idle`
Layer ย่อย: ท่อนบน (arms, waist) กับท่อนล่าง (legs) แยก controller ได้ → เดิน+ฟันพร้อมกัน

### 6.4 Hit frame และ event
- ใน animation ใส่ **keyframe event** (GeckoLib: `instruction`/custom event) ชื่อ `hit`, `step`, `vfx:<id>`, `sound:<id>`
- **ดาเมจจริงยังคำนวณฝั่ง server** ผ่าน `AbilityScheduler`/`HitShape` เดิม โดยตั้ง delay ให้ตรง hit frame: ค่า delay ต่อ animation เก็บใน data (WeaponProfile/AnimProfile) ไม่ hardcode ใน `WaterForms`
- Animation เริ่มจาก server → client ด้วย payload (ต่อยอด `UseFormPayload`/ `FormCooldownPayload` เพิ่ม `animId`); client เล่นเองจนจบ ไม่ต้อง sync ทุกเฟรม

### 6.5 การโหลด
- ไฟล์: `assets/kimetsu-eternal-night/` ใต้โฟลเดอร์ของ GeckoLib (path ตายตัวตามเวอร์ชัน ยืนยันตอน spike): `*.geo.json`, `*.animation.json`
- 1 entity = 1 geo + 1 animation file; ใช้ชื่อ id ตรงกับ entity id
- ลงทะเบียน renderer ที่ `KIMETSUETERNALNIGHTClient` ผ่าน `EntityRendererRegistry` (เหมือน `DummyRenderer.register()`) — **ทุก renderer ใหม่แยกคลาสใน `client/entity/` ไม่ยัดเข้า client init**

### 6.7 Animation ของผู้เล่น (Kimetsu Pose Layer) — ตัดสินแล้ว: ทำเอง
เหตุผลที่เลือกวิธีนี้: ไม่เพิ่ม dependency, ใช้ไฟล์ Blockbench เดียวกับ NPC, ผูกกับระบบ limb/มือซ้ายขวาของเราได้ตรง ๆ

- **Source of truth**: `assets/.../kimetsu/animations/player/<id>.animation.json` (Blockbench animation export) อ่านด้วย loader ของเรา (มีอยู่แล้วเป็น fallback ใน 6.1 → ใช้ loader เดียวกัน ไม่ทำสองชุด)
- **Bone map**: `head, body, right_arm, left_arm, right_leg, left_leg` → part ของ `PlayerModel`; bone `waist/root` → offset ทั้งตัวผ่าน `PoseStack`
- **จุดเสียบ**: เพิ่ม state ใน render state ของ player (เช่น `animId`, `animTime`) ตอน `extractRenderState` แล้วใช้ `RenderLayer`/mixin หลัง `setupAnim` เพื่อ **ทับ** pose vanilla เฉพาะ bone ที่ animation ระบุ (bone ที่ไม่ระบุคง vanilla = เดินยังทำงาน)
- **First person**: ท่าแขนมุมมองตัวเองทำ asset แยก `fp_<id>` (แขน+อาวุธเท่านั้น) ไม่ใช้ท่า third person
- **ขอบเขต**: ผู้เล่นอื่นเห็นท่าผ่าน payload (`animId` + เวลาเริ่ม) ไม่ sync ต่อเฟรม; ถ้า animation ถูกขัด (hurt/death/limb) ให้ตัดเข้า blend 0.1 s
- **Blend**: crossfade 0.1 s (2 tick) ระหว่างท่า ทั้ง NPC และ player ใช้ค่าเดียว
- **ข้อจำกัด**: ไม่ทำ IK; ไม่ทำท่าที่ต้องพึ่งการโค้งกลางแขน/ขา (rig ท่อนเดียว)
- **ความเสี่ยง**: ชนกับ mod อื่นที่แก้ player model (ลดโดย mixin แคบ, ตรวจใน P4)

### 6.6 Authoring
- เครื่องมือหลัก **Blockbench** (ตัดสินแล้ว) ฟอร์แมต Bedrock/GeckoLib; weapons ใช้ Java Block (เหมือนเดิม)
- **ต้นฉบับ `.bbmodel` เก็บใน repo ทั้งหมด** ที่ `design/models/<id>/` (รวมไฟล์ที่ยังอยู่นอก repo เช่น `Model/Dual Cleavers.bbmodel`, ต้องย้ายเข้ามาก่อนใช้งานจริง)
- ต้นฉบับ `.bbmodel` เก็บ `design/models/<id>/` + export ไป `assets/`
- ตรวจด้วย checklist ใน 9 และสคริปต์ lint (Phase 1)
- ใช้ Blockbench MCP (skill `blockbench-animation`) ช่วยสร้าง keyframe ได้ ต้องตรวจ start/extrema/loop seam ทุกครั้ง

---

## 7. การถืออาวุธ

### 7.1 WeaponProfile (ข้อมูลต่ออาวุธ)
เก็บเป็น JSON ใน `data/kimetsu-eternal-night/weapons/<item_id>.json` (หรือ `assets/` ถ้าเป็นเรื่อง render ล้วน) ฟิลด์:

| ฟิลด์ | ความหมาย |
|---|---|
| `grip` | `one_hand` / `two_hand` / `dual_pair` |
| `grip_point` | พิกัดใน model space ของจุดที่ฝ่ามือกำ (px) |
| `grip_forward` | ทิศ "ปลายดาบ" (+Y ในโมเดล) → ใช้จัดมุมกับ `hold_*` |
| `length_px` | ความยาวรวม (ใช้ทำ sheath/ตรวจสัดส่วน) |
| `sheath` | `{anchor: "sheath_l", offset, rotation}` หรือ `null` |
| `draw_anim` / `sheathe_anim` | ชื่อ animation |
| `mirror_left` | `auto` (default) / `custom` (ระบุ display ซ้ายเอง) |

เหตุผล: ตอนนี้ท่าถืออยู่ใน `display` ของ item model เท่านั้น (มี `thirdperson_*`/`firstperson_*`) — ใช้ได้กับมือ vanilla แต่ **ไม่รู้จัก sheath, draw, anchor ของ NPC** จึงต้องมีชั้นข้อมูลเดียว

### 7.2 Grip และ attach point
- ในโมเดลอาวุธ ตั้ง **locator `grip`** (ถ้า Java Block ไม่มี locator ใช้ element ว่างขนาด 0 ชื่อ `__grip`) ที่กึ่งกลางด้าม; ปลายดาบชี้ +Y
- ในโมเดลตัวละคร anchor `hold_r`/`hold_l` อยู่กลางฝ่ามือ โดยแกน +Y ของ anchor = ทิศนิ้วเมื่อกำ, +Z = ทางฟัน
- Renderer ของ NPC/Player วางอาวุธโดย `weaponTransform = anchorTransform × inverse(gripLocal)` แล้วใช้ `display` เดิมของ vanilla เฉพาะ **First person และ Gui/ground** (ที่เราคุมไม่ได้ผ่าน anchor)
- third person ของ player ใช้ `ItemInHandLayer` เดิมต่อไป (ปรับด้วย `display`) เพื่อไม่ต้อง mixin หนัก จนกว่า sheath/draw จะบังคับ (Phase 3)

### 7.3 Sheath / Draw (ดาบเก็บ/ชัก)
- สถานะอาวุธ: `SHEATHED` → `DRAWING` → `DRAWN` → `SHEATHING`
- `SHEATHED`: เรนเดอร์ดาบที่ anchor `sheath_l` (เอวซ้าย) ผ่าน render layer ใหม่ (`KimetsuHeldWeaponLayer`) อ่าน item จากช่อง main/off แต่ไม่ได้ถือ
- `draw`: animation มือขวา 0.3 s; frame กลางสลับ attach จาก `sheath_l` → `hold_r`
- `NPC`: ใช้สถานะนี้กับ AI (ยกดาบเมื่อเข้าโหมดสู้)
- ผู้เล่น: ยังไม่บังคับ default = ถือดาบเสมอตามที่ถือ (เหมือนปัจจุบัน) เปิด draw/sheathe ภายหลังเป็น option (ถามใน 11)

### 7.4 มือซ้าย/ขวา (ดู 8 ด้วย)

### 7.5 มาตรฐานโมเดลอาวุธ
- ยาว: ถือในมือขนาด human M — katana ≈ 28–32 px blade + 6 px tsuka (≈ vanilla sword 16 px × 2 ดูใหญ่ขึ้นเพราะ model space ไม่ scale); **วัดจริงใน game** ก่อนล็อกเลข
- Item model เดิมใช้พิกัดเกิน 16 (−5.9..29) ได้ (Java Block จำกัด −16..32) ต้องตรวจทุกชิ้นว่าไม่เกินขอบ
- Element ที่หมุน: ใช้เฉพาะ 22.5° ขั้น ตาม Java Block (axis เดียวต่อ element)
- ต้นแบบ: ใช้ `nichirin_sword.bbmodel` เป็น template ปรับ `__grip`

---

## 8. ระบบมือซ้าย/ขวา

### 8.1 โมเดลข้อมูล
- **Logical hand** = `MAIN` | `OFF` (ตรงกับ `InteractionHand.MAIN_HAND` / `OFF_HAND` และช่อง Main/Off ในหน้าจอตัวละคร)
- **Physical arm** = `right_arm` | `left_arm` ได้จาก `entity.getMainArm()` (dummy เป็น `RIGHT`; ผู้เล่นตามการตั้งค่า): `MAIN → mainArm`, `OFF → opposite(mainArm)`
- โค้ดทุกจุดใช้ logical hand แล้วแปลงที่ **จุดเดียว** (`HandSide.armFor(entity, hand)`) ห้าม hardcode `right`/`left`

### 8.2 การ mirror
- Author **ฝั่งขวา** เท่านั้น ฝั่งซ้ายสร้างอัตโนมัติ: X → −X, rotY → −rotY, rotZ → −rotZ (ตรงกับที่ `nichirin_sword.json` ทำอยู่: `thirdperson_righthand` rotY 90 ↔ `lefthand` rotY −90)
- Animation ของแขน: มีชุด `_r` เป็นต้นฉบับ, `_l` generate ด้วยกฎเดียวกัน; ถ้า animation เป็น `attack.slash_1_r` ให้มี `attack.slash_1_l` (generated หรือ author เอง)
- อาวุธที่ไม่สมมาตร (มีสันคม/ลายชื่อ): ตั้ง `mirror_left: custom` และ author `display` ซ้ายเองเพื่อให้คมดาบไม่กลับด้าน
- ผู้เล่นถนัดซ้าย: `getMainArm()` เปลี่ยน → ระบบ map ตามอัตโนมัติ ต้องทดสอบ

### 8.3 Dual wield
**ตัดสินแล้ว: ไอเท็มเดียวแสดงสองเล่มพร้อมกัน** (เช่น Dual Cleavers)
- `WeaponProfile.grip = dual_single_item` + `models: { main: ".../dual_cleavers_main", off: ".../dual_cleavers_off" }` — แยกโมเดลเป็นสองไฟล์ (เล่มขวา/เล่มซ้าย) แต่เป็นไอเท็ม/สต็อกเดียว
- ไอเท็มอยู่ช่อง **MAIN** เท่านั้น; renderer ถือ `models.main` ที่ `hold_*` ของแขน MAIN และวาด `models.off` ที่ `hold_*` ของแขน OFF เองผ่าน `KimetsuHeldWeaponLayer` (ไม่พึ่ง `ItemInHandLayer` ของ vanilla สำหรับเล่มที่สอง)
- ช่อง OFF จริง (`SHIELD_SLOT`) ขณะถือชุดนี้: **ล็อกการใช้งาน** (ไอเท็มใน OFF ไม่ถูกวาดและใช้ไม่ได้) ต้องเช็กทั้ง server (กัน exploit) และ UI (จอตัวละครแสดงช่อง Off เป็นสีเทา/ล็อก) — ต้องแจ้ง thread จอตัวละคร
- ไอคอน gui/ground/fixed แสดง **สองเล่มในภาพเดียว** (โมเดล item เต็มคือสองเล่มรวม `dual_cleavers.json` ใช้เฉพาะ gui/ground/fixed; โมเดลแยก `_main`/`_off` ใช้ตอนถือ)
- ถ้าแขนข้างใดข้างหนึ่งขาด (8A): ถือเล่มที่เหลือได้ตามข้างที่ยังอยู่ แต่สกิล dual ล็อก
- Skill dual: animation ชื่อ `skill.<style>_<n>.dual` ใช้แขนสองข้าง; ดาเมจ/cooldown ยังผ่าน `BreathForm` เดิม
- การโจมตีสลับมือ: `attack.slash_n_r` / `_l` สลับตาม combo index
- อาวุธสองชิ้นแยกไอเท็ม (ถือคนละเล่มด้วย MAIN+OFF จริง) ยังรองรับได้ผ่าน `grip: one_hand` สองชิ้น ไม่ต้องทำอะไรเพิ่ม
- ข้อจำกัดที่ต้องตรวจใน P2: item model 1 ไอเท็มวาดได้ใน 1 มือโดย vanilla; เล่มที่สองต้องวาดเองใน layer (ท่าทางจึงต้องคุมผ่าน anchor ตาม 7.2)

### 8.4 ความเกี่ยวข้องกับจอตัวละคร (อีก thread)
- ช่อง "Main" ในจอ **สะท้อน hotbar item ที่ถืออยู่** (ไม่ใช่ slot จริง) ส่วน "Off" เป็น slot จริง
- ถ้าอีก thread จะเปลี่ยนเป็น "ช่องอาวุธซ้าย/ขวา" จริง ต้องตกลง: ช่องใดคือ MAIN/OFF และถ้าผู้เล่นถนัดซ้ายป้ายเปลี่ยนหรือไม่ — ฉันเสนอให้ป้ายเป็น **Main / Off** (ไม่ใช่ Left/Right) และแสดงไอคอนมือกำกับ
- ตัวอย่างตัวละครในจอใช้ `renderEntityInInventoryFollowsMouse` ดังนั้นพอเรนเดอร์ทำตามมาตรฐานนี้ ภาพในจอก็ตามอัตโนมัติ **ไม่ต้อง** ทำ renderer แยกสำหรับจอ

---

## 8A. ระบบแขนขาด (Limb Severing)

เพิ่มตามที่ Tin สั่ง ออกแบบให้ใช้ rig, anchor และระบบมือซ้าย/ขวาเดียวกับส่วนอื่น ไม่ทำระบบแยก

### 8A.1 ขอบเขต v1
- **กฎตามเผ่า (Tin ยืนยัน 2026-12-01)**:
  - **ขาดได้แค่แขนรองข้างเดียว (Tin 2026-12-01 รอบ 2)**: แขนที่ขาดได้คือแขนฝั่ง **OFF** เท่านั้น (main arm ขวา → ขาดได้แค่ซ้าย, main arm ซ้าย → ขาดได้แค่ขวา) แขนหลักที่ถือดาบ **ไม่ขาดเด็ดขาด** จึงไม่มีกรณีดาบลอย/ดาบหลุดมือหลัก — **กฎนี้ใช้กับคนเท่านั้น**
  - **คน (Human/Slayer)**: ขาดได้เฉพาะแขนรอง — **ไม่มีคอขาด** แขนที่ขาด **ไม่งอกใหม่** จนกว่าจะตายแล้วเกิดใหม่ (respawn)
  - **อสูร (Demon)**: ขาดได้ **ทั้งสองแขน** (Tin 2026-12-01) และ **คอ**; แขนที่ถืออาวุธขาด → อาวุธหลุดตกพื้น (ไม่ลอย) แล้วงอกคืนตามแรงค์ — แขนฟื้นฟูได้ตามเวลาของ **แรงค์**; **คอขาด = ตาย** และ **อสูรที่ตายทุกครั้งต้องคอขาด 100%** (เล่น `death.decapitate` เสมอ)
  - **ขา ลำตัว ตัดไม่ได้** ในทุกกรณี (ตัดทั้งแขนที่ข้อต่อไหล่ ไม่ตัดกลางท่อน เพราะ rig ท่อนเดียว; คอตัดที่รอยต่อ `head`/`body`)
  - **ดาบไม่มีผลต่อกฎ**: ดาบใดที่ผู้เล่นถือถือเป็น Nichirin อยู่แล้ว ไม่ต้องมีแฟลก `kills_demon` ไม่ต้องล็อกตามชนิดดาบ
- ไม่มีผลเสียบนขาเลย: ไม่ต้องทำ stump/ท่าเดินขาขาด/ท่าคลาน (ตัดออกจากแผนรุ่นก่อน)
- ใช้ได้กับ: NPC/ปีศาจ และผู้เล่น (ผู้เล่นเปิด/ปิดด้วย config ดู 8A.7)
- **คอขาด = การตายแบบพิเศษ** (ไม่ใช่สถานะถาวรที่ยังเล่นต่อ ดู 8A.4)

### 8A.2 สถานะ (server เป็นเจ้าของ)
- `limbMask` 2 บิตสำหรับแขน: bit0=right_arm, bit1=left_arm (1 = ขาด); สำหรับ **คน** server ตั้งได้แค่บิตของแขน OFF ตาม `getMainArm()` ตอนถูกตัด (อสูรตั้งได้ทั้งสองบิต) (บิตแขนหลักต้องเป็น 0 เสมอ; ถ้าผู้เล่นสลับ main arm ใน options ขณะแขนขาด ให้ mask คงข้างจริงเดิมและถือว่าข้างนั้นเป็น OFF ไปจนกว่าจะหาย); **หัวขาดไม่เก็บเป็น mask** เพราะเป็นเหตุการณ์ตาย (ใช้ `LimbSeverEventPayload` + damage source/death cause `decapitation`) เก็บเป็นข้อมูลต่อ entity (Fabric Data Attachment สำหรับผู้เล่น/NPC; ต้องยืนยัน API ตอน P0/P6) บันทึกลง save
- เก็บ **ข้างจริง (physical)** ไม่ใช่ logical hand → ผู้เล่นถนัดซ้ายก็ใช้ตรรกะเดียวกันผ่าน `HandSide.armFor` (หัวข้อ 8.1)
- Sync: payload `LimbStatePayload(entityId, mask)` ตอนเริ่ม track + เมื่อเปลี่ยน; และ `LimbSeverEventPayload(entityId, limb, hitDir)` เฉพาะตอนถูกตัด (ใช้ทำ VFX/เสียง ไม่เก็บ state)

### 8A.3 เงื่อนไขการถูกตัด (เสนอ ต้องตัดสินใจ — 11)
- ตัดสินที่ server เท่านั้น ใน `HitShape`/`BreathDamage` การตัดแขนเกิดจาก **Sever Event (8B)** เมื่อโดนคริ (ไม่ใช่เกณฑ์ดาเมจล้วน) ส่วนการตายของอสูรตัดสินจากการตายปกติ ไม่เกี่ยวกับ 8B
- เลือกแขน/คอจาก **ความสูงจุดโดน + ฝั่งที่โดน** (โซนคอ = รอยต่อหัว/ลำตัว ต้องกำหนด hit zone ใน `HitShape`) (relative yaw) ถ้าไม่ชัดให้สุ่มถ่วงน้ำหนัก; เก็บใน data ต่อท่า (`severChance`, `severLimbs`) ไม่ฝังใน `WaterForms`
- กันการตัดซ้ำ: limb ที่ขาดแล้วไม่ถูกเลือกอีก

### 8A.4 ผลต่อ gameplay (ตัวเลขจริงไปอยู่ `StatBalance` ภายหลัง)
| ส่วน | ผล (เสนอ) |
|---|---|
| คน: แขน MAIN | **ขาดไม่ได้** ถือดาบได้ตลอด |
| แขน OFF ขาด (คน/อสูร) | ไอเท็มช่อง OFF หลุดตกพื้น และช่อง OFF ล็อก; ดาบคู่ (`dual_single_item`) แสดงเล่มเดียวและสกิล dual ล็อก; ท่าสองมือใช้ท่าทดแทนมือเดียว; ถือเล่ม MAIN ได้ปกติ |
| อสูร: แขน MAIN ขาด | อาวุธมือหลักหลุดตกพื้น (renderer ไม่วาดไอเท็มบนแขนที่ซ่อน); ใช้ท่าโจมตีด้วยแขนที่เหลือ/กรงเล็บ จนแขนงอก |
| อสูร: แขนทั้งสองขาด | ถือ/โจมตีด้วยแขนไม่ได้ ใช้ท่าไม่ใช้แขน (กัด/พุ่ง/Blood Demon Art ที่ไม่ใช้มือ) จนแขนงอก; คน: **ไม่มี** |
| **คอขาด (หัวหลุด) — อสูรเท่านั้น** | คอขาด = ตาย และ **อสูรตายทุกครั้งคอขาด 100%**: เล่น `death.decapitate`, หัวหลุดเป็น `SeveredLimb` (bone `head` + `hat`), ตัวล้ม แล้วสลายตาม VFX style; ไม่มีสถานะ "หัวงอกใหม่" |
| **คน: คอ** | **ไม่มีคอขาด** ตายตามปกติ (`death`) |
| อสูร: แขนขาด | ฟื้นฟูตามเวลาของ **แรงค์** (timer เก็บใน data ต่อ entity; แรงค์สูง = ฟื้นเร็ว ตัวเลขจริงใน `StatBalance`) |
| คน: แขนขาด | **ไม่งอกใหม่** จนกว่าจะตายแล้วเกิดใหม่ (respawn ล้าง mask) ไม่มีการรักษาแบบอื่นในรุ่นนี้ |
| ขา | **ไม่ตัดได้** ไม่มีผลใด ๆ |
- "แขน MAIN" คือแขนที่ `getMainArm()` ชี้ ไม่ใช่ "แขนขวา" เสมอ

### 8A.5 การแสดงผล (rig + render)
- **Bone visibility**: ตอน mask บิตนั้น = 1 → ซ่อน bone (และชั้นนอก/แขนเสื้อ/เกราะของ part เดียวกัน); animation ที่ keyframe bone ซ่อนอยู่ถูกข้ามอัตโนมัติ
- **Stump**: bone `right_arm`/`left_arm` มี child cube `stump_arm_r/_l` และ `body` มี `stump_neck` (หน้าตัดเรียบ 1 px ลึก ผิวแดง/เนื้อ ตาม ramp Mid/Dark ใน VFX guide + ขอบ outline) ปกติซ่อน; โชว์เมื่อขาด **ต้องมีใน template ของ P1** (ขาไม่มี stump)
- **Anchor**: `hold_r/hold_l` ของแขนที่ขาดถูกปิด → ระบบถืออาวุธ (7.2) ข้ามข้างนั้น; sheath ฝั่งที่ขาดไม่กระทบ
- **แขนตกพื้น (ต้องมี, Tin สั่ง)**: แขนที่ขาดกระเด็นออกแล้ว **ตกนอนอยู่บนพื้น** เป็น `SeveredLimb` (geo เดียวกับ bone แขนของ entity นั้น + texture/สกินเดียวกัน รวมแขนเสื้อ) ฟิสิกส์ง่าย ๆ: ความเร็วจาก `hitDir`, หมุนกลางอากาศ, ตกแล้วนอนราบ มีกองเลือดใต้แขนและหยดเลือดจากปลายตัด; อยู่บนพื้น **~30 s** (config `limb_sever.limb_lifetime`) แล้วจางเป็นอนุภาค; เป็น entity ฝั่ง client จาก event (ไม่เพิ่ม entity/ไม่บันทึกลง save ฝั่ง server) ไม่ใช่ไอเท็ม เก็บไม่ได้ · หัวอสูรใช้ระบบเดียวกัน
- **เลือด (ต้องมี, Tin สั่ง)**: (1) ตอนตัด: พ่นอนุภาคเลือดจากรอยตัดตามทิศ `hitDir` 0.3 s; (2) stump หยดเลือดเป็นระยะ ~5 s แรก; (3) กองเลือดบนพื้น (decal แบน 1 px ใต้แขนที่ตกและจุดที่ยืนตอนถูกตัด) อยู่พร้อมแขนแล้วจาง; ทุกอย่างเป็นก้อน pixel ตาม VFX style ไม่ blur; เมื่อ `gore.level=off` ไม่มีเลือดและไม่มีแขนตก
- **VFX**: อนุภาคเลือดเป็น **pixel cube/sprite ตาม VFX style** (blocky, ไม่ blur, ไม่ gradient) ใช้ palette 5 สีแดง (เสนอ: Core `#FFE0D8`, Light `#FF8A7A`, Mid `#D8212E`, Dark `#7A0F1E`, Outline `#2A0510`) ใส่ใน style guide ตอนทำจริง
- **เสียง**: ใช้เสียง vanilla ที่เหมาะสมก่อน ค่อยทำเสียงเอง
- **กล้อง**: ผู้เล่นโดนตัดแขน/คอ → camera shake เดิม (`CameraShake`) + จอแดงสั้น ๆ (ตัดสินใน P6)

### 8A.6 Animation ที่ต้องเพิ่ม
| ชื่อ | ความยาว | ใช้เมื่อ |
|---|---|---|
| `hurt.sever` | 0.5 s | ถูกตัด (ทับ hurt ปกติ) |
| `idle.one_arm` (author ฝั่ง OFF=ซ้าย แล้ว mirror) | loop | ท่ายืนเมื่อแขนขาดแล้ว (ถ้าทำเป็นชุดสำรอง) |
| `death.decapitate` | 1.2 s, hold | **อสูรตายทุกครั้ง** (หัวแยกเป็น `SeveredLimb` แล้วสลายตาม VFX style) |
| `event.sever_*` | ดู 8B | ฉาก Sever Event |
- ท่าอื่นใช้ของเดิมต่อได้เพราะ bone ที่ซ่อนถูกข้าม แต่ต้องทดสอบว่าท่าไม่ดูผิดเมื่อขาด (เช่น ฟันดาบสองมือเมื่อแขนเดียว → ใช้ท่าทดแทนที่ล็อกตาม 8A.4)

### 8A.7 การตั้งค่าและความปลอดภัยของเกม
- Config ฝั่ง server: `gore.level` = `off` / `stylized` (default, voxel ล้วน) / `full`; `limb_sever.players` = `off` (default) / `on`; `limb_sever.drops_items`
- เมื่อ `off`: ไม่ซ่อน bone ไม่ spawn ชิ้นส่วน แต่ผล gameplay (ถ้ามี) ยังตัดสินตาม config อีกตัว
- ต้องมีทางกลับ (รักษา/respawn/คำสั่ง `/kimetsu limb restore` สำหรับ OP) เพื่อกันผู้เล่นติดสถานะถาวร
- ผู้เล่นตาย/respawn → ล้าง mask (ตัดสินใน 11 ข้อ G)

### 8A.8 ความเข้ากับระบบอื่น
- **อาวุธ/ดาบคู่**: ดู 8.3 และตาราง 8A.4
- **ท่าผู้เล่น (6.7)**: Pose Layer ต้องอ่าน `limbMask` จาก render state แล้วไม่ทับ bone ที่ซ่อน
- **จอตัวละคร**: ตัวอย่าง preview จะแสดงแขนขาดตามจริงถ้า renderer ทำตามมาตรฐาน (ไม่ต้องแก้จอ) ส่วนช่อง Main/Off ที่ล็อกต้องแจ้ง thread จอตัวละคร
- **VFX น้ำ/สกิล**: Sever Event เริ่มจากสัญญาณ "ตีติดคริ" ใน `HitShape`/`BreathDamage` ไม่ต้องแก้ `WaterForms` ตรง ๆ; ถ้าท่าใดต้องการเปิด/ปิด/ปรับโอกาสของตัวเอง ใช้ data ต่อท่า (`severEvent: true/false`) หลังตกลงกับ thread VFX
- **การตายของอสูร**: ฮุกที่ event ตายของอสูร (ไม่ผ่านดาเมจชนิดไหนก็ตาม) เล่น `death.decapitate` เสมอ ยกเว้น entity ตายด้วย `/kill` หรือ void ที่ไม่มี animation

---

## 8B. Sever Event (อีเวนต์กดปุ่มแข่งตอนคริ)

แนวคิดของ Tin: เมื่อ **ตีติดคริ** ให้เกิด **อีเวนต์ฉากอนิเมชันสวย ๆ** ที่ผู้เล่นต้อง **กดปุ่มแข่งกัน** ผลแพ้ชนะตัดสินว่าแขนจะขาดไหม (ขณะนี้ **ผู้เล่นปิดไว้ก่อน** ใช้กับ NPC/อสูรก่อน; การตายของอสูรไม่ผ่านอีเวนต์นี้ เป็น `death.decapitate` เสมอ)
ส่วนที่ Tin ยังไม่ได้ระบุรายละเอียดฉันตั้ง **[default]** ไว้ก่อน ดูข้อ J-N ใน 11

### 8B.1 ลำดับ
1. **Trigger (server)**: ตีติดคริ + เป้าหมายยังมีแขนข้างที่ตัดได้ + ผ่านเงื่อนไขเผ่า (8A.1) + ไม่อยู่ใน cooldown (เสนอ 20 s ต่อคู่ผู้ต่อสู้) + ไม่อยู่ในอีเวนต์อื่น
2. **Enter**: ส่ง `SeverEventStartPayload(attacker, target, limb, seed, durationTicks)`; server ตั้ง state `inEvent` ให้ทั้งสองฝั่ง (ไม่รับดาเมจ/ไม่ใช้สกิลระหว่างอีเวนต์ ยกเว้นทำตามกติกา); กล้องเข้ามุมสวย (cinematic camera, 1-2 s) ใช้ `CameraShake` ที่มีอยู่ร่วมกับกล้องใหม่
3. **Mash**: ทั้งสองฝั่ง **กดปุ่มคีย์บอร์ดรัวให้ไวที่สุดแข่งกัน** (Tin ยืนยัน) ใช้ปุ่มเดียวกัน 1 ปุ่ม ตั้งค่าได้ใน Controls (`key.kimetsu.sever_mash`, default = `Space`; ปุ่มนี้ไม่ทำอย่างอื่นระหว่างอีเวนต์) แสดงชื่อปุ่ม + แถบเปรียบเทียบความเร็วทั้งสองฝั่งบนจอ; ช่วง **1.5–2.5 s**; client ส่ง `SeverEventInputPayload` แค่ "จำนวนกด" เป็นช่วง ๆ (ไม่ส่งทุกเฟรม) server เป็นผู้นับ (rate limit เช่น ≤ 12 กด/s กัน macro)
4. **Resolve (server เท่านั้น)**: ผู้กดมากกว่า (บวกค่า bonus จาก stat/level/rank เล็กน้อย) ชนะ
   - **ผู้โจมตีชนะ** → เล่นฉากตัดแขน (`event.sever_win`) แขน `target` ขาด, ตั้ง `limbMask`
   - **ผู้ถูกตีชนะ** → เล่นฉากสวนกลับ/หลบ (`event.sever_lose`) แขนไม่ขาด, อาจมี stagger ให้ผู้โจมตี
   - เสมอ → ผู้ถูกตีชนะ
5. **Exit**: คืนกล้อง, ปลด `inEvent`, ผลส่งกลับด้วย `SeverEventResultPayload`
- NPC vs NPC / NPC vs ผู้เล่น: ฝั่ง NPC ใช้ "ความสามารถในการกด" จำลองจาก stat + สุ่ม ไม่ใช้ input จริง

### 8B.2 ฉากอนิเมชัน (ใช้ rig เดียวกัน)
| ชื่อ | ความยาว | หมายเหตุ |
|---|---|---|
| `event.sever_intro` | 0.5–1.0 s | ล็อกท่าทั้งคู่ เข้ามุมกล้อง (ทั้งสองฝั่งมี animation ของตัวเอง) |
| `event.sever_mash_atk/def` | loop 1.5–2.5 s | ท่าออกแรงปะทะ (loop เล็ก ๆ ตามการกด) |
| `event.sever_win` | 0.8 s | ตัดแขน + เลือด pixel VFX + `SeveredLimb` |
| `event.sever_lose` | 0.6 s | สวนกลับ/หลบ + stagger |
- ทั้งสองฝั่ง animate พร้อมกัน ต้องมี **จุดซิงก์** (event keyframe `sync`) และตำแหน่งตัวละครถูกล็อกตามสัมพันธ์ (ระยะ/ทิศ) ตลอดอีเวนต์
- ผู้เล่นในอีเวนต์ใช้ Pose Layer (6.7) ตัวละครที่ไม่ใช่ผู้เล่นใช้ GeckoLib

### 8B.3 กติกาป้องกันปัญหา
- เวลาตายตัว (ไม่หยุดเกมถาวร): ถ้าอีกฝั่งหลุด/disconnect/ตายระหว่างอีเวนต์ → ยกเลิกทันที ผู้เหลือรอดคืน state
- Config: `sever_event.enabled`, `sever_event.players` (default off), `sever_event.duration`, `sever_event.cooldown`
- อสูรตายระหว่างอีเวนต์ → ยกเลิกอีเวนต์ แล้วเล่น `death.decapitate`
- เซิร์ฟเวอร์เป็นเจ้าของผล: client ตรวจเฉพาะการแสดงผลและส่งจำนวนกด

### 8B.4 ความเสี่ยง/ข้อควรระวัง
- ล็อกกล้องและ input อาจทำให้ผู้เล่นรู้สึกถูกยึดการควบคุม (ควรสั้น ข้ามไม่ได้ หรือให้ตั้งค่า "ย่อฉาก")
- ผู้เล่นหลายคนใน PvP พร้อมกัน (ผู้ที่สามคนเข้ามาตีระหว่างอีเวนต์) → ต้อง invulnerable สองคนนั้นและกันคนอื่นออกจากฉาก
- ต้องทดสอบ latency: ใช้ tick ฝั่ง server เป็นเวลาอ้างอิง ไม่ใช้เวลา client

---

## 9. Checklist ตรวจโมเดล (ใช้ทั้ง manual และ lint)

- [ ] ชื่อ bone ตรงสเปก (หัวข้อ 4) ไม่มี `.001`/`group`
- [ ] Pivot ของ bone ต่อข้อต่ออยู่ที่ตำแหน่งในตาราง 3
- [ ] ความสูง/ hitbox ตรง size class (2.3)
- [ ] texture ขนาดตรง (64×64 สำหรับ humanoid) ไม่เกิน 16 สี, ไม่มีดำสนิท, nearest
- [ ] ไม่มี cube ลอย/ทับกันโดยไม่ตั้งใจ (z-fight)
- [ ] จำนวน cube ≤ budget
- [ ] Animation: ชื่อตรง, length ตรง, loop seam เนียน, ไม่มี key นอก 20 fps
- [ ] ซ้าย/ขวา: ทดสอบถนัดซ้าย/ขวาและ mirror
- [ ] อาวุธ: `__grip`, display ครบ 8 context, ไม่เกินขอบ −16..32
- [ ] เทียบกับ player 1.8 block ในเกมจริง (ภาพ F3+B และ screenshot)
- [ ] Limb: มี `stump_arm_r/_l` และ `stump_neck` ซ่อนอยู่เป็นค่าเริ่มต้น, ขาไม่มี stump
- [ ] Limb: ซ่อนแขนแล้วเกราะ/แขนเสื้อ/อาวุธตามหาย, ท่าไม่ error เมื่อ bone ถูกซ่อน
- [ ] ดาบคู่: มีโมเดล `_main`, `_off` และโมเดลรวมสำหรับ gui/ground/fixed

---

## 10. Roadmap (phase)

| Phase | สิ่งที่ทำ | ผลลัพธ์ที่ตรวจได้ | ขนาด |
|---|---|---|---|
| **P0 Spike** ✅ | ยืนยัน GeckoLib ตัวที่เข้ากับ 1.21.10 / Fabric API 0.138.4; ทำ NPC ทดสอบ 1 ตัวมี idle/walk; วัดขนาดดาบจริงในมือเทียบ 1.8 block | **เสร็จ 2026-12-01** ดู 10.1 | เล็ก |
| **P1 Spec + template** | ไฟล์ template Blockbench (humanoid M, demon M/L), สเปกเอกสาร `docs/models/`, สคริปต์ lint (ชื่อ bone, texture size, cube budget) | template เปิดได้, lint รันผ่านบนโมเดลตัวอย่าง | กลาง |
| **P2 Weapon framework** | `WeaponProfile` + loader, mirror ซ้าย/ขวา, ย้าย `nichirin_sword` ให้มี `__grip`, ตัดสิน Dual Cleavers | ดาบถือถูกทั้งสองมือ, ถนัดซ้ายถูก | กลาง |
| **P3 NPC base** | `KimetsuNpc` base entity + renderer + controller (idle/walk/run/attack/hurt/death), sheath/draw layer | NPC ต่อสู้ได้โดยท่าถูกต้อง, hit frame ตรง server delay | ใหญ่ |
| **P4 Player skill anim** | pose layer ผู้เล่น + `animId` ใน payload; ผูก `WaterForms` form 1..N กับ `skill.water_n` | กดสกิลแล้วท่าตรงกับ VFX/ดาเมจ | ใหญ่ |
| **P6 Limb Severing** (แขน+คอ) | `limbMask` + payload, stump ใน template, ซ่อน bone (NPC และ Pose Layer), `SeveredLimb`, `death.decapitate`, config gore, กติกาตามเผ่า (คน: แขนไม่งอก/ไม่มีคอขาด · อสูร: แขนงอกตามแรงค์, ตายคอขาด 100%), **Sever Event (8B) สำหรับ NPC/อสูรก่อน** | ตัดแขน NPC ได้ ถืออาวุธตามข้างถูก, อสูรตายคอขาดทุกครั้ง, แขนอสูรงอกตามแรงค์, config ปิดแล้วไม่เห็นอะไร | ใหญ่ (หลัง P3, P4); แบ่ง P6a (limb+death) / P6b (Sever Event) |
| **P5 Content** | NPC ชุดแรก (ตามรายชื่อ 11) + อาวุธชุดแรก | ผ่าน checklist 9 | ต่อเนื่อง |

เงื่อนไข: P0 ต้องจบก่อนเริ่ม P3; P2 ทำขนานกับ P1 ได้ P4 ต้องรอ P2 และจอตัวละครของอีก thread นิ่ง

### 10.1 ผล P0 Spike (2026-12-01)
โค้ดทดลองอยู่ที่ `D:\Project\KIMETSU-spike` (สำเนานอก repo ไม่ commit): `client/anim/BbModel.java` (loader), `KimetsuRigModel`, `KimetsuRigRenderState`, `spike/SpikeNpc` + `/kimetsu spike [pose|swing]`, `rigs/spike_slayer.bbmodel` (สร้างจาก `tools/gen_spike_bbmodel.py`), รันด้วย `gradlew runSpike` (ถ่าย screenshot อัตโนมัติ)

| เรื่อง | ผล |
|---|---|
| Build / เกม | build และเข้าเกมผ่านบน 1.21.10 |
| Loader | อ่าน `.bbmodel` ได้ (รวม format 5 `groups`) สร้าง model + animation ได้ |
| สัดส่วน | NPC สูงเท่าผู้เล่นพอดี (32 px × 0.9375 = 1.8 block) |
| ซ้าย/ขวา | แขนขวาอยู่ฝั่งถูก ดาบอยู่มือขวาผ่าน vanilla `ItemInHandLayer` |
| Animation | idle, walk (`applyWalk`), `attack.slash_1` เล่นได้ |
| ขนาดดาบ | โมเดล `nichirin_sword` เดิมที่ scale 1 ยาว ~2.2 block (1.2 เท่าความสูงตัว) ใหญ่เกิน → ลด thirdperson scale เหลือ **0.5 โดยหมุนรอบ grip** ได้ ~1.1 block ดูพอดีมือ (ค่า `[4,3.25,-2]`/`[-4,3.25,-9.75]` จาก `tools/scale_sword_display.py`) ค่าสุดท้ายจะลงใน `WeaponProfile` ตอน P2 |
| แขนขาด | ซ่อนแขนแล้วโชว์ stump บน body ได้ทั้งแขนเดียว/สองแขน |
| ต้องแก้ | spike ทดสอบตัดแขนขวา (มือหลัก) แล้วดาบลอย → Tin ตัดสิน: **แขนหลักขาดไม่ได้** ขาดได้แค่แขน OFF (8A.1) ไอเท็มช่อง OFF หลุดตก จึงไม่มีกรณีนี้ |

กติกาเพิ่มจาก P0:
- stump ของแขนอยู่บน **`body` ที่ไหล่** (ไม่ใช่ child ของแขน เพราะแขนถูกซ่อน) · texel สงวนสำหรับ stump: (52..64, 16..24) บน texture 64×64
- จุดถือ: `ItemInHandLayer` วางมือที่ pivot แขน + (1 px ออกด้านนอก, 10 px ลง, 2 px ไปหน้า) → ตรงกับ `hold_r`/`hold_l` ด้านบน
- แผน foundation ของอีก thread บอกให้เลือก GeckoLib vs custom หลังทำ prototype เล็ก ๆ: P0 นี้คือ prototype นั้น ผล = custom loader; และให้แยก source `.bbmodel`, held transform และ hitbox ของอาวุธออกจาก visual → ตรงกับ `WeaponProfile` (7) ไม่ขัดกัน

---

## 11. คำถามค้าง (เปลี่ยน default ได้ทุกข้อ)

**ตัดสินแล้ว (Tin, 2026-12-01):** (1) ~~GeckoLib~~ → loader ของเราเอง (หลัง P0) สำหรับ NPC/ปีศาจ, vanilla สำหรับ prop · (2) ท่าผู้เล่น = วิธีที่ดีที่สุดตามที่ฉันเลือก (Pose Layer เอง, 6.7) และมีระบบตัดแขน/คอ (8A) · (3) สัดส่วนตาม default (4 หัว vanilla) · (4) รายชื่อ NPC รอบแรก: ยังไม่ต้อง · (5) Blockbench เป็นเครื่องมือหลัก เก็บ `.bbmodel` ใน repo · (6) ดาบคู่ = ไอเท็มเดียวแสดงสองเล่ม

**ยังเปิดอยู่ (ตัวเลือกที่ใช้ไปก่อน = default):**
| # | คำถาม | Default ที่ใช้ |
|---|---|---|
| A | ผู้เล่นต้อง draw/sheathe ดาบไหม หรือถือเสมอ | ถือเสมอ (ไม่บังคับ) |
| B | Slim arm (3 px) ต้องรองรับไหม | ไม่ (wide เท่านั้น ตามสกิน Rengoku/Akaza) |
| C | ป้ายในจอตัวละคร: Main/Off หรือ Left/Right | Main/Off + ไอคอนมือ |
| H | ระดับความรุนแรงที่ต้องการ (`stylized` voxel / `full`) | `stylized` |
| — | ไม่มีคำถามค้างบล็อกงาน | — |

**Sever Event ยืนยันแล้ว (Tin, 2026-12-01 10:51Z):** J = แข่งกดปุ่มคีย์บอร์ดรัวให้ไวที่สุด (ปุ่มเดียวกัน ตั้งค่าได้ default Space) · K ≈ 4–5 s (mash 1.5–2.5 s) · L = เสมอผู้ถูกตีชนะ + stat ช่วยเล็กน้อย · M = ผู้ถูกตีชนะแล้วแขนไม่ขาด + ผู้โจมตีสะดุดสั้น ๆ · N = ปิดสำหรับผู้เล่นก่อน เปิดด้วย `sever_event.players=on`

**ตัดสินเพิ่มแล้ว (Tin, 2026-12-01 10:48Z):**
- D: ปิดตัดแขนผู้เล่นไว้ก่อน (config) ภายหลังใช้ผ่าน Sever Event (8B)
- E: **คนไม่มีคอขาด มีแค่แขนขาด แขนไม่งอกจนกว่าตายเกิดใหม่; อสูรแขนขาด+คอขาด คอขาด = ตาย แขนฟื้นตามแรงค์; อสูรตายคอขาด 100%**
- F: ไม่ล็อกตามชนิดดาบ ดาบใดก็ได้ผลเท่ากัน (ถือเป็น Nichirin อยู่แล้ว)
- G: เห็นด้วยกับ default (respawn/คำสั่ง OP; คนไม่มีวิธีรักษาอื่นในรุ่นนี้)
- I: ล็อกช่อง OFF ตอนถือดาบคู่ ตามแผน (8.3)

---

## 12. ความเสี่ยง

| ความเสี่ยง | ผลกระทบ | วิธีลด |
|---|---|---|
| ~~GeckoLib ไม่เข้ากับ 1.21.10~~ ปิดแล้ว: ใช้ loader เอง ไม่มี dependency เพิ่ม | — | — |
| ระบบท่าผู้เล่น (mixin `HumanoidModel/PlayerModel.setupAnim`) ชน mod animation อื่น | ท่าทับกัน | mixin ที่ TAIL อย่างเดียว, vanilla ชนะตอนว่ายน้ำ/elytra/ขี่/ใช้ไอเท็ม |
| Render API เปลี่ยนตามเวอร์ชัน MC (render state, GUI) | โค้ด renderer พังตอนอัปเกรด | แยก renderer ใน `client/entity/`; อย่าใช้ API ภายในที่ไม่จำเป็น |
| ขนาดดาบ/ท่าถือผิดสัดส่วน | ดูผิดปกติ ตีไม่เข้าจังหวะ | วัดใน P0, ล็อกค่าใน `WeaponProfile` |
| Hit frame ไม่ตรงดาเมจ server | ผู้เล่นรู้สึกว่าตีไม่โดน | ค่า delay อยู่ใน data เดียว, ทดสอบด้วย dummy |
| ขัดงาน thread อื่น (จอตัวละคร, VFX น้ำ) | แก้ไฟล์ทับ | แผนนี้ไม่แก้ `CharacterBookScreen`, `WaterForms`, `WaterRibbonRenderer`; P2/P4 ต้องตกลง Quest ก่อน |
| Loom ต้องการ JVM 25 (ตาม Status ล่าสุด) ยังไม่ยืนยัน | build spike ไม่ได้ | ยืนยันก่อน P0 |
| Cube budget เกินในโมเดลที่มีอยู่ (Dual Cleavers 72) | เฟรมตก/ดูรก | ลด/รวม element ก่อนนำเข้า (ดาบคู่ไอเท็มเดียวแยกเป็น `_main`/`_off` ได้ ≤ 64 ต่อเล่ม) |
| ไอเท็มเดียวสองเล่ม: เล่มที่สองวาดเองใน layer, vanilla ไม่รองรับ | ท่าถือเล่มที่สองเพี้ยน/ไม่ตรงท่า, First person ไม่เห็นเล่มที่สอง | ตรวจใน P2; ใช้ anchor เป็นหลัก; ทำ asset `fp_*` แยก |
| ช่อง OFF ถูกล็อกขณะถือดาบคู่ | ผู้เล่นงงหรือ exploit (ใส่ของใน OFF ข้ามการล็อก) | ตรวจทั้ง server และ UI; แจ้ง thread จอตัวละคร |
| ระบบตัดแขน/คอ: เนื้อหารุนแรงและ PvP griefing | ผู้เล่นไม่สบายใจ, ติดสถานะถาวร | `gore.level` เริ่มที่ `stylized`, ผู้เล่นปิดเป็น default, มีทางกลับ/คำสั่ง OP |
| Mixin/Layer แก้ player model ชนกับ mod อื่น (Pose Layer, ซ่อน bone) | render พัง | mixin แคบ, `"client"` env เท่านั้น, ทดสอบกับ Fabric API อย่างเดียวก่อน |
| อสูรตายคอขาด 100% ไม่เกี่ยวกับ HP/ดาเมจ (ไม่ได้ทำให้ตายง่ายขึ้น แค่เป็นท่าตายเสมอ) | ภาพตายซ้ำซาก | มี variation ของ `death.decapitate` (ทิศ/ความเร็วหัวหลุด) |
| Sever Event ล็อกกล้อง/ input ผู้เล่น | รู้สึกถูกยึดการควบคุม, lag ทำให้ไม่แฟร์ | ใช้ tick server, เวลาสั้น, config ย่อฉาก, ผู้เล่นปิดเป็น default (8B.4) |
| บอสอสูรแขนขาดทำให้ balance เสีย | บอสอ่อนเกินไป | แฟลก `sever_immune` ต่อ entity + คูลดาวน์ของอีเวนต์ |

---

## 13. สิ่งที่ต้องเปลี่ยนในโค้ดเดิม (สรุป)

| ไฟล์/ส่วน | การเปลี่ยน | Phase |
|---|---|---|
| `build.gradle` / `gradle.properties` | ~~เพิ่ม GeckoLib~~ ไม่ต้องแก้ (loader เอง) | — |
| `anim/*`, `client/anim/*`, `kimetsu-anim*.mixins.json`, `rigs/player/*.bbmodel` | **ทำแล้ว (2026-12-01)**: ระบบท่าผู้เล่น 26 ท่า + sync server; คู่มือ `docs/animation/ANIMATION_GUIDE.md` | P4 (ส่วนผู้เล่น) |
| `KIMETSUETERNALNIGHTClient` | ลงทะเบียน renderer ใหม่ผ่านคลาสแยก (ไม่ยัด logic) | P3 |
| `dummy/*` (server+client) | **ไม่แก้**; บันทึกว่าเป็น Prop 2.0 block | — |
| `KIMETSUItems` | เพิ่มไอเท็มตามเดิม; โหลด `WeaponProfile` ตอน data reload | P2 |
| `models/item/nichirin_sword.json` | เพิ่ม `__grip`, ตรวจ display/สเกล | P2 |
| `network/UseFormPayload`, `FormCooldownPayload` | เพิ่ม `animId` (หรือ payload ใหม่) | P4 |
| `ability/water/WaterForms`, `AbilityScheduler` | ผูก animation id + hit-delay จาก data | P4 (ต้องตกลงกับ thread VFX น้ำ) |
| `CharacterBookScreen` | **ไม่แก้ใน plan นี้**; แจ้งผล 8.4 ให้ thread จอตัวละครตัดสิน (รวมช่อง OFF ล็อกตอนถือดาบคู่) | — |
| `combat/HitShape`, `BreathDamage` | เพิ่มจุดตัดสิน `can_sever` + เลือกแขน/คอ จาก data | P6 |
| ข้อมูลผู้เล่น/entity | `limbMask` (Fabric Data Attachment) + payload sync | P6 |
| `docs/VFX_STYLE_GUIDE.md` | เพิ่ม palette เลือด 5 สี (ตอนทำจริง ต้องตกลงกับ thread VFX) | P6 |

---

## 14. ภาคผนวก: ชื่อและโฟลเดอร์ที่เสนอ

```
design/models/<id>/<id>.bbmodel      ต้นฉบับ
docs/models/<id>.md                  สเปกต่อโมเดลที่ไม่ใช่มาตรฐาน
assets/kimetsu-eternal-night/textures/entity/<id>.png
assets/kimetsu-eternal-night/textures/item/<id>.png
assets/kimetsu-eternal-night/models/item/<id>.json
data/kimetsu-eternal-night/weapons/<id>.json     WeaponProfile
src/client/java/.../client/entity/               renderer + model ของ NPC
src/main/java/.../npc/                           entity + data (ฝั่ง server)
tools/model-lint/                                สคริปต์ตรวจ (P1)
```

ที่มา: ตัวเลขทั้งหมดในหัวข้อ 1 ตรวจจากไฟล์ใน `D:\Project\KIMETSU` และ `D:\Project\Model` วันที่ 2026-12-01 (อ่านไฟล์เท่านั้น ไม่ได้รัน build/game) ส่วนที่ระบุว่า "ยังไม่ยืนยัน" ต้องเช็กใน P0
