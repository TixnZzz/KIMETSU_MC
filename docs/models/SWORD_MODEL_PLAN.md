# แผนโมเดลดาบ (Blockbench)

สถานะ: **แผน + katana เล่มแรกทำแล้ว (2026-12-02) ด้วยค่าแนะนำใน §9; ชุดสีใช้ texture ต่อสีตามข้อ 4 ทาง A; ไม่แก้โค้ด** ดู `design/models/nichirin_katana/NOTES.md` · วันที่: 2026-12-01 · Quest: Q-20261201-sword-model-plan
เอกสารนี้ **ต่อยอด** [../MODEL_ANIMATION_FRAMEWORK_PLAN.md](../MODEL_ANIMATION_FRAMEWORK_PLAN.md) (เรียกว่า "แผนหลัก") ไม่ซ้ำกฎเดิม ที่ไหนแผนหลักตอบแล้วจะลิงก์ไปเลย
ป้ายในเอกสาร: **[ยืนยัน]** = มีในไฟล์/การตัดสินใจจริง · **[เสนอ]** = ฉันเสนอ รอคุณรับ · **[ถาม]** = ดู §9

---

## 1. ทำได้ไหม และต้องการอะไร

ทำได้ ดาบใน Minecraft เป็น item model (Java Block) ที่ Blockbench สร้างได้ตรง ๆ และโปรเจกต์มีของจริงอยู่แล้ว (`nichirin_sword`, 40 element) **[ยืนยัน]**
ส่วนนี้ "วางแผน" ไม่ลงมือ เพราะ D-019 (foundation ก่อน ยังไม่เพิ่มอาวุธใหม่) และ O-06 (ชุดอาวุธ 1.0 ยัง skip) **[ยืนยัน]**
ดังนั้นงานแรกที่เสนอคือ **ทำ nichirin katana ให้ตรงมาตรฐาน** (ไม่ใช่ทำอาวุธใหม่) ที่เหลือเป็นคิวรอ

## 2. รายการดาบ

| # | ดาบ | บทบาท | blueprint (design/weapon-blueprints) | สถานะ |
|---|---|---|---|---|
| 1 | **Standard Nichirin Katana** (`nichirin_sword`) | ดาบฐานของมนุษย์ ดาเมจเท่ากันทุกเล่ม (D-006) | แผ่น 01: รวม 950 / ใบ 700 / ด้าม 225 / ฝัก 745 mm | **ทำก่อน** (มีของเดิม ปรับให้ตรงมาตรฐาน) **[เสนอ]** |
| 2 | Stinger Katana | thrust | 02: 1130 / 880 / 226 mm | คิวรอ |
| 3 | Dual Serrated | คู่ (D-015 ไอเท็มเดียวสองเล่ม) | 03: 935 / 675 / 235 mm | คิวรอ |
| 4 | Dual Cleavers | คู่ + โซ่ (ไฟล์ `D:\Project\Model\Dual Cleavers.bbmodel` 72 element เกิน budget 64/เล่ม) | 04: 1110 / 625 / 425 mm | คิวรอ |
| 5 | Whip Katana | ยืดหยุ่น | 05: 1610 / 1350 mm | คิวรอ (rigid เท่านั้น แผนหลัก §6.7) |
| 6 | Twisted Katana | โค้ง S | 06: 960 / 700 mm | คิวรอ |
| 7 | Axe + Flail | โซ่ | 07: 2670 mm | คิวรอ (เกิน M ปกติ ต้องตัดสินแยก) |

- ชุดที่เข้า 1.0 ยังไม่ตัดสิน: ใน `SCOPE_AND_NON_GOALS` เขียน "weapons per O-06" และ O-06 ถาม "roadmap 4 ชิ้น หรือ blueprint 7" แต่ฉัน **หารายชื่อ 4 ชิ้นใน ROADMAP.md ไม่เจอ** → ถามข้อ 1
- ชื่อไฟล์ใช้ชื่อกลาง ไม่ใช้ชื่อตัวละครคาโนน (ASSET_NAMING, O-08) เช่น `stinger_katana` ไม่ใช่ `shinobu_*` **[ยืนยัน]**

## 3. ขนาดและสัดส่วนต่อผู้เล่น

ข้อเท็จจริง (วัดจากไฟล์ปัจจุบัน):
- ผู้เล่น 1.8 block; 1 หน่วย Blockbench = 1/16 block = 62.5 mm (blueprint README) **[ยืนยัน]**
- blueprint katana 950 mm = **15.2 หน่วย** (ใบ 11.2, ด้าม 3.6)
- โมเดล `nichirin_sword` ตอนนี้สูง −6..29 = **35 หน่วย = 2.19 block** → ใหญ่กว่า blueprint ~2.3 เท่า (นี่คือเหตุผลที่ "ใหญ่เกินตัว") **[ยืนยัน]**
- P0 ลดโดย display scale 0.5 หมุนรอบ grip ได้ ~1.1 block "พอดีมือ" (แผนหลัก §10.1) **[ยืนยัน]**
- แต่ `models/item/nichirin_sword.json` ตอนนี้ **ไม่มี `scale` ใน `thirdperson_*`** (translation `[8,8.75,-6]` ไม่มีสเกล) → ไม่รู้ว่าค่าครึ่งถูกใส่ที่ไหน (อาจอยู่ในโค้ด `ItemInHandLayerAnimMixin`) **ยังไม่ยืนยัน ต้องตรวจก่อนทำ** (§8.1 ข้อ 1)

ข้อเสนอ **[เสนอ]**:
| รายการ | ค่า | เหตุผล |
|---|---|---|
| ความยาวในมือ (ปลายใบถึงท้ายด้าม) | **≈ 1.0 block** (blueprint 0.95) | ตรงกับ P0 และ blueprint |
| วิธีให้ได้ | ทำโมเดล 2× (≈ 30–35 หน่วย) แล้ว display scale **0.5** | เก็บรายละเอียดเดิม 40 element ไม่ต้องรีโมเดล ทุกอาวุธใช้กฎเดียว "author 2×, ถือ 0.5" |
| ใบ : ด้าม | ตาม blueprint ≈ 3.1 : 1 (700 : 225) | |
| ดาบอื่น | คูณจาก mm ใน `dimensions.csv` ÷ 62.5 × 2 แล้วถือ 0.5 | ได้ขนาดสัมพัทธ์ถูกโดยไม่ต้องเดา |
| เพดาน | ยาวสุดในมือ ≤ 1.3 block (ยกเว้น whip/axe ตัดสินแยก) | ไม่เกินตัวผู้เล่นมากเกินไป |
| ขอบ Java Block | element ต้องอยู่ในช่วง −16..32 | แผนหลัก §7.5 (ดาบ 2× ตอนนี้ −6..29 ผ่าน) |

hitbox/ระยะโจมตี **ไม่ผูกกับขนาดภาพ** (แผนหลัก §2.3, `docs/combat/HITBOX_STANDARD.md`) → ขยายดาบ ไม่ได้เพิ่ม reach

## 4. Pivot และจุดจับมือ

กฎเดิมในแผนหลัก §3, §7.2 ใช้ต่อ ไม่คัดลอก สิ่งที่เติม:
- element ว่างชื่อ `__grip` ที่กลางด้ามจุดที่ฝ่ามือกำ ปลายดาบชี้ **+Y** (กฎใน แผนหลัก §7.2) แต่ **ไฟล์ปัจจุบันไม่มี `__grip`** (ตรวจชื่อ element ทั้ง 40 ตัวแล้ว) **[ยืนยัน]** → งานโมเดลต้องเพิ่ม
- วาง `__grip` โดยเทียบกับ `hold_r` ของ rig (ฝ่ามืออยู่ ~1 px ออกนอก, 10 px ลง, 2 px หน้า จาก pivot แขน; แผนหลัก §10.1) และ solver `tools/anim/katana.py` ที่ถือว่ามือขวาอยู่ที่ tsuba มือซ้ายอยู่ท้ายด้าม → ตำแหน่งมือบนด้าม **ต้องวัดในเกม** ไม่เดาเลข
- origin (0,0,0) ของโมเดลวางที่ `__grip` เพื่อให้ scale 0.5 หมุนรอบมือพอดี **[เสนอ]**
- display: ทำ `thirdperson_righthand` เป็นต้นฉบับ แล้ว mirror ซ้ายด้วยกฎ rotY ±, X กลับ (แผนหลัก §8.2); คมดาบไม่สมมาตร → `mirror_left: custom`
- `WeaponProfile` (grip, sheath) เป็นของ P2 ในแผนหลัก §7.1 **ยังไม่ทำ** ตอนนี้เก็บค่าที่วัดไว้ใน `design/models/<id>/NOTES.md`

## 5. Texture, ขนาด, พาเลตต์

กฎกลางอยู่แผนหลัก §5 (nearest, ≤16 สี/asset, ขอบมืดไม่ดำสนิท, ขอบ navy `#0C1640` สำหรับน้ำ) ปัญหาที่พบในของจริง:
- `nichirin_sword.png` = 128×128 มี **573 สี** (เนื้อเหล็ก `#777F8A` กินพื้นที่ ~14,689 px) → **เกินกฎ ≤16 สี** **[ยืนยัน]**

ข้อเสนอ **[เสนอ]**:
| หัวข้อ | ค่า |
|---|---|
| ขนาด | **64×64** ต่อดาบหนึ่งเล่ม (ดาบคู่: 64×64 ต่อเล่ม + โมเดลรวมสำหรับ gui) |
| จำนวนสี | ≤ 24 รวมทุกวัสดุ: ใบ 5 สี (Core/Light/Mid/Dark/Outline), ด้ามพัน 4, tsuba/habaki โลหะ 4, ลาย/menuki 3, ฝัก 4, เผื่อ 4 |
| ขอบ | ใบมีขอบ Outline เข้มกว่า Mid ของวัสดุนั้น ห้าม `#000000` |
| ไม่ใช้ | gradient นุ่ม, noise, ความโปร่งใสครึ่ง |
| ที่เก็บ | `assets/kimetsu-eternal-night/textures/item/<id>.png` (namespace `kimetsu-eternal-night` ตาม ASSET_NAMING) |

### สีใบดาบตามลมหายใจ
Nichirin เปลี่ยนสีตามลมหายใจ (แผนหลัก §5 ยกเป็นข้อยกเว้นที่ตั้งใจ) ใช้ **ramp เดียวกับ VFX guide** เพื่อให้ใบดาบกับรอยฟันสีเดียวกัน (ตาราง VFX_STYLE_GUIDE §2) **[เสนอ]**:

| ลมหายใจ | Core | Light | Mid | Dark | Outline | สถานะพาเลตต์ |
|---|---|---|---|---|---|---|
| Water | `#FFFFFF` | `#CDF2FF` | `#5AC8FA` | `#1E64DC` | `#0C1640` | **live, approved** |
| Flame | `#FFFDF0` | `#FFE27A` | `#FF9A1F` | `#D8380E` | `#3A0A05` | proposed |
| Thunder | `#FFFFF4` | `#FFF59A` | `#FFD91A` | `#E09A00` | `#3A2400` | proposed |
| Wind | `#FFFFFF` | `#E2FFF2` | `#8CF0C4` | `#2FB884` | `#0A3A2A` | proposed |
| Stone | `#F4EFE6` | `#D6CBB8` | `#A89478` | `#6E5A44` | `#241A12` | proposed |
| อื่น ๆ (Sound, Insect, Mist, Love, Serpent, Moon, Sun) | ตาม VFX guide | | | | | proposed |

- **ดาบกลาง (ยังไม่เลือกลมหายใจ)** = ramp เทาเหล็ก (ใช้ `#777F8A` เดิมเป็น Mid) **[เสนอ]**
- วิธีทำให้สีเปลี่ยนได้ มี 2 ทาง **[ถาม ข้อ 4]**
  - **A (แนะนำ): texture ต่อสี** `nichirin_blade_<breath>.png` สลับด้วย item model definition ตาม component (เช่น `custom_model_data`) ได้ ramp ที่ปรับเฉดมือถูกต้องตาม pixel-art
  - B: ใบเป็นเทา + `tintindex` + tint ฝั่ง item definition ไฟล์เดียวจบ แต่ tint คูณสี → เฉดและขอบมืดอาจเพี้ยน ต้องลองดู
  - ทั้งสองทางต้อง **ลองจริงใน 1.21.10 ก่อนล็อก** (ยังไม่ได้ทดสอบ)
- ส่วนนอกใบ (ด้าม, tsuba, ฝัก) ไม่เปลี่ยนสี ยกเว้นลวดลายที่ตั้งใจ

## 6. ชื่อไฟล์และโฟลเดอร์

ตามแผนหลัก §14 และ ASSET_NAMING (lower_snake, ASCII, ไม่มีเลขเวอร์ชัน) **[ยืนยัน]**

```
design/models/nichirin_katana/nichirin_katana.bbmodel     ต้นฉบับ (ย้ายจาก assets/.../blockbench/ ตอนทำจริง)
design/models/nichirin_katana/NOTES.md                    ค่า grip, scale ที่วัดได้
design/models/nichirin_katana/preview/                    front/side/back/top + ในเกม
assets/kimetsu-eternal-night/models/item/nichirin_sword.json   export (id ไอเท็มคงเดิม)
assets/kimetsu-eternal-night/textures/item/nichirin_blade_<breath>.png   (ทาง A)
assets/kimetsu-eternal-night/textures/item/nichirin_hilt.png             (ส่วนไม่เปลี่ยนสี ถ้าแยก)
```
- ชื่อ element: `<ส่วน>_<รายละเอียด>` เช่น `blade_segment_01`, `tsuka_wrap_front_02` (ที่ใช้อยู่แล้ว) + `__grip`
- ไอเท็ม id คง `nichirin_sword` เพื่อไม่ทำ save/คำสั่งเดิมพัง; ชื่อโมเดลต้นฉบับใช้ `nichirin_katana` **[เสนอ]**
- **ซ้ำซ้อนที่เจอ**: `blockbench/nichirin_sword.bbmodel` กับ `nichirin_standard_katana.bbmodel` (40 element ชื่อเหมือนกัน ต่างที่ bounds กว้าง ±2 / ±3 และ display) และ texture สองไฟล์สีเกือบเหมือนกัน → **ฉันไม่ลบ** (AGENTS.md ห้ามลบเอง) ถามข้อ 6
- ทุกชุดไฟล์ใหม่ลงแถวใน `design/ASSETS.md` (ASSET_NAMING "Metadata")
- ใช้ `templates/WEAPON_TEMPLATE.md` เป็นหน้าสเปกต่อดาบ

## 7. Blockbench และ MCP: ใช้ได้ไหมตอนนี้

ตรวจ 2026-12-01 จากเครื่อง Windows ของคุณ:
| เรื่อง | ผล |
|---|---|
| Blockbench desktop | **เปิดอยู่** (มีโปรเซส Blockbench) |
| สะพาน MCP | พอร์ต `127.0.0.1:8787` **ฟังอยู่และตอบ HTTP 200** |
| ตัว MCP server | ลงที่ `D:\Project\blockbench-mcp` (`dist/index.js`) ตั้งไว้ใน `~/.claude.json` ของ Claude Code บนเครื่องคุณ |
| เซสชันนี้ | **ไม่มี tool ของ Blockbench** (ค้นแล้วไม่เจอ) เพราะ MCP ถูกลงทะเบียนฝั่ง Claude Code ในเครื่อง ไม่ใช่ในเซสชันคลาวด์นี้ → **ฉันเรียก tool Blockbench จากที่นี่ไม่ได้** |
| `execute_script` | **ตรวจไม่ได้** ว่าปิดอยู่จริงไหม (ต้องเรียกถึงจะรู้) คุณบอกว่าปิดไว้ → ถือว่าปิด |

ผลต่อแผน: tool เฉพาะทางของ MCP ไม่ต้องใช้ `execute_script` และครอบคลุมงานโมเดลดาบเกือบทั้งหมด (จากรายการ tool ใน `blockbench-mcp/src/tools.ts`): `new_project` (รองรับ Java Block), `add_cube(s)`, `edit_element`, `set_cube_uv`, `create_texture`/`paint_*`, `get_palette`/`make_palette`, `measure_model`, `check_model`, `screenshot(_views)`, `export_project`, `save_project` **[ยืนยันจากรายชื่อใน source ยังไม่ได้ลองเรียก]**

เส้นทางทำงาน **[เสนอ ข้อ 5]**:
1. **ทาง A (แนะนำ): ทำงานจริงใน Claude Code บนเครื่องคุณ** ที่มี MCP ต่อ Blockbench อยู่แล้ว ใช้ tool เฉพาะทาง ไม่ต้องเปิด `execute_script`
2. **ทาง B: generator `.bbmodel`** สคริปต์ Python สร้างไฟล์ (มีแบบอย่าง: `design/weapon-blueprints/generate_blueprints.py` และ `tools/gen_spike_bbmodel.py` ใน spike) ข้อดี: ซ้ำได้ ขนาด/สีคำนวณจาก `dimensions.csv` ตรงตัวเลข ไม่พึ่ง GUI; ข้อเสีย: ต้องเขียนเครื่องมือ และต้องเปิดดูใน Blockbench อยู่ดี
3. **ทาง C: ปั้นมือใน Blockbench** ช้าแต่ไม่พึ่งอะไร
4. จุดที่ tool เฉพาะทางทำไม่ได้ (เช่น ใส่ `display` ครบ 8 context) → ใช้ generator หรือแก้ JSON ตรง ๆ แทน ถ้าจำเป็นจริงค่อยขอให้เปิด `execute_script` ชั่วคราว **ไม่ขอเปิดโดยไม่จำเป็น**

## 8. ขั้นตอนทำ (เมื่อคุณสั่งเริ่ม) และทดสอบในเกม

### 8.1 ก่อนลงมือ (ไม่แก้ของเดิม)
1. หาว่าครึ่งสเกลของ nichirin ถูกใส่ที่ไหน (ค้น `scale`/`nichirin` ใน `client/anim`, `ItemInHandLayerAnimMixin`) แล้วจดค่า
2. ถ่ายภาพอ้างอิงดาบปัจจุบันในเกม (harness `KANIM_SHOT` / `tools/anim/make_shot.py`) เทียบ 1.8 block
3. เปิด Quest ใหม่สำหรับงานโมเดล ตรวจ `Files:` ไม่ทับ (`level-book-ui` ครอบ `item/KIMETSUItems` และ `training_dummy*` ไม่ทับไฟล์ดาบ; `water-breathing-rework` ครอบ `backup/` และ `assets/kimetsu/`)

### 8.2 ใน Blockbench (ต่อดาบหนึ่งเล่ม)
1. ใหม่/เปิด `.bbmodel` format **Java Block/Item**, texture 64×64 nearest
2. โครง: origin ที่ `__grip` → tsuka → tsuba/habaki → ใบ (segment) → ฝักแยกกลุ่ม `saya` (ไว้ใช้ P2 sheath)
3. ใช้มิติ mm จาก `dimensions.csv` ÷ 62.5 × 2; element หมุนได้ที่ 22.5° เท่านั้น
4. ลง UV ต่อ face ให้ density คงที่ ไม่ยืด; วาด texture ด้วย ramp §5
5. ใส่ `display` ขวา + scale 0.5 หมุนรอบ grip; ซ้ายสร้างด้วย mirror
6. ตรวจ: element ≤ 64, ไม่มี z-fight, ไม่เกิน −16..32 (`check_model` / `measure_model`)
7. Export JSON ไป `assets/`, บันทึก `.bbmodel` ใน `design/models/`

### 8.3 ทดสอบในเกม — เกณฑ์ผ่าน
| ตรวจ | ผ่านเมื่อ |
|---|---|
| ขนาด | ยาวในมือ ≈ 1.0 block ไม่ใหญ่เกินตัวทั้ง 3rd/1st person |
| มือ | ด้ามอยู่ในกำปั้นขวาและซ้าย ไม่ทะลุแขน ใบไม่ชี้ผิดทิศ (ทดสอบกับท่า chudan/jodan ที่ solver ทำไว้) |
| ถนัดซ้าย | ตั้ง main arm ซ้ายแล้วคมดาบหันถูก |
| first person | ดาบพอดีจอ ไม่บังเป้า |
| gui / ground / fixed / head | ไอคอนอ่านออก ไม่ล้นช่อง |
| สีลมหายใจ | สลับ Water กับอีกสีที่มีพาเลตต์แล้วใบเปลี่ยนสี ขอบมืดยังอ่านออก |
| ผลข้างเคียง | รอยฟันน้ำ (`SlashVfx`) ยังตามปลายดาบจริง |
| build | `gradlew build` ผ่าน (ผล 32/32 เก่าใน Edit Log ไม่ใช้ยืนยัน ต้องรันใหม่) |

หยิบดาบ: `/give @s kimetsu-eternal-night:nichirin_sword` · ภาพ: `runClient` + harness ถ่ายภาพ ลง `design/models/<id>/preview/`

## 9. สรุปแยกประเภท และคำถามค้าง

**[ยืนยัน]** ดาบเดิมสูง 35 หน่วย (2.19 block) ใหญ่กว่า blueprint ~2.3× · ไม่มี `__grip` · texture 573 สี · มี .bbmodel สองไฟล์ซ้ำ · Blockbench เปิดและสะพาน 8787 ตอบ แต่เซสชันนี้ไม่มี tool ต่อ · กฎ grid/pivot/UV/budget อยู่แผนหลักแล้ว

**[เสนอ]** katana ทำก่อน · author 2× ถือ 0.5 (≈1.0 block) · texture 64×64 ≤24 สี · ใบสีตาม ramp VFX · origin ที่ `__grip` · ทำผ่าน Claude Code ในเครื่อง

**คำถาม** (ค่าแนะนำท้ายข้อ):
1. ชุดอาวุธ 1.0: 4 ชิ้นใน roadmap (ฉันหารายชื่อไม่เจอ ช่วยบอกว่าชิ้นไหน) หรือ blueprint 7? → **แนะนำ: ตอนนี้ทำแค่ katana เล่มเดียว ที่เหลือรอ O-06**
2. ความยาวดาบในมือ ≈1.0 block (ครึ่งของโมเดลเดิม) โอเคไหม? → **แนะนำ: โอเค**
3. texture 64×64 ≤24 สี แทน 128×128 573 สี (วาดใบใหม่ ไม่ย่อของเดิม) โอเคไหม? → **แนะนำ: โอเค**
4. สีใบ: ทาง A (texture ต่อสี) หรือ B (เทา + tint)? → **แนะนำ: A**
5. ทำงานโมเดลที่ไหน: Claude Code ในเครื่องที่ต่อ Blockbench MCP (ทาง A) หรือ generator (ทาง B)? → **แนะนำ: ทาง A ไม่ต้องเปิด `execute_script`**
6. `nichirin_standard_katana.bbmodel` และ texture ที่ซ้ำ จะทำอย่างไร? → **แนะนำ: ย้ายไป `backup/` ตอนเล่มใหม่เสร็จ ไม่ลบ**
7. ใส่ฝัก (saya) ในโมเดลเดียวกันไหม? → **แนะนำ: แยกไฟล์ ไว้ทำใน P2 (sheath/draw) ยังไม่ทำตอนนี้**
