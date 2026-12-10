### 2026-12-10 — Q-20261210-cinematic-camera — กล้อง cinematic บุคคลที่ 3 + ซูมออกตามขนาดสกิล
- Status: waiting (รอ Tin ลองเล่น + review PR)
- Owner: Claude, thread "วางแผนกล้อง cinematic บุคคลที่สาม" (branch claude/project-thread-6twc0i)
- Goal: rig กล้องปกติแบบภาพอ้างอิง, ซูมออกตามขนาดท่า (สูงสุด 10), ออกเร็วกลับช้า, ชนกำแพงนุ่ม, ULT เฉียงฝั่งว่าง, crosshair จุดเล็งจริง, จาง VFX/ตัวละครใกล้กล้อง, ตั้งค่าผ่าน /kcamera; แผน https://claude.ai/artifact/VQaSppamseKQNM7E6Rkkov
- Files: client/camera/ (ทั้งโฟลเดอร์, รับช่วงจาก Q-20261201-skill-camera), src/main/java/.../camera/ (ใหม่), src/test/java/.../camera/ (ใหม่), client/CameraShake.java (1 บรรทัด), client/pvp/ActionClient.java (1 บรรทัด, ทับ pvp-action-lock), docs/animation/ANIMATION_GUIDE.md §11; T4 จะเพิ่ม hook ใน renderer VFX (อนุมัติจาก Tin 2026-12-10 หลัง glow-shader commit)
- Context: Tin ตอบคำถามแผนครบ 2026-12-10; Q-20261201-skill-camera ถูกแทนที่ด้วย quest นี้
- Validation: 2026-12-10 บนเครื่อง Tin (worktree D:\Project\KIMETSU_cam): `gradlew.bat test` ผ่านทั้งหมด (CameraMathTest 8/8, ตรวจทุก form JSON), `gradlew.bat build` ผ่าน; `runVfx` FLAMETEST: mixin ไม่ error, Water 10 กล้องถอยจนเห็นมังกรทั้งตัว (t24), rig อยู่ล่างกลางจอ; ยังไม่ทดสอบ: ถ้ำ/ใต้หลังคา, F5 หน้า, Flame 9 (ท่าไม่ออกใน harness), 2 client, Sodium/Iris
- Next action: Tin ลองในเกม (/kcamera ดูค่า) แล้วบอกท่าที่ต้องปรับระยะ; ทดสอบที่แคบ/Iris
