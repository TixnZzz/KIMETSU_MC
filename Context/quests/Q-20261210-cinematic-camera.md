### 2026-12-10 — Q-20261210-cinematic-camera — กล้อง cinematic บุคคลที่ 3 + ซูมออกตามขนาดสกิล
- Status: active
- Owner: Claude, thread "วางแผนกล้อง cinematic บุคคลที่สาม" (branch claude/project-thread-6twc0i)
- Goal: rig กล้องปกติแบบภาพอ้างอิง, ซูมออกตามขนาดท่า (สูงสุด 10), ออกเร็วกลับช้า, ชนกำแพงนุ่ม, ULT เฉียงฝั่งว่าง, crosshair จุดเล็งจริง, จาง VFX/ตัวละครใกล้กล้อง, ตั้งค่าผ่าน /kcamera; แผน https://claude.ai/artifact/VQaSppamseKQNM7E6Rkkov
- Files: client/camera/ (ทั้งโฟลเดอร์, รับช่วงจาก Q-20261201-skill-camera), src/main/java/.../camera/ (ใหม่), src/test/java/.../camera/ (ใหม่), client/CameraShake.java (1 บรรทัด), client/pvp/ActionClient.java (1 บรรทัด, ทับ pvp-action-lock), docs/animation/ANIMATION_GUIDE.md §11; T4 จะเพิ่ม hook ใน renderer VFX (อนุมัติจาก Tin 2026-12-10 หลัง glow-shader commit)
- Context: Tin ตอบคำถามแผนครบ 2026-12-10; Q-20261201-skill-camera ถูกแทนที่ด้วย quest นี้
- Validation: (รอ) gradle test + build บนเครื่อง Tin, runClient ภาพในเกม
- Next action: build บน worktree D:\Project\KIMETSU_cam แล้วทำ T4
