### 2026-12-02 — Q-20261202-vitals-hud — HUD เลือดมุมบนซ้ายธีมไทโช (หน้า, HP, เกราะ, stamina, เผ่า/แรงค์)
- Status: ready-to-close (รอคุณดูในเกม; ยังไม่ commit)
- Owner: Claude, thread "ทำ ui เลือดใหม่" (cmsg_014p8fxMt1TsN24W6B92j6P4DebnagX1LLcVJ2bn35VRMt)
- Goal: แผ่น HUD มุมบนซ้าย: หน้าผู้เล่นจริง, HP (แอนิเมชันลด/ฟื้น), เกราะ, stamina (= dash charges จนกว่าระบบ stamina จริงจะมี), เผ่า/แรงค์/เลเวล; เข้าโหมดต่อสู้มีแอนิเมชันเบา ๆ; ลบหัวใจ เกราะ XP vanilla; อ่านง่าย GUI scale 2-4; build ผ่าน + ภาพในเกม; ยังไม่ commit
- Files: (ใหม่) src/client/java/com/kimetsu/eternalnight/client/hud/; (แก้เล็ก ทับ scope Q-20261202-inventory-rework) client/inventory/InventoryHud.java (เอา health/armor/xp ออกจาก VITALS + เรียก VitalsHud.register); client/dash/DashClient.java (charges/rechargeProgress เป็น public); client/SkillHotbarOverlay.java (BOTTOM_GAP 2→8 ตามคำสั่งคุณ)
- Context: พาเลตต์/ลาย client/ui/TaishoUi.java; แถบสกิลล่างจอ client/SkillHotbarOverlay.java แก้แค่ระยะขอบล่าง
- Validation: 2026-12-03 `gradlew build` ผ่าน; runClient + `run/kimetsu_hudshot.txt` (HudAutoShot, dev) ภาพ scale 2/3/4 ทุกสถานะ; ยังไม่ทดสอบอสูร/ขี่ม้า/ใต้น้ำ
- Next action: รอคุณเล่นแล้วปรับขนาด/สี; stamina จริงมาเมื่อไรเปลี่ยนแหล่งใน drawStamina
