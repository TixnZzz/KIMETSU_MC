### 2026-12-03 — Q-20261203-flame-breathing — ปราณเพลิง 11 ท่า (id 301-311) + VFX ไฟสไตล์เดียวกับน้ำ
- Status: ready-to-close (รอคุณลองเล่น/ปรับตัวเลข; ยังไม่ commit)
- Owner: Claude, thread "ทำปราณเพลิง" (cmsg_014p8fxMt1TsN24W6B92j6P45P2yASTdEBzhfQrDP283t1)
- Goal: 11 ท่าตาม spec (ปรับได้) ใช้ระบบเดิม: SkillIds/BreathStyle/charge/GCD/ปุ่ม 1-11; VFX ไฟ ribbon+cube+particle; มังกร/เสือ voxel; อนิเมชัน 11 clip
- Files: (ใหม่) main/.../ability/flame/, combat/FlameVfx.java, client/.../vfx/FlameFx.java, resources ability/flame/*.json, assets/kimetsu/particles+textures flame_*, rigs/player/flame.bbmodel, tools/anim/build_flame_anims.py; (แก้เล็ก) SkillIds, SkillArts, AbilityHandler, DamageMath/DamagePipeline, ChargeRules/ChargeServer, LivingEntityGuardMixin, FormStepCutMixin, ActionConfig, action_rules.json, WaterRibbonRenderer, WaterParticles, DragonHeadFx, AbilityFxClient, ChargeWorldFx, ClientSkillMode, TaishoUi, SkillHotbarOverlay, CharacterBookScreen, AnimLibrary, ChargeAnimLayer, SkillCameraProfiles, FormCommand, VfxCapture, build.gradle, lang
- Context: spec จากคุณ (uploads 58250c3a-skill.md); backup backup/src_before_flame_20261203.zip
- Validation: 2026-12-03 `gradlew build` ผ่าน (test ผ่าน); runVfx 301-311 ภาพครบ ไม่มี exception
- Next action: ไม่มี stamina/mastery/guard multiplier (ยังไม่มีระบบกลาง); รอคุณเล่นแล้วปรับ
