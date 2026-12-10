# Edit Log — การแก้ไขล่าสุด

เขียนด้วย `tools/context/log-edit.py` เท่านั้น เก็บล่าสุด 10 งาน รายการเก่าอยู่ใน [archive/edit-log/](archive/edit-log/)

<!-- log:start -->
- 2026-12-10 03:14Z · Q-20261210-glow-shader · client/{glow, light, water, screenfx, shadow}/ (รอบ 5: shadow/DemonEyeLayer), 4 mixins, shaders/core/*, water textures, tools/water/, evidence/glow-adr.md; hooks: KIMETSUETERNALNIGHTClient, WaterRibbonRenderer, CameraShake, vfx/{AbilityFxClient, BreathFx, BdaFx, DragonHeadFx, FlameFx, ThreadFx}, client.mixins.json, lang en_us
  - แก้: รอบ 5 (คุณ Tin): ตาอสูรเรืองเลื่อนลง 1 พิกเซลจากแถวคิ้ว (แถว 4) ไปแถวลูกตา (แถว 5 ตาม skinkit), สีเรืองใช้สีตาของตัวละครจาก Appearance (อ่านจาก skin id, ใช้ได้กับผู้เล่นอื่น) ดันความสว่าง; ตาเทา/ดำ/ขาว ใช้แดงส้มเดิม. รอบ 1-4: แสงสกิล, glow, ScreenFx, เงา, น้ำ, Low/Mid/High
  - ตรวจ: 2026-12-10 gradlew build ผ่าน; runVfx PRANATEST อสูร front view กลางคืน ซูมภาพ: จุดเรืองอยู่แถวลูกตา ใต้แถวคิ้วสีเข้ม คอลัมน์ 2 และ 5; ยังไม่ commit
- 2026-12-09 14:10Z · Q-20261209-character-creation · tools/appearance/{kit, women_from_refs, gallery}.py, tools/appearance/{men, women}_hair.json, tools/appearance/men20.py (deleted), HairStyles.java, Appearance.java, skinkit.json, tests + goldens
  - แก้: Men's hair = Tin's 10 skins (base + hat, recolourable); hair list merged to 18 shared by both bodies; stricter hole fill
  - ตรวจ: JDK harness legal=1080 fails=0, golden +-1; gallery Skin Toolkit validation no errors; gradlew build on D:\bc
- 2026-12-08 17:09Z · Q-20261209-breath-pixel-tex · tools/vfx/gen_breath_textures.py, assets/kimetsu/textures/particle/<12 สาย>_{band, band_glow, band_spikes, shard_0..3}.png
  - แก้: วาด texture เส้นฟันของปราณ 12 สายใหม่ให้เป็น pixel art แบบเดียวกับน้ำ/เพลิง (ใช้ลายเดิมของน้ำ/เพลิง สีของแต่ละธาตุ, หนามตามธาตุ)
  - ตรวจ: เทียบภาพขยาย 5 เท่ากับน้ำ/เพลิง; runClient โหลดได้ไม่มี missing texture; ของเดิมสำรองไว้ที่ scratchpad
- 2026-12-04 11:59Z · Q-20261204-sfx-breaths · tools/audio/breath/, tools/audio/install_sfx.py, tools/audio/build_sfx.py, design/audio/breath/, sounds/sfx/, sounds.json, lang en_us, sfx.json, KimetsuSounds, BreathElement, BreathEngine, ArtScrolls, SOUND_STYLE_GUIDE
  - แก้: ทำเสียงตามธาตุของปราณ 12 สาย (รวมเสียงประจำ 132 ท่า) ติดตั้งพร้อมเสียง BDA และแก้ปราณใหม่เล่นเสียง Water
  - ตรวจ: build+test ผ่าน; ในเกม events=325 bad=0; ยังไม่มีคนฟัง
- 2026-12-04 11:37Z · Q-20261203-bda-9-arts · tools/audio/bda/build_bda_sfx.py, design/audio/bda/project.json, .gitignore
  - แก้: BDA SFX: 36 material-matched sounds (cast/slash/impact/finisher x 9 arts) via sound-effects skill, WAV masters in design/audio/bda/render_4 for the breath thread's install_sfx.py
  - ตรวจ: 2026-12-04 sfx.py render 0 flags + check --traits; not installed in game yet; not committed
- 2026-12-03 14:55Z · Q-20261203-breath-12-styles · tools/breath/gen_breath_data.py, ability/breath/BreathEngine.java, BreathGeometry.java, BreathFx.java, tools/anim/build_breath_anims.py, ability/*/form_*.json, breath.bbmodel
  - แก้: Redesigned forms from anime refs; added cast lock-on, enemy grab/spike for aerial moves, hover and flips
  - ตรวจ: 2026-12-03 coef 132/132 match doc; gradlew build -x test OK; in-game dummy e2e 15 forms hit and lift; rest only script-simulated; visuals not reviewed
- 2026-12-03 12:28Z · Q-20261203-sfx · main/.../sound/, client/.../client/sound/, SlotClickSoundMixin, assets/kimetsu-eternal-night/sounds(.json), audio/sfx.json, tools/audio/build_sfx.py+sfxlib.py, design/audio/(SOURCES.md, raw/), docs/audio/SOUND_STYLE_GUIDE.md, call sites in ability/combat/client
  - แก้: SFX 88 event แทน vanilla จากเสียงอัดจริง CC0 (Freesound 83 ไฟล์); v3 เพิ่ม tone() ปรับ EQ/sub/หาง ท่าน้ำ เพลิง ใย และฟันโดน ตามค่าที่วัดจากคลิปอนิเมะ (วัดอย่างเดียว ไม่อัดเสียง)
  - ตรวจ: gradlew build ผ่าน; runClient sfxtest events=88 ogg=140 bad=0; ยังไม่ได้ฟังด้วยหู
- 2026-12-03 09:01Z · Q-20261203-offhand-slot · src/client/java/com/kimetsu/eternalnight/client/book/CharacterBookScreen.java, src/client/java/com/kimetsu/eternalnight/client/inventory/InventoryAutoShot.java
  - แก้: ช่อง off hand แสดงตลอดข้างช่อง Hand (ธีมแลคเกอร์แดง อักษร 左 ป้าย Off) ลากของใส่ได้; F สลับมือยังปิด
  - ตรวจ: 2026-12-03 gradlew build ผ่าน; runVfx CORETEST invshot: off hand รับคบเพลิงได้, ภาพ inv_book.png; ยังไม่ commit
- 2026-12-03 04:29Z · Q-20261203-prana-needs-nichirin · ability/AbilityHandler, ability/SkillArts, character/CharacterProfile, client/ClientSkillMode, client/mixin/HotbarKeyMixin, client/SkillHotbarOverlay, client/book/CharacterBookScreen, client/VfxCapture, lang/en_us.json
  - แก้: ตัวใหม่เริ่มไม่มีปราณ (art none, ไม่มีตัวละคร=none); ปราณน้ำ/เพลิงใช้ได้เมื่อเรียนแล้ว+ถือดาบนิจิริน 6 เล่มเล่มไหนก็ได้ (AbilityHandler.holdsNichirin) เช็ก server use/canUseForm(กดค้าง) และ client blockReason; ดาบ vanilla ไม่นับ; ใยอสูรไม่เปลี่ยน; สมุดเอาปุ่ม Learn ออก บอกให้ใช้ม้วน/คำสั่ง; แถบสกิลเทา+ข้อความเมื่อไม่ถือนิจิริน; save เก่า art=null มนุษย์ยังได้น้ำ
  - ตรวจ: 2026-12-03 gradlew build ผ่าน (test รัน); runVfx PRANATEST: ตัวใหม่ No art, ไม่มีปราณ+นิจิริน ไม่ออก, เรียนน้ำแล้ว ไม้/ดาบเหล็ก ไม่ออก, ดาบเพลิง/หิน ออก; hudshot แถบเทาตอนถือไม้; ยังไม่กดปุ่มค้างจริงในเกม ยังไม่ commit
- 2026-12-03 04:03Z · Q-20261203-flame-breathing · src/main/java/com/kimetsu/eternalnight/ability/flame/FlameForms.java, src/main/java/com/kimetsu/eternalnight/ability/flame/FlameZone.java, src/main/java/com/kimetsu/eternalnight/combat/DamagePipeline.java, src/main/resources/kimetsu-eternal-night/ability/flame
  - แก้: Flame rework: coefficients x2.2, sizes x1.4, +3 targets, no per-hit cap vs mobs (PvP capped), every hit burns, end-of-form fire blasts, lingering burning ground (FlameZone)
  - ตรวจ: 2026-12-03 gradlew build passed (tests ran); runVfx 301-310 screenshots, no exceptions; damage numbers not measured in game; not committed
<!-- log:end -->
