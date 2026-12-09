### 2026-12-04 — Q-20261204-sfx-breaths — SFX ตามธาตุของปราณ 12 สาย + ต่อเสียง 21 สายเข้าระบบสกิล
- Status: ready-to-close (รอคุณฟังเสียง; ยังไม่ commit)
- Owner: Claude thread "ปราณ 12 สาย" (project MinecrafServer); เสียงวิชาอสูร 9 สายเป็นของ Q-20261203-bda-9-arts
- Goal: ทุกสกิลมีเสียงตรงธาตุ ใช้สกิล sfx-skill เป็นคู่มือ, build/test ผ่าน
- Design: tools/audio/breath/build_breath_sfx.py (schema sound-effects/1, 12 สาย x cast/slash/move/impact/finisher + form_1..11 สร้างจาก tick ใน JSON ของท่า) → render → tools/audio/install_sfx.py ปรับดังตาม role แล้ว merge sounds.json/lang (รวม render ของ BDA)
- Files: (ใหม่) tools/audio/breath/, tools/audio/install_sfx.py, design/audio/breath/, assets/kimetsu-eternal-night/sounds/sfx/<21 สาย>; (แก้เฉพาะเรื่องเสียง ทับ Q-20261203-sfx / breath-12 ที่ ready-to-close) sounds.json, lang/en_us.json, audio/sfx.json, tools/audio/build_sfx.py (ไม่ลบ entry ของสายใหม่), sound/KimetsuSounds, ability/breath/{BreathElement,BreathEngine}, ability/ArtScrolls, docs/audio/SOUND_STYLE_GUIDE.md, .gitignore
- Fix: เดิมปราณ 12 สายเล่นเสียงประจำท่าของ Water (KimetsuSounds.form fall-through) และยืมเสียงน้ำ/ไฟ/ใยเป็นเสียงธาตุ
- Validation: 2026-12-04 sfx.py render 264 ไฟล์ (design/audio/breath/render_2; flag 13 จุดเป็นคลิกจากเสียงแตกไฟฟ้า/หยด/ฉีกที่ตั้งใจ), ติดตั้ง 237 events (ปราณ + BDA render_4); gradlew build --offline ผ่านรวม test; runClient KANIM_FP: [sfxtest] events=325 ogg=503 bad=0, ร่าย thunder 11 / stone 3 / moon 5 ไม่มี error, subtitle "Moon form 5" ขึ้น; ฉันฟังเสียงไม่ได้ ยังไม่มีคนฟังยืนยัน
- Next action: คุณฟังใน audition.html หรือในเกม แล้วบอกสาย/ท่าที่อยากแก้
