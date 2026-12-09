### 2026-12-01 — Q-20261201-fp-slash-view — มุมมองบุคคลที่ 1 ตอนฟันให้เข้ากับ VFX
- Status: ready-to-close (Tin ดูในเกมแล้วบอก "ได้แล้วพอแล้ว")
- Owner: Claude, thread "Fix first-person attack view and VFX" (cmsg_014p8fxMt1TsN24W6B92j6P4LWYB8bt76zDFeSMVJWjBJZ)
- Goal: บุคคลที่ 1 ตอนฟัน combo ดาบ ปลายดาบชี้ไปที่รอยน้ำ คมดาบหันไปทางที่ฟัน รอยอยู่ใกล้จอบนใบดาบ ไม่ใช่ swing vanilla + รอยไกล
- Files: (ใหม่) client/anim/FirstPersonSlash.java, client/anim/mixin/ItemInHandSlashMixin.java; (แก้เล็ก) client/anim/SlashVfx.java, src/client/resources/kimetsu-anim.client.mixins.json (+1), client/WaterRibbonRenderer.java (addClose + fade ระยะใกล้; ทับ scope Q-20261201-water-breathing-rework)
- Context: เส้นทางเดียว `FirstPersonSlash.arc` ใช้ทั้งวาดรอยและเล็งดาบ (หมุนรอบด้ามจับ, edge = model +x); dev: env KIMETSU_FPSLOW=n เล่นช้า
- Validation: 2026-12-01 gradlew build ผ่าน; runClient KANIM_FP ถ่ายภาพ 3 ท่าบุคคลที่ 1 (ปกติ+ช้า 2x); ยังไม่ทดสอบมือซ้าย
- Next action: รอคุณยืนยันปิด; ยังไม่ commit
