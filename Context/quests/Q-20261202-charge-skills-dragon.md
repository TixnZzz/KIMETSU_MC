### 2026-12-02 — Q-20261202-charge-skills-dragon — ทุกท่ากดค้าง/ปล่อย + Dead Calm ชาร์จ + หัวมังกรน้ำในท่า 3/6/10
- Status: ready-to-close (copy เข้า โฟลเดอร์หลักแล้ว 2026-12-02 09:12Z, build ผ่าน; รอคุณลองเล่น)
- Owner: Claude, thread "Add hold-to-charge skills and water dragon" (cmsg_014p8fxMt1TsN24W6B92j6P4P5NJhk5ihuuwa66H7tj3ir)
- Goal: (คุณแก้ 08:46-08:48Z: ไม่ทำท่าใหม่, มังกรมีแค่หัว, กดค้างไม่แรงขึ้นยกเว้น Dead Calm) ทุกท่ากดค้าง=ค้างท่า ปล่อย=ร่าย เข้ากับ lock/GCD/stagger; Dead Calm วง+ดาเมจตามเวลา cap; หัวมังกร voxel ในท่า 3/6/10 VFX 1 packet; ท่าบุคคลที่ 1/3; ยังไม่ commit
- Files: งานอยู่ใน worktree `.claude/worktrees/laughing-ardinghelli-91d9a6` (session นี้ถูกกันเขียน main) รายการไฟล์ดู Edit Log; ทับ scope pvp-action-lock, water-breathing-rework, player-animation, skill-camera เพราะคุณสั่งตรง
- Context: docs/art/VFX_STYLE_GUIDE.md §9-10, docs/animation/ANIMATION_GUIDE.md §12, docs/combat/RESOURCE_AND_COOLDOWN.md (Hold and release), docs/architecture/NETWORK_PROTOCOL.md (charge_input, charge_fx)
- Validation: 2026-12-02 gradlew build ผ่าน test 37/37; runClient KANIM_CHARGE 4 รอบ ผ่าน (ภาพ D:\Project\charge-shots\); ยังไม่ทดสอบ 2 client / dedicated server
- Next action: คุณตัดสินให้ copy เข้า main; ลองเล่นแล้วปรับ hold.limit_ticks / hold.move_slow และค่า Dead Calm
