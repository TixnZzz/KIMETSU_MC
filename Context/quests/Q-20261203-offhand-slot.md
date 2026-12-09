### 2026-12-03 — Q-20261203-offhand-slot — ช่องมือซ้าย (off hand) ในสมุดตัวละคร
- Status: ready-to-close (รอคุณลองเล่น; ยังไม่ commit)
- Owner: Claude, thread "เพิ่มช่องมือซ้ายในกระเป๋า"
- Goal: แสดงช่อง off hand (vanilla slot 40) ข้างช่อง Hand ตลอด ลากของใส่ได้ ธีมเดียวกับช่อง Hand
- Files: client/book/CharacterBookScreen.java (slotPos + วาดช่อง), client/inventory/InventoryAutoShot.java (เทสต์ลาก off hand)
- Context: เดิมซ่อนช่อง off hand (โผล่เฉพาะตอนมีของค้าง); ปุ่ม F สลับมือยังปิดอยู่ (InventoryHud, ContainerSwapMixin) ไม่ได้แตะ; แขนซ้ายขาด LimbSync ยังย้ายของออกเหมือนเดิม
- Validation: 2026-12-03 `gradlew build` ผ่าน (test รัน); `gradlew runVfx -PvfxWorld=CORETEST` + kimetsu_invshot.txt: ลากคบเพลิงเข้า off hand ได้ (offHand=16 torch), ภาพ run/screenshots/inv_book*.png
- Next action: คุณลองเล่น; ถ้าอยากให้ปุ่ม F สลับมือกลับมา บอกได้
