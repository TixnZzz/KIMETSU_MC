### 2026-12-01 — Q-20261201-skill-camera — กล้อง cinematic บุคคลที่ 3 ตอนใช้สกิล
- Status: ready-to-close (รอ Tin ลองในเกม)
- Owner: Claude, thread "Add cinematic third-person skill camera" (cmsg_014p8fxMt1TsN24W6B92j6P43S3UEbEK8BEiVmcwxBywY1)
- Goal: โปรไฟล์กล้องต่อสกิล (ระยะ/FOV/ยก/ease เข้า-ออก + punch ตอน hit) เฉพาะบุคคลที่ 3, ชนกำแพงไม่ทะลุ, ปิด/ลดความแรงได้, ไม่แตะบุคคลที่ 1; build ผ่าน + ภาพในเกม
- Files: (ใหม่) src/client/java/com/kimetsu/eternalnight/client/camera/, src/client/resources/kimetsu-camera.client.mixins.json; (เพิ่ม) src/main/resources/fabric.mod.json (+1 entrypoint +1 mixin config), docs/animation/ANIMATION_GUIDE.md (หัวข้อ 11)
- Context: ไม่แตะ client/mixin/ และ KIMETSUETERNALNIGHTClient (scope Q-20261201-level-book-ui), ไม่แตะ client/anim/ (mixin ของตัวเองเกาะ PlayerAnimator.play); มาตรฐานอยู่ที่ docs/animation/ANIMATION_GUIDE.md §11
- Validation: 2026-12-01 `gradlew build` ผ่าน; runClient (KANIM_SHOT, marker เอง) ถ่าย third person ท่า 5/6/7/8/10, ใต้หลังคา (ไม่ทะลุ), first person (ไม่เปลี่ยน); ยังไม่ทดสอบ 2 client, `/kcamera low`
- Next action: Tin ลองเล่นแล้วบอกท่าที่อยากปรับ; ท่า 10 VFX มังกรใหญ่บังจอตอนกล้องอยู่ใกล้ (เรื่อง VFX fade ใกล้กล้อง ของ Q-20261201-water-breathing-rework)
