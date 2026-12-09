### 2026-12-01 — Q-20261201-sword-model-plan — แผนโมเดลดาบ + ทำ Nichirin katana (Blockbench)
- Status: waiting (รอ Tin ดูภาพ/ตัดสินข้อ 4 และตรวจ gui/มือซ้ายในเกม)
- Owner: Claude, thread "Plan sword models in Blockbench" (cmsg_014p8fxMt1TsN24W6B92j6P4FFs9gp2DVpfDo7wEYaEqPX)
- Goal: ทำโมเดล nichirin katana ใหม่ตามแผน (2× ถือ 0.5 ≈1.0 block, texture 64×64, สีใบตามลมหายใจ) ใช้ blueprint แผ่น 01 เป็น ref; Tin สั่งลงมือ 2026-12-02 01:05 (ตอบคำถามแผนข้อ 1-7 ด้วยค่าแนะนำไปก่อน)
- Files: docs/models/SWORD_MODEL_PLAN.md (ใหม่); tools/models/gen_nichirin_katana.py (ใหม่); design/models/nichirin_katana/ (ใหม่ รวม prev/ = สำเนาของเดิม); assets/kimetsu-eternal-night/models/item/nichirin_sword*.json และ textures/item/nichirin_sword*.png (แทนของเดิม 1 ชุด + ตัวแปรสีลมหายใจ 5 ชุด); ไม่แตะ items/ definition, โค้ด, KIMETSUItems
- Context: [docs/models/SWORD_MODEL_PLAN.md](../../docs/models/SWORD_MODEL_PLAN.md), design/weapon-blueprints/pages/01_standard_nichirin_katana.png, dimensions.csv
- Validation: 2026-12-02 runClient KANIM_SWORD ถ่ายภาพ 3rd/1st person เหล็ก/น้ำ/ไฟ ผ่าน ไม่มี error; ยังไม่ตรวจมือซ้าย, FP combo, ไอคอน gui/ground, gradlew build เต็ม
- Next action: Tin ดูภาพ; ตัวแปรสีต่อลมหายใจยังไม่ผูกกับ items/ definition (รอตัดสินข้อ 4)