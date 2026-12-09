### 2026-12-09 — Q-20261209-breath-pixel-tex — texture เส้นฟันปราณ 12 สายเป็น pixel art แบบน้ำ/เพลิง
- Status: ready-to-close (รอคุณดู; ยังไม่ commit)
- Owner: Claude thread "ปราณ 12 สาย" (project MinecrafServer)
- Goal: band, band_glow, band_spikes, shard_0..3 ของปราณ 12 สาย ใช้ลาย pixel 16px ระดับเดียวกับ water/flame
- Files: tools/vfx/gen_breath_textures.py (ใหม่), assets/kimetsu/textures/particle/<thunder..moon>_{band,band_glow,band_spikes,shard_0..3}.png, design/vfx-concepts/breath_textures_v2.png
- Design: band/glow/shard = pixel map เดียวกับ water/flame ใส่ 5 สีของธาตุ (BreathElement); หนาม = แบบ flame (คอลัมน์สลับสั้นยาว) ความสูง/เอียงตามธาตุ; motif/spark/bit ไม่แตะ (เป็น 16px อยู่แล้ว)
- Validation: 2026-12-09 ภาพเทียบขยาย 5x; runClient KANIM_FP ร่าย 4 ท่า ไม่มี error texture; ไฟล์เดิมสำรองใน scratchpad ของ session
- Next action: คุณดูในเกม ถ้าสายไหนอยากให้ลายต่างจากน้ำ/เพลิงมากขึ้นบอกได้
