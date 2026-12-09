# KIMETSU Repository Audit (Phase 0)

วันที่: 2026-12-01 (ตรวจไฟล์จริงใน `D:\Project\KIMETSU` + รันคำสั่งจริง)
ขอบเขต: อ่านอย่างเดียว ไม่แก้โค้ด · แทนที่ `AUDIT_REPORT.md` (snapshot 2026-11-28 ซึ่งล้าสมัยแล้ว ไม่ได้ลบ)

## 1. สรุปสั้น

| เรื่อง | สถานะจริง |
|---|---|
| Build | `gradlew.bat build` **ผ่าน** 2026-12-01 ~11:25Z ด้วย Temurin 25.0.5.1, Loom 1.19.6 (6 s) |
| Tests | **ไม่มี** `src/test` → `:test NO-SOURCE` ไม่มี unit test เลย |
| Git | branch `main`, 3 commits (`Initial commit`, `Start`, `teamselect`) · งานเกือบทั้งหมดของวันนี้ **ยังไม่ commit** (347 untracked) |
| Git hygiene | **338 ไฟล์ที่ track อยู่ 294 ไฟล์คือ `.gradle/`, `build/`, `run/`** `.gitignore` ไม่กันโฟลเดอร์เหล่านี้ (เป็นงานของ thread AI Setup) |
| Content จริง | Faction picker, Character Book (I), Level/Stat 1-99, Water Breathing 11 forms + pixel VFX, Training Dummy, Nichirin sword 1 แบบ |
| ยังไม่มี | Demon skill / Blood Art, stamina จริง, status effect, data-driven content, เสียง custom, GeckoLib, DB, test |

## 2. เวอร์ชันจริง

| รายการ | ค่า | แหล่ง |
|---|---|---|
| Minecraft | 1.21.10 | `gradle.properties` |
| Mappings | **Mojang official (mojmap)** | `build.gradle` `loom.officialMojangMappings()` |
| Fabric Loader | 0.20.1 | `gradle.properties` |
| Fabric API | 0.138.4+1.21.10 | `gradle.properties` |
| Loom plugin | `net.fabricmc.fabric-loom-remap` 1.19-SNAPSHOT → 1.19.6 | build output |
| Gradle | 9.8.2 | wrapper |
| Java target | 21 (`options.release = 21`) | `build.gradle` |
| Gradle JVM | ต้อง 25 (เครื่องนี้ default = 25.0.5.1) · CI ใช้ 25 microsoft | `java -version`, `.github/workflows/build.yml` |
| Dependencies | Fabric API อย่างเดียว ไม่มี lib อื่น | `build.gradle` |
| Run config เพิ่ม | `runVfx` (quickPlay `TESTMOD_`, `-Dkimetsu.vfxcapture`) | `build.gradle` (ไฟล์นี้ M ยังไม่ commit) |

## 3. ID และ namespace

| รายการ | ค่าจริง | Roadmap บอก |
|---|---|---|
| mod id | `kimetsu-eternal-night` (`fabric.mod.json`, `MOD_ID`, Loom `mods{}`, `settings.gradle`) | `kimetsu` ⚠️ ขัด |
| package | `com.kimetsu.eternalnight` | ตรง |
| entrypoints | main `KIMETSUETERNALNIGHT`, client `client.KIMETSUETERNALNIGHTClient` (split source sets) | — |
| asset namespace | **2 อัน**: `kimetsu-eternal-night` (items, lang, models, entity tex, payload ids) และ `kimetsu` (particles, particle textures, item tag `kimetsu:swords`, keybind category) | ID แบบ `kimetsu:...` |
| lang ซ้ำ | `assets/kimetsu/lang/en_us.json` (เก่า มี `form_wheel` ที่ถูกลบแล้ว) และ `assets/kimetsu-eternal-night/lang/en_us.json` (ใช้จริง) | — |
| `fabric.mod.json` | description/authors/contact ยังเป็น template, license `CC0-1.0` | — |

## 4. ระบบที่มีจริง

| ระบบ | ไฟล์หลัก | สิ่งที่ทำได้ | หมายเหตุ/ความเสี่ยง |
|---|---|---|---|
| Character + persistence | `character/CharacterProfile`, `CharacterStorage`, `Faction` | 1 ตัวละคร/UUID, เก็บ `world/data/kimetsu/characters.json` (Gson, เขียน tmp แล้ว atomic move) | ไม่มี `schema_version`, ไม่มี backup ก่อนเขียน, static mutable map, I/O บน server thread ทุก save, `normalize()` แก้ข้อมูลเงียบ ๆ |
| Faction | `Faction` enum | HUMAN 3 lives rank `MIZUNOTO` · DEMON 2 lives `UNRANKED` | ⚠️ Roadmap §1.2: HUMAN เริ่ม `UNRANKED` ได้ MIZUNOTO หลัง Final Selection |
| Faction picker | `client/screen/FactionSelectionScreen`, `ChooseFactionPayload`, `/kimetsu select` | เลือกฝั่ง server ตรวจซ้ำ/ค่าผิด | preview ใช้สกิน Rengoku/Akaza (IP, ดู §7) |
| Level/Stat | `progression/*` (`Progression`, `StatBalance`, `StatType`, 3 payloads) | Lv 1-99, 5 stats, 3 pt/level, soft cap 100 / hard 150, XP จากฆ่า mob/ผู้เล่น, `/kimetsu xp` (OP), แปลงเป็น vanilla attributes | ค่าทั้งหมด hardcode ใน `StatBalance` (ไฟล์เดียว ดี) แต่เป็น Java constant ไม่ใช่ config; XP curve เป็น placeholder |
| Character Book UI (I) | `client/book/CharacterBookScreen` (49 KB), `client/ui/TaishoUi`, mixins `OpenBookMixin`, `BookSlotHighlightMixin`, `SlotAccessor` | แทน inventory survival, แท็บ Inventory/Stats/Skills, rebind ปุ่มสกิล, ธีมตามฝั่ง | `CharacterBookScreen` ใหญ่ก้อนเดียว; สีบางส่วน hardcode ในไฟล์นี้แทน `TaishoUi` |
| Skill input | `SkillBindings`, `HotbarKeyMixin`, `SkillHotbarOverlay`, `ClientSkillMode` | กดเลขใช้ท่าทันที | `FormWheelScreen` ถูกลบจาก source แล้ว แต่ `.class` เก่ายังอยู่ใน `build/` |
| Water Breathing | `ability/AbilityHandler`, `AbilityScheduler`, `BreathForm`, `ability/water/WaterForms` (23 KB), `player/FormCooldowns` | 11 forms, server ตรวจดาบ/ฝั่ง/cooldown, multi-hit ผ่าน scheduler | damage/cooldown/radius hardcode ใน `WaterForms`; **ไม่ใช้สูตร `StatBalance.breathingPower`**; `isAllowedFaction` คืน true เมื่อไม่มีตัวละครหรือ I/O error (fail-open); ไม่มี stamina cost; `FormCooldowns` ไม่ persist; `AbilityRegistry` ไม่ถูกใช้ |
| Combat | `combat/HitShape`, `CombatShapes`, `BreathDamage` | arc/sector/sphere hit, `invulnerableTime=0` แล้ว `hurtServer` | ไม่มี damage pipeline กลาง, ไม่มี PvP modifier/cap จริง |
| Water VFX | server `combat/WaterVfx` (30 KB) → `WaterRibbonPayload` → client `WaterRibbonRenderer` (40 KB) + `client/particle/WaterParticles` (36 KB), `particle/ModParticles` (12 types) | pixel voxel ribbon, cubes, shards, camera shake | ⚠️ server สร้างเรขาคณิตทุกเส้นและส่ง payload หลายอันต่อท่า + `sendParticles` (ไม่ใช่ semantic event); cull ที่ 80 block; 7 particle type ไม่ใช้แล้วแต่ยังลงทะเบียน |
| Training dummy | `dummy/*`, `client/dummy/*` | ตีแล้วเลขลอย, DPS, ไม่ตาย, `/kimetsu dummy` | ใช้ vanilla `EntityModel`, สูง 2.0 block (prop) |
| Networking | `network/KimetsuNetworking` + `progression/` payloads | C2S: choose_faction, use_form, allocate_stats, request_profile · S2C: open_faction_screen, form_cooldown, camera_shake, water_ribbon, profile_sync | ไม่มี rate limit, ไม่มี version ใน payload |
| Items | `item/KIMETSUItems` | `nichirin_sword` (base dmg 2), `water_breathing_talisman`, `training_dummy` | `nichirin_standard_katana.bbmodel/.png` อยู่ใน assets แต่ไม่ลงทะเบียน |
| Dev tools | `DevAutoShot`, `VfxCapture`, run `vfx` | ถ่ายภาพอัตโนมัติ | dev code อยู่ใน client source set ที่ ship ไปกับ jar |
| Template leftovers | `ExampleMixin`, `ExampleClientMixin` | ไม่ทำอะไร | ลบได้ภายหลัง |

## 5. Assets

- Particle textures 30 ไฟล์ใน `assets/kimetsu/textures/particle/` (ใช้จริงตาม VFX guide ~14; ที่เหลือเลิกใช้แล้ว)
- Item: `nichirin_sword` (+ .bbmodel), `nichirin_standard_katana` (ไม่ใช้), `water_breathing_talisman`, `training_dummy`
- Entity: `training_dummy.png`, `showcase/rengoku.png`, `showcase/akaza.png`
- **เสียง: ไม่มี `sounds.json` หรือ `.ogg`** ใช้เสียง vanilla ทั้งหมด
- Design: `design/weapon-blueprints/` (7 แผ่น + `dimensions.csv`), `design/vfx-textures/generate_pixel_textures.html`, `design/vfx-backup-20261201*/` (สำเนาโค้ด/texture เก่า)
- นอก repo: `D:\Project\Model\Dual Cleavers.bbmodel`, `D:\Project\KIMETSU_UI_MOCKUPS`, `D:\Project\KIMETSU-spike`
- `backup/` ใน repo: `src_before_water_rework_20261201.tgz` + texture เก่า (ยังไม่ตัดสินว่าอยู่ใน Git ไหม)

## 6. เอกสารที่มี

| ไฟล์ | สถานะ |
|---|---|
| `README.md` | ยังเป็น template Fabric + วิธีใช้ faction picker (บอก Human = MIZUNOTO) |
| `AGENTS.md` (ในเครื่อง) | 1 บรรทัด: VFX ต้องตาม guide · ฉบับเต็ม + `Context/` มีแค่ในสำเนา project-files ยังไม่ลงเครื่อง |
| `AUDIT_REPORT.md` | snapshot 2026-11-28 ล้าสมัย (บอก build fail ซึ่งแก้แล้ว) |
| `docs/art/VFX_STYLE_GUIDE.md` | มาตรฐาน VFX ที่ใช้จริง (Water = reference); ย้ายจาก `docs/VFX_STYLE_GUIDE.md` (D-025) |
| `docs/MODEL_ANIMATION_FRAMEWORK_PLAN.md` | แผน model/animation ของ thread อื่น (อัปเดต 10:51Z) |

## 7. License / IP

- `LICENSE` = CC0 (template) และ `fabric.mod.json` = `CC0-1.0` → ยังไม่ได้ตั้งใจเลือก license ของโปรเจกต์ (OPEN)
- เนื้อหาเป็น fan content ของ Demon Slayer: ชื่อ Rengoku/Akaza (สกิน showcase), ชื่อท่าปราณวารี, blueprint ระบุชื่อตัวละคร → ต้อง IP review ก่อนเปิด public server (roadmap Phase 6)
- ไม่มี third-party asset ที่มี license metadata ในตอนนี้

## 8. ความต่างระหว่าง roadmap กับ repo (รายงาน ไม่ได้เลือกแทน)

| # | Roadmap | Repo / ที่ Tin สั่งในโปรเจกต์ | ต้องตัดสิน |
|---|---|---|---|
| C1 | mod id `kimetsu`, ID แบบ `kimetsu:ability/...` | mod id `kimetsu-eternal-night`; VFX ใช้ namespace `kimetsu` | เปลี่ยน mod id = เปลี่ยน payload id/registry/lang/save → กระทบใหญ่ |
| C2 | UI "Modern Cinematic RPG, dark, clean panels" | Tin สั่ง UI สไตล์อนิเมะยุคไทโช + สมุดวาดเอง (ทำแล้ว ผ่าน build) | ฉันถือว่าสิ่งที่ Tin สั่งในโปรเจกต์มาก่อน แต่ขอยืนยัน |
| C3 | HUMAN เริ่ม `UNRANKED` | code + README: HUMAN เริ่ม `MIZUNOTO` | rank เริ่มต้นของคน |
| C4 | VFX "คุม brightness ไม่บังจอ" | VFX guide: "Big. A form fills the screen" · Tin 10:19Z: "สกิลใหญ่ไป ไม่อยากให้รกจอ" | guide ต้องแก้ข้อ Big ให้ตรงคำสั่ง Tin |
| C5 | palette ธาตุ (เช่น Sound = gold/purple, Serpent = jade/teal) | VFX guide palette (Sound = pink, Serpent = purple) | palette ไหนเป็นตัวจริง |
| C6 | Server ส่ง semantic event ไม่ส่งรายอนุภาค | `WaterVfx` คำนวณเส้นบน server แล้วส่ง `WaterRibbonPayload` หลายอัน/ท่า + `sendParticles` | ย้ายเรขาคณิตไป client (ต้องคุยกับเจ้าของ water VFX) |
| C7 | balance อยู่ใน config/data | `StatBalance` = Java constant; `WaterForms` hardcode damage | ย้ายเมื่อทำ vertical slice |
| C8 | Stat.txt ตัวเลขเป็น PROPOSED | `StatBalance` บอกว่าเป็น "v0.1 from Stat.txt" และใช้งานจริงแล้ว | ตัวเลขยังไม่ล็อก |
| C9 | "VFX Style Guide ยังไม่ละเอียดพอ" | มี guide ละเอียดแล้วสำหรับ Water | ใช้ของเดิมเป็นฐาน |
| C10 | Weapon set 1.0 = 4 แบบ | blueprint มี 7 แบบ; repo มีดาบ 1 แบบ | ขอบเขตอาวุธรอบแรก |
| C11 | Roadmap ไม่พูดเรื่องตัดแขน | Tin ยืนยัน limb severing (คน: แขน · อสูร: แขน+คอ) ในแผน model | เพิ่มใน scope แล้ว |
| C12 | Docs ต้องมี `KIMETSU_MASTER_CONCEPT_AND_AI_AGENT_PROMPT.md` | ไม่พบไฟล์นี้ในเครื่องหรือ project | ขอไฟล์ |

## 9. Risk สำคัญ (เรียงตามผลกระทบ)

1. งานทั้งวันยังไม่ commit + build/run ถูก track → เสียงานได้ง่าย, diff อ่านไม่ออก
2. ไม่มี test เลย → แก้สูตร/บันทึกข้อมูลแล้วไม่รู้ว่าพัง
3. Save ไม่มี schema version/backup → อัปเดตแล้วข้อมูลตัวละครเสี่ยง
4. VFX ส่ง geometry จาก server → bandwidth สูงเมื่อคนเยอะ (เป้า 200 คน)
5. Fail-open faction check → ถ้าอ่านไฟล์พัง อสูรใช้ปราณได้
6. Balance กระจายระหว่าง `StatBalance` กับ `WaterForms` → แก้ไม่ครบ

## 10. คำสั่งที่รันจริง (2026-12-01)

- `git branch --show-current` → `main`; `git log --oneline -5` → 3 commits; `git status --short` → modified+deleted ใน `.gradle/ build/ run/`, 347 untracked
- `java -version` → Temurin 25.0.5.1
- `.\gradlew.bat build` → BUILD SUCCESSFUL in 6s, `:test NO-SOURCE`
- ไม่ได้รัน `runClient` ในรอบนี้ (ผลในเกมอ้างจาก thread อื่น ไม่ใช่ผลตรวจของฉัน)
